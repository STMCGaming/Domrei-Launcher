package com.domrei.uicomponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Rectangular toggle switch with lightly rounded corners (`6.dp` track, `4.dp` sliding thumb)
 * matching Domrei Launcher's frosted control surfaces and active accent highlight.
 */
@Composable
fun DomreiSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes

    val trackBg by animateColorAsState(
        targetValue = when {
            !enabled -> colors.surfaceControlDisabled
            checked -> colors.surfaceCardSelected
            else -> colors.surfaceControl
        },
        animationSpec = tween(180),
        label = "domreiSwitchTrackBg",
    )
    val trackBorder by animateColorAsState(
        targetValue = when {
            !enabled -> colors.borderSubtle
            checked -> colors.accentBorderStrong
            else -> colors.borderControl
        },
        animationSpec = tween(180),
        label = "domreiSwitchTrackBorder",
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.textActionDisabled
            checked -> colors.accent
            else -> colors.textSecondary
        },
        animationSpec = tween(180),
        label = "domreiSwitchThumb",
    )
    val thumbOffsetDp by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "domreiSwitchThumbOffset",
    )
    val thumbOffsetPx = with(LocalDensity.current) { thumbOffsetDp.toPx() }

    Box(
        modifier = modifier
            .width(44.dp)
            .height(24.dp)
            .domreiPressClickable(
                enabled = enabled,
                pressScale = 0.94f,
                onClick = { onCheckedChange(!checked) },
            )
            .clip(shapes.control)
            .background(trackBg)
            .border(1.dp, trackBorder, shapes.control)
            .padding(4.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .graphicsLayer { translationX = thumbOffsetPx }
                .clip(shapes.badge)
                .background(thumbColor),
        )
    }
}

/** Clickable frosted card row containing a title, optional description, and [DomreiSwitch]. */
@Composable
fun DomreiSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes

    Row(
        modifier = modifier
            .fillMaxWidth()
            .domreiPressClickable(
                enabled = enabled,
                pressScale = 0.985f,
                onClick = { onCheckedChange(!checked) },
            )
            .clip(shapes.control)
            .background(colors.surfaceCard)
            .border(1.dp, colors.borderDefault, shapes.control)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                color = if (enabled) colors.textPrimary else colors.textDisabled,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = if (enabled) colors.textSubtle else colors.textDisabled,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        DomreiSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

/** Square checkbox with lightly rounded corners (`4.dp` radius) and optional label. */
@Composable
fun DomreiCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes

    val boxBg by animateColorAsState(
        targetValue = when {
            !enabled -> colors.surfaceControlDisabled
            checked -> colors.accent
            else -> colors.surfaceControlSubtle
        },
        animationSpec = tween(160),
        label = "domreiCheckboxBg",
    )
    val boxBorder by animateColorAsState(
        targetValue = when {
            !enabled -> colors.borderSubtle
            checked -> colors.accentBorderStrong
            else -> colors.borderControlStrong
        },
        animationSpec = tween(160),
        label = "domreiCheckboxBorder",
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(140),
        label = "domreiCheckAlpha",
    )

    Row(
        modifier = modifier
            .domreiPressClickable(
                enabled = enabled,
                pressScale = 0.96f,
                onClick = { onCheckedChange(!checked) },
            )
            .clip(shapes.badge)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(shapes.badge)
                .background(boxBg)
                .border(1.dp, boxBorder, shapes.badge),
            contentAlignment = Alignment.Center,
        ) {
            if (checkAlpha > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 2.dp.toPx()
                    val path = Path().apply {
                        moveTo(size.width * 0.24f, size.height * 0.52f)
                        lineTo(size.width * 0.44f, size.height * 0.72f)
                        lineTo(size.width * 0.76f, size.height * 0.30f)
                    }
                    drawPath(
                        path = path,
                        color = colors.onAccent.copy(alpha = checkAlpha),
                        style = Stroke(
                            width = strokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }
        }
        if (label != null) {
            Text(
                text = label,
                color = if (enabled) colors.textSecondary else colors.textDisabled,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Square-rounded radio option (`4.dp` outer box with `2.dp` inner core) aligned cleanly with the
 * launcher's boxy component language.
 */
@Composable
fun DomreiRadioOption(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes

    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.borderSubtle
            selected -> colors.accentBorderStrong
            else -> colors.borderControlStrong
        },
        animationSpec = tween(160),
        label = "domreiRadioBorder",
    )
    val fillColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.surfaceControlDisabled
            selected -> colors.surfaceCardSelected
            else -> colors.surfaceControlSubtle
        },
        animationSpec = tween(160),
        label = "domreiRadioFill",
    )
    val coreScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "domreiRadioScale",
    )

    Row(
        modifier = modifier
            .domreiPressClickable(
                enabled = enabled,
                pressScale = 0.96f,
                onClick = onClick,
            )
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(shapes.badge)
                .background(fillColor)
                .border(1.dp, borderColor, shapes.badge),
            contentAlignment = Alignment.Center,
        ) {
            if (coreScale > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .graphicsLayer {
                            scaleX = coreScale
                            scaleY = coreScale
                        }
                        .clip(shapes.indicator)
                        .background(if (enabled) colors.accent else colors.textDisabled),
                )
            }
        }
        Text(
            text = label,
            color = if (enabled) {
                if (selected) colors.accent else colors.textSecondary
            } else {
                colors.textDisabled
            },
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Square-rounded segmented selector bar (`6.dp` outer shell, `4.dp` option tiles) styled like
 * Domrei Launcher's Settings category tabs.
 */
@Composable
fun DomreiSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes

    Row(
        modifier = modifier
            .clip(shapes.control)
            .background(if (enabled) colors.surfaceCard else colors.surfaceControlDisabled)
            .border(1.dp, if (enabled) colors.borderDefault else colors.borderSubtle, shapes.control)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selectedIndex
            val bg by animateColorAsState(
                targetValue = if (isSelected) colors.surfaceCardSelected else colors.surfaceCard.copy(alpha = 0f),
                animationSpec = tween(200),
                label = "domreiSegmentBg_$index",
            )
            val border by animateColorAsState(
                targetValue = if (isSelected) colors.borderSelected else colors.borderSubtle.copy(alpha = 0f),
                animationSpec = tween(200),
                label = "domreiSegmentBorder_$index",
            )
            val textColor by animateColorAsState(
                targetValue = when {
                    !enabled -> colors.textDisabled
                    isSelected -> colors.accent
                    else -> colors.textMuted
                },
                animationSpec = tween(200),
                label = "domreiSegmentText_$index",
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .domreiPressClickable(
                        enabled = enabled,
                        pressScale = 0.96f,
                        onClick = { onSelect(index) },
                    )
                    .clip(shapes.badge)
                    .background(bg)
                    .border(1.dp, border, shapes.badge)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = option,
                    color = textColor,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
