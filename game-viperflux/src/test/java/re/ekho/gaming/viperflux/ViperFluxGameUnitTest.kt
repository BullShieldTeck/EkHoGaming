package re.ekho.gaming.viperflux

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.viperflux.data.BadgeCatalog
import re.ekho.gaming.viperflux.data.ViperFluxRepository
import re.ekho.gaming.viperflux.engine.Direction
import re.ekho.gaming.viperflux.engine.GameEngine
import re.ekho.gaming.viperflux.engine.GameStatus
import re.ekho.gaming.viperflux.engine.LevelCatalog

@RunWith(RobolectricTestRunner::class)
class ViperFluxGameUnitTest {

    private lateinit var repository: ViperFluxRepository

    @Before
    fun setUp() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        repository = ViperFluxRepository(app)
        repository.eraseAllSavedData()
    }

    @Test
    fun catalogHas120Levels12Chapters12BossesAnd28Badges() {
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(28, BadgeCatalog.all.size)
        assertEquals(28, BadgeCatalog.all.map { it.id }.toSet().size)

        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertEquals((1..12).map { it * 10 }, bosses.map { it.number })
        bosses.forEach { boss ->
            assertTrue("Boss ${boss.number} must have bossHp > 0", boss.bossHp > 0)
            assertTrue("Boss ${boss.number} must have a bossName", boss.bossName.isNotBlank())
        }

        // Verify all 12 wall patterns leave spawn area free and portals off walls
        for (pattern in 0 until 12) {
            val walls = LevelCatalog.wallsForPattern(pattern)
            LevelCatalog.INITIAL_SNAKE.forEach { seg ->
                assertFalse("Pattern $pattern blocks spawn $seg", seg in walls)
            }
            val portals = LevelCatalog.portalsForLayout(2, walls)
            portals.forEach { pair ->
                assertFalse("Portal A overlaps wall", pair.a in walls)
                assertFalse("Portal B overlaps wall", pair.b in walls)
            }
        }
    }

    @Test
    fun waitingForFirstInputAndDirectionBufferWorkCleanly() {
        val engine = GameEngine()
        engine.startCampaignLevel(1)

        val initial = engine.snapshot()
        assertEquals(GameStatus.PLAYING, initial.status)
        assertTrue(initial.waitingForFirstInput)
        assertEquals(LevelCatalog.SPAWN_HEAD, initial.snake.first())

        // Remains stationary before first input
        repeat(30) { engine.step(0.02f) }
        assertEquals(LevelCatalog.SPAWN_HEAD, engine.snapshot().snake.first())
        assertTrue(engine.snapshot().waitingForFirstInput)

        // Opposite direction on first gesture is ignored
        engine.setDirection(Direction.LEFT)
        assertTrue(engine.snapshot().waitingForFirstInput)

        // Valid first gesture starts movement
        engine.setDirection(Direction.UP)
        assertFalse(engine.snapshot().waitingForFirstInput)
        repeat(15) { engine.step(0.02f) }
        assertTrue("Snake should have moved upward", engine.snapshot().snake.first().row < LevelCatalog.SPAWN_HEAD.row)

        // Buffer two rapid turns (RIGHT then DOWN) without illegal 180 reversal
        engine.setDirection(Direction.RIGHT)
        engine.setDirection(Direction.DOWN)
        repeat(25) { engine.step(0.02f) }
        assertEquals(Direction.DOWN, engine.snapshot().direction)
    }

    @Test
    fun wallCollisionLosesLivesAndTriggersGameOver() {
        val engine = GameEngine()
        engine.startCampaignLevel(1)
        assertEquals(3, engine.snapshot().lives)

        // Drive straight right into the right boundary
        engine.setDirection(Direction.RIGHT)
        repeat(100) {
            if (engine.snapshot().lives == 3) engine.step(0.03f)
        }
        val afterFirstHit = engine.snapshot()
        assertEquals(2, afterFirstHit.lives)
        assertTrue("Snake should wait for first input after losing a life", afterFirstHit.waitingForFirstInput)
        assertEquals(GameStatus.PLAYING, afterFirstHit.status)

        // Lose remaining 2 lives
        repeat(2) {
            engine.setDirection(Direction.RIGHT)
            val beforeLives = engine.snapshot().lives
            repeat(100) {
                if (engine.snapshot().lives == beforeLives && engine.snapshot().status == GameStatus.PLAYING) {
                    engine.step(0.03f)
                }
            }
        }

        val finalSnap = engine.snapshot()
        assertEquals(0, finalSnap.lives)
        assertEquals(GameStatus.GAME_OVER, finalSnap.status)
    }

    @Test
    fun endlessModeJsonRoundTripAndWaveClearAdvance() {
        val engine = GameEngine()
        engine.startEndlessRun(highScore = 500)
        engine.setDirection(Direction.UP)
        repeat(12) { engine.step(0.02f) }

        val exported = engine.exportEndlessRunJson()
        assertNotNull(exported)
        val parsed = JSONObject(exported!!)
        assertEquals(1, parsed.getInt("schema"))
        assertEquals(1, parsed.getInt("endlessWave"))

        // Restore into a fresh engine -> must restore waitingForFirstInput = true
        val restoredEngine = GameEngine()
        assertTrue(restoredEngine.restoreEndlessRunJson(exported, highScore = 500))
        val restoredSnap = restoredEngine.snapshot()
        assertTrue(restoredSnap.isEndlessMode)
        assertEquals(GameStatus.PLAYING, restoredSnap.status)
        assertTrue(restoredSnap.waitingForFirstInput)
        assertEquals(1, restoredSnap.endlessWave)

        // Verify WAVE_CLEAR restoration and advanceEndlessWave()
        parsed.put("status", GameStatus.WAVE_CLEAR.name)
        val waveClearEngine = GameEngine()
        assertTrue(waveClearEngine.restoreEndlessRunJson(parsed.toString(), highScore = 500))
        assertEquals(GameStatus.WAVE_CLEAR, waveClearEngine.snapshot().status)
        assertNotNull(waveClearEngine.snapshot().endlessWaveSummary)

        assertTrue(waveClearEngine.advanceEndlessWave())
        val wave2 = waveClearEngine.snapshot()
        assertEquals(2, wave2.endlessWave)
        assertEquals(GameStatus.PLAYING, wave2.status)
        assertTrue(wave2.waitingForFirstInput)
    }

    @Test
    fun repositoryPersistsWithSemicolonAndUnlocksSolarTempestAtZeroStars() = runTest {
        val initial = repository.progressFlow.first()
        assertEquals(GameThemes.SolarTempest.id, initial.selectedThemeId)
        assertTrue(initial.isThemeUnlocked(GameThemes.SolarTempest.id))

        repository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 1450,
            coresAbsorbed = 10,
            portalsUsed = 2,
            maxLength = 13,
            maxCombo = 4,
            powerUpsCollected = 2,
            isBoss = false
        )
        repository.recordCampaignVictory(
            levelNumber = 2,
            starsEarned = 2,
            score = 1120,
            coresAbsorbed = 9,
            portalsUsed = 1,
            maxLength = 12,
            maxCombo = 3,
            powerUpsCollected = 1,
            isBoss = false
        )

        val exported = repository.exportStateJson()
        assertEquals("1:3;2:2", exported.getString("levelStarsCsv"))
        assertEquals("1:1450;2:1120", exported.getString("levelBestScoresCsv"))

        // Live Endless sync via recordIncrementalStats
        repository.recordIncrementalStats(
            coresDelta = 8,
            portalsDelta = 3,
            powerUpsDelta = 2,
            bossesDefeatedDelta = 1,
            maxLength = 18,
            maxCombo = 5,
            isEndless = true,
            endlessScore = 3200,
            endlessWave = 4,
            countAsGamePlayed = false
        )
        val afterLive = repository.progressFlow.first()
        assertEquals(3200, afterLive.endlessHighScore)
        assertEquals(4, afterLive.endlessBestWave)
        assertEquals(18, afterLive.maxSnakeLength)
        assertEquals(1, afterLive.bossesDefeated)

        // Reset keeps settings
        repository.markTutorialSeen()
        repository.setSoundPackOverride(SoundTimbre.RETRO_SYNTH)
        repository.resetProgressKeepSettings()
        val afterReset = repository.progressFlow.first()
        assertEquals(0, afterReset.totalStars)
        assertEquals(0, afterReset.endlessHighScore)
        assertTrue(afterReset.tutorialSeen)
        assertEquals(SoundTimbre.RETRO_SYNTH, afterReset.soundPackOverride)

        // Import restores exported state
        repository.importStateJson(exported)
        val restored = repository.progressFlow.first()
        assertEquals(5, restored.totalStars)
        assertEquals(3, restored.highestUnlockedLevel)
        assertEquals(19, restored.totalCoresAbsorbed)
    }
}
