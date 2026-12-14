package re.ekho.gaming.gridduel.engine

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min

class GameEngine(
    private val aiMoveDelaySeconds: Float = 0f,
    private val onSoundEvent: (GameSoundEvent) -> Unit = {},
    private val onHapticLight: () -> Unit = {},
    private val onHapticMedium: () -> Unit = {},
    private val onHapticHeavy: () -> Unit = {},
    private val onLevelVictory: (
        levelNumber: Int,
        starsEarned: Int,
        score: Int,
        movesPlaced: Int,
        threeInRowWins: Int,
        fourInRowWins: Int,
        perfectBlocks: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        movesPlaced: Int,
        wins: Int,
        threeInRowWins: Int,
        fourInRowWins: Int,
        perfectBlocks: Int,
        maxStreak: Int
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    private val onEndlessWaveCleared: (
        completedWave: Int,
        nextWave: Int,
        score: Int,
        wasBoss: Boolean
    ) -> Unit = { _, _, _, _ -> }
) {
    private var gridSize = 3
    private var winLength = 3
    private var grid = Array(4) { Array(4) { CellOwner.EMPTY } }

    private var mode = GameMode.CAMPAIGN
    private var status = GameStatus.READY
    private var currentTurn = CellOwner.PLAYER_X
    private var currentLevelMeta: LevelMetadata = LevelCatalog.forLevel(1)

    private var endlessWave = 1
    private var endlessStreak = 0
    private var pendingWaveClear: WaveClearSummary? = null

    private var score = 0
    private var bestScore = 0
    private var bossHp = 0
    private var bossMaxHp = 0
    private var playerBossRounds = 0
    private var bossRoundsWon = 0
    private var roundIndex = 1

    private var movesRun = 0
    private var winsRun = 0
    private var hintsRemaining = 2
    private var hintsUsedRun = 0
    private var starsEarned = 0

    private var winningLine: List<Pair<Int, Int>> = emptyList()
    private var lastMoveCell: Pair<Int, Int>? = null
    private var hintCell: Pair<Int, Int>? = null
    private var transientBanner = ""
    private var transientBannerTimer = 0f
    private var shakeIntensity = 0f

    private var aiThinking = false
    private var aiDelayRemaining = 0f
    private var local2P = Local2PStats()

    // Incremental stats flushed to DataStore
    private var deltaDuelsPlayed = 0
    private var deltaWins = 0
    private var deltaMovesPlaced = 0
    private var deltaThreeInRowWins = 0
    private var deltaFourInRowWins = 0
    private var deltaPerfectBlocks = 0
    private var deltaBossesDefeated = 0
    private var deltaMaxStreak = 0

    fun startCampaignLevel(levelNumber: Int, bestLevelScore: Int = 0) {
        mode = GameMode.CAMPAIGN
        endlessWave = 1
        endlessStreak = 0
        bestScore = bestLevelScore
        resetRunCounters()
        val meta = LevelCatalog.forLevel(levelNumber)
        currentLevelMeta = meta
        bossMaxHp = if (meta.isBoss) meta.bossHp else 0
        bossHp = bossMaxHp
        playerBossRounds = 0
        bossRoundsWon = 0
        roundIndex = 1
        hintsRemaining = meta.startHints
        loadBoardForRound(meta, roundIndex)
        status = GameStatus.PLAYING
    }

    fun startEndlessRun(bestEndlessScore: Int = 0) {
        mode = GameMode.ENDLESS
        endlessWave = 1
        endlessStreak = 0
        bestScore = bestEndlessScore
        resetRunCounters()
        val meta = LevelCatalog.endlessWaveLevel(1)
        currentLevelMeta = meta
        bossMaxHp = if (meta.isBoss) meta.bossHp else 0
        bossHp = bossMaxHp
        playerBossRounds = 0
        bossRoundsWon = 0
        roundIndex = 1
        hintsRemaining = meta.startHints
        loadBoardForRound(meta, roundIndex)
        status = GameStatus.PLAYING
    }

    fun startLocal2P(gridSize: Int = 3) {
        val gSize = if (gridSize == 4) 4 else 3
        mode = GameMode.LOCAL_2P
        endlessWave = 1
        endlessStreak = 0
        bestScore = 0
        resetRunCounters()
        local2P = Local2PStats(p1Wins = 0, p2Wins = 0, draws = 0, roundNumber = 1)
        currentLevelMeta = LevelMetadata(
            number = 1,
            chapter = 1,
            chapterTitle = "Duel Local",
            title = "Duel 2 Joueurs (${gSize}×${gSize})",
            subtitle = "J1 (X) vs J2 (O) • $gSize alignés",
            gridSize = gSize,
            winLength = gSize,
            aiTier = AiTier.GRANDMASTER,
            aiMaxDepth = 9,
            startHints = 0
        )
        bossMaxHp = 0
        bossHp = 0
        playerBossRounds = 0
        bossRoundsWon = 0
        roundIndex = 1
        hintsRemaining = 0
        initEmptyGrid(gSize, gSize)
        currentTurn = CellOwner.PLAYER_X
        status = GameStatus.PLAYING
    }

    fun setLocal2PGridSize(newGridSize: Int) {
        if (mode != GameMode.LOCAL_2P) return
        val gSize = if (newGridSize == 4) 4 else 3
        val keptStats = local2P.copy(
            roundNumber = local2P.roundNumber + 1,
            lastRoundWinner = null,
            roundFinished = false,
            resultLabel = ""
        )
        local2P = keptStats
        currentLevelMeta = currentLevelMeta.copy(
            title = "Duel 2 Joueurs (${gSize}×${gSize})",
            subtitle = "J1 (X) vs J2 (O) • $gSize alignés",
            gridSize = gSize,
            winLength = gSize
        )
        initEmptyGrid(gSize, gSize)
        currentTurn = if (keptStats.roundNumber % 2 == 1) CellOwner.PLAYER_X else CellOwner.PLAYER_O
        status = GameStatus.PLAYING
    }

    fun restartLocal2PRound() {
        if (mode != GameMode.LOCAL_2P) return
        val nextRound = if (local2P.roundFinished) local2P.roundNumber + 1 else local2P.roundNumber
        local2P = local2P.copy(
            roundNumber = nextRound,
            lastRoundWinner = null,
            roundFinished = false,
            resultLabel = ""
        )
        initEmptyGrid(gridSize, winLength)
        currentTurn = if (nextRound % 2 == 1) CellOwner.PLAYER_X else CellOwner.PLAYER_O
        status = GameStatus.PLAYING
    }

    private fun resetRunCounters() {
        score = 0
        movesRun = 0
        winsRun = 0
        hintsUsedRun = 0
        starsEarned = 0
        pendingWaveClear = null
        winningLine = emptyList()
        lastMoveCell = null
        hintCell = null
        transientBanner = ""
        transientBannerTimer = 0f
        shakeIntensity = 0f
        aiThinking = false
        aiDelayRemaining = 0f
    }

    private fun initEmptyGrid(size: Int, winLen: Int) {
        gridSize = size.coerceIn(3, 4)
        winLength = winLen.coerceIn(3, gridSize)
        for (r in 0 until 4) {
            for (c in 0 until 4) {
                grid[r][c] = CellOwner.EMPTY
            }
        }
        winningLine = emptyList()
        lastMoveCell = null
        hintCell = null
        aiThinking = false
        aiDelayRemaining = 0f
    }

    private fun loadBoardForRound(meta: LevelMetadata, round: Int) {
        if (meta.isBoss) {
            // Best-of-3 Bosses alternate between 4x4 (Alpha-Beta) and 3x3 tactical (Full Minimax)
            when (round % 3) {
                2 -> {
                    val (preX, preO) = LevelCatalog.tacticalOpening3x3(meta.number + round)
                    initEmptyGrid(3, 3)
                    preX.forEach { (c, r) -> grid[r][c] = CellOwner.PLAYER_X }
                    preO.forEach { (c, r) -> grid[r][c] = CellOwner.PLAYER_O }
                }
                else -> {
                    val blocks = if (round == 1) {
                        meta.blockedCells
                    } else {
                        LevelCatalog.blockedPattern4x4(meta.number + round)
                    }
                    initEmptyGrid(4, 3)
                    blocks.forEach { (c, r) ->
                        if (c in 0 until 4 && r in 0 until 4) grid[r][c] = CellOwner.BLOCKED
                    }
                }
            }
        } else {
            initEmptyGrid(meta.gridSize, meta.winLength)
            meta.blockedCells.forEach { (c, r) ->
                if (c in 0 until gridSize && r in 0 until gridSize) {
                    grid[r][c] = CellOwner.BLOCKED
                }
            }
            meta.prefilledX.forEach { (c, r) ->
                if (c in 0 until gridSize && r in 0 until gridSize && grid[r][c] == CellOwner.EMPTY) {
                    grid[r][c] = CellOwner.PLAYER_X
                }
            }
            meta.prefilledO.forEach { (c, r) ->
                if (c in 0 until gridSize && r in 0 until gridSize && grid[r][c] == CellOwner.EMPTY) {
                    grid[r][c] = CellOwner.PLAYER_O
                }
            }
        }
        currentTurn = CellOwner.PLAYER_X
    }

    fun pause() {
        if (status == GameStatus.PLAYING) status = GameStatus.PAUSED
    }

    fun resume() {
        if (status == GameStatus.PAUSED) {
            status = GameStatus.PLAYING
            if (mode != GameMode.LOCAL_2P && currentTurn == CellOwner.PLAYER_O && aiMoveDelaySeconds <= 0f) {
                executeAiTurn()
            }
        }
    }

    fun markCampaignComplete() {
        status = GameStatus.CAMPAIGN_COMPLETE
    }

    fun stepVisuals(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        if (shakeIntensity > 0f) {
            shakeIntensity = (shakeIntensity - dt * 3f).coerceAtLeast(0f)
        }
        if (transientBannerTimer > 0f) {
            transientBannerTimer -= dt
            if (transientBannerTimer <= 0f) {
                transientBanner = ""
            }
        }
        if (status == GameStatus.PLAYING && aiThinking) {
            aiDelayRemaining -= dt
            if (aiDelayRemaining <= 0f) {
                aiThinking = false
                executeAiTurn()
            }
        }
    }

    fun placeMove(col: Int, row: Int): Boolean {
        if (status != GameStatus.PLAYING) return false
        if (mode != GameMode.LOCAL_2P && (aiThinking || currentTurn != CellOwner.PLAYER_X)) return false
        if (mode == GameMode.LOCAL_2P && local2P.roundFinished) return false
        if (col !in 0 until gridSize || row !in 0 until gridSize) return false
        if (grid[row][col] != CellOwner.EMPTY) return false

        val mover = currentTurn
        val blockedImmediateThreat = if (mode != GameMode.LOCAL_2P && mover == CellOwner.PLAYER_X) {
            wouldWinIfPlaced(grid, gridSize, winLength, CellOwner.PLAYER_O, col, row)
        } else {
            false
        }

        grid[row][col] = mover
        lastMoveCell = col to row
        hintCell = null
        movesRun++
        if (mode != GameMode.LOCAL_2P) {
            deltaMovesPlaced++
            if (blockedImmediateThreat) {
                deltaPerfectBlocks++
                score += 65
                setTransientBanner("Menace bloquée ! +65", 1.4f)
            }
        }

        onSoundEvent(GameSoundEvent.MovePlaced)
        onHapticLight()

        val winResult = findWinningLine(grid, gridSize, winLength)
        if (winResult != null) {
            handleRoundOutcome(winner = winResult.first, line = winResult.second)
            return true
        }
        if (isBoardFull(grid, gridSize)) {
            handleRoundOutcome(winner = null, line = emptyList())
            return true
        }

        currentTurn = if (mover == CellOwner.PLAYER_X) CellOwner.PLAYER_O else CellOwner.PLAYER_X

        if (mode != GameMode.LOCAL_2P && currentTurn == CellOwner.PLAYER_O) {
            if (aiMoveDelaySeconds > 0f) {
                aiThinking = true
                aiDelayRemaining = aiMoveDelaySeconds
            } else {
                executeAiTurn()
            }
        }
        return true
    }

    private fun executeAiTurn() {
        if (status != GameStatus.PLAYING || currentTurn != CellOwner.PLAYER_O) return
        val depth = effectiveAiDepth()
        val move = findBestMove(
            board = grid,
            size = gridSize,
            winLen = winLength,
            aiOwner = CellOwner.PLAYER_O,
            maxDepth = depth
        ) ?: return

        val (col, row) = move
        grid[row][col] = CellOwner.PLAYER_O
        lastMoveCell = col to row
        onSoundEvent(GameSoundEvent.MovePlaced)
        onHapticLight()

        val winResult = findWinningLine(grid, gridSize, winLength)
        if (winResult != null) {
            handleRoundOutcome(winner = winResult.first, line = winResult.second)
            return
        }
        if (isBoardFull(grid, gridSize)) {
            handleRoundOutcome(winner = null, line = emptyList())
            return
        }
        currentTurn = CellOwner.PLAYER_X
    }

    private fun effectiveAiDepth(): Int {
        if (currentLevelMeta.isBoss && gridSize == 3) return 9
        return currentLevelMeta.aiMaxDepth
    }

    private fun handleRoundOutcome(winner: CellOwner?, line: List<Pair<Int, Int>>) {
        winningLine = line
        if (mode == GameMode.LOCAL_2P) {
            val updated = when (winner) {
                CellOwner.PLAYER_X -> local2P.copy(
                    p1Wins = local2P.p1Wins + 1,
                    lastRoundWinner = CellOwner.PLAYER_X,
                    roundFinished = true,
                    resultLabel = "Joueur 1 (X) remporte la manche !"
                )
                CellOwner.PLAYER_O -> local2P.copy(
                    p2Wins = local2P.p2Wins + 1,
                    lastRoundWinner = CellOwner.PLAYER_O,
                    roundFinished = true,
                    resultLabel = "Joueur 2 (O) remporte la manche !"
                )
                else -> local2P.copy(
                    draws = local2P.draws + 1,
                    lastRoundWinner = null,
                    roundFinished = true,
                    resultLabel = "Match nul !"
                )
            }
            local2P = updated
            if (winner != null) {
                onSoundEvent(GameSoundEvent.Victory)
                onHapticMedium()
            } else {
                onSoundEvent(GameSoundEvent.RoundDraw)
            }
            return
        }

        // 1P Campaign or Endless
        val mult = if (mode == GameMode.ENDLESS) currentLevelMeta.scoreMultiplier else 1f
        when (winner) {
            CellOwner.PLAYER_X -> {
                winsRun++
                deltaWins++
                deltaDuelsPlayed++
                if (winLength >= 4) deltaFourInRowWins++ else deltaThreeInRowWins++
                val speedBonus = ((gridSize * gridSize - movesRun).coerceAtLeast(0)) * 55
                val roundGain = ((420 + speedBonus) * mult).toInt()
                score += roundGain
                if (score > bestScore) bestScore = score

                if (currentLevelMeta.isBoss) {
                    playerBossRounds++
                    bossHp = (bossMaxHp - playerBossRounds).coerceAtLeast(0)
                    onSoundEvent(GameSoundEvent.BossHit)
                    onHapticMedium()
                    shakeIntensity = 0.7f
                    if (bossHp <= 0) {
                        deltaBossesDefeated++
                        val bossBonus = (380 * mult).toInt()
                        score += bossBonus
                        if (score > bestScore) bestScore = score
                        completeVictoryOrWave(wasDraw = false)
                    } else {
                        roundIndex++
                        setTransientBanner("Boss touché ! Manche suivante ($playerBossRounds/$bossMaxHp)", 2.0f)
                        loadBoardForRound(currentLevelMeta, roundIndex)
                    }
                } else {
                    completeVictoryOrWave(wasDraw = false)
                }
            }

            CellOwner.PLAYER_O -> {
                deltaDuelsPlayed++
                if (currentLevelMeta.isBoss) {
                    bossRoundsWon++
                    onSoundEvent(GameSoundEvent.BossHit)
                    onHapticHeavy()
                    shakeIntensity = 0.9f
                    if (bossRoundsWon >= bossMaxHp) {
                        triggerDefeat()
                    } else {
                        roundIndex++
                        setTransientBanner("Manche perdue ! Reprenez l'avantage !", 2.0f)
                        loadBoardForRound(currentLevelMeta, roundIndex)
                    }
                } else {
                    triggerDefeat()
                }
            }

            else -> {
                // Draw
                onSoundEvent(GameSoundEvent.RoundDraw)
                if (mode == GameMode.ENDLESS && currentLevelMeta.waveArchetype == EndlessWaveArchetype.CLASSIC_3X3) {
                    // Holding a draw against 100% unbeatable full Minimax on an empty 3x3 qualifies!
                    deltaDuelsPlayed++
                    val drawGain = (220 * mult).toInt()
                    score += drawGain
                    if (score > bestScore) bestScore = score
                    completeVictoryOrWave(wasDraw = true)
                } else {
                    score += (80 * mult).toInt()
                    if (score > bestScore) bestScore = score
                    roundIndex++
                    setTransientBanner("Match nul ! Revanche immédiate", 1.8f)
                    loadBoardForRound(currentLevelMeta, roundIndex)
                }
            }
        }
    }

    private fun completeVictoryOrWave(wasDraw: Boolean) {
        if (mode == GameMode.CAMPAIGN) {
            val noHintBonus = if (hintsUsedRun == 0) 220 else 0
            score += noHintBonus
            if (score > bestScore) bestScore = score
            starsEarned = when {
                score >= currentLevelMeta.target3Stars -> 3
                score >= currentLevelMeta.target2Stars -> 2
                else -> 1
            }
            status = GameStatus.VICTORY
            onSoundEvent(GameSoundEvent.Victory)
            onHapticHeavy()
            onLevelVictory(
                currentLevelMeta.number,
                starsEarned,
                score,
                deltaMovesPlaced,
                deltaThreeInRowWins,
                deltaFourInRowWins,
                deltaPerfectBlocks,
                currentLevelMeta.isBoss
            )
            // Consumed in onLevelVictory callback to avoid double-counting on flushLiveStats
            drainIncrementalStats()
        } else if (mode == GameMode.ENDLESS) {
            endlessStreak++
            if (endlessStreak > deltaMaxStreak) deltaMaxStreak = endlessStreak

            val completed = endlessWave
            val next = completed + 1
            val waveBonus = if (wasDraw) 120 + completed * 20 else 280 + completed * 45
            score += waveBonus
            if (score > bestScore) bestScore = score
            if (completed % 3 == 0 && hintsRemaining < 4) {
                hintsRemaining++
            }
            val nextMeta = LevelCatalog.endlessWaveLevel(next)
            val rewardText = buildString {
                if (wasDraw) append("Égalité face à l'Oracle imbattable")
                else append("Série : $endlessStreak victoires")
                if (completed % 3 == 0) append(" • +1 Indice tactique")
            }
            pendingWaveClear = WaveClearSummary(
                completedWave = completed,
                nextWave = next,
                bonusScore = waveBonus,
                rewardText = rewardText,
                wasBoss = currentLevelMeta.isBoss,
                bossName = currentLevelMeta.bossName,
                nextWaveTitle = nextMeta.title,
                nextWaveRule = nextMeta.subtitle,
                nextIsBoss = nextMeta.isBoss
            )
            status = GameStatus.WAVE_CLEAR
            onSoundEvent(GameSoundEvent.Victory)
            onHapticMedium()
            onEndlessWaveCleared(completed, next, score, currentLevelMeta.isBoss)
        }
    }

    fun advanceEndlessWave(): Boolean {
        if (mode != GameMode.ENDLESS || status != GameStatus.WAVE_CLEAR) return false
        val nextWave = pendingWaveClear?.nextWave ?: (endlessWave + 1)
        pendingWaveClear = null
        endlessWave = nextWave
        val nextMeta = LevelCatalog.endlessWaveLevel(nextWave)
        currentLevelMeta = nextMeta
        bossMaxHp = if (nextMeta.isBoss) nextMeta.bossHp else 0
        bossHp = bossMaxHp
        playerBossRounds = 0
        bossRoundsWon = 0
        roundIndex = 1
        loadBoardForRound(nextMeta, roundIndex)
        status = GameStatus.PLAYING
        return true
    }

    private fun triggerDefeat() {
        status = GameStatus.GAME_OVER
        onSoundEvent(GameSoundEvent.GameOver)
        onHapticHeavy()
        if (mode == GameMode.ENDLESS) {
            onEndlessGameOver(
                score,
                endlessWave,
                deltaMovesPlaced,
                deltaWins,
                deltaThreeInRowWins,
                deltaFourInRowWins,
                deltaPerfectBlocks,
                max(deltaMaxStreak, endlessStreak)
            )
            drainIncrementalStats()
        }
    }

    fun useHint(): Boolean {
        if (status != GameStatus.PLAYING || mode == GameMode.LOCAL_2P) return false
        if (aiThinking || currentTurn != CellOwner.PLAYER_X) return false
        if (hintsRemaining <= 0) return false
        val best = computeBestMoveFor(CellOwner.PLAYER_X) ?: return false
        hintsRemaining--
        hintsUsedRun++
        hintCell = best
        setTransientBanner("Indice : case (${best.first + 1}, ${best.second + 1})", 2.4f)
        onSoundEvent(GameSoundEvent.HintUsed)
        onHapticLight()
        return true
    }

    fun computeBestMoveFor(owner: CellOwner): Pair<Int, Int>? {
        val depth = if (gridSize == 3) 9 else 5
        return findBestMove(
            board = grid,
            size = gridSize,
            winLen = winLength,
            aiOwner = owner,
            maxDepth = depth
        )
    }

    /**
     * Allows unit tests or puzzle setups to configure a specific board state directly.
     */
    internal fun setBoardForTesting(
        cells: Array<Array<CellOwner>>,
        winLen: Int = cells.size,
        nextTurn: CellOwner = CellOwner.PLAYER_X,
        aiDepth: Int = 9
    ) {
        val sz = cells.size.coerceIn(3, 4)
        initEmptyGrid(sz, winLen)
        for (r in 0 until sz) {
            for (c in 0 until sz) {
                grid[r][c] = cells[r][c]
            }
        }
        currentLevelMeta = currentLevelMeta.copy(gridSize = sz, winLength = winLen, aiMaxDepth = aiDepth)
        currentTurn = nextTurn
        status = GameStatus.PLAYING
    }

    fun drainIncrementalStats(): IncrementalStatsDelta {
        val delta = IncrementalStatsDelta(
            duelsPlayed = deltaDuelsPlayed,
            wins = deltaWins,
            movesPlaced = deltaMovesPlaced,
            threeInRowWins = deltaThreeInRowWins,
            fourInRowWins = deltaFourInRowWins,
            perfectBlocks = deltaPerfectBlocks,
            bossesDefeated = deltaBossesDefeated,
            maxStreak = deltaMaxStreak
        )
        deltaDuelsPlayed = 0
        deltaWins = 0
        deltaMovesPlaced = 0
        deltaThreeInRowWins = 0
        deltaFourInRowWins = 0
        deltaPerfectBlocks = 0
        deltaBossesDefeated = 0
        deltaMaxStreak = 0
        return delta
    }

    fun exportEndlessRunJson(): String? {
        if (mode != GameMode.ENDLESS) return null
        if (status == GameStatus.GAME_OVER || status == GameStatus.READY || status == GameStatus.CAMPAIGN_COMPLETE) {
            return null
        }
        val root = JSONObject()
        root.put("schema", 1)
        if (status == GameStatus.WAVE_CLEAR && pendingWaveClear != null) {
            val nextW = pendingWaveClear!!.nextWave
            val nextMeta = LevelCatalog.endlessWaveLevel(nextW)
            root.put("endlessWave", nextW)
            root.put("score", score)
            root.put("endlessStreak", endlessStreak)
            root.put("movesRun", movesRun)
            root.put("winsRun", winsRun)
            root.put("hintsRemaining", hintsRemaining)
            root.put("gridSize", nextMeta.gridSize)
            root.put("winLength", nextMeta.winLength)
            root.put("bossHp", if (nextMeta.isBoss) nextMeta.bossHp else 0)
            root.put("bossMaxHp", if (nextMeta.isBoss) nextMeta.bossHp else 0)
            root.put("playerBossRounds", 0)
            root.put("bossRoundsWon", 0)
            root.put("roundIndex", 1)
            root.put("currentTurn", CellOwner.PLAYER_X.ordinal)
            val freshArr = JSONArray()
            for (r in 0 until nextMeta.gridSize) {
                for (c in 0 until nextMeta.gridSize) {
                    val owner = when {
                        (c to r) in nextMeta.blockedCells -> CellOwner.BLOCKED
                        (c to r) in nextMeta.prefilledX -> CellOwner.PLAYER_X
                        (c to r) in nextMeta.prefilledO -> CellOwner.PLAYER_O
                        else -> CellOwner.EMPTY
                    }
                    freshArr.put(owner.ordinal)
                }
            }
            root.put("grid", freshArr)
        } else {
            root.put("endlessWave", endlessWave)
            root.put("score", score)
            root.put("endlessStreak", endlessStreak)
            root.put("movesRun", movesRun)
            root.put("winsRun", winsRun)
            root.put("hintsRemaining", hintsRemaining)
            root.put("gridSize", gridSize)
            root.put("winLength", winLength)
            root.put("bossHp", bossHp)
            root.put("bossMaxHp", bossMaxHp)
            root.put("playerBossRounds", playerBossRounds)
            root.put("bossRoundsWon", bossRoundsWon)
            root.put("roundIndex", roundIndex)
            root.put("currentTurn", currentTurn.ordinal)
            val arr = JSONArray()
            for (r in 0 until gridSize) {
                for (c in 0 until gridSize) {
                    arr.put(grid[r][c].ordinal)
                }
            }
            root.put("grid", arr)
        }
        return root.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int = 0): Boolean {
        if (rawJson.isBlank()) return false
        return runCatching {
            val obj = JSONObject(rawJson)
            if (obj.optInt("schema", 0) != 1) return false
            val wave = obj.optInt("endlessWave", 0).coerceAtLeast(1)
            val gSize = obj.optInt("gridSize", 3).coerceIn(3, 4)
            val wLen = obj.optInt("winLength", 3).coerceIn(3, gSize)
            val arr = obj.optJSONArray("grid") ?: return false
            if (arr.length() != gSize * gSize) return false

            mode = GameMode.ENDLESS
            resetRunCounters()
            endlessWave = wave
            val meta = LevelCatalog.endlessWaveLevel(wave)
            currentLevelMeta = meta
            score = obj.optInt("score", 0).coerceAtLeast(0)
            bestScore = max(bestEndlessScore, score)
            endlessStreak = obj.optInt("endlessStreak", 0).coerceAtLeast(0)
            movesRun = obj.optInt("movesRun", 0).coerceAtLeast(0)
            winsRun = obj.optInt("winsRun", 0).coerceAtLeast(0)
            hintsRemaining = obj.optInt("hintsRemaining", meta.startHints).coerceAtLeast(0)
            bossMaxHp = obj.optInt("bossMaxHp", if (meta.isBoss) meta.bossHp else 0).coerceAtLeast(0)
            bossHp = obj.optInt("bossHp", bossMaxHp).coerceIn(0, max(1, bossMaxHp))
            playerBossRounds = obj.optInt("playerBossRounds", 0).coerceAtLeast(0)
            bossRoundsWon = obj.optInt("bossRoundsWon", 0).coerceAtLeast(0)
            roundIndex = obj.optInt("roundIndex", 1).coerceAtLeast(1)

            initEmptyGrid(gSize, wLen)
            for (r in 0 until gSize) {
                for (c in 0 until gSize) {
                    val ord = arr.optInt(r * gSize + c, 0)
                    grid[r][c] = CellOwner.entries.getOrElse(ord) { CellOwner.EMPTY }
                }
            }
            val restoredTurn = CellOwner.entries.getOrElse(
                obj.optInt("currentTurn", CellOwner.PLAYER_X.ordinal)
            ) { CellOwner.PLAYER_X }
            currentTurn = if (restoredTurn == CellOwner.PLAYER_O) CellOwner.PLAYER_O else CellOwner.PLAYER_X
            status = GameStatus.PLAYING
            if (currentTurn == CellOwner.PLAYER_O) {
                if (aiMoveDelaySeconds > 0f) {
                    aiThinking = true
                    aiDelayRemaining = aiMoveDelaySeconds
                } else {
                    executeAiTurn()
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun setTransientBanner(msg: String, durationSec: Float) {
        transientBanner = msg
        transientBannerTimer = durationSec
    }

    fun snapshot(): GameRenderSnapshot {
        val boardCopy = (0 until gridSize).map { r ->
            (0 until gridSize).map { c -> grid[r][c] }
        }
        return GameRenderSnapshot(
            grid = boardCopy,
            gridSize = gridSize,
            winLength = winLength,
            winningLine = winningLine,
            lastMoveCell = lastMoveCell,
            hintCell = hintCell,
            status = status,
            mode = mode,
            currentTurn = currentTurn,
            aiThinking = aiThinking,
            levelMeta = currentLevelMeta,
            endlessWave = endlessWave,
            endlessStreak = endlessStreak,
            score = score,
            bestScore = bestScore,
            bossHp = bossHp,
            bossMaxHp = bossMaxHp,
            playerBossRounds = playerBossRounds,
            bossRoundsWon = bossRoundsWon,
            roundIndex = roundIndex,
            movesRun = movesRun,
            winsRun = winsRun,
            hintsRemaining = hintsRemaining,
            starsEarned = starsEarned,
            local2P = local2P,
            waveClearSummary = pendingWaveClear,
            transientBanner = transientBanner,
            shakeIntensity = shakeIntensity
        )
    }

    companion object {
        private val preferredOrder3x3 = listOf(
            1 to 1,
            0 to 0, 2 to 0, 0 to 2, 2 to 2,
            1 to 0, 0 to 1, 2 to 1, 1 to 2
        )

        private val preferredOrder4x4 = listOf(
            1 to 1, 2 to 1, 1 to 2, 2 to 2,
            0 to 0, 3 to 0, 0 to 3, 3 to 3,
            1 to 0, 2 to 0, 0 to 1, 3 to 1,
            0 to 2, 3 to 2, 1 to 3, 2 to 3
        )

        fun findBestMove(
            board: Array<Array<CellOwner>>,
            size: Int,
            winLen: Int,
            aiOwner: CellOwner,
            maxDepth: Int
        ): Pair<Int, Int>? {
            val humanOwner = if (aiOwner == CellOwner.PLAYER_O) CellOwner.PLAYER_X else CellOwner.PLAYER_O
            val ordered = if (size == 3) preferredOrder3x3 else preferredOrder4x4
            val emptyCells = ordered.filter { (c, r) ->
                c in 0 until size && r in 0 until size && board[r][c] == CellOwner.EMPTY
            }
            if (emptyCells.isEmpty()) return null

            // 1. Immediate 1-move win check
            for ((c, r) in emptyCells) {
                if (wouldWinIfPlaced(board, size, winLen, aiOwner, c, r)) {
                    return c to r
                }
            }

            // 2. Immediate 1-move opponent threat block check
            for ((c, r) in emptyCells) {
                if (wouldWinIfPlaced(board, size, winLen, humanOwner, c, r)) {
                    return c to r
                }
            }

            val windows = buildOpenWindows(board, size, winLen)
            val effectiveDepth = when {
                size == 3 && maxDepth >= 9 -> 9
                size == 4 && emptyCells.size <= 8 -> 8
                else -> maxDepth.coerceAtLeast(1)
            }

            var bestMove = emptyCells.first()
            var bestScore = Int.MIN_VALUE / 2
            var alpha = Int.MIN_VALUE / 2
            val beta = Int.MAX_VALUE / 2

            for ((c, r) in emptyCells) {
                board[r][c] = aiOwner
                val score = alphaBeta(
                    board = board,
                    size = size,
                    winLen = winLen,
                    windows = windows,
                    aiOwner = aiOwner,
                    humanOwner = humanOwner,
                    depth = effectiveDepth - 1,
                    ply = 1,
                    isMaximizing = false,
                    alpha = alpha,
                    beta = beta,
                    orderedCells = emptyCells
                )
                board[r][c] = CellOwner.EMPTY
                if (score > bestScore) {
                    bestScore = score
                    bestMove = c to r
                }
                alpha = max(alpha, bestScore)
            }
            return bestMove
        }

        private fun alphaBeta(
            board: Array<Array<CellOwner>>,
            size: Int,
            winLen: Int,
            windows: List<List<Pair<Int, Int>>>,
            aiOwner: CellOwner,
            humanOwner: CellOwner,
            depth: Int,
            ply: Int,
            isMaximizing: Boolean,
            alpha: Int,
            beta: Int,
            orderedCells: List<Pair<Int, Int>>
        ): Int {
            val winner = checkWinnerFromWindows(board, windows, winLen)
            if (winner == aiOwner) return 10_000 - ply * 60
            if (winner == humanOwner) return -10_000 + ply * 60

            var hasEmpty = false
            for ((c, r) in orderedCells) {
                if (board[r][c] == CellOwner.EMPTY) {
                    hasEmpty = true
                    break
                }
            }
            if (!hasEmpty) return 0
            if (depth <= 0) {
                return evaluateHeuristic(board, size, windows, aiOwner, humanOwner)
            }

            var a = alpha
            var b = beta

            if (isMaximizing) {
                var best = Int.MIN_VALUE / 2
                for ((c, r) in orderedCells) {
                    if (board[r][c] != CellOwner.EMPTY) continue
                    board[r][c] = aiOwner
                    val valScore = alphaBeta(
                        board, size, winLen, windows, aiOwner, humanOwner,
                        depth - 1, ply + 1, false, a, b, orderedCells
                    )
                    board[r][c] = CellOwner.EMPTY
                    best = max(best, valScore)
                    a = max(a, best)
                    if (a >= b) break
                }
                return best
            } else {
                var best = Int.MAX_VALUE / 2
                for ((c, r) in orderedCells) {
                    if (board[r][c] != CellOwner.EMPTY) continue
                    board[r][c] = humanOwner
                    val valScore = alphaBeta(
                        board, size, winLen, windows, aiOwner, humanOwner,
                        depth - 1, ply + 1, true, a, b, orderedCells
                    )
                    board[r][c] = CellOwner.EMPTY
                    best = min(best, valScore)
                    b = min(b, best)
                    if (a >= b) break
                }
                return best
            }
        }

        private fun evaluateHeuristic(
            board: Array<Array<CellOwner>>,
            size: Int,
            windows: List<List<Pair<Int, Int>>>,
            aiOwner: CellOwner,
            humanOwner: CellOwner
        ): Int {
            var score = 0
            for (win in windows) {
                var aiCount = 0
                var huCount = 0
                for ((c, r) in win) {
                    when (board[r][c]) {
                        aiOwner -> aiCount++
                        humanOwner -> huCount++
                        else -> {}
                    }
                }
                if (aiCount > 0 && huCount > 0) continue
                if (aiCount > 0) {
                    score += when (aiCount) {
                        1 -> 6
                        2 -> 48
                        3 -> 420
                        else -> 1200
                    }
                } else if (huCount > 0) {
                    score -= when (huCount) {
                        1 -> 8
                        2 -> 64
                        3 -> 520
                        else -> 1400
                    }
                }
            }
            // Center control tie-breaker
            val centers = if (size == 3) {
                listOf(1 to 1)
            } else {
                listOf(1 to 1, 2 to 1, 1 to 2, 2 to 2)
            }
            for ((c, r) in centers) {
                when (board[r][c]) {
                    aiOwner -> score += 5
                    humanOwner -> score -= 5
                    else -> {}
                }
            }
            return score
        }

        private fun buildOpenWindows(
            board: Array<Array<CellOwner>>,
            size: Int,
            winLen: Int
        ): List<List<Pair<Int, Int>>> {
            val result = mutableListOf<List<Pair<Int, Int>>>()
            val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
            for (r in 0 until size) {
                for (c in 0 until size) {
                    for ((dc, dr) in dirs) {
                        val endC = c + dc * (winLen - 1)
                        val endR = r + dr * (winLen - 1)
                        if (endC !in 0 until size || endR !in 0 until size) continue
                        val line = (0 until winLen).map { step -> (c + dc * step) to (r + dr * step) }
                        if (line.none { (lc, lr) -> board[lr][lc] == CellOwner.BLOCKED }) {
                            result.add(line)
                        }
                    }
                }
            }
            return result
        }

        private fun checkWinnerFromWindows(
            board: Array<Array<CellOwner>>,
            windows: List<List<Pair<Int, Int>>>,
            winLen: Int
        ): CellOwner? {
            for (win in windows) {
                val first = board[win[0].second][win[0].first]
                if (first != CellOwner.PLAYER_X && first != CellOwner.PLAYER_O) continue
                var allMatch = true
                for (i in 1 until winLen) {
                    val (c, r) = win[i]
                    if (board[r][c] != first) {
                        allMatch = false
                        break
                    }
                }
                if (allMatch) return first
            }
            return null
        }

        fun wouldWinIfPlaced(
            board: Array<Array<CellOwner>>,
            size: Int,
            winLen: Int,
            owner: CellOwner,
            col: Int,
            row: Int
        ): Boolean {
            if (board[row][col] != CellOwner.EMPTY) return false
            board[row][col] = owner
            val res = findWinningLine(board, size, winLen)?.first == owner
            board[row][col] = CellOwner.EMPTY
            return res
        }

        fun findWinningLine(
            board: Array<Array<CellOwner>>,
            size: Int,
            winLen: Int
        ): Pair<CellOwner, List<Pair<Int, Int>>>? {
            val dirs = listOf(1 to 0, 0 to 1, 1 to 1, 1 to -1)
            for (r in 0 until size) {
                for (c in 0 until size) {
                    val owner = board[r][c]
                    if (owner != CellOwner.PLAYER_X && owner != CellOwner.PLAYER_O) continue
                    for ((dc, dr) in dirs) {
                        val endC = c + dc * (winLen - 1)
                        val endR = r + dr * (winLen - 1)
                        if (endC !in 0 until size || endR !in 0 until size) continue
                        var matched = true
                        for (step in 1 until winLen) {
                            if (board[r + dr * step][c + dc * step] != owner) {
                                matched = false
                                break
                            }
                        }
                        if (matched) {
                            val line = (0 until winLen).map { step -> (c + dc * step) to (r + dr * step) }
                            return owner to line
                        }
                    }
                }
            }
            return null
        }

        private fun isBoardFull(board: Array<Array<CellOwner>>, size: Int): Boolean {
            for (r in 0 until size) {
                for (c in 0 until size) {
                    if (board[r][c] == CellOwner.EMPTY) return false
                }
            }
            return true
        }
    }
}
