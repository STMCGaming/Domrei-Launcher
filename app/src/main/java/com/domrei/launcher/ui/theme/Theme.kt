package com.domrei.launcher.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.domrei.uicomponents.DomreiUiColors
import com.domrei.uicomponents.DomreiUiTheme

private val DarkColorScheme = darkColorScheme(
    primary = LauncherColorTokens.DefaultAccent,
    secondary = LauncherColorTokens.DefaultAccentSecondary,
    tertiary = LauncherColorTokens.SkyIceSoft,
    background = LauncherColorTokens.Background.SkyStop0,
    surface = LauncherColorTokens.DarkInk,
    onPrimary = LauncherColorTokens.DarkInk,
    onBackground = LauncherColorTokens.White,
    onSurface = LauncherColorTokens.White,
    error = LauncherColorTokens.Error,
)

private val LightColorScheme = lightColorScheme(
    primary = LauncherColorTokens.DefaultAccentSecondary,
    secondary = LauncherColorTokens.SkySlateMuted,
    tertiary = LauncherColorTokens.NightSkySurface,
    background = LauncherColorTokens.Background.SkyStop0,
    surface = LauncherColorTokens.DarkInk,
    onPrimary = LauncherColorTokens.DarkInk,
    onBackground = LauncherColorTokens.White,
    onSurface = LauncherColorTokens.White,
    error = LauncherColorTokens.ErrorStrong,
)

@Composable
fun DomreiLauncherTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    accentColor: Color = LauncherColorTokens.DefaultAccent,
    content: @Composable () -> Unit,
) {
    val launcherColors = remember(accentColor) {
        createLauncherColors(accentColor)
    }

    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val colorScheme = remember(baseScheme, launcherColors) {
        baseScheme.copy(
            primary = launcherColors.accent,
            onPrimary = launcherColors.onAccent,
            secondary = launcherColors.accentSecondary,
            error = launcherColors.error,
        )
    }

    val domreiUiColors = remember(launcherColors) {
        DomreiUiColors(
            accent = launcherColors.accent,
            accentSecondary = launcherColors.accentSecondary,
            onAccent = launcherColors.onAccent,
            accentContainer = launcherColors.accentContainer,
            accentBorder = launcherColors.accentBorder,
            accentBorderStrong = launcherColors.accentBorderStrong,
            textPrimary = launcherColors.textPrimary,
            textSecondary = launcherColors.textSecondary,
            textMuted = launcherColors.textMuted,
            textSubtle = launcherColors.textSubtle,
            textDim = launcherColors.textDim,
            textDisabled = launcherColors.textDisabled,
            textActionDisabled = launcherColors.textActionDisabled,
            surfaceCard = launcherColors.surfaceCard,
            surfaceCardSelected = launcherColors.surfaceCardSelected,
            surfaceControl = launcherColors.surfaceButton,
            surfaceControlSubtle = launcherColors.surfaceButtonSubtle,
            surfaceControlSelected = launcherColors.surfaceButtonSelected,
            surfaceControlDisabled = launcherColors.surfaceButtonDisabled,
            surfaceInput = launcherColors.surfaceInput,
            surfaceInputFocused = launcherColors.surfaceInputFocused,
            surfaceBadge = launcherColors.surfaceBadge,
            borderDefault = launcherColors.borderDefault,
            borderSubtle = launcherColors.borderSubtle,
            borderControl = launcherColors.borderButton,
            borderControlStrong = launcherColors.borderButtonStrong,
            borderModal = launcherColors.borderModal,
            borderSelected = launcherColors.borderSelectedCard,
            divider = launcherColors.divider,
            dividerEdge = launcherColors.railDividerTop,
            dividerCenter = launcherColors.railDividerMid,
            success = launcherColors.success,
            successContainer = launcherColors.success.copy(alpha = 0.16f),
            successBorder = launcherColors.success.copy(alpha = 0.45f),
            error = launcherColors.error,
            errorText = launcherColors.errorText,
            errorContainer = launcherColors.errorContainer,
            errorBorder = launcherColors.errorBorder,
        )
    }

    CompositionLocalProvider(LocalLauncherColors provides launcherColors) {
        DomreiUiTheme(colors = domreiUiColors) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = Typography,
                content = content,
            )
        }
    }
}
