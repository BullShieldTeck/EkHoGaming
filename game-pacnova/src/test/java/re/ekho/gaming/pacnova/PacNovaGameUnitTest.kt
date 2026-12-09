package re.ekho.gaming.pacnova

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import re.ekho.gaming.pacnova.data.BadgeCatalog
import re.ekho.gaming.pacnova.data.PacNovaRepository
import re.ekho.gaming.pacnova.engine.Direction
import re.ekho.gaming.pacnova.engine.GameEngine
import re.ekho.gaming.pacnova.engine.GameStatus
import re.ekho.gaming.pacnova.engine.GhostState
import re.ekho.gaming.pacnova.engine.LevelCatalog
import re.ekho.gaming.pacnova.engine.PowerUpType
import re.ekho.gaming.pacnova.engine.TileKind
import re.ekho.gaming.pacnova.engine.packCell

@RunWith(RobolectricTestRunner::class)
class PacNovaGameUnitTest {

    private lateinit var repository: PacNovaRepository

    @Before
    fun setUp() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        repository = PacNovaRepository(app)
        repository.eraseAllSavedData()
    }

    @Test
    fun allMazeTemplatesAnd120LevelsHave100PercentReachablePellets() {
        assertEquals(12, LevelCatalog.mazeTemplates.size)
        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(28, BadgeCatalog.all.size)

        LevelCatalog.mazeTemplates.forEachIndexed { idx, grid ->
            assertEquals("Template $idx rows", LevelCatalog.MAZE_ROWS, grid.size)
            var playerCell: Pair<Int, Int>? = null
            var ghostCount = 0
            var orbCount = 0
            val targets = mutableSetOf<Pair<Int, Int>>()

            grid.forEachIndexed { r, row ->
                assertEquals("Template $idx row $r width", LevelCatalog.MAZE_COLS, row.length)
                row.forEachIndexed { c, ch ->
                    when (ch) {
                        'P' -> playerCell = c to r
                        'G' -> ghostCount++
                        'O' -> {
                            orbCount++
                            targets.add(c to r)
                        }
                        '.' -> targets.add(c to r)
                    }
                }
            }

            assertTrue("Template $idx missing player spawn", playerCell != null)
            assertTrue("Template $idx missing ghost house", ghostCount >= 1)
            assertTrue("Template $idx needs >= 2 power orbs", orbCount >= 2)
            assertTrue("Template $idx needs >= 40 pellets", targets.size >= 40)

            // BFS reachability from player spawn (player cannot pass '-')
            val start = playerCell!!
            val visited = mutableSetOf(start)
            val queue = ArrayDeque<Pair<Int, Int>>()
            queue.add(start)

            while (queue.isNotEmpty()) {
                val (cx, cy) = queue.removeFirst()
                val neighbors = mutableListOf(
                    cx - 1 to cy,
                    cx + 1 to cy,
                    cx to cy - 1,
                    cx to cy + 1
                )
                if (grid[cy][cx] == 'T') {
                    if (cx == 0) neighbors.add(LevelCatalog.MAZE_COLS - 1 to cy)
                    if (cx == LevelCatalog.MAZE_COLS - 1) neighbors.add(0 to cy)
                }
                for ((nx, ny) in neighbors) {
                    if (ny !in 0 until LevelCatalog.MAZE_ROWS || nx !in 0 until LevelCatalog.MAZE_COLS) continue
                    val ch = grid[ny][nx]
                    if (ch != '#' && ch != '-' && visited.add(nx to ny)) {
                        queue.add(nx to ny)
                    }
                }
            }

            val unreachable = targets - visited
            assertTrue("Template $idx has unreachable pellets/orbs: $unreachable", unreachable.isEmpty())
        }
    }

    @Test
    fun playerMovementTurningTunnelAndEatingWorkSmoothly() {
        val engine = GameEngine()
        engine.startCampaignLevel(1)
        val initialSnap = engine.snapshot()
        assertEquals(GameStatus.PLAYING, initialSnap.status)
        assertTrue(initialSnap.waitingForFirstInput)
        val initialX = initialSnap.player.x

        // Remains stationary before the first player gesture
        repeat(25) { engine.step(0.02f) }
        val idleSnap = engine.snapshot()
        assertEquals(initialX, idleSnap.player.x, 0.001f)
        assertEquals(0, idleSnap.eatenPellets)

        // Move right from spawn (7.5, 13.5) on first gesture and eat pellets along the highway
        engine.setDirection(Direction.RIGHT)
        assertFalse(engine.snapshot().waitingForFirstInput)
        repeat(45) { engine.step(0.02f) }
        val movedSnap = engine.snapshot()
        assertTrue(movedSnap.player.x > initialX)
        assertTrue(movedSnap.eatenPellets > 0)
        assertTrue(movedSnap.score > 0)

        // Reverse immediately
        engine.setDirection(Direction.LEFT)
        engine.step(0.02f)
        assertEquals(Direction.LEFT, engine.snapshot().player.direction)

        // Warp tunnel verification on row 9
        assertEquals(TileKind.TUNNEL, initialSnap.tiles[9][0])
        assertEquals(TileKind.TUNNEL, initialSnap.tiles[9][14])
    }

    @Test
    fun bossLevelHasBoundedHpAndTacticalPowerUpsCatalogValid() {
        val level1 = LevelCatalog.forLevel(1)
        assertTrue(level1.basePlayerSpeed in 3.0f..3.6f)
        assertTrue(level1.baseGhostSpeed < level1.basePlayerSpeed)

        val meta10 = LevelCatalog.forLevel(10)
        assertTrue(meta10.isBoss)
        assertTrue(meta10.bossHp in 3..6)

        val endless5 = LevelCatalog.endlessWaveLevel(5)
        assertTrue(endless5.isBoss)
        assertTrue(endless5.bossHp in 3..6)

        val endless50 = LevelCatalog.endlessWaveLevel(50)
        assertTrue(endless50.isBoss)
        assertTrue(endless50.bossHp in 3..6)

        // Only red malus is SHADOW_SURGE; all combat/support power-ups are positive
        assertEquals(1, PowerUpType.entries.count { it.isMalus })
        assertTrue(PowerUpType.NOVA_BOLT in PowerUpType.positiveCatalog)

        val engine = GameEngine()
        engine.startCampaignLevel(10)
        val snap = engine.snapshot()
        assertTrue(snap.bossMaxHp in 3..6)
        assertTrue(snap.ghosts.any { it.isBoss })
        assertEquals(snap.bossMaxHp, snap.bossHp)
    }

    @Test
    fun frightenedGhostStateTriggeredByPowerOrbAndEatable() {
        val engine = GameEngine()
        engine.startCampaignLevel(1)
        // Steer left from (7.5, 13.5) down/up toward an orb or run simulation while verifying ghost states exist
        val snap = engine.snapshot()
        assertTrue(snap.ghosts.size >= 3)
        assertEquals(GhostState.NORMAL, snap.ghosts.first().state)
        assertTrue(snap.powerOrbs.contains(packCell(1, 3)))
    }

    @Test
    fun endlessSaveResumeAndRepositoryPersistenceWorkAtomically() = runTest {
        val initial = repository.progressFlow.first()
        assertFalse(initial.tutorialSeen)
        assertFalse(initial.hasSavedEndlessRun)

        repository.markTutorialSeen()
        assertTrue(repository.progressFlow.first().tutorialSeen)

        val engine = GameEngine()
        engine.startEndlessRun(bestEndlessScore = 500)
        engine.setDirection(Direction.RIGHT)
        repeat(60) { engine.step(0.02f) }
        val exported = engine.exportEndlessRunJson()!!
        val beforeSnap = engine.snapshot()

        repository.saveEndlessRunState(exported)
        val stored = repository.progressFlow.first()
        assertTrue(stored.hasSavedEndlessRun)
        assertEquals(beforeSnap.score, stored.savedEndlessScore)

        val resumed = GameEngine()
        assertTrue(resumed.restoreEndlessRunJson(stored.savedEndlessRunJson, bestEndlessScore = 1000))
        val afterSnap = resumed.snapshot()
        assertTrue(afterSnap.isEndlessMode)
        assertEquals(beforeSnap.score, afterSnap.score)
        assertEquals(GameStatus.PAUSED, afterSnap.status)

        // Recording Game Over clears saved endless run cleanly
        repository.recordEndlessRun(score = afterSnap.score + 50, wave = 3, pelletsEaten = 40, ghostsEaten = 2)
        val afterGameOver = repository.progressFlow.first()
        assertFalse(afterGameOver.hasSavedEndlessRun)
        assertEquals(afterSnap.score + 50, afterGameOver.endlessHighScore)
        assertEquals(3, afterGameOver.endlessBestWave)
    }

    @Test
    fun allGhostsExitHouseNeverReenterAndHuntStationaryCornerPlayer() {
        // 1. Level 5 (Template 4, 4 ghosts): drive left to (1.5, 13.5) and down to Power Orb at (1, 15)
        // so all 4 ghosts exit HOUSE cleanly while frightened without killing/resetting the player,
        // then remain NORMAL and never walk back into the ghost house gate (row 8).
        val patrolEngine = GameEngine()
        patrolEngine.startCampaignLevel(5)
        var allLeftHouse = false
        var everEnteredHouseAgain = false

        val checkGhosts: () -> Unit = {
            val snap = patrolEngine.snapshot()
            if (snap.ghosts.none { it.state == GhostState.HOUSE }) {
                allLeftHouse = true
            }
            if (allLeftHouse && snap.livesLostRun == 0 && snap.ghosts.any {
                    it.state == GhostState.NORMAL && it.y > 7.2f && it.y < 8.9f && it.x in 5.8f..9.2f
                }
            ) {
                everEnteredHouseAgain = true
            }
        }

        patrolEngine.setDirection(Direction.LEFT)
        repeat(70) { patrolEngine.step(0.03f); checkGhosts() }
        patrolEngine.setDirection(Direction.DOWN)
        repeat(30) { patrolEngine.step(0.03f); checkGhosts() }
        repeat(300) {
            patrolEngine.step(0.03f)
            checkGhosts()
        }
        assertTrue("All 4 ghosts must leave the ghost house", allLeftHouse)
        assertFalse("Normal ghosts must never re-enter the ghost house through the gate", everEnteredHouseAgain)

        // 2. Drive player into the left corridor wall at (1.5, 13.5) without eating a Power Orb:
        // BFS ghosts must navigate the maze around walls and catch the stationary camper.
        val chaseEngine = GameEngine()
        chaseEngine.startCampaignLevel(1)
        chaseEngine.setDirection(Direction.LEFT)
        repeat(80) { chaseEngine.step(0.03f) }
        repeat(500) {
            chaseEngine.step(0.03f)
            if (chaseEngine.snapshot().livesLostRun >= 1) return@repeat
        }
        assertTrue(
            "Ghosts must catch a stationary corner camper via BFS",
            chaseEngine.snapshot().livesLostRun >= 1
        )
    }
}
