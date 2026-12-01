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
    TWILIGHT_SHRINE(
        displayName = "Twilight Shrine",
        subtitle = "Indigo dusk & drifting sakura",
        primaryHex = Color(0xFF090D1C),
        secondaryHex = Color(0xFF1D1E42),
        horizonHex = Color(0xFF4A254B),
        accentHex = Color(0xFFFF9EC7)
    ),
    MOONLIT_SAKURA(
        displayName = "Moonlit Sakura",
        subtitle = "Silver crescent & misty peaks",
        primaryHex = Color(0xFF070A12),
        secondaryHex = Color(0xFF10192B),
        horizonHex = Color(0xFF1E3250),
        accentHex = Color(0xFF7CE8FF)
    ),
    CYBER_SHIBUYA(
        displayName = "Cyber Shibuya",
        subtitle = "Midnight neon rain & glass",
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
    LIQUID_GLASS_3D("3D Liquid Glass", "Dark metallic gradient plate with white glyph & gloss"),
    MONOCHROME_FROST("Monochrome Frost", "High-contrast silver icons in frosted glass"),
    MONOCHROME_NOIR("Noir Ink", "Stealth dark monochrome silhouettes"),
    TINTED_GLASS("Tinted Glass", "Scene-accented chromatic glass tint"),
    ORIGINAL("Native Original", "Full-color icons with glass framing")
}

@Immutable
data class LauncherPreferences(
    val backdropScene: AnimeBackdropScene = AnimeBackdropScene.MOONLIT_SAKURA,
    val iconStyleMode: IconStyleMode = IconStyleMode.LIQUID_GLASS_3D,
    val glassBlurDp: Float = 14f,
    val refractionIntensity: Float = 0.78f,
    val pinnedComponentKeys: List<String> = emptyList(),
    val use24HourClock: Boolean = true,
    val showWeatherWidget: Boolean = true,
    val showTelemetryPill: Boolean = true,
    val animateShaders: Boolean = true,
    val weatherCityName: String = "Tokyo",
    val weatherLatitude: Double = 35.6762,
    val weatherLongitude: Double = 139.6503
)
