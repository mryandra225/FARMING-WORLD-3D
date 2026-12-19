package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FarmLightColorScheme = lightColorScheme(
    primary = MeadowGreen,
    onPrimary = Color.White,
    primaryContainer = SproutTint,
    onPrimaryContainer = MeadowGreenDark,
    secondary = HarvestGold,
    onSecondary = InkDark,
    secondaryContainer = HarvestGoldLight,
    onSecondaryContainer = SoilDark,
    tertiary = SkyWater,
    onTertiary = Color.White,
    tertiaryContainer = SkyWaterSoft,
    onTertiaryContainer = InkDark,
    background = ParchmentSurface,
    onBackground = InkDark,
    surface = ParchmentCard,
    onSurface = InkDark,
    surfaceVariant = ParchmentMuted,
    onSurfaceVariant = InkMuted,
    outline = DividerWarm,
    error = DangerRed,
    onError = Color.White
)

private val FarmShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FarmingWorldTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FarmLightColorScheme,
        typography = FarmTypography,
        shapes = FarmShapes,
        content = content
    )
}
