package re.ekho.gaming.jungleblast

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
import re.ekho.gaming.jungleblast.data.JungleBlastRepository
import re.ekho.gaming.jungleblast.ui.components.QuickTutorialDialog
import re.ekho.gaming.jungleblast.ui.screens.AboutScreen
import re.ekho.gaming.jungleblast.ui.screens.GameScreen
import re.ekho.gaming.jungleblast.ui.screens.HomeScreen
import re.ekho.gaming.jungleblast.ui.screens.LevelSelectScreen
import re.ekho.gaming.jungleblast.ui.screens.SettingsScreen
import re.ekho.gaming.jungleblast.ui.screens.StatsBadgesScreen
import re.ekho.gaming.jungleblast.ui.screens.ThemesScreen

@Composable
fun JungleBlastGameHost(
    repository: JungleBlastRepository,
    bridge: HubGameBridge
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember(repository, bridge) {
        JungleBlastSessionController(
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
            JungleBlastScreen.HOME -> HomeScreen(
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                appVersionName = bridge.appVersionName,
                onPlayCampaign = { controller.navigateTo(JungleBlastScreen.LEVEL_SELECT) },
                onPlayEndless = { controller.startEndlessMode() },
                onOpenThemes = { controller.navigateTo(JungleBlastScreen.THEMES) },
                onOpenStats = { controller.navigateTo(JungleBlastScreen.STATS_BADGES) },
                onOpenSettings = { controller.navigateTo(JungleBlastScreen.SETTINGS) },
                onOpenAbout = { controller.navigateTo(JungleBlastScreen.ABOUT) },
                onOpenLeaderboard = { bridge.onOpenLeaderboard("jungleblast") },
                onToggleMusic = bridge.onToggleMusic,
                musicState = musicState,
                onPreviousMusic = bridge.onPreviousMusic,
                onNextMusic = bridge.onNextMusic,
                onReturnToHub = {
                    controller.dispose()
                    bridge.onReturnToHub()
                }
            )

            JungleBlastScreen.LEVEL_SELECT -> LevelSelectScreen(
                theme = activeTheme,
                progress = progress,
                onSelectLevel = { level -> controller.startCampaignLevel(level) },
                onBack = { controller.navigateTo(JungleBlastScreen.HOME) }
            )

            JungleBlastScreen.GAME -> GameScreen(
                snapshot = snapshot,
                theme = activeTheme,
                sharedAudio = sharedAudio,
                backgroundBitmap = bgBitmap,
                onStepVisuals = { dt -> controller.stepVisuals(dt) },
                canPlacePiece = { slot, col, row -> controller.canPlacePiece(slot, col, row) },
                previewClearLines = { slot, col, row -> controller.previewClearLines(slot, col, row) },
                onPlacePiece = { slot, col, row -> controller.placePiece(slot, col, row) },
                onRotatePiece = { slot -> controller.rotatePiece(slot) },
                onUseShuffle = { controller.useShuffle() },
                onUseCocoBomb = { col, row -> controller.useCocoBomb(col, row) },
                onTriggerLockedEnd = { controller.triggerEndIfLocked() },
                onAdvanceEndlessWave = { controller.advanceEndlessWave() },
                onPause = { controller.pauseGame() },
                onResume = { controller.resumeGame() },
                onRestart = { controller.restartCurrentLevel() },
                onNextLevel = { controller.nextLevel() },
                onQuitToMenu = { controller.quitGameToMenu() },
                onPlayEndless = { controller.startEndlessMode(forceFresh = true) },
                onReturnHome = { controller.quitGameToHome() },
                onToggleSound = bridge.onToggleSound,
                onToggleHaptics = bridge.onToggleHaptics,
                musicState = musicState,
                onToggleMusic = bridge.onToggleMusic,
                onPreviousMusic = bridge.onPreviousMusic,
                onNextMusic = bridge.onNextMusic,
                onSetMusicVolume = bridge.onSetMusicVolume,
                onSetSoundVolume = bridge.onSetSoundVolume,
                onPreviewSfxVolume = { bridge.soundEngine.playBlockBlastClear(2, 2) }
            )

            JungleBlastScreen.THEMES -> ThemesScreen(
                activeTheme = activeTheme,
                progress = progress,
                unlockAllThemes = sharedAudio.unlockAllThemes,
                customThemes = customThemes,
                statusBanner = themeBanner,
                onDismissBanner = { controller.dismissThemeBanner() },
                onSelectTheme = { controller.selectTheme(it) },
                onCreateTheme = { controller.openNewThemeEditor() },
                onEditTheme = { id -> controller.openEditThemeEditor(id) },
                onDeleteTheme = { id -> controller.deleteCustomThemeById(id) },
                onExportTheme = { spec, uri -> controller.exportCustomTheme(spec, uri) },
                onImportTheme = { uri -> controller.importCustomTheme(uri) },
                onBack = { controller.navigateTo(JungleBlastScreen.HOME) }
            )

            JungleBlastScreen.THEME_EDITOR -> ThemeEditorScreen(
                activeTheme = activeTheme,
                initialSpec = editingSpec,
                previewStyle = ThemePreviewStyle.JUNGLEBLAST,
                onImportImage = { uri -> bridge.customThemeStore.importPickedImage(uri) },
                onPersistFolder = { uri -> bridge.customThemeStore.persistFolderPermission(uri) },
                onCountFolderImages = { spec -> bridge.customThemeStore.countFolderImages(spec) },
                onPreviewSound = { timbre -> controller.previewTimbre(timbre) },
                onSaveTheme = { spec -> controller.saveCustomTheme(spec) },
                onDeleteTheme = { id -> controller.deleteCustomThemeById(id) },
                onBack = { controller.navigateTo(JungleBlastScreen.THEMES) }
            )

            JungleBlastScreen.STATS_BADGES -> StatsBadgesScreen(
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                onBack = { controller.navigateTo(JungleBlastScreen.HOME) }
            )

            JungleBlastScreen.SETTINGS -> SettingsScreen(
                theme = activeTheme,
                progress = progress,
                sharedAudio = sharedAudio,
                appVersionName = bridge.appVersionName,
                musicState = musicState,
                musicPackState = musicPackState,
                isCheckingUpdate = isCheckingUpdate,
                onToggleSound = bridge.onToggleSound,
                onToggleMusic = bridge.onToggleMusic,
                onPreviousMusic = bridge.onPreviousMusic,
                onNextMusic = bridge.onNextMusic,
                onSetMusicVolume = bridge.onSetMusicVolume,
                onSetSoundVolume = bridge.onSetSoundVolume,
                onPreviewSfxVolume = { bridge.soundEngine.playBlockBlastClear(2, 2) },
                onToggleHaptics = bridge.onToggleHaptics,
                onToggleScreenShake = bridge.onToggleScreenShake,
                onSetUnlockAllThemes = bridge.onSetUnlockAllThemes,
                onSetPieceRotationEnabled = { controller.setPieceRotationEnabled(it) },
                onSetSoundPackOverride = { controller.setSoundPackOverride(it) },
                onPreviewSound = { controller.previewTimbre(it) },
                onDownloadMusicPack = bridge.onDownloadMusicPack,
                onCancelMusicPackDownload = bridge.onCancelMusicPackDownload,
                onDeleteMusicPack = bridge.onDeleteMusicPack,
                onOpenTutorial = { controller.openTutorial() },
                onCheckUpdate = bridge.onCheckHubUpdates,
                onResetProgress = { controller.resetProgress() },
                onBack = { controller.navigateTo(JungleBlastScreen.HOME) }
            )

            JungleBlastScreen.ABOUT -> AboutScreen(
                theme = activeTheme,
                appVersionName = bridge.appVersionName,
                isCheckingUpdate = isCheckingUpdate,
                onCheckUpdate = bridge.onCheckHubUpdates,
                onOpenTutorial = { controller.openTutorial() },
                onBack = { controller.navigateTo(JungleBlastScreen.HOME) }
            )
        }

        if (showTutorial) {
            QuickTutorialDialog(
                theme = activeTheme,
                onFinish = { controller.dismissTutorial() }
            )
        }

        celebration?.let { item ->
            UnlockCelebrationDialog(
                celebration = item,
                activeTheme = activeTheme,
                previewStyle = ThemePreviewStyle.JUNGLEBLAST,
                onActivateTheme = { themeId -> controller.activateCelebratedTheme(themeId) },
                onDismiss = { controller.dismissCelebration() }
            )
        }
    }
}
