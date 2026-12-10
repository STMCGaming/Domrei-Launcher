package com.domrei.launcher

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.GZIPInputStream

/**
 * Turns the system's record of the previous process exit into a crash report.
 *
 * A native signal (a Vulkan driver fault, for example) or a low-memory kill ends the process
 * without an uncaught Java exception, so [CrashReporter] cannot see it and the app just closes.
 * Android 11 keeps the exit reason and, for native crashes and ANRs, the system's trace. On the
 * next start this writes that trace to `files/last_crash.txt`, which the normal crash screen then
 * shows and copies.
 */
internal object NativeExitReporter {
    private const val PREFS = "horizon_exit_report"
    private const val KEY_REPORTED_AT = "reported_at"
    private const val MAX_TRACE_BYTES = 512 * 1024
    private const val LOG_TAIL_LINES = 100

    fun reportIfNew(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        // Diagnostics must never be able to stop the launcher from starting.
        runCatching { report(context.applicationContext) }
    }

    private fun report(appContext: Context) {
        // A Java crash already left its own report; show that one instead of replacing it.
        if (CrashReporter.readPendingCrash(appContext) != null) return

        val manager = appContext.getSystemService(ActivityManager::class.java) ?: return
        val exits = runCatching {
            manager.getHistoricalProcessExitReasons(appContext.packageName, 0, 8)
        }.getOrNull().orEmpty()
        // Old builds' crashes (and the previous install) are not this build's business.
        val apkUpdateTime = runCatching {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).lastUpdateTime
        }.getOrDefault(0L)
        val reportedAt = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(KEY_REPORTED_AT, 0L)
        val exit = exits
            .asSequence()
            // Horizon's native client runs in its own `:horizon` process, so its exits arrive
            // under that name; a Java crash in the launcher process arrives under the package.
            .filter {
                it.processName == appContext.packageName || it.processName.endsWith(":horizon")
            }
            .filter { it.timestamp > reportedAt }
            .filter { it.timestamp >= apkUpdateTime }
            .filter { worthReporting(it) }
            .maxByOrNull { it.timestamp }
            ?: return

