package re.ekho.gaming.poolnova

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.poolnova.data.BadgeCatalog
import re.ekho.gaming.poolnova.data.PoolNovaProgress
import re.ekho.gaming.poolnova.data.PoolNovaRepository
import re.ekho.gaming.poolnova.engine.BallColor
import re.ekho.gaming.poolnova.engine.EndlessWaveArchetype
import re.ekho.gaming.poolnova.engine.GameEngine
import re.ekho.gaming.poolnova.engine.GameSoundEvent
import re.ekho.gaming.poolnova.engine.GameStatus
import re.ekho.gaming.poolnova.engine.LevelCatalog
import re.ekho.gaming.poolnova.engine.MatchMode
import re.ekho.gaming.poolnova.engine.PoolBall
import re.ekho.gaming.poolnova.engine.TABLE_HEIGHT
import re.ekho.gaming.poolnova.engine.TABLE_WIDTH
import kotlin.math.PI
import kotlin.math.atan2

@RunWith(RobolectricTestRunner::class)
class PoolNovaGameUnitTest {

    @Test
    fun levelCatalogBadgesAndMetaAreWellFormed() {
        assertEquals("poolnova", PoolNovaGameMeta.definition.id)
        assertEquals("PoolNova", PoolNovaGameMeta.definition.title)
        assertEquals("Billard", PoolNovaGameMeta.definition.category)
        assertEquals(120, PoolNovaGameMeta.definition.levelCount)
        assertEquals(360, PoolNovaGameMeta.definition.maxStars)
        assertEquals(28, PoolNovaGameMeta.definition.badgeCount)
        assertTrue(PoolNovaGameMeta.definition.isNew)

        assertEquals(120, LevelCatalog.allMetadata.size)
        assertEquals(12, LevelCatalog.chapters.size)
        assertEquals(28, BadgeCatalog.all.size)
        assertEquals(28, BadgeCatalog.all.map { it.id }.distinct().size)

        val bosses = LevelCatalog.allMetadata.filter { it.isBoss }
        assertEquals(12, bosses.size)
        assertEquals((10..120 step 10).toList(), bosses.map { it.number })
        assertTrue(bosses.all { it.bossName.isNotBlank() && it.matchMode == MatchMode.VS_AI })
        assertTrue(LevelCatalog.allMetadata.all { it.target3Stars > it.target2Stars && it.target2Stars > it.targetScore })
    }

    @Test
    fun physicsCollisionRailBounceAndPocketCaptureWork() {
        val events = mutableListOf<GameSoundEvent>()
        val engine = GameEngine(onSoundEvent = { events.add(it) })
        engine.startEndlessRun(bestEndlessScore = 0)
        engine.clearBallsForTest()

        // Line up cue ball and a Yellow ball directly toward top-right pocket (TABLE_WIDTH - 0.14, 0.14)
        val pocketX = TABLE_WIDTH - 0.14f
        val pocketY = 0.14f
        val targetX = pocketX - 1.0f
        val targetY = pocketY + 1.0f
        val cueX = targetX - 1.5f
        val cueY = targetY + 1.5f

        engine.addBallForTest(PoolBall(id = 0, color = BallColor.CUE, number = 0, x = cueX, y = cueY))
        engine.addBallForTest(PoolBall(id = 1, color = BallColor.YELLOW, number = 1, x = targetX, y = targetY))
        // Keep another yellow & eight ball far away so the rack doesn't finish yet
        engine.addBallForTest(PoolBall(id = 2, color = BallColor.YELLOW, number = 2, x = 2.0f, y = 14.0f))
        engine.addBallForTest(PoolBall(id = 3, color = BallColor.EIGHT, number = 8, x = 8.0f, y = 14.0f))

        val aimAngle = atan2(targetY - cueY, targetX - cueX)
        assertTrue(engine.shoot(aimAngle, power = 0.85f))

        var steps = 0
        while (engine.snapshot().ballsMoving && steps < 400) {
            engine.stepVisuals(0.016f)
            steps++
        }

        val snap = engine.snapshot()
        assertFalse(snap.ballsMoving)
        val yellow1 = snap.balls.first { it.id == 1 }
        assertTrue("Expected Yellow ball #1 to be pocketed", yellow1.pocketed)
        assertFalse("Open table should now assign P1 Yellow", snap.isTableOpen)
        assertEquals(BallColor.YELLOW, snap.player1Color)
        assertEquals(BallColor.RED, snap.player2Color)
        assertTrue(snap.score > 0)
        assertTrue(events.any { it is GameSoundEvent.CueHit })
        assertTrue(events.any { it is GameSoundEvent.BallCollide })
        assertTrue(events.any { it is GameSoundEvent.Pocket })

        // Verify rail bounce on a horizontal shot into left rail (y = 5.0 away from side pocket at 9.0)
        events.clear()
        engine.clearBallsForTest()
        engine.addBallForTest(PoolBall(id = 0, color = BallColor.CUE, number = 0, x = 1.4f, y = 5.0f))
        engine.addBallForTest(PoolBall(id = 1, color = BallColor.YELLOW, number = 1, x = 8.0f, y = 14.0f))
        assertTrue(engine.shoot(PI.toFloat(), power = 0.7f))
        repeat(60) {
            if (engine.snapshot().ballsMoving) engine.stepVisuals(0.016f)
        }
        assertTrue("Expected WallBounce sound event", events.any { it is GameSoundEvent.WallBounce })
    }

