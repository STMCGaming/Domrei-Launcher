package com.domrei.launcher

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.util.Log
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Captures uncaught launcher exceptions cleanly to disk and opens [CrashReportActivity]
 * in a separate `:crash` process so single-device users without `adb logcat` can inspect
 * and copy the full stack trace on screen instead of seeing the app silently close.
 */
object CrashReporter {
    private const val CRASH_FILE_NAME = "last_crash.txt"
    private val installed = AtomicBoolean(false)

    fun install(context: Context) {
        val appContext = context.applicationContext
        if (!installed.compareAndSet(false, true)) return

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val report = formatReport(thread, throwable)
            runCatching {
                File(appContext.filesDir, CRASH_FILE_NAME).writeText(report, Charsets.UTF_8)
            }
            runCatching {
                val intent = Intent(appContext, CrashReportActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION,
                    )
                    putExtra(CrashReportActivity.EXTRA_CRASH_TEXT, report)
                }
                appContext.startActivity(intent)
            }
            runCatching { Thread.sleep(150L) }
            if (previousHandler != null &&
                previousHandler.javaClass.name.startsWith("com.domrei.")
            ) {
                previousHandler.uncaughtException(thread, throwable)
            }
            Process.killProcess(Process.myPid())
            kotlin.system.exitProcess(10)
        }
    }

    fun launchCrashActivityIfPending(activity: Activity): Boolean {
        val report = readPendingCrash(activity) ?: return false
        val intent = Intent(activity, CrashReportActivity::class.java).apply {
            putExtra(CrashReportActivity.EXTRA_CRASH_TEXT, report)
        }
        activity.startActivity(intent)
        activity.finish()
        return true
    }

    fun readPendingCrash(context: Context): String? {
        val appContext = context.applicationContext
        val file = File(appContext.filesDir, CRASH_FILE_NAME)
        if (!file.isFile) return null
        val apkUpdateTime = runCatching {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(appContext.packageName, 0).lastUpdateTime
        }.getOrDefault(0L)
        if (apkUpdateTime > 0L && file.lastModified() < apkUpdateTime) {
            clearPendingCrash(appContext)
            return null
        }
        return runCatching { file.readText(Charsets.UTF_8) }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    fun clearPendingCrash(context: Context) {
        runCatching {
            val file = File(context.applicationContext.filesDir, CRASH_FILE_NAME)
            if (file.exists()) file.delete()
        }
    }

    private fun formatReport(thread: Thread, throwable: Throwable): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val abis = Build.SUPPORTED_ABIS?.joinToString(", ").orEmpty()
        return buildString {
            appendLine("Time: $timestamp")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (SDK ${Build.VERSION.SDK_INT}, ABIs: $abis)")
            appendLine("Thread: ${thread.name}")
            appendLine()
            appendLine(Log.getStackTraceString(throwable))
        }
    }
}

/**
 * Dependency-free fallback screen (no Compose, OpenGL, or RenderEffect) hosted in `:crash`
 * so the user can view, copy, and share startup or runtime crash stack traces without ADB.
 */
class CrashReportActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val crashText = intent.getStringExtra(EXTRA_CRASH_TEXT)
            ?.takeIf { it.isNotBlank() }
            ?: CrashReporter.readPendingCrash(this)
            ?: "No crash log captured."

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B1020"))
            val pad = dp(16)
            setPadding(pad, dp(28), pad, pad)
        }

        val title = TextView(this).apply {
            text = "Domrei Launcher Crash Report"
            setTextColor(Color.parseColor("#FF7C8B"))
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "Tap Copy Error and share it so we can fix the crash."
            setTextColor(Color.parseColor("#B8C4E0"))
            textSize = 13f
            setPadding(0, dp(4), 0, dp(12))
        }
        root.addView(subtitle)

        val buttonsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START
            setPadding(0, 0, 0, dp(12))
        }

        val copyBtn = Button(this).apply {
            text = "Copy Error"
            setOnClickListener {
                val cm = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.setPrimaryClip(ClipData.newPlainText("Domrei Crash Report", crashText))
                Toast.makeText(this@CrashReportActivity, "Copied crash report", Toast.LENGTH_SHORT).show()
            }
        }
        buttonsRow.addView(copyBtn)

        val retryBtn = Button(this).apply {
            text = "Retry App"
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply {
                leftMargin = dp(12)
            }
            layoutParams = lp
            setOnClickListener {
                CrashReporter.clearPendingCrash(this@CrashReportActivity)
                val relaunch = Intent(this@CrashReportActivity, LauncherActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                }
                startActivity(relaunch)
                finish()
            }
        }
        buttonsRow.addView(retryBtn)

        root.addView(buttonsRow)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f,
            )
            setBackgroundColor(Color.parseColor("#111931"))
            val innerPad = dp(12)
            setPadding(innerPad, innerPad, innerPad, innerPad)
        }

        val traceView = TextView(this).apply {
            text = crashText
            setTextColor(Color.parseColor("#E6EEFF"))
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        scroll.addView(traceView)
        root.addView(scroll)

        setContentView(root)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt().coerceAtLeast(1)

    companion object {
        const val EXTRA_CRASH_TEXT = "extra_crash_text"
    }
}