        val report = format(appContext, exit)
        runCatching {
            File(appContext.filesDir, "last_crash.txt").writeText(report, Charsets.UTF_8)
        }.onSuccess {
            appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_REPORTED_AT, exit.timestamp)
                .commit()
        }
    }

    private fun worthReporting(exit: ApplicationExitInfo): Boolean = when (exit.reason) {
        ApplicationExitInfo.REASON_CRASH,
        ApplicationExitInfo.REASON_CRASH_NATIVE,
        ApplicationExitInfo.REASON_ANR,
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE,
        ApplicationExitInfo.REASON_DEPENDENCY_DIED,
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE,
        -> true
        // A cached process being reclaimed is normal. One killed while visible is not. A bare
        // signal (not a native crash) is how some vendors' task managers end an app.
        ApplicationExitInfo.REASON_LOW_MEMORY,
        ApplicationExitInfo.REASON_FREEZER,
        ApplicationExitInfo.REASON_SIGNALED,
        -> exit.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
        // Rust's panic hook ends the game with `exit(101)`; so does a launch-argument refusal
        // with a small nonzero code. A normal game exit is 0 and is not worth a report.
        ApplicationExitInfo.REASON_EXIT_SELF -> exit.status != 0
        else -> false
    }

    private fun format(context: Context, exit: ApplicationExitInfo): String {
        val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
            .format(Date(exit.timestamp))
        return buildString {
            appendLine("Time: $time")
            appendLine(
                "Device: ${Build.MANUFACTURER} ${Build.MODEL} " +
                    "(SDK ${Build.VERSION.SDK_INT}, ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")})",
            )
            appendLine("Process: ${exit.processName}")
            appendLine("Android exit reason: ${reasonName(exit.reason)} (${exit.reason})")
            appendLine("Importance: ${exit.importance}")
            appendLine("Status: ${exit.status}")
            appendLine("PSS: ${exit.pss} KiB, RSS: ${exit.rss} KiB")
            val description = exit.description
            if (!description.isNullOrBlank()) appendLine("Description: $description")
            val engineLog = File(context.filesDir, "horizon/logs/latest.log")
            val launcherLog =
                File(context.getExternalFilesDir(null) ?: context.filesDir, "logs/latest.log")
            appendLine("Engine log: ${engineLog.absolutePath}")
            appendLine("Launcher log: ${launcherLog.absolutePath}")
            appendLine()
            val trace = runCatching { exit.traceInputStream?.use(::readTrace) }.getOrNull()
            if (trace.isNullOrBlank()) {
                appendLine("No system trace was available for this exit.")
            } else {
                appendLine("---- system trace ----")
                appendLine(trace)
            }
            val crashReport = newestCrashReport(context, exit.timestamp)
            if (crashReport != null) {
                appendLine()
                appendLine("---- newest Horizon crash report: ${crashReport.name} ----")
                appendLine(runCatching { crashReport.readText(Charsets.UTF_8) }.getOrDefault(""))
            }
            appendLogTail("launcher log (the client's stdout/stderr)", launcherLog)
            appendLogTail("Horizon's own engine log", engineLog)
        }
    }

    /** The game writes Rust crash reports here; a panic does not always reach the launcher log. */
    private fun newestCrashReport(context: Context, exitAt: Long): File? = runCatching {
        // Only a report written in the minutes before this exit belongs to it.
        val earliest = exitAt - 15 * 60 * 1000L
        File(context.filesDir, "horizon/crash-reports")
            .listFiles()
            ?.filter { it.isFile && it.lastModified() in earliest..exitAt }
            ?.maxByOrNull { it.lastModified() }
    }.getOrNull()

    private fun StringBuilder.appendLogTail(label: String, file: File) {
        if (!file.isFile) return
        // Read a bounded window: latest.log is truncated per session but can still be large.
        val window = 256 * 1024L
        val read = runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val length = raf.length()
                val start = (length - window).coerceAtLeast(0L)
                raf.seek(start)
                val bytes = ByteArray((length - start).toInt())
                raf.readFully(bytes)
                start to String(bytes, Charsets.UTF_8)
            }
        }.getOrNull() ?: return
        val lines = read.second.lineSequence().filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) return
        // The window can begin in the middle of a line; that partial line is not readable.
        val complete = if (read.first > 0L) lines.drop(1) else lines
        val tail = complete.takeLast(LOG_TAIL_LINES)
        if (tail.isEmpty()) return
        appendLine()
        appendLine("---- last ${tail.size} lines of the $label ----")
        tail.forEach { line -> appendLine(line.take(500)) }
    }

    private fun readTrace(stream: InputStream): String {
        // Some Android versions store the trace gzipped; older ones hand it over as text.
        val input = BufferedInputStream(stream)
        input.mark(2)
        val first = input.read()
        val second = input.read()
        input.reset()
        val source = if (first == 0x1f && second == 0x8b) GZIPInputStream(input) else input
        val buffer = ByteArray(16 * 1024)
        val out = ByteArrayOutputStream()
        while (out.size() < MAX_TRACE_BYTES) {
            val read = source.read(buffer)
            if (read <= 0) break
            out.write(buffer, 0, minOf(read, MAX_TRACE_BYTES - out.size()))
        }
        return out.toByteArray().toString(Charsets.UTF_8)
    }

    private fun reasonName(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF (the process called exit)"
        ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED (killed by a signal)"
        ApplicationExitInfo.REASON_CRASH -> "CRASH (Java exception)"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE (native signal)"
        ApplicationExitInfo.REASON_ANR -> "ANR (main thread not responding)"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "PERMISSION_CHANGE"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
        ApplicationExitInfo.REASON_USER_STOPPED -> "USER_STOPPED"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY (killed by the system)"
        ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY_DIED"
        ApplicationExitInfo.REASON_OTHER -> "OTHER"
        ApplicationExitInfo.REASON_FREEZER -> "FREEZER (cached app reclaimed)"
        ApplicationExitInfo.REASON_PACKAGE_STATE_CHANGE -> "PACKAGE_STATE_CHANGE"
        ApplicationExitInfo.REASON_PACKAGE_UPDATED -> "PACKAGE_UPDATED"
        else -> "UNKNOWN"
    }
}
