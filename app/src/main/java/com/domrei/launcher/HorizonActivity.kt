package com.domrei.launcher

import android.app.NativeActivity
import android.os.Bundle
import android.system.Os
import java.io.File

/**
 * Horizon's native client, started by [HorizonLauncher].
 *
 * `android.app.NativeActivity` spawns the JVM glue thread that calls the client's `android_main`.
 * Rust sizes that thread from `RUST_MIN_STACK` when it is first spawned, so set it before
 * `super.onCreate` loads the native library: the guest needs a 128 MiB stack, and on the default
 * 2 MiB one ART's JNI stack check sees the client's own stack mapping as an overflow and throws
 * `StackOverflowError` (audio, keyboard, clipboard).
 */
class HorizonActivity : NativeActivity() {
    private var loading: HorizonLoadingDialog? = null
    private var logFile: File? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching {
            Os.setenv("RUST_MIN_STACK", (160L * 1024 * 1024).toString(), true)
        }
        logFile = HorizonLog.file
        super.onCreate(savedInstanceState)
        // The first launch prepares its resources on the native thread, which leaves the native
        // window black for minutes. A non-cancelable dialog keeps the window and its surface
        // alive while giving taps a responsive window; it closes itself when prepare is done.
        val resources = File(HorizonLauncher.home(this), "resources")
        if (!File(resources, "horizon-prepare.json").isFile) {
            // Show after the activity's window is attached, so the dialog has a valid token.
            window.decorView.post {
                if (!isFinishing && !isDestroyed && loading == null) {
                    runCatching {
                        loading = HorizonLoadingDialog(this).also { it.show() }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        loading?.dismiss()
        loading = null
        super.onDestroy()
        // NativeActivity has waited for android_main to stop; its last lines are in latest.log.
        logFile?.let { HorizonLog.stopIf(it) }
        logFile = null
    }
}
