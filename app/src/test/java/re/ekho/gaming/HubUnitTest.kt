package re.ekho.gaming

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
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
import re.ekho.gaming.crowncheckers.data.CrownCheckersRepository
import re.ekho.gaming.data.GameRegistry
import re.ekho.gaming.data.HubBackupManager
import re.ekho.gaming.data.HubRepository
import re.ekho.gaming.fuse2048.data.Fuse2048Repository
import re.ekho.gaming.gridduel.data.GridDuelRepository
import re.ekho.gaming.jungleblast.data.JungleBlastRepository
import re.ekho.gaming.orbstrike.data.OrbStrikeRepository
import re.ekho.gaming.pacnova.data.PacNovaRepository
import re.ekho.gaming.poolnova.data.PoolNovaRepository
import re.ekho.gaming.prismbreak.data.PrismBreakRepository
import re.ekho.gaming.rexdash.data.RexDashRepository
import re.ekho.gaming.skywing.data.SkyWingRepository
import re.ekho.gaming.starvanguard.data.StarVanguardRepository
import re.ekho.gaming.viperflux.data.ViperFluxRepository

@RunWith(RobolectricTestRunner::class)
class HubUnitTest {

    private lateinit var hubRepository: HubRepository
    private lateinit var astraRepository: AstraStackRepository
    private lateinit var prismRepository: PrismBreakRepository
    private lateinit var pacNovaRepository: PacNovaRepository
    private lateinit var jungleBlastRepository: JungleBlastRepository
    private lateinit var viperFluxRepository: ViperFluxRepository
    private lateinit var orbStrikeRepository: OrbStrikeRepository
    private lateinit var fuse2048Repository: Fuse2048Repository
    private lateinit var starVanguardRepository: StarVanguardRepository
    private lateinit var skyWingRepository: SkyWingRepository
    private lateinit var rexDashRepository: RexDashRepository
    private lateinit var gridDuelRepository: GridDuelRepository
    private lateinit var crownCheckersRepository: CrownCheckersRepository
    private lateinit var poolNovaRepository: PoolNovaRepository
    private lateinit var customThemeStore: CustomThemeStore

    @Before
    fun setUp() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        hubRepository = HubRepository(app)
        astraRepository = AstraStackRepository(app)
        prismRepository = PrismBreakRepository(app)
        pacNovaRepository = PacNovaRepository(app)
        jungleBlastRepository = JungleBlastRepository(app)
        viperFluxRepository = ViperFluxRepository(app)
        orbStrikeRepository = OrbStrikeRepository(app)
        fuse2048Repository = Fuse2048Repository(app)
        starVanguardRepository = StarVanguardRepository(app)
        skyWingRepository = SkyWingRepository(app)
        rexDashRepository = RexDashRepository(app)
        gridDuelRepository = GridDuelRepository(app)
        crownCheckersRepository = CrownCheckersRepository(app)
        poolNovaRepository = PoolNovaRepository(app)
        customThemeStore = CustomThemeStore(app)

