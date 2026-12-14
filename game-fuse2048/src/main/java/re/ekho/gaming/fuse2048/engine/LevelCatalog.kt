package re.ekho.gaming.fuse2048.engine

object LevelCatalog {

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "Atelier de l'Étincelle", "Premières fusions de cristaux bruts", "Golem de Cuivre"),
        ChapterInfo(2, "Fourneau d'Ambre", "Apparition des premiers sceaux de pierre", "Golem de Bronze"),
        ChapterInfo(3, "Creuset d'Argent", "Combos en chaîne et tuiles 128", "Golem d'Argent"),
        ChapterInfo(4, "Enclume de Basalte", "Pierres scellées et fusions 256", "Golem de Fer"),
        ChapterInfo(5, "Galerie de Braise", "Sceaux renforcés et rythme accru", "Golem d'Acier"),
        ChapterInfo(6, "Forge de Cobalt", "Maîtrise du 512 et tactiques de jokers", "Golem de Cobalt"),
        ChapterInfo(7, "Sanctuaire d'Obsidienne", "Sceaux doubles et hautes températures", "Golem d'Obsidienne"),
        ChapterInfo(8, "Hall du Titane", "Précision chirurgicale en espace réduit", "Golem de Titane"),
        ChapterInfo(9, "Chambre du Mercure", "Ascension vers la relique 1024", "Golem de Mercure"),
        ChapterInfo(10, "Cœur d'Orichalque", "Épreuves d'alchimie supérieure", "Golem d'Orichalque"),
        ChapterInfo(11, "Tour du Phénix", "Forger la mythique tuile 2048", "Golem de Platine"),
        ChapterInfo(12, "Citadelle de la Pierre Éternelle", "Ultime creuset des Maîtres Alchimistes", "Golem Éternel")
    )

    private val levelTitles = listOf(
        "Éclat Brut",
        "Alliage Pur",
        "Souffle de Braise",
        "Sceau Fendu",
        "Veine Dorée",
        "Chaleur Vive",
        "Lingot Runique",
        "Équilibre Parfait",
        "Creuset Ardent",
        "Épreuve du Golem"
    )

    val allMetadata: List<LevelMetadata> = (1..120).map { level ->
        val chapter = (level - 1) / 10 + 1
        val posInChapter = (level - 1) % 10 + 1
        val isBoss = posInChapter == 10
        val chInfo = chapters[chapter - 1]

        val targetTile = when {
            isBoss -> when (chapter) {
                1 -> 64
                2, 3 -> 128
                4, 5 -> 256
                6, 7, 8 -> 512
                9, 10 -> 1024
                else -> 2048
            }
            chapter == 1 -> if (posInChapter <= 5) 64 else 128
            chapter == 2 -> 128
            chapter == 3 -> if (posInChapter <= 5) 128 else 256
            chapter in 4..5 -> 256
            chapter in 6..8 -> 512
            chapter in 9..10 -> 1024
            else -> 2048
        }

        val initialSeals = when {
            isBoss -> (1 + chapter / 4).coerceAtMost(3)
            chapter == 1 -> 0
            chapter == 2 -> if (posInChapter % 2 == 0) 1 else 0
            chapter in 3..5 -> if (posInChapter % 2 == 0) 2 else 1
            chapter in 6..9 -> if (posInChapter % 3 == 0) 3 else 2
            else -> if (posInChapter % 2 == 0) 3 else 2
        }

        val sealHp = if (chapter >= 7 && (posInChapter >= 6 || isBoss)) 2 else 1
        val bossHp = if (isBoss) (5 + chapter).coerceIn(6, 17) else 0
        val bossThreshold = if (chapter <= 6) 32 else 64

        val baseScore = when (targetTile) {
            64 -> 420
            128 -> 950
            256 -> 2100
            512 -> 4600
            1024 -> 9800
            else -> 19500
        } + (chapter - 1) * 180 + posInChapter * 45

        val targetScore = if (isBoss) (baseScore * 0.9f).toInt() else baseScore
        val target2Stars = (targetScore * 1.35f).toInt().coerceAtLeast(targetScore + 250)
        val target3Stars = (targetScore * 1.85f).toInt().coerceAtLeast(target2Stars + 400)

        val subtitle = when {
            isBoss -> "Boss • Fusions ≥ $bossThreshold pour briser le Golem ($bossHp PV)"
            initialSeals > 0 -> "Forgez $targetTile & brisez $initialSeals sceau${if (initialSeals > 1) "x" else ""}"
            else -> "Forgez la relique $targetTile"
        }

        LevelMetadata(
            number = level,
            chapter = chapter,
            title = if (isBoss) chInfo.bossTitle else levelTitles[posInChapter - 1],
            subtitle = subtitle,
            targetTile = targetTile,
            targetSeals = initialSeals,
            initialSeals = initialSeals,
            sealHp = sealHp,
            targetScore = targetScore,
            target2Stars = target2Stars,
            target3Stars = target3Stars,
            startingUndo = if (isBoss) 3 else 2,
            startingHammer = if (chapter >= 4 || isBoss) 2 else 1,
            startingSwap = if (chapter >= 6 || isBoss) 2 else 1,
            isBoss = isBoss,
            bossName = if (isBoss) chInfo.bossTitle else "",
            bossHp = bossHp,
            bossDamageThreshold = bossThreshold,
            scoreMultiplier = 1f + (chapter - 1) * 0.08f
        )
    }

    fun getMetadata(levelNumber: Int): LevelMetadata =
        allMetadata[(levelNumber - 1).coerceIn(0, allMetadata.lastIndex)]

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val w = wave.coerceAtLeast(1)
        val cycle = (w - 1) % 5
        val tier = (w - 1) / 5
        val archetype = when (cycle) {
            0 -> EndlessWaveArchetype.ALCHEMIST_FORGE
            1 -> EndlessWaveArchetype.RUNIC_SEALS
            2 -> EndlessWaveArchetype.CHAIN_SURGE
            3 -> EndlessWaveArchetype.TITAN_CRUCIBLE
            else -> EndlessWaveArchetype.BOSS_GOLEM
        }

        val isBoss = archetype == EndlessWaveArchetype.BOSS_GOLEM
        val targetTile = when (w) {
            1 -> 128
            2 -> 256
            3 -> 256
            4 -> 512
            5 -> 512
            6 -> 1024
            7 -> 1024
            8 -> 2048
            9 -> 2048
            10 -> 2048
            else -> (2048 shl ((w - 10) / 3).coerceAtMost(3))
        }
        val mergesTarget = when (archetype) {
            EndlessWaveArchetype.ALCHEMIST_FORGE -> 14 + tier * 6
            EndlessWaveArchetype.RUNIC_SEALS -> 16 + tier * 5
            EndlessWaveArchetype.CHAIN_SURGE -> 22 + tier * 7
            EndlessWaveArchetype.TITAN_CRUCIBLE -> 26 + tier * 8
            EndlessWaveArchetype.BOSS_GOLEM -> 0
        }
        val seals = when (archetype) {
            EndlessWaveArchetype.RUNIC_SEALS -> (2 + tier).coerceAtMost(4)
            EndlessWaveArchetype.BOSS_GOLEM -> (1 + tier).coerceAtMost(3)
            else -> 0
        }
        val sealHp = if (w >= 7) 2 else 1
        val bossIdx = (w / 5 - 1).coerceAtLeast(0) % chapters.size
        val bossName = if (isBoss) chapters[bossIdx].bossTitle else ""
        val bossHp = if (isBoss) (6 + tier * 3).coerceAtMost(24) else 0
        val bossThreshold = if (w <= 5) 32 else 64
        val mult = 1f + (w - 1) * 0.12f

        val subtitle = when (archetype) {
            EndlessWaveArchetype.ALCHEMIST_FORGE -> "Atteignez $targetTile ou $mergesTarget fusions"
            EndlessWaveArchetype.RUNIC_SEALS -> "Brisez les $seals sceaux runiques"
            EndlessWaveArchetype.CHAIN_SURGE -> "Réalisez $mergesTarget fusions en chaîne"
            EndlessWaveArchetype.TITAN_CRUCIBLE -> "Forgez $targetTile ou $mergesTarget fusions"
            EndlessWaveArchetype.BOSS_GOLEM -> "Vainquez $bossName ($bossHp PV • fusions ≥ $bossThreshold)"
        }

        return LevelMetadata(
            number = w,
            chapter = ((w - 1) % 12) + 1,
            title = "Vague $w • ${archetype.badgeLabel}",
            subtitle = subtitle,
            targetTile = targetTile,
            targetSeals = seals,
            initialSeals = seals,
            sealHp = sealHp,
            targetScore = 1000 * w,
            target2Stars = 1500 * w,
            target3Stars = 2200 * w,
            startingUndo = 2,
            startingHammer = 1,
            startingSwap = 1,
            isBoss = isBoss,
            bossName = bossName,
            bossHp = bossHp,
            bossDamageThreshold = bossThreshold,
            scoreMultiplier = mult,
            waveArchetype = archetype,
            endlessWaveMergesTarget = mergesTarget
        )
    }
}
