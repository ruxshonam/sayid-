package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MagicStudioColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = TextPrimary,
    primaryContainer = DeepPurple,
    onPrimaryContainer = TextPrimary,
    secondary = CyberBlue,
    onSecondary = TextPrimary,
    secondaryContainer = ColorTokens.CyberBlueContainer,
    onSecondaryContainer = NeonCyan,
    tertiary = NeonCyan,
    onTertiary = StudioVoidBlack,
    background = StudioVoidBlack,
    onBackground = TextPrimary,
    surface = StudioDeepObsidian,
    onSurface = TextPrimary,
    surfaceVariant = StudioCardElevated,
    onSurfaceVariant = TextSecondary,
    outline = StudioBorderGlow,
    error = StatusError,
    onError = TextPrimary
)

private object ColorTokens {
    val CyberBlueContainer = androidx.compose.ui.graphics.Color(0xFF14244B)
}

val StudioShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MagicAiStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MagicStudioColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
