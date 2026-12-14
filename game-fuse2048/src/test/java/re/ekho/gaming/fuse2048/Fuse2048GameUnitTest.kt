package re.ekho.gaming.fuse2048

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.fuse2048.data.BadgeCatalog
import re.ekho.gaming.fuse2048.data.Fuse2048Progress
import re.ekho.gaming.fuse2048.data.Fuse2048Repository
import re.ekho.gaming.fuse2048.engine.BOARD_SIZE
import re.ekho.gaming.fuse2048.engine.CellKind
import re.ekho.gaming.fuse2048.engine.EndlessWaveArchetype
import re.ekho.gaming.fuse2048.engine.GameEngine
import re.ekho.gaming.fuse2048.engine.GameStatus
import re.ekho.gaming.fuse2048.engine.LevelCatalog
import re.ekho.gaming.fuse2048.engine.SwipeDirection

@RunWith(RobolectricTestRunner::class)
class Fuse2048GameUnitTest {

    @Test
    fun levelCatalogAndBadgesAreWellFormed() {
        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(28, BadgeCatalog.all.size)
        assertEquals(28, BadgeCatalog.all.map { it.id }.toSet().size)

        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertEquals((1..12).map { it * 10 }, bosses.map { it.number })
        assertTrue(bosses.all { it.bossHp in 6..17 && it.bossName.isNotBlank() })
        assertTrue(LevelCatalog.allMetadata.all { it.target3Stars > it.target2Stars && it.target2Stars > it.targetScore })

        // Default theme MagmaPulse must be unlocked at 0 stars
        val freshProgress = Fuse2048Progress()
        assertTrue(freshProgress.isThemeUnlocked(GameThemes.MagmaPulse.id))
    }

    @Test
    fun swipeMergesIdenticalTilesAndScoresPoints() {
        val engine = GameEngine()
        // Seed a deterministic board via Endless JSON: [2, 2, 0, 0] on row 0
        val cells = MutableList(BOARD_SIZE * BOARD_SIZE) { """{"k":0,"v":0,"s":0}""" }
        cells[0] = """{"k":1,"v":2,"s":0}"""
        cells[1] = """{"k":1,"v":2,"s":0}"""
        val json = """{"schema":1,"endlessWave":1,"score":0,"undoCharges":2,"hammerCharges":1,"swapCharges":1,"grid":[${cells.joinToString(",")}]}"""
        assertTrue(engine.restoreEndlessRunJson(json, bestEndlessScore = 0))
        assertEquals(GameStatus.PLAYING, engine.snapshot().status)

        assertTrue(engine.swipe(SwipeDirection.LEFT))
        val after = engine.snapshot()
        assertEquals(CellKind.TILE, after.grid[0][0].kind)
        assertEquals(4, after.grid[0][0].value)
        assertTrue(after.score > 0)
        assertEquals(1, after.mergesRun)
        assertTrue(after.canUndo)
    }

    @Test
    fun undoHammerAndSwapJokersWorkProperly() {
        val engine = GameEngine()
        val cells = MutableList(BOARD_SIZE * BOARD_SIZE) { """{"k":0,"v":0,"s":0}""" }
        cells[0] = """{"k":1,"v":2,"s":0}"""
        cells[1] = """{"k":1,"v":2,"s":0}"""
        cells[5] = """{"k":1,"v":8,"s":0}"""
        cells[6] = """{"k":2,"v":0,"s":1}""" // sealed stone at (row=1, col=2)
        val json = """{"schema":1,"endlessWave":1,"score":100,"undoCharges":2,"hammerCharges":2,"swapCharges":2,"grid":[${cells.joinToString(",")}]}"""
        assertTrue(engine.restoreEndlessRunJson(json, bestEndlessScore = 100))

        // 1. Swipe + Undo restores previous grid and decrements undoCharges
        assertTrue(engine.swipe(SwipeDirection.LEFT))
        assertEquals(4, engine.snapshot().grid[0][0].value)
        assertTrue(engine.useUndo())
        assertEquals(2, engine.snapshot().grid[0][0].value)
        assertEquals(100, engine.snapshot().score)
        assertEquals(1, engine.snapshot().undoCharges)

        // 2. Hammer destroys sealed stone at (col=2, row=1)
        assertTrue(engine.useHammer(col = 2, row = 1))
        assertEquals(CellKind.EMPTY, engine.snapshot().grid[1][2].kind)
        assertEquals(1, engine.snapshot().hammerCharges)
        assertEquals(1, engine.snapshot().sealsBrokenRun)

        // 3. Swap exchanges (col=0, row=0) [value=2] and (col=1, row=1) [value=8]
        assertTrue(engine.useSwap(col1 = 0, row1 = 0, col2 = 1, row2 = 1))
        assertEquals(8, engine.snapshot().grid[0][0].value)
        assertEquals(2, engine.snapshot().grid[1][1].value)
        assertEquals(1, engine.snapshot().swapCharges)
    }

