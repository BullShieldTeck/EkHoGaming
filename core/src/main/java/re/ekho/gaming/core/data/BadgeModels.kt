package re.ekho.gaming.core.data

import androidx.compose.ui.graphics.Color

enum class BadgeTier(val label: String, val borderColor: Color) {
    BRONZE("Bronze", Color(0xFFCD7F32)),
    SILVER("Argent", Color(0xFFE2E8F0)),
    GOLD("Or", Color(0xFFFFD166)),
    PRISM("Prisme", Color(0xFF00F0FF))
}

enum class BadgeIconKind {
    SHARD_IMPACT,
    TARGET_CROSSHAIR,
    HAMMER_BLAST,
    FLAME_CHEVRON,
    LIGHTNING_TWIN,
    ROYAL_CROWN,
    COMBO_ORBIT,
    CROSSED_BLADES,
    STAR_TRIAD,
    PRISM_DIAMOND,
    INFINITY_CORE,
    ARCHITECT_PRISM,
    NOVA_BURST,
    CHAPTER_GATE,
    GALAXY_MEDAL,
    SOLAR_HALO,
    TITAN_SHIELD,
    CAPSULE_CORE,
    CRYSTAL_HEX,
    CENTURY_CREST,
    APOTHEOSIS_CROWN,
    STAR_CONSTELLATION,
    PRISM_ECLIPSE,
    DUAL_HALBERDS,
    PALETTE_PRISM,
    THEME_CROWN,
    SPECTRAL_SEAL,
    ETERNAL_PRISM
}

data class BadgeInfo(
    val id: String,
    val title: String,
    val description: String,
    val tier: BadgeTier,
    val iconKind: BadgeIconKind
)
