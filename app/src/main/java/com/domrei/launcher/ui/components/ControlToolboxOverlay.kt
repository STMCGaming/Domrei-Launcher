package com.domrei.launcher.ui.components

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.domrei.launcher.R
import com.domrei.launcher.ui.theme.LauncherTheme
import com.domrei.uicomponents.DomreiUiTheme
import com.domrei.uicomponents.domreiPressClickable
import kotlin.math.roundToInt

/** Docked screen edges supported by the HyperOS / Samsung-style floating control editor toolbox. */
enum class ToolboxEdge {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    ;

    val isVerticalEdge: Boolean
        get() = this == LEFT || this == RIGHT
}

data class ToolboxAnchor(
    val edge: ToolboxEdge = ToolboxEdge.LEFT,
    val edgeFraction: Float = 0.5f,
)

internal object ControlToolboxDockMath {
    const val MIN_EDGE_FRACTION = 0.14f
    const val MAX_EDGE_FRACTION = 0.86f

    fun clampFraction(fraction: Float): Float =
        fraction.coerceIn(MIN_EDGE_FRACTION, MAX_EDGE_FRACTION)

    /**
     * Picks whichever screen edge (`LEFT`, `RIGHT`, `TOP`, `BOTTOM`) is closest to [dragCenterPx]
     * and normalizes the secondary-axis position as a fraction in `[MIN_EDGE_FRACTION, MAX_EDGE_FRACTION]`.
     */
    fun computeNearestDockAnchor(
        dragCenterPx: Offset,
        screenWidthPx: Float,
        screenHeightPx: Float,
    ): ToolboxAnchor {
        val safeW = screenWidthPx.coerceAtLeast(1f)
        val safeH = screenHeightPx.coerceAtLeast(1f)
        val clampedX = dragCenterPx.x.coerceIn(0f, safeW)
        val clampedY = dragCenterPx.y.coerceIn(0f, safeH)

        val distLeft = clampedX
        val distRight = safeW - clampedX
        val distTop = clampedY
        val distBottom = safeH - clampedY

        val edge = listOf(
            ToolboxEdge.LEFT to distLeft,
            ToolboxEdge.RIGHT to distRight,
            ToolboxEdge.TOP to distTop,
            ToolboxEdge.BOTTOM to distBottom,
        ).minBy { it.second }.first

        val rawFraction = if (edge.isVerticalEdge) {
            clampedY / safeH
        } else {
            clampedX / safeW
        }
        return ToolboxAnchor(
            edge = edge,
            edgeFraction = clampFraction(rawFraction),
        )
    }

    /** Computes the top-left pixel coordinates for the docked edge handle pill. */
    fun computeHandleTopLeftPx(
        anchor: ToolboxAnchor,
        handleSizePx: IntSize,
        screenWidthPx: Float,
        screenHeightPx: Float,
    ): Offset = computePanelTopLeftPx(
        anchor = anchor,
        panelSizePx = handleSizePx,
        screenWidthPx = screenWidthPx,
        screenHeightPx = screenHeightPx,
        edgeGapPx = 0f,
        safeMarginPx = 0f,
    )

    /** Computes top-left pixel coordinates for the resizing toolbox container clamped inside viewport bounds. */
    fun computePanelTopLeftPx(
        anchor: ToolboxAnchor,
        panelSizePx: IntSize,
        screenWidthPx: Float,
        screenHeightPx: Float,
        edgeGapPx: Float,
        safeMarginPx: Float,
    ): Offset {
        val frac = clampFraction(anchor.edgeFraction)
        val maxX = (screenWidthPx - panelSizePx.width - safeMarginPx).coerceAtLeast(safeMarginPx)
        val maxY = (screenHeightPx - panelSizePx.height - safeMarginPx).coerceAtLeast(safeMarginPx)

        val x = when (anchor.edge) {
            ToolboxEdge.LEFT -> edgeGapPx
            ToolboxEdge.RIGHT -> (screenWidthPx - panelSizePx.width - edgeGapPx).coerceAtLeast(safeMarginPx)
            ToolboxEdge.TOP, ToolboxEdge.BOTTOM ->
                (frac * screenWidthPx - panelSizePx.width * 0.5f).coerceIn(safeMarginPx, maxX)
        }
        val y = when (anchor.edge) {
            ToolboxEdge.TOP -> edgeGapPx
            ToolboxEdge.BOTTOM -> (screenHeightPx - panelSizePx.height - edgeGapPx).coerceAtLeast(safeMarginPx)
            ToolboxEdge.LEFT, ToolboxEdge.RIGHT ->
                (frac * screenHeightPx - panelSizePx.height * 0.5f).coerceIn(safeMarginPx, maxY)
        }
        return Offset(x, y)
    }

