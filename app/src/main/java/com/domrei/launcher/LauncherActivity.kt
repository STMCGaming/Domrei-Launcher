package com.domrei.launcher

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlin.math.roundToInt
import com.domrei.gameengine.DomreiGameEngine
import com.domrei.gameengine.GameEngineState
import com.domrei.gameengine.GameLaunchRequest
import com.domrei.gameengine.HyperOsDisplayOptimizer
import com.domrei.gameengine.JvmGcMode
import com.domrei.gameengine.renderer.RendererConfigSpec
import com.domrei.gameengine.renderer.RendererConfigState
import com.domrei.gameengine.renderer.RendererDescriptor
import com.domrei.gameengine.renderer.RendererPlugin
import com.domrei.gameengine.renderer.RendererType
import com.domrei.gameengine.renderer.VulkanDriverDescriptor
import com.domrei.gameengine.renderer.VulkanDriverInfo
import com.domrei.gameengine.runtime.InstalledJavaRuntime
import com.domrei.gameengine.runtime.JavaRuntimeVersion
import com.domrei.gameengine.runtime.JdkManager
import com.domrei.gameengine.runtime.RuntimeAbi
import com.domrei.launcher.minecraft.DownloadFileItem
import com.domrei.launcher.minecraft.DownloadStageStatus
import com.domrei.launcher.minecraft.FabricLoaderVersionEntry
import com.domrei.launcher.minecraft.InstallProgressSnapshot
import com.domrei.launcher.minecraft.MinecraftInstanceManager
import com.domrei.launcher.minecraft.MinecraftVersionFilter
import com.domrei.launcher.minecraft.MinecraftVersionManifest
import com.domrei.launcher.minecraft.OfficialMinecraftApi
import com.domrei.launcher.ui.theme.DomreiLauncherTheme
import com.domrei.launcher.ui.theme.LauncherColorTokens
import com.domrei.launcher.ui.theme.LauncherTheme
import com.domrei.launcher.ui.theme.colorToHsv
import com.domrei.launcher.ui.theme.formatColorHex
import com.domrei.launcher.ui.theme.hsvToColor
import com.domrei.launcher.ui.theme.parseHexColorOrNull
import com.domrei.uicomponents.DomreiBadge
import com.domrei.uicomponents.DomreiBadgeTone
import com.domrei.uicomponents.DomreiButton
import com.domrei.uicomponents.DomreiButtonVariant
import com.domrei.uicomponents.DomreiCard
import com.domrei.uicomponents.DomreiChip
import com.domrei.uicomponents.DomreiDivider
import com.domrei.uicomponents.DomreiDropdownCard
import com.domrei.uicomponents.DomreiDropdownOption
import com.domrei.uicomponents.DomreiDropdownSelector
import com.domrei.uicomponents.DomreiIconButton
import com.domrei.uicomponents.DomreiLabeledSlider
import com.domrei.uicomponents.DomreiProgressBar
import com.domrei.uicomponents.DomreiSegmentedControl
import com.domrei.uicomponents.DomreiSwitch
import com.domrei.uicomponents.DomreiSwitchRow
import com.domrei.uicomponents.DomreiTextField
import com.domrei.uicomponents.DomreiUiDefaults
import com.domrei.uicomponents.DomreiUiTheme
import com.domrei.uicomponents.LocalDomreiTapFeedback
import com.domrei.uicomponents.domreiDismissFocusOnOutsideTap
import com.domrei.uicomponents.domreiPressClickable
import com.domrei.skinview.DefaultSkin
import com.domrei.skinview.SkinAnimations
import com.domrei.skinview.SkinModel
import com.domrei.skinview.SkinUtils
import com.domrei.skinview.SkinViewer
import com.domrei.skinview.SkinViewerConfig
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield

private val PROGRESS_BAR_EXPANDED_HEIGHT = 264.dp
private val SmoothTabSwitchEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val PlayExpandEasing = CubicBezierEasing(0.19f, 1.0f, 0.28f, 1.0f)

private enum class PreLaunchStage {
    VERIFY_ACCOUNT,
    VERIFY_FILES,
    PREPARE_RUNTIME,
    PREPARE_RENDERER,
    BUILD_SPEC,
}

private data class EngineStageDisplay(
    val title: String,
    val detail: String,
)

private fun formatEngineStageDisplay(
    context: Context,
    state: GameEngineState,
    runtimeLabel: String,
    rendererLabel: String,
    instanceName: String,
    rawStage: String,
): EngineStageDisplay {
    val cleanStage = rawStage.trim()
    val isDownloading = cleanStage.startsWith("Downloading", ignoreCase = true)
    val isExtracting = cleanStage.startsWith("Extracting", ignoreCase = true)
    return when (state) {
        GameEngineState.PREPARING_RUNTIME -> {
            val title = when {
                isDownloading -> context.getString(R.string.launch_title_downloading_format, runtimeLabel)
                isExtracting -> context.getString(R.string.launch_title_extracting_format, runtimeLabel)
                else -> context.getString(R.string.launch_title_preparing_format, runtimeLabel)
            }
            EngineStageDisplay(title = title, detail = cleanStage.ifEmpty { title })
        }
        GameEngineState.PREPARING_RENDERER -> {
            val title = when {
                isDownloading -> context.getString(R.string.launch_title_downloading_format, rendererLabel)
                isExtracting -> context.getString(R.string.launch_title_extracting_format, rendererLabel)
                else -> context.getString(R.string.launch_title_preparing_format, rendererLabel)
            }
            EngineStageDisplay(title = title, detail = cleanStage.ifEmpty { title })
        }
        GameEngineState.BUILDING_SPEC -> EngineStageDisplay(
            title = context.getString(R.string.launch_title_starting_format, instanceName),
            detail = cleanStage.ifEmpty { context.getString(R.string.launch_detail_building_config) },
        )
        else -> EngineStageDisplay(
            title = context.getString(R.string.launch_title_starting_format, instanceName),
            detail = cleanStage,
        )
    }
}

private fun buildPreLaunchSnapshot(
    context: Context,
    includeAccountVerify: Boolean,
    accountLabel: String,
    instanceFilesLabel: String,
    runtimeLabel: String,
    rendererLabel: String,
    activeStage: PreLaunchStage,
    stageProgress: Float,
    overallProgress: Float,
    statusTitle: String,
    statusSubtitle: String? = null,
    currentDetail: String,
    downloadedMb: Float = 0f,
    totalMb: Float = 0f,
    speedMbPerSec: Float = 0f,
    hasTransferMetrics: Boolean = false,
    errorMessage: String? = null,
): InstallProgressSnapshot {
    val activeOrder = activeStage.ordinal
    val hasError = !errorMessage.isNullOrBlank()
    fun statusFor(stage: PreLaunchStage): DownloadStageStatus = when {
        hasError && stage == activeStage -> DownloadStageStatus.ERROR
        stage.ordinal < activeOrder -> DownloadStageStatus.DONE
        stage == activeStage -> DownloadStageStatus.DOWNLOADING
        else -> DownloadStageStatus.WAITING
    }
    fun progressFor(stage: PreLaunchStage): Float = when {
        stage.ordinal < activeOrder -> 1f
        stage == activeStage -> stageProgress.coerceIn(0f, 1f)
        else -> 0f
    }
    val items = buildList {
        if (includeAccountVerify) {
            add(
                DownloadFileItem(
                    fileName = accountLabel,
                    sizeMb = 1f,
                    progress = progressFor(PreLaunchStage.VERIFY_ACCOUNT),
                    status = statusFor(PreLaunchStage.VERIFY_ACCOUNT),
                ),
            )
        }
        add(
            DownloadFileItem(
                fileName = instanceFilesLabel,
                sizeMb = 25f,
                progress = progressFor(PreLaunchStage.VERIFY_FILES),
                status = statusFor(PreLaunchStage.VERIFY_FILES),
            ),
        )
        add(
            DownloadFileItem(
                fileName = context.getString(R.string.launch_step_prepare_runtime, runtimeLabel),
                sizeMb = 19f,
                progress = progressFor(PreLaunchStage.PREPARE_RUNTIME),
                status = statusFor(PreLaunchStage.PREPARE_RUNTIME),
            ),
        )
        add(
            DownloadFileItem(
                fileName = context.getString(R.string.launch_step_prepare_renderer, rendererLabel),
                sizeMb = 6f,
                progress = progressFor(PreLaunchStage.PREPARE_RENDERER),
                status = statusFor(PreLaunchStage.PREPARE_RENDERER),
            ),
        )
        add(
            DownloadFileItem(
                fileName = context.getString(R.string.launch_step_build_spec),
                sizeMb = 0.5f,
                progress = progressFor(PreLaunchStage.BUILD_SPEC),
                status = statusFor(PreLaunchStage.BUILD_SPEC),
            ),
        )
    }
    return InstallProgressSnapshot(
        progress = overallProgress.coerceIn(0f, 1f),
        currentFileName = currentDetail,
        downloadedMb = downloadedMb,
        totalMb = totalMb,
        speedMbPerSec = speedMbPerSec,
        files = items,
        isComplete = !hasError && overallProgress >= 0.999f,
        errorMessage = errorMessage,
        statusTitle = statusTitle,
        statusSubtitle = statusSubtitle,
        hasTransferMetrics = hasTransferMetrics,
    )
}

private fun buildRuntimeDownloadSnapshot(
    context: Context,
    runtime: JavaRuntimeVersion,
    fraction: Float,
    stage: String,
    downloadedMb: Float = 0f,
    totalMb: Float = 0f,
    speedMbPerSec: Float = 0f,
    errorMessage: String? = null,
): InstallProgressSnapshot {
    val clamped = fraction.coerceIn(0f, 1f)
    val hasError = !errorMessage.isNullOrBlank()
    val isComplete = !hasError && clamped >= 0.999f

    val activeStageIndex = when {
        clamped >= 0.72f -> 2
        clamped >= 0.45f -> 1
        else -> 0
    }
    fun statusFor(idx: Int): DownloadStageStatus = when {
        hasError && idx == activeStageIndex -> DownloadStageStatus.ERROR
        isComplete || idx < activeStageIndex -> DownloadStageStatus.DONE
        idx == activeStageIndex -> DownloadStageStatus.DOWNLOADING
        else -> DownloadStageStatus.WAITING
    }
    fun progressFor(idx: Int): Float = when {
        isComplete || idx < activeStageIndex -> 1f
        idx == activeStageIndex -> when (idx) {
            0 -> ((clamped - 0.03f) / 0.42f).coerceIn(0f, 1f)
            1 -> ((clamped - 0.45f) / 0.25f).coerceIn(0f, 1f)
            else -> ((clamped - 0.72f) / 0.28f).coerceIn(0f, 1f)
        }
        else -> 0f
    }

    val title = when {
        isComplete -> context.getString(R.string.install_complete_format, runtime.displayName)
        clamped >= 0.72f && stage.startsWith("Extracting", ignoreCase = true) ->
            context.getString(R.string.launch_title_extracting_format, runtime.displayName)
        clamped >= 0.72f ->
            context.getString(R.string.launch_title_preparing_format, runtime.displayName)
        else -> context.getString(R.string.launch_title_downloading_format, runtime.displayName)
    }

    val hasTransfer = !isComplete && !hasError && activeStageIndex < 2 && totalMb > 0f
    val subtitle = when {
        hasTransfer -> context.getString(
            R.string.download_speed_format,
            String.format(Locale.US, "%.1f", downloadedMb.coerceIn(0f, totalMb)),
            String.format(Locale.US, "%.1f", totalMb),
            String.format(Locale.US, "%.1f", speedMbPerSec.coerceAtLeast(0f)),
        )
        stage.isNotBlank() && stage != title -> stage
        else -> runtime.supportedMinecraftRange
    }

    val items = listOf(
        DownloadFileItem(
            fileName = context.getString(R.string.runtime_step_universal),
            sizeMb = 0f,
            progress = progressFor(0),
            status = statusFor(0),
        ),
        DownloadFileItem(
            fileName = context.getString(R.string.runtime_step_binaries),
            sizeMb = 0f,
            progress = progressFor(1),
            status = statusFor(1),
        ),
        DownloadFileItem(
            fileName = context.getString(R.string.runtime_step_extract),
            sizeMb = 0f,
            progress = progressFor(2),
            status = statusFor(2),
        ),
    )

    return InstallProgressSnapshot(
        progress = clamped,
        currentFileName = errorMessage ?: stage,
        downloadedMb = downloadedMb,
        totalMb = totalMb,
        speedMbPerSec = speedMbPerSec,
        files = items,
        isComplete = isComplete,
        errorMessage = errorMessage,
        statusTitle = title,
        statusSubtitle = subtitle,
        hasTransferMetrics = hasTransfer,
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Shared directional slide + crossfade transition for smooth tab-to-tab and category-to-category switches.
 */
private fun smoothDirectionalSwitchSpec(
    horizontal: Boolean,
    forward: Boolean,
): ContentTransform {
    val enterFade = fadeIn(
        animationSpec = tween(durationMillis = 250, delayMillis = 35, easing = SmoothTabSwitchEasing),
    )
    val exitFade = fadeOut(
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
    )
    val enterSlideSpec = tween<IntOffset>(durationMillis = 290, easing = SmoothTabSwitchEasing)
    val exitSlideSpec = tween<IntOffset>(durationMillis = 240, easing = SmoothTabSwitchEasing)

    val enter = if (horizontal) {
        enterFade + slideInHorizontally(enterSlideSpec) { fullWidth -> if (forward) fullWidth / 7 else -fullWidth / 7 }
    } else {
        enterFade + slideInVertically(enterSlideSpec) { fullHeight -> if (forward) fullHeight / 10 else -fullHeight / 10 }
    }
    val exit = if (horizontal) {
        exitFade + slideOutHorizontally(exitSlideSpec) { fullWidth -> if (forward) -fullWidth / 9 else fullWidth / 9 }
    } else {
        exitFade + slideOutVertically(exitSlideSpec) { fullHeight -> if (forward) -fullHeight / 12 else fullHeight / 12 }
    }
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        sizeTransform = SizeTransform(clip = true),
    )
}

/**
 * Keeps tab/category pages warm in composition and drives tab switches purely via GPU-accelerated
 * `graphicsLayer` transforms and opacity fades so switching tabs never freezes to recreate views.
 *
 * Non-selected pages are warmed one-per-frame right after the panel opens.
 */
@Composable
private fun <T : Enum<T>> WarmDirectionalPageHost(
    pages: List<T>,
    selectedPage: T,
    horizontal: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (page: T, isActive: Boolean) -> Unit,
) {
    var activePage by remember { mutableStateOf(selectedPage) }
    var outgoingPage by remember { mutableStateOf<T?>(null) }
    var transitionForward by remember { mutableStateOf(true) }
    val progress = remember { Animatable(1f) }
    var warmedPages by remember { mutableStateOf(setOf(selectedPage)) }

    // Pre-mount remaining pages one-per-frame right after initial panel open finishes.
    LaunchedEffect(pages) {
        if (warmedPages.size < pages.size) {
            delay(280L)
            pages.forEach { candidate ->
                if (candidate !in warmedPages) {
                    warmedPages = warmedPages + candidate
                    yield()
                }
            }
        }
    }

    LaunchedEffect(selectedPage) {
        if (selectedPage !in warmedPages) {
            warmedPages = warmedPages + selectedPage
        }
        if (selectedPage != activePage) {
            outgoingPage = activePage
            transitionForward = selectedPage.ordinal >= activePage.ordinal
            activePage = selectedPage
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 250, easing = SmoothTabSwitchEasing),
            )
            outgoingPage = null
        }
    }

    Box(modifier = modifier.clipToBounds()) {
        pages.forEach { page ->
            if (page in warmedPages || page == selectedPage || page == outgoingPage) {
                val isSelected = page == selectedPage
                val zOrder = when {
                    page == activePage -> 2f
                    page == outgoingPage -> 1f
                    else -> 0f
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(zOrder)
                        .focusProperties { canFocus = isSelected }
                        .then(if (!isSelected) Modifier.clearAndSetSemantics {} else Modifier)
                        .pointerInput(isSelected) {
                            if (!isSelected) {
                                awaitPointerEventScope {
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                        }
                        .graphicsLayer {
                            val p = progress.value
                            val isIncoming = page == activePage
                            val isOutgoing = page == outgoingPage && p < 1f
                            when {
                                isIncoming && outgoingPage == null -> {
                                    alpha = 1f
                                    translationX = 0f
                                    translationY = 0f
                                }
                                isIncoming -> {
                                    alpha = ((p - 0.10f) / 0.90f).coerceIn(0f, 1f)
                                    val slideFraction = 1f - p
                                    if (horizontal) {
                                        translationX = (if (transitionForward) 1f else -1f) * (size.width / 8f) * slideFraction
                                        translationY = 0f
                                    } else {
                                        translationY = (if (transitionForward) 1f else -1f) * (size.height / 11f) * slideFraction
                                        translationX = 0f
                                    }
                                }
                                isOutgoing -> {
                                    alpha = (1f - (p / 0.72f)).coerceIn(0f, 1f)
                                    if (horizontal) {
                                        translationX = (if (transitionForward) -1f else 1f) * (size.width / 10f) * p
                                        translationY = 0f
                                    } else {
                                        translationY = (if (transitionForward) -1f else 1f) * (size.height / 13f) * p
                                        translationX = 0f
                                    }
                                }
                                else -> {
                                    alpha = 0f
                                    translationX = 0f
                                    translationY = 0f
                                }
                            }
                        },
                ) {
                    content(page, isSelected)
                }
            }
        }
    }
}

@Composable
private fun rememberAccountSkinState(
    account: LauncherAccount?,
    skinRefreshKey: Int,
): Bitmap? {
    val context = LocalContext.current
    var skin by remember(account?.id, account?.uuid, skinRefreshKey) {
        mutableStateOf(AccountSkinManager.getCachedSkin(account))
    }
    LaunchedEffect(account?.id, account?.uuid, skinRefreshKey) {
        val loaded = AccountSkinManager.loadSkinAsync(context, account)
        if (skin !== loaded) skin = loaded
    }
    return skin
}

@Composable
private fun rememberAccountCapeState(
    account: LauncherAccount?,
    skinRefreshKey: Int,
): Bitmap? {
    val context = LocalContext.current
    var cape by remember(account?.id, account?.uuid, skinRefreshKey) {
        mutableStateOf(AccountSkinManager.getCachedCape(account))
    }
    LaunchedEffect(account?.id, account?.uuid, skinRefreshKey) {
        if (AccountSkinManager.isMicrosoftAccount(account)) {
            val loaded = AccountSkinManager.loadCapeAsync(context, account)
            if (cape !== loaded) cape = loaded
        } else if (cape != null) {
            cape = null
        }
    }
    return cape
}

@Composable
private fun rememberAccountSkinHeadState(
    account: LauncherAccount?,
    skinRefreshKey: Int,
): ImageBitmap? {
    val context = LocalContext.current
    var head by remember(account?.id, account?.uuid, skinRefreshKey) {
        mutableStateOf(AccountSkinManager.getCachedSkinHead(account))
    }
    LaunchedEffect(account?.id, account?.uuid, skinRefreshKey) {
        val loaded = AccountSkinManager.loadSkinHeadAsync(context, account)
        if (head !== loaded) head = loaded
    }
    return head
}

/**
 * Default no-account skin: desaturated classic default skin, served from cache when preloaded
 * and otherwise loaded on `Dispatchers.IO`.
 */
@Composable
private fun rememberNoAccountSkin(): Bitmap {
    val context = LocalContext.current
    var skin by remember(context) {
        mutableStateOf(AccountSkinManager.getCachedNoAccountSkin() ?: DefaultSkin.createPlaceholder())
    }
    LaunchedEffect(context) {
        if (AccountSkinManager.getCachedNoAccountSkin() == null) {
            skin = AccountSkinManager.loadNoAccountSkinAsync(context)
        }
    }
    return skin
}

@Composable
private fun rememberWardrobeCapePreviewState(capeUrl: String): ImageBitmap? {
    var preview by remember(capeUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(capeUrl) {
        preview = AccountSkinManager.loadCapeOptionAsync(capeUrl)?.second
    }
    return preview
}

@Composable
private fun rememberLabySkinBitmapState(item: LabySkinHistoryItem): Bitmap? {
    var bitmap by remember(item.id) {
        mutableStateOf(LabySkinApi.getCachedSkinBitmap(item.id))
    }
    LaunchedEffect(item.id) {
        if (bitmap == null) {
            bitmap = LabySkinApi.loadSkinBitmapAsync(item)
        }
    }
    return bitmap
}

class LauncherActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureFullScreenWithCutout()
        // Pre-warm SharedPreferences XML files off the main thread in parallel with Compose startup.
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                getSharedPreferences("domrei_java_preferences", MODE_PRIVATE)
                getSharedPreferences("domrei_accounts", MODE_PRIVATE)
                getSharedPreferences("domrei_appearance_preferences", MODE_PRIVATE)
            }
        }
        HyperOsDisplayOptimizer.applyPreferredRefreshRate(
            this,
            DisplayPreferences(this).loadRequestMaxRefreshRate(),
        )

        setContent {
            DomreiLauncherTheme {
                LauncherScreen()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        HyperOsDisplayOptimizer.applyPreferredRefreshRate(
            this,
            DisplayPreferences(this).loadRequestMaxRefreshRate(),
        )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    private fun configureFullScreenWithCutout() {
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }

        hideSystemBars()
    }

    private fun hideSystemBars() {
        val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInMultiWindowMode) {
            windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
            return
        }
        windowInsetsController.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
    }
}

/**
 * Navigation rail destinations using custom vector icons and string resources.
 * When no destination is selected (`null`), the launcher is on the default Home Screen.
 */
enum class LauncherDestination(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
) {
    INSTANCES(R.string.nav_instances, R.drawable.ic_instances),
    ACCOUNT(R.string.nav_account, R.drawable.ic_account),
    SETTINGS(R.string.nav_settings, R.drawable.ic_settings),
}

data class LauncherInstance(
    val id: String,
    val name: String,
    val mcVersion: String,
    val loaderType: InstanceLoaderType = InstanceLoaderType.VANILLA,
    val loaderVersion: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val versionJsonPath: String = "",
    val clientJarPath: String = "",
    val assetIndexId: String = "",
    val mainClass: String = "",
) {
    @get:DrawableRes
    val iconRes: Int
        get() = loaderType.iconRes
}

enum class InstanceLoaderType(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
    val enabled: Boolean,
    val keepOriginalIconColor: Boolean = false,
) {
    VANILLA(R.string.instance_type_vanilla, R.drawable.ic_instances, true),
    FABRIC(R.string.instance_type_fabric, R.drawable.ic_fabric, true, keepOriginalIconColor = true),
    OTHER(R.string.instance_type_other_not_yet, R.drawable.ic_settings, false),
}

/**
 * Renders a loader/instance icon while keeping multi-color official logos (such as Fabric)
 * completely untinted so their original colors are never modified.
 */
@Composable
private fun InstanceLoaderIcon(
    loaderType: InstanceLoaderType,
    contentDescription: String?,
    defaultTint: Color,
    modifier: Modifier = Modifier,
) {
    val painter = painterResource(id = loaderType.iconRes)
    if (loaderType.keepOriginalIconColor) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    } else {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = defaultTint,
            modifier = modifier,
        )
    }
}

sealed interface AddInstanceStep {
    val stepIndex: Int

    data object SelectType : AddInstanceStep {
        override val stepIndex: Int = 0
    }

    data class SelectMinecraftVersion(
        val loaderType: InstanceLoaderType,
    ) : AddInstanceStep {
        override val stepIndex: Int = 1
    }

    data class SelectLoaderVersion(
        val loaderType: InstanceLoaderType,
        val mcVersion: String,
    ) : AddInstanceStep {
        override val stepIndex: Int = 2
    }

    data class EnterInstanceName(
        val loaderType: InstanceLoaderType,
        val mcVersion: String,
        val loaderVersion: String?,
    ) : AddInstanceStep {
        override val stepIndex: Int = 3
    }
}

data class InstanceInstallTask(
    val id: String,
    val instanceName: String,
    val loaderType: InstanceLoaderType,
    val mcVersion: String,
    val loaderVersion: String?,
    val isInstanceInstall: Boolean = true,
    val customStatusTitle: String? = null,
    val customIconRes: Int? = null,
    val customIconTint: Boolean = false,
    @StringRes val errorTitleFormatRes: Int? = null,
)

data class LauncherAccount(
    val id: String,
    val username: String,
    @StringRes val typeRes: Int = R.string.account_type_offline,
    val uuid: String? = null,
    val accessToken: String? = null,
    val msaRefreshToken: String? = null,
    val skinVariant: SkinModel = SkinModel.AUTO,
)

private data class LoadedRendererState(
    val availableRenderers: List<RendererDescriptor>,
    val selectedRenderer: RendererDescriptor,
    val configSpec: RendererConfigSpec,
    val configState: RendererConfigState,
)

sealed interface LauncherDialog {
    data object ChooseAccountType : LauncherDialog
    data object AddOfflineAccount : LauncherDialog
    data class RenameAccount(val account: LauncherAccount) : LauncherDialog
    data class ConfirmRemoveAccount(val account: LauncherAccount) : LauncherDialog
    data class ConfirmRemoveInstance(val instance: LauncherInstance) : LauncherDialog
    data class ConfirmRemoveRuntime(val runtime: JavaRuntimeVersion) : LauncherDialog
    data class ConfirmRemovePlugin(val plugin: RendererPlugin) : LauncherDialog
    data class ConfirmRemoveVulkanDriver(val driver: VulkanDriverInfo) : LauncherDialog
    data object AddInstance : LauncherDialog
    data class PickAccentColor(val initialColor: Color) : LauncherDialog
}

/**
 * Main launcher screen opened directly without a blocking splash screen.
 */
