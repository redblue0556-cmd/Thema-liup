package com.example.domain.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class AnimeBackdropScene(
    val displayName: String,
    val subtitle: String,
    val primaryHex: Color,
    val secondaryHex: Color,
    val horizonHex: Color,
    val accentHex: Color
) {
    ANIME_WALLPAPER(
        displayName = "Anime Sky",
        subtitle = "Featured illustration wallpaper",
        primaryHex = Color(0xFF9EB4CA),
        secondaryHex = Color(0xFF4F647A),
        horizonHex = Color(0xFF1F2B3A),
        accentHex = Color(0xFFA8E6FF)
    ),
    MOONLIT_SAKURA(
        displayName = "Moonlit Sakura",
        subtitle = "Silver crescent & misty peaks",
        primaryHex = Color(0xFF070A12),
        secondaryHex = Color(0xFF10192B),
        horizonHex = Color(0xFF1E3250),
        accentHex = Color(0xFF7CE8FF)
    ),
    TWILIGHT_SHRINE(
        displayName = "Twilight Shrine",
        subtitle = "Indigo dusk & sakura haze",
        primaryHex = Color(0xFF090D1C),
        secondaryHex = Color(0xFF1D1E42),
        horizonHex = Color(0xFF4A254B),
        accentHex = Color(0xFFFF9EC7)
    ),
    CYBER_SHIBUYA(
        displayName = "Cyber Shibuya",
        subtitle = "Midnight neon & glass",
        primaryHex = Color(0xFF080814),
        secondaryHex = Color(0xFF161336),
        horizonHex = Color(0xFF2B1C54),
        accentHex = Color(0xFF64DFDF)
    ),
    ASTRAL_ABYSS(
        displayName = "Astral Abyss",
        subtitle = "Pure monochrome starlight",
        primaryHex = Color(0xFF05070B),
        secondaryHex = Color(0xFF0E131D),
        horizonHex = Color(0xFF1B2333),
        accentHex = Color(0xFFE2E8F0)
    )
}

enum class IconStyleMode(
    val displayName: String,
    val description: String
) {
    LIQUID_GLASS_3D("Clear Bubble Glass", "Transparent water-bubble glass with white glyph"),
    MONOCHROME_FROST("Monochrome Frost", "High-contrast silver icons in clear glass"),
    MONOCHROME_NOIR("Noir Ink", "Stealth dark monochrome silhouettes"),
    TINTED_GLASS("Tinted Glass", "Scene-accented chromatic glass tint"),
    ORIGINAL("Native Original", "Full-color icons with crystal framing")
}

enum class WallpaperTarget(val displayName: String) {
    HOME_ONLY("Home Screen"),
    LOCK_ONLY("Lock Screen"),
    BOTH("Home & Lock")
}

@Immutable
data class LauncherPreferences(
    val backdropScene: AnimeBackdropScene = AnimeBackdropScene.ANIME_WALLPAPER,
    val iconStyleMode: IconStyleMode = IconStyleMode.LIQUID_GLASS_3D,
    val glassBlurDp: Float = 14f,
    val refractionIntensity: Float = 0.88f,
    val pinnedComponentKeys: List<String> = emptyList(),
    val placedHomeKeys: List<String> = emptyList(),
    val layoutLocked: Boolean = true,
    val use24HourClock: Boolean = true,
    val showAmbientCard: Boolean = true,
    val showTelemetryPill: Boolean = true,
    val animateShaders: Boolean = false
)
