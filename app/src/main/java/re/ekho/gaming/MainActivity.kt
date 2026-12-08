package re.ekho.gaming

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import re.ekho.gaming.astrastack.AstraStackGameHost
import re.ekho.gaming.core.ui.components.ThemePreviewStyle
import re.ekho.gaming.core.ui.components.UpdateCheckDialog
import re.ekho.gaming.core.ui.screens.ThemeEditorScreen
import re.ekho.gaming.core.ui.theme.PrismBreakTheme
import re.ekho.gaming.data.GameRegistry
import re.ekho.gaming.prismbreak.PrismBreakGameHost
import re.ekho.gaming.ui.HubScreen
import re.ekho.gaming.ui.HubViewModel
import re.ekho.gaming.ui.screens.HubAboutScreen
import re.ekho.gaming.ui.screens.HubHomeScreen
import re.ekho.gaming.ui.screens.HubSettingsScreen
import re.ekho.gaming.ui.screens.HubSplashScreen
import re.ekho.gaming.ui.screens.HubThemesScreen

class MainActivity : ComponentActivity() {
    private val viewModel: HubViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val hubState by viewModel.hubState.collectAsState()
            val activeTheme by viewModel.activeHubTheme.collectAsState()
            val hubScreen by viewModel.hubScreen.collectAsState()
            val activeGameId by viewModel.activeGameId.collectAsState()
            val gameStats by viewModel.gameStats.collectAsState()
            val musicState by viewModel.musicState.collectAsState()
            val musicPackState by viewModel.musicPackState.collectAsState()
            val customThemes by viewModel.customThemes.collectAsState()
            val editingSpec by viewModel.editingCustomTheme.collectAsState()
            val statusBanner by viewModel.statusBanner.collectAsState()
            val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
            val updateState by viewModel.updateState.collectAsState()
            val showReminderDialog by viewModel.showReminderOnboardingDialog.collectAsState()
            val showStreakDialog by viewModel.showStreakWelcomeDialog.collectAsState()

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
                                    onDismissBanner = { viewModel.dismissBanner() },
                                    onAcceptReminderOnboarding = { viewModel.acceptReminderOnboarding() },
                                    onDeclineReminderOnboarding = { viewModel.declineReminderOnboarding() },
                                    onDismissStreakDialog = { viewModel.dismissStreakDialog() },
                                    onPlayGame = { id -> viewModel.launchGame(id) },
                                    onInstallGame = { id -> viewModel.installGame(id) },
                                    onUninstallGame = { id -> viewModel.uninstallGame(id) },
                                    onHideGame = { id -> viewModel.hideGame(id) },
                                    onUnhideGame = { id -> viewModel.unhideGame(id) },
                                    onEraseGameSave = { id -> viewModel.eraseGameSave(id) },
                                    onToggleMusic = { viewModel.toggleMusic() },
                                    onPreviousMusic = { viewModel.previousMusic() },
                                    onNextMusic = { viewModel.nextMusic() },
                                    onOpenThemes = { viewModel.navigateToHub(HubScreen.THEMES) },
                                    onOpenSettings = { viewModel.navigateToHub(HubScreen.SETTINGS) },
                                    onOpenAbout = { viewModel.navigateToHub(HubScreen.ABOUT) },
                                    onCheckUpdates = { viewModel.checkForUpdates() }
                                )

                                HubScreen.THEMES -> HubThemesScreen(
                                    activeTheme = activeTheme,
                                    selectedThemeId = hubState.selectedThemeId,
                                    customThemes = customThemes,
                                    statusBanner = statusBanner,
                                    onDismissBanner = { viewModel.dismissBanner() },
                                    onSelectTheme = { id -> viewModel.selectHubTheme(id) },
                                    onCreateTheme = { viewModel.openNewThemeEditor() },
                                    onEditTheme = { id -> viewModel.openEditThemeEditor(id) },
                                    onDeleteTheme = { id -> viewModel.deleteCustomTheme(id) },
                                    onExportTheme = { spec, uri -> viewModel.exportCustomTheme(spec, uri) },
                                    onImportTheme = { uri -> viewModel.importCustomTheme(uri) },
                                    onBack = { viewModel.navigateToHub(HubScreen.HOME) }
                                )

                                HubScreen.THEME_EDITOR -> ThemeEditorScreen(
                                    activeTheme = activeTheme,
                                    initialSpec = editingSpec,
                                    previewStyle = ThemePreviewStyle.GENERIC,
                                    onImportImage = { uri -> viewModel.customThemeStore.importPickedImage(uri) },
                                    onPersistFolder = { uri -> viewModel.customThemeStore.persistFolderPermission(uri) },
                                    onCountFolderImages = { spec -> viewModel.customThemeStore.countFolderImages(spec) },
                                    onPreviewSound = { timbre -> viewModel.previewSoundTimbre(timbre) },
                                    onSaveTheme = { spec -> viewModel.saveCustomTheme(spec) },
                                    onDeleteTheme = { id -> viewModel.deleteCustomTheme(id) },
                                    onBack = { viewModel.navigateToHub(HubScreen.THEMES) }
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
                                    onSetSoundPackOverride = { timbre -> viewModel.setSoundPackOverride(timbre) },
                                    onPreviewSound = { timbre -> viewModel.previewSoundTimbre(timbre) },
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
                                    isCheckingUpdate = isCheckingUpdate,
                                    onCheckUpdate = { viewModel.checkForUpdates() },
                                    onBack = { viewModel.navigateToHub(HubScreen.HOME) }
                                )
                            }
                        }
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
}
