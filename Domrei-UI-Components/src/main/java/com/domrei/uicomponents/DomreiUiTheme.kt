package com.domrei.uicomponents

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Design defaults for **Domrei-UI-Components**:
 * crisp square/rectangular geometry with lightly rounded corners aligned with Domrei Launcher's palette.
 */
object DomreiUiDefaults {
    val DefaultAccent = Color(0xFF7CC4FF)
    val DefaultAccentSecondary = Color(0xFF429BF5)
    val ContainerCornerRadius: Dp = 8.dp
    val ControlCornerRadius: Dp = 6.dp
    val BadgeCornerRadius: Dp = 4.dp
    val IndicatorCornerRadius: Dp = 2.dp
}

/**
 * Square-with-slight-round-corner shape tokens used consistently across all Domrei UI components.
 */
@Immutable
data class DomreiUiShapes(
    val container: RoundedCornerShape = RoundedCornerShape(DomreiUiDefaults.ContainerCornerRadius),
    val control: RoundedCornerShape = RoundedCornerShape(DomreiUiDefaults.ControlCornerRadius),
    val badge: RoundedCornerShape = RoundedCornerShape(DomreiUiDefaults.BadgeCornerRadius),
    val indicator: RoundedCornerShape = RoundedCornerShape(DomreiUiDefaults.IndicatorCornerRadius),
)

/**
 * Color tokens consumed by components in `Domrei-UI-Components`, mirrored cleanly from Domrei Launcher's
 * frosted-glass color system.
 */
@Immutable
data class DomreiUiColors(
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val accentBorder: Color,
    val accentBorderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val textDim: Color,
    val textDisabled: Color,
    val textActionDisabled: Color,
    val surfaceCard: Color,
    val surfaceCardSelected: Color,
    val surfaceControl: Color,
    val surfaceControlSubtle: Color,
    val surfaceControlSelected: Color,
    val surfaceControlDisabled: Color,
    val surfaceInput: Color,
    val surfaceInputFocused: Color,
    val surfaceBadge: Color,
    val borderDefault: Color,
    val borderSubtle: Color,
    val borderControl: Color,
    val borderControlStrong: Color,
    val borderModal: Color,
    val borderSelected: Color,
    val divider: Color,
    val dividerEdge: Color,
    val dividerCenter: Color,
    val success: Color,
    val successContainer: Color,
    val successBorder: Color,
    val error: Color,
    val errorText: Color,
    val errorContainer: Color,
    val errorBorder: Color,
)

private fun deriveUiSecondaryAccent(accent: Color): Color {
    if (accent == DomreiUiDefaults.DefaultAccent) {
        return DomreiUiDefaults.DefaultAccentSecondary
    }
    val r = accent.red
    val g = accent.green
    val b = accent.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min

    var hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }
    hue = ((hue % 360f) + 360f) % 360f
    var sat = if (max > 0f) delta / max else 0f
    var value = max

    if (sat > 0.08f) {
        hue = (hue + 348f) % 360f
        sat = (sat + 0.18f).coerceIn(0f, 1f)
        value = (value * 0.88f).coerceIn(0.28f, 1f)
    } else {
        value = (value * 0.78f).coerceIn(0.2f, 1f)
    }
    return Color.hsv(hue, sat, value)
}

