package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalPulsePalette = staticCompositionLocalOf { SereneIvoryPalette }

val PulseDevShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PulseDevTheme(
    themeMode: AppThemeMode = AppThemeMode.SERENE_IVORY,
    content: @Composable () -> Unit
) {
    val palette = when (themeMode) {
        AppThemeMode.SERENE_IVORY -> SereneIvoryPalette
        AppThemeMode.WHITE_GREY -> WhiteGreyPalette
        AppThemeMode.DEEP_DARK -> DeepDarkPalette
        AppThemeMode.OBSIDIAN_CYBER -> ObsidianCyberPalette
        AppThemeMode.ROYAL_VELVET -> RoyalVelvetPalette
        AppThemeMode.AURORA_EMBER -> AuroraEmberPalette
        AppThemeMode.EMERALD_MATRIX -> EmeraldMatrixPalette
        AppThemeMode.COSMIC_NEON -> CosmicNeonPalette
        AppThemeMode.FIREBLAZE -> FireblazePalette
        AppThemeMode.LIGHT_DAY -> LightDayPalette
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.secondary,
            onSecondary = palette.onPrimary,
            tertiary = palette.tertiary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairlineBorder,
            outlineVariant = palette.hairlineBorder,
            error = palette.danger
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.secondary,
            onSecondary = palette.onPrimary,
            tertiary = palette.tertiary,
            background = palette.background,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.hairlineBorder,
            outlineVariant = palette.hairlineBorder,
            error = palette.danger
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    CompositionLocalProvider(LocalPulsePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PulseDevTypography,
            shapes = PulseDevShapes,
            content = content
        )
    }
}
