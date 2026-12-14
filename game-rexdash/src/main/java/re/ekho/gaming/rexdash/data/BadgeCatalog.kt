package re.ekho.gaming.rexdash.data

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
    val progressText: (RexDashProgress, Int) -> String,
    val isUnlocked: (RexDashProgress, Int) -> Boolean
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
            id = "first_sprint",
            title = "Premier Sprint",
            description = "Parcourir 1 000 m dans le désert Cyber-Crétacé",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SHARD_IMPACT,
            progressText = { p, _ -> "${p.totalDistanceMeters.coerceAtMost(1000)} / 1000 m" },
            isUnlocked = { p, _ -> p.totalDistanceMeters >= 1000 }
        ),
        GameBadge(
            id = "dune_runner",
            title = "Coureur des Dunes",
            description = "Parcourir 10 000 m au total",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.TARGET_CROSSHAIR,
            progressText = { p, _ -> "${p.totalDistanceMeters.coerceAtMost(10000)} / 10000 m" },
            isUnlocked = { p, _ -> p.totalDistanceMeters >= 10000 }
        ),
        GameBadge(
            id = "marathon_rex",
            title = "Marathon Cyber-Crétacé",
            description = "Parcourir 50 000 m au total",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.HAMMER_BLAST,
            progressText = { p, _ -> "${p.totalDistanceMeters.coerceAtMost(50000)} / 50000 m" },
            isUnlocked = { p, _ -> p.totalDistanceMeters >= 50000 }
        ),
        GameBadge(
            id = "obstacle_hurdler",
            title = "Sauteur de Cactus",
            description = "Franchir 150 obstacles au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { p, _ -> "${p.totalObstaclesCleared.coerceAtMost(150)} / 150" },
            isUnlocked = { p, _ -> p.totalObstaclesCleared >= 150 }
        ),
        GameBadge(
            id = "fossil_collector",
            title = "Chasseur de Fossiles",
            description = "Collecter 250 fossiles ambrés",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.SPECTRAL_SEAL,
            progressText = { p, _ -> "${p.totalFossilsCollected.coerceAtMost(250)} / 250" },
            isUnlocked = { p, _ -> p.totalFossilsCollected >= 250 }
        ),
        GameBadge(
            id = "combo_8",
            title = "Foulée Parfaite",
            description = "Atteindre un combo x8 sur la piste",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.COMBO_ORBIT,
            progressText = { p, _ -> "x${p.bestCombo.coerceAtMost(8)} / x8" },
            isUnlocked = { p, _ -> p.bestCombo >= 8 }
        ),
        GameBadge(
            id = "combo_20",
            title = "Vélocité Supersonique",
            description = "Atteindre un combo x20 sans collision",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.LIGHTNING_TWIN,
            progressText = { p, _ -> "x${p.bestCombo.coerceAtMost(20)} / x20" },
            isUnlocked = { p, _ -> p.bestCombo >= 20 }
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
            title = "Maître de l'Ambre",
            description = "Activer 35 bonus sur la piste",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CAPSULE_CORE,
            progressText = { p, _ -> "${p.totalPowerUpsCollected.coerceAtMost(35)} / 35" },
            isUnlocked = { p, _ -> p.totalPowerUpsCollected >= 35 }
        ),
        GameBadge(
            id = "boss_slayer",
            title = "Dompteur de Méca-Dino",
            description = "Vaincre un premier Méca-Dino Boss",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CROSSED_BLADES,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 1 }
        ),
        GameBadge(
            id = "boss_legend",
            title = "Chasseur Jurassique",
            description = "Vaincre 6 Méca-Dinos Boss",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.TITAN_SHIELD,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 6 }
        ),
        GameBadge(
            id = "boss_emperor",
            title = "Roi Cyber-Crétacé",
            description = "Vaincre les 12 Méca-Dinos Boss",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.DUAL_HALBERDS,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 12 }
        ),
        GameBadge(
            id = "campaign_40",
            title = "Explorateur Silicium",
            description = "Atteindre le Chapitre V (Niveau 41)",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CHAPTER_GATE,
            progressText = { p, _ -> "Niv. ${p.highestUnlockedLevel.coerceAtMost(41)} / 41" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 41 }
        ),
        GameBadge(
            id = "campaign_60",
            title = "Sprinteur Pourpre",
            description = "Terminer le niveau 60 de Campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${(p.levelStars[60] ?: 0).coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> (p.levelStars[60] ?: 0) >= 1 }
        ),
        GameBadge(
            id = "campaign_80",
            title = "Pisteur Solaire",
            description = "Atteindre le Chapitre IX (Niveau 81)",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CRYSTAL_HEX,
            progressText = { p, _ -> "Niv. ${p.highestUnlockedLevel.coerceAtMost(81)} / 81" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 81 }
        ),
        GameBadge(
            id = "campaign_100",
            title = "Centurion du Cratère",
            description = "Vaincre le Méca-Dino du Niveau 100",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CENTURY_CREST,
            progressText = { p, _ -> "${(p.levelStars[100] ?: 0).coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> (p.levelStars[100] ?: 0) >= 1 }
        ),
        GameBadge(
            id = "campaign_120",
            title = "Apex Cyber-Crétacé",
            description = "Terminer les 120 biomes de Campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.APOTHEOSIS_CROWN,
            progressText = { p, _ -> "${(p.levelStars[120] ?: 0).coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> (p.levelStars[120] ?: 0) >= 1 }
        ),
        GameBadge(
            id = "star_collector",
            title = "Étoile du Désert",
            description = "Obtenir 30 étoiles en Campagne",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.STAR_TRIAD,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(30)} / 30 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 30 }
        ),
        GameBadge(
            id = "perfectionist",
            title = "Coureur 90 Étoiles",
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
            title = "Maître des Biomes",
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
            title = "Survivant Infini",
            description = "Atteindre la vague 10 en Arcade Infini",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.INFINITY_CORE,
            progressText = { p, _ -> "Vague ${p.endlessBestWave.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.endlessBestWave >= 10 }
        ),
        GameBadge(
            id = "theme_architect",
            title = "Architecte Synthwave",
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
            id = "themes_all",
            title = "Panthéon Chromatique",
            description = "Débloquer tous les ${GameThemes.all.size} thèmes intégrés (360 ★)",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ETERNAL_PRISM,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(GameThemes.all.size)} / ${GameThemes.all.size}" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= GameThemes.all.size }
        )
    )

    fun unlockedIds(progress: RexDashProgress, bestStreakDays: Int = 1): Set<String> {
        return all.filter { it.isUnlocked(progress, bestStreakDays) }.map { it.id }.toSet()
    }
}
