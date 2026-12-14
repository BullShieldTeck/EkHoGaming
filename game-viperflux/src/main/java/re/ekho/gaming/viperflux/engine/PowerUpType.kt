package re.ekho.gaming.viperflux.engine

import androidx.compose.ui.graphics.Color

enum class PowerUpType(
    val title: String,
    val description: String,
    val badgeColor: Color,
    val isMalus: Boolean = false
) {
    SHIELD(
        title = "Bouclier Flux",
        description = "Absorbe une collision fatale contre un mur ou votre propre queue et vous stabilise.",
        badgeColor = Color(0xFF10B981)
    ),
    SLOW_FLUX(
        title = "Flux Ralenti",
        description = "Ralentit la vitesse de déplacement de ViperFlux pendant 7 secondes pour des virages chirurgicaux.",
        badgeColor = Color(0xFF38BDF8)
    ),
    MAGNET(
        title = "Aimant Solaire",
        description = "Attire automatiquement les noyaux d'énergie proches dans un rayon de 2 cases pendant 8 secondes.",
        badgeColor = Color(0xFFFACC15)
    ),
    DOUBLE_SCORE(
        title = "Double Score",
        description = "Multiplie par 2 tous les points gagnés (noyaux, combos et frappes Boss) pendant 9 secondes.",
        badgeColor = Color(0xFFA855F7)
    ),
    OVERLOAD(
        title = "Surcharge (Malus)",
        description = "Malus rouge : accélère brutalement la vitesse de ViperFlux pendant 6 secondes. À éviter !",
        badgeColor = Color(0xFFEF4444),
        isMalus = true
    )
}
