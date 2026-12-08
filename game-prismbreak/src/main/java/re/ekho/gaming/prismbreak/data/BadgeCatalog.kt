package re.ekho.gaming.prismbreak.data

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
    val progressText: (PrismBreakProgress, Int) -> String,
    val isUnlocked: (PrismBreakProgress, Int) -> Boolean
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
            id = "first_break",
            title = "Premier Impact",
            description = "Briser 50 briques au total",
            tier = BadgeTier.BRONZE,
            iconKind = BadgeIconKind.SHARD_IMPACT,
            progressText = { p, _ -> "${p.totalBricksBroken.coerceAtMost(50)} / 50" },
            isUnlocked = { p, _ -> p.totalBricksBroken >= 50 }
        ),
        GameBadge(
            id = "brick_hunter",
            title = "Chasseur de Briques",
            description = "Briser 1 000 briques au total",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.TARGET_CROSSHAIR,
            progressText = { p, _ -> "${p.totalBricksBroken.coerceAtMost(1000)} / 1000" },
            isUnlocked = { p, _ -> p.totalBricksBroken >= 1000 }
        ),
        GameBadge(
            id = "demolisher",
            title = "Démolisseur Suprême",
            description = "Briser 5 000 briques au total",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.HAMMER_BLAST,
            progressText = { p, _ -> "${p.totalBricksBroken.coerceAtMost(5000)} / 5000" },
            isUnlocked = { p, _ -> p.totalBricksBroken >= 5000 }
        ),
        GameBadge(
            id = "titan_slayer",
            title = "Briseur de 10 000",
            description = "Briser 10 000 briques au total",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.NOVA_BURST,
            progressText = { p, _ -> "${p.totalBricksBroken.coerceAtMost(10000)} / 10000" },
            isUnlocked = { p, _ -> p.totalBricksBroken >= 10000 }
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
            id = "combo_master",
            title = "Maître du Combo",
            description = "Réaliser un combo x8 en partie",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.COMBO_ORBIT,
            progressText = { p, _ -> "x${p.maxComboEver.coerceAtMost(8)} / x8" },
            isUnlocked = { p, _ -> p.maxComboEver >= 8 }
        ),
        GameBadge(
            id = "power_collector",
            title = "Aimant à Capsules",
            description = "Capturer 100 bonus en partie",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CAPSULE_CORE,
            progressText = { p, _ -> "${p.totalPowerUpsCollected.coerceAtMost(100)} / 100" },
            isUnlocked = { p, _ -> p.totalPowerUpsCollected >= 100 }
        ),
        GameBadge(
            id = "boss_slayer",
            title = "Tueur de Boss",
            description = "Vaincre au moins un Boss",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CROSSED_BLADES,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 1 }
        ),
        GameBadge(
            id = "boss_legend",
            title = "Chasseur de Titans",
            description = "Vaincre 6 Boss en Campagne ou Infini",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.TITAN_SHIELD,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(6)} / 6" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 6 }
        ),
        GameBadge(
            id = "boss_emperor",
            title = "Empereur des Arènes",
            description = "Vaincre 12 Boss en Campagne ou Infini",
            tier = BadgeTier.PRISM,
            iconKind = BadgeIconKind.DUAL_HALBERDS,
            progressText = { p, _ -> "${p.bossesDefeated.coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> p.bossesDefeated >= 12 }
        ),
        GameBadge(
            id = "campaign_40",
            title = "Maître du Nexus",
            description = "Atteindre le Chapitre V (Niveau 41)",
            tier = BadgeTier.SILVER,
            iconKind = BadgeIconKind.CHAPTER_GATE,
            progressText = { p, _ -> "Niv. ${p.highestUnlockedLevel.coerceAtMost(41)} / 41" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 41 }
        ),
        GameBadge(
            id = "campaign_60",
            title = "Conquérant Singulier",
            description = "Terminer le niveau 60 de Campagne",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.GALAXY_MEDAL,
            progressText = { p, _ -> "${(p.levelStars[60] ?: 0).coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> (p.levelStars[60] ?: 0) >= 1 }
        ),
        GameBadge(
            id = "campaign_80",
            title = "Conquérant d'Obsidienne",
            description = "Atteindre le Chapitre IX (Niveau 81)",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CRYSTAL_HEX,
            progressText = { p, _ -> "Niv. ${p.highestUnlockedLevel.coerceAtMost(81)} / 81" },
            isUnlocked = { p, _ -> p.highestUnlockedLevel >= 81 }
        ),
        GameBadge(
            id = "campaign_100",
            title = "Centurion Prisme",
            description = "Vaincre le Boss du Niveau 100",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.CENTURY_CREST,
            progressText = { p, _ -> "${(p.levelStars[100] ?: 0).coerceAtMost(1)} / 1" },
            isUnlocked = { p, _ -> (p.levelStars[100] ?: 0) >= 1 }
        ),
        GameBadge(
            id = "campaign_120",
            title = "Maître des 12 Chapitres",
            description = "Terminer les 120 niveaux de Campagne",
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
            title = "Survivant Infini",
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
            id = "themes_12",
            title = "Conservateur d'Arènes",
            description = "Débloquer 12 thèmes visuels grâce aux étoiles",
            tier = BadgeTier.GOLD,
            iconKind = BadgeIconKind.SPECTRAL_SEAL,
            progressText = { p, _ -> "${GameThemes.unlockedByStarsCount(p.totalStars).coerceAtMost(12)} / 12" },
            isUnlocked = { p, _ -> GameThemes.unlockedByStarsCount(p.totalStars) >= 12 }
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

    fun unlockedIds(progress: PrismBreakProgress, bestStreakDays: Int = 1): Set<String> {
        return all.filter { it.isUnlocked(progress, bestStreakDays) }.map { it.id }.toSet()
    }
}
