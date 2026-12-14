package re.ekho.gaming

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import re.ekho.gaming.astrastack.AstraStackGameHost
import re.ekho.gaming.core.ui.components.UpdateCheckDialog
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.PrismBreakTheme
import re.ekho.gaming.crowncheckers.CrownCheckersGameHost
import re.ekho.gaming.data.GameRegistry
import re.ekho.gaming.data.HubRepository
import re.ekho.gaming.fuse2048.Fuse2048GameHost
import re.ekho.gaming.gridduel.GridDuelGameHost
import re.ekho.gaming.jungleblast.JungleBlastGameHost
import re.ekho.gaming.orbstrike.OrbStrikeGameHost
import re.ekho.gaming.pacnova.PacNovaGameHost
import re.ekho.gaming.poolnova.PoolNovaGameHost
import re.ekho.gaming.prismbreak.PrismBreakGameHost
import re.ekho.gaming.rexdash.RexDashGameHost
import re.ekho.gaming.skywing.SkyWingGameHost
import re.ekho.gaming.starvanguard.StarVanguardGameHost
import re.ekho.gaming.viperflux.ViperFluxGameHost
import re.ekho.gaming.ui.HubScreen
import re.ekho.gaming.ui.HubViewModel
import re.ekho.gaming.ui.screens.HubAboutScreen
import re.ekho.gaming.ui.screens.HubDataScreen
import re.ekho.gaming.ui.screens.HubHomeScreen
import re.ekho.gaming.ui.screens.HubLeaderboardScreen
import re.ekho.gaming.ui.screens.HubSettingsScreen
import re.ekho.gaming.ui.screens.HubSplashScreen

