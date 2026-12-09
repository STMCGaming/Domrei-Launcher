package com.domrei.launcher.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.annotation.DrawableRes
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import com.domrei.launcher.minecraft.DownloadStageStatus
import com.domrei.launcher.minecraft.InstallProgressSnapshot
import com.domrei.launcher.ui.theme.LauncherTheme
import com.domrei.uicomponents.DomreiButton
import com.domrei.uicomponents.DomreiButtonVariant
import com.domrei.uicomponents.DomreiCard
import com.domrei.uicomponents.DomreiUiDefaults
import com.domrei.uicomponents.DomreiUiTheme
import com.domrei.uicomponents.domreiPressClickable
import com.domrei.uicomponents.domreiSurface
import java.util.Locale
import com.domrei.launcher.*
import com.domrei.launcher.launch.*
import com.domrei.launcher.ui.components.*
import com.domrei.launcher.ui.dialogs.*
import com.domrei.launcher.ui.panels.*
import com.domrei.launcher.R

internal val PROGRESS_BAR_EXPANDED_HEIGHT = 264.dp
internal val SmoothTabSwitchEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
internal val PlayExpandEasing = CubicBezierEasing(0.22f, 0.80f, 0.24f, 1.0f)
internal val PlayCollapseSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 430f,
    visibilityThreshold = 0.001f,
)

/**
 * Shared directional slide + crossfade transition for smooth tab-to-tab and category-to-category switches.
 */
internal fun smoothDirectionalSwitchSpec(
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
 * Keeps visited tab/category pages warm in composition and drives tab switches purely via
 * GPU-accelerated `graphicsLayer` transforms and opacity fades so switching tabs never freezes
 * to recreate views, while avoiding eager pre-mounting of unvisited tabs and sub-panels.
 */
@Composable
internal fun <T : Enum<T>> WarmDirectionalPageHost(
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
internal fun InstanceLoaderIcon(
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
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 150, easing = SmoothTabSwitchEasing),
        ) + scaleIn(
            initialScale = 0.93f,
            animationSpec = tween(durationMillis = 170, easing = SmoothTabSwitchEasing),
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 170, easing = SmoothTabSwitchEasing),
            initialOffsetY = { fullHeight -> fullHeight / 16 },
        ),
        exit = fadeOut(
            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        ) + scaleOut(
            targetScale = 0.95f,
            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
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
                        val imeShowing = ViewCompat.getRootWindowInsets(view)
                            ?.isVisible(WindowInsetsCompat.Type.ime()) == true || isKeyboardActive
                        if (imeShowing) {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                        } else {
                            onDismiss()
                        }
                    },
                )
                .imePadding()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
