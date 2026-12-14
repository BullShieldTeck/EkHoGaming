package re.ekho.gaming.viperflux

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import re.ekho.gaming.core.data.CustomThemeSpec
import re.ekho.gaming.core.hub.HubGameBridge
import re.ekho.gaming.core.ui.components.UnlockCelebration
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.viperflux.data.BadgeCatalog
import re.ekho.gaming.viperflux.data.ViperFluxProgress
import re.ekho.gaming.viperflux.data.ViperFluxRepository
import re.ekho.gaming.viperflux.engine.Direction
import re.ekho.gaming.viperflux.engine.GameEngine
import re.ekho.gaming.viperflux.engine.GameRenderSnapshot
import re.ekho.gaming.viperflux.engine.GameSoundEvent
import re.ekho.gaming.viperflux.engine.GameStatus

enum class ViperFluxScreen {
    HOME,
    LEVEL_SELECT,
    GAME,
    THEMES,
    THEME_EDITOR,
    STATS_BADGES,
    SETTINGS,
    ABOUT
}

class ViperFluxSessionController(
    context: Context,
    private val scope: CoroutineScope,
    private val repository: ViperFluxRepository,
    val bridge: HubGameBridge
) {
    private val appContext = context.applicationContext

    val progress: StateFlow<ViperFluxProgress> = repository.progressFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = ViperFluxProgress()
    )

    val activeTheme: StateFlow<GameTheme> = combine(
        progress,
        bridge.customThemes
    ) { prog, customSpecs ->
        resolveTheme(prog.selectedThemeId, customSpecs)
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = GameThemes.SolarTempest
    )

    private val _currentScreen = MutableStateFlow(ViperFluxScreen.HOME)
    val currentScreen: StateFlow<ViperFluxScreen> = _currentScreen.asStateFlow()

    private val _editingCustomTheme = MutableStateFlow<CustomThemeSpec?>(null)
    val editingCustomTheme: StateFlow<CustomThemeSpec?> = _editingCustomTheme.asStateFlow()

    private val _themeBanner = MutableStateFlow<String?>(null)
    val themeBanner: StateFlow<String?> = _themeBanner.asStateFlow()

    private val _pendingCelebration = MutableStateFlow<UnlockCelebration?>(null)
    val pendingCelebration: StateFlow<UnlockCelebration?> = _pendingCelebration.asStateFlow()

    private val _showTutorialDialog = MutableStateFlow(false)
    val showTutorialDialog: StateFlow<Boolean> = _showTutorialDialog.asStateFlow()

    private val _currentArenaBackground = MutableStateFlow<ImageBitmap?>(null)
    val currentArenaBackground: StateFlow<ImageBitmap?> = _currentArenaBackground.asStateFlow()

    private var lastLoadedBgKey: String? = null
    private var lastActiveLevel = 1
    private var lastRunWasEndless = false
    private var lastObservedEndlessWave = 1
    private var currentScreenJob: Job? = null
    private val statsFlushMutex = Mutex()
    private val celebratedBadgeIds = mutableSetOf<String>()
    private val celebratedThemeIds = mutableSetOf<String>()

    private val gameEngine: GameEngine = GameEngine(
        onSoundEvent = { event -> handleGameSound(event) },
        onHapticLight = { bridge.hapticHelper.lightTap() },
        onHapticMedium = { bridge.hapticHelper.mediumImpact() },
        onHapticHeavy = { bridge.hapticHelper.heavyExplosion() },
        onLevelVictory = { level, stars, score, cores, portals, maxLength, maxCombo, powerUps, isBoss ->
            scope.launch {
                statsFlushMutex.withLock {
                    val before = repository.progressFlow.first()
                    val streakBest = bridge.sharedAudio.value.bestStreakDays
                    gameEngine.drainIncrementalStats()
                    repository.recordCampaignVictory(
                        levelNumber = level,
                        starsEarned = stars,
                        score = score,
                        coresAbsorbed = cores,
                        portalsUsed = portals,
                        maxLength = maxLength,
                        maxCombo = maxCombo,
                        powerUpsCollected = powerUps,
                        isBoss = isBoss
                    )
                    val after = repository.progressFlow.first()
                    bridge.onRecordDailyActivity()
                    evaluateAndShowCelebration(before, after, streakBest)
                }
            }
        },
        onEndlessGameOver = { score, wave, cores, portals, maxLength, maxCombo, powerUps ->
            scope.launch {
                statsFlushMutex.withLock {
                    val before = repository.progressFlow.first()
                    val streakBest = bridge.sharedAudio.value.bestStreakDays
                    gameEngine.drainIncrementalStats()
                    repository.recordEndlessRun(
                        score = score,
                        wave = wave,
                        coresAbsorbed = cores,
                        portalsUsed = portals,
                        maxLength = maxLength,
                        maxCombo = maxCombo,
                        powerUpsCollected = powerUps
                    )
                    val after = repository.progressFlow.first()
                    bridge.onRecordDailyActivity()
                    evaluateAndShowCelebration(before, after, streakBest)
                }
            }
        },
        onEndlessWaveCleared = { _, _, _ ->
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
        }
    )

    private val _snapshot = MutableStateFlow(gameEngine.snapshot())
    val snapshot: StateFlow<GameRenderSnapshot> = _snapshot.asStateFlow()

    init {
        currentScreenJob = scope.launch {
            launch {
                combine(activeTheme, progress) { theme, prog -> Pair(theme, prog) }
                    .collect { (theme, prog) ->
                        gameEngine.updateTheme(theme)
                        bridge.soundEngine.activeTimbre = prog.soundPackOverride ?: theme.soundTimbre
                        if (_currentScreen.value == ViperFluxScreen.GAME) {
                            _snapshot.value = gameEngine.snapshot()
                        }
                    }
            }
            launch {
                val persisted = repository.progressFlow.first()
                if (!persisted.tutorialSeen && _currentScreen.value == ViperFluxScreen.HOME) {
                    _showTutorialDialog.value = true
                }
            }
        }
    }

    private fun resolveTheme(selectedId: String, customSpecs: List<CustomThemeSpec>): GameTheme {
        val rawTheme = if (selectedId.startsWith("custom_")) {
            customSpecs.firstOrNull { it.id == selectedId }?.toGameTheme() ?: GameThemes.SolarTempest
        } else {
            GameThemes.byId(selectedId)
        }
        val uiNightMode = appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isDark = uiNightMode == Configuration.UI_MODE_NIGHT_YES
        return GameThemes.resolveForContext(rawTheme, appContext, isDark)
    }

    private fun handleGameSound(event: GameSoundEvent) {
        val sfx = bridge.soundEngine
        when (event) {
            is GameSoundEvent.CoreAbsorbed -> sfx.playBrickHit(event.combo, destroyed = true)
            GameSoundEvent.PortalWarp -> sfx.playPieceRotate()
            is GameSoundEvent.PowerUpTriggered -> sfx.playPowerUp(event.isMalus)
            GameSoundEvent.ShieldSaved -> sfx.playShieldDeflect()
            GameSoundEvent.BossHit -> sfx.playBossAttack()
            GameSoundEvent.BossDefeated -> sfx.playExplosion()
            GameSoundEvent.WaveCleared -> sfx.playVictory()
            GameSoundEvent.Crash -> sfx.playLifeLost()
            GameSoundEvent.Victory -> sfx.playVictory()
        }
    }

    private fun refreshArenaBackground() {
        val selectedId = progress.value.selectedThemeId
        if (!selectedId.startsWith("custom_")) {
            _currentArenaBackground.value = null
            lastLoadedBgKey = null
            return
        }
        val spec = bridge.customThemeStore.getById(selectedId)
        if (spec == null) {
            _currentArenaBackground.value = null
            lastLoadedBgKey = null
            return
        }
        scope.launch {
            val loaded = bridge.customThemeStore.loadRandomBackgroundBitmap(spec, lastLoadedBgKey)
            lastLoadedBgKey = loaded?.first
            _currentArenaBackground.value = loaded?.second
        }
    }

    private fun evaluateAndShowCelebration(
        before: ViperFluxProgress,
        after: ViperFluxProgress,
        bestStreak: Int
    ) {
        val newThemes = if (after.totalStars > before.totalStars) {
            GameThemes.all.filter { theme ->
                theme.id != GameThemes.SolarTempest.id &&
                    theme.requiredStars in (before.totalStars + 1)..after.totalStars &&
                    theme.id !in celebratedThemeIds
            }
        } else {
            emptyList()
        }
        val beforeBadges = BadgeCatalog.unlockedIds(before, bestStreak)
        val afterBadges = BadgeCatalog.unlockedIds(after, bestStreak)
        val newBadgeIds = (afterBadges - beforeBadges) - celebratedBadgeIds
        val newBadges = BadgeCatalog.all.filter { it.id in newBadgeIds }.map { it.toBadgeInfo() }

        if (newThemes.isNotEmpty() || newBadges.isNotEmpty()) {
            newThemes.forEach { celebratedThemeIds.add(it.id) }
            newBadgeIds.forEach { celebratedBadgeIds.add(it) }
            val existing = _pendingCelebration.value
            val mergedThemes = ((existing?.newThemes.orEmpty()) + newThemes).distinctBy { it.id }
            val mergedBadges = ((existing?.newBadges.orEmpty()) + newBadges).distinctBy { it.id }
            _pendingCelebration.value = UnlockCelebration(newThemes = mergedThemes, newBadges = mergedBadges)
            bridge.soundEngine.playVictory()
            bridge.hapticHelper.mediumImpact()
        }
    }

    fun dismissCelebration() {
        _pendingCelebration.value = null
    }

    fun activateCelebratedTheme(themeId: String) {
        selectTheme(themeId)
        _pendingCelebration.value = null
    }

    fun openTutorial() {
        _showTutorialDialog.value = true
    }

    fun dismissTutorial() {
        _showTutorialDialog.value = false
        repository.markTutorialSeenAsync()
    }

    fun navigateTo(screen: ViperFluxScreen) {
        if (_currentScreen.value == ViperFluxScreen.GAME && screen != ViperFluxScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
            gameEngine.pause()
            bridge.onSetInActiveGame(false)
        } else if (screen == ViperFluxScreen.GAME) {
            bridge.onSetInActiveGame(true)
        }
        _currentScreen.value = screen
    }

    fun startCampaignLevel(levelNumber: Int) {
        lastActiveLevel = levelNumber.coerceIn(1, 120)
        lastRunWasEndless = false
        val bestForLevel = progress.value.levelBestScores[lastActiveLevel] ?: 0
        refreshArenaBackground()
        gameEngine.startCampaignLevel(lastActiveLevel, bestForLevel)
        _snapshot.value = gameEngine.snapshot()
        bridge.onRecordDailyActivity()
        bridge.onSetInActiveGame(true)
        _currentScreen.value = ViperFluxScreen.GAME
    }

    fun startEndlessMode(forceFresh: Boolean = false) {
        lastRunWasEndless = true
        refreshArenaBackground()
        val savedJson = if (!forceFresh) progress.value.savedEndlessRunJson else ""
        val resumed = savedJson.isNotBlank() &&
            gameEngine.restoreEndlessRunJson(savedJson, progress.value.endlessHighScore)
        if (!resumed) {
            if (forceFresh || savedJson.isNotBlank()) {
                repository.saveEndlessRunStateAsync(null)
            }
            gameEngine.startEndlessRun(progress.value.endlessHighScore)
        }
        _snapshot.value = gameEngine.snapshot()
        lastObservedEndlessWave = _snapshot.value.endlessWave
        bridge.onRecordDailyActivity()
        bridge.onSetInActiveGame(true)
        _currentScreen.value = ViperFluxScreen.GAME
    }

    fun stepSimulation(dt: Float) {
        gameEngine.step(dt)
        val snap = gameEngine.snapshot()
        _snapshot.value = snap
        if (lastRunWasEndless && snap.isEndlessMode && snap.endlessWave != lastObservedEndlessWave) {
            lastObservedEndlessWave = snap.endlessWave
            persistEndlessRunIfNeeded()
        }
    }

    fun steer(dir: Direction) {
        gameEngine.setDirection(dir)
        _snapshot.value = gameEngine.snapshot()
    }

    fun advanceEndlessWave(): Boolean {
        val ok = gameEngine.advanceEndlessWave()
        if (ok) {
            val snap = gameEngine.snapshot()
            _snapshot.value = snap
            lastObservedEndlessWave = snap.endlessWave
            persistEndlessRunIfNeeded()
        }
        return ok
    }

    fun pauseGame() {
        gameEngine.pause()
        _snapshot.value = gameEngine.snapshot()
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
    }

    fun resumeGame() {
        gameEngine.resume()
        _snapshot.value = gameEngine.snapshot()
    }

    fun restartCurrentLevel() {
        flushLiveStats(countGamePlayed = false)
        if (lastRunWasEndless) startEndlessMode(forceFresh = true) else startCampaignLevel(lastActiveLevel)
    }

    fun nextLevel() {
        flushLiveStats(countGamePlayed = false)
        if (!lastRunWasEndless && lastActiveLevel < 120) {
            startCampaignLevel(lastActiveLevel + 1)
        } else if (!lastRunWasEndless && lastActiveLevel >= 120) {
            gameEngine.markCampaignComplete()
            _snapshot.value = gameEngine.snapshot()
        }
    }

    fun quitGameToMenu() {
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        gameEngine.pause()
        bridge.onSetInActiveGame(false)
        _currentScreen.value = if (lastRunWasEndless) ViperFluxScreen.HOME else ViperFluxScreen.LEVEL_SELECT
    }

    fun quitGameToHome() {
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        gameEngine.pause()
        bridge.onSetInActiveGame(false)
        _currentScreen.value = ViperFluxScreen.HOME
    }

    fun flushLiveStats(countGamePlayed: Boolean = false) {
        val delta = gameEngine.drainIncrementalStats()
        val snap = gameEngine.snapshot()
        val isEndless = snap.isEndlessMode
        if (delta.cores <= 0 &&
            delta.portals <= 0 &&
            delta.powerUps <= 0 &&
            delta.bossesDefeated <= 0 &&
            delta.maxLength <= 0 &&
            delta.maxCombo <= 0 &&
            !isEndless &&
            !countGamePlayed
        ) return

        scope.launch {
            statsFlushMutex.withLock {
                val before = repository.progressFlow.first()
                val bestStreak = bridge.sharedAudio.value.bestStreakDays
                repository.recordIncrementalStats(
                    coresDelta = delta.cores,
                    portalsDelta = delta.portals,
                    powerUpsDelta = delta.powerUps,
                    bossesDefeatedDelta = delta.bossesDefeated,
                    maxLength = delta.maxLength,
                    maxCombo = delta.maxCombo,
                    isEndless = isEndless,
                    endlessScore = snap.score,
                    endlessWave = snap.endlessWave,
                    countAsGamePlayed = countGamePlayed
                )
                val after = repository.progressFlow.first()
                evaluateAndShowCelebration(before, after, bestStreak)
            }
        }
    }

    fun selectTheme(themeId: String) {
        val unlocked = progress.value.isThemeUnlocked(themeId, bridge.sharedAudio.value.unlockAllThemes)
        if (!unlocked) return
        scope.launch { repository.selectTheme(themeId) }
    }

    fun openNewThemeEditor() {
        _editingCustomTheme.value = null
        navigateTo(ViperFluxScreen.THEME_EDITOR)
    }

    fun openEditThemeEditor(themeId: String) {
        _editingCustomTheme.value = bridge.customThemeStore.getById(themeId)
        navigateTo(ViperFluxScreen.THEME_EDITOR)
    }

    fun saveCustomTheme(spec: CustomThemeSpec) {
        scope.launch {
            val isNew = bridge.customThemeStore.getById(spec.id) == null
            val before = repository.progressFlow.first()
            val bestStreak = bridge.sharedAudio.value.bestStreakDays
            bridge.customThemeStore.saveTheme(spec)
            if (isNew) repository.recordCustomThemeCreated()
            repository.selectTheme(spec.id)
            val after = repository.progressFlow.first()
            evaluateAndShowCelebration(before, after, bestStreak)
            _themeBanner.value = "Thème « ${spec.name} » enregistré et activé !"
            _editingCustomTheme.value = null
            _currentScreen.value = ViperFluxScreen.THEMES
        }
    }

    fun deleteCustomThemeById(themeId: String) {
        scope.launch {
            bridge.customThemeStore.deleteTheme(themeId)
            if (progress.value.selectedThemeId == themeId) {
                repository.selectTheme(GameThemes.SolarTempest.id)
            }
            _themeBanner.value = "Thème personnalisé supprimé."
            if (_currentScreen.value == ViperFluxScreen.THEME_EDITOR) {
                _editingCustomTheme.value = null
                _currentScreen.value = ViperFluxScreen.THEMES
            }
        }
    }

    fun exportCustomTheme(spec: CustomThemeSpec, destUri: Uri) {
        scope.launch {
            val ok = bridge.customThemeStore.exportThemeToUri(spec, destUri)
            _themeBanner.value = if (ok) "Thème « ${spec.name} » exporté avec succès." else "Échec de l'export du thème."
        }
    }

    fun importCustomTheme(srcUri: Uri) {
        scope.launch {
            val imported = bridge.customThemeStore.importThemeFromUri(srcUri)
            if (imported != null) {
                val before = repository.progressFlow.first()
                val bestStreak = bridge.sharedAudio.value.bestStreakDays
                repository.recordCustomThemeCreated()
                repository.selectTheme(imported.id)
                val after = repository.progressFlow.first()
                evaluateAndShowCelebration(before, after, bestStreak)
                _themeBanner.value = "Thème « ${imported.name} » importé et activé !"
            } else {
                _themeBanner.value = "Fichier de thème invalide ou illisible."
            }
        }
    }

    fun dismissThemeBanner() {
        _themeBanner.value = null
    }

    fun previewSoundTimbre(timbre: SoundTimbre) {
        val wasEnabled = bridge.soundEngine.enabled
        bridge.soundEngine.enabled = true
        bridge.soundEngine.activeTimbre = timbre
        bridge.soundEngine.playBrickHit(combo = 5, destroyed = true)
        scope.launch {
            withContext(Dispatchers.Default) { kotlinx.coroutines.delay(220) }
            bridge.soundEngine.enabled = wasEnabled
            bridge.soundEngine.activeTimbre = progress.value.soundPackOverride ?: activeTheme.value.soundTimbre
        }
    }

    fun setSoundPackOverride(timbre: SoundTimbre?) {
        bridge.soundEngine.activeTimbre = timbre ?: activeTheme.value.soundTimbre
        scope.launch { repository.setSoundPackOverride(timbre) }
    }

    fun setTouchSensitivity(value: Float) {
        scope.launch { repository.setTouchSensitivity(value.coerceIn(0.6f, 1.8f)) }
    }

    fun resetProgress() {
        scope.launch {
            repository.resetProgressKeepSettings()
            _themeBanner.value = "Progression ViperFlux réinitialisée."
        }
    }

    private fun persistEndlessRunIfNeeded() {
        if (!lastRunWasEndless) return
        val json = gameEngine.exportEndlessRunJson()
        if (json != null) {
            repository.saveEndlessRunStateAsync(json)
        } else if (gameEngine.snapshot().status == GameStatus.GAME_OVER) {
            repository.saveEndlessRunStateAsync(null)
        }
    }

    fun onAppStop() {
        if (_currentScreen.value == ViperFluxScreen.GAME) {
            pauseGame()
        } else {
            persistEndlessRunIfNeeded()
        }
    }

    fun dispose() {
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        bridge.onSetInActiveGame(false)
        currentScreenJob?.cancel()
    }
}
