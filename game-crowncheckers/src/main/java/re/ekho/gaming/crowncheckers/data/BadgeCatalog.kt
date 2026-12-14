package re.ekho.gaming.crowncheckers.data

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
    val progressText: (CrownCheckersProgress, Int) -> String,
    val isUnlocked: (CrownCheckersProgress, Int) -> Boolean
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
            id = "cc_captures_15",
            title = "Première Prise",
            description = "Capturer 15 pions adverses au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CROSSED_BLADES,
            progressText = { p, _ -> "${p.totalCaptures.coerceAtMost(15)} / 15" },
            isUnlocked = { p, _ -> p.totalCaptures >= 15 }
        ),
        GameBadge(
            id = "cc_captures_100",
            title = "Stratège Impitoyable",
            description = "Capturer 100 pions adverses au total",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.TARGET_CROSSHAIR,
            progressText = { p, _ -> "${p.totalCaptures.coerceAtMost(100)} / 100" },
            isUnlocked = { p, _ -> p.totalCaptures >= 100 }
        ),
        GameBadge(
            id = "cc_captures_400",
            title = "Fléau du Damier",
            description = "Capturer 400 pions adverses au total",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.DUAL_HALBERDS,
            progressText = { p, _ -> "${p.totalCaptures.coerceAtMost(400)} / 400" },
            isUnlocked = { p, _ -> p.totalCaptures >= 400 }
        ),
        GameBadge(
            id = "cc_rafle_3",
            title = "Rafle Éclair",
            description = "Réaliser 3 captures multiples enchaînées",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.LIGHTNING_TWIN,
            progressText = { p, _ -> "${p.totalMultiCaptures.coerceAtMost(3)} / 3" },
            isUnlocked = { p, _ -> p.totalMultiCaptures >= 3 }
        ),
        GameBadge(
            id = "cc_rafle_25",
            title = "Maître de la Rafle",
            description = "Réaliser 25 captures multiples enchaînées",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.COMBO_ORBIT,
            progressText = { p, _ -> "${p.totalMultiCaptures.coerceAtMost(25)} / 25" },
            isUnlocked = { p, _ -> p.totalMultiCaptures >= 25 }
        ),
        GameBadge(
            id = "cc_kings_5",
            title = "Première Couronne",
            description = "Promouvoir 5 pions en Dame",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.ROYAL_CROWN,
            progressText = { p, _ -> "${p.totalKingsPromoted.coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> p.totalKingsPromoted >= 5 }
        ),
        GameBadge(
            id = "cc_kings_30",
            title = "Lignée Royale",
            description = "Promouvoir 30 pions en Dame",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.APOTHEOSIS_CROWN,
            progressText = { p, _ -> "${p.totalKingsPromoted.coerceAtMost(30)} / 30" },
            isUnlocked = { p, _ -> p.totalKingsPromoted >= 30 }
        ),
        GameBadge(
            id = "cc_kings_100",
            title = "Souverain des Dames",
            description = "Promouvoir 100 pions en Dame",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.THEME_CROWN,
            progressText = { p, _ -> "${p.totalKingsPromoted.coerceAtMost(100)} / 100" },
            isUnlocked = { p, _ -> p.totalKingsPromoted >= 100 }
        ),
        GameBadge(
            id = "cc_moves_100",
            title = "Pas d'Obsidienne",
            description = "Effectuer 100 coups sur le damier",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SHARD_IMPACT,
            progressText = { p, _ -> "${p.totalMoves.coerceAtMost(100)} / 100" },
            isUnlocked = { p, _ -> p.totalMoves >= 100 }
        ),
        GameBadge(
            id = "cc_moves_1000",
            title = "Tacticien Infatigable",
            description = "Effectuer 1 000 coups sur le damier",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CRYSTAL_HEX,
            progressText = { p, _ -> "${p.totalMoves.coerceAtMost(1000)} / 1000" },
            isUnlocked = { p, _ -> p.totalMoves >= 1000 }
        ),
        GameBadge(
            id = "cc_boss_1",
            title = "Régicide",
            description = "Vaincre votre premier Souverain Boss",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.TITAN_SHIELD,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 1 }
        ),
        GameBadge(
            id = "cc_boss_6",
            title = "Tombeur de Royaumes",
            description = "Vaincre 6 Souverains Boss",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.HAMMER_BLAST,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 6 }
        ),
        GameBadge(
            id = "cc_boss_12",
            title = "Empereur d'Obsidienne",
            description = "Vaincre les 12 Souverains de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ROYAL_CROWN,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 12 }
        ),
        GameBadge(
            id = "cc_lvl_10",
            title = "Éclaireur Royal",
            description = "Débloquer le niveau 10",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CHAPTER_GATE,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 10 }
        ),
        GameBadge(
            id = "cc_lvl_40",
            title = "Commandant de Cour",
            description = "Débloquer le niveau 40",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.STAR_TRIAD,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(40)} / 40" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 40 }
        ),
        GameBadge(
            id = "cc_lvl_80",
            title = "Connétable d'Or",
            description = "Débloquer le niveau 80",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(80)} / 80" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 80 }
        ),
        GameBadge(
            id = "cc_lvl_120",
            title = "Trône Suprême",
            description = "Atteindre le niveau 120",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.CENTURY_CREST,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(120)} / 120" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 120 }
        ),
        GameBadge(
            id = "cc_stars_30",
            title = "Éclat d'Ambre",
            description = "Cumuler 30 étoiles en campagne",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.STAR_CONSTELLATION,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(30)} / 30 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 30 }
        ),
        GameBadge(
            id = "cc_stars_180",
            title = "Couronne Dorée",
            description = "Cumuler 180 étoiles en campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_DIAMOND,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(180)} / 180 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 180 }
        ),
        GameBadge(
            id = "cc_stars_360",
            title = "Maître Absolu",
            description = "Obtenir les 360 étoiles de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ETERNAL_PRISM,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(360)} / 360 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 360 }
        ),
        GameBadge(
            id = "cc_endless_wave_5",
            title = "Défenseur Infini",
            description = "Atteindre la vague 5 en Arcade Infini",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CAPSULE_CORE,
            progressText = { p, _ -> "${p.endlessBestWave.coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> p.endlessBestWave >= 5 }
        ),
        GameBadge(
            id = "cc_endless_5k",
            title = "Champion Infini",
            description = "Atteindre 5 000 pts en Arcade Infini",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.INFINITY_CORE,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(5000)} / 5000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 5000 }
        ),
        GameBadge(
            id = "cc_endless_20k",
            title = "Légende du Damier",
            description = "Atteindre 20 000 pts en Arcade Infini",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.PRISM_ECLIPSE,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(20000)} / 20000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 20000 }
        ),
        GameBadge(
            id = "cc_games_15",
            title = "Habitué du Salon",
            description = "Jouer 15 parties au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SOLAR_HALO,
            progressText = { p, _ -> "${p.gamesPlayed.coerceAtMost(15)} / 15" },
            isUnlocked = { p, _ -> p.gamesPlayed >= 15 }
        ),
        GameBadge(
            id = "cc_themes_5",
            title = "Collectionneur Royal",
            description = "Débloquer 5 thèmes visuels",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.PALETTE_PRISM,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= 5 }
        ),
        GameBadge(
            id = "cc_custom_theme",
            title = "Maître Artisan",
            description = "Créer un thème personnalisé",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.ARCHITECT_PRISM,
            progressText = { p, _ -> "${p.customThemesCreated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.customThemesCreated >= 1 }
        ),
        GameBadge(
            id = "cc_streak_3",
            title = "Série 3 Jours",
            description = "Jouer 3 jours d'affilée",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.FLAME_CHEVRON,
            progressText = { _, streak -> "${streak.coerceAtMost(3)} / 3 j" },
            isUnlocked = { _, streak -> streak >= 3 }
        ),
        GameBadge(
            id = "cc_streak_7",
            title = "Série 7 Jours",
            description = "Jouer 7 jours d'affilée",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { _, streak -> "${streak.coerceAtMost(7)} / 7 j" },
            isUnlocked = { _, streak -> streak >= 7 }
        )
    )

    fun unlockedIds(progress: CrownCheckersProgress, bestStreakDays: Int): Set<String> =
        all.filter { it.isUnlocked(progress, bestStreakDays) }.map { it.id }.toSet()
}
