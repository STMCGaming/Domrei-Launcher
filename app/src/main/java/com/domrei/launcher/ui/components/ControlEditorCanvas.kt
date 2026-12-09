package com.domrei.launcher.ui.components

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.domrei.launcher.BackgroundConfig
import com.domrei.launcher.BackgroundSource
import com.domrei.launcher.ControlBindingType
import com.domrei.launcher.ControlButtonElement
import com.domrei.launcher.ControlDPadElement
import com.domrei.launcher.ControlEditorMath
import com.domrei.launcher.ControlJoystickElement
import com.domrei.launcher.ControlKeyCatalog
import com.domrei.launcher.ControlKeyOption
import com.domrei.launcher.ControlLayoutDocument
import com.domrei.launcher.ControlResizeAxis
import com.domrei.launcher.LauncherBackground
import com.domrei.launcher.R
import com.domrei.launcher.SnapBoundsPx
import com.domrei.launcher.ui.theme.LauncherTheme
import com.domrei.uicomponents.DomreiButton
import com.domrei.uicomponents.DomreiButtonVariant
import com.domrei.uicomponents.DomreiDivider
import com.domrei.uicomponents.DomreiLabeledSlider
import com.domrei.uicomponents.DomreiSwitchRow
import com.domrei.uicomponents.DomreiTextField
import com.domrei.uicomponents.DomreiUiTheme
import kotlin.math.roundToInt

private data class DPadCellSpec(
    val col: Int,
    val row: Int,
    val keyCode: Int,
    val isCenter: Boolean = false,
)

@Immutable
private data class SnapGuideLines(
    val xPx: Float? = null,
    val yPx: Float? = null,
)

private data class DragLayoutSnapshot(
    val xFraction: Float,
    val yFraction: Float,
    val elementWidthPx: Float,
    val elementHeightPx: Float,
    val canvasWidthPx: Float,
    val canvasHeightPx: Float,
    val otherBounds: List<SnapBoundsPx>,
    val snapEnabled: Boolean,
    val snapDistancePx: Float,
    val snapSpacingPx: Float,
)

private class ControlDragStateHolder(
    initialXFraction: Float,
    initialYFraction: Float,
    initialProps: DragLayoutSnapshot,
    onDragStart: () -> Unit,
    onSnapGuideChange: (SnapGuideLines?) -> Unit,
    onActionBarBottomChange: (Boolean?) -> Unit,
    onDragCommit: (Float, Float) -> Unit,
) {
    var isDragging by mutableStateOf(false)
    var liveXFraction by mutableFloatStateOf(initialXFraction)
    var liveYFraction by mutableFloatStateOf(initialYFraction)
    var latestProps by mutableStateOf(initialProps)
    var onDragStartCallback by mutableStateOf(onDragStart)
    var onSnapGuideCallback by mutableStateOf(onSnapGuideChange)
    var onActionBarBottomCallback by mutableStateOf(onActionBarBottomChange)
    var onDragCommitCallback by mutableStateOf(onDragCommit)
}

@Composable
private fun rememberControlDragState(
    elementId: String,
    xFraction: Float,
    yFraction: Float,
    elementWidthPx: Float,
    elementHeightPx: Float,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    otherBounds: List<SnapBoundsPx>,
    snapEnabled: Boolean,
    snapDistancePx: Float,
    snapSpacingPx: Float,
    onDragStart: () -> Unit,
    onSnapGuideChange: (SnapGuideLines?) -> Unit,
    onActionBarBottomChange: (Boolean?) -> Unit,
    onDragCommit: (Float, Float) -> Unit,
): ControlDragStateHolder {
    val snapshot = DragLayoutSnapshot(
        xFraction = xFraction,
        yFraction = yFraction,
        elementWidthPx = elementWidthPx,
        elementHeightPx = elementHeightPx,
        canvasWidthPx = canvasWidthPx,
        canvasHeightPx = canvasHeightPx,
        otherBounds = otherBounds,
        snapEnabled = snapEnabled,
        snapDistancePx = snapDistancePx,
        snapSpacingPx = snapSpacingPx,
    )
    val holder = remember(elementId) {
        ControlDragStateHolder(
            initialXFraction = xFraction,
            initialYFraction = yFraction,
            initialProps = snapshot,
            onDragStart = onDragStart,
            onSnapGuideChange = onSnapGuideChange,
            onActionBarBottomChange = onActionBarBottomChange,
            onDragCommit = onDragCommit,
        )
    }
    holder.latestProps = snapshot
    holder.onDragStartCallback = onDragStart
    holder.onSnapGuideCallback = onSnapGuideChange
    holder.onActionBarBottomCallback = onActionBarBottomChange
    holder.onDragCommitCallback = onDragCommit
    return holder
}

private fun Modifier.controlPositionLayer(holder: ControlDragStateHolder): Modifier =
    this.graphicsLayer {
        val props = holder.latestProps
        val effectiveX = if (holder.isDragging) holder.liveXFraction else props.xFraction
        val effectiveY = if (holder.isDragging) holder.liveYFraction else props.yFraction
        val topLeft = ControlEditorMath.computeTopLeftPx(
            xFraction = effectiveX,
            yFraction = effectiveY,
            elementWidthPx = props.elementWidthPx,
            elementHeightPx = props.elementHeightPx,
            canvasWidthPx = props.canvasWidthPx,
            canvasHeightPx = props.canvasHeightPx,
        )
        translationX = topLeft.x
        translationY = topLeft.y
    }

/**
 * Tracks drag deltas on the control body relative to the initial local grab point so movement
 * tracks the user's finger 1:1 with optional magnetic alignment snapping and zero coordinate lag.
 */
private fun Modifier.controlBodyDragInput(
    elementId: String,
    holder: ControlDragStateHolder,
): Modifier = this.pointerInput(elementId, holder) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        down.consume()
        val propsAtDown = holder.latestProps
        var rawXFraction = propsAtDown.xFraction
        var rawYFraction = propsAtDown.yFraction
        var currentSnapOffsetPx = Offset.Zero
        holder.liveXFraction = rawXFraction
        holder.liveYFraction = rawYFraction
        holder.isDragging = true
        holder.onDragStartCallback()
        holder.onActionBarBottomCallback(rawYFraction < 0.25f)
        holder.onSnapGuideCallback(null)
        val grabLocalPos = down.position
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                val rawDelta = change.position - grabLocalPos
                if (rawDelta != Offset.Zero) {
                    change.consume()
                    val p = holder.latestProps
                    // Undo prior visual snap displacement so raw finger position never drifts.
                    val handDelta = rawDelta + currentSnapOffsetPx
                    val (nextRawX, nextRawY) = ControlEditorMath.applyDragDeltaPx(
                        xFraction = rawXFraction,
                        yFraction = rawYFraction,
                        deltaPx = handDelta,
                        elementWidthPx = p.elementWidthPx,
                        elementHeightPx = p.elementHeightPx,
                        canvasWidthPx = p.canvasWidthPx,
                        canvasHeightPx = p.canvasHeightPx,
                    )
                    rawXFraction = nextRawX
                    rawYFraction = nextRawY
                    val snapResult = ControlEditorMath.snapPosition(
                        rawXFraction = rawXFraction,
                        rawYFraction = rawYFraction,
                        elementWidthPx = p.elementWidthPx,
                        elementHeightPx = p.elementHeightPx,
                        canvasWidthPx = p.canvasWidthPx,
                        canvasHeightPx = p.canvasHeightPx,
                        otherBounds = p.otherBounds,
                        snapEnabled = p.snapEnabled,
                        snapDistancePx = p.snapDistancePx,
                        snapSpacingPx = p.snapSpacingPx,
                    )
                    holder.liveXFraction = snapResult.xFraction
                    holder.liveYFraction = snapResult.yFraction
                    currentSnapOffsetPx = snapResult.snapOffsetPx
                    holder.onActionBarBottomCallback(snapResult.yFraction < 0.25f)
                    holder.onSnapGuideCallback(
                        if (snapResult.guideX != null || snapResult.guideY != null) {
                            SnapGuideLines(xPx = snapResult.guideX, yPx = snapResult.guideY)
                        } else {
                            null
                        },
                    )
                }
            }
        } finally {
            holder.onSnapGuideCallback(null)
            holder.onActionBarBottomCallback(null)
            val committedX = holder.liveXFraction
            val committedY = holder.liveYFraction
            if (committedX != propsAtDown.xFraction || committedY != propsAtDown.yFraction) {
                holder.onDragCommitCallback(committedX, committedY)
            }
            holder.isDragging = false
        }
    }
}

