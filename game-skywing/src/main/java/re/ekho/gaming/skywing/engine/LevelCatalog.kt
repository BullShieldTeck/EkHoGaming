package re.ekho.gaming.skywing.engine

import kotlin.math.roundToInt

object LevelCatalog {
    val chapters: List<ChapterMetadata> = listOf(
        ChapterMetadata(1, "Archipel de Brise", "Cieux calmes et portes fixes", "Titan Zéphyr I"),
        ChapterMetadata(2, "Nuages d'Azur", "Premiers piliers oscillants", "Titan Cumulus"),
        ChapterMetadata(3, "Gorges d'Alizé", "Anneaux dorés en haute altitude", "Titan Alizé"),
        ChapterMetadata(4, "Canyons Ascendants", "Courants thermiques porteurs", "Titan Sirocco"),
        ChapterMetadata(5, "Coup de Mistral", "Piliers rapides & bourrasques", "Titan Mistral"),
        ChapterMetadata(6, "Strates Cristallines", "Couloirs étroits et anneaux", "Titan Borée"),
        ChapterMetadata(7, "Mer de Nuages", "Oscillations synchronisées", "Titan Mousson"),
        ChapterMetadata(8, "Tourbillons d'Ambre", "Rafales contraires & ascenseurs", "Titan Tramontane"),
        ChapterMetadata(9, "Pic des Orages", "Ciel électrique haute vélocité", "Titan Foehn"),
        ChapterMetadata(10, "Aube Polaire", "Givre d'altitude & précision", "Titan Aquilon"),
        ChapterMetadata(11, "Vortex Céleste", "Défilé intense des Titans", "Titan Ouragan"),
        ChapterMetadata(12, "Trône des Vents", "Épreuve suprême des Archipels", "Roi Tempête Oméga")
    )

    private val stageNames = listOf(
        "Envol Matinal",
        "Portes d'Écume",
        "Sillage Doré",
        "Courant d'Altitude",
        "Passage Mouvant",
        "Crête Venteuse",
        "Spirale d'Azur",
        "Ligne de Crête",
        "Souffle d'Orage",
        "Citadelle du Titan"
    )

    val allMetadata: List<LevelMetadata> = (1..120).map { number ->
        val chapterIdx = (number - 1) / 10
        val stageIdx = (number - 1) % 10
        val chapter = chapters[chapterIdx]
        val isBoss = stageIdx == 9
        val progress = (number - 1) / 119f

        val gatesTarget = if (isBoss) {
            10 + chapterIdx
        } else {
            (8 + chapterIdx + (stageIdx / 3)).coerceIn(8, 22)
        }
        val scrollSpeed = (0.245f + progress * 0.135f).coerceIn(0.24f, 0.39f)
        val gapHeight = (0.295f - progress * 0.080f).coerceIn(0.205f, 0.30f)

        val movingRatio = when {
            chapterIdx == 0 && !isBoss -> 0f
            chapterIdx == 1 -> 0.25f
            else -> (0.28f + progress * 0.52f).coerceAtMost(0.80f)
        }
        val updraftRatio = when {
            chapterIdx < 3 -> 0.12f
            else -> (0.22f + progress * 0.32f).coerceAtMost(0.55f)
        }
        val ringRatio = 0.65f + (stageIdx % 3) * 0.08f
        val gravityScale = 1f + progress * 0.16f

        val bossHp = if (isBoss) 10 + chapterIdx * 2 else 0
        val base1 = if (isBoss) bossHp * 160 else gatesTarget * 85
        val base2 = if (isBoss) bossHp * 240 else gatesTarget * 145
        val base3 = if (isBoss) bossHp * 340 else gatesTarget * 225

        LevelMetadata(
            number = number,
            chapter = chapter.chapter,
            title = if (isBoss) chapter.bossTitle else "${stageNames[stageIdx]} ${chapter.chapter}.${stageIdx + 1}",
            gatesTarget = gatesTarget,
            scrollSpeed = scrollSpeed,
            gapHeight = gapHeight,
            movingGateRatio = movingRatio,
            updraftRatio = updraftRatio,
            ringRatio = ringRatio.coerceIn(0.5f, 0.9f),
            gravityScale = gravityScale,
            targetScore = base1,
            target2Stars = base2,
            target3Stars = base3,
            isBoss = isBoss,
            bossName = if (isBoss) chapter.bossTitle else "",
            bossHp = bossHp
        )
    }

    fun getLevel(number: Int): LevelMetadata {
        return allMetadata[(number - 1).coerceIn(0, allMetadata.lastIndex)]
    }

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val safeWave = wave.coerceAtLeast(1)
        val archetype = when {
            safeWave % 5 == 0 -> EndlessWaveArchetype.WIND_TITAN_BOSS
            safeWave % 4 == 1 -> EndlessWaveArchetype.SKY_BREEZE
            safeWave % 4 == 2 -> EndlessWaveArchetype.MOVING_PILLARS
            safeWave % 4 == 3 -> EndlessWaveArchetype.UPDRAFT_CANYON
            else -> EndlessWaveArchetype.STORM_GALE
        }
        val isBoss = archetype == EndlessWaveArchetype.WIND_TITAN_BOSS
        val tier = (safeWave - 1) / 5
        val difficulty = ((safeWave - 1) / 25f).coerceIn(0f, 1f)
        val bossName = chapters[tier % chapters.size].bossTitle + if (tier >= chapters.size) " +" else ""
        val bossHp = if (isBoss) (10 + tier * 3).coerceAtMost(36) else 0
        val gatesTarget = if (isBoss) 12 else (8 + (safeWave / 3)).coerceIn(8, 18)

        val movingRatio = when (archetype) {
            EndlessWaveArchetype.SKY_BREEZE -> 0.15f
            EndlessWaveArchetype.MOVING_PILLARS -> 0.80f
            EndlessWaveArchetype.UPDRAFT_CANYON -> 0.35f
            EndlessWaveArchetype.STORM_GALE -> 0.60f
            EndlessWaveArchetype.WIND_TITAN_BOSS -> 0.55f
        }
        val updraftRatio = when (archetype) {
            EndlessWaveArchetype.UPDRAFT_CANYON -> 0.75f
            EndlessWaveArchetype.STORM_GALE -> 0.40f
            else -> 0.25f
        }

        val speedBonus = if (archetype == EndlessWaveArchetype.STORM_GALE) 0.045f else 0f
        val scrollSpeed = (0.26f + difficulty * 0.12f + speedBonus).coerceIn(0.25f, 0.41f)
        val gapHeight = (0.285f - difficulty * 0.07f).coerceIn(0.205f, 0.29f)

        return LevelMetadata(
            number = safeWave,
            chapter = (tier % 12) + 1,
            title = "Vague $safeWave • ${archetype.title}",
            gatesTarget = gatesTarget,
            scrollSpeed = scrollSpeed,
            gapHeight = gapHeight,
            movingGateRatio = movingRatio,
            updraftRatio = updraftRatio,
            ringRatio = 0.72f,
            gravityScale = 1f + difficulty * 0.14f,
            targetScore = gatesTarget * 100,
            target2Stars = gatesTarget * 180,
            target3Stars = gatesTarget * 260,
            isBoss = isBoss,
            bossName = if (isBoss) bossName else "",
            bossHp = bossHp,
            waveArchetype = archetype,
            waveRuleText = archetype.ruleSummary,
            scoreMultiplier = 1f + tier * 0.2f
        )
    }
}
