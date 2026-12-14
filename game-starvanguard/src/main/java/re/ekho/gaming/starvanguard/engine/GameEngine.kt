package re.ekho.gaming.starvanguard.engine

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import kotlin.math.PI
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
        level: Int,
        stars: Int,
        score: Int,
        enemiesDestroyed: Int,
        shotsFired: Int,
        maxCombo: Int,
        powerUpsCollected: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        enemiesDestroyed: Int,
        shotsFired: Int,
        maxCombo: Int,
        powerUpsCollected: Int
    ) -> Unit = { _, _, _, _, _, _ -> },
    private val onEndlessWaveCleared: (
        completedWave: Int,
        nextWave: Int,
        score: Int,
        wasBoss: Boolean
    ) -> Unit = { _, _, _, _ -> }
) {
    private var theme: GameTheme = GameThemes.NebulaVoid
    private var levelMeta: LevelMetadata = LevelCatalog.getLevel(1)
    private var status: GameStatus = GameStatus.PLAYING
    private var waitingForFirstInput: Boolean = true
    private var isEndlessMode: Boolean = false
    private var endlessWave: Int = 1

    private var playerX: Float = 0.5f
    private var playerTargetX: Float = 0.5f
    private val playerY: Float = 0.89f
    private var playerInvulnTimer: Float = 0f
    private var lives: Int = 3
    private val maxLives: Int = 3
    private var shieldCharges: Int = 0
    private var fireCooldown: Float = 0f
    private var allyFireCooldown: Float = 0f
    private var allyDroneX: Float = 0.585f

    private val activeEffects = mutableMapOf<PowerUpKind, Float>()
    private val enemies = mutableListOf<EnemyState>()
    private var initialEnemyCount: Int = 0
    private var boss: BossState? = null
    private val projectiles = mutableListOf<ProjectileState>()
    private val bunkers = mutableListOf<ShieldBunkerState>()
    private val drops = mutableListOf<PowerUpDropState>()
    private val particles = mutableListOf<ParticleState>()

    private var formationDir: Float = 1f
    private var enemyFireTimer: Float = 0.9f
    private var diveLaunchTimer: Float = 2.4f
    private var nextEntityId: Int = 1

    private var score: Int = 0
    private var bestScore: Int = 0
    private var combo: Int = 0
    private var comboDecayTimer: Float = 0f
    private var maxComboRun: Int = 0
    private var enemiesDestroyedRun: Int = 0
    private var shotsFiredRun: Int = 0
    private var powerUpsCollectedRun: Int = 0
    private var starsEarned: Int = 0

    // Incremental deltas for live Hub sync
    private var deltaEnemiesDestroyed: Int = 0
    private var deltaShotsFired: Int = 0
    private var deltaPowerUpsCollected: Int = 0
    private var deltaBossesDefeated: Int = 0
    private var deltaMaxCombo: Int = 0

    private var statusBanner: String? = null
    private var statusBannerIsMalus: Boolean = false
    private var statusBannerTimer: Float = 0f
    private var shakeIntensity: Float = 0f
    private var elapsedTime: Float = 0f
    private var waveClearSummary: WaveClearSummary? = null
    private var enemiesSinceLastDrop: Int = 0

    private var rng = Random(42)

    fun updateTheme(newTheme: GameTheme) {
        theme = newTheme
    }

    fun startCampaignLevel(levelNumber: Int, bestLevelScore: Int) {
        isEndlessMode = false
        endlessWave = 1
        levelMeta = LevelCatalog.getLevel(levelNumber)
        bestScore = bestLevelScore
        rng = Random(levelNumber * 7919 + 13)
        resetRunState(fullReset = true)
        spawnWaveEntities(levelMeta, rebuildBunkers = true)
    }

    fun startEndlessRun(bestEndlessScore: Int) {
        isEndlessMode = true
        endlessWave = 1
        levelMeta = LevelCatalog.endlessWaveLevel(1)
        bestScore = bestEndlessScore
        rng = Random(System.nanoTime())
        resetRunState(fullReset = true)
        spawnWaveEntities(levelMeta, rebuildBunkers = true)
    }

    private fun resetRunState(fullReset: Boolean) {
        status = GameStatus.PLAYING
        waitingForFirstInput = true
        playerX = 0.5f
        playerTargetX = 0.5f
        playerInvulnTimer = 0f
        fireCooldown = 0.08f
        allyFireCooldown = 0.3f
        allyDroneX = 0.585f
        projectiles.clear()
        drops.clear()
        particles.clear()
        formationDir = 1f
        enemyFireTimer = (levelMeta.enemyFireInterval * 0.75f).coerceAtLeast(0.45f)
        diveLaunchTimer = 2.2f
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
            enemiesDestroyedRun = 0
            shotsFiredRun = 0
            powerUpsCollectedRun = 0
            starsEarned = 0
            elapsedTime = 0f
            enemiesSinceLastDrop = 0
            deltaEnemiesDestroyed = 0
            deltaShotsFired = 0
            deltaPowerUpsCollected = 0
            deltaBossesDefeated = 0
            deltaMaxCombo = 0
        }
    }

    private fun spawnWaveEntities(meta: LevelMetadata, rebuildBunkers: Boolean) {
        enemies.clear()
        boss = null

        val rows = meta.rows
        val cols = meta.cols
        val topY = if (meta.isBoss) 0.25f else 0.13f
        val rowSpacing = 0.068f
        val marginX = 0.11f
        val spanX = 1f - marginX * 2f
        val colSpacing = if (cols > 1) spanX / (cols - 1) else 0f

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (!shouldPopulateCell(meta.formation, r, c, rows, cols)) continue
                val x = (marginX + c * colSpacing).coerceIn(0.09f, 0.91f)
                val vOffset = when (meta.formation) {
                    FormationKind.V_WING -> abs(c - (cols - 1) / 2f) * 0.022f
                    FormationKind.WAVE_COLUMNS -> sin(c * 0.9f) * 0.018f
                    else -> 0f
                }
                val y = (topY + r * rowSpacing + vOffset).coerceIn(0.11f, 0.48f)

                val roll = rng.nextFloat()
                val kind = when {
                    r == 0 && roll < meta.armoredRatio -> EnemyKind.ARMORED
                    roll < meta.armoredRatio * 0.65f -> EnemyKind.ARMORED
                    roll < meta.armoredRatio * 0.65f + meta.diverRatio -> EnemyKind.DIVER
                    roll < meta.armoredRatio * 0.65f + meta.diverRatio + meta.interceptorRatio -> EnemyKind.INTERCEPTOR
                    else -> EnemyKind.DRONE
                }

                val hp = when (kind) {
                    EnemyKind.ARMORED -> if (meta.number >= 50 || (isEndlessMode && endlessWave >= 7)) 3 else 2
                    EnemyKind.INTERCEPTOR -> 2
                    EnemyKind.DIVER -> if (meta.number >= 70 || (isEndlessMode && endlessWave >= 9)) 2 else 1
                    EnemyKind.DRONE -> 1
                }

                enemies.add(
                    EnemyState(
                        id = nextEntityId++,
                        kind = kind,
                        x = x,
                        y = y,
                        homeX = x,
                        homeY = y,
                        hp = hp,
                        maxHp = hp,
                        colorIndex = (r + c) % 5
                    )
                )
            }
        }

        // Guarantee at least 4 enemies in every wave
        if (enemies.size < 4) {
            for (c in 0 until 4) {
                val x = 0.2f + c * 0.2f
                enemies.add(
                    EnemyState(
                        id = nextEntityId++,
                        kind = EnemyKind.DRONE,
                        x = x,
                        y = topY,
                        homeX = x,
                        homeY = topY,
                        hp = 1,
                        maxHp = 1,
                        colorIndex = c % 5
                    )
                )
            }
        }

        initialEnemyCount = enemies.size

        if (meta.isBoss && meta.bossHp > 0) {
            boss = BossState(
                name = meta.bossName.ifBlank { "Vaisseau-Mère" },
                x = 0.5f,
                y = 0.14f,
                vx = 0.16f + (meta.chapter * 0.008f),
                hp = meta.bossHp,
                maxHp = meta.bossHp,
                attackPattern = 0,
                attackCooldown = 1.25f
            )
        }

        if (rebuildBunkers) {
            spawnBunkers()
        } else {
            repairBunkers(healAmount = 1)
        }
    }

    private fun shouldPopulateCell(
        formation: FormationKind,
        r: Int,
        c: Int,
        rows: Int,
        cols: Int
    ): Boolean {
        val mid = (cols - 1) / 2f
        return when (formation) {
            FormationKind.PHALANX -> true
            FormationKind.V_WING -> !(r == rows - 1 && abs(c - mid) > mid * 0.65f)
            FormationKind.DIAMOND -> abs(c - mid) + abs(r - (rows - 1) / 2f) <= (cols + rows) * 0.48f
            FormationKind.WAVE_COLUMNS -> (r + c) % 4 != 3 || r == 0
            FormationKind.FORTRESS -> !(r == 1 && c > 0 && c < cols - 1 && cols >= 6)
            FormationKind.PINCER -> !(r > 0 && abs(c - mid) < 0.7f && cols >= 5)
        }
    }

    private fun spawnBunkers() {
        bunkers.clear()
        val centers = listOf(0.20f, 0.50f, 0.80f)
        val segW = 0.052f
        val segH = 0.022f
        val bunkerY = 0.775f
        for (cx in centers) {
            for (s in -1..1) {
                bunkers.add(
                    ShieldBunkerState(
                        id = nextEntityId++,
                        x = cx + s * (segW + 0.004f),
                        y = bunkerY + if (s == 0) -0.006f else 0.004f,
                        width = segW,
                        height = segH,
                        hp = 3,
                        maxHp = 3
                    )
                )
            }
        }
    }

    private fun repairBunkers(healAmount: Int) {
        if (bunkers.isEmpty()) {
            spawnBunkers()
            return
        }
        for (i in bunkers.indices) {
            val b = bunkers[i]
            bunkers[i] = b.copy(hp = (b.hp + healAmount).coerceAtMost(b.maxHp))
        }
    }

    fun setPlayerTargetX(normalizedX: Float) {
        if (status != GameStatus.PLAYING) return
        if (waitingForFirstInput) {
            waitingForFirstInput = false
        }
        playerTargetX = normalizedX.coerceIn(0.07f, 0.93f)
    }

    fun movePlayerByDelta(deltaXNorm: Float) {
        if (status != GameStatus.PLAYING) return
        if (waitingForFirstInput) {
            waitingForFirstInput = false
        }
        val slowMult = if (activeEffects.containsKey(PowerUpKind.THRUSTER_JAM)) 0.55f else 1f
        playerTargetX = (playerTargetX + deltaXNorm * slowMult).coerceIn(0.07f, 0.93f)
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

    fun advanceEndlessWave() {
        if (!isEndlessMode || status != GameStatus.WAVE_CLEAR) return
        val wasBoss = levelMeta.isBoss
        endlessWave += 1
        levelMeta = LevelCatalog.endlessWaveLevel(endlessWave)
        resetRunState(fullReset = false)
        spawnWaveEntities(levelMeta, rebuildBunkers = wasBoss)
    }

    fun step(dtRaw: Float) {
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        updateParticles(dt)
        if (shakeIntensity > 0f) {
            shakeIntensity = (shakeIntensity - dt * 2.4f).coerceAtLeast(0f)
        }
        if (statusBannerTimer > 0f) {
            statusBannerTimer -= dt
            if (statusBannerTimer <= 0f) {
                statusBanner = null
                statusBannerIsMalus = false
            }
        }

        if (status != GameStatus.PLAYING) return
        elapsedTime += dt
        if (waitingForFirstInput) return

        // Smooth fighter movement toward target X
        val moveSpeed = if (activeEffects.containsKey(PowerUpKind.THRUSTER_JAM)) 2.1f else 5.8f
        val diff = playerTargetX - playerX
        val maxStep = moveSpeed * dt
        playerX = if (abs(diff) <= maxStep) playerTargetX else playerX + (if (diff > 0f) maxStep else -maxStep)
        playerX = playerX.coerceIn(0.07f, 0.93f)

        // Ally drone follows player
        val desiredDroneX = if (playerX > 0.80f) playerX - 0.085f else playerX + 0.085f
        allyDroneX += (desiredDroneX - allyDroneX) * (dt * 7f).coerceAtMost(1f)

        if (playerInvulnTimer > 0f) {
            playerInvulnTimer = (playerInvulnTimer - dt).coerceAtLeast(0f)
        }
        if (comboDecayTimer > 0f) {
            comboDecayTimer -= dt
            if (comboDecayTimer <= 0f) {
                combo = 0
            }
        }

        // Tick timed effects
        val expired = mutableListOf<PowerUpKind>()
        activeEffects.forEach { (kind, rem) ->
            val next = rem - dt
            if (next <= 0f) expired.add(kind) else activeEffects[kind] = next
        }
        expired.forEach { activeEffects.remove(it) }

        // Player auto-fire
        fireCooldown -= dt
        if (fireCooldown <= 0f) {
            firePlayerWeapons()
            val overheat = activeEffects.containsKey(PowerUpKind.OVERHEAT)
            fireCooldown = if (overheat) 0.37f else 0.21f
        }

        // Ally drone auto-fire
        if (activeEffects.containsKey(PowerUpKind.ALLY_DRONE)) {
            allyFireCooldown -= dt
            if (allyFireCooldown <= 0f) {
                projectiles.add(
                    ProjectileState(
                        id = nextEntityId++,
                        x = allyDroneX,
                        y = playerY - 0.045f,
                        vx = 0f,
                        vy = -1.18f,
                        fromPlayer = true,
                        damage = 1,
                        isPlasma = false,
                        isAlly = true
                    )
                )
                shotsFiredRun++
                deltaShotsFired++
                allyFireCooldown = 0.42f
            }
        }

        updateEnemies(dt)
        updateBoss(dt)
        updateProjectiles(dt)
        updateDrops(dt)
        checkWaveCompletion()
    }

    private fun firePlayerWeapons() {
        val isPlasma = activeEffects.containsKey(PowerUpKind.PLASMA_LASER)
        val isTriple = activeEffects.containsKey(PowerUpKind.TRIPLE_SHOT)
        val dmg = if (isPlasma) 2 else 1
        val speed = if (isPlasma) -1.35f else -1.18f

        if (isTriple) {
            projectiles.add(
                ProjectileState(nextEntityId++, playerX, playerY - 0.045f, 0f, speed, fromPlayer = true, damage = dmg, isPlasma = isPlasma)
            )
            projectiles.add(
                ProjectileState(nextEntityId++, playerX - 0.025f, playerY - 0.035f, -0.18f, speed * 0.96f, fromPlayer = true, damage = dmg, isPlasma = isPlasma)
            )
            projectiles.add(
                ProjectileState(nextEntityId++, playerX + 0.025f, playerY - 0.035f, 0.18f, speed * 0.96f, fromPlayer = true, damage = dmg, isPlasma = isPlasma)
            )
            shotsFiredRun += 3
            deltaShotsFired += 3
        } else {
            projectiles.add(
                ProjectileState(nextEntityId++, playerX, playerY - 0.045f, 0f, speed, fromPlayer = true, damage = dmg, isPlasma = isPlasma)
            )
            shotsFiredRun += 1
            deltaShotsFired += 1
        }
        onSoundEvent(GameSoundEvent.LaserFire)
    }

    private fun updateEnemies(dt: Float) {
        if (enemies.isEmpty()) return

        // Speed scales slightly up as fewer enemies remain
        val ratioRemaining = (enemies.size.toFloat() / initialEnemyCount.coerceAtLeast(1)).coerceIn(0.15f, 1f)
        val dynamicSpeed = levelMeta.enemySpeed * (1f + (1f - ratioRemaining) * 0.45f)

        var hitLeftEdge = false
        var hitRightEdge = false
        for (e in enemies) {
            if (!e.isDiving) {
                if (e.x <= 0.07f && formationDir < 0f) hitLeftEdge = true
                if (e.x >= 0.93f && formationDir > 0f) hitRightEdge = true
            }
        }

        val dropY = if (hitLeftEdge || hitRightEdge) {
            formationDir = -formationDir
            0.022f
        } else {
            0f
        }

        val toRemove = mutableSetOf<Int>()
        for (i in enemies.indices) {
            val e = enemies[i]
            val flash = (e.hitFlash - dt * 5f).coerceAtLeast(0f)
            if (e.isDiving) {
                val nextTimer = e.diveTimer + dt
                val nextY = e.y + dt * 0.42f
                val nextX = (e.diveStartX + sin(nextTimer * 5.2f + e.divePhase) * 0.13f).coerceIn(0.06f, 0.94f)
                if (nextY >= playerY - 0.035f && abs(nextX - playerX) < 0.065f) {
                    damagePlayer()
                    spawnExplosion(nextX, nextY, theme.explosiveColor, 10)
                    toRemove.add(e.id)
                } else if (nextY > 1.04f) {
                    // Return diver to top formation
                    enemies[i] = e.copy(
                        x = e.homeX.coerceIn(0.09f, 0.91f),
                        y = 0.11f,
                        isDiving = false,
                        diveTimer = 0f,
                        hitFlash = flash
                    )
                } else {
                    enemies[i] = e.copy(x = nextX, y = nextY, diveTimer = nextTimer, hitFlash = flash)
                }
            } else {
                val nextX = (e.x + formationDir * dynamicSpeed * dt).coerceIn(0.06f, 0.94f)
                val nextY = e.y + dropY
                val updated = e.copy(x = nextX, y = nextY, homeX = nextX, homeY = nextY, hitFlash = flash)
                enemies[i] = updated

                // Destroy bunker if enemies descend into it
                bunkers.removeAll { b -> abs(b.x - nextX) < b.width && abs(b.y - nextY) < 0.035f }

                // Check breach of player defense line
                if (nextY >= playerY - 0.045f) {
                    damagePlayer()
                    enemies[i] = updated.copy(y = 0.16f, homeY = 0.16f)
                }
            }
        }
        if (toRemove.isNotEmpty()) {
            enemies.removeAll { it.id in toRemove }
        }

        // Launch diver scouts periodically
        diveLaunchTimer -= dt
        if (diveLaunchTimer <= 0f) {
            val candidates = enemies.indices.filter { enemies[it].kind == EnemyKind.DIVER && !enemies[it].isDiving }
            if (candidates.isNotEmpty()) {
                val idx = candidates[rng.nextInt(candidates.size)]
                val diver = enemies[idx]
                enemies[idx] = diver.copy(
                    isDiving = true,
                    diveTimer = 0f,
                    diveStartX = diver.x,
                    divePhase = rng.nextFloat() * (2f * PI.toFloat())
                )
            }
            diveLaunchTimer = (2.6f - (levelMeta.number.coerceAtMost(120) / 120f) * 1.1f).coerceIn(1.2f, 2.6f)
        }

        // Enemy shooting
        enemyFireTimer -= dt
        if (enemyFireTimer <= 0f && enemies.isNotEmpty()) {
            val shooter = enemies[rng.nextInt(enemies.size)]
            val bulletSpeed = if (shooter.kind == EnemyKind.INTERCEPTOR) 0.56f else 0.44f
            val aimVx = if (shooter.kind == EnemyKind.INTERCEPTOR) {
                ((playerX - shooter.x) * 0.42f).coerceIn(-0.18f, 0.18f)
            } else {
                0f
            }
            projectiles.add(
                ProjectileState(
                    id = nextEntityId++,
                    x = shooter.x,
                    y = shooter.y + 0.03f,
                    vx = aimVx,
                    vy = bulletSpeed,
                    fromPlayer = false,
                    damage = 1
                )
            )
            enemyFireTimer = levelMeta.enemyFireInterval * (0.8f + rng.nextFloat() * 0.4f)
        }
    }

    private fun updateBoss(dt: Float) {
        val current = boss ?: return
        val nextPhase = current.phase + dt
        var nextX = current.x + current.vx * dt
        var nextVx = current.vx
        if (nextX < 0.18f) {
            nextX = 0.18f
            nextVx = abs(nextVx)
        } else if (nextX > 0.82f) {
            nextX = 0.82f
            nextVx = -abs(nextVx)
        }
        val nextY = 0.14f + sin(nextPhase * 1.6f) * 0.015f
        val nextFlash = (current.hitFlash - dt * 5f).coerceAtLeast(0f)
        var nextCd = current.attackCooldown - dt
        var nextPattern = current.attackPattern

        if (nextCd <= 0f) {
            fireBossPattern(nextX, nextY, nextPattern)
            nextPattern = (nextPattern + 1) % 3
            val enraged = current.hp <= current.maxHp / 2
            nextCd = if (enraged) 1.05f else 1.45f
        }

        boss = current.copy(
            x = nextX,
            y = nextY,
            vx = nextVx,
            attackPattern = nextPattern,
            attackCooldown = nextCd,
            hitFlash = nextFlash,
            phase = nextPhase
        )
    }

    private fun fireBossPattern(bx: Float, by: Float, pattern: Int) {
        onSoundEvent(GameSoundEvent.BossAttack)
        when (pattern) {
            0 -> {
                // 3-way fan spread
                val angles = listOf(-0.22f, 0f, 0.22f)
                for (vx in angles) {
                    projectiles.add(ProjectileState(nextEntityId++, bx, by + 0.05f, vx, 0.48f, fromPlayer = false))
                }
            }
            1 -> {
                // Twin aimed bolts toward player
                val dx = ((playerX - bx) * 0.65f).coerceIn(-0.28f, 0.28f)
                projectiles.add(ProjectileState(nextEntityId++, bx - 0.055f, by + 0.045f, dx, 0.54f, fromPlayer = false))
                projectiles.add(ProjectileState(nextEntityId++, bx + 0.055f, by + 0.045f, dx, 0.54f, fromPlayer = false))
            }
            else -> {
                // 4-shot curtain with clear gaps
                val offsets = listOf(-0.10f, -0.035f, 0.035f, 0.10f)
                for (ox in offsets) {
                    projectiles.add(ProjectileState(nextEntityId++, (bx + ox).coerceIn(0.08f, 0.92f), by + 0.05f, ox * 0.45f, 0.46f, fromPlayer = false))
                }
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        val removeIds = mutableSetOf<Int>()

        for (i in projectiles.indices) {
            val p = projectiles[i]
            val nx = p.x + p.vx * dt
            val ny = p.y + p.vy * dt
            if (ny < -0.04f || ny > 1.04f || nx < -0.04f || nx > 1.04f) {
                removeIds.add(p.id)
                continue
            }
            projectiles[i] = p.copy(x = nx, y = ny)

            // Bunker collision (enemy shots damage bunkers; player shots pass cleanly over/through friendly shields)
            if (!p.fromPlayer) {
                val bunkerIdx = bunkers.indexOfFirst { b ->
                    abs(nx - b.x) <= b.width * 0.55f && abs(ny - b.y) <= b.height * 0.85f
                }
                if (bunkerIdx >= 0) {
                    val b = bunkers[bunkerIdx]
                    val nextHp = b.hp - 1
                    spawnExplosion(nx, ny, theme.shieldColor, 5)
                    if (nextHp <= 0) bunkers.removeAt(bunkerIdx) else bunkers[bunkerIdx] = b.copy(hp = nextHp)
                    removeIds.add(p.id)
                    continue
                }

                // Player collision
                if (abs(nx - playerX) < 0.048f && abs(ny - playerY) < 0.038f) {
                    removeIds.add(p.id)
                    damagePlayer()
                    continue
                }
            } else {
                // Player projectile vs Enemies
                val enemyIdx = enemies.indexOfFirst { e ->
                    abs(nx - e.x) < 0.046f && abs(ny - e.y) < 0.036f
                }
                if (enemyIdx >= 0) {
                    val e = enemies[enemyIdx]
                    val nextHp = e.hp - p.damage
                    if (!p.isPlasma) {
                        removeIds.add(p.id)
                    }
                    if (nextHp <= 0) {
                        enemies.removeAt(enemyIdx)
                        onEnemyDestroyed(e)
                    } else {
                        enemies[enemyIdx] = e.copy(hp = nextHp, hitFlash = 1f)
                        onSoundEvent(GameSoundEvent.ArmorClang)
                        onHapticLight()
                        spawnExplosion(e.x, e.y, theme.armorColor, 4)
                    }
                    continue
                }

                // Player projectile vs Boss
                val currentBoss = boss
                if (currentBoss != null &&
                    abs(nx - currentBoss.x) < 0.13f &&
                    abs(ny - currentBoss.y) < 0.058f
                ) {
                    removeIds.add(p.id)
                    val nextHp = currentBoss.hp - p.damage
                    spawnExplosion(nx, ny, theme.accentSecondary, 6)
                    if (nextHp <= 0) {
                        boss = null
                        onBossDestroyed(currentBoss)
                    } else {
                        boss = currentBoss.copy(hp = nextHp, hitFlash = 1f)
                        score += (35 * levelMeta.scoreMultiplier).toInt()
                        bestScore = max(bestScore, score)
                        onSoundEvent(GameSoundEvent.BossHit)
                        onHapticLight()
                    }
                }
            }
        }

        if (removeIds.isNotEmpty()) {
            projectiles.removeAll { it.id in removeIds }
        }
    }

    private fun onEnemyDestroyed(e: EnemyState) {
        combo += 1
        comboDecayTimer = 2.6f
        maxComboRun = max(maxComboRun, combo)
        deltaMaxCombo = max(deltaMaxCombo, combo)
        enemiesDestroyedRun += 1
        deltaEnemiesDestroyed += 1

        val basePts = when (e.kind) {
            EnemyKind.DRONE -> 100
            EnemyKind.DIVER -> 140
            EnemyKind.INTERCEPTOR -> 160
            EnemyKind.ARMORED -> 190
        }
        val comboMult = 1f + ((combo - 1).coerceAtMost(10) * 0.10f)
        score += (basePts * comboMult * levelMeta.scoreMultiplier).toInt()
        bestScore = max(bestScore, score)

        val col = theme.brickPalette.getOrElse(e.colorIndex) { theme.accentPrimary }
        spawnExplosion(e.x, e.y, col, 12)
        onSoundEvent(GameSoundEvent.EnemyHit(combo, destroyed = true))
        onHapticLight()

        enemiesSinceLastDrop += 1
        val dropChance = when {
            enemiesSinceLastDrop >= 6 -> 1f
            e.kind == EnemyKind.ARMORED || e.kind == EnemyKind.INTERCEPTOR -> 0.36f
            else -> 0.16f
        }
        if (rng.nextFloat() < dropChance) {
            enemiesSinceLastDrop = 0
            spawnDrop(e.x, e.y)
        }
    }

    private fun onBossDestroyed(defeated: BossState) {
        val bonus = (1600 + levelMeta.chapter * 250) * levelMeta.scoreMultiplier
        score += bonus.toInt()
        bestScore = max(bestScore, score)
        deltaBossesDefeated += 1
        shakeIntensity = 1.0f
        spawnExplosion(defeated.x, defeated.y, theme.highlightGold, 32)
        spawnExplosion(defeated.x - 0.06f, defeated.y, theme.accentSecondary, 18)
        spawnExplosion(defeated.x + 0.06f, defeated.y, theme.accentPrimary, 18)
        onSoundEvent(GameSoundEvent.BossHit)
        onHapticHeavy()
    }

    private fun spawnDrop(x: Float, y: Float) {
        val isMalus = rng.nextFloat() < 0.24f
        val kind = if (isMalus) {
            if (rng.nextBoolean()) PowerUpKind.OVERHEAT else PowerUpKind.THRUSTER_JAM
        } else {
            val roll = rng.nextFloat()
            when {
                roll < 0.30f -> PowerUpKind.TRIPLE_SHOT
                roll < 0.56f -> PowerUpKind.PLASMA_LASER
                roll < 0.78f -> PowerUpKind.ENERGY_SHIELD
                else -> PowerUpKind.ALLY_DRONE
            }
        }
        drops.add(
            PowerUpDropState(
                id = nextEntityId++,
                kind = kind,
                x = x.coerceIn(0.08f, 0.92f),
                y = y,
                vy = 0.24f
            )
        )
    }

    private fun updateDrops(dt: Float) {
        val removeIds = mutableSetOf<Int>()
        for (i in drops.indices) {
            val d = drops[i]
            val ny = d.y + d.vy * dt
            if (ny > 1.04f) {
                removeIds.add(d.id)
                continue
            }
            drops[i] = d.copy(y = ny)
            if (abs(d.x - playerX) < 0.068f && abs(ny - playerY) < 0.052f) {
                removeIds.add(d.id)
                applyPowerUp(d.kind)
            }
        }
        if (removeIds.isNotEmpty()) {
            drops.removeAll { it.id in removeIds }
        }
    }

    private fun applyPowerUp(kind: PowerUpKind) {
        if (!kind.isMalus) {
            powerUpsCollectedRun += 1
            deltaPowerUpsCollected += 1
            score += (120 * levelMeta.scoreMultiplier).toInt()
            bestScore = max(bestScore, score)
        }

        if (kind == PowerUpKind.ENERGY_SHIELD) {
            shieldCharges = (shieldCharges + 1).coerceAtMost(2)
        } else {
            activeEffects[kind] = kind.durationSec
        }

        statusBanner = if (kind.isMalus) "MALUS : ${kind.title} !" else "BONUS : ${kind.title} !"
        statusBannerIsMalus = kind.isMalus
        statusBannerTimer = 2.0f

        onSoundEvent(GameSoundEvent.PowerUpCollected(kind.isMalus))
        if (kind.isMalus) onHapticMedium() else onHapticLight()
        spawnExplosion(
            playerX,
            playerY - 0.02f,
            if (kind.isMalus) Color(0xFFFF3B5C) else theme.positiveAccent,
            10
        )
    }

    private fun damagePlayer() {
        if (playerInvulnTimer > 0f || status != GameStatus.PLAYING) return

        if (shieldCharges > 0) {
            shieldCharges -= 1
            playerInvulnTimer = 0.85f
            shakeIntensity = 0.45f
            statusBanner = "Bouclier Énergie activé !"
            statusBannerIsMalus = false
            statusBannerTimer = 1.6f
            spawnExplosion(playerX, playerY, theme.shieldColor, 14)
            onSoundEvent(GameSoundEvent.ShieldDeflect)
            onHapticMedium()
            return
        }

        lives -= 1
        combo = 0
        playerInvulnTimer = 1.55f
        shakeIntensity = 0.85f
        spawnExplosion(playerX, playerY, theme.explosiveColor, 20)
        onSoundEvent(GameSoundEvent.LifeLost)
        onHapticHeavy()

        if (lives <= 0) {
            status = GameStatus.GAME_OVER
            if (isEndlessMode) {
                onEndlessGameOver(
                    score,
                    endlessWave,
                    enemiesDestroyedRun,
                    shotsFiredRun,
                    maxComboRun,
                    powerUpsCollectedRun
                )
            }
        } else {
            statusBanner = "Coque touchée ! ($lives vies)"
            statusBannerIsMalus = true
            statusBannerTimer = 1.6f
        }
    }

    private fun checkWaveCompletion() {
        if (status != GameStatus.PLAYING) return
        if (enemies.isNotEmpty() || boss != null) return

        if (isEndlessMode) {
            val completed = endlessWave
            val wasBoss = levelMeta.isBoss
            val bossName = levelMeta.bossName
            val bonusScore = (if (wasBoss) 1200 else 450) + completed * 90
            score += bonusScore
            bestScore = max(bestScore, score)

            val rewardText = when {
                wasBoss && lives < maxLives -> {
                    lives = (lives + 1).coerceAtMost(maxLives)
                    "+1 Vie & Boucliers réparés"
                }
                wasBoss -> {
                    shieldCharges = (shieldCharges + 1).coerceAtMost(2)
                    "+1 Bouclier Énergie & Bunkers réparés"
                }
                completed % 2 == 0 -> {
                    shieldCharges = (shieldCharges + 1).coerceAtMost(2)
                    "+1 Bouclier Énergie"
                }
                else -> "Bunkers renforcés (+1 PV)"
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
            projectiles.clear()
            drops.clear()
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
            projectiles.clear()
            drops.clear()
            onSoundEvent(GameSoundEvent.Victory)
            onHapticMedium()
            onLevelVictory(
                levelMeta.number,
                starsEarned,
                score,
                enemiesDestroyedRun,
                shotsFiredRun,
                maxComboRun,
                powerUpsCollectedRun,
                levelMeta.isBoss
            )
        }
    }

    private fun spawnExplosion(x: Float, y: Float, color: Color, count: Int) {
        for (i in 0 until count) {
            if (particles.size >= 140) break
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 0.08f + rng.nextFloat() * 0.28f
            val life = 0.28f + rng.nextFloat() * 0.34f
            particles.add(
                ParticleState(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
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
                it.set(
                    p.copy(
                        x = p.x + p.vx * dt,
                        y = p.y + p.vy * dt,
                        life = nextLife
                    )
                )
            }
        }
    }

    fun drainIncrementalStats(): IncrementalStatsDelta {
        val delta = IncrementalStatsDelta(
            enemiesDestroyed = deltaEnemiesDestroyed,
            shotsFired = deltaShotsFired,
            powerUpsCollected = deltaPowerUpsCollected,
            bossesDefeated = deltaBossesDefeated,
            maxCombo = deltaMaxCombo
        )
        deltaEnemiesDestroyed = 0
        deltaShotsFired = 0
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
            put("playerX", playerX.toDouble())
            put("combo", combo)
            put("maxComboRun", maxComboRun)
            put("enemiesDestroyedRun", enemiesDestroyedRun)
            put("shotsFiredRun", shotsFiredRun)
            put("powerUpsCollectedRun", powerUpsCollectedRun)
            put("initialEnemyCount", initialEnemyCount)
            put("formationDir", formationDir.toDouble())

            if (!isBetweenWaves) {
                val enemiesArr = JSONArray()
                for (e in enemies) {
                    enemiesArr.put(
                        JSONObject().apply {
                            put("kind", e.kind.name)
                            put("x", e.x.toDouble())
                            put("y", e.y.toDouble())
                            put("homeX", e.homeX.toDouble())
                            put("homeY", e.homeY.toDouble())
                            put("hp", e.hp)
                            put("maxHp", e.maxHp)
                            put("colorIndex", e.colorIndex)
                        }
                    )
                }
                put("enemies", enemiesArr)

                boss?.let { b ->
                    put(
                        "boss",
                        JSONObject().apply {
                            put("name", b.name)
                            put("x", b.x.toDouble())
                            put("y", b.y.toDouble())
                            put("vx", b.vx.toDouble())
                            put("hp", b.hp)
                            put("maxHp", b.maxHp)
                            put("attackPattern", b.attackPattern)
                        }
                    )
                }
            }

            val bunkersArr = JSONArray()
            for (b in bunkers) {
                bunkersArr.put(
                    JSONObject().apply {
                        put("x", b.x.toDouble())
                        put("y", b.y.toDouble())
                        put("w", b.width.toDouble())
                        put("h", b.height.toDouble())
                        put("hp", b.hp)
                        put("maxHp", b.maxHp)
                    }
                )
            }
            put("bunkers", bunkersArr)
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
            playerX = root.optDouble("playerX", 0.5).toFloat().coerceIn(0.07f, 0.93f)
            playerTargetX = playerX
            combo = root.optInt("combo", 0).coerceAtLeast(0)
            maxComboRun = root.optInt("maxComboRun", 0).coerceAtLeast(0)
            enemiesDestroyedRun = root.optInt("enemiesDestroyedRun", 0).coerceAtLeast(0)
            shotsFiredRun = root.optInt("shotsFiredRun", 0).coerceAtLeast(0)
            powerUpsCollectedRun = root.optInt("powerUpsCollectedRun", 0).coerceAtLeast(0)
            formationDir = root.optDouble("formationDir", 1.0).toFloat().let { if (it < 0f) -1f else 1f }

            bunkers.clear()
            val bunkersArr = root.optJSONArray("bunkers")
            if (bunkersArr != null && bunkersArr.length() > 0) {
                for (i in 0 until bunkersArr.length()) {
                    val obj = bunkersArr.getJSONObject(i)
                    bunkers.add(
                        ShieldBunkerState(
                            id = nextEntityId++,
                            x = obj.optDouble("x", 0.5).toFloat(),
                            y = obj.optDouble("y", 0.775).toFloat(),
                            width = obj.optDouble("w", 0.052).toFloat(),
                            height = obj.optDouble("h", 0.022).toFloat(),
                            hp = obj.optInt("hp", 3).coerceAtLeast(1),
                            maxHp = obj.optInt("maxHp", 3).coerceAtLeast(1)
                        )
                    )
                }
            } else {
                spawnBunkers()
            }

            if (freshWave) {
                spawnWaveEntities(levelMeta, rebuildBunkers = false)
            } else {
                enemies.clear()
                val enemiesArr = root.optJSONArray("enemies")
                if (enemiesArr != null) {
                    for (i in 0 until enemiesArr.length()) {
                        val obj = enemiesArr.getJSONObject(i)
                        val kind = runCatching {
                            EnemyKind.valueOf(obj.optString("kind", EnemyKind.DRONE.name))
                        }.getOrDefault(EnemyKind.DRONE)
                        val x = obj.optDouble("x", 0.5).toFloat().coerceIn(0.07f, 0.93f)
                        val y = obj.optDouble("y", 0.2).toFloat().coerceIn(0.1f, 0.7f)
                        enemies.add(
                            EnemyState(
                                id = nextEntityId++,
                                kind = kind,
                                x = x,
                                y = y,
                                homeX = obj.optDouble("homeX", x.toDouble()).toFloat(),
                                homeY = obj.optDouble("homeY", y.toDouble()).toFloat(),
                                hp = obj.optInt("hp", 1).coerceAtLeast(1),
                                maxHp = obj.optInt("maxHp", 1).coerceAtLeast(1),
                                colorIndex = obj.optInt("colorIndex", 0)
                            )
                        )
                    }
                }
                initialEnemyCount = root.optInt("initialEnemyCount", enemies.size).coerceAtLeast(enemies.size.coerceAtLeast(1))

                val bossObj = root.optJSONObject("boss")
                boss = if (bossObj != null) {
                    BossState(
                        name = bossObj.optString("name", levelMeta.bossName.ifBlank { "Vaisseau-Mère" }),
                        x = bossObj.optDouble("x", 0.5).toFloat().coerceIn(0.18f, 0.82f),
                        y = bossObj.optDouble("y", 0.14).toFloat(),
                        vx = bossObj.optDouble("vx", 0.18).toFloat(),
                        hp = bossObj.optInt("hp", levelMeta.bossHp.coerceAtLeast(10)).coerceAtLeast(1),
                        maxHp = bossObj.optInt("maxHp", levelMeta.bossHp.coerceAtLeast(10)).coerceAtLeast(1),
                        attackPattern = bossObj.optInt("attackPattern", 0)
                    )
                } else {
                    null
                }

                if (enemies.isEmpty() && boss == null) {
                    spawnWaveEntities(levelMeta, rebuildBunkers = false)
                }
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

        return GameRenderSnapshot(
            levelMeta = levelMeta,
            status = status,
            waitingForFirstInput = waitingForFirstInput,
            isEndlessMode = isEndlessMode,
            endlessWave = endlessWave,
            playerX = playerX,
            playerY = playerY,
            playerInvulnTimer = playerInvulnTimer,
            lives = lives,
            maxLives = maxLives,
            shieldCharges = shieldCharges,
            activeEffects = effectsList,
            allyDroneActive = activeEffects.containsKey(PowerUpKind.ALLY_DRONE),
            allyDroneX = allyDroneX,
            enemies = enemies.toList(),
            initialEnemyCount = initialEnemyCount,
            boss = boss,
            projectiles = projectiles.toList(),
            bunkers = bunkers.toList(),
            drops = drops.toList(),
            particles = particles.toList(),
            score = score,
            bestScore = bestScore,
            combo = combo,
            maxComboRun = maxComboRun,
            enemiesDestroyedRun = enemiesDestroyedRun,
            shotsFiredRun = shotsFiredRun,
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
