package re.ekho.gaming.ui

import android.app.Application
import android.content.res.Configuration
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import re.ekho.gaming.BuildConfig
import re.ekho.gaming.astrastack.data.AstraStackRepository
import re.ekho.gaming.core.audio.HapticHelper
import re.ekho.gaming.core.audio.MusicEngine
import re.ekho.gaming.core.audio.MusicPackManager
import re.ekho.gaming.core.audio.MusicPackUiState
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.audio.SoundEngine
import re.ekho.gaming.core.data.CustomThemeSpec
import re.ekho.gaming.core.data.CustomThemeStore
import re.ekho.gaming.core.hub.GameSummaryStats
import re.ekho.gaming.core.hub.HubGameBridge
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.core.update.UpdateCheckUiState
import re.ekho.gaming.core.update.UpdateChecker
import re.ekho.gaming.data.GameRegistry
import re.ekho.gaming.data.HubBackupManager
import re.ekho.gaming.data.HubRepository
import re.ekho.gaming.data.HubState
import re.ekho.gaming.notifications.HubStreakReminderManager
import re.ekho.gaming.prismbreak.data.PrismBreakRepository

enum class HubScreen {
    SPLASH,
    HOME,
    THEMES,
    THEME_EDITOR,
    SETTINGS,
    ABOUT
}

class HubViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext

    val hubRepository = HubRepository(appContext)
    val astraRepository = AstraStackRepository(appContext)
    val prismRepository = PrismBreakRepository(appContext)
    val customThemeStore = CustomThemeStore(appContext)

    val musicEngine = MusicEngine(appContext)
    val soundEngine = SoundEngine()
    val hapticHelper = HapticHelper(appContext)

    val hubState: StateFlow<HubState> = hubRepository.hubStateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = HubState()
    )

    val sharedAudioState: StateFlow<HubSharedAudioState> = hubState
        .map { it.toSharedAudioState() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = HubSharedAudioState()
        )

    val customThemes: StateFlow<List<CustomThemeSpec>> = customThemeStore.themes

    val activeHubTheme: StateFlow<GameTheme> = combine(
        hubState,
        customThemes
    ) { state, customSpecs ->
        resolveHubTheme(state.selectedThemeId, customSpecs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = GameThemes.NeonCyber
    )

    val gameStats: StateFlow<Map<String, GameSummaryStats>> = combine(
        hubState,
        astraRepository.progressFlow,
        prismRepository.progressFlow
    ) { hub, astra, prism ->
        mapOf(
            GameRegistry.GAME_ASTRASTACK to astra.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_PRISMBREAK to prism.toSummaryStats(hub.bestStreakDays)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = mapOf(
            GameRegistry.GAME_ASTRASTACK to GameSummaryStats(),
            GameRegistry.GAME_PRISMBREAK to GameSummaryStats()
        )
    )

    val musicState: StateFlow<MusicPlaybackState> = musicEngine.playbackState

    private val _musicPackState = MutableStateFlow(
        MusicPackManager.inspectState(appContext, musicEngine.bundledTrackCount)
    )
    val musicPackState: StateFlow<MusicPackUiState> = _musicPackState.asStateFlow()

    private val _hubScreen = MutableStateFlow(HubScreen.SPLASH)
    val hubScreen: StateFlow<HubScreen> = _hubScreen.asStateFlow()

    private val _activeGameId = MutableStateFlow<String?>(null)
    val activeGameId: StateFlow<String?> = _activeGameId.asStateFlow()

    private val _editingCustomTheme = MutableStateFlow<CustomThemeSpec?>(null)
    val editingCustomTheme: StateFlow<CustomThemeSpec?> = _editingCustomTheme.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckUiState>(UpdateCheckUiState.Idle)
    val updateState: StateFlow<UpdateCheckUiState> = _updateState.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _showReminderOnboardingDialog = MutableStateFlow(false)
    val showReminderOnboardingDialog: StateFlow<Boolean> = _showReminderOnboardingDialog.asStateFlow()

    private val _showStreakWelcomeDialog = MutableStateFlow(false)
    val showStreakWelcomeDialog: StateFlow<Boolean> = _showStreakWelcomeDialog.asStateFlow()

    private var isForeground = true
    private var inActiveGame = false
    private var musicPackDownloadJob: Job? = null

    val gameBridge: HubGameBridge = HubGameBridge(
        musicState = musicState,
        musicPackState = musicPackState,
        sharedAudio = sharedAudioState,
        customThemes = customThemes,
        isCheckingUpdate = isCheckingUpdate,
        soundEngine = soundEngine,
        hapticHelper = hapticHelper,
        customThemeStore = customThemeStore,
        appVersionName = BuildConfig.VERSION_NAME,
        onRecordDailyActivity = { recordDailyActivity() },
        onSetInActiveGame = { active -> setInActiveGame(active) },
        onToggleMusic = { toggleMusic() },
        onPreviousMusic = { previousMusic() },
        onNextMusic = { nextMusic() },
        onSetMusicVolume = { vol -> setMusicVolume(vol) },
        onToggleSound = { toggleSound() },
        onSetSoundVolume = { vol -> setSoundVolume(vol) },
        onPreviewSfxVolume = { previewSfxVolume() },
        onToggleHaptics = { toggleHaptics() },
        onToggleScreenShake = { toggleScreenShake() },
        onSetSoundPackOverride = { timbre -> setSoundPackOverride(timbre) },
        onSetUnlockAllThemes = { enabled -> setUnlockAllThemes(enabled) },
        onDownloadMusicPack = { downloadMusicPack() },
        onCancelMusicPackDownload = { cancelMusicPackDownload() },
        onDeleteMusicPack = { deleteMusicPack() },
        onCheckHubUpdates = { checkForUpdates() },
        onReturnToHub = { closeActiveGame() }
    )

    init {
        HubStreakReminderManager.ensureChannel(appContext)
        viewModelScope.launch {
            hubState.collect { state ->
                soundEngine.enabled = state.soundEnabled
                soundEngine.masterVolume = state.soundVolume
                hapticHelper.enabled = state.hapticsEnabled
                if (_activeGameId.value == null) {
                    soundEngine.activeTimbre = state.soundPackOverride ?: activeHubTheme.value.soundTimbre
                }
                musicEngine.setPlaybackContext(
                    foreground = isForeground,
                    enabled = state.musicEnabled,
                    isInActiveGame = inActiveGame,
                    volume = state.musicVolume
                )
                HubStreakReminderManager.syncPreferencesAndSchedule(
                    context = appContext,
                    enabled = state.streakReminderEnabled,
                    hour = state.streakReminderHour,
                    minute = state.streakReminderMinute,
                    currentStreakDays = state.currentStreakDays
                )
            }
        }
        viewModelScope.launch {
            activeHubTheme.collect { theme ->
                if (_activeGameId.value == null) {
                    soundEngine.activeTimbre = hubState.value.soundPackOverride ?: theme.soundTimbre
                }
            }
        }
        recordDailyActivity(triggerDialogIfNewDay = true)
    }

    private fun resolveHubTheme(selectedId: String, customSpecs: List<CustomThemeSpec>): GameTheme {
        val rawTheme = if (selectedId.startsWith("custom_")) {
            customSpecs.firstOrNull { it.id == selectedId }?.toGameTheme() ?: GameThemes.NeonCyber
        } else {
            GameThemes.byId(selectedId)
        }
        val nightMode = appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isDark = nightMode == Configuration.UI_MODE_NIGHT_YES
        return GameThemes.resolveForContext(rawTheme, appContext, isDark)
    }

    fun onSplashFinished() {
        _hubScreen.value = HubScreen.HOME
        val state = hubState.value
        if (!state.reminderOnboardingSeen) {
            _showReminderOnboardingDialog.value = true
        }
    }

    fun onAppForegrounded() {
        isForeground = true
        val state = hubState.value
        musicEngine.setPlaybackContext(
            foreground = true,
            enabled = state.musicEnabled,
            isInActiveGame = inActiveGame,
            volume = state.musicVolume
        )
    }

    fun onAppBackgrounded() {
        isForeground = false
        musicEngine.pauseImmediately()
    }

    fun navigateToHub(screen: HubScreen) {
        _hubScreen.value = screen
    }

    fun launchGame(gameId: String) {
        if (GameRegistry.byId(gameId) == null) return
        viewModelScope.launch {
            if (gameId !in hubState.value.installedGameIds) {
                hubRepository.installGame(gameId)
            }
            hubRepository.recordDailyActivity()
            inActiveGame = false
            _activeGameId.value = gameId
        }
    }

    fun closeActiveGame() {
        inActiveGame = false
        _activeGameId.value = null
        val state = hubState.value
        soundEngine.activeTimbre = state.soundPackOverride ?: activeHubTheme.value.soundTimbre
        musicEngine.setPlaybackContext(
            foreground = isForeground,
            enabled = state.musicEnabled,
            isInActiveGame = false,
            volume = state.musicVolume
        )
    }

    fun installGame(gameId: String) {
        val def = GameRegistry.byId(gameId) ?: return
        viewModelScope.launch {
            hubRepository.installGame(gameId)
            _statusBanner.value = "${def.title} ajouté à Mes jeux !"
        }
    }

    fun uninstallGame(gameId: String) {
        val def = GameRegistry.byId(gameId) ?: return
        viewModelScope.launch {
            if (_activeGameId.value == gameId) {
                closeActiveGame()
            }
            hubRepository.uninstallGame(gameId)
            _statusBanner.value = "${def.title} retiré de Mes jeux (sauvegarde conservée)."
        }
    }

    fun hideGame(gameId: String) {
        val def = GameRegistry.byId(gameId) ?: return
        viewModelScope.launch {
            if (_activeGameId.value == gameId) {
                closeActiveGame()
            }
            hubRepository.hideGame(gameId)
            _statusBanner.value = "${def.title} masqué (retrouvable dans l'onglet Masqués)."
        }
    }

    fun unhideGame(gameId: String) {
        val def = GameRegistry.byId(gameId) ?: return
        viewModelScope.launch {
            hubRepository.unhideGame(gameId)
            _statusBanner.value = "${def.title} réaffiché dans le Hub."
        }
    }

    fun eraseGameSave(gameId: String) {
        val def = GameRegistry.byId(gameId) ?: return
        viewModelScope.launch {
            when (gameId) {
                GameRegistry.GAME_ASTRASTACK -> astraRepository.eraseAllSavedData()
                GameRegistry.GAME_PRISMBREAK -> prismRepository.eraseAllSavedData()
            }
            _statusBanner.value = "Sauvegarde de ${def.title} effacée."
        }
    }

    fun recordDailyActivity(triggerDialogIfNewDay: Boolean = false) {
        viewModelScope.launch {
            val isNewDay = hubRepository.recordDailyActivity()
            if (triggerDialogIfNewDay && isNewDay && hubState.value.reminderOnboardingSeen) {
                _showStreakWelcomeDialog.value = true
            }
        }
    }

    fun acceptReminderOnboarding() {
        _showReminderOnboardingDialog.value = false
        viewModelScope.launch {
            hubRepository.setStreakReminderEnabled(true)
            val state = hubState.value
            HubStreakReminderManager.syncPreferencesAndSchedule(
                context = appContext,
                enabled = true,
                hour = state.streakReminderHour,
                minute = state.streakReminderMinute,
                currentStreakDays = state.currentStreakDays
            )
            _showStreakWelcomeDialog.value = true
        }
    }

    fun declineReminderOnboarding() {
        _showReminderOnboardingDialog.value = false
        viewModelScope.launch {
            hubRepository.markReminderOnboardingSeen()
            _showStreakWelcomeDialog.value = true
        }
    }

    fun dismissStreakDialog() {
        _showStreakWelcomeDialog.value = false
    }

    private fun setInActiveGame(active: Boolean) {
        inActiveGame = active
        val state = hubState.value
        musicEngine.setPlaybackContext(
            foreground = isForeground,
            enabled = state.musicEnabled,
            isInActiveGame = active,
            volume = state.musicVolume
        )
    }

    fun toggleMusic() {
        val next = !hubState.value.musicEnabled
        viewModelScope.launch { hubRepository.setMusicEnabled(next) }
    }

    fun previousMusic() {
        musicEngine.previousTrack()
    }

    fun nextMusic() {
        musicEngine.nextTrack()
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        musicEngine.setVolume(clamped)
        viewModelScope.launch { hubRepository.setMusicVolume(clamped) }
    }

    fun toggleSound() {
        val next = !hubState.value.soundEnabled
        soundEngine.enabled = next
        viewModelScope.launch { hubRepository.setSoundEnabled(next) }
    }

    fun setSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundEngine.masterVolume = clamped
        viewModelScope.launch { hubRepository.setSoundVolume(clamped) }
    }

    fun previewSfxVolume() {
        if (soundEngine.enabled) {
            soundEngine.playBrickHit(combo = 3, destroyed = true)
        }
    }

    fun toggleHaptics() {
        val next = !hubState.value.hapticsEnabled
        hapticHelper.enabled = next
        if (next) hapticHelper.lightTap()
        viewModelScope.launch { hubRepository.setHapticsEnabled(next) }
    }

    fun toggleScreenShake() {
        val next = !hubState.value.screenShakeEnabled
        viewModelScope.launch { hubRepository.setScreenShakeEnabled(next) }
    }

    fun setSoundPackOverride(timbre: SoundTimbre?) {
        soundEngine.activeTimbre = timbre ?: activeHubTheme.value.soundTimbre
        viewModelScope.launch { hubRepository.setSoundPackOverride(timbre) }
    }

    fun previewSoundTimbre(timbre: SoundTimbre) {
        val wasEnabled = soundEngine.enabled
        soundEngine.enabled = true
        soundEngine.activeTimbre = timbre
        soundEngine.playBrickHit(combo = 4, destroyed = true)
        viewModelScope.launch {
            delay(220)
            soundEngine.enabled = wasEnabled
            soundEngine.activeTimbre = hubState.value.soundPackOverride ?: activeHubTheme.value.soundTimbre
        }
    }

    fun setUnlockAllThemes(enabled: Boolean) {
        viewModelScope.launch { hubRepository.setUnlockAllThemes(enabled) }
    }

    fun setStreakReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { hubRepository.setStreakReminderEnabled(enabled) }
    }

    fun setStreakReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch { hubRepository.setStreakReminderTime(hour, minute) }
    }

    fun testStreakReminder() {
        HubStreakReminderManager.showReminderNow(appContext, isTest = true)
    }

    fun downloadMusicPack() {
        if (musicPackDownloadJob?.isActive == true) return
        musicPackDownloadJob = viewModelScope.launch {
            val finalState = MusicPackManager.downloadAndInstallPack(
                context = appContext,
                bundledCount = musicEngine.bundledTrackCount,
                userAgent = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}",
                onProgress = { progressState -> _musicPackState.value = progressState }
            )
            _musicPackState.value = finalState
            if (finalState is MusicPackUiState.Installed) {
                musicEngine.refreshCatalog()
                _statusBanner.value = "Pack Lo-Fi complet installé (${finalState.extraCount + finalState.bundledCount} pistes) !"
            }
        }
    }

    fun cancelMusicPackDownload() {
        musicPackDownloadJob?.cancel()
        musicPackDownloadJob = null
        _musicPackState.value = MusicPackManager.inspectState(appContext, musicEngine.bundledTrackCount)
    }

    fun deleteMusicPack() {
        musicPackDownloadJob?.cancel()
        musicPackDownloadJob = null
        _musicPackState.value = MusicPackManager.deletePack(appContext, musicEngine.bundledTrackCount)
        musicEngine.refreshCatalog()
        _statusBanner.value = "Pack Lo-Fi étendu supprimé (15 pistes intégrées conservées)."
    }

    fun selectHubTheme(themeId: String) {
        viewModelScope.launch { hubRepository.selectTheme(themeId) }
    }

    fun openNewThemeEditor() {
        _editingCustomTheme.value = null
        _hubScreen.value = HubScreen.THEME_EDITOR
    }

    fun openEditThemeEditor(themeId: String) {
        _editingCustomTheme.value = customThemeStore.getById(themeId)
        _hubScreen.value = HubScreen.THEME_EDITOR
    }

    fun saveCustomTheme(spec: CustomThemeSpec) {
        viewModelScope.launch {
            customThemeStore.saveTheme(spec)
            hubRepository.selectTheme(spec.id)
            _statusBanner.value = "Thème partagé « ${spec.name} » enregistré !"
            _editingCustomTheme.value = null
            _hubScreen.value = HubScreen.THEMES
        }
    }

    fun deleteCustomTheme(themeId: String) {
        viewModelScope.launch {
            customThemeStore.deleteTheme(themeId)
            if (hubState.value.selectedThemeId == themeId) {
                hubRepository.selectTheme(GameThemes.NeonCyber.id)
            }
            _statusBanner.value = "Thème personnalisé supprimé."
            if (_hubScreen.value == HubScreen.THEME_EDITOR) {
                _editingCustomTheme.value = null
                _hubScreen.value = HubScreen.THEMES
            }
        }
    }

    fun exportCustomTheme(spec: CustomThemeSpec, destUri: Uri) {
        viewModelScope.launch {
            val ok = customThemeStore.exportThemeToUri(spec, destUri)
            _statusBanner.value = if (ok) "Thème « ${spec.name} » exporté." else "Échec de l'export."
        }
    }

    fun importCustomTheme(srcUri: Uri) {
        viewModelScope.launch {
            val imported = customThemeStore.importThemeFromUri(srcUri)
            if (imported != null) {
                hubRepository.selectTheme(imported.id)
                _statusBanner.value = "Thème « ${imported.name} » importé !"
            } else {
                _statusBanner.value = "Fichier de thème invalide."
            }
        }
    }

    fun exportBackupToUri(destUri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = HubBackupManager.exportFullBackupJson(
                        hubRepository = hubRepository,
                        astraRepository = astraRepository,
                        prismRepository = prismRepository,
                        customThemeStore = customThemeStore
                    )
                    appContext.contentResolver.openOutputStream(destUri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Stream unavailable")
                }.isSuccess
            }
            _statusBanner.value = if (ok) {
                "Sauvegarde complète EkHo Gaming exportée !"
            } else {
                "Impossible d'écrire le fichier de sauvegarde."
            }
        }
    }

    fun importBackupFromUri(srcUri: Uri) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(srcUri)?.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    }
                }.getOrNull()
            }
            if (raw.isNullOrBlank()) {
                _statusBanner.value = "Fichier de sauvegarde illisible."
                return@launch
            }
            val result = HubBackupManager.importFullBackupJson(
                rawJson = raw,
                hubRepository = hubRepository,
                astraRepository = astraRepository,
                prismRepository = prismRepository,
                customThemeStore = customThemeStore
            )
            _statusBanner.value = result.fold(
                onSuccess = { summary ->
                    "Sauvegarde restaurée (${summary.gamesRestored} jeux, ${summary.customThemesRestored} thèmes perso) !"
                },
                onFailure = { err ->
                    err.message ?: "Sauvegarde invalide."
                }
            )
        }
    }

    fun checkForUpdates() {
        if (_isCheckingUpdate.value) return
        viewModelScope.launch {
            _isCheckingUpdate.value = true
            _updateState.value = UpdateCheckUiState.Checking
            val result = UpdateChecker.checkForUpdate(appContext, BuildConfig.VERSION_NAME)
            _updateState.value = result
            _isCheckingUpdate.value = false
        }
    }

    fun dismissUpdateDialog() {
        _updateState.value = UpdateCheckUiState.Idle
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        musicPackDownloadJob?.cancel()
        musicEngine.release()
    }
}
