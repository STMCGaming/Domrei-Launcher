package com.domrei.launcher

import android.app.NativeActivity
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.os.Bundle
import android.system.Os
import android.view.WindowManager
import com.domrei.gameengine.HyperOsDisplayOptimizer
import java.io.File

/**
 * Horizon's native client, started by [HorizonLauncher].
 *
 * `android.app.NativeActivity` spawns the JVM glue thread that calls the client's `android_main`.
 * Rust sizes that thread from `RUST_MIN_STACK` when it is first spawned, so set it before
 * `super.onCreate` loads the native library: the guest needs a large stack (160 MiB), and on the
 * default 2 MiB one ART's JNI stack check sees the client's own stack mapping as an overflow and
 * throws `StackOverflowError` (audio, keyboard, clipboard).
 */
class HorizonActivity : NativeActivity() {
    private var loading: HorizonLoadingDialog? = null
    private var logFile: File? = null
    private var gameplayStarted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        runCatching {
            Os.setenv("RUST_MIN_STACK", (160L * 1024 * 1024).toString(), true)
        }
        logFile = HorizonLog.file
        super.onCreate(savedInstanceState)
        // The Java engine's GameActivity does the same: the game is interactive, so the system
        // screen timeout must not pause it (and end the native loop) while it is on screen.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // HyperOS treats a registered gameplay session differently from an unknown native
        // surface; the Java engine marks it the same way when its GL surface appears.
        HyperOsDisplayOptimizer.updateGameState(this, isLoading = true, uninterrupted = false)
        HorizonLog.note("activity created")
        // Cover the native window from the moment it appears until the client presents its first
        // frame. Prepare can take minutes on the first launch, and the client's own startup takes
        // tens of seconds after that; a black, unresponsive window in between invites Android's
        // ANR dialog. This dialog owns a responsive window and shows the latest log line.
        window.decorView.post {
            if (!isFinishing && !isDestroyed && loading == null) {
                runCatching {
                    loading = HorizonLoadingDialog(
                        this,
                        onFirstFrame = {
                            gameplayStarted = true
                            HyperOsDisplayOptimizer.updateGameState(
                                this,
                                isLoading = false,
                                uninterrupted = true,
                            )
                        },
                    ).also { it.show() }
                }
            }
        }
    }

    override fun onDestroy() {
        HorizonLog.note("activity destroyed (finishing=$isFinishing)")
        loading?.dismiss()
        loading = null
        super.onDestroy()
        // NativeActivity has waited for android_main to stop; its last lines are in latest.log.
        logFile?.let { HorizonLog.stopIf(it) }
        logFile = null
    }

    override fun onResume() {
        super.onResume()
        HorizonLog.note("activity resumed")
        HyperOsDisplayOptimizer.updateGameState(
            this,
            isLoading = !gameplayStarted,
            uninterrupted = gameplayStarted,
        )
    }

    override fun onPause() {
        HorizonLog.note("activity paused")
        HyperOsDisplayOptimizer.updateGameState(this, isLoading = false, uninterrupted = false)
        super.onPause()
    }

    override fun onStop() {
        HorizonLog.note("activity stopped")
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        HorizonLog.note("window focus: $hasFocus")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        HorizonLog.note(
            "configuration changed (orientation=${newConfig.orientation}, " +
                "screen=${newConfig.screenWidthDp}x${newConfig.screenHeightDp})",
        )
    }

    override fun onTrimMemory(level: Int) {
        HorizonLog.note("memory trim: ${trimLabel(level)} ($level)")
        super.onTrimMemory(level)
    }

    override fun onLowMemory() {
        HorizonLog.note("the system reports low memory")
        super.onLowMemory()
    }

    private fun trimLabel(level: Int): String = when (level) {
        ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> "running moderate"
        ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> "running low"
        ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> "running critical"
        ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> "ui hidden"
        ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "background"
        ComponentCallbacks2.TRIM_MEMORY_MODERATE -> "moderate"
        ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> "complete"
        else -> "level"
    }
}
