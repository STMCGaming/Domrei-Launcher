package com.domrei.uicomponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
    minTouchTarget: Dp = 48.dp,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes

    val trackBgState = animateColorAsState(
        targetValue = when {
            !enabled -> colors.surfaceControlDisabled
            checked -> colors.surfaceCardSelected
            else -> colors.surfaceControl
        },
        animationSpec = tween(180),
        label = "domreiSwitchTrackBg",
    )
    val trackBorderState = animateColorAsState(
        targetValue = when {
            !enabled -> colors.borderSubtle
            checked -> colors.accentBorderStrong
            else -> colors.borderControl
        },
        animationSpec = tween(180),
        label = "domreiSwitchTrackBorder",
    )
    val thumbColorState = animateColorAsState(
        targetValue = when {
            !enabled -> colors.textActionDisabled
            checked -> colors.accent
            else -> colors.textSecondary
        },
        animationSpec = tween(180),
        label = "domreiSwitchThumb",
    )
    val thumbOffsetDpState = animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "domreiSwitchThumbOffset",
    )

    Box(
        modifier = modifier
            .sizeIn(minWidth = minTouchTarget.coerceAtLeast(44.dp), minHeight = minTouchTarget.coerceAtLeast(24.dp))
            .semantics(mergeDescendants = true) {
                toggleableState = ToggleableState(checked)
            }
            .domreiPressClickable(
                enabled = enabled,
                pressScale = 0.94f,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(24.dp)
                .domreiSurface(
                    shape = shapes.control,
                    backgroundColor = trackBgState,
                    borderColor = trackBorderState,
                )
                .padding(4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { translationX = thumbOffsetDpState.value.toPx() }
                    .clip(shapes.badge)
                    .drawBehind { drawRect(thumbColorState.value) },
            )
        }
    }
}

/** Clickable switch row containing a title, optional description, and [DomreiSwitch]. */
@Composable
fun DomreiSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    framed: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes

    val containerModifier = if (framed) {
        Modifier
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) {
                toggleableState = ToggleableState(checked)
            }
            .domreiPressClickable(
                enabled = enabled,
                pressScale = 0.985f,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .clip(shapes.control)
            .background(colors.surfaceCard)
            .border(1.dp, colors.borderDefault, shapes.control)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    } else {
        Modifier
            .heightIn(min = 42.dp)
            .semantics(mergeDescendants = true) {
                toggleableState = ToggleableState(checked)
            }
            .domreiPressClickable(
                enabled = enabled,
                pressScale = 0.99f,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .clip(shapes.control)
            .padding(vertical = 2.dp)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(containerModifier),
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
            minTouchTarget = 0.dp,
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
            .domreiSurface(
                shape = shapes.control,
                backgroundColor = androidx.compose.runtime.rememberUpdatedState(
                    if (enabled) colors.surfaceCard else colors.surfaceControlDisabled,
                ),
                borderColor = androidx.compose.runtime.rememberUpdatedState(
                    if (enabled) colors.borderDefault else colors.borderSubtle,
                ),
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = index == selectedIndex
            val bgState = animateColorAsState(
                targetValue = if (isSelected) colors.surfaceCardSelected else colors.surfaceCard.copy(alpha = 0f),
                animationSpec = tween(200),
                label = "domreiSegmentBg_$index",
            )
            val borderState = animateColorAsState(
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
                    .heightIn(min = 40.dp)
                    .semantics { selected = isSelected }
                    .domreiPressClickable(
                        enabled = enabled,
                        pressScale = 0.96f,
                        role = Role.Tab,
                        onClick = { onSelect(index) },
                    )
                    .domreiSurface(
                        shape = shapes.badge,
                        backgroundColor = bgState,
                        borderColor = borderState,
                    )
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
