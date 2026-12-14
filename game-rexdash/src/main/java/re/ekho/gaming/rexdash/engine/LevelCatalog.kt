package re.ekho.gaming.rexdash.engine

object LevelCatalog {

    val chapters: List<ChapterMetadata> = listOf(
        ChapterMetadata(1, "Canyon Néon", "Pistes cybernétiques et premiers cactus laser", "Méca-Raptor Alpha"),
        ChapterMetadata(2, "Dunes Cyber-Crétacées", "Sables synthétiques et envols de ptérodactyles", "Tricéra-Tank MK-II"),
        ChapterMetadata(3, "Plateau d'Ambre", "Gisements fossiles et rochers magnétiques", "Stégo-Laser IV"),
        ChapterMetadata(4, "Vallée des Geysers", "Vents solaires et escadrilles rasantes", "Ptéro-Drone Oméga"),
        ChapterMetadata(5, "Jungle de Silicium", "Végétation laser dense et séries rapides", "Ankylo-Forteresse"),
        ChapterMetadata(6, "Désert Pourpre", "Crépuscules électriques et rafales de cactus", "Spino-Réacteur VI"),
        ChapterMetadata(7, "Faille Obsidienne", "Rochers géants et piquées aériennes", "Carno-Turbo VII"),
        ChapterMetadata(8, "Oasis Holographique", "Mirages néon et pluie de météores d'énergie", "Parasaur-Prisme"),
        ChapterMetadata(9, "Plaine Solaire", "Chaleur intense et sprint supersonique", "Bronto-Colosse IX"),
        ChapterMetadata(10, "Cratère Plasma", "Champ gravitationnel et pièges croisés", "Allo-Vortex X"),
        ChapterMetadata(11, "Horizon Synthwave", "Autoroute laser vers la citadelle du Crétacé", "Giga-Mecha XI"),
        ChapterMetadata(12, "Cœur Cyber-Crétacé", "Épreuve ultime face au roi mécanique", "Méga-T-Rex Suprême")
    )

    private val missionTitles = listOf(
        "Échauffement Néon",
        "Sentier des Cactus",
        "Ombre Ailée",
        "Champs de Rochers",
        "Double Haie Laser",
        "Vol Rasant",
        "Sprint Crépusculaire",
        "Slalom Fossile",
        "Tempête du Crétacé",
        "Méca-Dino Boss"
    )

    val allMetadata: List<LevelMetadata> = (1..120).map { level ->
        val chapter = ((level - 1) / 10) + 1
        val indexInChapter = (level - 1) % 10
        val isBoss = level % 10 == 0
        val chapterInfo = chapters[chapter - 1]
        val difficulty = (level - 1) / 119f

        val targetDistanceMeters = if (isBoss) {
            850 + chapter * 50
        } else {
            (320 + level * 7 + indexInChapter * 12).coerceIn(320, 1280)
        }

        val baseSpeed = (0.42f + difficulty * 0.34f + indexInChapter * 0.006f).coerceIn(0.42f, 0.80f)
        val pteroRatio = when {
            level <= 2 -> 0f
            level <= 6 -> 0.16f
            else -> (0.20f + difficulty * 0.22f).coerceIn(0.16f, 0.42f)
        }
        val clusterRatio = if (level <= 3) 0f else (0.12f + difficulty * 0.22f).coerceIn(0.10f, 0.34f)
        val boulderRatio = if (level <= 1) 0f else (0.12f + difficulty * 0.16f).coerceIn(0.10f, 0.28f)

        val bossHp = if (isBoss) (4 + chapter).coerceIn(5, 16) else 0
        val baseScore = if (isBoss) {
            2400 + chapter * 380
        } else {
            targetDistanceMeters * 6 + 400
        }
        val targetScore = baseScore
        val target2Stars = (targetScore * 1.24f).toInt()
        val target3Stars = (targetScore * 1.50f).toInt()

        LevelMetadata(
            number = level,
            chapter = chapter,
            title = if (isBoss) chapterInfo.bossTitle else missionTitles[indexInChapter],
            targetDistanceMeters = targetDistanceMeters,
            baseSpeed = baseSpeed,
            pteroRatio = pteroRatio,
            clusterRatio = clusterRatio,
            boulderRatio = boulderRatio,
            targetScore = targetScore,
            target2Stars = target2Stars,
            target3Stars = target3Stars,
            isBoss = isBoss,
            bossName = if (isBoss) chapterInfo.bossTitle else "",
            bossHp = bossHp
        )
    }

    fun getLevel(number: Int): LevelMetadata {
        return allMetadata[(number - 1).coerceIn(0, allMetadata.lastIndex)]
    }

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val safeWave = wave.coerceAtLeast(1)
        val isBoss = safeWave % 5 == 0
        val archetype = when {
            isBoss -> EndlessWaveArchetype.MECHA_BOSS
            else -> when ((safeWave - 1) % 5) {
                0 -> EndlessWaveArchetype.CACTUS_CANYON
                1 -> EndlessWaveArchetype.PTERO_SKIES
                2 -> EndlessWaveArchetype.FOSSIL_RUSH
                else -> EndlessWaveArchetype.SOLAR_SURGE
            }
        }
        val tier = (safeWave - 1) / 5
        val scale = (safeWave - 1).coerceAtMost(40) / 40f
        val bossIndex = ((safeWave / 5 - 1).coerceAtLeast(0)) % chapters.size
        val bossTitle = if (isBoss) "${chapters[bossIndex].bossTitle} MK-${tier + 1}" else ""

        val targetDistanceMeters = if (isBoss) {
            900 + tier * 100
        } else {
            (380 + safeWave * 28).coerceAtMost(960)
        }

        val baseSpeed = (0.46f + scale * 0.36f + if (archetype == EndlessWaveArchetype.SOLAR_SURGE) 0.06f else 0f)
            .coerceIn(0.46f, 0.88f)
        val pteroRatio = when (archetype) {
            EndlessWaveArchetype.PTERO_SKIES -> (0.48f + scale * 0.14f).coerceAtMost(0.62f)
            EndlessWaveArchetype.CACTUS_CANYON -> 0.16f
            else -> (0.24f + scale * 0.16f).coerceAtMost(0.42f)
        }
        val clusterRatio = when (archetype) {
            EndlessWaveArchetype.CACTUS_CANYON -> 0.32f
            else -> (0.16f + scale * 0.18f).coerceAtMost(0.34f)
        }
        val boulderRatio = when (archetype) {
            EndlessWaveArchetype.FOSSIL_RUSH -> 0.32f
            else -> 0.16f
        }
        val bossHp = if (isBoss) (6 + tier * 2).coerceIn(6, 18) else 0
        val scoreMult = 1f + tier * 0.18f

        return LevelMetadata(
            number = safeWave,
            chapter = bossIndex + 1,
            title = "Vague $safeWave • ${archetype.title}",
            targetDistanceMeters = targetDistanceMeters,
            baseSpeed = baseSpeed,
            pteroRatio = pteroRatio,
            clusterRatio = clusterRatio,
            boulderRatio = boulderRatio,
            targetScore = (1800 * scoreMult).toInt(),
            target2Stars = (2500 * scoreMult).toInt(),
            target3Stars = (3300 * scoreMult).toInt(),
            isBoss = isBoss,
            bossName = bossTitle,
            bossHp = bossHp,
            waveArchetype = archetype,
            waveRuleText = archetype.ruleSummary,
            scoreMultiplier = scoreMult
        )
    }
}
