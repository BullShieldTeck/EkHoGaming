package re.ekho.gaming.orbstrike.engine

import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

const val ORB_RADIUS = 0.5f
const val ROW_STEP_Y = 0.8660254f
const val CANNON_X = GRID_COLS * 0.5f
const val CANNON_Y = GRID_ROWS * ROW_STEP_Y + 0.52f
const val ARENA_HEIGHT = CANNON_Y + 0.88f

private const val ORB_SPEED = 20.0f
private const val MIN_AIM_ANGLE_RAD = (-PI + 0.24).toFloat()
private const val MAX_AIM_ANGLE_RAD = (-0.24).toFloat()
private const val DEFAULT_AIM_ANGLE_RAD = (-PI * 0.5).toFloat()

class GameEngine(
    private val onSoundEvent: (GameSoundEvent) -> Unit = {},
    private val onHapticLight: () -> Unit = {},
    private val onHapticMedium: () -> Unit = {},
    private val onHapticHeavy: () -> Unit = {},
    private val onLevelVictory: (
        levelNumber: Int,
        stars: Int,
        score: Int,
        shotsFired: Int,
        orbsPopped: Int,
        cascadeDrops: Int,
        specialsUsed: Int,
        maxCombo: Int,
        isBoss: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    private val onEndlessGameOver: (
        score: Int,
        wave: Int,
        shotsFired: Int,
        orbsPopped: Int,
        cascadeDrops: Int,
        specialsUsed: Int,
        maxCombo: Int
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    private val onEndlessWaveCleared: (
        completedWave: Int,
        nextWave: Int,
        score: Int,
        wasBoss: Boolean
    ) -> Unit = { _, _, _, _ -> }
) {
    private var activeTheme: GameTheme = GameThemes.AuroraBorealis
    private var status: GameStatus = GameStatus.PLAYING
    private var isEndlessMode: Boolean = false
    private var endlessWave: Int = 1
    private var levelMeta: LevelMetadata = LevelCatalog.get(1)

    private val grid: Array<Array<OrbCell>> = Array(GRID_ROWS) { Array(GRID_COLS) { OrbCell() } }
    private var rowParityOffset: Int = 0

    private var currentOrb: CannonOrb = CannonOrb(OrbKind.NORMAL, 0)
    private var nextOrb: CannonOrb = CannonOrb(OrbKind.NORMAL, 1)
    private var stashedNormalOrb: CannonOrb? = null
    private var flyingOrb: FlyingOrb? = null

    private var aimAngleRad: Float = DEFAULT_AIM_ANGLE_RAD
    private var isAiming: Boolean = false

    private var score: Int = 0
    private var bestScore: Int = 0
    private var shotsRemaining: Int = 28
    private var shotsFiredRun: Int = 0
    private var shotsUntilDescent: Int = 6
    private var orbsPoppedRun: Int = 0
    private var orbsPoppedWave: Int = 0
    private var cascadeDropsRun: Int = 0
    private var specialsUsedRun: Int = 0
    private var comboStreak: Int = 0
    private var maxComboRun: Int = 0

    private var bossCurrentHp: Int = 0
    private var bossMaxHp: Int = 0

    private var rainbowCharges: Int = 1
    private var bombCharges: Int = 1
    private var lightningCharges: Int = 0

    private var starsEarned: Int = 0
    private var bannerText: String? = null
    private var bannerTimer: Float = 0f
    private var screenShake: Float = 0f

    private val fallingOrbs = mutableListOf<FallingOrbFx>()
    private val particles = mutableListOf<PopParticle>()
    private val floatingTexts = mutableListOf<FloatingScoreText>()
    private var waveClearSummary: WaveClearSummary? = null

    private var pendingShotsFired: Int = 0
    private var pendingOrbsPopped: Int = 0
    private var pendingCascadeDrops: Int = 0
    private var pendingSpecialsUsed: Int = 0
    private var pendingMaxCombo: Int = 0
    private var pendingBossesDefeated: Int = 0

    private var rng = Random(System.nanoTime())

    fun updateTheme(theme: GameTheme) {
        activeTheme = theme
    }

    fun isRowIndented(row: Int): Boolean = ((row + rowParityOffset) and 1) == 1

    fun colsInRow(row: Int): Int = if (isRowIndented(row)) GRID_COLS - 1 else GRID_COLS

    fun cellCenterX(col: Int, row: Int): Float =
        if (isRowIndented(row)) col + 1.0f else col + 0.5f

    fun cellCenterY(row: Int): Float = ORB_RADIUS + row * ROW_STEP_Y

    fun startCampaignLevel(levelNumber: Int, bestLevelScore: Int) {
        isEndlessMode = false
        endlessWave = 1
        levelMeta = LevelCatalog.get(levelNumber)
        bestScore = bestLevelScore
        rng = Random(levelNumber * 7919L + 1337L)
        resetRunState()
        seedGridForLevel(levelMeta)
        refillCannonPair()
        status = GameStatus.PLAYING
        showBanner(
            if (levelMeta.isBoss) "BOSS : ${levelMeta.bossName} !"
            else "Niveau ${levelMeta.number} • ${levelMeta.title}"
        )
    }

    fun startEndlessRun(bestEndlessScore: Int) {
        isEndlessMode = true
        endlessWave = 1
        levelMeta = LevelCatalog.endlessWaveLevel(1)
        bestScore = bestEndlessScore
        rng = Random(System.nanoTime())
        resetRunState()
        seedGridForLevel(levelMeta)
        refillCannonPair()
        status = GameStatus.PLAYING
        showBanner("Vague 1 • ${levelMeta.waveArchetype.title}")
    }

    private fun resetRunState() {
        clearGrid()
        rowParityOffset = 0
        flyingOrb = null
        stashedNormalOrb = null
        aimAngleRad = DEFAULT_AIM_ANGLE_RAD
        isAiming = false
        score = 0
        shotsRemaining = levelMeta.shotLimit
        shotsFiredRun = 0
        shotsUntilDescent = levelMeta.descentInterval
        orbsPoppedRun = 0
        orbsPoppedWave = 0
        cascadeDropsRun = 0
        specialsUsedRun = 0
        comboStreak = 0
        maxComboRun = 0
        bossMaxHp = levelMeta.bossHp
        bossCurrentHp = levelMeta.bossHp
        rainbowCharges = levelMeta.startRainbowCharges
        bombCharges = levelMeta.startBombCharges
        lightningCharges = levelMeta.startLightningCharges
        starsEarned = 0
        bannerText = null
        bannerTimer = 0f
        screenShake = 0f
        fallingOrbs.clear()
        particles.clear()
        floatingTexts.clear()
        waveClearSummary = null
        clearPendingDelta()
    }

    private fun clearPendingDelta() {
        pendingShotsFired = 0
        pendingOrbsPopped = 0
        pendingCascadeDrops = 0
        pendingSpecialsUsed = 0
        pendingMaxCombo = 0
        pendingBossesDefeated = 0
    }

    private fun clearGrid() {
        for (r in 0 until GRID_ROWS) {
            for (c in 0 until GRID_COLS) {
                grid[r][c] = OrbCell()
            }
        }
    }

    private fun seedGridForLevel(meta: LevelMetadata) {
        clearGrid()
        rowParityOffset = 0
        val colors = meta.colorCount.coerceIn(3, 6)
        val rows = meta.initialRows.coerceIn(3, 7)

        for (r in 0 until rows) {
            val maxC = colsInRow(r)
            for (c in 0 until maxC) {
                // Leave occasional gaps on lower rows for interesting cascade setups
                if (r >= rows - 1 && (c == 0 || c == maxC - 1) && rng.nextFloat() < 0.35f) {
                    continue
                }
                if (r >= 2 && meta.waveArchetype == EndlessWaveArchetype.CASCADE_RUSH && (c == 3 || c == 4) && r == rows - 1) {
                    continue
                }
                val isStone = r >= 1 && r <= rows - 2 && meta.stoneRatio > 0f && rng.nextFloat() < meta.stoneRatio
                if (isStone) {
                    grid[r][c] = OrbCell(kind = OrbKind.STONE, colorIndex = 0, hp = 2)
                } else {
                    // Cluster bias so match-3 opportunities feel natural and rewarding
                    val neighborColor = pickClusterBiasedColor(r, c, colors)
                    grid[r][c] = OrbCell(kind = OrbKind.NORMAL, colorIndex = neighborColor, hp = 1)
                }
            }
        }
        // Ensure top row has at least 4 orbs for anchoring
        for (c in 0 until colsInRow(0)) {
            if (grid[0][c].isEmpty) {
                grid[0][c] = OrbCell(kind = OrbKind.NORMAL, colorIndex = rng.nextInt(colors), hp = 1)
            }
        }
    }

    private fun pickClusterBiasedColor(r: Int, c: Int, colors: Int): Int {
        if (rng.nextFloat() < 0.42f) {
            if (c > 0 && grid[r][c - 1].kind == OrbKind.NORMAL) {
                return grid[r][c - 1].colorIndex
            }
            if (r > 0 && c < colsInRow(r - 1) && grid[r - 1][c].kind == OrbKind.NORMAL) {
                return grid[r - 1][c].colorIndex
            }
        }
        return rng.nextInt(colors)
    }

    private fun activeNormalColorsOnBoard(): List<Int> {
        val set = mutableSetOf<Int>()
        for (r in 0 until GRID_ROWS) {
            for (c in 0 until colsInRow(r)) {
                val cell = grid[r][c]
                if (cell.kind == OrbKind.NORMAL) set.add(cell.colorIndex)
            }
        }
        return if (set.isNotEmpty()) set.sorted() else (0 until levelMeta.colorCount.coerceIn(3, 6)).toList()
    }

    private fun generateNormalOrb(): CannonOrb {
        val pool = activeNormalColorsOnBoard()
        return CannonOrb(OrbKind.NORMAL, pool[rng.nextInt(pool.size)])
    }

    private fun refillCannonPair() {
        currentOrb = generateNormalOrb()
        nextOrb = generateNormalOrb()
        stashedNormalOrb = null
    }

    fun updateAim(angleRad: Float, aiming: Boolean = true) {
        if (status != GameStatus.PLAYING) return
        aimAngleRad = angleRad.coerceIn(MIN_AIM_ANGLE_RAD, MAX_AIM_ANGLE_RAD)
        isAiming = aiming
    }

    fun clearAim() {
        isAiming = false
    }

    fun swapCurrentAndNextOrb(): Boolean {
        if (status != GameStatus.PLAYING || flyingOrb != null) return false
        if (stashedNormalOrb != null) {
            // Cancel active special orb first? No, just swap nextOrb with stashedNormalOrb
            val tmp = currentOrb
            currentOrb = nextOrb
            nextOrb = tmp
        } else {
            val tmp = currentOrb
            currentOrb = nextOrb
            nextOrb = tmp
        }
        onSoundEvent(GameSoundEvent.SwapOrb)
        onHapticLight()
        return true
    }

    fun activateSpecialOrb(kind: OrbKind): Boolean {
        if (status != GameStatus.PLAYING || flyingOrb != null) return false
        if (kind != OrbKind.RAINBOW && kind != OrbKind.SOLAR_BOMB && kind != OrbKind.LIGHTNING) return false

        // Toggle off if already equipped
        if (currentOrb.kind == kind) {
            refundSpecialCharge(kind)
            currentOrb = stashedNormalOrb ?: generateNormalOrb()
            stashedNormalOrb = null
            onSoundEvent(GameSoundEvent.SwapOrb)
            onHapticLight()
            return true
        }

        if (chargesFor(kind) <= 0) return false

        // Refund previously equipped special if switching
        if (currentOrb.kind == OrbKind.RAINBOW || currentOrb.kind == OrbKind.SOLAR_BOMB || currentOrb.kind == OrbKind.LIGHTNING) {
            refundSpecialCharge(currentOrb.kind)
        } else {
            stashedNormalOrb = currentOrb
        }

        consumeSpecialCharge(kind)
        currentOrb = CannonOrb(kind = kind, colorIndex = 0)
        onSoundEvent(GameSoundEvent.SwapOrb)
        onHapticLight()
        return true
    }

    private fun chargesFor(kind: OrbKind): Int = when (kind) {
        OrbKind.RAINBOW -> rainbowCharges
        OrbKind.SOLAR_BOMB -> bombCharges
        OrbKind.LIGHTNING -> lightningCharges
        else -> 0
    }

    private fun consumeSpecialCharge(kind: OrbKind) {
        when (kind) {
            OrbKind.RAINBOW -> rainbowCharges = (rainbowCharges - 1).coerceAtLeast(0)
            OrbKind.SOLAR_BOMB -> bombCharges = (bombCharges - 1).coerceAtLeast(0)
            OrbKind.LIGHTNING -> lightningCharges = (lightningCharges - 1).coerceAtLeast(0)
            else -> {}
        }
    }

    private fun refundSpecialCharge(kind: OrbKind) {
        when (kind) {
            OrbKind.RAINBOW -> rainbowCharges++
            OrbKind.SOLAR_BOMB -> bombCharges++
            OrbKind.LIGHTNING -> lightningCharges++
            else -> {}
        }
    }

    fun fireOrb(angleRad: Float = aimAngleRad): Boolean {
        if (status != GameStatus.PLAYING || flyingOrb != null) return false
        if (!isEndlessMode && shotsRemaining <= 0) return false

        val clamped = angleRad.coerceIn(MIN_AIM_ANGLE_RAD, MAX_AIM_ANGLE_RAD)
        aimAngleRad = clamped
        isAiming = false

        val fired = currentOrb
        val isSpecial = fired.kind == OrbKind.RAINBOW || fired.kind == OrbKind.SOLAR_BOMB || fired.kind == OrbKind.LIGHTNING

        flyingOrb = FlyingOrb(
            x = CANNON_X,
            y = CANNON_Y,
            vx = cos(clamped) * ORB_SPEED,
            vy = sin(clamped) * ORB_SPEED,
            orb = fired
        )

        shotsFiredRun++
        pendingShotsFired++
        if (isSpecial) {
            specialsUsedRun++
            pendingSpecialsUsed++
        }
        if (!isEndlessMode) {
            shotsRemaining = (shotsRemaining - 1).coerceAtLeast(0)
        }

        // Advance cannon queue
        if (stashedNormalOrb != null) {
            currentOrb = stashedNormalOrb!!
            stashedNormalOrb = null
        } else {
            currentOrb = nextOrb
            nextOrb = generateNormalOrb()
        }

        onSoundEvent(GameSoundEvent.OrbShot)
        onHapticLight()
        return true
    }

    /**
     * Computes trajectory vertices (normalized coordinates) with wall bounces for the aiming guide.
     */
    fun computeAimTrajectory(angleRad: Float = aimAngleRad, maxSteps: Int = 180): List<Pair<Float, Float>> {
        val clamped = angleRad.coerceIn(MIN_AIM_ANGLE_RAD, MAX_AIM_ANGLE_RAD)
        var x = CANNON_X
        var y = CANNON_Y
        var dx = cos(clamped)
        var dy = sin(clamped)
        val step = 0.14f
        val points = mutableListOf(x to y)
        var bounces = 0

        for (i in 0 until maxSteps) {
            x += dx * step
            y += dy * step
            if (x <= ORB_RADIUS) {
                x = ORB_RADIUS
                dx = abs(dx)
                points.add(x to y)
                bounces++
                if (bounces > 2) break
            } else if (x >= GRID_COLS - ORB_RADIUS) {
                x = GRID_COLS - ORB_RADIUS
                dx = -abs(dx)
                points.add(x to y)
                bounces++
                if (bounces > 2) break
            }
            if (y <= ORB_RADIUS) {
                y = ORB_RADIUS
                points.add(x to y)
                break
            }
            if (collidesWithAnyOrb(x, y)) {
                points.add(x to y)
                break
            }
            if (i % 6 == 0) {
                points.add(x to y)
            }
        }
        return points
    }

    fun stepVisuals(dt: Float) {
        val safeDt = dt.coerceIn(0.001f, 0.05f)

        if (bannerTimer > 0f) {
            bannerTimer = (bannerTimer - safeDt).coerceAtLeast(0f)
            if (bannerTimer == 0f) bannerText = null
        }
        if (screenShake > 0f) {
            screenShake = (screenShake - safeDt * 3.8f).coerceAtLeast(0f)
        }

        // Update falling cascade orbs
        val fIter = fallingOrbs.listIterator()
        while (fIter.hasNext()) {
            val f = fIter.next()
            val nextLife = f.life - safeDt
            if (nextLife <= 0f) {
                fIter.remove()
            } else {
                val nvy = f.vy + 22f * safeDt
                fIter.set(
                    f.copy(
                        x = f.x + f.vx * safeDt,
                        y = f.y + nvy * safeDt,
                        vy = nvy,
                        life = nextLife
                    )
                )
            }
        }

        // Update pop particles
        val pIter = particles.listIterator()
        while (pIter.hasNext()) {
            val p = pIter.next()
            val nextLife = p.life - safeDt
            if (nextLife <= 0f) {
                pIter.remove()
            } else {
                pIter.set(
                    p.copy(
                        x = p.x + p.vx * safeDt,
                        y = p.y + p.vy * safeDt,
                        vy = p.vy + 9.5f * safeDt,
                        life = nextLife
                    )
                )
            }
        }

        // Update floating score texts
        val tIter = floatingTexts.listIterator()
        while (tIter.hasNext()) {
            val t = tIter.next()
            val nextLife = t.life - safeDt
            if (nextLife <= 0f) {
                tIter.remove()
            } else {
                tIter.set(t.copy(y = t.y - 1.35f * safeDt, life = nextLife))
            }
        }

        if (status != GameStatus.PLAYING) return

        // Advance flying orb with sub-steps
        val active = flyingOrb ?: return
        val totalDist = hypot(active.vx * safeDt, active.vy * safeDt)
        val subSteps = max(1, (totalDist / 0.14f).toInt() + 1)
        val subDt = safeDt / subSteps
        var x = active.x
        var y = active.y
        var vx = active.vx
        var vy = active.vy
        var landed = false

        for (s in 0 until subSteps) {
            x += vx * subDt
            y += vy * subDt

            if (x <= ORB_RADIUS) {
                x = ORB_RADIUS + (ORB_RADIUS - x)
                vx = abs(vx)
                onSoundEvent(GameSoundEvent.WallBounce)
            } else if (x >= GRID_COLS - ORB_RADIUS) {
                x = (GRID_COLS - ORB_RADIUS) - (x - (GRID_COLS - ORB_RADIUS))
                vx = -abs(vx)
                onSoundEvent(GameSoundEvent.WallBounce)
            }

            if (y <= ORB_RADIUS || collidesWithAnyOrb(x, y)) {
                landed = true
                break
            }
        }

        if (landed) {
            flyingOrb = null
            resolveOrbLanding(x, y, active.orb)
        } else {
            flyingOrb = active.copy(x = x, y = y, vx = vx, vy = vy)
        }
    }

    private fun collidesWithAnyOrb(x: Float, y: Float): Boolean {
        val hitDistSq = 0.88f * 0.88f
        for (r in 0 until GRID_ROWS) {
            val maxC = colsInRow(r)
            val cy = cellCenterY(r)
            if (abs(y - cy) > 1.05f) continue
            for (c in 0 until maxC) {
                if (grid[r][c].isEmpty) continue
                val cx = cellCenterX(c, r)
                val dx = x - cx
                val dy = y - cy
                if (dx * dx + dy * dy <= hitDistSq) return true
            }
        }
        return false
    }

    private fun findBestSnapCell(x: Float, y: Float): Pair<Int, Int>? {
        var bestCell: Pair<Int, Int>? = null
        var bestDistSq = Float.MAX_VALUE

        for (r in 0 until GRID_ROWS) {
            val maxC = colsInRow(r)
            val cy = cellCenterY(r)
            for (c in 0 until maxC) {
                if (!grid[r][c].isEmpty) continue
                // Must be on row 0 OR adjacent to at least one occupied orb
                val anchored = r == 0 || neighborsOf(c, r).any { (nc, nr) -> !grid[nr][nc].isEmpty }
                if (!anchored) continue
                val cx = cellCenterX(c, r)
                val dx = x - cx
                val dy = y - cy
                val dSq = dx * dx + dy * dy
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestCell = c to r
                }
            }
        }
        if (bestCell != null) return bestCell

        // Fallback: closest empty cell anywhere
        for (r in 0 until GRID_ROWS) {
            val maxC = colsInRow(r)
            val cy = cellCenterY(r)
            for (c in 0 until maxC) {
                if (!grid[r][c].isEmpty) continue
                val dx = x - cellCenterX(c, r)
                val dy = y - cy
                val dSq = dx * dx + dy * dy
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestCell = c to r
                }
            }
        }
        return bestCell
    }

    private fun neighborsOf(col: Int, row: Int): List<Pair<Int, Int>> {
        val indented = isRowIndented(row)
        val candidates = if (!indented) {
            listOf(
                (col - 1) to row,
                (col + 1) to row,
                (col - 1) to (row - 1),
                col to (row - 1),
                (col - 1) to (row + 1),
                col to (row + 1)
            )
        } else {
            listOf(
                (col - 1) to row,
                (col + 1) to row,
                col to (row - 1),
                (col + 1) to (row - 1),
                col to (row + 1),
                (col + 1) to (row + 1)
            )
        }
        return candidates.filter { (nc, nr) ->
            nr in 0 until GRID_ROWS && nc in 0 until colsInRow(nr)
        }
    }

    private fun resolveOrbLanding(x: Float, y: Float, orb: CannonOrb) {
        val snap = findBestSnapCell(x, y)
        if (snap == null) {
            triggerGameOver()
            return
        }
        val (col, row) = snap
        grid[row][col] = OrbCell(kind = orb.kind, colorIndex = orb.colorIndex, hp = 1)

        var poppedCells = mutableSetOf<Pair<Int, Int>>()
        var usedHeavySpecial = false

        when (orb.kind) {
            OrbKind.SOLAR_BOMB -> {
                usedHeavySpecial = true
                poppedCells.add(col to row)
                val ring1 = neighborsOf(col, row)
                poppedCells.addAll(ring1)
                // Expand to 3x3 equivalent (radius ~1.85 units)
                val cx = cellCenterX(col, row)
                val cy = cellCenterY(row)
                for (r in 0 until GRID_ROWS) {
                    for (c in 0 until colsInRow(r)) {
                        if (!grid[r][c].isEmpty) {
                            val d = hypot(cellCenterX(c, r) - cx, cellCenterY(r) - cy)
                            if (d <= 1.85f) poppedCells.add(c to r)
                        }
                    }
                }
                onSoundEvent(GameSoundEvent.BombBlast)
                onHapticHeavy()
                screenShake = 0.55f
            }

            OrbKind.LIGHTNING -> {
                usedHeavySpecial = true
                for (c in 0 until colsInRow(row)) {
                    if (!grid[row][c].isEmpty) poppedCells.add(c to row)
                }
                onSoundEvent(GameSoundEvent.LightningBlast)
                onHapticHeavy()
                screenShake = 0.45f
            }

            OrbKind.RAINBOW -> {
                val adjNormalColors = neighborsOf(col, row)
                    .map { (nc, nr) -> grid[nr][nc] }
                    .filter { it.kind == OrbKind.NORMAL }
                    .map { it.colorIndex }
                    .distinct()
                var matchedAny = false
                for (color in adjNormalColors) {
                    val cluster = collectColorCluster(col, row, color)
                    if (cluster.size >= 3) {
                        poppedCells.addAll(cluster)
                        matchedAny = true
                    }
                }
                if (!matchedAny && adjNormalColors.isNotEmpty()) {
                    val largest = adjNormalColors.map { collectColorCluster(col, row, it) }.maxByOrNull { it.size }
                    if (largest != null) poppedCells.addAll(largest)
                } else if (!matchedAny) {
                    poppedCells.add(col to row)
                }
                onSoundEvent(GameSoundEvent.OrbPop(comboStreak + 1))
                onHapticMedium()
            }

            else -> {
                val cluster = collectColorCluster(col, row, orb.colorIndex)
                if (cluster.size >= 3) {
                    poppedCells.addAll(cluster)
                }
            }
        }

        if (poppedCells.isNotEmpty()) {
            comboStreak++
            if (comboStreak > maxComboRun) maxComboRun = comboStreak
            if (comboStreak > pendingMaxCombo) pendingMaxCombo = comboStreak

            // Crack adjacent stone orbs (for normal & rainbow pops)
            var crackedAnyStone = false
            val stonesDestroyed = mutableSetOf<Pair<Int, Int>>()
            if (!usedHeavySpecial) {
                val adjacentStones = mutableSetOf<Pair<Int, Int>>()
                for ((pc, pr) in poppedCells) {
                    for ((nc, nr) in neighborsOf(pc, pr)) {
                        if (grid[nr][nc].kind == OrbKind.STONE) {
                            adjacentStones.add(nc to nr)
                        }
                    }
                }
                for ((sc, sr) in adjacentStones) {
                    val stone = grid[sr][sc]
                    if (stone.hp <= 1) {
                        stonesDestroyed.add(sc to sr)
                    } else {
                        grid[sr][sc] = stone.copy(hp = stone.hp - 1)
                        crackedAnyStone = true
                    }
                }
            }
            poppedCells.addAll(stonesDestroyed)

            // Remove popped cells and spawn particles
            for ((pc, pr) in poppedCells) {
                val cell = grid[pr][pc]
                if (!cell.isEmpty) {
                    spawnPopParticles(cellCenterX(pc, pr), cellCenterY(pr), cell.colorIndex)
                    grid[pr][pc] = OrbCell()
                }
            }

            // Detect floating detached orbs (Cascade Drop!)
            val dropped = collectDetachedOrbs()
            for ((dc, dr) in dropped) {
                val cell = grid[dr][dc]
                if (!cell.isEmpty) {
                    fallingOrbs.add(
                        FallingOrbFx(
                            x = cellCenterX(dc, dr),
                            y = cellCenterY(dr),
                            vx = (rng.nextFloat() - 0.5f) * 2.4f,
                            vy = -1.8f - rng.nextFloat() * 1.4f,
                            kind = cell.kind,
                            colorIndex = cell.colorIndex,
                            life = 0.65f,
                            maxLife = 0.65f
                        )
                    )
                    grid[dr][dc] = OrbCell()
                }
            }

            val popCount = poppedCells.size
            val dropCount = dropped.size
            val totalCleared = popCount + dropCount

            orbsPoppedRun += totalCleared
            orbsPoppedWave += totalCleared
            pendingOrbsPopped += totalCleared
            if (dropCount > 0) {
                cascadeDropsRun += dropCount
                pendingCascadeDrops += dropCount
            }

            val comboMult = 1f + (comboStreak - 1).coerceAtMost(8) * 0.25f
            val gained = (((popCount * 65) + (dropCount * 130)) * comboMult * levelMeta.scoreMultiplier).toInt()
            score += gained
            if (score > bestScore) bestScore = score

            floatingTexts.add(
                FloatingScoreText(
                    x = cellCenterX(col, row).coerceIn(1.4f, GRID_COLS - 1.4f),
                    y = cellCenterY(row).coerceAtLeast(1.0f),
                    text = if (dropCount >= 2) "+$gained • CASCADE x$dropCount" else "+$gained",
                    isGold = dropCount >= 2 || comboStreak >= 3,
                    life = 0.95f,
                    maxLife = 0.95f
                )
            )

            if (!usedHeavySpecial) {
                onSoundEvent(GameSoundEvent.OrbPop(comboStreak))
                onHapticMedium()
            }
            if (crackedAnyStone) {
                onSoundEvent(GameSoundEvent.StoneCrack)
            }
            if (dropCount > 0) {
                onSoundEvent(GameSoundEvent.CascadeDrop(dropCount))
                if (dropCount >= 4) {
                    showBanner("CASCADE ! +$dropCount orbes lâchés !")
                    screenShake = max(screenShake, 0.28f)
                }
            }

            // Reward a bonus special charge on big combos/cascades
            if (comboStreak > 0 && comboStreak % 5 == 0) {
                rainbowCharges = (rainbowCharges + 1).coerceAtMost(5)
                showBanner("Combo x$comboStreak ! +1 Orbe Arc-en-ciel")
            }

            // Boss damage
            if (levelMeta.isBoss && bossCurrentHp > 0) {
                val dmg = if (usedHeavySpecial || totalCleared >= 7 || dropCount >= 4) 2 else 1
                bossCurrentHp = (bossCurrentHp - dmg).coerceAtLeast(0)
                onSoundEvent(GameSoundEvent.BossHit)
                screenShake = max(screenShake, 0.32f)
            }

            // Ensure cannon colors still match remaining board colors
            refreshCannonColorsIfOrphaned()
        } else {
            // Miss — reset combo and tick ceiling descent
            comboStreak = 0
            shotsUntilDescent--
            if (shotsUntilDescent <= 0) {
                shotsUntilDescent = levelMeta.descentInterval
                descendCeilingOneRow()
            }
        }

        // Check win/loss conditions
        evaluateEndConditions()
    }

    private fun collectColorCluster(startCol: Int, startRow: Int, targetColor: Int): Set<Pair<Int, Int>> {
        val visited = mutableSetOf<Pair<Int, Int>>()
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(startCol to startRow)
        visited.add(startCol to startRow)

        while (queue.isNotEmpty()) {
            val (c, r) = queue.removeFirst()
            for ((nc, nr) in neighborsOf(c, r)) {
                val key = nc to nr
                if (key in visited) continue
                val cell = grid[nr][nc]
                if ((cell.kind == OrbKind.NORMAL && cell.colorIndex == targetColor) || cell.kind == OrbKind.RAINBOW) {
                    visited.add(key)
                    queue.add(key)
                }
            }
        }
        return visited
    }

    private fun collectDetachedOrbs(): List<Pair<Int, Int>> {
        val anchored = mutableSetOf<Pair<Int, Int>>()
        val queue = ArrayDeque<Pair<Int, Int>>()

        for (c in 0 until colsInRow(0)) {
            if (!grid[0][c].isEmpty) {
                val key = c to 0
                anchored.add(key)
                queue.add(key)
            }
        }

        while (queue.isNotEmpty()) {
            val (c, r) = queue.removeFirst()
            for ((nc, nr) in neighborsOf(c, r)) {
                val key = nc to nr
                if (key !in anchored && !grid[nr][nc].isEmpty) {
                    anchored.add(key)
                    queue.add(key)
                }
            }
        }

        val detached = mutableListOf<Pair<Int, Int>>()
        for (r in 1 until GRID_ROWS) {
            for (c in 0 until colsInRow(r)) {
                if (!grid[r][c].isEmpty && (c to r) !in anchored) {
                    detached.add(c to r)
                }
            }
        }
        return detached
    }

    private fun descendCeilingOneRow() {
        // Shift all rows down by 1; toggle rowParityOffset so existing orbs keep visual hex alignment!
        for (r in GRID_ROWS - 1 downTo 1) {
            for (c in 0 until GRID_COLS) {
                grid[r][c] = grid[r - 1][c]
            }
        }
        rowParityOffset = (rowParityOffset + 1) and 1
        // Trim last column on newly indented rows
        for (r in 0 until GRID_ROWS) {
            val maxC = colsInRow(r)
            for (c in maxC until GRID_COLS) {
                grid[r][c] = OrbCell()
            }
        }
        // Populate new top row
        val colors = levelMeta.colorCount.coerceIn(3, 6)
        val topCols = colsInRow(0)
        for (c in 0 until topCols) {
            val isStone = levelMeta.stoneRatio > 0f && rng.nextFloat() < (levelMeta.stoneRatio * 0.7f)
            grid[0][c] = if (isStone) {
                OrbCell(kind = OrbKind.STONE, colorIndex = 0, hp = 2)
            } else {
                OrbCell(kind = OrbKind.NORMAL, colorIndex = rng.nextInt(colors), hp = 1)
            }
        }
        onSoundEvent(GameSoundEvent.CeilingDrop)
        screenShake = max(screenShake, 0.22f)
        showBanner("La nuée descend !")
    }

    private fun refreshCannonColorsIfOrphaned() {
        val boardColors = activeNormalColorsOnBoard()
        if (currentOrb.kind == OrbKind.NORMAL && currentOrb.colorIndex !in boardColors) {
            currentOrb = CannonOrb(OrbKind.NORMAL, boardColors[rng.nextInt(boardColors.size)])
        }
        if (nextOrb.kind == OrbKind.NORMAL && nextOrb.colorIndex !in boardColors) {
            nextOrb = CannonOrb(OrbKind.NORMAL, boardColors[rng.nextInt(boardColors.size)])
        }
    }

    private fun countRemainingOrbs(): Int {
        var count = 0
        for (r in 0 until GRID_ROWS) {
            for (c in 0 until colsInRow(r)) {
                if (!grid[r][c].isEmpty) count++
            }
        }
        return count
    }

    private fun hasOrbAtDangerLine(): Boolean {
        for (c in 0 until colsInRow(DANGER_ROW)) {
            if (!grid[DANGER_ROW][c].isEmpty) return true
        }
        return false
    }

    private fun evaluateEndConditions() {
        val remainingOrbs = countRemainingOrbs()

        if (isEndlessMode) {
            val waveWon = if (levelMeta.isBoss) {
                bossCurrentHp <= 0 || remainingOrbs == 0
            } else {
                remainingOrbs == 0 || orbsPoppedWave >= levelMeta.targetOrbs
            }
            if (waveWon) {
                triggerEndlessWaveClear()
                return
            }
            if (hasOrbAtDangerLine()) {
                triggerGameOver()
            }
            return
        }

        // Campaign mode
        val won = if (levelMeta.isBoss) {
            bossCurrentHp <= 0 || remainingOrbs == 0
        } else {
            remainingOrbs == 0 || orbsPoppedWave >= levelMeta.targetOrbs
        }

        if (won) {
            val remainingBonus = shotsRemaining * 65 + if (remainingOrbs == 0) 450 else 0
            score += remainingBonus
            if (score > bestScore) bestScore = score
            starsEarned = when {
                score >= levelMeta.target3Stars -> 3
                score >= levelMeta.target2Stars -> 2
                else -> 1
            }
            status = GameStatus.VICTORY
            onSoundEvent(GameSoundEvent.Victory)
            onHapticMedium()
            onLevelVictory(
                levelMeta.number,
                starsEarned,
                score,
                shotsFiredRun,
                orbsPoppedRun,
                cascadeDropsRun,
                specialsUsedRun,
                maxComboRun,
                levelMeta.isBoss
            )
            return
        }

        if (hasOrbAtDangerLine() || shotsRemaining <= 0) {
            triggerGameOver()
        }
    }

    private fun triggerEndlessWaveClear() {
        val completed = endlessWave
        val next = completed + 1
        val wasBoss = levelMeta.isBoss
        val bossName = levelMeta.bossName
        val bonus = (450 + completed * 180 + if (wasBoss) 750 else 0)
        score += bonus
        if (score > bestScore) bestScore = score
        if (wasBoss) pendingBossesDefeated++

        val rewardText = when (completed % 3) {
            1 -> {
                rainbowCharges = (rainbowCharges + 1).coerceAtMost(5)
                "+1 Orbe Arc-en-ciel"
            }
            2 -> {
                bombCharges = (bombCharges + 1).coerceAtMost(5)
                "+1 Bombe Solaire 3×3"
            }
            else -> {
                lightningCharges = (lightningCharges + 1).coerceAtMost(5)
                "+1 Éclair Horizontal"
            }
        }

        val nextMeta = LevelCatalog.endlessWaveLevel(next)
        waveClearSummary = WaveClearSummary(
            completedWave = completed,
            nextWave = next,
            bonusScore = bonus,
            rewardText = rewardText,
            wasBoss = wasBoss,
            bossName = bossName,
            nextWaveTitle = nextMeta.title,
            nextWaveRule = nextMeta.waveArchetype.ruleText,
            nextIsBoss = nextMeta.isBoss
        )
        status = GameStatus.WAVE_CLEAR
        onSoundEvent(GameSoundEvent.Victory)
        onHapticMedium()
        onEndlessWaveCleared(completed, next, score, wasBoss)
    }

    fun advanceEndlessWave(): Boolean {
        if (!isEndlessMode || status != GameStatus.WAVE_CLEAR) return false
        endlessWave++
        levelMeta = LevelCatalog.endlessWaveLevel(endlessWave)
        orbsPoppedWave = 0
        bossMaxHp = levelMeta.bossHp
        bossCurrentHp = levelMeta.bossHp
        shotsUntilDescent = levelMeta.descentInterval
        waveClearSummary = null
        seedGridForLevel(levelMeta)
        refreshCannonColorsIfOrphaned()
        status = GameStatus.PLAYING
        showBanner(
            if (levelMeta.isBoss) "BOSS : ${levelMeta.bossName} !"
            else "Vague $endlessWave • ${levelMeta.waveArchetype.title}"
        )
        return true
    }

    private fun triggerGameOver() {
        status = GameStatus.GAME_OVER
        flyingOrb = null
        onSoundEvent(GameSoundEvent.GameOver)
        onHapticHeavy()
        if (isEndlessMode) {
            onEndlessGameOver(
                score,
                endlessWave,
                shotsFiredRun,
                orbsPoppedRun,
                cascadeDropsRun,
                specialsUsedRun,
                maxComboRun
            )
        }
    }

    private fun spawnPopParticles(x: Float, y: Float, colorIndex: Int) {
        repeat(6) {
            val angle = rng.nextFloat() * (2f * PI.toFloat())
            val speed = 1.6f + rng.nextFloat() * 3.2f
            particles.add(
                PopParticle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 0.8f,
                    colorIndex = colorIndex,
                    life = 0.42f,
                    maxLife = 0.42f,
                    radius = 0.11f + rng.nextFloat() * 0.08f
                )
            )
        }
        if (particles.size > 90) {
            particles.subList(0, particles.size - 90).clear()
        }
    }

    private fun showBanner(text: String) {
        bannerText = text
        bannerTimer = 2.1f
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
            shotsFired = pendingShotsFired,
            orbsPopped = pendingOrbsPopped,
            cascadeDrops = pendingCascadeDrops,
            specialsUsed = pendingSpecialsUsed,
            maxCombo = pendingMaxCombo,
            bossesDefeated = pendingBossesDefeated
        )
        clearPendingDelta()
        return delta
    }

    fun exportEndlessRunJson(): String? {
        if (!isEndlessMode) return null
        if (status == GameStatus.GAME_OVER || status == GameStatus.VICTORY || status == GameStatus.CAMPAIGN_COMPLETE) {
            return null
        }
        val onWaveClear = status == GameStatus.WAVE_CLEAR
        val savedWave = if (onWaveClear) endlessWave + 1 else endlessWave
        val gridArr = JSONArray()
        for (r in 0 until GRID_ROWS) {
            for (c in 0 until GRID_COLS) {
                val cell = grid[r][c]
                val encoded = if (cell.isEmpty) 0 else (cell.kind.ordinal * 100 + cell.colorIndex * 10 + cell.hp.coerceIn(1, 9))
                gridArr.put(encoded)
            }
        }
        return JSONObject().apply {
            put("schema", 1)
            put("endlessWave", savedWave)
            put("freshWave", onWaveClear)
            put("score", score)
            put("rowParityOffset", rowParityOffset)
            put("shotsUntilDescent", shotsUntilDescent)
            put("orbsPoppedWave", if (onWaveClear) 0 else orbsPoppedWave)
            put("bossCurrentHp", bossCurrentHp)
            put("comboStreak", comboStreak)
            put("rainbowCharges", rainbowCharges)
            put("bombCharges", bombCharges)
            put("lightningCharges", lightningCharges)
            put("currentKind", currentOrb.kind.ordinal)
            put("currentColor", currentOrb.colorIndex)
            put("nextKind", nextOrb.kind.ordinal)
            put("nextColor", nextOrb.colorIndex)
            put("grid", gridArr)
        }.toString()
    }

    fun restoreEndlessRunJson(rawJson: String, bestEndlessScore: Int): Boolean {
        return runCatching {
            val obj = JSONObject(rawJson)
            if (obj.optInt("schema", 0) != 1) return false
            val wave = obj.optInt("endlessWave", 1).coerceAtLeast(1)
            val freshWave = obj.optBoolean("freshWave", false)

            isEndlessMode = true
            endlessWave = wave
            levelMeta = LevelCatalog.endlessWaveLevel(wave)
            bestScore = max(bestEndlessScore, obj.optInt("score", 0))
            resetRunState()

            score = obj.optInt("score", 0).coerceAtLeast(0)
            rainbowCharges = obj.optInt("rainbowCharges", 1).coerceIn(0, 5)
            bombCharges = obj.optInt("bombCharges", 1).coerceIn(0, 5)
            lightningCharges = obj.optInt("lightningCharges", 1).coerceIn(0, 5)
            comboStreak = obj.optInt("comboStreak", 0).coerceAtLeast(0)

            if (freshWave) {
                seedGridForLevel(levelMeta)
                refillCannonPair()
            } else {
                rowParityOffset = obj.optInt("rowParityOffset", 0) and 1
                shotsUntilDescent = obj.optInt("shotsUntilDescent", levelMeta.descentInterval).coerceAtLeast(1)
                orbsPoppedWave = obj.optInt("orbsPoppedWave", 0).coerceAtLeast(0)
                bossCurrentHp = obj.optInt("bossCurrentHp", levelMeta.bossHp).coerceIn(0, levelMeta.bossHp)

                val gridArr = obj.optJSONArray("grid")
                if (gridArr != null && gridArr.length() == GRID_ROWS * GRID_COLS) {
                    val kinds = OrbKind.entries
                    for (r in 0 until GRID_ROWS) {
                        for (c in 0 until GRID_COLS) {
                            val code = gridArr.optInt(r * GRID_COLS + c, 0)
                            if (code <= 0 || c >= colsInRow(r)) {
                                grid[r][c] = OrbCell()
                            } else {
                                val kindIdx = (code / 100).coerceIn(0, kinds.lastIndex)
                                val colorIdx = ((code % 100) / 10).coerceIn(0, 5)
                                val hp = (code % 10).coerceIn(1, 9)
                                grid[r][c] = OrbCell(kind = kinds[kindIdx], colorIndex = colorIdx, hp = hp)
                            }
                        }
                    }
                } else {
                    seedGridForLevel(levelMeta)
                }

                val kinds = OrbKind.entries
                val curKind = kinds[obj.optInt("currentKind", OrbKind.NORMAL.ordinal).coerceIn(0, kinds.lastIndex)]
                val curColor = obj.optInt("currentColor", 0).coerceIn(0, 5)
                val nxtKind = kinds[obj.optInt("nextKind", OrbKind.NORMAL.ordinal).coerceIn(0, kinds.lastIndex)]
                val nxtColor = obj.optInt("nextColor", 1).coerceIn(0, 5)
                currentOrb = CannonOrb(if (curKind == OrbKind.EMPTY) OrbKind.NORMAL else curKind, curColor)
                nextOrb = CannonOrb(if (nxtKind == OrbKind.EMPTY) OrbKind.NORMAL else nxtKind, nxtColor)
            }

            status = GameStatus.PLAYING
            showBanner("Reprise • Vague $endlessWave")
            true
        }.getOrDefault(false)
    }

    /**
     * Test-friendly helper: sets a specific cell directly (used in unit tests for deterministic cascade/match verification).
     */
    internal fun setCellForTest(col: Int, row: Int, cell: OrbCell) {
        if (row in 0 until GRID_ROWS && col in 0 until colsInRow(row)) {
            grid[row][col] = cell
        }
    }

    internal fun clearGridForTest() {
        clearGrid()
    }

    internal fun setCannonOrbsForTest(current: CannonOrb, next: CannonOrb) {
        currentOrb = current
        nextOrb = next
        stashedNormalOrb = null
    }

    fun snapshot(): GameRenderSnapshot = GameRenderSnapshot(
        status = status,
        isEndlessMode = isEndlessMode,
        endlessWave = endlessWave,
        levelMeta = levelMeta,
        grid = grid.map { row -> row.toList() },
        rowParityOffset = rowParityOffset,
        currentOrb = currentOrb,
        nextOrb = nextOrb,
        flyingOrb = flyingOrb,
        aimAngleRad = aimAngleRad,
        isAiming = isAiming,
        score = score,
        bestScore = bestScore,
        shotsRemaining = shotsRemaining,
        shotsFiredRun = shotsFiredRun,
        shotsUntilDescent = shotsUntilDescent,
        orbsPoppedRun = orbsPoppedRun,
        orbsPoppedWave = orbsPoppedWave,
        cascadeDropsRun = cascadeDropsRun,
        specialsUsedRun = specialsUsedRun,
        comboStreak = comboStreak,
        maxComboRun = maxComboRun,
        bossCurrentHp = bossCurrentHp,
        bossMaxHp = bossMaxHp,
        rainbowCharges = rainbowCharges,
        bombCharges = bombCharges,
        lightningCharges = lightningCharges,
        starsEarned = starsEarned,
        bannerText = bannerText,
        bannerTimer = bannerTimer,
        screenShake = screenShake,
        fallingOrbs = fallingOrbs.toList(),
        particles = particles.toList(),
        floatingTexts = floatingTexts.toList(),
        waveClearSummary = waveClearSummary
    )
}
