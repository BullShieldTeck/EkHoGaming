package re.ekho.gaming.astrastack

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
import re.ekho.gaming.astrastack.data.AstraStackRepository
import re.ekho.gaming.astrastack.engine.LevelCatalog
import re.ekho.gaming.core.data.ControlMode
import re.ekho.gaming.core.ui.theme.SoundTimbre

@RunWith(RobolectricTestRunner::class)
class AstraStackGameUnitTest {

    private lateinit var repository: AstraStackRepository

    @Before
    fun setUp() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        repository = AstraStackRepository(app)
        repository.eraseAllSavedData()
    }

    @Test
    fun catalogHas120LevelsWithBossesEvery10Levels() {
        assertEquals(120, LevelCatalog.allMetadata.size)
        for (lvl in 1..120) {
            val meta = LevelCatalog.allMetadata[lvl - 1]
            assertEquals(lvl, meta.number)
            assertEquals(lvl % 10 == 0, meta.isBoss)
        }
    }

    @Test
    fun repositoryRoundTripJsonExportAndErase() = runTest {
        repository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 4200,
            linesCleared = 12,
            quadsCleared = 2,
            maxCombo = 4,
            powerUpsCollected = 3,
            isBoss = false
        )
        repository.setControlMode(ControlMode.TILT)
        repository.setSoundPackOverride(SoundTimbre.RETRO_SYNTH)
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
        assertEquals(4200, restored.levelBestScores[1])
        assertEquals(ControlMode.TILT, restored.controlMode)
        assertEquals(SoundTimbre.RETRO_SYNTH, restored.soundPackOverride)
        assertTrue(restored.tutorialSeen)
    }
}
