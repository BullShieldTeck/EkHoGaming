package re.ekho.gaming.poolnova.data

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
    val progressText: (PoolNovaProgress, Int) -> String,
    val isUnlocked: (PoolNovaProgress, Int) -> Boolean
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
            id = "pn_pots_25",
            title = "Premiers Empochements",
            description = "Empocher 25 boules jaunes ou rouges au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SHARD_IMPACT,
            progressText = { p, _ -> "${p.totalBallsPocketed.coerceAtMost(25)} / 25" },
            isUnlocked = { p, _ -> p.totalBallsPocketed >= 25 }
        ),
        GameBadge(
            id = "pn_pots_250",
            title = "Visée Chirurgicale",
            description = "Empocher 250 boules au total",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.TARGET_CROSSHAIR,
            progressText = { p, _ -> "${p.totalBallsPocketed.coerceAtMost(250)} / 250" },
            isUnlocked = { p, _ -> p.totalBallsPocketed >= 250 }
        ),
        GameBadge(
            id = "pn_pots_1000",
            title = "Virtuose du Tapis",
            description = "Empocher 1 000 boules au total",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.ROYAL_CROWN,
            progressText = { p, _ -> "${p.totalBallsPocketed.coerceAtMost(1000)} / 1000" },
            isUnlocked = { p, _ -> p.totalBallsPocketed >= 1000 }
        ),
        GameBadge(
            id = "pn_eight_10",
            title = "Chasseur de Noire",
            description = "Empocher la boule n°8 gagnante 10 fois",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CAPSULE_CORE,
            progressText = { p, _ -> "${p.totalEightBallsSunk.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.totalEightBallsSunk >= 10 }
        ),
        GameBadge(
            id = "pn_eight_50",
            title = "Maître de la n°8",
            description = "Empocher la boule n°8 gagnante 50 fois",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_ECLIPSE,
            progressText = { p, _ -> "${p.totalEightBallsSunk.coerceAtMost(50)} / 50" },
            isUnlocked = { p, _ -> p.totalEightBallsSunk >= 50 }
        ),
        GameBadge(
            id = "pn_combo_3",
            title = "Série Dorée",
            description = "Enchaîner 3 empochements sans manquer",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.COMBO_ORBIT,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(3)} / x3" },
            isUnlocked = { p, _ -> p.maxComboEver >= 3 }
        ),
        GameBadge(
            id = "pn_combo_5",
            title = "Break Éclair",
            description = "Enchaîner 5 empochements d'affilée",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.LIGHTNING_TWIN,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(5)} / x5" },
            isUnlocked = { p, _ -> p.maxComboEver >= 5 }
        ),
        GameBadge(
            id = "pn_combo_8",
            title = "Table Nettoyée",
            description = "Enchaîner 8 empochements d'affilée",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.SOLAR_HALO,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(8)} / x8" },
            isUnlocked = { p, _ -> p.maxComboEver >= 8 }
        ),
        GameBadge(
            id = "pn_clean_5",
            title = "Main Sûre",
            description = "Remporter 5 tables sans aucune faute",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CRYSTAL_HEX,
            progressText = { p, _ -> "${p.totalCleanRacks.coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> p.totalCleanRacks >= 5 }
        ),
        GameBadge(
            id = "pn_clean_30",
            title = "Perfection du Salon",
            description = "Remporter 30 tables sans aucune faute",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.ARCHITECT_PRISM,
            progressText = { p, _ -> "${p.totalCleanRacks.coerceAtMost(30)} / 30" },
            isUnlocked = { p, _ -> p.totalCleanRacks >= 30 }
        ),
        GameBadge(
            id = "pn_ai_10",
            title = "Challenger du Club",
            description = "Battre l'IA dans 10 matchs 8-Pool",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.HAMMER_BLAST,
            progressText = { p, _ -> "${p.totalAiWins.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.totalAiWins >= 10 }
        ),
        GameBadge(
            id = "pn_ai_40",
            title = "Roi des Salons",
            description = "Battre l'IA dans 40 matchs 8-Pool",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { p, _ -> "${p.totalAiWins.coerceAtMost(40)} / 40" },
            isUnlocked = { p, _ -> p.totalAiWins >= 40 }
        ),
        GameBadge(
            id = "pn_2p_1",
            title = "Duel Amical",
            description = "Terminer 1 match en Duel 2 Joueurs local",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CROSSED_BLADES,
            progressText = { p, _ -> "${p.totalTwoPlayerMatches.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.totalTwoPlayerMatches >= 1 }
        ),
        GameBadge(
            id = "pn_shots_500",
            title = "Queue d'Acier",
            description = "Exécuter 500 coups de queue",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.SPECTRAL_SEAL,
            progressText = { p, _ -> "${p.totalShotsFired.coerceAtMost(500)} / 500" },
            isUnlocked = { p, _ -> p.totalShotsFired >= 500 }
        ),
        GameBadge(
            id = "pn_boss_1",
            title = "Tombeur de Champion",
            description = "Vaincre votre premier Champion Boss",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.TITAN_SHIELD,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 1 }
        ),
        GameBadge(
            id = "pn_boss_6",
            title = "Étoile Internationale",
            description = "Vaincre 6 Champions Boss",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 6 }
        ),
        GameBadge(
            id = "pn_boss_12",
            title = "Légende du Club EkHo",
            description = "Vaincre les 12 Champions Boss de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.DUAL_HALBERDS,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 12 }
        ),
        GameBadge(
            id = "pn_lvl_10",
            title = "Salon Émeraude",
            description = "Débloquer le niveau 10",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CHAPTER_GATE,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 10 }
        ),
        GameBadge(
            id = "pn_lvl_40",
            title = "Tournée Mondiale",
            description = "Débloquer le niveau 40",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.STAR_TRIAD,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(40)} / 40" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 40 }
        ),
        GameBadge(
            id = "pn_lvl_80",
            title = "Circuit Masters",
            description = "Débloquer le niveau 80",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CENTURY_CREST,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(80)} / 80" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 80 }
        ),
        GameBadge(
            id = "pn_lvl_120",
            title = "Grand Temple EkHo",
            description = "Atteindre le niveau 120",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.APOTHEOSIS_CROWN,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(120)} / 120" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 120 }
        ),
        GameBadge(
            id = "pn_stars_30",
            title = "Éclats de Craie",
            description = "Cumuler 30 étoiles en campagne",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.STAR_CONSTELLATION,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(30)} / 30 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 30 }
        ),
        GameBadge(
            id = "pn_stars_180",
            title = "Couronne 8-Pool",
            description = "Cumuler 180 étoiles en campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_DIAMOND,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(180)} / 180 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 180 }
        ),
        GameBadge(
            id = "pn_stars_360",
            title = "Apothéose du Billard",
            description = "Obtenir les 360 étoiles de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ETERNAL_PRISM,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(360)} / 360 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 360 }
        ),
        GameBadge(
            id = "pn_endless_5k",
            title = "Série Infinie",
            description = "Atteindre 5 000 pts en Arcade Infini",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.INFINITY_CORE,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(5000)} / 5000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 5000 }
        ),
        GameBadge(
            id = "pn_themes_5",
            title = "Décorateur de Salons",
            description = "Débloquer 5 thèmes visuels",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.PALETTE_PRISM,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= 5 }
        ),
        GameBadge(
            id = "pn_custom_theme",
            title = "Maître du Tapis",
            description = "Créer un thème personnalisé",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.THEME_CROWN,
            progressText = { p, _ -> "${p.customThemesCreated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.customThemesCreated >= 1 }
        ),
        GameBadge(
            id = "pn_streak_7",
            title = "Habitué du Club",
            description = "Jouer 7 jours d'affilée",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.FLAME_CHEVRON,
            progressText = { _, streak -> "${streak.coerceAtMost(7)} / 7 j" },
            isUnlocked = { _, streak -> streak >= 7 }
        )
    )

    fun unlockedIds(progress: PoolNovaProgress, bestStreakDays: Int): Set<String> =
        all.filter { it.isUnlocked(progress, bestStreakDays) }.map { it.id }.toSet()
}
