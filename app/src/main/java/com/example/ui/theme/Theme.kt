package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CosmicColorScheme = darkColorScheme(
    primary = PlasmaCyan,
    onPrimary = VoidBlack,
    primaryContainer = Color(0xFF0E3A4C),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = StarlightViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2D1E5F),
    onSecondaryContainer = Color(0xFFDDD6FE),
    tertiary = SolarAmber,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = StarWhite,
    surface = DeepOrbit,
    onSurface = StarWhite,
    surfaceVariant = NebulaSurface,
    onSurfaceVariant = StarMuted,
    surfaceContainerHigh = NebulaSurfaceHigh,
    outline = NebulaOutline,
    error = NovaRose,
    onError = Color.White
)

val MimicShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MimicSpaceTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CosmicColorScheme,
        typography = MimicTypography,
        shapes = MimicShapes,
        content = content
    )
}
