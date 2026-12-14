package re.ekho.gaming.skywing

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.skywing.data.BadgeCatalog
import re.ekho.gaming.skywing.data.SkyWingProgress
import re.ekho.gaming.skywing.data.SkyWingRepository
import re.ekho.gaming.skywing.engine.EndlessWaveArchetype
import re.ekho.gaming.skywing.engine.GameEngine
import re.ekho.gaming.skywing.engine.GameStatus
import re.ekho.gaming.skywing.engine.LevelCatalog

@RunWith(RobolectricTestRunner::class)
class SkyWingGameUnitTest {

    @Test
    fun levelCatalogAndBadgesAreWellFormed() {
        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(28, BadgeCatalog.all.size)
        assertEquals(28, BadgeCatalog.all.map { it.id }.distinct().size)

        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertEquals((1..12).map { it * 10 }, bosses.map { it.number })
        assertTrue(bosses.all { it.bossHp >= 10 && it.bossName.isNotBlank() })
        assertTrue(LevelCatalog.allMetadata.all { it.target3Stars > it.target2Stars && it.target2Stars > it.targetScore })

        val meta = SkyWingGameMeta.definition
        assertEquals("skywing", meta.id)
        assertEquals("SkyWing", meta.title)
        assertEquals(120, meta.levelCount)
        assertEquals(360, meta.maxStars)
        assertEquals(28, meta.badgeCount)
        assertFalse(meta.isNew)
    }

    @Test
    fun waitingForFirstInputStartsIdleAndFlapPassesGatesForScore() {
        val engine = GameEngine()
        engine.startCampaignLevel(levelNumber = 1, bestLevelScore = 0)
        val initial = engine.snapshot()
        assertEquals(GameStatus.PLAYING, initial.status)
        assertTrue(initial.waitingForFirstInput)
        assertEquals(0, initial.flapsRun)
        assertTrue(initial.gates.isNotEmpty())

        // Stepping while waiting for first input must not move gates or bird
        val firstGateXBefore = initial.gates.first().x
        repeat(20) { engine.step(0.016f) }
        val stillWaiting = engine.snapshot()
        assertTrue(stillWaiting.waitingForFirstInput)
        assertEquals(firstGateXBefore, stillWaiting.gates.first().x, 0.0001f)

        // First flap unlocks gameplay
        engine.flap()
        val afterFlap = engine.snapshot()
        assertFalse(afterFlap.waitingForFirstInput)
        assertEquals(1, afterFlap.flapsRun)
        assertTrue(afterFlap.birdVy < 0f)

        // Auto-pilot SkyWing through gates until at least 2 gates are passed
        var safety = 0
        while (engine.snapshot().status == GameStatus.PLAYING &&
            engine.snapshot().gatesPassedRun < 2 &&
            safety < 500
        ) {
            val snap = engine.snapshot()
            val nextGate = snap.gates.firstOrNull { !it.passed }
            val targetY = nextGate?.gapCenterY ?: 0.48f
            if (snap.birdY > targetY + 0.02f && snap.birdVy > -0.1f) {
                engine.flap()
            }
            engine.step(0.02f)
            safety++
        }

        val afterFlight = engine.snapshot()
        assertTrue(afterFlight.gatesPassedRun >= 2)
        assertTrue(afterFlight.score > 0)
    }

    @Test
    fun bossLevelTakesDamageWhenPassingGates() {
        val engine = GameEngine()
        engine.startCampaignLevel(levelNumber = 10, bestLevelScore = 0)
        val startSnap = engine.snapshot()
        assertTrue(startSnap.levelMeta.isBoss)
        assertNotNull(startSnap.boss)
        val initialHp = startSnap.boss!!.hp

        engine.flap()
        var safety = 0
        while (engine.snapshot().status == GameStatus.PLAYING &&
            (engine.snapshot().boss?.hp ?: 0) >= initialHp &&
            safety < 450
        ) {
            val snap = engine.snapshot()
            val nextGate = snap.gates.firstOrNull { !it.passed }
            val targetY = nextGate?.gapCenterY ?: 0.48f
            if (snap.birdY > targetY + 0.02f && snap.birdVy > -0.1f) {
                engine.flap()
            }
            engine.step(0.02f)
            safety++
        }

        val midSnap = engine.snapshot()
        assertTrue(midSnap.boss == null || midSnap.boss!!.hp < initialHp)
    }

