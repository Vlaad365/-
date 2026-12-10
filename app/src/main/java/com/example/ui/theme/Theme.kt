package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HealthLightColorScheme = lightColorScheme(
    primary = MintPrimary,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = OnMintContainer,
    secondary = CoralSecondary,
    onSecondary = Color.White,
    secondaryContainer = CoralContainer,
    onSecondaryContainer = OnCoralContainer,
    tertiary = LavenderTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LavenderContainer,
    onTertiaryContainer = OnLavenderContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val HealthDarkColorScheme = darkColorScheme(
    primary = MintVibrant,
    onPrimary = OnMintContainer,
    primaryContainer = MintDark,
    onPrimaryContainer = MintContainer,
    secondary = CoralVibrant,
    onSecondary = OnCoralContainer,
    secondaryContainer = Color(0xFF7F1D1D),
    onSecondaryContainer = CoralContainer,
    tertiary = Color(0xFF818CF8),
    onTertiary = OnLavenderContainer,
    tertiaryContainer = Color(0xFF312E81),
    onTertiaryContainer = LavenderContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkSurfaceVariant
)

val HealthShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun HealthAppTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    // User selected "Современный светлый с мятно-коралловыми акцентами"; default to light, allow explicit dark toggle if desired.
    val colorScheme = if (darkTheme) HealthDarkColorScheme else HealthLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HealthTypography,
        shapes = HealthShapes,
        content = content
    )
}