    @Test
    fun foulScratchGivesBallInHandAndTwoPlayerModeSwitchesTurns() {
        val events = mutableListOf<GameSoundEvent>()
        var twoPlayerWinner = 0
        val engine = GameEngine(
            onSoundEvent = { events.add(it) },
            onTwoPlayerMatchFinished = { winner, _, _, _ -> twoPlayerWinner = winner }
        )
        engine.startLocalTwoPlayerMatch()
        assertEquals(MatchMode.LOCAL_2P, engine.snapshot().matchMode)
        assertEquals(1, engine.snapshot().activePlayer)

        // Setup a foul shot: P1 shoots cue ball directly into mid-left pocket without hitting any object ball
        engine.clearBallsForTest()
        engine.addBallForTest(PoolBall(id = 0, color = BallColor.CUE, number = 0, x = 1.2f, y = TABLE_HEIGHT * 0.5f))
        engine.addBallForTest(PoolBall(id = 1, color = BallColor.RED, number = 9, x = 8.0f, y = 4.0f))
        engine.addBallForTest(PoolBall(id = 2, color = BallColor.EIGHT, number = 8, x = 2.0f, y = 2.0f))

        assertTrue(engine.shoot(PI.toFloat(), power = 0.7f))
        var steps = 0
        while (engine.snapshot().ballsMoving && steps < 400) {
            engine.stepVisuals(0.016f)
            steps++
        }

        val afterFoul = engine.snapshot()
        assertTrue("Foul must grant ball-in-hand", afterFoul.ballInHand)
        assertEquals("Turn must pass to Player 2", 2, afterFoul.activePlayer)
        assertTrue(events.any { it is GameSoundEvent.Foul })

        // Player 2 uses ball-in-hand to place cue ball cleanly and pot the 8-ball legally (no reds left)
        engine.setTableStateForTest(isOpen = false, p1Color = BallColor.YELLOW, p2Color = BallColor.RED, active = 2, inHand = true)
        // Remove red ball so P2 has 0 reds remaining and legally targets #8
        engine.clearBallsForTest()
        engine.addBallForTest(PoolBall(id = 0, color = BallColor.CUE, number = 0, x = 5.0f, y = 5.0f))
        engine.addBallForTest(PoolBall(id = 2, color = BallColor.EIGHT, number = 8, x = 1.14f, y = 1.14f))
        assertTrue(engine.setCueBallPosition(2.4f, 2.4f))

        val eightAngle = atan2(1.14f - 2.4f, 1.14f - 2.4f)
        assertTrue(engine.shoot(eightAngle, power = 0.85f))
        steps = 0
        while (engine.snapshot().ballsMoving && steps < 400) {
            engine.stepVisuals(0.016f)
            steps++
        }

        val winSnap = engine.snapshot()
        assertEquals(GameStatus.VICTORY, winSnap.status)
        assertEquals(2, winSnap.winnerPlayer)
        assertEquals(2, twoPlayerWinner)
    }

