package re.ekho.gaming.astrastack.engine

import androidx.compose.ui.graphics.Color

enum class PowerUpType(
    val label: String,
    val description: String,
    val badgeColor: Color,
    val isMalus: Boolean = false
) {
    LINE_LASER(
        label = "Rayon Éclair",
        description = "Vaporise instantanément les 2 lignes les plus encombrées.",
        badgeColor = Color(0xFF00F0FF)
    ),
    CHAIN_BOMB(
        label = "Bombe Chaîne",
        description = "Détonation 5×5 au bas de la matrice détruisant blindages et anomalies.",
        badgeColor = Color(0xFFA3E635)
    ),
    TIME_SLOW(
        label = "Ralenti Temporel",
        description = "Ralentit la chute des pièces de 45 % pendant 14 secondes.",
        badgeColor = Color(0xFF34D399)
    ),
    OVERFLOW_SHIELD(
        label = "Bouclier Matrice",
        description = "Ajoute un bouclier anti-saturation (+1 charge, max 3).",
        badgeColor = Color(0xFF00E5FF)
    ),
    MAGNET_SETTLE(
        label = "Aimant Pur",
        description = "Compacte la matrice et comble les vides isolés.",
        badgeColor = Color(0xFFA855F7)
    ),
    SCORE_DOUBLE(
        label = "Prisme x2",
        description = "Double les points et les dégâts aux Boss pendant 14 secondes.",
        badgeColor = Color(0xFFFFD166)
    ),
    CLEANSE_PULSE(
        label = "Vague Purifiante",
        description = "Élimine jusqu'à 6 blocs corrompus ou blindés aléatoires.",
        badgeColor = Color(0xFF2EC4B6)
    ),
    GHOST_LOCK(
        label = "Verrou d'Éther",
        description = "Double le temps d'ajustement au sol pendant 15 secondes.",
        badgeColor = Color(0xFF38BDF8)
    ),
    EMERGENCY_PURGE(
        label = "Purge Solaire",
        description = "Nettoie les 3 rangées supérieures occupées de la matrice.",
        badgeColor = Color(0xFF22E58A)
    ),
    GRAVITY_SURGE(
        label = "Gravité Accélérée",
        description = "Chute 2× plus rapide pendant 9s (+50 % de score).",
        badgeColor = Color(0xFFEF4444),
        isMalus = true
    ),
    BLIND_FOG(
        label = "Faille Sombre",
        description = "Masque la silhouette fantôme pendant 9s (+50 % de score).",
        badgeColor = Color(0xFFF43F5E),
        isMalus = true
    )
}