    @Test
    fun endlessWaveClearPopupAndJsonExportRestoreWork() {
        var waveClearedFired = false
        val engine = GameEngine(
            onEndlessWaveCleared = { completed, next, _, _ ->
                if (completed == 1 && next == 2) waveClearedFired = true
            }
        )
        // Seed two 64 tiles side-by-side on Wave 1 (target 128) so one LEFT swipe clears Wave 1!
        val cells = MutableList(BOARD_SIZE * BOARD_SIZE) { """{"k":0,"v":0,"s":0}""" }
        cells[0] = """{"k":1,"v":64,"s":0}"""
        cells[1] = """{"k":1,"v":64,"s":0}"""
        val json = """{"schema":1,"endlessWave":1,"score":500,"undoCharges":1,"hammerCharges":1,"swapCharges":1,"grid":[${cells.joinToString(",")}]}"""
        assertTrue(engine.restoreEndlessRunJson(json, bestEndlessScore = 500))

        assertTrue(engine.swipe(SwipeDirection.LEFT))
        val clearedSnap = engine.snapshot()
        assertEquals(GameStatus.WAVE_CLEAR, clearedSnap.status)
        assertTrue(waveClearedFired)
        assertEquals(1, clearedSnap.waveClearSummary?.completedWave)
        assertEquals(2, clearedSnap.waveClearSummary?.nextWave)

        // Export while on WAVE_CLEAR saves next wave (wave 2) and restores in PLAYING
        val exported = engine.exportEndlessRunJson()!!
        val restored = GameEngine()
        assertTrue(restored.restoreEndlessRunJson(exported, bestEndlessScore = clearedSnap.score))
        assertEquals(GameStatus.PLAYING, restored.snapshot().status)
        assertEquals(2, restored.snapshot().endlessWave)
        assertEquals(EndlessWaveArchetype.RUNIC_SEALS, restored.snapshot().levelMeta.waveArchetype)

        // Direct advance moves engine into Wave 2 with runic seals spawned
        assertTrue(engine.advanceEndlessWave())
        val wave2 = engine.snapshot()
        assertEquals(GameStatus.PLAYING, wave2.status)
        assertEquals(2, wave2.endlessWave)
        assertTrue(wave2.sealsRemaining >= 2)
    }

    @Test
    fun repositoryPersistenceAndSemicolonSerializationWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = Fuse2048Repository(context)
        repo.eraseAllSavedData()

        repo.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 1800,
            merges = 18,
            sealsBroken = 0,
            moves = 30,
            highestTile = 128,
            maxCombo = 4,
            isBoss = false
        )
        repo.recordCampaignVictory(
            levelNumber = 2,
            starsEarned = 2,
            score = 2200,
            merges = 24,
            sealsBroken = 1,
            moves = 40,
            highestTile = 256,
            maxCombo = 5,
            isBoss = false
        )

        val exported = repo.exportStateJson()
        assertEquals("1:3;2:2", exported.getString("levelStarsCsv"))
        assertEquals("1:1800;2:2200", exported.getString("levelBestScoresCsv"))

        // Live incremental stats updates Endless high score & best wave immediately
        repo.recordIncrementalStats(
            merges = 10,
            sealsBroken = 2,
            moves = 15,
            highestTile = 512,
            maxCombo = 6,
            bossesDefeated = 1,
            isEndless = true,
            endlessScore = 9400,
            endlessWave = 4,
            countGamePlayed = false
        )
        val summary = repo.summaryStatsFlow.first()
        assertEquals(9400, summary.endlessHighScore)
        assertEquals(4, summary.endlessBestWave)
        assertEquals(5, summary.totalStars)

        // Reset keeps tutorialSeen & soundPackOverride
        repo.markTutorialSeen()
        repo.resetProgressKeepSettings()
        val afterReset = repo.progressFlow.first()
        assertEquals(0, afterReset.totalStars)
        assertEquals(0, afterReset.endlessHighScore)
        assertTrue(afterReset.tutorialSeen)
    }
}