class MainActivity : ComponentActivity() {
    private val viewModel: HubViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enterImmersiveFullscreen()
        setContent {
            val hubState by viewModel.hubState.collectAsState()
            val isSystemDark = isSystemInDarkTheme()
            val activeTheme = remember(hubState.selectedThemeId, isSystemDark) {
                when (hubState.selectedThemeId) {
                    GameThemes.AmoledPure.id -> GameThemes.AmoledPure
                    GameThemes.PureLight.id -> GameThemes.PureLight
                    else -> if (isSystemDark) GameThemes.AmoledPure else GameThemes.PureLight
                }
            }
            val hubScreen by viewModel.hubScreen.collectAsState()
            val activeGameId by viewModel.activeGameId.collectAsState()
            val gameStats by viewModel.gameStats.collectAsState()
            val musicState by viewModel.musicState.collectAsState()
            val musicPackState by viewModel.musicPackState.collectAsState()
            val statusBanner by viewModel.statusBanner.collectAsState()
            val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
            val updateState by viewModel.updateState.collectAsState()
            val showReminderDialog by viewModel.showReminderOnboardingDialog.collectAsState()
            val showStreakDialog by viewModel.showStreakWelcomeDialog.collectAsState()
            val showAccountOnboardingDialog by viewModel.showAccountOnboardingDialog.collectAsState()
            val showAuthSupportContact by viewModel.showAuthSupportContact.collectAsState()
            val showLeaderboardOverlay by viewModel.showLeaderboardOverlay.collectAsState()
            val leaderboardSelectedMode by viewModel.leaderboardSelectedMode.collectAsState()
            val leaderboardLoadState by viewModel.leaderboardLoadState.collectAsState()
            val isSyncingLeaderboard by viewModel.isSyncingLeaderboard.collectAsState()
            val isRefreshingLeaderboard by viewModel.isRefreshingLeaderboard.collectAsState()
            val leaderboardRefreshNotice by viewModel.leaderboardRefreshNotice.collectAsState()
            val isSavingPseudo by viewModel.isSavingPseudo.collectAsState()
            val pseudoError by viewModel.pseudoError.collectAsState()

            LaunchedEffect(activeTheme.isLight) {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                controller.isAppearanceLightStatusBars = activeTheme.isLight
                controller.isAppearanceLightNavigationBars = activeTheme.isLight
            }

            LaunchedEffect(hubState.keepScreenOn) {
                if (hubState.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // Preserve Hub scroll position and active genre filter while inside a game
            val hubGamesListState = rememberLazyListState()
            var hubSelectedGenre by remember { mutableStateOf<String?>(null) }

            Box(modifier = Modifier.fillMaxSize()) {
                when (activeGameId) {
                    GameRegistry.GAME_ASTRASTACK -> {
                        AstraStackGameHost(
                            repository = viewModel.astraRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_PRISMBREAK -> {
                        PrismBreakGameHost(
                            repository = viewModel.prismRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_PACNOVA -> {
                        PacNovaGameHost(
                            repository = viewModel.pacNovaRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_JUNGLEBLAST -> {
                        JungleBlastGameHost(
                            repository = viewModel.jungleBlastRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_VIPERFLUX -> {
                        ViperFluxGameHost(
                            repository = viewModel.viperFluxRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_ORBSTRIKE -> {
                        OrbStrikeGameHost(
                            repository = viewModel.orbStrikeRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_FUSE2048 -> {
                        Fuse2048GameHost(
                            repository = viewModel.fuse2048Repository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_STARVANGUARD -> {
                        StarVanguardGameHost(
                            repository = viewModel.starVanguardRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_SKYWING -> {
                        SkyWingGameHost(
                            repository = viewModel.skyWingRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_REXDASH -> {
                        RexDashGameHost(
                            repository = viewModel.rexDashRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_GRIDDUEL -> {
                        GridDuelGameHost(
                            repository = viewModel.gridDuelRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_CROWNCHECKERS -> {
                        CrownCheckersGameHost(
                            repository = viewModel.crownCheckersRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    GameRegistry.GAME_POOLNOVA -> {
                        PoolNovaGameHost(
                            repository = viewModel.poolNovaRepository,
                            bridge = viewModel.gameBridge
                        )
                    }

                    else -> {
                        PrismBreakTheme(activeGameTheme = activeTheme) {
                            when (hubScreen) {
                                HubScreen.SPLASH -> HubSplashScreen(
                                    theme = activeTheme,
                                    appVersionName = BuildConfig.VERSION_NAME,
                                    onFinished = { viewModel.onSplashFinished() }
                                )

                                HubScreen.HOME -> HubHomeScreen(
                                    theme = activeTheme,
                                    hubState = hubState,
                                    appVersionName = BuildConfig.VERSION_NAME,
                                    gameStats = gameStats,
                                    musicState = musicState,
                                    statusBanner = statusBanner,
                                    isCheckingUpdate = isCheckingUpdate,
                                    showReminderOnboardingDialog = showReminderDialog,
                                    showStreakWelcomeDialog = showStreakDialog,
                                    showAccountOnboardingDialog = showAccountOnboardingDialog,
                                    isAuthBusy = isSavingPseudo,
                                    authError = pseudoError,
                                    showAuthSupportContact = showAuthSupportContact,
                                    onDismissBanner = { viewModel.dismissBanner() },
                                    onAcceptReminderOnboarding = { viewModel.acceptReminderOnboarding() },
                                    onDeclineReminderOnboarding = { viewModel.declineReminderOnboarding() },
                                    onDismissStreakDialog = { viewModel.dismissStreakDialog() },
                                    onClearAuthError = { viewModel.clearPseudoError() },
                                    onRegisterAccount = { pseudo, password, onDone ->
                                        viewModel.registerAccount(pseudo, password, onDone)
                                    },
                                    onLoginAccount = { pseudo, password, onDone ->
                                        viewModel.loginAccount(pseudo, password, onDone)
                                    },
                                    onPlayGuestOnboarding = { viewModel.chooseGuestOnboarding() },
                                    onPlayGame = { id -> viewModel.launchGame(id) },
                                    onToggleMusic = { viewModel.toggleMusic() },
                                    onPreviousMusic = { viewModel.previousMusic() },
                                    onNextMusic = { viewModel.nextMusic() },
                                    onOpenData = { viewModel.navigateToHub(HubScreen.DATA) },
                                    onOpenLeaderboard = { viewModel.openLeaderboard() },
                                    onOpenSettings = { viewModel.navigateToHub(HubScreen.SETTINGS) },
                                    onOpenAbout = { viewModel.navigateToHub(HubScreen.ABOUT) },
                                    onCheckUpdates = { viewModel.checkForUpdates() },
                                    onReorderGames = { orderedIds -> viewModel.reorderGames(orderedIds) },
                                    onReorderHapticTick = { viewModel.lightHapticTick() },
                                    gamesListState = hubGamesListState,
                                    selectedGenre = hubSelectedGenre,
                                    onSelectGenre = { hubSelectedGenre = it }
                                )

                                HubScreen.DATA -> HubDataScreen(
                                    theme = activeTheme,
                                    hubState = hubState,
                                    gameStats = gameStats,
                                    statusBanner = statusBanner,
                                    onDismissBanner = { viewModel.dismissBanner() },
                                    onUninstallGame = { id -> viewModel.uninstallGame(id) },
                                    onHideGame = { id -> viewModel.hideGame(id) },
                                    onUnhideGame = { id -> viewModel.unhideGame(id) },
                                    onEraseGameSave = { id -> viewModel.eraseGameSave(id) },
                                    onBack = { viewModel.navigateToHub(HubScreen.HOME) }
                                )

                                HubScreen.SETTINGS -> HubSettingsScreen(
                                    theme = activeTheme,
                                    hubState = hubState,
                                    appVersionName = BuildConfig.VERSION_NAME,
                                    musicState = musicState,
                                    musicPackState = musicPackState,
                                    isCheckingUpdate = isCheckingUpdate,
                                    statusBanner = statusBanner,
                                    onDismissBanner = { viewModel.dismissBanner() },
                                    isSavingPseudo = isSavingPseudo,
                                    pseudoError = pseudoError,
                                    showAuthSupportContact = showAuthSupportContact,
                                    onClearPseudoError = { viewModel.clearPseudoError() },
                                    onRegisterAccount = { pseudo, password, onDone ->
                                        viewModel.registerAccount(pseudo, password, onDone)
                                    },
                                    onLoginAccount = { pseudo, password, onDone ->
                                        viewModel.loginAccount(pseudo, password, onDone)
                                    },
                                    onRenamePseudo = { pseudo, onDone ->
                                        viewModel.renamePlayerPseudo(pseudo, onDone)
                                    },
                                    onChangePassword = { currentPw, newPw, confirmPw, onDone ->
                                        viewModel.changeAccountPassword(currentPw, newPw, confirmPw, onDone)
                                    },
                                    onDisableLeaderboard = { deleteOnline, onDone ->
                                        viewModel.disableLeaderboard(deleteOnline, onDone)
                                    },
                                    onSelectHubTheme = { id -> viewModel.selectHubTheme(id) },
                                    onToggleMusic = { viewModel.toggleMusic() },
                                    onPreviousMusic = { viewModel.previousMusic() },
                                    onNextMusic = { viewModel.nextMusic() },
                                    onSetMusicVolume = { vol -> viewModel.setMusicVolume(vol) },
                                    onToggleSound = { viewModel.toggleSound() },
                                    onSetSoundVolume = { vol -> viewModel.setSoundVolume(vol) },
                                    onPreviewSfxVolume = { viewModel.previewSfxVolume() },
                                    onDownloadMusicPack = { viewModel.downloadMusicPack() },
                                    onCancelMusicPackDownload = { viewModel.cancelMusicPackDownload() },
                                    onDeleteMusicPack = { viewModel.deleteMusicPack() },
                                    onToggleHaptics = { viewModel.toggleHaptics() },
                                    onToggleScreenShake = { viewModel.toggleScreenShake() },
                                    onSetKeepScreenOn = { enabled -> viewModel.setKeepScreenOn(enabled) },
                                    onSetUnlockAllThemes = { unlocked -> viewModel.setUnlockAllThemes(unlocked) },
                                    onSetStreakReminderEnabled = { enabled -> viewModel.setStreakReminderEnabled(enabled) },
                                    onSetStreakReminderTime = { h, m -> viewModel.setStreakReminderTime(h, m) },
                                    onTestStreakReminder = { viewModel.testStreakReminder() },
                                    onExportBackupUri = { uri -> viewModel.exportBackupToUri(uri) },
                                    onImportBackupUri = { uri -> viewModel.importBackupFromUri(uri) },
                                    onCheckUpdate = { viewModel.checkForUpdates() },
                                    onBack = { viewModel.navigateToHub(HubScreen.HOME) }
                                )

                                HubScreen.ABOUT -> HubAboutScreen(
                                    theme = activeTheme,
                                    appVersionName = BuildConfig.VERSION_NAME,
                                    onBack = { viewModel.navigateToHub(HubScreen.HOME) }
                                )
                            }
                        }
                    }
                }

                if (showLeaderboardOverlay) {
                    PrismBreakTheme(activeGameTheme = activeTheme) {
                        HubLeaderboardScreen(
                            theme = activeTheme,
                            hubState = hubState,
                            selectedMode = leaderboardSelectedMode,
                            loadState = leaderboardLoadState,
                            isSyncing = isSyncingLeaderboard,
                            isRefreshing = isRefreshingLeaderboard,
                            refreshNotice = leaderboardRefreshNotice,
                            isSavingPseudo = isSavingPseudo,
                            pseudoError = pseudoError,
                            showAuthSupportContact = showAuthSupportContact,
                            onSelectMode = { mode -> viewModel.selectLeaderboardMode(mode) },
                            onRefresh = { viewModel.refreshLeaderboard() },
                            onClearPseudoError = { viewModel.clearPseudoError() },
                            onRegisterAccount = { pseudo, password, onDone ->
                                viewModel.registerAccount(pseudo, password, onDone)
                            },
                            onLoginAccount = { pseudo, password, onDone ->
                                viewModel.loginAccount(pseudo, password, onDone)
                            },
                            onRenamePseudo = { pseudo, onDone ->
                                viewModel.renamePlayerPseudo(pseudo, onDone)
                            },
                            onChangePassword = { currentPw, newPw, confirmPw, onDone ->
                                viewModel.changeAccountPassword(currentPw, newPw, confirmPw, onDone)
                            },
                            onDisableLeaderboard = { deleteOnline, onDone ->
                                viewModel.disableLeaderboard(deleteOnline, onDone)
                            },
                            onBack = { viewModel.closeLeaderboard() }
                        )
                    }
                }

                UpdateCheckDialog(
                    state = updateState,
                    theme = activeTheme,
                    onRetry = { viewModel.checkForUpdates() },
                    onDismiss = { viewModel.dismissUpdateDialog() }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackgrounded()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enterImmersiveFullscreen()
        }
    }

    private fun enterImmersiveFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
