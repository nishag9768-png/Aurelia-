package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AureliaDarkColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = ObsidianCanvas,
    primaryContainer = ChampagneMuted,
    onPrimaryContainer = ChampagneBright,
    secondary = WarmStone,
    onSecondary = ObsidianCanvas,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = AlabasterInk,
    tertiary = SageVerified,
    onTertiary = ObsidianCanvas,
    background = ObsidianCanvas,
    onBackground = AlabasterInk,
    surface = VelvetSurface,
    onSurface = AlabasterInk,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = WarmStone,
    outline = CharcoalBorder,
    outlineVariant = CharcoalBorder.copy(alpha = 0.55f),
    error = TerracottaRose,
    onError = AlabasterInk
)

private val AureliaLightColorScheme = lightColorScheme(
    primary = AntiqueGold,
    onPrimary = PurePorcelain,
    primaryContainer = AntiqueGoldTint,
    onPrimaryContainer = ObsidianInk,
    secondary = GraphiteText,
    onSecondary = PurePorcelain,
    secondaryContainer = SoftTravertine,
    onSecondaryContainer = ObsidianInk,
    tertiary = SageVerified,
    onTertiary = PurePorcelain,
    background = IvoryCanvas,
    onBackground = ObsidianInk,
    surface = PurePorcelain,
    onSurface = ObsidianInk,
    surfaceVariant = SoftTravertine,
    onSurfaceVariant = GraphiteText,
    outline = LightHairline,
    outlineVariant = LightHairline.copy(alpha = 0.6f),
    error = TerracottaRose,
    onError = PurePorcelain
)

val AureliaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AureliaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) AureliaDarkColorScheme else AureliaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AureliaTypography,
        shapes = AureliaShapes,
        content = content
    )
}
