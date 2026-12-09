package com.domrei.gameengine.log

import android.content.Context
import java.io.BufferedWriter
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter
import java.io.RandomAccessFile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Manages the persistent log file system under `Android/data/<package>/files/logs/`.
 *
 * Files written in `Android/data/com.domrei.launcher/files/logs/`:
 * - `latest.log`: Real-time combined log of the active/latest game engine & JVM session.
 * - `session-<yyyyMMdd-HHmmss>-<instance>.log`: Timestamped session log history (auto-rotated).
 */
class EngineLogManager(
    val logsDir: File
) {
    constructor(context: Context) : this(
        logsDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "logs")
    )

    val latestLogFile: File
        get() = File(logsDir, LATEST_LOG_FILE_NAME)

    @Volatile
    var activeSessionLogFile: File? = null
        private set

    private var latestWriter: BufferedWriter? = null
    private var sessionWriter: BufferedWriter? = null

    init {
        if (!logsDir.exists()) {
            logsDir.mkdirs()
        }
    }

    /**
     * Starts a new log session for `instanceName`, resetting `latest.log` and creating
     * a new timestamped session log file under `Android/data/.../files/logs/`.
     */
    @Synchronized
    fun startNewSession(instanceName: String): File {
        closeWritersLocked()
        logsDir.mkdirs()
        rotateOldSessionLogs()

        val timestamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val safeInstance = instanceName
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9._-]+"), "_")
            .trim('_')
            .ifBlank { "minecraft" }

        val sessionFile = File(logsDir, "session-$timestamp-$safeInstance.log")
        activeSessionLogFile = sessionFile

        runCatching {
            latestLogFile.writeText("")
            sessionFile.writeText("")
        }
        latestWriter = openAppendWriter(latestLogFile)
        sessionWriter = openAppendWriter(sessionFile)

        val header = "=== Domrei Game Engine Log ($instanceName) [$timestamp] ==="
        appendLogLine(header)
        return latestLogFile
    }

    /**
     * Appends a line to `Android/data/.../files/logs/latest.log` and the active session log file.
     */
    @Synchronized
    fun appendLogLine(line: String, writeToLatest: Boolean = true) {
        ensureWritersLocked(writeToLatest)
        if (writeToLatest) {
            writeLineLocked(latestWriter, line)
            runCatching { latestWriter?.flush() }
        }
        writeLineLocked(sessionWriter, line)
        runCatching { sessionWriter?.flush() }
    }

    /**
     * Appends a batch of lines and flushes once at the end of the batch to avoid redundant file opens.
     */
    @Synchronized
    fun appendLogLines(lines: List<String>, writeToLatest: Boolean = true) {
        if (lines.isEmpty()) return
        ensureWritersLocked(writeToLatest)
        if (writeToLatest) {
            val lw = latestWriter
            if (lw != null) {
                for (i in 0 until lines.size) {
                    writeLineLocked(lw, lines[i])
                }
                runCatching { lw.flush() }
            }
        }
        val sw = sessionWriter
        if (sw != null) {
            for (i in 0 until lines.size) {
                writeLineLocked(sw, lines[i])
            }
            runCatching { sw.flush() }
        }
    }

    /**
     * Lists all log files currently stored in `Android/data/.../files/logs/`, newest first.
     */
    fun listLogFiles(): List<File> {
        if (!logsDir.isDirectory) return emptyList()
        return logsDir.listFiles { file -> file.isFile && file.name.endsWith(".log") }
            ?.sortedByDescending { it.lastModified() }
            .orEmpty()
    }

    private fun ensureWritersLocked(needLatest: Boolean) {
        if (!logsDir.isDirectory) {
            logsDir.mkdirs()
        }
        if (needLatest && latestWriter == null) {
            latestWriter = openAppendWriter(latestLogFile)
        }
        val sessionFile = activeSessionLogFile
        if (sessionWriter == null && sessionFile != null) {
            sessionWriter = openAppendWriter(sessionFile)
        }
    }

    private fun openAppendWriter(file: File): BufferedWriter? = runCatching {
        file.parentFile?.mkdirs()
        BufferedWriter(OutputStreamWriter(FileOutputStream(file, true), Charsets.UTF_8), 8192)
    }.getOrNull()

    private fun writeLineLocked(writer: BufferedWriter?, line: String) {
        if (writer == null) return
        runCatching {
            writer.write(line)
            writer.newLine()
        }
    }

    @Synchronized
    private fun closeWritersLocked() {
        runCatching { latestWriter?.close() }
        runCatching { sessionWriter?.close() }
        latestWriter = null
        sessionWriter = null
    }

    private fun rotateOldSessionLogs() {
        runCatching {
            val sessionFiles = logsDir.listFiles { file ->
                file.isFile && file.name.startsWith("session-") && file.name.endsWith(".log")
            }?.sortedByDescending { it.lastModified() }.orEmpty()

            if (sessionFiles.size >= MAX_SESSION_LOGS) {
                sessionFiles.drop(MAX_SESSION_LOGS - 1).forEach { it.delete() }
            }
        }
    }

    companion object {
        const val LATEST_LOG_FILE_NAME = "latest.log"
        private const val MAX_SESSION_LOGS = 20

        /**
         * Reads new UTF-8 lines appended to [file] after [fromPointer] using buffered chunk reads
         * instead of byte-by-byte `RandomAccessFile.readLine()`, returning the updated file pointer.
         * When [maxCatchUpBytes] > 0 and the unread tail exceeds it, skips ahead and aligns to the
         * next newline to avoid processing megabytes of old logs.
         */
        fun readNewLines(
            file: File,
            fromPointer: Long,
            outLines: MutableList<String>,
            maxCatchUpBytes: Long = 0L,
            tailWindowBytes: Long = 32 * 1024L,
        ): Long {
            var nextPointer = fromPointer
            RandomAccessFile(file, "r").use { raf ->
                val fileLen = raf.length()
                if (fileLen <= fromPointer) return fromPointer
                var skipPartialFirstLine = false
                val startPos = if (maxCatchUpBytes > 0L && (fileLen - fromPointer) > maxCatchUpBytes) {
                    skipPartialFirstLine = true
                    (fileLen - tailWindowBytes).coerceAtLeast(0L)
                } else {
                    fromPointer
                }
                raf.seek(startPos)
                val buf = ByteArray(8192)
                val lineBytes = ByteArrayOutputStream(256)
                var currentOffset = startPos
                var lastEmittedOffset = startPos
                while (true) {
                    val read = raf.read(buf)
                    if (read <= 0) break
                    for (i in 0 until read) {
                        val b = buf[i].toInt()
                        if (b == '\n'.code) {
                            if (skipPartialFirstLine) {
                                skipPartialFirstLine = false
                            } else {
                                outLines += decodeUtf8TrimCr(lineBytes)
                            }
                            lineBytes.reset()
                            lastEmittedOffset = currentOffset + i + 1
                        } else {
                            lineBytes.write(b)
                        }
                    }
                    currentOffset += read
                }
                if (lineBytes.size() > 0 && !skipPartialFirstLine) {
                    outLines += decodeUtf8TrimCr(lineBytes)
                    lastEmittedOffset = currentOffset
                }
                nextPointer = lastEmittedOffset
            }
            return nextPointer
        }

        private fun decodeUtf8TrimCr(lineBytes: ByteArrayOutputStream): String {
            val raw = lineBytes.toByteArray()
            val len = if (raw.isNotEmpty() && raw[raw.size - 1] == '\r'.code.toByte()) {
                raw.size - 1
            } else {
                raw.size
            }
            return String(raw, 0, len, Charsets.UTF_8)
        }
    }
}
