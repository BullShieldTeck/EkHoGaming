package re.ekho.gaming.crowncheckers.engine

object LevelCatalog {

    val chapters: List<ChapterInfo> = listOf(
        ChapterInfo(1, "L'Échiquier d'Obsidienne", "Bases tactiques & prises obligatoires", "Baron Basalte"),
        ChapterInfo(2, "Le Bastion d'Ambre", "Premières rafles & percées", "Duchesse Topaze"),
        ChapterInfo(3, "Les Tours de Quartz", "Contrôle du centre & avant-postes", "Comte Silex"),
        ChapterInfo(4, "La Cour d'Ébène", "Course à la promotion royale", "Marquise Onyx"),
        ChapterInfo(5, "Le Val de Rubis", "Sacrifices & contre-attaques", "Seigneur Grenat"),
        ChapterInfo(6, "Les Remparts d'Or", "Défense de la rangée royale", "Vidame Vermeil"),
        ChapterInfo(7, "Le Donjon d'Azur", "Pièges en double diagonale", "Régent Saphir"),
        ChapterInfo(8, "Les Catacombes d'Argent", "Manœuvres de Dames couronnées", "Archonte Platine"),
        ChapterInfo(9, "Le Sanctuaire Pourpre", "Asymétrie & duels serrés", "Princesse Écarlate"),
        ChapterInfo(10, "Le Trône de Jade", "Stratégie avancée & blocage", "Shogun Émeraude"),
        ChapterInfo(11, "La Citadelle Astrale", "Maîtrise des rafles multiples", "Impératrice Nébuleuse"),
        ChapterInfo(12, "Le Palais de la Couronne", "L'ultime ascension des Grands Maîtres", "Souverain Absolu")
    )

    val allMetadata: List<LevelMetadata> by lazy {
        (1..120).map { buildCampaignLevel(it) }
    }

    fun campaignLevel(levelNumber: Int): LevelMetadata =
        allMetadata[(levelNumber - 1).coerceIn(0, 119)]

    fun twoPlayerMatchMeta(): LevelMetadata = LevelMetadata(
        number = 0,
        chapter = 0,
        title = "Duel 2 Joueurs",
        subtitle = "Damier officiel 8×8 • J1 vs J2",
        aiDepth = 2,
        targetScore = 0,
        target2Stars = 0,
        target3Stars = 0,
        isBoss = false,
        customPlacements = standardBoardPlacements()
    )

    fun endlessWaveLevel(wave: Int): LevelMetadata {
        val w = wave.coerceAtLeast(1)
        val archetype = when {
            w % 5 == 0 -> EndlessWaveArchetype.BOSS_SOVEREIGN
            w % 5 == 2 -> EndlessWaveArchetype.DOUBLE_CROWN
            w % 5 == 3 -> EndlessWaveArchetype.AMBUSH_SKIRMISH
            w % 5 == 4 -> EndlessWaveArchetype.ROYAL_ENDGAME
            else -> EndlessWaveArchetype.CLASSIC_DUEL
        }
        val isBoss = archetype == EndlessWaveArchetype.BOSS_SOVEREIGN
        val depth = when {
            w <= 2 -> 2
            w <= 6 -> 3
            w <= 12 -> 4
            else -> 5
        }
        val bossIdx = ((w / 5) - 1).coerceAtLeast(0) % chapters.size
        val bossName = if (isBoss) chapters[bossIdx].bossTitle else ""
        val placements = buildEndlessPlacements(w, archetype)
        val enemyCount = placements.count { it.side == PieceSide.OPPONENT }
        val bossHp = if (isBoss) (enemyCount + 2).coerceIn(6, 14) else 0

        return LevelMetadata(
            number = w,
            chapter = ((w - 1) / 5) + 1,
            title = if (isBoss) "Souverain : $bossName" else "Vague $w • ${archetype.badgeLabel}",
            subtitle = endlessRuleDescription(archetype, w),
            aiDepth = if (isBoss) (depth + 1).coerceAtMost(5) else depth,
            targetScore = 800 + w * 250,
            target2Stars = 1400 + w * 320,
            target3Stars = 2000 + w * 400,
            isBoss = isBoss,
            bossName = bossName,
            bossHp = bossHp,
            waveArchetype = archetype,
            customPlacements = placements
        )
    }

    fun endlessRuleDescription(archetype: EndlessWaveArchetype, wave: Int): String = when (archetype) {
        EndlessWaveArchetype.CLASSIC_DUEL -> "Bataille rangée 8×8 • IA niveau ${(1 + wave / 3).coerceAtMost(5)}."
        EndlessWaveArchetype.DOUBLE_CROWN -> "Chaque camp débute avec des Dames couronnées !"
        EndlessWaveArchetype.AMBUSH_SKIRMISH -> "Formation tactique avancée au cœur du damier."
        EndlessWaveArchetype.ROYAL_ENDGAME -> "Escarmouche de Dames : chaque diagonale est mortelle."
        EndlessWaveArchetype.BOSS_SOVEREIGN -> "Souverain Boss ! Captures et promotions brisent sa garde."
    }

