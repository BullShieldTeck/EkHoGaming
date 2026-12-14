package re.ekho.gaming.poolnova.engine

object LevelCatalog {

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "Salon Émeraude • Paris", "Prise en main et visée fantôme", "Julien « Le Métronome »"),
        ChapterInfo(2, "Lounge Soho • Londres", "Angles de coupe et rebonds sur bande", "Lady Victoria Vance"),
        ChapterInfo(3, "Club Shibuya • Tokyo", "Placement de bille blanche et séries", "Kenji Kuroda"),
        ChapterInfo(4, "Cercle Riviera • Monaco", "Gestion de table ouverte et tactique", "Comtesse Nadia"),
        ChapterInfo(5, "Neon Loft • New York", "Casses puissantes et défense serrée", "Marcus « Downtown » Cole"),
        ChapterInfo(6, "Halles du Port • Amsterdam", "Doubles bandes et dégagements fins", "Soren Van Dijk"),
        ChapterInfo(7, "Palais Velvet • Vienne", "Précision sous pression et snookers", "Maestro Lindemann"),
        ChapterInfo(8, "Tour Marina • Singapour", "Tables complètes face aux pros d'Asie", "Lin Mei-Zhen"),
        ChapterInfo(9, "Arène Cobalt • Séoul", "Enchaînements rapides et contrôle d'effet", "Min-Jun Park"),
        ChapterInfo(10, "Club Mirage • Dubaï", "Duels haute tension en nombre de coups réduit", "Tariq Al-Mansoor"),
        ChapterInfo(11, "Salon Polaire • Reykjavik", "Semi-finales mondiales sur tapis glacial", "Freja Nordström"),
        ChapterInfo(12, "Grand Temple EkHo", "Finale du Club EkHo face aux légendes", "Grand Maître Nova")
    )

    private val stageNames = listOf(
        "Ouverture sur Tapis",
        "Angle d'Or",
        "Duel du Salon",
        "Ligne Fantôme",
        "Rebond Précis",
        "Face-à-Face",
        "Série Jaune",
        "Tactique Noire n°8",
        "Demi-Finale"
    )

    val allMetadata: List<LevelMetadata> = (1..120).map { number ->
        val chapter = ((number - 1) / 10) + 1
        val stageInChapter = ((number - 1) % 10) + 1
        val isBoss = stageInChapter == 10
        val chInfo = chapters[chapter - 1]

        // Stages 3, 6, 9, and 10 (Boss) are full/tactical 8-pool matches vs AI; others are precision shot-limit challenges
        val matchMode = if (isBoss || stageInChapter == 3 || stageInChapter == 6 || stageInChapter == 9) {
            MatchMode.VS_AI
        } else {
            MatchMode.PRECISION_SOLO
        }

        val ballsPerSide = when {
            isBoss -> 7
            matchMode == MatchMode.VS_AI -> when {
                chapter <= 3 -> 4
                chapter <= 7 -> 5
                else -> 7
            }
            chapter == 1 && stageInChapter <= 2 -> 2
            chapter <= 2 -> 3
            chapter <= 5 -> 4
            chapter <= 9 -> 5
            else -> 6
        }

        val blockerReds = if (matchMode == MatchMode.PRECISION_SOLO) {
            when {
                chapter == 1 && stageInChapter <= 2 -> 0
                chapter <= 3 -> 2
                chapter <= 7 -> 3
                else -> 4
            }
        } else {
            ballsPerSide
        }

        val shotLimit = if (matchMode == MatchMode.PRECISION_SOLO) {
            (ballsPerSide + 5 + (if (chapter <= 2) 3 else if (chapter <= 6) 2 else 1)).coerceIn(6, 16)
        } else {
            99
        }

        val aiDispersionRad = when {
            isBoss -> (0.068f - (chapter - 1) * 0.0046f).coerceIn(0.014f, 0.07f)
            else -> (0.095f - (chapter - 1) * 0.0055f).coerceIn(0.024f, 0.095f)
        }

        val baseTarget = 800 + chapter * 190 + stageInChapter * 65 + if (isBoss) 550 else 0
        val target2 = (baseTarget * 1.48f).toInt()
        val target3 = (baseTarget * 2.05f).toInt()

        LevelMetadata(
            number = number,
            chapter = chapter,
            title = if (isBoss) chInfo.bossTitle else stageNames[(stageInChapter - 1) % stageNames.size],
            matchMode = matchMode,
            isBoss = isBoss,
            bossName = if (isBoss) chInfo.bossTitle else "",
            ballsPerSide = ballsPerSide,
            blockerReds = blockerReds,
            shotLimit = shotLimit,
            aiDispersionRad = aiDispersionRad,
            targetScore = baseTarget,
            target2Stars = target2,
            target3Stars = target3,
            scoreMultiplier = 1f + (chapter - 1) * 0.08f
        )
    }

    fun get(levelNumber: Int): LevelMetadata =
        allMetadata[(levelNumber - 1).coerceIn(0, allMetadata.lastIndex)]

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val safeWave = wave.coerceAtLeast(1)
        val archetype = when {
            safeWave % 5 == 0 -> EndlessWaveArchetype.CHAMPION_BOSS
            else -> when ((safeWave - 1) % 5) {
                0 -> EndlessWaveArchetype.OPEN_BREAK
                1 -> EndlessWaveArchetype.SPEED_RACK
                2 -> EndlessWaveArchetype.TACTICAL_CUSHION
                3 -> EndlessWaveArchetype.PRECISION_DUEL
                else -> EndlessWaveArchetype.GRAND_MASTERS
            }
        }
        val isBoss = archetype == EndlessWaveArchetype.CHAMPION_BOSS
        val bossIndex = ((safeWave / 5) - 1).coerceAtLeast(0) % chapters.size
        val bossName = if (isBoss) chapters[bossIndex].bossTitle else ""

        val ballsPerSide = when {
            isBoss -> 7
            safeWave == 1 -> 4
            safeWave <= 3 -> 5
            safeWave <= 5 -> 6
            else -> 7
        }
        val aiDispersionRad = when {
            isBoss -> (0.045f - safeWave * 0.0012f).coerceIn(0.012f, 0.045f)
            else -> (0.085f - safeWave * 0.003f).coerceIn(0.018f, 0.085f)
        }
        val scoreMult = 1f + (safeWave - 1) * 0.12f + if (isBoss) 0.25f else 0f

        return LevelMetadata(
            number = safeWave,
            chapter = ((safeWave - 1) % 12) + 1,
            title = if (isBoss) "Champion • $bossName" else "Table $safeWave • ${archetype.title}",
            matchMode = MatchMode.VS_AI,
            isBoss = isBoss,
            bossName = bossName,
            ballsPerSide = ballsPerSide,
            blockerReds = ballsPerSide,
            shotLimit = 99,
            aiDispersionRad = aiDispersionRad,
            targetScore = 1000 * safeWave,
            target2Stars = 1500 * safeWave,
            target3Stars = 2200 * safeWave,
            scoreMultiplier = scoreMult,
            waveArchetype = archetype
        )
    }

    fun localTwoPlayerLevel(): LevelMetadata = LevelMetadata(
        number = 1,
        chapter = 1,
        title = "Duel Local J1 vs J2",
        matchMode = MatchMode.LOCAL_2P,
        isBoss = false,
        ballsPerSide = 7,
        blockerReds = 7,
        shotLimit = 99,
        aiDispersionRad = 0f,
        targetScore = 1000,
        target2Stars = 1500,
        target3Stars = 2200,
        scoreMultiplier = 1f
    )
}
