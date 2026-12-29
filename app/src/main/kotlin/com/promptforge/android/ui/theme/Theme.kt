package com.promptforge.android.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.promptforge.android.domain.ThemePreset
import com.promptforge.android.domain.TooltipMode

val LocalPromptForgePalette = staticCompositionLocalOf {
    paletteForPreset(ThemePreset.PURPLE_GLASS, glassBlurEnabled = true)
}

val LocalTooltipMode = staticCompositionLocalOf {
    TooltipMode.BEGINNER
}

@Composable
fun PromptForgeTheme(
    themePreset: ThemePreset = ThemePreset.PURPLE_GLASS,
    glassBlurEnabled: Boolean = true,
    tooltipMode: TooltipMode = TooltipMode.BEGINNER,
    content: @Composable () -> Unit,
) {
    val palette = remember(themePreset, glassBlurEnabled) {
        paletteForPreset(themePreset, glassBlurEnabled)
    }

    val colorScheme = remember(palette) {
        darkColorScheme(
            primary = palette.electricViolet,
            onPrimary = palette.darkOnPrimary,
            primaryContainer = palette.grapeHover,
            onPrimaryContainer = palette.darkOnSurface,
            secondary = palette.mintStatus,
            background = palette.darkBackground,
            onBackground = palette.darkOnSurface,
            surface = palette.darkSurface,
            onSurface = palette.darkOnSurface,
            surfaceVariant = palette.darkSurfaceContainer,
            onSurfaceVariant = palette.darkOnSurfaceVariant,
            outline = palette.darkOutline,
            outlineVariant = palette.darkOutlineVariant,
            error = palette.darkError,
            errorContainer = palette.darkErrorContainer,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
    }

    CompositionLocalProvider(
        LocalPromptForgePalette provides palette,
        LocalTooltipMode provides tooltipMode,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PromptForgeTypography,
            content = content,
        )
    }
}
