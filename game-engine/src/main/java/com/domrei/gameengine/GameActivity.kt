package com.domrei.gameengine

import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.SurfaceTexture
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import com.domrei.gameengine.runtime.DomreiJliRunner
import com.domrei.gameengine.runtime.DomreiJvmService
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.concurrent.thread

/**
 * Full-screen Android Activity running in the `:jvm` process that hosts the native
 * Minecraft `SurfaceView` (`ANativeWindow*`) and launches OpenJDK via [DomreiJliRunner].
 */
class GameActivity : Activity(), SurfaceHolder.Callback {

    private var gameSurfaceView: SurfaceView? = null
    private var gameTextureView: TextureView? = null
    private var textureSurface: Surface? = null

    /** The view currently hosting the game's rendering surface. */
    private val surfaceHostView: View?
        get() = gameSurfaceView ?: gameTextureView

    private lateinit var rootLayout: FrameLayout
    private lateinit var overlayRootContainer: FrameLayout
    private lateinit var controlsContainer: FrameLayout
    private lateinit var logOverlayContainer: LinearLayout
    private lateinit var logScrollView: ScrollView
    private lateinit var logTextView: TextView
    private lateinit var statusBadgeView: TextView
    private lateinit var toggleLogsButton: TextView
    private lateinit var toggleControlsButton: TextView

    private val mainHandler = Handler(Looper.getMainLooper())
    private var specFile: File? = null
    private var logFile: File? = null

    @Volatile
    private var jvmStarted = false

    @Volatile
    private var activeNativeWindowPtr: Long = 0L

    @Volatile
    private var logPollingActive = false

    private var logsVisible = true
    private var controlsVisible = true
    private var autoHiddenLogsOnGlCreated = false
    private var inputMmap: MappedByteBuffer? = null
    private val inputLock = Any()
    private var backInvokedCallback: Any? = null

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var virtualLookX = 960f
    private var virtualLookY = 540f
    private var sneakToggled = false
    private var resolutionScale: Int = 100
    private var surfaceVsync: Boolean = false
    private var targetResolutionWidth: Int = 0
    private var targetResolutionHeight: Int = 0
    private var currentSurfaceWidth: Int = 0
    private var currentSurfaceHeight: Int = 0
    @Volatile
    private var requestMaxRefreshRate: Boolean = true
    private var activeMaxRefreshRate: Float = 0f
    private var displayListener: DisplayManager.DisplayListener? = null
    private var renderHintSession: RenderHintSessionHandle? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        disableActivityWindowTransitions()
        registerBackAsEscapeHandler()
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        HyperOsDisplayOptimizer.configureCutoutAndEdgeToEdge(window)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val specPath = intent?.getStringExtra(DomreiJvmService.EXTRA_SPEC_FILE_PATH)
        val logPath = intent?.getStringExtra(DomreiJvmService.EXTRA_LOG_FILE_PATH)
        if (specPath.isNullOrBlank() || logPath.isNullOrBlank()) {
            finish()
            return
        }
        specFile = File(specPath)
        logFile = File(logPath)
        initInputBridgeBuffer()

        // Read launch spec early to obtain configured resolution scaling dimensions
        val earlySpec = runCatching {
            DomreiJvmService.deserializeLaunchSpec(JSONObject(specFile!!.readText()))
        }.getOrNull()
        resolutionScale = (earlySpec?.resolutionScale ?: 100).coerceIn(25, 100)
        surfaceVsync = earlySpec?.surfaceVsync ?: false
        targetResolutionWidth = earlySpec?.windowWidth ?: 0
        targetResolutionHeight = earlySpec?.windowHeight ?: 0
        requestMaxRefreshRate = earlySpec?.requestMaxRefreshRate ?: true

        applyMaxRefreshRate()
        HyperOsDisplayOptimizer.updateGameState(this, isLoading = true, uninterrupted = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && earlySpec?.sustainedPerformanceMode == true) {
            runCatching { window.setSustainedPerformanceMode(true) }
        }

        rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        // 1. Game surface. SurfaceView (ZalithLauncher2-style) is the default and gives the
        //    renderer its own window; TextureView can be selected in Display and Renderer.
        val surfaceParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT,
        )
        val surfaceTouchListener = View.OnTouchListener { _, event ->
            handleSurfaceTouchEvent(event)
            true
        }
        if (earlySpec?.useSurfaceViewRendering != false) {
            // Avoid full-screen window background overdraw underneath hardware SurfaceView
            window.setBackgroundDrawable(null)
            gameSurfaceView = SurfaceView(this).apply {
                holder.setFormat(PixelFormat.RGBA_8888)
                if (targetResolutionWidth > 0 && targetResolutionHeight > 0) {
                    holder.setFixedSize(targetResolutionWidth, targetResolutionHeight)
                }
                holder.addCallback(this@GameActivity)
                isFocusable = true
                isFocusableInTouchMode = true
                setOnTouchListener(surfaceTouchListener)
            }
            rootLayout.addView(gameSurfaceView, surfaceParams)
        } else {
            gameTextureView = TextureView(this).apply {
                isFocusable = true
                isFocusableInTouchMode = true
                setOnTouchListener(surfaceTouchListener)
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        texture: SurfaceTexture, width: Int, height: Int,
                    ) {
                        if (targetResolutionWidth > 0 && targetResolutionHeight > 0) {
                            texture.setDefaultBufferSize(
                                targetResolutionWidth, targetResolutionHeight
                            )
                        }
                        val surface = Surface(texture)
                        textureSurface = surface
                        onGameSurfaceReady(surface, width, height)
                    }

                    override fun onSurfaceTextureSizeChanged(
                        texture: SurfaceTexture, width: Int, height: Int,
                    ) = onGameSurfaceSizeChanged(width, height)

                    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                        onGameSurfaceDestroyed()
                        textureSurface?.release()
                        textureSurface = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                }
            }
            rootLayout.addView(gameTextureView, surfaceParams)
        }

        overlayRootContainer = FrameLayout(this)
        rootLayout.addView(
            overlayRootContainer,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT,
            )
        )

        // 1b. On-screen touch controls overlay (WASD + Sneak + Jump + PRI/SEC + INV)
        controlsContainer = buildTouchControlsOverlay()
        overlayRootContainer.addView(
            controlsContainer,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // 2. Collapsible translucent live log overlay
        logOverlayContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.argb(185, 10, 14, 18))
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), Color.argb(70, 56, 239, 125))
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        val logHeaderTitle = TextView(this).apply {
            text = "Domrei Game Engine — Live Console"
            setTextColor(Color.rgb(56, 239, 125))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
        }
        logOverlayContainer.addView(logHeaderTitle)

        logScrollView = ScrollView(this).apply {
            isFillViewport = true
        }
        logTextView = TextView(this).apply {
            setTextColor(Color.argb(235, 230, 238, 245))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.MONOSPACE
            text = "Waiting for Minecraft surface..."
        }
        logScrollView.addView(logTextView)
        logOverlayContainer.addView(
            logScrollView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            ).apply {
                topMargin = dp(6)
            }
        )

        overlayRootContainer.addView(
            logOverlayContainer,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ).apply {
                setMargins(dp(18), dp(54), dp(18), dp(18))
            }
        )

        // 3. Top HUD bar (Status + Toggle Logs + Exit Game)
        val topHudBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.argb(190, 14, 19, 24))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.argb(80, 255, 255, 255))
            }
            setPadding(dp(12), dp(6), dp(8), dp(6))
        }

        statusBadgeView = TextView(this).apply {
            text = "Starting JVM..."
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.DEFAULT_BOLD
        }
        topHudBar.addView(statusBadgeView)

        val f3Button = TextView(this).apply {
            text = "F3"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.argb(190, 60, 72, 88))
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                // GLFW_KEY_F3 = 292
                tapGlfwKey(292)
            }
        }
        topHudBar.addView(
            f3Button,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dp(8)
            }
        )

        val f5Button = TextView(this).apply {
            text = "F5"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.argb(190, 60, 72, 88))
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                // GLFW_KEY_F5 = 294
                tapGlfwKey(294)
            }
        }
        topHudBar.addView(
            f5Button,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dp(6)
            }
        )

        val escButton = TextView(this).apply {
            text = "ESC"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.argb(190, 60, 72, 88))
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                // GLFW_KEY_ESCAPE = 256
                tapGlfwKey(256)
            }
        }
        topHudBar.addView(
            escButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dp(6)
            }
        )

        toggleControlsButton = TextView(this).apply {
            text = "Hide Pad"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.argb(190, 60, 72, 88))
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                controlsVisible = !controlsVisible
                controlsContainer.visibility = if (controlsVisible) View.VISIBLE else View.GONE
                toggleControlsButton.text = if (controlsVisible) "Hide Pad" else "Show Pad"
            }
        }
        topHudBar.addView(
            toggleControlsButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dp(6)
            }
        )

        toggleLogsButton = TextView(this).apply {
            text = "Hide Logs"
            setTextColor(Color.rgb(12, 16, 20))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.rgb(56, 239, 125))
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                setLogsOverlayVisible(!logsVisible)
            }
        }
        topHudBar.addView(
            toggleLogsButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dp(6)
            }
        )

        val exitButton = TextView(this).apply {
            text = "Exit"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.argb(210, 220, 53, 69))
                cornerRadius = dp(14).toFloat()
            }
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                finishAndKillJvm()
            }
        }
        topHudBar.addView(
            exitButton,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = dp(6)
            }
        )

        overlayRootContainer.addView(
            topHudBar,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply {
                setMargins(dp(16), dp(10), dp(18), dp(10))
            }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            overlayRootContainer.setOnApplyWindowInsetsListener { view, insets ->
                val cutout = insets.displayCutout
                if (cutout != null) {
                    view.setPadding(
                        cutout.safeInsetLeft,
                        cutout.safeInsetTop,
                        cutout.safeInsetRight,
                        cutout.safeInsetBottom,
                    )
                } else {
                    view.setPadding(0, 0, 0, 0)
                }
                insets
            }
        }
        rootLayout.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            val newW = right - left
            val newH = bottom - top
            val oldW = oldRight - oldLeft
            val oldH = oldBottom - oldTop
            if (newW > 0 && newH > 0 && (newW != oldW || newH != oldH)) {
                reconcileScaledSurfaceSize(newW, newH)
            }
        }

        setContentView(rootLayout)
        enableImmersiveFullscreen()
        registerDisplayListener()
        startLogTailer()
        listOf(controlsContainer, logOverlayContainer, topHudBar).forEach { overlayView ->
            overlayView.alpha = 0f
            overlayView.animate().alpha(1f).setDuration(240L).start()
        }
    }

    override fun onResume() {
        super.onResume()
        applyMaxRefreshRate()
        applyActiveSurfaceFrameRate()
        enableImmersiveFullscreen()
        if (autoHiddenLogsOnGlCreated) {
            HyperOsDisplayOptimizer.updateGameState(this, isLoading = false, uninterrupted = true)
        }
    }

    override fun onPause() {
        if (jvmStarted) {
            HyperOsDisplayOptimizer.updateGameState(this, isLoading = false, uninterrupted = false)
        }
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyMaxRefreshRate()
            applyActiveSurfaceFrameRate()
            enableImmersiveFullscreen()
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyMaxRefreshRate()
        applyActiveSurfaceFrameRate()
        enableImmersiveFullscreen()
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean) {
        super.onMultiWindowModeChanged(isInMultiWindowMode)
        enableImmersiveFullscreen()
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW && !logsVisible && ::logTextView.isInitialized) {
            mainHandler.post {
                if (!logsVisible) {
                    logTextView.text = ""
                }
            }
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        onGameSurfaceReady(holder.surface, surfaceHostView?.width ?: 0, surfaceHostView?.height ?: 0)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        onGameSurfaceSizeChanged(width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        onGameSurfaceDestroyed()
    }

    /** Shared surface-ready path for both SurfaceView and TextureView. */
    private fun onGameSurfaceReady(surface: Surface, width: Int, height: Int) {
        HyperOsDisplayOptimizer.applySurfaceFrameRate(
            surface = surface,
            refreshRate = activeMaxRefreshRate,
            requestMaxRefreshRate = requestMaxRefreshRate,
            surfaceVsync = surfaceVsync,
        )
        val winPtr = DomreiJliRunner.acquireNativeWindowPointer(surface)
        activeNativeWindowPtr = winPtr

        if (jvmStarted) return
        jvmStarted = true
        val viewW = width.takeIf { it > 0 } ?: surfaceHostView?.width ?: 0
        val viewH = height.takeIf { it > 0 } ?: surfaceHostView?.height ?: 0
        val surfaceW = when {
            currentSurfaceWidth > 0 -> currentSurfaceWidth
            targetResolutionWidth > 0 -> targetResolutionWidth
            viewW > 0 -> viewW
            else -> 1920
        }
        val surfaceH = when {
            currentSurfaceHeight > 0 -> currentSurfaceHeight
            targetResolutionHeight > 0 -> targetResolutionHeight
            viewH > 0 -> viewH
            else -> 1080
        }
        startMinecraftJvmThread(winPtr, surfaceW, surfaceH)
    }

    private fun onGameSurfaceSizeChanged(width: Int, height: Int) {
        if (width > 0 && height > 0) {
            currentSurfaceWidth = width
            currentSurfaceHeight = height
            System.setProperty("glfwstub.windowWidth", width.toString())
            System.setProperty("glfwstub.windowHeight", height.toString())
            System.setProperty("domrei.window.width", width.toString())
            System.setProperty("domrei.window.height", height.toString())
        }
    }

    private fun reconcileScaledSurfaceSize(containerWidth: Int, containerHeight: Int) {
        if (containerWidth <= 0 || containerHeight <= 0) return
        val inMultiWindow = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode
        val (scaledW, scaledH) = HyperOsDisplayOptimizer.computeScaledResolution(
            containerWidth = containerWidth,
            containerHeight = containerHeight,
            resolutionScale = resolutionScale,
            enforceLandscapeFloor = !inMultiWindow,
        )
        if (scaledW == targetResolutionWidth && scaledH == targetResolutionHeight) return
        targetResolutionWidth = scaledW
        targetResolutionHeight = scaledH
        gameSurfaceView?.holder?.setFixedSize(scaledW, scaledH)
        gameTextureView?.surfaceTexture?.setDefaultBufferSize(scaledW, scaledH)
    }

    private fun onGameSurfaceDestroyed() {
        val ptr = activeNativeWindowPtr
        activeNativeWindowPtr = 0L
        if (ptr != 0L) {
            DomreiJliRunner.releaseNativeWindowPointer(ptr)
        }
    }

    /** Switches the game window to the device's highest-refresh display mode matching its active resolution. */
    private fun applyMaxRefreshRate() {
        val refreshRate = HyperOsDisplayOptimizer.applyPreferredRefreshRate(this, requestMaxRefreshRate)
        activeMaxRefreshRate = refreshRate
        System.setProperty("domrei.refreshRate", refreshRate.toString())
        renderHintSession?.updateTargetRefreshRate(refreshRate)
    }

    private fun applyActiveSurfaceFrameRate() {
        val activeSurface = when {
            gameSurfaceView?.holder?.surface?.isValid == true -> gameSurfaceView?.holder?.surface
            textureSurface?.isValid == true -> textureSurface
            else -> null
        } ?: return
        HyperOsDisplayOptimizer.applySurfaceFrameRate(
            surface = activeSurface,
            refreshRate = activeMaxRefreshRate,
            requestMaxRefreshRate = requestMaxRefreshRate,
            surfaceVsync = surfaceVsync,
        )
    }

    private fun registerDisplayListener() {
        if (displayListener != null) return
        val dm = getSystemService(DisplayManager::class.java) ?: return
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) = Unit
            override fun onDisplayRemoved(displayId: Int) = Unit
            override fun onDisplayChanged(displayId: Int) {
                val activeDisplayId = HyperOsDisplayOptimizer.resolveActivityDisplay(this@GameActivity)?.displayId
                if (activeDisplayId == null || activeDisplayId == displayId) {
                    applyMaxRefreshRate()
                    applyActiveSurfaceFrameRate()
                }
            }
        }
        displayListener = listener
        runCatching { dm.registerDisplayListener(listener, mainHandler) }
    }

    private fun unregisterDisplayListener() {
        val listener = displayListener ?: return
        displayListener = null
        runCatching { getSystemService(DisplayManager::class.java)?.unregisterDisplayListener(listener) }
    }

    override fun onDestroy() {
        unregisterDisplayListener()
        unregisterBackAsEscapeHandler()
        logPollingActive = false
        runCatching { renderHintSession?.close() }
        renderHintSession = null
        val ptr = activeNativeWindowPtr
        activeNativeWindowPtr = 0L
        if (ptr != 0L) {
            DomreiJliRunner.releaseNativeWindowPointer(ptr)
        }
        super.onDestroy()
    }

    private fun registerBackAsEscapeHandler() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val callback = OnBackInvokedCallback {
                tapGlfwKey(GLFW_KEY_ESCAPE)
            }
            backInvokedCallback = callback
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                callback,
            )
        }
    }

    private fun unregisterBackAsEscapeHandler() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            (backInvokedCallback as? OnBackInvokedCallback)?.let { callback ->
                runCatching { onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback) }
            }
            backInvokedCallback = null
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                tapGlfwKey(GLFW_KEY_ESCAPE)
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onBackPressed() {
        tapGlfwKey(GLFW_KEY_ESCAPE)
    }

    companion object {
        private const val GLFW_KEY_ESCAPE = 256
    }

    private fun startMinecraftJvmThread(nativeWindowPtr: Long, surfaceWidth: Int, surfaceHeight: Int) {
        val currentSpecFile = specFile ?: return
        val currentLogFile = logFile ?: return

        thread(name = "Domrei-OpenJDK-Main", isDaemon = false) {
            // Give the main / Render thread display scheduling priority + ADPF hint on Android EAS/CFS
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY) }
            val hintSession = HyperOsDisplayOptimizer.createRenderHintSession(
                context = this,
                renderTid = Process.myTid(),
                targetRefreshRate = activeMaxRefreshRate,
            )
            renderHintSession = hintSession
            val rawSpec = runCatching {
                DomreiJvmService.deserializeLaunchSpec(JSONObject(currentSpecFile.readText()))
            }.getOrElse { err ->
                appendDirectLog(currentLogFile, "[GameActivity] Failed to parse launch spec: ${err.message}")
                return@thread
            }

            // Update window dimensions to match actual SurfaceView resolution
            val updatedJvmArgs = rawSpec.jvmArguments.map { arg ->
                when {
                    arg.startsWith("-Dglfwstub.windowWidth=") -> "-Dglfwstub.windowWidth=$surfaceWidth"
                    arg.startsWith("-Dglfwstub.windowHeight=") -> "-Dglfwstub.windowHeight=$surfaceHeight"
                    arg.startsWith("-Ddomrei.window.width=") -> "-Ddomrei.window.width=$surfaceWidth"
                    arg.startsWith("-Ddomrei.window.height=") -> "-Ddomrei.window.height=$surfaceHeight"
                    else -> arg
                }
            }.toMutableList()
            val refreshRate = System.getProperty("domrei.refreshRate")
            if (rawSpec.requestMaxRefreshRate && refreshRate != null) {
                updatedJvmArgs += "-Ddomrei.refreshRate=$refreshRate"
            }
            val updatedEnv = rawSpec.environment.toMutableMap().apply {
                put("DOMREI_WINDOW_WIDTH", surfaceWidth.toString())
                put("DOMREI_WINDOW_HEIGHT", surfaceHeight.toString())
                if (rawSpec.requestMaxRefreshRate && refreshRate != null) {
                    put("DOMREI_REFRESH_RATE", refreshRate)
                }
            }
            val spec = rawSpec.copy(
                jvmArguments = updatedJvmArgs,
                environment = updatedEnv
            )

            mainHandler.post {
                statusBadgeView.text = "${spec.instanceName} • ${spec.renderer.type.displayName}"
            }

            val exitFile = File(spec.gameDir, DomreiJvmService.EXIT_FILE_NAME)
            exitFile.delete()

            appendDirectLog(
                currentLogFile,
                "[GameActivity] Surface ready (${surfaceWidth}x${surfaceHeight}, ANativeWindow=0x${java.lang.Long.toHexString(nativeWindowPtr)}), starting OpenJDK ${spec.runtime.version.major} (PID ${Process.myPid()})"
            )

            val exitCode = runCatching {
                DomreiJliRunner.launchInCurrentProcess(
                    spec = spec,
                    logFile = currentLogFile,
                    nativeWindowPtr = nativeWindowPtr,
                    nativeLibraryDir = applicationInfo.nativeLibraryDir?.let { File(it) }
                ) { diag ->
                    appendDirectLog(currentLogFile, diag)
                }
            }.getOrElse { error ->
                appendDirectLog(currentLogFile, "[GameActivity] Fatal JLI_Launch error: ${error.stackTraceToString()}")
                -1
            }

            appendDirectLog(currentLogFile, "[GameActivity] JLI_Launch returned exit code $exitCode")
            runCatching { exitFile.writeText(exitCode.toString()) }

            mainHandler.post {
                statusBadgeView.text = "${spec.instanceName} (Exited: $exitCode)"
                setLogsOverlayVisible(true)
            }
        }
    }

    private fun startLogTailer() {
        val currentLogFile = logFile ?: return
        logPollingActive = true
        thread(name = "Domrei-GameActivity-LogTailer", isDaemon = true) {
            var pointer = 0L
            val linesBuffer = ArrayDeque<String>(180)
            while (logPollingActive) {
                val shouldRead = logsVisible || !autoHiddenLogsOnGlCreated
                if (shouldRead && currentLogFile.isFile && currentLogFile.length() > pointer) {
                    var changed = false
                    runCatching {
                        RandomAccessFile(currentLogFile, "r").use { raf ->
                            val fileLen = raf.length()
                            if (fileLen - pointer > 64 * 1024L && logsVisible) {
                                // Skip stale megabytes of GL spam when reopening logs cleanly
                                raf.seek(fileLen - 32 * 1024L)
                                raf.readLine()
                            } else {
                                raf.seek(pointer)
                            }
                            var line = raf.readLine()
                            while (line != null) {
                                if (linesBuffer.size >= 160) {
                                    linesBuffer.removeFirst()
                                }
                                linesBuffer.addLast(line)
                                changed = true
                                if (!autoHiddenLogsOnGlCreated && (line.contains("[DomreiGLFW] Attached EGL WindowSurface") || line.contains("Sound engine started"))) {
                                    autoHiddenLogsOnGlCreated = true
                                    HyperOsDisplayOptimizer.updateGameState(
                                        this@GameActivity,
                                        isLoading = false,
                                        uninterrupted = true,
                                    )
                                    mainHandler.post {
                                        setLogsOverlayVisible(false)
                                    }
                                }
                                line = raf.readLine()
                            }
                            pointer = raf.filePointer
                        }
                    }
                    if (changed && logsVisible) {
                        val snapshot = linesBuffer.joinToString("\n")
                        mainHandler.post {
                            if (logsVisible) {
                                logTextView.text = snapshot
                                logScrollView.post {
                                    logScrollView.fullScroll(View.FOCUS_DOWN)
                                }
                            }
                        }
                    }
                }
                Thread.sleep(if (logsVisible) 150L else 500L)
            }
        }
    }

    private fun setLogsOverlayVisible(visible: Boolean) {
        logsVisible = visible
        logOverlayContainer.visibility = if (visible) View.VISIBLE else View.GONE
        toggleLogsButton.text = if (visible) "Hide Logs" else "Show Logs"
    }

    override fun finish() {
        super.finish()
        disableActivityWindowTransitions()
    }

    private fun disableActivityWindowTransitions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun finishAndKillJvm() {
        logPollingActive = false
        specFile?.parentFile?.let { gameDir ->
            runCatching {
                File(gameDir, DomreiJvmService.EXIT_FILE_NAME).writeText("0")
            }
        }
        finish()
        Process.killProcess(Process.myPid())
    }

    @Suppress("DEPRECATION")
    private fun enableImmersiveFullscreen() {
        val inMultiWindow = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                if (inMultiWindow) {
                    controller.show(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                } else {
                    controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    controller.systemBarsBehavior =
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
        } else if (!inMultiWindow) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                )
        }
    }

    private fun appendDirectLog(logFile: File, line: String) {
        runCatching {
            logFile.parentFile?.mkdirs()
            FileOutputStream(logFile, true).use { fos ->
                fos.write((line + "\n").toByteArray(Charsets.UTF_8))
                fos.flush()
            }
        }
    }

    private fun initInputBridgeBuffer() {
        runCatching {
            val tmpDir = File(filesDir, "tmp").apply { mkdirs() }
            val mmapFile = File(tmpDir, "domrei_input.mmap")
            RandomAccessFile(mmapFile, "rw").use { raf ->
                raf.setLength(1024L)
                val buf = raf.channel.map(FileChannel.MapMode.READ_WRITE, 0, 1024L)
                buf.order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until 256) {
                    buf.putInt(i * 4, 0)
                }
                inputMmap = buf
            }
        }
    }

    private fun buildTouchControlsOverlay(): FrameLayout {
        val overlay = FrameLayout(this)

        // Bottom-left D-Pad (W=87, A=65, S=83, D=68, Sneak=340 Left Shift)
        val dpadGrid = FrameLayout(this)
        val btnSize = dp(48)
        val gap = dp(52)

        dpadGrid.addView(
            createHoldKeyButton("W", 87),
            FrameLayout.LayoutParams(btnSize, btnSize).apply {
                leftMargin = gap
                topMargin = 0
            }
        )
        dpadGrid.addView(
            createHoldKeyButton("A", 65),
            FrameLayout.LayoutParams(btnSize, btnSize).apply {
                leftMargin = 0
                topMargin = gap
            }
        )
        val sneakBtn = TextView(this).apply {
            text = "SNK"
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            background = createPadButtonDrawable(active = false)
            setOnClickListener {
                sneakToggled = !sneakToggled
                background = createPadButtonDrawable(active = sneakToggled)
                // GLFW_KEY_LEFT_SHIFT = 340
                writeInputEvent(type = 3, p1 = 340, p2 = 0, p3 = if (sneakToggled) 1 else 0, f1 = 0f, f2 = 0f)
            }
        }
        dpadGrid.addView(
            sneakBtn,
            FrameLayout.LayoutParams(btnSize, btnSize).apply {
                leftMargin = gap
                topMargin = gap
            }
        )
        dpadGrid.addView(
            createHoldKeyButton("D", 68),
            FrameLayout.LayoutParams(btnSize, btnSize).apply {
                leftMargin = gap * 2
                topMargin = gap
            }
        )
        dpadGrid.addView(
            createHoldKeyButton("S", 83),
            FrameLayout.LayoutParams(btnSize, btnSize).apply {
                leftMargin = gap
                topMargin = gap * 2
            }
        )

        overlay.addView(
            dpadGrid,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.START
            ).apply {
                setMargins(dp(20), dp(16), dp(16), dp(20))
            }
        )

        // Bottom-right Action Cluster (PRI=Left Click, SEC=Right Click, JUMP=32 Space, INV=69 E)
        val rightCluster = FrameLayout(this)
        rightCluster.addView(
            createHoldMouseButton("PRI", button = 0),
            FrameLayout.LayoutParams(dp(56), btnSize).apply {
                leftMargin = 0
                topMargin = gap
            }
        )
        rightCluster.addView(
            createHoldMouseButton("SEC", button = 1),
            FrameLayout.LayoutParams(dp(56), btnSize).apply {
                leftMargin = dp(62)
                topMargin = 0
            }
        )
        rightCluster.addView(
            createHoldKeyButton("JUMP", 32),
            FrameLayout.LayoutParams(dp(56), btnSize).apply {
                leftMargin = dp(62)
                topMargin = gap * 2
            }
        )
        rightCluster.addView(
            createHoldKeyButton("INV", 69),
            FrameLayout.LayoutParams(dp(56), btnSize).apply {
                leftMargin = dp(124)
                topMargin = gap
            }
        )

        overlay.addView(
            rightCluster,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.END
            ).apply {
                setMargins(dp(16), dp(16), dp(22), dp(20))
            }
        )

        return overlay
    }

    private fun createHoldKeyButton(label: String, glfwKey: Int): TextView {
        val inactiveBg = createPadButtonDrawable(active = false)
        val activeBg = createPadButtonDrawable(active = true)
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = inactiveBg
            setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        if (background !== activeBg) background = activeBg
                        writeInputEvent(type = 3, p1 = glfwKey, p2 = 0, p3 = 1, f1 = 0f, f2 = 0f)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (background !== inactiveBg) background = inactiveBg
                        writeInputEvent(type = 3, p1 = glfwKey, p2 = 0, p3 = 0, f1 = 0f, f2 = 0f)
                    }
                }
                true
            }
        }
    }

    private fun createHoldMouseButton(label: String, button: Int): TextView {
        val inactiveBg = createPadButtonDrawable(active = false)
        val activeBg = createPadButtonDrawable(active = true)
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.DEFAULT_BOLD
            background = inactiveBg
            setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        if (background !== activeBg) background = activeBg
                        writeInputEvent(type = 2, p1 = button, p2 = 1, p3 = 0, f1 = virtualLookX, f2 = virtualLookY)
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (background !== inactiveBg) background = inactiveBg
                        writeInputEvent(type = 2, p1 = button, p2 = 0, p3 = 0, f1 = virtualLookX, f2 = virtualLookY)
                    }
                }
                true
            }
        }
    }

    private fun createPadButtonDrawable(active: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            setColor(if (active) Color.argb(190, 56, 239, 125) else Color.argb(135, 18, 24, 32))
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), if (active) Color.WHITE else Color.argb(110, 255, 255, 255))
        }
    }

    private fun tapGlfwKey(glfwKey: Int) {
        writeInputEvent(type = 3, p1 = glfwKey, p2 = 0, p3 = 1, f1 = 0f, f2 = 0f)
        writeInputEvent(type = 3, p1 = glfwKey, p2 = 0, p3 = 0, f1 = 0f, f2 = 0f)
    }

    private fun isCursorGrabbed(): Boolean {
        val buf = inputMmap ?: return false
        return try {
            buf.getInt(8) == 1
        } catch (_: Throwable) {
            false
        }
    }

    private fun handleSurfaceTouchEvent(event: MotionEvent) {
        val rawX = event.x
        val rawY = event.y
        if (isCursorGrabbed()) {
            // In-game 3D camera look mode: relative delta rotation without cursor jumping
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    lastTouchX = rawX
                    lastTouchY = rawY
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (rawX - lastTouchX) * 1.35f
                    val dy = (rawY - lastTouchY) * 1.35f
                    lastTouchX = rawX
                    lastTouchY = rawY
                    virtualLookX += dx
                    virtualLookY += dy
                    writeInputEvent(type = 1, p1 = 0, p2 = 0, p3 = 0, f1 = virtualLookX, f2 = virtualLookY)
                }
            }
        } else {
            // GUI / Menu cursor mode: scale screen touch coordinates to match internal surface resolution
            val viewW = surfaceHostView?.width?.takeIf { it > 0 } ?: 1
            val viewH = surfaceHostView?.height?.takeIf { it > 0 } ?: 1
            val targetW = when {
                currentSurfaceWidth > 0 -> currentSurfaceWidth
                targetResolutionWidth > 0 -> targetResolutionWidth
                else -> viewW
            }
            val targetH = when {
                currentSurfaceHeight > 0 -> currentSurfaceHeight
                targetResolutionHeight > 0 -> targetResolutionHeight
                else -> viewH
            }
            val scaleX = targetW.toFloat() / viewW.toFloat()
            val scaleY = targetH.toFloat() / viewH.toFloat()
            val x = rawX * scaleX
            val y = rawY * scaleY

            virtualLookX = x
            virtualLookY = y
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    writeInputEvent(type = 1, p1 = 0, p2 = 0, p3 = 0, f1 = x, f2 = y)
                    writeInputEvent(type = 2, p1 = 0, p2 = 1, p3 = 0, f1 = x, f2 = y)
                }
                MotionEvent.ACTION_MOVE -> {
                    writeInputEvent(type = 1, p1 = 0, p2 = 0, p3 = 0, f1 = x, f2 = y)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    writeInputEvent(type = 2, p1 = 0, p2 = 0, p3 = 0, f1 = x, f2 = y)
                }
            }
        }
    }

    private fun writeInputEvent(type: Int, p1: Int, p2: Int, p3: Int, f1: Float, f2: Float) {
        val buf = inputMmap ?: return
        synchronized(inputLock) {
            try {
                val writeIdx = buf.getInt(0)
                val slotOffset = 64 + (writeIdx and 31) * 24
                buf.putInt(slotOffset, type)
                buf.putInt(slotOffset + 4, p1)
                buf.putInt(slotOffset + 8, p2)
                buf.putInt(slotOffset + 12, p3)
                buf.putFloat(slotOffset + 16, f1)
                buf.putFloat(slotOffset + 20, f2)
                buf.putInt(0, writeIdx + 1)
            } catch (_: Throwable) {
            }
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
