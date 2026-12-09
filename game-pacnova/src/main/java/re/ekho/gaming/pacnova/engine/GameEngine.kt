package re.ekho.gaming.pacnova.engine

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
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
        pelletsEaten: Int,
        ghostsEaten: Int,
        maxGhostCombo: Int,
        powerUpsCollected: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        pelletsEaten: Int,
        ghostsEaten: Int,
        maxGhostCombo: Int,
        powerUpsCollected: Int
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    private val cols = LevelCatalog.MAZE_COLS
    private val rows = LevelCatalog.MAZE_ROWS

    private var theme: GameTheme = GameThemes.NeonCyber
    private var tiles: List<List<TileKind>> = emptyList()
    private val pellets = LinkedHashSet<Long>()
    private val powerOrbs = LinkedHashSet<Long>()
    private val initialOrbCells = mutableListOf<GridCell>()
    private val emptyFloorCells = mutableListOf<GridCell>()
    private var ghostHouseSlots = mutableListOf<GridCell>()
    private var ghostExitCell = GridCell(7, 6)
    private var gateRow = 7
    private var playerSpawn = GridCell(7, 13)

    private var currentLevelMeta: LevelMetadata = LevelCatalog.forLevel(1)
    private var isEndlessMode = false
    private var endlessWave = 1
    private var bestScore = 0
    private var score = 0
    private var lives = 3
    private var livesLostRun = 0
    private var totalInitialPellets = 0
    private var eatenPellets = 0
    private var ghostsEatenRun = 0
    private var ghostCombo = 0
    private var maxGhostComboRun = 0
    private var powerUpsCollectedRun = 0
    private var starsEarned = 0
    private var status = GameStatus.READY

    // Incremental delta counters flushed by SessionController
    private var deltaPellets = 0
    private var deltaGhosts = 0
    private var deltaPowerUps = 0
    private var deltaBossesDefeated = 0

    private var playerX = 7.5f
    private var playerY = 13.5f
    private var playerDir = Direction.RIGHT
    private var desiredDir = Direction.RIGHT
    private var mouthTimer = 0f
    private var chompAlt = false
    private var hasShield = false
    private var turboTimer = 0f
    private var magnetTimer = 0f
    private var doubleScoreTimer = 0f
    private var freezeTimer = 0f
    private var invulnTimer = 0f
    private var ghostFrenzyTimer = 0f
    private var frightenedTimer = 0f

    private var bossHp = 0
    private var bossMaxHp = 0
    private var elapsedPlaySec = 0f
    private var nextPickupSpawnTimer = 6.5f
    private var nextBossOrbTimer = 11f
    private var pickupIdSeq = 1
    private var shakeIntensity = 0f
    private var lastPlayerCol = 7
    private var lastPlayerRow = 13
    private var playerStationarySec = 0f
    private var waitingForFirstInput = true

    private data class MutableGhost(
        val id: Int,
        var x: Float,
        var y: Float,
        var dir: Direction,
        val personality: GhostPersonality,
        var state: GhostState,
        val isBoss: Boolean,
        var releaseTimer: Float,
        val spawnX: Float,
        val spawnY: Float,
        var exitingHouse: Boolean = false,
        var lastDecisionCol: Int = -1,
        var lastDecisionRow: Int = -1
    )

    private data class MutablePickup(
        val id: Int,
        val col: Int,
        val row: Int,
        val type: PowerUpType,
        var remainingSec: Float
    )

    private data class MutableParticle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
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
        var x: Float,
        var y: Float,
        val text: String,
        val color: Color,
        var life: Float,
        val maxLife: Float
    )

    private val ghosts = mutableListOf<MutableGhost>()
    private val pickups = mutableListOf<MutablePickup>()
    private val particles = mutableListOf<MutableParticle>()
    private val shockwaves = mutableListOf<MutableShockwave>()
    private val popups = mutableListOf<MutablePopup>()
    private val rnd = Random(System.nanoTime())

    private var tiltSteerCooldown = 0f

    init {
        startCampaignLevel(1, bestScore = 0)
    }

    fun updateTheme(newTheme: GameTheme) {
        theme = newTheme
    }

    fun startCampaignLevel(levelNumber: Int, bestScore: Int = 0) {
        this.isEndlessMode = false
        this.endlessWave = 1
        this.bestScore = bestScore
        this.score = 0
        this.lives = 3
        this.livesLostRun = 0
        this.eatenPellets = 0
        this.ghostsEatenRun = 0
        this.ghostCombo = 0
        this.maxGhostComboRun = 0
        this.powerUpsCollectedRun = 0
        this.starsEarned = 0
        loadMazeForMeta(LevelCatalog.forLevel(levelNumber), keepBuffs = false)
        status = GameStatus.PLAYING
    }

    fun startEndlessRun(bestEndlessScore: Int = 0) {
        this.isEndlessMode = true
        this.endlessWave = 1
        this.bestScore = bestEndlessScore
        this.score = 0
        this.lives = 3
        this.livesLostRun = 0
        this.eatenPellets = 0
        this.ghostsEatenRun = 0
        this.ghostCombo = 0
        this.maxGhostComboRun = 0
        this.powerUpsCollectedRun = 0
        this.starsEarned = 0
        loadMazeForMeta(LevelCatalog.endlessWaveLevel(1), keepBuffs = false)
        status = GameStatus.PLAYING
    }

    private fun advanceToNextEndlessWave() {
        endlessWave += 1
        score += 350 + endlessWave * 40
        lives = (lives + 1).coerceAtMost(4)
        onSoundEvent(GameSoundEvent.Victory)
        onHapticMedium()
        loadMazeForMeta(LevelCatalog.endlessWaveLevel(endlessWave), keepBuffs = true)
        status = GameStatus.PLAYING
    }

    private fun loadMazeForMeta(meta: LevelMetadata, keepBuffs: Boolean) {
        currentLevelMeta = meta
        val template = LevelCatalog.mazeTemplates[meta.templateIndex.coerceIn(0, LevelCatalog.mazeTemplates.lastIndex)]
        pellets.clear()
        powerOrbs.clear()
        initialOrbCells.clear()
        emptyFloorCells.clear()
        ghostHouseSlots.clear()
        pickups.clear()
        particles.clear()
        shockwaves.clear()
        popups.clear()

        var gateSumCol = 0
        var gateCount = 0
        var foundGateRow = 7

        val grid = List(rows) { r ->
            val rowStr = template[r]
            List(cols) { c ->
                when (val ch = rowStr[c]) {
                    '#' -> TileKind.WALL
                    'T' -> TileKind.TUNNEL
                    '-' -> {
                        foundGateRow = r
                        gateSumCol += c
                        gateCount++
                        TileKind.GATE
                    }
                    'G' -> {
                        ghostHouseSlots.add(GridCell(c, r))
                        TileKind.EMPTY
                    }
                    'P' -> {
                        playerSpawn = GridCell(c, r)
                        emptyFloorCells.add(GridCell(c, r))
                        TileKind.EMPTY
                    }
                    'O' -> {
                        val packed = packCell(c, r)
                        powerOrbs.add(packed)
                        initialOrbCells.add(GridCell(c, r))
                        TileKind.EMPTY
                    }
                    '.' -> {
                        val packed = packCell(c, r)
                        pellets.add(packed)
                        emptyFloorCells.add(GridCell(c, r))
                        TileKind.EMPTY
                    }
                    else -> {
                        emptyFloorCells.add(GridCell(c, r))
                        TileKind.EMPTY
                    }
                }
            }
        }
        tiles = grid
        gateRow = foundGateRow
        val exitCol = if (gateCount > 0) (gateSumCol.toFloat() / gateCount).roundToInt() else 7
        ghostExitCell = GridCell(exitCol, (foundGateRow - 1).coerceAtLeast(1))
        totalInitialPellets = pellets.size + powerOrbs.size

        if (!keepBuffs) {
            hasShield = false
            turboTimer = 0f
            magnetTimer = 0f
            doubleScoreTimer = 0f
        }
        freezeTimer = 0f
        invulnTimer = 0.8f
        ghostFrenzyTimer = 0f
        frightenedTimer = 0f
        elapsedPlaySec = 0f
        nextPickupSpawnTimer = if (meta.isBoss) 5.0f else 8.0f
        nextBossOrbTimer = 11.0f
        shakeIntensity = 0f

        bossMaxHp = if (meta.isBoss) meta.bossHp else 0
        bossHp = bossMaxHp

        resetActorPositions()
    }

    private fun resetActorPositions() {
        playerX = playerSpawn.col + 0.5f
        playerY = playerSpawn.row + 0.5f
        playerDir = Direction.NONE
        desiredDir = Direction.NONE
        waitingForFirstInput = true
        lastPlayerCol = playerSpawn.col
        lastPlayerRow = playerSpawn.row
        playerStationarySec = 0f

        ghosts.clear()
        val slots = ghostHouseSlots.ifEmpty { listOf(GridCell(7, 8)) }
        val totalGhosts = currentLevelMeta.ghostCount
        for (i in 0 until totalGhosts) {
            val isBossActor = currentLevelMeta.isBoss && i == 0
            val personality = when {
                isBossActor -> GhostPersonality.ARCHONTE_BOSS
                i == 0 -> GhostPersonality.TRAQUEUR
                i == 1 -> GhostPersonality.EMBUCHE
                i == 2 -> GhostPersonality.STRATEGE
                else -> GhostPersonality.ERRANT
            }
            val slot = if (i == 0) ghostExitCell else slots[(i - 1) % slots.size]
            val startState = if (i == 0) GhostState.NORMAL else GhostState.HOUSE
            val release = when (i) {
                0 -> 0f
                1 -> 1.4f
                2 -> 3.0f
                else -> 4.6f
            }
            ghosts.add(
                MutableGhost(
                    id = i,
                    x = slot.col + 0.5f,
                    y = slot.row + 0.5f,
                    dir = if (i % 2 == 0) Direction.LEFT else Direction.RIGHT,
                    personality = personality,
                    state = startState,
                    isBoss = isBossActor,
                    releaseTimer = release,
                    spawnX = slots[i % slots.size].col + 0.5f,
                    spawnY = slots[i % slots.size].row + 0.5f
                )
            )
        }
    }

    fun setDirection(dir: Direction) {
        if (dir == Direction.NONE) return
        if (status == GameStatus.PLAYING && waitingForFirstInput) {
            waitingForFirstInput = false
            playerDir = dir
            desiredDir = dir
            return
        }
        desiredDir = dir
        // Instant 180-degree reversal is always crisp and immediate
        if (status == GameStatus.PLAYING && dir == playerDir.opposite()) {
            playerDir = dir
        }
    }

    fun setTiltInput(nx: Float, ny: Float) {
        if (status != GameStatus.PLAYING) return
        if (tiltSteerCooldown > 0f) return
        val ax = abs(nx)
        val ay = abs(ny)
        if (ax < 0.25f && ay < 0.25f) return
        val dir = if (ax > ay) {
            if (nx > 0f) Direction.RIGHT else Direction.LEFT
        } else {
            if (ny > 0f) Direction.DOWN else Direction.UP
        }
        setDirection(dir)
        tiltSteerCooldown = 0.08f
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

    fun step(rawDt: Float) {
        if (status != GameStatus.PLAYING) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        if (waitingForFirstInput) {
            mouthTimer += dt * 4f
            updateVisualEffects(dt)
            return
        }
        elapsedPlaySec += dt
        if (tiltSteerCooldown > 0f) tiltSteerCooldown = (tiltSteerCooldown - dt).coerceAtLeast(0f)
        if (turboTimer > 0f) turboTimer = (turboTimer - dt).coerceAtLeast(0f)
        if (magnetTimer > 0f) magnetTimer = (magnetTimer - dt).coerceAtLeast(0f)
        if (doubleScoreTimer > 0f) doubleScoreTimer = (doubleScoreTimer - dt).coerceAtLeast(0f)
        if (freezeTimer > 0f) freezeTimer = (freezeTimer - dt).coerceAtLeast(0f)
        if (invulnTimer > 0f) invulnTimer = (invulnTimer - dt).coerceAtLeast(0f)
        if (ghostFrenzyTimer > 0f) ghostFrenzyTimer = (ghostFrenzyTimer - dt).coerceAtLeast(0f)
        if (shakeIntensity > 0f) shakeIntensity = (shakeIntensity - dt * 2.8f).coerceAtLeast(0f)

        if (frightenedTimer > 0f) {
            frightenedTimer = (frightenedTimer - dt).coerceAtLeast(0f)
            if (frightenedTimer <= 0f) {
                ghostCombo = 0
                ghosts.forEach { g ->
                    if (g.state == GhostState.FRIGHTENED) {
                        g.state = GhostState.NORMAL
                    }
                }
            }
        }

        // Mouth chomping animation & stationary-corner tracker
        mouthTimer += dt * 11f
        movePlayer(dt)
        val curPCol = floorTile(playerX).coerceIn(0, cols - 1)
        val curPRow = floorTile(playerY).coerceIn(0, rows - 1)
        if (curPCol == lastPlayerCol && curPRow == lastPlayerRow) {
            playerStationarySec += dt
        } else {
            lastPlayerCol = curPCol
            lastPlayerRow = curPRow
            playerStationarySec = 0f
        }
        collectPelletsAndOrbs()
        updatePickups(dt)
        if (status != GameStatus.PLAYING) return

        updateGhosts(dt)
        checkCollisions()
        if (status != GameStatus.PLAYING) return

        checkClearConditions()
        updateVisualEffects(dt)
    }

    private fun movePlayer(dt: Float) {
        val speedMul = if (turboTimer > 0f) 1.22f else 1.0f
        val speed = currentLevelMeta.basePlayerSpeed * speedMul
        var remainingDist = speed * dt

        while (remainingDist > 0.0001f) {
            val stepDist = remainingDist.coerceAtMost(0.18f)
            remainingDist -= stepDist

            val col = floorTile(playerX).coerceIn(0, cols - 1)
            val row = floorTile(playerY).coerceIn(0, rows - 1)
            val centerX = col + 0.5f
            val centerY = row + 0.5f
            val distToCenter = abs(playerX - centerX) + abs(playerY - centerY)

            // Buffered turning when near tile center
            if (desiredDir != Direction.NONE && desiredDir != playerDir) {
                val turnThreshold = if (desiredDir == playerDir.opposite()) 1.5f else 0.36f
                if (distToCenter <= turnThreshold && isPassableForPlayer(col + desiredDir.dx, row + desiredDir.dy)) {
                    if (desiredDir != playerDir.opposite()) {
                        playerX = centerX
                        playerY = centerY
                    }
                    playerDir = desiredDir
                }
            }

            if (playerDir == Direction.NONE) break

            val nextX = playerX + playerDir.dx * stepDist
            val nextY = playerY + playerDir.dy * stepDist

            // Check horizontal tunnel wrap
            if (nextX < 0.35f && playerDir == Direction.LEFT && row < rows && tiles[row][0] == TileKind.TUNNEL) {
                playerX = (cols - 0.45f)
                continue
            }
            if (nextX > cols - 0.35f && playerDir == Direction.RIGHT && row < rows && tiles[row][cols - 1] == TileKind.TUNNEL) {
                playerX = 0.45f
                continue
            }

            // Look-ahead collision check against front tile edge
            val aheadCol = floorTile(nextX + playerDir.dx * 0.46f)
            val aheadRow = floorTile(nextY + playerDir.dy * 0.46f)
            if (isPassableForPlayer(aheadCol, aheadRow)) {
                playerX = nextX
                playerY = nextY
                if (playerDir.dx != 0) playerY += (centerY - playerY) * 0.35f
                if (playerDir.dy != 0) playerX += (centerX - playerX) * 0.35f
            } else {
                // Clamp neatly to current tile center
                playerX = centerX
                playerY = centerY
                break
            }
        }
    }

    private fun collectPelletsAndOrbs() {
        val pCol = floorTile(playerX).coerceIn(0, cols - 1)
        val pRow = floorTile(playerY).coerceIn(0, rows - 1)
        val scoreMult = if (doubleScoreTimer > 0f) 2 else 1

        // Direct cell + magnet radius
        val collectCells = mutableListOf(GridCell(pCol, pRow))
        if (magnetTimer > 0f) {
            listOf(Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT).forEach { d ->
                val nc = pCol + d.dx
                val nr = pRow + d.dy
                if (nc in 0 until cols && nr in 0 until rows && isPassableForPlayer(nc, nr)) {
                    collectCells.add(GridCell(nc, nr))
                }
            }
        }

        var ateAnyPellet = false
        for (cell in collectCells) {
            val packed = packCell(cell.col, cell.row)
            if (pellets.remove(packed)) {
                score += 10 * scoreMult
                eatenPellets++
                deltaPellets++
                ateAnyPellet = true
                spawnParticles(cell.col + 0.5f, cell.row + 0.5f, theme.highlightGold, count = 3)
            }
            if (powerOrbs.remove(packed)) {
                score += 50 * scoreMult
                eatenPellets++
                deltaPellets++
                triggerPowerOrb(cell.col + 0.5f, cell.row + 0.5f)
            }
        }

        if (ateAnyPellet) {
            chompAlt = !chompAlt
            onSoundEvent(GameSoundEvent.PelletChomp(chompAlt))
            onHapticLight()
        }
        if (isEndlessMode && score > bestScore) bestScore = score
    }

    private fun triggerPowerOrb(cx: Float, cy: Float) {
        frightenedTimer = currentLevelMeta.frightenedDuration
        ghostCombo = 0
        ghosts.forEach { g ->
            if (g.state == GhostState.NORMAL) {
                g.state = GhostState.FRIGHTENED
                g.lastDecisionCol = -1
                g.lastDecisionRow = -1
                if (!g.exitingHouse) {
                    g.dir = g.dir.opposite()
                }
            }
        }
        onSoundEvent(GameSoundEvent.PowerOrb)
        onHapticMedium()
        addShockwave(cx, cy, maxRadius = 3.2f, color = theme.accentPrimary)
        addPopup(cx, cy, "SUPERNOVA!", theme.accentPrimary)
    }

    private fun updatePickups(dt: Float) {
        // Expire & collect existing pickups
        val pCol = floorTile(playerX)
        val pRow = floorTile(playerY)
        val iterator = pickups.iterator()
        while (iterator.hasNext()) {
            val item = iterator.next()
            item.remainingSec -= dt
            if (item.col == pCol && item.row == pRow) {
                applyPickup(item)
                iterator.remove()
                continue
            }
            if (item.remainingSec <= 0f) {
                iterator.remove()
            }
        }

        // Periodic power-up / tactical boss drop spawn
        nextPickupSpawnTimer -= dt
        if (nextPickupSpawnTimer <= 0f) {
            if (pickups.size < if (currentLevelMeta.isBoss) 2 else 1) {
                spawnPickup()
            }
            nextPickupSpawnTimer = if (currentLevelMeta.isBoss) 7.5f else 12.0f
        }

        // Boss fight safety: periodically restore a Supernova orb if fewer than 2 orbs remain
        if (currentLevelMeta.isBoss && bossHp > 0 && initialOrbCells.isNotEmpty()) {
            nextBossOrbTimer -= dt
            if (nextBossOrbTimer <= 0f) {
                if (powerOrbs.size < 2) {
                    val candidates = initialOrbCells.filter { packCell(it.col, it.row) !in powerOrbs }
                    candidates.randomOrNull(rnd)?.let { orbCell ->
                        powerOrbs.add(packCell(orbCell.col, orbCell.row))
                        addShockwave(orbCell.col + 0.5f, orbCell.row + 0.5f, 2.2f, theme.highlightGold)
                    }
                }
                nextBossOrbTimer = 10.5f
            }
        }
    }

    private fun spawnPickup() {
        val candidateCells = emptyFloorCells.filter { c ->
            abs(c.col - floorTile(playerX)) + abs(c.row - floorTile(playerY)) >= 3 &&
                pickups.none { it.col == c.col && it.row == c.row }
        }
        val cell = candidateCells.randomOrNull(rnd) ?: return
        val type = choosePickupType()
        pickups.add(
            MutablePickup(
                id = pickupIdSeq++,
                col = cell.col,
                row = cell.row,
                type = type,
                remainingSec = 10.5f
            )
        )
    }

    private fun choosePickupType(): PowerUpType {
        if (currentLevelMeta.isBoss && bossHp > 0) {
            val roll = rnd.nextFloat()
            return when {
                roll < 0.45f -> PowerUpType.NOVA_BOLT
                roll < 0.65f -> PowerUpType.AEGIS_SHIELD
                roll < 0.80f -> PowerUpType.TURBO_FLUX
                roll < 0.92f -> PowerUpType.TIME_FREEZE
                else -> PowerUpType.SCORE_DOUBLE
            }
        }
        if (currentLevelMeta.allowMalus && rnd.nextFloat() < 0.14f) {
            return PowerUpType.SHADOW_SURGE
        }
        val standard = listOf(
            PowerUpType.TURBO_FLUX,
            PowerUpType.AEGIS_SHIELD,
            PowerUpType.TIME_FREEZE,
            PowerUpType.PELLET_MAGNET,
            PowerUpType.SCORE_DOUBLE
        )
        return standard[rnd.nextInt(standard.size)]
    }

    private fun applyPickup(item: MutablePickup) {
        val cx = item.col + 0.5f
        val cy = item.row + 0.5f
        powerUpsCollectedRun++
        deltaPowerUps++
        score += if (item.type.isMalus) 0 else 100

        when (item.type) {
            PowerUpType.TURBO_FLUX -> {
                turboTimer = 6.0f
                addPopup(cx, cy, "TURBO!", item.type.badgeColor)
            }
            PowerUpType.AEGIS_SHIELD -> {
                hasShield = true
                addPopup(cx, cy, "BOUCLIER!", item.type.badgeColor)
            }
            PowerUpType.TIME_FREEZE -> {
                freezeTimer = 4.5f
                addPopup(cx, cy, "STASE!", item.type.badgeColor)
            }
            PowerUpType.PELLET_MAGNET -> {
                magnetTimer = 7.0f
                addPopup(cx, cy, "AIMANT!", item.type.badgeColor)
            }
            PowerUpType.SCORE_DOUBLE -> {
                doubleScoreTimer = 8.0f
                addPopup(cx, cy, "SCORE x2!", item.type.badgeColor)
            }
            PowerUpType.NOVA_BOLT -> {
                triggerPowerOrb(cx, cy)
                damageBoss(amount = 1, hitX = cx, hitY = cy)
            }
            PowerUpType.SHADOW_SURGE -> {
                ghostFrenzyTimer = 4.0f
                addPopup(cx, cy, "FRÉNÉSIE!", item.type.badgeColor)
            }
        }

        onSoundEvent(GameSoundEvent.PowerUpTriggered(item.type.isMalus))
        onHapticMedium()
        spawnParticles(cx, cy, item.type.badgeColor, count = 10)
    }

    private fun damageBoss(amount: Int, hitX: Float, hitY: Float) {
        if (!currentLevelMeta.isBoss || bossHp <= 0) return
        bossHp = (bossHp - amount).coerceAtLeast(0)
        score += 450 * amount
        shakeIntensity = 0.9f
        onSoundEvent(GameSoundEvent.BossHit)
        onHapticHeavy()
        addShockwave(hitX, hitY, 3.8f, theme.accentSecondary)
        addPopup(hitX, hitY, if (bossHp == 0) "BOSS VAINCU!" else "BOSS -$amount!", theme.accentSecondary)
        if (bossHp <= 0) {
            deltaBossesDefeated++
            ghosts.removeAll { it.isBoss }
        }
    }

    private fun updateGhosts(dt: Float) {
        if (freezeTimer > 0f) return
        val baseGhostSpeed = currentLevelMeta.baseGhostSpeed
        val frenzyMul = if (ghostFrenzyTimer > 0f) 1.25f else 1.0f

        for (g in ghosts) {
            if (g.state == GhostState.HOUSE && !g.exitingHouse) {
                g.releaseTimer -= dt
                // Gentle bob inside ghost house
                g.y = g.spawnY + sin((elapsedPlaySec * 4.0f + g.id).toDouble()).toFloat() * 0.14f
                if (g.releaseTimer <= 0f) {
                    g.exitingHouse = true
                    g.lastDecisionCol = -1
                    g.lastDecisionRow = -1
                    g.dir = Direction.UP
                }
                continue
            }

            if (g.exitingHouse) {
                val exitSpeed = baseGhostSpeed * 1.15f
                val step = exitSpeed * dt
                val targetX = ghostExitCell.col + 0.5f
                val targetY = ghostExitCell.row + 0.5f

                // Align horizontally to gate column before rising through the gate
                val dx = targetX - g.x
                if (abs(dx) > 0.04f) {
                    val moveX = step.coerceAtMost(abs(dx))
                    g.x += if (dx > 0f) moveX else -moveX
                    g.dir = if (dx > 0f) Direction.RIGHT else Direction.LEFT
                } else {
                    g.x = targetX
                    val dy = targetY - g.y
                    val moveY = step.coerceAtMost(abs(dy))
                    g.y += if (dy > 0f) moveY else -moveY
                    g.dir = Direction.UP
                    if (abs(targetY - g.y) <= 0.05f) {
                        g.x = targetX
                        g.y = targetY
                        g.exitingHouse = false
                        g.lastDecisionCol = -1
                        g.lastDecisionRow = -1
                        g.state = if (frightenedTimer > 0f) GhostState.FRIGHTENED else GhostState.NORMAL
                        g.dir = pickGhostDirection(g, ghostExitCell.col, ghostExitCell.row)
                    }
                }
                continue
            }

            val speed = when (g.state) {
                GhostState.FRIGHTENED -> baseGhostSpeed * 0.58f
                GhostState.EYES_RETURNING -> baseGhostSpeed * 1.85f
                GhostState.NORMAL -> baseGhostSpeed * frenzyMul * (if (g.isBoss) 1.06f else 1.0f)
                GhostState.HOUSE -> 0f
            }

            moveGhost(g, speed * dt)
        }
    }

    private fun moveGhost(g: MutableGhost, totalDist: Float) {
        var remaining = totalDist
        while (remaining > 0.0001f) {
            val step = remaining.coerceAtMost(0.16f)
            remaining -= step

            val col = floorTile(g.x).coerceIn(0, cols - 1)
            val row = floorTile(g.y).coerceIn(0, rows - 1)
            val centerX = col + 0.5f
            val centerY = row + 0.5f
            val distCenter = abs(g.x - centerX) + abs(g.y - centerY)

            if (g.state == GhostState.EYES_RETURNING &&
                abs(g.x - (ghostExitCell.col + 0.5f)) < 0.45f &&
                abs(g.y - (ghostExitCell.row + 0.5f)) < 0.45f
            ) {
                g.x = g.spawnX
                g.y = g.spawnY
                g.state = GhostState.HOUSE
                g.exitingHouse = false
                g.lastDecisionCol = -1
                g.lastDecisionRow = -1
                g.releaseTimer = 2.0f
                return
            }

            if (distCenter <= 0.14f && (g.lastDecisionCol != col || g.lastDecisionRow != row)) {
                g.lastDecisionCol = col
                g.lastDecisionRow = row
                val chosenDir = pickGhostDirection(g, col, row)
                if (chosenDir != g.dir && chosenDir != Direction.NONE) {
                    g.x = centerX
                    g.y = centerY
                    g.dir = chosenDir
                }
            }

            if (g.dir == Direction.NONE) break

            val nextX = g.x + g.dir.dx * step
            val nextY = g.y + g.dir.dy * step

            if (nextX < 0.35f && g.dir == Direction.LEFT && row < rows && tiles[row][0] == TileKind.TUNNEL) {
                g.x = cols - 0.45f
                g.lastDecisionCol = -1
                g.lastDecisionRow = -1
                continue
            }
            if (nextX > cols - 0.35f && g.dir == Direction.RIGHT && row < rows && tiles[row][cols - 1] == TileKind.TUNNEL) {
                g.x = 0.45f
                g.lastDecisionCol = -1
                g.lastDecisionRow = -1
                continue
            }

            val aheadCol = floorTile(nextX + g.dir.dx * 0.46f)
            val aheadRow = floorTile(nextY + g.dir.dy * 0.46f)
            if (isPassableForGhost(aheadCol, aheadRow)) {
                g.x = nextX
                g.y = nextY
            } else {
                g.x = centerX
                g.y = centerY
                g.lastDecisionCol = col
                g.lastDecisionRow = row
                g.dir = pickGhostDirection(g, col, row)
                break
            }
        }
    }

    private fun pickGhostDirection(g: MutableGhost, col: Int, row: Int): Direction {
        val candidates = listOf(Direction.UP, Direction.LEFT, Direction.DOWN, Direction.RIGHT).filter { d ->
            isPassableForGhost(col + d.dx, row + d.dy)
        }
        if (candidates.isEmpty()) return Direction.NONE
        val nonReverse = candidates.filter { it != g.dir.opposite() }.ifEmpty { candidates }

        if (g.state == GhostState.FRIGHTENED) {
            return if (rnd.nextFloat() < 0.25f) {
                nonReverse[rnd.nextInt(nonReverse.size)]
            } else {
                nonReverse.maxByOrNull { d ->
                    val nx = col + d.dx + 0.5f - playerX
                    val ny = row + d.dy + 0.5f - playerY
                    nx * nx + ny * ny
                } ?: nonReverse.first()
            }
        }

        val isScatterCycle = playerStationarySec < 1.5f && ((elapsedPlaySec.toInt() % 26) >= 22)
        val target = when {
            g.state == GhostState.EYES_RETURNING -> ghostExitCell
            isScatterCycle -> scatterCornerFor(g.personality)
            else -> chaseTargetFor(g.personality)
        }

        // Exact BFS shortest-path over the maze grid (prevents getting trapped behind walls or oscillating)
        val bfsDir = bfsDirectionTo(col, row, target.col, target.row, nonReverse)
            ?: bfsDirectionTo(col, row, target.col, target.row, candidates)
        if (bfsDir != null) return bfsDir

        return nonReverse.minByOrNull { d ->
            val dx = (col + d.dx) - target.col
            val dy = (row + d.dy) - target.row
            dx * dx + dy * dy
        } ?: nonReverse.first()
    }

    private fun bfsDirectionTo(
        startCol: Int,
        startRow: Int,
        targetCol: Int,
        targetRow: Int,
        allowedFirstDirs: List<Direction>,
        allowGate: Boolean = false
    ): Direction? {
        if (startCol !in 0 until cols || startRow !in 0 until rows || allowedFirstDirs.isEmpty()) return null
        val goalC = targetCol.coerceIn(0, cols - 1)
        val goalR = targetRow.coerceIn(0, rows - 1)
        if (startCol == goalC && startRow == goalR) {
            return allowedFirstDirs.first()
        }

        val totalCells = cols * rows
        val firstDirIdx = IntArray(totalCells) { -1 }
        val visited = BooleanArray(totalCells)
        val queue = IntArray(totalCells)
        var head = 0
        var tail = 0

        val startIdx = startRow * cols + startCol
        visited[startIdx] = true

        for (dir in allowedFirstDirs) {
            var nc = startCol + dir.dx
            val nr = startRow + dir.dy
            if (nr !in 0 until rows) continue
            if (nc < 0 || nc >= cols) {
                if (tiles[startRow][startCol] == TileKind.TUNNEL) {
                    nc = if (nc < 0) cols - 1 else 0
                } else {
                    continue
                }
            }
            if (!isPassableForGhost(nc, nr, allowGate)) continue
            val nIdx = nr * cols + nc
            if (!visited[nIdx]) {
                visited[nIdx] = true
                firstDirIdx[nIdx] = dir.ordinal
                queue[tail++] = nIdx
                if (nc == goalC && nr == goalR) return dir
            }
        }

        var closestDirOrdinal = -1
        var closestDistSq = Int.MAX_VALUE
        val allDirs = listOf(Direction.UP, Direction.LEFT, Direction.DOWN, Direction.RIGHT)

        while (head < tail) {
            val curIdx = queue[head++]
            val cCol = curIdx % cols
            val cRow = curIdx / cols
            val fOrd = firstDirIdx[curIdx]

            val dSq = (cCol - goalC) * (cCol - goalC) + (cRow - goalR) * (cRow - goalR)
            if (dSq < closestDistSq) {
                closestDistSq = dSq
                closestDirOrdinal = fOrd
            }

            for (dir in allDirs) {
                var nc = cCol + dir.dx
                val nr = cRow + dir.dy
                if (nr !in 0 until rows) continue
                if (nc < 0 || nc >= cols) {
                    if (tiles[cRow][cCol] == TileKind.TUNNEL) {
                        nc = if (nc < 0) cols - 1 else 0
                    } else {
                        continue
                    }
                }
                if (!isPassableForGhost(nc, nr, allowGate)) continue
                val nIdx = nr * cols + nc
                if (!visited[nIdx]) {
                    visited[nIdx] = true
                    firstDirIdx[nIdx] = fOrd
                    queue[tail++] = nIdx
                    if (nc == goalC && nr == goalR) {
                        return Direction.entries[fOrd]
                    }
                }
            }
        }

        return if (closestDirOrdinal >= 0) Direction.entries[closestDirOrdinal] else null
    }

    private fun scatterCornerFor(personality: GhostPersonality): GridCell = when (personality) {
        GhostPersonality.TRAQUEUR, GhostPersonality.ARCHONTE_BOSS -> GridCell(cols - 2, 1)
        GhostPersonality.EMBUCHE -> GridCell(1, 1)
        GhostPersonality.STRATEGE -> GridCell(cols - 2, rows - 2)
        GhostPersonality.ERRANT -> GridCell(1, rows - 2)
    }

    private fun chaseTargetFor(personality: GhostPersonality): GridCell {
        val pCol = floorTile(playerX).coerceIn(1, cols - 2)
        val pRow = floorTile(playerY).coerceIn(1, rows - 2)
        val isPlayerCamping = playerStationarySec >= 1.2f

        return when (personality) {
            GhostPersonality.TRAQUEUR, GhostPersonality.ARCHONTE_BOSS -> GridCell(pCol, pRow)
            GhostPersonality.EMBUCHE -> {
                if (isPlayerCamping) {
                    GridCell(pCol, pRow)
                } else {
                    GridCell(
                        (pCol + playerDir.dx * 3).coerceIn(1, cols - 2),
                        (pRow + playerDir.dy * 3).coerceIn(1, rows - 2)
                    )
                }
            }
            GhostPersonality.STRATEGE -> {
                if (isPlayerCamping) {
                    GridCell(pCol, pRow)
                } else {
                    val aheadCol = (pCol + playerDir.dx * 2).coerceIn(1, cols - 2)
                    val aheadRow = (pRow + playerDir.dy * 2).coerceIn(1, rows - 2)
                    val chaser = ghosts.firstOrNull { !it.exitingHouse && it.state == GhostState.NORMAL }
                    if (chaser != null) {
                        val cCol = floorTile(chaser.x)
                        val cRow = floorTile(chaser.y)
                        GridCell(
                            (2 * aheadCol - cCol).coerceIn(1, cols - 2),
                            (2 * aheadRow - cRow).coerceIn(1, rows - 2)
                        )
                    } else {
                        GridCell(pCol, pRow)
                    }
                }
            }
            GhostPersonality.ERRANT -> {
                GridCell(pCol, pRow)
            }
        }
    }

    private fun checkCollisions() {
        val hitRadius = 0.62f
        val hitRadiusSq = hitRadius * hitRadius
        val scoreMult = if (doubleScoreTimer > 0f) 2 else 1

        for (g in ghosts) {
            if (g.state == GhostState.HOUSE || g.state == GhostState.EYES_RETURNING) continue
            val dx = playerX - g.x
            val dy = playerY - g.y
            val rBoost = if (g.isBoss) 0.14f else 0f
            val limitSq = (hitRadius + rBoost) * (hitRadius + rBoost)
            if (dx * dx + dy * dy > limitSq.coerceAtLeast(hitRadiusSq)) continue

            if (g.state == GhostState.FRIGHTENED) {
                ghostCombo = (ghostCombo + 1).coerceAtMost(4)
                if (ghostCombo > maxGhostComboRun) maxGhostComboRun = ghostCombo
                ghostsEatenRun++
                deltaGhosts++

                val pts = (200 shl (ghostCombo - 1)) * scoreMult
                score += pts
                if (isEndlessMode && score > bestScore) bestScore = score

                onSoundEvent(GameSoundEvent.GhostEaten(ghostCombo))
                onHapticMedium()
                spawnParticles(g.x, g.y, theme.accentPrimary, count = 14)

                if (g.isBoss) {
                    damageBoss(amount = 1, hitX = g.x, hitY = g.y)
                    if (bossHp > 0) {
                        g.state = GhostState.EYES_RETURNING
                    }
                } else {
                    addPopup(g.x, g.y, "+$pts", theme.highlightGold)
                    g.state = GhostState.EYES_RETURNING
                }
            } else if (invulnTimer <= 0f) {
                if (hasShield) {
                    hasShield = false
                    invulnTimer = 2.2f
                    shakeIntensity = 0.55f
                    onSoundEvent(GameSoundEvent.ShieldSaved)
                    onHapticMedium()
                    addShockwave(playerX, playerY, 2.5f, PowerUpType.AEGIS_SHIELD.badgeColor)
                    addPopup(playerX, playerY, "BOUCLIER!", PowerUpType.AEGIS_SHIELD.badgeColor)
                    return
                } else {
                    handleLifeLost()
                    return
                }
            }
        }
    }

    private fun handleLifeLost() {
        lives--
        livesLostRun++
        shakeIntensity = 1.0f
        onSoundEvent(GameSoundEvent.LifeLost)
        onHapticHeavy()
        spawnParticles(playerX, playerY, theme.accentSecondary, count = 18)

        if (lives <= 0) {
            status = GameStatus.GAME_OVER
            if (isEndlessMode) {
                onEndlessGameOver(
                    score,
                    endlessWave,
                    eatenPellets,
                    ghostsEatenRun,
                    maxGhostComboRun,
                    powerUpsCollectedRun
                )
            }
            return
        }

        invulnTimer = 2.0f
        frightenedTimer = 0f
        ghostCombo = 0
        resetActorPositions()
    }

    private fun checkClearConditions() {
        val clearedByPellets = pellets.isEmpty() && (!currentLevelMeta.isBoss || bossHp <= 0)
        val clearedBossOnly = currentLevelMeta.isBoss && bossHp <= 0 && pellets.size <= (totalInitialPellets / 6)

        if (clearedByPellets || clearedBossOnly) {
            if (isEndlessMode) {
                advanceToNextEndlessWave()
                return
            }

            // Campaign Victory!
            score += lives * 350 + (if (livesLostRun == 0) 500 else 0)
            starsEarned = when {
                livesLostRun == 0 || score >= currentLevelMeta.target3Stars -> 3
                livesLostRun <= 1 || score >= currentLevelMeta.target2Stars -> 2
                else -> 1
            }
            status = GameStatus.VICTORY
            onSoundEvent(GameSoundEvent.Victory)
            onHapticHeavy()
            onLevelVictory(
                currentLevelMeta.number,
                starsEarned,
                score,
                eatenPellets,
                ghostsEatenRun,
                maxGhostComboRun,
                powerUpsCollectedRun,
                currentLevelMeta.isBoss
            )
        }
    }

    private fun updateVisualEffects(dt: Float) {
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIt.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
            }
        }
        val sIt = shockwaves.iterator()
        while (sIt.hasNext()) {
            val s = sIt.next()
            s.life -= dt
            if (s.life <= 0f) {
                sIt.remove()
            } else {
                val progress = 1f - (s.life / s.maxLife)
                s.radius = s.maxRadius * progress
            }
        }
        val popIt = popups.iterator()
        while (popIt.hasNext()) {
            val pop = popIt.next()
            pop.life -= dt
            if (pop.life <= 0f) {
                popIt.remove()
            } else {
                pop.y -= dt * 0.9f
            }
        }
    }

    private fun spawnParticles(cx: Float, cy: Float, color: Color, count: Int) {
        for (i in 0 until count) {
            val ang = rnd.nextFloat() * 6.283f
            val spd = 1.4f + rnd.nextFloat() * 2.8f
            particles.add(
                MutableParticle(
                    x = cx,
                    y = cy,
                    vx = cos(ang.toDouble()).toFloat() * spd,
                    vy = sin(ang.toDouble()).toFloat() * spd,
                    radius = 0.08f + rnd.nextFloat() * 0.08f,
                    color = color,
                    life = 0.42f,
                    maxLife = 0.42f
                )
            )
        }
    }

    private fun addShockwave(cx: Float, cy: Float, maxRadius: Float, color: Color) {
        shockwaves.add(MutableShockwave(cx, cy, 0.2f, maxRadius, color, life = 0.48f, maxLife = 0.48f))
    }

    private fun addPopup(cx: Float, cy: Float, text: String, color: Color) {
        popups.add(MutablePopup(cx, cy - 0.3f, text, color, life = 0.85f, maxLife = 0.85f))
    }

    private fun isPassableForPlayer(col: Int, row: Int): Boolean {
        if (row !in 0 until rows) return false
        if (col < 0 || col >= cols) return tiles[row][0] == TileKind.TUNNEL || tiles[row][cols - 1] == TileKind.TUNNEL
        val kind = tiles[row][col]
        return kind == TileKind.EMPTY || kind == TileKind.TUNNEL
    }

    private fun isPassableForGhost(col: Int, row: Int, allowGate: Boolean = false): Boolean {
        if (row !in 0 until rows) return false
        if (col < 0 || col >= cols) return tiles[row][0] == TileKind.TUNNEL || tiles[row][cols - 1] == TileKind.TUNNEL
        val kind = tiles[row][col]
        if (kind == TileKind.WALL) return false
        if (kind == TileKind.GATE && !allowGate) return false
        return true
    }

    private fun floorTile(v: Float): Int = kotlin.math.floor(v.toDouble()).toInt()

    fun drainIncrementalStats(): IncrementalStatsDelta {
        val delta = IncrementalStatsDelta(
            pellets = deltaPellets,
            ghosts = deltaGhosts,
            maxCombo = maxGhostComboRun,
            powerUps = deltaPowerUps,
            bossesDefeated = deltaBossesDefeated
        )
        deltaPellets = 0
        deltaGhosts = 0
        deltaPowerUps = 0
        deltaBossesDefeated = 0
        return delta
    }

    fun exportEndlessRunJson(): String? {
        if (!isEndlessMode || status == GameStatus.GAME_OVER || lives <= 0) return null
        if (endlessWave <= 1 && score <= 0 && eatenPellets <= 0) return null

        val root = JSONObject().apply {
            put("schema", 1)
            put("endlessWave", endlessWave)
            put("score", score)
            put("lives", lives)
            put("livesLostRun", livesLostRun)
            put("eatenPellets", eatenPellets)
            put("ghostsEatenRun", ghostsEatenRun)
            put("maxGhostComboRun", maxGhostComboRun)
            put("powerUpsCollectedRun", powerUpsCollectedRun)
            put("hasShield", hasShield)
            put("bossHp", bossHp)
            put("playerX", playerX.toDouble())
            put("playerY", playerY.toDouble())
            put("playerDir", playerDir.name)
            put("pellets", JSONArray(pellets.toList()))
            put("powerOrbs", JSONArray(powerOrbs.toList()))
        }
        return root.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int): Boolean {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return false
        if (root.optInt("schema", 0) != 1) return false

        val wave = root.optInt("endlessWave", 1).coerceAtLeast(1)
        val restoredLives = root.optInt("lives", 3).coerceIn(1, 4)
        isEndlessMode = true
        endlessWave = wave
        bestScore = bestEndlessScore
        loadMazeForMeta(LevelCatalog.endlessWaveLevel(wave), keepBuffs = false)

        score = root.optInt("score", 0).coerceAtLeast(0)
        lives = restoredLives
        livesLostRun = root.optInt("livesLostRun", 0).coerceAtLeast(0)
        eatenPellets = root.optInt("eatenPellets", 0).coerceAtLeast(0)
        ghostsEatenRun = root.optInt("ghostsEatenRun", 0).coerceAtLeast(0)
        maxGhostComboRun = root.optInt("maxGhostComboRun", 0).coerceAtLeast(0)
        powerUpsCollectedRun = root.optInt("powerUpsCollectedRun", 0).coerceAtLeast(0)
        hasShield = root.optBoolean("hasShield", false)
        if (currentLevelMeta.isBoss) {
            bossHp = root.optInt("bossHp", bossMaxHp).coerceIn(0, bossMaxHp)
        }

        val pArr = root.optJSONArray("pellets")
        if (pArr != null) {
            pellets.clear()
            for (i in 0 until pArr.length()) {
                pellets.add(pArr.optLong(i))
            }
        }
        val orbArr = root.optJSONArray("powerOrbs")
        if (orbArr != null) {
            powerOrbs.clear()
            for (i in 0 until orbArr.length()) {
                powerOrbs.add(orbArr.optLong(i))
            }
        }

        playerX = root.optDouble("playerX", playerSpawn.col + 0.5).toFloat().coerceIn(1f, cols - 1f)
        playerY = root.optDouble("playerY", playerSpawn.row + 0.5).toFloat().coerceIn(1f, rows - 1f)
        val restoredDir = runCatching {
            Direction.valueOf(root.optString("playerDir", Direction.RIGHT.name))
        }.getOrDefault(Direction.RIGHT)
        playerDir = restoredDir
        desiredDir = restoredDir
        waitingForFirstInput = false
        invulnTimer = 1.4f
        status = GameStatus.PAUSED
        return true
    }

    fun snapshot(): GameRenderSnapshot {
        val mouth = abs(sin(mouthTimer.toDouble())).toFloat() * 42f + 4f
        val ghostStates = ghosts.map { g ->
            val col = when (g.personality) {
                GhostPersonality.ARCHONTE_BOSS -> theme.accentSecondary
                GhostPersonality.TRAQUEUR -> Color(0xFFFF2E93)
                GhostPersonality.EMBUCHE -> Color(0xFF00F0FF)
                GhostPersonality.STRATEGE -> Color(0xFFFF8C00)
                GhostPersonality.ERRANT -> Color(0xFF10B981)
            }
            GhostRenderState(
                id = g.id,
                x = g.x,
                y = g.y,
                direction = g.dir,
                personality = g.personality,
                state = g.state,
                color = col,
                isBoss = g.isBoss,
                releaseTimer = g.releaseTimer
            )
        }
        return GameRenderSnapshot(
            cols = cols,
            rows = rows,
            tiles = tiles,
            pellets = pellets.toSet(),
            powerOrbs = powerOrbs.toSet(),
            totalInitialPellets = totalInitialPellets,
            eatenPellets = eatenPellets,
            player = PlayerRenderState(
                x = playerX,
                y = playerY,
                direction = playerDir,
                desiredDirection = desiredDir,
                mouthAngleDeg = mouth,
                hasShield = hasShield,
                turboTimer = turboTimer,
                magnetTimer = magnetTimer,
                doubleScoreTimer = doubleScoreTimer,
                freezeTimer = freezeTimer,
                invulnTimer = invulnTimer
            ),
            ghosts = ghostStates,
            pickups = pickups.map {
                MazePickupState(it.id, it.col, it.row, it.type, it.remainingSec)
            },
            particles = particles.map {
                ParticleState(it.x, it.y, it.vx, it.vy, it.radius, it.color, (it.life / it.maxLife).coerceIn(0f, 1f), it.life, it.maxLife)
            },
            shockwaves = shockwaves.map {
                ShockwaveState(it.x, it.y, it.radius, it.maxRadius, it.color, (it.life / it.maxLife).coerceIn(0f, 1f))
            },
            popups = popups.map {
                FloatingPopupState(it.x, it.y, it.text, it.color, (it.life / it.maxLife).coerceIn(0f, 1f))
            },
            score = score,
            bestScore = bestScore,
            lives = lives,
            livesLostRun = livesLostRun,
            ghostsEatenRun = ghostsEatenRun,
            ghostCombo = ghostCombo,
            maxGhostComboRun = maxGhostComboRun,
            powerUpsCollectedRun = powerUpsCollectedRun,
            frightenedTimer = frightenedTimer,
            frightenedDuration = currentLevelMeta.frightenedDuration,
            bossHp = bossHp,
            bossMaxHp = bossMaxHp,
            isEndlessMode = isEndlessMode,
            endlessWave = endlessWave,
            status = status,
            waitingForFirstInput = waitingForFirstInput,
            starsEarned = starsEarned,
            shakeIntensity = shakeIntensity,
            levelMeta = currentLevelMeta,
            theme = theme
        )
    }

    data class IncrementalStatsDelta(
        val pellets: Int,
        val ghosts: Int,
        val maxCombo: Int,
        val powerUps: Int,
        val bossesDefeated: Int
    )
}
