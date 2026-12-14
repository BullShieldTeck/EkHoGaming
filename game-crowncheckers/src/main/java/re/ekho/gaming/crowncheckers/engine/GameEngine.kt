package re.ekho.gaming.crowncheckers.engine

import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import kotlin.math.max
import kotlin.math.min

class GameEngine(
    private val onSoundEvent: (GameSoundEvent) -> Unit = {},
    private val onHapticLight: () -> Unit = {},
    private val onHapticMedium: () -> Unit = {},
    private val onHapticHeavy: () -> Unit = {},
    private val onLevelVictory: (
        levelNumber: Int,
        starsEarned: Int,
        score: Int,
        captures: Int,
        multiCaptures: Int,
        kingsPromoted: Int,
        moves: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        captures: Int,
        multiCaptures: Int,
        kingsPromoted: Int,
        moves: Int
    ) -> Unit = { _, _, _, _, _, _ -> },
    private val onEndlessWaveCleared: (
        completedWave: Int,
        nextWave: Int,
        score: Int,
        wasBoss: Boolean
    ) -> Unit = { _, _, _, _ -> }
) {
    private val grid: Array<Array<CheckerPiece?>> = Array(BOARD_SIZE) { arrayOfNulls(BOARD_SIZE) }

    private var theme: GameTheme = GameThemes.ImperialOnyx
    private var mode: GameMode = GameMode.CAMPAIGN
    private var status: GameStatus = GameStatus.PLAYING
    private var levelMeta: LevelMetadata = LevelCatalog.campaignLevel(1)

    private var activeTurn: PieceSide = PieceSide.PLAYER
    private var selectedPos: BoardPos? = null
    private var chainCapturePos: BoardPos? = null
    private var currentChainCount: Int = 0

    private var lastMoveFrom: BoardPos? = null
    private var lastMoveTo: BoardPos? = null
    private var lastCapturedCells: MutableList<BoardPos> = mutableListOf()

    private var score: Int = 0
    private var bestScore: Int = 0
    private var starsEarned: Int = 0
    private var winnerSide: PieceSide? = null
    private var isDraw: Boolean = false

    private var bossHp: Int = 0
    private var bossMaxHp: Int = 0
    private var endlessWave: Int = 1
    private var waveClearSummary: WaveClearSummary? = null

    private var movesRun: Int = 0
    private var capturesRun: Int = 0
    private var multiCapturesRun: Int = 0
    private var kingsPromotedRun: Int = 0
    private var noProgressMoves: Int = 0

    private var pendingCaptures: Int = 0
    private var pendingMultiCaptures: Int = 0
    private var pendingKingsPromoted: Int = 0
    private var pendingMoves: Int = 0
    private var pendingBossesDefeated: Int = 0

    fun updateTheme(newTheme: GameTheme) {
        theme = newTheme
    }

    fun startCampaignLevel(levelNumber: Int, bestLevelScore: Int = 0) {
        val meta = LevelCatalog.campaignLevel(levelNumber)
        mode = GameMode.CAMPAIGN
        levelMeta = meta
        bestScore = bestLevelScore
        endlessWave = 1
        resetRunState(meta)
    }

    fun startEndlessRun(bestEndlessScore: Int = 0) {
        mode = GameMode.ENDLESS
        endlessWave = 1
        bestScore = bestEndlessScore
        val meta = LevelCatalog.endlessWaveLevel(1)
        levelMeta = meta
        resetRunState(meta)
    }

    fun startTwoPlayerMatch() {
        mode = GameMode.TWO_PLAYER
        endlessWave = 1
        bestScore = 0
        val meta = LevelCatalog.twoPlayerMatchMeta()
        levelMeta = meta
        resetRunState(meta)
    }

    /**
     * Configures a custom board position (useful for deterministic tactical scenarios & tests).
     */
    fun setupCustomBoard(
        placements: List<BoardPlacement>,
        startingTurn: PieceSide = PieceSide.PLAYER,
        gameMode: GameMode = mode,
        customMeta: LevelMetadata = levelMeta
    ) {
        mode = gameMode
        levelMeta = customMeta
        clearGrid()
        for (p in placements) {
            if (p.row in 0 until BOARD_SIZE && p.col in 0 until BOARD_SIZE && (p.row + p.col) % 2 == 1) {
                grid[p.row][p.col] = CheckerPiece(p.side, p.type)
            }
        }
        status = GameStatus.PLAYING
        activeTurn = startingTurn
        selectedPos = null
        chainCapturePos = null
        currentChainCount = 0
        lastMoveFrom = null
        lastMoveTo = null
        lastCapturedCells.clear()
        winnerSide = null
        isDraw = false
        waveClearSummary = null
        noProgressMoves = 0
        bossMaxHp = customMeta.bossHp
        bossHp = customMeta.bossHp
    }

    private fun resetRunState(meta: LevelMetadata) {
        clearGrid()
        val placements = meta.customPlacements ?: LevelCatalog.standardBoardPlacements()
        for (p in placements) {
            if (p.row in 0 until BOARD_SIZE && p.col in 0 until BOARD_SIZE && (p.row + p.col) % 2 == 1) {
                grid[p.row][p.col] = CheckerPiece(p.side, p.type)
            }
        }
        status = GameStatus.PLAYING
        activeTurn = PieceSide.PLAYER
        selectedPos = null
        chainCapturePos = null
        currentChainCount = 0
        lastMoveFrom = null
        lastMoveTo = null
        lastCapturedCells.clear()
        score = 0
        starsEarned = 0
        winnerSide = null
        isDraw = false
        bossMaxHp = meta.bossHp
        bossHp = meta.bossHp
        waveClearSummary = null
        movesRun = 0
        capturesRun = 0
        multiCapturesRun = 0
        kingsPromotedRun = 0
        noProgressMoves = 0
        drainIncrementalStats()
    }

    private fun clearGrid() {
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                grid[r][c] = null
            }
        }
    }

    fun pause() {
        if (status == GameStatus.PLAYING) {
            status = GameStatus.PAUSED
        }
    }

    fun resume() {
        if (status == GameStatus.PAUSED) {
            status = GameStatus.PLAYING
        }
    }

    fun markCampaignComplete() {
        status = GameStatus.CAMPAIGN_COMPLETE
    }

    fun tapCell(row: Int, col: Int): Boolean {
        if (status != GameStatus.PLAYING) return false
        if (mode != GameMode.TWO_PLAYER && activeTurn != PieceSide.PLAYER) return false

        val pos = BoardPos(row, col)
        if (!pos.inBounds() || !pos.isDarkSquare()) return false

        val currentSel = selectedPos
        if (currentSel != null) {
            val legalSteps = legalStepsForPos(currentSel)
            val matchingStep = legalSteps.firstOrNull { it.to == pos }
            if (matchingStep != null) {
                executeStep(matchingStep)
                return true
            }
        }

        // During a multi-capture rafle, selection is locked on the chaining piece
        if (chainCapturePos != null) {
            selectedPos = chainCapturePos
            return false
        }

        val tappedPiece = grid[row][col]
        if (tappedPiece != null && tappedPiece.side == activeTurn) {
            val mandatory = computeMandatoryCaptureSources(activeTurn)
            if (mandatory.isNotEmpty() && pos !in mandatory) {
                // Keep mandatory capture clear; do not select non-capturing piece
                return false
            }
            selectedPos = if (selectedPos == pos) null else pos
            return true
        }

        selectedPos = null
        return false
    }

    /**
     * Executes one AI turn synchronously using Minimax + Alpha-Beta pruning.
     * Returns true if a move was performed.
     */
    fun performAiMove(): Boolean {
        if (status != GameStatus.PLAYING) return false
        if (mode == GameMode.TWO_PLAYER || activeTurn != PieceSide.OPPONENT) return false

        val bestMove = computeBestAiMove(levelMeta.aiDepth)
        if (bestMove == null) {
            evaluateTurnEnd()
            return false
        }

        lastCapturedCells.clear()
        lastMoveFrom = bestMove.steps.first().from
        lastMoveTo = bestMove.steps.last().to

        var anyCapture = false
        var promoted = false
        for (step in bestMove.steps) {
            val moving = grid[step.from.row][step.from.col] ?: break
            grid[step.from.row][step.from.col] = null
            val reachedPromoteRow = moving.type == PieceType.PAWN && step.to.row == BOARD_SIZE - 1
            val finalPiece = if (reachedPromoteRow) {
                promoted = true
                CheckerPiece(PieceSide.OPPONENT, PieceType.KING)
            } else {
                moving
            }
            grid[step.to.row][step.to.col] = finalPiece
            if (step.captured != null) {
                anyCapture = true
                grid[step.captured.row][step.captured.col] = null
                lastCapturedCells.add(step.captured)
            }
        }

        movesRun++
        if (anyCapture) {
            noProgressMoves = 0
            onSoundEvent(GameSoundEvent.CheckerCapture(bestMove.steps.size))
            onHapticMedium()
        } else {
            val movedPiece = grid[bestMove.steps.last().to.row][bestMove.steps.last().to.col]
            if (movedPiece?.type == PieceType.PAWN || promoted) {
                noProgressMoves = 0
            } else {
                noProgressMoves++
            }
            onSoundEvent(GameSoundEvent.BoardMove)
            onHapticLight()
        }
        if (promoted) {
            onSoundEvent(GameSoundEvent.KingPromoted)
        }

        chainCapturePos = null
        selectedPos = null
        currentChainCount = 0
        activeTurn = PieceSide.PLAYER
        evaluateTurnEnd()
        return true
    }

    private fun executeStep(step: CheckerStep) {
        val moving = grid[step.from.row][step.from.col] ?: return
        val isPlayerSide = moving.side == PieceSide.PLAYER
        if (currentChainCount == 0) {
            lastCapturedCells.clear()
            lastMoveFrom = step.from
        }
        lastMoveTo = step.to

        grid[step.from.row][step.from.col] = null
        val promoteRow = if (moving.side == PieceSide.PLAYER) 0 else BOARD_SIZE - 1
        val promotedNow = moving.type == PieceType.PAWN && step.to.row == promoteRow
        val placedPiece = if (promotedNow) {
            CheckerPiece(moving.side, PieceType.KING)
        } else {
            moving
        }
        grid[step.to.row][step.to.col] = placedPiece

        if (currentChainCount == 0) {
            movesRun++
            pendingMoves++
        }

        if (step.captured != null) {
            grid[step.captured.row][step.captured.col] = null
            lastCapturedCells.add(step.captured)
            currentChainCount++
            noProgressMoves = 0

            if (isPlayerSide || mode == GameMode.TWO_PLAYER) {
                capturesRun++
                pendingCaptures++
                if (currentChainCount == 2) {
                    multiCapturesRun++
                    pendingMultiCaptures++
                }
            }
            if (isPlayerSide && mode != GameMode.TWO_PLAYER) {
                score += 120 * currentChainCount
                if (score > bestScore) bestScore = score
                if (levelMeta.isBoss && bossHp > 0) {
                    bossHp = (bossHp - 1).coerceAtLeast(0)
                    onSoundEvent(GameSoundEvent.BossHit)
                }
            }
            onSoundEvent(GameSoundEvent.CheckerCapture(currentChainCount))
            onHapticMedium()
        } else {
            noProgressMoves = if (moving.type == PieceType.PAWN) 0 else noProgressMoves + 1
            if (isPlayerSide && mode != GameMode.TWO_PLAYER) {
                score += 15
                if (score > bestScore) bestScore = score
            }
            onSoundEvent(GameSoundEvent.BoardMove)
            onHapticLight()
        }

        if (promotedNow) {
            if (isPlayerSide || mode == GameMode.TWO_PLAYER) {
                kingsPromotedRun++
                pendingKingsPromoted++
            }
            if (isPlayerSide && mode != GameMode.TWO_PLAYER) {
                score += 200
                if (score > bestScore) bestScore = score
                if (levelMeta.isBoss && bossHp > 0) {
                    bossHp = (bossHp - 1).coerceAtLeast(0)
                    onSoundEvent(GameSoundEvent.BossHit)
                }
            }
            onSoundEvent(GameSoundEvent.KingPromoted)
            onHapticMedium()
        }

        // If Boss HP dropped to 0 through captures & promotions, victory!
        if (mode != GameMode.TWO_PLAYER && levelMeta.isBoss && bossHp <= 0) {
            chainCapturePos = null
            selectedPos = null
            currentChainCount = 0
            finishPlayerVictory()
            return
        }

        // Multi-capture (rafle): if captured and did not promote this step, check further jumps
        if (step.captured != null && !promotedNow) {
            val nextJumps = stepCapturesFrom(step.to, placedPiece)
            if (nextJumps.isNotEmpty()) {
                chainCapturePos = step.to
                selectedPos = step.to
                return
            }
        }

        // End of turn
        chainCapturePos = null
        selectedPos = null
        currentChainCount = 0
        activeTurn = activeTurn.opposite()
        evaluateTurnEnd()
    }

    private fun evaluateTurnEnd() {
        val playerCount = countPieces(PieceSide.PLAYER)
        val oppCount = countPieces(PieceSide.OPPONENT)
        val activeHasMoves = hasAnyLegalMove(activeTurn)

        when {
            oppCount == 0 || (activeTurn == PieceSide.OPPONENT && !activeHasMoves) -> {
                if (mode == GameMode.TWO_PLAYER) {
                    winnerSide = PieceSide.PLAYER
                    isDraw = false
                    status = GameStatus.VICTORY
                    onSoundEvent(GameSoundEvent.Victory)
                    onHapticHeavy()
                } else {
                    finishPlayerVictory()
                }
            }
            playerCount == 0 || (activeTurn == PieceSide.PLAYER && !activeHasMoves) -> {
                if (mode == GameMode.TWO_PLAYER) {
                    winnerSide = PieceSide.OPPONENT
                    isDraw = false
                    status = GameStatus.VICTORY
                    onSoundEvent(GameSoundEvent.Victory)
                    onHapticHeavy()
                } else {
                    finishPlayerDefeat()
                }
            }
            noProgressMoves >= 50 -> {
                val pMat = materialScore(PieceSide.PLAYER)
                val oMat = materialScore(PieceSide.OPPONENT)
                if (mode == GameMode.TWO_PLAYER) {
                    if (pMat == oMat) {
                        isDraw = true
                        winnerSide = null
                    } else {
                        isDraw = false
                        winnerSide = if (pMat > oMat) PieceSide.PLAYER else PieceSide.OPPONENT
                    }
                    status = GameStatus.VICTORY
                    onSoundEvent(GameSoundEvent.Victory)
                    onHapticMedium()
                } else if (pMat > oMat) {
                    finishPlayerVictory()
                } else {
                    finishPlayerDefeat()
                }
            }
        }
    }

    private fun finishPlayerVictory() {
        val remainingPlayer = countPieces(PieceSide.PLAYER)
        val remainingKings = countKings(PieceSide.PLAYER)
        val survivalBonus = remainingPlayer * 80 + remainingKings * 60 + 400
        score += survivalBonus
        if (score > bestScore) bestScore = score
        winnerSide = PieceSide.PLAYER
        isDraw = false

        if (levelMeta.isBoss) {
            bossHp = 0
            pendingBossesDefeated++
        }

        if (mode == GameMode.ENDLESS) {
            val completed = endlessWave
            val next = completed + 1
            val waveBonus = 500 + completed * 120 + (if (levelMeta.isBoss) 600 else 0)
            score += waveBonus
            if (score > bestScore) bestScore = score

            val nextMeta = LevelCatalog.endlessWaveLevel(next)
            val reward = if (levelMeta.isBoss) {
                "Souverain vaincu ! +$waveBonus pts"
            } else {
                "Bonus de vague +$waveBonus pts"
            }
            waveClearSummary = WaveClearSummary(
                completedWave = completed,
                nextWave = next,
                bonusScore = waveBonus + survivalBonus,
                rewardText = reward,
                nextWaveTitle = nextMeta.title,
                nextWaveRule = nextMeta.subtitle,
                wasBoss = levelMeta.isBoss,
                bossName = levelMeta.bossName,
                nextIsBoss = nextMeta.isBoss
            )
            status = GameStatus.WAVE_CLEAR
            onSoundEvent(GameSoundEvent.Victory)
            onHapticHeavy()
            onEndlessWaveCleared(completed, next, score, levelMeta.isBoss)
            return
        }

        starsEarned = when {
            score >= levelMeta.target3Stars -> 3
            score >= levelMeta.target2Stars -> 2
            else -> 1
        }
        status = GameStatus.VICTORY
        onSoundEvent(GameSoundEvent.Victory)
        onHapticHeavy()
        onLevelVictory(
            levelMeta.number,
            starsEarned,
            score,
            capturesRun,
            multiCapturesRun,
            kingsPromotedRun,
            movesRun,
            levelMeta.isBoss
        )
    }

    private fun finishPlayerDefeat() {
        winnerSide = PieceSide.OPPONENT
        isDraw = false
        status = GameStatus.GAME_OVER
        onSoundEvent(GameSoundEvent.GameOver)
        onHapticHeavy()
        if (mode == GameMode.ENDLESS) {
            onEndlessGameOver(
                score,
                endlessWave,
                capturesRun,
                multiCapturesRun,
                kingsPromotedRun,
                movesRun
            )
        }
    }

    fun advanceEndlessWave(): Boolean {
        if (mode != GameMode.ENDLESS || status != GameStatus.WAVE_CLEAR) return false
        val nextWave = endlessWave + 1
        endlessWave = nextWave
        val nextMeta = LevelCatalog.endlessWaveLevel(nextWave)
        levelMeta = nextMeta

        clearGrid()
        val placements = nextMeta.customPlacements ?: LevelCatalog.standardBoardPlacements()
        for (p in placements) {
            if (p.row in 0 until BOARD_SIZE && p.col in 0 until BOARD_SIZE && (p.row + p.col) % 2 == 1) {
                grid[p.row][p.col] = CheckerPiece(p.side, p.type)
            }
        }
        status = GameStatus.PLAYING
        activeTurn = PieceSide.PLAYER
        selectedPos = null
        chainCapturePos = null
        currentChainCount = 0
        lastMoveFrom = null
        lastMoveTo = null
        lastCapturedCells.clear()
        winnerSide = null
        isDraw = false
        noProgressMoves = 0
        bossMaxHp = nextMeta.bossHp
        bossHp = nextMeta.bossHp
        waveClearSummary = null
        return true
    }

    fun exportEndlessRunJson(): String? {
        if (mode != GameMode.ENDLESS) return null
        if (status == GameStatus.GAME_OVER) return null

        val exportWave: Int
        val exportMeta: LevelMetadata
        val exportTurn: PieceSide
        val exportBossHp: Int
        val exportBossMaxHp: Int
        val exportGrid = IntArray(BOARD_SIZE * BOARD_SIZE)

        if (status == GameStatus.WAVE_CLEAR) {
            exportWave = endlessWave + 1
            exportMeta = LevelCatalog.endlessWaveLevel(exportWave)
            exportTurn = PieceSide.PLAYER
            exportBossHp = exportMeta.bossHp
            exportBossMaxHp = exportMeta.bossHp
            val placements = exportMeta.customPlacements ?: LevelCatalog.standardBoardPlacements()
            for (p in placements) {
                val code = encodePiece(CheckerPiece(p.side, p.type))
                exportGrid[p.row * BOARD_SIZE + p.col] = code
            }
        } else {
            exportWave = endlessWave
            exportMeta = levelMeta
            exportTurn = activeTurn
            exportBossHp = bossHp
            exportBossMaxHp = bossMaxHp
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    exportGrid[r * BOARD_SIZE + c] = encodePiece(grid[r][c])
                }
            }
        }

        val arr = JSONArray()
        for (v in exportGrid) arr.put(v)

        return JSONObject().apply {
            put("schema", 1)
            put("endlessWave", exportWave)
            put("score", score)
            put("activeTurn", exportTurn.name)
            put("noProgressMoves", if (status == GameStatus.WAVE_CLEAR) 0 else noProgressMoves)
            put("bossHp", exportBossHp)
            put("bossMaxHp", exportBossMaxHp)
            put("movesRun", movesRun)
            put("capturesRun", capturesRun)
            put("multiCapturesRun", multiCapturesRun)
            put("kingsPromotedRun", kingsPromotedRun)
            put("grid", arr)
        }.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int): Boolean {
        if (rawJson.isBlank()) return false
        return runCatching {
            val obj = JSONObject(rawJson)
            if (obj.optInt("schema", 0) != 1) return false
            val wave = obj.optInt("endlessWave", 1).coerceAtLeast(1)
            val savedScore = obj.optInt("score", 0).coerceAtLeast(0)
            val turnName = obj.optString("activeTurn", PieceSide.PLAYER.name)
            val turn = runCatching { PieceSide.valueOf(turnName) }.getOrDefault(PieceSide.PLAYER)
            val gridArr = obj.optJSONArray("grid") ?: return false
            if (gridArr.length() != BOARD_SIZE * BOARD_SIZE) return false

            mode = GameMode.ENDLESS
            endlessWave = wave
            levelMeta = LevelCatalog.endlessWaveLevel(wave)
            bestScore = max(bestEndlessScore, savedScore)
            score = savedScore
            activeTurn = turn
            noProgressMoves = obj.optInt("noProgressMoves", 0).coerceAtLeast(0)
            bossMaxHp = obj.optInt("bossMaxHp", levelMeta.bossHp).coerceAtLeast(0)
            bossHp = obj.optInt("bossHp", bossMaxHp).coerceIn(0, max(bossMaxHp, 1))
            movesRun = obj.optInt("movesRun", 0).coerceAtLeast(0)
            capturesRun = obj.optInt("capturesRun", 0).coerceAtLeast(0)
            multiCapturesRun = obj.optInt("multiCapturesRun", 0).coerceAtLeast(0)
            kingsPromotedRun = obj.optInt("kingsPromotedRun", 0).coerceAtLeast(0)

            clearGrid()
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    val code = gridArr.optInt(r * BOARD_SIZE + c, 0)
                    grid[r][c] = decodePiece(code)
                }
            }

            selectedPos = null
            chainCapturePos = null
            currentChainCount = 0
            lastMoveFrom = null
            lastMoveTo = null
            lastCapturedCells.clear()
            winnerSide = null
            isDraw = false
            waveClearSummary = null
            status = GameStatus.PLAYING
            drainIncrementalStats()
            true
        }.getOrDefault(false)
    }

    fun drainIncrementalStats(): IncrementalStatsDelta {
        val delta = IncrementalStatsDelta(
            captures = pendingCaptures,
            multiCaptures = pendingMultiCaptures,
            kingsPromoted = pendingKingsPromoted,
            moves = pendingMoves,
            bossesDefeated = pendingBossesDefeated
        )
        pendingCaptures = 0
        pendingMultiCaptures = 0
        pendingKingsPromoted = 0
        pendingMoves = 0
        pendingBossesDefeated = 0
        return delta
    }

    fun snapshot(): GameRenderSnapshot {
        val mandatory = if (status == GameStatus.PLAYING) {
            computeMandatoryCaptureSources(activeTurn)
        } else {
            emptySet()
        }
        val sel = selectedPos
        val validSteps = if (sel != null && status == GameStatus.PLAYING) {
            legalStepsForPos(sel)
        } else {
            emptyList()
        }
        val targets = validSteps.map { it.to }
        val captureTargets = validSteps.filter { it.captured != null }.map { it.to }.toSet()

        return GameRenderSnapshot(
            grid = grid.map { row -> row.toList() },
            mode = mode,
            status = status,
            levelMeta = levelMeta,
            activeTurn = activeTurn,
            selectedPos = selectedPos,
            chainCapturePos = chainCapturePos,
            mandatoryCaptureSources = mandatory,
            validTargetsForSelected = targets,
            validCaptureTargetsForSelected = captureTargets,
            lastMoveFrom = lastMoveFrom,
            lastMoveTo = lastMoveTo,
            lastCapturedCells = lastCapturedCells.toList(),
            score = score,
            bestScore = bestScore,
            starsEarned = starsEarned,
            winnerSide = winnerSide,
            isDraw = isDraw,
            playerPiecesCount = countPieces(PieceSide.PLAYER),
            opponentPiecesCount = countPieces(PieceSide.OPPONENT),
            playerKingsCount = countKings(PieceSide.PLAYER),
            opponentKingsCount = countKings(PieceSide.OPPONENT),
            bossHp = bossHp,
            bossMaxHp = bossMaxHp,
            endlessWave = endlessWave,
            waveClearSummary = waveClearSummary,
            movesRun = movesRun,
            capturesRun = capturesRun,
            multiCapturesRun = multiCapturesRun,
            kingsPromotedRun = kingsPromotedRun,
            isAiThinking = status == GameStatus.PLAYING && mode != GameMode.TWO_PLAYER && activeTurn == PieceSide.OPPONENT,
            theme = theme
        )
    }

    // -------------------------------------------------------------------------
    // Move generation helpers (official 8x8 rules)
    // -------------------------------------------------------------------------

    private fun directionsFor(piece: CheckerPiece): List<Pair<Int, Int>> = when {
        piece.type == PieceType.KING -> KING_DIRS
        piece.side == PieceSide.PLAYER -> PLAYER_PAWN_DIRS
        else -> OPPONENT_PAWN_DIRS
    }

    private fun stepCapturesFrom(pos: BoardPos, piece: CheckerPiece): List<CheckerStep> {
        val result = mutableListOf<CheckerStep>()
        for ((dr, dc) in directionsFor(piece)) {
            val midRow = pos.row + dr
            val midCol = pos.col + dc
            val landRow = pos.row + 2 * dr
            val landCol = pos.col + 2 * dc
            if (landRow !in 0 until BOARD_SIZE || landCol !in 0 until BOARD_SIZE) continue
            if (grid[landRow][landCol] != null) continue
            val midPiece = grid[midRow][midCol]
            if (midPiece != null && midPiece.side != piece.side) {
                result.add(
                    CheckerStep(
                        from = pos,
                        to = BoardPos(landRow, landCol),
                        captured = BoardPos(midRow, midCol)
                    )
                )
            }
        }
        return result
    }

    private fun stepQuietsFrom(pos: BoardPos, piece: CheckerPiece): List<CheckerStep> {
        val result = mutableListOf<CheckerStep>()
        for ((dr, dc) in directionsFor(piece)) {
            val landRow = pos.row + dr
            val landCol = pos.col + dc
            if (landRow !in 0 until BOARD_SIZE || landCol !in 0 until BOARD_SIZE) continue
            if (grid[landRow][landCol] == null) {
                result.add(CheckerStep(from = pos, to = BoardPos(landRow, landCol), captured = null))
            }
        }
        return result
    }

    private fun computeMandatoryCaptureSources(side: PieceSide): Set<BoardPos> {
        val chain = chainCapturePos
        if (chain != null) {
            val piece = grid[chain.row][chain.col]
            return if (piece != null && piece.side == side) setOf(chain) else emptySet()
        }
        val sources = mutableSetOf<BoardPos>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val p = grid[r][c] ?: continue
                if (p.side != side) continue
                val pos = BoardPos(r, c)
                if (stepCapturesFrom(pos, p).isNotEmpty()) {
                    sources.add(pos)
                }
            }
        }
        return sources
    }

    private fun legalStepsForPos(pos: BoardPos): List<CheckerStep> {
        val piece = grid[pos.row][pos.col] ?: return emptyList()
        if (piece.side != activeTurn) return emptyList()
        val chain = chainCapturePos
        if (chain != null) {
            return if (pos == chain) stepCapturesFrom(pos, piece) else emptyList()
        }
        val mandatory = computeMandatoryCaptureSources(activeTurn)
        if (mandatory.isNotEmpty()) {
            return if (pos in mandatory) stepCapturesFrom(pos, piece) else emptyList()
        }
        return stepQuietsFrom(pos, piece)
    }

    private fun hasAnyLegalMove(side: PieceSide): Boolean {
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val p = grid[r][c] ?: continue
                if (p.side != side) continue
                val pos = BoardPos(r, c)
                if (stepCapturesFrom(pos, p).isNotEmpty() || stepQuietsFrom(pos, p).isNotEmpty()) {
                    return true
                }
            }
        }
        return false
    }

    private fun countPieces(side: PieceSide): Int {
        var count = 0
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c]?.side == side) count++
            }
        }
        return count
    }

    private fun countKings(side: PieceSide): Int {
        var count = 0
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val p = grid[r][c]
                if (p != null && p.side == side && p.type == PieceType.KING) count++
            }
        }
        return count
    }

    private fun materialScore(side: PieceSide): Int {
        var total = 0
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val p = grid[r][c] ?: continue
                if (p.side == side) {
                    total += if (p.type == PieceType.KING) 3 else 1
                }
            }
        }
        return total
    }

    private fun encodePiece(piece: CheckerPiece?): Int = when {
        piece == null -> EMPTY
        piece.side == PieceSide.PLAYER && piece.type == PieceType.PAWN -> P_PAWN
        piece.side == PieceSide.PLAYER && piece.type == PieceType.KING -> P_KING
        piece.side == PieceSide.OPPONENT && piece.type == PieceType.PAWN -> O_PAWN
        else -> O_KING
    }

    private fun decodePiece(code: Int): CheckerPiece? = when (code) {
        P_PAWN -> CheckerPiece(PieceSide.PLAYER, PieceType.PAWN)
        P_KING -> CheckerPiece(PieceSide.PLAYER, PieceType.KING)
        O_PAWN -> CheckerPiece(PieceSide.OPPONENT, PieceType.PAWN)
        O_KING -> CheckerPiece(PieceSide.OPPONENT, PieceType.KING)
        else -> null
    }

    // -------------------------------------------------------------------------
    // High-performance Minimax + Alpha-Beta AI (zero-allocation IntArray(64))
    // -------------------------------------------------------------------------

    private class SearchMove(
        val steps: List<CheckerStep>,
        val promotes: Boolean
    )

    private var nodesSearched = 0

    private fun computeBestAiMove(depth: Int): CheckerMove? {
        val board = IntArray(64)
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                board[r * BOARD_SIZE + c] = encodePiece(grid[r][c])
            }
        }
        val moves = generateSearchMoves(board, isAiTurn = true)
        if (moves.isEmpty()) return null
        if (moves.size == 1) return CheckerMove(moves[0].steps)

        nodesSearched = 0
        val searchDepth = depth.coerceIn(2, 5)
        var bestMove = moves[0]
        var bestScore = Int.MIN_VALUE
        var alpha = -1_000_000
        val beta = 1_000_000

        for (mv in moves) {
            val nextBoard = board.copyOf()
            applySearchMove(nextBoard, mv)
            val score = alphaBeta(
                board = nextBoard,
                depth = searchDepth - 1,
                alpha = alpha,
                beta = beta,
                maximizingAi = false,
                ply = 1
            )
            if (score > bestScore) {
                bestScore = score
                bestMove = mv
            }
            if (score > alpha) alpha = score
        }
        return CheckerMove(bestMove.steps)
    }

    private fun alphaBeta(
        board: IntArray,
        depth: Int,
        alpha: Int,
        beta: Int,
        maximizingAi: Boolean,
        ply: Int
    ): Int {
        nodesSearched++
        val moves = generateSearchMoves(board, isAiTurn = maximizingAi)
        if (moves.isEmpty()) {
            // Side to move has no pieces or no legal moves -> loses
            return if (maximizingAi) -100_000 + ply else 100_000 - ply
        }
        if (depth <= 0 || nodesSearched >= MAX_SEARCH_NODES) {
            return evaluateBoard(board)
        }

        var curAlpha = alpha
        var curBeta = beta

        if (maximizingAi) {
            var best = -1_000_000
            for (mv in moves) {
                val nextBoard = board.copyOf()
                applySearchMove(nextBoard, mv)
                val v = alphaBeta(nextBoard, depth - 1, curAlpha, curBeta, maximizingAi = false, ply = ply + 1)
                best = max(best, v)
                curAlpha = max(curAlpha, best)
                if (curAlpha >= curBeta) break
            }
            return best
        } else {
            var best = 1_000_000
            for (mv in moves) {
                val nextBoard = board.copyOf()
                applySearchMove(nextBoard, mv)
                val v = alphaBeta(nextBoard, depth - 1, curAlpha, curBeta, maximizingAi = true, ply = ply + 1)
                best = min(best, v)
                curBeta = min(curBeta, best)
                if (curAlpha >= curBeta) break
            }
            return best
        }
    }

    private fun generateSearchMoves(board: IntArray, isAiTurn: Boolean): List<SearchMove> {
        val captures = mutableListOf<SearchMove>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val code = board[r * BOARD_SIZE + c]
                if (!belongsTo(code, isAiTurn)) continue
                collectCaptureChains(
                    board = board,
                    row = r,
                    col = c,
                    pieceCode = code,
                    isAiTurn = isAiTurn,
                    prefix = emptyList(),
                    out = captures
                )
            }
        }
        if (captures.isNotEmpty()) {
            // Order longest multi-captures & promotions first for alpha-beta pruning
            captures.sortWith(compareByDescending<SearchMove> { it.steps.size }.thenByDescending { it.promotes })
            return captures
        }

        val quiets = mutableListOf<SearchMove>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val code = board[r * BOARD_SIZE + c]
                if (!belongsTo(code, isAiTurn)) continue
                val dirs = searchDirsFor(code)
                for (dIdx in dirs.indices step 2) {
                    val dr = dirs[dIdx]
                    val dc = dirs[dIdx + 1]
                    val nr = r + dr
                    val nc = c + dc
                    if (nr !in 0 until BOARD_SIZE || nc !in 0 until BOARD_SIZE) continue
                    if (board[nr * BOARD_SIZE + nc] == EMPTY) {
                        val promotes = (code == O_PAWN && nr == BOARD_SIZE - 1) || (code == P_PAWN && nr == 0)
                        quiets.add(
                            SearchMove(
                                steps = listOf(CheckerStep(BoardPos(r, c), BoardPos(nr, nc), null)),
                                promotes = promotes
                            )
                        )
                    }
                }
            }
        }
        // Order promotions and center-control moves first
        quiets.sortByDescending { mv ->
            val to = mv.steps[0].to
            var priority = if (mv.promotes) 100 else 0
            if (to.row in 2..5 && to.col in 2..5) priority += 20
            if (to.row in 3..4 && to.col in 2..5) priority += 10
            priority
        }
        return quiets
    }

    private fun collectCaptureChains(
        board: IntArray,
        row: Int,
        col: Int,
        pieceCode: Int,
        isAiTurn: Boolean,
        prefix: List<CheckerStep>,
        out: MutableList<SearchMove>
    ) {
        val dirs = searchDirsFor(pieceCode)
        var extended = false
        for (dIdx in dirs.indices step 2) {
            val dr = dirs[dIdx]
            val dc = dirs[dIdx + 1]
            val mr = row + dr
            val mc = col + dc
            val lr = row + 2 * dr
            val lc = col + 2 * dc
            if (lr !in 0 until BOARD_SIZE || lc !in 0 until BOARD_SIZE) continue
            if (board[lr * BOARD_SIZE + lc] != EMPTY) continue
            val midCode = board[mr * BOARD_SIZE + mc]
            if (midCode == EMPTY || belongsTo(midCode, isAiTurn)) continue

            extended = true
            val step = CheckerStep(
                from = BoardPos(row, col),
                to = BoardPos(lr, lc),
                captured = BoardPos(mr, mc)
            )
            val promotes = (pieceCode == O_PAWN && lr == BOARD_SIZE - 1) || (pieceCode == P_PAWN && lr == 0)
            val nextPrefix = prefix + step

            if (promotes) {
                out.add(SearchMove(steps = nextPrefix, promotes = true))
            } else {
                val savedFrom = board[row * BOARD_SIZE + col]
                val savedMid = board[mr * BOARD_SIZE + mc]
                board[row * BOARD_SIZE + col] = EMPTY
                board[mr * BOARD_SIZE + mc] = EMPTY
                board[lr * BOARD_SIZE + lc] = pieceCode

                collectCaptureChains(board, lr, lc, pieceCode, isAiTurn, nextPrefix, out)

                board[row * BOARD_SIZE + col] = savedFrom
                board[mr * BOARD_SIZE + mc] = savedMid
                board[lr * BOARD_SIZE + lc] = EMPTY
            }
        }
        if (!extended && prefix.isNotEmpty()) {
            out.add(SearchMove(steps = prefix, promotes = false))
        }
    }

    private fun applySearchMove(board: IntArray, mv: SearchMove) {
        for (step in mv.steps) {
            val fromIdx = step.from.row * BOARD_SIZE + step.from.col
            val toIdx = step.to.row * BOARD_SIZE + step.to.col
            var code = board[fromIdx]
            board[fromIdx] = EMPTY
            if (code == O_PAWN && step.to.row == BOARD_SIZE - 1) code = O_KING
            if (code == P_PAWN && step.to.row == 0) code = P_KING
            board[toIdx] = code
            if (step.captured != null) {
                board[step.captured.row * BOARD_SIZE + step.captured.col] = EMPTY
            }
        }
    }

    private fun evaluateBoard(board: IntArray): Int {
        var score = 0
        var aiMobility = 0
        var playerMobility = 0

        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val code = board[r * BOARD_SIZE + c]
                if (code == EMPTY) continue
                val isCenter = r in 2..5 && c in 2..5
                val isInnerCenter = r in 3..4 && c in 2..5
                val isEdge = c == 0 || c == BOARD_SIZE - 1

                when (code) {
                    O_PAWN -> {
                        score += 100
                        score += r * 6 // advancement
                        if (r == 0) score += 10 // guard back rank
                        if (isCenter) score += 14
                        if (isInnerCenter) score += 8
                        if (isEdge) score += 5
                        aiMobility += countPieceMobility(board, r, c, code, isAi = true)
                    }
                    O_KING -> {
                        score += 290
                        if (isCenter) score += 20
                        if (isInnerCenter) score += 10
                        aiMobility += countPieceMobility(board, r, c, code, isAi = true)
                    }
                    P_PAWN -> {
                        score -= 100
                        score -= (7 - r) * 6
                        if (r == 7) score -= 10
                        if (isCenter) score -= 14
                        if (isInnerCenter) score -= 8
                        if (isEdge) score -= 5
                        playerMobility += countPieceMobility(board, r, c, code, isAi = false)
                    }
                    P_KING -> {
                        score -= 290
                        if (isCenter) score -= 20
                        if (isInnerCenter) score -= 10
                        playerMobility += countPieceMobility(board, r, c, code, isAi = false)
                    }
                }
            }
        }
        score += (aiMobility - playerMobility) * 4
        return score
    }

    private fun countPieceMobility(board: IntArray, r: Int, c: Int, code: Int, isAi: Boolean): Int {
        var mob = 0
        val dirs = searchDirsFor(code)
        for (i in dirs.indices step 2) {
            val dr = dirs[i]
            val dc = dirs[i + 1]
            val nr = r + dr
            val nc = c + dc
            if (nr !in 0 until BOARD_SIZE || nc !in 0 until BOARD_SIZE) continue
            val target = board[nr * BOARD_SIZE + nc]
            if (target == EMPTY) {
                mob++
            } else if (!belongsTo(target, isAi)) {
                val jr = r + 2 * dr
                val jc = c + 2 * dc
                if (jr in 0 until BOARD_SIZE && jc in 0 until BOARD_SIZE && board[jr * BOARD_SIZE + jc] == EMPTY) {
                    mob += 3 // capture threat bonus
                }
            }
        }
        return mob
    }

    private fun belongsTo(code: Int, isAi: Boolean): Boolean =
        if (isAi) code < 0 else code > 0

    private fun searchDirsFor(code: Int): IntArray = when (code) {
        P_PAWN -> SEARCH_P_PAWN_DIRS
        O_PAWN -> SEARCH_O_PAWN_DIRS
        else -> SEARCH_KING_DIRS
    }

    private companion object {
        const val EMPTY = 0
        const val P_PAWN = 1
        const val P_KING = 2
        const val O_PAWN = -1
        const val O_KING = -2
        const val MAX_SEARCH_NODES = 100_000

        val PLAYER_PAWN_DIRS = listOf(-1 to -1, -1 to 1)
        val OPPONENT_PAWN_DIRS = listOf(1 to -1, 1 to 1)
        val KING_DIRS = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)

        val SEARCH_P_PAWN_DIRS = intArrayOf(-1, -1, -1, 1)
        val SEARCH_O_PAWN_DIRS = intArrayOf(1, -1, 1, 1)
        val SEARCH_KING_DIRS = intArrayOf(-1, -1, -1, 1, 1, -1, 1, 1)
    }
}
