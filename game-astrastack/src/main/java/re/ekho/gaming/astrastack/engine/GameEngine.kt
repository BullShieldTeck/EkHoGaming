package re.ekho.gaming.astrastack.engine

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import kotlin.math.abs
import kotlin.random.Random

class GameEngine(
    private val onSoundEvent: (GameSoundEvent) -> Unit = {},
    private val onHapticLight: () -> Unit = {},
    private val onHapticMedium: () -> Unit = {},
    private val onHapticHeavy: () -> Unit = {},
    private val onLevelVictory: (
        level: Int,
        stars: Int,
        score: Int,
        linesCleared: Int,
        quadsCleared: Int,
        maxCombo: Int,
        powerUps: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        linesCleared: Int,
        quadsCleared: Int,
        maxCombo: Int,
        powerUps: Int
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    private var theme: GameTheme = GameThemes.NeonCyber

    private var grid = Array(GameConstants.TOTAL_ROWS) {
        Array(GameConstants.COLS) { GridCell() }
    }

    private var status: GameStatus = GameStatus.PLAYING
    private var isEndlessMode: Boolean = false
    private var currentLevelDef: LevelDefinition = LevelCatalog.getLevel(1)
    private var endlessWave: Int = 1

    private var score: Int = 0
    private var bestScore: Int = 0
    private var linesCleared: Int = 0
    private var totalRunLines: Int = 0
    private var quadsClearedRun: Int = 0
    private var combo: Int = 0
    private var maxCombo: Int = 0
    private var backToBack: Boolean = false
    private var earnedStars: Int = 0
    private var powerUpsCollected: Int = 0
    private var bossesDefeatedRun: Int = 0

    private var bossHp: Int = 0
    private var bossMaxHp: Int = 0
    private var bossAttackTimer: Float = 0f
    private var bossAttackInterval: Float = 15f

    private var activePiece: ActivePiece? = null
    private var holdPiece: TetrominoType? = null
    private var holdUsedThisTurn: Boolean = false
    private val bag = ArrayDeque<TetrominoType>()
    private val nextQueue = ArrayDeque<TetrominoType>()

    private var timers = ActiveTimers()
    private var fallAccumulator: Float = 0f
    private var softDropActive: Boolean = false
    private var groundedLockTimer: Float = 0f
    private var lockResetCount: Int = 0
    private var tiltInput: Float = 0f
    private var tiltAccumulator: Float = 0f

    private var lineFlashes = mutableListOf<LineClearFlash>()
    private var particles = mutableListOf<Particle>()
    private var shockwaves = mutableListOf<Shockwave>()
    private var popups = mutableListOf<FloatingPopup>()
    private var shakeIntensity: Float = 0f
    private var frameTick: Long = 0L

    private val rng = Random(System.currentTimeMillis())

    // Pending incremental deltas flushed safely by MainViewModel
    private var pendingLinesDelta: Int = 0
    private var pendingQuadsDelta: Int = 0
    private var pendingBlocksDelta: Int = 0
    private var pendingPowerUpsDelta: Int = 0
    private var pendingBossesDelta: Int = 0
    private var pendingMaxCombo: Int = 0

    fun updateTheme(newTheme: GameTheme) {
        theme = newTheme
    }

    fun startCampaignLevel(levelNumber: Int, bestScoreForLevel: Int) {
        isEndlessMode = false
        currentLevelDef = LevelCatalog.getLevel(levelNumber)
        endlessWave = 1
        bestScore = bestScoreForLevel
        resetBoardForLevel(currentLevelDef, keepScore = false)
    }

    fun startEndlessMode(bestEndlessScore: Int) {
        isEndlessMode = true
        endlessWave = 1
        currentLevelDef = LevelCatalog.generateEndlessWave(1, rng)
        bestScore = bestEndlessScore
        resetBoardForLevel(currentLevelDef, keepScore = false)
    }

    private fun resetBoardForLevel(def: LevelDefinition, keepScore: Boolean) {
        for (r in 0 until GameConstants.TOTAL_ROWS) {
            for (c in 0 until GameConstants.COLS) {
                grid[r][c] = GridCell()
            }
        }
        for (seed in def.seededCells) {
            val r = seed.visibleRow + GameConstants.HIDDEN_ROWS
            if (r in 0 until GameConstants.TOTAL_ROWS && seed.col in 0 until GameConstants.COLS) {
                grid[r][seed.col] = GridCell(
                    kind = seed.kind,
                    colorIndex = seed.colorIndex,
                    hp = seed.hp,
                    maxHp = seed.hp
                )
            }
        }

        status = GameStatus.PLAYING
        if (!keepScore) {
            score = 0
            totalRunLines = 0
            quadsClearedRun = 0
            combo = 0
            maxCombo = 0
            backToBack = false
            powerUpsCollected = 0
            bossesDefeatedRun = 0
            holdPiece = null
            timers = ActiveTimers(shieldCharges = 1)
            pendingLinesDelta = 0
            pendingQuadsDelta = 0
            pendingBlocksDelta = 0
            pendingPowerUpsDelta = 0
            pendingBossesDelta = 0
            pendingMaxCombo = 0
        }
        linesCleared = 0
        earnedStars = 0
        bossHp = def.bossMaxHp
        bossMaxHp = def.bossMaxHp
        bossAttackInterval = def.bossAttackInterval
        bossAttackTimer = 0f

        fallAccumulator = 0f
        softDropActive = false
        groundedLockTimer = 0f
        lockResetCount = 0
        tiltAccumulator = 0f
        lineFlashes.clear()
        particles.clear()
        shockwaves.clear()
        popups.clear()
        shakeIntensity = 0f

        if (!keepScore || nextQueue.isEmpty()) {
            bag.clear()
            nextQueue.clear()
            repeat(4) { nextQueue.addLast(drawFromBag()) }
        }
        spawnNextPiece()
    }

    private fun drawFromBag(): TetrominoType {
        if (bag.isEmpty()) {
            val shuffled = TetrominoType.entries.toMutableList().apply { shuffle(rng) }
            shuffled.forEach { bag.addLast(it) }
        }
        return bag.removeFirst()
    }

    private fun spawnNextPiece() {
        val nextType = nextQueue.removeFirst()
        nextQueue.addLast(drawFromBag())

        val bonusIdx = if (rng.nextFloat() < 0.24f) rng.nextInt(4) else -1
        val candidate = ActivePiece(
            type = nextType,
            x = 3,
            y = 0,
            rotation = 0,
            bonusCellIndex = bonusIdx
        )

        holdUsedThisTurn = false
        groundedLockTimer = 0f
        lockResetCount = 0
        fallAccumulator = 0f

        if (collides(candidate)) {
            if (timers.shieldCharges > 0) {
                timers = timers.copy(shieldCharges = timers.shieldCharges - 1)
                purgeTopRows(6)
                onSoundEvent(GameSoundEvent.ShieldSaved)
                onHapticHeavy()
                shakeIntensity = 9f
                shockwaves.add(
                    Shockwave(
                        x = GameConstants.COLS * 0.5f,
                        y = 4f,
                        radius = 0.5f,
                        maxRadius = 6f,
                        color = theme.shieldColor,
                        alpha = 1f
                    )
                )
                popups.add(
                    FloatingPopup(
                        x = GameConstants.COLS * 0.5f,
                        y = 4f,
                        text = "BOUCLIER !",
                        color = theme.shieldColor,
                        life = 1.2f,
                        maxLife = 1.2f
                    )
                )
                if (!collides(candidate)) {
                    activePiece = candidate
                    return
                }
            }
            activePiece = null
            triggerGameOver()
        } else {
            activePiece = candidate
        }
    }

    fun setTiltInput(normalized: Float) {
        tiltInput = normalized.coerceIn(-2.2f, 2.2f)
    }

    fun setSoftDrop(active: Boolean) {
        softDropActive = active
    }

    fun moveLeft(): Boolean {
        if (status != GameStatus.PLAYING) return false
        val piece = activePiece ?: return false
        val moved = piece.copy(x = piece.x - 1)
        if (!collides(moved)) {
            activePiece = moved
            onHorizontalAdjustment()
            onSoundEvent(GameSoundEvent.PieceMove)
            return true
        }
        return false
    }

    fun moveRight(): Boolean {
        if (status != GameStatus.PLAYING) return false
        val piece = activePiece ?: return false
        val moved = piece.copy(x = piece.x + 1)
        if (!collides(moved)) {
            activePiece = moved
            onHorizontalAdjustment()
            onSoundEvent(GameSoundEvent.PieceMove)
            return true
        }
        return false
    }

    fun rotateCW(): Boolean = rotateBy(1)

    fun rotateCCW(): Boolean = rotateBy(-1)

    private fun rotateBy(delta: Int): Boolean {
        if (status != GameStatus.PLAYING) return false
        val piece = activePiece ?: return false
        if (piece.type == TetrominoType.O) {
            onSoundEvent(GameSoundEvent.PieceRotate)
            return true
        }
        val nextRot = ((piece.rotation + delta) % 4 + 4) % 4
        val kicks = listOf(
            0 to 0,
            -1 to 0,
            1 to 0,
            0 to -1,
            -1 to -1,
            1 to -1,
            -2 to 0,
            2 to 0,
            0 to -2
        )
        for ((kx, ky) in kicks) {
            val candidate = piece.copy(x = piece.x + kx, y = piece.y + ky, rotation = nextRot)
            if (!collides(candidate)) {
                activePiece = candidate
                onHorizontalAdjustment()
                onSoundEvent(GameSoundEvent.PieceRotate)
                onHapticLight()
                return true
            }
        }
        return false
    }

    fun holdCurrentPiece(): Boolean {
        if (status != GameStatus.PLAYING || holdUsedThisTurn) return false
        val current = activePiece ?: return false
        val previousHold = holdPiece
        holdPiece = current.type
        holdUsedThisTurn = true
        groundedLockTimer = 0f
        lockResetCount = 0
        fallAccumulator = 0f

        if (previousHold == null) {
            spawnNextPiece()
            holdUsedThisTurn = true
        } else {
            val swapped = ActivePiece(type = previousHold, x = 3, y = 0, rotation = 0)
            if (!collides(swapped)) {
                activePiece = swapped
            } else {
                activePiece = swapped.copy(y = 0)
                if (collides(activePiece!!)) {
                    triggerGameOver()
                    return false
                }
            }
        }
        onSoundEvent(GameSoundEvent.PieceRotate)
        onHapticLight()
        return true
    }

    fun hardDrop() {
        if (status != GameStatus.PLAYING) return
        val piece = activePiece ?: return
        val dropY = computeGhostY(piece)
        val rowsDropped = (dropY - piece.y).coerceAtLeast(0)
        score += rowsDropped * 2
        if (score > bestScore) bestScore = score
        activePiece = piece.copy(y = dropY)

        // Subtle vertical landing spark
        val center = piece.x + 1.5f
        val visY = (dropY - GameConstants.HIDDEN_ROWS + 1f).coerceIn(0.5f, 19.5f)
        repeat(8) {
            particles.add(
                Particle(
                    x = center + (rng.nextFloat() - 0.5f) * 2.2f,
                    y = visY,
                    vx = (rng.nextFloat() - 0.5f) * 4.5f,
                    vy = -rng.nextFloat() * 3.5f,
                    size = 0.22f + rng.nextFloat() * 0.14f,
                    color = theme.brickPalette[piece.type.colorIndex % theme.brickPalette.size],
                    life = 0.35f,
                    maxLife = 0.35f,
                    rotation = rng.nextFloat() * 360f
                )
            )
        }

        onSoundEvent(GameSoundEvent.HardDrop)
        onHapticMedium()
        lockActivePiece()
    }

    fun stepSoftOnce() {
        if (status != GameStatus.PLAYING) return
        val piece = activePiece ?: return
        val down = piece.copy(y = piece.y + 1)
        if (!collides(down)) {
            activePiece = down
            score += 1
            if (score > bestScore) bestScore = score
            fallAccumulator = 0f
        } else {
            lockActivePiece()
        }
    }

    fun pause() {
        if (status == GameStatus.PLAYING) {
            status = GameStatus.PAUSED
            softDropActive = false
        }
    }

    fun resume() {
        if (status == GameStatus.PAUSED) {
            status = GameStatus.PLAYING
        }
    }

    fun step(rawDeltaSeconds: Float) {
        val dt = rawDeltaSeconds.coerceIn(0f, 0.05f)
        frameTick++

        // Update visual effects even during victory/pause fadeout
        updateVisualEffects(dt)

        if (status != GameStatus.PLAYING) return

        // Update timers
        timers = timers.copy(
            slowRemaining = (timers.slowRemaining - dt).coerceAtLeast(0f),
            scoreDoubleRemaining = (timers.scoreDoubleRemaining - dt).coerceAtLeast(0f),
            ghostLockRemaining = (timers.ghostLockRemaining - dt).coerceAtLeast(0f),
            gravitySurgeRemaining = (timers.gravitySurgeRemaining - dt).coerceAtLeast(0f),
            blindFogRemaining = (timers.blindFogRemaining - dt).coerceAtLeast(0f)
        )

        // Tilt continuous column stepping
        if (abs(tiltInput) > 0.16f) {
            tiltAccumulator += tiltInput * dt * 7.2f
            while (tiltAccumulator >= 1f) {
                moveRight()
                tiltAccumulator -= 1f
            }
            while (tiltAccumulator <= -1f) {
                moveLeft()
                tiltAccumulator += 1f
            }
        } else {
            tiltAccumulator = 0f
        }

        // Boss garbage attack timer
        if (bossMaxHp > 0 && bossHp > 0) {
            bossAttackTimer += dt
            if (bossAttackTimer >= bossAttackInterval) {
                bossAttackTimer = 0f
                pushGarbageRows(1)
                onSoundEvent(GameSoundEvent.BossAttack)
                onHapticMedium()
                shakeIntensity = 5.5f
                popups.add(
                    FloatingPopup(
                        x = GameConstants.COLS * 0.5f,
                        y = 17f,
                        text = "ATTAQUE BOSS !",
                        color = theme.accentSecondary,
                        life = 1.1f,
                        maxLife = 1.1f
                    )
                )
            }
        }

        // Gravity stepping
        val piece = activePiece ?: return
        var interval = currentLevelDef.meta.baseFallInterval
        if (timers.slowRemaining > 0f) interval *= 1.75f
        if (timers.gravitySurgeRemaining > 0f) interval *= 0.48f
        if (softDropActive) interval = minOf(interval, 0.055f)

        val isGrounded = collides(piece.copy(y = piece.y + 1))
        if (isGrounded) {
            val maxLockDelay = if (timers.ghostLockRemaining > 0f) {
                GameConstants.BASE_LOCK_DELAY * 2f
            } else {
                GameConstants.BASE_LOCK_DELAY
            }
            groundedLockTimer += dt
            if (groundedLockTimer >= maxLockDelay) {
                lockActivePiece()
            }
        } else {
            groundedLockTimer = 0f
            fallAccumulator += dt
            while (fallAccumulator >= interval) {
                fallAccumulator -= interval
                val current = activePiece ?: break
                val movedDown = current.copy(y = current.y + 1)
                if (!collides(movedDown)) {
                    activePiece = movedDown
                    if (softDropActive) {
                        score += 1
                        if (score > bestScore) bestScore = score
                    }
                } else {
                    break
                }
            }
        }
    }

    private fun onHorizontalAdjustment() {
        val piece = activePiece ?: return
        if (collides(piece.copy(y = piece.y + 1)) && lockResetCount < GameConstants.MAX_LOCK_RESETS) {
            groundedLockTimer = 0f
            lockResetCount++
        }
    }

    private fun lockActivePiece() {
        val piece = activePiece ?: return
        var placedAboveTop = true

        for ((cx, cy, hasBonus) in piece.worldCells()) {
            if (cy >= GameConstants.HIDDEN_ROWS) placedAboveTop = false
            if (cy in 0 until GameConstants.TOTAL_ROWS && cx in 0 until GameConstants.COLS) {
                grid[cy][cx] = GridCell(
                    kind = if (hasBonus) CellKind.BONUS_CRYSTAL else CellKind.NORMAL,
                    colorIndex = piece.type.colorIndex,
                    hp = 1,
                    maxHp = 1,
                    hitFlash = 0.55f
                )
            }
        }

        if (placedAboveTop) {
            activePiece = null
            triggerGameOver()
            return
        }

        onSoundEvent(GameSoundEvent.PieceLock)
        resolveClearedLinesAndEffects()

        if (status == GameStatus.PLAYING) {
            spawnNextPiece()
        }
    }

    private fun resolveClearedLinesAndEffects() {
        val fullRows = mutableListOf<Int>()
        for (r in 0 until GameConstants.TOTAL_ROWS) {
            if (grid[r].all { it.isOccupied }) {
                fullRows.add(r)
            }
        }

        if (fullRows.isEmpty()) {
            combo = 0
            return
        }

        val triggeredBonuses = mutableListOf<Pair<Int, Int>>() // (row, col)
        val triggeredExplosions = mutableListOf<Pair<Int, Int>>()
        var survivingArmorHit = false
        val rowsToRemove = mutableListOf<Int>()

        for (r in fullRows) {
            var armorRemains = false
            for (c in 0 until GameConstants.COLS) {
                val cell = grid[r][c]
                when (cell.kind) {
                    CellKind.ARMOR -> {
                        if (cell.hp > 1) {
                            grid[r][c] = cell.copy(
                                kind = CellKind.NORMAL,
                                hp = 1,
                                hitFlash = 1f
                            )
                            armorRemains = true
                            survivingArmorHit = true
                        }
                    }
                    CellKind.BONUS_CRYSTAL -> triggeredBonuses.add(r to c)
                    CellKind.EXPLOSIVE -> triggeredExplosions.add(r to c)
                    else -> Unit
                }
            }
            if (!armorRemains) {
                rowsToRemove.add(r)
            }
        }

        if (survivingArmorHit) {
            onSoundEvent(GameSoundEvent.ArmorClang)
        }

        // Remove fully cleared rows
        val clearedCount = rowsToRemove.size
        if (clearedCount > 0) {
            rowsToRemove.sortedDescending().forEach { rowIdx ->
                val visRow = (rowIdx - GameConstants.HIDDEN_ROWS).coerceIn(0, GameConstants.VISIBLE_ROWS - 1)
                lineFlashes.add(
                    LineClearFlash(
                        visibleRow = visRow,
                        color = if (clearedCount >= 4) theme.highlightGold else theme.accentPrimary,
                        life = 0.28f,
                        maxLife = 0.28f
                    )
                )
                spawnRowClearParticles(visRow, clearedCount >= 4)
            }

            // Compact grid top-down
            val rowsSet = rowsToRemove.toSet()
            val newGrid = Array(GameConstants.TOTAL_ROWS) { Array(GameConstants.COLS) { GridCell() } }
            var writeRow = GameConstants.TOTAL_ROWS - 1
            for (readRow in GameConstants.TOTAL_ROWS - 1 downTo 0) {
                if (readRow !in rowsSet) {
                    newGrid[writeRow] = grid[readRow]
                    writeRow--
                }
            }
            grid = newGrid

            combo++
            if (combo > maxCombo) maxCombo = combo
            if (combo > pendingMaxCombo) pendingMaxCombo = combo

            linesCleared += clearedCount
            totalRunLines += clearedCount
            pendingLinesDelta += clearedCount
            pendingBlocksDelta += clearedCount * GameConstants.COLS

            val isQuad = clearedCount >= 4
            if (isQuad) {
                quadsClearedRun++
                pendingQuadsDelta++
            }

            val basePts = when (clearedCount) {
                1 -> 100
                2 -> 300
                3 -> 550
                else -> 950
            }
            val b2bMult = if (isQuad && backToBack) 1.5f else 1f
            if (isQuad) backToBack = true else backToBack = false
            val comboBonus = (combo - 1).coerceAtLeast(0) * 65
            val timerMult = buildScoreMultiplier()
            val gained = ((basePts * b2bMult + comboBonus) * timerMult).toInt()
            score += gained
            if (score > bestScore) bestScore = score

            val label = when {
                isQuad -> "QUAD +$gained"
                clearedCount == 3 -> "TRIPLE +$gained"
                clearedCount == 2 -> "DOUBLE +$gained"
                combo >= 2 -> "COMBO x$combo +$gained"
                else -> "+$gained"
            }
            val focusVisRow = ((rowsToRemove.firstOrNull() ?: 12) - GameConstants.HIDDEN_ROWS).coerceIn(1, 18)
            popups.add(
                FloatingPopup(
                    x = GameConstants.COLS * 0.5f,
                    y = focusVisRow.toFloat(),
                    text = label,
                    color = if (isQuad) theme.highlightGold else theme.accentPrimary,
                    life = 0.95f,
                    maxLife = 0.95f
                )
            )

            onSoundEvent(GameSoundEvent.LineClear(clearedCount, combo))
            if (clearedCount >= 2) {
                onHapticMedium()
                shakeIntensity = (clearedCount * 2.2f).coerceAtMost(10f)
            } else {
                onHapticLight()
            }

            // Damage Boss if present
            if (bossMaxHp > 0 && bossHp > 0) {
                val baseDmg = when (clearedCount) {
                    1 -> 14
                    2 -> 32
                    3 -> 56
                    else -> 95
                } + (combo - 1).coerceAtLeast(0) * 6
                val finalDmg = if (timers.scoreDoubleRemaining > 0f) baseDmg * 2 else baseDmg
                applyBossDamage(finalDmg)
            }
        }

        // Trigger chain explosions
        if (triggeredExplosions.isNotEmpty()) {
            onSoundEvent(GameSoundEvent.Explosion)
            onHapticHeavy()
            shakeIntensity = 9f
            triggeredExplosions.forEach { (er, ec) ->
                detonateRadius(er, ec, radius = 1)
            }
        }

        // Trigger Bonus / Malus crystals
        if (triggeredBonuses.isNotEmpty()) {
            triggeredBonuses.forEach { (br, bc) ->
                triggerRandomPowerUp(br, bc)
            }
        }

        // Check level / wave progression
        checkVictoryOrWaveAdvance()
    }

    private fun applyBossDamage(dmg: Int) {
        if (bossMaxHp <= 0 || bossHp <= 0) return
        bossHp = (bossHp - dmg).coerceAtLeast(0)
        shockwaves.add(
            Shockwave(
                x = GameConstants.COLS * 0.5f,
                y = 1.5f,
                radius = 0.4f,
                maxRadius = 4.5f,
                color = theme.accentSecondary,
                alpha = 0.95f
            )
        )
        if (bossHp == 0) {
            bossesDefeatedRun++
            pendingBossesDelta++
            score += 1200
            if (score > bestScore) bestScore = score
            onSoundEvent(GameSoundEvent.Explosion)
            onHapticHeavy()
            shakeIntensity = 12f
        }
    }

    private fun checkVictoryOrWaveAdvance() {
        val goalMet = if (bossMaxHp > 0) {
            bossHp <= 0
        } else {
            linesCleared >= currentLevelDef.meta.targetLines
        }
        if (!goalMet) return

        if (isEndlessMode) {
            endlessWave++
            currentLevelDef = LevelCatalog.generateEndlessWave(endlessWave, rng)
            resetBoardForLevel(currentLevelDef, keepScore = true)
            popups.add(
                FloatingPopup(
                    x = GameConstants.COLS * 0.5f,
                    y = 9f,
                    text = if (currentLevelDef.meta.isBoss) "BOSS VAGUE $endlessWave !" else "VAGUE $endlessWave",
                    color = theme.highlightGold,
                    life = 1.4f,
                    maxLife = 1.4f
                )
            )
            onSoundEvent(GameSoundEvent.Victory)
        } else {
            val shieldBonus = timers.shieldCharges * 300
            score += shieldBonus
            if (score > bestScore) bestScore = score
            val threeStarTarget = threeStarScoreTarget(currentLevelDef.meta)
            val twoStarTarget = (threeStarTarget * 0.58f).toInt()
            earnedStars = when {
                score >= threeStarTarget || maxCombo >= 4 -> 3
                score >= twoStarTarget || maxCombo >= 2 -> 2
                else -> 1
            }
            status = if (currentLevelDef.meta.number >= 120) {
                GameStatus.CAMPAIGN_COMPLETE
            } else {
                GameStatus.VICTORY
            }
            onSoundEvent(GameSoundEvent.Victory)
            onHapticHeavy()
            onLevelVictory(
                currentLevelDef.meta.number,
                earnedStars,
                score,
                pendingLinesDelta,
                pendingQuadsDelta,
                maxCombo,
                pendingPowerUpsDelta,
                currentLevelDef.meta.isBoss
            )
            // Consumed inside callback
            pendingLinesDelta = 0
            pendingQuadsDelta = 0
            pendingBlocksDelta = 0
            pendingPowerUpsDelta = 0
            pendingBossesDelta = 0
            pendingMaxCombo = 0
        }
    }

    private fun triggerGameOver() {
        status = GameStatus.GAME_OVER
        softDropActive = false
        onSoundEvent(GameSoundEvent.GameOver)
        onHapticHeavy()
        if (isEndlessMode) {
            onEndlessGameOver(
                score,
                endlessWave,
                pendingLinesDelta,
                pendingQuadsDelta,
                maxCombo,
                pendingPowerUpsDelta
            )
            pendingLinesDelta = 0
            pendingQuadsDelta = 0
            pendingBlocksDelta = 0
            pendingPowerUpsDelta = 0
            pendingBossesDelta = 0
            pendingMaxCombo = 0
        }
    }

    private fun triggerRandomPowerUp(row: Int, col: Int) {
        val pool = PowerUpType.entries
        // 82% positive bonus, 18% thrilling malus (with score multiplier)
        val positive = pool.filter { !it.isMalus }
        val malus = pool.filter { it.isMalus }
        val chosen = if (rng.nextFloat() < 0.82f) {
            positive[rng.nextInt(positive.size)]
        } else {
            malus[rng.nextInt(malus.size)]
        }

        powerUpsCollected++
        pendingPowerUpsDelta++
        onSoundEvent(GameSoundEvent.PowerUpTriggered(chosen.isMalus))
        onHapticMedium()

        val visY = (row - GameConstants.HIDDEN_ROWS).coerceIn(1, 18).toFloat()
        popups.add(
            FloatingPopup(
                x = col.toFloat().coerceIn(2f, 8f),
                y = visY,
                text = chosen.label.uppercase(),
                color = chosen.badgeColor,
                life = 1.15f,
                maxLife = 1.15f
            )
        )
        shockwaves.add(
            Shockwave(
                x = col + 0.5f,
                y = visY,
                radius = 0.3f,
                maxRadius = 3.6f,
                color = chosen.badgeColor,
                alpha = 0.9f
            )
        )

        when (chosen) {
            PowerUpType.LINE_LASER -> {
                val densest = (GameConstants.HIDDEN_ROWS until GameConstants.TOTAL_ROWS)
                    .map { r -> r to grid[r].count { it.isOccupied } }
                    .filter { it.second > 0 }
                    .sortedByDescending { it.second }
                    .take(2)
                    .map { it.first }
                if (densest.isNotEmpty()) {
                    densest.forEach { r ->
                        for (c in 0 until GameConstants.COLS) {
                            grid[r][c] = GridCell(CellKind.NORMAL, 0)
                        }
                    }
                    // Resolve them cleanly through line clear
                    resolveLaserLines(densest)
                }
            }
            PowerUpType.CHAIN_BOMB -> {
                detonateRadius(GameConstants.TOTAL_ROWS - 3, GameConstants.COLS / 2, radius = 2)
                if (bossMaxHp > 0) applyBossDamage(35)
            }
            PowerUpType.TIME_SLOW -> timers = timers.copy(slowRemaining = 14f)
            PowerUpType.OVERFLOW_SHIELD -> {
                timers = timers.copy(shieldCharges = (timers.shieldCharges + 1).coerceAtMost(GameConstants.MAX_SHIELD_CHARGES))
            }
            PowerUpType.MAGNET_SETTLE -> compactColumnsDownward()
            PowerUpType.SCORE_DOUBLE -> timers = timers.copy(scoreDoubleRemaining = 14f)
            PowerUpType.CLEANSE_PULSE -> cleanseCorruptedCells(6)
            PowerUpType.GHOST_LOCK -> timers = timers.copy(ghostLockRemaining = 15f)
            PowerUpType.EMERGENCY_PURGE -> purgeTopRows(3)
            PowerUpType.GRAVITY_SURGE -> timers = timers.copy(gravitySurgeRemaining = 9f)
            PowerUpType.BLIND_FOG -> timers = timers.copy(blindFogRemaining = 9f)
        }
    }

    private fun resolveLaserLines(rows: List<Int>) {
        val rowsSet = rows.toSet()
        val newGrid = Array(GameConstants.TOTAL_ROWS) { Array(GameConstants.COLS) { GridCell() } }
        var writeRow = GameConstants.TOTAL_ROWS - 1
        for (readRow in GameConstants.TOTAL_ROWS - 1 downTo 0) {
            if (readRow !in rowsSet) {
                newGrid[writeRow] = grid[readRow]
                writeRow--
            }
        }
        grid = newGrid
        linesCleared += rows.size
        totalRunLines += rows.size
        pendingLinesDelta += rows.size
        score += rows.size * 220
        if (score > bestScore) bestScore = score
        rows.forEach { r ->
            val vr = (r - GameConstants.HIDDEN_ROWS).coerceIn(0, 19)
            lineFlashes.add(LineClearFlash(vr, Color(0xFF00F0FF), 0.3f, 0.3f))
            spawnRowClearParticles(vr, true)
        }
        if (bossMaxHp > 0) applyBossDamage(rows.size * 24)
    }

    private fun detonateRadius(centerR: Int, centerC: Int, radius: Int) {
        var cleared = 0
        for (r in (centerR - radius)..(centerR + radius)) {
            for (c in (centerC - radius)..(centerC + radius)) {
                if (r in GameConstants.HIDDEN_ROWS until GameConstants.TOTAL_ROWS && c in 0 until GameConstants.COLS) {
                    val cell = grid[r][c]
                    if (cell.isOccupied) {
                        if (cell.kind == CellKind.ARMOR && cell.hp > 1) {
                            grid[r][c] = cell.copy(kind = CellKind.NORMAL, hp = 1, hitFlash = 1f)
                        } else {
                            grid[r][c] = GridCell()
                            cleared++
                        }
                    }
                }
            }
        }
        if (cleared > 0) {
            pendingBlocksDelta += cleared
            score += cleared * 35
            if (score > bestScore) bestScore = score
        }
        shockwaves.add(
            Shockwave(
                x = centerC + 0.5f,
                y = (centerR - GameConstants.HIDDEN_ROWS).coerceIn(1, 18).toFloat(),
                radius = 0.5f,
                maxRadius = (radius + 1.5f),
                color = theme.explosiveColor,
                alpha = 1f
            )
        )
    }

    private fun compactColumnsDownward() {
        for (c in 0 until GameConstants.COLS) {
            val occupied = mutableListOf<GridCell>()
            for (r in GameConstants.TOTAL_ROWS - 1 downTo 0) {
                if (grid[r][c].isOccupied) occupied.add(grid[r][c])
            }
            for (r in GameConstants.TOTAL_ROWS - 1 downTo 0) {
                val idx = (GameConstants.TOTAL_ROWS - 1) - r
                grid[r][c] = if (idx < occupied.size) occupied[idx] else GridCell()
            }
        }
    }

    private fun cleanseCorruptedCells(maxCount: Int) {
        var left = maxCount
        for (r in GameConstants.HIDDEN_ROWS until GameConstants.TOTAL_ROWS) {
            for (c in 0 until GameConstants.COLS) {
                if (left <= 0) return
                val cell = grid[r][c]
                if (cell.kind == CellKind.CORRUPTED || cell.kind == CellKind.GARBAGE || cell.kind == CellKind.ARMOR) {
                    grid[r][c] = GridCell()
                    left--
                    pendingBlocksDelta++
                }
            }
        }
    }

    private fun purgeTopRows(maxOccupiedRows: Int) {
        var cleared = 0
        for (r in 0 until GameConstants.TOTAL_ROWS) {
            if (cleared >= maxOccupiedRows) break
            if (grid[r].any { it.isOccupied }) {
                for (c in 0 until GameConstants.COLS) {
                    grid[r][c] = GridCell()
                }
                val vr = (r - GameConstants.HIDDEN_ROWS).coerceIn(0, 19)
                lineFlashes.add(LineClearFlash(vr, theme.shieldColor, 0.25f, 0.25f))
                cleared++
            }
        }
    }

    private fun pushGarbageRows(count: Int) {
        repeat(count) {
            // Check if top visible row already has occupied cells -> shield or game over
            val topHasBlock = grid[GameConstants.HIDDEN_ROWS].any { it.isOccupied }
            if (topHasBlock) {
                if (timers.shieldCharges > 0) {
                    timers = timers.copy(shieldCharges = timers.shieldCharges - 1)
                    purgeTopRows(4)
                    onSoundEvent(GameSoundEvent.ShieldSaved)
                    return
                }
            }
            for (r in 0 until GameConstants.TOTAL_ROWS - 1) {
                grid[r] = grid[r + 1]
            }
            val gap = rng.nextInt(GameConstants.COLS)
            grid[GameConstants.TOTAL_ROWS - 1] = Array(GameConstants.COLS) { c ->
                if (c == gap) GridCell() else GridCell(kind = CellKind.GARBAGE, colorIndex = 0)
            }
            // Lift active piece if intersecting newly pushed garbage
            val current = activePiece
            if (current != null && collides(current)) {
                val lifted = current.copy(y = (current.y - 1).coerceAtLeast(0))
                if (!collides(lifted)) {
                    activePiece = lifted
                } else {
                    triggerGameOver()
                    return
                }
            }
        }
    }

    private fun buildScoreMultiplier(): Float {
        var mult = 1f
        if (timers.scoreDoubleRemaining > 0f) mult *= 2f
        if (timers.gravitySurgeRemaining > 0f) mult *= 1.5f
        if (timers.blindFogRemaining > 0f) mult *= 1.5f
        return mult
    }

    private fun collides(piece: ActivePiece): Boolean {
        for ((cx, cy, _) in piece.worldCells()) {
            if (cx < 0 || cx >= GameConstants.COLS || cy >= GameConstants.TOTAL_ROWS) return true
            if (cy >= 0 && grid[cy][cx].isOccupied) return true
        }
        return false
    }

    private fun computeGhostY(piece: ActivePiece): Int {
        var y = piece.y
        while (!collides(piece.copy(y = y + 1))) {
            y++
        }
        return y
    }

    private fun spawnRowClearParticles(visRow: Int, isQuad: Boolean) {
        val count = if (isQuad) 26 else 14
        val col = if (isQuad) theme.highlightGold else theme.accentPrimary
        repeat(count) {
            particles.add(
                Particle(
                    x = rng.nextFloat() * GameConstants.COLS,
                    y = visRow + 0.5f,
                    vx = (rng.nextFloat() - 0.5f) * 8f,
                    vy = (rng.nextFloat() - 0.5f) * 6f,
                    size = 0.25f + rng.nextFloat() * 0.2f,
                    color = if (it % 2 == 0) col else theme.accentSecondary,
                    life = 0.45f,
                    maxLife = 0.45f,
                    rotation = rng.nextFloat() * 360f
                )
            )
        }
    }

    private fun updateVisualEffects(dt: Float) {
        shakeIntensity = (shakeIntensity - dt * 28f).coerceAtLeast(0f)

        for (r in 0 until GameConstants.TOTAL_ROWS) {
            for (c in 0 until GameConstants.COLS) {
                val cell = grid[r][c]
                if (cell.hitFlash > 0f) {
                    grid[r][c] = cell.copy(hitFlash = (cell.hitFlash - dt * 3f).coerceAtLeast(0f))
                }
            }
        }

        val flashIt = lineFlashes.iterator()
        while (flashIt.hasNext()) {
            val f = flashIt.next()
            val nextLife = f.life - dt
            if (nextLife <= 0f) {
                flashIt.remove()
            } else {
                val idx = lineFlashes.indexOf(f)
                if (idx >= 0) lineFlashes[idx] = f.copy(life = nextLife)
            }
        }

        for (i in particles.indices.reversed()) {
            val p = particles[i]
            val nl = p.life - dt
            if (nl <= 0f) {
                particles.removeAt(i)
            } else {
                particles[i] = p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vy = p.vy + 7f * dt,
                    life = nl,
                    rotation = p.rotation + 160f * dt
                )
            }
        }

        for (i in shockwaves.indices.reversed()) {
            val sw = shockwaves[i]
            val nr = sw.radius + dt * 11f
            if (nr >= sw.maxRadius) {
                shockwaves.removeAt(i)
            } else {
                val ratio = 1f - (nr / sw.maxRadius)
                shockwaves[i] = sw.copy(radius = nr, alpha = ratio)
            }
        }

        for (i in popups.indices.reversed()) {
            val pop = popups[i]
            val nl = pop.life - dt
            if (nl <= 0f) {
                popups.removeAt(i)
            } else {
                popups[i] = pop.copy(y = pop.y - dt * 1.4f, life = nl)
            }
        }
    }

    fun consumePendingStatsDelta(): PendingStatsDelta {
        val delta = PendingStatsDelta(
            linesClearedDelta = pendingLinesDelta,
            quadsDelta = pendingQuadsDelta,
            blocksClearedDelta = pendingBlocksDelta,
            maxCombo = pendingMaxCombo,
            powerUpsDelta = pendingPowerUpsDelta,
            bossesDefeatedDelta = pendingBossesDelta,
            isEndless = isEndlessMode,
            endlessScore = score,
            endlessWave = endlessWave
        )
        pendingLinesDelta = 0
        pendingQuadsDelta = 0
        pendingBlocksDelta = 0
        pendingPowerUpsDelta = 0
        pendingBossesDelta = 0
        pendingMaxCombo = 0
        return delta
    }

    fun snapshot(): GameRenderSnapshot {
        val visible = (GameConstants.HIDDEN_ROWS until GameConstants.TOTAL_ROWS).map { r ->
            grid[r].toList()
        }
        val ghostY = activePiece?.let {
            if (timers.blindFogRemaining > 0f) null else computeGhostY(it)
        }
        return GameRenderSnapshot(
            status = status,
            isEndlessMode = isEndlessMode,
            levelMeta = currentLevelDef.meta,
            chapterLore = LevelCatalog.chapterFor(currentLevelDef.meta.chapter),
            endlessWave = endlessWave,
            score = score,
            bestScore = bestScore,
            linesCleared = linesCleared,
            targetLines = currentLevelDef.meta.targetLines,
            combo = combo,
            maxCombo = maxCombo,
            backToBack = backToBack,
            earnedStars = earnedStars,
            bossHp = bossHp,
            bossMaxHp = bossMaxHp,
            bossAttackProgress = if (bossMaxHp > 0 && bossHp > 0) (bossAttackTimer / bossAttackInterval).coerceIn(0f, 1f) else 0f,
            visibleGrid = visible,
            activePiece = activePiece,
            ghostY = ghostY,
            holdPiece = holdPiece,
            holdUsedThisTurn = holdUsedThisTurn,
            nextQueue = nextQueue.take(3),
            timers = timers,
            lineFlashes = lineFlashes.toList(),
            particles = particles.toList(),
            shockwaves = shockwaves.toList(),
            popups = popups.toList(),
            shakeIntensity = shakeIntensity,
            frameTick = frameTick
        )
    }

    fun exportEndlessRunJson(): String? {
        if (!isEndlessMode || status == GameStatus.GAME_OVER) return null
        if (endlessWave <= 1 && score <= 0 && totalRunLines <= 0) return null

        val meta = currentLevelDef.meta
        val cellsArr = JSONArray()
        for (r in 0 until GameConstants.TOTAL_ROWS) {
            for (c in 0 until GameConstants.COLS) {
                val cell = grid[r][c]
                if (cell.isOccupied) {
                    cellsArr.put(
                        JSONObject().apply {
                            put("r", r)
                            put("c", c)
                            put("kind", cell.kind.name)
                            put("colorIndex", cell.colorIndex)
                            put("hp", cell.hp)
                            put("maxHp", cell.maxHp)
                        }
                    )
                }
            }
        }

        val queueArr = JSONArray()
        for (t in nextQueue) {
            queueArr.put(t.name)
        }

        val root = JSONObject().apply {
            put("schema", 1)
            put("endlessWave", endlessWave)
            put("score", score)
            put("linesCleared", linesCleared)
            put("totalRunLines", totalRunLines)
            put("quadsClearedRun", quadsClearedRun)
            put("combo", combo)
            put("maxCombo", maxCombo)
            put("backToBack", backToBack)
            put("powerUpsCollected", powerUpsCollected)
            put("bossesDefeatedRun", bossesDefeatedRun)
            put("bossHp", bossHp)
            put("bossMaxHp", bossMaxHp)
            put("bossAttackTimer", bossAttackTimer.toDouble())
            put("bossAttackInterval", bossAttackInterval.toDouble())
            put("holdPiece", holdPiece?.name ?: "")
            put("holdUsedThisTurn", holdUsedThisTurn)
            put("nextQueue", queueArr)
            activePiece?.let { ap ->
                put("activePiece", JSONObject().apply {
                    put("type", ap.type.name)
                    put("x", ap.x)
                    put("y", ap.y)
                    put("rotation", ap.rotation)
                    put("bonusCellIndex", ap.bonusCellIndex)
                })
            }
            put("meta", JSONObject().apply {
                put("number", meta.number)
                put("chapter", meta.chapter)
                put("chapterTitle", meta.chapterTitle)
                put("name", meta.name)
                put("targetLines", meta.targetLines)
                put("isBoss", meta.isBoss)
                put("bossName", meta.bossName)
                put("baseFallInterval", meta.baseFallInterval.toDouble())
            })
            put("timers", JSONObject().apply {
                put("slow", timers.slowRemaining.toDouble())
                put("scoreDouble", timers.scoreDoubleRemaining.toDouble())
                put("ghostLock", timers.ghostLockRemaining.toDouble())
                put("gravitySurge", timers.gravitySurgeRemaining.toDouble())
                put("blindFog", timers.blindFogRemaining.toDouble())
                put("shieldCharges", timers.shieldCharges)
            })
            put("cells", cellsArr)
        }
        return root.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int): Boolean {
        if (rawJson.isBlank()) return false
        return runCatching {
            val root = JSONObject(rawJson)
            val savedWave = root.optInt("endlessWave", 1).coerceAtLeast(1)

            val metaObj = root.optJSONObject("meta")
            val restoredMeta = LevelMetadata(
                number = metaObj?.optInt("number", savedWave) ?: savedWave,
                chapter = metaObj?.optInt("chapter", ((savedWave - 1) / 5) + 1) ?: (((savedWave - 1) / 5) + 1),
                chapterTitle = metaObj?.optString("chapterTitle", "Vortex Infini") ?: "Vortex Infini",
                name = metaObj?.optString("name", "Vague #$savedWave") ?: "Vague #$savedWave",
                targetLines = (metaObj?.optInt("targetLines", 10) ?: 10).coerceAtLeast(1),
                isBoss = metaObj?.optBoolean("isBoss", savedWave % 5 == 0) ?: (savedWave % 5 == 0),
                bossName = metaObj?.optString("bossName", "") ?: "",
                baseFallInterval = metaObj?.optDouble("baseFallInterval", 0.72)?.toFloat() ?: 0.72f
            )

            for (r in 0 until GameConstants.TOTAL_ROWS) {
                for (c in 0 until GameConstants.COLS) {
                    grid[r][c] = GridCell()
                }
            }
            val cellsArr = root.optJSONArray("cells")
            if (cellsArr != null) {
                for (i in 0 until cellsArr.length()) {
                    val item = cellsArr.optJSONObject(i) ?: continue
                    val r = item.optInt("r", -1)
                    val c = item.optInt("c", -1)
                    if (r !in 0 until GameConstants.TOTAL_ROWS || c !in 0 until GameConstants.COLS) continue
                    val kind = runCatching {
                        CellKind.valueOf(item.optString("kind", CellKind.NORMAL.name))
                    }.getOrDefault(CellKind.NORMAL)
                    if (kind == CellKind.EMPTY) continue
                    val maxHp = item.optInt("maxHp", 1).coerceAtLeast(1)
                    val hp = item.optInt("hp", maxHp).coerceIn(1, maxHp)
                    grid[r][c] = GridCell(
                        kind = kind,
                        colorIndex = item.optInt("colorIndex", 0),
                        hp = hp,
                        maxHp = maxHp
                    )
                }
            }

            isEndlessMode = true
            endlessWave = savedWave
            currentLevelDef = LevelDefinition(
                meta = restoredMeta,
                seededCells = emptyList(),
                bossMaxHp = root.optInt("bossMaxHp", 0).coerceAtLeast(0),
                bossAttackInterval = root.optDouble("bossAttackInterval", 14.0).toFloat().coerceAtLeast(4f)
            )
            score = root.optInt("score", 0).coerceAtLeast(0)
            bestScore = maxOf(bestEndlessScore, score)
            linesCleared = root.optInt("linesCleared", 0).coerceAtLeast(0)
            totalRunLines = root.optInt("totalRunLines", 0).coerceAtLeast(0)
            quadsClearedRun = root.optInt("quadsClearedRun", 0).coerceAtLeast(0)
            combo = root.optInt("combo", 0).coerceAtLeast(0)
            maxCombo = root.optInt("maxCombo", 0).coerceAtLeast(0)
            backToBack = root.optBoolean("backToBack", false)
            earnedStars = 0
            powerUpsCollected = root.optInt("powerUpsCollected", 0).coerceAtLeast(0)
            bossesDefeatedRun = root.optInt("bossesDefeatedRun", 0).coerceAtLeast(0)

            bossMaxHp = currentLevelDef.bossMaxHp
            bossHp = root.optInt("bossHp", 0).coerceIn(0, bossMaxHp.coerceAtLeast(0))
            bossAttackInterval = currentLevelDef.bossAttackInterval
            bossAttackTimer = root.optDouble("bossAttackTimer", 0.0).toFloat().coerceAtLeast(0f)

            val tObj = root.optJSONObject("timers")
            timers = if (tObj != null) {
                ActiveTimers(
                    slowRemaining = tObj.optDouble("slow", 0.0).toFloat().coerceAtLeast(0f),
                    scoreDoubleRemaining = tObj.optDouble("scoreDouble", 0.0).toFloat().coerceAtLeast(0f),
                    ghostLockRemaining = tObj.optDouble("ghostLock", 0.0).toFloat().coerceAtLeast(0f),
                    gravitySurgeRemaining = tObj.optDouble("gravitySurge", 0.0).toFloat().coerceAtLeast(0f),
                    blindFogRemaining = tObj.optDouble("blindFog", 0.0).toFloat().coerceAtLeast(0f),
                    shieldCharges = tObj.optInt("shieldCharges", 1).coerceIn(0, GameConstants.MAX_SHIELD_CHARGES)
                )
            } else {
                ActiveTimers(shieldCharges = 1)
            }

            holdPiece = root.optString("holdPiece", "").takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { TetrominoType.valueOf(raw) }.getOrNull()
            }
            holdUsedThisTurn = root.optBoolean("holdUsedThisTurn", false)

            bag.clear()
            nextQueue.clear()
            val qArr = root.optJSONArray("nextQueue")
            if (qArr != null) {
                for (i in 0 until qArr.length()) {
                    runCatching { TetrominoType.valueOf(qArr.optString(i)) }.getOrNull()?.let {
                        nextQueue.addLast(it)
                    }
                }
            }
            while (nextQueue.size < 4) {
                nextQueue.addLast(drawFromBag())
            }

            val apObj = root.optJSONObject("activePiece")
            val restoredActive = apObj?.let { ap ->
                val type = runCatching { TetrominoType.valueOf(ap.optString("type")) }.getOrNull()
                    ?: return@let null
                ActivePiece(
                    type = type,
                    x = ap.optInt("x", 3),
                    y = ap.optInt("y", 0),
                    rotation = ap.optInt("rotation", 0),
                    bonusCellIndex = ap.optInt("bonusCellIndex", -1)
                )
            }
            if (restoredActive != null && !collides(restoredActive)) {
                activePiece = restoredActive
            } else {
                spawnNextPiece()
            }

            pendingLinesDelta = 0
            pendingQuadsDelta = 0
            pendingBlocksDelta = 0
            pendingPowerUpsDelta = 0
            pendingBossesDelta = 0
            pendingMaxCombo = 0

            lineFlashes.clear()
            particles.clear()
            shockwaves.clear()
            popups.clear()
            shakeIntensity = 0f
            fallAccumulator = -0.6f
            groundedLockTimer = 0f
            lockResetCount = 0
            status = GameStatus.PLAYING

            popups.add(
                FloatingPopup(
                    x = GameConstants.COLS * 0.5f,
                    y = 9f,
                    text = "REPRISE VAGUE $endlessWave",
                    color = theme.accentPrimary,
                    life = 1.2f,
                    maxLife = 1.2f
                )
            )
            true
        }.getOrDefault(false)
    }

    companion object {
        fun threeStarScoreTarget(meta: LevelMetadata): Int =
            meta.targetLines * 260 + meta.chapter * 120
    }
}