private enum class DPadDirectionSlot {
    UP,
    LEFT,
    CENTER,
    RIGHT,
    DOWN,
}

/**
 * Interactive virtual control placement canvas used inside `ControlLayoutEditorActivity`:
 * renders placed Buttons and D-Pads, lets users tap to select, drag anywhere inside viewport
 * bounds, inspect/customize properties, and remove elements.
 */
@Composable
internal fun ControlEditorCanvas(
    document: ControlLayoutDocument,
    selectedElementId: String?,
    isOverlayModalOpen: Boolean,
    onSelectElement: (String?) -> Unit,
    onUpdateButton: (ControlButtonElement) -> Unit,
    onUpdateDPad: (ControlDPadElement) -> Unit,
    onUpdateJoystick: (ControlJoystickElement) -> Unit,
    onCloneSelected: (String) -> Unit,
    onOpenProperties: (String) -> Unit,
    onRemoveSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    backgroundConfig: BackgroundConfig = BackgroundConfig(BackgroundSource.SolidColor(Color.Black)),
    sharedTimeSeconds: State<Float>? = null,
    snapEnabled: Boolean = true,
    snapDistanceDp: Float = 12f,
    snapSpacingDp: Float = 0f,
    blurredControlsLayer: GraphicsLayer? = null,
    blurredBackdropScale: Float = 0.25f,
    controlsBlurEffect: BlurEffect? = null,
    blurWidthInt: Int = 1,
    blurHeightInt: Int = 1,
    backdropFrameTick: () -> Int = { 0 },
    onBackdropUpdated: () -> Unit = {},
) {
    val density = LocalDensity.current
    val colors = LauncherTheme.colors
    val selectedButton = remember(document.buttons, selectedElementId) {
        document.buttons.firstOrNull { it.id == selectedElementId }
    }
    val selectedDPad = remember(document.dpads, selectedElementId) {
        document.dpads.firstOrNull { it.id == selectedElementId }
    }
    val selectedJoystick = remember(document.joysticks, selectedElementId) {
        document.joysticks.firstOrNull { it.id == selectedElementId }
    }
    val controlsSceneLayer = rememberGraphicsLayer()
    val blurRecordedSize = remember { intArrayOf(0, 0) }
    val blurRecordedSnapshot = remember { arrayOfNulls<Any?>(3) }
    val blurRecordClockNanos = remember { longArrayOf(0L) }
    var canvasRootOffset by remember { mutableStateOf(Offset.Zero) }
    var activeSnapGuides by remember { mutableStateOf<SnapGuideLines?>(null) }
    var liveActionBarBottom by remember(selectedElementId) { mutableStateOf<Boolean?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { canvasRootOffset = it.positionInRoot() }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onSelectElement(null) },
            ),
    ) {
        val canvasWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val canvasHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val snapDistancePx = with(density) { snapDistanceDp.dp.toPx() }
        val snapSpacingPx = with(density) { snapSpacingDp.dp.toPx() }
        val captureBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            blurredControlsLayer != null &&
            controlsBlurEffect != null &&
            blurWidthInt > 0 &&
            blurHeightInt > 0

        val snapBoundsById = remember(document, canvasWidthPx, canvasHeightPx, density) {
            buildList<Pair<String, SnapBoundsPx>>(
                document.dpads.size + document.joysticks.size + document.buttons.size,
            ) {
                document.dpads.forEach { dpad ->
                    val sidePx = with(density) { dpad.sizeDp.dp.toPx() }
                    val topLeft = ControlEditorMath.computeTopLeftPx(
                        xFraction = dpad.xFraction,
                        yFraction = dpad.yFraction,
                        elementWidthPx = sidePx,
                        elementHeightPx = sidePx,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                    )
                    add(dpad.id to SnapBoundsPx(topLeft.x, topLeft.y, sidePx, sidePx))
                }
                document.joysticks.forEach { joy ->
                    val sidePx = with(density) { joy.sizeDp.dp.toPx() }
                    val topLeft = ControlEditorMath.computeTopLeftPx(
                        xFraction = joy.xFraction,
                        yFraction = joy.yFraction,
                        elementWidthPx = sidePx,
                        elementHeightPx = sidePx,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                    )
                    add(joy.id to SnapBoundsPx(topLeft.x, topLeft.y, sidePx, sidePx))
                }
                document.buttons.forEach { button ->
                    val wPx = with(density) { button.widthDp.dp.toPx() }
                    val hPx = with(density) { button.heightDp.dp.toPx() }
                    val topLeft = ControlEditorMath.computeTopLeftPx(
                        xFraction = button.xFraction,
                        yFraction = button.yFraction,
                        elementWidthPx = wPx,
                        elementHeightPx = hPx,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                    )
                    add(button.id to SnapBoundsPx(topLeft.x, topLeft.y, wPx, hPx))
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (captureBlur) {
                        Modifier.drawWithContent {
                            controlsSceneLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(controlsSceneLayer)

                            val targetLayer = blurredControlsLayer!!
                            targetLayer.clip = true
                            if (targetLayer.renderEffect != controlsBlurEffect) {
                                targetLayer.renderEffect = controlsBlurEffect
                            }
                            val nowNanos = System.nanoTime()
                            val sizeChanged = blurRecordedSize[0] != blurWidthInt ||
                                blurRecordedSize[1] != blurHeightInt
                            val stateChanged = blurRecordedSnapshot[0] != document ||
                                blurRecordedSnapshot[1] != selectedElementId ||
                                blurRecordedSnapshot[2] != backgroundConfig
                            val throttleElapsed = sharedTimeSeconds != null &&
                                (nowNanos - blurRecordClockNanos[0] >= 33_000_000L)
                            if (sizeChanged || stateChanged || throttleElapsed) {
                                blurRecordClockNanos[0] = nowNanos
                                blurRecordedSize[0] = blurWidthInt
                                blurRecordedSize[1] = blurHeightInt
                                blurRecordedSnapshot[0] = document
                                blurRecordedSnapshot[1] = selectedElementId
                                blurRecordedSnapshot[2] = backgroundConfig
                                targetLayer.record(
                                    size = IntSize(blurWidthInt, blurHeightInt),
                                ) {
                                    scale(
                                        scaleX = blurredBackdropScale,
                                        scaleY = blurredBackdropScale,
                                        pivot = Offset.Zero,
                                    ) {
                                        drawLayer(controlsSceneLayer)
                                    }
                                }
                                onBackdropUpdated()
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            LauncherBackground(
                modifier = Modifier.fillMaxSize(),
                config = backgroundConfig,
                sharedTimeSeconds = sharedTimeSeconds,
                onMediaFrameRendered = onBackdropUpdated,
            )

            document.dpads.forEach { dpad ->
                key(dpad.id) {
                    val siblingBounds = remember(snapBoundsById, dpad.id) {
                        snapBoundsById.mapNotNull { (id, bounds) -> if (id != dpad.id) bounds else null }
                    }
                    PlacedDPadItem(
                        element = dpad,
                        isSelected = dpad.id == selectedElementId,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        otherBounds = siblingBounds,
                        snapEnabled = snapEnabled,
                        snapDistancePx = snapDistancePx,
                        snapSpacingPx = snapSpacingPx,
                        onSelect = { onSelectElement(dpad.id) },
                        onSnapGuideChange = { next ->
                            if (activeSnapGuides != next) activeSnapGuides = next
                        },
                        onActionBarBottomChange = { bottom ->
                            val resolved = if (dpad.id == selectedElementId || bottom != null) bottom else liveActionBarBottom
                            if (liveActionBarBottom != resolved) liveActionBarBottom = resolved
                        },
                        onMove = { nextX, nextY ->
                            onUpdateDPad(dpad.copy(xFraction = nextX, yFraction = nextY))
                        },
                        onResize = { nextX, nextY, nextSizeDp ->
                            onUpdateDPad(dpad.copy(xFraction = nextX, yFraction = nextY, sizeDp = nextSizeDp))
                        },
                    )
                }
            }

            document.joysticks.forEach { joystick ->
                key(joystick.id) {
                    val siblingBounds = remember(snapBoundsById, joystick.id) {
                        snapBoundsById.mapNotNull { (id, bounds) -> if (id != joystick.id) bounds else null }
                    }
                    PlacedJoystickItem(
                        element = joystick,
                        isSelected = joystick.id == selectedElementId,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        otherBounds = siblingBounds,
                        snapEnabled = snapEnabled,
                        snapDistancePx = snapDistancePx,
                        snapSpacingPx = snapSpacingPx,
                        onSelect = { onSelectElement(joystick.id) },
                        onSnapGuideChange = { next ->
                            if (activeSnapGuides != next) activeSnapGuides = next
                        },
                        onActionBarBottomChange = { bottom ->
                            val resolved = if (joystick.id == selectedElementId || bottom != null) bottom else liveActionBarBottom
                            if (liveActionBarBottom != resolved) liveActionBarBottom = resolved
                        },
                        onMove = { nextX, nextY ->
                            onUpdateJoystick(joystick.copy(xFraction = nextX, yFraction = nextY))
                        },
                        onResize = { nextX, nextY, nextSizeDp ->
                            onUpdateJoystick(joystick.copy(xFraction = nextX, yFraction = nextY, sizeDp = nextSizeDp))
                        },
                    )
                }
            }

            document.buttons.forEach { button ->
                key(button.id) {
                    val siblingBounds = remember(snapBoundsById, button.id) {
                        snapBoundsById.mapNotNull { (id, bounds) -> if (id != button.id) bounds else null }
                    }
                    PlacedButtonItem(
                        element = button,
                        isSelected = button.id == selectedElementId,
                        canvasWidthPx = canvasWidthPx,
                        canvasHeightPx = canvasHeightPx,
                        otherBounds = siblingBounds,
                        snapEnabled = snapEnabled,
                        snapDistancePx = snapDistancePx,
                        snapSpacingPx = snapSpacingPx,
                        onSelect = { onSelectElement(button.id) },
                        onSnapGuideChange = { next ->
                            if (activeSnapGuides != next) activeSnapGuides = next
                        },
                        onActionBarBottomChange = { bottom ->
                            val resolved = if (button.id == selectedElementId || bottom != null) bottom else liveActionBarBottom
                            if (liveActionBarBottom != resolved) liveActionBarBottom = resolved
                        },
                        onMove = { nextX, nextY ->
                            onUpdateButton(button.copy(xFraction = nextX, yFraction = nextY))
                        },
                        onResize = { nextX, nextY, nextW, nextH ->
                            onUpdateButton(
                                button.copy(
                                    xFraction = nextX,
                                    yFraction = nextY,
                                    widthDp = nextW,
                                    heightDp = nextH,
                                ),
                            )
                        },
                    )
                }
            }
        }

        val guides = activeSnapGuides
        if (guides != null && (guides.xPx != null || guides.yPx != null)) {
            val guideColor = colors.accent.copy(alpha = 0.80f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 1.dp.toPx()
                guides.xPx?.let { gx ->
                    drawLine(
                        color = guideColor,
                        start = Offset(gx, 0f),
                        end = Offset(gx, size.height),
                        strokeWidth = strokePx,
                    )
                }
                guides.yPx?.let { gy ->
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, gy),
                        end = Offset(size.width, gy),
                        strokeWidth = strokePx,
                    )
                }
            }
        }

        val targetId = selectedButton?.id ?: selectedDPad?.id ?: selectedJoystick?.id
        if (!isOverlayModalOpen && targetId != null) {
            val selectedBottom = liveActionBarBottom ?: (
                (selectedButton?.yFraction
                    ?: selectedDPad?.yFraction
                    ?: selectedJoystick?.yFraction
                    ?: 0.5f) < 0.25f
                )
            val barBiasY by animateFloatAsState(
                targetValue = if (selectedBottom) 1f else -1f,
                animationSpec = spring(stiffness = 520f, dampingRatio = 0.85f),
                label = "actionBarVerticalBias",
            )
            SelectedControlActionBar(
                onCloneClick = { onCloneSelected(targetId) },
                onEditClick = { onOpenProperties(targetId) },
                onRemoveClick = { onRemoveSelected(targetId) },
                blurredBackdropLayer = if (captureBlur) blurredControlsLayer else null,
                blurredBackdropScale = blurredBackdropScale,
                canvasRootOffset = canvasRootOffset,
                backdropFrameTick = backdropFrameTick,
                modifier = Modifier
                    .align(BiasAlignment(horizontalBias = 0f, verticalBias = barBiasY))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun PlacedButtonItem(
    element: ControlButtonElement,
    isSelected: Boolean,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    otherBounds: List<SnapBoundsPx>,
    snapEnabled: Boolean,
    snapDistancePx: Float,
    snapSpacingPx: Float,
    onSelect: () -> Unit,
    onSnapGuideChange: (SnapGuideLines?) -> Unit,
    onActionBarBottomChange: (Boolean?) -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float, Float, Float) -> Unit,
) {
    val colors = LauncherTheme.colors
    val density = LocalDensity.current
    val committedWidthPx = with(density) { element.widthDp.dp.toPx() }
    val committedHeightPx = with(density) { element.heightDp.dp.toPx() }
    val minSizePx = with(density) { 16.dp.toPx() }
    var isResizing by remember(element.id) { mutableStateOf(false) }
    var liveXFraction by remember(element.id) { mutableFloatStateOf(element.xFraction) }
    var liveYFraction by remember(element.id) { mutableFloatStateOf(element.yFraction) }
    var liveWidthDp by remember(element.id) { mutableFloatStateOf(element.widthDp) }
    var liveHeightDp by remember(element.id) { mutableFloatStateOf(element.heightDp) }

    val activeXFraction = if (isResizing) liveXFraction else element.xFraction
    val activeYFraction = if (isResizing) liveYFraction else element.yFraction
    val activeWidthDp = if (isResizing) liveWidthDp else element.widthDp
    val activeHeightDp = if (isResizing) liveHeightDp else element.heightDp
    val activeWidthPx = with(density) { activeWidthDp.dp.toPx() }
    val activeHeightPx = with(density) { activeHeightDp.dp.toPx() }

    val cornerDp = ControlEditorMath.cornerRadiusDpForPercent(
        widthDp = activeWidthDp,
        heightDp = activeHeightDp,
        cornerRadiusPercent = element.cornerRadiusPercent,
    )
    val shape = RoundedCornerShape(cornerDp.dp)
    val borderColor = if (isSelected) colors.accent else Color.White.copy(alpha = 0.45f)
    val bindingText = ControlKeyCatalog.labelForBinding(element.bindingType, element.glfwKeyCode)
    val showBindingHint = activeHeightDp >= 48f &&
        (!bindingText.equals(element.label, ignoreCase = true) || element.isToggle)
    val handleOutsetDp = if (isSelected) 26.dp else 0.dp
    val dragHolder = rememberControlDragState(
        elementId = element.id,
        xFraction = activeXFraction,
        yFraction = activeYFraction,
        elementWidthPx = activeWidthPx,
        elementHeightPx = activeHeightPx,
        canvasWidthPx = canvasWidthPx,
        canvasHeightPx = canvasHeightPx,
        otherBounds = otherBounds,
        snapEnabled = snapEnabled,
        snapDistancePx = snapDistancePx,
        snapSpacingPx = snapSpacingPx,
        onDragStart = onSelect,
        onSnapGuideChange = onSnapGuideChange,
        onActionBarBottomChange = onActionBarBottomChange,
        onDragCommit = onMove,
    )

    Box(
        modifier = Modifier
            .controlPositionLayer(dragHolder)
            .size(
                width = activeWidthDp.dp + handleOutsetDp,
                height = activeHeightDp.dp + handleOutsetDp,
            ),
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            modifier = Modifier
                .size(width = activeWidthDp.dp, height = activeHeightDp.dp)
                .controlBodyDragInput(elementId = element.id, holder = dragHolder)
                .clip(shape)
                .background(Color(0xFF1A222E).copy(alpha = element.opacity))
                .border(width = if (isSelected) 2.dp else 1.dp, color = borderColor, shape = shape)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = element.label,
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (showBindingHint) {
                    Text(
                        text = if (element.isToggle) "$bindingText · T" else bindingText,
                        color = colors.textSubtle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (isSelected) {
            val startResize = {
                liveXFraction = element.xFraction
                liveYFraction = element.yFraction
                liveWidthDp = element.widthDp
                liveHeightDp = element.heightDp
                isResizing = true
            }
            val updateResize: (Float, Float, Float, Float) -> Unit = { nextX, nextY, nextWPx, nextHPx ->
                liveXFraction = nextX
                liveYFraction = nextY
                liveWidthDp = with(density) { nextWPx.toDp().value }.roundToInt().coerceAtLeast(8).toFloat()
                liveHeightDp = with(density) { nextHPx.toDp().value }.roundToInt().coerceAtLeast(8).toFloat()
            }
            val finishResize: (Boolean) -> Unit = { committed ->
                if (committed) {
                    onResize(liveXFraction, liveYFraction, liveWidthDp, liveHeightDp)
                }
                isResizing = false
            }

            ControlResizeHandle(
                axis = ControlResizeAxis.WIDTH_ONLY,
                elementId = element.id,
                startWidthPx = committedWidthPx,
                startHeightPx = committedHeightPx,
                xFraction = element.xFraction,
                yFraction = element.yFraction,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                minWidthPx = minSizePx,
                minHeightPx = minSizePx,
                currentLiveWidthPx = activeWidthPx,
                currentLiveHeightPx = activeHeightPx,
                currentLiveXFraction = activeXFraction,
                currentLiveYFraction = activeYFraction,
                onResizeStart = startResize,
                onResizeUpdate = updateResize,
                onResizeEnd = finishResize,
            )
            ControlResizeHandle(
                axis = ControlResizeAxis.HEIGHT_ONLY,
                elementId = element.id,
                startWidthPx = committedWidthPx,
                startHeightPx = committedHeightPx,
                xFraction = element.xFraction,
                yFraction = element.yFraction,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                minWidthPx = minSizePx,
                minHeightPx = minSizePx,
                currentLiveWidthPx = activeWidthPx,
                currentLiveHeightPx = activeHeightPx,
                currentLiveXFraction = activeXFraction,
                currentLiveYFraction = activeYFraction,
                onResizeStart = startResize,
                onResizeUpdate = updateResize,
                onResizeEnd = finishResize,
            )
            ControlResizeHandle(
                axis = ControlResizeAxis.RESCALE,
                elementId = element.id,
                startWidthPx = committedWidthPx,
                startHeightPx = committedHeightPx,
                xFraction = element.xFraction,
                yFraction = element.yFraction,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                minWidthPx = minSizePx,
                minHeightPx = minSizePx,
                currentLiveWidthPx = activeWidthPx,
                currentLiveHeightPx = activeHeightPx,
                currentLiveXFraction = activeXFraction,
                currentLiveYFraction = activeYFraction,
                onResizeStart = startResize,
                onResizeUpdate = updateResize,
                onResizeEnd = finishResize,
            )
        }
    }
}

@Composable
private fun PlacedDPadItem(
    element: ControlDPadElement,
    isSelected: Boolean,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    otherBounds: List<SnapBoundsPx>,
    snapEnabled: Boolean,
    snapDistancePx: Float,
    snapSpacingPx: Float,
    onSelect: () -> Unit,
    onSnapGuideChange: (SnapGuideLines?) -> Unit,
    onActionBarBottomChange: (Boolean?) -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float, Float) -> Unit,
) {
    val colors = LauncherTheme.colors
    val density = LocalDensity.current
    val committedSizePx = with(density) { element.sizeDp.dp.toPx() }
    val minDpadSizePx = with(density) { 48.dp.toPx() }
    var isResizing by remember(element.id) { mutableStateOf(false) }
    var liveXFraction by remember(element.id) { mutableFloatStateOf(element.xFraction) }
    var liveYFraction by remember(element.id) { mutableFloatStateOf(element.yFraction) }
    var liveSizeDp by remember(element.id) { mutableFloatStateOf(element.sizeDp) }

    val activeXFraction = if (isResizing) liveXFraction else element.xFraction
    val activeYFraction = if (isResizing) liveYFraction else element.yFraction
    val activeSizeDp = if (isResizing) liveSizeDp else element.sizeDp
    val activeSizePx = with(density) { activeSizeDp.dp.toPx() }

    val gapDp = (activeSizeDp * 0.03f).coerceIn(2f, 5f)
    val cellSizeDp = ((activeSizeDp - gapDp * 2f) / 3f).coerceAtLeast(14f)
    val cellCornerDp = ControlEditorMath.cornerRadiusDpForPercent(
        widthDp = cellSizeDp,
        heightDp = cellSizeDp,
        cornerRadiusPercent = element.cornerRadiusPercent,
    )
    val cellShape = RoundedCornerShape(cellCornerDp.dp)
    val outerShape = RoundedCornerShape((cellCornerDp + 4f).dp)
    val cells = remember(
        element.upKeyCode,
        element.leftKeyCode,
        element.centerKeyCode,
        element.rightKeyCode,
        element.downKeyCode,
    ) {
        buildList {
            add(DPadCellSpec(col = 1, row = 0, keyCode = element.upKeyCode))
            add(DPadCellSpec(col = 0, row = 1, keyCode = element.leftKeyCode))
            if (element.centerKeyCode != 0) {
                add(DPadCellSpec(col = 1, row = 1, keyCode = element.centerKeyCode, isCenter = true))
            }
            add(DPadCellSpec(col = 2, row = 1, keyCode = element.rightKeyCode))
            add(DPadCellSpec(col = 1, row = 2, keyCode = element.downKeyCode))
        }
    }

    val handleOutsetDp = if (isSelected) 26.dp else 0.dp
    val dragHolder = rememberControlDragState(
        elementId = element.id,
        xFraction = activeXFraction,
        yFraction = activeYFraction,
        elementWidthPx = activeSizePx,
        elementHeightPx = activeSizePx,
        canvasWidthPx = canvasWidthPx,
        canvasHeightPx = canvasHeightPx,
        otherBounds = otherBounds,
        snapEnabled = snapEnabled,
        snapDistancePx = snapDistancePx,
        snapSpacingPx = snapSpacingPx,
        onDragStart = onSelect,
        onSnapGuideChange = onSnapGuideChange,
        onActionBarBottomChange = onActionBarBottomChange,
        onDragCommit = onMove,
    )

    Box(
        modifier = Modifier
            .controlPositionLayer(dragHolder)
            .size(activeSizeDp.dp + handleOutsetDp),
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            modifier = Modifier
                .size(activeSizeDp.dp)
                .controlBodyDragInput(elementId = element.id, holder = dragHolder)
                .then(
                    if (isSelected) {
                        Modifier.border(width = 1.8.dp, color = colors.accent, shape = outerShape)
                    } else {
                        Modifier
                    },
                ),
        ) {
            cells.forEach { cell ->
                val xDp = cell.col * (cellSizeDp + gapDp)
                val yDp = cell.row * (cellSizeDp + gapDp)
                val fillColor = if (cell.isCenter) {
                    Color(0xFF283446).copy(alpha = element.opacity)
                } else {
                    Color(0xFF1A222E).copy(alpha = element.opacity)
                }
                val borderColor = if (isSelected) {
                    colors.accent.copy(alpha = 0.85f)
                } else {
                    Color.White.copy(alpha = 0.45f)
                }
                Box(
                    modifier = Modifier
                        .offset(x = xDp.dp, y = yDp.dp)
                        .size(cellSizeDp.dp)
                        .clip(cellShape)
                        .background(fillColor)
                        .border(width = 1.dp, color = borderColor, shape = cellShape)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ControlKeyCatalog.shortLabelForKeyCode(cell.keyCode),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = if (cell.isCenter) 9.sp else 11.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (isSelected) {
            ControlResizeHandle(
                axis = ControlResizeAxis.RESCALE,
                elementId = element.id,
                startWidthPx = committedSizePx,
                startHeightPx = committedSizePx,
                xFraction = element.xFraction,
                yFraction = element.yFraction,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                minWidthPx = minDpadSizePx,
                minHeightPx = minDpadSizePx,
                currentLiveWidthPx = activeSizePx,
                currentLiveHeightPx = activeSizePx,
                currentLiveXFraction = activeXFraction,
                currentLiveYFraction = activeYFraction,
                onResizeStart = {
                    liveXFraction = element.xFraction
                    liveYFraction = element.yFraction
                    liveSizeDp = element.sizeDp
                    isResizing = true
                },
                onResizeUpdate = { nextX, nextY, nextWPx, _ ->
                    liveXFraction = nextX
                    liveYFraction = nextY
                    liveSizeDp = with(density) { nextWPx.toDp().value }.roundToInt().coerceAtLeast(24).toFloat()
                },
                onResizeEnd = { committed ->
                    if (committed) {
                        onResize(liveXFraction, liveYFraction, liveSizeDp)
                    }
                    isResizing = false
                },
            )
        }
    }
}

@Composable
private fun PlacedJoystickItem(
    element: ControlJoystickElement,
    isSelected: Boolean,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    otherBounds: List<SnapBoundsPx>,
    snapEnabled: Boolean,
    snapDistancePx: Float,
    snapSpacingPx: Float,
    onSelect: () -> Unit,
    onSnapGuideChange: (SnapGuideLines?) -> Unit,
    onActionBarBottomChange: (Boolean?) -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float, Float) -> Unit,
) {
    val colors = LauncherTheme.colors
    val density = LocalDensity.current
    val committedSizePx = with(density) { element.sizeDp.dp.toPx() }
    val minJoySizePx = with(density) { 48.dp.toPx() }
    var isResizing by remember(element.id) { mutableStateOf(false) }
    var liveXFraction by remember(element.id) { mutableFloatStateOf(element.xFraction) }
    var liveYFraction by remember(element.id) { mutableFloatStateOf(element.yFraction) }
    var liveSizeDp by remember(element.id) { mutableFloatStateOf(element.sizeDp) }

    val activeXFraction = if (isResizing) liveXFraction else element.xFraction
    val activeYFraction = if (isResizing) liveYFraction else element.yFraction
    val activeSizeDp = if (isResizing) liveSizeDp else element.sizeDp
    val activeSizePx = with(density) { activeSizeDp.dp.toPx() }

    val outerCornerDp = ControlEditorMath.cornerRadiusDpForPercent(
        widthDp = activeSizeDp,
        heightDp = activeSizeDp,
        cornerRadiusPercent = element.cornerRadiusPercent,
    )
    val outerShape = RoundedCornerShape(outerCornerDp.dp)
    val borderColor = if (isSelected) colors.accent else Color.White.copy(alpha = 0.45f)
    val handleOutsetDp = if (isSelected) 26.dp else 0.dp
    val dragHolder = rememberControlDragState(
        elementId = element.id,
        xFraction = activeXFraction,
        yFraction = activeYFraction,
        elementWidthPx = activeSizePx,
        elementHeightPx = activeSizePx,
        canvasWidthPx = canvasWidthPx,
        canvasHeightPx = canvasHeightPx,
        otherBounds = otherBounds,
        snapEnabled = snapEnabled,
        snapDistancePx = snapDistancePx,
        snapSpacingPx = snapSpacingPx,
        onDragStart = onSelect,
        onSnapGuideChange = onSnapGuideChange,
        onActionBarBottomChange = onActionBarBottomChange,
        onDragCommit = onMove,
    )

    Box(
        modifier = Modifier
            .controlPositionLayer(dragHolder)
            .size(activeSizeDp.dp + handleOutsetDp),
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            modifier = Modifier
                .size(activeSizeDp.dp)
                .controlBodyDragInput(elementId = element.id, holder = dragHolder)
                .clip(outerShape)
                .background(Color(0xFF1A222E).copy(alpha = element.opacity))
                .border(width = if (isSelected) 2.dp else 1.2.dp, color = borderColor, shape = outerShape),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle inner deadzone boundary guide
            val deadzoneDiameterDp = (activeSizeDp * element.deadzoneFraction.coerceIn(0.05f, 0.45f) * 1.8f)
                .coerceAtLeast(16f)
            Box(
                modifier = Modifier
                    .size(deadzoneDiameterDp.dp)
                    .clip(CircleShape)
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = (element.opacity * 0.35f).coerceIn(0.08f, 0.35f)),
                        shape = CircleShape,
                    ),
            )
            // Center analog thumbstick knob
            val knobSizeDp = (activeSizeDp * 0.36f).coerceAtLeast(18f)
            Box(
                modifier = Modifier
                    .size(knobSizeDp.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF334257).copy(alpha = (element.opacity + 0.14f).coerceIn(0.18f, 1f)))
                    .border(
                        width = 1.2.dp,
                        color = if (isSelected) colors.accent else Color.White.copy(alpha = 0.65f),
                        shape = CircleShape,
                    ),
            )
        }

        if (isSelected) {
            ControlResizeHandle(
                axis = ControlResizeAxis.RESCALE,
                elementId = element.id,
                startWidthPx = committedSizePx,
                startHeightPx = committedSizePx,
                xFraction = element.xFraction,
                yFraction = element.yFraction,
                canvasWidthPx = canvasWidthPx,
                canvasHeightPx = canvasHeightPx,
                minWidthPx = minJoySizePx,
                minHeightPx = minJoySizePx,
                currentLiveWidthPx = activeSizePx,
                currentLiveHeightPx = activeSizePx,
                currentLiveXFraction = activeXFraction,
                currentLiveYFraction = activeYFraction,
                onResizeStart = {
                    liveXFraction = element.xFraction
                    liveYFraction = element.yFraction
                    liveSizeDp = element.sizeDp
                    isResizing = true
                },
                onResizeUpdate = { nextX, nextY, nextWPx, _ ->
                    liveXFraction = nextX
                    liveYFraction = nextY
                    liveSizeDp = with(density) { nextWPx.toDp().value }.roundToInt().coerceAtLeast(24).toFloat()
                },
                onResizeEnd = { committed ->
                    if (committed) {
                        onResize(liveXFraction, liveYFraction, liveSizeDp)
                    }
                    isResizing = false
                },
            )
        }
    }
}

private fun resizeAnchorOffset(axis: ControlResizeAxis, widthPx: Float, heightPx: Float): Offset =
    when (axis) {
        ControlResizeAxis.WIDTH_ONLY -> Offset(widthPx, heightPx * 0.5f)
        ControlResizeAxis.HEIGHT_ONLY -> Offset(widthPx * 0.5f, heightPx)
        ControlResizeAxis.RESCALE -> Offset(widthPx, heightPx)
    }

@Composable
private fun BoxScope.ControlResizeHandle(
    axis: ControlResizeAxis,
    elementId: String,
    startWidthPx: Float,
    startHeightPx: Float,
    xFraction: Float,
    yFraction: Float,
    canvasWidthPx: Float,
    canvasHeightPx: Float,
    minWidthPx: Float,
    minHeightPx: Float,
    currentLiveWidthPx: Float,
    currentLiveHeightPx: Float,
    currentLiveXFraction: Float,
    currentLiveYFraction: Float,
    onResizeStart: () -> Unit,
    onResizeUpdate: (xFraction: Float, yFraction: Float, widthPx: Float, heightPx: Float) -> Unit,
    onResizeEnd: (committed: Boolean) -> Unit,
) {
    val colors = LauncherTheme.colors
    val latestStartW by rememberUpdatedState(startWidthPx)
    val latestStartH by rememberUpdatedState(startHeightPx)
    val latestXFrac by rememberUpdatedState(xFraction)
    val latestYFrac by rememberUpdatedState(yFraction)
    val latestCanvasW by rememberUpdatedState(canvasWidthPx)
    val latestCanvasH by rememberUpdatedState(canvasHeightPx)
    val latestLiveW by rememberUpdatedState(currentLiveWidthPx)
    val latestLiveH by rememberUpdatedState(currentLiveHeightPx)
    val latestLiveX by rememberUpdatedState(currentLiveXFraction)
    val latestLiveY by rememberUpdatedState(currentLiveYFraction)
    val latestOnStart by rememberUpdatedState(onResizeStart)
    val latestOnUpdate by rememberUpdatedState(onResizeUpdate)
    val latestOnEnd by rememberUpdatedState(onResizeEnd)

    val density = LocalDensity.current
    val hitWidthDp = when (axis) {
        ControlResizeAxis.WIDTH_ONLY -> 24.dp
        ControlResizeAxis.HEIGHT_ONLY -> 28.dp
        ControlResizeAxis.RESCALE -> 24.dp
    }
    val hitHeightDp = when (axis) {
        ControlResizeAxis.WIDTH_ONLY -> 28.dp
        ControlResizeAxis.HEIGHT_ONLY -> 24.dp
        ControlResizeAxis.RESCALE -> 24.dp
    }
    val hitWidthPx = with(density) { hitWidthDp.toPx() }
    val hitHeightPx = with(density) { hitHeightDp.toPx() }
    val handleGapPx = with(density) { 2.dp.toPx() }

    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .offset {
                val xPx = when (axis) {
                    ControlResizeAxis.WIDTH_ONLY -> latestLiveW + handleGapPx
                    ControlResizeAxis.HEIGHT_ONLY -> (latestLiveW - hitWidthPx) * 0.5f
                    ControlResizeAxis.RESCALE -> latestLiveW + handleGapPx * 0.5f
                }
                val yPx = when (axis) {
                    ControlResizeAxis.WIDTH_ONLY -> (latestLiveH - hitHeightPx) * 0.5f
                    ControlResizeAxis.HEIGHT_ONLY -> latestLiveH + handleGapPx
                    ControlResizeAxis.RESCALE -> latestLiveH + handleGapPx * 0.5f
                }
                IntOffset(xPx.roundToInt(), yPx.roundToInt())
            }
            .size(width = hitWidthDp, height = hitHeightDp)
            .pointerInput(elementId, axis) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val downW = latestStartW
                    val downH = latestStartH
                    val canvasW = latestCanvasW
                    val canvasH = latestCanvasH
                    val fixedTopLeft = ControlEditorMath.computeTopLeftPx(
                        xFraction = latestXFrac,
                        yFraction = latestYFrac,
                        elementWidthPx = downW,
                        elementHeightPx = downH,
                        canvasWidthPx = canvasW,
                        canvasHeightPx = canvasH,
                    )
                    val startAnchor = resizeAnchorOffset(axis, downW, downH)
                    val grabLocalPos = down.position
                    var didMove = false
                    latestOnStart()
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val curW = latestLiveW
                            val curH = latestLiveH
                            val curCvsW = latestCanvasW
                            val curCvsH = latestCanvasH
                            val curTopLeft = ControlEditorMath.computeTopLeftPx(
                                xFraction = latestLiveX,
                                yFraction = latestLiveY,
                                elementWidthPx = curW,
                                elementHeightPx = curH,
                                canvasWidthPx = curCvsW,
                                canvasHeightPx = curCvsH,
                            )
                            val handleShift = (curTopLeft - fixedTopLeft) +
                                resizeAnchorOffset(axis, curW, curH) - startAnchor
                            val fingerDelta = (change.position - grabLocalPos) + handleShift
                            if (fingerDelta != Offset.Zero) {
                                change.consume()
                                didMove = true
                                val resized = ControlEditorMath.applyResizePx(
                                    axis = axis,
                                    startWidthPx = downW,
                                    startHeightPx = downH,
                                    fixedTopLeftPx = fixedTopLeft,
                                    dragDeltaPx = fingerDelta,
                                    minWidthPx = minWidthPx,
                                    minHeightPx = minHeightPx,
                                    canvasWidthPx = curCvsW,
                                    canvasHeightPx = curCvsH,
                                )
                                latestOnUpdate(
                                    resized.xFraction,
                                    resized.yFraction,
                                    resized.widthPx,
                                    resized.heightPx,
                                )
                            }
                        }
                    } finally {
                        latestOnEnd(didMove)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val arrowSizeModifier = when (axis) {
            ControlResizeAxis.WIDTH_ONLY -> Modifier.size(width = 18.dp, height = 10.dp)
            ControlResizeAxis.HEIGHT_ONLY -> Modifier.size(width = 10.dp, height = 18.dp)
            ControlResizeAxis.RESCALE -> Modifier.size(15.dp)
        }
        val arrowPath = remember { Path() }
        Canvas(modifier = arrowSizeModifier) {
            val shadowStroke = Stroke(
                width = 3.2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            val mainStroke = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            arrowPath.rewind()
            when (axis) {
                ControlResizeAxis.WIDTH_ONLY -> {
                    val cy = size.height * 0.5f
                    val lx = 1.5.dp.toPx()
                    val rx = size.width - 1.5.dp.toPx()
                    val wing = 3.2.dp.toPx()
                    arrowPath.moveTo(lx + wing, cy - wing)
                    arrowPath.lineTo(lx, cy)
                    arrowPath.lineTo(lx + wing, cy + wing)
                    arrowPath.moveTo(lx, cy)
                    arrowPath.lineTo(rx, cy)
                    arrowPath.moveTo(rx - wing, cy - wing)
                    arrowPath.lineTo(rx, cy)
                    arrowPath.lineTo(rx - wing, cy + wing)
                }
                ControlResizeAxis.HEIGHT_ONLY -> {
                    val cx = size.width * 0.5f
                    val ty = 1.5.dp.toPx()
                    val by = size.height - 1.5.dp.toPx()
                    val wing = 3.2.dp.toPx()
                    arrowPath.moveTo(cx - wing, ty + wing)
                    arrowPath.lineTo(cx, ty)
                    arrowPath.lineTo(cx + wing, ty + wing)
                    arrowPath.moveTo(cx, ty)
                    arrowPath.lineTo(cx, by)
                    arrowPath.moveTo(cx - wing, by - wing)
                    arrowPath.lineTo(cx, by)
                    arrowPath.lineTo(cx + wing, by - wing)
                }
                ControlResizeAxis.RESCALE -> {
                    val pad = 1.8.dp.toPx()
                    val p1 = Offset(pad, pad)
                    val p2 = Offset(size.width - pad, size.height - pad)
                    val head = 3.6.dp.toPx()
                    arrowPath.moveTo(p1.x, p1.y + head)
                    arrowPath.lineTo(p1.x, p1.y)
                    arrowPath.lineTo(p1.x + head, p1.y)
                    arrowPath.moveTo(p1.x, p1.y)
                    arrowPath.lineTo(p2.x, p2.y)
                    arrowPath.moveTo(p2.x - head, p2.y)
                    arrowPath.lineTo(p2.x, p2.y)
                    arrowPath.lineTo(p2.x, p2.y - head)
                }
            }
            drawPath(path = arrowPath, color = Color.Black.copy(alpha = 0.72f), style = shadowStroke)
            drawPath(path = arrowPath, color = Color.White, style = mainStroke)
        }
    }
}

@Composable
private fun SelectedControlActionBar(
    onCloneClick: () -> Unit,
    onEditClick: () -> Unit,
    onRemoveClick: () -> Unit,
    blurredBackdropLayer: GraphicsLayer?,
    blurredBackdropScale: Float,
    canvasRootOffset: Offset,
    backdropFrameTick: () -> Int,
    modifier: Modifier = Modifier,
) {
    val colors = LauncherTheme.colors
    val shape = DomreiUiTheme.shapes.container
    val activeBlurredBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        blurredBackdropLayer
    } else {
        null
    }
    var barRootOffset by remember { mutableStateOf(Offset.Zero) }
    val hasBlur = activeBlurredBackdrop != null
    Box(
        modifier = modifier
            .onGloballyPositioned { barRootOffset = it.positionInRoot() }
            .clip(shape)
            .then(
                if (hasBlur) {
                    Modifier.border(1.dp, colors.panelBorderBrush, shape)
                } else {
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.24f), shape)
                },
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        if (activeBlurredBackdrop != null) {
            Canvas(
                modifier = Modifier.matchParentSize(),
            ) {
                @Suppress("UNUSED_EXPRESSION")
                backdropFrameTick()
                val invScale = if (blurredBackdropScale != 1f) 1f / blurredBackdropScale else 1f
                translate(
                    left = canvasRootOffset.x - barRootOffset.x,
                    top = canvasRootOffset.y - barRootOffset.y,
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
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xFF202020).copy(alpha = 0.88f)),
            )
        }
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DomreiButton(
                text = stringResource(R.string.action_clone),
                variant = DomreiButtonVariant.SECONDARY,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                fontSize = 11.sp,
                contentSpacing = 5.dp,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_clone, size = 12.dp)
                },
                onClick = onCloneClick,
            )
            DomreiButton(
                text = stringResource(R.string.action_edit),
                variant = DomreiButtonVariant.SECONDARY,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                fontSize = 11.sp,
                contentSpacing = 5.dp,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_edit, size = 12.dp)
                },
                onClick = onEditClick,
            )
            DomreiButton(
                text = stringResource(R.string.action_remove),
                variant = DomreiButtonVariant.DANGER,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                fontSize = 11.sp,
                contentSpacing = 5.dp,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_remove, size = 12.dp)
                },
                onClick = onRemoveClick,
            )
        }
    }
}

