package re.ekho.gaming.astrastack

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
import kotlinx.coroutines.withContext
import re.ekho.gaming.astrastack.data.AstraStackProgress
import re.ekho.gaming.astrastack.data.AstraStackRepository
import re.ekho.gaming.astrastack.data.BadgeCatalog
import re.ekho.gaming.astrastack.engine.GameEngine
import re.ekho.gaming.astrastack.engine.GameRenderSnapshot
import re.ekho.gaming.astrastack.engine.GameSoundEvent
import re.ekho.gaming.astrastack.engine.GameStatus
import re.ekho.gaming.core.audio.TiltController
import re.ekho.gaming.core.data.ControlMode
import re.ekho.gaming.core.data.CustomThemeSpec
import re.ekho.gaming.core.hub.HubGameBridge
import re.ekho.gaming.core.ui.components.UnlockCelebration
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre

enum class AstraScreen {
    HOME,
    LEVEL_SELECT,
    GAME,
    THEMES,
    THEME_EDITOR,
    STATS_BADGES,
    SETTINGS,
    ABOUT
}

class AstraStackSessionController(
    context: Context,
    private val scope: CoroutineScope,
    private val repository: AstraStackRepository,
    val bridge: HubGameBridge
) {
    private val appContext = context.applicationContext

    val progress: StateFlow<AstraStackProgress> = repository.progressFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = AstraStackProgress()
    )

    val activeTheme: StateFlow<GameTheme> = combine(
        progress,
        bridge.customThemes
    ) { prog, customSpecs ->
        resolveTheme(prog.selectedThemeId, customSpecs)
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = GameThemes.NeonCyber
    )

    private val _currentScreen = MutableStateFlow(AstraScreen.HOME)
    val currentScreen: StateFlow<AstraScreen> = _currentScreen.asStateFlow()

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
    private var softDropActive = false
    private var currentScreenJob: Job? = null

    private val tiltController = TiltController(appContext) { normalizedX ->
        gameEngine.setTiltInput(normalizedX * progress.value.tiltSensitivity)
    }

    val isTiltAvailable: Boolean get() = tiltController.isAvailable

    private val gameEngine = GameEngine(
        onSoundEvent = { event -> handleGameSound(event) },
        onHapticLight = { bridge.hapticHelper.lightTap() },
        onHapticMedium = { bridge.hapticHelper.mediumImpact() },
        onHapticHeavy = { bridge.hapticHelper.heavyExplosion() },
        onLevelVictory = { level, stars, score, linesCleared, quadsCleared, maxCombo, powerUps, isBoss ->
            scope.launch {
                val before = repository.progressFlow.first()
                val streakBest = bridge.sharedAudio.value.bestStreakDays
                repository.recordCampaignVictory(
                    levelNumber = level,
                    starsEarned = stars,
                    score = score,
                    linesCleared = linesCleared,
                    quadsCleared = quadsCleared,
                    maxCombo = maxCombo,
                    powerUpsCollected = powerUps,
                    isBoss = isBoss
                )
                val after = repository.progressFlow.first()
                bridge.onRecordDailyActivity()
                evaluateAndShowCelebration(before, after, streakBest)
            }
        },
        onEndlessGameOver = { score, wave, linesCleared, quadsCleared, maxCombo, powerUps ->
            scope.launch {
                val before = repository.progressFlow.first()
                val streakBest = bridge.sharedAudio.value.bestStreakDays
                repository.recordEndlessRun(
                    score = score,
                    wave = wave,
                    linesCleared = linesCleared,
                    quadsCleared = quadsCleared,
                    maxCombo = maxCombo,
                    powerUpsCollected = powerUps
                )
                val after = repository.progressFlow.first()
                bridge.onRecordDailyActivity()
                evaluateAndShowCelebration(before, after, streakBest)
            }
        }
    )

    private val _snapshot = MutableStateFlow(gameEngine.snapshot())
    val snapshot: StateFlow<GameRenderSnapshot> = _snapshot.asStateFlow()

    init {
        currentScreenJob = scope.launch {
            launch {
                combine(activeTheme, progress) { theme, prog ->
                    Pair(theme, prog)
                }.collect { (theme, prog) ->
                    gameEngine.updateTheme(theme)
                    bridge.soundEngine.activeTimbre = prog.soundPackOverride ?: theme.soundTimbre
                }
            }
            launch {
                val persisted = repository.progressFlow.first()
                if (!persisted.tutorialSeen && _currentScreen.value == AstraScreen.HOME) {
                    _showTutorialDialog.value = true
                }
                repository.progressFlow.collect {
                    syncTiltRegistration()
                }
            }
        }
    }

    private fun resolveTheme(selectedId: String, customSpecs: List<CustomThemeSpec>): GameTheme {
        val rawTheme = if (selectedId.startsWith("custom_")) {
            customSpecs.firstOrNull { it.id == selectedId }?.toGameTheme() ?: GameThemes.NeonCyber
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
            GameSoundEvent.PieceMove -> sfx.playPieceMove()
            GameSoundEvent.PieceRotate -> sfx.playPieceRotate()
            GameSoundEvent.PieceLock -> sfx.playPieceLock()
            GameSoundEvent.HardDrop -> sfx.playHardDrop()
            is GameSoundEvent.LineClear -> sfx.playLineClear(event.lines, event.combo)
            GameSoundEvent.ArmorClang -> sfx.playArmorClang()
            GameSoundEvent.Explosion -> sfx.playExplosion()
            is GameSoundEvent.PowerUpTriggered -> sfx.playPowerUp(event.isMalus)
            GameSoundEvent.ShieldSaved -> sfx.playShieldDeflect()
            GameSoundEvent.BossAttack -> sfx.playBossAttack()
            GameSoundEvent.GameOver -> sfx.playLifeLost()
            GameSoundEvent.Victory -> sfx.playVictory()
        }
    }

    private fun syncTiltRegistration() {
        val shouldRun = _currentScreen.value == AstraScreen.GAME &&
            _snapshot.value.status == GameStatus.PLAYING &&
            progress.value.controlMode == ControlMode.TILT &&
            tiltController.isAvailable
        if (shouldRun) tiltController.start() else tiltController.stop()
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
        before: AstraStackProgress,
        after: AstraStackProgress,
        bestStreak: Int
    ) {
        val newThemes = if (after.totalStars > before.totalStars) {
            GameThemes.all.filter { theme ->
                theme.requiredStars in (before.totalStars + 1)..after.totalStars
            }
        } else {
            emptyList()
        }

        val beforeBadges = BadgeCatalog.unlockedIds(before, bestStreak)
        val afterBadges = BadgeCatalog.unlockedIds(after, bestStreak)
        val newBadgeIds = afterBadges - beforeBadges
        val newBadges = BadgeCatalog.all
            .filter { it.id in newBadgeIds }
            .map { it.toBadgeInfo() }

        if (newThemes.isNotEmpty() || newBadges.isNotEmpty()) {
            _pendingCelebration.value = UnlockCelebration(
                newThemes = newThemes,
                newBadges = newBadges
            )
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

    fun navigateTo(screen: AstraScreen) {
        if (_currentScreen.value == AstraScreen.GAME && screen != AstraScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
            gameEngine.pause()
            bridge.onSetInActiveGame(false)
        } else if (screen == AstraScreen.GAME) {
            bridge.onSetInActiveGame(true)
        }
        _currentScreen.value = screen
        syncTiltRegistration()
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
        _currentScreen.value = AstraScreen.GAME
        syncTiltRegistration()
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
            gameEngine.startEndlessMode(progress.value.endlessHighScore)
        }
        _snapshot.value = gameEngine.snapshot()
        lastObservedEndlessWave = _snapshot.value.endlessWave
        bridge.onRecordDailyActivity()
        bridge.onSetInActiveGame(true)
        _currentScreen.value = AstraScreen.GAME
        syncTiltRegistration()
    }

    fun stepSimulation(dt: Float) {
        gameEngine.step(dt)
        val snap = gameEngine.snapshot()
        _snapshot.value = snap
        if (lastRunWasEndless && snap.isEndlessMode && snap.endlessWave != lastObservedEndlessWave) {
            lastObservedEndlessWave = snap.endlessWave
            persistEndlessRunIfNeeded()
        }
        if (snap.status == GameStatus.VICTORY ||
            snap.status == GameStatus.GAME_OVER ||
            snap.status == GameStatus.CAMPAIGN_COMPLETE
        ) {
            syncTiltRegistration()
        }
    }

    fun moveLeft() {
        gameEngine.moveLeft()
        _snapshot.value = gameEngine.snapshot()
    }

    fun moveRight() {
        gameEngine.moveRight()
        _snapshot.value = gameEngine.snapshot()
    }

    fun rotateCW() {
        gameEngine.rotateCW()
        _snapshot.value = gameEngine.snapshot()
    }

    fun softDropStep() {
        softDropActive = true
        gameEngine.setSoftDrop(true)
        gameEngine.stepSoftOnce()
        gameEngine.setSoftDrop(false)
        softDropActive = false
        _snapshot.value = gameEngine.snapshot()
    }

    fun hardDrop() {
        gameEngine.hardDrop()
        _snapshot.value = gameEngine.snapshot()
    }

    fun holdPiece() {
        gameEngine.holdCurrentPiece()
        _snapshot.value = gameEngine.snapshot()
    }

    fun pauseGame() {
        gameEngine.pause()
        _snapshot.value = gameEngine.snapshot()
        syncTiltRegistration()
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
    }

    fun resumeGame() {
        gameEngine.resume()
        _snapshot.value = gameEngine.snapshot()
        syncTiltRegistration()
    }

    fun restartCurrentLevel() {
        flushLiveStats(countGamePlayed = false)
        if (lastRunWasEndless) startEndlessMode(forceFresh = true) else startCampaignLevel(lastActiveLevel)
    }

    fun nextLevel() {
        flushLiveStats(countGamePlayed = false)
        if (!lastRunWasEndless && lastActiveLevel < 120) {
            startCampaignLevel(lastActiveLevel + 1)
        }
    }

    fun quitGameToMenu() {
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        gameEngine.pause()
        tiltController.stop()
        bridge.onSetInActiveGame(false)
        _currentScreen.value = if (lastRunWasEndless) AstraScreen.HOME else AstraScreen.LEVEL_SELECT
    }

    fun quitGameToHome() {
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        gameEngine.pause()
        tiltController.stop()
        bridge.onSetInActiveGame(false)
        _currentScreen.value = AstraScreen.HOME
    }

    fun flushLiveStats(countGamePlayed: Boolean = false) {
        val delta = gameEngine.consumePendingStatsDelta()
        if (delta.linesClearedDelta <= 0 &&
            delta.quadsDelta <= 0 &&
            delta.powerUpsDelta <= 0 &&
            delta.bossesDefeatedDelta <= 0 &&
            delta.maxCombo <= 0 &&
            !delta.isEndless &&
            !countGamePlayed
        ) return
        scope.launch {
            val before = repository.progressFlow.first()
            val bestStreak = bridge.sharedAudio.value.bestStreakDays
            repository.recordIncrementalStats(
                linesClearedDelta = delta.linesClearedDelta,
                quadsDelta = delta.quadsDelta,
                maxCombo = delta.maxCombo,
                powerUpsDelta = delta.powerUpsDelta,
                bossesDefeatedDelta = delta.bossesDefeatedDelta,
                isEndless = delta.isEndless,
                endlessScore = delta.endlessScore,
                endlessWave = delta.endlessWave,
                countAsGamePlayed = countGamePlayed
            )
            val after = repository.progressFlow.first()
            evaluateAndShowCelebration(before, after, bestStreak)
        }
    }

    fun selectTheme(themeId: String) {
        scope.launch { repository.selectTheme(themeId) }
    }

    fun openNewThemeEditor() {
        _editingCustomTheme.value = null
        navigateTo(AstraScreen.THEME_EDITOR)
    }

    fun openEditThemeEditor(themeId: String) {
        val spec = bridge.customThemeStore.getById(themeId)
        _editingCustomTheme.value = spec
        navigateTo(AstraScreen.THEME_EDITOR)
    }

    fun saveCustomTheme(spec: CustomThemeSpec) {
        scope.launch {
            val isNew = bridge.customThemeStore.getById(spec.id) == null
            val before = repository.progressFlow.first()
            val bestStreak = bridge.sharedAudio.value.bestStreakDays
            bridge.customThemeStore.saveTheme(spec)
            if (isNew) {
                repository.recordCustomThemeCreated()
            }
            repository.selectTheme(spec.id)
            val after = repository.progressFlow.first()
            evaluateAndShowCelebration(before, after, bestStreak)
            _themeBanner.value = "Thème « ${spec.name} » enregistré et activé !"
            _editingCustomTheme.value = null
            _currentScreen.value = AstraScreen.THEMES
        }
    }

    fun deleteCustomTheme(themeId: String) {
        scope.launch {
            bridge.customThemeStore.deleteTheme(themeId)
            if (progress.value.selectedThemeId == themeId) {
                repository.selectTheme(GameThemes.NeonCyber.id)
            }
            _themeBanner.value = "Thème personnalisé supprimé."
            if (_currentScreen.value == AstraScreen.THEME_EDITOR) {
                _editingCustomTheme.value = null
                _currentScreen.value = AstraScreen.THEMES
            }
        }
    }

    fun exportCustomTheme(spec: CustomThemeSpec, destUri: Uri) {
        scope.launch {
            val ok = bridge.customThemeStore.exportThemeToUri(spec, destUri)
            _themeBanner.value = if (ok) {
                "Thème « ${spec.name} » exporté avec succès."
            } else {
                "Échec de l'export du thème."
            }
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
        bridge.soundEngine.playLineClear(lines = 2, combo = 3)
        scope.launch {
            withContext(Dispatchers.Default) {
                kotlinx.coroutines.delay(220)
            }
            bridge.soundEngine.enabled = wasEnabled
            val currentOverride = progress.value.soundPackOverride
            bridge.soundEngine.activeTimbre = currentOverride ?: activeTheme.value.soundTimbre
        }
    }

    fun setSoundPackOverride(timbre: SoundTimbre?) {
        bridge.soundEngine.activeTimbre = timbre ?: activeTheme.value.soundTimbre
        scope.launch { repository.setSoundPackOverride(timbre) }
    }

    fun setTouchSensitivity(value: Float) {
        scope.launch { repository.setTouchSensitivity(value.coerceIn(0.6f, 1.8f)) }
    }

    fun setControlMode(mode: ControlMode) {
        val target = if (mode == ControlMode.TILT && !isTiltAvailable) ControlMode.TOUCH else mode
        scope.launch { repository.setControlMode(target) }
    }

    fun setTiltSensitivity(value: Float) {
        scope.launch { repository.setTiltSensitivity(value.coerceIn(0.6f, 1.8f)) }
    }

    fun resetProgress() {
        scope.launch {
            repository.resetProgressKeepSettings()
            _themeBanner.value = "Progression AstraStack réinitialisée."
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
        if (_currentScreen.value == AstraScreen.GAME) {
            pauseGame()
        } else {
            persistEndlessRunIfNeeded()
        }
    }

    fun dispose() {
        tiltController.stop()
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        bridge.onSetInActiveGame(false)
        currentScreenJob?.cancel()
    }
}