@Composable
fun LauncherScreen(
    modifier: Modifier = Modifier,
    backgroundConfig: BackgroundConfig? = null,
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    val appearancePrefs = remember(context) { AppearancePreferences(context) }
    var currentBackground by remember(backgroundConfig) {
        mutableStateOf(
            backgroundConfig ?: if (isInPreview) {
                BackgroundConfig(source = BackgroundSource.MinecraftSunset())
            } else {
                appearancePrefs.loadBackgroundConfig()
            },
        )
    }
    var accentColor by remember {
        mutableStateOf(
            if (isInPreview) {
                LauncherColorTokens.DefaultAccent
            } else {
                appearancePrefs.loadAccentColor()
            },
        )
    }
    var isImportingBackground by remember { mutableStateOf(false) }
    var backgroundImportError by remember { mutableStateOf<String?>(null) }

    // null = Default Home Screen.
    // Tapping a button selects it; tapping the currently active button returns to the Home Screen (null).
    var currentDestination by remember { mutableStateOf<LauncherDestination?>(null) }

    // Controls the 300dp-wide Change panel opened by the "change" button left of Play
    var isChangePanelOpen by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val playLaunchExpand = remember { Animatable(0f) }
    var isPlayTransitionActive by remember { mutableStateOf(false) }
    var gameActivityStartedForTransition by remember { mutableStateOf(false) }
    var playButtonPosInRoot by remember { mutableStateOf<Offset?>(null) }
    var playButtonSizePx by remember { mutableStateOf<IntSize?>(null) }
    var launchingInstanceName by remember { mutableStateOf("") }
    val hostLifecycleOwner = remember(context) { context.findActivity() as? LifecycleOwner }
    val instanceManager = remember(context) { MinecraftInstanceManager(context) }
    val gameEngine = remember(context) { DomreiGameEngine(context) }
    val engineStatus by gameEngine.status.collectAsState()
    var availableRenderers by remember(gameEngine) {
        mutableStateOf(
            RendererType.builtInRenderers.map { RendererDescriptor.fromBuiltIn(it) },
        )
    }
    var selectedRendererDescriptor by remember {
        mutableStateOf(RendererDescriptor.fromBuiltIn(RendererType.KRYPTON_WRAPPER))
    }
    var rendererConfigSpec by remember { mutableStateOf(RendererConfigSpec()) }
    var rendererConfigState by remember { mutableStateOf(RendererConfigState()) }
    val selectedRenderer = selectedRendererDescriptor.effectiveType
    var isImportingRendererPlugin by remember { mutableStateOf(false) }
    var rendererPluginImportError by remember { mutableStateOf<String?>(null) }
    var availableVulkanDrivers by remember(gameEngine) {
        mutableStateOf(listOf(VulkanDriverDescriptor.defaultOption()))
    }
    var selectedVulkanDriverDescriptor by remember {
        mutableStateOf(VulkanDriverDescriptor.defaultOption())
    }
    var isImportingVulkanDriver by remember { mutableStateOf(false) }
    var vulkanDriverImportError by remember { mutableStateOf<String?>(null) }
    val refreshVulkanDriversAndSelection: () -> Unit = {
        if (!isInPreview) {
            coroutineScope.launch {
                val (list, selected) = withContext(Dispatchers.IO) {
                    val all = gameEngine.vulkanDriverManager.getAvailableDrivers()
                    val sel = gameEngine.vulkanDriverManager.getSelectedDriverDescriptor()
                    all to sel
                }
                availableVulkanDrivers = list
                selectedVulkanDriverDescriptor = selected
            }
        }
    }
    val refreshRenderersAndSelection: () -> Unit = {
        if (!isInPreview) {
            coroutineScope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    val all = gameEngine.rendererManager.getAvailableRenderers(forcePluginScan = true)
                    val sel = gameEngine.rendererManager.getSelectedRendererDescriptor()
                    val cfgSpec = gameEngine.rendererManager.getRendererConfigSpec(sel)
                    val cfgState = gameEngine.rendererManager.getRendererConfigState(sel)
                    LoadedRendererState(all, sel, cfgSpec, cfgState)
                }
                availableRenderers = loaded.availableRenderers
                selectedRendererDescriptor = loaded.selectedRenderer
                rendererConfigSpec = loaded.configSpec
                rendererConfigState = loaded.configState
            }
        }
    }
    DisposableEffect(hostLifecycleOwner) {
        val owner = hostLifecycleOwner ?: return@DisposableEffect onDispose {}
        var hasPausedOnce = false
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                hasPausedOnce = true
            } else if (event == Lifecycle.Event.ON_RESUME) {
                if (hasPausedOnce) {
                    refreshRenderersAndSelection()
                    refreshVulkanDriversAndSelection()
                }
                if (gameActivityStartedForTransition) {
                    gameActivityStartedForTransition = false
                    coroutineScope.launch {
                        playLaunchExpand.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 620, easing = SmoothTabSwitchEasing),
                        )
                        isPlayTransitionActive = false
                        launchingInstanceName = ""
                    }
                }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
        }
    }
    val displayPrefs = remember(context) { DisplayPreferences(context) }
    var resolutionScale by remember { mutableIntStateOf(displayPrefs.loadResolutionScale()) }
    var requestMaxRefreshRate by remember {
        mutableStateOf(displayPrefs.loadRequestMaxRefreshRate())
    }
    var useSystemVulkanDriver by remember {
        mutableStateOf(displayPrefs.loadUseSystemVulkanDriver())
    }
    val deviceAbi = remember(isInPreview) {
        if (isInPreview) RuntimeAbi.ARM64 else RuntimeAbi.detectDeviceAbi()
    }
    var useSurfaceViewRendering by remember {
        mutableStateOf(displayPrefs.loadUseSurfaceViewRendering())
    }
    var surfaceVsync by remember {
        mutableStateOf(displayPrefs.loadSurfaceVsync())
    }
    var sustainedPerformanceMode by remember {
        mutableStateOf(displayPrefs.loadSustainedPerformanceMode())
    }
    val javaPrefs = remember(context) { JavaPreferences(context) }
    var autoSelectRuntime by remember {
        mutableStateOf(
            if (isInPreview) JavaPreferences.DEFAULT_AUTO_SELECT_RUNTIME else javaPrefs.loadAutoSelectRuntime(),
        )
    }
    var selectedJavaRuntime by remember {
        mutableStateOf(
            if (isInPreview) JavaPreferences.DEFAULT_RUNTIME else javaPrefs.loadSelectedRuntime(),
        )
    }
    var jvmGcMode by remember {
        mutableStateOf(
            if (isInPreview) JavaPreferences.DEFAULT_GC_MODE else javaPrefs.loadJvmGcMode(),
        )
    }
    var memoryBounds by remember(isInPreview, deviceAbi) {
        mutableStateOf(
            JavaPreferences.computeMemoryBounds(
                totalDeviceRamMb = if (isInPreview) 8192 else JavaPreferences.FALLBACK_DEVICE_RAM_MB,
                is64Bit = JavaPreferences.is64BitAbi(deviceAbi),
            ),
        )
    }
    var hasUserEditedMemory by remember { mutableStateOf(false) }
    var hasUserSelectedRenderer by remember { mutableStateOf(false) }
    var hasUserSelectedVulkan by remember { mutableStateOf(false) }
    var allocatedMemoryMb by remember {
        mutableIntStateOf(memoryBounds.recommendedMemoryMb)
    }
    var customJvmArgs by remember {
        mutableStateOf(
            if (isInPreview) "" else javaPrefs.loadCustomJvmArgs(),
        )
    }
    var installedRuntimes by remember {
        mutableStateOf<Map<JavaRuntimeVersion, InstalledJavaRuntime?>>(emptyMap())
    }
    var downloadingRuntime by remember { mutableStateOf<JavaRuntimeVersion?>(null) }
    var runtimeDownloadProgress by remember { mutableStateOf<Float?>(null) }
    var runtimeDownloadStage by remember { mutableStateOf<String?>(null) }
    var runtimeErrorByVersion by remember { mutableStateOf<Map<JavaRuntimeVersion, String>>(emptyMap()) }
    var runtimeDownloadJob by remember { mutableStateOf<Job?>(null) }
    var isImportingRuntime by remember { mutableStateOf(false) }
    var runtimeImportError by remember { mutableStateOf<String?>(null) }
    val initialInstances = remember { instanceManager.loadInstances() }
    var instances by remember { mutableStateOf(initialInstances) }
    val initialSelectedInstanceId = remember {
        instanceManager.loadSelectedInstanceId()
            .takeIf { saved -> initialInstances.any { it.id == saved } }
            ?: initialInstances.firstOrNull()?.id.orEmpty()
    }
    var selectedInstanceId by remember { mutableStateOf(initialSelectedInstanceId) }
    var lastPersistedInstanceId by remember { mutableStateOf(initialSelectedInstanceId) }
    var lastPersistedInstances by remember { mutableStateOf(initialInstances) }
    // Remember the selected instance across app restarts off the main thread
    LaunchedEffect(selectedInstanceId) {
        if (selectedInstanceId != lastPersistedInstanceId) {
            lastPersistedInstanceId = selectedInstanceId
            withContext(Dispatchers.IO) {
                instanceManager.saveSelectedInstanceId(selectedInstanceId)
            }
        }
    }
    // Persist instance ordering across app restarts off the main thread
    LaunchedEffect(instances) {
        if (instances != lastPersistedInstances) {
            lastPersistedInstances = instances
            withContext(Dispatchers.IO) {
                instanceManager.saveInstancesOrder(instances)
            }
        }
    }

    val refreshInstalledRuntimes: suspend () -> Unit = {
        if (!isInPreview) {
            installedRuntimes = withContext(Dispatchers.IO) {
                gameEngine.jdkManager.listInstalledRuntimes(deviceAbi)
            }
        }
    }
    // Hydrate all IPC/disk-heavy engine state concurrently on Dispatchers.IO without blocking Frame 1.
    LaunchedEffect(isInPreview, deviceAbi) {
        if (!isInPreview) {
            val loaded = withContext(Dispatchers.IO) {
                val runtimesJob = async { gameEngine.jdkManager.listInstalledRuntimes(deviceAbi) }
                val renderersJob = async {
                    val all = gameEngine.rendererManager.getAvailableRenderers()
                    val sel = gameEngine.rendererManager.getSelectedRendererDescriptor()
                    val spec = gameEngine.rendererManager.getRendererConfigSpec(sel)
                    val state = gameEngine.rendererManager.getRendererConfigState(sel)
                    LoadedRendererState(all, sel, spec, state)
                }
                val vulkanJob = async {
                    val all = gameEngine.vulkanDriverManager.getAvailableDrivers()
                    val sel = gameEngine.vulkanDriverManager.getSelectedDriverDescriptor()
                    all to sel
                }
                val memoryJob = async {
                    val bounds = javaPrefs.loadMemoryBounds(deviceAbi)
                    val alloc = javaPrefs.loadMemoryAllocationMb(bounds)
                    bounds to alloc
                }
                Triple(
                    runtimesJob.await() to renderersJob.await(),
                    vulkanJob.await(),
                    memoryJob.await(),
                )
            }
            installedRuntimes = loaded.first.first
            val (renderers, selRenderer, cfgSpec, cfgState) = loaded.first.second
            availableRenderers = renderers
            if (!hasUserSelectedRenderer) {
                selectedRendererDescriptor = selRenderer
                rendererConfigSpec = cfgSpec
                rendererConfigState = cfgState
            }
            availableVulkanDrivers = loaded.second.first
            if (!hasUserSelectedVulkan) {
                selectedVulkanDriverDescriptor = loaded.second.second
            }
            memoryBounds = loaded.third.first
            if (!hasUserEditedMemory) {
                allocatedMemoryMb = loaded.third.second
            }
        }
    }
    LaunchedEffect(engineStatus.state) {
        if (engineStatus.state == GameEngineState.PREPARING_RENDERER ||
            engineStatus.state == GameEngineState.RUNNING ||
            engineStatus.state == GameEngineState.EXITED
        ) {
            refreshInstalledRuntimes()
        }
    }

    // Dynamic Island-style Install ProgressBar state (strictly for AddInstance)
    var activeInstallTask by remember { mutableStateOf<InstanceInstallTask?>(null) }
    var installSnapshot by remember { mutableStateOf<InstallProgressSnapshot?>(null) }

    // Dynamic Island-style Runtime Download ProgressBar state (Settings -> Runtime Manager)
    var activeRuntimeTask by remember { mutableStateOf<InstanceInstallTask?>(null) }
    var runtimeSnapshot by remember { mutableStateOf<InstallProgressSnapshot?>(null) }

    // Dynamic Island-style Microsoft Account Auth & Verification state
    var activeAuthTask by remember { mutableStateOf<InstanceInstallTask?>(null) }
    var authSnapshot by remember { mutableStateOf<InstallProgressSnapshot?>(null) }
    var skinRefreshKey by remember { mutableIntStateOf(0) }

    // Dynamic Island-style Game Engine ProgressBar state (PREPARING_RUNTIME / PREPARING_RENDERER / BUILDING_SPEC)
    var activeEngineTask by remember { mutableStateOf<InstanceInstallTask?>(null) }
    var engineSnapshot by remember { mutableStateOf<InstallProgressSnapshot?>(null) }
    var activeEngineLaunchJob by remember { mutableStateOf<Job?>(null) }
    var isProgressBarExpanded by remember { mutableStateOf(false) }

    val installOrReinstallRuntime: (JavaRuntimeVersion, Boolean) -> Unit = { runtime, forceReinstall ->
        if (downloadingRuntime == null && !isImportingRuntime) {
            runtimeDownloadJob?.cancel()
            runtimeImportError = null
            runtimeErrorByVersion = runtimeErrorByVersion - runtime
            val initialStage = context.getString(R.string.runtime_downloading_format, runtime.displayName)
            downloadingRuntime = runtime
            runtimeDownloadProgress = 0f
            runtimeDownloadStage = initialStage
            activeRuntimeTask = InstanceInstallTask(
                id = "runtime_${runtime.dirName}_${System.currentTimeMillis()}",
                instanceName = runtime.displayName,
                loaderType = InstanceLoaderType.VANILLA,
                mcVersion = runtime.supportedMinecraftRange,
                loaderVersion = null,
                isInstanceInstall = false,
                customStatusTitle = context.getString(R.string.launch_title_downloading_format, runtime.displayName),
                customIconRes = R.drawable.ic_java_tweak,
                customIconTint = true,
                errorTitleFormatRes = R.string.install_failed_format,
            )
            runtimeSnapshot = buildRuntimeDownloadSnapshot(
                context = context,
                runtime = runtime,
                fraction = 0f,
                stage = initialStage,
            )
            runtimeDownloadJob = coroutineScope.launch {
                try {
                    val result = gameEngine.jdkManager.ensureRuntimeInstalled(
                        version = runtime,
                        abi = deviceAbi,
                        forceReinstall = forceReinstall,
                    ) { progress ->
                        runtimeDownloadProgress = progress.progressFraction
                        runtimeDownloadStage = progress.stage
                        runtimeSnapshot = buildRuntimeDownloadSnapshot(
                            context = context,
                            runtime = runtime,
                            fraction = progress.progressFraction,
                            stage = progress.stage,
                            downloadedMb = progress.downloadedMb,
                            totalMb = progress.totalMb,
                            speedMbPerSec = progress.speedMbPerSec,
                        )
                    }
                    refreshInstalledRuntimes()
                    result.onSuccess {
                        delay(1000L)
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        val errMsg = err.message
                            ?: context.getString(R.string.runtime_downloading_format, runtime.displayName)
                        runtimeErrorByVersion = runtimeErrorByVersion + (runtime to errMsg)
                        downloadingRuntime = null
                        runtimeDownloadProgress = null
                        runtimeDownloadStage = null
                        runtimeSnapshot = buildRuntimeDownloadSnapshot(
                            context = context,
                            runtime = runtime,
                            fraction = runtimeSnapshot?.progress ?: 0f,
                            stage = errMsg,
                            errorMessage = errMsg,
                        )
                        delay(2200L)
                    }
                } finally {
                    downloadingRuntime = null
                    runtimeDownloadProgress = null
                    runtimeDownloadStage = null
                    activeRuntimeTask = null
                    runtimeSnapshot = null
                    isProgressBarExpanded = false
                    runtimeDownloadJob = null
                }
            }
        }
    }
    val cancelRuntimeDownload: () -> Unit = {
        runtimeDownloadJob?.cancel()
        runtimeDownloadJob = null
        downloadingRuntime = null
        runtimeDownloadProgress = null
        runtimeDownloadStage = null
        activeRuntimeTask = null
        runtimeSnapshot = null
        isProgressBarExpanded = false
    }
    val deleteInstalledRuntime: (JavaRuntimeVersion) -> Unit = { runtime ->
        coroutineScope.launch {
            runtimeErrorByVersion = runtimeErrorByVersion - runtime
            val removed = withContext(Dispatchers.IO) {
                gameEngine.jdkManager.deleteRuntime(runtime)
            }
            if (!removed) {
                runtimeErrorByVersion = runtimeErrorByVersion + (
                    runtime to context.getString(R.string.runtime_delete_failed)
                )
            }
            refreshInstalledRuntimes()
        }
    }

    val isEnginePreparing = engineStatus.state == GameEngineState.PREPARING_RUNTIME ||
        engineStatus.state == GameEngineState.PREPARING_RENDERER ||
        engineStatus.state == GameEngineState.BUILDING_SPEC

    val fallbackRuntimeLabel = engineStatus.activeRuntime?.displayName ?: "Internal"
    val fallbackRendererLabel = engineStatus.activeRendererDisplayName
        ?: engineStatus.activeRenderer?.displayName
        ?: selectedRendererDescriptor.displayName
    val fallbackInstanceLabel = engineStatus.activeInstanceName ?: fallbackRuntimeLabel
    val fallbackEngineDisplay = if (isEnginePreparing) {
        formatEngineStageDisplay(
            context = context,
            state = engineStatus.state,
            runtimeLabel = fallbackRuntimeLabel,
            rendererLabel = fallbackRendererLabel,
            instanceName = fallbackInstanceLabel,
            rawStage = engineStatus.stageMessage,
        )
    } else {
        null
    }

    val effectiveProgressTask: InstanceInstallTask? =
        activeInstallTask ?: activeEngineTask ?: activeRuntimeTask ?: activeAuthTask ?: if (isEnginePreparing) {
            InstanceInstallTask(
                id = "engine_${engineStatus.state.name}",
                instanceName = fallbackInstanceLabel,
                loaderType = InstanceLoaderType.VANILLA,
                mcVersion = fallbackEngineDisplay?.detail ?: engineStatus.stageMessage,
                loaderVersion = null,
                isInstanceInstall = false,
                customStatusTitle = fallbackEngineDisplay?.title,
            )
        } else {
            null
        }

    var displayedInstallTask by remember { mutableStateOf<InstanceInstallTask?>(null) }
    if (effectiveProgressTask != null) {
        displayedInstallTask = effectiveProgressTask
    }
    val effectiveSnapshot: InstallProgressSnapshot? = when {
        activeInstallTask != null -> installSnapshot
        activeEngineTask != null -> engineSnapshot
        activeRuntimeTask != null -> runtimeSnapshot
        activeAuthTask != null -> authSnapshot
        isEnginePreparing -> {
            val activeFallbackStage = when (engineStatus.state) {
                GameEngineState.BUILDING_SPEC -> PreLaunchStage.BUILD_SPEC
                GameEngineState.PREPARING_RENDERER -> PreLaunchStage.PREPARE_RENDERER
                else -> PreLaunchStage.PREPARE_RUNTIME
            }
            buildPreLaunchSnapshot(
                context = context,
                includeAccountVerify = false,
                accountLabel = "",
                instanceFilesLabel = context.getString(R.string.launch_step_verify_files, fallbackInstanceLabel),
                runtimeLabel = fallbackRuntimeLabel,
                rendererLabel = fallbackRendererLabel,
                activeStage = activeFallbackStage,
                stageProgress = engineStatus.progress.coerceIn(0f, 1f),
                overallProgress = engineStatus.progress.coerceIn(0f, 1f),
                statusTitle = fallbackEngineDisplay?.title ?: fallbackInstanceLabel,
                statusSubtitle = fallbackEngineDisplay?.detail,
                currentDetail = fallbackEngineDisplay?.detail ?: engineStatus.stageMessage,
            )
        }
        else -> null
    }

    LaunchedEffect(activeInstallTask?.id) {
        val task = activeInstallTask ?: return@LaunchedEffect
        if (!task.isInstanceInstall) return@LaunchedEffect
        installSnapshot = null
        val result = instanceManager.installInstance(
            taskId = task.id,
            instanceName = task.instanceName,
            loaderType = task.loaderType,
            mcVersion = task.mcVersion,
            loaderVersion = task.loaderVersion,
            includeAssets = true,
            onProgress = { snapshot ->
                installSnapshot = snapshot
            },
        )
        result.onSuccess { installed ->
            instances = instanceManager.loadInstances()
            selectedInstanceId = installed.id
            delay(1100L)
        }.onFailure { err ->
            if (err is CancellationException) throw err
            Log.e("LauncherScreen", "Instance install failed for ${task.mcVersion}", err)
            delay(2600L)
        }
        activeInstallTask = null
        isProgressBarExpanded = false
    }

    val accountStore = remember(context) { AccountStore(context) }
    val initialAccounts = remember { accountStore.loadAccounts() }
    var accounts by remember { mutableStateOf(initialAccounts) }
    val initialSelectedAccountId = remember {
        accountStore.loadSelectedAccountId()
            .takeIf { saved -> initialAccounts.any { it.id == saved } }
            ?: initialAccounts.firstOrNull()?.id.orEmpty()
    }
    var selectedAccountId by remember { mutableStateOf(initialSelectedAccountId) }
    var lastPersistedAccounts by remember { mutableStateOf(initialAccounts) }
    var lastPersistedAccountId by remember { mutableStateOf(initialSelectedAccountId) }
    if (!isInPreview) {
        LaunchedEffect(Unit) {
            launch(Dispatchers.IO) { LauncherPreloader.preloadNetwork() }
            launch(Dispatchers.IO) { AccountSkinManager.preloadAll(context, initialAccounts) }
        }
    }
    // Persist the account list and the current selection across app restarts off the main thread
    LaunchedEffect(accounts) {
        if (accounts != lastPersistedAccounts) {
            lastPersistedAccounts = accounts
            withContext(Dispatchers.IO) {
                accountStore.saveAccounts(accounts)
            }
        }
    }
    LaunchedEffect(selectedAccountId) {
        if (selectedAccountId != lastPersistedAccountId) {
            lastPersistedAccountId = selectedAccountId
            withContext(Dispatchers.IO) {
                accountStore.saveSelectedAccountId(selectedAccountId)
            }
        }
    }
    val selectedAccount = remember(accounts, selectedAccountId) {
        accounts.firstOrNull { it.id == selectedAccountId } ?: accounts.firstOrNull()
    }
    val wardrobeCapesByAccountId = remember { mutableStateMapOf<String, List<MinecraftCape>>() }
    val wardrobeSkinUrlsByAccountId = remember { mutableStateMapOf<String, String>() }
    val wardrobeLabySkinsByAccountId = remember { mutableStateMapOf<String, List<LabySkinHistoryItem>>() }
    val wardrobeSkinHistoryErrorsByAccountId = remember { mutableStateMapOf<String, String?>() }
    var wardrobeLoadingAccountId by remember { mutableStateOf<String?>(null) }
    var wardrobeSkinsLoadingAccountId by remember { mutableStateOf<String?>(null) }
    var wardrobeBusyAccountId by remember { mutableStateOf<String?>(null) }
    var wardrobeErrorMessage by remember { mutableStateOf<String?>(null) }
    var wardrobeUploadTargetAccountId by remember { mutableStateOf<String?>(null) }

    // Auto-sync official Minecraft skin in background for Microsoft accounts if not already cached
    LaunchedEffect(selectedAccount?.id) {
        val acc = selectedAccount ?: return@LaunchedEffect
        if (AccountSkinManager.isMicrosoftAccount(acc) && (!AccountSkinManager.hasSkin(context, acc) || !AccountSkinManager.hasCapeChecked(context, acc))) {
            AccountSkinManager.syncAccountSkin(context, acc)
            skinRefreshKey++
        }
    }
    LaunchedEffect(accounts) {
        val anySynced = withContext(Dispatchers.IO) {
            var synced = false
            accounts.forEach { acc ->
                if (AccountSkinManager.isMicrosoftAccount(acc) && (!AccountSkinManager.hasSkin(context, acc) || !AccountSkinManager.hasCapeChecked(context, acc))) {
                    AccountSkinManager.syncAccountSkin(context, acc)
                    synced = true
                }
            }
            synced
        }
        if (anySynced) {
            skinRefreshKey++
        }
    }
    val defaultPlayerName = stringResource(R.string.default_player_name)
    val activeUsername = selectedAccount?.username ?: ""
    val launchUsername = selectedAccount?.username ?: defaultPlayerName

    // Full-screen dialog state (Rename Account, Add Account, Add Instance, or any dialog like them)
    var activeDialog by remember { mutableStateOf<LauncherDialog?>(null) }
    // Remember last non-null dialog so exit animation can play smoothly without disappearing on frame 1
    var displayedDialog by remember { mutableStateOf<LauncherDialog?>(null) }
    if (activeDialog != null) {
        displayedDialog = activeDialog
    }
    var dialogInputText by remember { mutableStateOf("") }
    var isMicrosoftLoginOpen by remember { mutableStateOf(false) }

    // Smoothly animate full-screen blur radius when any dialog opens or closes
    val dialogBlurRadius by animateDpAsState(
        targetValue = if (activeDialog != null) 20.dp else 0.dp,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "dialogBlurRadius",
    )

    // Shared animation clock so the real-time Gaussian-blurred rail backdrop matches the live background.
    // Freeze it while a dialog is open: everything behind the dialog is blurred anyway, so this avoids
    // redrawing the background + re-recording the blurred backdrop every frame during dialog animation.
    // Static sources (image / solid color) never advance the clock at all — no needless invalidations.
    val animSpeed = when {
        activeDialog != null -> 0f
        else -> when (val source = currentBackground.source) {
            is BackgroundSource.MinecraftSunset -> source.animationSpeed
            is BackgroundSource.Gif, is BackgroundSource.Video -> 1f
            else -> 0f
        }
    }
    val sharedTimeSeconds = rememberBackgroundTimeState(animSpeed)

    val importSelectedMedia: (Uri?) -> Unit = { pickedUri ->
        if (pickedUri != null) {
            coroutineScope.launch {
                isImportingBackground = true
                backgroundImportError = null
                appearancePrefs.importCustomBackground(pickedUri)
                    .onSuccess { newSource ->
                        val updated = currentBackground.copy(source = newSource)
                        currentBackground = updated
                        appearancePrefs.saveBackgroundConfig(updated)
                    }
                    .onFailure { err ->
                        backgroundImportError = err.message ?: context.getString(R.string.settings_bg_import_failed)
                    }
                isImportingBackground = false
            }
        }
    }

    val mediaPickerLauncher = if (!isInPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri -> importSelectedMedia(uri) }
    } else {
        null
    }
    val launchMediaPicker: () -> Unit = {
        mediaPickerLauncher?.launch(arrayOf("image/*", "video/*"))
    }

    val importSelectedRuntime: (Uri?) -> Unit = { pickedUri ->
        if (pickedUri != null && downloadingRuntime == null && !isImportingRuntime) {
            coroutineScope.launch {
                isImportingRuntime = true
                runtimeImportError = null
                javaPrefs.importRuntimeUri(
                    sourceUri = pickedUri,
                    jdkManager = gameEngine.jdkManager,
                    abi = deviceAbi,
                ).onSuccess { imported ->
                    runtimeErrorByVersion = runtimeErrorByVersion - imported.version
                    if (!autoSelectRuntime) {
                        selectedJavaRuntime = imported.version
                        javaPrefs.saveSelectedRuntime(imported.version)
                    }
                    refreshInstalledRuntimes()
                    Toast.makeText(
                        context,
                        context.getString(R.string.runtime_import_success_format, imported.version.displayName),
                        Toast.LENGTH_SHORT,
                    ).show()
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    runtimeImportError = err.message ?: context.getString(R.string.runtime_import_failed)
                }
                isImportingRuntime = false
            }
        }
    }
    val runtimePickerLauncher = if (!isInPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri -> importSelectedRuntime(uri) }
    } else {
        null
    }
    val launchRuntimePicker: () -> Unit = {
        runtimePickerLauncher?.launch(
            arrayOf(
                "application/x-xz",
                "application/x-tar",
                "application/gzip",
                "application/x-gzip",
                "application/zip",
                "application/octet-stream",
                "*/*",
            ),
        )
    }

    val importSelectedRendererPlugin: (Uri?) -> Unit = { pickedUri ->
        if (pickedUri != null && !isImportingRendererPlugin) {
            coroutineScope.launch {
                isImportingRendererPlugin = true
                rendererPluginImportError = null
                displayPrefs.importPluginUri(
                    sourceUri = pickedUri,
                    rendererManager = gameEngine.rendererManager,
                ).onSuccess { imported ->
                    val loaded = withContext(Dispatchers.IO) {
                        val all = gameEngine.rendererManager.getAvailableRenderers(forcePluginScan = true)
                        val sel = gameEngine.rendererManager.getSelectedRendererDescriptor()
                        val cfgSpec = gameEngine.rendererManager.getRendererConfigSpec(sel)
                        val cfgState = gameEngine.rendererManager.getRendererConfigState(sel)
                        LoadedRendererState(all, sel, cfgSpec, cfgState)
                    }
                    availableRenderers = loaded.availableRenderers
                    selectedRendererDescriptor = loaded.selectedRenderer
                    rendererConfigSpec = loaded.configSpec
                    rendererConfigState = loaded.configState
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_renderer_import_success_format, imported.displayName),
                        Toast.LENGTH_SHORT,
                    ).show()
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    rendererPluginImportError = err.message ?: context.getString(R.string.settings_renderer_import_failed)
                }
                isImportingRendererPlugin = false
            }
        }
    }
    val rendererPluginPickerLauncher = if (!isInPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri -> importSelectedRendererPlugin(uri) }
    } else {
        null
    }
    val launchRendererPluginPicker: () -> Unit = {
        rendererPluginPickerLauncher?.launch(
            arrayOf(
                "application/zip",
                "application/vnd.android.package-archive",
                "application/octet-stream",
                "*/*",
            ),
        )
    }

    val importSelectedVulkanDriver: (Uri?) -> Unit = { pickedUri ->
        if (pickedUri != null && !isImportingVulkanDriver) {
            coroutineScope.launch {
                isImportingVulkanDriver = true
                vulkanDriverImportError = null
                displayPrefs.importVulkanDriverUri(
                    sourceUri = pickedUri,
                    vulkanDriverManager = gameEngine.vulkanDriverManager,
                ).onSuccess { imported ->
                    val (list, selected) = withContext(Dispatchers.IO) {
                        val all = gameEngine.vulkanDriverManager.getAvailableDrivers()
                        val sel = gameEngine.vulkanDriverManager.getSelectedDriverDescriptor()
                        all to sel
                    }
                    availableVulkanDrivers = list
                    selectedVulkanDriverDescriptor = selected
                    Toast.makeText(
                        context,
                        context.getString(R.string.settings_vulkan_driver_import_success_format, imported.displayName),
                        Toast.LENGTH_SHORT,
                    ).show()
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    vulkanDriverImportError = err.message ?: context.getString(R.string.settings_vulkan_driver_import_failed)
                }
                isImportingVulkanDriver = false
            }
        }
    }
    val vulkanDriverPickerLauncher = if (!isInPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri -> importSelectedVulkanDriver(uri) }
    } else {
        null
    }
    val launchVulkanDriverPicker: () -> Unit = {
        vulkanDriverPickerLauncher?.launch(
            arrayOf(
                "application/zip",
                "application/x-zip-compressed",
                "application/octet-stream",
                "*/*",
            ),
        )
    }

    suspend fun <T> runWithValidMojangSession(
        initialAccount: LauncherAccount,
        block: suspend (LauncherAccount, String) -> Result<T>,
    ): Result<Pair<LauncherAccount, T>> {
        var workingAccount = accounts.firstOrNull { it.id == initialAccount.id } ?: initialAccount
        var token = workingAccount.accessToken?.takeIf { it.isNotBlank() }

        suspend fun refreshTokens(target: LauncherAccount): LauncherAccount {
            val refreshToken = target.msaRefreshToken?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException(context.getString(R.string.microsoft_refresh_missing_token))
            val authResult = MicrosoftAuthenticator.refreshAccount(refreshToken).getOrThrow()
            val refreshed = target.copy(
                username = authResult.username,
                uuid = authResult.uuid,
                accessToken = authResult.accessToken,
                msaRefreshToken = authResult.refreshToken ?: target.msaRefreshToken,
            )
            wardrobeCapesByAccountId[refreshed.id] = authResult.capes
            authResult.skinUrl?.let { wardrobeSkinUrlsByAccountId[refreshed.id] = it }
            val nextAccounts = accounts.map { if (it.id == refreshed.id) refreshed else it }
            accounts = nextAccounts
            accountStore.saveAccounts(nextAccounts)
            return refreshed
        }

        if (token == null) {
            workingAccount = runCatching { refreshTokens(workingAccount) }
                .getOrElse { return Result.failure(it) }
            token = workingAccount.accessToken.orEmpty()
        }

        val firstAttempt = block(workingAccount, token)
        if (firstAttempt.isSuccess) {
            return Result.success(workingAccount to firstAttempt.getOrThrow())
        }
        val firstErr = firstAttempt.exceptionOrNull()
        if (firstErr is MojangUnauthorizedException && !workingAccount.msaRefreshToken.isNullOrBlank()) {
            workingAccount = runCatching { refreshTokens(workingAccount) }
                .getOrElse { return Result.failure(it) }
            val retryToken = workingAccount.accessToken.orEmpty()
            return block(workingAccount, retryToken).map { workingAccount to it }
        }
        return Result.failure(firstErr ?: IllegalStateException("Mojang API request failed"))
    }

    val loadWardrobeProfile: (LauncherAccount) -> Unit = { account ->
        if (wardrobeLoadingAccountId != account.id && wardrobeBusyAccountId != account.id) {
            coroutineScope.launch {
                wardrobeLoadingAccountId = account.id
                wardrobeErrorMessage = null
                runWithValidMojangSession(account) { _, token ->
                    MicrosoftAuthenticator.getMinecraftProfile(token)
                }.onSuccess { (latestAcc, profile) ->
                    wardrobeCapesByAccountId[latestAcc.id] = profile.capes
                    profile.skinUrl?.let { url ->
                        wardrobeSkinUrlsByAccountId[latestAcc.id] = url
                        val downloaded = AccountSkinManager.downloadAndSaveSkin(context, profile.uuid, url)
                        if (downloaded != null) {
                            AccountSkinManager.saveSkinBitmap(context, latestAcc, downloaded)
                        }
                    }
                    if (profile.capeUrl != null) {
                        val capeLoaded = AccountSkinManager.loadCapeOptionAsync(profile.capeUrl)
                        if (capeLoaded != null) {
                            AccountSkinManager.saveCapeBitmap(context, latestAcc, capeLoaded.first)
                        }
                    } else {
                        AccountSkinManager.deleteCape(context, latestAcc, markChecked = true)
                    }
                    val detectedSlim = withContext(Dispatchers.IO) {
                        SkinUtils.isSlim(AccountSkinManager.loadSkin(context, latestAcc))
                    }
                    val syncedVariant = when {
                        latestAcc.skinVariant == SkinModel.AUTO && detectedSlim == profile.isSlim -> SkinModel.AUTO
                        profile.isSlim -> SkinModel.SLIM
                        else -> SkinModel.CLASSIC
                    }
                    val updatedAcc = latestAcc.copy(
                        username = profile.username,
                        uuid = profile.uuid,
                        skinVariant = syncedVariant,
                    )
                    if (updatedAcc != latestAcc) {
                        val nextAccounts = accounts.map { if (it.id == updatedAcc.id) updatedAcc else it }
                        accounts = nextAccounts
                        accountStore.saveAccounts(nextAccounts)
                    }
                    skinRefreshKey++
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    wardrobeErrorMessage = err.message ?: err.javaClass.simpleName
                }
                if (wardrobeLoadingAccountId == account.id) {
                    wardrobeLoadingAccountId = null
                }
            }
        }
    }

    val wardrobeSkinHistoryJobs = remember { mutableMapOf<String, kotlinx.coroutines.Job>() }
    val startWardrobeSkinHistoryFetch: (LauncherAccount, Long) -> Unit = { account, delayMs ->
        val uuid = account.uuid?.takeIf { it.isNotBlank() }
        if (account.typeRes == R.string.account_type_microsoft && uuid != null) {
            wardrobeSkinHistoryJobs.remove(account.id)?.cancel()
            lateinit var job: kotlinx.coroutines.Job
            job = coroutineScope.launch {
                try {
                    if (delayMs > 0L) {
                        delay(delayMs)
                    }
                    wardrobeSkinsLoadingAccountId = account.id
                    wardrobeSkinHistoryErrorsByAccountId.remove(account.id)
                    LabySkinApi.fetchSkinHistory(uuid, username = account.username).onSuccess { historyItems ->
                        // Decode embedded textures and preload active/initial entries concurrently so
                        // current-skin hash deduplication and initial 3D tiles are ready immediately.
                        val preloadTargets = (historyItems.filter { it.embeddedPngBase64 != null || it.isActive } +
                            historyItems.filter { !it.isActive }.take(6)).distinctBy { it.id }
                        preloadTargets.map { item ->
                            launch(Dispatchers.IO) {
                                LabySkinApi.loadSkinBitmapAsync(item)
                            }
                        }.forEach { it.join() }
                        wardrobeLabySkinsByAccountId[account.id] = historyItems
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        if (wardrobeLabySkinsByAccountId[account.id].isNullOrEmpty()) {
                            wardrobeSkinHistoryErrorsByAccountId[account.id] =
                                err.message ?: context.getString(R.string.wardrobe_skins_history_unavailable)
                        }
                    }
                } finally {
                    if (wardrobeSkinHistoryJobs[account.id] === job) {
                        wardrobeSkinHistoryJobs.remove(account.id)
                        if (wardrobeSkinsLoadingAccountId == account.id) {
                            wardrobeSkinsLoadingAccountId = null
                        }
                    }
                }
            }
            wardrobeSkinHistoryJobs[account.id] = job
        }
    }
    val loadWardrobeSkinHistory: (LauncherAccount) -> Unit = { account ->
        startWardrobeSkinHistoryFetch(account, 0L)
    }

    val applyWardrobeSkin: (
        LauncherAccount,
        SkinModel?,
        suspend () -> Pair<ByteArray, Bitmap>,
    ) -> Unit = { account, preferredModel, prepareSkin ->
        if (wardrobeBusyAccountId == null) {
            coroutineScope.launch {
                wardrobeBusyAccountId = account.id
                wardrobeErrorMessage = null
                try {
                    val (pngBytes, normBitmap) = withContext(Dispatchers.IO) { prepareSkin() }
                    val targetSlim = when (account.skinVariant) {
                        SkinModel.CLASSIC -> false
                        SkinModel.SLIM -> true
                        SkinModel.AUTO -> when (preferredModel) {
                            SkinModel.CLASSIC -> false
                            SkinModel.SLIM -> true
                            SkinModel.AUTO, null -> SkinUtils.isSlim(normBitmap)
                        }
                    }
                    if (account.typeRes != R.string.account_type_microsoft) {
                        AccountSkinManager.saveSkinBitmap(context, account, normBitmap)
                        skinRefreshKey++
                    } else {
                        runWithValidMojangSession(account) { _, token ->
                            MicrosoftAuthenticator.uploadSkin(token, pngBytes, slim = targetSlim)
                        }.onSuccess { (latestAcc, profile) ->
                            AccountSkinManager.saveSkinBitmap(context, latestAcc, normBitmap)
                            wardrobeCapesByAccountId[latestAcc.id] = profile.capes
                            profile.skinUrl?.let { wardrobeSkinUrlsByAccountId[latestAcc.id] = it }
                            skinRefreshKey++
                            startWardrobeSkinHistoryFetch(latestAcc, 1000L)
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                            wardrobeErrorMessage = err.message ?: "Failed to upload skin"
                        }
                    }
                } catch (err: Throwable) {
                    if (err is CancellationException) throw err
                    wardrobeErrorMessage = err.message ?: context.getString(R.string.wardrobe_invalid_skin_size)
                } finally {
                    if (wardrobeBusyAccountId == account.id) {
                        wardrobeBusyAccountId = null
                    }
                }
            }
        }
    }

    val uploadWardrobeSkinUri: (LauncherAccount, Uri) -> Unit = { account, uri ->
        applyWardrobeSkin(account, null) {
            val bytes = AccountSkinManager.readSkinPngForMojangUpload(context, uri)
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalArgumentException(context.getString(R.string.wardrobe_invalid_skin_size))
            bytes to SkinUtils.normalizeSkin(decoded)
        }
    }

    val applyWardrobePreviousSkin: (LauncherAccount, Bitmap, SkinModel) -> Unit = { account, bitmap, model ->
        applyWardrobeSkin(account, model) {
            val normalized = SkinUtils.normalizeSkin(bitmap)
            AccountSkinManager.encodeSkinToPngBytes(normalized) to normalized
        }
    }

    val skinPickerLauncher = if (!isInPreview) {
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { pickedUri ->
            val targetId = wardrobeUploadTargetAccountId
            wardrobeUploadTargetAccountId = null
            val targetAcc = targetId?.let { id -> accounts.firstOrNull { it.id == id } }
            if (pickedUri != null && targetAcc != null) {
                uploadWardrobeSkinUri(targetAcc, pickedUri)
            }
        }
    } else {
        null
    }

    val launchWardrobeSkinPicker: (LauncherAccount) -> Unit = { account ->
        if (wardrobeBusyAccountId == null) {
            wardrobeUploadTargetAccountId = account.id
            skinPickerLauncher?.launch(arrayOf("image/png", "image/*"))
        }
    }

    val changeWardrobeSkinModel: (LauncherAccount, SkinModel) -> Unit = { account, nextModel ->
        if (wardrobeBusyAccountId == null && account.skinVariant != nextModel) {
            coroutineScope.launch {
                val previousModel = account.skinVariant
                wardrobeBusyAccountId = account.id
                wardrobeErrorMessage = null
                val optimisticAccounts = accounts.map {
                    if (it.id == account.id) it.copy(skinVariant = nextModel) else it
                }
                accounts = optimisticAccounts
                if (account.typeRes != R.string.account_type_microsoft) {
                    accountStore.saveAccounts(optimisticAccounts)
                } else {
                    val currentLatest = optimisticAccounts.firstOrNull { it.id == account.id }
                        ?: account.copy(skinVariant = nextModel)
                    val targetSlim = when (nextModel) {
                        SkinModel.CLASSIC -> false
                        SkinModel.SLIM -> true
                        SkinModel.AUTO -> withContext(Dispatchers.IO) {
                            SkinUtils.isSlim(AccountSkinManager.loadSkin(context, currentLatest))
                        }
                    }
                    val activeSkinUrl = wardrobeSkinUrlsByAccountId[account.id]
                    runWithValidMojangSession(currentLatest) { acc, token ->
                        val pngBytes = AccountSkinManager.loadSkinPngBytesForVariantSwitch(
                            context = context,
                            account = acc,
                            skinUrl = activeSkinUrl,
                        )
                        val uploadAttempt = if (pngBytes != null) {
                            MicrosoftAuthenticator.uploadSkin(token, pngBytes, slim = targetSlim)
                        } else {
                            Result.failure(IllegalStateException("Missing cached skin texture"))
                        }
                        when {
                            uploadAttempt.isSuccess -> uploadAttempt
                            uploadAttempt.exceptionOrNull() is MojangUnauthorizedException -> uploadAttempt
                            !activeSkinUrl.isNullOrBlank() ->
                                MicrosoftAuthenticator.setSkinVariantByUrl(token, activeSkinUrl, slim = targetSlim)
                            else -> uploadAttempt
                        }
                    }.onSuccess { (latestAcc, profile) ->
                        wardrobeCapesByAccountId[latestAcc.id] = profile.capes
                        profile.skinUrl?.let { wardrobeSkinUrlsByAccountId[latestAcc.id] = it }
                        val finalAccounts = accounts.map {
                            if (it.id == latestAcc.id) latestAcc.copy(skinVariant = nextModel) else it
                        }
                        accounts = finalAccounts
                        accountStore.saveAccounts(finalAccounts)
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        val rolledBack = accounts.map {
                            if (it.id == account.id) it.copy(skinVariant = previousModel) else it
                        }
                        accounts = rolledBack
                        wardrobeErrorMessage = err.message ?: "Failed to update skin model"
                    }
                }
                if (wardrobeBusyAccountId == account.id) {
                    wardrobeBusyAccountId = null
                }
            }
        }
    }

    val selectWardrobeCape: (LauncherAccount, MinecraftCape?) -> Unit = { account, cape ->
        if (wardrobeBusyAccountId == null) {
            coroutineScope.launch {
                wardrobeBusyAccountId = account.id
                wardrobeErrorMessage = null
                if (cape == null) {
                    runWithValidMojangSession(account) { _, token ->
                        MicrosoftAuthenticator.hideActiveCape(token)
                    }.onSuccess { (latestAcc, profile) ->
                        AccountSkinManager.deleteCape(context, latestAcc, markChecked = true)
                        if (profile != null) {
                            wardrobeCapesByAccountId[latestAcc.id] = profile.capes
                        } else {
                            wardrobeCapesByAccountId[latestAcc.id] =
                                wardrobeCapesByAccountId[latestAcc.id].orEmpty().map { it.copy(active = false) }
                        }
                        skinRefreshKey++
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        wardrobeErrorMessage = err.message ?: "Failed to remove cape"
                    }
                } else {
                    runWithValidMojangSession(account) { _, token ->
                        MicrosoftAuthenticator.setActiveCape(token, cape.id)
                    }.onSuccess { (latestAcc, profile) ->
                        val loadedCape = AccountSkinManager.loadCapeOptionAsync(cape.url)
                        if (loadedCape != null) {
                            AccountSkinManager.saveCapeBitmap(context, latestAcc, loadedCape.first)
                        } else {
                            AccountSkinManager.syncAccountSkin(context, latestAcc, force = true)
                        }
                        if (profile != null) {
                            wardrobeCapesByAccountId[latestAcc.id] = profile.capes
                        } else {
                            wardrobeCapesByAccountId[latestAcc.id] =
                                wardrobeCapesByAccountId[latestAcc.id].orEmpty().map {
                                    it.copy(active = it.id == cape.id)
                                }
                        }
                        skinRefreshKey++
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        wardrobeErrorMessage = err.message ?: "Failed to equip cape"
                    }
                }
                if (wardrobeBusyAccountId == account.id) {
                    wardrobeBusyAccountId = null
                }
            }
        }
    }

    val soundPlayer = remember(context, isInPreview) {
        if (isInPreview) null else LauncherSoundPlayer(context)
    }
    DisposableEffect(soundPlayer) {
        onDispose {
            soundPlayer?.release()
        }
    }

    val startMicrosoftAuthVerification: (String) -> Unit = { code ->
        coroutineScope.launch {
            val authTaskId = "msa_auth_${System.currentTimeMillis()}"
            activeAuthTask = InstanceInstallTask(
                id = authTaskId,
                instanceName = context.getString(R.string.microsoft_login_title),
                loaderType = InstanceLoaderType.VANILLA,
                mcVersion = "Authenticating…",
                loaderVersion = null,
                isInstanceInstall = false,
                customStatusTitle = context.getString(R.string.microsoft_login_title),
                customIconRes = R.drawable.ic_microsoft,
            )
            authSnapshot = InstallProgressSnapshot(
                progress = 0.15f,
                currentFileName = context.getString(R.string.microsoft_verify_token),
                downloadedMb = 0f,
                totalMb = 0f,
                speedMbPerSec = 0f,
            )

            MicrosoftAuthenticator.authenticateWithCode(code) { stepMessage, progress ->
                authSnapshot = InstallProgressSnapshot(
                    progress = progress,
                    currentFileName = stepMessage,
                    downloadedMb = 0f,
                    totalMb = 0f,
                    speedMbPerSec = 0f,
                    statusTitle = context.getString(R.string.microsoft_login_title),
                    statusSubtitle = stepMessage,
                )
            }.onSuccess { result ->
                val existing = findExistingMicrosoftAccount(
                    accounts = accounts,
                    uuid = result.uuid,
                    username = result.username,
                )
                val accountId = existing?.id ?: "ms_${result.uuid}"
                val newAcc = LauncherAccount(
                    id = accountId,
                    username = result.username,
                    typeRes = R.string.account_type_microsoft,
                    uuid = result.uuid,
                    accessToken = result.accessToken,
                    msaRefreshToken = result.refreshToken,
                    skinVariant = existing?.skinVariant
                        ?: if (result.isSlim) SkinModel.SLIM else SkinModel.AUTO,
                )
                wardrobeCapesByAccountId[newAcc.id] = result.capes
                result.skinUrl?.let { wardrobeSkinUrlsByAccountId[newAcc.id] = it }

                if (result.skinUrl != null) {
                    authSnapshot = InstallProgressSnapshot(
                        progress = 0.95f,
                        currentFileName = context.getString(R.string.microsoft_syncing_skin),
                        downloadedMb = 0f,
                        totalMb = 0f,
                        speedMbPerSec = 0f,
                    )
                    val downloaded = AccountSkinManager.downloadAndSaveSkin(context, result.uuid, result.skinUrl)
                    if (downloaded != null) {
                        AccountSkinManager.saveSkinBitmap(context, newAcc, downloaded)
                    }
                } else {
                    AccountSkinManager.syncAccountSkin(context, newAcc, force = true)
                }

                if (result.capeUrl != null) {
                    val downloadedCape = AccountSkinManager.downloadAndSaveCape(context, result.uuid, result.capeUrl)
                    if (downloadedCape != null) {
                        AccountSkinManager.saveCapeBitmap(context, newAcc, downloadedCape)
                    }
                } else {
                    AccountSkinManager.deleteCape(context, newAcc)
                }
                val updatedAccounts = if (existing != null) {
                    accounts.map { if (it.id == existing.id) newAcc else it }
                } else {
                    accounts + newAcc
                }
                accounts = updatedAccounts
                selectedAccountId = newAcc.id
                accountStore.saveAccounts(updatedAccounts)
                accountStore.saveSelectedAccountId(newAcc.id)
                skinRefreshKey++

                authSnapshot = InstallProgressSnapshot(
                    progress = 1.0f,
                    currentFileName = context.getString(R.string.microsoft_login_success_named, result.username),
                    downloadedMb = 0f,
                    totalMb = 0f,
                    speedMbPerSec = 0f,
                )
                delay(1200)
                activeAuthTask = null
                authSnapshot = null
            }.onFailure { ex ->
                Log.e("MicrosoftAuth", "Authentication failed", ex)
                val errorMsg = ex.message ?: context.getString(R.string.microsoft_login_failed, "Unknown error")
                authSnapshot = InstallProgressSnapshot(
                    progress = 1.0f,
                    currentFileName = errorMsg,
                    downloadedMb = 0f,
                    totalMb = 0f,
                    speedMbPerSec = 0f,
                )
                Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                delay(2500)
                activeAuthTask = null
                authSnapshot = null
            }
        }
    }

    val refreshMicrosoftAccount: (LauncherAccount) -> Unit = { account ->
        val refreshToken = account.msaRefreshToken
        if (refreshToken.isNullOrBlank()) {
            Toast.makeText(context, context.getString(R.string.microsoft_refresh_missing_token), Toast.LENGTH_SHORT).show()
            isMicrosoftLoginOpen = true
        } else {
            coroutineScope.launch {
                val refreshTaskId = "msa_refresh_${account.id}"
                activeAuthTask = InstanceInstallTask(
                    id = refreshTaskId,
                    instanceName = account.username,
                    loaderType = InstanceLoaderType.VANILLA,
                    mcVersion = "Refreshing…",
                    loaderVersion = null,
                    isInstanceInstall = false,
                    customStatusTitle = context.getString(R.string.microsoft_refreshing_title),
                    customIconRes = R.drawable.ic_microsoft,
                )
                authSnapshot = InstallProgressSnapshot(
                    progress = 0.15f,
                    currentFileName = context.getString(R.string.microsoft_refresh_token_step),
                    downloadedMb = 0f,
                    totalMb = 0f,
                    speedMbPerSec = 0f,
                )

                MicrosoftAuthenticator.refreshAccount(refreshToken) { stepMessage, progress ->
                    authSnapshot = InstallProgressSnapshot(
                        progress = progress,
                        currentFileName = stepMessage,
                        downloadedMb = 0f,
                        totalMb = 0f,
                        speedMbPerSec = 0f,
                        statusTitle = context.getString(R.string.microsoft_refreshing_title),
                        statusSubtitle = stepMessage,
                    )
                }.onSuccess { result ->
                    val updatedAccount = account.copy(
                        username = result.username,
                        uuid = result.uuid,
                        accessToken = result.accessToken,
                        msaRefreshToken = result.refreshToken ?: account.msaRefreshToken,
                        skinVariant = when {
                            account.skinVariant != SkinModel.AUTO ->
                                if (result.isSlim) SkinModel.SLIM else SkinModel.CLASSIC
                            result.isSlim -> SkinModel.SLIM
                            else -> SkinModel.AUTO
                        },
                    )
                    wardrobeCapesByAccountId[updatedAccount.id] = result.capes
                    result.skinUrl?.let { wardrobeSkinUrlsByAccountId[updatedAccount.id] = it }

                    if (result.skinUrl != null) {
                        authSnapshot = InstallProgressSnapshot(
                            progress = 0.95f,
                            currentFileName = context.getString(R.string.microsoft_syncing_skin),
                            downloadedMb = 0f,
                            totalMb = 0f,
                            speedMbPerSec = 0f,
                        )
                        val downloaded = AccountSkinManager.downloadAndSaveSkin(context, result.uuid, result.skinUrl)
                        if (downloaded != null) {
                            AccountSkinManager.saveSkinBitmap(context, updatedAccount, downloaded)
                        }
                    } else {
                        AccountSkinManager.syncAccountSkin(context, updatedAccount, force = true)
                    }

                    if (result.capeUrl != null) {
                        val downloadedCape = AccountSkinManager.downloadAndSaveCape(context, result.uuid, result.capeUrl)
                        if (downloadedCape != null) {
                            AccountSkinManager.saveCapeBitmap(context, updatedAccount, downloadedCape)
                        }
                    } else {
                        AccountSkinManager.deleteCape(context, updatedAccount)
                    }

                    val updatedAccounts = accounts.map { if (it.id == account.id) updatedAccount else it }
                    accounts = updatedAccounts
                    accountStore.saveAccounts(updatedAccounts)
                    skinRefreshKey++

                    authSnapshot = InstallProgressSnapshot(
                        progress = 1.0f,
                        currentFileName = context.getString(R.string.microsoft_refresh_success),
                        downloadedMb = 0f,
                        totalMb = 0f,
                        speedMbPerSec = 0f,
                    )
                    delay(1200)
                    activeAuthTask = null
                    authSnapshot = null
                }.onFailure { ex ->
                    Log.e("MicrosoftAuth", "Refresh failed", ex)
                    val errorMsg = context.getString(R.string.microsoft_refresh_failed, ex.message ?: "Unknown error")
                    authSnapshot = InstallProgressSnapshot(
                        progress = 1.0f,
                        currentFileName = errorMsg,
                        downloadedMb = 0f,
                        totalMb = 0f,
                        speedMbPerSec = 0f,
                    )
                    Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                    delay(2500)
                    activeAuthTask = null
                    authSnapshot = null
                }
            }
        }
    }

    DomreiLauncherTheme(accentColor = accentColor) {
    CompositionLocalProvider(
        LocalLauncherSoundPlayer provides soundPlayer,
        LocalDomreiTapFeedback provides { soundPlayer?.playBobble() },
    ) {
    BoxWithConstraints(modifier = modifier.fillMaxSize().domreiDismissFocusOnOutsideTap()) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val sceneGraphicsLayer = rememberGraphicsLayer()
        val progressBackdropLayer = rememberGraphicsLayer()
        val backgroundGraphicsLayer = rememberGraphicsLayer()
        val blurredBackgroundLayer = rememberGraphicsLayer()
        val blurRecordClockNanos = remember { longArrayOf(0L) }
        val blurRecordedSize = remember { IntArray(2) }
        val backgroundRecordedConfig = remember { arrayOfNulls<BackgroundConfig>(1) }
        val backgroundRecordedSize = remember { IntArray(2) }
        // Static backgrounds (image / solid color) never change, so the blurred backdrop only needs
        // to be recorded once per size instead of 30 times per second.
        val backgroundIsLive = remember(currentBackground.source, animSpeed) {
            animSpeed > 0f && when (currentBackground.source) {
                is BackgroundSource.MinecraftSunset,
                is BackgroundSource.Gif,
                is BackgroundSource.Video -> true
                else -> false
            }
        }
        var backgroundRootOffset by remember { mutableStateOf(Offset.Zero) }
        var backgroundFrameTick by remember { mutableIntStateOf(0) }
        val progressTransition = updateTransition(
            targetState = effectiveProgressTask != null,
            label = "progressBarVisibility",
        )
        val shouldCaptureProgressBlur =
            progressTransition.currentState || progressTransition.targetState

        val density = LocalDensity.current
        val screenWidthPx = with(density) { screenWidth.toPx() }
        val screenHeightPx = with(density) { screenHeight.toPx() }
        val bgWidthInt = screenWidthPx.roundToInt().coerceAtLeast(1)
        val bgHeightInt = screenHeightPx.roundToInt().coerceAtLeast(1)
        val topInsetPx = with(density) { 6.dp.toPx() }
        val panelBlurRadiusPx = with(density) { 20.dp.toPx() }.coerceAtLeast(1f)
        val progressBlurRadiusPx = with(density) { 10.dp.toPx() }.coerceAtLeast(1f)
        val blurPadPx = with(density) { 48.dp.toPx() }
        val maxIslandWidthPx = with(density) { 432.dp.toPx() }
        val maxIslandHeightPx = with(density) { PROGRESS_BAR_EXPANDED_HEIGHT.toPx() }
        val regionLeftPx = ((screenWidthPx - maxIslandWidthPx) * 0.5f - blurPadPx)
            .coerceAtLeast(0f)
        val regionTopPx = (topInsetPx - blurPadPx).coerceAtLeast(0f)
        val regionRightPx = ((screenWidthPx + maxIslandWidthPx) * 0.5f + blurPadPx)
            .coerceAtMost(screenWidthPx)
        val regionBottomPx = (topInsetPx + maxIslandHeightPx + blurPadPx)
            .coerceAtMost(screenHeightPx)
        val regionWidthInt = (regionRightPx - regionLeftPx).roundToInt().coerceAtLeast(1)
        val regionHeightInt = (regionBottomPx - regionTopPx).roundToInt().coerceAtLeast(1)
        val panelBlurEffect = remember(panelBlurRadiusPx) {
            BlurEffect(
                renderEffect = null,
                radiusX = panelBlurRadiusPx,
                radiusY = panelBlurRadiusPx,
                edgeTreatment = TileMode.Clamp,
            )
        }
        val sharedPanelBackdropLayer = when {
            isInPreview -> null
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> blurredBackgroundLayer
            else -> backgroundGraphicsLayer
        }
        val progressBlurEffect = remember(progressBlurRadiusPx) {
            BlurEffect(
                renderEffect = null,
                radiusX = progressBlurRadiusPx,
                radiusY = progressBlurRadiusPx,
                edgeTreatment = TileMode.Clamp,
            )
        }

        val dialogBlurEffectCache = remember { HashMap<Int, BlurEffect>(48) }

        // Main screen content container: smoothly blurred across the full screen when any dialog is open.
        // The animated radius is read inside the graphics layer (draw phase) and quantized BlurEffect
        // instances are cached so opening/closing a dialog never allocates GPU effects per frame.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val radiusPx = dialogBlurRadius.toPx()
                    if (radiusPx > 0.5f) {
                        val quantizedHalfPx = (radiusPx * 2f).roundToInt().coerceAtLeast(1)
                        val quantizedRadius = quantizedHalfPx * 0.5f
                        renderEffect = dialogBlurEffectCache.getOrPut(quantizedHalfPx) {
                            BlurEffect(
                                renderEffect = null,
                                radiusX = quantizedRadius,
                                radiusY = quantizedRadius,
                                edgeTreatment = TileMode.Clamp,
                            )
                        }
                        compositingStrategy = CompositingStrategy.Offscreen
                    } else {
                        renderEffect = null
                        compositingStrategy = CompositingStrategy.Auto
                    }
                },
        ) {
            // Scene container recorded into sceneGraphicsLayer so ProgressBar blurs the live panels
            // (Instances, Account, Settings, RightPlayAndSkinPanel) and background underneath it.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        if (shouldCaptureProgressBlur) {
                            sceneGraphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(sceneGraphicsLayer)

                            progressBackdropLayer.clip = true
                            if (progressBackdropLayer.renderEffect != progressBlurEffect) {
                                progressBackdropLayer.renderEffect = progressBlurEffect
                            }
                            progressBackdropLayer.record(
                                size = IntSize(regionWidthInt, regionHeightInt),
                            ) {
                                translate(left = -regionLeftPx, top = -regionTopPx) {
                                    drawLayer(sceneGraphicsLayer)
                                }
                            }
                        } else {
                            this@drawWithContent.drawContent()
                        }
                    },
            ) {
                // 1. Single full-screen background recorded once and blurred once into blurredBackgroundLayer
                // so Tab Panel, Change button, Version panel, and Play button share identical live blur (including Video/GIF).
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { coords ->
                            if (coords.isAttached) {
                                val pos = coords.positionInRoot()
                                if (pos != backgroundRootOffset) {
                                    backgroundRootOffset = pos
                                }
                            }
                        }
                        .drawWithContent {
                            @Suppress("UNUSED_EXPRESSION")
                            backgroundFrameTick
                            if (!isInPreview) {
                                // Static backgrounds (and the frozen background behind dialogs) are
                                // recorded once and then reused, instead of re-recording a
                                // full-screen layer on every vsync.
                                val bgSizeChanged = backgroundRecordedSize[0] != bgWidthInt ||
                                    backgroundRecordedSize[1] != bgHeightInt
                                if (backgroundIsLive ||
                                    bgSizeChanged ||
                                    backgroundRecordedConfig[0] != currentBackground
                                ) {
                                    backgroundGraphicsLayer.record {
                                        this@drawWithContent.drawContent()
                                    }
                                    backgroundRecordedConfig[0] = currentBackground
                                    backgroundRecordedSize[0] = bgWidthInt
                                    backgroundRecordedSize[1] = bgHeightInt
                                }
                                drawLayer(backgroundGraphicsLayer)

                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    blurredBackgroundLayer.clip = true
                                    if (blurredBackgroundLayer.renderEffect != panelBlurEffect) {
                                        blurredBackgroundLayer.renderEffect = panelBlurEffect
                                    }
                                    // Re-blur at ~30 fps instead of every vsync: the frosted panels
                                    // only need a smooth backdrop, while a full-screen 20dp blur
                                    // each frame is very expensive and causes startup jank. Static
                                    // backgrounds re-record only when the layer size changes.
                                    val nowNanos = System.nanoTime()
                                    val sizeChanged = blurRecordedSize[0] != bgWidthInt ||
                                        blurRecordedSize[1] != bgHeightInt
                                    val blurIntervalNanos =
                                        if (backgroundIsLive) 33_000_000L else Long.MAX_VALUE
                                    if (sizeChanged || nowNanos - blurRecordClockNanos[0] >= blurIntervalNanos) {
                                        blurRecordClockNanos[0] = nowNanos
                                        blurRecordedSize[0] = bgWidthInt
                                        blurRecordedSize[1] = bgHeightInt
                                        blurredBackgroundLayer.record(
                                            size = IntSize(bgWidthInt, bgHeightInt),
                                        ) {
                                            drawLayer(backgroundGraphicsLayer)
                                        }
                                    }
                                }
                            } else {
                                this@drawWithContent.drawContent()
                            }
                        },
                ) {
                    LauncherBackground(
                        modifier = Modifier.fillMaxSize(),
                        config = currentBackground,
                        sharedTimeSeconds = sharedTimeSeconds,
                        onMediaFrameRendered = {
                            backgroundFrameTick = (backgroundFrameTick + 1) and 0x7FFF_FFFF
                        },
                    )
                }

                // Tap-outside scrim to close the Change panel when open
                if (isChangePanelOpen && currentDestination == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { isChangePanelOpen = false },
                            ),
                    )
                }

                // 2. Unified Left Navigation Rail Bar + Destination Panel in the same Box
                // Separated by a vertical divider line and opening/closing with AnimatedVisibility
                UnifiedLeftRailAndPanel(
                selectedDestination = currentDestination,
                onDestinationClick = { clicked ->
                    isChangePanelOpen = false
                    currentDestination = if (currentDestination == clicked) {
                        null // Tapping current button returns to default Home Screen
                    } else {
                        clicked // Opens the selected destination panel
                    }
                },
                instances = instances,
                selectedInstanceId = selectedInstanceId,
                onInstanceSelect = { instance -> selectedInstanceId = instance.id },
                onAddInstanceClick = {
                    activeDialog = LauncherDialog.AddInstance
                },
                onRemoveInstance = { instance ->
                    activeDialog = LauncherDialog.ConfirmRemoveInstance(instance)
                },
                onReorderInstances = { instances = it },
                accounts = accounts,
                selectedAccountId = selectedAccountId,
                onAccountSelect = { account -> selectedAccountId = account.id },
                onAddAccountClick = {
                    // Start with an empty name; the Add button stays disabled until one is typed
                    dialogInputText = ""
                    activeDialog = LauncherDialog.ChooseAccountType
                },
                onRequestRenameAccount = { account ->
                    dialogInputText = account.username
                    activeDialog = LauncherDialog.RenameAccount(account)
                },
                onRefreshAccount = refreshMicrosoftAccount,
                onRemoveAccount = { account ->
                    activeDialog = LauncherDialog.ConfirmRemoveAccount(account)
                },
                onReorderAccounts = { accounts = it },
                wardrobeCapesByAccountId = wardrobeCapesByAccountId,
                wardrobeSkinUrlsByAccountId = wardrobeSkinUrlsByAccountId,
                wardrobeLabySkinsByAccountId = wardrobeLabySkinsByAccountId,
                wardrobeSkinHistoryErrorsByAccountId = wardrobeSkinHistoryErrorsByAccountId,
                wardrobeLoadingAccountId = wardrobeLoadingAccountId,
                wardrobeSkinsLoadingAccountId = wardrobeSkinsLoadingAccountId,
                wardrobeBusyAccountId = wardrobeBusyAccountId,
                wardrobeErrorMessage = wardrobeErrorMessage,
                onLoadWardrobeProfile = loadWardrobeProfile,
                onLoadWardrobeSkinHistory = loadWardrobeSkinHistory,
                onUploadWardrobeSkin = launchWardrobeSkinPicker,
                onApplyWardrobeSkin = applyWardrobePreviousSkin,
                onChangeWardrobeSkinModel = changeWardrobeSkinModel,
                onSelectWardrobeCape = selectWardrobeCape,
                onClearWardrobeError = { wardrobeErrorMessage = null },
                skinRefreshKey = skinRefreshKey,
                accentColor = accentColor,
                isImportingBackground = isImportingBackground,
                backgroundImportError = backgroundImportError,
                onPickBackgroundMedia = launchMediaPicker,
                onResetBackground = {
                    backgroundImportError = null
                    val resetConfig = BackgroundConfig(source = BackgroundSource.MinecraftSunset())
                    currentBackground = resetConfig
                    coroutineScope.launch(Dispatchers.IO) {
                        appearancePrefs.clearCustomBackgroundFiles()
                        appearancePrefs.saveBackgroundConfig(resetConfig)
                    }
                },
                onAccentColorChange = { newAccent ->
                    accentColor = newAccent
                    appearancePrefs.saveAccentColor(newAccent)
                },
                onOpenAccentColorPicker = {
                    activeDialog = LauncherDialog.PickAccentColor(initialColor = accentColor)
                },
                selectedRendererDescriptor = selectedRendererDescriptor,
                availableRenderers = availableRenderers,
                onRendererSelect = { newDescriptor ->
                    hasUserSelectedRenderer = true
                    selectedRendererDescriptor = newDescriptor
                    val spec = gameEngine.rendererManager.getRendererConfigSpec(newDescriptor)
                    rendererConfigSpec = spec
                    coroutineScope.launch {
                        val loadedState = withContext(Dispatchers.IO) {
                            gameEngine.rendererManager.setSelectedRenderer(newDescriptor)
                            gameEngine.rendererManager.getRendererConfigState(newDescriptor)
                        }
                        if (selectedRendererDescriptor.id == newDescriptor.id) {
                            rendererConfigState = loadedState
                        }
                    }
                },
                rendererConfigSpec = rendererConfigSpec,
                rendererConfigState = rendererConfigState,
                rendererConfigSummary = gameEngine.rendererManager.getRendererConfigSummary(
                    selectedRendererDescriptor,
                    rendererConfigState,
                ),
                onRendererConfigStateChange = { nextState ->
                    rendererConfigState = nextState
                    val targetDescriptor = selectedRendererDescriptor
                    coroutineScope.launch(Dispatchers.IO) {
                        gameEngine.rendererManager.saveRendererConfigState(targetDescriptor, nextState)
                    }
                },
                onResetRendererConfig = {
                    val targetDescriptor = selectedRendererDescriptor
                    coroutineScope.launch {
                        val resetState = withContext(Dispatchers.IO) {
                            gameEngine.rendererManager.resetRendererConfigState(targetDescriptor)
                        }
                        if (selectedRendererDescriptor.id == targetDescriptor.id) {
                            rendererConfigState = resetState
                        }
                    }
                },
                isImportingRendererPlugin = isImportingRendererPlugin,
                rendererPluginImportError = rendererPluginImportError,
                onImportRendererPluginClick = launchRendererPluginPicker,
                onRequestDeletePlugin = { plugin ->
                    activeDialog = LauncherDialog.ConfirmRemovePlugin(plugin)
                },
                resolutionScale = resolutionScale,
                onResolutionScaleChange = { newScale ->
                    displayPrefs.saveResolutionScale(newScale)
                    resolutionScale = newScale
                },
                requestMaxRefreshRate = requestMaxRefreshRate,
                onRequestMaxRefreshRateChange = { enabled ->
                    displayPrefs.saveRequestMaxRefreshRate(enabled)
                    requestMaxRefreshRate = enabled
                    context.findActivity()?.let { activity ->
                        HyperOsDisplayOptimizer.applyPreferredRefreshRate(activity, enabled)
                    }
                },
                surfaceVsync = surfaceVsync,
                onSurfaceVsyncChange = { enabled ->
                    displayPrefs.saveSurfaceVsync(enabled)
                    surfaceVsync = enabled
                },
                useSurfaceViewRendering = useSurfaceViewRendering,
                onUseSurfaceViewRenderingChange = { enabled ->
                    displayPrefs.saveUseSurfaceViewRendering(enabled)
                    useSurfaceViewRendering = enabled
                },
                sustainedPerformanceMode = sustainedPerformanceMode,
                onSustainedPerformanceModeChange = { enabled ->
                    displayPrefs.saveSustainedPerformanceMode(enabled)
                    sustainedPerformanceMode = enabled
                },
                useSystemVulkanDriver = useSystemVulkanDriver,
                onUseSystemVulkanDriverChange = { enabled ->
                    displayPrefs.saveUseSystemVulkanDriver(enabled)
                    useSystemVulkanDriver = enabled
                },
                selectedVulkanDriverDescriptor = selectedVulkanDriverDescriptor,
                availableVulkanDrivers = availableVulkanDrivers,
                onVulkanDriverSelect = { descriptor ->
                    hasUserSelectedVulkan = true
                    selectedVulkanDriverDescriptor = descriptor
                    vulkanDriverImportError = null
                    coroutineScope.launch(Dispatchers.IO) {
                        gameEngine.vulkanDriverManager.setSelectedDriver(descriptor.id)
                    }
                },
                isImportingVulkanDriver = isImportingVulkanDriver,
                vulkanDriverImportError = vulkanDriverImportError,
                onImportVulkanDriverClick = launchVulkanDriverPicker,
                onRequestDeleteVulkanDriver = { driver ->
                    activeDialog = LauncherDialog.ConfirmRemoveVulkanDriver(driver)
                },
                jvmGcMode = jvmGcMode,
                onJvmGcModeChange = { mode ->
                    jvmGcMode = mode
                    javaPrefs.saveJvmGcMode(mode)
                },
                autoSelectRuntime = autoSelectRuntime,
                onAutoSelectRuntimeChange = { enabled ->
                    autoSelectRuntime = enabled
                    javaPrefs.saveAutoSelectRuntime(enabled)
                },
                selectedJavaRuntime = selectedJavaRuntime,
                onSelectedJavaRuntimeChange = { runtime ->
                    selectedJavaRuntime = runtime
                    javaPrefs.saveSelectedRuntime(runtime)
                },
                memoryBounds = memoryBounds,
                allocatedMemoryMb = allocatedMemoryMb,
                onAllocatedMemoryChange = { mb ->
                    hasUserEditedMemory = true
                    allocatedMemoryMb = JavaPreferences.snapMemoryMb(mb, memoryBounds)
                    val currentBounds = memoryBounds
                    coroutineScope.launch(Dispatchers.IO) {
                        javaPrefs.saveMemoryAllocationMb(mb, currentBounds)
                    }
                },
                customJvmArgs = customJvmArgs,
                onCustomJvmArgsChange = { rawArgs ->
                    customJvmArgs = rawArgs
                    javaPrefs.saveCustomJvmArgs(rawArgs)
                },
                onResetCustomJvmArgs = {
                    customJvmArgs = ""
                    javaPrefs.resetCustomJvmArgs()
                },
                installedRuntimes = installedRuntimes,
                downloadingRuntime = downloadingRuntime,
                runtimeDownloadProgress = runtimeDownloadProgress,
                runtimeDownloadStage = runtimeDownloadStage,
                runtimeErrorByVersion = runtimeErrorByVersion,
                onDownloadRuntime = { runtime -> installOrReinstallRuntime(runtime, false) },
                onReinstallRuntime = { runtime -> installOrReinstallRuntime(runtime, true) },
                onCancelRuntimeDownload = cancelRuntimeDownload,
                onRequestDeleteRuntime = { runtime ->
                    activeDialog = LauncherDialog.ConfirmRemoveRuntime(runtime)
                },
                isImportingRuntime = isImportingRuntime,
                runtimeImportError = runtimeImportError,
                onImportRuntimeClick = launchRuntimePicker,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                backgroundConfig = currentBackground,
                sharedTimeSeconds = sharedTimeSeconds,
                blurredBackgroundLayer = sharedPanelBackdropLayer,
                backgroundRootOffset = backgroundRootOffset,
                backgroundFrameTick = { backgroundFrameTick },
                isSuspended = activeDialog != null || isPlayTransitionActive,
                modifier = Modifier.align(Alignment.CenterStart),
            )

            // 3. Right Side Panel: Resizing Change Button/Panel + 3D Skin View + Play Button
            // Moves out when any left navigation rail panel (Instances, Account, Settings) opens.
            AnimatedVisibility(
                visible = currentDestination == null,
                enter = fadeIn(
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                ) + slideInHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = 340f,
                    ),
                    initialOffsetX = { fullWidth -> fullWidth + 120 },
                ),
                exit = fadeOut(
                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                ) + slideOutHorizontally(
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                    targetOffsetX = { fullWidth -> fullWidth + 120 },
                ),
                modifier = Modifier.align(Alignment.BottomEnd),
            ) {
                RightPlayAndSkinPanel(
                    instances = instances,
                    selectedInstanceId = selectedInstanceId,
                    onInstanceSelect = { instance ->
                        selectedInstanceId = instance.id
                        isChangePanelOpen = false
                    },
                    onAddInstanceClick = {
                        isChangePanelOpen = false
                        activeDialog = LauncherDialog.AddInstance
                    },
                    activeUsername = activeUsername,
                    activeAccount = selectedAccount,
                    skinRefreshKey = skinRefreshKey,
                    isChangePanelOpen = isChangePanelOpen,
                    onChangeToggle = { isChangePanelOpen = !isChangePanelOpen },
                    isSuspended = activeDialog != null || isPlayTransitionActive,
                    isPlayExpandedHidden = isPlayTransitionActive,
                    onPlayButtonPositioned = { pos, size ->
                        playButtonPosInRoot = pos
                        playButtonSizePx = size
                    },
                    onReorderInstances = { instances = it },
                    onPlayClick = {
                        if (isPlayTransitionActive) {
                            return@RightPlayAndSkinPanel
                        }
                        if (engineStatus.state == GameEngineState.RUNNING) {
                            gameEngine.stopActiveGame()
                            return@RightPlayAndSkinPanel
                        }
                        val targetInstance = instances.firstOrNull { it.id == selectedInstanceId }
                            ?: instances.firstOrNull()
                        if (targetInstance == null) {
                            activeDialog = LauncherDialog.AddInstance
                        } else {
                            activeEngineLaunchJob?.cancel()
                            activeEngineLaunchJob = coroutineScope.launch {
                                val initialAccount = selectedAccount
                                val accountToVerify = initialAccount?.takeIf {
                                    AccountSkinManager.isMicrosoftAccount(it)
                                }
                                val isMicrosoftVerify = accountToVerify != null
                                val accountName = initialAccount?.username ?: launchUsername
                                val accountStageLabel = context.getString(
                                    R.string.launch_step_verify_account,
                                    accountName,
                                )
                                var filesStageLabel = context.getString(
                                    R.string.launch_step_verify_files,
                                    targetInstance.name,
                                )
                                val preferredRuntime = JavaPreferences.resolvePreferredRuntime(
                                    autoSelectRuntime = autoSelectRuntime,
                                    selectedRuntime = selectedJavaRuntime,
                                )
                                var currentRuntimeLabel = preferredRuntime?.displayName ?: "Internal"
                                val filesBase = if (isMicrosoftVerify) 0.15f else 0f
                                val filesSpan = if (isMicrosoftVerify) 0.45f else 0.50f
                                val engineBase = filesBase + filesSpan
                                val engineSpan = 1f - engineBase
                                var lastEngineStage = PreLaunchStage.PREPARE_RUNTIME

                                try {
                                    activeEngineTask = InstanceInstallTask(
                                        id = "launch_${targetInstance.id}_${System.currentTimeMillis()}",
                                        instanceName = targetInstance.name,
                                        loaderType = targetInstance.loaderType,
                                        mcVersion = targetInstance.mcVersion,
                                        loaderVersion = targetInstance.loaderVersion,
                                        isInstanceInstall = false,
                                        customStatusTitle = if (isMicrosoftVerify) {
                                            context.getString(R.string.launch_verifying_account_title)
                                        } else {
                                            context.getString(R.string.launch_verifying_files_title)
                                        },
                                    )

                                    // 1. Verify Microsoft account token & profile before touching game launch
                                    var verifiedAccount = initialAccount
                                    if (accountToVerify != null) {
                                        val accountTitle = context.getString(R.string.launch_verifying_account_title)
                                        val accountSubtitle = context.getString(
                                            R.string.launch_verifying_account_subtitle,
                                            accountToVerify.username,
                                        )
                                        engineSnapshot = buildPreLaunchSnapshot(
                                            context = context,
                                            includeAccountVerify = true,
                                            accountLabel = accountStageLabel,
                                            instanceFilesLabel = filesStageLabel,
                                            runtimeLabel = currentRuntimeLabel,
                                            rendererLabel = selectedRendererDescriptor.displayName,
                                            activeStage = PreLaunchStage.VERIFY_ACCOUNT,
                                            stageProgress = 0.25f,
                                            overallProgress = 0.04f,
                                            statusTitle = accountTitle,
                                            statusSubtitle = accountSubtitle,
                                            currentDetail = context.getString(R.string.microsoft_verify_token),
                                        )
                                        val accountResult = runWithValidMojangSession(accountToVerify) { _, token ->
                                            MicrosoftAuthenticator.getMinecraftProfile(token)
                                        }
                                        val accountError = accountResult.exceptionOrNull()
                                        if (accountError != null) {
                                            if (accountError is CancellationException) throw accountError
                                            val errText = accountError.message
                                                ?: context.getString(R.string.launch_verify_account_failed)
                                            engineSnapshot = buildPreLaunchSnapshot(
                                                context = context,
                                                includeAccountVerify = true,
                                                accountLabel = accountStageLabel,
                                                instanceFilesLabel = filesStageLabel,
                                                runtimeLabel = currentRuntimeLabel,
                                                rendererLabel = selectedRendererDescriptor.displayName,
                                                activeStage = PreLaunchStage.VERIFY_ACCOUNT,
                                                stageProgress = 1f,
                                                overallProgress = 0.04f,
                                                statusTitle = accountTitle,
                                                statusSubtitle = accountSubtitle,
                                                currentDetail = errText,
                                                errorMessage = errText,
                                            )
                                            delay(2600L)
                                            return@launch
                                        }
                                        val (latestAcc, profile) = accountResult.getOrThrow()
                                        wardrobeCapesByAccountId[latestAcc.id] = profile.capes
                                        profile.skinUrl?.let { wardrobeSkinUrlsByAccountId[latestAcc.id] = it }
                                        val updatedAcc = latestAcc.copy(
                                            username = profile.username,
                                            uuid = profile.uuid,
                                        )
                                        if (updatedAcc != latestAcc) {
                                            val nextAccounts = accounts.map {
                                                if (it.id == updatedAcc.id) updatedAcc else it
                                            }
                                            accounts = nextAccounts
                                            accountStore.saveAccounts(nextAccounts)
                                        }
                                        verifiedAccount = updatedAcc
                                    }

                                    // 2. Verify & repair game files (version JSON, client JAR, libraries, assets)
                                    val checkFilesTitle = context.getString(R.string.launch_verifying_files_title)
                                    val downloadFilesTitle = context.getString(R.string.launch_downloading_files_title)
                                    var activeFilesTitle = checkFilesTitle
                                    var didDownloadFiles = false
                                    var downloadedMbLatest = 0f
                                    var totalDownloadMbLatest = 0f
                                    var speedMbPerSecLatest = 0f

                                    engineSnapshot = buildPreLaunchSnapshot(
                                        context = context,
                                        includeAccountVerify = isMicrosoftVerify,
                                        accountLabel = accountStageLabel,
                                        instanceFilesLabel = filesStageLabel,
                                        runtimeLabel = currentRuntimeLabel,
                                        rendererLabel = selectedRendererDescriptor.displayName,
                                        activeStage = PreLaunchStage.VERIFY_FILES,
                                        stageProgress = 0f,
                                        overallProgress = filesBase,
                                        statusTitle = checkFilesTitle,
                                        statusSubtitle = "${targetInstance.name} • ${targetInstance.mcVersion}",
                                        currentDetail = context.getString(
                                            R.string.launch_verifying_file_detail,
                                            targetInstance.mcVersion,
                                        ),
                                    )
                                    val verifyResult = instanceManager.verifyAndRepairInstance(
                                        instance = targetInstance,
                                        includeAssets = true,
                                    ) { update ->
                                        if (update.isDownloading) {
                                            didDownloadFiles = true
                                            downloadedMbLatest = update.downloadedMb
                                            totalDownloadMbLatest = update.totalDownloadMb
                                            speedMbPerSecLatest = update.speedMbPerSec
                                            val missingTotal = update.missingFilesCount.coerceAtLeast(1)
                                            val doneCount = update.completedFilesCount.coerceIn(0, missingTotal)
                                            activeFilesTitle = downloadFilesTitle
                                            filesStageLabel = context.getString(
                                                R.string.launch_step_download_files,
                                                doneCount,
                                                missingTotal,
                                            )
                                            val dlSubtitle = context.getString(
                                                R.string.launch_downloading_files_subtitle,
                                                doneCount,
                                                missingTotal,
                                                String.format(Locale.US, "%.1f", update.downloadedMb),
                                                String.format(Locale.US, "%.1f", update.totalDownloadMb.coerceAtLeast(0.01f)),
                                                String.format(Locale.US, "%.1f", update.speedMbPerSec),
                                            )
                                            engineSnapshot = buildPreLaunchSnapshot(
                                                context = context,
                                                includeAccountVerify = isMicrosoftVerify,
                                                accountLabel = accountStageLabel,
                                                instanceFilesLabel = filesStageLabel,
                                                runtimeLabel = currentRuntimeLabel,
                                                rendererLabel = selectedRendererDescriptor.displayName,
                                                activeStage = PreLaunchStage.VERIFY_FILES,
                                                stageProgress = update.fraction,
                                                overallProgress = update.fraction,
                                                statusTitle = downloadFilesTitle,
                                                statusSubtitle = dlSubtitle,
                                                currentDetail = context.getString(
                                                    R.string.downloading_item_format,
                                                    update.currentFileName,
                                                ),
                                                downloadedMb = update.downloadedMb,
                                                totalMb = update.totalDownloadMb,
                                                speedMbPerSec = update.speedMbPerSec,
                                                hasTransferMetrics = true,
                                            )
                                        } else {
                                            activeFilesTitle = checkFilesTitle
                                            engineSnapshot = buildPreLaunchSnapshot(
                                                context = context,
                                                includeAccountVerify = isMicrosoftVerify,
                                                accountLabel = accountStageLabel,
                                                instanceFilesLabel = filesStageLabel,
                                                runtimeLabel = currentRuntimeLabel,
                                                rendererLabel = selectedRendererDescriptor.displayName,
                                                activeStage = PreLaunchStage.VERIFY_FILES,
                                                stageProgress = update.fraction,
                                                overallProgress = filesBase + update.fraction * filesSpan,
                                                statusTitle = checkFilesTitle,
                                                statusSubtitle = "${targetInstance.name} • ${update.currentFileName}",
                                                currentDetail = context.getString(
                                                    R.string.launch_verifying_file_detail,
                                                    update.currentFileName,
                                                ),
                                            )
                                        }
                                    }
                                    val verifyError = verifyResult.exceptionOrNull()
                                    if (verifyError != null) {
                                        if (verifyError is CancellationException) throw verifyError
                                        val errText = verifyError.message
                                            ?: context.getString(R.string.launch_verify_files_failed)
                                        engineSnapshot = buildPreLaunchSnapshot(
                                            context = context,
                                            includeAccountVerify = isMicrosoftVerify,
                                            accountLabel = accountStageLabel,
                                            instanceFilesLabel = filesStageLabel,
                                            runtimeLabel = currentRuntimeLabel,
                                            rendererLabel = selectedRendererDescriptor.displayName,
                                            activeStage = PreLaunchStage.VERIFY_FILES,
                                            stageProgress = 1f,
                                            overallProgress = filesBase,
                                            statusTitle = activeFilesTitle,
                                            statusSubtitle = targetInstance.name,
                                            currentDetail = errText,
                                            downloadedMb = downloadedMbLatest,
                                            totalMb = totalDownloadMbLatest,
                                            speedMbPerSec = speedMbPerSecLatest,
                                            hasTransferMetrics = didDownloadFiles && totalDownloadMbLatest > 0f,
                                            errorMessage = errText,
                                        )
                                        delay(2600L)
                                        return@launch
                                    }

                                    // 3. Prepare runtime, renderer, build launch spec & launch into GameActivity
                                    val hostActivity = context.findActivity()
                                    val (rawW, rawH) = if (hostActivity != null) {
                                        HyperOsDisplayOptimizer.resolveLaunchDisplayBounds(hostActivity)
                                    } else {
                                        val dm = context.resources.displayMetrics
                                        dm.widthPixels to dm.heightPixels
                                    }
                                    val inMultiWindow = hostActivity != null &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                                        hostActivity.isInMultiWindowMode
                                    val (scaledWidth, scaledHeight) = HyperOsDisplayOptimizer.computeScaledResolution(
                                        containerWidth = rawW,
                                        containerHeight = rawH,
                                        resolutionScale = resolutionScale,
                                        enforceLandscapeFloor = !inMultiWindow,
                                    )
                                    val effectiveUsername = verifiedAccount?.username ?: launchUsername

                                    val request = GameLaunchRequest(
                                        instanceName = targetInstance.name,
                                        minecraftVersion = targetInstance.mcVersion,
                                        loaderType = if (targetInstance.loaderType == InstanceLoaderType.FABRIC) "Fabric" else "Vanilla",
                                        loaderVersion = targetInstance.loaderVersion,
                                        minecraftRootDir = instanceManager.rootDir,
                                        instanceGameDir = instanceManager.gameDirFor(targetInstance.id),
                                        username = effectiveUsername,
                                        uuid = verifiedAccount?.uuid
                                            ?: GameLaunchRequest.generateOfflineUuid(effectiveUsername),
                                        accessToken = verifiedAccount?.accessToken ?: "0",
                                        minMemoryMb = JavaPreferences.resolveMinMemoryMb(allocatedMemoryMb),
                                        maxMemoryMb = allocatedMemoryMb,
                                        preferredRuntime = preferredRuntime,
                                        preferredRenderer = selectedRenderer,
                                        preferredRendererDescriptorId = selectedRendererDescriptor.id,
                                        windowWidth = scaledWidth,
                                        windowHeight = scaledHeight,
                                        resolutionScale = resolutionScale,
                                        requestMaxRefreshRate = requestMaxRefreshRate,
                                        useSystemVulkanDriver = useSystemVulkanDriver,
                                        vulkanDriverLibPath = if (useSystemVulkanDriver) {
                                            null
                                        } else {
                                            selectedVulkanDriverDescriptor.driverInfo?.primaryLibFile?.absolutePath
                                        },
                                        vulkanIcdPath = if (useSystemVulkanDriver) {
                                            null
                                        } else {
                                            selectedVulkanDriverDescriptor.driverInfo?.icdFile?.absolutePath
                                        },
                                        useSurfaceViewRendering = useSurfaceViewRendering,
                                        sustainedPerformanceMode = sustainedPerformanceMode,
                                        surfaceVsync = surfaceVsync,
                                        jvmGcMode = jvmGcMode,
                                        extraJvmArgs = JavaPreferences.parseJvmArguments(customJvmArgs),
                                    )
                                    val launchResult = gameEngine.launchGame(
                                        request = request,
                                        scope = coroutineScope,
                                        onLaunchGameActivity = { launchCtx, gameIntent ->
                                            activeEngineTask = null
                                            engineSnapshot = null
                                            isProgressBarExpanded = false
                                            isChangePanelOpen = false
                                            currentDestination = null
                                            launchingInstanceName = targetInstance.name
                                            isPlayTransitionActive = true
                                            try {
                                                playLaunchExpand.snapTo(0f)
                                                playLaunchExpand.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = tween(
                                                        durationMillis = 780,
                                                        easing = PlayExpandEasing,
                                                    ),
                                                )
                                                gameActivityStartedForTransition = true
                                                val activity = launchCtx.findActivity()
                                                if (activity != null) {
                                                    val sameTaskIntent = Intent(gameIntent).apply {
                                                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                                            Intent.FLAG_ACTIVITY_NO_ANIMATION
                                                    }
                                                    val options = ActivityOptions.makeCustomAnimation(activity, 0, 0)
                                                    activity.startActivity(sameTaskIntent, options.toBundle())
                                                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                                        @Suppress("DEPRECATION")
                                                        activity.overridePendingTransition(0, 0)
                                                    }
                                                } else {
                                                    launchCtx.startActivity(gameIntent)
                                                }
                                            } catch (err: Throwable) {
                                                gameActivityStartedForTransition = false
                                                isPlayTransitionActive = false
                                                launchingInstanceName = ""
                                                playLaunchExpand.snapTo(0f)
                                                throw err
                                            }
                                        },
                                    ) { stage, fraction ->
                                        val state = gameEngine.status.value.state
                                        currentRuntimeLabel = gameEngine.status.value.activeRuntime?.displayName
                                            ?: currentRuntimeLabel
                                        val currentRendererLabel = gameEngine.status.value.activeRendererDisplayName
                                            ?: gameEngine.status.value.activeRenderer?.displayName
                                            ?: selectedRendererDescriptor.displayName
                                        val activeEngineStage = when {
                                            state == GameEngineState.BUILDING_SPEC || fraction >= 0.88f ->
                                                PreLaunchStage.BUILD_SPEC
                                            state == GameEngineState.PREPARING_RENDERER || fraction >= 0.60f ->
                                                PreLaunchStage.PREPARE_RENDERER
                                            else ->
                                                PreLaunchStage.PREPARE_RUNTIME
                                        }
                                        lastEngineStage = activeEngineStage
                                        val stageProg = when (activeEngineStage) {
                                            PreLaunchStage.PREPARE_RUNTIME -> (fraction / 0.60f).coerceIn(0f, 1f)
                                            PreLaunchStage.PREPARE_RENDERER -> ((fraction - 0.60f) / 0.28f).coerceIn(0f, 1f)
                                            else -> ((fraction - 0.88f) / 0.12f).coerceIn(0f, 1f)
                                        }
                                        val engineDisplay = formatEngineStageDisplay(
                                            context = context,
                                            state = state,
                                            runtimeLabel = currentRuntimeLabel,
                                            rendererLabel = currentRendererLabel,
                                            instanceName = targetInstance.name,
                                            rawStage = stage,
                                        )
                                        engineSnapshot = buildPreLaunchSnapshot(
                                            context = context,
                                            includeAccountVerify = isMicrosoftVerify,
                                            accountLabel = accountStageLabel,
                                            instanceFilesLabel = filesStageLabel,
                                            runtimeLabel = currentRuntimeLabel,
                                            rendererLabel = currentRendererLabel,
                                            activeStage = activeEngineStage,
                                            stageProgress = stageProg,
                                            overallProgress = engineBase + fraction.coerceIn(0f, 1f) * engineSpan,
                                            statusTitle = engineDisplay.title,
                                            statusSubtitle = engineDisplay.detail,
                                            currentDetail = engineDisplay.detail,
                                        )
                                    }
                                    val launchError = launchResult.exceptionOrNull()
                                    if (launchError != null) {
                                        if (launchError is CancellationException) throw launchError
                                        isPlayTransitionActive = false
                                        gameActivityStartedForTransition = false
                                        launchingInstanceName = ""
                                        playLaunchExpand.snapTo(0f)
                                        val errText = launchError.message ?: "Failed to prepare game launch"
                                        engineSnapshot = buildPreLaunchSnapshot(
                                            context = context,
                                            includeAccountVerify = isMicrosoftVerify,
                                            accountLabel = accountStageLabel,
                                            instanceFilesLabel = filesStageLabel,
                                            runtimeLabel = currentRuntimeLabel,
                                            rendererLabel = selectedRendererDescriptor.displayName,
                                            activeStage = lastEngineStage,
                                            stageProgress = 1f,
                                            overallProgress = engineBase,
                                            statusTitle = context.getString(R.string.launch_title_starting_format, targetInstance.name),
                                            statusSubtitle = targetInstance.name,
                                            currentDetail = errText,
                                            errorMessage = errText,
                                        )
                                        delay(2600L)
                                    }
                                } catch (err: CancellationException) {
                                    if (!gameActivityStartedForTransition) {
                                        isPlayTransitionActive = false
                                        launchingInstanceName = ""
                                        playLaunchExpand.snapTo(0f)
                                    }
                                    throw err
                                } finally {
                                    activeEngineTask = null
                                    engineSnapshot = null
                                    isProgressBarExpanded = false
                                    activeEngineLaunchJob = null
                                }
                            }
                        }
                    },
                    screenWidth = screenWidth,
                    screenHeight = screenHeight,
                    backgroundConfig = currentBackground,
                    sharedTimeSeconds = sharedTimeSeconds,
                    blurredBackgroundLayer = sharedPanelBackdropLayer,
                    backgroundRootOffset = backgroundRootOffset,
                    backgroundFrameTick = { backgroundFrameTick },
                )
            }
            }

            // Tap-outside scrim to collapse the expanded Dynamic Island ProgressBar
            if (isProgressBarExpanded && effectiveProgressTask != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { isProgressBarExpanded = false },
                        ),
                )
            }

            // 4. Dynamic Island-style Install & Engine ProgressBar at Top-Center
            // Tap it to expand/collapse details showing what it is currently downloading or preparing!
            progressTransition.AnimatedVisibility(
                visible = { it },
                enter = fadeIn(
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                ) + scaleIn(
                    initialScale = 0.65f,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = 380f,
                    ),
                ) + slideInVertically(
                    animationSpec = spring(
                        dampingRatio = 0.75f,
                        stiffness = 380f,
                    ),
                    initialOffsetY = { fullHeight -> -fullHeight },
                ),
                exit = fadeOut(
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                ) + scaleOut(
                    targetScale = 0.70f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                ) + slideOutVertically(
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                    targetOffsetY = { fullHeight -> -fullHeight },
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
            ) {
                displayedInstallTask?.let { task ->
                    ProgressBar(
                        task = task,
                        snapshot = effectiveSnapshot,
                        expanded = isProgressBarExpanded,
                        onToggleExpand = { isProgressBarExpanded = !isProgressBarExpanded },
                        onCancelTask = {
                            isProgressBarExpanded = false
                            if (activeInstallTask != null) {
                                activeInstallTask = null
                                installSnapshot = null
                            }
                            if (activeAuthTask != null) {
                                activeAuthTask = null
                                authSnapshot = null
                            }
                            if (activeEngineTask != null || isEnginePreparing || activeEngineLaunchJob != null) {
                                activeEngineLaunchJob?.cancel()
                                activeEngineLaunchJob = null
                                activeEngineTask = null
                                engineSnapshot = null
                                gameEngine.cancelPreparation()
                            }
                            if (activeRuntimeTask != null || downloadingRuntime != null || runtimeDownloadJob != null) {
                                cancelRuntimeDownload()
                            }
                        },
                        screenWidth = screenWidth,
                        screenHeight = screenHeight,
                        backgroundConfig = currentBackground,
                        sharedTimeSeconds = sharedTimeSeconds,
                        sceneGraphicsLayer = sceneGraphicsLayer,
                        blurredBackdropLayer = progressBackdropLayer,
                        backdropRegionLeftPx = regionLeftPx,
                        backdropRegionTopPx = regionTopPx,
                        topInset = 6.dp,
                    )
                }
            }

            // 4b. Seamless Play-Button-to-Fullscreen resize transition overlay when launching GameActivity
            if (isPlayTransitionActive || playLaunchExpand.value > 0f) {
                PlayLaunchExpandOverlay(
                    fraction = playLaunchExpand.value,
                    playButtonPosInRoot = playButtonPosInRoot,
                    playButtonSizePx = playButtonSizePx,
                    instanceName = launchingInstanceName,
                    screenWidth = screenWidth,
                    screenHeight = screenHeight,
                    backgroundConfig = currentBackground,
                    sharedTimeSeconds = sharedTimeSeconds,
                    blurredBackgroundLayer = sharedPanelBackdropLayer,
                    backgroundRootOffset = backgroundRootOffset,
                    backgroundFrameTick = { backgroundFrameTick },
                )
            }
        }

        // 5. Full-screen 20% opacity + full-screen blur Dialog Overlay (Rename Account, Add Account, Add Instance, Accent Color Picker)
        var isDialogInputFocused by remember(activeDialog) { mutableStateOf(false) }
        FullScreenBlurDialog(
            visible = activeDialog != null,
            isKeyboardActive = isDialogInputFocused,
            onDismiss = { activeDialog = null },
        ) {
            when (val dialog = displayedDialog) {
                is LauncherDialog.RenameAccount -> {
                    val trimmedName = dialogInputText.trim()
                    val renameError = if (trimmedName.isEmpty()) {
                        null
                    } else {
                        validateUsername(
                            username = trimmedName,
                            accounts = accounts,
                            ignoreAccountId = dialog.account.id,
                            accountTypeRes = dialog.account.typeRes,
                        )
                    }
                    LauncherTextInputDialogContent(
                        title = stringResource(R.string.rename_account),
                        value = dialogInputText,
                        onValueChange = { dialogInputText = it },
                        confirmText = stringResource(R.string.action_save),
                        confirmIconRes = R.drawable.ic_check,
                        label = stringResource(R.string.label_username),
                        onFocusChange = { isDialogInputFocused = it },
                        errorText = renameError?.let { stringResource(it.messageRes) },
                        confirmEnabled = trimmedName.isNotEmpty() && renameError == null,
                        onCancel = { activeDialog = null },
                        onConfirm = {
                            if (trimmedName.isNotEmpty() && renameError == null) {
                                accounts = accounts.map {
                                    if (it.id == dialog.account.id) it.copy(username = trimmedName) else it
                                }
                                activeDialog = null
                            }
                        },
                    )
                }
                is LauncherDialog.ConfirmRemoveAccount -> {
                    LauncherConfirmDialogContent(
                        title = stringResource(R.string.dialog_confirm_remove_account_title),
                        message = stringResource(R.string.dialog_confirm_remove_account_message, dialog.account.username),
                        confirmText = stringResource(R.string.action_remove),
                        onCancel = { activeDialog = null },
                        onConfirm = {
                            AccountSkinManager.deleteSkin(context, dialog.account)
                            AccountSkinManager.deleteCape(context, dialog.account, markChecked = false)
                            val remaining = accounts.filterNot { it.id == dialog.account.id }
                            accounts = remaining
                            if (selectedAccountId == dialog.account.id) {
                                selectedAccountId = remaining.firstOrNull()?.id.orEmpty()
                            }
                            activeDialog = null
                        },
                    )
                }
                is LauncherDialog.ConfirmRemoveInstance -> {
                    LauncherConfirmDialogContent(
                        title = stringResource(R.string.dialog_confirm_remove_instance_title),
                        message = stringResource(R.string.dialog_confirm_remove_instance_message, dialog.instance.name),
                        confirmText = stringResource(R.string.action_remove),
                        onCancel = { activeDialog = null },
                        onConfirm = {
                            instanceManager.removeInstance(dialog.instance.id)
                            val remaining = instanceManager.loadInstances()
                            instances = remaining
                            if (selectedInstanceId == dialog.instance.id) {
                                selectedInstanceId = remaining.firstOrNull()?.id.orEmpty()
                            }
                            activeDialog = null
                        },
                    )
                }
                is LauncherDialog.ConfirmRemoveRuntime -> {
                    LauncherConfirmDialogContent(
                        title = stringResource(R.string.dialog_confirm_remove_runtime_title),
                        message = stringResource(R.string.dialog_confirm_remove_runtime_message, dialog.runtime.displayName),
                        confirmText = stringResource(R.string.action_remove),
                        onCancel = { activeDialog = null },
                        onConfirm = {
                            activeDialog = null
                            deleteInstalledRuntime(dialog.runtime)
                        },
                    )
                }
                is LauncherDialog.ConfirmRemovePlugin -> {
                    LauncherConfirmDialogContent(
                        title = stringResource(R.string.dialog_confirm_remove_plugin_title),
                        message = stringResource(R.string.dialog_confirm_remove_plugin_message, dialog.plugin.displayName),
                        confirmText = stringResource(R.string.action_remove),
                        onCancel = { activeDialog = null },
                        onConfirm = {
                            val targetPlugin = dialog.plugin
                            activeDialog = null
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) {
                                    gameEngine.rendererManager.deletePlugin(targetPlugin.id)
                                }
                                refreshRenderersAndSelection()
                            }
                        },
                    )
                }
                is LauncherDialog.ConfirmRemoveVulkanDriver -> {
                    LauncherConfirmDialogContent(
                        title = stringResource(R.string.dialog_confirm_remove_vulkan_driver_title),
                        message = stringResource(R.string.dialog_confirm_remove_vulkan_driver_message, dialog.driver.displayName),
                        confirmText = stringResource(R.string.action_remove),
                        onCancel = { activeDialog = null },
                        onConfirm = {
                            val targetDriver = dialog.driver
                            activeDialog = null
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) {
                                    gameEngine.vulkanDriverManager.deleteDriver(targetDriver.id)
                                }
                                refreshVulkanDriversAndSelection()
                            }
                        },
                    )
                }
                is LauncherDialog.ChooseAccountType -> {
                    ChooseAccountTypeDialogContent(
                        onSelectOffline = {
                            // Start with an empty name; Add stays disabled until one is typed.
                            dialogInputText = ""
                            isDialogInputFocused = false
                            activeDialog = LauncherDialog.AddOfflineAccount
                        },
                        onSelectMicrosoft = {
                            activeDialog = null
                            isMicrosoftLoginOpen = true
                        },
                    )
                }
                is LauncherDialog.AddOfflineAccount -> {
                    val trimmedName = dialogInputText.trim()
                    val addError = if (trimmedName.isEmpty()) {
                        null
                    } else {
                        validateUsername(
                            username = trimmedName,
                            accounts = accounts,
                            accountTypeRes = R.string.account_type_offline,
                        )
                    }
                    LauncherTextInputDialogContent(
                        title = stringResource(R.string.dialog_add_offline_account_title),
                        value = dialogInputText,
                        onValueChange = { dialogInputText = it },
                        confirmText = stringResource(R.string.action_add),
                        confirmIconRes = R.drawable.ic_add,
                        label = stringResource(R.string.label_username),
                        onFocusChange = { isDialogInputFocused = it },
                        errorText = addError?.let { stringResource(it.messageRes) },
                        confirmEnabled = trimmedName.isNotEmpty() && addError == null,
                        onCancel = { activeDialog = null },
                        onConfirm = {
                            if (trimmedName.isNotEmpty() && addError == null) {
                                val newAcc = LauncherAccount(
                                    id = "acc_${System.currentTimeMillis()}_${accounts.size}",
                                    username = trimmedName,
                                    typeRes = R.string.account_type_offline,
                                )
                                accounts = accounts + newAcc
                                selectedAccountId = newAcc.id
                                activeDialog = null
                            }
                        },
                    )
                }
                is LauncherDialog.AddInstance -> {
                    AddInstanceDialogContent(
                        onFocusChange = { isDialogInputFocused = it },
                        existingInstanceNames = buildSet {
                            instances.forEach { add(it.name) }
                            activeInstallTask?.instanceName?.let { add(it) }
                        },
                        onCancel = { activeDialog = null },
                        onInstall = { loaderType, mcVersion, loaderVersion, enteredName ->
                            val fallbackName = if (loaderType == InstanceLoaderType.FABRIC && loaderVersion != null) {
                                context.getString(R.string.instance_fabric_format, mcVersion, loaderVersion)
                            } else {
                                context.getString(R.string.instance_vanilla_format, mcVersion)
                            }
                            val instanceName = enteredName.trim().ifEmpty { fallbackName }
                            isProgressBarExpanded = false
                            installSnapshot = null
                            activeInstallTask = InstanceInstallTask(
                                id = "inst_${System.currentTimeMillis()}",
                                instanceName = instanceName,
                                loaderType = loaderType,
                                mcVersion = mcVersion,
                                loaderVersion = loaderVersion,
                            )
                            activeDialog = null
                        },
                    )
                }
                is LauncherDialog.PickAccentColor -> {
                    AccentColorPickerDialogContent(
                        initialColor = dialog.initialColor,
                        onFocusChange = { isDialogInputFocused = it },
                        onCancel = { activeDialog = null },
                        onApply = { finalColor ->
                            accentColor = finalColor
                            appearancePrefs.saveAccentColor(finalColor)
                            activeDialog = null
                        },
                    )
                }
                null -> Unit
            }
        }

        if (isMicrosoftLoginOpen) {
            MicrosoftLoginScreen(
                onClose = { isMicrosoftLoginOpen = false },
                onCodeCaptured = { code ->
                    isMicrosoftLoginOpen = false
                    startMicrosoftAuthVerification(code)
                },
            )
        }
    }
    }
    }
}