    /** Computes the touch hit-test rectangle in container coordinates for the collapsed edge handle. */
    fun computeHitRectBoundsPx(
        anchor: ToolboxAnchor,
        hitSizePx: IntSize,
        screenWidthPx: Float,
        screenHeightPx: Float,
    ): androidx.compose.ui.geometry.Rect {
        val topLeft = computeHandleTopLeftPx(
            anchor = anchor,
            handleSizePx = hitSizePx,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
        )
        return androidx.compose.ui.geometry.Rect(
            left = topLeft.x,
            top = topLeft.y,
            right = topLeft.x + hitSizePx.width,
            bottom = topLeft.y + hitSizePx.height,
        )
    }

    fun isOutwardSwipe(edge: ToolboxEdge, totalDelta: Offset, thresholdPx: Float): Boolean = when (edge) {
        ToolboxEdge.LEFT -> totalDelta.x <= -thresholdPx
        ToolboxEdge.RIGHT -> totalDelta.x >= thresholdPx
        ToolboxEdge.TOP -> totalDelta.y <= -thresholdPx
        ToolboxEdge.BOTTOM -> totalDelta.y >= thresholdPx
    }
}

private data class ToolboxToolSpec(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val onClick: () -> Unit,
)

private val NeutralToolboxSurface = Color(0xFF262626).copy(alpha = 0.60f)
private val NeutralHandleSurface = Color(0xFF1F1F1F).copy(alpha = 0.52f)
private val NeutralToolboxItemSurface = Color.White.copy(alpha = 0.08f)
private val NeutralToolboxIconWell = Color.White.copy(alpha = 0.12f)
private val NeutralHandleBorder = Color.White.copy(alpha = 0.18f)
private val NeutralToolboxBorder = Color.White.copy(alpha = 0.28f)
private val ToolboxMorphOpenEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Floating frosted-glass 4-edge dockable control editor toolbox matching the launcher's glass surface:
 * - Resizes smoothly between the slim docked edge tab and the expanded tool buttons (`Save`, `Exit`, `Layout`, `Settings`, `Add Button`, `Add D-Pad`).
 * - Tap to open; swipe outward or tap outside to close.
 * - Long-press (hold) and drag the collapsed tab to move and dock onto `TOP`, `BOTTOM`, `LEFT`, or `RIGHT`.
 */
