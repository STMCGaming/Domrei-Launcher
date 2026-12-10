package com.domrei.launcher

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import java.io.File
import java.io.RandomAccessFile

/**
 * Covers Horizon's native window while the first launch builds its resources.
 *
 * The native `android_main` preparation runs on the glue thread and leaves its window black for
 * minutes on a phone. This non-cancelable dialog sits in its own window: the activity and the
 * native surface stay alive, while the dialog's UI thread shows the latest `horizon-prepare` line
 * and handles taps, so waiting cannot trigger Android's ANR dialog.
 */
class HorizonLoadingDialog(
    private val activity: Activity,
    private val onFirstFrame: () -> Unit = {},
) :
    Dialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen) {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var progress: ProgressBar
    private lateinit var status: TextView
    private lateinit var close: Button
    private var failed = false

    private val poll = object : Runnable {
        override fun run() {
            if (!isShowing) return
            val lines = currentRunLines()
            // A presented frame is the first moment the native window is known to be alive and
            // pumping input; until then, cover it so a tap cannot make Android call it an ANR.
            if (lines.any { it.startsWith("Horizon: first frame") }) {
                dismiss()
                onFirstFrame()
                return
            }
            val last = lines.lastOrNull()
            val progressLine = lines.lastOrNull { it.startsWith("horizon-prepare:") }
            if (progressLine != null && status.text != progressLine) {
                status.text = progressLine
            } else if (last != null && status.text != last) {
                status.text = last
            }
            if (last != null &&
                (last.contains("preparation failed") ||
                    last.contains("stopped unexpectedly") ||
                    last.startsWith("horizon: client main returned"))
            ) {
                showFailure(last)
                return
            }
            handler.postDelayed(this, 700L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setCancelable(false)
        setCanceledOnTouchOutside(false)

        val title = TextView(activity).apply {
            text = activity.getString(R.string.horizon_preparing_title)
            setTextColor(Color.WHITE)
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val subtitle = TextView(activity).apply {
            text = activity.getString(R.string.horizon_preparing_subtitle)
            setTextColor(Color.LTGRAY)
            textSize = 14f
            gravity = Gravity.CENTER
        }
        progress = ProgressBar(activity).apply { isIndeterminate = true }
        status = TextView(activity).apply {
            setTextColor(Color.GRAY)
            textSize = 12f
            gravity = Gravity.CENTER
            maxLines = 4
            ellipsize = TextUtils.TruncateAt.END
        }
        close = Button(activity).apply {
            text = activity.getString(R.string.horizon_preparing_close)
            visibility = View.GONE
            setOnClickListener { returnToLauncher() }
        }

        setContentView(
            LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(48, 48, 48, 48)
                setBackgroundColor(Color.rgb(4, 7, 17))
                addView(title)
                addView(
                    progress,
                    LinearLayout.LayoutParams(96, 96).apply {
                        topMargin = 32
                        bottomMargin = 24
                    },
                )
                addView(subtitle)
                addView(
                    status,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { topMargin = 24 },
                )
                addView(
                    close,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { topMargin = 24 },
                )
            },
        )
        // Give android_main a moment to write its first line before reading the log.
        handler.postDelayed(poll, 1000L)
    }

    private fun showFailure(line: String) {
        if (failed) return
        failed = true
        progress.visibility = View.GONE
        status.maxLines = 8
        status.setTextColor(Color.rgb(255, 120, 120))
        status.text = line
        close.visibility = View.VISIBLE
    }

    private fun returnToLauncher() {
        dismiss()
        activity.startActivity(
            Intent(activity, LauncherActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
        )
        activity.finish()
    }

    /** The lines `android_main` wrote for this launch, or none before it started. */
    private fun currentRunLines(): List<String> = runCatching {
        // The native client appends to the launcher's `latest.log` when HORIZON_LOG_FILE names
        // it; a bare launch (the standalone app) still uses the internal fallback.
        val file = HorizonLog.file ?: File(activity.filesDir, "horizon-out.log")
        if (!file.isFile) return emptyList()
        // The log session was reset just before the activity started, so the marker is this
        // launch's. Read only a tail: this runs on the main thread while the client writes.
        val lines = readTail(file).lineSequence()
            .filter { it.isNotBlank() }
            .toList()
        // The marker trims the header `HorizonLog.start` wrote, but a verbose client can push it
        // past the tail window; the tail alone is still this launch's output and is what matters.
        val start = lines.indexOfLast { it.startsWith("horizon: android_main") }
        if (start >= 0) lines.subList(start, lines.size) else lines
    }.getOrDefault(emptyList())

    private fun readTail(file: File): String {
        val window = 128 * 1024L
        return RandomAccessFile(file, "r").use { raf ->
            val length = raf.length()
            val start = (length - window).coerceAtLeast(0L)
            raf.seek(start)
            val bytes = ByteArray((length - start).toInt())
            raf.readFully(bytes)
            val text = String(bytes, Charsets.UTF_8)
            // The window can begin in the middle of a line; that partial line is not readable.
            if (start > 0L) text.substringAfter('\n', "") else text
        }
    }

    override fun dismiss() {
        handler.removeCallbacks(poll)
        super.dismiss()
    }

    @Deprecated("The loading dialog has no back action while preparation is running.")
    override fun onBackPressed() {
        if (failed) returnToLauncher()
    }
}
