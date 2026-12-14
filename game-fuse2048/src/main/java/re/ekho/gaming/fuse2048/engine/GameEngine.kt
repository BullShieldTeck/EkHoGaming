package re.ekho.gaming.fuse2048.engine

import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

private data class UndoState(
    val grid: Array<Array<BoardCell>>,
    val score: Int,
    val bossHp: Int,
    val comboStreak: Int,
    val sealsBrokenRun: Int,
    val endlessWaveSealsBroken: Int,
    val endlessWaveMerges: Int,
    val mergesRun: Int,
    val movesRun: Int
)

class GameEngine(
    private val onSoundEvent: (GameSoundEvent) -> Unit = {},
    private val onHapticLight: () -> Unit = {},
    private val onHapticMedium: () -> Unit = {},
    private val onHapticHeavy: () -> Unit = {},
    private val onLevelVictory: (
        level: Int,
        stars: Int,
        score: Int,
        merges: Int,
        sealsBroken: Int,
        moves: Int,
        highestTile: Int,
        maxCombo: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        merges: Int,
        sealsBroken: Int,
        moves: Int,
        highestTile: Int,
        maxCombo: Int
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    private val onEndlessWaveCleared: (
        completedWave: Int,
        nextWave: Int,
        score: Int,
        highestTile: Int
    ) -> Unit = { _, _, _, _ -> }
) {
    private var theme: GameTheme = GameThemes.MagmaPulse
    private var status: GameStatus = GameStatus.PLAYING
    private var isEndless: Boolean = false
    private var levelMeta: LevelMetadata = LevelCatalog.getMetadata(1)
    private var endlessWave: Int = 1

    private var grid: Array<Array<BoardCell>> = emptyGrid()
    private var undoSnapshot: UndoState? = null

    private var score: Int = 0
    private var bestScore: Int = 0
    private var highestTileRun: Int = 2
    private var mergesRun: Int = 0
    private var endlessWaveMerges: Int = 0
    private var sealsBrokenRun: Int = 0
    private var endlessWaveSealsBroken: Int = 0
    private var movesRun: Int = 0
    private var comboStreak: Int = 0
    private var maxComboRun: Int = 0

    private var undoCharges: Int = 2
    private var hammerCharges: Int = 1
    private var swapCharges: Int = 1
    private var bossHp: Int = 0
    private var bossMaxHp: Int = 0
    private var starsEarned: Int = 0
    private var waveClearSummary: WaveClearSummary? = null

    private var pendingMerges: Int = 0
    private var pendingSealsBroken: Int = 0
    private var pendingMoves: Int = 0
    private var pendingHighestTile: Int = 0
    private var pendingMaxCombo: Int = 0
    private var pendingBossesDefeated: Int = 0

    private var nextEffectId: Long = 1L
    private val mergeBursts = mutableListOf<MergeBurstEffect>()
    private val popups = mutableListOf<FloatingPopup>()

    private fun emptyGrid(): Array<Array<BoardCell>> =
        Array(BOARD_SIZE) { Array(BOARD_SIZE) { BoardCell() } }

    private fun cloneGrid(src: Array<Array<BoardCell>>): Array<Array<BoardCell>> =
        Array(BOARD_SIZE) { r -> Array(BOARD_SIZE) { c -> src[r][c].copy(isNew = false, justMerged = false) } }

    fun updateTheme(newTheme: GameTheme) {
        theme = newTheme
    }

    fun startCampaignLevel(levelNumber: Int, bestLevelScore: Int) {
        isEndless = false
        levelMeta = LevelCatalog.getMetadata(levelNumber)
        endlessWave = 1
        resetRunCounters(bestLevelScore)
        grid = emptyGrid()
        seedSealedCells(levelMeta.initialSeals, levelMeta.sealHp)
        spawnRandomTile(forceTwo = true)
        spawnRandomTile(forceTwo = false)
        highestTileRun = computeHighestTileOnBoard()
        status = GameStatus.PLAYING
    }

    fun startEndlessRun(bestEndlessScore: Int) {
        isEndless = true
        endlessWave = 1
        levelMeta = LevelCatalog.endlessWaveLevel(1)
        resetRunCounters(bestEndlessScore)
        grid = emptyGrid()
        seedSealedCells(levelMeta.initialSeals, levelMeta.sealHp)
        spawnRandomTile(forceTwo = true)
        spawnRandomTile(forceTwo = false)
        highestTileRun = computeHighestTileOnBoard()
        status = GameStatus.PLAYING
    }

    private fun resetRunCounters(best: Int) {
        score = 0
        bestScore = best
        highestTileRun = 2
        mergesRun = 0
        endlessWaveMerges = 0
        sealsBrokenRun = 0
        endlessWaveSealsBroken = 0
        movesRun = 0
        comboStreak = 0
        maxComboRun = 0
        undoCharges = levelMeta.startingUndo
        hammerCharges = levelMeta.startingHammer
        swapCharges = levelMeta.startingSwap
        bossMaxHp = if (levelMeta.isBoss) levelMeta.bossHp else 0
        bossHp = bossMaxHp
        starsEarned = 0
        waveClearSummary = null
        undoSnapshot = null
        mergeBursts.clear()
        popups.clear()
        clearPendingStats()
    }

    private fun clearPendingStats() {
        pendingMerges = 0
        pendingSealsBroken = 0
        pendingMoves = 0
        pendingHighestTile = 0
        pendingMaxCombo = 0
        pendingBossesDefeated = 0
    }

    fun drainIncrementalStats(): IncrementalStatsDelta {
        val delta = IncrementalStatsDelta(
            merges = pendingMerges,
            sealsBroken = pendingSealsBroken,
            moves = pendingMoves,
            highestTile = pendingHighestTile,
            maxCombo = pendingMaxCombo,
            bossesDefeated = pendingBossesDefeated
        )
        clearPendingStats()
        return delta
    }

    private fun seedSealedCells(count: Int, hp: Int) {
        if (count <= 0) return
        val candidates = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].kind == CellKind.EMPTY) {
                    candidates.add(r to c)
                }
            }
        }
        candidates.shuffle()
        val toPlace = minOf(count, (candidates.size - 3).coerceAtLeast(0))
        for (i in 0 until toPlace) {
            val (r, c) = candidates[i]
            grid[r][c] = BoardCell(kind = CellKind.SEALED, value = 0, sealHp = hp.coerceAtLeast(1))
        }
    }

    private fun spawnRandomTile(forceTwo: Boolean = false): Boolean {
        val empties = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].kind == CellKind.EMPTY) {
                    empties.add(r to c)
                }
            }
        }
        if (empties.isEmpty()) return false
        val (r, c) = empties[Random.nextInt(empties.size)]
        val fourChance = if (isEndless) (0.14f + endlessWave * 0.015f).coerceAtMost(0.28f) else 0.14f
        val value = if (forceTwo || Random.nextFloat() >= fourChance) 2 else 4
        grid[r][c] = BoardCell(kind = CellKind.TILE, value = value, isNew = true)
        return true
    }

    fun swipe(direction: SwipeDirection): Boolean {
        if (status != GameStatus.PLAYING) return false

        val previousState = UndoState(
            grid = cloneGrid(grid),
            score = score,
            bossHp = bossHp,
            comboStreak = comboStreak,
            sealsBrokenRun = sealsBrokenRun,
            endlessWaveSealsBroken = endlessWaveSealsBroken,
            endlessWaveMerges = endlessWaveMerges,
            mergesRun = mergesRun,
            movesRun = movesRun
        )

        // Clear animation flags
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].isNew || grid[r][c].justMerged) {
                    grid[r][c] = grid[r][c].copy(isNew = false, justMerged = false)
                }
            }
        }

        var moved = false
        var mergesThisMove = 0
        var maxMergedValue = 0
        var basePoints = 0
        val mergedPositions = mutableListOf<Pair<Int, Int>>()
        val mergedValues = mutableListOf<Int>()

        for (lineIdx in 0 until BOARD_SIZE) {
            val coords = lineCoordinates(lineIdx, direction)
            val result = slideLine(coords)
            if (result.moved) moved = true
            mergesThisMove += result.merges
            if (result.maxMergedValue > maxMergedValue) maxMergedValue = result.maxMergedValue
            basePoints += result.points
            mergedPositions.addAll(result.mergedPositions)
            mergedValues.addAll(result.mergedValues)
        }

        if (!moved) return false

        undoSnapshot = previousState
        movesRun++
        pendingMoves++

        if (mergesThisMove > 0) {
            comboStreak++
            if (comboStreak > maxComboRun) maxComboRun = comboStreak
            if (comboStreak > pendingMaxCombo) pendingMaxCombo = comboStreak
            mergesRun += mergesThisMove
            endlessWaveMerges += mergesThisMove
            pendingMerges += mergesThisMove

            val comboMult = 1f + (comboStreak - 1).coerceAtMost(6) * 0.12f + (mergesThisMove - 1) * 0.25f
            val gained = (basePoints * comboMult * levelMeta.scoreMultiplier).roundToInt()
            score += gained
            if (score > bestScore) bestScore = score

            val power = log2Int(maxMergedValue)
            onSoundEvent(GameSoundEvent.TileMerged(power))
            if (maxMergedValue >= 64 || mergesThisMove >= 2) {
                onHapticMedium()
            } else {
                onHapticLight()
            }

            // Visual merge bursts & popups
            mergedPositions.forEachIndexed { idx, (r, c) ->
                val v = mergedValues[idx]
                mergeBursts.add(MergeBurstEffect(id = nextEffectId++, col = c, row = r, tileValue = v))
                if (v >= 32 || mergesThisMove >= 2) {
                    popups.add(
                        FloatingPopup(
                            id = nextEffectId++,
                            col = c + 0.5f,
                            row = r + 0.35f,
                            text = "+$v",
                            isGold = v >= 128
                        )
                    )
                }
            }
            if (mergesThisMove >= 2) {
                popups.add(
                    FloatingPopup(
                        id = nextEffectId++,
                        col = 2f,
                        row = 1.6f,
                        text = "COMBO x$comboStreak !",
                        isGold = true
                    )
                )
            }

            // Break adjacent sealed stones
            val brokenThisMove = damageAdjacentSeals(mergedPositions)
            if (brokenThisMove > 0) {
                sealsBrokenRun += brokenThisMove
                endlessWaveSealsBroken += brokenThisMove
                pendingSealsBroken += brokenThisMove
                score += brokenThisMove * 180
                if (score > bestScore) bestScore = score
                onSoundEvent(GameSoundEvent.SealBroken)
                onHapticMedium()
            }

            // Boss Golem damage on big merges (>= bossDamageThreshold) or broken seals
            if (levelMeta.isBoss && bossHp > 0) {
                var bossDmg = brokenThisMove
                for (v in mergedValues) {
                    if (v >= levelMeta.bossDamageThreshold) {
                        bossDmg += when {
                            v >= 512 -> 3
                            v >= 128 -> 2
                            else -> 1
                        }
                    }
                }
                if (bossDmg > 0) {
                    bossHp = (bossHp - bossDmg).coerceAtLeast(0)
                    onSoundEvent(GameSoundEvent.BossHit)
                    onHapticHeavy()
                    popups.add(
                        FloatingPopup(
                            id = nextEffectId++,
                            col = 2f,
                            row = 0.7f,
                            text = "-$bossDmg PV BOSS !",
                            isGold = true
                        )
                    )
                }
            }
        } else {
            comboStreak = 0
            onSoundEvent(GameSoundEvent.TileMoved)
        }

        spawnRandomTile(forceTwo = false)

        val currentMaxTile = computeHighestTileOnBoard()
        if (currentMaxTile > highestTileRun) highestTileRun = currentMaxTile
        if (currentMaxTile > pendingHighestTile) pendingHighestTile = currentMaxTile

        evaluatePostMoveStatus(currentMaxTile)
        return true
    }

    private data class LineSlideResult(
        val moved: Boolean,
        val merges: Int,
        val maxMergedValue: Int,
        val points: Int,
        val mergedPositions: List<Pair<Int, Int>>,
        val mergedValues: List<Int>
    )

    private fun lineCoordinates(lineIdx: Int, direction: SwipeDirection): List<Pair<Int, Int>> = when (direction) {
        SwipeDirection.LEFT -> (0 until BOARD_SIZE).map { c -> lineIdx to c }
        SwipeDirection.RIGHT -> (BOARD_SIZE - 1 downTo 0).map { c -> lineIdx to c }
        SwipeDirection.UP -> (0 until BOARD_SIZE).map { r -> r to lineIdx }
        SwipeDirection.DOWN -> (BOARD_SIZE - 1 downTo 0).map { r -> r to lineIdx }
    }

    private fun slideLine(coords: List<Pair<Int, Int>>): LineSlideResult {
        var moved = false
        var merges = 0
        var maxMerged = 0
        var points = 0
        val mergedPositions = mutableListOf<Pair<Int, Int>>()
        val mergedValues = mutableListOf<Int>()

        // Split line into segments separated by SEALED cells so tiles cannot pass through seals
        var segStart = 0
        while (segStart < coords.size) {
            val (sr, sc) = coords[segStart]
            if (grid[sr][sc].kind == CellKind.SEALED) {
                segStart++
                continue
            }
            var segEnd = segStart
            while (segEnd < coords.size) {
                val (er, ec) = coords[segEnd]
                if (grid[er][ec].kind == CellKind.SEALED) break
                segEnd++
            }
            val segCoords = coords.subList(segStart, segEnd)
            val originalValues = segCoords.map { (r, c) ->
                if (grid[r][c].kind == CellKind.TILE) grid[r][c].value else 0
            }
            val nonZero = originalValues.filter { it > 0 }
            val compacted = mutableListOf<BoardCell>()
            var i = 0
            while (i < nonZero.size) {
                if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                    val mergedVal = nonZero[i] * 2
                    val targetCoord = segCoords[compacted.size]
                    compacted.add(BoardCell(kind = CellKind.TILE, value = mergedVal, justMerged = true))
                    merges++
                    if (mergedVal > maxMerged) maxMerged = mergedVal
                    points += mergedVal
                    mergedPositions.add(targetCoord)
                    mergedValues.add(mergedVal)
                    i += 2
                } else {
                    compacted.add(BoardCell(kind = CellKind.TILE, value = nonZero[i]))
                    i++
                }
            }
            while (compacted.size < segCoords.size) {
                compacted.add(BoardCell())
            }
            segCoords.forEachIndexed { idx, (r, c) ->
                val newCell = compacted[idx]
                val oldVal = originalValues[idx]
                val newVal = if (newCell.kind == CellKind.TILE) newCell.value else 0
                if (oldVal != newVal) moved = true
                grid[r][c] = newCell
            }
            segStart = segEnd
        }

        return LineSlideResult(moved, merges, maxMerged, points, mergedPositions, mergedValues)
    }

    private fun damageAdjacentSeals(mergedPositions: List<Pair<Int, Int>>): Int {
        if (mergedPositions.isEmpty()) return 0
        val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        val damagedThisMove = mutableSetOf<Pair<Int, Int>>()
        var broken = 0
        for ((r, c) in mergedPositions) {
            for ((dr, dc) in dirs) {
                val nr = r + dr
                val nc = c + dc
                if (nr in 0 until BOARD_SIZE && nc in 0 until BOARD_SIZE) {
                    val cell = grid[nr][nc]
                    if (cell.kind == CellKind.SEALED && (nr to nc) !in damagedThisMove) {
                        damagedThisMove.add(nr to nc)
                        val newHp = cell.sealHp - 1
                        if (newHp <= 0) {
                            grid[nr][nc] = BoardCell()
                            broken++
                            mergeBursts.add(MergeBurstEffect(id = nextEffectId++, col = nc, row = nr, tileValue = 64))
                            popups.add(
                                FloatingPopup(
                                    id = nextEffectId++,
                                    col = nc + 0.5f,
                                    row = nr + 0.35f,
                                    text = "SCEAU BRISÉ !",
                                    isGold = true
                                )
                            )
                        } else {
                            grid[nr][nc] = cell.copy(sealHp = newHp)
                        }
                    }
                }
            }
        }
        return broken
    }

    private fun evaluatePostMoveStatus(currentMaxTile: Int) {
        val sealsLeft = countRemainingSeals()
        if (!isEndless) {
            val won = if (levelMeta.isBoss) {
                bossHp <= 0
            } else {
                currentMaxTile >= levelMeta.targetTile && sealsLeft == 0
            }
            if (won) {
                if (levelMeta.isBoss) pendingBossesDefeated++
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
                    mergesRun,
                    sealsBrokenRun,
                    movesRun,
                    highestTileRun,
                    maxComboRun,
                    levelMeta.isBoss
                )
                return
            }
        } else {
            val waveCleared = when (levelMeta.waveArchetype) {
                EndlessWaveArchetype.BOSS_GOLEM -> bossHp <= 0
                EndlessWaveArchetype.RUNIC_SEALS -> sealsLeft == 0
                EndlessWaveArchetype.CHAIN_SURGE -> endlessWaveMerges >= levelMeta.endlessWaveMergesTarget
                EndlessWaveArchetype.ALCHEMIST_FORGE,
                EndlessWaveArchetype.TITAN_CRUCIBLE ->
                    currentMaxTile >= levelMeta.targetTile ||
                        (levelMeta.endlessWaveMergesTarget > 0 && endlessWaveMerges >= levelMeta.endlessWaveMergesTarget)
            }
            if (waveCleared) {
                triggerEndlessWaveClear()
                return
            }
        }

        if (!hasAnyValidMove() && undoCharges <= 0 && hammerCharges <= 0 && swapCharges <= 0) {
            triggerGameOver()
        }
    }

    private fun triggerEndlessWaveClear() {
        val completed = endlessWave
        val nextWave = completed + 1
        val wasBoss = levelMeta.isBoss
        val bossName = levelMeta.bossName
        if (wasBoss) {
            pendingBossesDefeated++
        }
        val bonus = if (wasBoss) 1500 + completed * 250 else 550 + completed * 140
        score += bonus
        if (score > bestScore) bestScore = score

        val rewardParts = mutableListOf<String>()
        if (wasBoss) {
            undoCharges = (undoCharges + 1).coerceAtMost(5)
            hammerCharges = (hammerCharges + 1).coerceAtMost(4)
            swapCharges = (swapCharges + 1).coerceAtMost(4)
            rewardParts.add("+1 Annuler, +1 Marteau, +1 Échange")
        } else if (completed % 2 == 1) {
            hammerCharges = (hammerCharges + 1).coerceAtMost(4)
            rewardParts.add("+1 Marteau")
        } else {
            swapCharges = (swapCharges + 1).coerceAtMost(4)
            undoCharges = (undoCharges + 1).coerceAtMost(5)
            rewardParts.add("+1 Échange, +1 Annuler")
        }

        val nextMeta = LevelCatalog.endlessWaveLevel(nextWave)
        waveClearSummary = WaveClearSummary(
            completedWave = completed,
            nextWave = nextWave,
            bonusScore = bonus,
            wasBoss = wasBoss,
            bossName = bossName,
            rewardText = rewardParts.joinToString(" • "),
            nextWaveTitle = nextMeta.title,
            nextWaveRule = nextMeta.subtitle,
            nextIsBoss = nextMeta.isBoss
        )
        status = GameStatus.WAVE_CLEAR
        onSoundEvent(GameSoundEvent.Victory)
        onHapticHeavy()
        onEndlessWaveCleared(completed, nextWave, score, highestTileRun)
    }

    fun advanceEndlessWave(): Boolean {
        if (!isEndless || status != GameStatus.WAVE_CLEAR) return false
        endlessWave += 1
        levelMeta = LevelCatalog.endlessWaveLevel(endlessWave)
        endlessWaveMerges = 0
        endlessWaveSealsBroken = 0
        waveClearSummary = null
        undoSnapshot = null

        // Clear any leftover seals from previous wave before seeding new wave seals
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].kind == CellKind.SEALED) {
                    grid[r][c] = BoardCell()
                }
            }
        }
        if (levelMeta.initialSeals > 0) {
            seedSealedCells(levelMeta.initialSeals, levelMeta.sealHp)
        }
        bossMaxHp = if (levelMeta.isBoss) levelMeta.bossHp else 0
        bossHp = bossMaxHp
        status = GameStatus.PLAYING
        return true
    }

    fun useUndo(): Boolean {
        if (status != GameStatus.PLAYING) return false
        val prev = undoSnapshot ?: return false
        if (undoCharges <= 0) return false
        undoCharges--
        grid = cloneGrid(prev.grid)
        score = prev.score
        bossHp = prev.bossHp
        comboStreak = prev.comboStreak
        sealsBrokenRun = prev.sealsBrokenRun
        endlessWaveSealsBroken = prev.endlessWaveSealsBroken
        endlessWaveMerges = prev.endlessWaveMerges
        mergesRun = prev.mergesRun
        movesRun = prev.movesRun
        undoSnapshot = null
        onSoundEvent(GameSoundEvent.JokerUsed)
        onHapticLight()
        return true
    }

    fun useHammer(col: Int, row: Int): Boolean {
        if (status != GameStatus.PLAYING) return false
        if (hammerCharges <= 0) return false
        if (row !in 0 until BOARD_SIZE || col !in 0 until BOARD_SIZE) return false
        val cell = grid[row][col]
        if (cell.kind == CellKind.EMPTY) return false

        // Prevent leaving the board completely empty if it's the very last tile
        val nonEmptyCount = grid.sumOf { line -> line.count { it.kind != CellKind.EMPTY } }
        if (nonEmptyCount <= 1 && cell.kind == CellKind.TILE) return false

        hammerCharges--
        val wasSeal = cell.kind == CellKind.SEALED
        grid[row][col] = BoardCell()
        undoSnapshot = null
        mergeBursts.add(MergeBurstEffect(id = nextEffectId++, col = col, row = row, tileValue = max(cell.value, 64)))
        popups.add(
            FloatingPopup(
                id = nextEffectId++,
                col = col + 0.5f,
                row = row + 0.35f,
                text = if (wasSeal) "SCEAU BRISÉ !" else "MARTEAU !",
                isGold = true
            )
        )
        if (wasSeal) {
            sealsBrokenRun++
            endlessWaveSealsBroken++
            pendingSealsBroken++
            if (levelMeta.isBoss && bossHp > 0) {
                bossHp = (bossHp - 1).coerceAtLeast(0)
            }
        }
        onSoundEvent(GameSoundEvent.JokerUsed)
        onHapticMedium()
        evaluatePostMoveStatus(computeHighestTileOnBoard())
        return true
    }

    fun useSwap(col1: Int, row1: Int, col2: Int, row2: Int): Boolean {
        if (status != GameStatus.PLAYING) return false
        if (swapCharges <= 0) return false
        if (row1 !in 0 until BOARD_SIZE || col1 !in 0 until BOARD_SIZE) return false
        if (row2 !in 0 until BOARD_SIZE || col2 !in 0 until BOARD_SIZE) return false
        if (row1 == row2 && col1 == col2) return false
        val c1 = grid[row1][col1]
        val c2 = grid[row2][col2]
        if (c1.kind != CellKind.TILE || c2.kind != CellKind.TILE) return false

        swapCharges--
        grid[row1][col1] = c2.copy(isNew = false, justMerged = true)
        grid[row2][col2] = c1.copy(isNew = false, justMerged = true)
        undoSnapshot = null
        popups.add(
            FloatingPopup(
                id = nextEffectId++,
                col = (col1 + col2) * 0.5f + 0.5f,
                row = (row1 + row2) * 0.5f + 0.35f,
                text = "ÉCHANGE !",
                isGold = true
            )
        )
        onSoundEvent(GameSoundEvent.JokerUsed)
        onHapticMedium()
        return true
    }

    fun triggerManualEndIfLocked(): Boolean {
        if (status != GameStatus.PLAYING) return false
        if (hasAnyValidMove()) return false
        triggerGameOver()
        return true
    }

    private fun triggerGameOver() {
        status = GameStatus.GAME_OVER
        onSoundEvent(GameSoundEvent.GameOver)
        onHapticHeavy()
        if (isEndless) {
            onEndlessGameOver(
                score,
                endlessWave,
                mergesRun,
                sealsBrokenRun,
                movesRun,
                highestTileRun,
                maxComboRun
            )
        }
    }

    fun hasAnyValidMove(): Boolean {
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val cell = grid[r][c]
                if (cell.kind == CellKind.EMPTY) return true
                if (cell.kind == CellKind.TILE) {
                    if (c + 1 < BOARD_SIZE && grid[r][c + 1].kind == CellKind.TILE && grid[r][c + 1].value == cell.value) {
                        return true
                    }
                    if (r + 1 < BOARD_SIZE && grid[r + 1][c].kind == CellKind.TILE && grid[r + 1][c].value == cell.value) {
                        return true
                    }
                }
            }
        }
        return false
    }

    private fun computeHighestTileOnBoard(): Int {
        var maxVal = 0
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].kind == CellKind.TILE && grid[r][c].value > maxVal) {
                    maxVal = grid[r][c].value
                }
            }
        }
        return maxVal
    }

    private fun countRemainingSeals(): Int {
        var count = 0
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].kind == CellKind.SEALED) count++
            }
        }
        return count
    }

    fun stepVisuals(dt: Float) {
        if (mergeBursts.isNotEmpty()) {
            val it = mergeBursts.iterator()
            while (it.hasNext()) {
                val b = it.next()
                val nextAge = b.age + dt
                if (nextAge >= b.duration) it.remove()
            }
            for (i in mergeBursts.indices) {
                mergeBursts[i] = mergeBursts[i].copy(age = mergeBursts[i].age + dt)
            }
        }
        if (popups.isNotEmpty()) {
            val it = popups.iterator()
            while (it.hasNext()) {
                val p = it.next()
                if (p.age + dt >= p.duration) it.remove()
            }
            for (i in popups.indices) {
                popups[i] = popups[i].copy(age = popups[i].age + dt)
            }
        }
    }

    fun pause() {
        if (status == GameStatus.PLAYING) status = GameStatus.PAUSED
    }

    fun resume() {
        if (status == GameStatus.PAUSED) status = GameStatus.PLAYING
    }

    fun markCampaignComplete() {
        status = GameStatus.CAMPAIGN_COMPLETE
    }

    fun exportEndlessRunJson(): String? {
        if (!isEndless) return null
        if (status == GameStatus.GAME_OVER) return null
        val saveWave = if (status == GameStatus.WAVE_CLEAR) endlessWave + 1 else endlessWave
        val freshWave = status == GameStatus.WAVE_CLEAR

        val gridArray = JSONArray()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val cell = grid[r][c]
                val obj = JSONObject().apply {
                    put("k", cell.kind.ordinal)
                    put("v", cell.value)
                    put("s", cell.sealHp)
                }
                gridArray.put(obj)
            }
        }

        return JSONObject().apply {
            put("schema", 1)
            put("endlessWave", saveWave)
            put("freshWave", freshWave)
            put("score", score)
            put("highestTileRun", highestTileRun)
            put("mergesRun", mergesRun)
            put("endlessWaveMerges", if (freshWave) 0 else endlessWaveMerges)
            put("sealsBrokenRun", sealsBrokenRun)
            put("endlessWaveSealsBroken", if (freshWave) 0 else endlessWaveSealsBroken)
            put("movesRun", movesRun)
            put("comboStreak", comboStreak)
            put("maxComboRun", maxComboRun)
            put("undoCharges", undoCharges)
            put("hammerCharges", hammerCharges)
            put("swapCharges", swapCharges)
            put("bossHp", bossHp)
            put("bossMaxHp", bossMaxHp)
            put("grid", gridArray)
        }.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int): Boolean {
        return runCatching {
            val obj = JSONObject(rawJson)
            if (obj.optInt("schema", 0) != 1) return false
            val wave = obj.optInt("endlessWave", 1).coerceAtLeast(1)
            val freshWave = obj.optBoolean("freshWave", false)
            val gridArray = obj.optJSONArray("grid") ?: return false
            if (gridArray.length() != BOARD_SIZE * BOARD_SIZE) return false

            val restoredGrid = emptyGrid()
            for (i in 0 until BOARD_SIZE * BOARD_SIZE) {
                val cellObj = gridArray.getJSONObject(i)
                val kindOrd = cellObj.optInt("k", 0).coerceIn(0, CellKind.entries.lastIndex)
                val kind = CellKind.entries[kindOrd]
                val value = cellObj.optInt("v", 0)
                val sealHp = cellObj.optInt("s", 0)
                restoredGrid[i / BOARD_SIZE][i % BOARD_SIZE] = BoardCell(
                    kind = if (freshWave && kind == CellKind.SEALED) CellKind.EMPTY else kind,
                    value = if (kind == CellKind.TILE) value else 0,
                    sealHp = if (!freshWave && kind == CellKind.SEALED) sealHp.coerceAtLeast(1) else 0
                )
            }

            isEndless = true
            endlessWave = wave
            levelMeta = LevelCatalog.endlessWaveLevel(wave)
            grid = restoredGrid
            if (freshWave && levelMeta.initialSeals > 0) {
                seedSealedCells(levelMeta.initialSeals, levelMeta.sealHp)
            }
            score = obj.optInt("score", 0).coerceAtLeast(0)
            bestScore = max(bestEndlessScore, score)
            highestTileRun = max(obj.optInt("highestTileRun", 2), computeHighestTileOnBoard())
            mergesRun = obj.optInt("mergesRun", 0).coerceAtLeast(0)
            endlessWaveMerges = if (freshWave) 0 else obj.optInt("endlessWaveMerges", 0).coerceAtLeast(0)
            sealsBrokenRun = obj.optInt("sealsBrokenRun", 0).coerceAtLeast(0)
            endlessWaveSealsBroken = if (freshWave) 0 else obj.optInt("endlessWaveSealsBroken", 0).coerceAtLeast(0)
            movesRun = obj.optInt("movesRun", 0).coerceAtLeast(0)
            comboStreak = obj.optInt("comboStreak", 0).coerceAtLeast(0)
            maxComboRun = obj.optInt("maxComboRun", 0).coerceAtLeast(0)
            undoCharges = obj.optInt("undoCharges", 2).coerceIn(0, 5)
            hammerCharges = obj.optInt("hammerCharges", 1).coerceIn(0, 4)
            swapCharges = obj.optInt("swapCharges", 1).coerceIn(0, 4)
            if (freshWave) {
                bossMaxHp = if (levelMeta.isBoss) levelMeta.bossHp else 0
                bossHp = bossMaxHp
            } else {
                bossMaxHp = obj.optInt("bossMaxHp", if (levelMeta.isBoss) levelMeta.bossHp else 0).coerceAtLeast(0)
                bossHp = obj.optInt("bossHp", bossMaxHp).coerceIn(0, bossMaxHp)
            }
            waveClearSummary = null
            undoSnapshot = null
            mergeBursts.clear()
            popups.clear()
            clearPendingStats()
            status = GameStatus.PLAYING
            true
        }.getOrDefault(false)
    }

    fun snapshot(): GameRenderSnapshot = GameRenderSnapshot(
        status = status,
        isEndlessMode = isEndless,
        levelMeta = levelMeta,
        endlessWave = endlessWave,
        score = score,
        bestScore = bestScore,
        highestTileOnBoard = computeHighestTileOnBoard(),
        highestTileRun = highestTileRun,
        mergesRun = mergesRun,
        endlessWaveMerges = endlessWaveMerges,
        sealsBrokenRun = sealsBrokenRun,
        endlessWaveSealsBroken = endlessWaveSealsBroken,
        sealsRemaining = countRemainingSeals(),
        movesRun = movesRun,
        comboStreak = comboStreak,
        maxComboRun = maxComboRun,
        undoCharges = undoCharges,
        hammerCharges = hammerCharges,
        swapCharges = swapCharges,
        canUndo = undoSnapshot != null && undoCharges > 0,
        bossHp = bossHp,
        bossMaxHp = bossMaxHp,
        starsEarned = starsEarned,
        hasAnyValidMove = hasAnyValidMove(),
        grid = grid.map { row -> row.toList() },
        mergeBursts = mergeBursts.toList(),
        popups = popups.toList(),
        waveClearSummary = waveClearSummary,
        theme = theme
    )

    private fun log2Int(value: Int): Int {
        var v = value
        var p = 0
        while (v > 1) {
            v = v shr 1
            p++
        }
        return p.coerceAtLeast(1)
    }
}
