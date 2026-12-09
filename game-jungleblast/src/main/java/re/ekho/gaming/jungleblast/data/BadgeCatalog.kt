package re.ekho.gaming.jungleblast.data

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
    val progressText: (JungleBlastProgress, Int) -> String,
    val isUnlocked: (JungleBlastProgress, Int) -> Boolean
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
            id = "jb_first_lines",
            title = "Premier Fracasse",
            description = "Compléter 10 lignes ou colonnes au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.HAMMER_BLAST,
            progressText = { p, _ -> "${p.totalLinesCleared.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.totalLinesCleared >= 10 }
        ),
        GameBadge(
            id = "jb_lines_100",
            title = "Bûcheron d'Émeraude",
            description = "Compléter 100 lignes ou colonnes au total",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.TARGET_CROSSHAIR,
            progressText = { p, _ -> "${p.totalLinesCleared.coerceAtMost(100)} / 100" },
            isUnlocked = { p, _ -> p.totalLinesCleared >= 100 }
        ),
        GameBadge(
            id = "jb_lines_500",
            title = "Maître de la Canopée",
            description = "Compléter 500 lignes ou colonnes au total",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.ROYAL_CROWN,
            progressText = { p, _ -> "${p.totalLinesCleared.coerceAtMost(500)} / 500" },
            isUnlocked = { p, _ -> p.totalLinesCleared >= 500 }
        ),
        GameBadge(
            id = "jb_gems_20",
            title = "Chercheur d'Émeraudes",
            description = "Libérer 20 gemmes d'émeraude",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SHARD_IMPACT,
            progressText = { p, _ -> "${p.totalGemsCollected.coerceAtMost(20)} / 20" },
            isUnlocked = { p, _ -> p.totalGemsCollected >= 20 }
        ),
        GameBadge(
            id = "jb_gems_150",
            title = "Trésorier de la Jungle",
            description = "Libérer 150 gemmes d'émeraude",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_DIAMOND,
            progressText = { p, _ -> "${p.totalGemsCollected.coerceAtMost(150)} / 150" },
            isUnlocked = { p, _ -> p.totalGemsCollected >= 150 }
        ),
        GameBadge(
            id = "jb_combo_3",
            title = "Élan Tropical",
            description = "Réaliser un combo x3 d'affilée",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.COMBO_ORBIT,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(3)} / x3" },
            isUnlocked = { p, _ -> p.maxComboEver >= 3 }
        ),
        GameBadge(
            id = "jb_combo_6",
            title = "Tempête Végétale",
            description = "Réaliser un combo x6 d'affilée",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.LIGHTNING_TWIN,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(6)} / x6" },
            isUnlocked = { p, _ -> p.maxComboEver >= 6 }
        ),
        GameBadge(
            id = "jb_perfect_1",
            title = "Clairière Vierge",
            description = "Vider entièrement la grille 8×8 d'un coup",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { p, _ -> "${p.perfectClears.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.perfectClears >= 1 }
        ),
        GameBadge(
            id = "jb_perfect_5",
            title = "Pureté Absolue",
            description = "Réussir 5 Tableaux Parfaits",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { p, _ -> "${p.perfectClears.coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> p.perfectClears >= 5 }
        ),
        GameBadge(
            id = "jb_blocks_250",
            title = "Architecte Bambou",
            description = "Placer 250 pièces sur la grille",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.ARCHITECT_PRISM,
            progressText = { p, _ -> "${p.totalBlocksPlaced.coerceAtMost(250)} / 250" },
            isUnlocked = { p, _ -> p.totalBlocksPlaced >= 250 }
        ),
        GameBadge(
            id = "jb_blocks_1500",
            title = "Bâtisseur Antique",
            description = "Placer 1 500 pièces sur la grille",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CRYSTAL_HEX,
            progressText = { p, _ -> "${p.totalBlocksPlaced.coerceAtMost(1500)} / 1500" },
            isUnlocked = { p, _ -> p.totalBlocksPlaced >= 1500 }
        ),
        GameBadge(
            id = "jb_boss_1",
            title = "Briseur de Totem",
            description = "Vaincre votre premier Gardien Boss",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.TITAN_SHIELD,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 1 }
        ),
        GameBadge(
            id = "jb_boss_6",
            title = "Dompteur de la Jungle",
            description = "Vaincre 6 Gardiens Boss",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CROSSED_BLADES,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 6 }
        ),
        GameBadge(
            id = "jb_boss_12",
            title = "Seigneur de la Canopée",
            description = "Vaincre les 12 Gardiens de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ROYAL_CROWN,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 12 }
        ),
        GameBadge(
            id = "jb_lvl_10",
            title = "Lisière Vaincue",
            description = "Débloquer le niveau 10",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CHAPTER_GATE,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 10 }
        ),
        GameBadge(
            id = "jb_lvl_40",
            title = "Explorateur Profond",
            description = "Débloquer le niveau 40",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.STAR_TRIAD,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(40)} / 40" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 40 }
        ),
        GameBadge(
            id = "jb_lvl_80",
            title = "Gardien du Temple",
            description = "Débloquer le niveau 80",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(80)} / 80" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 80 }
        ),
        GameBadge(
            id = "jb_lvl_120",
            title = "Cœur Conquis",
            description = "Atteindre le niveau 120",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.APOTHEOSIS_CROWN,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(120)} / 120" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 120 }
        ),
        GameBadge(
            id = "jb_stars_30",
            title = "Lucioles d'Or",
            description = "Cumuler 30 étoiles en campagne",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.STAR_CONSTELLATION,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(30)} / 30 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 30 }
        ),
        GameBadge(
            id = "jb_stars_180",
            title = "Couronne Maya",
            description = "Cumuler 180 étoiles en campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_DIAMOND,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(180)} / 180 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 180 }
        ),
        GameBadge(
            id = "jb_stars_360",
            title = "Perfection Jungle",
            description = "Obtenir les 360 étoiles de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ETERNAL_PRISM,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(360)} / 360 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 360 }
        ),
        GameBadge(
            id = "jb_endless_5k",
            title = "Survivant Infini",
            description = "Atteindre 5 000 pts en Arcade Infini",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.INFINITY_CORE,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(5000)} / 5000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 5000 }
        ),
        GameBadge(
            id = "jb_endless_20k",
            title = "Légende Infini",
            description = "Atteindre 20 000 pts en Arcade Infini",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(20000)} / 20000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 20000 }
        ),
        GameBadge(
            id = "jb_games_15",
            title = "Habitué de la Clairière",
            description = "Jouer 15 parties au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.FLAME_CHEVRON,
            progressText = { p, _ -> "${p.gamesPlayed.coerceAtMost(15)} / 15" },
            isUnlocked = { p, _ -> p.gamesPlayed >= 15 }
        ),
        GameBadge(
            id = "jb_themes_5",
            title = "Palette Sauvage",
            description = "Débloquer 5 thèmes visuels",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.PALETTE_PRISM,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= 5 }
        ),
        GameBadge(
            id = "jb_custom_theme",
            title = "Artisan de la Jungle",
            description = "Créer un thème personnalisé",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.THEME_CROWN,
            progressText = { p, _ -> "${p.customThemesCreated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.customThemesCreated >= 1 }
        ),
        GameBadge(
            id = "jb_streak_3",
            title = "Série 3 Jours",
            description = "Jouer 3 jours d'affilée",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.FLAME_CHEVRON,
            progressText = { _, streak -> "${streak.coerceAtMost(3)} / 3 j" },
            isUnlocked = { _, streak -> streak >= 3 }
        ),
        GameBadge(
            id = "jb_streak_7",
            title = "Série 7 Jours",
            description = "Jouer 7 jours d'affilée",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.LIGHTNING_TWIN,
            progressText = { _, streak -> "${streak.coerceAtMost(7)} / 7 j" },
            isUnlocked = { _, streak -> streak >= 7 }
        )
    )

    fun unlockedIds(progress: JungleBlastProgress, bestStreakDays: Int): Set<String> =
        all.filter { it.isUnlocked(progress, bestStreakDays) }.map { it.id }.toSet()
}
