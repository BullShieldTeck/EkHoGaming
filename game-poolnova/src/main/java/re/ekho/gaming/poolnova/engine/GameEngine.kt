package re.ekho.gaming.poolnova.engine

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val SUBSTEPS = 8
private const val BALL_RESTITUTION = 0.94f
private const val RAIL_RESTITUTION = 0.82f
private const val MIN_SHOT_SPEED = 4.2f
private const val MAX_SHOT_SPEED = 25.0f
private const val STOP_SPEED = 0.09f

class GameEngine(
    private val onSoundEvent: (GameSoundEvent) -> Unit = {},
    private val onHapticLight: () -> Unit = {},
    private val onHapticMedium: () -> Unit = {},
    private val onHapticHeavy: () -> Unit = {},
    private val onLevelVictory: (
        levelNumber: Int,
        starsEarned: Int,
        score: Int,
        shotsFired: Int,
        ballsPocketed: Int,
        eightBallsSunk: Int,
        cleanRack: Boolean,
        aiWin: Boolean,
        maxCombo: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        shotsFired: Int,
        ballsPocketed: Int,
        eightBallsSunk: Int,
        cleanRacks: Int,
        aiWins: Int,
        maxCombo: Int
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    private val onEndlessWaveCleared: (
        completedWave: Int,
        nextWave: Int,
        bonusScore: Int,
        wasBoss: Boolean
    ) -> Unit = { _, _, _, _ -> },
    private val onTwoPlayerMatchFinished: (
        winnerPlayer: Int,
        shotsFired: Int,
        ballsPocketed: Int,
        eightBallsSunk: Int
    ) -> Unit = { _, _, _, _ -> }
) {
    private val pockets: List<Pocket> = listOf(
        Pocket(0, 0.14f, 0.14f, POCKET_RADIUS),
        Pocket(1, TABLE_WIDTH - 0.14f, 0.14f, POCKET_RADIUS),
        Pocket(2, -0.05f, TABLE_HEIGHT * 0.5f, SIDE_POCKET_RADIUS),
        Pocket(3, TABLE_WIDTH + 0.05f, TABLE_HEIGHT * 0.5f, SIDE_POCKET_RADIUS),
        Pocket(4, 0.14f, TABLE_HEIGHT - 0.14f, POCKET_RADIUS),
        Pocket(5, TABLE_WIDTH - 0.14f, TABLE_HEIGHT - 0.14f, POCKET_RADIUS)
    )

    private var status: GameStatus = GameStatus.PLAYING
    private var isEndlessMode: Boolean = false
    private var endlessWave: Int = 1
    private var matchMode: MatchMode = MatchMode.PRECISION_SOLO
    private var levelMeta: LevelMetadata = LevelCatalog.get(1)

    private val balls = mutableListOf<PoolBall>()
    private var ballsMoving: Boolean = false
    private var activePlayer: Int = 1
    private var winnerPlayer: Int? = null
    private var isTableOpen: Boolean = true
    private var player1Color: BallColor? = null
    private var player2Color: BallColor? = null
    private var ballInHand: Boolean = false
    private var foulCommittedInRun: Boolean = false
    private var lastFoulMessage: String? = null

    private var aimAngleRad: Float = (-PI / 2.0).toFloat()
    private var shotPowerPreview: Float = 0f
    private var isAiming: Boolean = false

    private var score: Int = 0
    private var bestScore: Int = 0
    private var shotsRemaining: Int = 12
    private var shotsFiredRun: Int = 0
    private var ballsPocketedRun: Int = 0
    private var eightBallsSunkRun: Int = 0
    private var cleanRacksRun: Int = 0
    private var aiWinsRun: Int = 0
    private var comboStreak: Int = 0
    private var maxComboRun: Int = 0
    private var starsEarned: Int = 0

    private var bannerText: String? = null
    private var bannerTimer: Float = 0f
    private var screenShake: Float = 0f
    private val pocketAnimations = mutableListOf<PocketAnimationFx>()
    private val particles = mutableListOf<PopParticle>()
    private val floatingTexts = mutableListOf<FloatingScoreText>()
    private var waveClearSummary: WaveClearSummary? = null

    // Per-shot tracking
    private var firstHitColor: BallColor? = null
    private val pocketedThisShot = mutableListOf<PoolBall>()
    private var cueScratchedThisShot: Boolean = false
    private var wallBounceCooldown: Float = 0f
    private var ballHitSoundCooldown: Float = 0f
    private var aiThinkTimer: Float = 0f
    private var rng: Random = Random(1337)

    // Incremental deltas flushed to Repository
    private var deltaShotsFired: Int = 0
    private var deltaBallsPocketed: Int = 0
    private var deltaEightBallsSunk: Int = 0
    private var deltaCleanRacks: Int = 0
    private var deltaAiWins: Int = 0
    private var deltaTwoPlayerMatches: Int = 0
    private var deltaBossesDefeated: Int = 0
    private var deltaMaxCombo: Int = 0

    fun startCampaignLevel(levelNumber: Int, bestLevelScore: Int) {
        val meta = LevelCatalog.get(levelNumber)
        isEndlessMode = false
        endlessWave = 1
        levelMeta = meta
        matchMode = meta.matchMode
        bestScore = bestLevelScore
        rng = Random(levelNumber * 7919 + 42)
        resetMatchState(resetScore = true)
        setupRack(meta)
        showBanner(
            if (meta.isBoss) "BOSS : ${meta.bossName}" else "Niv. ${meta.number} • ${meta.title}",
            duration = 2.0f
        )
    }

    fun startEndlessRun(bestEndlessScore: Int) {
        isEndlessMode = true
        endlessWave = 1
        levelMeta = LevelCatalog.endlessWaveLevel(1)
        matchMode = MatchMode.VS_AI
        bestScore = bestEndlessScore
        rng = Random(System.nanoTime())
        resetMatchState(resetScore = true)
        setupRack(levelMeta)
        showBanner("Table 1 • ${levelMeta.waveArchetype.title}", duration = 2.0f)
    }

    fun startLocalTwoPlayerMatch() {
        isEndlessMode = false
        endlessWave = 1
        levelMeta = LevelCatalog.localTwoPlayerLevel()
        matchMode = MatchMode.LOCAL_2P
        bestScore = 0
        rng = Random(System.nanoTime())
        resetMatchState(resetScore = true)
        setupRack(levelMeta)
        showBanner("Duel J1 vs J2 • Casse ouverte", duration = 2.0f)
    }

    private fun resetMatchState(resetScore: Boolean) {
        status = GameStatus.PLAYING
        ballsMoving = false
        activePlayer = 1
        winnerPlayer = null
        ballInHand = false
        foulCommittedInRun = false
        lastFoulMessage = null
        aimAngleRad = (-PI / 2.0).toFloat()
        shotPowerPreview = 0f
        isAiming = false
        if (resetScore) {
            score = 0
            shotsFiredRun = 0
            ballsPocketedRun = 0
            eightBallsSunkRun = 0
            cleanRacksRun = 0
            aiWinsRun = 0
            comboStreak = 0
            maxComboRun = 0
            starsEarned = 0
        } else {
            comboStreak = 0
        }
        shotsRemaining = levelMeta.shotLimit
        firstHitColor = null
        pocketedThisShot.clear()
        cueScratchedThisShot = false
        aiThinkTimer = 0f
        waveClearSummary = null
        pocketAnimations.clear()
        particles.clear()
        floatingTexts.clear()
        screenShake = 0f
    }

    private fun setupRack(meta: LevelMetadata) {
        balls.clear()
        val cueX = TABLE_WIDTH * 0.5f
        val cueY = TABLE_HEIGHT * 0.76f
        balls.add(PoolBall(id = 0, color = BallColor.CUE, number = 0, x = cueX, y = cueY))

        if (meta.matchMode == MatchMode.PRECISION_SOLO) {
            isTableOpen = false
            player1Color = BallColor.YELLOW
            player2Color = BallColor.RED
            setupPrecisionRack(meta)
        } else {
            isTableOpen = true
            player1Color = null
            player2Color = null
            setupTriangleRack(meta.ballsPerSide)
        }
    }

    private fun setupTriangleRack(ballsPerSide: Int) {
        val spacing = BALL_RADIUS * 2.04f
        val rowDy = spacing * 0.8660254f
        val apexX = TABLE_WIDTH * 0.5f
        val apexY = TABLE_HEIGHT * 0.34f

        if (ballsPerSide >= 7) {
            // Standard 15-ball 8-pool rack (7 Yellows, 7 Reds, 1 Black #8 in center)
            // Rows go upward from apexY
            val colorSlots = mutableListOf<BallColor>()
            // 15 slots: row 0 (1), row 1 (2), row 2 (3, middle=8), row 3 (4), row 4 (5, corners opp)
            val pattern = listOf(
                BallColor.YELLOW,                                                      // r0
                BallColor.RED, BallColor.YELLOW,                                       // r1
                BallColor.YELLOW, BallColor.EIGHT, BallColor.RED,                      // r2 (8 in center)
                BallColor.RED, BallColor.YELLOW, BallColor.RED, BallColor.YELLOW,      // r3
                BallColor.YELLOW, BallColor.RED, BallColor.YELLOW, BallColor.RED, BallColor.RED // r4
            )
            colorSlots.addAll(pattern)
            var idx = 0
            var yellowNum = 1
            var redNum = 9
            for (r in 0..4) {
                val count = r + 1
                val cy = apexY - r * rowDy
                val startX = apexX - (count - 1) * spacing * 0.5f
                for (c in 0 until count) {
                    val color = colorSlots[idx++]
                    val number = when (color) {
                        BallColor.YELLOW -> yellowNum++
                        BallColor.RED -> redNum++
                        BallColor.EIGHT -> 8
                        BallColor.CUE -> 0
                    }
                    balls.add(
                        PoolBall(
                            id = idx,
                            color = color,
                            number = number,
                            x = startX + c * spacing,
                            y = cy
                        )
                    )
                }
            }
        } else {
            // Compact rack for early waves / quicker duels
            val totalObjectBalls = ballsPerSide * 2 + 1
            val coords = mutableListOf<Pair<Float, Float>>()
            var row = 0
            while (coords.size < totalObjectBalls) {
                val count = row + 1
                val cy = apexY - row * rowDy
                val startX = apexX - (count - 1) * spacing * 0.5f
                for (c in 0 until count) {
                    if (coords.size < totalObjectBalls) {
                        coords.add((startX + c * spacing) to cy)
                    }
                }
                row++
            }
            val colors = mutableListOf<BallColor>()
            for (i in 0 until ballsPerSide) {
                colors.add(BallColor.YELLOW)
                colors.add(BallColor.RED)
            }
            val eightIndex = (colors.size / 2).coerceAtLeast(1)
            colors.add(eightIndex, BallColor.EIGHT)

            var yellowNum = 1
            var redNum = 9
            coords.forEachIndexed { idx, (bx, by) ->
                val color = colors[idx]
                val number = when (color) {
                    BallColor.YELLOW -> yellowNum++
                    BallColor.RED -> redNum++
                    BallColor.EIGHT -> 8
                    BallColor.CUE -> 0
                }
                balls.add(PoolBall(id = idx + 1, color = color, number = number, x = bx, y = by))
            }
        }
    }

    private fun setupPrecisionRack(meta: LevelMetadata) {
        val yellowCount = meta.ballsPerSide.coerceIn(2, 7)
        val redCount = meta.blockerReds.coerceIn(0, 6)
        val placed = mutableListOf<Pair<Float, Float>>()
        placed.add(TABLE_WIDTH * 0.5f to TABLE_HEIGHT * 0.76f) // Keep cue ball area clear

        fun placeSafe(preferredX: Float, preferredY: Float): Pair<Float, Float> {
            var candX = preferredX.coerceIn(BALL_RADIUS * 2.4f, TABLE_WIDTH - BALL_RADIUS * 2.4f)
            var candY = preferredY.coerceIn(BALL_RADIUS * 2.4f, TABLE_HEIGHT * 0.62f)
            var tries = 0
            while (tries < 60) {
                val ok = placed.all { (px, py) -> hypot(candX - px, candY - py) >= BALL_RADIUS * 2.4f }
                if (ok) {
                    placed.add(candX to candY)
                    return candX to candY
                }
                candX = BALL_RADIUS * 2.5f + rng.nextFloat() * (TABLE_WIDTH - BALL_RADIUS * 5.0f)
                candY = BALL_RADIUS * 2.5f + rng.nextFloat() * (TABLE_HEIGHT * 0.58f - BALL_RADIUS * 2.5f)
                tries++
            }
            placed.add(candX to candY)
            return candX to candY
        }

        // Place yellows in inviting tactical lanes
        var nextId = 1
        for (i in 0 until yellowCount) {
            val laneX = when (i % 3) {
                0 -> 1.8f + rng.nextFloat() * 1.4f
                1 -> TABLE_WIDTH - 1.8f - rng.nextFloat() * 1.4f
                else -> 3.8f + rng.nextFloat() * 2.4f
            }
            val laneY = 1.6f + (i / 3f) * 2.4f + rng.nextFloat() * 1.4f
            val (bx, by) = placeSafe(laneX, laneY)
            balls.add(PoolBall(id = nextId++, color = BallColor.YELLOW, number = i + 1, x = bx, y = by))
        }

        // Place 8-ball near center-top
        val (eX, eY) = placeSafe(TABLE_WIDTH * 0.5f, TABLE_HEIGHT * 0.24f)
        balls.add(PoolBall(id = nextId++, color = BallColor.EIGHT, number = 8, x = eX, y = eY))

        // Place red blockers
        for (i in 0 until redCount) {
            val rx = 2.0f + rng.nextFloat() * (TABLE_WIDTH - 4.0f)
            val ry = 2.0f + rng.nextFloat() * (TABLE_HEIGHT * 0.45f)
            val (bx, by) = placeSafe(rx, ry)
            balls.add(PoolBall(id = nextId++, color = BallColor.RED, number = 9 + i, x = bx, y = by))
        }
    }

    fun clearBallsForTest() {
        balls.clear()
        ballsMoving = false
        firstHitColor = null
        pocketedThisShot.clear()
        cueScratchedThisShot = false
    }

    fun addBallForTest(ball: PoolBall) {
        balls.add(ball)
    }

    fun setTableStateForTest(
        isOpen: Boolean = isTableOpen,
        p1Color: BallColor? = player1Color,
        p2Color: BallColor? = player2Color,
        active: Int = activePlayer,
        inHand: Boolean = ballInHand
    ) {
        isTableOpen = isOpen
        player1Color = p1Color
        player2Color = p2Color
        activePlayer = active
        ballInHand = inHand
    }

    fun updateAim(angleRad: Float, aiming: Boolean, powerPreview: Float = shotPowerPreview) {
        if (status != GameStatus.PLAYING || ballsMoving || isAiTurnNow()) return
        aimAngleRad = angleRad
        isAiming = aiming
        shotPowerPreview = powerPreview.coerceIn(0f, 1f)
    }

    fun clearAim() {
        isAiming = false
        shotPowerPreview = 0f
    }

    fun setCueBallPosition(x: Float, y: Float): Boolean {
        if (status != GameStatus.PLAYING || ballsMoving || !ballInHand || isAiTurnNow()) return false
        val cueIdx = balls.indexOfFirst { it.color == BallColor.CUE }
        if (cueIdx < 0) return false
        val clampedX = x.coerceIn(BALL_RADIUS + 0.05f, TABLE_WIDTH - BALL_RADIUS - 0.05f)
        val clampedY = y.coerceIn(BALL_RADIUS + 0.05f, TABLE_HEIGHT - BALL_RADIUS - 0.05f)
        val overlaps = balls.any { b ->
            b.color != BallColor.CUE && !b.pocketed && hypot(b.x - clampedX, b.y - clampedY) < BALL_RADIUS * 2.05f
        }
        if (overlaps) return false
        balls[cueIdx] = balls[cueIdx].copy(x = clampedX, y = clampedY, vx = 0f, vy = 0f, pocketed = false)
        return true
    }

    fun shoot(angleRad: Float, power: Float): Boolean {
        if (status != GameStatus.PLAYING || ballsMoving || isAiTurnNow()) return false
        if (power < MIN_SHOT_POWER) {
            clearAim()
            return false
        }
        return executeShot(angleRad, power.coerceIn(MIN_SHOT_POWER, 1f), isAi = false)
    }

    private fun executeShot(angleRad: Float, power: Float, isAi: Boolean): Boolean {
        val cueIdx = balls.indexOfFirst { it.color == BallColor.CUE && !it.pocketed }
        if (cueIdx < 0) return false

        val clampedPower = power.coerceIn(MIN_SHOT_POWER, 1f)
        val normPower = (clampedPower - MIN_SHOT_POWER) / (1f - MIN_SHOT_POWER)
        val speed = MIN_SHOT_SPEED + normPower * (MAX_SHOT_SPEED - MIN_SHOT_SPEED)

        val cue = balls[cueIdx]
        balls[cueIdx] = cue.copy(
            vx = cos(angleRad) * speed,
            vy = sin(angleRad) * speed
        )
        aimAngleRad = angleRad
        isAiming = false
        shotPowerPreview = 0f
        ballInHand = false
        ballsMoving = true
        firstHitColor = null
        pocketedThisShot.clear()
        cueScratchedThisShot = false
        lastFoulMessage = null

        if (!isAi) {
            shotsFiredRun++
            deltaShotsFired++
            if (matchMode == MatchMode.PRECISION_SOLO) {
                shotsRemaining = (shotsRemaining - 1).coerceAtLeast(0)
            }
        }
        onSoundEvent(GameSoundEvent.CueHit(clampedPower))
        onHapticLight()
        return true
    }

    fun computeAimGuide(angleRad: Float): AimGuide? {
        val cue = balls.firstOrNull { it.color == BallColor.CUE && !it.pocketed } ?: return null
        val dx = cos(angleRad)
        val dy = sin(angleRad)

        // Earliest rail hit for cue ball center
        var bestT = Float.POSITIVE_INFINITY
        var hitWallNormalX = 0f
        var hitWallNormalY = 0f

        if (dx < -1e-5f) {
            val t = (BALL_RADIUS - cue.x) / dx
            if (t > 0f && t < bestT) {
                bestT = t; hitWallNormalX = 1f; hitWallNormalY = 0f
            }
        } else if (dx > 1e-5f) {
            val t = (TABLE_WIDTH - BALL_RADIUS - cue.x) / dx
            if (t > 0f && t < bestT) {
                bestT = t; hitWallNormalX = -1f; hitWallNormalY = 0f
            }
        }
        if (dy < -1e-5f) {
            val t = (BALL_RADIUS - cue.y) / dy
            if (t > 0f && t < bestT) {
                bestT = t; hitWallNormalX = 0f; hitWallNormalY = 1f
            }
        } else if (dy > 1e-5f) {
            val t = (TABLE_HEIGHT - BALL_RADIUS - cue.y) / dy
            if (t > 0f && t < bestT) {
                bestT = t; hitWallNormalX = 0f; hitWallNormalY = -1f
            }
        }

        // Earliest object ball collision
        val collisionDist = BALL_RADIUS * 2f
        val r2 = collisionDist * collisionDist
        var hitBall: PoolBall? = null
        for (b in balls) {
            if (b.color == BallColor.CUE || b.pocketed) continue
            val ocX = cue.x - b.x
            val ocY = cue.y - b.y
            val bProj = ocX * dx + ocY * dy
            val c = ocX * ocX + ocY * ocY - r2
            val disc = bProj * bProj - c
            if (disc >= 0f) {
                val t = -bProj - sqrt(disc)
                if (t > 0f && t < bestT) {
                    bestT = t
                    hitBall = b
                }
            }
        }

        if (!bestT.isFinite()) return null
        val hitX = cue.x + dx * bestT
        val hitY = cue.y + dy * bestT

        return if (hitBall != null) {
            val nx = hitBall.x - hitX
            val ny = hitBall.y - hitY
            val nLen = hypot(nx, ny).coerceAtLeast(1e-4f)
            val ux = nx / nLen
            val uy = ny / nLen
            AimGuide(
                startX = cue.x,
                startY = cue.y,
                hitX = hitX,
                hitY = hitY,
                hitBallId = hitBall.id,
                targetLineEndX = hitBall.x + ux * 3.2f,
                targetLineEndY = hitBall.y + uy * 3.2f,
                bounceEndX = null,
                bounceEndY = null
            )
        } else {
            val rdx = if (hitWallNormalX != 0f) -dx else dx
            val rdy = if (hitWallNormalY != 0f) -dy else dy
            AimGuide(
                startX = cue.x,
                startY = cue.y,
                hitX = hitX,
                hitY = hitY,
                hitBallId = null,
                targetLineEndX = null,
                targetLineEndY = null,
                bounceEndX = hitX + rdx * 2.4f,
                bounceEndY = hitY + rdy * 2.4f
            )
        }
    }

    fun stepVisuals(dt: Float) {
        val safeDt = dt.coerceIn(0.001f, 0.05f)
        if (bannerTimer > 0f) {
            bannerTimer = (bannerTimer - safeDt).coerceAtLeast(0f)
            if (bannerTimer == 0f) bannerText = null
        }
        if (screenShake > 0f) {
            screenShake = (screenShake - safeDt * 3.2f).coerceAtLeast(0f)
        }
        if (wallBounceCooldown > 0f) wallBounceCooldown = (wallBounceCooldown - safeDt).coerceAtLeast(0f)
        if (ballHitSoundCooldown > 0f) ballHitSoundCooldown = (ballHitSoundCooldown - safeDt).coerceAtLeast(0f)

        updateEffects(safeDt)

        if (status != GameStatus.PLAYING) return

        if (ballsMoving) {
            stepPhysics(safeDt)
        } else if (isAiTurnNow()) {
            aiThinkTimer -= safeDt
            if (aiThinkTimer <= 0f) {
                performAiShot()
            }
        }
    }

    private fun updateEffects(dt: Float) {
        val pIt = particles.listIterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            val nl = p.life - dt
            if (nl <= 0f) {
                pIt.remove()
            } else {
                pIt.set(p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = nl))
            }
        }
        val aIt = pocketAnimations.listIterator()
        while (aIt.hasNext()) {
            val a = aIt.next()
            val nl = a.life - dt
            if (nl <= 0f) aIt.remove()
            else aIt.set(a.copy(life = nl))
        }
        val fIt = floatingTexts.listIterator()
        while (fIt.hasNext()) {
            val f = fIt.next()
            val nl = f.life - dt
            if (nl <= 0f) fIt.remove()
            else fIt.set(f.copy(y = f.y - dt * 1.1f, life = nl))
        }
    }

    private fun stepPhysics(dt: Float) {
        val subDt = dt / SUBSTEPS
        val minDist = BALL_RADIUS * 2f
        val minDistSq = minDist * minDist

        repeat(SUBSTEPS) {
            // 1. Integrate positions
            for (i in balls.indices) {
                val b = balls[i]
                if (b.pocketed) continue
                if (b.vx == 0f && b.vy == 0f) continue
                balls[i] = b.copy(x = b.x + b.vx * subDt, y = b.y + b.vy * subDt)
            }

            // 2. Check pocket captures
            for (i in balls.indices) {
                val b = balls[i]
                if (b.pocketed) continue
                val hitPocket = pockets.firstOrNull { p ->
                    hypot(b.x - p.x, b.y - p.y) < p.radius * 0.90f
                }
                if (hitPocket != null) {
                    balls[i] = b.copy(x = hitPocket.x, y = hitPocket.y, vx = 0f, vy = 0f, pocketed = true)
                    onBallPocketed(balls[i], hitPocket)
                }
            }

            // 3. Rail collisions (skip if ball is entering a pocket mouth)
            for (i in balls.indices) {
                val b = balls[i]
                if (b.pocketed) continue
                val inPocketMouth = pockets.any { p ->
                    hypot(b.x - p.x, b.y - p.y) < p.radius * 1.22f
                }
                if (inPocketMouth) continue

                var nx = b.x
                var ny = b.y
                var nvx = b.vx
                var nvy = b.vy
                var bounced = false

                if (nx < BALL_RADIUS) {
                    nx = BALL_RADIUS
                    if (nvx < 0f) {
                        nvx = -nvx * RAIL_RESTITUTION
                        bounced = true
                    }
                } else if (nx > TABLE_WIDTH - BALL_RADIUS) {
                    nx = TABLE_WIDTH - BALL_RADIUS
                    if (nvx > 0f) {
                        nvx = -nvx * RAIL_RESTITUTION
                        bounced = true
                    }
                }
                if (ny < BALL_RADIUS) {
                    ny = BALL_RADIUS
                    if (nvy < 0f) {
                        nvy = -nvy * RAIL_RESTITUTION
                        bounced = true
                    }
                } else if (ny > TABLE_HEIGHT - BALL_RADIUS) {
                    ny = TABLE_HEIGHT - BALL_RADIUS
                    if (nvy > 0f) {
                        nvy = -nvy * RAIL_RESTITUTION
                        bounced = true
                    }
                }

                if (bounced) {
                    balls[i] = b.copy(x = nx, y = ny, vx = nvx, vy = nvy)
                    if (wallBounceCooldown <= 0f) {
                        wallBounceCooldown = 0.055f
                        onSoundEvent(GameSoundEvent.WallBounce)
                    }
                }
            }

            // 4. Ball-ball elastic collisions
            for (i in 0 until balls.size) {
                val b1 = balls[i]
                if (b1.pocketed) continue
                for (j in (i + 1) until balls.size) {
                    val b2 = balls[j]
                    if (b2.pocketed) continue
                    val dx = b2.x - b1.x
                    val dy = b2.y - b1.y
                    val distSq = dx * dx + dy * dy
                    if (distSq < minDistSq) {
                        val dist = sqrt(distSq).coerceAtLeast(1e-4f)
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = 0.5f * (minDist - dist)

                        var x1 = b1.x - nx * overlap
                        var y1 = b1.y - ny * overlap
                        var x2 = b2.x + nx * overlap
                        var y2 = b2.y + ny * overlap
                        var vx1 = b1.vx
                        var vy1 = b1.vy
                        var vx2 = b2.vx
                        var vy2 = b2.vy

                        val rvx = vx1 - vx2
                        val rvy = vy1 - vy2
                        val vn = rvx * nx + rvy * ny
                        if (vn > 0f) {
                            val impulse = 0.5f * (1f + BALL_RESTITUTION) * vn
                            vx1 -= impulse * nx
                            vy1 -= impulse * ny
                            vx2 += impulse * nx
                            vy2 += impulse * ny

                            if (firstHitColor == null && (b1.color == BallColor.CUE || b2.color == BallColor.CUE)) {
                                firstHitColor = if (b1.color == BallColor.CUE) b2.color else b1.color
                            }
                            if (ballHitSoundCooldown <= 0f && vn > 0.35f) {
                                ballHitSoundCooldown = 0.045f
                                onSoundEvent(GameSoundEvent.BallCollide((vn / 18f).coerceIn(0.15f, 1f)))
                            }
                        }
                        balls[i] = balls[i].copy(x = x1, y = y1, vx = vx1, vy = vy1)
                        balls[j] = balls[j].copy(x = x2, y = y2, vx = vx2, vy = vy2)
                    }
                }
            }

            // 5. Rolling friction & crisp stop
            val damp = exp(-1.18f * subDt)
            for (i in balls.indices) {
                val b = balls[i]
                if (b.pocketed) continue
                var vx = b.vx * damp
                var vy = b.vy * damp
                val speed = hypot(vx, vy)
                if (speed < STOP_SPEED) {
                    vx = 0f
                    vy = 0f
                } else if (speed < 4.0f) {
                    val newSpeed = (speed - 0.85f * subDt).coerceAtLeast(0f)
                    if (newSpeed < STOP_SPEED) {
                        vx = 0f
                        vy = 0f
                    } else {
                        val scale = newSpeed / speed
                        vx *= scale
                        vy *= scale
                    }
                }
                balls[i] = b.copy(vx = vx, vy = vy)
            }
        }

        val anyMoving = balls.any { !it.pocketed && (it.vx != 0f || it.vy != 0f) }
        if (!anyMoving) {
            ballsMoving = false
            evaluateShotEnd()
        }
    }

    private fun onBallPocketed(ball: PoolBall, pocket: Pocket) {
        if (ball.color == BallColor.CUE) {
            cueScratchedThisShot = true
        } else {
            pocketedThisShot.add(ball)
        }
        pocketAnimations.add(
            PocketAnimationFx(
                x = pocket.x,
                y = pocket.y,
                color = ball.color,
                number = ball.number,
                life = 0.45f,
                maxLife = 0.45f
            )
        )
        repeat(10) { idx ->
            val a = (idx / 10f) * (2f * PI.toFloat())
            val spd = 1.4f + rng.nextFloat() * 2.2f
            particles.add(
                PopParticle(
                    x = pocket.x,
                    y = pocket.y,
                    vx = cos(a) * spd,
                    vy = sin(a) * spd,
                    color = ball.color,
                    life = 0.42f,
                    maxLife = 0.42f,
                    radius = 0.14f
                )
            )
        }
        onSoundEvent(GameSoundEvent.Pocket)
        onHapticMedium()
    }

    private fun currentTargetColorFor(player: Int): BallColor? =
        if (player == 1) player1Color else player2Color

    private fun remainingCountForColor(color: BallColor): Int =
        balls.count { !it.pocketed && it.color == color }

    private fun evaluateShotEnd() {
        val currentPlayer = activePlayer
        val otherPlayer = if (currentPlayer == 1) 2 else 1
        val currentColorBeforeShot = currentTargetColorFor(currentPlayer)
        val remainingOwnedBeforeShot = if (currentColorBeforeShot != null) {
            // Note: balls pocketed during this shot are already marked pocketed=true, so add them back to know pre-shot count!
            remainingCountForColor(currentColorBeforeShot) + pocketedThisShot.count { it.color == currentColorBeforeShot }
        } else {
            -1 // Open table
        }

        val eightPocketed = pocketedThisShot.any { it.color == BallColor.EIGHT }

        // Determine foul
        val wrongFirstHit = when {
            firstHitColor == null -> true
            isTableOpen -> firstHitColor == BallColor.EIGHT
            currentColorBeforeShot != null -> {
                if (remainingOwnedBeforeShot > 0) firstHitColor != currentColorBeforeShot
                else firstHitColor != BallColor.EIGHT
            }
            else -> false
        }
        val foul = cueScratchedThisShot || wrongFirstHit

        if (foul && currentPlayer == 1) {
            foulCommittedInRun = true
        }

        // Restore cue ball if scratched (or ensure it exists on table)
        if (cueScratchedThisShot) {
            respawnCueBallSafe()
        }

        // 1. Check 8-ball pocketed!
        if (eightPocketed) {
            val legalEightWin = !foul && !isTableOpen && remainingOwnedBeforeShot == 0
            if (legalEightWin) {
                eightBallsSunkRun++
                deltaEightBallsSunk++
                handleRackWonBy(winner = currentPlayer)
            } else {
                // Early or foul 8-ball pot -> current player loses!
                handleRackLostBy(loser = currentPlayer, reason = "Boule noire n°8 empochée prématurément !")
            }
            return
        }

        // 2. Check color assignment on open table (if no foul and Yellow/Red pocketed)
        var assignedNewColor: BallColor? = null
        if (!foul && isTableOpen) {
            val firstColoured = pocketedThisShot.firstOrNull { it.color == BallColor.YELLOW || it.color == BallColor.RED }
            if (firstColoured != null) {
                isTableOpen = false
                if (currentPlayer == 1) {
                    player1Color = firstColoured.color
                    player2Color = if (firstColoured.color == BallColor.YELLOW) BallColor.RED else BallColor.YELLOW
                } else {
                    player2Color = firstColoured.color
                    player1Color = if (firstColoured.color == BallColor.YELLOW) BallColor.RED else BallColor.YELLOW
                }
                assignedNewColor = firstColoured.color
                val label = if (firstColoured.color == BallColor.YELLOW) "Jaunes" else "Rouges"
                showBanner(
                    if (currentPlayer == 1) "Vous jouez les $label !" else "Adversaire : $label",
                    duration = 2.0f
                )
            }
        }

        // 3. Score & stats for P1 pots
        val activeColorAfter = currentTargetColorFor(currentPlayer)
        val validPotCount = if (!foul) {
            pocketedThisShot.count { it.color == activeColorAfter || (assignedNewColor != null && it.color == assignedNewColor) }
        } else 0

        if (currentPlayer == 1 && !foul) {
            val p1Pots = pocketedThisShot.count {
                it.color == player1Color || (assignedNewColor != null && it.color == assignedNewColor)
            }
            if (p1Pots > 0) {
                ballsPocketedRun += p1Pots
                deltaBallsPocketed += p1Pots
                comboStreak += p1Pots
                if (comboStreak > maxComboRun) maxComboRun = comboStreak
                if (comboStreak > deltaMaxCombo) deltaMaxCombo = comboStreak
                val pts = ((p1Pots * 150 + comboStreak * 45) * levelMeta.scoreMultiplier).toInt()
                score += pts
                floatingTexts.add(
                    FloatingScoreText(
                        x = TABLE_WIDTH * 0.5f,
                        y = TABLE_HEIGHT * 0.45f,
                        text = "+$pts" + if (comboStreak >= 2) " (x$comboStreak)" else "",
                        isGold = comboStreak >= 2,
                        life = 1.0f,
                        maxLife = 1.0f
                    )
                )
            } else {
                comboStreak = 0
            }
        } else if (foul && currentPlayer == 1) {
            comboStreak = 0
        }

        // Check precision solo victory if 8-ball wasn't the last? (8-ball IS always required; handled in 1. above)
        // Check precision solo out-of-shots!
        if (matchMode == MatchMode.PRECISION_SOLO && shotsRemaining <= 0) {
            handleRackLostBy(loser = 1, reason = "Plus de coups disponibles !")
            return
        }

        // 4. Foul handling & Turn switching
        if (foul) {
            ballInHand = true
            lastFoulMessage = when {
                cueScratchedThisShot -> "Faute : bille blanche empochée ! Bille en main."
                firstHitColor == null -> "Faute : aucune bille touchée ! Bille en main."
                else -> "Faute : mauvaise bille touchée ! Bille en main."
            }
            showBanner(lastFoulMessage!!, duration = 2.4f)
            onSoundEvent(GameSoundEvent.Foul)
            screenShake = 0.45f

            if (matchMode != MatchMode.PRECISION_SOLO) {
                activePlayer = otherPlayer
                if (isAiTurnNow()) {
                    aiThinkTimer = 0.70f
                }
            }
        } else if (validPotCount > 0) {
            // Active player keeps turn!
            if (isAiTurnNow()) {
                aiThinkTimer = 0.65f
            }
        } else {
            // Clean miss or only opponent ball pocketed -> switch turn in VS_AI / LOCAL_2P
            if (matchMode != MatchMode.PRECISION_SOLO) {
                activePlayer = otherPlayer
                showBanner(
                    when {
                        matchMode == MatchMode.LOCAL_2P -> "Au tour du Joueur $activePlayer"
                        activePlayer == 2 -> "Tour de l'adversaire"
                        else -> "À votre tour !"
                    },
                    duration = 1.4f
                )
                if (isAiTurnNow()) {
                    aiThinkTimer = 0.70f
                }
            }
        }
    }

    private fun respawnCueBallSafe() {
        val cueIdx = balls.indexOfFirst { it.color == BallColor.CUE }
        if (cueIdx < 0) return
        val candidates = listOf(
            TABLE_WIDTH * 0.5f to TABLE_HEIGHT * 0.76f,
            TABLE_WIDTH * 0.3f to TABLE_HEIGHT * 0.76f,
            TABLE_WIDTH * 0.7f to TABLE_HEIGHT * 0.76f,
            TABLE_WIDTH * 0.5f to TABLE_HEIGHT * 0.50f,
            TABLE_WIDTH * 0.25f to TABLE_HEIGHT * 0.50f,
            TABLE_WIDTH * 0.75f to TABLE_HEIGHT * 0.50f
        )
        var chosen = candidates.first()
        for (c in candidates) {
            val clear = balls.all { b ->
                b.color == BallColor.CUE || b.pocketed || hypot(b.x - c.first, b.y - c.second) >= BALL_RADIUS * 2.15f
            }
            if (clear) {
                chosen = c
                break
            }
        }
        balls[cueIdx] = balls[cueIdx].copy(
            x = chosen.first,
            y = chosen.second,
            vx = 0f,
            vy = 0f,
            pocketed = false
        )
    }

    private fun handleRackWonBy(winner: Int) {
        winnerPlayer = winner
        if (matchMode == MatchMode.LOCAL_2P) {
            status = GameStatus.VICTORY
            deltaTwoPlayerMatches++
            showBanner("JOUEUR $winner REMPORTE LA MANCHE !", duration = 3.0f)
            onSoundEvent(GameSoundEvent.Victory)
            onHapticHeavy()
            onTwoPlayerMatchFinished(winner, shotsFiredRun, ballsPocketedRun, eightBallsSunkRun)
            return
        }

        if (winner == 2) {
            // AI won the rack -> Game Over for player!
            handleRackLostBy(loser = 1, reason = if (levelMeta.isBoss) "${levelMeta.bossName} a empoché la n°8 !" else "L'adversaire a empoché la n°8 !")
            return
        }

        // Player 1 won!
        val isClean = !foulCommittedInRun
        if (isClean) {
            cleanRacksRun++
            deltaCleanRacks++
        }
        if (matchMode == MatchMode.VS_AI) {
            aiWinsRun++
            deltaAiWins++
        }

        val bonus = (450 + shotsRemaining * 35 + if (isClean) 250 else 0)
        score += (bonus * levelMeta.scoreMultiplier).toInt()
        if (score > bestScore) bestScore = score

        if (isEndlessMode) {
            val completedWave = endlessWave
            val nextWave = completedWave + 1
            val waveBonus = (500 + completedWave * 120)
            score += waveBonus
            if (score > bestScore) bestScore = score
            if (levelMeta.isBoss) {
                deltaBossesDefeated++
            }
            val nextMeta = LevelCatalog.endlessWaveLevel(nextWave)
            waveClearSummary = WaveClearSummary(
                completedWave = completedWave,
                nextWave = nextWave,
                bonusScore = waveBonus,
                rewardText = if (levelMeta.isBoss) "Champion Boss vaincu !" else "Table $completedWave nettoyée !",
                wasBoss = levelMeta.isBoss,
                bossName = levelMeta.bossName,
                nextWaveTitle = nextMeta.title,
                nextWaveRule = nextMeta.waveArchetype.ruleText,
                nextIsBoss = nextMeta.isBoss
            )
            status = GameStatus.WAVE_CLEAR
            onSoundEvent(GameSoundEvent.Victory)
            onHapticHeavy()
            onEndlessWaveCleared(completedWave, nextWave, waveBonus, levelMeta.isBoss)
        } else {
            starsEarned = when {
                score >= levelMeta.target3Stars -> 3
                score >= levelMeta.target2Stars -> 2
                else -> 1
            }
            if (levelMeta.isBoss) {
                deltaBossesDefeated++
            }
            status = GameStatus.VICTORY
            onSoundEvent(GameSoundEvent.Victory)
            onHapticHeavy()
            onLevelVictory(
                levelMeta.number,
                starsEarned,
                score,
                shotsFiredRun,
                ballsPocketedRun,
                eightBallsSunkRun,
                isClean,
                matchMode == MatchMode.VS_AI,
                maxComboRun.coerceAtLeast(1),
                levelMeta.isBoss
            )
        }
    }

    private fun handleRackLostBy(loser: Int, reason: String) {
        if (matchMode == MatchMode.LOCAL_2P) {
            val winner = if (loser == 1) 2 else 1
            winnerPlayer = winner
            status = GameStatus.VICTORY
            deltaTwoPlayerMatches++
            showBanner("Faute sur la n°8 ! Joueur $winner gagne !", duration = 3.0f)
            onSoundEvent(GameSoundEvent.Victory)
            onHapticHeavy()
            onTwoPlayerMatchFinished(winner, shotsFiredRun, ballsPocketedRun, eightBallsSunkRun)
            return
        }

        if (loser == 2) {
            // AI fouled on 8-ball -> Player 1 wins!
            handleRackWonBy(winner = 1)
            return
        }

        // Player 1 lost!
        winnerPlayer = 2
        lastFoulMessage = reason
        status = GameStatus.GAME_OVER
        onSoundEvent(GameSoundEvent.GameOver)
        onHapticHeavy()
        if (isEndlessMode) {
            onEndlessGameOver(
                score,
                endlessWave,
                shotsFiredRun,
                ballsPocketedRun,
                eightBallsSunkRun,
                cleanRacksRun,
                aiWinsRun,
                maxComboRun
            )
        }
    }

    fun advanceEndlessWave(): Boolean {
        if (!isEndlessMode || status != GameStatus.WAVE_CLEAR) return false
        endlessWave += 1
        levelMeta = LevelCatalog.endlessWaveLevel(endlessWave)
        matchMode = MatchMode.VS_AI
        resetMatchState(resetScore = false)
        setupRack(levelMeta)
        showBanner(
            if (levelMeta.isBoss) "BOSS : ${levelMeta.bossName}" else "Table $endlessWave • ${levelMeta.waveArchetype.title}",
            duration = 2.0f
        )
        return true
    }

    private fun isAiTurnNow(): Boolean =
        matchMode == MatchMode.VS_AI && activePlayer == 2

    private fun performAiShot() {
        val targetColor = if (isTableOpen) {
            null
        } else {
            val myCol = player2Color ?: BallColor.RED
            if (remainingCountForColor(myCol) > 0) myCol else BallColor.EIGHT
        }

        val validTargets = balls.filter { b ->
            !b.pocketed && when {
                targetColor == null -> b.color == BallColor.YELLOW || b.color == BallColor.RED
                else -> b.color == targetColor
            }
        }
        if (validTargets.isEmpty()) return

        // If AI has ball-in-hand, place cue ball behind the best target ball aligned toward a pocket
        if (ballInHand) {
            placeAiCueBallInHand(validTargets)
        }

        val cue = balls.firstOrNull { it.color == BallColor.CUE && !it.pocketed } ?: return

        var bestScore = Float.NEGATIVE_INFINITY
        var bestAngle = atan2(validTargets.first().y - cue.y, validTargets.first().x - cue.x)
        var bestPower = 0.65f

        for (target in validTargets) {
            for (pocket in pockets) {
                val toPocketX = pocket.x - target.x
                val toPocketY = pocket.y - target.y
                val pocketDist = hypot(toPocketX, toPocketY)
                if (pocketDist < 0.2f) continue
                val ux = toPocketX / pocketDist
                val uy = toPocketY / pocketDist

                val ghostX = target.x - ux * (BALL_RADIUS * 2f)
                val ghostY = target.y - uy * (BALL_RADIUS * 2f)
                if (ghostX < BALL_RADIUS || ghostX > TABLE_WIDTH - BALL_RADIUS ||
                    ghostY < BALL_RADIUS || ghostY > TABLE_HEIGHT - BALL_RADIUS
                ) continue

                val toGhostX = ghostX - cue.x
                val toGhostY = ghostY - cue.y
                val cueDist = hypot(toGhostX, toGhostY)
                if (cueDist < 0.1f) continue
                val gUx = toGhostX / cueDist
                val gUy = toGhostY / cueDist

                val cutAlignment = gUx * ux + gUy * uy
                if (cutAlignment < 0.25f) continue // Too thin a cut

                val cueBlocked = isSegmentBlocked(cue.x, cue.y, ghostX, ghostY, ignoreIds = setOf(cue.id, target.id))
                val pocketBlocked = isSegmentBlocked(target.x, target.y, pocket.x, pocket.y, ignoreIds = setOf(cue.id, target.id))

                val shotQuality = cutAlignment * 10f -
                    (cueDist + pocketDist) * 0.22f -
                    (if (cueBlocked) 12f else 0f) -
                    (if (pocketBlocked) 15f else 0f)

                if (shotQuality > bestScore) {
                    bestScore = shotQuality
                    bestAngle = atan2(toGhostY, toGhostX)
                    bestPower = (0.45f + (cueDist + pocketDist) * 0.028f).coerceIn(0.45f, 0.92f)
                }
            }
        }

        // Fallback direct hit on nearest valid target if all pocket paths were blocked
        if (bestScore < -5f) {
            val nearest = validTargets.minByOrNull { hypot(it.x - cue.x, it.y - cue.y) }!!
            bestAngle = atan2(nearest.y - cue.y, nearest.x - cue.x)
            bestPower = 0.62f
        }

        val noise = (rng.nextFloat() * 2f - 1f) * levelMeta.aiDispersionRad
        executeShot(bestAngle + noise, bestPower, isAi = true)
    }

    private fun placeAiCueBallInHand(validTargets: List<PoolBall>) {
        val cueIdx = balls.indexOfFirst { it.color == BallColor.CUE }
        if (cueIdx < 0) return

        for (target in validTargets) {
            for (pocket in pockets) {
                val dx = pocket.x - target.x
                val dy = pocket.y - target.y
                val len = hypot(dx, dy).coerceAtLeast(0.1f)
                val ux = dx / len
                val uy = dy / len
                val candX = target.x - ux * 2.4f
                val candY = target.y - uy * 2.4f
                if (candX in (BALL_RADIUS + 0.1f)..(TABLE_WIDTH - BALL_RADIUS - 0.1f) &&
                    candY in (BALL_RADIUS + 0.1f)..(TABLE_HEIGHT - BALL_RADIUS - 0.1f)
                ) {
                    val clear = balls.all { b ->
                        b.color == BallColor.CUE || b.pocketed || hypot(b.x - candX, b.y - candY) >= BALL_RADIUS * 2.2f
                    }
                    if (clear) {
                        balls[cueIdx] = balls[cueIdx].copy(x = candX, y = candY, vx = 0f, vy = 0f, pocketed = false)
                        return
                    }
                }
            }
        }
        respawnCueBallSafe()
    }

    private fun isSegmentBlocked(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        ignoreIds: Set<Int>
    ): Boolean {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-4f) return false
        val clearance = BALL_RADIUS * 2.02f
        for (b in balls) {
            if (b.pocketed || b.id in ignoreIds) continue
            val t = (((b.x - x1) * dx + (b.y - y1) * dy) / lenSq).coerceIn(0f, 1f)
            val px = x1 + t * dx
            val py = y1 + t * dy
            if (hypot(b.x - px, b.y - py) < clearance) return true
        }
        return false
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

    fun drainIncrementalStats(): IncrementalStatsDelta {
        val delta = IncrementalStatsDelta(
            shotsFired = deltaShotsFired,
            ballsPocketed = deltaBallsPocketed,
            eightBallsSunk = deltaEightBallsSunk,
            cleanRacks = deltaCleanRacks,
            aiWins = deltaAiWins,
            twoPlayerMatches = deltaTwoPlayerMatches,
            maxCombo = deltaMaxCombo,
            bossesDefeated = deltaBossesDefeated
        )
        deltaShotsFired = 0
        deltaBallsPocketed = 0
        deltaEightBallsSunk = 0
        deltaCleanRacks = 0
        deltaAiWins = 0
        deltaTwoPlayerMatches = 0
        deltaMaxCombo = 0
        deltaBossesDefeated = 0
        return delta
    }

    fun exportEndlessRunJson(): String? {
        if (!isEndlessMode || status == GameStatus.GAME_OVER) return null
        val waveToSave = if (status == GameStatus.WAVE_CLEAR) endlessWave + 1 else endlessWave
        val root = JSONObject().apply {
            put("schema", 1)
            put("score", score)
            put("endlessWave", waveToSave)
            put("shotsFiredRun", shotsFiredRun)
            put("ballsPocketedRun", ballsPocketedRun)
            put("eightBallsSunkRun", eightBallsSunkRun)
            put("cleanRacksRun", cleanRacksRun)
            put("aiWinsRun", aiWinsRun)
            put("maxComboRun", maxComboRun)
            if (status != GameStatus.WAVE_CLEAR) {
                put("activePlayer", activePlayer)
                put("isTableOpen", isTableOpen)
                put("player1Color", player1Color?.name ?: "")
                put("player2Color", player2Color?.name ?: "")
                put("ballInHand", ballInHand)
                put("comboStreak", comboStreak)
                val ballsArr = JSONArray()
                balls.forEach { b ->
                    ballsArr.put(
                        JSONObject().apply {
                            put("id", b.id)
                            put("color", b.color.name)
                            put("number", b.number)
                            put("x", b.x.toDouble())
                            put("y", b.y.toDouble())
                            put("pocketed", b.pocketed)
                        }
                    )
                }
                put("balls", ballsArr)
            }
        }
        return root.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int): Boolean {
        return runCatching {
            val obj = JSONObject(rawJson)
            if (obj.optInt("schema", 0) != 1) return false
            val wave = obj.optInt("endlessWave", 1).coerceAtLeast(1)
            isEndlessMode = true
            endlessWave = wave
            levelMeta = LevelCatalog.endlessWaveLevel(wave)
            matchMode = MatchMode.VS_AI
            bestScore = max(bestEndlessScore, obj.optInt("score", 0))
            resetMatchState(resetScore = true)
            score = obj.optInt("score", 0).coerceAtLeast(0)
            shotsFiredRun = obj.optInt("shotsFiredRun", 0).coerceAtLeast(0)
            ballsPocketedRun = obj.optInt("ballsPocketedRun", 0).coerceAtLeast(0)
            eightBallsSunkRun = obj.optInt("eightBallsSunkRun", 0).coerceAtLeast(0)
            cleanRacksRun = obj.optInt("cleanRacksRun", 0).coerceAtLeast(0)
            aiWinsRun = obj.optInt("aiWinsRun", 0).coerceAtLeast(0)
            maxComboRun = obj.optInt("maxComboRun", 0).coerceAtLeast(0)

            val ballsArr = obj.optJSONArray("balls")
            if (ballsArr != null && ballsArr.length() > 0) {
                balls.clear()
                for (i in 0 until ballsArr.length()) {
                    val bObj = ballsArr.getJSONObject(i)
                    val col = runCatching { BallColor.valueOf(bObj.getString("color")) }.getOrNull() ?: continue
                    balls.add(
                        PoolBall(
                            id = bObj.getInt("id"),
                            color = col,
                            number = bObj.optInt("number", 0),
                            x = bObj.getDouble("x").toFloat(),
                            y = bObj.getDouble("y").toFloat(),
                            pocketed = bObj.optBoolean("pocketed", false)
                        )
                    )
                }
                activePlayer = obj.optInt("activePlayer", 1).coerceIn(1, 2)
                isTableOpen = obj.optBoolean("isTableOpen", true)
                player1Color = obj.optString("player1Color", "").takeIf { it.isNotBlank() }?.let { BallColor.valueOf(it) }
                player2Color = obj.optString("player2Color", "").takeIf { it.isNotBlank() }?.let { BallColor.valueOf(it) }
                ballInHand = obj.optBoolean("ballInHand", false)
                comboStreak = obj.optInt("comboStreak", 0).coerceAtLeast(0)
                if (isAiTurnNow()) aiThinkTimer = 0.70f
            } else {
                setupRack(levelMeta)
            }
            status = GameStatus.PLAYING
            showBanner("Table $endlessWave reprise !", duration = 1.6f)
            true
        }.getOrDefault(false)
    }

    private fun showBanner(text: String, duration: Float = 1.8f) {
        bannerText = text
        bannerTimer = duration
    }

    fun snapshot(): GameRenderSnapshot = GameRenderSnapshot(
        status = status,
        isEndlessMode = isEndlessMode,
        endlessWave = endlessWave,
        matchMode = matchMode,
        levelMeta = levelMeta,
        balls = balls.toList(),
        pockets = pockets,
        ballsMoving = ballsMoving,
        activePlayer = activePlayer,
        winnerPlayer = winnerPlayer,
        isTableOpen = isTableOpen,
        player1Color = player1Color,
        player2Color = player2Color,
        ballInHand = ballInHand,
        foulCommittedInRun = foulCommittedInRun,
        lastFoulMessage = lastFoulMessage,
        aimAngleRad = aimAngleRad,
        shotPowerPreview = shotPowerPreview,
        isAiming = isAiming,
        aimGuide = if (!ballsMoving && !isAiTurnNow() && status == GameStatus.PLAYING) computeAimGuide(aimAngleRad) else null,
        score = score,
        bestScore = bestScore,
        shotsRemaining = shotsRemaining,
        shotsFiredRun = shotsFiredRun,
        ballsPocketedRun = ballsPocketedRun,
        comboStreak = comboStreak,
        maxComboRun = maxComboRun,
        starsEarned = starsEarned,
        bannerText = bannerText,
        bannerTimer = bannerTimer,
        screenShake = screenShake,
        pocketAnimations = pocketAnimations.toList(),
        particles = particles.toList(),
        floatingTexts = floatingTexts.toList(),
        waveClearSummary = waveClearSummary
    )
}