/**
 * Reusable full-screen dialog container that covers the entire screen (`fillMaxSize()`)
 * at 20% opacity (`alpha = 0.20f`) over the full-screen blurred UI.
 * Pulls content up when the soft keyboard opens (`.imePadding()`) and closes the keyboard
 * when tapping anywhere while the keyboard is open.
 */
@Composable
fun FullScreenBlurDialog(
    visible: Boolean,
    isKeyboardActive: Boolean = false,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = LauncherTheme.colors
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0 || isKeyboardActive

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        ) + scaleIn(
            initialScale = 0.86f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = 400f,
            ),
        ) + slideInVertically(
            animationSpec = spring(
                dampingRatio = 0.76f,
                stiffness = 400f,
            ),
            initialOffsetY = { fullHeight -> fullHeight / 7 },
        ),
        exit = fadeOut(
            animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        ) + scaleOut(
            targetScale = 0.90f,
            animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        ) + slideOutVertically(
            animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
            targetOffsetY = { fullHeight -> fullHeight / 10 },
        ),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.dialogScrim)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        if (isImeVisible) {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        } else {
                            onDismiss()
                        }
                    },
                )
                .imePadding()
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = 400f,
                    ),
                )
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun DomreiActionButtonIcon(
    @DrawableRes iconRes: Int,
    contentDescription: String? = null,
    size: Dp = 14.dp,
) {
    Icon(
        painter = painterResource(id = iconRes),
        contentDescription = contentDescription,
        tint = LocalContentColor.current,
        modifier = Modifier.size(size),
    )
}

