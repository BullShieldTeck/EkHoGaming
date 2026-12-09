package re.ekho.gaming.pacnova

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import re.ekho.gaming.core.hub.HubGameBridge
import re.ekho.gaming.core.ui.components.ThemePreviewStyle
import re.ekho.gaming.core.ui.components.UnlockCelebrationDialog
import re.ekho.gaming.core.ui.screens.ThemeEditorScreen
import re.ekho.gaming.core.ui.theme.PrismBreakTheme
import re.ekho.gaming.pacnova.data.PacNovaRepository
import re.ekho.gaming.pacnova.ui.components.QuickTutorialDialog
import re.ekho.gaming.pacnova.ui.screens.AboutScreen
import re.ekho.gaming.pacnova.ui.screens.GameScreen
import re.ekho.gaming.pacnova.ui.screens.HomeScreen
import re.ekho.gaming.pacnova.ui.screens.LevelSelectScreen
import re.ekho.gaming.pacnova.ui.screens.SettingsScreen
import re.ekho.gaming.pacnova.ui.screens.StatsBadgesScreen
import re.ekho.gaming.pacnova.ui.screens.ThemesScreen

@Composable
fun PacNovaGameHost(
    repository: PacNovaRepository,
    bridge: HubGameBridge
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember(repository, bridge) {
        PacNovaSessionController(
            context = context,
            scope = scope,
            repository = repository,
            bridge = bridge
        )
    }

    DisposableEffect(controller) {
        onDispose { controller.dispose() }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, controller) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                controller.onAppStop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val screen by controller.currentScreen.collectAsState()
    val progress by controller.progress.collectAsState()
    val activeTheme by controller.activeTheme.collectAsState()
    val snapshot by controller.snapshot.collectAsState()
    val sharedAudio by bridge.sharedAudio.collectAsState()
    val musicState by bridge.musicState.collectAsState()
    val musicPackState by bridge.musicPackState.collectAsState()
    val customThemes by bridge.customThemes.collectAsState()
    val isCheckingUpdate by bridge.isCheckingUpdate.collectAsState()
    val editingSpec by controller.editingCustomTheme.collectAsState()
    val themeBanner by controller.themeBanner.collectAsState()
    val celebration by controller.pendingCelebration.collectAsState()
    val showTutorial by controller.showTutorialDialog.collectAsState()
    val bgBitmap by controller.currentArenaBackground.collectAsState()

    PrismBreakTheme(activeGameTheme = activeTheme) {
        when (screen) {
            PacNovaScreen.HOME -> HomeScreen(
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                appVersionName = bridge.appVersionName,
                onPlayCampaign = { controller.navigateTo(PacNovaScreen.LEVEL_SELECT) },
                onPlayEndless = { controller.startEndlessMode() },
                onOpenThemes = { controller.navigateTo(PacNovaScreen.THEMES) },
                onOpenStats = { controller.navigateTo(PacNovaScreen.STATS_BADGES) },
                onOpenSettings = { controller.navigateTo(PacNovaScreen.SETTINGS) },
                onOpenAbout = { controller.navigateTo(PacNovaScreen.ABOUT) },
                onOpenLeaderboard = { bridge.onOpenLeaderboard("pacnova") },
                onToggleMusic = bridge.onToggleMusic,
                musicState = musicState,
                onPreviousMusic = bridge.onPreviousMusic,
                onNextMusic = bridge.onNextMusic,
                onReturnToHub = {
                    controller.dispose()
                    bridge.onReturnToHub()
                }
            )

            PacNovaScreen.LEVEL_SELECT -> LevelSelectScreen(
                theme = activeTheme,
                progress = progress,
                onSelectLevel = { level -> controller.startCampaignLevel(level) },
                onBack = { controller.navigateTo(PacNovaScreen.HOME) }
            )

            PacNovaScreen.GAME -> GameScreen(
                snapshot = snapshot,
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                backgroundBitmap = bgBitmap,
                isTiltAvailable = controller.isTiltAvailable,
                onStepSimulation = { dt -> controller.stepSimulation(dt) },
                onSteer = { dir -> controller.steer(dir) },
                onPause = { controller.pauseGame() },
                onResume = { controller.resumeGame() },
                onRestart = { controller.restartCurrentLevel() },
                onNextLevel = { controller.nextLevel() },
                onQuitToMenu = { controller.quitGameToMenu() },
                onPlayEndless = { controller.startEndlessMode() },
                onReturnHome = { controller.quitGameToHome() },
                onToggleSound = bridge.onToggleSound,
                onToggleHaptics = bridge.onToggleHaptics,
                onSetControlMode = { mode -> controller.setControlMode(mode) },
                onSetTiltSensitivity = { s -> controller.setTiltSensitivity(s) },
                musicState = musicState,
                onToggleMusic = bridge.onToggleMusic,
                onPreviousMusic = bridge.onPreviousMusic,
                onNextMusic = bridge.onNextMusic,
                onSetMusicVolume = bridge.onSetMusicVolume,
                onSetSoundVolume = bridge.onSetSoundVolume,
                onPreviewSfxVolume = bridge.onPreviewSfxVolume
            )

            PacNovaScreen.THEMES -> ThemesScreen(
                activeTheme = activeTheme,
                progress = progress,
                unlockAllThemes = sharedAudio.unlockAllThemes,
                customThemes = customThemes,
                statusBanner = themeBanner,
                onDismissBanner = { controller.dismissThemeBanner() },
                onSelectTheme = { id -> controller.selectTheme(id) },
                onCreateTheme = { controller.openNewThemeEditor() },
                onEditTheme = { id -> controller.openEditThemeEditor(id) },
                onDeleteTheme = { id -> controller.deleteCustomTheme(id) },
                onExportTheme = { spec, uri -> controller.exportCustomTheme(spec, uri) },
                onImportTheme = { uri -> controller.importCustomTheme(uri) },
                onBack = { controller.navigateTo(PacNovaScreen.HOME) }
            )

            PacNovaScreen.THEME_EDITOR -> ThemeEditorScreen(
                activeTheme = activeTheme,
                initialSpec = editingSpec,
                previewStyle = ThemePreviewStyle.PACNOVA,
                onImportImage = { uri -> bridge.customThemeStore.importPickedImage(uri) },
                onPersistFolder = { uri -> bridge.customThemeStore.persistFolderPermission(uri) },
                onCountFolderImages = { spec -> bridge.customThemeStore.countFolderImages(spec) },
                onPreviewSound = { timbre -> controller.previewSoundTimbre(timbre) },
                onSaveTheme = { spec -> controller.saveCustomTheme(spec) },
                onDeleteTheme = { id -> controller.deleteCustomTheme(id) },
                onBack = { controller.navigateTo(PacNovaScreen.THEMES) }
            )

            PacNovaScreen.STATS_BADGES -> StatsBadgesScreen(
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                onBack = { controller.navigateTo(PacNovaScreen.HOME) }
            )

            PacNovaScreen.SETTINGS -> SettingsScreen(
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                appVersionName = bridge.appVersionName,
                isTiltAvailable = controller.isTiltAvailable,
                onToggleSound = bridge.onToggleSound,
                onToggleMusic = bridge.onToggleMusic,
                musicState = musicState,
                onPreviousMusic = bridge.onPreviousMusic,
                onNextMusic = bridge.onNextMusic,
                onSetMusicVolume = bridge.onSetMusicVolume,
                onSetSoundVolume = bridge.onSetSoundVolume,
                onPreviewSfxVolume = bridge.onPreviewSfxVolume,
                musicPackState = musicPackState,
                onDownloadMusicPack = bridge.onDownloadMusicPack,
                onCancelMusicPackDownload = bridge.onCancelMusicPackDownload,
                onDeleteMusicPack = bridge.onDeleteMusicPack,
                onToggleHaptics = bridge.onToggleHaptics,
                onToggleScreenShake = bridge.onToggleScreenShake,
                onSetSensitivity = { v -> controller.setTouchSensitivity(v) },
                onSetControlMode = { m -> controller.setControlMode(m) },
                onSetTiltSensitivity = { v -> controller.setTiltSensitivity(v) },
                onSetSoundPackOverride = { timbre -> controller.setSoundPackOverride(timbre) },
                onPreviewSound = { t -> controller.previewSoundTimbre(t) },
                onSetUnlockAllThemes = bridge.onSetUnlockAllThemes,
                onResetProgress = { controller.resetProgress() },
                isCheckingUpdate = isCheckingUpdate,
                onCheckUpdate = bridge.onCheckHubUpdates,
                onOpenTutorial = { controller.openTutorial() },
                onBack = { controller.navigateTo(PacNovaScreen.HOME) }
            )

            PacNovaScreen.ABOUT -> AboutScreen(
                theme = activeTheme,
                appVersionName = bridge.appVersionName,
                isCheckingUpdate = isCheckingUpdate,
                onCheckUpdate = bridge.onCheckHubUpdates,
                onOpenTutorial = { controller.openTutorial() },
                onBack = { controller.navigateTo(PacNovaScreen.HOME) }
            )
        }

        celebration?.let { cel ->
            UnlockCelebrationDialog(
                celebration = cel,
                activeTheme = activeTheme,
                previewStyle = ThemePreviewStyle.PACNOVA,
                onActivateTheme = { id -> controller.activateCelebratedTheme(id) },
                onDismiss = { controller.dismissCelebration() }
            )
        }

        if (showTutorial) {
            QuickTutorialDialog(
                theme = activeTheme,
                onFinish = { controller.dismissTutorial() }
            )
        }
    }
}
