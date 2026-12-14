package re.ekho.gaming.rexdash.engine

import androidx.compose.ui.graphics.Color
import org.json.JSONObject
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sqrt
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
        distanceMeters: Int,
        obstaclesCleared: Int,
        fossilsCollected: Int,
        maxCombo: Int,
        powerUpsCollected: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        distanceMeters: Int,
        obstaclesCleared: Int,
        fossilsCollected: Int,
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
    private var theme: GameTheme = GameThemes.Synthwave1986
    private var levelMeta: LevelMetadata = LevelCatalog.getLevel(1)
    private var status: GameStatus = GameStatus.PLAYING
    private var waitingForFirstInput: Boolean = true
    private var isEndlessMode: Boolean = false
    private var endlessWave: Int = 1

    private val playerX: Float = 0.18f
    private val groundY: Float = 0.78f
    private var playerY: Float = groundY
    private var playerVy: Float = 0f
    private var isDucking: Boolean = false
    private var jumpBufferTimer: Float = 0f
    private var runCyclePhase: Float = 0f
    private var playerInvulnTimer: Float = 0f
    private var lives: Int = 3
    private val maxLives: Int = 3
    private var shieldCharges: Int = 0

    private val activeEffects = mutableMapOf<PowerUpKind, Float>()
    private val obstacles = mutableListOf<ObstacleState>()
    private val collectibles = mutableListOf<CollectibleState>()
    private val meteorStrikes = mutableListOf<MeteorStrikeState>()
    private val particles = mutableListOf<ParticleState>()
    private var boss: BossState? = null

    private var nextEntityId: Int = 1
    private var spawnDistanceCounter: Float = 0f
    private var nextObstacleGap: Float = 0.42f
    private var meteorSpawnTimer: Float = 1.6f
    private var powerUpSpawnTimer: Float = 6.5f
    private var trackScrollOffset: Float = 0f
    private var distanceFloatMeters: Float = 0f
    private var totalDistanceMetersRun: Float = 0f
    private var lastSyncedDistanceInt: Int = 0

    private var score: Int = 0
    private var bestScore: Int = 0
    private var combo: Int = 0
    private var comboDecayTimer: Float = 0f
    private var maxComboRun: Int = 0
    private var obstaclesClearedRun: Int = 0
    private var fossilsCollectedRun: Int = 0
    private var powerUpsCollectedRun: Int = 0
    private var starsEarned: Int = 0

    // Incremental deltas for live Hub sync
    private var deltaDistanceMeters: Int = 0
    private var deltaObstaclesCleared: Int = 0
    private var deltaFossilsCollected: Int = 0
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
        setupWaveEntities(levelMeta)
    }

    fun startEndlessRun(bestEndlessScore: Int) {
        isEndlessMode = true
        endlessWave = 1
        levelMeta = LevelCatalog.endlessWaveLevel(1)
        bestScore = bestEndlessScore
        rng = Random(System.nanoTime())
        resetRunState(fullReset = true)
        setupWaveEntities(levelMeta)
    }

    fun advanceEndlessWave() {
        if (!isEndlessMode) return
        endlessWave += 1
        levelMeta = LevelCatalog.endlessWaveLevel(endlessWave)
        resetRunState(fullReset = false)
        setupWaveEntities(levelMeta)
    }

    fun markCampaignComplete() {
        status = GameStatus.CAMPAIGN_COMPLETE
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

    fun jump() {
        if (status != GameStatus.PLAYING) return
        val wasWaiting = waitingForFirstInput
        waitingForFirstInput = false
        isDucking = false

        if (playerY >= groundY - 0.004f) {
            playerVy = -1.12f
            jumpBufferTimer = 0f
            onSoundEvent(GameSoundEvent.Jump)
            onHapticLight()
            spawnBurst(playerX, groundY, theme.accentPrimary, 6)
        } else if (!wasWaiting) {
            jumpBufferTimer = 0.15f
        }
    }

    fun setDucking(ducking: Boolean) {
        if (status != GameStatus.PLAYING) return
        if (ducking && waitingForFirstInput) {
            waitingForFirstInput = false
        }
        val startedDuck = ducking && !isDucking
        isDucking = ducking
        if (ducking && playerY < groundY - 0.004f) {
            // Fast fall when ducking mid-air
            playerVy = max(playerVy, 0.98f)
        }
        if (startedDuck && playerY >= groundY - 0.004f) {
            onSoundEvent(GameSoundEvent.Duck)
        }
    }

    fun triggerFirstInput() {
        if (status == GameStatus.PLAYING) {
            waitingForFirstInput = false
        }
    }

    /**
     * Test helper for deterministic verification of jump/duck mechanics against specific obstacles.
     */
    internal fun injectObstacleForTest(kind: ObstacleKind, x: Float = 0.45f) {
        obstacles.clear()
        obstacles.add(createObstacle(kind, x))
    }

    internal fun injectCollectibleForTest(kind: CollectibleKind, x: Float = 0.35f, y: Float = groundY - 0.04f, powerUpKind: PowerUpKind? = null) {
        collectibles.add(
            CollectibleState(
                id = nextEntityId++,
                kind = kind,
                powerUpKind = powerUpKind,
                x = x,
                y = y
            )
        )
    }

    private fun resetRunState(fullReset: Boolean) {
        status = GameStatus.PLAYING
        waitingForFirstInput = true
        playerY = groundY
        playerVy = 0f
        isDucking = false
        jumpBufferTimer = 0f
        playerInvulnTimer = 0f
        obstacles.clear()
        collectibles.clear()
        meteorStrikes.clear()
        particles.clear()
        boss = null
        spawnDistanceCounter = 0f
        nextObstacleGap = 0.32f
        meteorSpawnTimer = 1.4f
        powerUpSpawnTimer = 5.5f
        distanceFloatMeters = 0f
        statusBanner = null
        statusBannerIsMalus = false
        statusBannerTimer = 0f
        shakeIntensity = 0f
        waveClearSummary = null

        if (fullReset) {
            lives = maxLives
            shieldCharges = 0
            activeEffects.clear()
            trackScrollOffset = 0f
            totalDistanceMetersRun = 0f
            lastSyncedDistanceInt = 0
            score = 0
            combo = 0
            comboDecayTimer = 0f
            maxComboRun = 0
            obstaclesClearedRun = 0
            fossilsCollectedRun = 0
            powerUpsCollectedRun = 0
            starsEarned = 0
            elapsedTime = 0f
            deltaDistanceMeters = 0
            deltaObstaclesCleared = 0
            deltaFossilsCollected = 0
            deltaPowerUpsCollected = 0
            deltaBossesDefeated = 0
            deltaMaxCombo = 0
        }
    }

    private fun setupWaveEntities(meta: LevelMetadata) {
        if (meta.isBoss) {
            boss = BossState(
                name = meta.bossName.ifBlank { "Méca-Dino Boss" },
                x = 0.85f,
                y = groundY,
                hp = meta.bossHp.coerceAtLeast(5),
                maxHp = meta.bossHp.coerceAtLeast(5),
                attackCooldown = 2.2f
            )
        }
        // Seed first obstacle ahead on the right so the player immediately sees the track ahead
        obstacles.add(createObstacle(ObstacleKind.SMALL_CACTUS, x = 0.94f))
        if (meta.isBoss) {
            collectibles.add(
                CollectibleState(
                    id = nextEntityId++,
                    kind = CollectibleKind.ENERGY_METEOR,
                    x = 0.72f,
                    y = groundY - 0.045f,
                    radius = 0.028f
                )
            )
        }
    }

    fun step(rawDt: Float) {
        if (status != GameStatus.PLAYING) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        if (shakeIntensity > 0f) {
            shakeIntensity = (shakeIntensity - dt * 2.8f).coerceAtLeast(0f)
        }

        if (waitingForFirstInput) return

        elapsedTime += dt
        if (playerInvulnTimer > 0f) {
            playerInvulnTimer = (playerInvulnTimer - dt).coerceAtLeast(0f)
        }
        if (statusBannerTimer > 0f) {
            statusBannerTimer -= dt
            if (statusBannerTimer <= 0f) {
                statusBanner = null
            }
        }
        if (combo > 0) {
            comboDecayTimer -= dt
            if (comboDecayTimer <= 0f) {
                combo = 0
            }
        }

        updateActiveEffects(dt)

        val currentSpeed = computeEffectiveSpeed()
        val scrollDelta = currentSpeed * dt
        trackScrollOffset = (trackScrollOffset + scrollDelta) % 1f

        val metersDelta = scrollDelta * 58f
        distanceFloatMeters += metersDelta
        totalDistanceMetersRun += metersDelta
        val totalInt = totalDistanceMetersRun.toInt()
        if (totalInt > lastSyncedDistanceInt) {
            val inc = totalInt - lastSyncedDistanceInt
            lastSyncedDistanceInt = totalInt
            deltaDistanceMeters += inc
            val scoreMult = if (activeEffects.containsKey(PowerUpKind.DOUBLE_SCORE)) 2f else 1f
            score += (inc * 5 * scoreMult * levelMeta.scoreMultiplier).toInt()
            bestScore = max(bestScore, score)
        }

        runCyclePhase += dt * (11f + currentSpeed * 10f)

        updatePlayerPhysics(dt)
        updateSpawners(dt, scrollDelta)
        updateObstacles(dt, scrollDelta)
        updateCollectibles(dt, scrollDelta)
        updateBoss(dt)
        updateMeteorStrikes(dt)
        updateParticles(dt)
        checkWaveCompletion()
    }

    private fun computeEffectiveSpeed(): Float {
        var speed = levelMeta.baseSpeed + (elapsedTime * 0.0022f).coerceAtMost(0.14f)
        if (activeEffects.containsKey(PowerUpKind.SLOW_FLUX)) {
            speed *= 0.68f
        }
        if (activeEffects.containsKey(PowerUpKind.SOLAR_STORM)) {
            speed *= 1.28f
        }
        if (activeEffects.containsKey(PowerUpKind.HYPER_SPEED)) {
            speed *= 1.35f
        }
        return speed.coerceIn(0.28f, 1.15f)
    }

    private fun updateActiveEffects(dt: Float) {
        val expired = mutableListOf<PowerUpKind>()
        activeEffects.forEach { (k, rem) ->
            val next = rem - dt
            if (next <= 0f) expired.add(k) else activeEffects[k] = next
        }
        expired.forEach { activeEffects.remove(it) }
    }

    private fun updatePlayerPhysics(dt: Float) {
        if (jumpBufferTimer > 0f) {
            jumpBufferTimer = (jumpBufferTimer - dt).coerceAtLeast(0f)
        }

        val gravity = if (isDucking) 7.40f else 3.10f
        if (playerY < groundY || playerVy < 0f) {
            playerY += playerVy * dt
            playerVy += gravity * dt
            if (playerY >= groundY) {
                playerY = groundY
                playerVy = 0f
                spawnBurst(playerX, groundY, theme.accentSecondary.copy(alpha = 0.7f), 4)
                if (jumpBufferTimer > 0f) {
                    jumpBufferTimer = 0f
                    isDucking = false
                    playerVy = -1.12f
                    onSoundEvent(GameSoundEvent.Jump)
                    onHapticLight()
                }
            }
        }
    }

    private fun updateSpawners(dt: Float, scrollDelta: Float) {
        spawnDistanceCounter += scrollDelta
        if (spawnDistanceCounter >= nextObstacleGap) {
            spawnDistanceCounter = 0f
            val speedRatio = computeEffectiveSpeed() / 0.45f
            nextObstacleGap = (0.44f + rng.nextFloat() * 0.28f) * speedRatio.coerceIn(0.9f, 1.55f)
            val obs = spawnNextObstacle()
            obstacles.add(obs)

            // Spawn guiding fossil arc or duck-lane fossils
            if (rng.nextFloat() < 0.62f) {
                spawnFossilPatternFor(obs)
            }
        }

        if (boss != null) {
            meteorSpawnTimer -= dt
            if (meteorSpawnTimer <= 0f) {
                meteorSpawnTimer = 2.15f + rng.nextFloat() * 1.1f
                val high = rng.nextBoolean()
                collectibles.add(
                    CollectibleState(
                        id = nextEntityId++,
                        kind = CollectibleKind.ENERGY_METEOR,
                        x = 1.06f,
                        y = if (high) groundY - 0.145f else groundY - 0.042f,
                        radius = 0.028f
                    )
                )
            }
        }

        powerUpSpawnTimer -= dt
        if (powerUpSpawnTimer <= 0f) {
            powerUpSpawnTimer = 7.5f + rng.nextFloat() * 4.0f
            spawnPowerUpCollectible()
        }
    }

    private fun spawnNextObstacle(): ObstacleState {
        val roll = rng.nextFloat()
        val pteroThreshold = levelMeta.pteroRatio
        val clusterThreshold = pteroThreshold + levelMeta.clusterRatio
        val boulderThreshold = clusterThreshold + levelMeta.boulderRatio

        val kind = when {
            roll < pteroThreshold -> {
                if (rng.nextFloat() < 0.65f) ObstacleKind.PTERODACTYL_LOW else ObstacleKind.PTERODACTYL_HIGH
            }
            roll < clusterThreshold -> ObstacleKind.CACTUS_CLUSTER
            roll < boulderThreshold -> ObstacleKind.BOULDER
            rng.nextBoolean() -> ObstacleKind.TALL_CACTUS
            else -> ObstacleKind.SMALL_CACTUS
        }
        return createObstacle(kind, x = 1.08f)
    }

    private fun createObstacle(kind: ObstacleKind, x: Float): ObstacleState {
        return when (kind) {
            ObstacleKind.SMALL_CACTUS -> ObstacleState(
                id = nextEntityId++,
                kind = kind,
                x = x,
                bottomY = groundY,
                width = 0.034f,
                height = 0.080f
            )
            ObstacleKind.TALL_CACTUS -> ObstacleState(
                id = nextEntityId++,
                kind = kind,
                x = x,
                bottomY = groundY,
                width = 0.040f,
                height = 0.112f
            )
            ObstacleKind.CACTUS_CLUSTER -> ObstacleState(
                id = nextEntityId++,
                kind = kind,
                x = x,
                bottomY = groundY,
                width = 0.082f,
                height = 0.088f
            )
            ObstacleKind.BOULDER -> ObstacleState(
                id = nextEntityId++,
                kind = kind,
                x = x,
                bottomY = groundY,
                width = 0.056f,
                height = 0.074f
            )
            ObstacleKind.PTERODACTYL_LOW -> ObstacleState(
                id = nextEntityId++,
                kind = kind,
                x = x,
                bottomY = groundY - 0.088f, // 0.692f: hits standing (top 0.658f), cleared by ducking (top 0.716f)
                width = 0.070f,
                height = 0.052f,
                speedScale = 1.08f
            )
            ObstacleKind.PTERODACTYL_HIGH -> ObstacleState(
                id = nextEntityId++,
                kind = kind,
                x = x,
                bottomY = groundY - 0.162f, // 0.618f: safe when standing or ducking, hits reckless jump
                width = 0.070f,
                height = 0.052f,
                speedScale = 1.12f
            )
        }
    }

    private fun spawnFossilPatternFor(obs: ObstacleState) {
        if (!obs.kind.isAerial) {
            // Arc of 3 fossils above ground obstacle
            for (i in -1..1) {
                val fx = obs.x + i * 0.048f
                val fy = groundY - 0.185f + abs(i) * 0.025f
                collectibles.add(
                    CollectibleState(
                        id = nextEntityId++,
                        kind = CollectibleKind.FOSSIL,
                        x = fx,
                        y = fy
                    )
                )
            }
        } else if (obs.kind == ObstacleKind.PTERODACTYL_LOW) {
            // Low lane fossils encouraging ducking
            for (i in 0..1) {
                collectibles.add(
                    CollectibleState(
                        id = nextEntityId++,
                        kind = CollectibleKind.FOSSIL,
                        x = obs.x + i * 0.055f,
                        y = groundY - 0.032f
                    )
                )
            }
        }
    }

    private fun spawnPowerUpCollectible() {
        val isMalus = rng.nextFloat() < 0.25f
        val pKind = if (isMalus) {
            if (rng.nextBoolean()) PowerUpKind.SOLAR_STORM else PowerUpKind.HYPER_SPEED
        } else {
            val roll = rng.nextFloat()
            when {
                roll < 0.28f -> PowerUpKind.AMBER_SHIELD
                roll < 0.54f -> PowerUpKind.SLOW_FLUX
                roll < 0.78f -> PowerUpKind.FOSSIL_MAGNET
                else -> PowerUpKind.DOUBLE_SCORE
            }
        }
        val high = rng.nextBoolean()
        collectibles.add(
            CollectibleState(
                id = nextEntityId++,
                kind = CollectibleKind.POWER_UP,
                powerUpKind = pKind,
                x = 1.08f,
                y = if (high) groundY - 0.155f else groundY - 0.042f,
                radius = 0.029f
            )
        )
    }

    private fun updateObstacles(dt: Float, scrollDelta: Float) {
        val isOnGround = playerY >= groundY - 0.005f
        val duckingHitbox = isDucking && isOnGround
        val playerHalfW = if (duckingHitbox) 0.042f else 0.026f
        val playerH = if (duckingHitbox) 0.064f else 0.122f
        val pLeft = playerX - playerHalfW
        val pRight = playerX + playerHalfW
        val pTop = playerY - playerH
        val pBottom = playerY

        val removeIds = mutableSetOf<Int>()
        for (i in obstacles.indices) {
            val obs = obstacles[i]
            val nx = obs.x - scrollDelta * obs.speedScale
            if (nx < -0.14f) {
                removeIds.add(obs.id)
                continue
            }

            var cleared = obs.cleared
            var hitPlayer = obs.hitPlayer

            val oHalfW = obs.width * 0.44f
            val oLeft = nx - oHalfW
            val oRight = nx + oHalfW
            val oTop = obs.bottomY - obs.height
            val oBottom = obs.bottomY

            if (!hitPlayer && pRight > oLeft && pLeft < oRight && pBottom > oTop && pTop < oBottom) {
                hitPlayer = true
                damagePlayer(nx, (pTop + pBottom) * 0.5f)
            } else if (!cleared && !hitPlayer && oRight < pLeft) {
                cleared = true
                onObstacleCleared()
            }

            obstacles[i] = obs.copy(
                x = nx,
                cleared = cleared,
                hitPlayer = hitPlayer,
                wingPhase = obs.wingPhase + dt * 11f
            )
        }
        if (removeIds.isNotEmpty()) {
            obstacles.removeAll { it.id in removeIds }
        }
    }

    private fun onObstacleCleared() {
        obstaclesClearedRun += 1
        deltaObstaclesCleared += 1
        combo += 1
        comboDecayTimer = 3.0f
        maxComboRun = max(maxComboRun, combo)
        deltaMaxCombo = max(deltaMaxCombo, combo)

        val mult = if (activeEffects.containsKey(PowerUpKind.DOUBLE_SCORE)) 2f else 1f
        val comboBonus = 1f + (combo.coerceAtMost(10) - 1) * 0.08f
        score += (45 * comboBonus * mult * levelMeta.scoreMultiplier).toInt()
        bestScore = max(bestScore, score)
        onSoundEvent(GameSoundEvent.ObstacleCleared)
    }

    private fun updateCollectibles(dt: Float, scrollDelta: Float) {
        val magnetActive = activeEffects.containsKey(PowerUpKind.FOSSIL_MAGNET)
        val playerCenterY = playerY - if (isDucking && playerY >= groundY - 0.005f) 0.032f else 0.062f
        val removeIds = mutableSetOf<Int>()

        for (i in collectibles.indices) {
            var c = collectibles[i]
            var nx = c.x - scrollDelta
            var ny = c.y

            if (magnetActive && (c.kind == CollectibleKind.FOSSIL || c.kind == CollectibleKind.ENERGY_METEOR)) {
                val dx = playerX - nx
                val dy = playerCenterY - ny
                val dist = sqrt(dx * dx + dy * dy)
                if (dist in 0.001f..0.38f) {
                    val pull = (0.85f * dt) / dist
                    nx += dx * pull.coerceAtMost(1f)
                    ny += dy * pull.coerceAtMost(1f)
                }
            }

            if (nx < -0.10f) {
                removeIds.add(c.id)
                continue
            }

            c = c.copy(x = nx, y = ny)
            collectibles[i] = c

            val dx = nx - playerX
            val dy = ny - playerCenterY
            val hitDist = c.radius + 0.044f
            if (dx * dx + dy * dy <= hitDist * hitDist) {
                removeIds.add(c.id)
                onCollectiblePicked(c)
            }
        }
        if (removeIds.isNotEmpty()) {
            collectibles.removeAll { it.id in removeIds }
        }
    }

    private fun onCollectiblePicked(c: CollectibleState) {
        val scoreMult = if (activeEffects.containsKey(PowerUpKind.DOUBLE_SCORE)) 2f else 1f
        when (c.kind) {
            CollectibleKind.FOSSIL -> {
                fossilsCollectedRun += 1
                deltaFossilsCollected += 1
                combo += 1
                comboDecayTimer = 3.0f
                maxComboRun = max(maxComboRun, combo)
                deltaMaxCombo = max(deltaMaxCombo, combo)
                score += (55 * scoreMult * levelMeta.scoreMultiplier).toInt()
                bestScore = max(bestScore, score)
                spawnBurst(c.x, c.y, theme.highlightGold, 7)
                onSoundEvent(GameSoundEvent.FossilCollected(combo))
                onHapticLight()
            }
            CollectibleKind.ENERGY_METEOR -> {
                score += (120 * scoreMult * levelMeta.scoreMultiplier).toInt()
                bestScore = max(bestScore, score)
                spawnBurst(c.x, c.y, theme.accentPrimary, 10)
                val activeBoss = boss
                if (activeBoss != null) {
                    meteorStrikes.add(
                        MeteorStrikeState(
                            id = nextEntityId++,
                            x = playerX + 0.04f,
                            y = playerY - 0.065f,
                            vx = 1.65f,
                            vy = -0.18f
                        )
                    )
                    onSoundEvent(GameSoundEvent.MeteorLaunch)
                    onHapticLight()
                }
            }
            CollectibleKind.POWER_UP -> {
                c.powerUpKind?.let { applyPowerUp(it) }
            }
        }
    }

    private fun applyPowerUp(kind: PowerUpKind) {
        if (!kind.isMalus) {
            powerUpsCollectedRun += 1
            deltaPowerUpsCollected += 1
            val mult = if (activeEffects.containsKey(PowerUpKind.DOUBLE_SCORE)) 2f else 1f
            score += (100 * mult * levelMeta.scoreMultiplier).toInt()
            bestScore = max(bestScore, score)
        }

        if (kind == PowerUpKind.AMBER_SHIELD) {
            shieldCharges = (shieldCharges + 1).coerceAtMost(2)
        } else {
            activeEffects[kind] = kind.durationSec
        }

        statusBanner = if (kind.isMalus) "MALUS : ${kind.title} !" else "BONUS : ${kind.title} !"
        statusBannerIsMalus = kind.isMalus
        statusBannerTimer = 2.0f

        onSoundEvent(GameSoundEvent.PowerUpCollected(kind.isMalus))
        if (kind.isMalus) onHapticMedium() else onHapticLight()
        spawnBurst(
            playerX,
            playerY - 0.05f,
            if (kind.isMalus) Color(0xFFFF3B5C) else theme.positiveAccent,
            10
        )
    }

    private fun updateBoss(dt: Float) {
        val current = boss ?: return
        val nextPhase = current.phase + dt * 3.8f
        val nextX = 0.85f + cos(nextPhase * 0.5f) * 0.025f
        val nextFlash = (current.hitFlash - dt * 3.5f).coerceAtLeast(0f)
        var nextCd = current.attackCooldown - dt

        if (nextCd <= 0f) {
            nextCd = (2.8f - levelMeta.chapter * 0.08f).coerceIn(1.75f, 2.8f)
            val spawnX = nextX - 0.06f
            val tooClose = obstacles.any { abs(it.x - spawnX) < 0.34f }
            if (!tooClose) {
                val obsKind = if (rng.nextFloat() < 0.45f) ObstacleKind.PTERODACTYL_LOW else ObstacleKind.BOULDER
                obstacles.add(createObstacle(obsKind, x = spawnX).copy(speedScale = 1.14f))
                onSoundEvent(GameSoundEvent.BossAttack)
            }
        }

        boss = current.copy(
            x = nextX,
            phase = nextPhase,
            hitFlash = nextFlash,
            attackCooldown = nextCd
        )
    }

    private fun updateMeteorStrikes(dt: Float) {
        val removeIds = mutableSetOf<Int>()
        for (i in meteorStrikes.indices) {
            val m = meteorStrikes[i]
            val nx = m.x + m.vx * dt
            val ny = (m.y + m.vy * dt).coerceIn(groundY - 0.16f, groundY - 0.04f)
            val activeBoss = boss
            if (activeBoss != null && nx >= activeBoss.x - 0.08f) {
                removeIds.add(m.id)
                val nextHp = activeBoss.hp - 1
                val mult = if (activeEffects.containsKey(PowerUpKind.DOUBLE_SCORE)) 2f else 1f
                score += (260 * mult * levelMeta.scoreMultiplier).toInt()
                bestScore = max(bestScore, score)
                spawnBurst(activeBoss.x - 0.02f, activeBoss.y - 0.10f, theme.highlightGold, 16)
                if (nextHp <= 0) {
                    boss = null
                    onBossDestroyed(activeBoss)
                } else {
                    boss = activeBoss.copy(hp = nextHp, hitFlash = 1f)
                    onSoundEvent(GameSoundEvent.BossHit)
                    onHapticMedium()
                }
            } else if (nx > 1.12f) {
                removeIds.add(m.id)
            } else {
                meteorStrikes[i] = m.copy(x = nx, y = ny)
            }
        }
        if (removeIds.isNotEmpty()) {
            meteorStrikes.removeAll { it.id in removeIds }
        }
    }

    private fun onBossDestroyed(defeated: BossState) {
        val bonus = (1500 + levelMeta.chapter * 250) * levelMeta.scoreMultiplier
        score += bonus.toInt()
        bestScore = max(bestScore, score)
        deltaBossesDefeated += 1
        shakeIntensity = 1.0f
        spawnBurst(defeated.x, defeated.y - 0.10f, theme.highlightGold, 28)
        spawnBurst(defeated.x - 0.04f, defeated.y - 0.06f, theme.accentSecondary, 16)
        onSoundEvent(GameSoundEvent.BossHit)
        onHapticHeavy()
    }

    private fun damagePlayer(hitX: Float, hitY: Float) {
        if (playerInvulnTimer > 0f || status != GameStatus.PLAYING) return

        if (shieldCharges > 0) {
            shieldCharges -= 1
            playerInvulnTimer = 0.90f
            shakeIntensity = 0.45f
            statusBanner = "Bouclier Ambre activé !"
            statusBannerIsMalus = false
            statusBannerTimer = 1.6f
            spawnBurst(hitX, hitY, theme.highlightGold, 14)
            onSoundEvent(GameSoundEvent.ShieldDeflect)
            onHapticMedium()
            return
        }

        lives -= 1
        combo = 0
        playerInvulnTimer = 1.45f
        shakeIntensity = 0.85f
        spawnBurst(playerX, playerY - 0.05f, theme.explosiveColor, 18)
        onSoundEvent(GameSoundEvent.LifeLost)
        onHapticHeavy()

        if (lives <= 0) {
            status = GameStatus.GAME_OVER
            if (isEndlessMode) {
                onEndlessGameOver(
                    score,
                    endlessWave,
                    totalDistanceMetersRun.toInt(),
                    obstaclesClearedRun,
                    fossilsCollectedRun,
                    maxComboRun,
                    powerUpsCollectedRun
                )
            }
        } else {
            statusBanner = "Collision ! ($lives vies)"
            statusBannerIsMalus = true
            statusBannerTimer = 1.6f
        }
    }

    private fun checkWaveCompletion() {
        if (status != GameStatus.PLAYING) return
        val completedByBoss = levelMeta.isBoss && boss == null
        val completedByDistance = !levelMeta.isBoss && distanceFloatMeters >= levelMeta.targetDistanceMeters
        if (!completedByBoss && !completedByDistance) return

        if (isEndlessMode) {
            val completed = endlessWave
            val wasBoss = levelMeta.isBoss
            val bossName = levelMeta.bossName
            val bonusScore = (if (wasBoss) 1200 else 420) + completed * 85
            score += bonusScore
            bestScore = max(bestScore, score)

            val rewardText = when {
                wasBoss && lives < maxLives -> {
                    lives = (lives + 1).coerceAtMost(maxLives)
                    "+1 Vie & Bouclier Ambre"
                }
                wasBoss -> {
                    shieldCharges = (shieldCharges + 1).coerceAtMost(2)
                    "+1 Bouclier Ambre"
                }
                completed % 2 == 0 -> {
                    shieldCharges = (shieldCharges + 1).coerceAtMost(2)
                    "+1 Bouclier Ambre"
                }
                else -> "Prime d'étape +$bonusScore pts"
            }

            val nextMeta = LevelCatalog.endlessWaveLevel(completed + 1)
            waveClearSummary = WaveClearSummary(
                completedWave = completed,
                nextWave = completed + 1,
                bonusScore = bonusScore,
                rewardText = rewardText,
                wasBoss = wasBoss,
                bossName = bossName,
                nextWaveTitle = nextMeta.title,
                nextWaveRule = nextMeta.waveRuleText,
                nextIsBoss = nextMeta.isBoss
            )
            status = GameStatus.WAVE_CLEAR
            obstacles.clear()
            collectibles.clear()
            meteorStrikes.clear()
            onSoundEvent(GameSoundEvent.WaveCleared)
            onHapticMedium()
            onEndlessWaveCleared(completed, completed + 1, score, wasBoss)
        } else {
            val lifeBonus = lives * 250
            score += lifeBonus
            bestScore = max(bestScore, score)
            starsEarned = when {
                score >= levelMeta.target3Stars || (lives == maxLives && score >= levelMeta.target2Stars) -> 3
                score >= levelMeta.target2Stars || lives >= 2 -> 2
                else -> 1
            }
            status = GameStatus.VICTORY
            obstacles.clear()
            collectibles.clear()
            meteorStrikes.clear()
            onSoundEvent(GameSoundEvent.Victory)
            onHapticMedium()
            onLevelVictory(
                levelMeta.number,
                starsEarned,
                score,
                totalDistanceMetersRun.toInt(),
                obstaclesClearedRun,
                fossilsCollectedRun,
                maxComboRun,
                powerUpsCollectedRun,
                levelMeta.isBoss
            )
        }
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        for (i in 0 until count) {
            if (particles.size >= 120) break
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 0.08f + rng.nextFloat() * 0.28f
            val life = 0.25f + rng.nextFloat() * 0.30f
            particles.add(
                ParticleState(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = kotlin.math.sin(angle) * speed,
                    life = life,
                    maxLife = life,
                    size = 2.5f + rng.nextFloat() * 4.5f,
                    color = color
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.listIterator()
        while (it.hasNext()) {
            val p = it.next()
            val nextLife = p.life - dt
            if (nextLife <= 0f) {
                it.remove()
            } else {
                it.set(p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = nextLife))
            }
        }
    }

    fun drainIncrementalStats(): IncrementalStatsDelta {
        val delta = IncrementalStatsDelta(
            distanceMeters = deltaDistanceMeters,
            obstaclesCleared = deltaObstaclesCleared,
            fossilsCollected = deltaFossilsCollected,
            powerUpsCollected = deltaPowerUpsCollected,
            bossesDefeated = deltaBossesDefeated,
            maxCombo = deltaMaxCombo
        )
        deltaDistanceMeters = 0
        deltaObstaclesCleared = 0
        deltaFossilsCollected = 0
        deltaPowerUpsCollected = 0
        deltaBossesDefeated = 0
        deltaMaxCombo = 0
        return delta
    }

    fun exportEndlessRunJson(): String? {
        if (!isEndlessMode || status == GameStatus.GAME_OVER) return null
        val isBetweenWaves = status == GameStatus.WAVE_CLEAR
        val saveWave = if (isBetweenWaves) endlessWave + 1 else endlessWave

        val root = JSONObject().apply {
            put("schema", 1)
            put("endlessWave", saveWave)
            put("freshWave", isBetweenWaves)
            put("score", score)
            put("lives", lives)
            put("shieldCharges", shieldCharges)
            put("distanceInWave", if (isBetweenWaves) 0.0 else distanceFloatMeters.toDouble())
            put("totalDistanceMetersRun", totalDistanceMetersRun.toDouble())
            put("combo", combo)
            put("maxComboRun", maxComboRun)
            put("obstaclesClearedRun", obstaclesClearedRun)
            put("fossilsCollectedRun", fossilsCollectedRun)
            put("powerUpsCollectedRun", powerUpsCollectedRun)
            if (!isBetweenWaves) {
                boss?.let { b ->
                    put("bossHp", b.hp)
                    put("bossMaxHp", b.maxHp)
                }
            }
        }
        return root.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int): Boolean {
        return runCatching {
            val root = JSONObject(rawJson)
            if (root.optInt("schema", 0) != 1) return@runCatching false
            val savedWave = root.optInt("endlessWave", 1).coerceAtLeast(1)
            val freshWave = root.optBoolean("freshWave", false)

            isEndlessMode = true
            endlessWave = savedWave
            levelMeta = LevelCatalog.endlessWaveLevel(savedWave)
            bestScore = max(bestEndlessScore, root.optInt("score", 0))
            rng = Random(System.nanoTime())
            resetRunState(fullReset = true)

            score = root.optInt("score", 0).coerceAtLeast(0)
            lives = root.optInt("lives", maxLives).coerceIn(1, maxLives)
            shieldCharges = root.optInt("shieldCharges", 0).coerceIn(0, 2)
            distanceFloatMeters = if (freshWave) 0f else root.optDouble("distanceInWave", 0.0).toFloat().coerceAtLeast(0f)
            totalDistanceMetersRun = root.optDouble("totalDistanceMetersRun", 0.0).toFloat().coerceAtLeast(0f)
            lastSyncedDistanceInt = totalDistanceMetersRun.toInt()
            combo = root.optInt("combo", 0).coerceAtLeast(0)
            maxComboRun = root.optInt("maxComboRun", 0).coerceAtLeast(0)
            obstaclesClearedRun = root.optInt("obstaclesClearedRun", 0).coerceAtLeast(0)
            fossilsCollectedRun = root.optInt("fossilsCollectedRun", 0).coerceAtLeast(0)
            powerUpsCollectedRun = root.optInt("powerUpsCollectedRun", 0).coerceAtLeast(0)

            setupWaveEntities(levelMeta)
            if (!freshWave && levelMeta.isBoss && root.has("bossHp")) {
                val restoredHp = root.optInt("bossHp", levelMeta.bossHp).coerceAtLeast(1)
                boss = boss?.copy(hp = restoredHp)
            }

            status = GameStatus.PLAYING
            waitingForFirstInput = true
            true
        }.getOrDefault(false)
    }

    fun snapshot(): GameRenderSnapshot {
        val effectsList = activeEffects.entries.map { (kind, rem) ->
            ActiveEffect(kind = kind, remainingSec = rem, maxSec = kind.durationSec.coerceAtLeast(1f))
        }.sortedBy { it.kind.isMalus }

        val cycleProgress = (totalDistanceMetersRun % 900f) / 900f
        val nightFactor = (0.5f - 0.5f * cos(cycleProgress * 2f * PI.toFloat())).coerceIn(0f, 1f)

        return GameRenderSnapshot(
            levelMeta = levelMeta,
            status = status,
            waitingForFirstInput = waitingForFirstInput,
            isEndlessMode = isEndlessMode,
            endlessWave = endlessWave,
            playerX = playerX,
            playerY = playerY,
            groundY = groundY,
            isDucking = isDucking,
            isAirborne = playerY < groundY - 0.004f,
            runCyclePhase = runCyclePhase,
            playerInvulnTimer = playerInvulnTimer,
            lives = lives,
            maxLives = maxLives,
            shieldCharges = shieldCharges,
            activeEffects = effectsList,
            obstacles = obstacles.toList(),
            collectibles = collectibles.toList(),
            meteorStrikes = meteorStrikes.toList(),
            boss = boss,
            particles = particles.toList(),
            distanceMeters = distanceFloatMeters.toInt(),
            targetDistanceMeters = levelMeta.targetDistanceMeters,
            trackScrollOffset = trackScrollOffset,
            nightFactor = nightFactor,
            score = score,
            bestScore = bestScore,
            combo = combo,
            maxComboRun = maxComboRun,
            obstaclesClearedRun = obstaclesClearedRun,
            fossilsCollectedRun = fossilsCollectedRun,
            powerUpsCollectedRun = powerUpsCollectedRun,
            starsEarned = starsEarned,
            statusBanner = statusBanner,
            statusBannerIsMalus = statusBannerIsMalus,
            shakeIntensity = shakeIntensity,
            elapsedTime = elapsedTime,
            waveClearSummary = waveClearSummary
        )
    }
}
