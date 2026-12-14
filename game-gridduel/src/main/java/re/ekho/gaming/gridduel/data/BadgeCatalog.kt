package re.ekho.gaming.gridduel.data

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
    val progressText: (GridDuelProgress, Int) -> String,
    val isUnlocked: (GridDuelProgress, Int) -> Boolean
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
            id = "gd_first_win",
            title = "Premier Signe",
            description = "Remporter votre premier duel contre l'Oracle",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.TARGET_CROSSHAIR,
            progressText = { p, _ -> "${p.totalWins.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.totalWins >= 1 }
        ),
        GameBadge(
            id = "gd_wins_15",
            title = "Duelliste Aguerri",
            description = "Remporter 15 duels au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CROSSED_BLADES,
            progressText = { p, _ -> "${p.totalWins.coerceAtMost(15)} / 15" },
            isUnlocked = { p, _ -> p.totalWins >= 15 }
        ),
        GameBadge(
            id = "gd_wins_60",
            title = "Stratège d'Obsidienne",
            description = "Remporter 60 duels au total",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.DUAL_HALBERDS,
            progressText = { p, _ -> "${p.totalWins.coerceAtMost(60)} / 60" },
            isUnlocked = { p, _ -> p.totalWins >= 60 }
        ),
        GameBadge(
            id = "gd_wins_150",
            title = "Maître des Grilles",
            description = "Remporter 150 duels au total",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.ROYAL_CROWN,
            progressText = { p, _ -> "${p.totalWins.coerceAtMost(150)} / 150" },
            isUnlocked = { p, _ -> p.totalWins >= 150 }
        ),
        GameBadge(
            id = "gd_moves_100",
            title = "Traceur Précis",
            description = "Poser 100 symboles X sur l'arène",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.ARCHITECT_PRISM,
            progressText = { p, _ -> "${p.totalMovesPlaced.coerceAtMost(100)} / 100" },
            isUnlocked = { p, _ -> p.totalMovesPlaced >= 100 }
        ),
        GameBadge(
            id = "gd_moves_600",
            title = "Calligraphe Tactique",
            description = "Poser 600 symboles X sur l'arène",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CRYSTAL_HEX,
            progressText = { p, _ -> "${p.totalMovesPlaced.coerceAtMost(600)} / 600" },
            isUnlocked = { p, _ -> p.totalMovesPlaced >= 600 }
        ),
        GameBadge(
            id = "gd_blocks_10",
            title = "Bouclier Réactif",
            description = "Bloquer 10 menaces gagnantes directes de l'IA",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.TITAN_SHIELD,
            progressText = { p, _ -> "${p.totalPerfectBlocks.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.totalPerfectBlocks >= 10 }
        ),
        GameBadge(
            id = "gd_blocks_50",
            title = "Rempart Imprenable",
            description = "Bloquer 50 menaces gagnantes directes de l'IA",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.SPECTRAL_SEAL,
            progressText = { p, _ -> "${p.totalPerfectBlocks.coerceAtMost(50)} / 50" },
            isUnlocked = { p, _ -> p.totalPerfectBlocks >= 50 }
        ),
        GameBadge(
            id = "gd_three_25",
            title = "Trilogie Parfaite",
            description = "Gagner 25 manches en alignement de 3",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.STAR_TRIAD,
            progressText = { p, _ -> "${p.totalThreeInRowWins.coerceAtMost(25)} / 25" },
            isUnlocked = { p, _ -> p.totalThreeInRowWins >= 25 }
        ),
        GameBadge(
            id = "gd_four_5",
            title = "Quatuor Royal",
            description = "Gagner 5 manches en alignement de 4 sur grille 4×4",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.PRISM_DIAMOND,
            progressText = { p, _ -> "${p.totalFourInRowWins.coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> p.totalFourInRowWins >= 5 }
        ),
        GameBadge(
            id = "gd_streak_3",
            title = "Élan d'Oracle",
            description = "Enchaîner 3 victoires consécutives en Infini",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.COMBO_ORBIT,
            progressText = { p, _ -> "${p.bestWinStreak.coerceAtMost(3)} / 3" },
            isUnlocked = { p, _ -> p.bestWinStreak >= 3 }
        ),
        GameBadge(
            id = "gd_streak_8",
            title = "Foudre Minimax",
            description = "Enchaîner 8 victoires consécutives en Infini",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.LIGHTNING_TWIN,
            progressText = { p, _ -> "${p.bestWinStreak.coerceAtMost(8)} / 8" },
            isUnlocked = { p, _ -> p.bestWinStreak >= 8 }
        ),
        GameBadge(
            id = "gd_boss_1",
            title = "Pourfendeur d'Oracle",
            description = "Vaincre votre premier Grand Maître Boss",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.HAMMER_BLAST,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 1 }
        ),
        GameBadge(
            id = "gd_boss_6",
            title = "Fléau des Stratèges",
            description = "Vaincre 6 Grands Maîtres Boss",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.SHARD_IMPACT,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 6 }
        ),
        GameBadge(
            id = "gd_boss_12",
            title = "Souverain de l'Arène",
            description = "Vaincre les 12 Grands Maîtres Boss",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.APOTHEOSIS_CROWN,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 12 }
        ),
        GameBadge(
            id = "gd_lvl_10",
            title = "Vestibule Conquis",
            description = "Débloquer le niveau 10",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CHAPTER_GATE,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 10 }
        ),
        GameBadge(
            id = "gd_lvl_40",
            title = "Initié du Sanctuaire",
            description = "Débloquer le niveau 40",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CAPSULE_CORE,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(40)} / 40" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 40 }
        ),
        GameBadge(
            id = "gd_lvl_80",
            title = "Maître du Labyrinthe",
            description = "Débloquer le niveau 80",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CENTURY_CREST,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(80)} / 80" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 80 }
        ),
        GameBadge(
            id = "gd_lvl_120",
            title = "Trône Atteint",
            description = "Atteindre le niveau 120 de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(120)} / 120" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 120 }
        ),
        GameBadge(
            id = "gd_stars_30",
            title = "Éclats d'Or",
            description = "Cumuler 30 étoiles en campagne",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.STAR_CONSTELLATION,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(30)} / 30 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 30 }
        ),
        GameBadge(
            id = "gd_stars_180",
            title = "Constellation Tactique",
            description = "Cumuler 180 étoiles en campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.SOLAR_HALO,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(180)} / 180 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 180 }
        ),
        GameBadge(
            id = "gd_stars_360",
            title = "Perfection Absolue",
            description = "Obtenir les 360 étoiles de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ETERNAL_PRISM,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(360)} / 360 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 360 }
        ),
        GameBadge(
            id = "gd_endless_3k",
            title = "Veilleur Infini",
            description = "Atteindre 3 000 pts en Arcade Infini",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.INFINITY_CORE,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(3000)} / 3000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 3000 }
        ),
        GameBadge(
            id = "gd_endless_10k",
            title = "Oracle Éternel",
            description = "Atteindre 10 000 pts en Arcade Infini",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(10000)} / 10000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 10000 }
        ),
        GameBadge(
            id = "gd_games_20",
            title = "Habitué de l'Arène",
            description = "Jouer 20 parties au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.PRISM_ECLIPSE,
            progressText = { p, _ -> "${p.gamesPlayed.coerceAtMost(20)} / 20" },
            isUnlocked = { p, _ -> p.gamesPlayed >= 20 }
        ),
        GameBadge(
            id = "gd_themes_5",
            title = "Collectionneur d'Oracles",
            description = "Débloquer 5 thèmes visuels",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.PALETTE_PRISM,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= 5 }
        ),
        GameBadge(
            id = "gd_custom_theme",
            title = "Architecte d'Arène",
            description = "Créer un thème personnalisé",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.THEME_CROWN,
            progressText = { p, _ -> "${p.customThemesCreated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.customThemesCreated >= 1 }
        ),
        GameBadge(
            id = "gd_streak_days_7",
            title = "Série 7 Jours",
            description = "Jouer 7 jours d'affilée",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.FLAME_CHEVRON,
            progressText = { _, streak -> "${streak.coerceAtMost(7)} / 7 j" },
            isUnlocked = { _, streak -> streak >= 7 }
        )
    )

    fun unlockedIds(progress: GridDuelProgress, bestStreakDays: Int): Set<String> =
        all.filter { it.isUnlocked(progress, bestStreakDays) }.map { it.id }.toSet()
}
