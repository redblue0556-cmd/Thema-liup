package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LiquidGlassDarkScheme = darkColorScheme(
    primary = CyanAura,
    onPrimary = ObsidianVoid,
    primaryContainer = GlassSurfaceBase,
    onPrimaryContainer = FrostedWhite,
    secondary = SakuraPink,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianSurface,
    onSecondaryContainer = FrostedWhite,
    tertiary = VioletNebula,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = FrostedWhite,
    surface = ObsidianSurface,
    onSurface = FrostedWhite,
    surfaceVariant = GlassSurfaceBase,
    onSurfaceVariant = SilverMist,
    outline = GlassRimBright,
    outlineVariant = GlassRimShadow
)

val LiquidGlassShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun LiquidGlassTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LiquidGlassDarkScheme,
        typography = LiquidGlassTypography,
        shapes = LiquidGlassShapes,
        content = content
    )
}