@Composable
fun ControlToolboxOverlay(
    @Suppress("UNUSED_PARAMETER") layoutName: String,
    anchor: ToolboxAnchor,
    onAnchorCommit: (ToolboxAnchor) -> Unit,
    modifier: Modifier = Modifier,
    onExpandedChange: (Boolean) -> Unit = {},
    onSaveClick: () -> Unit = {},
    onExitClick: () -> Unit = {},
    onLayoutClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onAddButtonClick: () -> Unit = {},
    onAddDPadClick: () -> Unit = {},
    onAddJoystickClick: () -> Unit = {},
    blurredBackdropLayer: GraphicsLayer? = null,
    blurredBackdropScale: Float = 1f,
    backdropFrameTick: () -> Int = { 0 },
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var isExpanded by remember { mutableStateOf(false) }
    var isHoldDragging by remember { mutableStateOf(false) }
    var liveAnchor by remember(anchor) { mutableStateOf(anchor) }

    LaunchedEffect(isExpanded) {
        onExpandedChange(isExpanded)
    }

    BackHandler(enabled = isExpanded) {
        isExpanded = false
    }

    val handleWidthDp by animateDpAsState(
        targetValue = when {
            liveAnchor.edge.isVerticalEdge && isHoldDragging -> 14.dp
            liveAnchor.edge.isVerticalEdge -> 10.dp
            isHoldDragging -> 68.dp
            else -> 56.dp
        },
        animationSpec = tween(durationMillis = 140),
        label = "toolboxHandleWidth",
    )
    val handleHeightDp by animateDpAsState(
        targetValue = when {
            !liveAnchor.edge.isVerticalEdge && isHoldDragging -> 14.dp
            !liveAnchor.edge.isVerticalEdge -> 10.dp
            isHoldDragging -> 68.dp
            else -> 56.dp
        },
        animationSpec = tween(durationMillis = 140),
        label = "toolboxHandleHeight",
    )
    val anchorHitWidthDp = if (anchor.edge.isVerticalEdge) 46.dp else 88.dp
    val anchorHitHeightDp = if (anchor.edge.isVerticalEdge) 88.dp else 46.dp
    val expandedWidthDp = if (liveAnchor.edge.isVerticalEdge) 228.dp else 436.dp
    val expandedHeightDp = if (liveAnchor.edge.isVerticalEdge) 248.dp else 109.dp

    val showExpanded = isExpanded && !isHoldDragging
    val morphProgress by animateFloatAsState(
        targetValue = if (showExpanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (showExpanded) 280 else 210,
            easing = if (showExpanded) ToolboxMorphOpenEasing else FastOutSlowInEasing,
        ),
        label = "toolboxMorphProgress",
    )

    val safeWidthDp = lerp(handleWidthDp, expandedWidthDp, morphProgress).coerceAtLeast(1.dp)
    val safeHeightDp = lerp(handleHeightDp, expandedHeightDp, morphProgress).coerceAtLeast(1.dp)
    val outerCornerDp = lerp(0.dp, 18.dp, morphProgress).coerceAtLeast(0.dp)
    val innerCornerDp = lerp(8.dp, 18.dp, morphProgress).coerceAtLeast(0.dp)

    val handleSizePx = with(density) { IntSize(handleWidthDp.roundToPx(), handleHeightDp.roundToPx()) }
    val anchorHitSizePx = with(density) { IntSize(anchorHitWidthDp.roundToPx(), anchorHitHeightDp.roundToPx()) }
    val expandedSizePx = with(density) { IntSize(expandedWidthDp.roundToPx(), expandedHeightDp.roundToPx()) }
    val panelOutwardSwipeThresholdPx = with(density) { 20.dp.toPx() }
    val contentSlideOffsetPx = with(density) { 12.dp.toPx() * (1f - morphProgress) }
    val expandedGapPx = with(density) { 12.dp.toPx() }
    val expandedSafeMarginPx = with(density) { 10.dp.toPx() }

    val currentAnchorState = rememberUpdatedState(liveAnchor)
    val currentExpandedState = rememberUpdatedState(isExpanded)

    val topTools = remember(onSaveClick, onExitClick, onLayoutClick, onSettingsClick) {
        listOf(
            ToolboxToolSpec(
                labelRes = R.string.action_save,
                iconRes = R.drawable.ic_toolbox_save,
                onClick = {
                    isExpanded = false
                    onSaveClick()
                },
            ),
            ToolboxToolSpec(
                labelRes = R.string.editor_toolbox_exit,
                iconRes = R.drawable.ic_toolbox_exit,
                onClick = {
                    isExpanded = false
                    onExitClick()
                },
            ),
            ToolboxToolSpec(
                labelRes = R.string.editor_toolbox_layout,
                iconRes = R.drawable.ic_toolbox_layout,
                onClick = {
                    isExpanded = false
                    onLayoutClick()
                },
            ),
            ToolboxToolSpec(
                labelRes = R.string.editor_toolbox_settings,
                iconRes = R.drawable.ic_settings,
                onClick = {
                    isExpanded = false
                    onSettingsClick()
                },
            ),
        )
    }
    val addTools = remember(onAddButtonClick, onAddDPadClick, onAddJoystickClick) {
        listOf(
            ToolboxToolSpec(
                labelRes = R.string.editor_toolbox_add_button,
                iconRes = R.drawable.ic_toolbox_button,
                onClick = {
                    isExpanded = false
                    onAddButtonClick()
                },
            ),
            ToolboxToolSpec(
                labelRes = R.string.editor_toolbox_add_dpad,
                iconRes = R.drawable.ic_toolbox_dpad,
                onClick = {
                    isExpanded = false
                    onAddDPadClick()
                },
            ),
            ToolboxToolSpec(
                labelRes = R.string.editor_toolbox_add_joystick,
                iconRes = R.drawable.ic_toolbox_joystick,
                onClick = {
                    isExpanded = false
                    onAddJoystickClick()
                },
            ),
        )
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val screenHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }

        val closedTopLeft = ControlToolboxDockMath.computeHandleTopLeftPx(
            anchor = liveAnchor,
            handleSizePx = handleSizePx,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
        )
        val anchorHitTopLeft = ControlToolboxDockMath.computeHandleTopLeftPx(
            anchor = anchor,
            handleSizePx = anchorHitSizePx,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
        )
        val expandedTopLeft = ControlToolboxDockMath.computePanelTopLeftPx(
            anchor = liveAnchor,
            panelSizePx = expandedSizePx,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            edgeGapPx = expandedGapPx,
            safeMarginPx = expandedSafeMarginPx,
        )
        val dockedX by animateFloatAsState(
            targetValue = closedTopLeft.x,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 560f),
            label = "toolboxDockX",
        )
        val dockedY by animateFloatAsState(
            targetValue = closedTopLeft.y,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 560f),
            label = "toolboxDockY",
        )
        val morphX = lerp(dockedX, expandedTopLeft.x, morphProgress)
        val morphY = lerp(dockedY, expandedTopLeft.y, morphProgress)

        val activeBlurredBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            blurredBackdropLayer
        } else {
            null
        }
        val supportsBlur = activeBlurredBackdrop != null
        val colors = LauncherTheme.colors
        val surfaceColor by animateColorAsState(
            targetValue = when {
                isHoldDragging -> if (supportsBlur) colors.accent.copy(alpha = 0.18f) else Color(0xFF383838).copy(alpha = 0.84f)
                supportsBlur -> Color.Transparent
                showExpanded -> NeutralToolboxSurface
                else -> NeutralHandleSurface
            },
            animationSpec = tween(durationMillis = 140),
            label = "toolboxSurfaceColor",
        )
        val borderColor by animateColorAsState(
            targetValue = when {
                isHoldDragging -> Color.White.copy(alpha = 0.90f)
                showExpanded -> NeutralToolboxBorder
                else -> NeutralHandleBorder
            },
            animationSpec = tween(durationMillis = 140),
            label = "toolboxBorderColor",
        )
        val containerShape = morphingEdgeShape(
            edge = liveAnchor.edge,
            outerCorner = outerCornerDp,
            innerCorner = innerCornerDp,
        )

        // Stationary-during-drag collapsed handle gesture + gesture-exclusion zone anchored to committed `anchor`.
        // Only updates `anchor` after release so coordinates never shift mid-drag and rest of screen remains unblocked.
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = anchorHitTopLeft.x.roundToInt(),
                        y = anchorHitTopLeft.y.roundToInt(),
                    )
                }
                .size(width = anchorHitWidthDp, height = anchorHitHeightDp)
                .systemGestureExclusion()
                .pointerInput(anchor, screenWidthPx, screenHeightPx) {
                    awaitEachGesture {
                        if (currentExpandedState.value) {
                            return@awaitEachGesture
                        }
                        val slop = viewConfiguration.touchSlop
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var releasedEarly = false
                        var maxDistancePx = 0f
                        var lastLocalPos = down.position

                        val waitResult = withTimeoutOrNull(250L) {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    releasedEarly = true
                                    return@withTimeoutOrNull Unit
                                }
                                lastLocalPos = change.position
                                maxDistancePx = maxOf(maxDistancePx, (change.position - down.position).getDistance())
                            }
                        }

                        if (releasedEarly) {
                            if (maxDistancePx <= slop * 1.5f) {
                                isExpanded = true
                            }
                        } else if (waitResult == null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isHoldDragging = true
                            try {
                                val initialSnapped = ControlToolboxDockMath.computeNearestDockAnchor(
                                    dragCenterPx = anchorHitTopLeft + lastLocalPos,
                                    screenWidthPx = screenWidthPx,
                                    screenHeightPx = screenHeightPx,
                                )
                                if (initialSnapped != currentAnchorState.value) {
                                    liveAnchor = initialSnapped
                                }
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Main)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    change.consume()
                                    val snapped = ControlToolboxDockMath.computeNearestDockAnchor(
                                        dragCenterPx = anchorHitTopLeft + change.position,
                                        screenWidthPx = screenWidthPx,
                                        screenHeightPx = screenHeightPx,
                                    )
                                    if (snapped != currentAnchorState.value) {
                                        liveAnchor = snapped
                                    }
                                }
                            } finally {
                                isHoldDragging = false
                                onAnchorCommit(currentAnchorState.value)
                            }
                        }
                    }
                },
        )

        // Tap anywhere outside the expanded toolbox closes immediately (mounted above collapsed zone, below panel).
        if (isExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            isExpanded = false
                        }
                    },
            )
        }

        val panelSwipeCloseModifier = if (isExpanded) {
            Modifier.pointerInput(anchor, panelOutwardSwipeThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val totalDelta = change.position - down.position
                        if (ControlToolboxDockMath.isOutwardSwipe(
                                edge = anchor.edge,
                                totalDelta = totalDelta,
                                thresholdPx = panelOutwardSwipeThresholdPx,
                            )
                        ) {
                            event.changes.forEach { it.consume() }
                            isExpanded = false
                            break
                        }
                    }
                }
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = morphX.roundToInt(),
                        y = morphY.roundToInt(),
                    )
                }
                .size(width = safeWidthDp, height = safeHeightDp)
                .clip(containerShape)
                .then(panelSwipeCloseModifier),
            contentAlignment = Alignment.Center,
        ) {
            if (activeBlurredBackdrop != null) {
                Canvas(
                    modifier = Modifier.matchParentSize(),
                ) {
                    @Suppress("UNUSED_EXPRESSION")
                    backdropFrameTick()
                    val invScale = if (blurredBackdropScale != 1f) 1f / blurredBackdropScale else 1f
                    translate(
                        left = -morphX.roundToInt().toFloat(),
                        top = -morphY.roundToInt().toFloat(),
                    ) {
                        if (invScale != 1f) {
                            scale(scaleX = invScale, scaleY = invScale, pivot = Offset.Zero) {
                                drawLayer(activeBlurredBackdrop)
                            }
                        } else {
                            drawLayer(activeBlurredBackdrop)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(colors.glassBackdropBrush(supportsBlur = true)),
                )
            }
            if (supportsBlur && !isHoldDragging) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(surfaceColor)
                        .border(
                            width = if (showExpanded) 1.dp else 0.8.dp,
                            brush = colors.railBorderBrush,
                            shape = containerShape,
                        ),
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(surfaceColor)
                        .border(
                            width = when {
                                isHoldDragging -> 1.5.dp
                                showExpanded -> 1.dp
                                else -> 0.6.dp
                            },
                            color = borderColor,
                            shape = containerShape,
                        ),
                )
            }
            val handleBarAlpha = (1f - morphProgress * 3.4f).coerceIn(0f, 1f)
            val contentAlpha = ((morphProgress - 0.16f) / 0.65f).coerceIn(0f, 1f)
            val contentScale = lerp(0.90f, 1.0f, morphProgress)
            val contentOffsetX = when (liveAnchor.edge) {
                ToolboxEdge.LEFT -> -contentSlideOffsetPx
                ToolboxEdge.RIGHT -> contentSlideOffsetPx
                else -> 0f
            }
            val contentOffsetY = when (liveAnchor.edge) {
                ToolboxEdge.TOP -> -contentSlideOffsetPx
                ToolboxEdge.BOTTOM -> contentSlideOffsetPx
                else -> 0f
            }

            if (handleBarAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(
                            width = if (liveAnchor.edge.isVerticalEdge) {
                                if (isHoldDragging) 3.5.dp else 2.8.dp
                            } else {
                                if (isHoldDragging) 36.dp else 28.dp
                            },
                            height = if (liveAnchor.edge.isVerticalEdge) {
                                if (isHoldDragging) 36.dp else 28.dp
                            } else {
                                if (isHoldDragging) 3.5.dp else 2.8.dp
                            },
                        )
                        .graphicsLayer { alpha = handleBarAlpha }
                        .clip(CircleShape)
                        .background(
                            Color.White.copy(alpha = if (isHoldDragging) 1f else 0.85f),
                        ),
                )
            }

            if (contentAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .requiredSize(width = expandedWidthDp, height = expandedHeightDp)
                        .graphicsLayer {
                            alpha = contentAlpha
                            scaleX = contentScale
                            scaleY = contentScale
                            translationX = contentOffsetX
                            translationY = contentOffsetY
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                    ) {
                        if (liveAnchor.edge.isVerticalEdge) {
                            topTools.chunked(2).forEach { rowTools ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    rowTools.forEach { tool ->
                                        ToolboxToolItem(
                                            label = stringResource(tool.labelRes),
                                            iconRes = tool.iconRes,
                                            enabled = showExpanded,
                                            compact = true,
                                            modifier = Modifier.weight(1f),
                                            onClick = tool.onClick,
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.14f)),
                            )
                            addTools.forEach { tool ->
                                ToolboxToolItem(
                                    label = stringResource(tool.labelRes),
                                    iconRes = tool.iconRes,
                                    enabled = showExpanded,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = tool.onClick,
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                topTools.forEach { tool ->
                                    ToolboxToolItem(
                                        label = stringResource(tool.labelRes),
                                        iconRes = tool.iconRes,
                                        enabled = showExpanded,
                                        compact = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = tool.onClick,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(Color.White.copy(alpha = 0.14f)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                addTools.forEach { tool ->
                                    ToolboxToolItem(
                                        label = stringResource(tool.labelRes),
                                        iconRes = tool.iconRes,
                                        enabled = showExpanded,
                                        compact = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = tool.onClick,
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
private fun ToolboxToolItem(
    label: String,
    @DrawableRes iconRes: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    val itemShape = DomreiUiTheme.shapes.control
    Row(
        modifier = modifier
            .domreiPressClickable(
                enabled = enabled,
                pressScale = 0.95f,
                role = Role.Button,
                onClick = onClick,
            )
            .clip(itemShape)
            .background(NeutralToolboxItemSurface)
            .border(1.dp, NeutralToolboxBorder, itemShape)
            .padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = 7.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(NeutralToolboxIconWell),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = if (compact) 11.5.sp else 12.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal fun morphingEdgeShape(
    edge: ToolboxEdge,
    outerCorner: Dp,
    innerCorner: Dp,
): Shape {
    val safeOuter = outerCorner.coerceAtLeast(0.dp)
    val safeInner = innerCorner.coerceAtLeast(0.dp)
    return when (edge) {
        ToolboxEdge.LEFT -> RoundedCornerShape(
            topStart = safeOuter,
            bottomStart = safeOuter,
            topEnd = safeInner,
            bottomEnd = safeInner,
        )
        ToolboxEdge.RIGHT -> RoundedCornerShape(
            topStart = safeInner,
            bottomStart = safeInner,
            topEnd = safeOuter,
            bottomEnd = safeOuter,
        )
        ToolboxEdge.TOP -> RoundedCornerShape(
            topStart = safeOuter,
            topEnd = safeOuter,
            bottomStart = safeInner,
            bottomEnd = safeInner,
        )
        ToolboxEdge.BOTTOM -> RoundedCornerShape(
            topStart = safeInner,
            topEnd = safeInner,
            bottomStart = safeOuter,
            bottomEnd = safeOuter,
        )
    }
}
