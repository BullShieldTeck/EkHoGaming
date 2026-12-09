package re.ekho.gaming.prismbreak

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
import re.ekho.gaming.core.data.ControlMode
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.prismbreak.data.PrismBreakRepository
import re.ekho.gaming.prismbreak.engine.BrickType
import re.ekho.gaming.prismbreak.engine.GameEngine
import re.ekho.gaming.prismbreak.engine.LevelCatalog
import re.ekho.gaming.prismbreak.engine.PowerUpType

@RunWith(RobolectricTestRunner::class)
class PrismBreakGameUnitTest {

    private lateinit var repository: PrismBreakRepository

    @Before
    fun setUp() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        repository = PrismBreakRepository(app)
        repository.eraseAllSavedData()
    }

    @Test
    fun catalogHas120LevelsWithBossesAndThreeStarRule() {
        assertEquals(120, LevelCatalog.allMetadata.size)
        for (lvl in 1..120) {
            val meta = LevelCatalog.allMetadata[lvl - 1]
            assertEquals(lvl, meta.number)
            assertEquals(lvl % 10 == 0, meta.isBoss)
        }

        val firstMeta = LevelCatalog.allMetadata.first()
        // Zero lives lost guarantees 3 stars regardless of lucky score multiplier
        assertEquals(3, GameEngine.computeStarsForCampaign(firstMeta, finalScore = 500, livesLost = 0))
        assertEquals(2, GameEngine.computeStarsForCampaign(firstMeta, finalScore = 500, livesLost = 1))
        assertEquals(1, GameEngine.computeStarsForCampaign(firstMeta, finalScore = 100, livesLost = 2))
    }

    @Test
    fun malusClassificationIsConsistentForRedCapsules() {
        assertTrue(PowerUpType.SHRINK_PADDLE.isMalus)
        assertTrue(PowerUpType.SPEED_SURGE.isMalus)
        assertFalse(PowerUpType.FIREBALL.isMalus)
        assertFalse(PowerUpType.LASER.isMalus)
        assertFalse(PowerUpType.CHAIN_BOMB.isMalus)
        assertFalse(PowerUpType.MULTI_BALL.isMalus)
    }

    @Test
    fun repositoryRoundTripJsonExportAndErase() = runTest {
        repository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 6800,
            bricksBroken = 44,
            maxCombo = 7,
            powerUpsCollected = 5,
            isBoss = false
        )
        repository.setControlMode(ControlMode.TILT)
        repository.setSoundPackOverride(SoundTimbre.CRYSTAL_GLASS)
        repository.markTutorialSeen()

        val exported = repository.exportStateJson()
        repository.eraseAllSavedData()

        val cleared = repository.progressFlow.first()
        assertEquals(0, cleared.totalStars)
        assertEquals(1, cleared.highestUnlockedLevel)
        assertEquals(null, cleared.soundPackOverride)
        assertFalse(cleared.tutorialSeen)

        repository.importStateJson(exported)
        val restored = repository.progressFlow.first()
        assertEquals(3, restored.totalStars)
        assertEquals(2, restored.highestUnlockedLevel)
        assertEquals(6800, restored.levelBestScores[1])
        assertEquals(ControlMode.TILT, restored.controlMode)
        assertEquals(SoundTimbre.CRYSTAL_GLASS, restored.soundPackOverride)
        assertTrue(restored.tutorialSeen)
    }

    @Test
    fun endlessAndCampaignBossHpAreBalancedAndDropTacticalPowerUps() {
        val wave5 = LevelCatalog.generateEndlessWave(5, kotlin.random.Random(42))
        val wave5Cores = wave5.bricks.filter { it.type == BrickType.BOSS_CORE }
        assertEquals(2, wave5Cores.size)
        assertEquals(20, wave5Cores.sumOf { it.maxHp })

        val wave10 = LevelCatalog.generateEndlessWave(10, kotlin.random.Random(42))
        assertEquals(26, wave10.bricks.filter { it.type == BrickType.BOSS_CORE }.sumOf { it.maxHp })

        val wave50 = LevelCatalog.generateEndlessWave(50, kotlin.random.Random(42))
        assertTrue(wave50.bricks.filter { it.type == BrickType.BOSS_CORE }.sumOf { it.maxHp } <= 56)

        for (bossLevel in 10..120 step 10) {
            val def = LevelCatalog.getLevel(bossLevel)
            val cores = def.bricks.filter { it.type == BrickType.BOSS_CORE }
            assertTrue("Missing boss cores at level $bossLevel", cores.isNotEmpty())
            assertTrue("Unbalanced core HP at level $bossLevel", cores.all { it.maxHp in 6..22 })
        }

        // Verify boss wave periodically spawns at least one helpful boost
        val engine = GameEngine()
        engine.startCampaignLevel(10, 0)
        engine.onTapAction()
        var droppedHelpfulBoost = false
        repeat(100) {
            val snap = engine.snapshot()
            val ballX = snap.balls.firstOrNull()?.x
            if (ballX != null) {
                engine.movePaddleBy(ballX - snap.paddle.centerX)
            }
            if (snap.status == re.ekho.gaming.prismbreak.engine.GameStatus.READY_TO_LAUNCH) {
                engine.onTapAction()
            }
            engine.step(0.05f)
            if (engine.snapshot().powerUps.any { !it.type.isMalus }) {
                droppedHelpfulBoost = true
            }
        }
        assertTrue(droppedHelpfulBoost)
    }

    @Test
    fun endlessRunSerializesRestoresAndClearsOnGameOver() = runTest {
        val engine = GameEngine()
        engine.startEndlessMode(bestEndlessScore = 0)
        engine.onTapAction()
        repeat(60) {
            val snap = engine.snapshot()
            val bx = snap.balls.firstOrNull()?.x
            if (bx != null) engine.movePaddleBy(bx - snap.paddle.centerX)
            engine.step(0.05f)
        }
        val beforeSnap = engine.snapshot()
        assertTrue(beforeSnap.score > 0 || beforeSnap.bricks.isNotEmpty())
        val savedJson = engine.exportEndlessRunJson()
        // If score happened to be 0 before brick hit, nudge until at least one hit or force extra steps
        val finalJson = if (savedJson == null) {
            repeat(80) {
                val snap = engine.snapshot()
                val bx = snap.balls.firstOrNull()?.x
                if (bx != null) engine.movePaddleBy(bx - snap.paddle.centerX)
                engine.step(0.05f)
            }
            engine.exportEndlessRunJson()!!
        } else {
            savedJson
        }
        val snapBeforeRestore = engine.snapshot()

        val resumedEngine = GameEngine()
        assertTrue(resumedEngine.restoreEndlessRunJson(finalJson, bestEndlessScore = 9999))
        val afterSnap = resumedEngine.snapshot()
        assertTrue(afterSnap.isEndlessMode)
        assertEquals(snapBeforeRestore.endlessWave, afterSnap.endlessWave)
        assertEquals(snapBeforeRestore.score, afterSnap.score)
        assertEquals(snapBeforeRestore.lives, afterSnap.lives)
        assertEquals(snapBeforeRestore.bricks.size, afterSnap.bricks.size)
        assertEquals(re.ekho.gaming.prismbreak.engine.GameStatus.READY_TO_LAUNCH, afterSnap.status)

        repository.saveEndlessRunState(finalJson)
        val withSaved = repository.progressFlow.first()
        assertTrue(withSaved.hasSavedEndlessRun)
        assertEquals(snapBeforeRestore.endlessWave, withSaved.savedEndlessWave)
        assertEquals(snapBeforeRestore.score, withSaved.savedEndlessScore)

        // Losing resets the saved endless run cleanly
        repository.recordEndlessRun(score = snapBeforeRestore.score, wave = snapBeforeRestore.endlessWave, bricksBroken = 5)
        val afterGameOver = repository.progressFlow.first()
        assertFalse(afterGameOver.hasSavedEndlessRun)
        assertEquals(0, afterGameOver.savedEndlessWave)
    }
}
