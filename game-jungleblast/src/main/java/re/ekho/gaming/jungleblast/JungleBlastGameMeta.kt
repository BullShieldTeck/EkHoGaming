package re.ekho.gaming.jungleblast

import re.ekho.gaming.core.hub.EkHoGameDefinition

object JungleBlastGameMeta {
    val definition = EkHoGameDefinition(
        id = "jungleblast",
        title = "JungleBlast",
        tagline = "Type Block Blast • Jungle & 120 niveaux Boss",
        description = "Placez vos blocs de bois et de jade sur la grille 8×8 de la canopée, complétez lignes et colonnes pour déclencher des combos explosifs, libérez les gemmes d'émeraude et vainquez les 12 Gardiens Totem.",
        category = "Puzzle",
        versionLabel = "v1.0.0",
        levelCount = 120,
        maxStars = 360,
        badgeCount = 28,
        accentPrimaryHex = 0xFF22C55EL,
        accentSecondaryHex = 0xFFF59E0BL,
        isNew = false
    )
}
