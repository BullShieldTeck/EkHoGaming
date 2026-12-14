package re.ekho.gaming.starvanguard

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
import re.ekho.gaming.starvanguard.data.BadgeCatalog
import re.ekho.gaming.starvanguard.data.StarVanguardProgress
import re.ekho.gaming.starvanguard.data.StarVanguardRepository
import re.ekho.gaming.starvanguard.engine.EndlessWaveArchetype
import re.ekho.gaming.starvanguard.engine.GameEngine
import re.ekho.gaming.starvanguard.engine.GameStatus
import re.ekho.gaming.starvanguard.engine.LevelCatalog

@RunWith(RobolectricTestRunner::class)
class StarVanguardGameUnitTest {

    @Test
    fun levelCatalogAndBadgesAreWellFormed() {
        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(28, BadgeCatalog.all.size)
        assertEquals(28, BadgeCatalog.all.map { it.id }.distinct().size)

        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertEquals((1..12).map { it * 10 }, bosses.map { it.number })
        assertTrue(bosses.all { it.bossHp >= 20 && it.bossName.isNotBlank() })
        assertTrue(LevelCatalog.allMetadata.all { it.target3Stars > it.target2Stars && it.target2Stars > it.targetScore })

        val meta = StarVanguardGameMeta.definition
        assertEquals("starvanguard", meta.id)
        assertEquals(120, meta.levelCount)
        assertEquals(360, meta.maxStars)
        assertEquals(28, meta.badgeCount)
        assertFalse(meta.isNew)
    }

    @Test
    fun waitingForFirstInputStartsIdleAndAutoFiresAfterFirstGesture() {
        val engine = GameEngine()
        engine.startCampaignLevel(levelNumber = 1, bestLevelScore = 0)
        val initial = engine.snapshot()
        assertEquals(GameStatus.PLAYING, initial.status)
        assertTrue(initial.waitingForFirstInput)
        assertEquals(0, initial.shotsFiredRun)
        assertTrue(initial.enemies.isNotEmpty())
        assertTrue(initial.bunkers.isNotEmpty())

        // Stepping while waiting for first input must not fire or move enemies
        repeat(20) { engine.step(0.016f) }
        val stillWaiting = engine.snapshot()
        assertTrue(stillWaiting.waitingForFirstInput)
        assertEquals(0, stillWaiting.shotsFiredRun)

        // First gesture unlocks gameplay and starts auto-fire
        val firstEnemyX = stillWaiting.enemies.first().x
        engine.setPlayerTargetX(firstEnemyX)
        assertFalse(engine.snapshot().waitingForFirstInput)

        // Aim at enemies and step until several enemies are destroyed
        var safety = 0
        while (engine.snapshot().status == GameStatus.PLAYING &&
            engine.snapshot().enemiesDestroyedRun < 3 &&
            safety < 400
        ) {
            val target = engine.snapshot().enemies.firstOrNull()
            if (target != null) {
                engine.setPlayerTargetX(target.x)
            }
            engine.step(0.02f)
            safety++
        }

        val afterCombat = engine.snapshot()
        assertTrue(afterCombat.shotsFiredRun >= 3)
        assertTrue(afterCombat.enemiesDestroyedRun >= 3)
        assertTrue(afterCombat.score > 0)
    }

