package re.ekho.gaming.rexdash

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
import re.ekho.gaming.rexdash.data.BadgeCatalog
import re.ekho.gaming.rexdash.data.RexDashProgress
import re.ekho.gaming.rexdash.data.RexDashRepository
import re.ekho.gaming.rexdash.engine.CollectibleKind
import re.ekho.gaming.rexdash.engine.EndlessWaveArchetype
import re.ekho.gaming.rexdash.engine.GameEngine
import re.ekho.gaming.rexdash.engine.GameSoundEvent
import re.ekho.gaming.rexdash.engine.GameStatus
import re.ekho.gaming.rexdash.engine.LevelCatalog
import re.ekho.gaming.rexdash.engine.ObstacleKind

@RunWith(RobolectricTestRunner::class)
class RexDashGameUnitTest {

    @Test
    fun levelCatalogAndBadgesAreWellFormed() {
        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(28, BadgeCatalog.all.size)
        assertEquals(28, BadgeCatalog.all.map { it.id }.distinct().size)

        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertEquals((1..12).map { it * 10 }, bosses.map { it.number })
        assertTrue(bosses.all { it.bossHp >= 5 && it.bossName.isNotBlank() })
        assertTrue(LevelCatalog.allMetadata.all { it.target3Stars > it.target2Stars && it.target2Stars > it.targetScore })

        val meta = RexDashGameMeta.definition
        assertEquals("rexdash", meta.id)
        assertEquals("RexDash", meta.title)
        assertEquals("Runner", meta.category)
        assertEquals(120, meta.levelCount)
        assertEquals(360, meta.maxStars)
        assertEquals(28, meta.badgeCount)
        assertFalse(meta.isNew)
    }

    @Test
    fun waitingForFirstInputJumpDuckAndCactusClearWork() {
        var jumpSoundCount = 0
        val engine = GameEngine(
            onSoundEvent = { ev ->
                if (ev == GameSoundEvent.Jump) jumpSoundCount++
            }
        )
        engine.startCampaignLevel(levelNumber = 1, bestLevelScore = 0)
        val initial = engine.snapshot()
        assertEquals(GameStatus.PLAYING, initial.status)
        assertTrue(initial.waitingForFirstInput)
        assertEquals(0, initial.distanceMeters)

        // Stepping while waiting for first input must not advance distance or elapsedTime
        repeat(20) { engine.step(0.02f) }
        val stillWaiting = engine.snapshot()
        assertTrue(stillWaiting.waitingForFirstInput)
        assertEquals(0, stillWaiting.distanceMeters)
        assertEquals(0f, stillWaiting.elapsedTime, 0.0001f)

        // First jump unlocks gameplay and launches RexDash into the air
        engine.jump()
        val afterJump = engine.snapshot()
        assertFalse(afterJump.waitingForFirstInput)
        assertEquals(1, jumpSoundCount)

        // Wait until RexDash lands cleanly on ground
        repeat(50) { engine.step(0.02f) }
        assertFalse(engine.snapshot().isAirborne)

        // Inject a small cactus ahead and jump over it
        val clearedBefore = engine.snapshot().obstaclesClearedRun
        engine.injectObstacleForTest(ObstacleKind.SMALL_CACTUS, x = 0.25f)
        engine.jump()
        repeat(45) { engine.step(0.02f) }

        val afterCactus = engine.snapshot()
        assertEquals(3, afterCactus.lives)
        assertTrue(afterCactus.obstaclesClearedRun > clearedBefore)
        assertTrue(afterCactus.score > 0)

        // Wait until grounded, then duck underneath a low-flying pterodactyl
        repeat(25) { engine.step(0.02f) }
        assertFalse(engine.snapshot().isAirborne)
        val clearedBeforePtero = engine.snapshot().obstaclesClearedRun
        engine.setDucking(true)
        engine.injectObstacleForTest(ObstacleKind.PTERODACTYL_LOW, x = 0.24f)
        repeat(40) { engine.step(0.02f) }
        engine.setDucking(false)

        val afterPtero = engine.snapshot()
        assertEquals(3, afterPtero.lives)
        assertTrue(afterPtero.obstaclesClearedRun > clearedBeforePtero)
    }

    @Test
    fun bossLevelEnergyMeteorHitsBossAndDealsDamage() {
        val engine = GameEngine()
        engine.startCampaignLevel(levelNumber = 10, bestLevelScore = 0)
        val startSnap = engine.snapshot()
        assertTrue(startSnap.levelMeta.isBoss)
        assertNotNull(startSnap.boss)
        val initialBossHp = startSnap.boss!!.hp

        engine.triggerFirstInput()
        engine.injectCollectibleForTest(
            kind = CollectibleKind.ENERGY_METEOR,
            x = startSnap.playerX + 0.04f,
            y = startSnap.groundY - 0.05f
        )

        repeat(60) { engine.step(0.02f) }

        val midSnap = engine.snapshot()
        assertTrue(midSnap.boss == null || midSnap.boss!!.hp < initialBossHp)
        assertTrue(midSnap.score > 0)
    }

