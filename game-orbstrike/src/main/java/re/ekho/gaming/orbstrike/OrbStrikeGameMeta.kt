package re.ekho.gaming.orbstrike

import re.ekho.gaming.core.hub.EkHoGameDefinition

object OrbStrikeGameMeta {
    val definition = EkHoGameDefinition(
        id = "orbstrike",
        title = "OrbStrike",
        tagline = "Bubble Shooter • 120 niveaux & Boss",
        description = "Sur l'Archipel des Lumières, des nuées d'Orbes Élémentaires dérivent vers les villages côtiers. Armé d'un canon de cristal, associez 3 orbes ou plus pour déclencher des chutes en cascade et briser les 12 Titans de Corail.",
        category = "Bulles",
        versionLabel = "v1.0.0",
        levelCount = 120,
        maxStars = 360,
        badgeCount = 28,
        accentPrimaryHex = 0xFF38BDF8L,
        accentSecondaryHex = 0xFFA855F7L,
        isNew = false
    )
}
