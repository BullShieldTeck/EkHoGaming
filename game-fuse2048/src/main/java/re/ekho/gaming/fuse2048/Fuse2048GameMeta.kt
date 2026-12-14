package re.ekho.gaming.fuse2048

import re.ekho.gaming.core.hub.EkHoGameDefinition

object Fuse2048GameMeta {
    val definition = EkHoGameDefinition(
        id = "fuse2048",
        title = "Fuse2048",
        tagline = "Type 2048 • 120 niveaux & Boss",
        description = "Dans la Forge des Alchimistes, chaque fusion transforme des cristaux bruts (2 → 4 → 8 → ... → 2048) en reliques mythiques. Parcourez 12 Ateliers pour forger la Pierre Éternelle et vaincre les 12 Golems de Métal.",
        category = "Fusion",
        versionLabel = "v1.0.0",
        levelCount = 120,
        maxStars = 360,
        badgeCount = 28,
        accentPrimaryHex = 0xFFFF6D00L,
        accentSecondaryHex = 0xFFFFD000L,
        isNew = false
    )
}
