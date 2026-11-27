package com.glympse.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.glympse.data.local.AppColorTheme
import com.glympse.data.local.AppThemeMode

@Composable
fun GlympseTheme(
    themeMode: AppThemeMode = AppThemeMode.AUTO,
    colorTheme: AppColorTheme = AppColorTheme.ROYAL_SAPPHIRE,
    animateAmbientGlows: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themeMode) {
        AppThemeMode.AUTO -> systemDark
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }
    GlympseThemeState.isDarkMode = useDarkTheme
    GlympseThemeState.colorTheme = colorTheme
    GlympseThemeState.animateAmbientGlows = animateAmbientGlows
    val tokens = GlympseThemeState.palette

    val colorScheme = if (useDarkTheme) {
        darkColorScheme(
            primary = tokens.brandAccent,
            onPrimary = Color.White,
            primaryContainer = tokens.brandAccentSoft,
            onPrimaryContainer = tokens.inkPrimary,
            secondary = IncomeMint,
            onSecondary = tokens.inkPrimary,
            tertiary = TransferCyan,
            onTertiary = tokens.inkPrimary,
            background = tokens.heroDeepest,
            onBackground = tokens.inkPrimary,
            surface = tokens.sheetSurface,
            onSurface = tokens.inkPrimary,
            surfaceVariant = tokens.softCardBg,
            onSurfaceVariant = tokens.inkSecondary,
            outline = tokens.subtleHairline,
            outlineVariant = tokens.softPillBg,
            error = ExpenseCrimson,
            onError = tokens.inkPrimary
        )
    } else {
        lightColorScheme(
            primary = tokens.brandAccent,
            onPrimary = Color.White,
            primaryContainer = tokens.brandAccentSoft,
            onPrimaryContainer = tokens.inkPrimary,
            secondary = IncomeMint,
            onSecondary = Color.White,
            tertiary = TransferCyan,
            onTertiary = Color.White,
            background = tokens.heroDeepest,
            onBackground = tokens.inkPrimary,
            surface = tokens.sheetSurface,
            onSurface = tokens.inkPrimary,
            surfaceVariant = tokens.softCardBg,
            onSurfaceVariant = tokens.inkSecondary,
            outline = tokens.subtleHairline,
            outlineVariant = tokens.softPillBg,
            error = ExpenseCrimson,
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
