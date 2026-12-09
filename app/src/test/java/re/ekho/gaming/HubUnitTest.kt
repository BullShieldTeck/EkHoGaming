package re.ekho.gaming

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
import re.ekho.gaming.core.data.CustomBgMode
import re.ekho.gaming.core.data.CustomThemeSpec
import re.ekho.gaming.core.data.CustomThemeStore
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.data.GameRegistry
import re.ekho.gaming.data.HubBackupManager
import re.ekho.gaming.data.HubRepository
import re.ekho.gaming.prismbreak.data.PrismBreakRepository

@RunWith(RobolectricTestRunner::class)
class HubUnitTest {

    private lateinit var hubRepository: HubRepository
    private lateinit var astraRepository: AstraStackRepository
    private lateinit var prismRepository: PrismBreakRepository
    private lateinit var customThemeStore: CustomThemeStore

    @Before
    fun setUp() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        hubRepository = HubRepository(app)
        astraRepository = AstraStackRepository(app)
        prismRepository = PrismBreakRepository(app)
        customThemeStore = CustomThemeStore(app)

        hubRepository.eraseAllHubData()
        astraRepository.eraseAllSavedData()
        prismRepository.eraseAllSavedData()
        customThemeStore.clearAll()
    }

    @Test
    fun freshInstallDefaultsAndVolumes() = runTest {
        val state = hubRepository.hubStateFlow.first()
        assertEquals(setOf(GameRegistry.GAME_ASTRASTACK, GameRegistry.GAME_PRISMBREAK), state.installedGameIds)
        assertTrue(state.hiddenGameIds.isEmpty())
        assertEquals(HubRepository.THEME_AUTO, state.selectedThemeId)
        assertEquals(0.4f, state.musicVolume, 0.001f)
        assertEquals(0.85f, state.soundVolume, 0.001f)
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_ASTRASTACK))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_PRISMBREAK))
        assertFalse(GameRegistry.isPreinstalled("future_downloadable_game"))
        assertEquals(listOf("Puzzle", "Casse-Briques"), GameRegistry.allGames.map { it.category }.distinct())
    }

    @Test
    fun hubThemeRestrictedToAutoAmoledAndPureLight() = runTest {
        hubRepository.selectTheme("neon_cyber")
        assertEquals(HubRepository.THEME_AUTO, hubRepository.hubStateFlow.first().selectedThemeId)

        hubRepository.selectTheme("custom_xyz")
        assertEquals(HubRepository.THEME_AUTO, hubRepository.hubStateFlow.first().selectedThemeId)

        hubRepository.selectTheme(GameThemes.AmoledPure.id)
        assertEquals(GameThemes.AmoledPure.id, hubRepository.hubStateFlow.first().selectedThemeId)

        hubRepository.selectTheme(GameThemes.PureLight.id)
        assertEquals(GameThemes.PureLight.id, hubRepository.hubStateFlow.first().selectedThemeId)

        hubRepository.selectTheme(HubRepository.THEME_AUTO)
        assertEquals(HubRepository.THEME_AUTO, hubRepository.hubStateFlow.first().selectedThemeId)
    }

    @Test
    fun uninstallingAllGamesPersistsEmptySetAndKeepsSaveData() = runTest {
        astraRepository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 5000,
            linesCleared = 12,
            quadsCleared = 2
        )

        hubRepository.uninstallGame(GameRegistry.GAME_ASTRASTACK)
        hubRepository.uninstallGame(GameRegistry.GAME_PRISMBREAK)

        val stateAfterUninstall = hubRepository.hubStateFlow.first()
        assertTrue(stateAfterUninstall.installedGameIds.isEmpty())

        // Reinstall restores presence while AstraStack save stayed intact
        hubRepository.installGame(GameRegistry.GAME_ASTRASTACK)
        val stateAfterReinstall = hubRepository.hubStateFlow.first()
        assertEquals(setOf(GameRegistry.GAME_ASTRASTACK), stateAfterReinstall.installedGameIds)

        val astraProgress = astraRepository.progressFlow.first()
        assertEquals(3, astraProgress.totalStars)
        assertEquals(2, astraProgress.highestUnlockedLevel)
    }

    @Test
    fun hideAndUnhideGameTogglesVisibility() = runTest {
        hubRepository.hideGame(GameRegistry.GAME_PRISMBREAK)
        assertEquals(setOf(GameRegistry.GAME_PRISMBREAK), hubRepository.hubStateFlow.first().hiddenGameIds)

        hubRepository.unhideGame(GameRegistry.GAME_PRISMBREAK)
        assertTrue(hubRepository.hubStateFlow.first().hiddenGameIds.isEmpty())
    }

    @Test
    fun globalStreakIncrementsOncePerDayAndResetsOnGap() = runTest {
        val day100 = 20100L
        assertTrue(hubRepository.recordDailyActivity(day100))
        assertEquals(1, hubRepository.hubStateFlow.first().currentStreakDays)

        // Same day repeat should not increment
        assertFalse(hubRepository.recordDailyActivity(day100))
        assertEquals(1, hubRepository.hubStateFlow.first().currentStreakDays)

        // Next consecutive day increments to 2
        assertTrue(hubRepository.recordDailyActivity(day100 + 1))
        assertEquals(2, hubRepository.hubStateFlow.first().currentStreakDays)
        assertEquals(2, hubRepository.hubStateFlow.first().bestStreakDays)

        // Skipping a day resets current streak to 1 while keeping bestStreakDays = 2
        assertTrue(hubRepository.recordDailyActivity(day100 + 4))
        val afterGap = hubRepository.hubStateFlow.first()
        assertEquals(1, afterGap.currentStreakDays)
        assertEquals(2, afterGap.bestStreakDays)
    }

    @Test
    fun backupExportImportRoundTripAndRejectsInvalidJson() = runTest {
        hubRepository.setMusicVolume(0.62f)
        hubRepository.uninstallGame(GameRegistry.GAME_PRISMBREAK)
        hubRepository.recordDailyActivity(20150L)

        astraRepository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 4500,
            linesCleared = 10,
            quadsCleared = 1
        )
        astraRepository.setSoundPackOverride(SoundTimbre.RETRO_SYNTH)
        prismRepository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 2,
            score = 3100,
            bricksBroken = 35
        )
        prismRepository.setSoundPackOverride(SoundTimbre.CRYSTAL_GLASS)
        customThemeStore.saveTheme(
            CustomThemeSpec(
                id = "custom_test_1",
                name = "Test Hub Theme",
                bgMode = CustomBgMode.NONE
            )
        )

        val backupJson = HubBackupManager.exportFullBackupJson(
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            customThemeStore = customThemeStore
        )

        // Corrupt / wrong-version JSON must fail cleanly without touching existing data
        val badResult = HubBackupManager.importFullBackupJson(
            rawJson = """{"schemaVersion": 99}""",
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            customThemeStore = customThemeStore
        )
        assertTrue(badResult.isFailure)
        assertEquals(3, astraRepository.progressFlow.first().totalStars)

        // Wipe everything, then restore from valid backup
        hubRepository.eraseAllHubData()
        astraRepository.eraseAllSavedData()
        prismRepository.eraseAllSavedData()
        customThemeStore.clearAll()

        val restoreResult = HubBackupManager.importFullBackupJson(
            rawJson = backupJson,
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            customThemeStore = customThemeStore
        )
        assertTrue(restoreResult.isSuccess)
        val summary = restoreResult.getOrThrow()
        assertEquals(2, summary.gamesRestored)
        assertEquals(1, summary.customThemesRestored)

        val restoredHub = hubRepository.hubStateFlow.first()
        assertEquals(0.62f, restoredHub.musicVolume, 0.001f)
        assertEquals(setOf(GameRegistry.GAME_ASTRASTACK), restoredHub.installedGameIds)
        assertEquals(3, astraRepository.progressFlow.first().totalStars)
        assertEquals(SoundTimbre.RETRO_SYNTH, astraRepository.progressFlow.first().soundPackOverride)
        assertEquals(2, prismRepository.progressFlow.first().totalStars)
        assertEquals(SoundTimbre.CRYSTAL_GLASS, prismRepository.progressFlow.first().soundPackOverride)
        assertEquals("custom_test_1", customThemeStore.themes.value.firstOrNull()?.id)
    }
}
