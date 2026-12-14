package re.ekho.gaming.fuse2048.data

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
    val progressText: (Fuse2048Progress, Int) -> String,
    val isUnlocked: (Fuse2048Progress, Int) -> Boolean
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
            id = "f2048_tile_128",
            title = "Éclat d'Ambre",
            description = "Forger une tuile 128",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SHARD_IMPACT,
            progressText = { p, _ -> "${p.highestTileEver.coerceAtMost(128)} / 128" },
            isUnlocked = { p, _ -> p.highestTileEver >= 128 }
        ),
        GameBadge(
            id = "f2048_tile_512",
            title = "Alliage Solaire",
            description = "Forger une tuile 512",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.SOLAR_HALO,
            progressText = { p, _ -> "${p.highestTileEver.coerceAtMost(512)} / 512" },
            isUnlocked = { p, _ -> p.highestTileEver >= 512 }
        ),
        GameBadge(
            id = "f2048_tile_2048",
            title = "Pierre Éternelle",
            description = "Forger la mythique tuile 2048",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_DIAMOND,
            progressText = { p, _ -> "${p.highestTileEver.coerceAtMost(2048)} / 2048" },
            isUnlocked = { p, _ -> p.highestTileEver >= 2048 }
        ),
        GameBadge(
            id = "f2048_tile_4096",
            title = "Au-Delà du Mythe",
            description = "Forger une tuile 4096 ou plus",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { p, _ -> "${p.highestTileEver.coerceAtMost(4096)} / 4096" },
            isUnlocked = { p, _ -> p.highestTileEver >= 4096 }
        ),
        GameBadge(
            id = "f2048_merges_50",
            title = "Apprenti Alchimiste",
            description = "Réaliser 50 fusions de cristaux",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CAPSULE_CORE,
            progressText = { p, _ -> "${p.totalMerges.coerceAtMost(50)} / 50" },
            isUnlocked = { p, _ -> p.totalMerges >= 50 }
        ),
        GameBadge(
            id = "f2048_merges_500",
            title = "Maître Forgeron",
            description = "Réaliser 500 fusions de cristaux",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.HAMMER_BLAST,
            progressText = { p, _ -> "${p.totalMerges.coerceAtMost(500)} / 500" },
            isUnlocked = { p, _ -> p.totalMerges >= 500 }
        ),
        GameBadge(
            id = "f2048_merges_2500",
            title = "Grand Alchimiste",
            description = "Réaliser 2 500 fusions de cristaux",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CRYSTAL_HEX,
            progressText = { p, _ -> "${p.totalMerges.coerceAtMost(2500)} / 2500" },
            isUnlocked = { p, _ -> p.totalMerges >= 2500 }
        ),
        GameBadge(
            id = "f2048_seals_10",
            title = "Briseur de Sceaux",
            description = "Briser 10 pierres scellées",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SPECTRAL_SEAL,
            progressText = { p, _ -> "${p.totalSealsBroken.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.totalSealsBroken >= 10 }
        ),
        GameBadge(
            id = "f2048_seals_100",
            title = "Marteau Runique",
            description = "Briser 100 pierres scellées",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.TARGET_CROSSHAIR,
            progressText = { p, _ -> "${p.totalSealsBroken.coerceAtMost(100)} / 100" },
            isUnlocked = { p, _ -> p.totalSealsBroken >= 100 }
        ),
        GameBadge(
            id = "f2048_combo_4",
            title = "Chaîne de Braise",
            description = "Réussir un combo x4 d'affilée",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.COMBO_ORBIT,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(4)} / x4" },
            isUnlocked = { p, _ -> p.maxComboEver >= 4 }
        ),
        GameBadge(
            id = "f2048_combo_8",
            title = "Incandescence",
            description = "Réussir un combo x8 d'affilée",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.LIGHTNING_TWIN,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(8)} / x8" },
            isUnlocked = { p, _ -> p.maxComboEver >= 8 }
        ),
        GameBadge(
            id = "f2048_moves_500",
            title = "Souffle Continu",
            description = "Effectuer 500 glissements dans la Forge",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.ARCHITECT_PRISM,
            progressText = { p, _ -> "${p.totalMoves.coerceAtMost(500)} / 500" },
            isUnlocked = { p, _ -> p.totalMoves >= 500 }
        ),
        GameBadge(
            id = "f2048_boss_1",
            title = "Chasseur de Golem",
            description = "Vaincre votre premier Golem de Métal",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.TITAN_SHIELD,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 1 }
        ),
        GameBadge(
            id = "f2048_boss_6",
            title = "Fléau des Golems",
            description = "Vaincre 6 Golems de Métal",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CROSSED_BLADES,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 6 }
        ),
        GameBadge(
            id = "f2048_boss_12",
            title = "Maître de la Forge",
            description = "Vaincre les 12 Golems de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ROYAL_CROWN,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 12 }
        ),
        GameBadge(
            id = "f2048_lvl_10",
            title = "Premier Atelier",
            description = "Débloquer le niveau 10",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.CHAPTER_GATE,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(10)} / 10" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 10 }
        ),
        GameBadge(
            id = "f2048_lvl_40",
            title = "Alchimiste Confirmé",
            description = "Débloquer le niveau 40",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.STAR_TRIAD,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(40)} / 40" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 40 }
        ),
        GameBadge(
            id = "f2048_lvl_80",
            title = "Gardien du Creuset",
            description = "Débloquer le niveau 80",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CENTURY_CREST,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(80)} / 80" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 80 }
        ),
        GameBadge(
            id = "f2048_lvl_120",
            title = "Citadelle Conquise",
            description = "Atteindre le niveau 120",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.APOTHEOSIS_CROWN,
            progressText = { p, _ -> "${p.highestUnlockedLevel.coerceAtMost(120)} / 120" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 120 }
        ),
        GameBadge(
            id = "f2048_stars_30",
            title = "Étincelles d'Or",
            description = "Cumuler 30 étoiles en campagne",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.STAR_CONSTELLATION,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(30)} / 30 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 30 }
        ),
        GameBadge(
            id = "f2048_stars_180",
            title = "Couronne de Magma",
            description = "Cumuler 180 étoiles en campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.PRISM_ECLIPSE,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(180)} / 180 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 180 }
        ),
        GameBadge(
            id = "f2048_stars_360",
            title = "Perfection Alchimique",
            description = "Obtenir les 360 étoiles de la campagne",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.ETERNAL_PRISM,
            progressText = { p, _ -> "${p.totalStars.coerceAtMost(360)} / 360 ★" },
            isUnlocked = { p, _ -> p.totalStars >= 360 }
        ),
        GameBadge(
            id = "f2048_endless_10k",
            title = "Forge Infinie",
            description = "Atteindre 10 000 pts en Arcade Infini",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.INFINITY_CORE,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(10000)} / 10000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 10000 }
        ),
        GameBadge(
            id = "f2048_endless_40k",
            title = "Légende de la Forge",
            description = "Atteindre 40 000 pts en Arcade Infini",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${p.endlessHighScore.coerceAtMost(40000)} / 40000" },
            isUnlocked = { p, _ -> p.endlessHighScore >= 40000 }
        ),
        GameBadge(
            id = "f2048_games_15",
            title = "Habitué du Creuset",
            description = "Jouer 15 parties au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.DUAL_HALBERDS,
            progressText = { p, _ -> "${p.gamesPlayed.coerceAtMost(15)} / 15" },
            isUnlocked = { p, _ -> p.gamesPlayed >= 15 }
        ),
        GameBadge(
            id = "f2048_themes_5",
            title = "Palette de Braise",
            description = "Débloquer 5 thèmes visuels",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.PALETTE_PRISM,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(5)} / 5" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= 5 }
        ),
        GameBadge(
            id = "f2048_custom_theme",
            title = "Artisan Alchimiste",
            description = "Créer un thème personnalisé",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.THEME_CROWN,
            progressText = { p, _ -> "${p.customThemesCreated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.customThemesCreated >= 1 }
        ),
        GameBadge(
            id = "f2048_streak_7",
            title = "Flamme Éternelle",
            description = "Jouer 7 jours d'affilée",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.FLAME_CHEVRON,
            progressText = { _, streak -> "${streak.coerceAtMost(7)} / 7 j" },
            isUnlocked = { _, streak -> streak >= 7 }
        )
    )

    fun unlockedIds(progress: Fuse2048Progress, bestStreakDays: Int): Set<String> =
        all.filter { it.isUnlocked(progress, bestStreakDays) }.map { it.id }.toSet()
}