@Composable
private fun LauncherTextInputDialogContent(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    confirmText: String,
    label: String,
    confirmIconRes: Int? = null,
    onFocusChange: (Boolean) -> Unit = {},
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    errorText: String? = null,
    confirmEnabled: Boolean = true,
) {
    val colors = LauncherTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val modalShape = DomreiUiTheme.shapes.container
    Column(
        modifier = Modifier
            .width(320.dp)
            .clip(modalShape)
            .background(colors.dialogSurface)
            .border(1.dp, colors.borderModal, modalShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    // Tapping anywhere on the dialog card outside the text field closes the soft keyboard
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                },
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        DomreiTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            errorText = errorText?.takeIf { it.isNotBlank() },
            onFocusChange = onFocusChange,
            onDone = {
                focusManager.clearFocus(force = true)
                keyboardController?.hide()
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DomreiButton(
                text = stringResource(R.string.action_cancel),
                variant = DomreiButtonVariant.SUBTLE,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 13.dp)
                },
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onCancel()
                },
            )
            DomreiButton(
                text = confirmText,
                variant = DomreiButtonVariant.PRIMARY,
                enabled = confirmEnabled,
                leadingContent = confirmIconRes?.let { iconRes ->
                    { DomreiActionButtonIcon(iconRes = iconRes, size = 14.dp) }
                },
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onConfirm()
                },
            )
        }
    }
}

@Composable
private fun LauncherConfirmDialogContent(
    title: String,
    message: String,
    confirmText: String,
    confirmIconRes: Int? = R.drawable.ic_remove,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = LauncherTheme.colors
    val modalShape = DomreiUiTheme.shapes.container

    Column(
        modifier = Modifier
            .width(320.dp)
            .clip(modalShape)
            .background(colors.dialogSurface)
            .border(1.dp, colors.borderModal, modalShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        Text(
            text = message,
            color = colors.textSubtle,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DomreiButton(
                text = stringResource(R.string.action_cancel),
                variant = DomreiButtonVariant.SUBTLE,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 13.dp)
                },
                onClick = onCancel,
            )
            DomreiButton(
                text = confirmText,
                variant = DomreiButtonVariant.DANGER,
                leadingContent = confirmIconRes?.let { iconRes ->
                    { DomreiActionButtonIcon(iconRes = iconRes, size = 14.dp) }
                },
                onClick = onConfirm,
            )
        }
    }
}

@Composable
private fun ChooseAccountTypeDialogContent(
    onSelectOffline: () -> Unit,
    onSelectMicrosoft: () -> Unit,
) {
    val colors = LauncherTheme.colors
    val modalShape = DomreiUiTheme.shapes.container

    Column(
        modifier = Modifier
            .width(360.dp)
            .clip(modalShape)
            .background(colors.dialogSurface)
            .border(1.dp, colors.borderModal, modalShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.add_account),
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        // Two options side by side: Left = Offline, Right = Microsoft
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Left Option: {disconnected_icon} Offline
            AccountTypeOptionCard(
                modifier = Modifier.weight(1f),
                iconRes = R.drawable.ic_offline,
                title = stringResource(R.string.account_type_offline_name),
                iconTint = colors.iconPrimary,
                onClick = onSelectOffline,
            )

            // Right Option: {Microsoft_logo} Microsoft
            AccountTypeOptionCard(
                modifier = Modifier.weight(1f),
                iconRes = R.drawable.ic_microsoft,
                title = stringResource(R.string.account_type_microsoft_name),
                iconTint = Color.Unspecified,
                onClick = onSelectMicrosoft,
            )
        }
    }
}

@Composable
private fun AccountTypeOptionCard(
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int,
    title: String,
    iconTint: Color = Color.Unspecified,
    onClick: () -> Unit,
) {
    val colors = LauncherTheme.colors

    DomreiCard(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = 18.dp, horizontal = 12.dp),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MicrosoftLoginScreen(
    onClose: () -> Unit,
    onCodeCaptured: (String) -> Unit,
) {
    val colors = LauncherTheme.colors
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isLoadingPage by remember { mutableStateOf(true) }

    BackHandler(enabled = true) {
        if (webViewRef?.canGoBack() == true) {
            webViewRef?.goBack()
        } else {
            onClose()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E1E1E)),
    ) {
        // Full-screen WebView
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        cacheMode = WebSettings.LOAD_NO_CACHE
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        setSupportZoom(true)
                        builtInZoomControls = true
                        displayZoomControls = false
                        userAgentString = "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                    }
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                    clearHistory()
                    clearCache(true)
                    clearFormData()

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                            if (MicrosoftAuthenticator.isRedirectUrl(url)) {
                                val code = MicrosoftAuthenticator.extractCode(url)
                                if (!code.isNullOrBlank()) {
                                    view.stopLoading()
                                    onCodeCaptured(code)
                                    return true
                                }
                                if (url.contains("error=") || url.contains("res=cancel")) {
                                    onClose()
                                    return true
                                }
                            }
                            return false
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoadingPage = true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoadingPage = false
                        }
                    }

                    loadUrl(MicrosoftAuthenticator.LOGIN_URL)
                    webViewRef = this
                }
            },
        )

        // Page Loading Progress Bar at top edge
        if (isLoadingPage) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.TopCenter),
                color = colors.accent,
                trackColor = colors.transparent,
            )
        }

        // Floating Close Button at top-right
        val closeShape = DomreiUiTheme.shapes.control
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 16.dp, end = 16.dp)
                .size(36.dp)
                .clip(closeShape)
                .background(Color(0x99000000))
                .border(1.dp, Color(0x33FFFFFF), closeShape)
                .domreiPressClickable(
                    pressScale = 0.90f,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_cancel),
                contentDescription = stringResource(R.string.action_cancel),
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private fun Modifier.pointerDragPosition(
    onPosition: (Offset, IntSize) -> Unit,
): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        onPosition(down.position, size)
        drag(down.id) { change ->
            change.consume()
            onPosition(change.position, size)
        }
    }
}

@Composable
private fun AccentColorPickerDialogContent(
    initialColor: Color,
    onFocusChange: (Boolean) -> Unit = {},
    onCancel: () -> Unit,
    onApply: (Color) -> Unit,
) {
    val colors = LauncherTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Keep preview state local so scrubbing never recomposes the root theme or invalidates
    // the full-screen blur behind the modal dialog.
    val initialHsv = remember(initialColor) { colorToHsv(initialColor) }
    var hue by remember(initialColor) { androidx.compose.runtime.mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(initialColor) { androidx.compose.runtime.mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember(initialColor) { androidx.compose.runtime.mutableFloatStateOf(initialHsv[2]) }
    var previewColor by remember(initialColor) { mutableStateOf(initialColor) }
    var hexInput by remember(initialColor) { mutableStateOf(formatColorHex(initialColor)) }

    fun updateFromHsv(newH: Float = hue, newS: Float = saturation, newV: Float = brightness) {
        val normalizedH = ((newH % 360f) + 360f) % 360f
        val clampedS = newS.coerceIn(0f, 1f)
        val clampedV = newV.coerceIn(0f, 1f)
        if (normalizedH == hue && clampedS == saturation && clampedV == brightness) return
        hue = normalizedH
        saturation = clampedS
        brightness = clampedV
        val picked = hsvToColor(normalizedH, clampedS, clampedV)
        previewColor = picked
        val nextHex = formatColorHex(picked)
        if (hexInput != nextHex) {
            hexInput = nextHex
        }
    }

    val valueMaskBrush = remember {
        Brush.verticalGradient(listOf(LauncherColorTokens.Transparent, LauncherColorTokens.Black))
    }
    val hueSpectrumBrush = remember {
        Brush.horizontalGradient(LauncherColorTokens.HueSpectrum)
    }

    val uiShapes = DomreiUiTheme.shapes
    val modalShape = uiShapes.container
    Column(
        modifier = Modifier
            .width(460.dp)
            .clip(modalShape)
            .background(colors.dialogSurface)
            .border(1.dp, colors.borderModal, modalShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                },
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.dialog_color_picker_title),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )

            // Instant local color comparison preview badge (previous -> selected)
            val swatchPillShape = uiShapes.badge
            Row(
                modifier = Modifier
                    .clip(swatchPillShape)
                    .border(1.dp, colors.borderModal, swatchPillShape),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(20.dp)
                        .background(initialColor),
                )
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(20.dp)
                        .background(previewColor),
                )
            }
        }

        // Interactive 2D Saturation x Value gradient + Hue spectrum + Hex
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 2D Saturation (X) x Brightness (Y) Square
            val pureHueColor = remember(hue) { hsvToColor(hue, 1f, 1f) }
            val huePadBrush = remember(pureHueColor) {
                Brush.horizontalGradient(listOf(LauncherColorTokens.White, pureHueColor))
            }
            val padShape = uiShapes.container
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(132.dp)
                    .clip(padShape)
                    .border(1.dp, colors.borderButton, padShape)
                    .pointerDragPosition { pos, padSize ->
                        if (padSize.width > 0 && padSize.height > 0) {
                            val sx = (pos.x / padSize.width.toFloat()).coerceIn(0f, 1f)
                            val vy = 1f - (pos.y / padSize.height.toFloat()).coerceIn(0f, 1f)
                            updateFromHsv(newS = sx, newV = vy)
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(brush = huePadBrush)
                    drawRect(brush = valueMaskBrush)
                    val cx = saturation * size.width
                    val cy = (1f - brightness) * size.height
                    drawCircle(
                        color = colors.black.copy(alpha = 0.55f),
                        radius = 8.dp.toPx(),
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                    )
                    drawCircle(
                        color = colors.white,
                        radius = 6.5.dp.toPx(),
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                    )
                }
            }

            // Right Controls: Hue bar + Hex input
            Column(
                modifier = Modifier.width(196.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.dialog_color_picker_hue),
                    color = colors.textMuted,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )

                val hueShape = uiShapes.control
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .clip(hueShape)
                        .border(1.dp, colors.borderButton, hueShape)
                        .pointerDragPosition { pos, barSize ->
                            if (barSize.width > 0) {
                                val h = (pos.x / barSize.width.toFloat()).coerceIn(0f, 1f) * 360f
                                updateFromHsv(newH = h)
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(brush = hueSpectrumBrush)
                        val thumbX = (hue / 360f).coerceIn(0f, 1f) * size.width
                        drawCircle(
                            color = colors.black.copy(alpha = 0.50f),
                            radius = 7.dp.toPx(),
                            center = Offset(thumbX, size.height * 0.5f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                        )
                        drawCircle(
                            color = colors.white,
                            radius = 5.5.dp.toPx(),
                            center = Offset(thumbX, size.height * 0.5f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()),
                        )
                    }
                }

                // Hex input using DomreiTextField tinted to previewColor
                DomreiUiTheme(
                    colors = DomreiUiTheme.colors.copy(
                        accent = previewColor,
                    ),
                ) {
                    DomreiTextField(
                        value = hexInput,
                        onValueChange = { next ->
                            val filtered = next.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(9)
                            hexInput = filtered
                            parseHexColorOrNull(filtered)?.let { parsed ->
                                val hsv = colorToHsv(parsed)
                                if (hsv[1] > 0.01f && hsv[2] > 0.01f) {
                                    hue = hsv[0]
                                }
                                saturation = hsv[1]
                                brightness = hsv[2]
                                previewColor = parsed
                            }
                        },
                        label = stringResource(R.string.dialog_color_picker_hex_label),
                        onFocusChange = onFocusChange,
                        onDone = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // Bottom actions: Cancel (left) + Apply (right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DomreiButton(
                text = stringResource(R.string.action_cancel),
                variant = DomreiButtonVariant.SUBTLE,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 13.dp)
                },
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onCancel()
                },
            )

            DomreiUiTheme(
                colors = DomreiUiTheme.colors.copy(
                    accent = if (previewColor.luminance() < 0.22f) colors.textPrimary else previewColor,
                    surfaceControlSelected = previewColor.copy(alpha = 0.22f),
                    borderSelected = previewColor.copy(alpha = 0.58f),
                ),
            ) {
                DomreiButton(
                    text = stringResource(R.string.action_apply),
                    variant = DomreiButtonVariant.PRIMARY,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    leadingContent = {
                        DomreiActionButtonIcon(iconRes = R.drawable.ic_check, size = 14.dp)
                    },
                    onClick = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onApply(previewColor)
                    },
                )
            }
        }
    }
}

/**
 * Multi-step dialog content for "Add Instance":
 * - Step 1: Select Instance Type `[ ({instance} Vanilla)   ({iconfabric} Fabric)   (Other (Not yet)) ]`
 * - Step 2: Select Minecraft Version (bigger dialog, Back button on left, Next on right)
 * - Step 3: Select Fabric Loader Version (if Fabric; bigger dialog, Back button on left, Next on right)
 * - Step 4: Enter Instance Name (Back button on left, Install button on right)
 */
