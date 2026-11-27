package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.GlassFrostIntensity

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = IndigoPrimary,
    onPrimary = TextPure,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = IndigoBright,
    secondary = CyanHighlight,
    onSecondary = ObsidianCanvas,
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = TextPure,
    tertiary = RatingGold,
    onTertiary = ObsidianCanvas,
    background = ObsidianCanvas,
    onBackground = TextPure,
    surface = ObsidianSurface,
    onSurface = TextPure,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderDark,
    outlineVariant = GlassBorderWhite,
    error = RoseAlert,
    onError = TextPure
)

val LocalGlassFrostIntensity = staticCompositionLocalOf { GlassFrostIntensity.MEDIUM }

@Composable
fun VesperTheme(
    frostIntensity: GlassFrostIntensity = GlassFrostIntensity.MEDIUM,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalGlassFrostIntensity provides frostIntensity) {
        MaterialTheme(
            colorScheme = ObsidianDarkColorScheme,
            typography = VesperTypography,
            content = content
        )
    }
}
