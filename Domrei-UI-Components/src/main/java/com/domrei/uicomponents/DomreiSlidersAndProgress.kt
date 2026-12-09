package com.domrei.uicomponents

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Normalizes [value] inside [valueRange] into `[0f, 1f]`. */
fun normalizeSliderFraction(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
): Float {
    val span = valueRange.endInclusive - valueRange.start
    if (span <= 0f) return 0f
    return ((value - valueRange.start) / span).coerceIn(0f, 1f)
}

/** Converts a normalized [fraction] in `[0f, 1f]` back to [valueRange], snapping when [steps] > 0. */
fun fractionToSliderValue(
    fraction: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
): Float {
    val clamped = fraction.coerceIn(0f, 1f)
    val snapped = if (steps > 0) {
        val intervals = steps + 1
        (clamped * intervals).roundToInt().toFloat() / intervals
    } else {
        clamped
    }
    return valueRange.start + snapped * (valueRange.endInclusive - valueRange.start)
}

/**
 * Custom square-rounded slider matching Domrei Launcher's slider track/accent styling
 * (`surfaceControl` track, horizontal `accent` -> `accentSecondary` fill, and crisp `4.dp`-corner
 * square thumb) with instant touch-down and drag tracking.
 */
@Composable
fun DomreiSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes
    val fraction = normalizeSliderFraction(value = value, valueRange = valueRange)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentRange by rememberUpdatedState(valueRange)
    val currentSteps by rememberUpdatedState(steps)
    val fillBrush = remember(enabled, colors.accent, colors.accentSecondary, colors.textDisabled) {
        if (enabled) {
            Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary))
        } else {
            Brush.horizontalGradient(listOf(colors.textDisabled, colors.textDisabled))
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.coerceIn(valueRange.start, valueRange.endInclusive),
                    range = valueRange,
                    steps = steps,
                )
                if (enabled) {
                    setProgress { targetValue ->
                        val clamped = targetValue.coerceIn(valueRange.start, valueRange.endInclusive)
                        currentOnValueChange(clamped)
                        true
                    }
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    currentOnValueChange(
                        fractionToSliderValue(down.position.x / width, currentRange, currentSteps),
                    )
                    drag(down.id) { change ->
                        change.consume()
                        currentOnValueChange(
                            fractionToSliderValue(change.position.x / width, currentRange, currentSteps),
                        )
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val thumbSize = 16.dp
        val travelPx = with(LocalDensity.current) {
            (maxWidth - thumbSize).coerceAtLeast(0.dp).toPx()
        }
        val thumbOffsetPx = (travelPx * fraction).roundToInt()

        // Square-rounded track aligned with LauncherActivity Resolution Scaling colors
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(shapes.badge)
                .background(if (enabled) colors.surfaceControl else colors.surfaceControlDisabled),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(shapes.badge)
                    .background(fillBrush),
            )
        }

        // Square-rounded thumb
        Box(
            modifier = Modifier
                .offset { IntOffset(x = thumbOffsetPx, y = 0) }
                .size(thumbSize)
                .clip(shapes.badge)
                .background(if (enabled) colors.accent else colors.textDisabled)
                .border(
                    width = 1.dp,
                    color = if (enabled) colors.textPrimary.copy(alpha = 0.85f) else colors.borderSubtle,
                    shape = shapes.badge,
                ),
        )
    }
}

/** Labeled [DomreiSlider] with right-aligned accent value text and optional description matching launcher settings rows. */
@Composable
fun DomreiLabeledSlider(
    title: String,
    valueLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                color = if (enabled) colors.textPrimary else colors.textDisabled,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueLabel,
                color = if (enabled) colors.accent else colors.textDisabled,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                color = if (enabled) colors.textSubtle else colors.textDisabled,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        DomreiSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            enabled = enabled,
        )
    }
}

/**
 * Square-rounded progress bar (`4.dp` corners) matching Domrei Launcher's Dynamic Island progress
 * bar (`surfaceBadge` track and horizontal `accent` -> `accentSecondary` gradient fill).
 */
@Composable
fun DomreiProgressBar(
    modifier: Modifier = Modifier,
    progress: Float? = null,
    label: String? = null,
    showPercent: Boolean = progress != null,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes
    val gradientBrush = remember(colors.accent, colors.accentSecondary) {
        Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (label != null || showPercent) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = label.orEmpty(),
                    color = colors.textSubtle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (showPercent && progress != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${(progress.coerceIn(0f, 1f) * 100f).roundToInt()}%",
                        color = colors.accent,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(shapes.badge)
                .background(colors.surfaceBadge),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (progress != null) {
                val animatedFractionState = animateFloatAsState(
                    targetValue = progress.coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    label = "domreiProgressFraction",
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width * animatedFractionState.value
                    if (w > 0f) {
                        val radius = size.height * 0.5f
                        drawRoundRect(
                            brush = gradientBrush,
                            size = Size(w, size.height),
                            cornerRadius = CornerRadius(radius, radius),
                        )
                    }
                }
            } else {
                val transition = rememberInfiniteTransition(label = "domreiIndeterminateProgress")
                val sweepState = transition.animateFloat(
                    initialValue = -0.35f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "domreiProgressSweep",
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val barWidth = size.width * 0.35f
                    val left = size.width * sweepState.value
                    val radius = size.height * 0.5f
                    drawRoundRect(
                        brush = gradientBrush,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, size.height),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
            }
        }
    }
}