@Composable
private fun AddInstanceDialogContent(
    onFocusChange: (Boolean) -> Unit = {},
    onCancel: () -> Unit,
    existingInstanceNames: Set<String> = emptySet(),
    onInstall: (loaderType: InstanceLoaderType, mcVersion: String, loaderVersion: String?, instanceName: String) -> Unit,
) {
    val colors = LauncherTheme.colors
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var currentStep by remember { mutableStateOf<AddInstanceStep>(AddInstanceStep.SelectType) }
    var selectedFilter by remember { mutableStateOf(MinecraftVersionFilter.RELEASE) }
    var selectedMcVersion by remember { mutableStateOf("") }
    var selectedLoaderVersion by remember { mutableStateOf("") }
    var instanceNameInput by remember { mutableStateOf("") }

    // Official Mojang manifest & Fabric supported game versions state
    var versionManifest by remember { mutableStateOf<MinecraftVersionManifest?>(null) }
    var fabricGameVersions by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoadingVersions by remember { mutableStateOf(false) }
    var versionsError by remember { mutableStateOf<String?>(null) }
    var manifestReloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(manifestReloadKey) {
        isLoadingVersions = true
        versionsError = null
        val manifestResult = OfficialMinecraftApi.fetchVersionManifest(forceRefresh = manifestReloadKey > 0)
        val fabricGamesResult = OfficialMinecraftApi.fetchFabricGameVersions(forceRefresh = manifestReloadKey > 0)
        manifestResult.onSuccess { manifest ->
            versionManifest = manifest
        }.onFailure { err ->
            versionsError = err.message ?: context.getString(R.string.error_loading_versions)
        }
        fabricGamesResult.onSuccess { supported ->
            fabricGameVersions = supported
        }
        isLoadingVersions = false
    }

    // Fabric Loader versions state for the chosen Minecraft version
    val activeLoaderStepMcVersion = (currentStep as? AddInstanceStep.SelectLoaderVersion)?.mcVersion
    var fabricLoaders by remember { mutableStateOf<List<FabricLoaderVersionEntry>>(emptyList()) }
    var isLoadingLoaders by remember { mutableStateOf(false) }
    var loadersError by remember { mutableStateOf<String?>(null) }
    var loaderReloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeLoaderStepMcVersion, loaderReloadKey) {
        val mcVer = activeLoaderStepMcVersion ?: return@LaunchedEffect
        isLoadingLoaders = true
        loadersError = null
        OfficialMinecraftApi.fetchFabricLoaders(mcVer)
            .onSuccess { list ->
                fabricLoaders = list
                if (list.isNotEmpty() && list.none { it.version == selectedLoaderVersion }) {
                    selectedLoaderVersion = list.firstOrNull { it.stable }?.version ?: list.first().version
                }
            }
            .onFailure { err ->
                loadersError = err.message ?: context.getString(R.string.error_loading_versions)
            }
        isLoadingLoaders = false
    }

    // Smoothly morph dialog width so version selection is much bigger and roomier
    val modalWidth by animateDpAsState(
        targetValue = when (currentStep) {
            is AddInstanceStep.SelectMinecraftVersion,
            is AddInstanceStep.SelectLoaderVersion -> 520.dp
            is AddInstanceStep.SelectType -> 420.dp
            is AddInstanceStep.EnterInstanceName -> 380.dp
        },
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = 360f,
        ),
        label = "addInstanceModalWidth",
    )

    val modalShape = DomreiUiTheme.shapes.container
    Box(
        modifier = Modifier
            .width(modalWidth)
            .clip(modalShape)
            .background(colors.dialogSurface)
            .border(1.dp, colors.borderModal, modalShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                },
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                val forward = targetState.stepIndex >= initialState.stepIndex
                (fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(
                        animationSpec = spring(dampingRatio = 0.80f, stiffness = 380f),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 3 else -fullWidth / 3 },
                    ) +
                    scaleIn(initialScale = 0.94f, animationSpec = tween(220)))
                    .togetherWith(
                        fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(
                                animationSpec = tween(170, easing = FastOutSlowInEasing),
                                targetOffsetX = { fullWidth -> if (forward) -fullWidth / 3 else fullWidth / 3 },
                            ) +
                            scaleOut(targetScale = 0.94f, animationSpec = tween(150)),
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "addInstanceStepAnimatedContent",
        ) { step ->
            when (step) {
                is AddInstanceStep.SelectType -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.select_instance_type),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )

                        // Row of [{instance} Vanilla]  [{iconfabric} Fabric]  [Other (Not yet)]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            InstanceLoaderType.entries.forEach { loaderType ->
                                val title = stringResource(loaderType.titleRes)
                                val enabled = loaderType.enabled
                                DomreiCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = if (enabled) {
                                        {
                                            currentStep = AddInstanceStep.SelectMinecraftVersion(loaderType)
                                        }
                                    } else {
                                        null
                                    },
                                    contentPadding = PaddingValues(vertical = 18.dp, horizontal = 8.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        InstanceLoaderIcon(
                                            loaderType = loaderType,
                                            contentDescription = title,
                                            defaultTint = if (enabled) colors.iconPrimary else colors.iconDisabled,
                                            modifier = Modifier.size(30.dp),
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = title,
                                            color = if (enabled) colors.textPrimary else colors.textDisabled,
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (enabled) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DomreiButton(
                                text = stringResource(R.string.action_cancel),
                                variant = DomreiButtonVariant.SUBTLE,
                                leadingContent = {
                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 13.dp)
                                },
                                onClick = onCancel,
                            )
                        }
                    }
                }

                is AddInstanceStep.SelectMinecraftVersion -> {
                    val loaderTitle = stringResource(step.loaderType.titleRes)
                    fun versionsForFilter(filter: MinecraftVersionFilter) =
                        versionManifest?.versions.orEmpty().filter { entry ->
                            val matchesType = entry.matchesFilter(filter)
                            val matchesLoader = if (step.loaderType == InstanceLoaderType.FABRIC && fabricGameVersions.isNotEmpty()) {
                                entry.id in fabricGameVersions
                            } else {
                                true
                            }
                            matchesType && matchesLoader
                        }

                    val filteredVersions = remember(
                        versionManifest,
                        selectedFilter,
                        step.loaderType,
                        fabricGameVersions,
                    ) {
                        versionsForFilter(selectedFilter)
                    }

                    LaunchedEffect(filteredVersions) {
                        if (filteredVersions.isEmpty()) {
                            selectedMcVersion = ""
                        } else if (filteredVersions.none { it.id == selectedMcVersion }) {
                            selectedMcVersion = filteredVersions.first().id
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.select_minecraft_version),
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            DomreiBadge(
                                text = loaderTitle,
                                tone = DomreiBadgeTone.ACCENT,
                                leadingContent = {
                                    InstanceLoaderIcon(
                                        loaderType = step.loaderType,
                                        contentDescription = loaderTitle,
                                        defaultTint = colors.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }

                        // Version Type Filter Chips: Release | Snapshot | Beta / Alpha
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val filterTabs = listOf(
                                MinecraftVersionFilter.RELEASE to R.string.version_filter_release,
                                MinecraftVersionFilter.SNAPSHOT to R.string.version_filter_snapshot,
                                MinecraftVersionFilter.OLD to R.string.version_filter_beta_alpha,
                            )
                            filterTabs.forEach { (filter, labelRes) ->
                                DomreiChip(
                                    label = stringResource(labelRes),
                                    selected = selectedFilter == filter,
                                    onClick = { selectedFilter = filter },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(215.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                isLoadingVersions && versionManifest == null -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            color = colors.accent,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(28.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.loading_versions),
                                            color = colors.textSubtle,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        )
                                    }
                                }
                                versionsError != null && versionManifest == null -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    ) {
                                        Text(
                                            text = versionsError ?: stringResource(R.string.error_loading_versions),
                                            color = colors.errorText,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        DomreiButton(
                                            text = stringResource(R.string.action_retry),
                                            variant = DomreiButtonVariant.PRIMARY,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                                            leadingContent = {
                                                DomreiActionButtonIcon(iconRes = R.drawable.ic_retry, size = 14.dp)
                                            },
                                            onClick = { manifestReloadKey++ },
                                        )
                                    }
                                }
                                else -> {
                                    AnimatedContent(
                                        targetState = selectedFilter,
                                        transitionSpec = {
                                            smoothDirectionalSwitchSpec(
                                                horizontal = true,
                                                forward = targetState.ordinal >= initialState.ordinal,
                                            )
                                        },
                                        label = "versionFilterAnimatedContent",
                                        modifier = Modifier.fillMaxSize(),
                                    ) { activeFilter ->
                                        val versionsForActiveFilter = remember(
                                            versionManifest,
                                            activeFilter,
                                            step.loaderType,
                                            fabricGameVersions,
                                        ) {
                                            versionsForFilter(activeFilter)
                                        }

                                        if (versionsForActiveFilter.isEmpty()) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.no_versions_for_filter),
                                                    color = colors.textDim,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                                )
                                            }
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                items(
                                                    items = versionsForActiveFilter,
                                                    key = { it.id },
                                                ) { entry ->
                                                    val version = entry.id
                                                    val isSelected = version == selectedMcVersion
                                                    val releaseDateLabel = remember(entry.releaseTime) {
                                                        OfficialMinecraftApi.formatReleaseDate(entry.releaseTime)
                                                    }
                                                    VersionSelectionRow(
                                                        label = version,
                                                        releaseDate = releaseDateLabel,
                                                        isSelected = isSelected,
                                                        onClick = {
                                                            selectedMcVersion = version
                                                            if (step.loaderType == InstanceLoaderType.FABRIC) {
                                                                currentStep = AddInstanceStep.SelectLoaderVersion(
                                                                    loaderType = step.loaderType,
                                                                    mcVersion = version,
                                                                )
                                                            } else {
                                                                instanceNameInput = context.getString(R.string.instance_vanilla_format, version)
                                                                currentStep = AddInstanceStep.EnterInstanceName(
                                                                    loaderType = step.loaderType,
                                                                    mcVersion = version,
                                                                    loaderVersion = null,
                                                                )
                                                            }
                                                        },
                                                        leadingIcon = { tint ->
                                                            Icon(
                                                                painter = painterResource(id = R.drawable.ic_instances),
                                                                contentDescription = version,
                                                                tint = tint,
                                                                modifier = Modifier.size(20.dp),
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Left: Back button; Right: Next button
                        val canProceed = selectedMcVersion.isNotEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DomreiButton(
                                text = stringResource(R.string.action_back),
                                variant = DomreiButtonVariant.SUBTLE,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                                leadingContent = {
                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_back, size = 14.dp)
                                },
                                onClick = { currentStep = AddInstanceStep.SelectType },
                            )
                            DomreiButton(
                                text = stringResource(R.string.action_next),
                                variant = DomreiButtonVariant.PRIMARY,
                                enabled = canProceed,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                                trailingContent = {
                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_next, size = 14.dp)
                                },
                                onClick = {
                                    if (step.loaderType == InstanceLoaderType.FABRIC) {
                                        currentStep = AddInstanceStep.SelectLoaderVersion(
                                            loaderType = step.loaderType,
                                            mcVersion = selectedMcVersion,
                                        )
                                    } else {
                                        instanceNameInput = context.getString(R.string.instance_vanilla_format, selectedMcVersion)
                                        currentStep = AddInstanceStep.EnterInstanceName(
                                            loaderType = step.loaderType,
                                            mcVersion = selectedMcVersion,
                                            loaderVersion = null,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                is AddInstanceStep.SelectLoaderVersion -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.select_loader_version),
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            DomreiBadge(
                                text = step.mcVersion,
                                tone = DomreiBadgeTone.ACCENT,
                                leadingContent = {
                                    InstanceLoaderIcon(
                                        loaderType = InstanceLoaderType.FABRIC,
                                        contentDescription = step.mcVersion,
                                        defaultTint = colors.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(235.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                isLoadingLoaders -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            color = colors.accent,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(28.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.loading_fabric_loaders),
                                            color = colors.white.copy(alpha = 0.80f),
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                        )
                                    }
                                }
                                loadersError != null && fabricLoaders.isEmpty() -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                    ) {
                                        Text(
                                            text = loadersError ?: stringResource(R.string.error_loading_versions),
                                            color = colors.errorText,
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        DomreiButton(
                                            text = stringResource(R.string.action_retry),
                                            variant = DomreiButtonVariant.PRIMARY,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                                            leadingContent = {
                                                DomreiActionButtonIcon(iconRes = R.drawable.ic_retry, size = 14.dp)
                                            },
                                            onClick = { loaderReloadKey++ },
                                        )
                                    }
                                }
                                fabricLoaders.isEmpty() -> {
                                    Text(
                                        text = stringResource(R.string.no_versions_for_filter),
                                        color = colors.white.copy(alpha = 0.70f),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    )
                                }
                                else -> {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        items(
                                            items = fabricLoaders,
                                            key = { it.version },
                                        ) { loaderEntry ->
                                            val loaderVer = loaderEntry.version
                                            val isSelected = loaderVer == selectedLoaderVersion
                                            val releaseDateLabel = remember(loaderEntry.releaseTime) {
                                                OfficialMinecraftApi.formatReleaseDate(loaderEntry.releaseTime)
                                            }
                                            VersionSelectionRow(
                                                label = loaderVer,
                                                releaseDate = releaseDateLabel,
                                                isSelected = isSelected,
                                                onClick = {
                                                    selectedLoaderVersion = loaderVer
                                                    instanceNameInput = context.getString(R.string.instance_fabric_short_format, step.mcVersion)
                                                    currentStep = AddInstanceStep.EnterInstanceName(
                                                        loaderType = step.loaderType,
                                                        mcVersion = step.mcVersion,
                                                        loaderVersion = loaderVer,
                                                    )
                                                },
                                                leadingIcon = { tint ->
                                                    InstanceLoaderIcon(
                                                        loaderType = InstanceLoaderType.FABRIC,
                                                        contentDescription = loaderVer,
                                                        defaultTint = tint,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Left: Back button; Right: Next button
                        val canProceedLoader = selectedLoaderVersion.isNotEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DomreiButton(
                                text = stringResource(R.string.action_back),
                                variant = DomreiButtonVariant.SUBTLE,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                                leadingContent = {
                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_back, size = 14.dp)
                                },
                                onClick = {
                                    currentStep = AddInstanceStep.SelectMinecraftVersion(step.loaderType)
                                },
                            )
                            DomreiButton(
                                text = stringResource(R.string.action_next),
                                variant = DomreiButtonVariant.PRIMARY,
                                enabled = canProceedLoader,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                                trailingContent = {
                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_next, size = 14.dp)
                                },
                                onClick = {
                                    instanceNameInput = context.getString(R.string.instance_fabric_short_format, step.mcVersion)
                                    currentStep = AddInstanceStep.EnterInstanceName(
                                        loaderType = step.loaderType,
                                        mcVersion = step.mcVersion,
                                        loaderVersion = selectedLoaderVersion,
                                    )
                                },
                            )
                        }
                    }
                }

                is AddInstanceStep.EnterInstanceName -> {
                    val badgeText = if (step.loaderType == InstanceLoaderType.FABRIC && step.loaderVersion != null) {
                        context.getString(R.string.instance_fabric_format, step.mcVersion, step.loaderVersion)
                    } else {
                        step.mcVersion
                    }
                    // Install stays disabled while the name is empty; typed names must also be unique.
                    val trimmedInstanceName = instanceNameInput.trim()
                    val isDuplicateName = trimmedInstanceName.isNotEmpty() &&
                        existingInstanceNames.any { it.equals(trimmedInstanceName, ignoreCase = true) }
                    val canInstall = trimmedInstanceName.isNotEmpty() && !isDuplicateName

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.enter_instance_name),
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            DomreiBadge(
                                text = badgeText,
                                tone = DomreiBadgeTone.ACCENT,
                                leadingContent = {
                                    InstanceLoaderIcon(
                                        loaderType = step.loaderType,
                                        contentDescription = badgeText,
                                        defaultTint = colors.accent,
                                        modifier = Modifier.size(14.dp),
                                    )
                                },
                            )
                        }

                        DomreiTextField(
                            value = instanceNameInput,
                            onValueChange = { instanceNameInput = it },
                            label = stringResource(R.string.label_instance_name),
                            errorText = if (isDuplicateName) stringResource(R.string.instance_name_duplicate) else null,
                            onFocusChange = onFocusChange,
                            onDone = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                onFocusChange(false)
                            },
                        )

                        // Left: Back button; Right: Install button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DomreiButton(
                                text = stringResource(R.string.action_back),
                                variant = DomreiButtonVariant.SUBTLE,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                                leadingContent = {
                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_back, size = 14.dp)
                                },
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    onFocusChange(false)
                                    currentStep = if (step.loaderType == InstanceLoaderType.FABRIC) {
                                        AddInstanceStep.SelectLoaderVersion(step.loaderType, step.mcVersion)
                                    } else {
                                        AddInstanceStep.SelectMinecraftVersion(step.loaderType)
                                    }
                                },
                            )
                            DomreiButton(
                                text = stringResource(R.string.action_install),
                                variant = DomreiButtonVariant.PRIMARY,
                                enabled = canInstall,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                                leadingContent = {
                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_install, size = 14.dp)
                                },
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    onFocusChange(false)
                                    onInstall(
                                        step.loaderType,
                                        step.mcVersion,
                                        step.loaderVersion,
                                        instanceNameInput,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shared selectable version list row used by both Minecraft version and loader version pickers.
 */
@Composable
private fun VersionSelectionRow(
    label: String,
    releaseDate: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    leadingIcon: @Composable (tint: Color) -> Unit,
) {
    val colors = LauncherTheme.colors
    val rowTextColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.textPrimary,
        animationSpec = tween(180),
        label = "versionRowText",
    )
    val dateTextColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.textSubtle,
        animationSpec = tween(180),
        label = "versionDateText",
    )

    DomreiCard(
        selected = isSelected,
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leadingIcon(rowTextColor)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                color = rowTextColor,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (releaseDate.isNotEmpty()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = releaseDate,
                color = dateTextColor,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
        }
    }
}

@Composable
private fun ProgressTaskIcon(
    task: InstanceInstallTask,
    contentDescription: String,
    defaultTint: Color,
    size: Dp,
) {
    if (task.customIconRes != null) {
        if (task.customIconTint) {
            Icon(
                painter = painterResource(id = task.customIconRes),
                contentDescription = contentDescription,
                tint = defaultTint,
                modifier = Modifier.size(size),
            )
        } else {
            Image(
                painter = painterResource(id = task.customIconRes),
                contentDescription = contentDescription,
                modifier = Modifier.size(size),
            )
        }
    } else {
        InstanceLoaderIcon(
            loaderType = task.loaderType,
            contentDescription = contentDescription,
            defaultTint = defaultTint,
            modifier = Modifier.size(size),
        )
    }
}

/**
 * Dynamic Island-style install progress indicator named [ProgressBar].
 * - Compact pill at the top-center of the screen showing live progress percentage & bar.
 * - Tap it to smoothly morph/expand into a detailed view showing what files it is currently downloading!
 */
@Composable
fun ProgressBar(
    task: InstanceInstallTask,
    snapshot: InstallProgressSnapshot?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    screenWidth: Dp,
    screenHeight: Dp,
    backgroundConfig: BackgroundConfig,
    sharedTimeSeconds: State<Float>,
    modifier: Modifier = Modifier,
    onCancelTask: () -> Unit = {},
    sceneGraphicsLayer: GraphicsLayer? = null,
    blurredBackdropLayer: GraphicsLayer? = null,
    backdropRegionLeftPx: Float = 0f,
    backdropRegionTopPx: Float = 0f,
    topInset: Dp = 6.dp,
) {
    val rawProgress = (snapshot?.progress ?: 0f).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
        label = "dynamicIslandProgress",
    )
    val percentInt = (animatedProgress * 100f).toInt().coerceIn(0, 100)
    val isComplete = snapshot?.isComplete == true || rawProgress >= 0.999f
    val hasError = snapshot?.errorMessage != null

    val files = snapshot?.files.orEmpty()
    val currentFileName = snapshot?.currentFileName
        ?: "versions/${task.mcVersion}/${task.mcVersion}.json"
    val totalMb = (snapshot?.totalMb ?: 0f).coerceAtLeast(0f)
    val downloadedMb = (snapshot?.downloadedMb ?: 0f).coerceIn(0f, totalMb.coerceAtLeast(0f))
    val speedMbPerSec = (snapshot?.speedMbPerSec ?: 0f).coerceAtLeast(0f)
    val showTransferMetrics = (task.isInstanceInstall || snapshot?.hasTransferMetrics == true) &&
        totalMb > 0f

    val statusTitle = when {
        hasError -> stringResource(
            task.errorTitleFormatRes
                ?: if (task.isInstanceInstall) R.string.install_failed_format else R.string.launch_failed_format,
            snapshot?.errorMessage.orEmpty(),
        )
        !snapshot?.statusTitle.isNullOrBlank() -> snapshot!!.statusTitle!!
        !task.customStatusTitle.isNullOrBlank() -> task.customStatusTitle
        isComplete -> stringResource(R.string.install_complete_format, task.instanceName)
        else -> stringResource(R.string.installing_instance_format, task.instanceName)
    }

    val transferSummary = if (showTransferMetrics) {
        stringResource(
            R.string.download_speed_format,
            String.format(Locale.US, "%.1f", downloadedMb),
            String.format(Locale.US, "%.1f", totalMb),
            String.format(Locale.US, "%.1f", speedMbPerSec),
        )
    } else {
        null
    }

    val compactSubtitle = when {
        hasError -> snapshot?.currentFileName?.takeIf {
            it.isNotBlank() && it != snapshot.errorMessage
        }
        !snapshot?.statusSubtitle.isNullOrBlank() -> snapshot!!.statusSubtitle!!
        transferSummary != null -> transferSummary
        !task.isInstanceInstall && !snapshot?.currentFileName.isNullOrBlank() -> snapshot?.currentFileName
        else -> null
    }?.takeIf { it != statusTitle }

    val expandedSubtitle = when {
        hasError -> task.instanceName.takeIf { it.isNotBlank() }
        snapshot?.statusSubtitle != null && !showTransferMetrics && snapshot.statusSubtitle != statusTitle ->
            snapshot.statusSubtitle
        task.loaderType == InstanceLoaderType.FABRIC && !task.loaderVersion.isNullOrBlank() ->
            "${task.instanceName} • Fabric ${task.loaderVersion} (${task.mcVersion})"
        task.isInstanceInstall || (!task.instanceName.isNullOrBlank() && !statusTitle.contains(task.instanceName)) ->
            "${task.instanceName} • ${task.mcVersion}"
        else -> null
    }?.takeIf { it.isNotBlank() && it != statusTitle }

    val expandedHeight = minOf(
        PROGRESS_BAR_EXPANDED_HEIGHT,
        (screenHeight - 16.dp).coerceAtLeast(180.dp),
    )
    val morphSpec = spring<Dp>(
        dampingRatio = 0.78f,
        stiffness = 360f,
    )
    val compactTargetWidth = minOf(356.dp, (screenWidth - 24.dp).coerceAtLeast(260.dp))
    val expandedTargetWidth = minOf(432.dp, (screenWidth - 24.dp).coerceAtLeast(300.dp))
    val compactTargetHeight = if (!compactSubtitle.isNullOrBlank()) 46.dp else 40.dp
    val islandWidth by animateDpAsState(
        targetValue = if (expanded) expandedTargetWidth else compactTargetWidth,
        animationSpec = morphSpec,
        label = "islandWidth",
    )
    val islandHeight by animateDpAsState(
        targetValue = if (expanded) expandedHeight else compactTargetHeight,
        animationSpec = morphSpec,
        label = "islandHeight",
    )
    val uiShapes = DomreiUiTheme.shapes
    val cornerRadius by animateDpAsState(
        targetValue = if (expanded) 8.dp else 7.dp,
        animationSpec = morphSpec,
        label = "islandCornerRadius",
    )
    val islandShape = RoundedCornerShape(cornerRadius)

    val colors = LauncherTheme.colors
    val statusAccentColor = if (hasError) colors.error else colors.accent
    val progressGradient = if (hasError) {
        listOf(colors.errorStrong, colors.error)
    } else {
        listOf(colors.accentSecondary, colors.accent)
    }

    Box(
        modifier = modifier
            .width(islandWidth)
            .height(islandHeight)
            .domreiPressClickable(
                pressScale = 0.96f,
                onClick = onToggleExpand,
            )
            .clip(islandShape),
    ) {
        // 1. Real-time Gaussian Blurred Backdrop Layer (draws the synchronously blurred
        // top-center capture of live underlying panels: Account, Instances, Settings, etc.)
        if (blurredBackdropLayer != null) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val pillLeftPx = (screenWidth.toPx() - size.width) * 0.5f
                val pillTopPx = topInset.toPx()
                translate(
                    left = backdropRegionLeftPx - pillLeftPx,
                    top = backdropRegionTopPx - pillTopPx,
                ) {
                    drawLayer(blurredBackdropLayer)
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layout { measurable, constraints ->
                        val wPx = screenWidth.roundToPx().coerceAtLeast(constraints.maxWidth)
                        val hPx = screenHeight.roundToPx().coerceAtLeast(constraints.maxHeight)
                        val offsetX = -((wPx - constraints.maxWidth) / 2)
                        val offsetY = -topInset.roundToPx()
                        val placeable = measurable.measure(Constraints.fixed(wPx, hPx))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(offsetX, offsetY)
                        }
                    }
                    .blur(
                        radius = 10.dp,
                        edgeTreatment = BlurredEdgeTreatment.Rectangle,
                    ),
            ) {
                LauncherBackground(
                    modifier = Modifier.fillMaxSize(),
                    config = backgroundConfig,
                    sharedTimeSeconds = sharedTimeSeconds,
                )

                if (sceneGraphicsLayer != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                drawLayer(sceneGraphicsLayer)
                            },
                    )
                }
            }
        }

        // Frosted glass tint kept outside BlurEffect so underlying panel cards stay legible;
        // stronger fallback opacity on API < 31 where RenderEffect blur is unavailable.
        val glassTintBrush = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Brush.verticalGradient(
                0.0f to colors.progressBackdropTop,
                0.5f to colors.progressBackdropMid,
                1.0f to colors.progressBackdropBottom,
            )
        } else {
            Brush.verticalGradient(
                0.0f to colors.progressBackdropLegacyTop,
                0.5f to colors.progressBackdropLegacyMid,
                1.0f to colors.progressBackdropLegacyBottom,
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(glassTintBrush),
        )

        // 2. Frosted glass outer border
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        0.0f to statusAccentColor.copy(alpha = 0.48f),
                        0.5f to colors.borderButton,
                        1.0f to colors.white.copy(alpha = 0.30f),
                    ),
                    shape = islandShape,
                ),
        )

        // 3. Foreground Dynamic Island Content
        Crossfade(
            targetState = expanded,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "dynamicIslandProgressBarCrossfade",
        ) { isExpanded ->
            if (!isExpanded) {
                // Compact Dynamic Island Pill
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProgressTaskIcon(
                            task = task,
                            contentDescription = statusTitle,
                            defaultTint = statusAccentColor,
                            size = 18.dp,
                        )
                        Spacer(modifier = Modifier.width(9.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = statusTitle,
                                color = if (hasError) colors.errorText else colors.textPrimary,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.15.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!compactSubtitle.isNullOrBlank()) {
                                Text(
                                    text = compactSubtitle,
                                    color = when {
                                        hasError -> colors.errorText.copy(alpha = 0.85f)
                                        showTransferMetrics -> statusAccentColor.copy(alpha = 0.92f)
                                        else -> colors.textMuted
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = if (showTransferMetrics && !hasError) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        letterSpacing = 0.1.sp,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(46.dp)
                                .height(5.dp)
                                .clip(uiShapes.badge)
                                .background(colors.surfaceBadge),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedProgress)
                                    .clip(uiShapes.badge)
                                    .background(Brush.horizontalGradient(progressGradient)),
                            )
                        }
                        Text(
                            text = stringResource(R.string.percent_format, percentInt),
                            color = statusAccentColor,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.2.sp,
                            ),
                        )
                    }
                }
            } else {
                // Expanded Dynamic Island Details View: shows real-time file/stage downloads
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Header row: Icon + Title & Subtitle + Percentage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ProgressTaskIcon(
                                task = task,
                                contentDescription = statusTitle,
                                defaultTint = statusAccentColor,
                                size = 18.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = statusTitle,
                                    color = if (hasError) colors.errorText else colors.textPrimary,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.15.sp,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!expandedSubtitle.isNullOrBlank()) {
                                    Text(
                                        text = expandedSubtitle,
                                        color = colors.textMuted,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            lineHeight = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.percent_format, percentInt),
                            color = statusAccentColor,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.2.sp,
                            ),
                        )
                    }

                    // Main Progress Track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(uiShapes.badge)
                            .background(colors.white.copy(alpha = 0.15f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress)
                                .clip(uiShapes.badge)
                                .background(Brush.horizontalGradient(progressGradient)),
                        )
                    }

                    // Current active file & transfer rate row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val statusText = if (task.isInstanceInstall) {
                            stringResource(R.string.downloading_item_format, currentFileName)
                        } else {
                            currentFileName
                        }
                        Text(
                            text = statusText,
                            color = colors.textBody,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (transferSummary != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = transferSummary,
                                color = statusAccentColor.copy(alpha = 0.92f),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }

                    // Detailed per-stage download list
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        files.forEach { item ->
                            val itemDone = isComplete || item.status == DownloadStageStatus.DONE
                            val itemActive = !isComplete && item.status == DownloadStageStatus.DOWNLOADING
                            val itemError = item.status == DownloadStageStatus.ERROR
                            val itemPercent = (item.progress * 100f).toInt().coerceIn(0, 100)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(uiShapes.container)
                                    .background(
                                        when {
                                            itemError -> colors.errorSubtleContainer
                                            itemActive -> colors.surfaceButton
                                            else -> colors.surfaceCardMuted
                                        },
                                    )
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = item.fileName,
                                    color = when {
                                        itemError -> colors.errorText
                                        itemActive -> colors.accent
                                        itemDone -> colors.textMuted
                                        else -> colors.white.copy(alpha = 0.45f)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (itemActive) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        itemError -> stringResource(R.string.download_status_error)
                                        itemDone -> stringResource(R.string.download_status_done)
                                        itemActive -> stringResource(R.string.percent_format, itemPercent)
                                        else -> stringResource(R.string.download_status_waiting)
                                    },
                                    color = when {
                                        itemError -> colors.error
                                        itemDone -> colors.success
                                        itemActive -> colors.accent
                                        else -> colors.textDisabled
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }

                    // Bottom action: Cancel active download / preparation (or dismiss error)
                    val canCancelTask = !isComplete || hasError
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DomreiButton(
                            text = stringResource(R.string.action_cancel),
                            variant = DomreiButtonVariant.DANGER,
                            enabled = canCancelTask,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            leadingContent = {
                                DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 13.dp)
                            },
                            onClick = onCancelTask,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared frosted glass backdrop surface used identically across [UnifiedLeftRailAndPanel] and
 * [RightPlayAndSkinPanel] (Change button, Version panel, and Play button). Draws the single
 * shared fullscreen [blurredBackgroundLayer] translated into this panel's root coordinates so
 * animations, GIFs, and Video backgrounds stay 100% blurred and in sync without spawning duplicate
 * media decoders.
 */
@Composable
private fun BoxScope.FrostedGlassBackdrop(
    blurredBackgroundLayer: GraphicsLayer?,
    backgroundRootOffset: Offset,
    backgroundFrameTick: () -> Int,
    sharedTimeSeconds: State<Float>,
    backgroundConfig: BackgroundConfig,
    screenWidth: Dp,
    screenHeight: Dp,
    fallbackOffsetX: (Int) -> Int,
    fallbackOffsetY: (Int) -> Int,
) {
    val colors = LauncherTheme.colors
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    var panelRootOffset by remember { mutableStateOf(Offset.Zero) }

    if (blurredBackgroundLayer != null) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .clipToBounds()
                .onGloballyPositioned { coords ->
                    if (coords.isAttached) {
                        val pos = coords.positionInRoot()
                        if (pos != panelRootOffset) {
                            panelRootOffset = pos
                        }
                    }
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            sharedTimeSeconds.value
            @Suppress("UNUSED_EXPRESSION")
            backgroundFrameTick()
            translate(
                left = backgroundRootOffset.x - panelRootOffset.x,
                top = backgroundRootOffset.y - panelRootOffset.y,
            ) {
                drawLayer(blurredBackgroundLayer)
            }
        }
    } else {
        Box(
            modifier = Modifier
                .matchParentSize()
                .layout { measurable, constraints ->
                    val wPx = screenWidth.roundToPx().coerceAtLeast(constraints.maxWidth)
                    val hPx = screenHeight.roundToPx().coerceAtLeast(constraints.maxHeight)
                    val offsetX = fallbackOffsetX(constraints.maxWidth)
                    val offsetY = fallbackOffsetY(constraints.maxHeight)
                    val placeable = measurable.measure(Constraints.fixed(wPx, hPx))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(offsetX, offsetY)
                    }
                }
                .blur(
                    radius = 20.dp,
                    edgeTreatment = BlurredEdgeTreatment.Rectangle,
                ),
        ) {
            LauncherBackground(
                modifier = Modifier.fillMaxSize(),
                config = backgroundConfig,
                sharedTimeSeconds = sharedTimeSeconds,
            )
        }
    }

    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.verticalGradient(
                    *colors.glassBackdropStopsFor(supportsBlur = supportsBlur).toTypedArray(),
                ),
            ),
    )
}

/**
 * Unified frosted-glass container that houses BOTH the left Navigation Rail Bar (`84.dp`)
 * and the expandable Destination Panel (`Instances`, `Account`, `Settings`) inside the same `Box`,
 * separated by a vertical divider line (`1.dp`) and animated open/closed via `AnimatedVisibility`.
 */