/** Creates a standalone [DomreiUiColors] palette anchored to [accentColor]. */
fun createDomreiUiColors(
    accentColor: Color = DomreiUiDefaults.DefaultAccent,
): DomreiUiColors {
    val white = Color.White
    val onAccent = if (accentColor.luminance() > 0.55f) Color(0xFF0A1224) else white
    val success = Color(0xFF7EE2A8)
    val error = Color(0xFFFF7A7E)
    val errorStrong = Color(0xFFE5484D)

    return DomreiUiColors(
        accent = accentColor,
        accentSecondary = deriveUiSecondaryAccent(accentColor),
        onAccent = onAccent,
        accentContainer = accentColor.copy(alpha = 0.22f),
        accentBorder = accentColor.copy(alpha = 0.55f),
        accentBorderStrong = accentColor.copy(alpha = 0.75f),
        textPrimary = white,
        textSecondary = white.copy(alpha = 0.90f),
        textMuted = white.copy(alpha = 0.85f),
        textSubtle = white.copy(alpha = 0.78f),
        textDim = white.copy(alpha = 0.65f),
        textDisabled = white.copy(alpha = 0.42f),
        textActionDisabled = white.copy(alpha = 0.35f),
        surfaceCard = white.copy(alpha = 0.08f),
        surfaceCardSelected = white.copy(alpha = 0.22f),
        surfaceControl = white.copy(alpha = 0.14f),
        surfaceControlSubtle = white.copy(alpha = 0.10f),
        surfaceControlSelected = white.copy(alpha = 0.24f),
        surfaceControlDisabled = white.copy(alpha = 0.08f),
        surfaceInput = white.copy(alpha = 0.12f),
        surfaceInputFocused = white.copy(alpha = 0.18f),
        surfaceBadge = white.copy(alpha = 0.16f),
        borderDefault = white.copy(alpha = 0.16f),
        borderSubtle = white.copy(alpha = 0.14f),
        borderControl = white.copy(alpha = 0.22f),
        borderControlStrong = white.copy(alpha = 0.32f),
        borderModal = white.copy(alpha = 0.28f),
        borderSelected = white.copy(alpha = 0.42f),
        divider = white.copy(alpha = 0.28f),
        dividerEdge = white.copy(alpha = 0.18f),
        dividerCenter = white.copy(alpha = 0.34f),
        success = success,
        successContainer = success.copy(alpha = 0.16f),
        successBorder = success.copy(alpha = 0.45f),
        error = error,
        errorText = Color(0xFFFFB2B4),
        errorContainer = errorStrong.copy(alpha = 0.22f),
        errorBorder = error.copy(alpha = 0.45f),
    )
}

/**
 * Tracks the root bounds of whichever [DomreiTextField] is currently focused so tapping anywhere
 * outside it can clear focus and dismiss the keyboard cleanly.
 */
class DomreiFocusRegistry {
    var activeOwner: Any? = null
        private set
    var activeBoundsInRoot: Rect? = null
        private set

    fun registerFocus(owner: Any, boundsInRoot: Rect?) {
        activeOwner = owner
        activeBoundsInRoot = boundsInRoot
    }

    fun updateBounds(owner: Any, boundsInRoot: Rect?) {
        if (activeOwner === owner) {
            activeBoundsInRoot = boundsInRoot
        }
    }

    fun clearFocus(owner: Any) {
        if (activeOwner === owner) {
            activeOwner = null
            activeBoundsInRoot = null
        }
    }
}

val LocalDomreiUiColors = compositionLocalOf { createDomreiUiColors() }
val LocalDomreiUiShapes = compositionLocalOf { DomreiUiShapes() }
val LocalDomreiTapFeedback = compositionLocalOf<(() -> Unit)?> { null }
val LocalDomreiFocusRegistry = compositionLocalOf<DomreiFocusRegistry?> { null }

/** Access point for colors and shapes inside `Domrei-UI-Components`. */
object DomreiUiTheme {
    val colors: DomreiUiColors
        @Composable
        get() = LocalDomreiUiColors.current

    val shapes: DomreiUiShapes
        @Composable
        get() = LocalDomreiUiShapes.current
}

/** Provides [colors], [shapes], focus registry, and optional [onTapFeedback] to child components. */
@Composable
fun DomreiUiTheme(
    colors: DomreiUiColors = createDomreiUiColors(),
    shapes: DomreiUiShapes = DomreiUiShapes(),
    onTapFeedback: (() -> Unit)? = LocalDomreiTapFeedback.current,
    content: @Composable () -> Unit,
) {
    val focusRegistry = LocalDomreiFocusRegistry.current ?: remember { DomreiFocusRegistry() }
    CompositionLocalProvider(
        LocalDomreiUiColors provides colors,
        LocalDomreiUiShapes provides shapes,
        LocalDomreiTapFeedback provides onTapFeedback,
        LocalDomreiFocusRegistry provides focusRegistry,
        content = content,
    )
}

/** Action taken when the user taps outside a focused [DomreiTextField]. */
enum class DomreiOutsideTapAction {
    NONE,
    HIDE_KEYBOARD,
    CLEAR_FOCUS,
}

/**
 * Resolves outside-tap handling: hides the soft keyboard first when open, and clears typing focus
 * only when the soft keyboard is already closed.
 */
