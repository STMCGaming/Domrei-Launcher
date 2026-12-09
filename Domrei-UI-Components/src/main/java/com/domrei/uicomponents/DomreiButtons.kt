package com.domrei.uicomponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Visual variants aligned with Domrei Launcher's dialog and panel buttons. */
enum class DomreiButtonVariant {
    PRIMARY,
    SECONDARY,
    SUBTLE,
    DANGER,
}

/** Semantic tones for [DomreiBadge]. */
enum class DomreiBadgeTone {
    NEUTRAL,
    ACCENT,
    SUCCESS,
    ERROR,
}

@Immutable
private data class DomreiToneStyle(
    val background: Color,
    val border: Color,
    val foreground: Color,
)

private fun resolveButtonStyle(
    variant: DomreiButtonVariant,
    enabled: Boolean,
    colors: DomreiUiColors,
): DomreiToneStyle {
    if (!enabled) {
        return DomreiToneStyle(
            background = colors.surfaceControlDisabled,
            border = colors.borderSubtle,
            foreground = colors.textActionDisabled,
        )
    }
    return when (variant) {
        DomreiButtonVariant.PRIMARY -> DomreiToneStyle(
            background = colors.surfaceControlSelected,
            border = colors.borderSelected,
            foreground = colors.accent,
        )
        DomreiButtonVariant.SECONDARY -> DomreiToneStyle(
            background = colors.surfaceControl,
            border = colors.borderControlStrong,
            foreground = colors.textPrimary,
        )
        DomreiButtonVariant.SUBTLE -> DomreiToneStyle(
            background = colors.surfaceControlSubtle,
            border = colors.borderControl,
            foreground = colors.textMuted,
        )
        DomreiButtonVariant.DANGER -> DomreiToneStyle(
            background = colors.errorContainer,
            border = colors.errorBorder,
            foreground = colors.errorText,
        )
    }
}

private fun resolveBadgeStyle(
    tone: DomreiBadgeTone,
    colors: DomreiUiColors,
): DomreiToneStyle = when (tone) {
    DomreiBadgeTone.NEUTRAL -> DomreiToneStyle(
        background = colors.surfaceBadge,
        border = colors.borderControl,
        foreground = colors.textSecondary,
    )
    DomreiBadgeTone.ACCENT -> DomreiToneStyle(
        background = colors.accentContainer,
        border = colors.accentBorder,
        foreground = colors.accent,
    )
    DomreiBadgeTone.SUCCESS -> DomreiToneStyle(
        background = colors.successContainer,
        border = colors.successBorder,
        foreground = colors.success,
    )
    DomreiBadgeTone.ERROR -> DomreiToneStyle(
        background = colors.errorContainer,
        border = colors.errorBorder,
        foreground = colors.errorText,
    )
}

/**
 * Boxy button with lightly rounded corners (`6.dp` radius by default), styled identically to
 * Domrei Launcher's frosted glass panel and dialog buttons.
 */
@Composable
fun DomreiButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: DomreiButtonVariant = DomreiButtonVariant.SECONDARY,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    fontSize: TextUnit = 13.sp,
    contentSpacing: Dp = 8.dp,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes
    val style = resolveButtonStyle(variant = variant, enabled = enabled, colors = colors)

    val bgColorState = animateColorAsState(style.background, tween(160), label = "domreiBtnBg")
    val borderColorState = animateColorAsState(style.border, tween(160), label = "domreiBtnBorder")
    val fgColor by animateColorAsState(style.foreground, tween(160), label = "domreiBtnFg")

    CompositionLocalProvider(LocalContentColor provides fgColor) {
        Row(
            modifier = modifier
                .heightIn(min = 38.dp)
                .domreiPressClickable(
                    enabled = enabled,
                    pressScale = 0.94f,
                    role = Role.Button,
                    onClick = onClick,
                )
                .domreiSurface(
                    shape = shapes.control,
                    backgroundColor = bgColorState,
                    borderColor = borderColorState,
                )
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(contentSpacing, Alignment.CenterHorizontally),
        ) {
            if (leadingContent != null) {
                leadingContent()
            }
            Text(
                text = text,
                color = fgColor,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = fontSize,
                    fontWeight = when (variant) {
                        DomreiButtonVariant.PRIMARY, DomreiButtonVariant.DANGER -> FontWeight.Bold
                        DomreiButtonVariant.SECONDARY -> FontWeight.SemiBold
                        DomreiButtonVariant.SUBTLE -> FontWeight.Medium
                    },
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

/** Compact square action button with lightly rounded corners (`6.dp` radius by default). */
@Composable
fun DomreiIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: DomreiButtonVariant = DomreiButtonVariant.SECONDARY,
    enabled: Boolean = true,
    size: Dp = 36.dp,
    minTouchTarget: Dp = 48.dp,
    icon: @Composable () -> Unit,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes
    val style = resolveButtonStyle(variant = variant, enabled = enabled, colors = colors)

    val bgColorState = animateColorAsState(style.background, tween(160), label = "domreiIconBtnBg")
    val borderColorState = animateColorAsState(style.border, tween(160), label = "domreiIconBtnBorder")
    val fgColor by animateColorAsState(style.foreground, tween(160), label = "domreiIconBtnFg")

    CompositionLocalProvider(LocalContentColor provides fgColor) {
        Box(
            modifier = modifier
                .sizeIn(
                    minWidth = minTouchTarget.coerceAtLeast(size),
                    minHeight = minTouchTarget.coerceAtLeast(size),
                )
                .domreiPressClickable(
                    enabled = enabled,
                    pressScale = 0.94f,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(size)
                    .domreiSurface(
                        shape = shapes.control,
                        backgroundColor = bgColorState,
                        borderColor = borderColorState,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
        }
    }
}

/** Compact square-rounded tag badge (`4.dp` radius by default). */
@Composable
fun DomreiBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: DomreiBadgeTone = DomreiBadgeTone.NEUTRAL,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes
    val style = resolveBadgeStyle(tone = tone, colors = colors)

    CompositionLocalProvider(LocalContentColor provides style.foreground) {
        Row(
            modifier = modifier
                .clip(shapes.badge)
                .background(style.background)
                .border(1.dp, style.border, shapes.badge)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        ) {
            if (leadingContent != null) {
                leadingContent()
            }
            Text(
                text = text,
                color = style.foreground,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Selectable square-rounded chip (`6.dp` radius by default), aligned with launcher selection pills. */
@Composable
fun DomreiChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = DomreiUiTheme.colors
    val shapes = DomreiUiTheme.shapes
    val targetBg = when {
        !enabled -> colors.surfaceControlDisabled
        selected -> colors.surfaceCardSelected
        else -> colors.surfaceControl
    }
    val targetBorder = when {
        !enabled -> colors.borderSubtle
        selected -> colors.borderSelected
        else -> colors.borderControl
    }
    val targetText = when {
        !enabled -> colors.textActionDisabled
        selected -> colors.accent
        else -> colors.textSecondary
    }

    val bgColorState = animateColorAsState(targetBg, tween(180), label = "domreiChipBg")
    val borderColorState = animateColorAsState(targetBorder, tween(180), label = "domreiChipBorder")
    val textColor by animateColorAsState(targetText, tween(180), label = "domreiChipText")

    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .semantics { this.selected = selected }
            .domreiPressClickable(
                enabled = enabled,
                pressScale = 0.96f,
                role = Role.Button,
                onClick = onClick,
            )
            .domreiSurface(
                shape = shapes.control,
                backgroundColor = bgColorState,
                borderColor = borderColorState,
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