    fun standardBoardPlacements(): List<BoardPlacement> {
        val list = mutableListOf<BoardPlacement>()
        for (r in 0..2) {
            for (c in 0 until BOARD_SIZE) {
                if ((r + c) % 2 == 1) {
                    list.add(BoardPlacement(r, c, PieceSide.OPPONENT, PieceType.PAWN))
                }
            }
        }
        for (r in 5..7) {
            for (c in 0 until BOARD_SIZE) {
                if ((r + c) % 2 == 1) {
                    list.add(BoardPlacement(r, c, PieceSide.PLAYER, PieceType.PAWN))
                }
            }
        }
        return list
    }

    private fun buildCampaignLevel(levelNumber: Int): LevelMetadata {
        val chIdx = ((levelNumber - 1) / 10).coerceIn(0, 11)
        val stageInChapter = ((levelNumber - 1) % 10) + 1
        val chapterInfo = chapters[chIdx]
        val isBoss = stageInChapter == 10

        val depth = when {
            isBoss -> when {
                chIdx < 2 -> 3
                chIdx < 6 -> 4
                else -> 5
            }
            chIdx < 2 -> 2
            chIdx < 5 -> 3
            chIdx < 9 -> 4
            else -> 5
        }

        val placements = buildCampaignPlacements(levelNumber, chIdx + 1, stageInChapter, isBoss)
        val enemyCount = placements.count { it.side == PieceSide.OPPONENT }
        val bossHp = if (isBoss) (enemyCount + 2).coerceIn(6, 14) else 0

        val title = when {
            isBoss -> chapterInfo.bossTitle
            stageInChapter == 1 -> "Avant-garde ${chapterInfo.chapter}"
            stageInChapter == 3 -> "Rafle Tactique"
            stageInChapter == 5 -> "Percée Diagonale"
            stageInChapter == 7 -> "Duel de Dames"
            stageInChapter == 9 -> "Garde Royale"
            else -> "Escarmouche ${chapterInfo.chapter}-$stageInChapter"
        }

        val subtitle = when {
            isBoss -> "Souverain du Chapitre ${chapterInfo.chapter} • PV $bossHp"
            placements.size <= 14 -> "Défi tactique • ${placements.count { it.side == PieceSide.PLAYER }} vs $enemyCount"
            else -> "Partie stratégique • IA prof. $depth"
        }

        val baseTarget = 700 + levelNumber * 35 + (if (isBoss) 500 else 0)
        return LevelMetadata(
            number = levelNumber,
            chapter = chIdx + 1,
            title = title,
            subtitle = subtitle,
            aiDepth = depth,
            targetScore = baseTarget,
            target2Stars = baseTarget + 450 + chIdx * 35,
            target3Stars = baseTarget + 950 + chIdx * 60,
            isBoss = isBoss,
            bossName = if (isBoss) chapterInfo.bossTitle else "",
            bossHp = bossHp,
            customPlacements = placements
        )
    }

