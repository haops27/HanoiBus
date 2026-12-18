package com.hanoibus.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val HanoiBusLightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceTint,
    onPrimaryContainer = PrimaryBlue,
    secondary = AccentBlue,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceTint,
    onSecondaryContainer = TextPrimary,
    background = BackgroundLight,
    onBackground = TextPrimary,
    surface = SurfaceWhite,
    onSurface = TextPrimary,
    surfaceVariant = BackgroundLight,
    onSurfaceVariant = TextSecondary,
    error = DangerRed,
    onError = Color.White,
    outline = BorderLight
)

@Composable
fun HanoiBusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HanoiBusLightColorScheme,
        typography = HanoiBusTypography,
        shapes = HanoiBusShapes,
        content = content
    )
}
