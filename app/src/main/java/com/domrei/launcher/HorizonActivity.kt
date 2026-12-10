package com.domrei.launcher

import android.app.Dialog
import android.app.NativeActivity
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.system.Os
import android.view.ViewGroup
import android.view.WindowManager
import com.domrei.gameengine.HyperOsDisplayOptimizer
import com.domrei.gameengine.controls.GameControlLayoutDocument
import com.domrei.gameengine.controls.GameControlOverlayView
import com.domrei.gameengine.controls.GameControlsStore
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
    private var inputRing: HorizonInputRing? = null
    private var controls: GameControlOverlayView? = null
    private var controlsDialog: Dialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // This activity owns a private process (the manifest sets :horizon), which does not inherit
        // the launcher's environment. Apply it before super.onCreate loads libmain.so and starts the
        // glue thread that calls android_main.
        applyLaunchEnvironment(intent)
        runCatching {
            Os.setenv("RUST_MIN_STACK", (160L * 1024 * 1024).toString(), true)
        }
        HorizonLog.attach(intent?.getStringExtra(EXTRA_LOG_FILE)?.let(::File))
        logFile = HorizonLog.file
        super.onCreate(savedInstanceState)
        // The Java engine's GameActivity does the same: the game is interactive, so the system
        // screen timeout must not pause it (and end the native loop) while it is on screen.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // HyperOS treats a registered gameplay session differently from an unknown native
        // surface; the Java engine marks it the same way when its GL surface appears.
        HyperOsDisplayOptimizer.updateGameState(this, isLoading = true, uninterrupted = false)
        HorizonLog.note("activity created")
        // The same touch HUD and layout document the Java engine uses. It has to be its own window:
        // NativeActivity takes the window's surface and input queue, so a view on its content is
        // never drawn and never touched. Shown first, the loading dialog created below covers it
        // until the client presents its first frame.
        setUpTouchControls()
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

    /**
     * Puts Domrei's touch HUD over the native window and sends its input to the client through the
     * shared ring [HorizonInputRing]. The layout document is the one the control-layout editor
     * saves, so a Horizon instance shares the player's layouts with every other instance.
     *
     * It is a full-screen `Dialog` rather than a view on the activity: `NativeActivity` owns the
     * window surface and its input queue, so a content view would be invisible and untouchable
     * (see the AOSP `NativeActivity.onCreate`, which calls `takeSurface`/`takeInputQueue`). A dialog
     * gets its own window and input channel, like the loading dialog and the Java engine's overlay.
     */
    private fun setUpTouchControls() {
        val file = intent?.getBundleExtra(EXTRA_ENV)?.getString("HORIZON_INPUT_FILE")?.let(::File)
            ?: return
        val ring = runCatching { HorizonInputRing(file) }.getOrNull() ?: return
        inputRing = ring
        val hidden = getSharedPreferences(PREFS_GAME_OVERLAY, MODE_PRIVATE)
            .getBoolean(KEY_CONTROLS_HIDDEN, false)
        val accent = getSharedPreferences(PREFS_APPEARANCE, MODE_PRIVATE)
            .getInt(KEY_ACCENT_ARGB, DEFAULT_ACCENT_ARGB)
        val store = GameControlsStore(this)
        val loaded = store.loadDocument(store.loadIndex(this).selectedLayoutId)
        val document = if (loaded.buttons.isEmpty() && loaded.dpads.isEmpty() && loaded.joysticks.isEmpty()) {
            HorizonDefaultLayout.document()
        } else {
            loaded
        }
        HorizonLog.note(
            "touch controls: ${document.buttons.size} buttons, ${document.dpads.size} dpads, " +
                "${document.joysticks.size} joysticks, hidden=$hidden",
        )
        val overlay = GameControlOverlayView(
            context = this,
            accentColor = accent,
            onGlfwKeyEvent = { glfwKeyCode, pressed -> ring.key(glfwKeyCode, pressed) },
            onGlfwMouseButton = { buttonIndex, pressed -> ring.mouseButton(buttonIndex, pressed) },
            onCameraLookDelta = { dx, dy -> ring.look(dx, dy) },
        ).apply {
            setLayoutDocument(document)
            // The Java engine's "hide controls" toggle is per game and has no Horizon equivalent;
            // keep the HUD available here rather than inheriting a state with no way back.
            setControlsHidden(false)
        }
        val dialog = Dialog(this, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen).apply {
            setContentView(
                overlay,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
            setCancelable(false)
            setCanceledOnTouchOutside(false)
            window?.apply {
                // The HUD wants touches, not key focus: the native window keeps focus so its
                // hardware keys, back gesture and IME still reach the client.
                addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE)
                addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                setLayout(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                )
                clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0f)
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            }
        }
        runCatching { dialog.show() }
            .onSuccess {
                controls = overlay
                controlsDialog = dialog
            }
            .onFailure {
                HorizonLog.note("touch controls could not be shown: $it")
            }
    }

    override fun onDestroy() {
        HorizonLog.note("activity destroyed (finishing=$isFinishing)")
        loading?.dismiss()
        loading = null
        runCatching { controlsDialog?.dismiss() }
        controlsDialog = null
        controls?.let { overlay -> (overlay.parent as? ViewGroup)?.removeView(overlay) }
        controls = null
        inputRing = null
        super.onDestroy()
        // NativeActivity has waited for android_main to stop; its last lines are in latest.log.
        logFile?.let { HorizonLog.stopIf(it) }
        logFile = null
        // The native client installs process-wide state (the engine platform socket and the
        // registration seal) that cannot be installed twice. This activity owns a private process
        // (the manifest sets :horizon), so end it here: the next launch gets a fresh one instead
        // of a second android_main that exits(1) a moment after the menu. The launcher process,
        // and its log tailer, are untouched.
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    /** Applies the `HORIZON_*` environment the launcher sent as extras, before the library loads. */
    private fun applyLaunchEnvironment(intent: Intent?) {
        val env = intent?.getBundleExtra(EXTRA_ENV) ?: return
        for (key in env.keySet()) {
            val value = env.getString(key) ?: continue
            runCatching { Os.setenv(key, value, true) }
        }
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

    companion object {
        /** A `Bundle` of `HORIZON_*`/`LD_LIBRARY_PATH` values applied with `setenv` on creation. */
        const val EXTRA_ENV = "com.domrei.launcher.HORIZON_ENV"

        /** The `latest.log` path the launcher's log session created for this launch. */
        const val EXTRA_LOG_FILE = "com.domrei.launcher.HORIZON_LOG_FILE"

        // The same preferences the Java engine's GameActivity reads, so a controls-hidden toggle
        // and the accent color carry over to Horizon without a second settings screen.
        private const val PREFS_GAME_OVERLAY = "domrei_game_overlay_prefs"
        private const val PREFS_APPEARANCE = "domrei_appearance"
        private const val KEY_ACCENT_ARGB = "accent_color_argb"
        private const val KEY_CONTROLS_HIDDEN = "controls_hidden"
        private const val DEFAULT_ACCENT_ARGB = 0xFF7CC4FF.toInt()
    }
}
