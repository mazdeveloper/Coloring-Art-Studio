package com.aistudio.mazcoloringworld.kxmpzq.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MazLightColorScheme = lightColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = SkyBlueLight,
    onPrimaryContainer = DeepInk,
    secondary = SunnyYellow,
    onSecondary = DeepInk,
    secondaryContainer = SunnyYellowLight,
    onSecondaryContainer = DeepInk,
    tertiary = CoralPink,
    onTertiary = Color.White,
    tertiaryContainer = CoralPinkLight,
    onTertiaryContainer = DeepInk,
    background = CreamBackground,
    onBackground = DeepInk,
    surface = SoftPaperSurface,
    onSurface = DeepInk,
    surfaceVariant = WarmSandContainer,
    onSurfaceVariant = MutedSlate,
    outline = SoftOutline,
    error = DangerRed,
    onError = Color.White
)

val MazShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun MazColoringWorldTheme(
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MazLightColorScheme,
        typography = appTypography(isArabic),
        shapes = MazShapes,
        content = content
    )
}