        hubRepository.eraseAllHubData()
        astraRepository.eraseAllSavedData()
        prismRepository.eraseAllSavedData()
        pacNovaRepository.eraseAllSavedData()
        jungleBlastRepository.eraseAllSavedData()
        viperFluxRepository.eraseAllSavedData()
        orbStrikeRepository.eraseAllSavedData()
        fuse2048Repository.eraseAllSavedData()
        starVanguardRepository.eraseAllSavedData()
        skyWingRepository.eraseAllSavedData()
        rexDashRepository.eraseAllSavedData()
        gridDuelRepository.eraseAllSavedData()
        crownCheckersRepository.eraseAllSavedData()
        poolNovaRepository.eraseAllSavedData()
        customThemeStore.clearAll()
    }

    @Test
    fun freshInstallDefaultsAndVolumes() = runTest {
        val state = hubRepository.hubStateFlow.first()
        assertEquals(
            setOf(
                GameRegistry.GAME_ASTRASTACK,
                GameRegistry.GAME_PRISMBREAK,
                GameRegistry.GAME_PACNOVA,
                GameRegistry.GAME_JUNGLEBLAST,
                GameRegistry.GAME_VIPERFLUX,
                GameRegistry.GAME_ORBSTRIKE,
                GameRegistry.GAME_FUSE2048,
                GameRegistry.GAME_STARVANGUARD,
                GameRegistry.GAME_SKYWING,
                GameRegistry.GAME_REXDASH,
                GameRegistry.GAME_GRIDDUEL,
                GameRegistry.GAME_CROWNCHECKERS,
                GameRegistry.GAME_POOLNOVA
            ),
            state.installedGameIds
        )
        assertTrue(state.hiddenGameIds.isEmpty())
        assertEquals(HubRepository.THEME_AUTO, state.selectedThemeId)
        assertEquals(0.4f, state.musicVolume, 0.001f)
        assertEquals(0.85f, state.soundVolume, 0.001f)
        assertTrue(state.keepScreenOn)
        assertTrue(state.toSharedAudioState().keepScreenOn)
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_ASTRASTACK))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_PRISMBREAK))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_PACNOVA))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_JUNGLEBLAST))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_VIPERFLUX))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_ORBSTRIKE))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_FUSE2048))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_STARVANGUARD))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_SKYWING))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_REXDASH))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_GRIDDUEL))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_CROWNCHECKERS))
        assertTrue(GameRegistry.isPreinstalled(GameRegistry.GAME_POOLNOVA))
        assertEquals(13, GameRegistry.allGames.size)
        assertFalse(GameRegistry.isPreinstalled("future_downloadable_game"))
        assertEquals(
            listOf(
                "Puzzle",
                "Casse-Briques",
                "Labyrinthe",
                "Serpent",
                "Bulles",
                "Fusion",
                "Tir Spatial",
                "Vol Arcade",
                "Runner",
                "Morpion",
                "Dames",
                "Billard"
            ),
            GameRegistry.allGames.map { it.category }.distinct()
        )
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
        hubRepository.uninstallGame(GameRegistry.GAME_PACNOVA)
        hubRepository.uninstallGame(GameRegistry.GAME_JUNGLEBLAST)
        hubRepository.uninstallGame(GameRegistry.GAME_VIPERFLUX)
        hubRepository.uninstallGame(GameRegistry.GAME_ORBSTRIKE)
        hubRepository.uninstallGame(GameRegistry.GAME_FUSE2048)
        hubRepository.uninstallGame(GameRegistry.GAME_STARVANGUARD)
        hubRepository.uninstallGame(GameRegistry.GAME_SKYWING)
        hubRepository.uninstallGame(GameRegistry.GAME_REXDASH)
        hubRepository.uninstallGame(GameRegistry.GAME_GRIDDUEL)
        hubRepository.uninstallGame(GameRegistry.GAME_CROWNCHECKERS)
        hubRepository.uninstallGame(GameRegistry.GAME_POOLNOVA)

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
        pacNovaRepository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 6200,
            pelletsEaten = 95,
            ghostsEaten = 6
        )
        pacNovaRepository.setSoundPackOverride(SoundTimbre.LOFI_CHILL)
        jungleBlastRepository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 2600,
            blocksPlaced = 12,
            linesCleared = 4,
            gemsCollected = 4,
            maxCombo = 2,
            perfectClears = 0,
            isBoss = false
        )
        customThemeStore.saveTheme(
            CustomThemeSpec(
                id = "custom_test_1",
                name = "Test Hub Theme",
                bgMode = CustomBgMode.NONE
            )
        )

        hubRepository.setKeepScreenOn(false)
        assertFalse(hubRepository.hubStateFlow.first().keepScreenOn)

        val backupJson = HubBackupManager.exportFullBackupJson(
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )

        // Corrupt / wrong-version JSON must fail cleanly without touching existing data
        val badResult = HubBackupManager.importFullBackupJson(
            rawJson = """{"schemaVersion": 99}""",
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )
        assertTrue(badResult.isFailure)
        assertEquals(3, astraRepository.progressFlow.first().totalStars)

        // Wipe everything, then restore from valid backup
        hubRepository.eraseAllHubData()
        astraRepository.eraseAllSavedData()
        prismRepository.eraseAllSavedData()
        pacNovaRepository.eraseAllSavedData()
        jungleBlastRepository.eraseAllSavedData()
        viperFluxRepository.eraseAllSavedData()
        orbStrikeRepository.eraseAllSavedData()
        fuse2048Repository.eraseAllSavedData()
        starVanguardRepository.eraseAllSavedData()
        skyWingRepository.eraseAllSavedData()
        rexDashRepository.eraseAllSavedData()
        gridDuelRepository.eraseAllSavedData()
        crownCheckersRepository.eraseAllSavedData()
        poolNovaRepository.eraseAllSavedData()
        customThemeStore.clearAll()

        val restoreResult = HubBackupManager.importFullBackupJson(
            rawJson = backupJson,
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )
        assertTrue(restoreResult.isSuccess)
        val summary = restoreResult.getOrThrow()
        assertEquals(13, summary.gamesRestored)
        assertEquals(1, summary.customThemesRestored)

        val restoredHub = hubRepository.hubStateFlow.first()
        assertEquals(0.62f, restoredHub.musicVolume, 0.001f)
        assertFalse(restoredHub.keepScreenOn)
        assertEquals(
            setOf(
                GameRegistry.GAME_ASTRASTACK,
                GameRegistry.GAME_PACNOVA,
                GameRegistry.GAME_JUNGLEBLAST,
                GameRegistry.GAME_VIPERFLUX,
                GameRegistry.GAME_ORBSTRIKE,
                GameRegistry.GAME_FUSE2048,
                GameRegistry.GAME_STARVANGUARD,
                GameRegistry.GAME_SKYWING,
                GameRegistry.GAME_REXDASH,
                GameRegistry.GAME_GRIDDUEL,
                GameRegistry.GAME_CROWNCHECKERS,
                GameRegistry.GAME_POOLNOVA
            ),
            restoredHub.installedGameIds
        )
        assertEquals(3, astraRepository.progressFlow.first().totalStars)
        assertEquals(SoundTimbre.RETRO_SYNTH, astraRepository.progressFlow.first().soundPackOverride)
        assertEquals(2, prismRepository.progressFlow.first().totalStars)
        assertEquals(SoundTimbre.CRYSTAL_GLASS, prismRepository.progressFlow.first().soundPackOverride)
        assertEquals(3, pacNovaRepository.progressFlow.first().totalStars)
        assertEquals(SoundTimbre.LOFI_CHILL, pacNovaRepository.progressFlow.first().soundPackOverride)
        assertEquals(3, jungleBlastRepository.progressFlow.first().totalStars)
        assertEquals("custom_test_1", customThemeStore.themes.value.firstOrNull()?.id)
    }

    @Test
    fun leaderboardProfileDefaultsOfflinePersistsAndSurvivesBackup() = runTest {
        val initial = hubRepository.hubStateFlow.first()
        assertFalse(initial.leaderboardEnabled)
        assertEquals("", initial.playerPseudo)
        assertEquals("", initial.playerId)

        val playerId = hubRepository.ensurePlayerId()
        assertTrue(playerId.isNotBlank())
        assertEquals(playerId, hubRepository.ensurePlayerId())

        hubRepository.saveLeaderboardProfile(
            enabled = true,
            pseudo = "EkHo_974",
            playerId = playerId
        )
        val active = hubRepository.hubStateFlow.first()
        assertTrue(active.leaderboardEnabled)
        assertEquals("EkHo_974", active.playerPseudo)
        assertEquals(playerId, active.playerId)

        val backupJson = HubBackupManager.exportFullBackupJson(
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )

        hubRepository.disableLeaderboardProfile(clearPlayerId = true)
        val cleared = hubRepository.hubStateFlow.first()
        assertFalse(cleared.leaderboardEnabled)
        assertEquals("", cleared.playerPseudo)
        assertEquals("", cleared.playerId)

        val restoreResult = HubBackupManager.importFullBackupJson(
            rawJson = backupJson,
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )
        assertTrue(restoreResult.isSuccess)
        val restored = hubRepository.hubStateFlow.first()
        assertTrue(restored.leaderboardEnabled)
        assertEquals("EkHo_974", restored.playerPseudo)
        assertEquals(playerId, restored.playerId)
    }

    @Test
    fun accountOnboardingFlagAndCompactCloudBackupHashBehaveProperly() = runTest {
        val initial = hubRepository.hubStateFlow.first()
        assertFalse(initial.leaderboardOnboardingSeen)

        hubRepository.markLeaderboardOnboardingSeen()
        assertTrue(hubRepository.hubStateFlow.first().leaderboardOnboardingSeen)

        hubRepository.eraseAllHubData()
        assertFalse(hubRepository.hubStateFlow.first().leaderboardOnboardingSeen)

        val pid = hubRepository.ensurePlayerId()
        hubRepository.saveLeaderboardProfile(enabled = true, pseudo = "EkHo_Cloud", playerId = pid)
        assertTrue(hubRepository.hubStateFlow.first().leaderboardOnboardingSeen)

        val payload1 = HubBackupManager.exportCloudBackupPayload(
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )
        Thread.sleep(5)
        val payload2 = HubBackupManager.exportCloudBackupPayload(
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )
        assertFalse(payload1.compactJson.contains("\n  "))
        assertTrue(payload1.compactJson.length <= 45_000)
        assertEquals(payload1.contentHash, payload2.contentHash)

        // Changing game progress changes contentHash
        astraRepository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 2000,
            linesCleared = 8,
            quadsCleared = 1
        )
        val payload3 = HubBackupManager.exportCloudBackupPayload(
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )
        assertFalse(payload1.contentHash == payload3.contentHash)

        // Full restore preserves leaderboardOnboardingSeen = true
        hubRepository.eraseAllHubData()
        val restore = HubBackupManager.importFullBackupJson(
            rawJson = payload3.compactJson,
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )
        assertTrue(restore.isSuccess)
        val restored = hubRepository.hubStateFlow.first()
        assertTrue(restored.leaderboardOnboardingSeen)
        assertTrue(restored.leaderboardEnabled)
        assertEquals("EkHo_Cloud", restored.playerPseudo)
    }

    @Test
    fun smartMergeCombinesGuestAndCloudWithoutOverwritingOrDuplicating() = runTest {
        // 1. Build a Cloud backup representing previous play
        val day20200 = 20200L
        repeat(4) { i -> hubRepository.recordDailyActivity(day20200 - 3 + i) }
        // Advance streak to 4/4, also bump bestStreakDays to 5
        val cloudPid = "cloud-player-id-1234"
        hubRepository.saveLeaderboardProfile(enabled = true, pseudo = "EkHo", playerId = cloudPid)
        astraRepository.recordCampaignVictory(levelNumber = 1, starsEarned = 2, score = 3000, linesCleared = 10, quadsCleared = 1)
        astraRepository.recordEndlessRun(score = 10_000, wave = 4, linesCleared = 30, quadsCleared = 2, maxCombo = 4, powerUpsCollected = 3)
        prismRepository.recordEndlessRun(score = 200_000, wave = 15, bricksBroken = 250, maxCombo = 10, powerUpsCollected = 18)
        prismRepository.saveEndlessRunState("""{"score":20000,"endlessWave":6}""")
        customThemeStore.saveTheme(CustomThemeSpec(id = "cloud_t1", name = "Cloud Theme", bgMode = CustomBgMode.NONE))

        val cloudBackupJson = HubBackupManager.exportFullBackupJson(
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore,
            pretty = false
        )

        // 2. Clear local data to simulate fresh Guest session playing on the next consecutive day
        hubRepository.eraseAllHubData()
        astraRepository.eraseAllSavedData()
        prismRepository.eraseAllSavedData()
        pacNovaRepository.eraseAllSavedData()
        jungleBlastRepository.eraseAllSavedData()
        viperFluxRepository.eraseAllSavedData()
        orbStrikeRepository.eraseAllSavedData()
        fuse2048Repository.eraseAllSavedData()
        starVanguardRepository.eraseAllSavedData()
        skyWingRepository.eraseAllSavedData()
        rexDashRepository.eraseAllSavedData()
        gridDuelRepository.eraseAllSavedData()
        crownCheckersRepository.eraseAllSavedData()
        poolNovaRepository.eraseAllSavedData()
        customThemeStore.clearAll()

        hubRepository.recordDailyActivity(day20200 + 1) // Consecutive day -> should merge with Cloud streak 4 -> 5!
        astraRepository.recordCampaignVictory(levelNumber = 1, starsEarned = 3, score = 4800, linesCleared = 12, quadsCleared = 2)
        astraRepository.recordCampaignVictory(levelNumber = 2, starsEarned = 2, score = 3500, linesCleared = 9, quadsCleared = 1)
        astraRepository.recordEndlessRun(score = 4_000, wave = 2, linesCleared = 8, quadsCleared = 0, maxCombo = 2, powerUpsCollected = 1)
        prismRepository.recordCampaignVictory(levelNumber = 1, starsEarned = 3, score = 5000, bricksBroken = 40)
        prismRepository.saveEndlessRunState("""{"score":45000,"endlessWave":9}""")
        pacNovaRepository.recordCampaignVictory(levelNumber = 1, starsEarned = 2, score = 4200, pelletsEaten = 88, ghostsEaten = 5)
        customThemeStore.saveTheme(CustomThemeSpec(id = "guest_t1", name = "Guest Theme", bgMode = CustomBgMode.NONE))

        val mergeResult = HubBackupManager.mergeCloudBackupJson(
            rawCloudJson = cloudBackupJson,
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )
        assertTrue(mergeResult.isSuccess)
        val summary = mergeResult.getOrThrow()
        assertTrue(summary.mergedLocalProgress)
        assertEquals(13, summary.gamesRestored)
        assertEquals(2, summary.customThemesRestored)

        val mergedHub = hubRepository.hubStateFlow.first()
        assertEquals(5, mergedHub.currentStreakDays)
        assertEquals(5, mergedHub.bestStreakDays)
        assertEquals(day20200 + 1, mergedHub.lastPlayedEpochDay)

        val mergedAstra = astraRepository.progressFlow.first()
        assertEquals(3, mergedAstra.highestUnlockedLevel)
        assertEquals(3, mergedAstra.levelStars[1])
        assertEquals(4800, mergedAstra.levelBestScores[1])
        assertEquals(2, mergedAstra.levelStars[2])
        assertEquals(3500, mergedAstra.levelBestScores[2])
        assertEquals(10_000, mergedAstra.endlessHighScore) // Cloud kept, NOT overwritten by 4000 and NOT summed to 14000
        assertEquals(4, mergedAstra.endlessBestWave)
        assertEquals(40, mergedAstra.totalLinesCleared) // max(10+30=40, 12+9+8=29)

        val mergedPrism = prismRepository.progressFlow.first()
        assertEquals(200_000, mergedPrism.endlessHighScore)
        assertEquals(15, mergedPrism.endlessBestWave)
        assertEquals(3, mergedPrism.levelStars[1])
        assertEquals(5000, mergedPrism.levelBestScores[1])
        assertTrue(mergedPrism.savedEndlessRunJson.contains("45000"))

        val mergedThemeIds = customThemeStore.themes.value.map { it.id }.toSet()
        assertEquals(setOf("cloud_t1", "guest_t1"), mergedThemeIds)

        // 3. Fresh empty device + Cloud backup -> mergedLocalProgress == false and Cloud intact
        hubRepository.eraseAllHubData()
        astraRepository.eraseAllSavedData()
        prismRepository.eraseAllSavedData()
        pacNovaRepository.eraseAllSavedData()
        jungleBlastRepository.eraseAllSavedData()
        viperFluxRepository.eraseAllSavedData()
        orbStrikeRepository.eraseAllSavedData()
        fuse2048Repository.eraseAllSavedData()
        starVanguardRepository.eraseAllSavedData()
        skyWingRepository.eraseAllSavedData()
        rexDashRepository.eraseAllSavedData()
        gridDuelRepository.eraseAllSavedData()
        crownCheckersRepository.eraseAllSavedData()
        poolNovaRepository.eraseAllSavedData()
        customThemeStore.clearAll()

        val cleanRestore = HubBackupManager.mergeCloudBackupJson(
            rawCloudJson = cloudBackupJson,
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        ).getOrThrow()
        assertFalse(cleanRestore.mergedLocalProgress)
        assertEquals(10_000, astraRepository.progressFlow.first().endlessHighScore)
        assertEquals(200_000, prismRepository.progressFlow.first().endlessHighScore)
    }

    @Test
    fun hideUnhidePacNovaKeepsSaveAndSurvivesBackup() = runTest {
        assertTrue(GameRegistry.GAME_PACNOVA in hubRepository.hubStateFlow.first().installedGameIds)

        pacNovaRepository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 7400,
            pelletsEaten = 110,
            ghostsEaten = 7
        )

        // Hiding keeps saved PacNova progress intact
        hubRepository.hideGame(GameRegistry.GAME_PACNOVA)
        assertTrue(GameRegistry.GAME_PACNOVA in hubRepository.hubStateFlow.first().hiddenGameIds)
        assertEquals(3, pacNovaRepository.progressFlow.first().totalStars)

        // Unhiding restores access to the existing save immediately
        hubRepository.unhideGame(GameRegistry.GAME_PACNOVA)
        assertFalse(GameRegistry.GAME_PACNOVA in hubRepository.hubStateFlow.first().hiddenGameIds)
        assertEquals(2, pacNovaRepository.progressFlow.first().highestUnlockedLevel)
    }

    @Test
    fun customGameOrderPersistsAndSurvivesBackup() = runTest {
        val customOrder = listOf(
            GameRegistry.GAME_POOLNOVA,
            GameRegistry.GAME_CROWNCHECKERS,
            GameRegistry.GAME_GRIDDUEL,
            GameRegistry.GAME_REXDASH,
            GameRegistry.GAME_SKYWING,
            GameRegistry.GAME_STARVANGUARD,
            GameRegistry.GAME_FUSE2048,
            GameRegistry.GAME_ORBSTRIKE,
            GameRegistry.GAME_VIPERFLUX,
            GameRegistry.GAME_JUNGLEBLAST,
            GameRegistry.GAME_PACNOVA,
            GameRegistry.GAME_PRISMBREAK,
            GameRegistry.GAME_ASTRASTACK
        )
        hubRepository.setGameOrder(customOrder)
        val savedState = hubRepository.hubStateFlow.first()
        assertEquals(customOrder, savedState.gameOrder)
        assertEquals(customOrder, GameRegistry.orderedGames(savedState.gameOrder).map { it.id })

        val backupJson = HubBackupManager.exportFullBackupJson(
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )

        hubRepository.eraseAllHubData()
        assertTrue(hubRepository.hubStateFlow.first().gameOrder.isEmpty())

        HubBackupManager.importFullBackupJson(
            rawJson = backupJson,
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        )
        assertEquals(customOrder, hubRepository.hubStateFlow.first().gameOrder)
    }

    @Test
    fun jungleBlastStatsContributeToGlobalLeaderboardSummary() = runTest {
        jungleBlastRepository.recordCampaignVictory(
            levelNumber = 1,
            starsEarned = 3,
            score = 4100,
            blocksPlaced = 10,
            linesCleared = 4,
            gemsCollected = 4,
            maxCombo = 2,
            perfectClears = 1,
            isBoss = false
        )
        jungleBlastRepository.recordEndlessRun(
            score = 12_400,
            wave = 6,
            blocksPlaced = 40,
            linesCleared = 18,
            gemsCollected = 7,
            maxCombo = 4,
            perfectClears = 1
        )
        val summary = jungleBlastRepository.progressFlow.first().toSummaryStats(bestStreakDays = 3)
        assertEquals(3, summary.totalStars)
        assertEquals(4100, summary.campaignScoreSum)
        assertEquals(12_400, summary.endlessHighScore)
        assertEquals(6, summary.endlessBestWave)
        assertTrue(summary.unlockedBadges >= 2)
    }

    @Test
    fun allRegisteredGamesSatisfyHubIntegrationContract() = runTest {
        val games = GameRegistry.allGames
        assertTrue(games.isNotEmpty())

        val slugRegex = Regex("^[a-z0-9_-]{2,32}$")
        val ids = mutableSetOf<String>()
        val covers = mutableSetOf<Int>()
        var newBadgeCount = 0

        for (game in games) {
            assertTrue("ID invalide pour Apps Script : ${game.id}", slugRegex.matches(game.id))
            assertTrue("ID dupliqué : ${game.id}", ids.add(game.id))
            assertTrue("Titre manquant pour ${game.id}", game.title.isNotBlank())
            assertTrue("Tagline manquante pour ${game.id}", game.tagline.isNotBlank())
            assertTrue("Catégorie manquante pour ${game.id}", game.category.isNotBlank())
            assertEquals("Le contrat Campagne exige 120 niveaux pour ${game.id}", 120, game.levelCount)
            assertEquals("Le contrat Étoiles exige 360★ pour ${game.id}", 360, game.maxStars)
            assertEquals("Le contrat Badges exige 28 badges pour ${game.id}", 28, game.badgeCount)
            assertTrue("${game.id} absent de defaultInstalledIds", game.id in GameRegistry.defaultInstalledIds)
            assertEquals(game, GameRegistry.byId(game.id))

            val coverRes = GameRegistry.coverDrawableRes(game.id)
            assertTrue("Cover manquante pour ${game.id}", coverRes != 0)
            assertTrue("Cover partagée par erreur pour ${game.id}", covers.add(coverRes))

            if (game.isNew) newBadgeCount++
        }

        assertTrue("Au maximum 1 jeu doit porter le badge NOUVEAU (trouvé : $newBadgeCount)", newBadgeCount <= 1)

        val backupJson = HubBackupManager.exportFullBackupJson(
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore,
            pretty = false
        )
        val gamesBlock = JSONObject(backupJson).getJSONObject("games")
        for (game in games) {
            assertTrue("${game.id} doit être exporté dans HubBackupManager", gamesBlock.has(game.id))
        }

        val restoreSummary = HubBackupManager.importFullBackupJson(
            rawJson = backupJson,
            hubRepository = hubRepository,
            astraRepository = astraRepository,
            prismRepository = prismRepository,
            pacNovaRepository = pacNovaRepository,
            jungleBlastRepository = jungleBlastRepository,
            viperFluxRepository = viperFluxRepository,
            orbStrikeRepository = orbStrikeRepository,
            fuse2048Repository = fuse2048Repository,
            starVanguardRepository = starVanguardRepository,
            skyWingRepository = skyWingRepository,
            rexDashRepository = rexDashRepository,
            gridDuelRepository = gridDuelRepository,
            crownCheckersRepository = crownCheckersRepository,
            poolNovaRepository = poolNovaRepository,
            customThemeStore = customThemeStore
        ).getOrThrow()
        assertEquals(games.size, restoreSummary.gamesRestored)
    }
}
