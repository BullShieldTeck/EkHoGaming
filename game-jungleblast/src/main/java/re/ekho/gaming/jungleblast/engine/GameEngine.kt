package re.ekho.gaming.jungleblast.engine

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    private val onSoundEvent: (GameSoundEvent) -> Unit = {},
    private val onHapticLight: () -> Unit = {},
    private val onHapticMedium: () -> Unit = {},
    private val onHapticHeavy: () -> Unit = {},
    private val onLevelVictory: (
        levelNumber: Int,
        starsEarned: Int,
        score: Int,
        blocksPlaced: Int,
        linesCleared: Int,
        gemsCollected: Int,
        maxCombo: Int,
        perfectClears: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        blocksPlaced: Int,
        linesCleared: Int,
        gemsCollected: Int,
        maxCombo: Int,
        perfectClears: Int
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    private val onEndlessWaveCleared: (
        completedWave: Int,
        nextWave: Int,
        score: Int,
        wasBoss: Boolean
    ) -> Unit = { _, _, _, _ -> }
) {
    private val rnd = Random(System.currentTimeMillis())
    private var theme: GameTheme = GameThemes.JungleCanopy

    private val grid = Array(BOARD_SIZE) { Array(BOARD_SIZE) { BoardCellState() } }
    private val tray = MutableList<TrayPieceState?>(3) { null }

    private var currentLevelMeta: LevelMetadata = LevelCatalog.forLevel(1)
    private var isEndlessMode = false
    private var endlessWave = 1
    private var endlessWaveLines = 0
    private var endlessWaveGems = 0
    private var pendingWaveClear: WaveClearSummary? = null
    private var bestScore = 0
    private var score = 0
    private var comboStreak = 0
    private var maxComboRun = 0
    private var placementsWithoutClear = 0
    private var blocksPlacedRun = 0
    private var linesClearedRun = 0
    private var gemsCollectedRun = 0
    private var perfectClearsRun = 0
    private var bossHp = 0
    private var bossMaxHp = 0
    private var shuffleCharges = 2
    private var bombCharges = 1
    private var starsEarned = 0
    private var status = GameStatus.READY

    // Incremental counters flushed to DataStore
    private var deltaBlocksPlaced = 0
    private var deltaLinesCleared = 0
    private var deltaGemsCollected = 0
    private var deltaPerfectClears = 0
    private var deltaBossesDefeated = 0

    private var pieceUidSeq = 1
    private var shakeIntensity = 0f
    private var pieceRotationEnabled = false

    private data class MutableParticle(
        var x: Float,
        var y: Float,
        val vx: Float,
        val vy: Float,
        val radius: Float,
        val color: Color,
        var life: Float,
        val maxLife: Float
    )

    private data class MutableShockwave(
        val x: Float,
        val y: Float,
        var radius: Float,
        val maxRadius: Float,
        val color: Color,
        var life: Float,
        val maxLife: Float
    )

    private data class MutablePopup(
        val x: Float,
        var y: Float,
        val text: String,
        val color: Color,
        var life: Float,
        val maxLife: Float
    )

    private val particles = mutableListOf<MutableParticle>()
    private val shockwaves = mutableListOf<MutableShockwave>()
    private val popups = mutableListOf<MutablePopup>()

    fun updateTheme(newTheme: GameTheme) {
        theme = newTheme
    }

    fun setPieceRotationEnabled(enabled: Boolean) {
        pieceRotationEnabled = enabled
    }

    fun isPieceRotationEnabled(): Boolean = pieceRotationEnabled

    fun startCampaignLevel(levelNumber: Int, bestLevelScore: Int = 0) {
        isEndlessMode = false
        endlessWave = 1
        endlessWaveLines = 0
        bestScore = bestLevelScore
        resetCounters()
        loadBoardForMeta(LevelCatalog.forLevel(levelNumber), preserveGrid = false)
        dealFreshTray()
        status = GameStatus.PLAYING
    }

    fun startEndlessRun(bestEndlessScore: Int = 0) {
        isEndlessMode = true
        endlessWave = 1
        endlessWaveLines = 0
        bestScore = bestEndlessScore
        resetCounters()
        loadBoardForMeta(LevelCatalog.endlessWaveLevel(1), preserveGrid = false)
        dealFreshTray()
        status = GameStatus.PLAYING
    }

    private fun resetCounters() {
        score = 0
        comboStreak = 0
        maxComboRun = 0
        placementsWithoutClear = 0
        blocksPlacedRun = 0
        linesClearedRun = 0
        gemsCollectedRun = 0
        perfectClearsRun = 0
        endlessWaveGems = 0
        pendingWaveClear = null
        starsEarned = 0
        shakeIntensity = 0f
        particles.clear()
        shockwaves.clear()
        popups.clear()
    }

    private fun loadBoardForMeta(meta: LevelMetadata, preserveGrid: Boolean, preserveCharges: Boolean = false) {
        currentLevelMeta = meta
        bossMaxHp = if (meta.isBoss) meta.bossHp else 0
        bossHp = bossMaxHp
        if (!preserveGrid) {
            if (!preserveCharges) {
                shuffleCharges = meta.startShuffleCharges
                bombCharges = meta.startBombCharges
            }
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    grid[r][c] = BoardCellState()
                }
            }
            if (isEndlessMode && meta.number == 1) {
                // Endless wave 1 starts clean with 3 scattered emerald gems for Block Blast feel
                val starterGems = listOf(1 to 2, 6 to 2, 3 to 5)
                starterGems.forEachIndexed { idx, (c, r) ->
                    grid[r][c] = BoardCellState(CellKind.GEM_BLOCK, colorIndex = idx % 5)
                }
            } else {
                val template = LevelCatalog.boardTemplates[
                    meta.templateIndex.coerceIn(0, LevelCatalog.boardTemplates.lastIndex)
                ]
                for (r in 0 until BOARD_SIZE) {
                    val rowStr = template[r]
                    for (c in 0 until BOARD_SIZE) {
                        grid[r][c] = when (rowStr[c]) {
                            'V' -> BoardCellState(CellKind.VINE_BLOCK, colorIndex = (r + c) % 5)
                            'G' -> BoardCellState(CellKind.GEM_BLOCK, colorIndex = 1)
                            'B' -> BoardCellState(CellKind.RELIC_BOMB, colorIndex = 3)
                            else -> BoardCellState()
                        }
                    }
                }
                if (isEndlessMode) {
                    applyEndlessWaveFeatures(meta)
                }
            }
        }
    }

    private fun applyEndlessWaveFeatures(meta: LevelMetadata) {
        // Ensure target emerald gems on Emerald Hunt waves
        if (meta.targetGems > 0) {
            var currentGems = (0 until BOARD_SIZE).sumOf { r ->
                (0 until BOARD_SIZE).count { c -> grid[r][c].kind == CellKind.GEM_BLOCK }
            }
            val preferredSlots = listOf(2 to 1, 5 to 1, 1 to 4, 6 to 4, 2 to 6, 5 to 6, 3 to 3, 4 to 4)
            for ((c, r) in preferredSlots) {
                if (currentGems >= meta.targetGems) break
                if (grid[r][c].kind == CellKind.EMPTY || grid[r][c].kind == CellKind.VINE_BLOCK) {
                    grid[r][c] = BoardCellState(CellKind.GEM_BLOCK, colorIndex = 1)
                    currentGems++
                }
            }
        }

        // Convert / seed armored 2-hit STONE_BLOCK obstacles on higher waves
        if (meta.stoneCount > 0) {
            var remainingStones = meta.stoneCount
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    if (remainingStones <= 0) break
                    if (grid[r][c].kind == CellKind.VINE_BLOCK) {
                        grid[r][c] = BoardCellState(CellKind.STONE_BLOCK, colorIndex = 0)
                        remainingStones--
                    }
                }
            }
            val innerRing = listOf(2 to 2, 5 to 5, 5 to 2, 2 to 5, 3 to 1, 4 to 6)
            for ((c, r) in innerRing) {
                if (remainingStones <= 0 || countFilledCells() >= 24) break
                if (grid[r][c].kind == CellKind.EMPTY) {
                    grid[r][c] = BoardCellState(CellKind.STONE_BLOCK, colorIndex = 0)
                    remainingStones--
                }
            }
        }

        // Ensure at least 1 Relic Bomb is present on Stone & Relics / Boss waves
        if (meta.waveArchetype == EndlessWaveArchetype.STONE_RELICS || meta.isBoss) {
            val hasBomb = (0 until BOARD_SIZE).any { r ->
                (0 until BOARD_SIZE).any { c -> grid[r][c].kind == CellKind.RELIC_BOMB }
            }
            if (!hasBomb && countFilledCells() < 24) {
                val bombSpots = listOf(3 to 3, 4 to 4, 3 to 4, 4 to 3)
                for ((c, r) in bombSpots) {
                    if (grid[r][c].kind == CellKind.EMPTY || grid[r][c].kind == CellKind.VINE_BLOCK) {
                        grid[r][c] = BoardCellState(CellKind.RELIC_BOMB, colorIndex = 3)
                        break
                    }
                }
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

    fun stepVisuals(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        if (shakeIntensity > 0f) shakeIntensity = (shakeIntensity - dt * 2.8f).coerceAtLeast(0f)

        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.life -= dt
            if (p.life <= 0f) pIt.remove() else {
                p.x += p.vx * dt
                p.y += p.vy * dt
            }
        }
        val sIt = shockwaves.iterator()
        while (sIt.hasNext()) {
            val s = sIt.next()
            s.life -= dt
            if (s.life <= 0f) sIt.remove() else {
                s.radius = s.maxRadius * (1f - s.life / s.maxLife)
            }
        }
        val popIt = popups.iterator()
        while (popIt.hasNext()) {
            val pop = popIt.next()
            pop.life -= dt
            if (pop.life <= 0f) popIt.remove() else pop.y -= dt * 0.7f
        }
    }

    fun canPlacePiece(slotIndex: Int, anchorCol: Int, anchorRow: Int): Boolean {
        val piece = tray.getOrNull(slotIndex) ?: return false
        if (piece.placed) return false
        return canPlaceCells(piece.cells, anchorCol, anchorRow)
    }

    private fun canPlaceCells(cells: List<Pair<Int, Int>>, anchorCol: Int, anchorRow: Int): Boolean {
        for ((dc, dr) in cells) {
            val c = anchorCol + dc
            val r = anchorRow + dr
            if (c !in 0 until BOARD_SIZE || r !in 0 until BOARD_SIZE) return false
            if (grid[r][c].isFilled) return false
        }
        return true
    }

    fun canShapeFitAnywhere(cells: List<Pair<Int, Int>>): Boolean {
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (canPlaceCells(cells, c, r)) return true
            }
        }
        return false
    }

    fun hasAnyValidTrayPlacement(): Boolean =
        if (pieceRotationEnabled) {
            tray.any { piece ->
                piece != null && !piece.placed &&
                    BlockShapes.allDistinctRotations(piece.cells).any { rotated -> canShapeFitAnywhere(rotated) }
            }
        } else {
            hasAnyUnrotatedTrayPlacement()
        }

    fun hasAnyUnrotatedTrayPlacement(): Boolean =
        tray.any { it != null && !it.placed && canShapeFitAnywhere(it.cells) }

    fun rotateTrayPiece(slotIndex: Int): Boolean {
        if (!pieceRotationEnabled || status != GameStatus.PLAYING) return false
        val piece = tray.getOrNull(slotIndex) ?: return false
        if (piece.placed || !piece.isRotatable) return false
        val rotatedCells = BlockShapes.rotateCellsClockwise(piece.cells)
        val width = (rotatedCells.maxOfOrNull { it.first } ?: 0) + 1
        val height = (rotatedCells.maxOfOrNull { it.second } ?: 0) + 1
        tray[slotIndex] = piece.copy(
            cells = rotatedCells,
            width = width,
            height = height,
            rotationSteps = (piece.rotationSteps + 1) % 4
        )
        onHapticLight()
        onSoundEvent(GameSoundEvent.PieceRotated)
        return true
    }

    fun previewClearLines(slotIndex: Int, anchorCol: Int, anchorRow: Int): Pair<Set<Int>, Set<Int>> {
        val piece = tray.getOrNull(slotIndex) ?: return emptySet<Int>() to emptySet()
        if (piece.placed || !canPlaceCells(piece.cells, anchorCol, anchorRow)) {
            return emptySet<Int>() to emptySet()
        }
        val placedSet = piece.cells.map { (dc, dr) -> (anchorCol + dc) to (anchorRow + dr) }.toSet()

        val fullRows = mutableSetOf<Int>()
        for (r in 0 until BOARD_SIZE) {
            var allFilled = true
            for (c in 0 until BOARD_SIZE) {
                if (!grid[r][c].isFilled && (c to r) !in placedSet) {
                    allFilled = false
                    break
                }
            }
            if (allFilled) fullRows.add(r)
        }

        val fullCols = mutableSetOf<Int>()
        for (c in 0 until BOARD_SIZE) {
            var allFilled = true
            for (r in 0 until BOARD_SIZE) {
                if (!grid[r][c].isFilled && (c to r) !in placedSet) {
                    allFilled = false
                    break
                }
            }
            if (allFilled) fullCols.add(c)
        }
        return fullRows to fullCols
    }

    fun placePiece(slotIndex: Int, anchorCol: Int, anchorRow: Int): Boolean {
        if (status != GameStatus.PLAYING) return false
        val piece = tray.getOrNull(slotIndex) ?: return false
        if (piece.placed || !canPlaceCells(piece.cells, anchorCol, anchorRow)) return false

        piece.cells.forEach { (dc, dr) ->
            val c = anchorCol + dc
            val r = anchorRow + dr
            grid[r][c] = BoardCellState(CellKind.BLOCK, colorIndex = piece.colorIndex)
        }
        tray[slotIndex] = piece.copy(placed = true)
        blocksPlacedRun++
        deltaBlocksPlaced++
        score += piece.cells.size * 12

        val color = colorForIndex(piece.colorIndex)
        val centerCx = anchorCol + piece.width * 0.5f
        val centerCy = anchorRow + piece.height * 0.5f
        spawnParticles(centerCx, centerCy, color, count = 6)
        onSoundEvent(GameSoundEvent.BlockPlaced)
        onHapticLight()

        val linesCleared = resolveBoardClears(centerCx, centerCy)
        if (linesCleared == 0) {
            placementsWithoutClear++
            if (placementsWithoutClear >= 2) {
                comboStreak = 0
            }
            // Vine counter-pressure on Boss waves or Creeping Vines waves
            val pressureInterval = currentLevelMeta.vinePressureInterval.takeIf { it > 0 }
                ?: if (currentLevelMeta.isBoss && bossHp > 0) 3 else 0
            if (pressureInterval > 0 && placementsWithoutClear >= pressureInterval) {
                placementsWithoutClear = 0
                val spawnCount = if (isEndlessMode && endlessWave >= 10 && currentLevelMeta.isBoss) 2 else 1
                val label = if (currentLevelMeta.isBoss) "LIANE DU BOSS!" else "LIANE RAMPANTE!"
                repeat(spawnCount) { dropBossVineBlock(label) }
            }
        } else {
            placementsWithoutClear = 0
        }

        if (isEndlessMode && score > bestScore) bestScore = score

        // Refill tray when all 3 pieces are placed
        if (tray.all { it == null || it.placed }) {
            dealFreshTray()
        }

        checkVictoryOrAdvanceWave()
        if (status == GameStatus.PLAYING && !hasAnyValidTrayPlacement() && shuffleCharges == 0 && bombCharges == 0) {
            triggerGameOver()
        }
        return true
    }

    fun useShuffle(): Boolean {
        if (status != GameStatus.PLAYING || shuffleCharges <= 0) return false
        shuffleCharges--
        dealFreshTray()
        onSoundEvent(GameSoundEvent.ShuffleUsed)
        onHapticMedium()
        addPopup(4f, 4f, "NOUVEAUX BLOCS!", theme.accentPrimary)
        return true
    }

    fun useCocoBomb(centerCol: Int, centerRow: Int): Boolean {
        if (status != GameStatus.PLAYING || bombCharges <= 0) return false
        if (centerCol !in 0 until BOARD_SIZE || centerRow !in 0 until BOARD_SIZE) return false
        bombCharges--

        var clearedCount = 0
        var gemsFound = 0
        for (r in (centerRow - 1).coerceAtLeast(0)..(centerRow + 1).coerceAtMost(BOARD_SIZE - 1)) {
            for (c in (centerCol - 1).coerceAtLeast(0)..(centerCol + 1).coerceAtMost(BOARD_SIZE - 1)) {
                val cell = grid[r][c]
                if (cell.isFilled) {
                    clearedCount++
                    if (cell.kind == CellKind.GEM_BLOCK) {
                        gemsFound++
                    }
                    grid[r][c] = BoardCellState()
                }
            }
        }
        gemsCollectedRun += gemsFound
        endlessWaveGems += gemsFound
        deltaGemsCollected += gemsFound
        score += 150 + clearedCount * 20 + gemsFound * 80
        if (isEndlessMode && score > bestScore) bestScore = score

        shakeIntensity = 0.85f
        onSoundEvent(GameSoundEvent.BombBlast)
        onHapticHeavy()
        addShockwave(centerCol + 0.5f, centerRow + 0.5f, 3.4f, theme.accentSecondary)
        spawnParticles(centerCol + 0.5f, centerRow + 0.5f, theme.accentSecondary, count = 18)
        addPopup(centerCol + 0.5f, centerRow + 0.5f, "BOMBE COCO!", theme.accentSecondary)

        if (currentLevelMeta.isBoss && bossHp > 0) {
            damageBoss(amount = 1, cx = centerCol + 0.5f, cy = centerRow + 0.5f)
        }

        checkVictoryOrAdvanceWave()
        if (status == GameStatus.PLAYING && !hasAnyValidTrayPlacement() && shuffleCharges == 0 && bombCharges == 0) {
            triggerGameOver()
        }
        return true
    }

    fun triggerManualEndIfLocked(): Boolean {
        if (status != GameStatus.PLAYING) return false
        if (hasAnyValidTrayPlacement()) return false
        triggerGameOver()
        return true
    }

    private fun resolveBoardClears(popupX: Float, popupY: Float): Int {
        val fullRows = mutableListOf<Int>()
        for (r in 0 until BOARD_SIZE) {
            if ((0 until BOARD_SIZE).all { c -> grid[r][c].isFilled }) fullRows.add(r)
        }
        val fullCols = mutableListOf<Int>()
        for (c in 0 until BOARD_SIZE) {
            if ((0 until BOARD_SIZE).all { r -> grid[r][c].isFilled }) fullCols.add(c)
        }
        val totalLines = fullRows.size + fullCols.size
        if (totalLines == 0) return 0

        val toClear = LinkedHashSet<Pair<Int, Int>>()
        val bombBlastCells = HashSet<Pair<Int, Int>>()
        fullRows.forEach { r -> for (c in 0 until BOARD_SIZE) toClear.add(c to r) }
        fullCols.forEach { c -> for (r in 0 until BOARD_SIZE) toClear.add(c to r) }

        // Expand any relic bombs caught in the line clear
        val queue = ArrayDeque(toClear.toList())
        while (queue.isNotEmpty()) {
            val (cc, cr) = queue.removeFirst()
            if (grid[cr][cc].kind == CellKind.RELIC_BOMB) {
                for (nr in (cr - 1).coerceAtLeast(0)..(cr + 1).coerceAtMost(BOARD_SIZE - 1)) {
                    for (nc in (cc - 1).coerceAtLeast(0)..(cc + 1).coerceAtMost(BOARD_SIZE - 1)) {
                        bombBlastCells.add(nc to nr)
                        if (toClear.add(nc to nr) && grid[nr][nc].kind == CellKind.RELIC_BOMB) {
                            queue.add(nc to nr)
                        }
                    }
                }
            }
        }

        var gemsFound = 0
        var bombsDetonated = 0
        var stonesCracked = 0
        for ((c, r) in toClear) {
            val cell = grid[r][c]
            when (cell.kind) {
                CellKind.GEM_BLOCK -> {
                    gemsFound++
                    spawnParticles(c + 0.5f, r + 0.5f, colorForIndex(cell.colorIndex), count = 4)
                    grid[r][c] = BoardCellState()
                }
                CellKind.RELIC_BOMB -> {
                    bombsDetonated++
                    spawnParticles(c + 0.5f, r + 0.5f, colorForIndex(cell.colorIndex), count = 5)
                    grid[r][c] = BoardCellState()
                }
                CellKind.STONE_BLOCK -> {
                    stonesCracked++
                    if ((c to r) in bombBlastCells) {
                        spawnParticles(c + 0.5f, r + 0.5f, Color(0xFF94A3B8), count = 5)
                        grid[r][c] = BoardCellState()
                    } else {
                        // 2-hit armored mossy stone cracks into a normal vine block
                        spawnParticles(c + 0.5f, r + 0.5f, Color(0xFFCBD5E1), count = 4)
                        grid[r][c] = BoardCellState(CellKind.VINE_BLOCK, colorIndex = cell.colorIndex)
                    }
                }
                else -> {
                    if (cell.isFilled) {
                        spawnParticles(c + 0.5f, r + 0.5f, colorForIndex(cell.colorIndex), count = 3)
                    }
                    grid[r][c] = BoardCellState()
                }
            }
        }

        comboStreak++
        maxComboRun = max(maxComboRun, comboStreak)
        linesClearedRun += totalLines
        endlessWaveLines += totalLines
        deltaLinesCleared += totalLines
        gemsCollectedRun += gemsFound
        endlessWaveGems += gemsFound
        deltaGemsCollected += gemsFound

        val basePts = totalLines * totalLines * 110 +
            totalLines * comboStreak * 45 +
            toClear.size * 12 +
            gemsFound * 90 +
            bombsDetonated * 120 +
            stonesCracked * 45
        val clearPts = (basePts * currentLevelMeta.scoreMultiplier).toInt()
        score += clearPts

        val boardNowEmpty = (0 until BOARD_SIZE).all { r -> (0 until BOARD_SIZE).none { c -> grid[r][c].isFilled } }
        if (boardNowEmpty) {
            score += 1200
            perfectClearsRun++
            deltaPerfectClears++
            addPopup(4f, 3.6f, "TABLEAU PARFAIT +1200!", theme.highlightGold)
            addShockwave(4f, 4f, 5.2f, theme.highlightGold)
        } else if (comboStreak >= 2 || totalLines >= 2) {
            val label = buildString {
                if (totalLines >= 2) append("${totalLines}x LIGNES ")
                if (comboStreak >= 2) append("COMBO x$comboStreak ")
                append("+$clearPts")
            }
            addPopup(popupX.coerceIn(1.5f, 6.5f), popupY.coerceIn(1.2f, 6.8f), label.trim(), theme.accentSecondary)
        } else {
            addPopup(popupX.coerceIn(1.5f, 6.5f), popupY.coerceIn(1.2f, 6.8f), "+$clearPts", theme.accentPrimary)
        }

        if (totalLines >= 2 || bombsDetonated > 0) {
            shakeIntensity = 0.45f
            addShockwave(popupX, popupY, 3.0f, theme.accentPrimary)
        }
        onSoundEvent(GameSoundEvent.LinesCleared(totalLines, comboStreak))
        if (gemsFound > 0) onSoundEvent(GameSoundEvent.GemCollected)
        if (bombsDetonated > 0) onSoundEvent(GameSoundEvent.BombBlast)
        if (totalLines >= 2) onHapticHeavy() else onHapticMedium()

        if (currentLevelMeta.isBoss && bossHp > 0) {
            val bossDmg = totalLines + (if (totalLines >= 2) 1 else 0) + bombsDetonated
            damageBoss(bossDmg, popupX, popupY)
        }
        return totalLines
    }

    private fun damageBoss(amount: Int, cx: Float, cy: Float) {
        if (!currentLevelMeta.isBoss || bossHp <= 0) return
        bossHp = (bossHp - amount).coerceAtLeast(0)
        score += 320 * amount
        shakeIntensity = 0.8f
        onSoundEvent(GameSoundEvent.BossHit)
        onHapticHeavy()
        addPopup(cx.coerceIn(1.5f, 6.5f), (cy - 0.5f).coerceIn(1f, 6.5f), if (bossHp == 0) "GARDIEN VAINCU!" else "BOSS -$amount PV!", theme.accentSecondary)
        if (bossHp <= 0) {
            deltaBossesDefeated++
        }
    }

    private fun dropBossVineBlock(label: String = "LIANE DU BOSS!") {
        val empties = mutableListOf<Pair<Int, Int>>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (!grid[r][c].isFilled) empties.add(c to r)
            }
        }
        if (empties.size <= 16) return // Never crowd an already tight board
        val (vc, vr) = empties[rnd.nextInt(empties.size)]
        grid[vr][vc] = BoardCellState(CellKind.VINE_BLOCK, colorIndex = 0)
        spawnParticles(vc + 0.5f, vr + 0.5f, Color(0xFFFB7185), count = 8)
        addPopup(vc + 0.5f, vr + 0.5f, label, Color(0xFFFB7185))
    }

    private fun checkVictoryOrAdvanceWave() {
        if (status != GameStatus.PLAYING) return
        if (isEndlessMode) {
            val clearedWave = when {
                currentLevelMeta.isBoss -> bossHp <= 0
                currentLevelMeta.targetGems > 0 -> endlessWaveGems >= currentLevelMeta.targetGems
                else -> endlessWaveLines >= currentLevelMeta.targetLines
            }
            if (clearedWave) {
                val bonus = 300 + endlessWave * 75 + (if (currentLevelMeta.isBoss) 600 else 0)
                score += bonus
                if (score > bestScore) bestScore = score

                val rewards = mutableListOf<String>()
                if (currentLevelMeta.isBoss) {
                    if (bombCharges < 2) {
                        bombCharges++
                        rewards.add("+1 Bombe Coco")
                    }
                    if (shuffleCharges < 3) {
                        shuffleCharges++
                        rewards.add("+1 Mélanger")
                    }
                } else if (endlessWave % 2 == 0 && shuffleCharges < 3) {
                    shuffleCharges++
                    rewards.add("+1 Mélanger")
                }

                val nextMeta = LevelCatalog.endlessWaveLevel(endlessWave + 1)
                pendingWaveClear = WaveClearSummary(
                    completedWave = endlessWave,
                    nextWave = endlessWave + 1,
                    bonusScore = bonus,
                    wasBoss = currentLevelMeta.isBoss,
                    bossName = currentLevelMeta.bossName,
                    rewardText = rewards.joinToString(" • "),
                    nextWaveTitle = nextMeta.title,
                    nextWaveArchetypeLabel = nextMeta.waveArchetype.badgeLabel,
                    nextWaveRule = nextMeta.subtitle,
                    nextIsBoss = nextMeta.isBoss
                )
                status = GameStatus.WAVE_CLEAR
                onSoundEvent(GameSoundEvent.Victory)
                onHapticHeavy()
                onEndlessWaveCleared(endlessWave, endlessWave + 1, score, currentLevelMeta.isBoss)
            }
            return
        }

        val won = when {
            currentLevelMeta.isBoss -> bossHp <= 0
            currentLevelMeta.targetGems > 0 -> gemsCollectedRun >= currentLevelMeta.targetGems
            else -> linesClearedRun >= currentLevelMeta.targetLines
        }
        if (won) {
            score += shuffleCharges * 120 + bombCharges * 180
            starsEarned = when {
                score >= currentLevelMeta.target3Stars || perfectClearsRun >= 1 || maxComboRun >= 3 -> 3
                score >= currentLevelMeta.target2Stars || maxComboRun >= 2 -> 2
                else -> 1
            }
            status = GameStatus.VICTORY
            onSoundEvent(GameSoundEvent.Victory)
            onHapticHeavy()
            onLevelVictory(
                currentLevelMeta.number,
                starsEarned,
                score,
                blocksPlacedRun,
                linesClearedRun,
                gemsCollectedRun,
                maxComboRun,
                perfectClearsRun,
                currentLevelMeta.isBoss
            )
        }
    }

    fun advanceEndlessWave(): Boolean {
        if (!isEndlessMode || status != GameStatus.WAVE_CLEAR) return false
        endlessWave++
        endlessWaveLines = 0
        endlessWaveGems = 0
        placementsWithoutClear = 0
        pendingWaveClear = null
        loadBoardForMeta(
            meta = LevelCatalog.endlessWaveLevel(endlessWave),
            preserveGrid = false,
            preserveCharges = true
        )
        dealFreshTray()
        status = GameStatus.PLAYING
        addPopup(4f, 2.2f, "VAGUE $endlessWave !", theme.highlightGold)
        addShockwave(4f, 4f, 4.2f, theme.accentPrimary)
        return true
    }

    private fun triggerGameOver() {
        status = GameStatus.GAME_OVER
        onSoundEvent(GameSoundEvent.GameOver)
        onHapticHeavy()
        if (isEndlessMode) {
            onEndlessGameOver(
                score,
                endlessWave,
                blocksPlacedRun,
                linesClearedRun,
                gemsCollectedRun,
                maxComboRun,
                perfectClearsRun
            )
        }
    }

    private fun dealFreshTray() {
        val occupancy = countFilledCells() / (BOARD_SIZE * BOARD_SIZE).toFloat()
        val smallOnlyThreshold = if (isEndlessMode) {
            (0.58f + (endlessWave - 1) * 0.015f).coerceAtMost(0.74f)
        } else 0.58f
        val pool = if (occupancy > smallOnlyThreshold) {
            BlockShapes.catalog.filter { it.cells.size <= 4 }
        } else {
            BlockShapes.catalog
        }

        val boardMask = currentBoardMask()
        val stoneMask = currentStoneMask()
        val masksCache = HashMap<String, List<Long>>()
        fun masksFor(def: BlockShapeDef): List<Long> =
            masksCache.getOrPut(def.id) { placementMasksForCells(def.cells) }

        fun tripletHasFullSequence(defs: List<BlockShapeDef>): Boolean {
            val maskList = defs.map { masksFor(it) }
            if (maskList.none { canFitMask(boardMask, it) }) return false
            return canPlaceTripletSequentially(boardMask, stoneMask, maskList[0], maskList[1], maskList[2])
        }

        fun tripletHasSequentialPair(defs: List<BlockShapeDef>): Boolean {
            val maskList = defs.map { masksFor(it) }
            for (i in maskList.indices) {
                if (!canFitMask(boardMask, maskList[i])) continue
                for (j in maskList.indices) {
                    if (i == j) continue
                    if (canPlacePairSequentially(boardMask, stoneMask, maskList[i], maskList[j])) {
                        return true
                    }
                }
            }
            return false
        }

        fun variedCandidates(defs: List<BlockShapeDef>): List<BlockShapeDef> {
            val mediumLarge = defs.filter { it.cells.size >= 2 }.shuffled(rnd)
            val singles = defs.filter { it.cells.size < 2 }.shuffled(rnd)
            return mediumLarge + singles
        }

        fun findConstructiveTriplet(fittingDefs: List<BlockShapeDef>): List<BlockShapeDef>? {
            val firstCandidates = variedCandidates(fittingDefs)
            for (first in firstCandidates) {
                val validFirstStates = masksFor(first)
                    .asSequence()
                    .filter { (boardMask and it) == 0L }
                    .map { m1 -> simulatePlaceAndClearWithStones(boardMask, stoneMask, m1) }
                    .sortedBy { java.lang.Long.bitCount(it.first) }
                    .take(5)
                    .toList()
                for ((b1, s1) in validFirstStates) {
                    val fitting2 = BlockShapes.catalog.filter { canFitMask(b1, masksFor(it)) }
                    if (fitting2.isEmpty()) continue
                    val secondCandidates = variedCandidates(fitting2).take(10)
                    for (second in secondCandidates) {
                        val validSecondStates = masksFor(second)
                            .asSequence()
                            .filter { (b1 and it) == 0L }
                            .map { m2 -> simulatePlaceAndClearWithStones(b1, s1, m2).first }
                            .sortedBy { java.lang.Long.bitCount(it) }
                            .take(4)
                            .toList()
                        for (b2 in validSecondStates) {
                            val fitting3 = BlockShapes.catalog.filter { canFitMask(b2, masksFor(it)) }
                            if (fitting3.isNotEmpty()) {
                                val third = pickWeightedShape(fitting3, currentLevelMeta.heavyPiecesBias)
                                return listOf(first, second, third).shuffled(rnd)
                            }
                        }
                    }
                }
            }
            return null
        }

        // Calibrated smart deal: 95% all 3 fit sequentially, 97% >=2 fit, 99% >=1 fits
        val roll = rnd.nextFloat()
        val targetFitCount = when {
            roll < 0.95f -> 3
            roll < 0.97f -> 2
            roll < 0.99f -> 1
            else -> 0
        }

        // 1) Natural weighted draws: try up to 36 times to satisfy targetFitCount organically
        var chosenDefs: List<BlockShapeDef>? = null
        if (targetFitCount > 0) {
            repeat(36) {
                if (chosenDefs != null) return@repeat
                val candidate = List(3) { pickWeightedShape(pool, currentLevelMeta.heavyPiecesBias) }
                val matches = when (targetFitCount) {
                    3 -> tripletHasFullSequence(candidate)
                    2 -> tripletHasSequentialPair(candidate)
                    else -> candidate.any { canFitMask(boardMask, masksFor(it)) }
                }
                if (matches) {
                    chosenDefs = candidate
                }
            }
        }

        // 2) Targeted constructive rescue on tight boards (with graceful fallback 3 -> 2 -> 1)
        if (chosenDefs == null && targetFitCount > 0) {
            val fittingDefs = BlockShapes.catalog.filter { canFitMask(boardMask, masksFor(it)) }
            if (fittingDefs.isNotEmpty()) {
                if (targetFitCount >= 3) {
                    chosenDefs = findConstructiveTriplet(fittingDefs)
                }
                if (chosenDefs == null && targetFitCount >= 2) {
                    val variedFirst = variedCandidates(fittingDefs)
                    val otherDefs = BlockShapes.catalog.filter { it !in fittingDefs }
                    val variedSecond = variedCandidates(fittingDefs) +
                        otherDefs.filter { it.cells.size <= 4 }.shuffled(rnd)

                    var rescuedPair: Pair<BlockShapeDef, BlockShapeDef>? = null
                    outer@ for (first in variedFirst) {
                        val m1 = masksFor(first)
                        for (second in variedSecond) {
                            if (canPlacePairSequentially(boardMask, stoneMask, m1, masksFor(second))) {
                                rescuedPair = first to second
                                break@outer
                            }
                        }
                    }
                    if (rescuedPair != null) {
                        val third = pickWeightedShape(pool, currentLevelMeta.heavyPiecesBias)
                        chosenDefs = listOf(rescuedPair.first, rescuedPair.second, third).shuffled(rnd)
                    }
                }
                if (chosenDefs == null) {
                    // Ultimate fallback: rescue at least 1 fitting piece
                    val challengingFits = if (isEndlessMode && endlessWave >= 6) {
                        fittingDefs.filter { it.cells.size >= 3 }.ifEmpty { fittingDefs }
                    } else {
                        fittingDefs
                    }
                    val rescued = challengingFits[rnd.nextInt(challengingFits.size)]
                    chosenDefs = listOf(
                        rescued,
                        pickWeightedShape(pool, currentLevelMeta.heavyPiecesBias),
                        pickWeightedShape(pool, currentLevelMeta.heavyPiecesBias)
                    ).shuffled(rnd)
                }
            }
        }

        val finalDefs = chosenDefs ?: List(3) { pickWeightedShape(pool, currentLevelMeta.heavyPiecesBias) }
        for (i in 0..2) {
            tray[i] = buildTrayPiece(
                shape = finalDefs[i],
                colorIndex = rnd.nextInt(5)
            )
        }
    }

    fun hasFullTripletSequenceForCurrentTray(): Boolean {
        val activePieces = tray.filterNotNull().filter { !it.placed }
        if (activePieces.size < 3) return hasSequentialPairForCurrentTray()
        val boardMask = currentBoardMask()
        val stoneMask = currentStoneMask()
        val maskList = activePieces.map { placementMasksForCells(it.cells) }
        if (maskList.none { canFitMask(boardMask, it) }) return false
        return canPlaceTripletSequentially(boardMask, stoneMask, maskList[0], maskList[1], maskList[2])
    }

    fun hasSequentialPairForCurrentTray(): Boolean {
        val activePieces = tray.filterNotNull().filter { !it.placed }
        if (activePieces.size < 2) return false
        val boardMask = currentBoardMask()
        val stoneMask = currentStoneMask()
        val maskList = activePieces.map { placementMasksForCells(it.cells) }
        for (i in maskList.indices) {
            if (!canFitMask(boardMask, maskList[i])) continue
            for (j in maskList.indices) {
                if (i == j) continue
                if (canPlacePairSequentially(boardMask, stoneMask, maskList[i], maskList[j])) {
                    return true
                }
            }
        }
        return false
    }

    private fun currentBoardMask(): Long {
        var mask = 0L
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].isFilled) {
                    mask = mask or (1L shl (r * BOARD_SIZE + c))
                }
            }
        }
        return mask
    }

    private fun currentStoneMask(): Long {
        var mask = 0L
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].kind == CellKind.STONE_BLOCK) {
                    mask = mask or (1L shl (r * BOARD_SIZE + c))
                }
            }
        }
        return mask
    }

    private fun placementMasksForCells(cells: List<Pair<Int, Int>>): List<Long> {
        val orientations = if (pieceRotationEnabled) {
            BlockShapes.allDistinctRotations(cells)
        } else {
            listOf(cells)
        }
        val result = ArrayList<Long>(orientations.size * 36)
        for (orient in orientations) {
            val width = (orient.maxOfOrNull { it.first } ?: 0) + 1
            val height = (orient.maxOfOrNull { it.second } ?: 0) + 1
            for (r in 0..(BOARD_SIZE - height)) {
                for (c in 0..(BOARD_SIZE - width)) {
                    var mask = 0L
                    for ((dc, dr) in orient) {
                        mask = mask or (1L shl ((r + dr) * BOARD_SIZE + (c + dc)))
                    }
                    result.add(mask)
                }
            }
        }
        return result
    }

    private fun canFitMask(boardMask: Long, placementMasks: List<Long>): Boolean {
        for (m in placementMasks) {
            if ((boardMask and m) == 0L) return true
        }
        return false
    }

    private fun simulatePlaceAndClearWithStones(
        boardMask: Long,
        stoneMask: Long,
        pieceMask: Long
    ): Pair<Long, Long> {
        val placed = boardMask or pieceMask
        var clearMask = 0L
        for (r in 0 until BOARD_SIZE) {
            val rowMask = ROW_MASKS[r]
            if ((placed and rowMask) == rowMask) {
                clearMask = clearMask or rowMask
            }
        }
        for (c in 0 until BOARD_SIZE) {
            val colMask = COL_MASKS[c]
            if ((placed and colMask) == colMask) {
                clearMask = clearMask or colMask
            }
        }
        if (clearMask == 0L) return placed to stoneMask
        // Armored 2-hit stones crack into vine blocks on the first line clear, losing stone armor
        val survivingStones = clearMask and stoneMask
        val nextBoard = (placed and clearMask.inv()) or survivingStones
        val nextStone = stoneMask and clearMask.inv()
        return nextBoard to nextStone
    }

    private fun canPlacePairSequentially(
        boardMask: Long,
        stoneMask: Long,
        firstMasks: List<Long>,
        secondMasks: List<Long>
    ): Boolean {
        for (m1 in firstMasks) {
            if ((boardMask and m1) != 0L) continue
            val (afterFirst, _) = simulatePlaceAndClearWithStones(boardMask, stoneMask, m1)
            if (canFitMask(afterFirst, secondMasks)) return true
        }
        return false
    }

    private fun canPlaceTripletSequentially(
        boardMask: Long,
        stoneMask: Long,
        m0: List<Long>,
        m1: List<Long>,
        m2: List<Long>
    ): Boolean {
        val perms = arrayOf(
            Triple(m0, m1, m2),
            Triple(m0, m2, m1),
            Triple(m1, m0, m2),
            Triple(m1, m2, m0),
            Triple(m2, m0, m1),
            Triple(m2, m1, m0)
        )
        for ((a, b, c) in perms) {
            for (ma in a) {
                if ((boardMask and ma) != 0L) continue
                val (b1, s1) = simulatePlaceAndClearWithStones(boardMask, stoneMask, ma)
                for (mb in b) {
                    if ((b1 and mb) != 0L) continue
                    val (b2, _) = simulatePlaceAndClearWithStones(b1, s1, mb)
                    if (canFitMask(b2, c)) return true
                }
            }
        }
        return false
    }

    companion object {
        private val ROW_MASKS = LongArray(BOARD_SIZE) { r -> 0xFFL shl (r * BOARD_SIZE) }
        private val COL_MASKS = LongArray(BOARD_SIZE) { c -> 0x0101010101010101L shl c }
    }

    private fun buildTrayPiece(
        shape: BlockShapeDef,
        colorIndex: Int,
        rotationSteps: Int = 0,
        placed: Boolean = false
    ): TrayPieceState {
        val normSteps = ((rotationSteps % 4) + 4) % 4
        val rotatedCells = BlockShapes.rotateCells(shape.cells, normSteps)
        val width = (rotatedCells.maxOfOrNull { it.first } ?: 0) + 1
        val height = (rotatedCells.maxOfOrNull { it.second } ?: 0) + 1
        val canRotate = BlockShapes.allDistinctRotations(rotatedCells).size > 1
        return TrayPieceState(
            uid = pieceUidSeq++,
            shapeId = shape.id,
            cells = rotatedCells,
            width = width,
            height = height,
            colorIndex = colorIndex,
            placed = placed,
            rotationSteps = normSteps,
            isRotatable = canRotate
        )
    }

    private fun pickWeightedShape(pool: List<BlockShapeDef>, heavyBias: Float = 0f): BlockShapeDef {
        fun effectiveWeight(def: BlockShapeDef): Int {
            if (heavyBias <= 0.01f) return def.weight
            val mult = when {
                def.cells.size == 1 -> (1f - heavyBias * 0.7f).coerceAtLeast(0.25f)
                def.cells.size >= 5 -> 1f + heavyBias * 1.4f
                def.cells.size == 4 -> 1f + heavyBias * 0.6f
                else -> 1f
            }
            return (def.weight * mult).toInt().coerceAtLeast(1)
        }
        val totalW = pool.sumOf { effectiveWeight(it) }.coerceAtLeast(1)
        var roll = rnd.nextInt(totalW)
        for (def in pool) {
            roll -= effectiveWeight(def)
            if (roll < 0) return def
        }
        return pool.first()
    }

    private fun countFilledCells(): Int {
        var cnt = 0
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (grid[r][c].isFilled) cnt++
            }
        }
        return cnt
    }

    private fun colorForIndex(idx: Int): Color {
        val palette = theme.brickPalette
        if (palette.isEmpty()) return theme.accentPrimary
        return palette[idx.mod(palette.size)]
    }

    private fun spawnParticles(cx: Float, cy: Float, color: Color, count: Int) {
        for (i in 0 until count) {
            val ang = rnd.nextFloat() * 6.283f
            val spd = 1.2f + rnd.nextFloat() * 2.5f
            particles.add(
                MutableParticle(
                    x = cx,
                    y = cy,
                    vx = cos(ang.toDouble()).toFloat() * spd,
                    vy = sin(ang.toDouble()).toFloat() * spd,
                    radius = 0.08f + rnd.nextFloat() * 0.08f,
                    color = color,
                    life = 0.45f,
                    maxLife = 0.45f
                )
            )
        }
    }

    private fun addShockwave(cx: Float, cy: Float, maxRadius: Float, color: Color) {
        shockwaves.add(MutableShockwave(cx, cy, 0.25f, maxRadius, color, life = 0.46f, maxLife = 0.46f))
    }

    private fun addPopup(cx: Float, cy: Float, text: String, color: Color) {
        popups.add(MutablePopup(cx, cy, text, color, life = 0.95f, maxLife = 0.95f))
    }

    fun exportEndlessRunJson(): String? {
        if (!isEndlessMode || status == GameStatus.GAME_OVER) return null
        if (endlessWave <= 1 && score <= 0 && blocksPlacedRun <= 0) return null

        val savingPendingNextWave = status == GameStatus.WAVE_CLEAR
        val targetWaveToSave = if (savingPendingNextWave) endlessWave + 1 else endlessWave

        val gridArr = JSONArray()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val cell = grid[r][c]
                gridArr.put(cell.kind.ordinal * 10 + cell.colorIndex.coerceIn(0, 4))
            }
        }
        val trayArr = JSONArray()
        tray.forEach { piece ->
            if (piece != null) {
                trayArr.put(
                    JSONObject().apply {
                        put("shapeId", piece.shapeId)
                        put("colorIndex", piece.colorIndex)
                        put("placed", piece.placed)
                        put("rotationSteps", piece.rotationSteps)
                    }
                )
            }
        }

        return JSONObject().apply {
            put("schema", 1)
            put("endlessWave", targetWaveToSave)
            put("endlessWaveLines", if (savingPendingNextWave) 0 else endlessWaveLines)
            put("endlessWaveGems", if (savingPendingNextWave) 0 else endlessWaveGems)
            put("freshWave", savingPendingNextWave)
            put("score", score)
            put("comboStreak", comboStreak)
            put("maxComboRun", maxComboRun)
            put("blocksPlacedRun", blocksPlacedRun)
            put("linesClearedRun", linesClearedRun)
            put("gemsCollectedRun", gemsCollectedRun)
            put("perfectClearsRun", perfectClearsRun)
            put("bossHp", bossHp)
            put("shuffleCharges", shuffleCharges)
            put("bombCharges", bombCharges)
            put("grid", gridArr)
            put("tray", trayArr)
        }.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int): Boolean {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return false
        if (root.optInt("schema", 0) != 1) return false

        val wave = root.optInt("endlessWave", 1).coerceAtLeast(1)
        val isFreshWave = root.optBoolean("freshWave", false)
        isEndlessMode = true
        endlessWave = wave
        bestScore = bestEndlessScore
        resetCounters()

        score = root.optInt("score", 0).coerceAtLeast(0)
        comboStreak = root.optInt("comboStreak", 0).coerceAtLeast(0)
        maxComboRun = root.optInt("maxComboRun", 0).coerceAtLeast(0)
        blocksPlacedRun = root.optInt("blocksPlacedRun", 0).coerceAtLeast(0)
        linesClearedRun = root.optInt("linesClearedRun", 0).coerceAtLeast(0)
        gemsCollectedRun = root.optInt("gemsCollectedRun", 0).coerceAtLeast(0)
        perfectClearsRun = root.optInt("perfectClearsRun", 0).coerceAtLeast(0)

        loadBoardForMeta(LevelCatalog.endlessWaveLevel(wave), preserveGrid = false)
        shuffleCharges = root.optInt("shuffleCharges", 2).coerceIn(0, 3)
        bombCharges = root.optInt("bombCharges", 1).coerceIn(0, 2)

        if (isFreshWave) {
            endlessWaveLines = 0
            endlessWaveGems = 0
            dealFreshTray()
            status = GameStatus.PLAYING
            return true
        }

        endlessWaveLines = root.optInt("endlessWaveLines", 0).coerceAtLeast(0)
        endlessWaveGems = root.optInt("endlessWaveGems", 0).coerceAtLeast(0)
        if (currentLevelMeta.isBoss) {
            bossHp = root.optInt("bossHp", bossMaxHp).coerceIn(0, bossMaxHp)
        }

        val gridArr = root.optJSONArray("grid")
        if (gridArr != null && gridArr.length() == BOARD_SIZE * BOARD_SIZE) {
            for (r in 0 until BOARD_SIZE) {
                for (c in 0 until BOARD_SIZE) {
                    val code = gridArr.optInt(r * BOARD_SIZE + c, 0)
                    val kindIdx = (code / 10).coerceIn(0, CellKind.entries.lastIndex)
                    val colIdx = (code % 10).coerceIn(0, 4)
                    grid[r][c] = BoardCellState(CellKind.entries[kindIdx], colIdx)
                }
            }
        }

        val trayArr = root.optJSONArray("tray")
        if (trayArr != null && trayArr.length() == 3) {
            for (i in 0..2) {
                val obj = trayArr.optJSONObject(i)
                val shapeDef = obj?.let { BlockShapes.byId(it.optString("shapeId", "")) }
                if (shapeDef != null && obj != null) {
                    tray[i] = buildTrayPiece(
                        shape = shapeDef,
                        colorIndex = obj.optInt("colorIndex", i).coerceIn(0, 4),
                        rotationSteps = obj.optInt("rotationSteps", 0),
                        placed = obj.optBoolean("placed", false)
                    )
                }
            }
        } else {
            dealFreshTray()
        }

        status = GameStatus.PLAYING
        return true
    }

    fun drainIncrementalStats(): IncrementalStatsDelta {
        val delta = IncrementalStatsDelta(
            blocksPlaced = deltaBlocksPlaced,
            linesCleared = deltaLinesCleared,
            gemsCollected = deltaGemsCollected,
            perfectClears = deltaPerfectClears,
            maxCombo = maxComboRun,
            bossesDefeated = deltaBossesDefeated
        )
        deltaBlocksPlaced = 0
        deltaLinesCleared = 0
        deltaGemsCollected = 0
        deltaPerfectClears = 0
        deltaBossesDefeated = 0
        return delta
    }

    fun snapshot(): GameRenderSnapshot {
        val anyValid = hasAnyValidTrayPlacement()
        val needsRot = pieceRotationEnabled && anyValid && !hasAnyUnrotatedTrayPlacement()
        return GameRenderSnapshot(
            boardSize = BOARD_SIZE,
            grid = List(BOARD_SIZE) { r -> List(BOARD_SIZE) { c -> grid[r][c] } },
            tray = tray.filterNotNull(),
            score = score,
            bestScore = bestScore,
            comboStreak = comboStreak,
            maxComboRun = maxComboRun,
            blocksPlacedRun = blocksPlacedRun,
            linesClearedRun = linesClearedRun,
            gemsCollectedRun = gemsCollectedRun,
            perfectClearsRun = perfectClearsRun,
            bossHp = bossHp,
            bossMaxHp = bossMaxHp,
            shuffleCharges = shuffleCharges,
            bombCharges = bombCharges,
            hasAnyValidPlacement = anyValid,
            needsRotationToFit = needsRot,
            pieceRotationEnabled = pieceRotationEnabled,
            isEndlessMode = isEndlessMode,
            endlessWave = endlessWave,
            endlessWaveLines = endlessWaveLines,
            endlessWaveGems = endlessWaveGems,
            waveClearSummary = pendingWaveClear,
            status = status,
            starsEarned = starsEarned,
            shakeIntensity = shakeIntensity,
            particles = particles.map {
                ParticleState(it.x, it.y, it.vx, it.vy, it.radius, it.color, (it.life / it.maxLife).coerceIn(0f, 1f), it.life, it.maxLife)
            },
            shockwaves = shockwaves.map {
                ShockwaveState(it.x, it.y, it.radius, it.maxRadius, it.color, (it.life / it.maxLife).coerceIn(0f, 1f))
            },
            popups = popups.map {
                FloatingPopupState(it.x, it.y, it.text, it.color, (it.life / it.maxLife).coerceIn(0f, 1f))
            },
            levelMeta = currentLevelMeta,
            theme = theme
        )
    }

    data class IncrementalStatsDelta(
        val blocksPlaced: Int,
        val linesCleared: Int,
        val gemsCollected: Int,
        val perfectClears: Int,
        val maxCombo: Int,
        val bossesDefeated: Int
    )
}
