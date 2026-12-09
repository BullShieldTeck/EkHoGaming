package re.ekho.gaming.pacnova.engine

import androidx.compose.ui.graphics.Color

enum class PowerUpType(
    val shortLabel: String,
    val title: String,
    val description: String,
    val badgeColor: Color,
    val isMalus: Boolean = false
) {
    TURBO_FLUX(
        shortLabel = "VITESSE",
        title = "Turbo Flux",
        description = "Accélère PacNova de 35% pendant 6 secondes.",
        badgeColor = Color(0xFF00F0FF)
    ),
    AEGIS_SHIELD(
        shortLabel = "BOUCLIER",
        title = "Bouclier Égide",
        description = "Absorbe une collision fatale avec un spectre sans perdre de vie.",
        badgeColor = Color(0xFF10B981)
    ),
    TIME_FREEZE(
        shortLabel = "STASE",
        title = "Stase Spectrale",
        description = "Fige tous les spectres sur place pendant 4,5 secondes.",
        badgeColor = Color(0xFF60A5FA)
    ),
    PELLET_MAGNET(
        shortLabel = "AIMANT",
        title = "Aimant d'Énergie",
        description = "Attire automatiquement les éclats adjacents pendant 7 secondes.",
        badgeColor = Color(0xFFFACC15)
    ),
    SCORE_DOUBLE(
        shortLabel = "x2",
        title = "Multiplicateur x2",
        description = "Double tous les points gagnés pendant 8 secondes.",
        badgeColor = Color(0xFFA855F7)
    ),
    NOVA_BOLT(
        shortLabel = "IMPACT",
        title = "Frappe Supernova",
        description = "Inflige 1 dégât direct à l'Archonte Boss et effraie les spectres.",
        badgeColor = Color(0xFFFF8C00)
    ),
    SHADOW_SURGE(
        shortLabel = "FRÉNÉSIE",
        title = "Frénésie Spectrale (Malus)",
        description = "Accélère brièvement les spectres de 25% pendant 4 secondes.",
        badgeColor = Color(0xFFFF1744),
        isMalus = true
    );

    companion object {
        val positiveCatalog: List<PowerUpType> = entries.filter { !it.isMalus }
    }
}
