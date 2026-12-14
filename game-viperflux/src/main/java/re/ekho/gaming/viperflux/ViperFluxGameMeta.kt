package re.ekho.gaming.viperflux

import re.ekho.gaming.core.hub.EkHoGameDefinition
import re.ekho.gaming.core.ui.theme.GameThemes

object ViperFluxGameMeta {
    val defaultThemeId: String = GameThemes.SolarTempest.id

    val definition = EkHoGameDefinition(
        id = "viperflux",
        title = "ViperFlux",
        tagline = "Snake Arcade • 120 niveaux & Boss",
        description = "Dans les circuits lumineux de la Cité Solaire, le serpent cybernétique ViperFlux parcourt 12 Réseaux de Données pour absorber les noyaux d'énergie corrompus et neutraliser les 12 Pare-Feu Boss.",
        category = "Serpent",
        versionLabel = "v1.0.0",
        levelCount = 120,
        maxStars = 360,
        badgeCount = 28,
        accentPrimaryHex = 0xFFF59E0BL,
        accentSecondaryHex = 0xFF00F0FFL,
        isNew = false
    )
}
