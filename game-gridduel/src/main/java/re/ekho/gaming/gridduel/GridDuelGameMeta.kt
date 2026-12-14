package re.ekho.gaming.gridduel

import re.ekho.gaming.core.hub.EkHoGameDefinition

object GridDuelGameMeta {
    val definition = EkHoGameDefinition(
        id = "gridduel",
        title = "GridDuel",
        tagline = "Morpion 1J IA & 2J • 120 défis",
        description = "Dans l'Arène des Oracles, affrontez 12 Stratèges d'Élite et 12 Grands Maîtres Boss en duels de Morpion tactique sur grilles 3×3 et 4×4, ou défiez un ami en local.",
        category = "Morpion",
        versionLabel = "v1.0.0",
        levelCount = 120,
        maxStars = 360,
        badgeCount = 28,
        accentPrimaryHex = 0xFFF5C451L,
        accentSecondaryHex = 0xFF38BDF8L,
        isNew = false
    )
}
