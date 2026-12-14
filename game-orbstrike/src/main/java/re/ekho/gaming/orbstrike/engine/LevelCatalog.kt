package re.ekho.gaming.orbstrike.engine

object LevelCatalog {

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "Baie des Aurores", "Premiers tirs et rebonds sur les récifs", "Corailis l'Éveillé"),
        ChapterInfo(2, "Lagune de Cristal", "Introduction des chutes en cascade", "Madrépore Azur"),
        ChapterInfo(3, "Récifs de Basalte", "Apparition des Orbes de Pierre à 2 coups", "Golem des Marées"),
        ChapterInfo(4, "Atoll Prismatique", "Orbes Arc-en-ciel et tirs en angle", "Prismax le Miroir"),
        ChapterInfo(5, "Courants Solaires", "Bombes Solaires 3×3 et nuées denses", "Héliocorail"),
        ChapterInfo(6, "Fosse Électrique", "Éclairs horizontaux et réactions en chaîne", "Voltaria des Abysses"),
        ChapterInfo(7, "Archipel des Brumes", "5 couleurs élémentaires et descentes rythmées", "Nébuleuse Marine"),
        ChapterInfo(8, "Sanctuaire d'Ambre", "Formations en arches et piliers de pierre", "Bastion d'Écume"),
        ChapterInfo(9, "Détroit Boréal", "Vagues rapides et cascades stratégiques", "Boréalis l'Ancien"),
        ChapterInfo(10, "Cratère Luminescent", "6 couleurs et précision millimétrée", "Magma-Corail"),
        ChapterInfo(11, "Citadelle des Phares", "Défense ultime contre les nuées compactes", "Léviathan de Verre"),
        ChapterInfo(12, "Cœur de l'Archipel", "Épreuve finale pour libérer les Lumières", "Archon des Lumières")
    )

    private val stageNames = listOf(
        "Brise Côtière", "Reflet d'Opale", "Crête d'Écume", "Sillage Solaire",
        "Voûte de Corail", "Spirale Boréale", "Récif Suspendu", "Foudre Marine",
        "Bastion de Cristal"
    )

    val allMetadata: List<LevelMetadata> = (1..120).map { number ->
        val chapter = ((number - 1) / 10) + 1
        val stageInChapter = ((number - 1) % 10) + 1
        val isBoss = stageInChapter == 10
        val chInfo = chapters[chapter - 1]

        val colorCount = when {
            chapter <= 2 -> 4
            chapter <= 6 -> 5
            else -> 6
        }
        val initialRows = when {
            isBoss -> (5 + (chapter / 4)).coerceAtMost(7)
            chapter == 1 && stageInChapter <= 3 -> 4
            chapter <= 4 -> 5
            chapter <= 8 -> 6
            else -> 7
        }
        val stoneRatio = when {
            chapter <= 2 -> 0f
            chapter <= 4 -> 0.08f
            chapter <= 7 -> 0.14f
            chapter <= 10 -> 0.18f
            else -> 0.22f
        }
        val bossHp = if (isBoss) (5 + (chapter * 7) / 12).coerceIn(5, 12) else 0
        val shotLimit = when {
            isBoss -> (28 + chapter).coerceAtMost(40)
            chapter <= 2 -> 26 + stageInChapter
            chapter <= 6 -> 28 + (stageInChapter / 2)
            else -> 30 + (stageInChapter / 2)
        }
        val descentInterval = when {
            chapter <= 2 -> 7
            chapter <= 5 -> 6
            chapter <= 9 -> 5
            else -> 4
        }
        val targetOrbs = if (isBoss) {
            bossHp * 4
        } else {
            (18 + chapter * 3 + stageInChapter * 2).coerceAtMost(72)
        }
        val baseTarget = 1100 + chapter * 260 + stageInChapter * 95 + if (isBoss) 650 else 0
        val target2 = (baseTarget * 1.55f).toInt()
        val target3 = (baseTarget * 2.15f).toInt()

        LevelMetadata(
            number = number,
            chapter = chapter,
            title = if (isBoss) chInfo.bossTitle else stageNames[(stageInChapter - 1) % stageNames.size],
            isBoss = isBoss,
            bossName = if (isBoss) chInfo.bossTitle else "",
            bossHp = bossHp,
            colorCount = colorCount,
            initialRows = initialRows,
            shotLimit = shotLimit,
            descentInterval = descentInterval,
            stoneRatio = stoneRatio,
            targetOrbs = targetOrbs,
            targetScore = baseTarget,
            target2Stars = target2,
            target3Stars = target3,
            startRainbowCharges = if (chapter >= 4 || isBoss) 1 else 1,
            startBombCharges = if (chapter >= 2 || isBoss) 1 else 0,
            startLightningCharges = if (chapter >= 5 || isBoss) 1 else 0,
            scoreMultiplier = 1f + (chapter - 1) * 0.08f
        )
    }

    fun get(levelNumber: Int): LevelMetadata =
        allMetadata[(levelNumber - 1).coerceIn(0, allMetadata.lastIndex)]

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val safeWave = wave.coerceAtLeast(1)
        val archetype = when {
            safeWave % 5 == 0 -> EndlessWaveArchetype.TITAN_BOSS
            else -> when ((safeWave - 1) % 6) {
                0 -> EndlessWaveArchetype.CORAL_DRIFT
                1 -> EndlessWaveArchetype.CASCADE_RUSH
                2 -> EndlessWaveArchetype.STONE_REEF
                3 -> EndlessWaveArchetype.SOLAR_TIDE
                else -> EndlessWaveArchetype.PRISM_STORM
            }
        }
        val isBoss = archetype == EndlessWaveArchetype.TITAN_BOSS
        val bossIndex = ((safeWave / 5) - 1).coerceAtLeast(0) % chapters.size
        val bossName = if (isBoss) chapters[bossIndex].bossTitle else ""
        val bossHp = if (isBoss) (6 + safeWave / 5).coerceAtMost(14) else 0

        val colorCount = when {
            archetype == EndlessWaveArchetype.PRISM_STORM -> 6
            safeWave <= 2 -> 4
            safeWave <= 6 -> 5
            else -> 6
        }
        val initialRows = (4 + (safeWave / 3)).coerceIn(4, 7)
        val stoneRatio = when (archetype) {
            EndlessWaveArchetype.STONE_REEF -> (0.16f + safeWave * 0.01f).coerceAtMost(0.28f)
            EndlessWaveArchetype.TITAN_BOSS -> 0.14f
            else -> if (safeWave >= 4) 0.08f else 0f
        }
        val descentInterval = when (archetype) {
            EndlessWaveArchetype.SOLAR_TIDE -> 4
            EndlessWaveArchetype.TITAN_BOSS -> 5
            else -> (6 - safeWave / 6).coerceIn(4, 6)
        }
        val targetOrbs = if (isBoss) bossHp * 4 else (22 + safeWave * 4).coerceAtMost(75)
        val scoreMult = 1f + (safeWave - 1) * 0.12f + if (archetype == EndlessWaveArchetype.PRISM_STORM) 0.25f else 0f

        return LevelMetadata(
            number = safeWave,
            chapter = ((safeWave - 1) % 12) + 1,
            title = if (isBoss) "Titan • $bossName" else "Vague $safeWave • ${archetype.title}",
            isBoss = isBoss,
            bossName = bossName,
            bossHp = bossHp,
            colorCount = colorCount,
            initialRows = initialRows,
            shotLimit = 999,
            descentInterval = descentInterval,
            stoneRatio = stoneRatio,
            targetOrbs = targetOrbs,
            targetScore = 1000 * safeWave,
            target2Stars = 1500 * safeWave,
            target3Stars = 2200 * safeWave,
            startRainbowCharges = 1,
            startBombCharges = 1,
            startLightningCharges = 1,
            scoreMultiplier = scoreMult,
            waveArchetype = archetype
        )
    }
}
