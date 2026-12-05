package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GaRunnerDarkColorScheme = darkColorScheme(
    primary = NeonVolt,
    onPrimary = OnNeonDark,
    primaryContainer = NeonVoltContainer,
    onPrimaryContainer = NeonVolt,
    secondary = CyberMint,
    onSecondary = OnNeonDark,
    secondaryContainer = CyberMintContainer,
    onSecondaryContainer = CyberMint,
    tertiary = AmberFlame,
    onTertiary = OnNeonDark,
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = AmberFlame,
    error = CrimsonStop,
    onError = InkWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonStop,
    background = ObsidianVoid,
    onBackground = InkWhite,
    surface = CarbonSurface,
    onSurface = InkWhite,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = ElevatedCard,
    surfaceContainerHigh = ElevatedCardHigh,
    outline = SurfaceStroke,
    outlineVariant = SurfaceStroke
)

private val GaRunnerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun GaRunnerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GaRunnerDarkColorScheme,
        typography = GaRunnerTypography,
        shapes = GaRunnerShapes,
        content = content
    )
}
