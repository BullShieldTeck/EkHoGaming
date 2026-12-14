package re.ekho.gaming.starvanguard

import re.ekho.gaming.core.hub.EkHoGameDefinition

object StarVanguardGameMeta {
    val definition = EkHoGameDefinition(
        id = "starvanguard",
        title = "StarVanguard",
        tagline = "Space Shooter • 120 niveaux & Boss",
        description = "Aux confins de la Nébuleuse d'Émeraude, les escadrilles mécaniques des Drones du Vide fondent sur la station EkHo. Aux commandes du chasseur StarVanguard, repoussez 12 escadrilles et détruisez leurs 12 Vaisseaux-Mères Boss.",
        category = "Tir Spatial",
        versionLabel = "v1.0.0",
        levelCount = 120,
        maxStars = 360,
        badgeCount = 28,
        accentPrimaryHex = 0xFFA78BFAL,
        accentSecondaryHex = 0xFF38BDF8L,
        isNew = false
    )
}
