package re.ekho.gaming.viperflux.engine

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
        coresAbsorbed: Int,
        portalsUsed: Int,
        maxLength: Int,
        maxCombo: Int,
        powerUpsCollected: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        coresAbsorbed: Int,
        portalsUsed: Int,
        maxLength: Int,
        maxCombo: Int,
        powerUpsCollected: Int
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    private val onEndlessWaveCleared: (
        wave: Int,
        score: Int,
        isBossWave: Boolean
    ) -> Unit = { _, _, _ -> }
) {
    private val rnd = Random(System.nanoTime())

    private var theme: GameTheme = GameThemes.SolarTempest
    private var status: GameStatus = GameStatus.PLAYING
    private var isEndlessMode: Boolean = false
    private var levelMeta: LevelMetadata = LevelCatalog.metadataFor(1)
    private var endlessWave: Int = 1
    private var endlessArchetype: EndlessWaveArchetype = LevelCatalog.endlessArchetypeForWave(1)
    private var endlessWaveSummary: EndlessWaveSummary? = null

    private var walls: Set<GridPoint> = emptySet()
    private var portals: List<PortalPair> = emptyList()
    private val snake = ArrayDeque<GridPoint>()
    private var previousSnake: List<GridPoint> = emptyList()
    private var direction: Direction = Direction.RIGHT
    private val directionQueue = ArrayDeque<Direction>()

    private val cores = mutableListOf<EnergyCore>()
    private val pickups = mutableListOf<BoardPickup>()
    private val particles = mutableListOf<ParticleFx>()
    private val floatingTexts = mutableListOf<FloatingScoreText>()

    private var score: Int = 0
    private var bestScore: Int = 0
    private var lives: Int = 3
    private val maxLives: Int = 3
    private var coresCollected: Int = 0
    private var targetCores: Int = 10
    private var bossHp: Int = 0
    private var bossMaxHp: Int = 0
    private var bossHitFlash: Float = 0f
    private var starsEarned: Int = 0

    private var hasShield: Boolean = false
    private var slowTimer: Float = 0f
    private var magnetTimer: Float = 0f
    private var doubleScoreTimer: Float = 0f
    private var overloadTimer: Float = 0f
    private var invulnTimer: Float = 0f
    private var comboTimer: Float = 0f
    private var comboCount: Int = 0

    private var waitingForFirstInput: Boolean = true
    private var moveAccumulator: Float = 0f
    private var baseStepInterval: Float = 0.19f
    private var pickupSpawnTimer: Float = 4.5f
    private var nextPickupId: Int = 1
    private var screenShake: Float = 0f

    // Run totals (for victory / game over callbacks)
    private var runCoresAbsorbed: Int = 0
    private var runPortalsUsed: Int = 0
    private var runMaxLength: Int = 3
    private var runMaxCombo: Int = 0
    private var runPowerUpsCollected: Int = 0

    // Incremental deltas (drained on live flush)
    private var deltaCores: Int = 0
    private var deltaPortals: Int = 0
    private var deltaPowerUps: Int = 0
    private var deltaBossesDefeated: Int = 0
    private var deltaMaxLength: Int = 0
    private var deltaMaxCombo: Int = 0

    init {
        startCampaignLevel(1)
    }

    fun updateTheme(newTheme: GameTheme) {
        theme = newTheme
    }

    fun startCampaignLevel(levelNumber: Int, bestForLevel: Int = 0) {
        isEndlessMode = false
        levelMeta = LevelCatalog.metadataFor(levelNumber)
        endlessWave = 1
        endlessWaveSummary = null
        bestScore = bestForLevel
        score = 0
        lives = maxLives
        starsEarned = 0
        resetRunCounters()
        setupArena(
            patternIndex = levelMeta.wallPatternIndex,
            portalCount = levelMeta.portalCount,
            targetCoreCount = levelMeta.targetCores,
            initialBossHp = levelMeta.bossHp,
            stepInterval = levelMeta.baseStepInterval
        )
        status = GameStatus.PLAYING
    }

    fun startEndlessRun(highScore: Int = 0) {
        isEndlessMode = true
        endlessWave = 1
        endlessWaveSummary = null
        bestScore = highScore
        score = 0
        lives = maxLives
        starsEarned = 0
        resetRunCounters()
        setupEndlessWave(1)
        status = GameStatus.PLAYING
    }

    private fun setupEndlessWave(wave: Int) {
        endlessWave = wave.coerceAtLeast(1)
        endlessArchetype = LevelCatalog.endlessArchetypeForWave(endlessWave)
        levelMeta = LevelMetadata(
            number = endlessWave,
            chapter = ((endlessWave - 1) % 12) + 1,
            title = endlessArchetype.title,
            isBoss = endlessArchetype.isBossWave,
            bossName = if (endlessArchetype.isBossWave) endlessArchetype.title else "",
            targetCores = endlessArchetype.targetCores,
            bossHp = endlessArchetype.bossHp,
            baseStepInterval = (0.195f / endlessArchetype.speedMultiplier).coerceIn(0.095f, 0.20f),
            twoStarScore = 1000,
            threeStarScore = 2000,
            wallPatternIndex = endlessArchetype.wallPatternIndex,
            portalCount = endlessArchetype.portalCount
        )
        setupArena(
            patternIndex = endlessArchetype.wallPatternIndex,
            portalCount = endlessArchetype.portalCount,
            targetCoreCount = endlessArchetype.targetCores,
            initialBossHp = endlessArchetype.bossHp,
            stepInterval = levelMeta.baseStepInterval
        )
    }

    private fun resetRunCounters() {
        runCoresAbsorbed = 0
        runPortalsUsed = 0
        runMaxLength = LevelCatalog.INITIAL_SNAKE.size
        runMaxCombo = 0
        runPowerUpsCollected = 0
        deltaCores = 0
        deltaPortals = 0
        deltaPowerUps = 0
        deltaBossesDefeated = 0
        deltaMaxLength = 0
        deltaMaxCombo = 0
    }

    private fun setupArena(
        patternIndex: Int,
        portalCount: Int,
        targetCoreCount: Int,
        initialBossHp: Int,
        stepInterval: Float
    ) {
        walls = LevelCatalog.wallsForPattern(patternIndex)
        portals = LevelCatalog.portalsForLayout(portalCount, walls)
        targetCores = targetCoreCount
        coresCollected = 0
        bossHp = initialBossHp
        bossMaxHp = initialBossHp
        bossHitFlash = 0f
        baseStepInterval = stepInterval
        hasShield = false
        slowTimer = 0f
        magnetTimer = 0f
        doubleScoreTimer = 0f
        overloadTimer = 0f
        invulnTimer = 0f
        comboTimer = 0f
        comboCount = 0
        moveAccumulator = 0f
        pickupSpawnTimer = 4.2f
        screenShake = 0f
        particles.clear()
        floatingTexts.clear()
        pickups.clear()
        cores.clear()
        resetSnakeToSpawn()
        ensureCoresPresent()
    }

    private fun resetSnakeToSpawn() {
        snake.clear()
        LevelCatalog.INITIAL_SNAKE.forEach { snake.addLast(it) }
        previousSnake = snake.toList()
        direction = Direction.RIGHT
        directionQueue.clear()
        moveAccumulator = 0f
        waitingForFirstInput = true
    }

    fun setDirection(newDir: Direction) {
        if (status != GameStatus.PLAYING) return
        if (waitingForFirstInput) {
            // Prevent instant 180-degree self-collision into the initial neck on the first gesture
            if (newDir == direction.opposite()) return
            direction = newDir
            directionQueue.clear()
            waitingForFirstInput = false
            return
        }
        val referenceDir = directionQueue.lastOrNull() ?: direction
        if (newDir == referenceDir || newDir == referenceDir.opposite()) return
        if (directionQueue.size < 2) {
            directionQueue.addLast(newDir)
        } else {
            directionQueue.removeLast()
            directionQueue.addLast(newDir)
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

    fun advanceEndlessWave(): Boolean {
        if (!isEndlessMode || status != GameStatus.WAVE_CLEAR) return false
        endlessWaveSummary = null
        setupEndlessWave(endlessWave + 1)
        status = GameStatus.PLAYING
        return true
    }

    fun currentStepInterval(): Float {
        var interval = baseStepInterval
        if (slowTimer > 0f) interval *= 1.42f
        if (overloadTimer > 0f) interval *= 0.72f
        return interval.coerceIn(0.072f, 0.34f)
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        updateEffects(dt)

        if (status != GameStatus.PLAYING) return
        if (waitingForFirstInput) return

        // Update active timers
        if (slowTimer > 0f) slowTimer = (slowTimer - dt).coerceAtLeast(0f)
        if (magnetTimer > 0f) magnetTimer = (magnetTimer - dt).coerceAtLeast(0f)
        if (doubleScoreTimer > 0f) doubleScoreTimer = (doubleScoreTimer - dt).coerceAtLeast(0f)
        if (overloadTimer > 0f) overloadTimer = (overloadTimer - dt).coerceAtLeast(0f)
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (comboTimer > 0f) {
            comboTimer = (comboTimer - dt).coerceAtLeast(0f)
            if (comboTimer <= 0f) comboCount = 0
        }

        // Tick pickups TTL & spawn new pickups
        if (pickups.isNotEmpty()) {
            for (i in pickups.indices) {
                pickups[i] = pickups[i].copy(ttl = pickups[i].ttl - dt)
            }
            pickups.removeAll { it.ttl <= 0f }
        }
        pickupSpawnTimer -= dt
        if (pickupSpawnTimer <= 0f) {
            pickupSpawnTimer = 5.2f + rnd.nextFloat() * 3.0f
            if (pickups.size < 2) {
                spawnRandomPickup()
            }
        }

        val interval = currentStepInterval()
        moveAccumulator += dt
        while (moveAccumulator >= interval && status == GameStatus.PLAYING && !waitingForFirstInput) {
            moveAccumulator -= interval
            advanceSnakeOneCell()
        }
    }

    private fun updateEffects(dt: Float) {
        if (screenShake > 0f) screenShake = (screenShake - dt * 1.8f).coerceAtLeast(0f)
        if (bossHitFlash > 0f) bossHitFlash = (bossHitFlash - dt * 2.5f).coerceAtLeast(0f)

        for (i in particles.lastIndex downTo 0) {
            val p = particles[i]
            val nl = p.life - dt
            if (nl <= 0f) {
                particles.removeAt(i)
            } else {
                particles[i] = p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    life = nl
                )
            }
        }

        for (i in floatingTexts.lastIndex downTo 0) {
            val ft = floatingTexts[i]
            val nl = ft.life - dt
            if (nl <= 0f) {
                floatingTexts.removeAt(i)
            } else {
                floatingTexts[i] = ft.copy(
                    y = ft.y - 1.2f * dt,
                    life = nl
                )
            }
        }
    }

    private fun advanceSnakeOneCell() {
        previousSnake = snake.toList()
        if (directionQueue.isNotEmpty()) {
            val queued = directionQueue.removeFirst()
            if (queued != direction.opposite()) {
                direction = queued
            }
        }

        val head = snake.first()
        var nextPos = GridPoint(head.col + direction.dx, head.row + direction.dy)

        // Check collision with bounds, walls, or body (tail tip will move unless growing)
        val tailTip = snake.last()
        val bodyWithoutTail = snake.dropLast(1)
        val willHitHazard = isOutOfBounds(nextPos) ||
            nextPos in walls ||
            (invulnTimer <= 0f && nextPos in bodyWithoutTail)

        if (willHitHazard) {
            if (hasShield) {
                consumeShieldAndRecover(head, bodyWithoutTail)
                return
            }
            handleCrash(head)
            return
        }

        // Check portal warp
        val warped = findPortalExit(nextPos)
        if (warped != null) {
            nextPos = warped
            runPortalsUsed++
            deltaPortals++
            onSoundEvent(GameSoundEvent.PortalWarp)
            onHapticLight()
            spawnBurst(nextPos, theme.accentSecondary, 12)
        }

        // Advance snake
        snake.addFirst(nextPos)

        // Check direct core absorption
        val directCoreIdx = cores.indexOfFirst { it.pos == nextPos }
        var grew = false
        if (directCoreIdx >= 0) {
            val core = cores.removeAt(directCoreIdx)
            absorbCore(core)
            grew = true
        } else if (nextPos == tailTip) {
            // Moving cleanly into the vacating tail cell is allowed
        }

        if (!grew) {
            snake.removeLast()
        }

        // Magnet absorption (radius <= 2 Manhattan distance)
        if (magnetTimer > 0f && status == GameStatus.PLAYING) {
            val attracted = cores.filter { c ->
                abs(c.pos.col - nextPos.col) + abs(c.pos.row - nextPos.row) <= 2
            }
            if (attracted.isNotEmpty()) {
                cores.removeAll(attracted.toSet())
                attracted.forEach { core ->
                    // Grow slightly for each attracted core
                    snake.addLast(snake.last())
                    absorbCore(core)
                }
            }
        }

        // Check pickup collision
        val pickupIdx = pickups.indexOfFirst { it.pos == nextPos }
        if (pickupIdx >= 0) {
            val pickup = pickups.removeAt(pickupIdx)
            applyPickup(pickup)
        }

        // Track max length
        if (snake.size > runMaxLength) {
            runMaxLength = snake.size
            deltaMaxLength = max(deltaMaxLength, runMaxLength)
        }

        if (status == GameStatus.PLAYING) {
            ensureCoresPresent()
        }
    }

    private fun consumeShieldAndRecover(head: GridPoint, bodyWithoutTail: List<GridPoint>) {
        hasShield = false
        invulnTimer = 1.6f
        screenShake = 0.25f
        onSoundEvent(GameSoundEvent.ShieldSaved)
        onHapticMedium()
        spawnBurst(head, PowerUpType.SHIELD.badgeColor, 16)
        addFloatingText(head, "BOUCLIER !", PowerUpType.SHIELD.badgeColor)

        // Try turning 90 degrees to a safe adjacent cell
        val candidates = listOf(Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT)
            .filter { it != direction && it != direction.opposite() }
        val safeDir = candidates.firstOrNull { d ->
            val p = GridPoint(head.col + d.dx, head.row + d.dy)
            !isOutOfBounds(p) && p !in walls && p !in bodyWithoutTail
        }
        if (safeDir != null) {
            direction = safeDir
            directionQueue.clear()
            val safeNext = GridPoint(head.col + safeDir.dx, head.row + safeDir.dy)
            snake.addFirst(safeNext)
            snake.removeLast()
        } else {
            // Completely boxed in: safely relocate to center spawn preserving progress
            resetSnakeToSpawn()
            invulnTimer = 1.6f
        }
    }

    private fun handleCrash(head: GridPoint) {
        spawnBurst(head, Color(0xFFEF4444), 22)
        screenShake = 0.55f
        onSoundEvent(GameSoundEvent.Crash)
        onHapticHeavy()

        if (lives > 1) {
            lives--
            comboCount = 0
            comboTimer = 0f
            overloadTimer = 0f
            resetSnakeToSpawn()
            invulnTimer = 1.5f
            addFloatingText(LevelCatalog.SPAWN_HEAD, "VIE -1", Color(0xFFEF4444))
        } else {
            lives = 0
            status = GameStatus.GAME_OVER
            if (isEndlessMode) {
                if (score > bestScore) bestScore = score
                onEndlessGameOver(
                    score,
                    endlessWave,
                    runCoresAbsorbed,
                    runPortalsUsed,
                    runMaxLength,
                    runMaxCombo,
                    runPowerUpsCollected
                )
            }
        }
    }

    private fun absorbCore(core: EnergyCore) {
        coresCollected++
        runCoresAbsorbed++
        deltaCores++
        comboCount++
        comboTimer = 3.8f
        if (comboCount > runMaxCombo) {
            runMaxCombo = comboCount
            deltaMaxCombo = max(deltaMaxCombo, runMaxCombo)
        }

        val scoreMul = if (doubleScoreTimer > 0f) 2 else 1
        val comboBonus = ((comboCount - 1).coerceAtMost(8)) * 15
        val basePoints = if (core.isBossCharge) 200 else 100
        val gained = (basePoints + comboBonus) * scoreMul
        score += gained
        if (score > bestScore) bestScore = score

        if (core.isBossCharge && bossHp > 0) {
            bossHp = (bossHp - 1).coerceAtLeast(0)
            bossHitFlash = 1f
            screenShake = 0.35f
            spawnBurst(core.pos, Color(0xFFF97316), 18)
            addFloatingText(core.pos, "BOSS -1 ! +$gained", Color(0xFFF97316))
            if (bossHp <= 0) {
                deltaBossesDefeated++
                onSoundEvent(GameSoundEvent.BossDefeated)
                onHapticHeavy()
            } else {
                onSoundEvent(GameSoundEvent.BossHit)
                onHapticMedium()
            }
        } else {
            onSoundEvent(GameSoundEvent.CoreAbsorbed(comboCount))
            onHapticLight()
            spawnBurst(core.pos, theme.accentPrimary, 10)
            val label = if (comboCount >= 2) "+$gained x$comboCount" else "+$gained"
            addFloatingText(core.pos, label, theme.highlightGold)
        }

        checkObjectiveCompletion()
    }

    private fun checkObjectiveCompletion() {
        val isBossEncounter = bossMaxHp > 0
        val completed = if (isBossEncounter) {
            bossHp <= 0
        } else {
            coresCollected >= targetCores
        }
        if (!completed) return

        if (isEndlessMode) {
            val waveBonus = 250 + endlessWave * 60 + if (isBossEncounter) 300 else 0
            score += waveBonus
            if (score > bestScore) bestScore = score
            var rewardText = "+$waveBonus pts de vague"
            if (isBossEncounter && lives < maxLives) {
                lives++
                rewardText = "+$waveBonus pts & +1 Vie !"
            } else if (endlessWave % 3 == 0 && !hasShield) {
                hasShield = true
                rewardText = "+$waveBonus pts & Bouclier Flux"
            }

            val nextWave = endlessWave + 1
            val nextArch = LevelCatalog.endlessArchetypeForWave(nextWave)
            endlessWaveSummary = EndlessWaveSummary(
                clearedWave = endlessWave,
                nextWave = nextWave,
                waveBonusPoints = waveBonus,
                rewardText = rewardText,
                nextWaveTitle = nextArch.title,
                nextWaveRule = nextArch.ruleText,
                nextIsBoss = nextArch.isBossWave
            )
            status = GameStatus.WAVE_CLEAR
            onSoundEvent(GameSoundEvent.WaveCleared)
            onHapticMedium()
            onEndlessWaveCleared(endlessWave, score, isBossEncounter)
        } else {
            val lifeBonus = lives * 150
            score += lifeBonus
            if (score > bestScore) bestScore = score
            starsEarned = when {
                lives >= maxLives || score >= levelMeta.threeStarScore -> 3
                lives >= 2 || score >= levelMeta.twoStarScore -> 2
                else -> 1
            }
            status = GameStatus.VICTORY
            onSoundEvent(GameSoundEvent.Victory)
            onHapticMedium()
            onLevelVictory(
                levelMeta.number,
                starsEarned,
                score,
                runCoresAbsorbed,
                runPortalsUsed,
                runMaxLength,
                runMaxCombo,
                runPowerUpsCollected,
                levelMeta.isBoss
            )
        }
    }

    private fun applyPickup(pickup: BoardPickup) {
        runPowerUpsCollected++
        deltaPowerUps++
        onSoundEvent(GameSoundEvent.PowerUpTriggered(pickup.type.isMalus))
        if (pickup.type.isMalus) onHapticMedium() else onHapticLight()
        spawnBurst(pickup.pos, pickup.type.badgeColor, 14)

        when (pickup.type) {
            PowerUpType.SHIELD -> {
                hasShield = true
                addFloatingText(pickup.pos, "BOUCLIER", pickup.type.badgeColor)
            }
            PowerUpType.SLOW_FLUX -> {
                slowTimer = 7.0f
                overloadTimer = 0f
                addFloatingText(pickup.pos, "RALENTI", pickup.type.badgeColor)
            }
            PowerUpType.MAGNET -> {
                magnetTimer = 8.0f
                addFloatingText(pickup.pos, "AIMANT", pickup.type.badgeColor)
            }
            PowerUpType.DOUBLE_SCORE -> {
                doubleScoreTimer = 9.0f
                addFloatingText(pickup.pos, "SCORE x2", pickup.type.badgeColor)
            }
            PowerUpType.OVERLOAD -> {
                overloadTimer = 6.0f
                slowTimer = 0f
                addFloatingText(pickup.pos, "SURCHARGE !", pickup.type.badgeColor)
            }
        }
    }

    private fun ensureCoresPresent() {
        val hasNormalCore = cores.any { !it.isBossCharge }
        if (!hasNormalCore) {
            findRandomFreeCell()?.let { pos ->
                cores.add(EnergyCore(pos = pos, isBossCharge = false))
            }
        }
        if (bossHp > 0 && cores.none { it.isBossCharge }) {
            findRandomFreeCell()?.let { pos ->
                cores.add(EnergyCore(pos = pos, isBossCharge = true))
            }
        }
    }

    private fun spawnRandomPickup() {
        val pos = findRandomFreeCell() ?: return
        val roll = rnd.nextFloat()
        val type = when {
            roll < 0.22f -> PowerUpType.SHIELD
            roll < 0.44f -> PowerUpType.SLOW_FLUX
            roll < 0.66f -> PowerUpType.MAGNET
            roll < 0.86f -> PowerUpType.DOUBLE_SCORE
            else -> PowerUpType.OVERLOAD
        }
        pickups.add(BoardPickup(id = nextPickupId++, pos = pos, type = type, ttl = 12f))
    }

    private fun findRandomFreeCell(): GridPoint? {
        val occupied = HashSet<GridPoint>(walls.size + snake.size + cores.size + pickups.size + portals.size * 2)
        occupied.addAll(walls)
        occupied.addAll(snake)
        cores.forEach { occupied.add(it.pos) }
        pickups.forEach { occupied.add(it.pos) }
        portals.forEach {
            occupied.add(it.a)
            occupied.add(it.b)
        }
        val candidates = ArrayList<GridPoint>(LevelCatalog.GRID_COLS * LevelCatalog.GRID_ROWS)
        for (r in 0 until LevelCatalog.GRID_ROWS) {
            for (c in 0 until LevelCatalog.GRID_COLS) {
                val p = GridPoint(c, r)
                if (p !in occupied) candidates.add(p)
            }
        }
        if (candidates.isEmpty()) return null
        return candidates[rnd.nextInt(candidates.size)]
    }

    private fun findPortalExit(pos: GridPoint): GridPoint? {
        for (pair in portals) {
            if (pair.a == pos) return pair.b
            if (pair.b == pos) return pair.a
        }
        return null
    }

    private fun isOutOfBounds(pos: GridPoint): Boolean =
        pos.col < 0 || pos.col >= LevelCatalog.GRID_COLS || pos.row < 0 || pos.row >= LevelCatalog.GRID_ROWS

    private fun spawnBurst(pos: GridPoint, color: Color, count: Int) {
        val cx = pos.col + 0.5f
        val cy = pos.row + 0.5f
        repeat(count) {
            val angle = rnd.nextDouble(0.0, 2.0 * PI)
            val speed = 1.6f + rnd.nextFloat() * 4.2f
            val life = 0.28f + rnd.nextFloat() * 0.28f
            particles.add(
                ParticleFx(
                    x = cx,
                    y = cy,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    color = color,
                    life = life,
                    maxLife = life,
                    size = 0.14f + rnd.nextFloat() * 0.14f
                )
            )
        }
        if (particles.size > 140) {
            particles.subList(0, particles.size - 140).clear()
        }
    }

    private fun addFloatingText(pos: GridPoint, text: String, color: Color) {
        floatingTexts.add(
            FloatingScoreText(
                x = pos.col + 0.5f,
                y = pos.row + 0.3f,
                text = text,
                color = color,
                life = 0.95f,
                maxLife = 0.95f
            )
        )
        if (floatingTexts.size > 16) {
            floatingTexts.removeAt(0)
        }
    }

    fun drainIncrementalStats(): IncrementalStatsDelta {
        val delta = IncrementalStatsDelta(
            cores = deltaCores,
            portals = deltaPortals,
            powerUps = deltaPowerUps,
            bossesDefeated = deltaBossesDefeated,
            maxLength = deltaMaxLength,
            maxCombo = deltaMaxCombo
        )
        deltaCores = 0
        deltaPortals = 0
        deltaPowerUps = 0
        deltaBossesDefeated = 0
        deltaMaxLength = 0
        deltaMaxCombo = 0
        return delta
    }

    fun exportEndlessRunJson(): String? {
        if (!isEndlessMode) return null
        if (status != GameStatus.PLAYING && status != GameStatus.PAUSED && status != GameStatus.WAVE_CLEAR) {
            return null
        }
        return JSONObject().apply {
            put("schema", 1)
            put("endlessWave", endlessWave)
            put("score", score)
            put("lives", lives)
            put("coresCollected", coresCollected)
            put("targetCores", targetCores)
            put("bossHp", bossHp)
            put("bossMaxHp", bossMaxHp)
            put("direction", direction.name)
            put("hasShield", hasShield)
            put("slowTimer", slowTimer.toDouble())
            put("magnetTimer", magnetTimer.toDouble())
            put("doubleScoreTimer", doubleScoreTimer.toDouble())
            put("overloadTimer", overloadTimer.toDouble())
            put("comboCount", comboCount)
            put("runCoresAbsorbed", runCoresAbsorbed)
            put("runPortalsUsed", runPortalsUsed)
            put("runMaxLength", runMaxLength)
            put("runMaxCombo", runMaxCombo)
            put("runPowerUpsCollected", runPowerUpsCollected)
            put("status", if (status == GameStatus.WAVE_CLEAR) GameStatus.WAVE_CLEAR.name else GameStatus.PLAYING.name)
            put("snake", JSONArray().apply {
                snake.forEach { seg ->
                    put(JSONObject().put("c", seg.col).put("r", seg.row))
                }
            })
            put("cores", JSONArray().apply {
                cores.forEach { core ->
                    put(JSONObject().put("c", core.pos.col).put("r", core.pos.row).put("boss", core.isBossCharge))
                }
            })
            put("pickups", JSONArray().apply {
                pickups.forEach { p ->
                    put(
                        JSONObject()
                            .put("c", p.pos.col)
                            .put("r", p.pos.row)
                            .put("t", p.type.name)
                            .put("ttl", p.ttl.toDouble())
                    )
                }
            })
        }.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, highScore: Int = 0): Boolean {
        return runCatching {
            val obj = JSONObject(rawJson)
            if (obj.optInt("schema", 0) != 1) return false
            val wave = obj.optInt("endlessWave", 1).coerceAtLeast(1)
            isEndlessMode = true
            bestScore = max(highScore, obj.optInt("score", 0))
            setupEndlessWave(wave)

            score = obj.optInt("score", 0).coerceAtLeast(0)
            lives = obj.optInt("lives", maxLives).coerceIn(1, maxLives)
            coresCollected = obj.optInt("coresCollected", 0).coerceAtLeast(0)
            targetCores = obj.optInt("targetCores", targetCores).coerceAtLeast(1)
            bossHp = obj.optInt("bossHp", bossHp).coerceAtLeast(0)
            bossMaxHp = obj.optInt("bossMaxHp", bossMaxHp).coerceAtLeast(0)
            direction = runCatching {
                Direction.valueOf(obj.optString("direction", Direction.RIGHT.name))
            }.getOrDefault(Direction.RIGHT)
            directionQueue.clear()

            hasShield = obj.optBoolean("hasShield", false)
            slowTimer = obj.optDouble("slowTimer", 0.0).toFloat().coerceAtLeast(0f)
            magnetTimer = obj.optDouble("magnetTimer", 0.0).toFloat().coerceAtLeast(0f)
            doubleScoreTimer = obj.optDouble("doubleScoreTimer", 0.0).toFloat().coerceAtLeast(0f)
            overloadTimer = obj.optDouble("overloadTimer", 0.0).toFloat().coerceAtLeast(0f)
            comboCount = obj.optInt("comboCount", 0).coerceAtLeast(0)

            runCoresAbsorbed = obj.optInt("runCoresAbsorbed", 0).coerceAtLeast(0)
            runPortalsUsed = obj.optInt("runPortalsUsed", 0).coerceAtLeast(0)
            runMaxLength = obj.optInt("runMaxLength", 3).coerceAtLeast(3)
            runMaxCombo = obj.optInt("runMaxCombo", 0).coerceAtLeast(0)
            runPowerUpsCollected = obj.optInt("runPowerUpsCollected", 0).coerceAtLeast(0)

            val snakeArr = obj.optJSONArray("snake")
            if (snakeArr != null && snakeArr.length() >= 2) {
                snake.clear()
                for (i in 0 until snakeArr.length()) {
                    val seg = snakeArr.getJSONObject(i)
                    snake.addLast(GridPoint(seg.getInt("c"), seg.getInt("r")))
                }
                previousSnake = snake.toList()
            }

            cores.clear()
            val coresArr = obj.optJSONArray("cores")
            if (coresArr != null) {
                for (i in 0 until coresArr.length()) {
                    val c = coresArr.getJSONObject(i)
                    cores.add(EnergyCore(GridPoint(c.getInt("c"), c.getInt("r")), c.optBoolean("boss", false)))
                }
            }
            ensureCoresPresent()

            pickups.clear()
            val pickupsArr = obj.optJSONArray("pickups")
            if (pickupsArr != null) {
                for (i in 0 until pickupsArr.length()) {
                    val p = pickupsArr.getJSONObject(i)
                    val type = runCatching { PowerUpType.valueOf(p.getString("t")) }.getOrNull() ?: continue
                    pickups.add(
                        BoardPickup(
                            id = nextPickupId++,
                            pos = GridPoint(p.getInt("c"), p.getInt("r")),
                            type = type,
                            ttl = p.optDouble("ttl", 8.0).toFloat().coerceAtLeast(1f)
                        )
                    )
                }
            }

            val savedStatus = obj.optString("status", GameStatus.PLAYING.name)
            if (savedStatus == GameStatus.WAVE_CLEAR.name) {
                val nextWave = endlessWave + 1
                val nextArch = LevelCatalog.endlessArchetypeForWave(nextWave)
                endlessWaveSummary = EndlessWaveSummary(
                    clearedWave = endlessWave,
                    nextWave = nextWave,
                    waveBonusPoints = 0,
                    rewardText = "",
                    nextWaveTitle = nextArch.title,
                    nextWaveRule = nextArch.ruleText,
                    nextIsBoss = nextArch.isBossWave
                )
                status = GameStatus.WAVE_CLEAR
            } else {
                endlessWaveSummary = null
                status = GameStatus.PLAYING
            }
            waitingForFirstInput = true
            moveAccumulator = 0f
            true
        }.getOrDefault(false)
    }

    fun snapshot(): GameRenderSnapshot {
        val interval = currentStepInterval()
        val progress = if (waitingForFirstInput) 1f else (moveAccumulator / interval).coerceIn(0f, 1f)
        return GameRenderSnapshot(
            cols = LevelCatalog.GRID_COLS,
            rows = LevelCatalog.GRID_ROWS,
            walls = walls,
            portals = portals,
            snake = snake.toList(),
            previousSnake = previousSnake,
            moveProgress = progress,
            direction = direction,
            cores = cores.toList(),
            pickups = pickups.toList(),
            particles = particles.toList(),
            floatingTexts = floatingTexts.toList(),
            score = score,
            bestScore = bestScore,
            lives = lives,
            maxLives = maxLives,
            coresCollected = coresCollected,
            targetCores = targetCores,
            comboCount = comboCount,
            maxComboRun = runMaxCombo,
            maxLengthRun = runMaxLength,
            bossHp = bossHp,
            bossMaxHp = bossMaxHp,
            bossHitFlash = bossHitFlash,
            hasShield = hasShield,
            slowTimer = slowTimer,
            magnetTimer = magnetTimer,
            doubleScoreTimer = doubleScoreTimer,
            overloadTimer = overloadTimer,
            invulnTimer = invulnTimer,
            waitingForFirstInput = waitingForFirstInput,
            screenShake = screenShake,
            status = status,
            isEndlessMode = isEndlessMode,
            endlessWave = endlessWave,
            endlessWaveTitle = endlessArchetype.title,
            endlessWaveRule = endlessArchetype.ruleText,
            endlessWaveSummary = endlessWaveSummary,
            levelMeta = levelMeta,
            starsEarned = starsEarned,
            theme = theme
        )
    }
}