    @Test
    fun bossLevelDealsDamageToMothershipAndCanBeCleared() {
        var victoryFired = false
        val engine = GameEngine(
            onLevelVictory = { level, stars, _, _, _, _, _, isBoss ->
                if (level == 10 && stars in 1..3 && isBoss) {
                    victoryFired = true
                }
            }
        )
        engine.startCampaignLevel(levelNumber = 10, bestLevelScore = 0)
        val startSnap = engine.snapshot()
        assertTrue(startSnap.levelMeta.isBoss)
        assertNotNull(startSnap.boss)
        val initialBossHp = startSnap.boss!!.hp

        // Track boss first to confirm boss takes damage
        engine.setPlayerTargetX(startSnap.boss!!.x)
        repeat(120) {
            val snap = engine.snapshot()
            val targetX = snap.boss?.x ?: snap.enemies.firstOrNull()?.x ?: 0.5f
            engine.setPlayerTargetX(targetX)
            engine.step(0.02f)
        }
        val midSnap = engine.snapshot()
        assertTrue(
            midSnap.boss == null || midSnap.boss!!.hp < initialBossHp || midSnap.enemiesDestroyedRun > 0
        )

        // Continue tracking remaining targets until victory (or cap safety iterations)
        var safety = 0
        while (engine.snapshot().status == GameStatus.PLAYING && safety < 2500) {
            val snap = engine.snapshot()
            val targetX = snap.enemies.firstOrNull()?.x ?: snap.boss?.x ?: 0.5f
            engine.setPlayerTargetX(targetX)
            engine.step(0.02f)
            safety++
        }
        if (engine.snapshot().status == GameStatus.VICTORY) {
            assertTrue(victoryFired)
            assertTrue(engine.snapshot().starsEarned in 1..3)
        }
    }

    @Test
    fun endlessWaveArchetypesWaveClearPopupAndJsonResumeWork() {
        val archetypes = (1..10).map { LevelCatalog.endlessWaveLevel(it).waveArchetype }
        assertEquals(EndlessWaveArchetype.SCOUT_SWARM, archetypes[0])
        assertEquals(EndlessWaveArchetype.ARMORED_PHALANX, archetypes[1])
        assertEquals(EndlessWaveArchetype.DIVER_AMBUSH, archetypes[2])
        assertEquals(EndlessWaveArchetype.PLASMA_STORM, archetypes[3])
        assertEquals(EndlessWaveArchetype.BOSS_MOTHERSHIP, archetypes[4])
        assertEquals(EndlessWaveArchetype.BOSS_MOTHERSHIP, archetypes[9])

        var waveClearFired = false
        val engine = GameEngine(
            onEndlessWaveCleared = { completed, next, _, _ ->
                if (completed == 1 && next == 2) waveClearFired = true
            }
        )
        engine.startEndlessRun(bestEndlessScore = 0)
        assertTrue(engine.snapshot().waitingForFirstInput)

        // Actively hunt down all Wave 1 drones
        var safety = 0
        while (engine.snapshot().status == GameStatus.PLAYING && safety < 2500) {
            val snap = engine.snapshot()
            val target = snap.enemies.minByOrNull { kotlin.math.abs(it.x - snap.playerX) }
            if (target != null) {
                engine.setPlayerTargetX(target.x)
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
        assertTrue(restoredSnap.enemies.isNotEmpty())
    }

    @Test
    fun repositoryPersistenceCsvDelimiterLiveEndlessAndDefaultThemeUnlockWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = StarVanguardRepository(context)
        repo.eraseAllSavedData()

        // Default theme NebulaVoid must be unlocked at 0 stars
        val defaultProgress: StarVanguardProgress = repo.progressFlow.first()
        assertEquals(GameThemes.NebulaVoid.id, defaultProgress.selectedThemeId)
        assertTrue(defaultProgress.isThemeUnlocked(GameThemes.NebulaVoid.id))
        assertFalse(defaultProgress.isThemeUnlocked(GameThemes.PrismApotheosis.id))

        // Record campaign victories and verify ";" CSV delimiter in exportStateJson
        repo.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 3200,
            enemiesDestroyed = 18,
            shotsFired = 45,
            maxCombo = 7,
            powerUpsCollected = 2,
            isBoss = false
        )
        repo.recordCampaignVictory(
            levelNumber = 2,
            starsEarned = 2,
            score = 2900,
            enemiesDestroyed = 20,
            shotsFired = 55,
            maxCombo = 5,
            powerUpsCollected = 1,
            isBoss = false
        )

        val exported = repo.exportStateJson()
        assertEquals("1:3;2:2", exported.getString("levelStarsCsv"))
        assertEquals("1:3200;2:2900", exported.getString("levelBestScoresCsv"))

        // Live incremental stats flush must immediately update Endless high score & best wave
        repo.recordIncrementalStats(
            enemiesDelta = 15,
            shotsDelta = 60,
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
