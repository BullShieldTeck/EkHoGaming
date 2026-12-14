package re.ekho.gaming.viperflux.data

import re.ekho.gaming.core.data.BadgeIconKind
import re.ekho.gaming.core.data.BadgeInfo
import re.ekho.gaming.core.data.BadgeTier
import re.ekho.gaming.core.ui.theme.GameThemes

data class GameBadge(
    val id: String,
    val title: String,
    val description: String,
    val tier: BadgeTier,
    val iconKind: BadgeIconKind,
    val progressText: (ViperFluxProgress, Int) -> String,
    val isUnlocked: (ViperFluxProgress, Int) -> Boolean
) {
    fun toBadgeInfo(): BadgeInfo = BadgeInfo(
        id = id,
        title = title,
        description = description,
        tier = tier,
        iconKind = iconKind
    )
}

object BadgeCatalog {
    val all: List<GameBadge> = listOf(
        GameBadge(
            id = "cores_50",
            title = "Première Charge",
            description = "Absorber 50 noyaux d'énergie au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SHARD_IMPACT,
            progressText = { p, _ -> "${p.totalCoresAbsorbed.coerceAtMost(50)} / 50" },
            isUnlocked = { p, _ -> p.totalCoresAbsorbed >= 50 }
        ),
        GameBadge(
            id = "cores_500",
            title = "Collecteur Solaire",
            description = "Absorber 500 noyaux d'énergie au total",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.TARGET_CROSSHAIR,
            progressText = { p, _ -> "${p.totalCoresAbsorbed.coerceAtMost(500)} / 500" },
            isUnlocked = { p, _ -> p.totalCoresAbsorbed >= 500 }
        ),
        GameBadge(
            id = "cores_2000",
            title = "Dévoreur de Flux",
            description = "Absorber 2 000 noyaux d'énergie au total",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.HAMMER_BLAST,
            progressText = { p, _ -> "${p.totalCoresAbsorbed.coerceAtMost(2000)} / 2000" },
            isUnlocked = { p, _ -> p.totalCoresAbsorbed >= 2000 }
        ),
        GameBadge(
            id = "portals_25",
            title = "Saut Quantique",
            description = "Traverser 25 portails de téléportation",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.COMBO_ORBIT,
            progressText = { p, _ -> "${p.totalPortalsUsed.coerceAtMost(25)} / 25" },
            isUnlocked = { p, _ -> p.totalPortalsUsed >= 25 }
        ),
        GameBadge(
            id = "length_25",
            title = "Vipère Géante",
            description = "Atteindre une longueur de 25 segments en une partie",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { p, _ -> "${p.maxSnakeLength.coerceAtMost(25)} / 25 seg." },
            isUnlocked = { p, _ -> p.maxSnakeLength >= 25 }
        ),
        GameBadge(
            id = "combo_6",
            title = "Cadence Parfaite",
            description = "Enchaîner un combo x6 noyaux consécutifs",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.SPECTRAL_SEAL,
            progressText = { p, _ -> "x${p.bestCombo.coerceAtMost(6)} / x6" },
            isUnlocked = { p, _ -> p.bestCombo >= 6 }
        ),
        GameBadge(
            id = "streak_3",
            title = "Élan 3 Jours",
            description = "Jouer 3 jours consécutifs",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.FLAME_CHEVRON,
            progressText = { _, streak -> "${streak.coerceAtMost(3)} / 3 j" },
            isUnlocked = { _, streak -> streak >= 3 }
        ),
        GameBadge(
            id = "streak_7",
            title = "Fidélité 7 Jours",
            description = "Jouer 7 jours consécutifs",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.LIGHTNING_TWIN,
            progressText = { _, streak -> "${streak.coerceAtMost(7)} / 7 j" },
            isUnlocked = { _, streak -> streak >= 7 }
        ),
        GameBadge(
            id = "streak_30",
            title = "Légende 30 Jours",
            description = "Jouer 30 jours consécutifs",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ROYAL_CROWN,
            progressText = { _, streak -> "${streak.coerceAtMost(30)} / 30 j" },
            isUnlocked = { _, streak -> streak >= 30 }
        ),
        GameBadge(
            id = "power_collector",
            title = "Ingénieur du Flux",
            description = "Récolter 40 bonus tactiques en partie",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CAPSULE_CORE,
            progressText = { p, _ -> "${p.totalPowerUpsCollected.coerceAtMost(40)} / 40" },
            isUnlocked = { p, _ -> p.totalPowerUpsCollected >= 40 }
        ),
        GameBadge(
            id = "boss_slayer",
            title = "Briseur de Pare-Feu",
            description = "Neutraliser au moins un Pare-Feu Boss",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CROSSED_BLADES,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 1 }
        ),
        GameBadge(
            id = "boss_legend",
            title = "Pirate Solaire",
            description = "Neutraliser 6 Pare-Feu Boss",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.TITAN_SHIELD,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 6 }
        ),
        GameBadge(
            id = "boss_emperor",
            title = "Maître des Réseaux",
            description = "Neutraliser 12 Pare-Feu Boss",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.DUAL_HALBERDS,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 12 }
        ),
        GameBadge(
            id = "campaign_40",
            title = "Éclaireur de Trame",
            description = "Atteindre le Chapitre V (Niveau 41)",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CHAPTER_GATE,
            progressText = { p, _ -> "Niv. ${p.highestUnlockedLevel.coerceAtMost(41)} / 41" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 41 }
        ),
        GameBadge(
            id = "campaign_60",
            title = "Gardien du Nexus",
            description = "Terminer le niveau 60 de Campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${(p.levelStars[60] ?: 0).coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> (p.levelStars[60] ?: 0) >= 1 }
        ),
        GameBadge(
            id = "campaign_80",
            title = "Navigateur Synaptique",
            description = "Atteindre le Chapitre IX (Niveau 81)",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CRYSTAL_HEX,
            progressText = { p, _ -> "Niv. ${p.highestUnlockedLevel.coerceAtMost(81)} / 81" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 81 }
        ),
        GameBadge(
            id = "campaign_100",
            title = "Centurion d'Éclipse",
            description = "Vaincre le Pare-Feu du Niveau 100",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CENTURY_CREST,
            progressText = { p, _ -> "${(p.levelStars[100] ?: 0).coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> (p.levelStars[100] ?: 0) >= 1 }
        ),
        GameBadge(
            id = "campaign_120",
            title = "Libérateur Solaire",
            description = "Terminer les 120 réseaux de Campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.APOTHEOSIS_CROWN,
            progressText = { p, _ -> "${(p.levelStars[120] ?: 0).coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> (p.levelStars[120] ?: 0) >= 1 }
        ),
        GameBadge(
            id = "star_collector",
            title = "Étoile Montante",
            description = "Obtenir 30 étoiles en Campagne",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.STAR_TRIAD,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(30)} / 30 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 30 }
        ),
        GameBadge(
            id = "perfectionist",
            title = "Virtuose 90 Étoiles",
            description = "Obtenir 90 étoiles en Campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_DIAMOND,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(90)} / 90 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 90 }
        ),
        GameBadge(
            id = "supreme_stars",
            title = "Constellation 180",
            description = "Obtenir 180 étoiles en Campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.SOLAR_HALO,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(180)} / 180 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 180 }
        ),
        GameBadge(
            id = "stars_270",
            title = "Maître des Astres",
            description = "Obtenir 270 étoiles en Campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.STAR_CONSTELLATION,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(270)} / 270 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 270 }
        ),
        GameBadge(
            id = "stars_360",
            title = "Perfection Absolue 360",
            description = "Obtenir les 360 étoiles de Campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.PRISM_ECLIPSE,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(360)} / 360 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 360 }
        ),
        GameBadge(
            id = "endless_survivor",
            title = "Flux Infini",
            description = "Atteindre la vague 10 en Arcade Infini",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.INFINITY_CORE,
            progressText = { p, _ -> "Vague ${p.endlessBestWave.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.endlessBestWave >= 10 }
        ),
        GameBadge(
            id = "theme_architect",
            title = "Architecte Créatif",
            description = "Créer un thème personnalisé",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.ARCHITECT_PRISM,
            progressText = { p, _ -> "${p.customThemesCreated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.customThemesCreated >= 1 }
        ),
        GameBadge(
            id = "themes_6",
            title = "Éveil Chromatique",
            description = "Débloquer 6 thèmes visuels grâce aux étoiles",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.PALETTE_PRISM,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= 6 }
        ),
        GameBadge(
            id = "themes_9",
            title = "Galerie Stellaire",
            description = "Débloquer 9 thèmes visuels grâce aux étoiles",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.THEME_CROWN,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(9)} / 9" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= 9 }
        ),
        GameBadge(
            id = "themes_14",
            title = "Panthéon Chromatique",
            description = "Débloquer tous les ${GameThemes.all.size} thèmes intégrés (360 ★)",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ETERNAL_PRISM,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(GameThemes.all.size)} / ${GameThemes.all.size}" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= GameThemes.all.size }
        )
    )

    fun unlockedIds(progress: ViperFluxProgress, bestStreakDays: Int = 1): Set<String> {
        return all.filter { it.isUnlocked(progress, bestStreakDays) }.map { it.id }.toSet()
    }
}