    private fun buildCampaignPlacements(
        levelNumber: Int,
        chapter: Int,
        stageInChapter: Int,
        isBoss: Boolean
    ): List<BoardPlacement> {
        if (isBoss) {
            return buildBossPlacements(chapter)
        }
        return when (stageInChapter) {
            1 -> if (chapter <= 4) {
                // Fast 6v6 opening skirmish
                skirmishPlacements(rowsOpp = listOf(1, 2), rowsPlayer = listOf(5, 6), skipEdge = true)
            } else {
                standardBoardPlacements()
            }
            2 -> if (chapter <= 3) {
                // Tactical double-jump puzzle / skirmish
                listOf(
                    BoardPlacement(5, 2, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(5, 4, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(6, 1, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(6, 5, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(7, 2, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(4, 3, PieceSide.OPPONENT, PieceType.PAWN),
                    BoardPlacement(2, 3, PieceSide.OPPONENT, PieceType.PAWN),
                    BoardPlacement(1, 4, PieceSide.OPPONENT, PieceType.PAWN),
                    BoardPlacement(2, 5, PieceSide.OPPONENT, PieceType.PAWN),
                    BoardPlacement(0, 7, PieceSide.OPPONENT, PieceType.PAWN)
                )
            } else {
                skirmishPlacements(rowsOpp = listOf(0, 1, 2), rowsPlayer = listOf(5, 6, 7), skipEdge = false)
            }
            3 -> {
                // Tactical multi-capture / king race scenario
                val kingOpp = chapter >= 5
                listOfNotNull(
                    BoardPlacement(6, 1, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(6, 3, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(5, 4, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(5, 6, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(7, 4, PieceSide.PLAYER, PieceType.PAWN),
                    if (chapter >= 4) BoardPlacement(4, 1, PieceSide.PLAYER, PieceType.KING) else null,
                    BoardPlacement(4, 3, PieceSide.OPPONENT, PieceType.PAWN),
                    BoardPlacement(2, 3, PieceSide.OPPONENT, PieceType.PAWN),
                    BoardPlacement(2, 5, PieceSide.OPPONENT, PieceType.PAWN),
                    BoardPlacement(1, 2, PieceSide.OPPONENT, if (kingOpp) PieceType.KING else PieceType.PAWN),
                    BoardPlacement(1, 6, PieceSide.OPPONENT, PieceType.PAWN),
                    if (chapter >= 7) BoardPlacement(0, 5, PieceSide.OPPONENT, PieceType.KING) else null
                )
            }
            5 -> {
                // Center clash 8v8
                skirmishPlacements(rowsOpp = listOf(0, 1, 2), rowsPlayer = listOf(5, 6, 7), centerAdvance = true)
            }
            7 -> {
                // Crowned endgame duel
                val extra = (chapter / 3).coerceIn(0, 2)
                val list = mutableListOf(
                    BoardPlacement(6, 3, PieceSide.PLAYER, PieceType.KING),
                    BoardPlacement(5, 2, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(5, 6, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(7, 4, PieceSide.PLAYER, PieceType.PAWN),
                    BoardPlacement(1, 4, PieceSide.OPPONENT, PieceType.KING),
                    BoardPlacement(2, 1, PieceSide.OPPONENT, PieceType.PAWN),
                    BoardPlacement(2, 5, PieceSide.OPPONENT, PieceType.PAWN),
                    BoardPlacement(0, 3, PieceSide.OPPONENT, PieceType.PAWN)
                )
                if (extra >= 1) {
                    list.add(BoardPlacement(6, 7, PieceSide.PLAYER, PieceType.PAWN))
                    list.add(BoardPlacement(1, 0, PieceSide.OPPONENT, PieceType.PAWN))
                }
                if (extra >= 2) {
                    list.add(BoardPlacement(4, 5, PieceSide.PLAYER, PieceType.KING))
                    list.add(BoardPlacement(3, 2, PieceSide.OPPONENT, PieceType.KING))
                }
                list
            }
            8 -> {
                // Asymmetric pressure: AI starts with a forward King from chapter 6+
                val base = standardBoardPlacements().toMutableList()
                if (chapter >= 6) {
                    val idx = base.indexOfFirst { it.side == PieceSide.OPPONENT && it.row == 2 && it.col == 3 }
                    if (idx >= 0) base[idx] = base[idx].copy(type = PieceType.KING)
                }
                base
            }
            9 -> {
                // Royal Guard before Boss
                val base = standardBoardPlacements().toMutableList()
                if (chapter >= 4) {
                    val idxP = base.indexOfFirst { it.side == PieceSide.PLAYER && it.row == 5 && it.col == 4 }
                    if (idxP >= 0) base[idxP] = base[idxP].copy(type = PieceType.KING)
                    val idxO = base.indexOfFirst { it.side == PieceSide.OPPONENT && it.row == 2 && it.col == 3 }
                    if (idxO >= 0) base[idxO] = base[idxO].copy(type = PieceType.KING)
                }
                base
            }
            else -> {
                // Full 12v12 or varied 10v10 based on levelNumber parity
                if (levelNumber % 2 == 0) {
                    standardBoardPlacements()
                } else {
                    skirmishPlacements(rowsOpp = listOf(0, 1, 2), rowsPlayer = listOf(5, 6, 7), skipEdge = (chapter <= 2))
                }
            }
        }
    }

    private fun buildBossPlacements(chapter: Int): List<BoardPlacement> {
        val base = standardBoardPlacements().toMutableList()
        // Bosses get 1 to 2 pre-crowned Dames depending on chapter
        val oppTargets = listOf(2 to 3, 2 to 5, 0 to 3)
        val bossKings = when {
            chapter >= 9 -> 2
            chapter >= 4 -> 1
            else -> 0
        }
        for (i in 0 until bossKings) {
            val (tr, tc) = oppTargets[i]
            val idx = base.indexOfFirst { it.side == PieceSide.OPPONENT && it.row == tr && it.col == tc }
            if (idx >= 0) base[idx] = base[idx].copy(type = PieceType.KING)
        }
        // Give player 1 Dame on early/mid boss chapters to keep tactical balance snappy
        if (chapter in 4..8) {
            val idx = base.indexOfFirst { it.side == PieceSide.PLAYER && it.row == 5 && it.col == 4 }
            if (idx >= 0) base[idx] = base[idx].copy(type = PieceType.KING)
        }
        return base
    }

    private fun buildEndlessPlacements(wave: Int, archetype: EndlessWaveArchetype): List<BoardPlacement> {
        return when (archetype) {
            EndlessWaveArchetype.CLASSIC_DUEL -> standardBoardPlacements()
            EndlessWaveArchetype.DOUBLE_CROWN -> {
                val base = standardBoardPlacements().toMutableList()
                val pIdx = base.indexOfFirst { it.side == PieceSide.PLAYER && it.row == 5 && it.col == 4 }
                if (pIdx >= 0) base[pIdx] = base[pIdx].copy(type = PieceType.KING)
                val oIdx = base.indexOfFirst { it.side == PieceSide.OPPONENT && it.row == 2 && it.col == 3 }
                if (oIdx >= 0) base[oIdx] = base[oIdx].copy(type = PieceType.KING)
                if (wave >= 10) {
                    val p2 = base.indexOfFirst { it.side == PieceSide.PLAYER && it.row == 5 && it.col == 2 }
                    if (p2 >= 0) base[p2] = base[p2].copy(type = PieceType.KING)
                    val o2 = base.indexOfFirst { it.side == PieceSide.OPPONENT && it.row == 2 && it.col == 5 }
                    if (o2 >= 0) base[o2] = base[o2].copy(type = PieceType.KING)
                }
                base
            }
            EndlessWaveArchetype.AMBUSH_SKIRMISH -> skirmishPlacements(
                rowsOpp = listOf(1, 2),
                rowsPlayer = listOf(5, 6),
                centerAdvance = true
            )
            EndlessWaveArchetype.ROYAL_ENDGAME -> listOf(
                BoardPlacement(6, 3, PieceSide.PLAYER, PieceType.KING),
                BoardPlacement(6, 5, PieceSide.PLAYER, PieceType.KING),
                BoardPlacement(5, 2, PieceSide.PLAYER, PieceType.PAWN),
                BoardPlacement(5, 6, PieceSide.PLAYER, PieceType.PAWN),
                BoardPlacement(7, 4, PieceSide.PLAYER, PieceType.PAWN),
                BoardPlacement(1, 2, PieceSide.OPPONENT, PieceType.KING),
                BoardPlacement(1, 4, PieceSide.OPPONENT, PieceType.KING),
                BoardPlacement(2, 1, PieceSide.OPPONENT, PieceType.PAWN),
                BoardPlacement(2, 5, PieceSide.OPPONENT, PieceType.PAWN),
                BoardPlacement(0, 3, PieceSide.OPPONENT, PieceType.PAWN)
            )
            EndlessWaveArchetype.BOSS_SOVEREIGN -> buildBossPlacements(((wave / 5).coerceIn(1, 12)))
        }
    }

    private fun skirmishPlacements(
        rowsOpp: List<Int>,
        rowsPlayer: List<Int>,
        skipEdge: Boolean = false,
        centerAdvance: Boolean = false
    ): List<BoardPlacement> {
        val list = mutableListOf<BoardPlacement>()
        for (r in rowsOpp) {
            for (c in 0 until BOARD_SIZE) {
                if ((r + c) % 2 == 1) {
                    if (skipEdge && (c == 0 || c == BOARD_SIZE - 1)) continue
                    val targetRow = if (centerAdvance && r == 2 && c in 2..5) 3 else r
                    val targetCol = if (centerAdvance && r == 2 && c in 2..5) {
                        if ((3 + c + 1) % 2 == 1) (c + 1).coerceAtMost(6) else c
                    } else c
                    if ((targetRow + targetCol) % 2 == 1) {
                        list.add(BoardPlacement(targetRow, targetCol, PieceSide.OPPONENT, PieceType.PAWN))
                    }
                }
            }
        }
        for (r in rowsPlayer) {
            for (c in 0 until BOARD_SIZE) {
                if ((r + c) % 2 == 1) {
                    if (skipEdge && (c == 0 || c == BOARD_SIZE - 1)) continue
                    val targetRow = if (centerAdvance && r == 5 && c in 2..5) 4 else r
                    val targetCol = if (centerAdvance && r == 5 && c in 2..5) {
                        if ((4 + c - 1) % 2 == 1) (c - 1).coerceAtLeast(1) else c
                    } else c
                    if ((targetRow + targetCol) % 2 == 1) {
                        list.add(BoardPlacement(targetRow, targetCol, PieceSide.PLAYER, PieceType.PAWN))
                    }
                }
            }
        }
        return list.distinctBy { it.row to it.col }
    }
}
