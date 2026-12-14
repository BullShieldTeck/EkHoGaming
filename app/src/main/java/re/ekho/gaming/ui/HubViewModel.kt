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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
import re.ekho.gaming.core.leaderboard.LeaderboardBoardData
import re.ekho.gaming.core.leaderboard.LeaderboardClient
import re.ekho.gaming.core.leaderboard.LeaderboardLoadState
import re.ekho.gaming.core.leaderboard.LeaderboardLocalCache
import re.ekho.gaming.core.leaderboard.LeaderboardMode
import re.ekho.gaming.core.leaderboard.LeaderboardValidator
import re.ekho.gaming.core.leaderboard.LoginActionResult
import re.ekho.gaming.core.leaderboard.PasswordChangeResult
import re.ekho.gaming.core.leaderboard.PseudoActionResult
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.core.update.UpdateCheckUiState
import re.ekho.gaming.core.update.UpdateChecker
import re.ekho.gaming.crowncheckers.data.CrownCheckersRepository
import re.ekho.gaming.data.BackupMergeSummary
import re.ekho.gaming.data.GameRegistry
import re.ekho.gaming.data.HubBackupManager
import re.ekho.gaming.data.HubRepository
import re.ekho.gaming.data.HubState
import re.ekho.gaming.fuse2048.data.Fuse2048Repository
import re.ekho.gaming.gridduel.data.GridDuelRepository
import re.ekho.gaming.jungleblast.data.JungleBlastRepository
import re.ekho.gaming.notifications.HubStreakReminderManager
import re.ekho.gaming.orbstrike.data.OrbStrikeRepository
import re.ekho.gaming.pacnova.data.PacNovaRepository
import re.ekho.gaming.poolnova.data.PoolNovaRepository
import re.ekho.gaming.prismbreak.data.PrismBreakRepository
import re.ekho.gaming.rexdash.data.RexDashRepository
import re.ekho.gaming.skywing.data.SkyWingRepository
import re.ekho.gaming.starvanguard.data.StarVanguardRepository
import re.ekho.gaming.viperflux.data.ViperFluxRepository
import java.util.UUID

enum class HubScreen {
    SPLASH,
    HOME,
    DATA,
    SETTINGS,
    ABOUT
}

class HubViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext = application.applicationContext

    val hubRepository = HubRepository(appContext)
    val astraRepository = AstraStackRepository(appContext)
    val prismRepository = PrismBreakRepository(appContext)
    val pacNovaRepository = PacNovaRepository(appContext)
    val jungleBlastRepository = JungleBlastRepository(appContext)
    val viperFluxRepository = ViperFluxRepository(appContext)
    val orbStrikeRepository = OrbStrikeRepository(appContext)
    val fuse2048Repository = Fuse2048Repository(appContext)
    val starVanguardRepository = StarVanguardRepository(appContext)
    val skyWingRepository = SkyWingRepository(appContext)
    val rexDashRepository = RexDashRepository(appContext)
    val gridDuelRepository = GridDuelRepository(appContext)
    val crownCheckersRepository = CrownCheckersRepository(appContext)
    val poolNovaRepository = PoolNovaRepository(appContext)
    val customThemeStore = CustomThemeStore(appContext)

    val musicEngine = MusicEngine(appContext)
    val soundEngine = SoundEngine()
    val hapticHelper = HapticHelper(appContext)

    val hubState: StateFlow<HubState> = hubRepository.hubStateFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = HubState()
    )

    private data class GlobalRankSnapshot(
        val campaignRank: Int? = null,
        val campaignTotal: Int = 0,
        val endlessRank: Int? = null,
        val endlessTotal: Int = 0
    )

    private fun loadCachedGlobalRankSnapshot(): GlobalRankSnapshot {
        val camp = LeaderboardLocalCache.load(appContext, LeaderboardClient.GLOBAL_GAME_ID, LeaderboardMode.CAMPAIGN)
        val end = LeaderboardLocalCache.load(appContext, LeaderboardClient.GLOBAL_GAME_ID, LeaderboardMode.ENDLESS)
        return GlobalRankSnapshot(
            campaignRank = camp?.myEntry?.rank,
            campaignTotal = camp?.totalPlayers ?: 0,
            endlessRank = end?.myEntry?.rank,
            endlessTotal = end?.totalPlayers ?: 0
        )
    }

    private val _globalRankSummary = MutableStateFlow(loadCachedGlobalRankSnapshot())

    val sharedAudioState: StateFlow<HubSharedAudioState> = combine(
        hubState,
        _globalRankSummary
    ) { state, ranks ->
        val showRanks = state.leaderboardEnabled
        state.toSharedAudioState().copy(
            campaignRank = if (showRanks) ranks.campaignRank else null,
            campaignTotalPlayers = if (showRanks) ranks.campaignTotal else 0,
            endlessRank = if (showRanks) ranks.endlessRank else null,
            endlessTotalPlayers = if (showRanks) ranks.endlessTotal else 0
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = HubSharedAudioState()
    )

    val customThemes: StateFlow<List<CustomThemeSpec>> = customThemeStore.themes

    private fun resolveSystemTheme(): GameTheme {
        val nightMask = appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return if (nightMask == Configuration.UI_MODE_NIGHT_YES) GameThemes.AmoledPure else GameThemes.PureLight
    }

    val activeHubTheme: StateFlow<GameTheme> = hubState
        .map { state ->
            when (state.selectedThemeId) {
                GameThemes.AmoledPure.id -> GameThemes.AmoledPure
                GameThemes.PureLight.id -> GameThemes.PureLight
                else -> resolveSystemTheme()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = resolveSystemTheme()
        )

    private val batch1StatsFlow = combine(
        hubState,
        astraRepository.progressFlow,
        prismRepository.progressFlow,
        pacNovaRepository.progressFlow,
        jungleBlastRepository.progressFlow
    ) { hub, astra, prism, pac, jungle ->
        mapOf(
            GameRegistry.GAME_ASTRASTACK to astra.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_PRISMBREAK to prism.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_PACNOVA to pac.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_JUNGLEBLAST to jungle.toSummaryStats(hub.bestStreakDays)
        )
    }

    private val batch2StatsFlow = combine(
        hubState,
        viperFluxRepository.progressFlow,
        orbStrikeRepository.progressFlow,
        fuse2048Repository.progressFlow,
        starVanguardRepository.progressFlow
    ) { hub, viper, orb, fuse, star ->
        mapOf(
            GameRegistry.GAME_VIPERFLUX to viper.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_ORBSTRIKE to orb.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_FUSE2048 to fuse.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_STARVANGUARD to star.toSummaryStats(hub.bestStreakDays)
        )
    }

    private val batch3StatsFlow = combine(
        hubState,
        skyWingRepository.progressFlow,
        rexDashRepository.progressFlow,
        gridDuelRepository.progressFlow,
        crownCheckersRepository.progressFlow
    ) { hub, sky, rex, grid, crown ->
        mapOf(
            GameRegistry.GAME_SKYWING to sky.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_REXDASH to rex.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_GRIDDUEL to grid.toSummaryStats(hub.bestStreakDays),
            GameRegistry.GAME_CROWNCHECKERS to crown.toSummaryStats(hub.bestStreakDays)
        )
    }

    private val batch4StatsFlow = combine(
        hubState,
        poolNovaRepository.progressFlow
    ) { hub, pool ->
        mapOf(
            GameRegistry.GAME_POOLNOVA to pool.toSummaryStats(hub.bestStreakDays)
        )
    }

    val gameStats: StateFlow<Map<String, GameSummaryStats>> = combine(
        batch1StatsFlow,
        batch2StatsFlow,
        batch3StatsFlow,
        batch4StatsFlow
    ) { firstBatch, secondBatch, thirdBatch, fourthBatch ->
        firstBatch + secondBatch + thirdBatch + fourthBatch
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = mapOf(
            GameRegistry.GAME_ASTRASTACK to GameSummaryStats(),
            GameRegistry.GAME_PRISMBREAK to GameSummaryStats(),
            GameRegistry.GAME_PACNOVA to GameSummaryStats(),
            GameRegistry.GAME_JUNGLEBLAST to GameSummaryStats(),
            GameRegistry.GAME_VIPERFLUX to GameSummaryStats(),
            GameRegistry.GAME_ORBSTRIKE to GameSummaryStats(),
            GameRegistry.GAME_FUSE2048 to GameSummaryStats(),
            GameRegistry.GAME_STARVANGUARD to GameSummaryStats(),
            GameRegistry.GAME_SKYWING to GameSummaryStats(),
            GameRegistry.GAME_REXDASH to GameSummaryStats(),
            GameRegistry.GAME_GRIDDUEL to GameSummaryStats(),
            GameRegistry.GAME_CROWNCHECKERS to GameSummaryStats(),
            GameRegistry.GAME_POOLNOVA to GameSummaryStats()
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

    private val _showAccountOnboardingDialog = MutableStateFlow(false)
    val showAccountOnboardingDialog: StateFlow<Boolean> = _showAccountOnboardingDialog.asStateFlow()

    private val _showAuthSupportContact = MutableStateFlow(false)
    val showAuthSupportContact: StateFlow<Boolean> = _showAuthSupportContact.asStateFlow()

    private val _showLeaderboardOverlay = MutableStateFlow(false)
    val showLeaderboardOverlay: StateFlow<Boolean> = _showLeaderboardOverlay.asStateFlow()

    private val _leaderboardSelectedMode = MutableStateFlow(LeaderboardMode.CAMPAIGN)
    val leaderboardSelectedMode: StateFlow<LeaderboardMode> = _leaderboardSelectedMode.asStateFlow()

    private val _leaderboardLoadState = MutableStateFlow<LeaderboardLoadState>(LeaderboardLoadState.Idle)
    val leaderboardLoadState: StateFlow<LeaderboardLoadState> = _leaderboardLoadState.asStateFlow()

    private val _isSyncingLeaderboard = MutableStateFlow(false)
    val isSyncingLeaderboard: StateFlow<Boolean> = _isSyncingLeaderboard.asStateFlow()

    private val _isRefreshingLeaderboard = MutableStateFlow(false)
    val isRefreshingLeaderboard: StateFlow<Boolean> = _isRefreshingLeaderboard.asStateFlow()

    private val _leaderboardRefreshNotice = MutableStateFlow<String?>(null)
    val leaderboardRefreshNotice: StateFlow<String?> = _leaderboardRefreshNotice.asStateFlow()

    private val _isSavingPseudo = MutableStateFlow(false)
    val isSavingPseudo: StateFlow<Boolean> = _isSavingPseudo.asStateFlow()

    private val _pseudoError = MutableStateFlow<String?>(null)
    val pseudoError: StateFlow<String?> = _pseudoError.asStateFlow()

    private val leaderboardCache = mutableMapOf<Pair<String, LeaderboardMode>, LeaderboardBoardData>()
    private val lastSyncedScores = mutableMapOf<Pair<String, LeaderboardMode>, String>()
    private var leaderboardFetchJob: Job? = null
    private var cloudSaveDebounceJob: Job? = null
    private var lastCloudSaveHash: String? = null
    private var isApplyingCloudRestore = false
    private val cloudSaveMutex = Mutex()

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
        onOpenLeaderboard = { gameId -> openLeaderboard(gameId) },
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
        viewModelScope.launch {
            val initialHub = hubRepository.hubStateFlow.first()
            if (isConnectedAccount(initialHub)) {
                refreshGlobalRanksQuietly(initialHub)
            }
        }
        viewModelScope.launch {
            combine(hubState, gameStats) { hub, stats -> hub to stats }
                .collect { (hub, stats) ->
                    if (isApplyingCloudRestore || !isConnectedAccount(hub)) {
                        return@collect
                    }
                    val updatedAny = syncAllGamesIfChanged(hub, stats)
                    if (updatedAny) {
                        refreshGlobalRanksQuietly(hub)
                    }
                }
        }
        viewModelScope.launch {
            val gamesBatchA = combine(
                astraRepository.progressFlow,
                prismRepository.progressFlow,
                pacNovaRepository.progressFlow,
                jungleBlastRepository.progressFlow
            ) { a, p, pac, j -> listOf(a, p, pac, j) }
            val gamesBatchB = combine(
                viperFluxRepository.progressFlow,
                orbStrikeRepository.progressFlow,
                fuse2048Repository.progressFlow,
                starVanguardRepository.progressFlow
            ) { v, o, f, s -> listOf(v, o, f, s) }
            val gamesBatchC = combine(
                skyWingRepository.progressFlow,
                rexDashRepository.progressFlow,
                gridDuelRepository.progressFlow,
                crownCheckersRepository.progressFlow,
                poolNovaRepository.progressFlow
            ) { sk, rx, gd, cc, pn -> listOf(sk, rx, gd, cc, pn) }
            combine(
                hubState,
                gamesBatchA,
                gamesBatchB,
                gamesBatchC,
                customThemes
            ) { hub, _, _, _, _ -> hub }
                .collect { hub ->
                    if (!isApplyingCloudRestore && isConnectedAccount(hub)) {
                        scheduleCloudSaveSync(hub)
                    }
                }
        }
        recordDailyActivity(triggerDialogIfNewDay = true)
    }

    fun onSplashFinished() {
        _hubScreen.value = HubScreen.HOME
        viewModelScope.launch {
            val state = hubRepository.hubStateFlow.first()
            if (!state.reminderOnboardingSeen) {
                _showReminderOnboardingDialog.value = true
            } else if (!state.leaderboardOnboardingSeen && !state.leaderboardEnabled) {
                _pseudoError.value = null
                _showAccountOnboardingDialog.value = true
            }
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
        val state = hubState.value
        if (isConnectedAccount(state)) {
            viewModelScope.launch {
                syncCloudSaveIfChanged(state, force = false)
            }
        }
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
        if (isConnectedAccount(state)) {
            viewModelScope.launch {
                syncCloudSaveIfChanged(state, force = false)
            }
        }
    }

    fun installGame(gameId: String) {
        val def = GameRegistry.byId(gameId) ?: return
        viewModelScope.launch {
            hubRepository.installGame(gameId)
            _statusBanner.value = "${def.title} ajouté à Mes jeux !"
        }
    }

    fun uninstallGame(gameId: String) {
        if (GameRegistry.isPreinstalled(gameId)) return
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
                GameRegistry.GAME_PACNOVA -> pacNovaRepository.eraseAllSavedData()
                GameRegistry.GAME_JUNGLEBLAST -> jungleBlastRepository.eraseAllSavedData()
                GameRegistry.GAME_VIPERFLUX -> viperFluxRepository.eraseAllSavedData()
                GameRegistry.GAME_ORBSTRIKE -> orbStrikeRepository.eraseAllSavedData()
                GameRegistry.GAME_FUSE2048 -> fuse2048Repository.eraseAllSavedData()
                GameRegistry.GAME_STARVANGUARD -> starVanguardRepository.eraseAllSavedData()
                GameRegistry.GAME_SKYWING -> skyWingRepository.eraseAllSavedData()
                GameRegistry.GAME_REXDASH -> rexDashRepository.eraseAllSavedData()
                GameRegistry.GAME_GRIDDUEL -> gridDuelRepository.eraseAllSavedData()
                GameRegistry.GAME_CROWNCHECKERS -> crownCheckersRepository.eraseAllSavedData()
                GameRegistry.GAME_POOLNOVA -> poolNovaRepository.eraseAllSavedData()
            }
            _statusBanner.value = "Sauvegarde de ${def.title} effacée."
        }
    }

    fun reorderGames(orderedIds: List<String>) {
        viewModelScope.launch {
            hubRepository.setGameOrder(orderedIds)
        }
    }

    fun lightHapticTick() {
        hapticHelper.lightTap()
    }

    fun recordDailyActivity(triggerDialogIfNewDay: Boolean = false) {
        viewModelScope.launch {
            val isNewDay = hubRepository.recordDailyActivity()
            val reminderSeen = hubRepository.hubStateFlow.first().reminderOnboardingSeen
            if (triggerDialogIfNewDay && isNewDay && reminderSeen) {
                _showStreakWelcomeDialog.value = true
            }
        }
    }

    fun acceptReminderOnboarding() {
        _showReminderOnboardingDialog.value = false
        viewModelScope.launch {
            hubRepository.setStreakReminderEnabled(true)
            val state = hubRepository.hubStateFlow.first()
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
        viewModelScope.launch {
            val state = hubRepository.hubStateFlow.first()
            if (!state.leaderboardOnboardingSeen && !state.leaderboardEnabled) {
                _pseudoError.value = null
                _showAccountOnboardingDialog.value = true
            }
        }
    }

    fun chooseGuestOnboarding() {
        _showAccountOnboardingDialog.value = false
        _pseudoError.value = null
        _showAuthSupportContact.value = false
        viewModelScope.launch {
            hubRepository.markLeaderboardOnboardingSeen()
        }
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

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { hubRepository.setKeepScreenOn(enabled) }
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

    fun exportBackupToUri(destUri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = HubBackupManager.exportFullBackupJson(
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

    @Suppress("UNUSED_PARAMETER")
    fun openLeaderboard(initialGameId: String? = null) {
        _pseudoError.value = null
        _showAuthSupportContact.value = false
        _showLeaderboardOverlay.value = true
        loadCurrentLeaderboard(forceRefresh = true)
    }

    fun closeLeaderboard() {
        _showLeaderboardOverlay.value = false
        _pseudoError.value = null
        _showAuthSupportContact.value = false
    }

    fun selectLeaderboardMode(mode: LeaderboardMode) {
        _leaderboardSelectedMode.value = mode
        loadCurrentLeaderboard(forceRefresh = false)
    }

    fun clearPseudoError() {
        _pseudoError.value = null
        _showAuthSupportContact.value = false
    }

    fun refreshLeaderboard() {
        viewModelScope.launch {
            val hub = hubState.value
            if (isConnectedAccount(hub)) {
                _isSyncingLeaderboard.value = true
                syncAllGamesIfChanged(hub, gameStats.value, force = true)
                syncCloudSaveIfChanged(hub, force = false)
                _isSyncingLeaderboard.value = false
            }
            loadCurrentLeaderboard(forceRefresh = true)
        }
    }

    fun registerAccount(rawPseudo: String, rawPassword: String, onSuccess: () -> Unit = {}) {
        val cleaned = LeaderboardValidator.sanitizePseudo(rawPseudo)
        if (!validateAuthInputs(cleaned, rawPassword)) return
        if (_isSavingPseudo.value) return

        viewModelScope.launch {
            _isSavingPseudo.value = true
            _pseudoError.value = null
            _showAuthSupportContact.value = false
            val newPlayerId = UUID.randomUUID().toString()
            val result = LeaderboardClient.registerAccount(
                context = appContext,
                baseUrl = BuildConfig.LEADERBOARD_URL,
                secret = BuildConfig.LEADERBOARD_SECRET,
                playerId = newPlayerId,
                pseudo = cleaned,
                rawPassword = rawPassword,
                userAgent = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}"
            )
            when (result) {
                is PseudoActionResult.Success -> {
                    hubRepository.saveLeaderboardProfile(
                        enabled = true,
                        pseudo = result.pseudo,
                        playerId = newPlayerId
                    )
                    _showAccountOnboardingDialog.value = false
                    lastSyncedScores.clear()
                    lastCloudSaveHash = null
                    leaderboardCache.clear()
                    LeaderboardLocalCache.clearAll(appContext)
                    _globalRankSummary.value = GlobalRankSnapshot()
                    val updatedHub = hubRepository.hubStateFlow.first()
                    val freshStats = readFreshStats(updatedHub.bestStreakDays)
                    syncAllGamesIfChanged(updatedHub, freshStats, force = true)
                    syncCloudSaveIfChanged(updatedHub, force = true)
                    refreshGlobalRanksQuietly(updatedHub)
                    _isSavingPseudo.value = false
                    _statusBanner.value = "Compte « ${result.pseudo} » créé ! Classement & sauvegarde Cloud activés."
                    onSuccess()
                    if (_showLeaderboardOverlay.value) {
                        loadCurrentLeaderboard(forceRefresh = true)
                    }
                }
                is PseudoActionResult.PseudoTaken -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
                is PseudoActionResult.InvalidPseudo -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
                is PseudoActionResult.InvalidPassword -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
                PseudoActionResult.NoInternet -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = "Connexion Internet requise pour créer un compte."
                }
                PseudoActionResult.NotConfigured -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = "Classement non configuré."
                }
                is PseudoActionResult.Error -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
            }
        }
    }

    fun loginAccount(rawPseudo: String, rawPassword: String, onSuccess: () -> Unit = {}) {
        val cleaned = LeaderboardValidator.sanitizePseudo(rawPseudo)
        if (!validateAuthInputs(cleaned, rawPassword)) return
        if (_isSavingPseudo.value) return

        viewModelScope.launch {
            _isSavingPseudo.value = true
            _pseudoError.value = null
            _showAuthSupportContact.value = false
            val result = LeaderboardClient.loginAccount(
                context = appContext,
                baseUrl = BuildConfig.LEADERBOARD_URL,
                secret = BuildConfig.LEADERBOARD_SECRET,
                pseudo = cleaned,
                rawPassword = rawPassword,
                userAgent = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}"
            )
            when (result) {
                is LoginActionResult.Success -> {
                    cloudSaveDebounceJob?.cancel()
                    isApplyingCloudRestore = true
                    var mergeSummary: BackupMergeSummary? = null
                    try {
                        if (result.saveJson.isNotBlank()) {
                            val mergeResult = HubBackupManager.mergeCloudBackupJson(
                                rawCloudJson = result.saveJson,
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
                            mergeSummary = mergeResult.getOrNull()
                        }
                        hubRepository.saveLeaderboardProfile(
                            enabled = true,
                            pseudo = result.pseudo,
                            playerId = result.playerId
                        )
                        hubRepository.markReminderOnboardingSeen()
                        hubRepository.markLeaderboardOnboardingSeen()
                    } finally {
                        isApplyingCloudRestore = false
                    }

                    lastSyncedScores.clear()
                    leaderboardCache.clear()
                    LeaderboardLocalCache.clearAll(appContext)
                    _globalRankSummary.value = GlobalRankSnapshot()
                    _showAccountOnboardingDialog.value = false

                    val updatedHub = hubRepository.hubStateFlow.first()
                    if (mergeSummary != null && !mergeSummary.mergedLocalProgress) {
                        val restoredPayload = HubBackupManager.exportCloudBackupPayload(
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
                        lastCloudSaveHash = restoredPayload.contentHash
                    } else {
                        lastCloudSaveHash = null
                    }

                    val freshStats = readFreshStats(updatedHub.bestStreakDays)
                    syncAllGamesIfChanged(updatedHub, freshStats, force = true)
                    if (mergeSummary == null || mergeSummary.mergedLocalProgress) {
                        syncCloudSaveIfChanged(updatedHub, force = true)
                    }
                    refreshGlobalRanksQuietly(updatedHub)

                    _isSavingPseudo.value = false
                    _statusBanner.value = when {
                        mergeSummary != null && mergeSummary.mergedLocalProgress ->
                            "Bon retour ${result.pseudo} ! Progression locale et Cloud fusionnées."
                        mergeSummary != null ->
                            "Bon retour ${result.pseudo} ! Progression restaurée (${mergeSummary.gamesRestored} jeux)."
                        else ->
                            "Connecté sous « ${result.pseudo} » ! Sauvegarde Cloud activée."
                    }
                    onSuccess()
                    if (_showLeaderboardOverlay.value) {
                        loadCurrentLeaderboard(forceRefresh = true)
                    }
                }
                is LoginActionResult.AccountNotFound -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                    _showAuthSupportContact.value = true
                }
                is LoginActionResult.WrongPassword -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                    _showAuthSupportContact.value = true
                }
                is LoginActionResult.AccountBanned -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                    _showAuthSupportContact.value = true
                }
                is LoginActionResult.InvalidInput -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
                LoginActionResult.NoInternet -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = "Connexion Internet requise pour se connecter."
                }
                LoginActionResult.NotConfigured -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = "Classement non configuré."
                }
                is LoginActionResult.Error -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
            }
        }
    }

    fun renamePlayerPseudo(rawPseudo: String, onSuccess: () -> Unit = {}) {
        val cleaned = LeaderboardValidator.sanitizePseudo(rawPseudo)
        if (!LeaderboardValidator.isValidPseudo(cleaned)) {
            _pseudoError.value = "Pseudo invalide (3 à 16 caractères : lettres, chiffres, espace, _, -, .)."
            return
        }
        val hub = hubState.value
        if (!hub.leaderboardEnabled || hub.playerId.isBlank()) {
            _pseudoError.value = "Connectez-vous d'abord à un compte."
            return
        }
        if (BuildConfig.LEADERBOARD_URL.isBlank() || BuildConfig.LEADERBOARD_SECRET.isBlank()) {
            _pseudoError.value = "Serveur de classement non configuré dans cette version."
            return
        }
        if (_isSavingPseudo.value) return

        viewModelScope.launch {
            _isSavingPseudo.value = true
            _pseudoError.value = null
            _showAuthSupportContact.value = false
            val result = LeaderboardClient.renamePseudo(
                context = appContext,
                baseUrl = BuildConfig.LEADERBOARD_URL,
                secret = BuildConfig.LEADERBOARD_SECRET,
                playerId = hub.playerId,
                pseudo = cleaned,
                userAgent = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}"
            )
            when (result) {
                is PseudoActionResult.Success -> {
                    hubRepository.saveLeaderboardProfile(
                        enabled = true,
                        pseudo = result.pseudo,
                        playerId = hub.playerId
                    )
                    lastSyncedScores.clear()
                    lastCloudSaveHash = null
                    leaderboardCache.clear()
                    LeaderboardLocalCache.clearAll(appContext)
                    _globalRankSummary.value = GlobalRankSnapshot()
                    val updatedHub = hubRepository.hubStateFlow.first()
                    val freshStats = readFreshStats(updatedHub.bestStreakDays)
                    syncAllGamesIfChanged(updatedHub, freshStats, force = true)
                    syncCloudSaveIfChanged(updatedHub, force = true)
                    refreshGlobalRanksQuietly(updatedHub)
                    _isSavingPseudo.value = false
                    _statusBanner.value = "Pseudo modifié en « ${result.pseudo} » !"
                    onSuccess()
                    if (_showLeaderboardOverlay.value) {
                        loadCurrentLeaderboard(forceRefresh = true)
                    }
                }
                is PseudoActionResult.PseudoTaken -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
                is PseudoActionResult.InvalidPseudo -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
                is PseudoActionResult.InvalidPassword -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
                PseudoActionResult.NoInternet -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = "Connexion Internet requise pour modifier le pseudo."
                }
                PseudoActionResult.NotConfigured -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = "Classement non configuré."
                }
                is PseudoActionResult.Error -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
            }
        }
    }

    fun changeAccountPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit = {}
    ) {
        val hub = hubState.value
        if (!hub.leaderboardEnabled || hub.playerId.isBlank()) {
            _pseudoError.value = "Connectez-vous d'abord à un compte."
            return
        }
        if (!LeaderboardValidator.isValidPassword(currentPassword)) {
            _pseudoError.value = "Saisissez votre mot de passe actuel (6 caractères minimum)."
            return
        }
        if (!LeaderboardValidator.isValidPassword(newPassword)) {
            _pseudoError.value = "Le nouveau mot de passe doit contenir entre ${LeaderboardValidator.MIN_PASSWORD_LENGTH} et ${LeaderboardValidator.MAX_PASSWORD_LENGTH} caractères."
            return
        }
        if (newPassword != confirmPassword) {
            _pseudoError.value = "La confirmation ne correspond pas au nouveau mot de passe."
            return
        }
        if (newPassword == currentPassword) {
            _pseudoError.value = "Le nouveau mot de passe doit être différent de l'actuel."
            return
        }
        if (BuildConfig.LEADERBOARD_URL.isBlank() || BuildConfig.LEADERBOARD_SECRET.isBlank()) {
            _pseudoError.value = "Serveur de classement non configuré dans cette version."
            return
        }
        if (_isSavingPseudo.value) return

        viewModelScope.launch {
            _isSavingPseudo.value = true
            _pseudoError.value = null
            _showAuthSupportContact.value = false
            val result = LeaderboardClient.changePassword(
                context = appContext,
                baseUrl = BuildConfig.LEADERBOARD_URL,
                secret = BuildConfig.LEADERBOARD_SECRET,
                playerId = hub.playerId,
                currentPassword = currentPassword,
                newPassword = newPassword,
                userAgent = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}"
            )
            when (result) {
                PasswordChangeResult.Success -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = null
                    _statusBanner.value = "Mot de passe modifié avec succès !"
                    onSuccess()
                }
                is PasswordChangeResult.WrongPassword -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                    _showAuthSupportContact.value = true
                }
                is PasswordChangeResult.InvalidPassword -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
                is PasswordChangeResult.AccountBanned -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                    _showAuthSupportContact.value = true
                }
                PasswordChangeResult.NoInternet -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = "Connexion Internet requise pour modifier le mot de passe."
                }
                PasswordChangeResult.NotConfigured -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = "Classement non configuré."
                }
                is PasswordChangeResult.Error -> {
                    _isSavingPseudo.value = false
                    _pseudoError.value = result.message
                }
            }
        }
    }

    private fun validateAuthInputs(cleanPseudo: String, rawPassword: String): Boolean {
        if (!LeaderboardValidator.isValidPseudo(cleanPseudo)) {
            _pseudoError.value = "Pseudo invalide (3 à 16 caractères : lettres, chiffres, espace, _, -, .)."
            return false
        }
        if (!LeaderboardValidator.isValidPassword(rawPassword)) {
            _pseudoError.value = "Le mot de passe doit contenir entre ${LeaderboardValidator.MIN_PASSWORD_LENGTH} et ${LeaderboardValidator.MAX_PASSWORD_LENGTH} caractères."
            return false
        }
        if (BuildConfig.LEADERBOARD_URL.isBlank() || BuildConfig.LEADERBOARD_SECRET.isBlank()) {
            _pseudoError.value = "Serveur de classement non configuré dans cette version."
            return false
        }
        return true
    }

    private suspend fun readFreshStats(bestStreakDays: Int): Map<String, GameSummaryStats> {
        val astra = astraRepository.progressFlow.first()
        val prism = prismRepository.progressFlow.first()
        val pacNova = pacNovaRepository.progressFlow.first()
        val jungle = jungleBlastRepository.progressFlow.first()
        val viper = viperFluxRepository.progressFlow.first()
        val orb = orbStrikeRepository.progressFlow.first()
        val fuse = fuse2048Repository.progressFlow.first()
        val star = starVanguardRepository.progressFlow.first()
        val sky = skyWingRepository.progressFlow.first()
        val rex = rexDashRepository.progressFlow.first()
        val grid = gridDuelRepository.progressFlow.first()
        val crown = crownCheckersRepository.progressFlow.first()
        val pool = poolNovaRepository.progressFlow.first()
        return mapOf(
            GameRegistry.GAME_ASTRASTACK to astra.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_PRISMBREAK to prism.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_PACNOVA to pacNova.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_JUNGLEBLAST to jungle.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_VIPERFLUX to viper.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_ORBSTRIKE to orb.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_FUSE2048 to fuse.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_STARVANGUARD to star.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_SKYWING to sky.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_REXDASH to rex.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_GRIDDUEL to grid.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_CROWNCHECKERS to crown.toSummaryStats(bestStreakDays),
            GameRegistry.GAME_POOLNOVA to pool.toSummaryStats(bestStreakDays)
        )
    }

    fun disableLeaderboard(deleteOnlineScores: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val hub = hubState.value
            cloudSaveDebounceJob?.cancel()
            if (deleteOnlineScores && hub.playerId.isNotBlank() &&
                BuildConfig.LEADERBOARD_URL.isNotBlank() && BuildConfig.LEADERBOARD_SECRET.isNotBlank()
            ) {
                _isSavingPseudo.value = true
                val delResult = LeaderboardClient.deletePlayerData(
                    context = appContext,
                    baseUrl = BuildConfig.LEADERBOARD_URL,
                    secret = BuildConfig.LEADERBOARD_SECRET,
                    playerId = hub.playerId,
                    userAgent = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}"
                )
                _isSavingPseudo.value = false
                if (delResult.isFailure) {
                    _statusBanner.value = "Impossible de supprimer les données en ligne (vérifiez Internet)."
                    return@launch
                }
                hubRepository.disableLeaderboardProfile(clearPlayerId = true)
                _statusBanner.value = "Compte et sauvegarde Cloud supprimés. Mode 100% hors-ligne réactivé."
            } else {
                hubRepository.disableLeaderboardProfile(clearPlayerId = false)
                _statusBanner.value = "Mode 100% hors-ligne réactivé."
            }
            lastSyncedScores.clear()
            lastCloudSaveHash = null
            leaderboardCache.clear()
            LeaderboardLocalCache.clearAll(appContext)
            _globalRankSummary.value = GlobalRankSnapshot()
            onDone()
            loadCurrentLeaderboard(forceRefresh = true)
        }
    }

    private fun loadCurrentLeaderboard(forceRefresh: Boolean) {
        val gameId = LeaderboardClient.GLOBAL_GAME_ID
        val mode = _leaderboardSelectedMode.value
        val cacheKey = gameId to mode
        val cached = leaderboardCache[cacheKey]
            ?: LeaderboardLocalCache.load(appContext, gameId, mode)?.also {
                leaderboardCache[cacheKey] = it
            }

        _leaderboardRefreshNotice.value = null
        if (cached != null) {
            _leaderboardLoadState.value = LeaderboardLoadState.Loaded(cached)
            if (!forceRefresh && (System.currentTimeMillis() - cached.fetchedAtMs) < 20_000L) {
                _isRefreshingLeaderboard.value = false
                return
            }
        } else {
            _leaderboardLoadState.value = LeaderboardLoadState.Loading
        }

        leaderboardFetchJob?.cancel()
        leaderboardFetchJob = viewModelScope.launch {
            _isRefreshingLeaderboard.value = true
            try {
                val hub = hubState.value
                val result = LeaderboardClient.fetchLeaderboard(
                    context = appContext,
                    baseUrl = BuildConfig.LEADERBOARD_URL,
                    gameId = gameId,
                    mode = mode,
                    playerId = if (hub.leaderboardEnabled) hub.playerId else "",
                    limit = 50,
                    userAgent = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}"
                )
                when (result) {
                    is LeaderboardLoadState.Loaded -> {
                        leaderboardCache[cacheKey] = result.data
                        LeaderboardLocalCache.save(appContext, result.data)
                        updateGlobalRankFromData(result.data)
                        _leaderboardLoadState.value = result
                        _leaderboardRefreshNotice.value = null
                    }
                    LeaderboardLoadState.NoInternet -> {
                        if (cached != null) {
                            _leaderboardLoadState.value = LeaderboardLoadState.Loaded(cached)
                            _leaderboardRefreshNotice.value = "Hors-ligne • dernier classement enregistré"
                        } else {
                            _leaderboardLoadState.value = result
                        }
                    }
                    is LeaderboardLoadState.Error -> {
                        if (cached != null) {
                            _leaderboardLoadState.value = LeaderboardLoadState.Loaded(cached)
                            _leaderboardRefreshNotice.value = "Actualisation impossible • dernier classement affiché"
                        } else {
                            _leaderboardLoadState.value = result
                        }
                    }
                    LeaderboardLoadState.NotConfigured,
                    LeaderboardLoadState.Idle,
                    LeaderboardLoadState.Loading -> {
                        _leaderboardLoadState.value = result
                    }
                }
            } finally {
                _isRefreshingLeaderboard.value = false
            }
        }
    }

    private fun updateGlobalRankFromData(data: LeaderboardBoardData) {
        if (data.gameId != LeaderboardClient.GLOBAL_GAME_ID) return
        val cur = _globalRankSummary.value
        _globalRankSummary.value = when (data.mode) {
            LeaderboardMode.CAMPAIGN -> cur.copy(
                campaignRank = data.myEntry?.rank,
                campaignTotal = data.totalPlayers
            )
            LeaderboardMode.ENDLESS -> cur.copy(
                endlessRank = data.myEntry?.rank,
                endlessTotal = data.totalPlayers
            )
        }
    }

    private fun refreshGlobalRanksQuietly(hub: HubState) {
        if (!isConnectedAccount(hub)) return
        viewModelScope.launch {
            for (mode in listOf(LeaderboardMode.CAMPAIGN, LeaderboardMode.ENDLESS)) {
                val res = LeaderboardClient.fetchLeaderboard(
                    context = appContext,
                    baseUrl = BuildConfig.LEADERBOARD_URL,
                    gameId = LeaderboardClient.GLOBAL_GAME_ID,
                    mode = mode,
                    playerId = hub.playerId,
                    limit = 50,
                    userAgent = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}"
                )
                if (res is LeaderboardLoadState.Loaded) {
                    val key = LeaderboardClient.GLOBAL_GAME_ID to mode
                    leaderboardCache[key] = res.data
                    LeaderboardLocalCache.save(appContext, res.data)
                    updateGlobalRankFromData(res.data)
                }
            }
        }
    }

    private suspend fun syncAllGamesIfChanged(
        hub: HubState,
        statsMap: Map<String, GameSummaryStats>,
        force: Boolean = false
    ): Boolean {
        if (BuildConfig.LEADERBOARD_URL.isBlank() || BuildConfig.LEADERBOARD_SECRET.isBlank()) return false
        var anySynced = false
        val ua = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}"
        for (game in GameRegistry.allGames) {
            val s = statsMap[game.id] ?: continue

            if (s.totalStars > 0 || s.campaignScoreSum > 0) {
                val key = game.id to LeaderboardMode.CAMPAIGN
                val sig = "${hub.playerPseudo}:${s.totalStars}:${s.campaignScoreSum}:${s.unlockedBadges}:${s.highestUnlockedLevel}"
                if (force || lastSyncedScores[key] != sig) {
                    val res = LeaderboardClient.submitScore(
                        context = appContext,
                        baseUrl = BuildConfig.LEADERBOARD_URL,
                        secret = BuildConfig.LEADERBOARD_SECRET,
                        playerId = hub.playerId,
                        pseudo = hub.playerPseudo,
                        gameId = game.id,
                        mode = LeaderboardMode.CAMPAIGN,
                        primaryScore = s.totalStars,
                        secondaryScore = s.campaignScoreSum,
                        badges = s.unlockedBadges,
                        highestLevel = s.highestUnlockedLevel,
                        appVersion = BuildConfig.VERSION_NAME,
                        userAgent = ua
                    )
                    if (res.isSuccess) {
                        lastSyncedScores[key] = sig
                        anySynced = true
                    }
                }
            }

            if (s.endlessHighScore > 0) {
                val key = game.id to LeaderboardMode.ENDLESS
                val sig = "${hub.playerPseudo}:${s.endlessHighScore}:${s.endlessBestWave}:${s.unlockedBadges}"
                if (force || lastSyncedScores[key] != sig) {
                    val res = LeaderboardClient.submitScore(
                        context = appContext,
                        baseUrl = BuildConfig.LEADERBOARD_URL,
                        secret = BuildConfig.LEADERBOARD_SECRET,
                        playerId = hub.playerId,
                        pseudo = hub.playerPseudo,
                        gameId = game.id,
                        mode = LeaderboardMode.ENDLESS,
                        primaryScore = s.endlessHighScore,
                        secondaryScore = s.endlessBestWave,
                        badges = s.unlockedBadges,
                        highestLevel = s.highestUnlockedLevel,
                        appVersion = BuildConfig.VERSION_NAME,
                        userAgent = ua
                    )
                    if (res.isSuccess) {
                        lastSyncedScores[key] = sig
                        anySynced = true
                    }
                }
            }
        }
        return anySynced
    }

    private fun isConnectedAccount(hub: HubState): Boolean =
        hub.leaderboardEnabled &&
            hub.playerPseudo.isNotBlank() &&
            hub.playerId.isNotBlank() &&
            BuildConfig.LEADERBOARD_URL.isNotBlank() &&
            BuildConfig.LEADERBOARD_SECRET.isNotBlank()

    private fun scheduleCloudSaveSync(hub: HubState) {
        cloudSaveDebounceJob?.cancel()
        cloudSaveDebounceJob = viewModelScope.launch {
            delay(3_000L)
            syncCloudSaveIfChanged(hub, force = false)
        }
    }

    private suspend fun syncCloudSaveIfChanged(hub: HubState, force: Boolean) {
        if (!isConnectedAccount(hub) || isApplyingCloudRestore) return
        cloudSaveMutex.withLock {
            val freshHub = hubRepository.hubStateFlow.first()
            if (!isConnectedAccount(freshHub) || isApplyingCloudRestore) return
            val payload = HubBackupManager.exportCloudBackupPayload(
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
            if (!force && lastCloudSaveHash == payload.contentHash) return
            val res = LeaderboardClient.uploadCloudSave(
                context = appContext,
                baseUrl = BuildConfig.LEADERBOARD_URL,
                secret = BuildConfig.LEADERBOARD_SECRET,
                playerId = freshHub.playerId,
                pseudo = freshHub.playerPseudo,
                saveJson = payload.compactJson,
                userAgent = "EkHoGaming-Android/${BuildConfig.VERSION_NAME}"
            )
            if (res.isSuccess) {
                lastCloudSaveHash = payload.contentHash
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cloudSaveDebounceJob?.cancel()
        musicPackDownloadJob?.cancel()
        musicEngine.release()
    }
}
