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
}