@Composable
fun UnifiedLeftRailAndPanel(
    selectedDestination: LauncherDestination?,
    onDestinationClick: (LauncherDestination) -> Unit,
    instances: List<LauncherInstance>,
    selectedInstanceId: String,
    onInstanceSelect: (LauncherInstance) -> Unit,
    onAddInstanceClick: () -> Unit,
    onRemoveInstance: (LauncherInstance) -> Unit,
    onReorderInstances: (List<LauncherInstance>) -> Unit = {},
    accounts: List<LauncherAccount>,
    selectedAccountId: String,
    onAccountSelect: (LauncherAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onRequestRenameAccount: (LauncherAccount) -> Unit,
    onRefreshAccount: (LauncherAccount) -> Unit = {},
    onRemoveAccount: (LauncherAccount) -> Unit,
    onReorderAccounts: (List<LauncherAccount>) -> Unit = {},
    wardrobeCapesByAccountId: Map<String, List<MinecraftCape>> = emptyMap(),
    wardrobeSkinUrlsByAccountId: Map<String, String> = emptyMap(),
    wardrobeLabySkinsByAccountId: Map<String, List<LabySkinHistoryItem>> = emptyMap(),
    wardrobeSkinHistoryErrorsByAccountId: Map<String, String?> = emptyMap(),
    wardrobeLoadingAccountId: String? = null,
    wardrobeSkinsLoadingAccountId: String? = null,
    wardrobeBusyAccountId: String? = null,
    wardrobeErrorMessage: String? = null,
    onLoadWardrobeProfile: (LauncherAccount) -> Unit = {},
    onLoadWardrobeSkinHistory: (LauncherAccount) -> Unit = {},
    onUploadWardrobeSkin: (LauncherAccount) -> Unit = {},
    onApplyWardrobeSkin: (LauncherAccount, Bitmap, SkinModel) -> Unit = { _, _, _ -> },
    onChangeWardrobeSkinModel: (LauncherAccount, SkinModel) -> Unit = { _, _ -> },
    onSelectWardrobeCape: (LauncherAccount, MinecraftCape?) -> Unit = { _, _ -> },
    onClearWardrobeError: () -> Unit = {},
    skinRefreshKey: Int = 0,
    accentColor: Color,
    isImportingBackground: Boolean,
    backgroundImportError: String?,
    onPickBackgroundMedia: () -> Unit,
    onResetBackground: () -> Unit,
    onAccentColorChange: (Color) -> Unit,
    onOpenAccentColorPicker: () -> Unit,
    selectedRendererDescriptor: RendererDescriptor,
    availableRenderers: List<RendererDescriptor>,
    onRendererSelect: (RendererDescriptor) -> Unit,
    rendererConfigSpec: RendererConfigSpec,
    rendererConfigState: RendererConfigState,
    rendererConfigSummary: String,
    onRendererConfigStateChange: (RendererConfigState) -> Unit,
    onResetRendererConfig: () -> Unit,
    isImportingRendererPlugin: Boolean = false,
    rendererPluginImportError: String? = null,
    onImportRendererPluginClick: () -> Unit = {},
    onRequestDeletePlugin: (RendererPlugin) -> Unit = {},
    resolutionScale: Int,
    onResolutionScaleChange: (Int) -> Unit,
    requestMaxRefreshRate: Boolean = true,
    onRequestMaxRefreshRateChange: (Boolean) -> Unit = {},
    surfaceVsync: Boolean = false,
    onSurfaceVsyncChange: (Boolean) -> Unit = {},
    useSurfaceViewRendering: Boolean = true,
    onUseSurfaceViewRenderingChange: (Boolean) -> Unit = {},
    sustainedPerformanceMode: Boolean = false,
    onSustainedPerformanceModeChange: (Boolean) -> Unit = {},
    useSystemVulkanDriver: Boolean = false,
    onUseSystemVulkanDriverChange: (Boolean) -> Unit = {},
    selectedVulkanDriverDescriptor: VulkanDriverDescriptor = VulkanDriverDescriptor.defaultOption(),
    availableVulkanDrivers: List<VulkanDriverDescriptor> = listOf(VulkanDriverDescriptor.defaultOption()),
    onVulkanDriverSelect: (VulkanDriverDescriptor) -> Unit = {},
    isImportingVulkanDriver: Boolean = false,
    vulkanDriverImportError: String? = null,
    onImportVulkanDriverClick: () -> Unit = {},
    onRequestDeleteVulkanDriver: (VulkanDriverInfo) -> Unit = {},
    jvmGcMode: JvmGcMode = JvmGcMode.G1_TUNED,
    onJvmGcModeChange: (JvmGcMode) -> Unit = {},
    autoSelectRuntime: Boolean = true,
    onAutoSelectRuntimeChange: (Boolean) -> Unit = {},
    selectedJavaRuntime: JavaRuntimeVersion = JavaPreferences.DEFAULT_RUNTIME,
    onSelectedJavaRuntimeChange: (JavaRuntimeVersion) -> Unit = {},
    memoryBounds: MemoryAllocationBounds = JavaPreferences.computeMemoryBounds(JavaPreferences.FALLBACK_DEVICE_RAM_MB),
    allocatedMemoryMb: Int = memoryBounds.recommendedMemoryMb,
    onAllocatedMemoryChange: (Int) -> Unit = {},
    customJvmArgs: String = "",
    onCustomJvmArgsChange: (String) -> Unit = {},
    onResetCustomJvmArgs: () -> Unit = {},
    installedRuntimes: Map<JavaRuntimeVersion, InstalledJavaRuntime?> = emptyMap(),
    downloadingRuntime: JavaRuntimeVersion? = null,
    runtimeDownloadProgress: Float? = null,
    runtimeDownloadStage: String? = null,
    runtimeErrorByVersion: Map<JavaRuntimeVersion, String> = emptyMap(),
    onDownloadRuntime: (JavaRuntimeVersion) -> Unit = {},
    onReinstallRuntime: (JavaRuntimeVersion) -> Unit = {},
    onCancelRuntimeDownload: () -> Unit = {},
    onRequestDeleteRuntime: (JavaRuntimeVersion) -> Unit = {},
    isImportingRuntime: Boolean = false,
    runtimeImportError: String? = null,
    onImportRuntimeClick: () -> Unit = {},
    screenWidth: Dp,
    screenHeight: Dp,
    backgroundConfig: BackgroundConfig,
    sharedTimeSeconds: State<Float>,
    modifier: Modifier = Modifier,
    blurredBackgroundLayer: GraphicsLayer? = null,
    backgroundRootOffset: Offset = Offset.Zero,
    backgroundFrameTick: () -> Int = { 0 },
    isSuspended: Boolean = false,
) {
    val colors = LauncherTheme.colors
    val outerMargin = 5.dp
    val railWidth = 84.dp
    val unifiedShape = DomreiUiTheme.shapes.container
    val panelWidth = (screenWidth - outerMargin * 2 - railWidth).coerceAtLeast(0.dp)

    // Keep track of the last active destination so the panel content stays rendered while AnimatedVisibility shrinks out
    var displayedDestination by remember { mutableStateOf(selectedDestination ?: LauncherDestination.ACCOUNT) }
    if (selectedDestination != null) {
        displayedDestination = selectedDestination
    }

    Box(
        modifier = modifier
            .padding(outerMargin)
            .fillMaxHeight()
            .clip(unifiedShape),
    ) {
        // 1. Real-time Gaussian Blurred Backdrop Layer shared across all panels
        val outerMarginPx = with(LocalDensity.current) { outerMargin.roundToPx() }
        FrostedGlassBackdrop(
            blurredBackgroundLayer = blurredBackgroundLayer,
            backgroundRootOffset = backgroundRootOffset,
            backgroundFrameTick = backgroundFrameTick,
            sharedTimeSeconds = sharedTimeSeconds,
            backgroundConfig = backgroundConfig,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            fallbackOffsetX = { -outerMarginPx },
            fallbackOffsetY = { -outerMarginPx },
        )

        // 2. Unified frosted glass outer border around the combined Rail + Panel box
        Box(
            modifier = Modifier
                .matchParentSize()
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        *colors.railBorderStops.toTypedArray(),
                    ),
                    shape = unifiedShape,
                ),
        )

        // 3. Foreground Row: [Left Rail Bar] | [AnimatedVisibility(Divider Line + Destination Panel)]
        val railButtonBounds = remember { mutableStateMapOf<LauncherDestination, Pair<Float, Float>>() }
        val railIndicatorCenterY = remember { Animatable(0f) }
        var railWasOpen by remember { mutableStateOf(false) }
        val targetRailBounds = selectedDestination?.let { railButtonBounds[it] }
        LaunchedEffect(selectedDestination, targetRailBounds) {
            if (selectedDestination != null && targetRailBounds != null) {
                val targetCenterY = targetRailBounds.first + targetRailBounds.second * 0.5f
                if (!railWasOpen) {
                    railIndicatorCenterY.snapTo(targetCenterY)
                    railWasOpen = true
                } else {
                    railIndicatorCenterY.animateTo(
                        targetValue = targetCenterY,
                        animationSpec = tween(durationMillis = 280, easing = SmoothTabSwitchEasing),
                    )
                }
            } else if (selectedDestination == null) {
                railWasOpen = false
            }
        }
        val railIndicatorAlpha by animateFloatAsState(
            targetValue = if (selectedDestination != null && targetRailBounds != null) 1f else 0f,
            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
            label = "railIndicatorAlpha",
        )

        Row(
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Side: Navigation Rail Buttons (Instances, Account, Settings) + smooth gliding active indicator
            Box(
                modifier = Modifier
                    .width(railWidth)
                    .fillMaxHeight()
                    .padding(vertical = 12.dp, horizontal = 8.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.Top),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LauncherDestination.entries.forEach { destination ->
                        val isSelected = selectedDestination == destination
                        NavigationRailButton(
                            destination = destination,
                            selected = isSelected,
                            onClick = { onDestinationClick(destination) },
                            modifier = Modifier.onGloballyPositioned { coords ->
                                val bounds = coords.positionInParent().y to coords.size.height.toFloat()
                                if (railButtonBounds[destination] != bounds) {
                                    railButtonBounds[destination] = bounds
                                }
                            },
                        )
                    }
                }

                val indicatorHalfHeightPx = with(LocalDensity.current) { 9.dp.toPx() }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 5.dp)
                        .graphicsLayer {
                            translationY = railIndicatorCenterY.value - indicatorHalfHeightPx
                            alpha = railIndicatorAlpha
                        }
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent),
                )
            }

            // Right Side inside the same Box: Vertical Divider Line + Destination Panel with AnimatedVisibility
            AnimatedVisibility(
                visible = selectedDestination != null,
                enter = fadeIn(
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                ) + expandHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = 340f,
                    ),
                    expandFrom = Alignment.Start,
                ),
                exit = fadeOut(
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                ) + shrinkHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = 380f,
                    ),
                    shrinkTowards = Alignment.Start,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .width(panelWidth)
                        .fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Vertical Divider Line between the Rail Bar side and the Panel side
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(
                                Brush.verticalGradient(
                                    *colors.railDividerStops.toTypedArray(),
                                ),
                            ),
                    )

                    // Panel Content kept warm across tabs with GPU-accelerated directional slide + crossfade
                    WarmDirectionalPageHost(
                        pages = LauncherDestination.entries,
                        selectedPage = displayedDestination,
                        horizontal = false,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) { destination, isTabActive ->
                        when (destination) {
                            LauncherDestination.INSTANCES -> InstancesPanelContent(
                                instances = instances,
                                selectedInstanceId = selectedInstanceId,
                                onInstanceSelect = onInstanceSelect,
                                onAddInstanceClick = onAddInstanceClick,
                                onRemoveInstance = onRemoveInstance,
                                onReorderInstances = onReorderInstances,
                            )
                            LauncherDestination.ACCOUNT -> AccountPanelContent(
                                accounts = accounts,
                                selectedAccountId = selectedAccountId,
                                onAccountSelect = onAccountSelect,
                                onAddAccountClick = onAddAccountClick,
                                onRequestRenameAccount = onRequestRenameAccount,
                                onRefreshAccount = onRefreshAccount,
                                onRemoveAccount = onRemoveAccount,
                                skinRefreshKey = skinRefreshKey,
                                isSuspended = isSuspended || !isTabActive || selectedDestination == null,
                                onReorderAccounts = onReorderAccounts,
                                wardrobeCapesByAccountId = wardrobeCapesByAccountId,
                                wardrobeSkinUrlsByAccountId = wardrobeSkinUrlsByAccountId,
                                wardrobeLabySkinsByAccountId = wardrobeLabySkinsByAccountId,
                                wardrobeSkinHistoryErrorsByAccountId = wardrobeSkinHistoryErrorsByAccountId,
                                wardrobeLoadingAccountId = wardrobeLoadingAccountId,
                                wardrobeSkinsLoadingAccountId = wardrobeSkinsLoadingAccountId,
                                wardrobeBusyAccountId = wardrobeBusyAccountId,
                                wardrobeErrorMessage = wardrobeErrorMessage,
                                onLoadWardrobeProfile = onLoadWardrobeProfile,
                                onLoadWardrobeSkinHistory = onLoadWardrobeSkinHistory,
                                onUploadWardrobeSkin = onUploadWardrobeSkin,
                                onApplyWardrobeSkin = onApplyWardrobeSkin,
                                onChangeWardrobeSkinModel = onChangeWardrobeSkinModel,
                                onSelectWardrobeCape = onSelectWardrobeCape,
                                onClearWardrobeError = onClearWardrobeError,
                            )
                            LauncherDestination.SETTINGS -> SettingsPanelContent(
                                backgroundConfig = backgroundConfig,
                                accentColor = accentColor,
                                isImportingBackground = isImportingBackground,
                                backgroundImportError = backgroundImportError,
                                onPickBackgroundMedia = onPickBackgroundMedia,
                                onResetBackground = onResetBackground,
                                onAccentColorChange = onAccentColorChange,
                                onOpenAccentColorPicker = onOpenAccentColorPicker,
                                selectedRendererDescriptor = selectedRendererDescriptor,
                                availableRenderers = availableRenderers,
                                onRendererSelect = onRendererSelect,
                                rendererConfigSpec = rendererConfigSpec,
                                rendererConfigState = rendererConfigState,
                                rendererConfigSummary = rendererConfigSummary,
                                onRendererConfigStateChange = onRendererConfigStateChange,
                                onResetRendererConfig = onResetRendererConfig,
                                isImportingRendererPlugin = isImportingRendererPlugin,
                                rendererPluginImportError = rendererPluginImportError,
                                onImportRendererPluginClick = onImportRendererPluginClick,
                                onRequestDeletePlugin = onRequestDeletePlugin,
                                resolutionScale = resolutionScale,
                                onResolutionScaleChange = onResolutionScaleChange,
                                requestMaxRefreshRate = requestMaxRefreshRate,
                                onRequestMaxRefreshRateChange = onRequestMaxRefreshRateChange,
                                surfaceVsync = surfaceVsync,
                                onSurfaceVsyncChange = onSurfaceVsyncChange,
                                useSurfaceViewRendering = useSurfaceViewRendering,
                                onUseSurfaceViewRenderingChange = onUseSurfaceViewRenderingChange,
                                sustainedPerformanceMode = sustainedPerformanceMode,
                                onSustainedPerformanceModeChange = onSustainedPerformanceModeChange,
                                useSystemVulkanDriver = useSystemVulkanDriver,
                                onUseSystemVulkanDriverChange = onUseSystemVulkanDriverChange,
                                selectedVulkanDriverDescriptor = selectedVulkanDriverDescriptor,
                                availableVulkanDrivers = availableVulkanDrivers,
                                onVulkanDriverSelect = onVulkanDriverSelect,
                                isImportingVulkanDriver = isImportingVulkanDriver,
                                vulkanDriverImportError = vulkanDriverImportError,
                                onImportVulkanDriverClick = onImportVulkanDriverClick,
                                onRequestDeleteVulkanDriver = onRequestDeleteVulkanDriver,
                                jvmGcMode = jvmGcMode,
                                onJvmGcModeChange = onJvmGcModeChange,
                                autoSelectRuntime = autoSelectRuntime,
                                onAutoSelectRuntimeChange = onAutoSelectRuntimeChange,
                                selectedJavaRuntime = selectedJavaRuntime,
                                onSelectedJavaRuntimeChange = onSelectedJavaRuntimeChange,
                                memoryBounds = memoryBounds,
                                allocatedMemoryMb = allocatedMemoryMb,
                                onAllocatedMemoryChange = onAllocatedMemoryChange,
                                customJvmArgs = customJvmArgs,
                                onCustomJvmArgsChange = onCustomJvmArgsChange,
                                onResetCustomJvmArgs = onResetCustomJvmArgs,
                                installedRuntimes = installedRuntimes,
                                downloadingRuntime = downloadingRuntime,
                                runtimeDownloadProgress = runtimeDownloadProgress,
                                runtimeDownloadStage = runtimeDownloadStage,
                                runtimeErrorByVersion = runtimeErrorByVersion,
                                onDownloadRuntime = onDownloadRuntime,
                                onReinstallRuntime = onReinstallRuntime,
                                onCancelRuntimeDownload = onCancelRuntimeDownload,
                                onRequestDeleteRuntime = onRequestDeleteRuntime,
                                isImportingRuntime = isImportingRuntime,
                                runtimeImportError = runtimeImportError,
                                onImportRuntimeClick = onImportRuntimeClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstancesPanelContent(
    instances: List<LauncherInstance>,
    selectedInstanceId: String,
    onInstanceSelect: (LauncherInstance) -> Unit,
    onAddInstanceClick: () -> Unit,
    onRemoveInstance: (LauncherInstance) -> Unit,
    onReorderInstances: (List<LauncherInstance>) -> Unit = {},
) {
    val colors = LauncherTheme.colors
    val uiShapes = DomreiUiTheme.shapes
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Top-Left "Add Instance" Button
        val addInstanceText = stringResource(R.string.add_instance)
        DomreiButton(
            text = addInstanceText,
            variant = DomreiButtonVariant.SECONDARY,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
            leadingContent = {
                Icon(
                    painter = painterResource(id = R.drawable.ic_add),
                    contentDescription = addInstanceText,
                    tint = colors.iconPrimary,
                    modifier = Modifier.size(20.dp),
                )
            },
            onClick = onAddInstanceClick,
        )

        DomreiDivider()

        // Instances List below "Add Instance" button
        if (instances.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_instances),
                    contentDescription = null,
                    tint = colors.iconMuted,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.no_instances_installed),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        } else {
            val lazyListState = rememberLazyListState()
            val haptic = LocalHapticFeedback.current
            val soundPlayer = LocalLauncherSoundPlayer.current
            // Instance ID whose {•••} options menu is currently expanded
            var openOptionsInstanceId by remember { mutableStateOf<String?>(null) }
            val reorderState = rememberReorderableState(
                listState = lazyListState,
                totalItemsCount = { instances.size },
                onMove = { from, to -> onReorderInstances(instances.reorder(from, to)) },
            )

            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top),
            ) {
                items(
                    count = instances.size,
                    key = { index -> instances[index].id },
                ) { index ->
                    val instance = instances[index]
                    val isDragging = reorderState.isItemDragging(index, instance.id)
                    val itemModifier = if (isDragging) Modifier else Modifier.animateItem()

                    val isSelected = instance.id == selectedInstanceId
                    val isMenuOpen = openOptionsInstanceId == instance.id
                    val instanceName = instance.name
                    val subtitle = if (instance.loaderType == InstanceLoaderType.FABRIC && !instance.loaderVersion.isNullOrBlank()) {
                        stringResource(R.string.instance_subtitle_fabric, instance.mcVersion, instance.loaderVersion)
                    } else {
                        stringResource(R.string.instance_subtitle_vanilla, instance.mcVersion)
                    }
                    val itemShape = uiShapes.container
                    val itemBg by animateColorAsState(
                        targetValue = if (isSelected) colors.surfaceCardSelected else colors.surfaceCard,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "panelInstanceItemBg",
                    )
                    val itemBorder by animateColorAsState(
                        targetValue = if (isSelected) colors.borderSelectedCard else colors.borderSubtle,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "panelInstanceItemBorder",
                    )
                    val titleColor by animateColorAsState(
                        targetValue = if (isSelected) colors.accent else colors.textPrimary,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "panelInstanceTitleColor",
                    )
                    val moreBtnBg by animateColorAsState(
                        targetValue = if (isMenuOpen) colors.surfaceCardSelected else colors.transparent,
                        animationSpec = tween(durationMillis = 180),
                        label = "instanceMoreBtnBg",
                    )
                    val moreBtnRotation by animateFloatAsState(
                        targetValue = if (isMenuOpen) 90f else 0f,
                        animationSpec = spring(
                            dampingRatio = 0.72f,
                            stiffness = 420f,
                        ),
                        label = "instanceMoreBtnRotation",
                    )

                    Box(
                        modifier = itemModifier
                            .fillMaxWidth()
                            .reorderableItem(
                                state = reorderState,
                                key = instance.id,
                                index = index,
                                enabled = instances.size > 1,
                                haptic = haptic,
                                soundPlayer = soundPlayer,
                            ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .domreiPressClickable(
                                    pressScale = 0.98f,
                                    onClick = {
                                        if (!reorderState.isDragging && !reorderState.justFinishedDrag) {
                                            openOptionsInstanceId = null
                                            onInstanceSelect(instance)
                                        }
                                    },
                                )
                                .clip(itemShape)
                                .background(if (isDragging) colors.surfaceCardSelected else itemBg)
                                .border(
                                    width = if (isDragging) 1.5.dp else 1.dp,
                                    color = if (isDragging) colors.accent else itemBorder,
                                    shape = itemShape,
                                )
                                .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                InstanceLoaderIcon(
                                    loaderType = instance.loaderType,
                                    contentDescription = instanceName,
                                    defaultTint = titleColor,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = instanceName,
                                        color = titleColor,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = subtitle,
                                        color = colors.white.copy(alpha = 0.60f),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            // Right: More options {•••} (plus smoothly animated inline Remove)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                AnimatedVisibility(
                                    visible = isMenuOpen,
                                    enter = fadeIn(
                                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                    ) + expandHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = 440f,
                                        ),
                                        expandFrom = Alignment.End,
                                    ),
                                    exit = fadeOut(
                                        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                    ) + shrinkHorizontally(
                                        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                                        shrinkTowards = Alignment.End,
                                    ),
                                ) {
                                    DomreiButton(
                                        text = stringResource(R.string.action_remove),
                                        variant = DomreiButtonVariant.DANGER,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        contentSpacing = 5.dp,
                                        leadingContent = {
                                            DomreiActionButtonIcon(iconRes = R.drawable.ic_remove, size = 13.dp)
                                        },
                                        onClick = {
                                            openOptionsInstanceId = null
                                            onRemoveInstance(instance)
                                        },
                                    )
                                }

                                // {•••} More options button
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .domreiPressClickable(
                                            pressScale = 0.90f,
                                            onClick = {
                                                openOptionsInstanceId =
                                                    if (isMenuOpen) null else instance.id
                                            },
                                        )
                                        .clip(uiShapes.control)
                                        .background(moreBtnBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_more_horiz),
                                        contentDescription = stringResource(R.string.action_more_options),
                                        tint = colors.textSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer { rotationZ = moreBtnRotation },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountPanelContent(
    accounts: List<LauncherAccount>,
    selectedAccountId: String,
    onAccountSelect: (LauncherAccount) -> Unit,
    onAddAccountClick: () -> Unit,
    onRequestRenameAccount: (LauncherAccount) -> Unit,
    onRefreshAccount: (LauncherAccount) -> Unit = {},
    onRemoveAccount: (LauncherAccount) -> Unit,
    skinRefreshKey: Int = 0,
    isSuspended: Boolean = false,
    onReorderAccounts: (List<LauncherAccount>) -> Unit = {},
    wardrobeCapesByAccountId: Map<String, List<MinecraftCape>> = emptyMap(),
    wardrobeSkinUrlsByAccountId: Map<String, String> = emptyMap(),
    wardrobeLabySkinsByAccountId: Map<String, List<LabySkinHistoryItem>> = emptyMap(),
    wardrobeSkinHistoryErrorsByAccountId: Map<String, String?> = emptyMap(),
    wardrobeLoadingAccountId: String? = null,
    wardrobeSkinsLoadingAccountId: String? = null,
    wardrobeBusyAccountId: String? = null,
    wardrobeErrorMessage: String? = null,
    onLoadWardrobeProfile: (LauncherAccount) -> Unit = {},
    onLoadWardrobeSkinHistory: (LauncherAccount) -> Unit = {},
    onUploadWardrobeSkin: (LauncherAccount) -> Unit = {},
    onApplyWardrobeSkin: (LauncherAccount, Bitmap, SkinModel) -> Unit = { _, _, _ -> },
    onChangeWardrobeSkinModel: (LauncherAccount, SkinModel) -> Unit = { _, _ -> },
    onSelectWardrobeCape: (LauncherAccount, MinecraftCape?) -> Unit = { _, _ -> },
    onClearWardrobeError: () -> Unit = {},
) {
    val colors = LauncherTheme.colors
    val uiShapes = DomreiUiTheme.shapes
    val selectedAccount = remember(accounts, selectedAccountId) {
        accounts.firstOrNull { it.id == selectedAccountId } ?: accounts.firstOrNull()
    }
    val hasAccount = selectedAccount != null
    // Read from pre-decoded memory cache / Dispatchers.IO so tab switching never stalls on bitmaps.
    val skin = if (hasAccount) {
        rememberAccountSkinState(selectedAccount, skinRefreshKey)
    } else {
        rememberNoAccountSkin()
    }
    val cape = rememberAccountCapeState(selectedAccount, skinRefreshKey)
    val previewUsername = selectedAccount?.username ?: ""

    // Account ID whose {•••} options menu is currently expanded, or whose Wardrobe panel is open
    var openOptionsAccountId by remember { mutableStateOf<String?>(null) }
    var wardrobeAccountId by remember { mutableStateOf<String?>(null) }
    val wardrobeAccount = remember(accounts, wardrobeAccountId) {
        wardrobeAccountId?.let { targetId ->
            accounts.firstOrNull { it.id == targetId }
        }
    }
    LaunchedEffect(accounts, wardrobeAccountId) {
        if (wardrobeAccountId != null && wardrobeAccount == null) {
            wardrobeAccountId = null
        }
    }
    LaunchedEffect(wardrobeAccount?.id, wardrobeAccount?.uuid) {
        val target = wardrobeAccount ?: return@LaunchedEffect
        onClearWardrobeError()
        if (target.typeRes == R.string.account_type_microsoft) {
            onLoadWardrobeProfile(target)
            onLoadWardrobeSkinHistory(target)
        }
    }
    BackHandler(enabled = wardrobeAccount != null) {
        onClearWardrobeError()
        wardrobeAccountId = null
    }

    val previewSkinModel = selectedAccount?.skinVariant ?: SkinModel.CLASSIC

    // Idle animation, rotatable by dragging, NOT auto-rotating
    val accountSkinConfig = remember(previewUsername, previewSkinModel) {
        SkinViewerConfig(
            model = previewSkinModel,
            animation = SkinAnimations.Idle,
            autoRotate = false,
            dragToRotate = true,
            allowPitch = true,
            pinchToZoom = false,
            doubleTapToReset = true,
            initialYaw = -20f,
            initialPitch = 6f,
            initialZoom = 1.15f,
            backgroundColor = LauncherColorTokens.TransparentArgb,
            transparentBackground = true,
            nameTag = previewUsername,
            nameTagScale = 1.15f,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dismiss {•••} menu when tapping outside inside the panel
        if (openOptionsAccountId != null && wardrobeAccount == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { openOptionsAccountId = null },
                    ),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Left Side: Switches smoothly between Account List and Wardrobe Panel
            AnimatedContent(
                targetState = wardrobeAccount?.id,
                transitionSpec = {
                    smoothDirectionalSwitchSpec(
                        horizontal = true,
                        forward = targetState != null,
                    )
                },
                label = "accountListToWardrobeContent",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) { activeWardrobeId ->
                val activeWardrobeAccount = activeWardrobeId?.let { id ->
                    accounts.firstOrNull { it.id == id }
                }
                if (activeWardrobeAccount != null) {
                    val activeWardrobeSkin = rememberAccountSkinState(activeWardrobeAccount, skinRefreshKey)
                    val activeWardrobeHead = rememberAccountSkinHeadState(activeWardrobeAccount, skinRefreshKey)
                    AccountWardrobePanelContent(
                        account = activeWardrobeAccount,
                        skinBitmap = activeWardrobeSkin,
                        skinHeadBitmap = activeWardrobeHead,
                        skinRefreshKey = skinRefreshKey,
                        activeSkinUrl = wardrobeSkinUrlsByAccountId[activeWardrobeAccount.id],
                        labySkinHistory = wardrobeLabySkinsByAccountId[activeWardrobeAccount.id].orEmpty(),
                        skinHistoryError = wardrobeSkinHistoryErrorsByAccountId[activeWardrobeAccount.id],
                        capes = wardrobeCapesByAccountId[activeWardrobeAccount.id].orEmpty(),
                        isLoadingProfile = wardrobeLoadingAccountId == activeWardrobeAccount.id,
                        isLoadingLabySkins = wardrobeSkinsLoadingAccountId == activeWardrobeAccount.id,
                        isBusy = wardrobeBusyAccountId == activeWardrobeAccount.id,
                        isSuspended = isSuspended,
                        errorMessage = wardrobeErrorMessage,
                        onBackClick = {
                            onClearWardrobeError()
                            wardrobeAccountId = null
                        },
                        onRefreshClick = {
                            onLoadWardrobeProfile(activeWardrobeAccount)
                            onLoadWardrobeSkinHistory(activeWardrobeAccount)
                        },
                        onUploadSkinClick = { onUploadWardrobeSkin(activeWardrobeAccount) },
                        onApplyPreviousSkin = { bmp, model ->
                            onApplyWardrobeSkin(activeWardrobeAccount, bmp, model)
                        },
                        onSelectSkinModel = { model -> onChangeWardrobeSkinModel(activeWardrobeAccount, model) },
                        onSelectCape = { capeItem -> onSelectWardrobeCape(activeWardrobeAccount, capeItem) },
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // Top-Left "Add Account" Button
                        val addAccountText = stringResource(R.string.add_account)
                        DomreiButton(
                            text = addAccountText,
                            variant = DomreiButtonVariant.SECONDARY,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
                            leadingContent = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_add),
                                    contentDescription = addAccountText,
                                    tint = colors.iconPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            onClick = {
                                openOptionsAccountId = null
                                onAddAccountClick()
                            },
                        )

                        DomreiDivider()

                        // Account List: [{profileskinhead} {username}     {•••}]
                        val lazyListState = rememberLazyListState()
                        val haptic = LocalHapticFeedback.current
                        val soundPlayer = LocalLauncherSoundPlayer.current
                        val reorderState = rememberReorderableState(
                            listState = lazyListState,
                            totalItemsCount = { accounts.size },
                            onMove = { from, to -> onReorderAccounts(accounts.reorder(from, to)) },
                            onDragStart = { openOptionsAccountId = null },
                        )

                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top),
                        ) {
                            items(
                                count = accounts.size,
                                key = { index -> accounts[index].id },
                            ) { index ->
                                val account = accounts[index]
                                val isDragging = reorderState.isItemDragging(index, account.id)
                                val itemModifier = if (isDragging) Modifier else Modifier.animateItem()

                                val isSelected = account.id == selectedAccount?.id
                                val isMenuOpen = openOptionsAccountId == account.id
                                val itemShape = uiShapes.container
                                val itemBg by animateColorAsState(
                                    targetValue = if (isSelected) colors.surfaceCardSelected else colors.surfaceCard,
                                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                    label = "accountItemBg",
                                )
                                val itemBorder by animateColorAsState(
                                    targetValue = if (isSelected) colors.borderSelectedCard else colors.borderSubtle,
                                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                    label = "accountItemBorder",
                                )
                                val titleColor by animateColorAsState(
                                    targetValue = if (isSelected) colors.accent else colors.textPrimary,
                                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                    label = "accountTitleColor",
                                )
                                val moreBtnBg by animateColorAsState(
                                    targetValue = if (isMenuOpen) colors.surfaceCardSelected else colors.transparent,
                                    animationSpec = tween(durationMillis = 180),
                                    label = "moreBtnBg",
                                )
                                val moreBtnRotation by animateFloatAsState(
                                    targetValue = if (isMenuOpen) 90f else 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.72f,
                                        stiffness = 420f,
                                    ),
                                    label = "moreBtnRotation",
                                )

                                Box(
                                    modifier = itemModifier
                                        .fillMaxWidth()
                                        .reorderableItem(
                                            state = reorderState,
                                            key = account.id,
                                            index = index,
                                            enabled = accounts.size > 1,
                                            haptic = haptic,
                                            soundPlayer = soundPlayer,
                                        ),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .domreiPressClickable(
                                                    pressScale = 0.98f,
                                                    onClick = {
                                                        if (!reorderState.isDragging && !reorderState.justFinishedDrag) {
                                                            openOptionsAccountId = null
                                                            onAccountSelect(account)
                                                        }
                                                    },
                                                )
                                                .clip(itemShape)
                                                .background(if (isDragging) colors.surfaceCardSelected else itemBg)
                                                .border(
                                                    width = if (isDragging) 1.5.dp else 1.dp,
                                                    color = if (isDragging) colors.accent else itemBorder,
                                                    shape = itemShape,
                                                )
                                                .padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            // Left: {profileskinhead} {username}
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                val itemSkinHead = rememberAccountSkinHeadState(
                                                    account = account,
                                                    skinRefreshKey = skinRefreshKey,
                                                )
                                                val headModifier = Modifier
                                                    .size(28.dp)
                                                    .clip(uiShapes.control)
                                                    .border(
                                                        width = 1.dp,
                                                        color = colors.borderModal,
                                                        shape = uiShapes.control,
                                                    )
                                                if (itemSkinHead != null) {
                                                    Image(
                                                        bitmap = itemSkinHead,
                                                        contentDescription = account.username,
                                                        filterQuality = FilterQuality.None,
                                                        contentScale = ContentScale.FillBounds,
                                                        modifier = headModifier,
                                                    )
                                                } else {
                                                    Box(modifier = headModifier.background(colors.surfaceCardMuted))
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(
                                                    verticalArrangement = Arrangement.Center,
                                                ) {
                                                    Text(
                                                        text = account.username,
                                                        color = titleColor,
                                                        style = MaterialTheme.typography.bodyLarge.copy(
                                                            fontSize = 14.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(
                                                                id = if (account.typeRes == R.string.account_type_microsoft) R.drawable.ic_microsoft else R.drawable.ic_offline,
                                                            ),
                                                            contentDescription = null,
                                                            tint = if (account.typeRes == R.string.account_type_microsoft) Color.Unspecified else colors.textMuted,
                                                            modifier = Modifier.size(11.dp),
                                                        )
                                                        Text(
                                                            text = stringResource(account.typeRes),
                                                            color = colors.textMuted,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Normal,
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }

                                            // Right: More options {•••} (plus Refresh / Wardrobe / Remove for Microsoft; Rename / Remove for Offline)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                AnimatedVisibility(
                                                    visible = isMenuOpen,
                                                    enter = fadeIn(
                                                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                                    ) + expandHorizontally(
                                                        animationSpec = spring(
                                                            dampingRatio = 0.82f,
                                                            stiffness = 440f,
                                                        ),
                                                        expandFrom = Alignment.End,
                                                    ),
                                                    exit = fadeOut(
                                                        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                                    ) + shrinkHorizontally(
                                                        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                                                        shrinkTowards = Alignment.End,
                                                    ),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    ) {
                                                        if (account.typeRes == R.string.account_type_microsoft) {
                                                            DomreiButton(
                                                                text = stringResource(R.string.action_refresh),
                                                                variant = DomreiButtonVariant.SECONDARY,
                                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                                fontSize = 12.sp,
                                                                contentSpacing = 4.dp,
                                                                leadingContent = {
                                                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_refresh, size = 13.dp)
                                                                },
                                                                onClick = {
                                                                    openOptionsAccountId = null
                                                                    onRefreshAccount(account)
                                                                },
                                                            )
                                                        } else {
                                                            DomreiButton(
                                                                text = stringResource(R.string.action_rename),
                                                                variant = DomreiButtonVariant.SECONDARY,
                                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                                fontSize = 12.sp,
                                                                contentSpacing = 4.dp,
                                                                leadingContent = {
                                                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_rename, size = 13.dp)
                                                                },
                                                                onClick = {
                                                                    openOptionsAccountId = null
                                                                    onRequestRenameAccount(account)
                                                                },
                                                            )
                                                        }

                                                        DomreiButton(
                                                            text = stringResource(R.string.action_wardrobe),
                                                            variant = DomreiButtonVariant.SECONDARY,
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                            fontSize = 12.sp,
                                                            contentSpacing = 4.dp,
                                                            leadingContent = {
                                                                DomreiActionButtonIcon(iconRes = R.drawable.ic_wardrobe, size = 13.dp)
                                                            },
                                                            onClick = {
                                                                openOptionsAccountId = null
                                                                onAccountSelect(account)
                                                                wardrobeAccountId = account.id
                                                            },
                                                        )

                                                        DomreiButton(
                                                            text = stringResource(R.string.action_remove),
                                                            variant = DomreiButtonVariant.DANGER,
                                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                                            fontSize = 12.sp,
                                                            contentSpacing = 4.dp,
                                                            leadingContent = {
                                                                DomreiActionButtonIcon(iconRes = R.drawable.ic_remove, size = 13.dp)
                                                            },
                                                            onClick = {
                                                                openOptionsAccountId = null
                                                                onRemoveAccount(account)
                                                            },
                                                        )
                                                    }
                                                }

                                                // {•••} More options button
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .domreiPressClickable(
                                                            pressScale = 0.90f,
                                                            onClick = {
                                                                openOptionsAccountId =
                                                                    if (isMenuOpen) null else account.id
                                                            },
                                                        )
                                                        .clip(uiShapes.control)
                                                        .background(moreBtnBg),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(
                                                        painter = painterResource(id = R.drawable.ic_more_horiz),
                                                        contentDescription = stringResource(R.string.action_more_options),
                                                        tint = colors.textSecondary,
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .graphicsLayer { rotationZ = moreBtnRotation },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right Side: Interactive 3D Skin View above (Idle animation, rotatable by drag, NOT auto-rotating)
            Column(
                modifier = Modifier
                    .width(230.dp)
                    .fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top,
            ) {
                val skinBoxShape = uiShapes.container
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(skinBoxShape)
                        .background(colors.surfaceCard),
                    contentAlignment = Alignment.Center,
                ) {
                    SkinViewer(
                        modifier = Modifier.fillMaxSize(),
                        skin = skin,
                        cape = cape,
                        config = accountSkinConfig,
                        paused = isSuspended,
                    )

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .border(
                                width = 1.dp,
                                color = colors.borderDefault,
                                shape = skinBoxShape,
                            ),
                    )
                }
            }
        }
    }
}

private data class WardrobePreviousSkinDisplay(
    val key: String,
    val bitmap: Bitmap?,
    val labyItem: LabySkinHistoryItem?,
    val previewModel: SkinModel,
    val applyModel: SkinModel,
)

@Composable
private fun AccountWardrobePanelContent(
    account: LauncherAccount,
    skinBitmap: Bitmap?,
    skinHeadBitmap: ImageBitmap?,
    skinRefreshKey: Int,
    activeSkinUrl: String?,
    labySkinHistory: List<LabySkinHistoryItem>,
    skinHistoryError: String?,
    capes: List<MinecraftCape>,
    isLoadingProfile: Boolean,
    isLoadingLabySkins: Boolean,
    isBusy: Boolean,
    isSuspended: Boolean,
    errorMessage: String?,
    onBackClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onUploadSkinClick: () -> Unit,
    onApplyPreviousSkin: (Bitmap, SkinModel) -> Unit,
    onSelectSkinModel: (SkinModel) -> Unit,
    onSelectCape: (MinecraftCape?) -> Unit,
) {
    val context = LocalContext.current
    val colors = LauncherTheme.colors
    val uiShapes = DomreiUiTheme.shapes
    val isMicrosoftAccount = account.typeRes == R.string.account_type_microsoft

    var localSkinHistory by remember(account.id, isMicrosoftAccount) {
        mutableStateOf<List<LocalSkinHistoryItem>>(emptyList())
    }
    var isLoadingLocalSkins by remember(account.id, isMicrosoftAccount) {
        mutableStateOf(!isMicrosoftAccount)
    }
    LaunchedEffect(account.id, isMicrosoftAccount, skinRefreshKey) {
        if (!isMicrosoftAccount) {
            isLoadingLocalSkins = true
            localSkinHistory = AccountSkinManager.loadOfflineSkinHistoryAsync(context, account)
        } else {
            localSkinHistory = emptyList()
        }
        isLoadingLocalSkins = false
    }

    val currentSkinHash = remember(skinBitmap) {
        skinBitmap?.let(AccountSkinManager::computeSkinContentHash)
    }
    val previousSkins = remember(
        isMicrosoftAccount,
        account.skinVariant,
        labySkinHistory,
        localSkinHistory,
        currentSkinHash,
        activeSkinUrl,
        skinRefreshKey,
    ) {
        if (!isMicrosoftAccount) {
            localSkinHistory
                .filter { currentSkinHash == null || it.hash != currentSkinHash }
                .map { item ->
                    WardrobePreviousSkinDisplay(
                        key = "local_${item.hash}",
                        bitmap = item.bitmap,
                        labyItem = null,
                        previewModel = account.skinVariant,
                        applyModel = account.skinVariant,
                    )
                }
        } else {
            val seenPixelHashes = hashSetOf<String>()
            if (currentSkinHash != null) seenPixelHashes.add(currentSkinHash)
            val seenRemoteKeys = hashSetOf<String>()
            val merged = mutableListOf<WardrobePreviousSkinDisplay>()

            for (item in labySkinHistory) {
                if (!activeSkinUrl.isNullOrBlank() && item.candidateUrls.any { it == activeSkinUrl }) {
                    continue
                }
                val cachedBitmap = LabySkinApi.getCachedSkinBitmap(item.id)
                if (cachedBitmap != null) {
                    val pixelHash = AccountSkinManager.computeSkinContentHash(cachedBitmap)
                    if (!seenPixelHashes.add(pixelHash)) continue
                } else if (item.isActive) {
                    continue
                }
                if (!seenRemoteKeys.add(item.imageHash.lowercase())) continue
                val effectiveModel = if (item.model != SkinModel.AUTO) {
                    item.model
                } else {
                    account.skinVariant
                }
                merged.add(
                    WardrobePreviousSkinDisplay(
                        key = "remote_${item.id}",
                        bitmap = cachedBitmap,
                        labyItem = item,
                        previewModel = effectiveModel,
                        applyModel = item.model,
                    ),
                )
            }
            merged
        }
    }
    val isLoadingSkins = if (isMicrosoftAccount) isLoadingLabySkins else isLoadingLocalSkins

    val modelOptions = listOf(
        stringResource(R.string.wardrobe_model_automatic),
        stringResource(R.string.wardrobe_model_classic),
        stringResource(R.string.wardrobe_model_slim),
    )
    val selectedModelIndex = when (account.skinVariant) {
        SkinModel.AUTO -> 0
        SkinModel.CLASSIC -> 1
        SkinModel.SLIM -> 2
    }
    val hasActiveCape = capes.any { it.active }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Top-Left Back button + Top-Right Refresh button and username chip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DomreiButton(
                text = stringResource(R.string.action_back),
                variant = DomreiButtonVariant.SECONDARY,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                contentSpacing = 5.dp,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_back, size = 14.dp)
                },
                onClick = onBackClick,
            )

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isMicrosoftAccount) {
                    DomreiButton(
                        text = stringResource(R.string.action_refresh),
                        variant = DomreiButtonVariant.SECONDARY,
                        enabled = !isBusy && !isLoadingProfile && !isLoadingSkins,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                        fontSize = 12.sp,
                        contentSpacing = 5.dp,
                        leadingContent = {
                            if (isLoadingProfile || isLoadingSkins) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 1.8.dp,
                                    modifier = Modifier.size(13.dp),
                                )
                            } else {
                                DomreiActionButtonIcon(iconRes = R.drawable.ic_refresh, size = 14.dp)
                            }
                        },
                        onClick = onRefreshClick,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clip(uiShapes.control)
                        .background(colors.surfaceCard)
                        .border(1.dp, colors.borderSubtle, uiShapes.control)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    if (skinHeadBitmap != null) {
                        Image(
                            bitmap = skinHeadBitmap,
                            contentDescription = account.username,
                            filterQuality = FilterQuality.None,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(uiShapes.badge),
                        )
                    }
                    Text(
                        text = account.username,
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }

        DomreiDivider()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    color = colors.errorText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 1. Top: Current & Previous 3D Skins (static, no animation, horizontal scroll) + Upload
            DomreiCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(R.string.wardrobe_skin_title),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isLoadingSkins) {
                            Text(
                                text = stringResource(R.string.wardrobe_skins_loading),
                                color = colors.textSubtle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    DomreiButton(
                        text = stringResource(
                            if (isBusy) R.string.wardrobe_skin_uploading else R.string.wardrobe_skin_upload,
                        ),
                        variant = DomreiButtonVariant.PRIMARY,
                        enabled = !isBusy && !isLoadingProfile,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        fontSize = 11.sp,
                        contentSpacing = 5.dp,
                        leadingContent = {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = colors.accent,
                                    strokeWidth = 1.8.dp,
                                    modifier = Modifier.size(12.dp),
                                )
                            } else {
                                DomreiActionButtonIcon(iconRes = R.drawable.ic_upload, size = 13.dp)
                            }
                        },
                        onClick = onUploadSkinClick,
                    )
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item(key = "__skin_current__") {
                        AccountWardrobeSkinTile(
                            label = stringResource(R.string.wardrobe_skin_current),
                            skinBitmap = skinBitmap,
                            skinModel = account.skinVariant,
                            selected = true,
                            enabled = !isBusy && !isLoadingProfile,
                            paused = isSuspended,
                            onClick = {},
                        )
                    }

                    items(
                        count = previousSkins.size,
                        key = { index -> previousSkins[index].key },
                    ) { index ->
                        val entry = previousSkins[index]
                        val resolvedBitmap = if (entry.labyItem != null) {
                            rememberLabySkinBitmapState(entry.labyItem)
                        } else {
                            entry.bitmap
                        }
                        AccountWardrobeSkinTile(
                            label = stringResource(R.string.wardrobe_skin_previous_format, index + 1),
                            skinBitmap = resolvedBitmap,
                            skinModel = entry.previewModel,
                            selected = false,
                            enabled = !isBusy && !isLoadingProfile && resolvedBitmap != null,
                            paused = isSuspended,
                            onClick = {
                                resolvedBitmap?.let { bmp ->
                                    onApplyPreviousSkin(bmp, entry.applyModel)
                                }
                            },
                        )
                    }
                }

                if (!isLoadingSkins && previousSkins.isEmpty()) {
                    val emptyText = if (isMicrosoftAccount && !skinHistoryError.isNullOrBlank()) {
                        skinHistoryError
                    } else {
                        stringResource(R.string.wardrobe_skins_empty)
                    }
                    val emptyColor = if (isMicrosoftAccount && !skinHistoryError.isNullOrBlank()) {
                        colors.errorText
                    } else {
                        colors.textMuted
                    }
                    Text(
                        text = emptyText,
                        color = emptyColor,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 2. Middle: Select Automatic, Classic, Slim
            DomreiCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = stringResource(R.string.wardrobe_skin_model_title),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                DomreiSegmentedControl(
                    options = modelOptions,
                    selectedIndex = selectedModelIndex,
                    enabled = !isBusy && !isLoadingProfile,
                    onSelect = { index ->
                        val nextModel = when (index) {
                            1 -> SkinModel.CLASSIC
                            2 -> SkinModel.SLIM
                            else -> SkinModel.AUTO
                        }
                        onSelectSkinModel(nextModel)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // 3. Bottom: Horizontal Cape List (Microsoft accounts only; offline accounts have no capes option)
            if (account.typeRes == R.string.account_type_microsoft) {
                DomreiCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.wardrobe_capes_title),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isLoadingProfile) {
                            Text(
                                text = stringResource(R.string.wardrobe_capes_loading),
                                color = colors.textSubtle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            )
                        }
                    }

                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item(key = "__cape_none__") {
                            AccountWardrobeCapeTile(
                                label = stringResource(R.string.wardrobe_cape_none),
                                selected = !hasActiveCape,
                                enabled = !isBusy && !isLoadingProfile,
                                previewBitmap = null,
                                onClick = { onSelectCape(null) },
                            )
                        }

                        items(
                            items = capes,
                            key = { it.id },
                        ) { capeItem ->
                            val preview = rememberWardrobeCapePreviewState(capeItem.url)
                            AccountWardrobeCapeTile(
                                label = capeItem.alias,
                                selected = capeItem.active,
                                enabled = !isBusy && !isLoadingProfile,
                                previewBitmap = preview,
                                onClick = { onSelectCape(capeItem) },
                            )
                        }
                    }

                    if (!isLoadingProfile && capes.isEmpty()) {
                        Text(
                            text = stringResource(R.string.wardrobe_capes_empty),
                            color = colors.textMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountWardrobeSkinTile(
    label: String,
    skinBitmap: Bitmap?,
    skinModel: SkinModel,
    selected: Boolean,
    enabled: Boolean,
    paused: Boolean,
    onClick: () -> Unit,
) {
    val colors = LauncherTheme.colors
    val uiColors = DomreiUiTheme.colors
    val uiShapes = DomreiUiTheme.shapes
    val tileBg by animateColorAsState(
        targetValue = if (selected) uiColors.surfaceCardSelected else uiColors.surfaceControl,
        animationSpec = tween(160),
        label = "wardrobeSkinTileBg",
    )
    val tileBorder by animateColorAsState(
        targetValue = if (selected) uiColors.borderSelected else uiColors.borderControl,
        animationSpec = tween(160),
        label = "wardrobeSkinTileBorder",
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            !enabled && !selected -> colors.textDisabled
            selected -> colors.accent
            else -> colors.textSecondary
        },
        animationSpec = tween(160),
        label = "wardrobeSkinTileText",
    )
    val staticSkinConfig = remember(skinModel) {
        SkinViewerConfig(
            model = skinModel,
            animation = null,
            autoRotate = false,
            dragToRotate = false,
            allowPitch = false,
            pinchToZoom = false,
            doubleTapToReset = false,
            initialYaw = -18f,
            initialPitch = 6f,
            initialZoom = 1.34f,
            backgroundColor = LauncherColorTokens.TransparentArgb,
            transparentBackground = true,
            nameTag = null,
        )
    }

    Column(
        modifier = Modifier
            .width(74.dp)
            .domreiPressClickable(
                enabled = enabled && !selected,
                pressScale = 0.95f,
                onClick = onClick,
            )
            .clip(uiShapes.control)
            .background(tileBg)
            .border(1.dp, tileBorder, uiShapes.control)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (skinBitmap != null) {
                SkinViewer(
                    modifier = Modifier.fillMaxSize(),
                    skin = skinBitmap,
                    cape = null,
                    config = staticSkinConfig,
                    paused = paused,
                )
            } else {
                CircularProgressIndicator(
                    color = colors.accent,
                    strokeWidth = 1.8.dp,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = label,
            color = labelColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AccountWardrobeCapeTile(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    previewBitmap: ImageBitmap?,
    onClick: () -> Unit,
) {
    val colors = LauncherTheme.colors
    val uiColors = DomreiUiTheme.colors
    val uiShapes = DomreiUiTheme.shapes
    val tileBg by animateColorAsState(
        targetValue = if (selected) uiColors.surfaceCardSelected else uiColors.surfaceControl,
        animationSpec = tween(160),
        label = "wardrobeCapeTileBg",
    )
    val tileBorder by animateColorAsState(
        targetValue = if (selected) uiColors.borderSelected else uiColors.borderControl,
        animationSpec = tween(160),
        label = "wardrobeCapeTileBorder",
    )
    val labelColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.textDisabled
            selected -> colors.accent
            else -> colors.textSecondary
        },
        animationSpec = tween(160),
        label = "wardrobeCapeTileText",
    )

    Column(
        modifier = Modifier
            .width(64.dp)
            .domreiPressClickable(
                enabled = enabled && !selected,
                pressScale = 0.95f,
                onClick = onClick,
            )
            .clip(uiShapes.control)
            .background(tileBg)
            .border(1.dp, tileBorder, uiShapes.control)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(42.dp)
                .clip(uiShapes.badge)
                .background(colors.surfaceInput)
                .border(1.dp, colors.borderSubtle, uiShapes.badge),
            contentAlignment = Alignment.Center,
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap,
                    contentDescription = label,
                    filterQuality = FilterQuality.None,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.ic_cancel),
                    contentDescription = label,
                    tint = colors.textDim,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        Text(
            text = label,
            color = labelColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun RightPlayAndSkinPanel(
    instances: List<LauncherInstance>,
    selectedInstanceId: String,
    onInstanceSelect: (LauncherInstance) -> Unit,
    onAddInstanceClick: () -> Unit,
    activeUsername: String,
    isChangePanelOpen: Boolean,
    onChangeToggle: () -> Unit,
    onPlayClick: () -> Unit,
    screenWidth: Dp,
    screenHeight: Dp,
    backgroundConfig: BackgroundConfig,
    sharedTimeSeconds: State<Float>,
    modifier: Modifier = Modifier,
    blurredBackgroundLayer: GraphicsLayer? = null,
    backgroundRootOffset: Offset = Offset.Zero,
    backgroundFrameTick: () -> Int = { 0 },
    isSuspended: Boolean = false,
    activeAccount: LauncherAccount? = null,
    skinRefreshKey: Int = 0,
    onReorderInstances: (List<LauncherInstance>) -> Unit = {},
    isPlayExpandedHidden: Boolean = false,
    onPlayButtonPositioned: (Offset, IntSize) -> Unit = { _, _ -> },
) {
    val colors = LauncherTheme.colors
    // No account -> the account skin grayed out in the classic model; capes are never shown.
    val hasAccount = activeUsername.isNotBlank()
    val skin = if (hasAccount) {
        rememberAccountSkinState(activeAccount, skinRefreshKey)
    } else {
        rememberNoAccountSkin()
    }
    val cape = rememberAccountCapeState(activeAccount, skinRefreshKey)

    val activeSkinModel = activeAccount?.skinVariant ?: SkinModel.CLASSIC

    val skinConfig = remember(activeUsername, activeSkinModel) {
        SkinViewerConfig(
            model = activeSkinModel,
            animation = SkinAnimations.CoolDisplay,
            autoRotate = false,
            dragToRotate = false,
            allowPitch = false,
            pinchToZoom = false,
            doubleTapToReset = false,
            initialYaw = -22f,
            initialPitch = 5f,
            initialZoom = 1.28f,
            backgroundColor = LauncherColorTokens.TransparentArgb,
            transparentBackground = true,
            nameTag = activeUsername,
            nameTagScale = 1.15f,
        )
    }

    val panelEndPadding = 56.dp
    val playColumnWidth = 200.dp
    val playButtonHeight = 56.dp
    val playBottomPadding = 38.dp
    val uiShapes = DomreiUiTheme.shapes
    val rowSpacing = 10.dp
    val buttonShape = uiShapes.container
    val selectedInstance = remember(instances, selectedInstanceId) {
        instances.firstOrNull { it.id == selectedInstanceId } ?: instances.firstOrNull()
    }
    val selectedInstanceName = selectedInstance?.name.orEmpty()

    // Same container smoothly springs between 56dp x 56dp Change button and 300dp x full-height Instance List panel
    val resizeSpec = spring<Dp>(
        dampingRatio = 0.84f,
        stiffness = 360f,
    )
    val changeWidth by animateDpAsState(
        targetValue = if (isChangePanelOpen) 300.dp else 56.dp,
        animationSpec = resizeSpec,
        label = "changeWidth",
    )
    val changeHeight by animateDpAsState(
        targetValue = if (isChangePanelOpen) (screenHeight - 10.dp).coerceAtLeast(56.dp) else 56.dp,
        animationSpec = resizeSpec,
        label = "changeHeight",
    )
    val changeBottomPadding by animateDpAsState(
        targetValue = if (isChangePanelOpen) 5.dp else playBottomPadding,
        animationSpec = resizeSpec,
        label = "changeBottomPadding",
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .padding(end = panelEndPadding),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(rowSpacing),
    ) {
        // Unified Change Button / Panel:
        // Closed -> 56dp x 56dp button showing only "change" icon.
        // Open   -> Resizes to 300dp width & full height showing [{icon} {instance-name}    ] list.
        Box(
            modifier = Modifier
                .padding(bottom = changeBottomPadding)
                .width(changeWidth)
                .height(changeHeight)
                .domreiPressClickable(
                    enabled = !isChangePanelOpen,
                    pressScale = 0.93f,
                    onClick = onChangeToggle,
                )
                .clip(buttonShape),
            contentAlignment = Alignment.Center,
        ) {
            val density = LocalDensity.current
            val screenWidthPx = with(density) { screenWidth.roundToPx() }
            val screenHeightPx = with(density) { screenHeight.roundToPx() }
            val rightInsetPx = with(density) { (panelEndPadding + playColumnWidth + rowSpacing).roundToPx() }
            val changeBottomInsetPx = with(density) { changeBottomPadding.roundToPx() }

            // 1. Shared Frosted Glass Backdrop Layer (samples the single blurred fullscreen background)
            FrostedGlassBackdrop(
                blurredBackgroundLayer = blurredBackgroundLayer,
                backgroundRootOffset = backgroundRootOffset,
                backgroundFrameTick = backgroundFrameTick,
                sharedTimeSeconds = sharedTimeSeconds,
                backgroundConfig = backgroundConfig,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                fallbackOffsetX = { maxWidth ->
                    -(screenWidthPx.coerceAtLeast(maxWidth) - rightInsetPx - maxWidth)
                },
                fallbackOffsetY = { maxHeight ->
                    -(screenHeightPx.coerceAtLeast(maxHeight) - changeBottomInsetPx - maxHeight)
                },
            )

            // 2. Frosted glass outer border
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            *colors.panelBorderStops.toTypedArray(),
                        ),
                        shape = buttonShape,
                    ),
            )

            // 3. Smooth Crossfade inside the resizing container (no SizeTransform so blur never glitches)
            Crossfade(
                targetState = isChangePanelOpen,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "changePanelCrossfade",
            ) { panelOpen ->
                if (!panelOpen) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_change),
                            contentDescription = stringResource(R.string.action_change_instance),
                            tint = colors.iconPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                } else if (instances.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_instances),
                            contentDescription = null,
                            tint = colors.iconMuted,
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.no_instances_installed),
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        DomreiButton(
                            text = stringResource(R.string.add_instance),
                            variant = DomreiButtonVariant.PRIMARY,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            leadingContent = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_add),
                                    contentDescription = stringResource(R.string.add_instance),
                                    tint = colors.accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            },
                            onClick = onAddInstanceClick,
                        )
                    }
                } else {
                    val lazyListState = rememberLazyListState()
                    val haptic = LocalHapticFeedback.current
                    val soundPlayer = LocalLauncherSoundPlayer.current
                    val reorderState = rememberReorderableState(
                        listState = lazyListState,
                        totalItemsCount = { instances.size },
                        onMove = { from, to -> onReorderInstances(instances.reorder(from, to)) },
                    )

                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Top),
                    ) {
                        items(
                            count = instances.size,
                            key = { index -> instances[index].id },
                        ) { index ->
                            val instance = instances[index]
                            val isDragging = reorderState.isItemDragging(index, instance.id)
                            val itemModifier = if (isDragging) Modifier else Modifier.animateItem()

                            val isSelected = instance.id == selectedInstanceId
                            val instanceName = instance.name
                            val instanceSubtitle = if (
                                instance.loaderType == InstanceLoaderType.FABRIC &&
                                !instance.loaderVersion.isNullOrBlank()
                            ) {
                                stringResource(R.string.instance_subtitle_fabric, instance.mcVersion, instance.loaderVersion)
                            } else {
                                stringResource(R.string.instance_subtitle_vanilla, instance.mcVersion)
                            }
                            val itemShape = uiShapes.container
                            val itemBg by animateColorAsState(
                                targetValue = if (isSelected) colors.surfaceCardSelected else colors.surfaceCard,
                                animationSpec = tween(durationMillis = 200),
                                label = "instanceItemBg",
                            )
                            val itemBorder by animateColorAsState(
                                targetValue = if (isSelected) colors.borderSelectedCard else colors.borderSubtle,
                                animationSpec = tween(durationMillis = 200),
                                label = "instanceItemBorder",
                            )
                            val itemContentColor by animateColorAsState(
                                targetValue = if (isSelected) colors.accent else colors.textStrong,
                                animationSpec = tween(durationMillis = 200),
                                label = "instanceItemContent",
                            )

                            Box(
                                modifier = itemModifier
                                    .fillMaxWidth()
                                    .reorderableItem(
                                        state = reorderState,
                                        key = instance.id,
                                        index = index,
                                        enabled = instances.size > 1,
                                        haptic = haptic,
                                        soundPlayer = soundPlayer,
                                    ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .domreiPressClickable(
                                            pressScale = 0.96f,
                                            onClick = {
                                                if (!reorderState.isDragging && !reorderState.justFinishedDrag) {
                                                    onInstanceSelect(instance)
                                                }
                                            },
                                        )
                                        .clip(itemShape)
                                        .background(if (isDragging) colors.surfaceCardSelected else itemBg)
                                        .border(
                                            width = if (isDragging) 1.5.dp else 1.dp,
                                            color = if (isDragging) colors.accent else itemBorder,
                                            shape = itemShape,
                                        )
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Start,
                                ) {
                                    InstanceLoaderIcon(
                                        loaderType = instance.loaderType,
                                        contentDescription = instanceName,
                                        defaultTint = itemContentColor,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = instanceName,
                                            color = itemContentColor,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = instanceSubtitle,
                                            color = colors.white.copy(alpha = 0.52f),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right Column: 3D Skin View standing right above the Play Button
        Column(
            modifier = Modifier
                .width(playColumnWidth)
                .fillMaxHeight()
                .padding(bottom = playBottomPadding, top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .height(250.dp)
                    .aspectRatio(0.82f),
                contentAlignment = Alignment.BottomCenter,
            ) {
                SkinViewer(
                    modifier = Modifier.fillMaxSize(),
                    skin = skin,
                    cape = cape,
                    config = skinConfig,
                    paused = isSuspended,
                )
            }

            // Play Button with Real-Time Gaussian Blur + Smooth Press Bounce
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(playButtonHeight)
                    .onGloballyPositioned { coords ->
                        if (coords.isAttached) {
                            onPlayButtonPositioned(coords.positionInRoot(), coords.size)
                        }
                    }
                    .graphicsLayer {
                        alpha = if (isPlayExpandedHidden) 0f else 1f
                    }
                    .domreiPressClickable(
                        enabled = !isPlayExpandedHidden,
                        pressScale = 0.95f,
                        onClick = onPlayClick,
                    )
                    .clip(buttonShape),
                contentAlignment = Alignment.Center,
            ) {
                val playDensity = LocalDensity.current
                val playScreenWidthPx = with(playDensity) { screenWidth.roundToPx() }
                val playScreenHeightPx = with(playDensity) { screenHeight.roundToPx() }
                val playEndInsetPx = with(playDensity) { panelEndPadding.roundToPx() }
                val playBottomInsetPx = with(playDensity) { playBottomPadding.roundToPx() }

                // 1. Shared Frosted Glass Backdrop Layer (samples the single blurred fullscreen background)
                FrostedGlassBackdrop(
                    blurredBackgroundLayer = blurredBackgroundLayer,
                    backgroundRootOffset = backgroundRootOffset,
                    backgroundFrameTick = backgroundFrameTick,
                    sharedTimeSeconds = sharedTimeSeconds,
                    backgroundConfig = backgroundConfig,
                    screenWidth = screenWidth,
                    screenHeight = screenHeight,
                    fallbackOffsetX = { maxWidth ->
                        -(playScreenWidthPx.coerceAtLeast(maxWidth) - playEndInsetPx - maxWidth)
                    },
                    fallbackOffsetY = { maxHeight ->
                        -(playScreenHeightPx.coerceAtLeast(maxHeight) - playBottomInsetPx - maxHeight)
                    },
                )

                // 2. Frosted glass outer border
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                *colors.panelBorderStops.toTypedArray(),
                            ),
                            shape = buttonShape,
                        ),
                )

                // 3. Sharp Foreground "PLAY" Text + Fancy AnimatedContent Instance Name below "PLAY"
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.action_play),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                        ),
                    )
                    AnimatedContent(
                        targetState = selectedInstanceName.ifEmpty { stringResource(R.string.no_instance_selected) },
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                                slideInVertically(
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 400f),
                                    initialOffsetY = { fullHeight -> fullHeight },
                                ) +
                                scaleIn(initialScale = 0.90f, animationSpec = tween(200)))
                                .togetherWith(
                                    fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing)) +
                                        slideOutVertically(
                                            animationSpec = tween(160, easing = FastOutSlowInEasing),
                                            targetOffsetY = { fullHeight -> -fullHeight },
                                        ) +
                                        scaleOut(targetScale = 0.90f, animationSpec = tween(150)),
                                )
                                .using(SizeTransform(clip = false))
                        },
                        label = "instanceNameAnimatedContent",
                    ) { name ->
                        Text(
                            text = name,
                            color = colors.textSubtle,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayLaunchExpandOverlay(
    fraction: Float,
    playButtonPosInRoot: Offset?,
    playButtonSizePx: IntSize?,
    instanceName: String,
    screenWidth: Dp,
    screenHeight: Dp,
    backgroundConfig: BackgroundConfig,
    sharedTimeSeconds: State<Float>,
    blurredBackgroundLayer: GraphicsLayer?,
    backgroundRootOffset: Offset,
    backgroundFrameTick: () -> Int,
) {
    val colors = LauncherTheme.colors
    val density = LocalDensity.current
    val clamped = fraction.coerceIn(0f, 1f)

    val screenWidthPx = with(density) { screenWidth.toPx().coerceAtLeast(1f) }
    val screenHeightPx = with(density) { screenHeight.toPx().coerceAtLeast(1f) }
    val defaultW = with(density) { 200.dp.toPx() }
    val defaultH = with(density) { 56.dp.toPx() }
    val defaultEndPad = with(density) { 56.dp.toPx() }
    val defaultBottomPad = with(density) { 38.dp.toPx() }

    val startX = (playButtonPosInRoot?.x?.minus(backgroundRootOffset.x))
        ?: (screenWidthPx - defaultEndPad - defaultW)
    val startY = (playButtonPosInRoot?.y?.minus(backgroundRootOffset.y))
        ?: (screenHeightPx - defaultBottomPad - defaultH)
    val startW = playButtonSizePx?.width?.toFloat()?.takeIf { it > 0f } ?: defaultW
    val startH = playButtonSizePx?.height?.toFloat()?.takeIf { it > 0f } ?: defaultH

    val xPx = (startX * (1f - clamped)).roundToInt()
    val yPx = (startY * (1f - clamped)).roundToInt()
    val wPx = (startW + (screenWidthPx - startW) * clamped).roundToInt().coerceAtLeast(1)
    val hPx = (startH + (screenHeightPx - startH) * clamped).roundToInt().coerceAtLeast(1)

    val midWave = kotlin.math.sin(clamped * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
    val cornerFinishProgress = ((clamped - 0.14f) / 0.86f).coerceIn(0f, 1f)
    val cornerDp = ((DomreiUiDefaults.ContainerCornerRadius.value + midWave * 14f) * (1f - cornerFinishProgress)).dp
    val boxShape = RoundedCornerShape(cornerDp)

    val restLabelAlpha = (1f - clamped / 0.30f).coerceIn(0f, 1f)
    val restLabelScale = 1f - 0.14f * (clamped / 0.30f).coerceIn(0f, 1f)

    val borderAlpha = (1f - ((clamped - 0.55f) / 0.45f).coerceIn(0f, 1f))
    val glowBorderStrength = (midWave * 0.85f).coerceIn(0f, 1f)
    val auraAlpha = midWave * 0.22f
    val sheenAlpha = midWave * 0.22f
    val gameBackdropAlpha = ((clamped - 0.10f) / 0.85f).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(xPx, yPx) }
                .size(
                    width = with(density) { wPx.toDp() },
                    height = with(density) { hPx.toDp() },
                )
                .clip(boxShape),
            contentAlignment = Alignment.Center,
        ) {
            FrostedGlassBackdrop(
                blurredBackgroundLayer = blurredBackgroundLayer,
                backgroundRootOffset = backgroundRootOffset,
                backgroundFrameTick = backgroundFrameTick,
                sharedTimeSeconds = sharedTimeSeconds,
                backgroundConfig = backgroundConfig,
                screenWidth = screenWidth,
                screenHeight = screenHeight,
                fallbackOffsetX = { -xPx },
                fallbackOffsetY = { -yPx },
            )

            // Smoothly transitions the expanding glass container to a solid black screen
            if (gameBackdropAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = gameBackdropAlpha)),
                )
            }

            // Soft radial accent glow + diagonal glass light sweep mid-resize, dissolving before black screen
            if (auraAlpha > 0.005f || sheenAlpha > 0.005f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (auraAlpha > 0.005f) {
                        val radius = (size.maxDimension * 0.65f).coerceAtLeast(1f)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = auraAlpha),
                                    colors.accentSecondary.copy(alpha = auraAlpha * 0.45f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = radius,
                            ),
                        )
                    }
                    if (sheenAlpha > 0.005f) {
                        val sweepShift = (0.85f - clamped * 1.15f)
                        val startOff = Offset(size.width * sweepShift, size.height * sweepShift)
                        val endOff = Offset(startOff.x + size.width * 0.45f, startOff.y + size.height * 0.45f)
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = sheenAlpha),
                                    colors.accent.copy(alpha = sheenAlpha * 0.55f),
                                    Color.Transparent,
                                ),
                                start = startOff,
                                end = endOff,
                            ),
                        )
                    }
                }
            }

            if (borderAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = borderAlpha }
                        .border(
                            width = (1f + glowBorderStrength * 0.7f).dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = 0.25f + glowBorderStrength * 0.65f),
                                    colors.panelBorderStops.last().second.copy(alpha = 0.35f + glowBorderStrength * 0.25f),
                                    colors.accentSecondary.copy(alpha = 0.20f + glowBorderStrength * 0.55f),
                                ),
                            ),
                            shape = boxShape,
                        ),
                )
            }

            // Resting Play label scales down & dissolves cleanly as it expands into black
            if (restLabelAlpha > 0.01f) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .padding(horizontal = 14.dp)
                        .graphicsLayer {
                            alpha = restLabelAlpha
                            scaleX = restLabelScale
                            scaleY = restLabelScale
                        },
                ) {
                    Text(
                        text = stringResource(R.string.action_play),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.4.sp,
                        ),
                    )
                    Text(
                        text = instanceName.ifEmpty { stringResource(R.string.no_instance_selected) },
                        color = colors.textSubtle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun NavigationRailButton(
    destination: LauncherDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LauncherTheme.colors
    val itemShape = DomreiUiTheme.shapes.control
    val bgColor by animateColorAsState(
        targetValue = if (selected) colors.surfaceCardSelected else colors.transparent,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "navItemBg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.borderSelectedCard else colors.transparent,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "navItemBorder",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textButton,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "navItemContent",
    )
    val selectedScale by animateFloatAsState(
        targetValue = if (selected) 1.03f else 1.0f,
        animationSpec = tween(durationMillis = 240, easing = SmoothTabSwitchEasing),
        label = "navItemSelectedScale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = selectedScale
                scaleY = selectedScale
            }
            .domreiPressClickable(
                pressScale = 0.92f,
                onClick = onClick,
            )
            .clip(itemShape)
            .background(bgColor)
            .border(1.dp, borderColor, itemShape)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                (fadeIn(animationSpec = tween(220, easing = SmoothTabSwitchEasing)) +
                    slideInVertically(
                        animationSpec = tween(240, easing = SmoothTabSwitchEasing),
                        initialOffsetY = { fullHeight -> if (targetState) fullHeight / 2 else -fullHeight / 2 },
                    ) +
                    scaleIn(
                        initialScale = 0.88f,
                        animationSpec = tween(220, easing = SmoothTabSwitchEasing),
                    ))
                    .togetherWith(
                        fadeOut(animationSpec = tween(150, easing = FastOutSlowInEasing)) +
                            slideOutVertically(
                                animationSpec = tween(170, easing = FastOutSlowInEasing),
                                targetOffsetY = { fullHeight -> if (targetState) -fullHeight / 2 else fullHeight / 2 },
                            ) +
                            scaleOut(
                                targetScale = 0.88f,
                                animationSpec = tween(150, easing = FastOutSlowInEasing),
                            ),
                    )
                    .using(SizeTransform(clip = false))
            },
            label = "navButtonAnimatedContent",
        ) { isSelectedState ->
            val displayIconRes = if (isSelectedState) R.drawable.ic_close_chevron else destination.iconRes
            val displayText = stringResource(if (isSelectedState) R.string.nav_close else destination.titleRes)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    painter = painterResource(id = displayIconRes),
                    contentDescription = displayText,
                    tint = contentColor,
                    modifier = Modifier.size(26.dp),
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = displayText,
                    color = contentColor,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = if (isSelectedState) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

private enum class SettingsCategory(
    @StringRes val titleRes: Int,
    @DrawableRes val iconRes: Int,
) {
    DISPLAY_AND_RENDERER(
        titleRes = R.string.settings_category_display_renderer,
        iconRes = R.drawable.ic_display_renderer,
    ),
    JAVA_TWEAK(
        titleRes = R.string.settings_category_java_tweak,
        iconRes = R.drawable.ic_java_tweak,
    ),
    CONTROLS(
        titleRes = R.string.settings_category_controls,
        iconRes = R.drawable.ic_controls,
    ),
    APPEARANCE(
        titleRes = R.string.settings_category_appearance,
        iconRes = R.drawable.ic_appearance,
    ),
}

@Composable
private fun SettingsPanelContent(
    backgroundConfig: BackgroundConfig,
    accentColor: Color,
    isImportingBackground: Boolean,
    backgroundImportError: String?,
    onPickBackgroundMedia: () -> Unit,
    onResetBackground: () -> Unit,
    onAccentColorChange: (Color) -> Unit,
    onOpenAccentColorPicker: () -> Unit,
    selectedRendererDescriptor: RendererDescriptor,
    availableRenderers: List<RendererDescriptor>,
    onRendererSelect: (RendererDescriptor) -> Unit,
    rendererConfigSpec: RendererConfigSpec,
    rendererConfigState: RendererConfigState,
    rendererConfigSummary: String,
    onRendererConfigStateChange: (RendererConfigState) -> Unit,
    onResetRendererConfig: () -> Unit,
    isImportingRendererPlugin: Boolean = false,
    rendererPluginImportError: String? = null,
    onImportRendererPluginClick: () -> Unit = {},
    onRequestDeletePlugin: (RendererPlugin) -> Unit = {},
    resolutionScale: Int,
    onResolutionScaleChange: (Int) -> Unit,
    requestMaxRefreshRate: Boolean = true,
    onRequestMaxRefreshRateChange: (Boolean) -> Unit = {},
    surfaceVsync: Boolean = false,
    onSurfaceVsyncChange: (Boolean) -> Unit = {},
    useSurfaceViewRendering: Boolean = true,
    onUseSurfaceViewRenderingChange: (Boolean) -> Unit = {},
    sustainedPerformanceMode: Boolean = false,
    onSustainedPerformanceModeChange: (Boolean) -> Unit = {},
    useSystemVulkanDriver: Boolean = false,
    onUseSystemVulkanDriverChange: (Boolean) -> Unit = {},
    selectedVulkanDriverDescriptor: VulkanDriverDescriptor = VulkanDriverDescriptor.defaultOption(),
    availableVulkanDrivers: List<VulkanDriverDescriptor> = listOf(VulkanDriverDescriptor.defaultOption()),
    onVulkanDriverSelect: (VulkanDriverDescriptor) -> Unit = {},
    isImportingVulkanDriver: Boolean = false,
    vulkanDriverImportError: String? = null,
    onImportVulkanDriverClick: () -> Unit = {},
    onRequestDeleteVulkanDriver: (VulkanDriverInfo) -> Unit = {},
    jvmGcMode: JvmGcMode = JvmGcMode.G1_TUNED,
    onJvmGcModeChange: (JvmGcMode) -> Unit = {},
    autoSelectRuntime: Boolean,
    onAutoSelectRuntimeChange: (Boolean) -> Unit,
    selectedJavaRuntime: JavaRuntimeVersion,
    onSelectedJavaRuntimeChange: (JavaRuntimeVersion) -> Unit,
    memoryBounds: MemoryAllocationBounds,
    allocatedMemoryMb: Int,
    onAllocatedMemoryChange: (Int) -> Unit,
    customJvmArgs: String,
    onCustomJvmArgsChange: (String) -> Unit,
    onResetCustomJvmArgs: () -> Unit,
    installedRuntimes: Map<JavaRuntimeVersion, InstalledJavaRuntime?>,
    downloadingRuntime: JavaRuntimeVersion?,
    runtimeDownloadProgress: Float?,
    runtimeDownloadStage: String?,
    runtimeErrorByVersion: Map<JavaRuntimeVersion, String>,
    onDownloadRuntime: (JavaRuntimeVersion) -> Unit,
    onReinstallRuntime: (JavaRuntimeVersion) -> Unit,
    onCancelRuntimeDownload: () -> Unit,
    onRequestDeleteRuntime: (JavaRuntimeVersion) -> Unit,
    isImportingRuntime: Boolean,
    runtimeImportError: String?,
    onImportRuntimeClick: () -> Unit,
) {
    val colors = LauncherTheme.colors
    var selectedCategory by remember { mutableStateOf(SettingsCategory.DISPLAY_AND_RENDERER) }
    val categoryScrollState = rememberScrollState()
    val categoryTabBounds = remember { mutableStateMapOf<SettingsCategory, Pair<Float, Float>>() }
    val indicatorCenterX = remember { Animatable(0f) }
    var indicatorInitialized by remember { mutableStateOf(false) }
    var viewportWidthPx by remember { mutableIntStateOf(0) }

    val selectedTabBounds = categoryTabBounds[selectedCategory]
    LaunchedEffect(selectedCategory, selectedTabBounds) {
        val bounds = selectedTabBounds ?: return@LaunchedEffect
        val targetCenterX = bounds.first + bounds.second * 0.5f
        if (!indicatorInitialized) {
            indicatorCenterX.snapTo(targetCenterX)
            indicatorInitialized = true
        } else {
            indicatorCenterX.animateTo(
                targetValue = targetCenterX,
                animationSpec = tween(durationMillis = 280, easing = SmoothTabSwitchEasing),
            )
        }
    }
    LaunchedEffect(selectedCategory, selectedTabBounds, viewportWidthPx) {
        val bounds = selectedTabBounds ?: return@LaunchedEffect
        if (viewportWidthPx > 0 && categoryScrollState.maxValue > 0) {
            val targetScroll = (bounds.first + bounds.second * 0.5f - viewportWidthPx * 0.5f)
                .roundToInt()
                .coerceIn(0, categoryScrollState.maxValue)
            categoryScrollState.animateScrollTo(
                value = targetScroll,
                animationSpec = tween(durationMillis = 280, easing = SmoothTabSwitchEasing),
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Top Category Tab Bar ("Display and Renderer", "Java Tweak", "Controls", "Appearance", "UI Components") with smooth gliding indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords ->
                    if (coords.size.width != viewportWidthPx) {
                        viewportWidthPx = coords.size.width
                    }
                }
                .horizontalScroll(categoryScrollState)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            Box {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val uiShapes = DomreiUiTheme.shapes
                    SettingsCategory.entries.forEach { category ->
                        val isSelected = selectedCategory == category
                        val tabShape = uiShapes.control
                        val tabBg by animateColorAsState(
                            targetValue = if (isSelected) colors.surfaceCardSelected else colors.transparent,
                            animationSpec = tween(durationMillis = 240, easing = SmoothTabSwitchEasing),
                            label = "settingsCategoryBg",
                        )
                        val tabBorder by animateColorAsState(
                            targetValue = if (isSelected) colors.borderSelectedCard else colors.transparent,
                            animationSpec = tween(durationMillis = 240, easing = SmoothTabSwitchEasing),
                            label = "settingsCategoryBorder",
                        )
                        val tabContentColor by animateColorAsState(
                            targetValue = if (isSelected) colors.accent else colors.textButton,
                            animationSpec = tween(durationMillis = 240, easing = SmoothTabSwitchEasing),
                            label = "settingsCategoryContent",
                        )

                        Box(
                            modifier = Modifier
                                .onGloballyPositioned { coords ->
                                    val bounds = coords.positionInParent().x to coords.size.width.toFloat()
                                    if (categoryTabBounds[category] != bounds) {
                                        categoryTabBounds[category] = bounds
                                    }
                                }
                                .domreiPressClickable(
                                    pressScale = 0.96f,
                                    onClick = { selectedCategory = category },
                                )
                                .clip(tabShape)
                                .background(tabBg)
                                .border(1.dp, tabBorder, tabShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 9.dp,
                                    bottom = 11.dp,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    painter = painterResource(id = category.iconRes),
                                    contentDescription = null,
                                    tint = tabContentColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(category.titleRes),
                                    color = tabContentColor,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Gliding active indicator bar along the bottom edge of the selected category tab
                val indicatorHalfWidthPx = with(LocalDensity.current) { 12.dp.toPx() }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 3.dp)
                        .graphicsLayer {
                            translationX = indicatorCenterX.value - indicatorHalfWidthPx
                            alpha = if (indicatorInitialized) 1f else 0f
                        }
                        .width(24.dp)
                        .height(3.dp)
                        .clip(DomreiUiTheme.shapes.indicator)
                        .background(colors.accent),
                )
            }
        }

        DomreiDivider()

        // Category content area kept warm across switches with smooth GPU slide & crossfade
        WarmDirectionalPageHost(
            pages = SettingsCategory.entries,
            selectedPage = selectedCategory,
            horizontal = true,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .windowInsetsPadding(WindowInsets.ime.exclude(WindowInsets(bottom = 21.dp))),
        ) { category, _ ->
            when (category) {
                SettingsCategory.DISPLAY_AND_RENDERER -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DisplayAndRendererSettingsContent(
                            selectedRendererDescriptor = selectedRendererDescriptor,
                            availableRenderers = availableRenderers,
                            onRendererSelect = onRendererSelect,
                            rendererConfigSpec = rendererConfigSpec,
                            rendererConfigState = rendererConfigState,
                            rendererConfigSummary = rendererConfigSummary,
                            onRendererConfigStateChange = onRendererConfigStateChange,
                            onResetRendererConfig = onResetRendererConfig,
                            isImportingRendererPlugin = isImportingRendererPlugin,
                            rendererPluginImportError = rendererPluginImportError,
                            onImportRendererPluginClick = onImportRendererPluginClick,
                            onRequestDeletePlugin = onRequestDeletePlugin,
                            resolutionScale = resolutionScale,
                            onResolutionScaleChange = onResolutionScaleChange,
                            requestMaxRefreshRate = requestMaxRefreshRate,
                            onRequestMaxRefreshRateChange = onRequestMaxRefreshRateChange,
                            surfaceVsync = surfaceVsync,
                            onSurfaceVsyncChange = onSurfaceVsyncChange,
                            useSurfaceViewRendering = useSurfaceViewRendering,
                            onUseSurfaceViewRenderingChange = onUseSurfaceViewRenderingChange,
                            sustainedPerformanceMode = sustainedPerformanceMode,
                            onSustainedPerformanceModeChange = onSustainedPerformanceModeChange,
                            useSystemVulkanDriver = useSystemVulkanDriver,
                            onUseSystemVulkanDriverChange = onUseSystemVulkanDriverChange,
                            selectedVulkanDriverDescriptor = selectedVulkanDriverDescriptor,
                            availableVulkanDrivers = availableVulkanDrivers,
                            onVulkanDriverSelect = onVulkanDriverSelect,
                            isImportingVulkanDriver = isImportingVulkanDriver,
                            vulkanDriverImportError = vulkanDriverImportError,
                            onImportVulkanDriverClick = onImportVulkanDriverClick,
                            onRequestDeleteVulkanDriver = onRequestDeleteVulkanDriver,
                        )
                    }
                }
                SettingsCategory.JAVA_TWEAK -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        JavaTweakSettingsContent(
                            autoSelectRuntime = autoSelectRuntime,
                            onAutoSelectRuntimeChange = onAutoSelectRuntimeChange,
                            selectedJavaRuntime = selectedJavaRuntime,
                            onSelectedJavaRuntimeChange = onSelectedJavaRuntimeChange,
                            jvmGcMode = jvmGcMode,
                            onJvmGcModeChange = onJvmGcModeChange,
                            memoryBounds = memoryBounds,
                            allocatedMemoryMb = allocatedMemoryMb,
                            onAllocatedMemoryChange = onAllocatedMemoryChange,
                            customJvmArgs = customJvmArgs,
                            onCustomJvmArgsChange = onCustomJvmArgsChange,
                            onResetCustomJvmArgs = onResetCustomJvmArgs,
                            installedRuntimes = installedRuntimes,
                            downloadingRuntime = downloadingRuntime,
                            runtimeDownloadProgress = runtimeDownloadProgress,
                            runtimeDownloadStage = runtimeDownloadStage,
                            runtimeErrorByVersion = runtimeErrorByVersion,
                            onDownloadRuntime = onDownloadRuntime,
                            onReinstallRuntime = onReinstallRuntime,
                            onCancelRuntimeDownload = onCancelRuntimeDownload,
                            onRequestDeleteRuntime = onRequestDeleteRuntime,
                            isImportingRuntime = isImportingRuntime,
                            runtimeImportError = runtimeImportError,
                            onImportRuntimeClick = onImportRuntimeClick,
                        )
                    }
                }
                SettingsCategory.CONTROLS -> Box(
                    modifier = Modifier.fillMaxSize(),
                )
                SettingsCategory.APPEARANCE -> {
                    val isDefaultBg = backgroundConfig.source is BackgroundSource.MinecraftSunset ||
                        backgroundConfig.source is BackgroundSource.SolidColor
                    val accentHex = remember(accentColor) { formatColorHex(accentColor) }
                    val isDefaultAccent = remember(accentColor) {
                        accentHex == formatColorHex(LauncherColorTokens.DefaultAccent)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Appearance Card: Background + Accent Color separated by a divider line
                        DomreiCard(
                            title = stringResource(R.string.settings_bg_title),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AppearanceSelectorResetRow(
                                label = stringResource(R.string.settings_bg_pick_media),
                                selectorEnabled = !isImportingBackground,
                                resetEnabled = !isDefaultBg && !isImportingBackground,
                                onSelectClick = onPickBackgroundMedia,
                                onResetClick = onResetBackground,
                                leadingSwatch = {
                                    DomreiActionButtonIcon(iconRes = R.drawable.ic_media, size = 15.dp)
                                },
                            )

                            if (isImportingBackground) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        color = colors.accent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_bg_importing),
                                        color = colors.textSubtle,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    )
                                }
                            } else if (!backgroundImportError.isNullOrBlank()) {
                                Text(
                                    text = backgroundImportError,
                                    color = colors.errorText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            // Divider line between the Background and Accent Color sections
                            DomreiDivider()

                            // Accent Color section -> [{current color}            {reset}]
                            Text(
                                text = stringResource(R.string.settings_accent_title),
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            AppearanceSelectorResetRow(
                                label = accentHex,
                                resetEnabled = !isDefaultAccent,
                                onSelectClick = onOpenAccentColorPicker,
                                onResetClick = { onAccentColorChange(LauncherColorTokens.DefaultAccent) },
                                leadingSwatch = {
                                    val swatchShape = DomreiUiTheme.shapes.badge
                                    Box(
                                        modifier = Modifier
                                            .width(28.dp)
                                            .height(18.dp)
                                            .clip(swatchShape)
                                            .background(accentColor)
                                            .border(1.dp, colors.borderModal, swatchShape),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceSelectorResetRow(
    label: String,
    resetEnabled: Boolean,
    onSelectClick: () -> Unit,
    onResetClick: () -> Unit,
    selectorEnabled: Boolean = true,
    leadingSwatch: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DomreiButton(
            text = label,
            variant = DomreiButtonVariant.SECONDARY,
            enabled = selectorEnabled,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
            leadingContent = leadingSwatch,
            onClick = onSelectClick,
            modifier = Modifier
                .weight(1f, fill = false)
                .padding(end = 12.dp),
        )

        DomreiButton(
            text = stringResource(R.string.action_reset),
            variant = DomreiButtonVariant.SECONDARY,
            enabled = resetEnabled,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            leadingContent = {
                DomreiActionButtonIcon(iconRes = R.drawable.ic_reset, size = 14.dp)
            },
            onClick = onResetClick,
        )
    }
}

@Composable
private fun DisplayAndRendererSettingsContent(
    selectedRendererDescriptor: RendererDescriptor,
    availableRenderers: List<RendererDescriptor>,
    onRendererSelect: (RendererDescriptor) -> Unit,
    rendererConfigSpec: RendererConfigSpec,
    rendererConfigState: RendererConfigState,
    rendererConfigSummary: String,
    onRendererConfigStateChange: (RendererConfigState) -> Unit,
    onResetRendererConfig: () -> Unit,
    isImportingRendererPlugin: Boolean = false,
    rendererPluginImportError: String? = null,
    onImportRendererPluginClick: () -> Unit = {},
    onRequestDeletePlugin: (RendererPlugin) -> Unit = {},
    resolutionScale: Int,
    onResolutionScaleChange: (Int) -> Unit,
    requestMaxRefreshRate: Boolean = true,
    onRequestMaxRefreshRateChange: (Boolean) -> Unit = {},
    surfaceVsync: Boolean = false,
    onSurfaceVsyncChange: (Boolean) -> Unit = {},
    useSurfaceViewRendering: Boolean = true,
    onUseSurfaceViewRenderingChange: (Boolean) -> Unit = {},
    sustainedPerformanceMode: Boolean = false,
    onSustainedPerformanceModeChange: (Boolean) -> Unit = {},
    useSystemVulkanDriver: Boolean = false,
    onUseSystemVulkanDriverChange: (Boolean) -> Unit = {},
    selectedVulkanDriverDescriptor: VulkanDriverDescriptor = VulkanDriverDescriptor.defaultOption(),
    availableVulkanDrivers: List<VulkanDriverDescriptor> = listOf(VulkanDriverDescriptor.defaultOption()),
    onVulkanDriverSelect: (VulkanDriverDescriptor) -> Unit = {},
    isImportingVulkanDriver: Boolean = false,
    vulkanDriverImportError: String? = null,
    onImportVulkanDriverClick: () -> Unit = {},
    onRequestDeleteVulkanDriver: (VulkanDriverInfo) -> Unit = {},
) {
    val colors = LauncherTheme.colors
    var isRendererDropdownOpen by remember { mutableStateOf(false) }
    var isConfigDropdownOpen by remember { mutableStateOf(false) }
    var isVulkanDriverDropdownOpen by remember { mutableStateOf(false) }
    LaunchedEffect(useSystemVulkanDriver) {
        if (useSystemVulkanDriver) {
            isVulkanDriverDropdownOpen = false
        }
    }

    // 1. Renderer Selection Card (ZalithLauncher2 built-in renderers + V1/V2/archive plugins)
    DomreiDropdownCard(
        selectedValue = selectedRendererDescriptor.displayName,
        expanded = isRendererDropdownOpen,
        onExpandedChange = { isRendererDropdownOpen = it },
        label = stringResource(R.string.settings_renderer_title),
        selectedPrefix = stringResource(R.string.settings_current_renderer_prefix),
        hasOptions = availableRenderers.isNotEmpty(),
        headerAction = {
            DomreiButton(
                text = stringResource(
                    if (isImportingRendererPlugin) R.string.action_importing else R.string.action_import,
                ),
                variant = DomreiButtonVariant.SECONDARY,
                enabled = !isImportingRendererPlugin,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                fontSize = 11.sp,
                contentSpacing = 5.dp,
                leadingContent = {
                    if (isImportingRendererPlugin) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(12.dp),
                        )
                    } else {
                        DomreiActionButtonIcon(
                            iconRes = R.drawable.ic_import,
                            contentDescription = stringResource(R.string.action_import),
                            size = 13.dp,
                        )
                    }
                },
                onClick = onImportRendererPluginClick,
            )
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (!rendererPluginImportError.isNullOrBlank()) {
            Text(
                text = rendererPluginImportError,
                color = colors.errorText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
        availableRenderers.forEach { descriptor ->
            val isSelected = descriptor.id == selectedRendererDescriptor.id
            val pluginInfo = descriptor.pluginInfo
            DomreiDropdownOption(
                selected = isSelected,
                onClick = {
                    onRendererSelect(descriptor)
                    isRendererDropdownOpen = false
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = descriptor.displayName,
                                color = if (isSelected) colors.accent else colors.textPrimary,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (descriptor.isPlugin) {
                                DomreiBadge(
                                    text = stringResource(R.string.settings_plugin_badge),
                                    tone = DomreiBadgeTone.ACCENT,
                                )
                            }
                        }
                        Text(
                            text = descriptor.subtitle,
                            color = colors.textSubtle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (pluginInfo != null && !pluginInfo.isInstalledApp) {
                        DomreiIconButton(
                            variant = DomreiButtonVariant.DANGER,
                            size = 30.dp,
                            onClick = { onRequestDeletePlugin(pluginInfo) },
                        ) {
                            DomreiActionButtonIcon(
                                iconRes = R.drawable.ic_remove,
                                contentDescription = stringResource(R.string.action_remove),
                                size = 14.dp,
                            )
                        }
                    }
                }
            }
        }
    }

    // 2. Renderer Configuration Card (for Configurable Plugins)
    if (rendererConfigSpec.isNotEmpty) {
        DomreiDropdownCard(
            selectedValue = rendererConfigSummary,
            expanded = isConfigDropdownOpen,
            onExpandedChange = { isConfigDropdownOpen = it },
            label = stringResource(R.string.settings_renderer_config_title),
            headerAction = {
                DomreiButton(
                    text = stringResource(R.string.action_reset),
                    variant = DomreiButtonVariant.SECONDARY,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                    fontSize = 11.sp,
                    contentSpacing = 5.dp,
                    leadingContent = {
                        DomreiActionButtonIcon(iconRes = R.drawable.ic_reset, size = 13.dp)
                    },
                    onClick = onResetRendererConfig,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rendererConfigSpec.selectables.forEach { selectable ->
                    var isSelectableOpen by remember(selectable.key) { mutableStateOf(false) }
                    val currentValue = rendererConfigState.selectedValues[selectable.key]
                        ?: selectable.defaultValue
                    val isChecked = if (selectable.checkBeforeUsage) {
                        rendererConfigState.selectedEnabled[selectable.key] ?: selectable.defaultChecked
                    } else {
                        true
                    }
                    val displayOptionLabel = selectable.optionLabels[currentValue] ?: currentValue

                    DomreiDropdownCard(
                        selectedValue = displayOptionLabel,
                        expanded = isSelectableOpen,
                        onExpandedChange = { isSelectableOpen = it },
                        label = selectable.title,
                        enabled = isChecked,
                        headerAction = if (selectable.checkBeforeUsage) {
                            {
                                DomreiSwitch(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        onRendererConfigStateChange(
                                            rendererConfigState.copy(
                                                selectedEnabled = rendererConfigState.selectedEnabled +
                                                    (selectable.key to checked),
                                            ),
                                        )
                                    },
                                )
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (!selectable.description.isNullOrBlank()) {
                            Text(
                                text = selectable.description.orEmpty(),
                                color = colors.textSubtle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                        selectable.options.forEach { option ->
                            val isOptionSelected = option == currentValue
                            DomreiDropdownOption(
                                selected = isOptionSelected,
                                onClick = {
                                    onRendererConfigStateChange(
                                        rendererConfigState.copy(
                                            selectedValues = rendererConfigState.selectedValues +
                                                (selectable.key to option),
                                        ),
                                    )
                                    isSelectableOpen = false
                                },
                            ) {
                                Text(
                                    text = selectable.optionLabels[option] ?: option,
                                    color = if (isOptionSelected) colors.accent else colors.textPrimary,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = if (isOptionSelected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                )
                            }
                        }
                    }
                }

                rendererConfigSpec.toggleables.forEach { toggleable ->
                    val checked = rendererConfigState.toggledKeys[toggleable.key]
                        ?: toggleable.defaultEnabled
                    DomreiSwitchRow(
                        title = toggleable.title,
                        subtitle = toggleable.description,
                        checked = checked,
                        onCheckedChange = { isChecked ->
                            onRendererConfigStateChange(
                                rendererConfigState.copy(
                                    toggledKeys = rendererConfigState.toggledKeys +
                                        (toggleable.key to isChecked),
                                ),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                rendererConfigSpec.customizables.forEach { custom ->
                    val currentText = rendererConfigState.customValues[custom.key]
                        ?: custom.defaultValue
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        DomreiTextField(
                            value = currentText,
                            onValueChange = { next ->
                                val filtered = if (custom.isNumber) {
                                    next.filter { it.isDigit() || it == '-' }
                                } else {
                                    next
                                }
                                onRendererConfigStateChange(
                                    rendererConfigState.copy(
                                        customValues = rendererConfigState.customValues +
                                            (custom.key to filtered),
                                    ),
                                )
                            },
                            label = custom.title,
                            placeholder = custom.defaultValue,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!custom.description.isNullOrBlank()) {
                            Text(
                                text = custom.description.orEmpty(),
                                color = colors.textSubtle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            )
                        }
                    }
                }
            }
        }
    }

    // 3. Display Resolution Scaling (Resize) Card
    DomreiCard(modifier = Modifier.fillMaxWidth()) {
        DomreiLabeledSlider(
            title = stringResource(R.string.settings_res_scale_title),
            valueLabel = "$resolutionScale%",
            value = resolutionScale.toFloat(),
            onValueChange = { onResolutionScaleChange(it.roundToInt().coerceIn(25, 100)) },
            valueRange = 25f..100f,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    DomreiSwitchRow(
        title = stringResource(R.string.settings_max_refresh_rate_title),
        subtitle = stringResource(R.string.settings_max_refresh_rate_description),
        checked = requestMaxRefreshRate,
        onCheckedChange = onRequestMaxRefreshRateChange,
        modifier = Modifier.fillMaxWidth(),
    )

    DomreiSwitchRow(
        title = stringResource(R.string.settings_surface_vsync_title),
        subtitle = stringResource(R.string.settings_surface_vsync_description),
        checked = surfaceVsync,
        onCheckedChange = onSurfaceVsyncChange,
        modifier = Modifier.fillMaxWidth(),
    )

    DomreiSwitchRow(
        title = stringResource(R.string.settings_surface_view_title),
        subtitle = stringResource(R.string.settings_surface_view_description),
        checked = useSurfaceViewRendering,
        onCheckedChange = onUseSurfaceViewRenderingChange,
        modifier = Modifier.fillMaxWidth(),
    )

    DomreiSwitchRow(
        title = stringResource(R.string.settings_sustained_perf_title),
        subtitle = stringResource(R.string.settings_sustained_perf_description),
        checked = sustainedPerformanceMode,
        onCheckedChange = onSustainedPerformanceModeChange,
        modifier = Modifier.fillMaxWidth(),
    )

    DomreiSwitchRow(
        title = stringResource(R.string.settings_system_vulkan_title),
        subtitle = stringResource(R.string.settings_system_vulkan_description),
        checked = useSystemVulkanDriver,
        onCheckedChange = onUseSystemVulkanDriverChange,
        modifier = Modifier.fillMaxWidth(),
    )

    AnimatedVisibility(
        visible = !useSystemVulkanDriver,
        enter = fadeIn(tween(durationMillis = 180)) + expandVertically(tween(durationMillis = 220, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(durationMillis = 140)) + shrinkVertically(tween(durationMillis = 180, easing = FastOutSlowInEasing)),
    ) {
        DomreiDropdownCard(
            selectedValue = selectedVulkanDriverDescriptor.displayName,
            expanded = isVulkanDriverDropdownOpen,
            onExpandedChange = { isVulkanDriverDropdownOpen = it },
            label = stringResource(R.string.settings_vulkan_driver_title),
            selectedPrefix = stringResource(R.string.settings_current_vulkan_driver_prefix),
            hasOptions = availableVulkanDrivers.isNotEmpty(),
            headerAction = {
                DomreiButton(
                    text = stringResource(
                        if (isImportingVulkanDriver) R.string.action_importing else R.string.action_import,
                    ),
                    variant = DomreiButtonVariant.SECONDARY,
                    enabled = !isImportingVulkanDriver,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                    fontSize = 11.sp,
                    contentSpacing = 5.dp,
                    leadingContent = {
                        if (isImportingVulkanDriver) {
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 1.8.dp,
                                modifier = Modifier.size(12.dp),
                            )
                        } else {
                            DomreiActionButtonIcon(
                                iconRes = R.drawable.ic_import,
                                contentDescription = stringResource(R.string.action_import),
                                size = 13.dp,
                            )
                        }
                    },
                    onClick = onImportVulkanDriverClick,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (!vulkanDriverImportError.isNullOrBlank()) {
                Text(
                    text = vulkanDriverImportError,
                    color = colors.errorText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
            availableVulkanDrivers.forEach { driver ->
                val isSelected = driver.id == selectedVulkanDriverDescriptor.id
                val driverInfo = driver.driverInfo
                DomreiDropdownOption(
                    selected = isSelected,
                    onClick = {
                        onVulkanDriverSelect(driver)
                        isVulkanDriverDropdownOpen = false
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = driver.displayName,
                                    color = if (isSelected) colors.accent else colors.textPrimary,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (!driver.isDefault) {
                                    DomreiBadge(
                                        text = stringResource(R.string.settings_vulkan_driver_badge),
                                        tone = DomreiBadgeTone.ACCENT,
                                    )
                                }
                            }
                            Text(
                                text = driver.subtitle,
                                color = colors.textSubtle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (driverInfo != null) {
                            DomreiIconButton(
                                variant = DomreiButtonVariant.DANGER,
                                size = 30.dp,
                                onClick = { onRequestDeleteVulkanDriver(driverInfo) },
                            ) {
                                DomreiActionButtonIcon(
                                    iconRes = R.drawable.ic_remove,
                                    contentDescription = stringResource(R.string.action_remove),
                                    size = 14.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JavaTweakSettingsContent(
    autoSelectRuntime: Boolean,
    onAutoSelectRuntimeChange: (Boolean) -> Unit,
    selectedJavaRuntime: JavaRuntimeVersion,
    onSelectedJavaRuntimeChange: (JavaRuntimeVersion) -> Unit,
    jvmGcMode: JvmGcMode = JvmGcMode.G1_TUNED,
    onJvmGcModeChange: (JvmGcMode) -> Unit = {},
    memoryBounds: MemoryAllocationBounds,
    allocatedMemoryMb: Int,
    onAllocatedMemoryChange: (Int) -> Unit,
    customJvmArgs: String,
    onCustomJvmArgsChange: (String) -> Unit,
    onResetCustomJvmArgs: () -> Unit,
    installedRuntimes: Map<JavaRuntimeVersion, InstalledJavaRuntime?>,
    downloadingRuntime: JavaRuntimeVersion?,
    runtimeDownloadProgress: Float?,
    runtimeDownloadStage: String?,
    runtimeErrorByVersion: Map<JavaRuntimeVersion, String>,
    onDownloadRuntime: (JavaRuntimeVersion) -> Unit,
    onReinstallRuntime: (JavaRuntimeVersion) -> Unit,
    onCancelRuntimeDownload: () -> Unit,
    onRequestDeleteRuntime: (JavaRuntimeVersion) -> Unit,
    isImportingRuntime: Boolean,
    runtimeImportError: String?,
    onImportRuntimeClick: () -> Unit,
) {
    val colors = LauncherTheme.colors
    val uiShapes = DomreiUiTheme.shapes
    var isRuntimeDropdownOpen by remember { mutableStateOf(false) }
    var openOptionsRuntime by remember { mutableStateOf<JavaRuntimeVersion?>(null) }

    LaunchedEffect(isRuntimeDropdownOpen) {
        if (!isRuntimeDropdownOpen) {
            openOptionsRuntime = null
        }
    }

    val currentValueText = if (autoSelectRuntime) {
        stringResource(R.string.settings_runtime_auto_label)
    } else {
        selectedJavaRuntime.displayName
    }
    val isAnyDownloading = downloadingRuntime != null
    val isBusy = isAnyDownloading || isImportingRuntime

    // 1. Runtime Manager Dropdown Card (with compact Import button inside top-right)
    DomreiDropdownCard(
        selectedValue = currentValueText,
        expanded = isRuntimeDropdownOpen,
        onExpandedChange = { isRuntimeDropdownOpen = it },
        label = stringResource(R.string.settings_java_runtime_manager_title),
        selectedPrefix = stringResource(R.string.settings_current_runtime_prefix),
        headerAction = {
            DomreiButton(
                text = stringResource(
                    if (isImportingRuntime) R.string.action_importing else R.string.action_import,
                ),
                variant = DomreiButtonVariant.SECONDARY,
                enabled = !isBusy,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                fontSize = 11.sp,
                contentSpacing = 5.dp,
                leadingContent = {
                    if (isImportingRuntime) {
                        CircularProgressIndicator(
                            color = colors.accent,
                            strokeWidth = 1.8.dp,
                            modifier = Modifier.size(12.dp),
                        )
                    } else {
                        DomreiActionButtonIcon(
                            iconRes = R.drawable.ic_import,
                            contentDescription = stringResource(R.string.action_import),
                            size = 13.dp,
                        )
                    }
                },
                onClick = onImportRuntimeClick,
            )
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        JavaRuntimeVersion.entries.forEach { runtime ->
            val installedInfo = installedRuntimes[runtime]
            val isInstalled = installedInfo != null
            val isActive = !autoSelectRuntime && selectedJavaRuntime == runtime
            val isDownloadingThis = downloadingRuntime == runtime
            val isMenuOpen = openOptionsRuntime == runtime
            val runtimeError = runtimeErrorByVersion[runtime]
            val moreBtnBg by animateColorAsState(
                targetValue = if (isMenuOpen) colors.surfaceCardSelected else colors.transparent,
                animationSpec = tween(durationMillis = 180),
                label = "runtimeMoreBtnBg_${runtime.dirName}",
            )
            val moreBtnRotation by animateFloatAsState(
                targetValue = if (isMenuOpen) 90f else 0f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = 420f,
                ),
                label = "runtimeMoreBtnRotation_${runtime.dirName}",
            )

            DomreiDropdownOption(
                selected = isActive,
                onClick = if (!autoSelectRuntime) {
                    {
                        openOptionsRuntime = null
                        onSelectedJavaRuntimeChange(runtime)
                        isRuntimeDropdownOpen = false
                    }
                } else {
                    null
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = runtime.displayName,
                            color = if (isActive) colors.accent else colors.textPrimary,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 13.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Text(
                            text = runtime.supportedMinecraftRange,
                            color = colors.textSubtle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        when {
                            isDownloadingThis -> {
                                DomreiButton(
                                    text = stringResource(R.string.action_cancel),
                                    variant = DomreiButtonVariant.DANGER,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    contentSpacing = 5.dp,
                                    leadingContent = {
                                        DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 12.dp)
                                    },
                                    onClick = onCancelRuntimeDownload,
                                )
                            }
                            !isInstalled -> {
                                DomreiButton(
                                    text = stringResource(R.string.action_download),
                                    variant = DomreiButtonVariant.PRIMARY,
                                    enabled = !isBusy,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    contentSpacing = 5.dp,
                                    leadingContent = {
                                        DomreiActionButtonIcon(iconRes = R.drawable.ic_download, size = 13.dp)
                                    },
                                    onClick = {
                                        openOptionsRuntime = null
                                        onDownloadRuntime(runtime)
                                    },
                                )
                            }
                            else -> {
                                AnimatedVisibility(
                                    visible = isMenuOpen,
                                    enter = fadeIn(
                                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                    ) + expandHorizontally(
                                        animationSpec = spring(
                                            dampingRatio = 0.82f,
                                            stiffness = 440f,
                                        ),
                                        expandFrom = Alignment.End,
                                    ),
                                    exit = fadeOut(
                                        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                    ) + shrinkHorizontally(
                                        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
                                        shrinkTowards = Alignment.End,
                                    ),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        DomreiButton(
                                            text = stringResource(R.string.action_reinstall),
                                            variant = DomreiButtonVariant.SECONDARY,
                                            enabled = !isBusy,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            contentSpacing = 5.dp,
                                            leadingContent = {
                                                DomreiActionButtonIcon(iconRes = R.drawable.ic_reinstall, size = 13.dp)
                                            },
                                            onClick = {
                                                openOptionsRuntime = null
                                                onReinstallRuntime(runtime)
                                            },
                                        )
                                        DomreiButton(
                                            text = stringResource(R.string.action_remove),
                                            variant = DomreiButtonVariant.DANGER,
                                            enabled = !isBusy,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            contentSpacing = 5.dp,
                                            leadingContent = {
                                                DomreiActionButtonIcon(iconRes = R.drawable.ic_remove, size = 13.dp)
                                            },
                                            onClick = {
                                                openOptionsRuntime = null
                                                onRequestDeleteRuntime(runtime)
                                            },
                                        )
                                    }
                                }

                                // {•••} More options button for Reinstall / Remove
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .domreiPressClickable(
                                            enabled = !isBusy,
                                            pressScale = 0.90f,
                                            onClick = {
                                                openOptionsRuntime = if (isMenuOpen) null else runtime
                                            },
                                        )
                                        .clip(uiShapes.control)
                                        .background(moreBtnBg),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_more_horiz),
                                        contentDescription = stringResource(R.string.action_more_options),
                                        tint = colors.textSecondary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer { rotationZ = moreBtnRotation },
                                    )
                                }
                            }
                        }
                    }
                }

                if (isDownloadingThis) {
                    DomreiProgressBar(
                        progress = runtimeDownloadProgress,
                        label = runtimeDownloadStage ?: stringResource(
                            R.string.runtime_downloading_format,
                            runtime.displayName,
                        ),
                        showPercent = true,
                    )
                } else if (!runtimeError.isNullOrBlank()) {
                    Text(
                        text = runtimeError,
                        color = colors.errorText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (!runtimeImportError.isNullOrBlank()) {
        Text(
            text = runtimeImportError,
            color = colors.errorText,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }

    // 2. Automatic Runtime Selection Switch (single box layer)
    DomreiSwitchRow(
        title = stringResource(R.string.settings_auto_runtime_title),
        checked = autoSelectRuntime,
        onCheckedChange = onAutoSelectRuntimeChange,
    )

    // 3. Allocated RAM (Memory) Slider Card (dynamic bounds & default from device RAM)
    val memorySliderSteps = remember(memoryBounds) {
        ((memoryBounds.maxMemoryMb - memoryBounds.minMemoryMb) / memoryBounds.stepMb - 1)
            .coerceAtLeast(0)
    }

    DomreiCard(modifier = Modifier.fillMaxWidth()) {
        DomreiLabeledSlider(
            title = stringResource(R.string.settings_memory_title),
            valueLabel = stringResource(R.string.settings_memory_value_format, allocatedMemoryMb),
            value = allocatedMemoryMb.toFloat(),
            onValueChange = { raw ->
                onAllocatedMemoryChange(JavaPreferences.snapMemoryMb(raw.roundToInt(), memoryBounds))
            },
            valueRange = memoryBounds.minMemoryMb.toFloat()..memoryBounds.maxMemoryMb.toFloat(),
            steps = memorySliderSteps,
            enabled = memoryBounds.maxMemoryMb > memoryBounds.minMemoryMb,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    // 4. Garbage Collector Profile Card
    var isGcDropdownOpen by remember { mutableStateOf(false) }
    DomreiDropdownCard(
        selectedValue = jvmGcMode.displayName,
        expanded = isGcDropdownOpen,
        onExpandedChange = { isGcDropdownOpen = it },
        label = stringResource(R.string.settings_gc_title),
        selectedPrefix = stringResource(R.string.settings_current_runtime_prefix),
        modifier = Modifier.fillMaxWidth(),
    ) {
        JvmGcMode.entries.forEach { mode ->
            val selected = mode == jvmGcMode
            DomreiDropdownOption(
                selected = selected,
                onClick = {
                    onJvmGcModeChange(mode)
                    isGcDropdownOpen = false
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = mode.displayName,
                        color = if (selected) colors.accent else colors.textPrimary,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                    )
                    Text(
                        text = mode.description,
                        color = colors.textSubtle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    // 5. Custom JVM Arguments Card
    DomreiCard(
        title = stringResource(R.string.settings_jvm_args_title),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DomreiTextField(
                value = customJvmArgs,
                onValueChange = onCustomJvmArgsChange,
                placeholder = stringResource(R.string.settings_jvm_args_hint),
                singleLine = true,
                imeAction = ImeAction.Done,
                modifier = Modifier.weight(1f),
            )

            DomreiButton(
                text = stringResource(R.string.action_clear),
                variant = DomreiButtonVariant.SECONDARY,
                enabled = customJvmArgs.isNotEmpty(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                fontSize = 12.sp,
                contentSpacing = 5.dp,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_cancel, size = 13.dp)
                },
                onClick = onResetCustomJvmArgs,
            )
        }
    }
}

@Preview(
    showBackground = true,
    device = "spec:width=891dp,height=411dp,dpi=420,isRound=false,chinSize=0dp,orientation=landscape"
)
@Composable
fun LauncherScreenPreview() {
    DomreiLauncherTheme {
        LauncherScreen()
    }
}