    @Test
    fun endlessWaveArchetypesWaveClearPopupAndJsonResumeWork() {
        val archetypes = (1..10).map { LevelCatalog.endlessWaveLevel(it).waveArchetype }
        assertEquals(EndlessWaveArchetype.SKY_BREEZE, archetypes[0])
        assertEquals(EndlessWaveArchetype.MOVING_PILLARS, archetypes[1])
        assertEquals(EndlessWaveArchetype.UPDRAFT_CANYON, archetypes[2])
        assertEquals(EndlessWaveArchetype.STORM_GALE, archetypes[3])
        assertEquals(EndlessWaveArchetype.WIND_TITAN_BOSS, archetypes[4])
        assertEquals(EndlessWaveArchetype.WIND_TITAN_BOSS, archetypes[9])

        var waveClearFired = false
        val engine = GameEngine(
            onEndlessWaveCleared = { completed, next, _, _ ->
                if (completed == 1 && next == 2) waveClearFired = true
            }
        )
        engine.startEndlessRun(bestEndlessScore = 0)
        assertTrue(engine.snapshot().waitingForFirstInput)

        engine.flap()
        var safety = 0
        while (engine.snapshot().status == GameStatus.PLAYING && safety < 2500) {
            val snap = engine.snapshot()
            val nextGate = snap.gates.firstOrNull { !it.passed }
            val targetY = nextGate?.gapCenterY ?: 0.48f
            if (snap.birdY > targetY + 0.015f && snap.birdVy > -0.12f) {
                engine.flap()
            }
            engine.step(0.02f)
            safety++
        }

        val clearedSnap = engine.snapshot()
        assertEquals(GameStatus.WAVE_CLEAR, clearedSnap.status)
        assertTrue(waveClearFired)
        assertNotNull(clearedSnap.waveClearSummary)
        assertEquals(1, clearedSnap.waveClearSummary!!.completedWave)
        assertEquals(2, clearedSnap.waveClearSummary!!.nextWave)

        // Export JSON during WAVE_CLEAR (saves next wave as freshWave)
        val jsonStr = engine.exportEndlessRunJson()
        assertNotNull(jsonStr)
        val parsed = JSONObject(jsonStr!!)
        assertEquals(1, parsed.getInt("schema"))
        assertEquals(2, parsed.getInt("endlessWave"))
        assertTrue(parsed.getBoolean("freshWave"))

        // Advance wave directly in engine
        engine.advanceEndlessWave()
        val wave2Snap = engine.snapshot()
        assertEquals(GameStatus.PLAYING, wave2Snap.status)
        assertEquals(2, wave2Snap.endlessWave)
        assertTrue(wave2Snap.waitingForFirstInput)

        // Restore JSON into fresh engine -> must restore into PLAYING with waitingForFirstInput = true
        val restored = GameEngine()
        assertTrue(restored.restoreEndlessRunJson(jsonStr, bestEndlessScore = 500))
        val restoredSnap = restored.snapshot()
        assertEquals(GameStatus.PLAYING, restoredSnap.status)
        assertTrue(restoredSnap.waitingForFirstInput)
        assertEquals(2, restoredSnap.endlessWave)
        assertEquals(clearedSnap.score, restoredSnap.score)
        assertTrue(restoredSnap.gates.isNotEmpty())
    }

    @Test
    fun repositoryPersistenceCsvDelimiterLiveEndlessAndDefaultThemeUnlockWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = SkyWingRepository(context)
        repo.eraseAllSavedData()

        // Default theme CryoGlacier must be unlocked at 0 stars
        val defaultProgress: SkyWingProgress = repo.progressFlow.first()
        assertEquals(GameThemes.CryoGlacier.id, defaultProgress.selectedThemeId)
        assertTrue(defaultProgress.isThemeUnlocked(GameThemes.CryoGlacier.id))
        assertFalse(defaultProgress.isThemeUnlocked(GameThemes.PrismApotheosis.id))

        // Record campaign victories and verify ";" CSV delimiter in exportStateJson
        repo.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 2600,
            gatesPassed = 8,
            ringsCollected = 5,
            flaps = 34,
            maxCombo = 7,
            powerUpsCollected = 2,
            isBoss = false
        )
        repo.recordCampaignVictory(
            levelNumber = 2,
            starsEarned = 2,
            score = 2100,
            gatesPassed = 9,
            ringsCollected = 4,
            flaps = 40,
            maxCombo = 5,
            powerUpsCollected = 1,
            isBoss = false
        )

        val exported = repo.exportStateJson()
        assertEquals("1:3;2:2", exported.getString("levelStarsCsv"))
        assertEquals("1:2600;2:2100", exported.getString("levelBestScoresCsv"))

        // Live incremental stats flush must immediately update Endless high score & best wave
        repo.recordIncrementalStats(
            gatesDelta = 12,
            ringsDelta = 8,
            flapsDelta = 50,
            maxCombo = 9,
            powerUpsDelta = 3,
            bossesDefeatedDelta = 1,
            isEndless = true,
            endlessScore = 7200,
            endlessWave = 5,
            countAsGamePlayed = false
        )
        val summary = repo.summaryStatsFlow.first()
        assertEquals(7200, summary.endlessHighScore)
        assertEquals(5, summary.endlessBestWave)
        assertEquals(5, summary.totalStars)

        // Settings preserved across resetProgressKeepSettings()
        repo.markTutorialSeen()
        repo.setTouchSensitivity(1.35f)
        repo.setSoundPackOverride(SoundTimbre.CRYSTAL_GLASS)
        repo.resetProgressKeepSettings()

        val afterReset = repo.progressFlow.first()
        assertEquals(1, afterReset.highestUnlockedLevel)
        assertEquals(0, afterReset.totalStars)
        assertEquals(0, afterReset.endlessHighScore)
        assertTrue(afterReset.tutorialSeen)
        assertEquals(1.35f, afterReset.touchSensitivity, 0.01f)
        assertEquals(SoundTimbre.CRYSTAL_GLASS, afterReset.soundPackOverride)

        // Round-trip importStateJson
        repo.importStateJson(exported)
        val afterImport = repo.progressFlow.first()
        assertEquals(3, afterImport.highestUnlockedLevel)
        assertEquals(5, afterImport.totalStars)
        assertEquals(2600, afterImport.levelBestScores[1])
        assertEquals(2100, afterImport.levelBestScores[2])
    }
}
