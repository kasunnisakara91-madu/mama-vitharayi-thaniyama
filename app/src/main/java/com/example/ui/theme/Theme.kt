package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NinjaDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = CyberObsidian,
    primaryContainer = Color(0xFF0A3D3B),
    onPrimaryContainer = NeonCyan,
    secondary = ElectricPurple,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF2D1647),
    onSecondaryContainer = ElectricPurpleBright,
    tertiary = CyberBlue,
    onTertiary = TextPrimary,
    tertiaryContainer = Color(0xFF132C5C),
    onTertiaryContainer = Color(0xFFB3D1FF),
    background = CyberObsidian,
    onBackground = TextPrimary,
    surface = CyberDeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = CyberSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CyberObsidian,
    surfaceContainerLow = CyberDeepNavy,
    surfaceContainer = CyberSurface,
    surfaceContainerHigh = CyberSurfaceHigh,
    outline = CyberBorder,
    outlineVariant = Color(0xFF1C274A),
    error = StatusError,
    onError = TextPrimary
)

private val NinjaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NinjaXMdTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NinjaDarkColorScheme,
        typography = NinjaTypography,
        shapes = NinjaShapes,
        content = content
    )
}