    @Test
    fun endlessWavesWaveClearAndJsonSaveRestoreWork() {
        assertEquals(EndlessWaveArchetype.OPEN_BREAK, LevelCatalog.endlessWaveLevel(1).waveArchetype)
        assertEquals(EndlessWaveArchetype.SPEED_RACK, LevelCatalog.endlessWaveLevel(2).waveArchetype)
        assertEquals(EndlessWaveArchetype.TACTICAL_CUSHION, LevelCatalog.endlessWaveLevel(3).waveArchetype)
        assertEquals(EndlessWaveArchetype.PRECISION_DUEL, LevelCatalog.endlessWaveLevel(4).waveArchetype)
        assertEquals(EndlessWaveArchetype.CHAMPION_BOSS, LevelCatalog.endlessWaveLevel(5).waveArchetype)
        assertEquals(EndlessWaveArchetype.CHAMPION_BOSS, LevelCatalog.endlessWaveLevel(10).waveArchetype)

        var waveClearedFired = false
        val engine = GameEngine(
            onEndlessWaveCleared = { completed, next, _, _ ->
                if (completed == 1 && next == 2) waveClearedFired = true
            }
        )
        engine.startEndlessRun(bestEndlessScore = 100)
        engine.clearBallsForTest()
        engine.setTableStateForTest(isOpen = false, p1Color = BallColor.YELLOW, p2Color = BallColor.RED, active = 1, inHand = false)

        // All Yellows cleared, only 8-ball remains -> potting 8-ball wins wave 1 -> WAVE_CLEAR!
        engine.addBallForTest(PoolBall(id = 0, color = BallColor.CUE, number = 0, x = 2.4f, y = 2.4f))
        engine.addBallForTest(PoolBall(id = 8, color = BallColor.EIGHT, number = 8, x = 1.14f, y = 1.14f))

        val aimAngle = atan2(1.14f - 2.4f, 1.14f - 2.4f)
        assertTrue(engine.shoot(aimAngle, power = 0.85f))
        var steps = 0
        while (engine.snapshot().ballsMoving && steps < 400) {
            engine.stepVisuals(0.016f)
            steps++
        }

        val waveClearSnap = engine.snapshot()
        assertEquals(GameStatus.WAVE_CLEAR, waveClearSnap.status)
        assertTrue(waveClearedFired)
        val summary = waveClearSnap.waveClearSummary
        assertNotNull(summary)
        assertEquals(1, summary!!.completedWave)
        assertEquals(2, summary.nextWave)
        assertTrue(summary.bonusScore > 0)

        // Exporting on WAVE_CLEAR saves schema=1 and next wave (wave 2), restoring directly in PLAYING
        val exportedOnWaveClear = engine.exportEndlessRunJson()
        assertNotNull(exportedOnWaveClear)
        assertTrue(exportedOnWaveClear!!.contains("\"schema\":1"))
        val restored = GameEngine()
        assertTrue(restored.restoreEndlessRunJson(exportedOnWaveClear, bestEndlessScore = waveClearSnap.score))
        assertEquals(GameStatus.PLAYING, restored.snapshot().status)
        assertEquals(2, restored.snapshot().endlessWave)
        assertEquals(waveClearSnap.score, restored.snapshot().score)

        // Advancing directly moves into wave 2 PLAYING
        assertTrue(engine.advanceEndlessWave())
        assertEquals(GameStatus.PLAYING, engine.snapshot().status)
        assertEquals(2, engine.snapshot().endlessWave)
    }

    @Test
    fun repositoryPersistenceCsvSemicolonAndLiveEndlessSyncWork() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = PoolNovaRepository(context)
        repo.eraseAllSavedData()

        // Default theme PrismApotheosis is unlocked at 0 stars
        val initial: PoolNovaProgress = repo.progressFlow.first()
        assertEquals(GameThemes.PrismApotheosis.id, initial.selectedThemeId)
        assertTrue(initial.isThemeUnlocked(GameThemes.PrismApotheosis.id))

        repo.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 3600,
            shotsFired = 7,
            ballsPocketed = 4,
            eightBallsSunk = 1,
            cleanRack = true,
            aiWin = false,
            maxCombo = 4,
            isBoss = false
        )
        repo.recordCampaignVictory(
            levelNumber = 2,
            starsEarned = 2,
            score = 2500,
            shotsFired = 9,
            ballsPocketed = 3,
            eightBallsSunk = 1,
            cleanRack = false,
            aiWin = false,
            maxCombo = 2,
            isBoss = false
        )

        val exported = repo.exportStateJson()
        assertEquals("1:3;2:2", exported.getString("levelStarsCsv"))
        assertEquals("1:3600;2:2500", exported.getString("levelBestScoresCsv"))

        // Live Endless stats flush updates summaryStatsFlow immediately
        repo.recordIncrementalStats(
            shotsFired = 12,
            ballsPocketed = 8,
            eightBallsSunk = 2,
            cleanRacks = 1,
            aiWins = 2,
            twoPlayerMatches = 0,
            maxCombo = 5,
            bossesDefeated = 1,
            isEndless = true,
            endlessScore = 8400,
            endlessWave = 4,
            countGamePlayed = false
        )
        val summary = repo.summaryStatsFlow.first()
        assertEquals(8400, summary.endlessHighScore)
        assertEquals(4, summary.endlessBestWave)
        assertEquals(5, summary.totalStars)

        // resetProgressKeepSettings preserves tutorialSeen, aimSensitivity & soundPackOverride
        repo.markTutorialSeen()
        repo.setAimSensitivity(0.75f)
        repo.setSoundPackOverride(SoundTimbre.LOFI_CHILL)
        repo.resetProgressKeepSettings()

        val afterReset = repo.progressFlow.first()
        assertEquals(1, afterReset.highestUnlockedLevel)
        assertEquals(0, afterReset.totalStars)
        assertEquals(0, afterReset.endlessHighScore)
        assertTrue(afterReset.tutorialSeen)
        assertEquals(0.75f, afterReset.aimSensitivity, 0.001f)
        assertEquals(SoundTimbre.LOFI_CHILL, afterReset.soundPackOverride)

        // importStateJson restores previously exported state
        repo.importStateJson(exported)
        val reimported = repo.progressFlow.first()
        assertEquals(3, reimported.highestUnlockedLevel)
        assertEquals(5, reimported.totalStars)
        assertEquals(3600, reimported.levelBestScores[1])
        assertEquals(2500, reimported.levelBestScores[2])
    }
}