fun resolveOutsideTapAction(
    activeBoundsInRoot: Rect?,
    tapPositionInRoot: Offset,
    isImeVisible: Boolean,
): DomreiOutsideTapAction {
    val bounds = activeBoundsInRoot ?: return DomreiOutsideTapAction.NONE
    if (bounds.contains(tapPositionInRoot)) return DomreiOutsideTapAction.NONE
    return if (isImeVisible) {
        DomreiOutsideTapAction.HIDE_KEYBOARD
    } else {
        DomreiOutsideTapAction.CLEAR_FOCUS
    }
}

/**
 * Handles outside taps cleanly: drags/scrolls are ignored, first outside tap while the soft
 * keyboard is open hides only the keyboard, and tapping outside when the keyboard is closed clears
 * input focus to stop typing without blocking downstream interactions.
 */
fun Modifier.domreiDismissFocusOnOutsideTap(): Modifier = composed {
    val focusRegistry = LocalDomreiFocusRegistry.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    // Stored in a plain array ref so layout coordinate updates never trigger root recomposition.
    val hostCoordinatesRef = remember { arrayOfNulls<LayoutCoordinates>(1) }

    this
        .onGloballyPositioned { coords -> hostCoordinatesRef[0] = coords }
        .pointerInput(focusRegistry, view) {
            if (focusRegistry == null) return@pointerInput
            awaitPointerEventScope {
                var trackingId: androidx.compose.ui.input.pointer.PointerId? = null
                var downPos = Offset.Zero
                var wasDrag = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val downChange = event.changes.firstOrNull { it.changedToDownIgnoreConsumed() }
                    if (downChange != null) {
                        trackingId = downChange.id
                        downPos = downChange.position
                        wasDrag = false
                        continue
                    }
                    val activeId = trackingId ?: continue
                    val tracked = event.changes.firstOrNull { it.id == activeId } ?: continue
                    if ((tracked.position - downPos).getDistance() > viewConfiguration.touchSlop) {
                        wasDrag = true
                    }
                    if (tracked.changedToUpIgnoreConsumed()) {
                        if (!wasDrag) {
                            val rootPos = hostCoordinatesRef[0]
                                ?.takeIf { it.isAttached }
                                ?.localToRoot(tracked.position)
                                ?: tracked.position
                            val isImeVisible = ViewCompat.getRootWindowInsets(view)
                                ?.isVisible(WindowInsetsCompat.Type.ime()) == true
                            when (
                                resolveOutsideTapAction(
                                    activeBoundsInRoot = focusRegistry.activeBoundsInRoot,
                                    tapPositionInRoot = rootPos,
                                    isImeVisible = isImeVisible,
                                )
                            ) {
                                DomreiOutsideTapAction.HIDE_KEYBOARD -> keyboardController?.hide()
                                DomreiOutsideTapAction.CLEAR_FOCUS -> focusManager.clearFocus(force = true)
                                DomreiOutsideTapAction.NONE -> Unit
                            }
                        }
                        trackingId = null
                        wasDrag = false
                    } else if (!tracked.pressed) {
                        trackingId = null
                        wasDrag = false
                    }
                }
            }
        }
}

/**
 * Draws an animated background color and optional inset border in the draw phase so color
 * transitions never force recomposition of container contents.
 */
fun Modifier.domreiSurface(
    shape: Shape,
    backgroundColor: State<Color>,
    borderColor: State<Color>? = null,
    borderWidth: Dp = 1.dp,
): Modifier = this
    .clip(shape)
    .drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val stroke = borderColor?.let { Stroke(width = borderWidth.toPx() * 2f) }
        onDrawBehind {
            drawOutline(outline = outline, color = backgroundColor.value)
            if (borderColor != null && stroke != null) {
                val bc = borderColor.value
                if (bc.alpha > 0f) {
                    drawOutline(outline = outline, color = bc, style = stroke)
                }
            }
        }
    }

/**
 * Interactive press-scale modifier shared across `Domrei-UI-Components` with optional tap audio
 * delegated to [LocalDomreiTapFeedback].
 */
fun Modifier.domreiPressClickable(
    enabled: Boolean = true,
    pressScale: Float = 0.95f,
    playFeedback: Boolean = true,
    role: Role? = null,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val tapFeedback = LocalDomreiTapFeedback.current
    val currentOnClick by rememberUpdatedState(onClick)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) pressScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "domreiUiPressScale",
    )
    this
        .graphicsLayer {
            val scale = scaleState.value
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (playFeedback) {
                    tapFeedback?.invoke()
                }
                currentOnClick()
            },
        )
}
