package com.domrei.uicomponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Square-with-lightly-rounded-corner container card matching Domrei Launcher's translucent Settings
 * and list card styling (`surfaceCard`/`surfaceCardSelected` and `borderDefault`/`borderSelected`).
 */
@Composable
fun DomreiCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes
    val bgColorState = animateColorAsState(
        targetValue = if (selected) colors.surfaceCardSelected else colors.surfaceCard,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "domreiCardBg",
    )
    val borderColorState = animateColorAsState(
        targetValue = if (selected) colors.borderSelected else colors.borderDefault,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "domreiCardBorder",
    )

    val clickableModifier = if (onClick != null) {
        Modifier.domreiPressClickable(pressScale = 0.98f, onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .then(clickableModifier)
            .domreiSurface(
                shape = shapes.container,
                backgroundColor = bgColorState,
                borderColor = borderColorState,
            )
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (title != null || subtitle != null) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (title != null) {
                    Text(
                        text = title,
                        color = if (selected) colors.accent else colors.textPrimary,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = colors.textSubtle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        content()
    }
}

/** Crisp 1dp gradient hairline divider matching the launcher's `PanelHeaderDivider`. */
@Composable
fun DomreiDivider(modifier: Modifier = Modifier) {
    val colors = DomreiUiTheme.colors
    val dividerBrush = remember(colors.dividerEdge, colors.dividerCenter) {
        Brush.horizontalGradient(
            0.0f to colors.dividerEdge,
            0.5f to colors.dividerCenter,
            1.0f to colors.dividerEdge,
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(dividerBrush),
    )
}
