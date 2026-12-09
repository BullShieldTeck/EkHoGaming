package re.ekho.gaming.astrastack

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
import re.ekho.gaming.astrastack.data.AstraStackRepository
import re.ekho.gaming.astrastack.ui.components.QuickTutorialDialog
import re.ekho.gaming.astrastack.ui.screens.AboutScreen
import re.ekho.gaming.astrastack.ui.screens.GameScreen
import re.ekho.gaming.astrastack.ui.screens.HomeScreen
import re.ekho.gaming.astrastack.ui.screens.LevelSelectScreen
import re.ekho.gaming.astrastack.ui.screens.SettingsScreen
import re.ekho.gaming.astrastack.ui.screens.StatsBadgesScreen
import re.ekho.gaming.astrastack.ui.screens.ThemesScreen
import re.ekho.gaming.core.hub.HubGameBridge
import re.ekho.gaming.core.ui.components.ThemePreviewStyle
import re.ekho.gaming.core.ui.components.UnlockCelebrationDialog
import re.ekho.gaming.core.ui.screens.ThemeEditorScreen
import re.ekho.gaming.core.ui.theme.PrismBreakTheme

@Composable
fun AstraStackGameHost(
    repository: AstraStackRepository,
    bridge: HubGameBridge
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember(repository, bridge) {
        AstraStackSessionController(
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
            AstraScreen.HOME -> HomeScreen(
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                appVersionName = bridge.appVersionName,
                onPlayCampaign = { controller.navigateTo(AstraScreen.LEVEL_SELECT) },
                onPlayEndless = { controller.startEndlessMode() },
                onOpenThemes = { controller.navigateTo(AstraScreen.THEMES) },
                onOpenStats = { controller.navigateTo(AstraScreen.STATS_BADGES) },
                onOpenSettings = { controller.navigateTo(AstraScreen.SETTINGS) },
                onOpenAbout = { controller.navigateTo(AstraScreen.ABOUT) },
                onOpenLeaderboard = { bridge.onOpenLeaderboard("astrastack") },
                onToggleMusic = bridge.onToggleMusic,
                musicState = musicState,
                onPreviousMusic = bridge.onPreviousMusic,
                onNextMusic = bridge.onNextMusic,
                onReturnToHub = {
                    controller.dispose()
                    bridge.onReturnToHub()
                }
            )

            AstraScreen.LEVEL_SELECT -> LevelSelectScreen(
                theme = activeTheme,
                progress = progress,
                onSelectLevel = { level -> controller.startCampaignLevel(level) },
                onBack = { controller.navigateTo(AstraScreen.HOME) }
            )

            AstraScreen.GAME -> GameScreen(
                snapshot = snapshot,
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                backgroundBitmap = bgBitmap,
                isTiltAvailable = controller.isTiltAvailable,
                onStepSimulation = { dt -> controller.stepSimulation(dt) },
                onMoveLeft = { controller.moveLeft() },
                onMoveRight = { controller.moveRight() },
                onRotateCW = { controller.rotateCW() },
                onSoftDropStep = { controller.softDropStep() },
                onHardDrop = { controller.hardDrop() },
                onHoldPiece = { controller.holdPiece() },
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
                onSetTouchSensitivity = { s -> controller.setTouchSensitivity(s) },
                onSetTiltSensitivity = { s -> controller.setTiltSensitivity(s) },
                musicState = musicState,
                onToggleMusic = bridge.onToggleMusic,
                onPreviousMusic = bridge.onPreviousMusic,
                onNextMusic = bridge.onNextMusic,
                onSetMusicVolume = bridge.onSetMusicVolume,
                onSetSoundVolume = bridge.onSetSoundVolume,
                onPreviewSfxVolume = bridge.onPreviewSfxVolume
            )

            AstraScreen.THEMES -> ThemesScreen(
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
                onBack = { controller.navigateTo(AstraScreen.HOME) }
            )

            AstraScreen.THEME_EDITOR -> ThemeEditorScreen(
                activeTheme = activeTheme,
                initialSpec = editingSpec,
                previewStyle = ThemePreviewStyle.ASTRASTACK,
                onImportImage = { uri -> bridge.customThemeStore.importPickedImage(uri) },
                onPersistFolder = { uri -> bridge.customThemeStore.persistFolderPermission(uri) },
                onCountFolderImages = { spec -> bridge.customThemeStore.countFolderImages(spec) },
                onPreviewSound = { timbre -> controller.previewSoundTimbre(timbre) },
                onSaveTheme = { spec -> controller.saveCustomTheme(spec) },
                onDeleteTheme = { id -> controller.deleteCustomTheme(id) },
                onBack = { controller.navigateTo(AstraScreen.THEMES) }
            )

            AstraScreen.STATS_BADGES -> StatsBadgesScreen(
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                onBack = { controller.navigateTo(AstraScreen.HOME) }
            )

            AstraScreen.SETTINGS -> SettingsScreen(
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
                onBack = { controller.navigateTo(AstraScreen.HOME) }
            )

            AstraScreen.ABOUT -> AboutScreen(
                theme = activeTheme,
                appVersionName = bridge.appVersionName,
                isCheckingUpdate = isCheckingUpdate,
                onCheckUpdate = bridge.onCheckHubUpdates,
                onOpenTutorial = { controller.openTutorial() },
                onBack = { controller.navigateTo(AstraScreen.HOME) }
            )
        }

        celebration?.let { cel ->
            UnlockCelebrationDialog(
                celebration = cel,
                activeTheme = activeTheme,
                previewStyle = ThemePreviewStyle.ASTRASTACK,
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
