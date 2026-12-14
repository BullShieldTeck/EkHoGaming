package re.ekho.gaming.skywing.engine

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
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
        gatesPassed: Int,
        ringsCollected: Int,
        flaps: Int,
        maxCombo: Int,
        powerUpsCollected: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        gatesPassed: Int,
        ringsCollected: Int,
        flaps: Int,
        maxCombo: Int,
        powerUpsCollected: Int
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    private val onEndlessWaveCleared: (
        completedWave: Int,
        nextWave: Int,
        score: Int,
        wasBoss: Boolean
    ) -> Unit = { _, _, _, _ -> }
) {
    private var theme: GameTheme = GameThemes.CryoGlacier
    private var levelMeta: LevelMetadata = LevelCatalog.getLevel(1)
    private var status: GameStatus = GameStatus.PLAYING
    private var waitingForFirstInput: Boolean = true
    private var isEndlessMode: Boolean = false
    private var endlessWave: Int = 1

    private val birdX: Float = 0.24f
    private val birdRadius: Float = 0.028f
    private var birdY: Float = 0.48f
    private var birdVy: Float = 0f
    private var birdInvulnTimer: Float = 0f
    private var flapAnimTimer: Float = 0f
    private var lives: Int = 3
    private val maxLives: Int = 3
    private var shieldCharges: Int = 0

    private val activeEffects = mutableMapOf<PowerUpKind, Float>()
    private val gates = mutableListOf<PipeGateState>()
    private val rings = mutableListOf<SkyRingState>()
    private val updrafts = mutableListOf<UpdraftState>()
    private val drops = mutableListOf<PowerUpDropState>()
    private val windBolts = mutableListOf<WindBoltState>()
    private var boss: BossState? = null
    private val particles = mutableListOf<ParticleState>()

    private var nextEntityId: Int = 1
    private var gatesSpawnedInStage: Int = 0
    private var gatesPassedInStage: Int = 0
    private var spawnGateCooldownDist: Float = 0f

    private var score: Int = 0
    private var bestScore: Int = 0
    private var combo: Int = 0
    private var comboDecayTimer: Float = 0f
    private var maxComboRun: Int = 0
    private var gatesPassedRun: Int = 0
    private var ringsCollectedRun: Int = 0
    private var flapsRun: Int = 0
    private var powerUpsCollectedRun: Int = 0
    private var starsEarned: Int = 0

    // Incremental deltas for live Hub sync
    private var deltaGatesPassed: Int = 0
    private var deltaRingsCollected: Int = 0
    private var deltaFlaps: Int = 0
    private var deltaPowerUpsCollected: Int = 0
    private var deltaBossesDefeated: Int = 0
    private var deltaMaxCombo: Int = 0

    private var statusBanner: String? = null
    private var statusBannerIsMalus: Boolean = false
    private var statusBannerTimer: Float = 0f
    private var shakeIntensity: Float = 0f
    private var elapsedTime: Float = 0f
    private var waveClearSummary: WaveClearSummary? = null

    private var rng = Random(42)

    fun updateTheme(newTheme: GameTheme) {
        theme = newTheme
    }

    fun startCampaignLevel(levelNumber: Int, bestLevelScore: Int) {
        isEndlessMode = false
        endlessWave = 1
        levelMeta = LevelCatalog.getLevel(levelNumber)
        bestScore = bestLevelScore
        rng = Random(levelNumber * 7919 + 17)
        resetRunState(fullReset = true)
        prepareStageEntities(levelMeta)
    }

    fun startEndlessRun(bestEndlessScore: Int) {
        isEndlessMode = true
        endlessWave = 1
        levelMeta = LevelCatalog.endlessWaveLevel(1)
        bestScore = bestEndlessScore
        rng = Random(System.nanoTime())
        resetRunState(fullReset = true)
        prepareStageEntities(levelMeta)
    }

    private fun resetRunState(fullReset: Boolean) {
        status = GameStatus.PLAYING
        waitingForFirstInput = true
        birdY = 0.48f
        birdVy = 0f
        birdInvulnTimer = 0f
        flapAnimTimer = 0f
        gates.clear()
        rings.clear()
        updrafts.clear()
        drops.clear()
        windBolts.clear()
        particles.clear()
        boss = null
        gatesSpawnedInStage = 0
        gatesPassedInStage = 0
        spawnGateCooldownDist = 0f
        statusBanner = null
        statusBannerIsMalus = false
        statusBannerTimer = 0f
        shakeIntensity = 0f
        waveClearSummary = null

        if (fullReset) {
            lives = maxLives
            shieldCharges = 0
            activeEffects.clear()
            score = 0
            combo = 0
            comboDecayTimer = 0f
            maxComboRun = 0
            gatesPassedRun = 0
            ringsCollectedRun = 0
            flapsRun = 0
            powerUpsCollectedRun = 0
            starsEarned = 0
            elapsedTime = 0f
            deltaGatesPassed = 0
            deltaRingsCollected = 0
            deltaFlaps = 0
            deltaPowerUpsCollected = 0
            deltaBossesDefeated = 0
            deltaMaxCombo = 0
        }
    }

    private fun prepareStageEntities(meta: LevelMetadata) {
        gates.clear()
        rings.clear()
        updrafts.clear()
        drops.clear()
        windBolts.clear()

        if (meta.isBoss) {
            boss = BossState(
                name = meta.bossName,
                x = 0.83f,
                y = 0.46f,
                hp = meta.bossHp,
                maxHp = meta.bossHp,
                attackCooldown = 2.1f
            )
        } else {
            boss = null
        }

        // Pre-populate 2 initial gates nicely spaced ahead of SkyWing
        spawnGateAt(x = 0.72f)
        spawnGateAt(x = 1.18f)
        spawnGateCooldownDist = 0.46f
    }

    private fun spawnGateAt(x: Float) {
        if (!levelMeta.isBoss && gatesSpawnedInStage >= levelMeta.gatesTarget) return

        val gateNumber = gatesSpawnedInStage + 1
        gatesSpawnedInStage++

        val halfGap = levelMeta.gapHeight * 0.5f
        val minCenter = (0.12f + halfGap).coerceAtLeast(0.24f)
        val maxCenter = (0.88f - halfGap).coerceAtMost(0.76f)
        val gapCenter = minCenter + rng.nextFloat() * (maxCenter - minCenter)
        val isMoving = rng.nextFloat() < levelMeta.movingGateRatio
        val oscAmp = if (isMoving) (0.045f + rng.nextFloat() * 0.045f) else 0f
        val oscSpeed = if (isMoving) (1.6f + rng.nextFloat() * 1.1f) else 0f

        gates.add(
            PipeGateState(
                id = nextEntityId++,
                x = x,
                width = 0.105f,
                baseGapCenterY = gapCenter,
                gapCenterY = gapCenter,
                gapHeight = levelMeta.gapHeight,
                isMoving = isMoving,
                oscAmp = oscAmp,
                oscSpeed = oscSpeed,
                oscPhase = rng.nextFloat() * (2f * PI.toFloat()),
                colorIndex = gateNumber % 5
            )
        )

        // Optional golden ring inside or just after the gate
        if (rng.nextFloat() < levelMeta.ringRatio) {
            val ringOffset = (rng.nextFloat() - 0.5f) * (levelMeta.gapHeight * 0.35f)
            rings.add(
                SkyRingState(
                    id = nextEntityId++,
                    x = x + 0.055f,
                    y = (gapCenter + ringOffset).coerceIn(0.14f, 0.86f)
                )
            )
        }

        // Optional updraft column between gates
        if (gateNumber >= 2 && rng.nextFloat() < levelMeta.updraftRatio) {
            updrafts.add(
                UpdraftState(
                    id = nextEntityId++,
                    x = x + 0.22f,
                    width = 0.09f,
                    strength = 0.85f
                )
            )
        }

        // Spawn bonus/malus or golden Energy Orb (guaranteed frequently during Boss!)
        val shouldSpawnDrop = if (levelMeta.isBoss) {
            gateNumber % 2 == 0
        } else {
            gateNumber >= 2 && gateNumber % 3 == 0
        }
        if (shouldSpawnDrop) {
            val kind = pickDropKind(isBoss = levelMeta.isBoss)
            val dy = (gapCenter + (rng.nextFloat() - 0.5f) * 0.22f).coerceIn(0.16f, 0.84f)
            drops.add(
                PowerUpDropState(
                    id = nextEntityId++,
                    kind = kind,
                    x = x + 0.23f,
                    y = dy
                )
            )
        }
    }

    private fun pickDropKind(isBoss: Boolean): PowerUpKind {
        if (isBoss && rng.nextFloat() < 0.52f) {
            return PowerUpKind.ENERGY_ORB
        }
        val roll = rng.nextFloat()
        return when {
            roll < 0.24f -> PowerUpKind.FEATHER_SHIELD
            roll < 0.44f -> PowerUpKind.SLOW_FLOW
            roll < 0.64f -> PowerUpKind.RING_MAGNET
            roll < 0.80f -> PowerUpKind.ENERGY_ORB
            roll < 0.90f -> PowerUpKind.HEADWIND_GUST
            else -> PowerUpKind.HEAVY_GRAVITY
        }
    }

    fun flap() {
        if (status != GameStatus.PLAYING) return
        if (waitingForFirstInput) {
            waitingForFirstInput = false
        }
        val heavyMult = if (PowerUpKind.HEAVY_GRAVITY in activeEffects) 0.90f else 1f
        birdVy = -0.52f * heavyMult
        flapAnimTimer = 0.18f
        flapsRun++
        deltaFlaps++
        spawnBurst(birdX - 0.02f, birdY + 0.01f, count = 4, color = theme.accentPrimary)
        onSoundEvent(GameSoundEvent.WingFlap)
        onHapticLight()
    }

    fun step(rawDt: Float) {
        if (status != GameStatus.PLAYING) return
        val dt = rawDt.coerceIn(0.001f, 0.045f)

        // Update transient visual feedback even while idle
        if (flapAnimTimer > 0f) flapAnimTimer = (flapAnimTimer - dt).coerceAtLeast(0f)
        if (shakeIntensity > 0f) shakeIntensity = (shakeIntensity - dt * 2.8f).coerceAtLeast(0f)
        if (statusBannerTimer > 0f) {
            statusBannerTimer -= dt
            if (statusBannerTimer <= 0f) statusBanner = null
        }

        if (waitingForFirstInput) return

        elapsedTime += dt
        if (birdInvulnTimer > 0f) birdInvulnTimer = (birdInvulnTimer - dt).coerceAtLeast(0f)

        // Decay combo timer
        if (combo > 0) {
            comboDecayTimer -= dt
            if (comboDecayTimer <= 0f) {
                combo = 0
            }
        }

        // Update active effects
        val effIter = activeEffects.entries.iterator()
        while (effIter.hasNext()) {
            val entry = effIter.next()
            val rem = entry.value - dt
            if (rem <= 0f) effIter.remove() else entry.setValue(rem)
        }

        // Bird physics
        var gravity = 1.44f * levelMeta.gravityScale
        if (PowerUpKind.HEAVY_GRAVITY in activeEffects) gravity *= 1.35f
        if (PowerUpKind.SLOW_FLOW in activeEffects) gravity *= 0.86f

        birdVy = (birdVy + gravity * dt).coerceIn(-0.75f, 0.86f)

        // Apply updraft lift if bird is inside an updraft column
        val inUpdraft = updrafts.any { u -> abs(birdX - (u.x + u.width * 0.5f)) <= u.width * 0.6f }
        if (inUpdraft) {
            birdVy = (birdVy - 1.55f * dt).coerceAtLeast(-0.55f)
        }

        birdY += birdVy * dt

        // Scroll speed
        var scrollSpeed = levelMeta.scrollSpeed
        if (PowerUpKind.SLOW_FLOW in activeEffects) scrollSpeed *= 0.70f
        if (PowerUpKind.HEADWIND_GUST in activeEffects) scrollSpeed *= 1.28f

        // Update gates
        val gateIter = gates.iterator()
        while (gateIter.hasNext()) {
            val g = gateIter.next()
            val nx = g.x - scrollSpeed * dt
            val ny = if (g.isMoving) {
                val halfGap = g.gapHeight * 0.5f
                (g.baseGapCenterY + sin(elapsedTime * g.oscSpeed + g.oscPhase) * g.oscAmp)
                    .coerceIn(0.11f + halfGap, 0.89f - halfGap)
            } else {
                g.gapCenterY
            }
            var passed = g.passed
            if (!passed && nx + g.width * 0.5f < birdX) {
                passed = true
                onGatePassed()
            }
            if (nx + g.width < -0.15f) {
                gateIter.remove()
            } else {
                val idx = gates.indexOf(g)
                if (idx >= 0) gates[idx] = g.copy(x = nx, gapCenterY = ny, passed = passed)
            }
        }

        // Spawn upcoming gates continuously while needed
        val maxGateX = gates.maxOfOrNull { it.x } ?: 0.25f
        val needMoreGates = levelMeta.isBoss || gatesSpawnedInStage < levelMeta.gatesTarget
        if (needMoreGates && maxGateX < 0.92f) {
            val spacing = if (levelMeta.isBoss) 0.44f else 0.47f
            spawnGateAt(max(1.06f, maxGateX + spacing))
        }

        // Update updrafts
        for (i in updrafts.indices.reversed()) {
            val u = updrafts[i]
            val nx = u.x - scrollSpeed * dt
            if (nx + u.width < -0.1f) updrafts.removeAt(i)
            else updrafts[i] = u.copy(x = nx)
        }

        val hasMagnet = PowerUpKind.RING_MAGNET in activeEffects

        // Update rings
        for (i in rings.indices.reversed()) {
            var r = rings[i]
            var nx = r.x - scrollSpeed * dt
            var ny = r.y
            if (hasMagnet && !r.collected) {
                val dx = birdX - nx
                val dy = birdY - ny
                val distSq = dx * dx + dy * dy
                if (distSq < 0.09f && distSq > 0.0001f) {
                    nx += dx * 4.5f * dt
                    ny += dy * 4.5f * dt
                }
            }
            if (!r.collected && hypotSq(birdX - nx, birdY - ny) <= (birdRadius + r.radius + 0.01f).let { it * it }) {
                onRingCollected(nx, ny)
                rings.removeAt(i)
            } else if (nx < -0.1f) {
                rings.removeAt(i)
            } else {
                rings[i] = r.copy(x = nx, y = ny)
            }
        }

        // Update drops
        for (i in drops.indices.reversed()) {
            val d = drops[i]
            var nx = d.x - scrollSpeed * dt
            var ny = d.y
            if (hasMagnet && !d.kind.isMalus) {
                val dx = birdX - nx
                val dy = birdY - ny
                val distSq = dx * dx + dy * dy
                if (distSq < 0.09f && distSq > 0.0001f) {
                    nx += dx * 4.2f * dt
                    ny += dy * 4.2f * dt
                }
            }
            if (hypotSq(birdX - nx, birdY - ny) <= (birdRadius + d.radius + 0.008f).let { it * it }) {
                applyPowerUp(d.kind, nx, ny)
                drops.removeAt(i)
            } else if (nx < -0.1f) {
                drops.removeAt(i)
            } else {
                drops[i] = d.copy(x = nx, y = ny)
            }
        }

        // Update Boss
        boss?.let { b ->
            val nextPhase = b.phase + dt * 1.9f
            val nextY = (0.48f + sin(nextPhase) * 0.24f).coerceIn(0.22f, 0.76f)
            val nextFlash = (b.hitFlash - dt * 4f).coerceAtLeast(0f)
            var nextCooldown = b.attackCooldown - dt
            if (nextCooldown <= 0f) {
                val baseInterval = (2.3f - (levelMeta.chapter * 0.07f)).coerceAtLeast(1.25f)
                nextCooldown = baseInterval
                windBolts.add(
                    WindBoltState(
                        id = nextEntityId++,
                        x = b.x - 0.05f,
                        y = nextY,
                        vx = -(scrollSpeed * 1.25f + 0.10f),
                        vy = ((birdY - nextY) * 0.25f).coerceIn(-0.14f, 0.14f)
                    )
                )
                onSoundEvent(GameSoundEvent.BossAttack)
            }
            boss = b.copy(y = nextY, phase = nextPhase, hitFlash = nextFlash, attackCooldown = nextCooldown)
        }

        // Update WindBolts
        for (i in windBolts.indices.reversed()) {
            val wb = windBolts[i]
            val nx = wb.x + wb.vx * dt
            val ny = wb.y + wb.vy * dt
            if (hypotSq(birdX - nx, birdY - ny) <= (birdRadius + 0.020f).let { it * it }) {
                windBolts.removeAt(i)
                handleBirdHit(safeY = 0.48f)
                if (status != GameStatus.PLAYING) return
            } else if (nx < -0.1f || ny < -0.1f || ny > 1.1f) {
                windBolts.removeAt(i)
            } else {
                windBolts[i] = wb.copy(x = nx, y = ny)
            }
        }

        // Update particles
        for (i in particles.indices.reversed()) {
            val p = particles[i]
            val life = p.life - dt
            if (life <= 0f) {
                particles.removeAt(i)
            } else {
                particles[i] = p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    life = life
                )
            }
        }

        // Collision checks: ceiling / floor
        if (birdY - birdRadius <= 0.02f || birdY + birdRadius >= 0.96f) {
            handleBirdHit(safeY = 0.48f)
            if (status != GameStatus.PLAYING) return
        }

        // Collision checks: gates
        if (birdInvulnTimer <= 0f) {
            val hitGate = gates.firstOrNull { g ->
                val inX = (birdX + birdRadius * 0.8f) > g.x && (birdX - birdRadius * 0.8f) < (g.x + g.width)
                if (!inX) return@firstOrNull false
                val gapTop = g.gapCenterY - g.gapHeight * 0.5f
                val gapBot = g.gapCenterY + g.gapHeight * 0.5f
                (birdY - birdRadius * 0.8f) < gapTop || (birdY + birdRadius * 0.8f) > gapBot
            }
            if (hitGate != null) {
                handleBirdHit(safeY = hitGate.gapCenterY)
                if (status != GameStatus.PLAYING) return
            }
        }

        checkStageCompletion()
    }

    private fun onGatePassed() {
        gatesPassedInStage++
        gatesPassedRun++
        deltaGatesPassed++
        combo = (combo + 1).coerceAtMost(25)
        comboDecayTimer = 4.2f
        if (combo > maxComboRun) maxComboRun = combo
        if (combo > deltaMaxCombo) deltaMaxCombo = combo

        val mult = (1f + (combo - 1) * 0.15f) * levelMeta.scoreMultiplier
        val pts = (100f * mult).roundToInt()
        score += pts
        if (score > bestScore) bestScore = score

        onSoundEvent(GameSoundEvent.GatePassed(combo))

        // Crossing a gate damages Boss by 1!
        boss?.let { b ->
            damageBoss(damage = 1, sourceX = birdX + 0.04f, sourceY = birdY)
        }
    }

    private fun onRingCollected(x: Float, y: Float) {
        ringsCollectedRun++
        deltaRingsCollected++
        combo = (combo + 1).coerceAtMost(25)
        comboDecayTimer = 4.2f
        if (combo > maxComboRun) maxComboRun = combo
        if (combo > deltaMaxCombo) deltaMaxCombo = combo

        val mult = (1f + (combo - 1) * 0.15f) * levelMeta.scoreMultiplier
        val pts = (150f * mult).roundToInt()
        score += pts
        if (score > bestScore) bestScore = score

        spawnBurst(x, y, count = 8, color = theme.highlightGold)
        onSoundEvent(GameSoundEvent.RingCollected(combo))
        onHapticLight()
    }

    private fun applyPowerUp(kind: PowerUpKind, x: Float, y: Float) {
        powerUpsCollectedRun++
        deltaPowerUpsCollected++
        onSoundEvent(GameSoundEvent.PowerUpCollected(kind.isMalus))
        if (kind.isMalus) {
            onHapticMedium()
            shakeIntensity = 0.35f
            showBanner("Malus : ${kind.title} !", isMalus = true)
            spawnBurst(x, y, count = 8, color = Color(0xFFEF4444))
        } else {
            onHapticLight()
            showBanner(kind.title, isMalus = false)
            spawnBurst(x, y, count = 8, color = theme.positiveAccent)
        }

        when (kind) {
            PowerUpKind.FEATHER_SHIELD -> {
                shieldCharges = (shieldCharges + 1).coerceAtMost(3)
            }
            PowerUpKind.ENERGY_ORB -> {
                score += (250f * levelMeta.scoreMultiplier).roundToInt()
                if (score > bestScore) bestScore = score
                combo = (combo + 1).coerceAtMost(25)
                comboDecayTimer = 4.2f
                if (combo > maxComboRun) maxComboRun = combo
                if (combo > deltaMaxCombo) deltaMaxCombo = combo
                boss?.let {
                    damageBoss(damage = 2, sourceX = x, sourceY = y)
                }
            }
            PowerUpKind.SLOW_FLOW,
            PowerUpKind.RING_MAGNET,
            PowerUpKind.HEADWIND_GUST,
            PowerUpKind.HEAVY_GRAVITY -> {
                activeEffects[kind] = kind.durationSec
            }
        }
    }

    private fun damageBoss(damage: Int, sourceX: Float, sourceY: Float) {
        val b = boss ?: return
        val newHp = (b.hp - damage).coerceAtLeast(0)
        boss = b.copy(hp = newHp, hitFlash = 1f)
        spawnBurst(b.x, b.y, count = 10, color = theme.highlightGold)
        onSoundEvent(GameSoundEvent.BossHit)
        onHapticMedium()
        shakeIntensity = max(shakeIntensity, 0.32f)
        if (newHp <= 0) {
            score += (500f * levelMeta.scoreMultiplier).roundToInt()
            if (score > bestScore) bestScore = score
            deltaBossesDefeated++
            spawnBurst(b.x, b.y, count = 24, color = theme.highlightGold)
            onHapticHeavy()
        }
    }

    private fun handleBirdHit(safeY: Float) {
        if (birdInvulnTimer > 0f) return

        if (shieldCharges > 0) {
            shieldCharges--
            birdInvulnTimer = 1.25f
            birdY = safeY.coerceIn(0.22f, 0.78f)
            birdVy = -0.18f
            shakeIntensity = 0.35f
            showBanner("Bouclier Plume activé !", isMalus = false)
            spawnBurst(birdX, birdY, count = 12, color = theme.shieldColor)
            onSoundEvent(GameSoundEvent.ShieldDeflect)
            onHapticMedium()
            return
        }

        lives--
        combo = 0
        shakeIntensity = 0.75f
        spawnBurst(birdX, birdY, count = 14, color = Color(0xFFEF4444))
        onSoundEvent(GameSoundEvent.LifeLost)
        onHapticHeavy()

        if (lives <= 0) {
            status = GameStatus.GAME_OVER
            if (isEndlessMode) {
                onEndlessGameOver(
                    score,
                    endlessWave,
                    gatesPassedRun,
                    ringsCollectedRun,
                    flapsRun,
                    maxComboRun,
                    powerUpsCollectedRun
                )
            }
        } else {
            birdInvulnTimer = 1.55f
            birdY = safeY.coerceIn(0.24f, 0.76f)
            birdVy = -0.15f
            showBanner("Collision ! $lives vie(s) restante(s)", isMalus = true)
        }
    }

    private fun checkStageCompletion() {
        if (status != GameStatus.PLAYING) return

        val stageCleared = if (levelMeta.isBoss) {
            (boss?.hp ?: 0) <= 0
        } else {
            gatesPassedInStage >= levelMeta.gatesTarget
        }
        if (!stageCleared) return

        val lifeBonus = lives * 150 + shieldCharges * 60
        score += lifeBonus
        if (score > bestScore) bestScore = score

        if (isEndlessMode) {
            val completedWave = endlessWave
            val nextWave = completedWave + 1
            val nextMeta = LevelCatalog.endlessWaveLevel(nextWave)
            val wasBoss = levelMeta.isBoss
            val rewardText = when {
                wasBoss && lives < maxLives -> {
                    lives++
                    "+1 Vie restaurée"
                }
                shieldCharges < 3 -> {
                    shieldCharges++
                    "+1 Bouclier Plume"
                }
                else -> "+${lifeBonus} pts de maîtrise"
            }
            waveClearSummary = WaveClearSummary(
                completedWave = completedWave,
                nextWave = nextWave,
                bonusScore = lifeBonus,
                rewardText = rewardText,
                wasBoss = wasBoss,
                bossName = levelMeta.bossName,
                nextWaveTitle = nextMeta.title,
                nextWaveRule = nextMeta.waveRuleText,
                nextIsBoss = nextMeta.isBoss
            )
            status = GameStatus.WAVE_CLEAR
            onSoundEvent(GameSoundEvent.WaveCleared)
            onEndlessWaveCleared(completedWave, nextWave, score, wasBoss)
        } else {
            starsEarned = when {
                score >= levelMeta.target3Stars -> 3
                score >= levelMeta.target2Stars -> 2
                else -> 1
            }
            status = GameStatus.VICTORY
            onSoundEvent(GameSoundEvent.Victory)
            onLevelVictory(
                levelMeta.number,
                starsEarned,
                score,
                gatesPassedRun,
                ringsCollectedRun,
                flapsRun,
                maxComboRun,
                powerUpsCollectedRun,
                levelMeta.isBoss
            )
        }
    }

    fun advanceEndlessWave() {
        if (!isEndlessMode || status != GameStatus.WAVE_CLEAR) return
        endlessWave++
        levelMeta = LevelCatalog.endlessWaveLevel(endlessWave)
        resetRunState(fullReset = false)
        prepareStageEntities(levelMeta)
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
            gatesPassed = deltaGatesPassed,
            ringsCollected = deltaRingsCollected,
            flaps = deltaFlaps,
            powerUpsCollected = deltaPowerUpsCollected,
            bossesDefeated = deltaBossesDefeated,
            maxCombo = deltaMaxCombo
        )
        deltaGatesPassed = 0
        deltaRingsCollected = 0
        deltaFlaps = 0
        deltaPowerUpsCollected = 0
        deltaBossesDefeated = 0
        deltaMaxCombo = 0
        return delta
    }

    fun exportEndlessRunJson(): String? {
        if (!isEndlessMode) return null
        if (status == GameStatus.GAME_OVER || status == GameStatus.CAMPAIGN_COMPLETE) return null

        val freshWave = status == GameStatus.WAVE_CLEAR
        val waveToSave = if (freshWave) endlessWave + 1 else endlessWave
        val obj = JSONObject().apply {
            put("schema", 1)
            put("endlessWave", waveToSave)
            put("freshWave", freshWave)
            put("score", score)
            put("lives", lives)
            put("shieldCharges", shieldCharges)
            put("gatesPassedInStage", if (freshWave) 0 else gatesPassedInStage)
            put("gatesPassedRun", gatesPassedRun)
            put("ringsCollectedRun", ringsCollectedRun)
            put("flapsRun", flapsRun)
            put("maxComboRun", maxComboRun)
            put("powerUpsCollectedRun", powerUpsCollectedRun)
            put("elapsedTime", elapsedTime.toDouble())
            boss?.let {
                if (!freshWave) put("bossHp", it.hp)
            }
            val effectsArr = JSONArray()
            activeEffects.forEach { (kind, rem) ->
                effectsArr.put(JSONObject().apply {
                    put("kind", kind.name)
                    put("rem", rem.toDouble())
                })
            }
            put("effects", effectsArr)
        }
        return obj.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int): Boolean {
        return runCatching {
            val obj = JSONObject(rawJson)
            if (obj.optInt("schema", -1) != 1) return false
            val savedWave = obj.optInt("endlessWave", 1).coerceAtLeast(1)
            val freshWave = obj.optBoolean("freshWave", true)

            isEndlessMode = true
            endlessWave = savedWave
            levelMeta = LevelCatalog.endlessWaveLevel(savedWave)
            bestScore = max(bestEndlessScore, obj.optInt("score", 0))
            rng = Random(System.nanoTime())

            resetRunState(fullReset = false)
            status = GameStatus.PLAYING
            waitingForFirstInput = true
            score = obj.optInt("score", 0).coerceAtLeast(0)
            lives = obj.optInt("lives", maxLives).coerceIn(1, maxLives)
            shieldCharges = obj.optInt("shieldCharges", 0).coerceIn(0, 3)
            gatesPassedRun = obj.optInt("gatesPassedRun", 0).coerceAtLeast(0)
            ringsCollectedRun = obj.optInt("ringsCollectedRun", 0).coerceAtLeast(0)
            flapsRun = obj.optInt("flapsRun", 0).coerceAtLeast(0)
            maxComboRun = obj.optInt("maxComboRun", 0).coerceAtLeast(0)
            powerUpsCollectedRun = obj.optInt("powerUpsCollectedRun", 0).coerceAtLeast(0)
            elapsedTime = obj.optDouble("elapsedTime", 0.0).toFloat().coerceAtLeast(0f)

            activeEffects.clear()
            val effArr = obj.optJSONArray("effects")
            if (effArr != null) {
                for (i in 0 until effArr.length()) {
                    val item = effArr.optJSONObject(i) ?: continue
                    val kind = runCatching { PowerUpKind.valueOf(item.optString("kind")) }.getOrNull() ?: continue
                    val rem = item.optDouble("rem", 0.0).toFloat()
                    if (rem > 0.2f) activeEffects[kind] = rem
                }
            }

            prepareStageEntities(levelMeta)
            if (!freshWave) {
                val restoredGatesInStage = obj.optInt("gatesPassedInStage", 0).coerceIn(0, levelMeta.gatesTarget)
                gatesPassedInStage = restoredGatesInStage
                gatesSpawnedInStage = max(gatesSpawnedInStage, restoredGatesInStage)
                val savedBossHp = obj.optInt("bossHp", -1)
                if (savedBossHp > 0 && boss != null) {
                    boss = boss!!.copy(hp = savedBossHp.coerceIn(1, boss!!.maxHp))
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun showBanner(text: String, isMalus: Boolean) {
        statusBanner = text
        statusBannerIsMalus = isMalus
        statusBannerTimer = 2.1f
    }

    private fun spawnBurst(x: Float, y: Float, count: Int, color: Color) {
        repeat(count) {
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 0.08f + rng.nextFloat() * 0.22f
            val life = 0.28f + rng.nextFloat() * 0.28f
            particles.add(
                ParticleState(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    life = life,
                    maxLife = life,
                    size = 2.5f + rng.nextFloat() * 3.5f,
                    color = color
                )
            )
        }
        if (particles.size > 90) {
            repeat(particles.size - 90) { particles.removeAt(0) }
        }
    }

    private fun hypotSq(dx: Float, dy: Float): Float = dx * dx + dy * dy

    fun snapshot(): GameRenderSnapshot = GameRenderSnapshot(
        levelMeta = levelMeta,
        status = status,
        waitingForFirstInput = waitingForFirstInput,
        isEndlessMode = isEndlessMode,
        endlessWave = endlessWave,
        birdX = birdX,
        birdY = birdY,
        birdVy = birdVy,
        birdInvulnTimer = birdInvulnTimer,
        flapAnimTimer = flapAnimTimer,
        lives = lives,
        maxLives = maxLives,
        shieldCharges = shieldCharges,
        activeEffects = activeEffects.entries.map { (k, rem) ->
            ActiveEffect(kind = k, remainingSec = rem, maxSec = k.durationSec.coerceAtLeast(1f))
        },
        gates = gates.toList(),
        rings = rings.toList(),
        updrafts = updrafts.toList(),
        drops = drops.toList(),
        windBolts = windBolts.toList(),
        boss = boss,
        particles = particles.toList(),
        gatesPassedInLevel = gatesPassedInStage,
        score = score,
        bestScore = bestScore,
        combo = combo,
        maxComboRun = maxComboRun,
        gatesPassedRun = gatesPassedRun,
        ringsCollectedRun = ringsCollectedRun,
        flapsRun = flapsRun,
        powerUpsCollectedRun = powerUpsCollectedRun,
        starsEarned = starsEarned,
        statusBanner = statusBanner,
        statusBannerIsMalus = statusBannerIsMalus,
        shakeIntensity = shakeIntensity,
        elapsedTime = elapsedTime,
        waveClearSummary = waveClearSummary
    )
}
