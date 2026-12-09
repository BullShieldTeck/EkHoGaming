package re.ekho.gaming.pacnova

import re.ekho.gaming.core.hub.EkHoGameDefinition

object PacNovaGameMeta {
    val definition = EkHoGameDefinition(
        id = "pacnova",
        title = "PacNova",
        tagline = "Type Pac-Man • Labyrinthe & 120 niveaux Boss",
        description = "Parcourez 12 citadelles lumineuses, absorbez les éclats d'énergie, renversez la chasse grâce aux Orbes Supernova et vainquez 12 Archontes Spectres.",
        category = "Labyrinthe",
        versionLabel = "v1.0.0",
        levelCount = 120,
        maxStars = 360,
        badgeCount = 28,
        accentPrimaryHex = 0xFFFACC15L,
        accentSecondaryHex = 0xFFFF2E93L,
        isNew = false
    )
}