    @Test
    fun endlessWaveArchetypesWaveClearPopupAndJsonResumeWork() {
        val archetypes = (1..10).map { LevelCatalog.endlessWaveLevel(it).waveArchetype }
        assertEquals(EndlessWaveArchetype.CACTUS_CANYON, archetypes[0])
        assertEquals(EndlessWaveArchetype.PTERO_SKIES, archetypes[1])
        assertEquals(EndlessWaveArchetype.FOSSIL_RUSH, archetypes[2])
        assertEquals(EndlessWaveArchetype.SOLAR_SURGE, archetypes[3])
        assertEquals(EndlessWaveArchetype.MECHA_BOSS, archetypes[4])
        assertEquals(EndlessWaveArchetype.MECHA_BOSS, archetypes[9])

        var waveClearFired = false
        val engine = GameEngine(
            onEndlessWaveCleared = { completed, next, _, _ ->
                if (completed == 1 && next == 2) waveClearFired = true
            }
        )
        engine.startEndlessRun(bestEndlessScore = 0)
        assertTrue(engine.snapshot().waitingForFirstInput)
        engine.triggerFirstInput()

        var safety = 0
        while (engine.snapshot().status == GameStatus.PLAYING && safety < 2200) {
            val snap = engine.snapshot()
            val upcoming = snap.obstacles
                .filter { !it.hitPlayer && it.x >= snap.playerX - 0.01f && it.x <= snap.playerX + 0.17f }
                .minByOrNull { it.x }
            if (upcoming != null) {
                if (upcoming.kind.requiresDuck) {
                    engine.setDucking(true)
                } else {
                    engine.setDucking(false)
                    if (!snap.isAirborne && upcoming.kind != ObstacleKind.PTERODACTYL_HIGH) {
                        engine.jump()
                    }
                }
            } else {
                engine.setDucking(false)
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
        assertTrue(restoredSnap.obstacles.isNotEmpty())
    }

    @Test
    fun repositoryPersistenceCsvDelimiterLiveEndlessAndDefaultThemeUnlockWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = RexDashRepository(context)
        repo.eraseAllSavedData()

        // Default theme Synthwave1986 must be unlocked at 0 stars
        val defaultProgress: RexDashProgress = repo.progressFlow.first()
        assertEquals(GameThemes.Synthwave1986.id, defaultProgress.selectedThemeId)
        assertTrue(defaultProgress.isThemeUnlocked(GameThemes.Synthwave1986.id))
        assertFalse(defaultProgress.isThemeUnlocked(GameThemes.PrismApotheosis.id))

        // Record campaign victories and verify ";" CSV delimiter in exportStateJson
        repo.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 3200,
            distanceMeters = 420,
            obstaclesCleared = 18,
            fossilsCollected = 24,
            maxCombo = 7,
            powerUpsCollected = 2,
            isBoss = false
        )
        repo.recordCampaignVictory(
            levelNumber = 2,
            starsEarned = 2,
            score = 2900,
            distanceMeters = 450,
            obstaclesCleared = 20,
            fossilsCollected = 19,
            maxCombo = 5,
            powerUpsCollected = 1,
            isBoss = false
        )

        val exported = repo.exportStateJson()
        assertEquals("1:3;2:2", exported.getString("levelStarsCsv"))
        assertEquals("1:3200;2:2900", exported.getString("levelBestScoresCsv"))

        // Live incremental stats flush must immediately update Endless high score & best wave
        repo.recordIncrementalStats(
            distanceDelta = 380,
            obstaclesDelta = 15,
            fossilsDelta = 22,
            maxCombo = 9,
            powerUpsDelta = 3,
            bossesDefeatedDelta = 1,
            isEndless = true,
            endlessScore = 8400,
            endlessWave = 5,
            countAsGamePlayed = false
        )
        val summary = repo.summaryStatsFlow.first()
        assertEquals(8400, summary.endlessHighScore)
        assertEquals(5, summary.endlessBestWave)
        assertEquals(5, summary.totalStars)

        // Settings preserved across resetProgressKeepSettings()
        repo.markTutorialSeen()
        repo.setTouchSensitivity(1.4f)
        repo.setSoundPackOverride(SoundTimbre.RETRO_SYNTH)
        repo.resetProgressKeepSettings()

        val afterReset = repo.progressFlow.first()
        assertEquals(1, afterReset.highestUnlockedLevel)
        assertEquals(0, afterReset.totalStars)
        assertEquals(0, afterReset.endlessHighScore)
        assertTrue(afterReset.tutorialSeen)
        assertEquals(1.4f, afterReset.touchSensitivity, 0.01f)
        assertEquals(SoundTimbre.RETRO_SYNTH, afterReset.soundPackOverride)

        // Round-trip importStateJson
        repo.importStateJson(exported)
        val afterImport = repo.progressFlow.first()
        assertEquals(3, afterImport.highestUnlockedLevel)
        assertEquals(5, afterImport.totalStars)
        assertEquals(3200, afterImport.levelBestScores[1])
        assertEquals(2900, afterImport.levelBestScores[2])
    }
}