internal fun DomreiActionButtonIcon(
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

/**
 * Shared selectable version list row used by both Minecraft version and loader version pickers.
 */
@Composable
internal fun VersionSelectionRow(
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
internal fun ProgressTaskIcon(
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
    blurredBackdropScale: Float = 1f,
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
        task.loaderType == InstanceLoaderType.HORIZON ->
            "${task.instanceName} • Horizon (${task.mcVersion})"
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
    val progressGradientBrush = remember(
        hasError,
        colors.errorStrong,
        colors.error,
        colors.accentSecondary,
        colors.accent,
    ) {
        Brush.horizontalGradient(
            if (hasError) {
                listOf(colors.errorStrong, colors.error)
            } else {
                listOf(colors.accentSecondary, colors.accent)
            },
        )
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
                val invScale = if (blurredBackdropScale != 1f) 1f / blurredBackdropScale else 1f
                translate(
                    left = backdropRegionLeftPx - pillLeftPx,
                    top = backdropRegionTopPx - pillTopPx,
                ) {
                    if (invScale != 1f) {
                        scale(scaleX = invScale, scaleY = invScale, pivot = Offset.Zero) {
                            drawLayer(blurredBackdropLayer)
                        }
                    } else {
                        drawLayer(blurredBackdropLayer)
                    }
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
        val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val glassTintBrush = remember(supportsBlur, colors) {
            if (supportsBlur) {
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
        }
        val islandBorderBrush = remember(statusAccentColor, colors.borderButton, colors.white) {
            Brush.verticalGradient(
                0.0f to statusAccentColor.copy(alpha = 0.48f),
                0.5f to colors.borderButton,
                1.0f to colors.white.copy(alpha = 0.30f),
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
                    brush = islandBorderBrush,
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
                                    .background(progressGradientBrush),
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
                                fontFeatureSettings = "tnum",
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
                                .background(progressGradientBrush),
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
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(
                            items = files,
                            key = { item -> item.fileName },
                        ) { item ->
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
                                        fontFeatureSettings = "tnum",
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
internal fun BoxScope.FrostedGlassBackdrop(
    blurredBackgroundLayer: GraphicsLayer?,
    blurredBackgroundScale: Float = 1f,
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
            val invScale = if (blurredBackgroundScale != 1f) 1f / blurredBackgroundScale else 1f
            translate(
                left = backgroundRootOffset.x - panelRootOffset.x,
                top = backgroundRootOffset.y - panelRootOffset.y,
            ) {
                if (invScale != 1f) {
                    scale(scaleX = invScale, scaleY = invScale, pivot = Offset.Zero) {
                        drawLayer(blurredBackgroundLayer)
                    }
                } else {
                    drawLayer(blurredBackgroundLayer)
                }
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
            .background(colors.glassBackdropBrush(supportsBlur = supportsBlur)),
    )
}

@Immutable
internal data class ActivityResizeFrame(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val cornerRadiusPx: Float,
    val containerAlpha: Float,
    val glassAlpha: Float,
    val backdropBlackAlpha: Float,
    val borderAlpha: Float,
    val accentBorderAlpha: Float,
    val auraAlpha: Float,
    val labelAlpha: Float,
    val labelScale: Float,
) {
    val width: Float get() = (right - left).coerceAtLeast(1f)
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f
}

/**
 * Computes sub-pixel geometry and visual blend weights for the launcher-to-activity container
 * expand/collapse transition without allocating per-frame Compose shapes or gradients.
 */
internal object ActivityResizeTransitionMath {
    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        if (edge1 <= edge0) return if (x >= edge1) 1f else 0f
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
        start + (end - start) * fraction

    fun computeFrame(
        fraction: Float,
        startLeftPx: Float,
        startTopPx: Float,
        startWidthPx: Float,
        startHeightPx: Float,
        viewportWidthPx: Float,
        viewportHeightPx: Float,
        startCornerPx: Float,
        isPlaySource: Boolean,
    ): ActivityResizeFrame {
        val p = fraction.coerceIn(0f, 1f)
        val safeViewW = viewportWidthPx.coerceAtLeast(1f)
        val safeViewH = viewportHeightPx.coerceAtLeast(1f)
        val clampedW = startWidthPx.coerceIn(1f, safeViewW)
        val clampedH = startHeightPx.coerceIn(1f, safeViewH)
        val clampedLeft = startLeftPx.coerceIn(0f, (safeViewW - clampedW).coerceAtLeast(0f))
        val clampedTop = startTopPx.coerceIn(0f, (safeViewH - clampedH).coerceAtLeast(0f))

        val left = lerpFloat(clampedLeft, 0f, p)
        val top = lerpFloat(clampedTop, 0f, p)
        val right = lerpFloat(clampedLeft + clampedW, safeViewW, p)
        val bottom = lerpFloat(clampedTop + clampedH, safeViewH, p)

        // Straighten corners monotonically as the card reaches fullscreen edges.
        val cornerFinish = smoothStep(0.22f, 0.98f, p)
        val cornerRadiusPx = startCornerPx.coerceAtLeast(0f) * (1f - cornerFinish)

        // Play button hides underneath immediately; compact secondary buttons crossfade cleanly
        // on lift-off/settle so labels never clip or pop against the starting pill.
        val containerAlpha = if (isPlaySource) 1f else smoothStep(0f, 0.16f, p)

        val backdropBlackAlpha = smoothStep(0.06f, 0.90f, p)
        val glassAlpha = (1f - backdropBlackAlpha).coerceIn(0f, 1f)

        val midPulse = kotlin.math.sin(p * kotlin.math.PI).toFloat().coerceIn(0f, 1f)
        val borderAlpha = (1f - smoothStep(0.50f, 0.94f, p)).coerceIn(0f, 1f)
        val accentBorderAlpha = (midPulse * 0.72f * borderAlpha).coerceIn(0f, 1f)
        val auraAlpha = (midPulse * 0.14f * glassAlpha).coerceIn(0f, 1f)

        val labelProgress = (p / 0.34f).coerceIn(0f, 1f)
        val labelEase = smoothStep(0f, 1f, labelProgress)
        val labelAlpha = if (isPlaySource) (1f - labelEase).coerceIn(0f, 1f) else 0f
        val labelScale = lerpFloat(1f, 0.90f, labelEase)

        return ActivityResizeFrame(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            cornerRadiusPx = cornerRadiusPx,
            containerAlpha = containerAlpha,
            glassAlpha = glassAlpha,
            backdropBlackAlpha = backdropBlackAlpha,
            borderAlpha = borderAlpha,
            accentBorderAlpha = accentBorderAlpha,
            auraAlpha = auraAlpha,
            labelAlpha = labelAlpha,
            labelScale = labelScale,
        )
    }
}

@Composable
internal fun PlayLaunchExpandOverlay(
    fractionProvider: () -> Float,
    playButtonPosInRoot: Offset?,
    playButtonSizePx: IntSize?,
    instanceName: String,
    screenWidth: Dp,
    screenHeight: Dp,
    sharedTimeSeconds: State<Float>,
    blurredBackgroundLayer: GraphicsLayer?,
    blurredBackgroundScale: Float = 1f,
    backgroundRootOffset: Offset,
    backgroundFrameTick: () -> Int,
    labelTitle: String = "",
) {
    val colors = LauncherTheme.colors
    val density = LocalDensity.current
    val supportsBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val isPlaySource = labelTitle.isEmpty()

    val screenWidthPx = with(density) { screenWidth.toPx().coerceAtLeast(1f) }
    val screenHeightPx = with(density) { screenHeight.toPx().coerceAtLeast(1f) }
    val defaultW = with(density) { 200.dp.toPx() }
    val defaultH = with(density) { 56.dp.toPx() }
    val defaultEndPad = with(density) { 56.dp.toPx() }
    val defaultBottomPad = with(density) { 38.dp.toPx() }

    val startW = playButtonSizePx?.width?.toFloat()?.takeIf { it > 0f } ?: defaultW
    val startH = playButtonSizePx?.height?.toFloat()?.takeIf { it > 0f } ?: defaultH
    val startWidthDp = with(density) { startW.toDp() }
    val startCornerPx = with(density) {
        (if (isPlaySource) DomreiUiDefaults.ContainerCornerRadius else DomreiUiDefaults.ControlCornerRadius).toPx()
    }
    val glassBrush = remember(colors, supportsBlur) { colors.glassBackdropBrush(supportsBlur = supportsBlur) }
    val borderBrush = colors.panelBorderBrush
    val borderStrokeWidthPx = with(density) { 1.dp.toPx() }
    val borderStroke = remember(borderStrokeWidthPx) { Stroke(width = borderStrokeWidthPx) }
    val clipPath = remember { Path() }
    val overlayRootOffsetRef = remember { arrayOf(Offset.Zero) }
    val invBlurScale = if (blurredBackgroundScale != 1f) 1f / blurredBackgroundScale else 1f

    fun resolveStartOrigin(overlayRoot: Offset): Offset {
        val rawLeft = playButtonPosInRoot?.let { pos -> pos.x - overlayRoot.x }
            ?: (screenWidthPx - defaultEndPad - defaultW)
        val rawTop = playButtonPosInRoot?.let { pos -> pos.y - overlayRoot.y }
            ?: (screenHeightPx - defaultBottomPad - defaultH)
        return Offset(rawLeft, rawTop)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    overlayRootOffsetRef[0] = coords.positionInRoot()
                }
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        // Pure GPU draw/layer pass: sub-pixel float coordinates, zero recomposition per frame,
        // and zero 1-frame-stale blur offset jitter.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val origin = resolveStartOrigin(overlayRootOffsetRef[0])
                    val frame = ActivityResizeTransitionMath.computeFrame(
                        fraction = fractionProvider(),
                        startLeftPx = origin.x,
                        startTopPx = origin.y,
                        startWidthPx = startW,
                        startHeightPx = startH,
                        viewportWidthPx = size.width.coerceAtLeast(screenWidthPx),
                        viewportHeightPx = size.height.coerceAtLeast(screenHeightPx),
                        startCornerPx = startCornerPx,
                        isPlaySource = isPlaySource,
                    )
                    alpha = frame.containerAlpha
                },
        ) {
            @Suppress("UNUSED_EXPRESSION")
            sharedTimeSeconds.value
            @Suppress("UNUSED_EXPRESSION")
            backgroundFrameTick()

            val overlayRoot = overlayRootOffsetRef[0]
            val origin = resolveStartOrigin(overlayRoot)
            val frame = ActivityResizeTransitionMath.computeFrame(
                fraction = fractionProvider(),
                startLeftPx = origin.x,
                startTopPx = origin.y,
                startWidthPx = startW,
                startHeightPx = startH,
                viewportWidthPx = size.width.coerceAtLeast(1f),
                viewportHeightPx = size.height.coerceAtLeast(1f),
                startCornerPx = startCornerPx,
                isPlaySource = isPlaySource,
            )

            val cornerRadius = CornerRadius(frame.cornerRadiusPx, frame.cornerRadiusPx)
            clipPath.rewind()
            clipPath.addRoundRect(
                RoundRect(
                    left = frame.left,
                    top = frame.top,
                    right = frame.right,
                    bottom = frame.bottom,
                    cornerRadius = cornerRadius,
                ),
            )

            clipPath(clipPath) {
                val topLeft = Offset(frame.left, frame.top)
                val rectSize = Size(frame.width, frame.height)

                if (frame.glassAlpha > 0.005f) {
                    if (blurredBackgroundLayer != null) {
                        translate(
                            left = backgroundRootOffset.x - overlayRoot.x,
                            top = backgroundRootOffset.y - overlayRoot.y,
                        ) {
                            if (invBlurScale != 1f) {
                                scale(scaleX = invBlurScale, scaleY = invBlurScale, pivot = Offset.Zero) {
                                    drawLayer(blurredBackgroundLayer)
                                }
                            } else {
                                drawLayer(blurredBackgroundLayer)
                            }
                        }
                    } else {
                        drawRect(
                            color = Color(0xFF060B18),
                            topLeft = topLeft,
                            size = rectSize,
                        )
                    }
                    drawRect(
                        brush = glassBrush,
                        topLeft = topLeft,
                        size = rectSize,
                    )
                }

                if (frame.auraAlpha > 0.004f) {
                    drawRect(
                        color = colors.accent.copy(alpha = frame.auraAlpha),
                        topLeft = topLeft,
                        size = rectSize,
                    )
                }

                if (frame.backdropBlackAlpha > 0.002f) {
                    drawRect(
                        color = Color.Black.copy(alpha = frame.backdropBlackAlpha),
                        topLeft = topLeft,
                        size = rectSize,
                    )
                }
            }

            if (frame.borderAlpha > 0.01f && frame.width > borderStrokeWidthPx && frame.height > borderStrokeWidthPx) {
                val inset = borderStrokeWidthPx * 0.5f
                val strokeCorner = CornerRadius(
                    (frame.cornerRadiusPx - inset).coerceAtLeast(0f),
                    (frame.cornerRadiusPx - inset).coerceAtLeast(0f),
                )
                val borderTopLeft = Offset(frame.left + inset, frame.top + inset)
                val borderSize = Size(
                    (frame.width - borderStrokeWidthPx).coerceAtLeast(1f),
                    (frame.height - borderStrokeWidthPx).coerceAtLeast(1f),
                )
                drawRoundRect(
                    brush = borderBrush,
                    topLeft = borderTopLeft,
                    size = borderSize,
                    cornerRadius = strokeCorner,
                    alpha = frame.borderAlpha,
                    style = borderStroke,
                )
                if (frame.accentBorderAlpha > 0.01f) {
                    drawRoundRect(
                        color = colors.accent.copy(alpha = frame.accentBorderAlpha),
                        topLeft = borderTopLeft,
                        size = borderSize,
                        cornerRadius = strokeCorner,
                        style = borderStroke,
                    )
                }
            }
        }

        // Play label tracks card center directly in GPU layer phase with zero layout thrash.
        if (isPlaySource) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .widthIn(max = startWidthDp)
                    .padding(horizontal = 14.dp)
                    .graphicsLayer {
                        val origin = resolveStartOrigin(overlayRootOffsetRef[0])
                        val frame = ActivityResizeTransitionMath.computeFrame(
                            fraction = fractionProvider(),
                            startLeftPx = origin.x,
                            startTopPx = origin.y,
                            startWidthPx = startW,
                            startHeightPx = startH,
                            viewportWidthPx = screenWidthPx,
                            viewportHeightPx = screenHeightPx,
                            startCornerPx = startCornerPx,
                            isPlaySource = true,
                        )
                        translationX = frame.centerX - screenWidthPx * 0.5f
                        translationY = frame.centerY - screenHeightPx * 0.5f
                        alpha = frame.labelAlpha
                        scaleX = frame.labelScale
                        scaleY = frame.labelScale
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

@Composable
internal fun NavigationRailButton(
    destination: LauncherDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LauncherTheme.colors
    val itemShape = DomreiUiTheme.shapes.control
    val bgColorState = animateColorAsState(
        targetValue = if (selected) colors.surfaceCardSelected else colors.transparent,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "navItemBg",
    )
    val borderColorState = animateColorAsState(
        targetValue = if (selected) colors.borderSelectedCard else colors.transparent,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "navItemBorder",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.textButton,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "navItemContent",
    )
    val selectedScaleState = animateFloatAsState(
        targetValue = if (selected) 1.03f else 1.0f,
        animationSpec = tween(durationMillis = 240, easing = SmoothTabSwitchEasing),
        label = "navItemSelectedScale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val s = selectedScaleState.value
                scaleX = s
                scaleY = s
            }
            .semantics { this.selected = selected }
            .domreiPressClickable(
                pressScale = 0.92f,
                role = Role.Tab,
                onClick = onClick,
            )
            .domreiSurface(
                shape = itemShape,
                backgroundColor = bgColorState,
                borderColor = borderColorState,
            )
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

/** Unboxed accent label used beside plugin renderers and custom Vulkan drivers. */
@Composable
internal fun InlineTagLabel(
    text: String,
    color: Color,
) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun LauncherBackHandlers(
    hasActiveDialog: Boolean,
    isProgressBarExpanded: Boolean,
    isChangePanelOpen: Boolean,
    hasOpenDestination: Boolean,
    onDismissDialog: () -> Unit,
    onCollapseProgressBar: () -> Unit,
    onCloseChangePanel: () -> Unit,
    onCloseDestination: () -> Unit,
) {
    BackHandler(enabled = hasActiveDialog) {
        onDismissDialog()
    }
    BackHandler(enabled = !hasActiveDialog && isProgressBarExpanded) {
        onCollapseProgressBar()
    }
    BackHandler(enabled = !hasActiveDialog && !isProgressBarExpanded && isChangePanelOpen) {
        onCloseChangePanel()
    }
    BackHandler(enabled = !hasActiveDialog && !isProgressBarExpanded && !isChangePanelOpen && hasOpenDestination) {
        onCloseDestination()
    }
}
