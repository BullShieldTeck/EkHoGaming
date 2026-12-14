package re.ekho.gaming.gridduel.engine

data class ChapterInfo(
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val bossTitle: String
)

object LevelCatalog {
    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "Vestibule d'Obsidienne", "Premiers duels tactiques 3×3", "Oracle Novice"),
        ChapterInfo(2, "Cadran de Quartz", "Fourches doubles & grilles 4×4", "Gardien Prismatique"),
        ChapterInfo(3, "Damier d'Ébène", "Cases verrouillées & contre-attaques", "Maître des Diagonales"),
        ChapterInfo(4, "Sanctuaire des Forks", "Minimax complet sur grilles 3×3", "Stratège Écarlate"),
        ChapterInfo(5, "Arène Miroir", "Ouvertures asymétriques & 4×4 Blocs", "Sphinx d'Argent"),
        ChapterInfo(6, "Bastion de Verre", "Alignements de 4 & verrouillages", "Sentinelle d'Or"),
        ChapterInfo(7, "Croisée des Sages", "Oracles implacables & Best-of-3", "Archonte Cyan"),
        ChapterInfo(8, "Labyrinthe Tactique", "Puzzles 3×3 & arènes 4×4 serrées", "Titan d'Onyx"),
        ChapterInfo(9, "Tour des Oracles", "Anticipation à haute profondeur", "Prophète Boréal"),
        ChapterInfo(10, "Citadelle Alpha-Bêta", "Défenses d'acier & précision pure", "Souverain Cobalt"),
        ChapterInfo(11, "Chambre de Platine", "Maîtrise absolue des deux formats", "Grand Inquisiteur"),
        ChapterInfo(12, "Trône du Grand Maître", "Épreuve suprême des 12 Oracles", "Oracle Suprême")
    )

    // Verified tactical 3x3 openings where X has a forced win even against full-depth unbeatable Minimax.
    private val winningTacticalOpenings3x3: List<Pair<List<Pair<Int, Int>>, List<Pair<Int, Int>>>> = listOf(
        listOf(1 to 1) to listOf(1 to 0),
        listOf(0 to 0) to listOf(1 to 0),
        listOf(2 to 2) to listOf(2 to 1),
        listOf(1 to 1) to listOf(0 to 1),
        listOf(0 to 2) to listOf(1 to 2),
        listOf(2 to 0) to listOf(1 to 0),
        listOf(1 to 1) to listOf(2 to 1),
        listOf(1 to 1) to listOf(1 to 2)
    )

    private val blockedPatterns4x4: List<List<Pair<Int, Int>>> = listOf(
        emptyList(),
        listOf(0 to 0, 3 to 3),
        listOf(3 to 0, 0 to 3),
        listOf(1 to 0, 2 to 3),
        listOf(0 to 1, 3 to 2),
        listOf(0 to 0, 3 to 0, 0 to 3, 3 to 3),
        listOf(1 to 1, 2 to 2)
    )

    val allMetadata: List<LevelMetadata> = (1..120).map { level ->
        buildCampaignMetadata(level)
    }

    fun forLevel(level: Int): LevelMetadata =
        allMetadata[(level - 1).coerceIn(0, allMetadata.lastIndex)]

    fun tacticalOpening3x3(seed: Int): Pair<List<Pair<Int, Int>>, List<Pair<Int, Int>>> =
        winningTacticalOpenings3x3[seed.mod(winningTacticalOpenings3x3.size)]

    fun blockedPattern4x4(seed: Int): List<Pair<Int, Int>> =
        blockedPatterns4x4[seed.mod(blockedPatterns4x4.size)]

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val w = wave.coerceAtLeast(1)
        val ch = chapters[(w - 1) % chapters.size]
        val archetype = when {
            w % 5 == 0 -> EndlessWaveArchetype.BOSS_MASTER
            w % 5 == 2 -> EndlessWaveArchetype.RAPID_3X3
            w % 5 == 3 -> EndlessWaveArchetype.TACTICAL_4X4
            w % 5 == 4 -> EndlessWaveArchetype.BLOCKED_4X4
            else -> EndlessWaveArchetype.CLASSIC_3X3
        }
        val isBoss = archetype == EndlessWaveArchetype.BOSS_MASTER
        val gridSize = when (archetype) {
            EndlessWaveArchetype.CLASSIC_3X3, EndlessWaveArchetype.RAPID_3X3 -> 3
            EndlessWaveArchetype.TACTICAL_4X4, EndlessWaveArchetype.BLOCKED_4X4, EndlessWaveArchetype.BOSS_MASTER -> 4
        }
        val winLength = 3
        val aiMaxDepth = when (archetype) {
            EndlessWaveArchetype.CLASSIC_3X3, EndlessWaveArchetype.RAPID_3X3 -> 9
            EndlessWaveArchetype.TACTICAL_4X4 -> if (w >= 8) 5 else 4
            EndlessWaveArchetype.BLOCKED_4X4 -> 5
            EndlessWaveArchetype.BOSS_MASTER -> 5
        }
        val aiTier = when {
            isBoss || archetype == EndlessWaveArchetype.CLASSIC_3X3 || archetype == EndlessWaveArchetype.RAPID_3X3 ->
                AiTier.GRANDMASTER
            w >= 8 -> AiTier.GRANDMASTER
            else -> AiTier.MASTER
        }
        val blockedCells = when (archetype) {
            EndlessWaveArchetype.BLOCKED_4X4 -> blockedPatterns4x4[1 + ((w - 1) % (blockedPatterns4x4.size - 1))]
            EndlessWaveArchetype.BOSS_MASTER -> blockedPatterns4x4[1 + ((w / 5) % (blockedPatterns4x4.size - 1))]
            else -> emptyList()
        }
        val (preX, preO) = if (archetype == EndlessWaveArchetype.RAPID_3X3) {
            tacticalOpening3x3(w)
        } else {
            emptyList<Pair<Int, Int>>() to emptyList()
        }
        val scoreMult = (1f + ((w - 1) / 3) * 0.15f).coerceAtMost(2.5f)
        val bossHp = if (isBoss) 2 else 0
        val subtitle = when (archetype) {
            EndlessWaveArchetype.CLASSIC_3X3 ->
                "3×3 Classique • Minimax imbattable (Victoire ou Nul qualifie !)"
            EndlessWaveArchetype.RAPID_3X3 ->
                "3×3 Rapide • Ouverture tactique face au Minimax complet"
            EndlessWaveArchetype.TACTICAL_4X4 ->
                "4×4 Tactique • Alignez 3 symboles avant l'Oracle"
            EndlessWaveArchetype.BLOCKED_4X4 ->
                "4×4 Blocs • Cases d'obsidienne verrouillées"
            EndlessWaveArchetype.BOSS_MASTER ->
                "Grand Maître ${ch.bossTitle} • Best-of-3 manches !"
        }

        return LevelMetadata(
            number = w,
            chapter = ch.chapter,
            chapterTitle = ch.title,
            title = if (isBoss) "Vague $w • ${ch.bossTitle}" else "Vague $w • ${archetype.badgeLabel}",
            subtitle = subtitle,
            gridSize = gridSize,
            winLength = winLength,
            aiTier = aiTier,
            aiMaxDepth = aiMaxDepth,
            blockedCells = blockedCells,
            prefilledX = preX,
            prefilledO = preO,
            isBoss = isBoss,
            bossName = if (isBoss) ch.bossTitle else "",
            bossHp = bossHp,
            targetScore = 400 + w * 40,
            target2Stars = 700 + w * 60,
            target3Stars = 1000 + w * 90,
            startHints = 2,
            waveArchetype = archetype,
            scoreMultiplier = scoreMult
        )
    }

    private fun buildCampaignMetadata(level: Int): LevelMetadata {
        val chapter = ((level - 1) / 10) + 1
        val ch = chapters[(chapter - 1).coerceIn(0, chapters.lastIndex)]
        val inChapter = ((level - 1) % 10) + 1
        val isBoss = (inChapter == 10)

        // Chapters 1-3: progressive 3x3 depth-2 (fork-winnable) & 4x4 Alpha-Beta
        // Chapters 4-12: 3x3 uses full Minimax (depth=9) with verified tactical openings,
        // and 4x4 uses Alpha-Beta depth 4-5 with optional blocked cells.
        val is3x3 = when {
            isBoss -> false
            chapter <= 3 -> inChapter in listOf(1, 2, 3, 7, 8)
            else -> inChapter in listOf(1, 2, 5, 7)
        }
        val gridSize = if (is3x3) 3 else 4
        val winLength = when {
            is3x3 -> 3
            !isBoss && inChapter == 9 && chapter >= 4 -> 4
            else -> 3
        }

        val aiMaxDepth = when {
            is3x3 && chapter <= 3 -> if (chapter == 1) 2 else 3
            is3x3 -> 9
            isBoss -> if (chapter >= 7) 5 else 4
            chapter >= 8 -> 5
            else -> 4
        }

        val aiTier = when {
            aiMaxDepth >= 9 || (gridSize == 4 && aiMaxDepth >= 5) -> AiTier.GRANDMASTER
            chapter >= 4 || isBoss -> AiTier.MASTER
            else -> AiTier.TACTICAL
        }

        val (preX, preO) = when {
            is3x3 && chapter >= 4 -> tacticalOpening3x3(level)
            !is3x3 && winLength == 4 -> listOf(1 to 1) to listOf(0 to 0)
            else -> emptyList<Pair<Int, Int>>() to emptyList()
        }

        val blockedCells = when {
            is3x3 -> emptyList()
            winLength == 4 -> emptyList()
            isBoss -> blockedPatterns4x4[1 + (chapter % (blockedPatterns4x4.size - 1))]
            inChapter in listOf(4, 6, 8, 9) -> blockedPatterns4x4[1 + ((level / 2) % (blockedPatterns4x4.size - 1))]
            else -> emptyList()
        }

        val bossHp = if (isBoss) 2 else 0
        val targetScore = (420 + level * 15).coerceAtLeast(450)
        val target2Stars = targetScore + 260 + chapter * 20
        val target3Stars = targetScore + 520 + chapter * 35

        val subtitle = when {
            isBoss -> "Boss Best-of-3 • Remportez 2 manches face à ${ch.bossTitle} !"
            is3x3 && aiMaxDepth >= 9 -> "${ch.title} • 3×3 Minimax imbattable (Défi tactique)"
            is3x3 -> "${ch.title} • Grille 3×3 (3 alignés)"
            blockedCells.isNotEmpty() -> "${ch.title} • Grille 4×4 (${winLength} alignés • Blocs)"
            else -> "${ch.title} • Grille 4×4 (${winLength} alignés)"
        }

        return LevelMetadata(
            number = level,
            chapter = chapter,
            chapterTitle = ch.title,
            title = if (isBoss) "Niveau $level • ${ch.bossTitle}" else "Niveau $level",
            subtitle = subtitle,
            gridSize = gridSize,
            winLength = winLength,
            aiTier = aiTier,
            aiMaxDepth = aiMaxDepth,
            blockedCells = blockedCells,
            prefilledX = preX,
            prefilledO = preO,
            isBoss = isBoss,
            bossName = if (isBoss) ch.bossTitle else "",
            bossHp = bossHp,
            targetScore = targetScore,
            target2Stars = target2Stars,
            target3Stars = target3Stars,
            startHints = 2
        )
    }
}
