package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PkTvDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = Color(0xFFFFDAD9),
    secondary = AmberGold,
    onSecondary = Color(0xFF1F1600),
    secondaryContainer = AmberContainer,
    onSecondaryContainer = Color(0xFFFFE5A0),
    tertiary = ElectricCyan,
    onTertiary = Color(0xFF001F28),
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = Color(0xFFB3EEFF),
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = Color(0xFF1F2436),
    surfaceContainerHighest = Color(0xFF282F45),
    outline = ObsidianCardBorder,
    outlineVariant = Color(0xFF1E2333),
    error = ErrorRed,
    onError = Color(0xFF370B13),
)

private val PkTvShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PkTvTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = PkTvDarkColorScheme,
        typography = PkTvTypography,
        shapes = PkTvShapes,
        content = content,
    )
}