/** Modal dialog for editing placed Button, D-Pad, or Joystick properties, bindings, sizes, corners, and opacity. */
@Composable
internal fun ControlElementPropertiesDialog(
    button: ControlButtonElement?,
    dpad: ControlDPadElement?,
    joystick: ControlJoystickElement?,
    onDismiss: () -> Unit,
    onSaveButton: (ControlButtonElement) -> Unit,
    onSaveDPad: (ControlDPadElement) -> Unit,
    onSaveJoystick: (ControlJoystickElement) -> Unit,
) {
    val visible = button != null || dpad != null || joystick != null
    var isKeyboardActive by remember(visible) { mutableStateOf(false) }
    FullScreenBlurDialog(
        visible = visible,
        isKeyboardActive = isKeyboardActive,
        onDismiss = onDismiss,
    ) {
        if (button != null) {
            ButtonPropertiesCard(
                initial = button,
                onFocusChange = { isKeyboardActive = it },
                onDismiss = onDismiss,
                onApply = onSaveButton,
            )
        } else if (dpad != null) {
            DPadPropertiesCard(
                initial = dpad,
                onFocusChange = { isKeyboardActive = it },
                onDismiss = onDismiss,
                onApply = onSaveDPad,
            )
        } else if (joystick != null) {
            JoystickPropertiesCard(
                initial = joystick,
                onFocusChange = { isKeyboardActive = it },
                onDismiss = onDismiss,
                onApply = onSaveJoystick,
            )
        }
    }
}

