package re.ekho.gaming.orbstrike.data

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
    val progressText: (OrbStrikeProgress, Int) -> String,
    val isUnlocked: (OrbStrikeProgress, Int) -> Boolean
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
            id = "os_orbs_50",
            title = "Premier Éclat",
            description = "Éclater 50 orbes élémentaires au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SHARD_IMPACT,
            progressText = { p, _ -> "${p.totalOrbsPopped.coerceAtMost(50)} / 50" },
            isUnlocked = { p, _ -> p.totalOrbsPopped >= 50 }
        ),
        GameBadge(
            id = "os_orbs_500",
            title = "Artilleur de Cristal",
            description = "Éclater 500 orbes élémentaires au total",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.TARGET_CROSSHAIR,
            progressText = { p, _ -> "${p.totalOrbsPopped.coerceAtMost(500)} / 500" },
            isUnlocked = { p, _ -> p.totalOrbsPopped >= 500 }
        ),
        GameBadge(
            id = "os_orbs_2500",
            title = "Briseur d'Archipel",
            description = "Éclater 2 500 orbes élémentaires au total",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.ROYAL_CROWN,
            progressText = { p, _ -> "${p.totalOrbsPopped.coerceAtMost(2500)} / 2500" },
            isUnlocked = { p, _ -> p.totalOrbsPopped >= 2500 }
        ),
        GameBadge(
            id = "os_cascade_25",
            title = "Pluie d'Orbes",
            description = "Faire chuter 25 orbes détachés en cascade",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.HAMMER_BLAST,
            progressText = { p, _ -> "${p.totalCascadeDrops.coerceAtMost(25)} / 25" },
            isUnlocked = { p, _ -> p.totalCascadeDrops >= 25 }
        ),
        GameBadge(
            id = "os_cascade_200",
            title = "Avalanche Solaire",
            description = "Faire chuter 200 orbes détachés en cascade",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { p, _ -> "${p.totalCascadeDrops.coerceAtMost(200)} / 200" },
            isUnlocked = { p, _ -> p.totalCascadeDrops >= 200 }
        ),
        GameBadge(
            id = "os_combo_3",
            title = "Tir Harmonique",
            description = "Enchaîner un combo x3 d'affilée",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.COMBO_ORBIT,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(3)} / x3" },
            isUnlocked = { p, _ -> p.maxComboEver >= 3 }
        ),
        GameBadge(
            id = "os_combo_6",
            title = "Foudre Boréale",
            description = "Enchaîner un combo x6 d'affilée",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.LIGHTNING_TWIN,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(6)} / x6" },
            isUnlocked = { p, _ -> p.maxComboEver >= 6 }
        ),
        GameBadge(
            id = "os_combo_10",
            title = "Résonance Parfaite",
            description = "Enchaîner un combo x10 d'affilée",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.SOLAR_HALO,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(10)} / x10" },
            isUnlocked = { p, _ -> p.maxComboEver >= 10 }
        ),
        GameBadge(
            id = "os_specials_5",
            title = "Alchimiste des Orbes",
            description = "Déclencher 5 orbes spéciaux",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CAPSULE_CORE,
            progressText = { p, _ -> "${p.totalSpecialsUsed.coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> p.totalSpecialsUsed >= 5 }
        ),
        GameBadge(
            id = "os_specials_30",
            title = "Maître Prismatique",
            description = "Déclencher 30 orbes spéciaux",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_ECLIPSE,
            progressText = { p, _ -> "${p.totalSpecialsUsed.coerceAtMost(30)} / 30" },
            isUnlocked = { p, _ -> p.totalSpecialsUsed >= 30 }
        ),
        GameBadge(
            id = "os_shots_200",
            title = "Canon Rodé",
            description = "Tirer 200 orbes depuis le canon de cristal",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.ARCHITECT_PRISM,
            progressText = { p, _ -> "${p.totalShotsFired.coerceAtMost(200)} / 200" },
            isUnlocked = { p, _ -> p.totalShotsFired >= 200 }
        ),
        GameBadge(
            id = "os_shots_1200",
            title = "Légende du Canon",
            description = "Tirer 1 200 orbes depuis le canon de cristal",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CRYSTAL_HEX,
            progressText = { p, _ -> "${p.totalShotsFired.coerceAtMost(1200)} / 1200" },
            isUnlocked = { p, _ -> p.totalShotsFired >= 1200 }
        ),
        GameBadge(
            id = "os_boss_1",
            title = "Briseur de Corail",
            description = "Vaincre votre premier Titan de Corail",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.TITAN_SHIELD,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 1 }
        ),
        GameBadge(
            id = "os_boss_6",
            title = "Chasseur de Titans",
            description = "Vaincre 6 Titans de Corail",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CROSSED_BLADES,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 6 }
        ),
        GameBadge(
            id = "os_boss_12",
            title = "Gardien de l'Archipel",
            description = "Vaincre les 12 Titans de Corail de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.DUAL_HALBERDS,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 12 }
        ),
        GameBadge(
            id = "os_lvl_10",
            title = "Baie des Aurores",
            description = "Débloquer le niveau 10",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CHAPTER_GATE,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 10 }
        ),
        GameBadge(
            id = "os_lvl_40",
            title = "Navigateur Astral",
            description = "Débloquer le niveau 40",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.STAR_TRIAD,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(40)} / 40" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 40 }
        ),
        GameBadge(
            id = "os_lvl_80",
            title = "Seigneur des Récifs",
            description = "Débloquer le niveau 80",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(80)} / 80" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 80 }
        ),
        GameBadge(
            id = "os_lvl_120",
            title = "Phare Suprême",
            description = "Atteindre le niveau 120",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.APOTHEOSIS_CROWN,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(120)} / 120" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 120 }
        ),
        GameBadge(
            id = "os_stars_30",
            title = "Éclats d'Or",
            description = "Cumuler 30 étoiles en campagne",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.STAR_CONSTELLATION,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(30)} / 30 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 30 }
        ),
        GameBadge(
            id = "os_stars_180",
            title = "Couronne Boréale",
            description = "Cumuler 180 étoiles en campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_DIAMOND,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(180)} / 180 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 180 }
        ),
        GameBadge(
            id = "os_stars_360",
            title = "Lumière Éternelle",
            description = "Obtenir les 360 étoiles de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ETERNAL_PRISM,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(360)} / 360 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 360 }
        ),
        GameBadge(
            id = "os_endless_5k",
            title = "Veilleur Infini",
            description = "Atteindre 5 000 pts en Arcade Infini",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.INFINITY_CORE,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(5000)} / 5000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 5000 }
        ),
        GameBadge(
            id = "os_endless_20k",
            title = "Mythe des Aurores",
            description = "Atteindre 20 000 pts en Arcade Infini",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.CENTURY_CREST,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(20000)} / 20000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 20000 }
        ),
        GameBadge(
            id = "os_games_15",
            title = "Sentinelle Assidue",
            description = "Jouer 15 parties au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SPECTRAL_SEAL,
            progressText = { p, _ -> "${p.gamesPlayed.coerceAtMost(15)} / 15" },
            isUnlocked = { p, _ -> p.gamesPlayed >= 15 }
        ),
        GameBadge(
            id = "os_themes_5",
            title = "Palette Boréale",
            description = "Débloquer 5 thèmes visuels",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.PALETTE_PRISM,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= 5 }
        ),
        GameBadge(
            id = "os_custom_theme",
            title = "Artisan de Lumière",
            description = "Créer un thème personnalisé",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.THEME_CROWN,
            progressText = { p, _ -> "${p.customThemesCreated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.customThemesCreated >= 1 }
        ),
        GameBadge(
            id = "os_streak_7",
            title = "Flamme des 7 Jours",
            description = "Jouer 7 jours d'affilée",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.FLAME_CHEVRON,
            progressText = { _, streak -> "${streak.coerceAtMost(7)} / 7 j" },
            isUnlocked = { _, streak -> streak >= 7 }
        )
    )

    fun unlockedIds(progress: OrbStrikeProgress, bestStreakDays: Int): Set<String> =
        all.filter { it.isUnlocked(progress, bestStreakDays) }.map { it.id }.toSet()
}
