package re.ekho.gaming.gridduel

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineScope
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
import re.ekho.gaming.core.data.CustomThemeSpec
import re.ekho.gaming.core.hub.HubGameBridge
import re.ekho.gaming.core.ui.components.UnlockCelebration
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import re.ekho.gaming.gridduel.data.BadgeCatalog
import re.ekho.gaming.gridduel.data.GridDuelProgress
import re.ekho.gaming.gridduel.data.GridDuelRepository
import re.ekho.gaming.gridduel.engine.GameEngine
import re.ekho.gaming.gridduel.engine.GameMode
import re.ekho.gaming.gridduel.engine.GameRenderSnapshot
import re.ekho.gaming.gridduel.engine.GameSoundEvent

enum class GridDuelScreen {
    HOME,
    LEVEL_SELECT,
    GAME,
    THEMES,
    THEME_EDITOR,
    STATS_BADGES,
    SETTINGS,
    ABOUT
}

class GridDuelSessionController(
    context: Context,
    private val scope: CoroutineScope,
    private val repository: GridDuelRepository,
    val bridge: HubGameBridge
) {
    private val appContext = context.applicationContext

    val progress: StateFlow<GridDuelProgress> = repository.progressFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = GridDuelProgress()
    )

    val activeTheme: StateFlow<GameTheme> = combine(
        progress,
        bridge.customThemes
    ) { prog, customSpecs ->
        resolveTheme(prog.selectedThemeId, customSpecs)
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = GameThemes.ObsidianGlass
    )

    private val _currentScreen = MutableStateFlow(GridDuelScreen.HOME)
    val currentScreen: StateFlow<GridDuelScreen> = _currentScreen.asStateFlow()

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
    private var lastRunMode = GameMode.CAMPAIGN
    private var lastLocal2PGridSize = 3
    private var currentScreenJob: Job? = null
    private val statsFlushMutex = Mutex()
    private val celebratedBadgeIds = mutableSetOf<String>()
    private val celebratedThemeIds = mutableSetOf<String>()

    private val gameEngine: GameEngine = GameEngine(
        aiMoveDelaySeconds = 0.24f,
        onSoundEvent = { event -> handleGameSound(event) },
        onHapticLight = { bridge.hapticHelper.lightTap() },
        onHapticMedium = { bridge.hapticHelper.mediumImpact() },
        onHapticHeavy = { bridge.hapticHelper.heavyExplosion() },
        onLevelVictory = { level, stars, score, movesPlaced, threeWins, fourWins, perfectBlocks, isBoss ->
            scope.launch {
                statsFlushMutex.withLock {
                    val before = repository.progressFlow.first()
                    val streakBest = bridge.sharedAudio.value.bestStreakDays
                    repository.recordCampaignVictory(
                        levelNumber = level,
                        starsEarned = stars,
                        score = score,
                        movesPlaced = movesPlaced,
                        threeInRowWins = threeWins,
                        fourInRowWins = fourWins,
                        perfectBlocks = perfectBlocks,
                        isBoss = isBoss
                    )
                    val after = repository.progressFlow.first()
                    bridge.onRecordDailyActivity()
                    evaluateAndShowCelebration(before, after, streakBest)
                }
            }
        },
        onEndlessGameOver = { score, wave, movesPlaced, wins, threeWins, fourWins, perfectBlocks, maxStreak ->
            scope.launch {
                statsFlushMutex.withLock {
                    val before = repository.progressFlow.first()
                    val streakBest = bridge.sharedAudio.value.bestStreakDays
                    repository.recordEndlessRun(
                        score = score,
                        wave = wave,
                        movesPlaced = movesPlaced,
                        wins = wins,
                        threeInRowWins = threeWins,
                        fourInRowWins = fourWins,
                        perfectBlocks = perfectBlocks,
                        maxStreak = maxStreak
                    )
                    val after = repository.progressFlow.first()
                    bridge.onRecordDailyActivity()
                    evaluateAndShowCelebration(before, after, streakBest)
                }
            }
        },
        onEndlessWaveCleared = { _, _, _, _ ->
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
                        bridge.soundEngine.activeTimbre = prog.soundPackOverride ?: theme.soundTimbre
                        if (_currentScreen.value == GridDuelScreen.GAME) {
                            _snapshot.value = gameEngine.snapshot()
                        }
                    }
            }
            launch {
                val persisted = repository.progressFlow.first()
                if (!persisted.tutorialSeen && _currentScreen.value == GridDuelScreen.HOME) {
                    _showTutorialDialog.value = true
                }
            }
        }
    }

    private fun resolveTheme(selectedId: String, customSpecs: List<CustomThemeSpec>): GameTheme {
        val rawTheme = if (selectedId.startsWith("custom_")) {
            customSpecs.firstOrNull { it.id == selectedId }?.toGameTheme() ?: GameThemes.ObsidianGlass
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
            GameSoundEvent.MovePlaced -> sfx.playBoardMove()
            GameSoundEvent.HintUsed -> sfx.playPowerUp(isMalus = false)
            GameSoundEvent.BossHit -> sfx.playBossAttack()
            GameSoundEvent.RoundDraw -> sfx.playWallHit()
            GameSoundEvent.Victory -> sfx.playVictory()
            GameSoundEvent.GameOver -> sfx.playLifeLost()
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
        before: GridDuelProgress,
        after: GridDuelProgress,
        bestStreak: Int
    ) {
        val newThemes = if (after.totalStars > before.totalStars) {
            GameThemes.all.filter { theme ->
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

    fun navigateTo(screen: GridDuelScreen) {
        if (_currentScreen.value == GridDuelScreen.GAME && screen != GridDuelScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
            gameEngine.pause()
            bridge.onSetInActiveGame(false)
        } else if (screen == GridDuelScreen.GAME) {
            bridge.onSetInActiveGame(true)
        }
        _currentScreen.value = screen
    }

    fun startCampaignLevel(levelNumber: Int) {
        lastActiveLevel = levelNumber.coerceIn(1, 120)
        lastRunMode = GameMode.CAMPAIGN
        val bestForLevel = progress.value.levelBestScores[lastActiveLevel] ?: 0
        refreshArenaBackground()
        gameEngine.startCampaignLevel(lastActiveLevel, bestForLevel)
        _snapshot.value = gameEngine.snapshot()
        bridge.onRecordDailyActivity()
        bridge.onSetInActiveGame(true)
        _currentScreen.value = GridDuelScreen.GAME
    }

    fun startEndlessMode(forceFresh: Boolean = false) {
        lastRunMode = GameMode.ENDLESS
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
        bridge.onRecordDailyActivity()
        bridge.onSetInActiveGame(true)
        _currentScreen.value = GridDuelScreen.GAME
    }

    fun startLocal2PMode(gridSize: Int = lastLocal2PGridSize) {
        lastRunMode = GameMode.LOCAL_2P
        lastLocal2PGridSize = if (gridSize == 4) 4 else 3
        refreshArenaBackground()
        gameEngine.startLocal2P(lastLocal2PGridSize)
        _snapshot.value = gameEngine.snapshot()
        bridge.onSetInActiveGame(true)
        _currentScreen.value = GridDuelScreen.GAME
    }

    fun setLocal2PGridSize(gridSize: Int) {
        lastLocal2PGridSize = if (gridSize == 4) 4 else 3
        gameEngine.setLocal2PGridSize(lastLocal2PGridSize)
        _snapshot.value = gameEngine.snapshot()
    }

    fun restartLocal2PRound() {
        gameEngine.restartLocal2PRound()
        _snapshot.value = gameEngine.snapshot()
    }

    fun stepVisuals(dt: Float) {
        gameEngine.stepVisuals(dt)
        _snapshot.value = gameEngine.snapshot()
    }

    fun playMove(col: Int, row: Int): Boolean {
        val ok = gameEngine.placeMove(col, row)
        if (ok) {
            val snap = gameEngine.snapshot()
            _snapshot.value = snap
            if (lastRunMode == GameMode.ENDLESS && snap.isEndlessMode) {
                persistEndlessRunIfNeeded()
            }
        }
        return ok
    }

    fun useHint(): Boolean {
        val ok = gameEngine.useHint()
        if (ok) {
            _snapshot.value = gameEngine.snapshot()
            persistEndlessRunIfNeeded()
        }
        return ok
    }

    fun advanceEndlessWave(): Boolean {
        val ok = gameEngine.advanceEndlessWave()
        if (ok) {
            _snapshot.value = gameEngine.snapshot()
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
        when (lastRunMode) {
            GameMode.ENDLESS -> startEndlessMode(forceFresh = true)
            GameMode.LOCAL_2P -> restartLocal2PRound()
            GameMode.CAMPAIGN -> startCampaignLevel(lastActiveLevel)
        }
    }

    fun nextLevel() {
        flushLiveStats(countGamePlayed = false)
        if (lastRunMode == GameMode.CAMPAIGN && lastActiveLevel < 120) {
            startCampaignLevel(lastActiveLevel + 1)
        } else if (lastRunMode == GameMode.CAMPAIGN && lastActiveLevel >= 120) {
            gameEngine.markCampaignComplete()
            _snapshot.value = gameEngine.snapshot()
        }
    }

    fun quitGameToMenu() {
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        gameEngine.pause()
        bridge.onSetInActiveGame(false)
        _currentScreen.value = if (lastRunMode == GameMode.CAMPAIGN) GridDuelScreen.LEVEL_SELECT else GridDuelScreen.HOME
    }

    fun quitGameToHome() {
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        gameEngine.pause()
        bridge.onSetInActiveGame(false)
        _currentScreen.value = GridDuelScreen.HOME
    }

    fun selectTheme(themeId: String) {
        val unlocked = progress.value.isThemeUnlocked(themeId, bridge.sharedAudio.value.unlockAllThemes)
        if (!unlocked) return
        scope.launch {
            repository.selectTheme(themeId)
        }
    }

    fun openNewThemeEditor() {
        _editingCustomTheme.value = CustomThemeSpec()
        _currentScreen.value = GridDuelScreen.THEME_EDITOR
    }

    fun openEditThemeEditor(themeId: String) {
        _editingCustomTheme.value = bridge.customThemeStore.getById(themeId)
        _currentScreen.value = GridDuelScreen.THEME_EDITOR
    }

    fun exportCustomTheme(spec: CustomThemeSpec, destUri: Uri) {
        scope.launch {
            val ok = bridge.customThemeStore.exportThemeToUri(spec, destUri)
            _themeBanner.value = if (ok) {
                "Thème « ${spec.name} » exporté."
            } else {
                "Impossible d'exporter le thème."
            }
        }
    }

    fun importCustomTheme(srcUri: Uri) {
        scope.launch {
            val imported = bridge.customThemeStore.importThemeFromUri(srcUri)
            if (imported != null) {
                repository.selectTheme(imported.id)
                repository.markCustomThemeCreated()
                _themeBanner.value = "Thème « ${imported.name} » importé et activé !"
            } else {
                _themeBanner.value = "Fichier de thème invalide."
            }
        }
    }

    fun saveCustomTheme(spec: CustomThemeSpec) {
        val isNew = bridge.customThemeStore.getById(spec.id) == null
        scope.launch {
            bridge.customThemeStore.saveTheme(spec)
            repository.selectTheme(spec.id)
            if (isNew) {
                repository.markCustomThemeCreated()
            }
            _editingCustomTheme.value = null
            _themeBanner.value = "Thème personnalisé « ${spec.name} » enregistré et activé !"
            _currentScreen.value = GridDuelScreen.THEMES
        }
    }

    fun deleteCustomThemeById(themeId: String) {
        scope.launch {
            val existing = bridge.customThemeStore.getById(themeId)
            bridge.customThemeStore.deleteTheme(themeId)
            if (progress.value.selectedThemeId == themeId) {
                repository.selectTheme(GameThemes.ObsidianGlass.id)
            }
            _themeBanner.value = if (existing != null) {
                "Thème « ${existing.name} » supprimé."
            } else {
                "Thème personnalisé supprimé."
            }
            if (_currentScreen.value == GridDuelScreen.THEME_EDITOR) {
                _editingCustomTheme.value = null
                _currentScreen.value = GridDuelScreen.THEMES
            }
        }
    }

    fun dismissThemeBanner() {
        _themeBanner.value = null
    }

    fun setSoundPackOverride(timbre: SoundTimbre?) {
        scope.launch { repository.setSoundPackOverride(timbre) }
    }

    fun previewTimbre(timbre: SoundTimbre) {
        val prev = bridge.soundEngine.activeTimbre
        bridge.soundEngine.activeTimbre = timbre
        bridge.soundEngine.playBoardMove()
        bridge.soundEngine.activeTimbre = prev
    }

    fun resetProgress() {
        scope.launch {
            repository.resetProgressKeepSettings()
            _themeBanner.value = "Progression GridDuel réinitialisée."
        }
    }

    fun onAppStop() {
        if (_currentScreen.value == GridDuelScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
        }
    }

    private fun persistEndlessRunIfNeeded() {
        if (lastRunMode != GameMode.ENDLESS) return
        val runJson = gameEngine.exportEndlessRunJson()
        if (runJson != null) {
            repository.saveEndlessRunStateAsync(runJson)
        }
    }

    private fun flushLiveStats(countGamePlayed: Boolean) {
        if (lastRunMode == GameMode.LOCAL_2P) return
        val delta = gameEngine.drainIncrementalStats()
        val snap = gameEngine.snapshot()
        val isEndless = snap.isEndlessMode
        if (delta.duelsPlayed == 0 && delta.wins == 0 && delta.movesPlaced == 0 &&
            delta.threeInRowWins == 0 && delta.fourInRowWins == 0 && delta.perfectBlocks == 0 &&
            delta.bossesDefeated == 0 && !isEndless && !countGamePlayed
        ) return
        scope.launch {
            statsFlushMutex.withLock {
                val before = repository.progressFlow.first()
                val bestStreak = bridge.sharedAudio.value.bestStreakDays
                repository.recordIncrementalStats(
                    duelsPlayed = delta.duelsPlayed,
                    wins = delta.wins,
                    movesPlaced = delta.movesPlaced,
                    threeInRowWins = delta.threeInRowWins,
                    fourInRowWins = delta.fourInRowWins,
                    perfectBlocks = delta.perfectBlocks,
                    bossesDefeated = delta.bossesDefeated,
                    maxStreak = delta.maxStreak,
                    isEndless = isEndless,
                    endlessScore = snap.score,
                    endlessWave = snap.endlessWave,
                    countGamePlayed = countGamePlayed
                )
                val after = repository.progressFlow.first()
                evaluateAndShowCelebration(before, after, bestStreak)
            }
        }
    }

    fun dispose() {
        if (_currentScreen.value == GridDuelScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
        }
        bridge.onSetInActiveGame(false)
        currentScreenJob?.cancel()
    }
}