private fun filterPositiveDecimalInput(raw: String): String {
    var seenDot = false
    return buildString {
        raw.forEach { ch ->
            if (ch.isDigit()) {
                append(ch)
            } else if (ch == '.' && !seenDot) {
                seenDot = true
                append(ch)
            }
        }
    }.take(7)
}

private fun formatDpValue(value: Float): String {
    val roundedInt = value.roundToInt()
    return if (kotlin.math.abs(value - roundedInt) < 0.05f) {
        roundedInt.toString()
    } else {
        java.lang.String.format(java.util.Locale.US, "%.1f", value)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ButtonPropertiesCard(
    initial: ControlButtonElement,
    onFocusChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onApply: (ControlButtonElement) -> Unit,
) {
    val colors = LauncherTheme.colors
    val modalShape = DomreiUiTheme.shapes.container
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var labelText by remember(initial.id) { mutableStateOf(initial.label) }
    var bindingType by remember(initial.id) { mutableStateOf(initial.bindingType) }
    var keyCode by remember(initial.id) { mutableIntStateOf(initial.glfwKeyCode) }
    var widthInput by remember(initial.id) { mutableStateOf(formatDpValue(initial.widthDp)) }
    var heightInput by remember(initial.id) { mutableStateOf(formatDpValue(initial.heightDp)) }
    var cornerPercent by remember(initial.id) { mutableFloatStateOf(initial.cornerRadiusPercent) }
    var opacity by remember(initial.id) { mutableFloatStateOf(initial.opacity) }
    var isToggle by remember(initial.id) { mutableStateOf(initial.isToggle) }

    val parsedWidth = widthInput.toFloatOrNull()?.takeIf { it >= 8f }
    val parsedHeight = heightInput.toFloatOrNull()?.takeIf { it >= 8f }
    val widthError = if (parsedWidth == null) stringResource(R.string.editor_prop_invalid_size, 8) else null
    val heightError = if (parsedHeight == null) stringResource(R.string.editor_prop_invalid_size, 8) else null

    Column(
        modifier = Modifier
            .width(440.dp)
            .heightIn(max = 360.dp)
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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.editor_prop_button_title),
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DomreiTextField(
                value = labelText,
                onValueChange = { labelText = it },
                label = stringResource(R.string.editor_prop_label),
                singleLine = true,
                onFocusChange = onFocusChange,
            )

            Text(
                text = stringResource(R.string.editor_prop_key),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            KeyBindingChipGrid(
                options = ControlKeyCatalog.buttonBindingOptions,
                isOptionSelected = { opt ->
                    opt.bindingType == bindingType &&
                        (bindingType != ControlBindingType.KEY || opt.glfwKeyCode == keyCode)
                },
                onSelectOption = { opt ->
                    val prevBindingLabel = ControlKeyCatalog.labelForBinding(bindingType, keyCode)
                    bindingType = opt.bindingType
                    keyCode = opt.glfwKeyCode
                    if (labelText.isBlank() ||
                        labelText.equals(prevBindingLabel, ignoreCase = true) ||
                        labelText == "JUMP" ||
                        labelText.startsWith("KEY ")
                    ) {
                        labelText = opt.shortLabel.uppercase()
                    }
                },
            )

            DomreiDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DomreiTextField(
                    value = widthInput,
                    onValueChange = { widthInput = filterPositiveDecimalInput(it) },
                    label = stringResource(R.string.editor_prop_width),
                    errorText = widthError,
                    singleLine = true,
                    keyboardType = KeyboardType.Decimal,
                    onFocusChange = onFocusChange,
                    modifier = Modifier.weight(1f),
                )
                DomreiTextField(
                    value = heightInput,
                    onValueChange = { heightInput = filterPositiveDecimalInput(it) },
                    label = stringResource(R.string.editor_prop_height),
                    errorText = heightError,
                    singleLine = true,
                    keyboardType = KeyboardType.Decimal,
                    onFocusChange = onFocusChange,
                    modifier = Modifier.weight(1f),
                )
            }

            DomreiLabeledSlider(
                title = stringResource(R.string.editor_prop_corner),
                valueLabel = "${cornerPercent.roundToInt()}%",
                value = cornerPercent,
                onValueChange = { cornerPercent = it.roundToInt().toFloat().coerceIn(0f, 100f) },
                valueRange = 0f..100f,
                steps = 99,
            )
            DomreiLabeledSlider(
                title = stringResource(R.string.editor_prop_opacity),
                valueLabel = "${(opacity * 100f).roundToInt()}%",
                value = opacity,
                onValueChange = { opacity = it.coerceIn(0f, 1f) },
                valueRange = 0f..1f,
            )

            DomreiDivider()

            DomreiSwitchRow(
                title = stringResource(R.string.editor_prop_toggle),
                checked = isToggle,
                onCheckedChange = { isToggle = it },
                framed = false,
            )
        }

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
                    onDismiss()
                },
            )
            DomreiButton(
                text = stringResource(R.string.action_apply),
                variant = DomreiButtonVariant.PRIMARY,
                enabled = parsedWidth != null && parsedHeight != null,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_check, size = 13.dp)
                },
                onClick = {
                    if (parsedWidth != null && parsedHeight != null) {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onApply(
                            initial.copy(
                                label = labelText.trim().ifEmpty {
                                    ControlKeyCatalog.labelForBinding(bindingType, keyCode)
                                },
                                bindingType = bindingType,
                                glfwKeyCode = keyCode,
                                widthDp = parsedWidth,
                                heightDp = parsedHeight,
                                cornerRadiusPercent = cornerPercent.coerceIn(0f, 100f),
                                opacity = opacity.coerceIn(0f, 1f),
                                isToggle = isToggle,
                            ),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun DPadPropertiesCard(
    initial: ControlDPadElement,
    onFocusChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onApply: (ControlDPadElement) -> Unit,
) {
    val colors = LauncherTheme.colors
    val modalShape = DomreiUiTheme.shapes.container
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var activeSlot by remember(initial.id) { mutableStateOf(DPadDirectionSlot.UP) }
    var upKey by remember(initial.id) { mutableIntStateOf(initial.upKeyCode) }
    var downKey by remember(initial.id) { mutableIntStateOf(initial.downKeyCode) }
    var leftKey by remember(initial.id) { mutableIntStateOf(initial.leftKeyCode) }
    var rightKey by remember(initial.id) { mutableIntStateOf(initial.rightKeyCode) }
    var centerKey by remember(initial.id) { mutableIntStateOf(initial.centerKeyCode) }
    var sizeInput by remember(initial.id) { mutableStateOf(formatDpValue(initial.sizeDp)) }
    var cornerPercent by remember(initial.id) { mutableFloatStateOf(initial.cornerRadiusPercent) }
    var opacity by remember(initial.id) { mutableFloatStateOf(initial.opacity) }

    val parsedSize = sizeInput.toFloatOrNull()?.takeIf { it >= 24f }
    val sizeError = if (parsedSize == null) stringResource(R.string.editor_prop_invalid_size, 24) else null

    val slotLabels = listOf(
        Triple(DPadDirectionSlot.UP, stringResource(R.string.editor_prop_up), upKey),
        Triple(DPadDirectionSlot.DOWN, stringResource(R.string.editor_prop_down), downKey),
        Triple(DPadDirectionSlot.LEFT, stringResource(R.string.editor_prop_left), leftKey),
        Triple(DPadDirectionSlot.RIGHT, stringResource(R.string.editor_prop_right), rightKey),
        Triple(DPadDirectionSlot.CENTER, stringResource(R.string.editor_prop_center), centerKey),
    )

    Column(
        modifier = Modifier
            .width(440.dp)
            .heightIn(max = 360.dp)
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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.editor_prop_dpad_title),
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.editor_prop_key),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                slotLabels.forEach { (slot, title, boundKey) ->
                    val isSlotSelected = activeSlot == slot
                    DomreiButton(
                        text = "$title: ${ControlKeyCatalog.shortLabelForKeyCode(boundKey)}",
                        variant = if (isSlotSelected) DomreiButtonVariant.PRIMARY else DomreiButtonVariant.SECONDARY,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 5.dp),
                        fontSize = 10.sp,
                        onClick = { activeSlot = slot },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val options = if (activeSlot == DPadDirectionSlot.CENTER) {
                ControlKeyCatalog.dpadCenterOptions
            } else {
                ControlKeyCatalog.keyboardOptions
            }
            val activeKey = when (activeSlot) {
                DPadDirectionSlot.UP -> upKey
                DPadDirectionSlot.DOWN -> downKey
                DPadDirectionSlot.LEFT -> leftKey
                DPadDirectionSlot.RIGHT -> rightKey
                DPadDirectionSlot.CENTER -> centerKey
            }
            KeyBindingChipGrid(
                options = options,
                isOptionSelected = { it.glfwKeyCode == activeKey },
                onSelectOption = { opt ->
                    when (activeSlot) {
                        DPadDirectionSlot.UP -> upKey = opt.glfwKeyCode
                        DPadDirectionSlot.DOWN -> downKey = opt.glfwKeyCode
                        DPadDirectionSlot.LEFT -> leftKey = opt.glfwKeyCode
                        DPadDirectionSlot.RIGHT -> rightKey = opt.glfwKeyCode
                        DPadDirectionSlot.CENTER -> centerKey = opt.glfwKeyCode
                    }
                },
            )

            DomreiDivider()

            DomreiTextField(
                value = sizeInput,
                onValueChange = { sizeInput = filterPositiveDecimalInput(it) },
                label = stringResource(R.string.editor_prop_size),
                errorText = sizeError,
                singleLine = true,
                keyboardType = KeyboardType.Decimal,
                onFocusChange = onFocusChange,
            )
            DomreiLabeledSlider(
                title = stringResource(R.string.editor_prop_corner),
                valueLabel = "${cornerPercent.roundToInt()}%",
                value = cornerPercent,
                onValueChange = { cornerPercent = it.roundToInt().toFloat().coerceIn(0f, 100f) },
                valueRange = 0f..100f,
                steps = 99,
            )
            DomreiLabeledSlider(
                title = stringResource(R.string.editor_prop_opacity),
                valueLabel = "${(opacity * 100f).roundToInt()}%",
                value = opacity,
                onValueChange = { opacity = it.coerceIn(0f, 1f) },
                valueRange = 0f..1f,
            )
        }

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
                    onDismiss()
                },
            )
            DomreiButton(
                text = stringResource(R.string.action_apply),
                variant = DomreiButtonVariant.PRIMARY,
                enabled = parsedSize != null,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_check, size = 13.dp)
                },
                onClick = {
                    if (parsedSize != null) {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onApply(
                            initial.copy(
                                sizeDp = parsedSize,
                                cornerRadiusPercent = cornerPercent.coerceIn(0f, 100f),
                                opacity = opacity.coerceIn(0f, 1f),
                                upKeyCode = upKey,
                                downKeyCode = downKey,
                                leftKeyCode = leftKey,
                                rightKeyCode = rightKey,
                                centerKeyCode = centerKey,
                            ),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun JoystickPropertiesCard(
    initial: ControlJoystickElement,
    onFocusChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onApply: (ControlJoystickElement) -> Unit,
) {
    val colors = LauncherTheme.colors
    val modalShape = DomreiUiTheme.shapes.container
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var sizeInput by remember(initial.id) { mutableStateOf(formatDpValue(initial.sizeDp)) }
    var cornerPercent by remember(initial.id) { mutableFloatStateOf(initial.cornerRadiusPercent) }
    var opacity by remember(initial.id) { mutableFloatStateOf(initial.opacity) }
    var deadzone by remember(initial.id) { mutableFloatStateOf(initial.deadzoneFraction) }

    val parsedSize = sizeInput.toFloatOrNull()?.takeIf { it >= 24f }
    val sizeError = if (parsedSize == null) stringResource(R.string.editor_prop_invalid_size, 24) else null

    Column(
        modifier = Modifier
            .width(420.dp)
            .heightIn(max = 360.dp)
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
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.editor_prop_joystick_title),
            color = colors.textPrimary,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
        )

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DomreiTextField(
                value = sizeInput,
                onValueChange = { sizeInput = filterPositiveDecimalInput(it) },
                label = stringResource(R.string.editor_prop_size),
                errorText = sizeError,
                singleLine = true,
                keyboardType = KeyboardType.Decimal,
                onFocusChange = onFocusChange,
            )
            DomreiLabeledSlider(
                title = stringResource(R.string.editor_prop_corner),
                valueLabel = "${cornerPercent.roundToInt()}%",
                value = cornerPercent,
                onValueChange = { cornerPercent = it.roundToInt().toFloat().coerceIn(0f, 100f) },
                valueRange = 0f..100f,
                steps = 99,
            )
            DomreiLabeledSlider(
                title = stringResource(R.string.editor_prop_opacity),
                valueLabel = "${(opacity * 100f).roundToInt()}%",
                value = opacity,
                onValueChange = { opacity = it.coerceIn(0f, 1f) },
                valueRange = 0f..1f,
            )
            DomreiLabeledSlider(
                title = stringResource(R.string.editor_prop_deadzone),
                valueLabel = "${(deadzone * 100f).roundToInt()}%",
                value = deadzone,
                onValueChange = { deadzone = it.coerceIn(0f, 0.45f) },
                valueRange = 0f..0.45f,
            )
        }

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
                    onDismiss()
                },
            )
            DomreiButton(
                text = stringResource(R.string.action_apply),
                variant = DomreiButtonVariant.PRIMARY,
                enabled = parsedSize != null,
                leadingContent = {
                    DomreiActionButtonIcon(iconRes = R.drawable.ic_check, size = 13.dp)
                },
                onClick = {
                    if (parsedSize != null) {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onApply(
                            initial.copy(
                                sizeDp = parsedSize,
                                cornerRadiusPercent = cornerPercent.coerceIn(0f, 100f),
                                opacity = opacity.coerceIn(0f, 1f),
                                deadzoneFraction = deadzone.coerceIn(0f, 0.45f),
                            ),
                        )
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeyBindingChipGrid(
    options: List<ControlKeyOption>,
    isOptionSelected: (ControlKeyOption) -> Boolean,
    onSelectOption: (ControlKeyOption) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { opt ->
            val selected = isOptionSelected(opt)
            DomreiButton(
                text = opt.shortLabel,
                variant = if (selected) DomreiButtonVariant.PRIMARY else DomreiButtonVariant.SECONDARY,
                contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                fontSize = 11.sp,
                onClick = { onSelectOption(opt) },
            )
        }
    }
}
