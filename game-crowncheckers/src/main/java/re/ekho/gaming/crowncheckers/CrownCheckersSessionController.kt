package re.ekho.gaming.crowncheckers

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import re.ekho.gaming.crowncheckers.data.BadgeCatalog
import re.ekho.gaming.crowncheckers.data.CrownCheckersProgress
import re.ekho.gaming.crowncheckers.data.CrownCheckersRepository
import re.ekho.gaming.crowncheckers.engine.GameEngine
import re.ekho.gaming.crowncheckers.engine.GameMode
import re.ekho.gaming.crowncheckers.engine.GameRenderSnapshot
import re.ekho.gaming.crowncheckers.engine.GameSoundEvent
import re.ekho.gaming.crowncheckers.engine.GameStatus
import re.ekho.gaming.crowncheckers.engine.PieceSide

enum class CrownCheckersScreen {
    HOME,
    LEVEL_SELECT,
    GAME,
    THEMES,
    THEME_EDITOR,
    STATS_BADGES,
    SETTINGS,
    ABOUT
}

class CrownCheckersSessionController(
    context: Context,
    private val scope: CoroutineScope,
    private val repository: CrownCheckersRepository,
    val bridge: HubGameBridge
) {
    private val appContext = context.applicationContext

    val progress: StateFlow<CrownCheckersProgress> = repository.progressFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = CrownCheckersProgress()
    )

    val activeTheme: StateFlow<GameTheme> = combine(
        progress,
        bridge.customThemes
    ) { prog, customSpecs ->
        resolveTheme(prog.selectedThemeId, customSpecs)
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = GameThemes.ImperialOnyx
    )

    private val _currentScreen = MutableStateFlow(CrownCheckersScreen.HOME)
    val currentScreen: StateFlow<CrownCheckersScreen> = _currentScreen.asStateFlow()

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
    private var lastGameMode = GameMode.CAMPAIGN
    private var lastObservedEndlessWave = 1
    private var currentScreenJob: Job? = null
    private var aiTurnJob: Job? = null
    private val statsFlushMutex = Mutex()
    private val celebratedBadgeIds = mutableSetOf<String>()
    private val celebratedThemeIds = mutableSetOf<String>()

    private val gameEngine: GameEngine = GameEngine(
        onSoundEvent = { event -> handleGameSound(event) },
        onHapticLight = { bridge.hapticHelper.lightTap() },
        onHapticMedium = { bridge.hapticHelper.mediumImpact() },
        onHapticHeavy = { bridge.hapticHelper.heavyExplosion() },
        onLevelVictory = { level, stars, score, captures, multiCaptures, kingsPromoted, moves, isBoss ->
            scope.launch {
                val before = repository.progressFlow.first()
                val streakBest = bridge.sharedAudio.value.bestStreakDays
                repository.recordCampaignVictory(
                    levelNumber = level,
                    starsEarned = stars,
                    score = score,
                    captures = captures,
                    multiCaptures = multiCaptures,
                    kingsPromoted = kingsPromoted,
                    moves = moves,
                    isBoss = isBoss
                )
                val after = repository.progressFlow.first()
                bridge.onRecordDailyActivity()
                evaluateAndShowCelebration(before, after, streakBest)
            }
        },
        onEndlessGameOver = { score, wave, captures, multiCaptures, kingsPromoted, moves ->
            scope.launch {
                statsFlushMutex.withLock {
                    val before = repository.progressFlow.first()
                    val streakBest = bridge.sharedAudio.value.bestStreakDays
                    repository.recordEndlessRun(
                        score = score,
                        wave = wave,
                        captures = captures,
                        multiCaptures = multiCaptures,
                        kingsPromoted = kingsPromoted,
                        moves = moves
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
                activeTheme.combine(progress) { theme, prog -> Pair(theme, prog) }
                    .collect { (theme, prog) ->
                        gameEngine.updateTheme(theme)
                        bridge.soundEngine.activeTimbre = prog.soundPackOverride ?: theme.soundTimbre
                        if (_currentScreen.value == CrownCheckersScreen.GAME) {
                            _snapshot.value = gameEngine.snapshot()
                        }
                    }
            }
            launch {
                val persisted = repository.progressFlow.first()
                if (!persisted.tutorialSeen && _currentScreen.value == CrownCheckersScreen.HOME) {
                    _showTutorialDialog.value = true
                }
            }
        }
    }

    private fun resolveTheme(selectedId: String, customSpecs: List<CustomThemeSpec>): GameTheme {
        val rawTheme = if (selectedId.startsWith("custom_")) {
            customSpecs.firstOrNull { it.id == selectedId }?.toGameTheme() ?: GameThemes.ImperialOnyx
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
            GameSoundEvent.BoardMove -> sfx.playBoardMove()
            is GameSoundEvent.CheckerCapture -> sfx.playCheckerCapture()
            GameSoundEvent.KingPromoted -> sfx.playPowerUp(isMalus = false)
            GameSoundEvent.BossHit -> sfx.playBossAttack()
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
        before: CrownCheckersProgress,
        after: CrownCheckersProgress,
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
            bridge.soundEngine.playUnlockCelebration()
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

    fun navigateTo(screen: CrownCheckersScreen) {
        if (_currentScreen.value == CrownCheckersScreen.GAME && screen != CrownCheckersScreen.GAME) {
            aiTurnJob?.cancel()
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
            gameEngine.pause()
            bridge.onSetInActiveGame(false)
        } else if (screen == CrownCheckersScreen.GAME) {
            bridge.onSetInActiveGame(true)
        }
        _currentScreen.value = screen
    }

    fun startCampaignLevel(levelNumber: Int) {
        aiTurnJob?.cancel()
        lastActiveLevel = levelNumber.coerceIn(1, 120)
        lastGameMode = GameMode.CAMPAIGN
        val bestForLevel = progress.value.levelBestScores[lastActiveLevel] ?: 0
        refreshArenaBackground()
        gameEngine.startCampaignLevel(lastActiveLevel, bestForLevel)
        _snapshot.value = gameEngine.snapshot()
        bridge.onRecordDailyActivity()
        bridge.onSetInActiveGame(true)
        _currentScreen.value = CrownCheckersScreen.GAME
        scheduleAiTurnIfNeeded()
    }

    fun startEndlessMode(forceFresh: Boolean = false) {
        aiTurnJob?.cancel()
        lastGameMode = GameMode.ENDLESS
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
        _currentScreen.value = CrownCheckersScreen.GAME
        scheduleAiTurnIfNeeded()
    }

    fun startTwoPlayerMatch() {
        aiTurnJob?.cancel()
        lastGameMode = GameMode.TWO_PLAYER
        refreshArenaBackground()
        gameEngine.startTwoPlayerMatch()
        _snapshot.value = gameEngine.snapshot()
        bridge.onRecordDailyActivity()
        bridge.onSetInActiveGame(true)
        _currentScreen.value = CrownCheckersScreen.GAME
    }

    fun tapCell(row: Int, col: Int): Boolean {
        val changed = gameEngine.tapCell(row, col)
        if (changed) {
            val snap = gameEngine.snapshot()
            _snapshot.value = snap
            if (snap.isTwoPlayerMode && snap.status == GameStatus.VICTORY) {
                flushLiveStats(countGamePlayed = true)
            } else if (!snap.isTwoPlayerMode && snap.isEndlessMode) {
                flushLiveStats(countGamePlayed = false)
                persistEndlessRunIfNeeded()
            }
            scheduleAiTurnIfNeeded()
        }
        return changed
    }

    private fun scheduleAiTurnIfNeeded() {
        val snap = gameEngine.snapshot()
        if (snap.status != GameStatus.PLAYING || snap.isTwoPlayerMode || snap.activeTurn != PieceSide.OPPONENT) {
            return
        }
        aiTurnJob?.cancel()
        aiTurnJob = scope.launch {
            delay(320L)
            val current = gameEngine.snapshot()
            if (current.status == GameStatus.PLAYING &&
                !current.isTwoPlayerMode &&
                current.activeTurn == PieceSide.OPPONENT
            ) {
                gameEngine.performAiMove()
                val after = gameEngine.snapshot()
                _snapshot.value = after
                if (after.isEndlessMode) {
                    if (after.endlessWave != lastObservedEndlessWave) {
                        lastObservedEndlessWave = after.endlessWave
                    }
                    flushLiveStats(countGamePlayed = false)
                    persistEndlessRunIfNeeded()
                }
            }
        }
    }

    fun advanceEndlessWave(): Boolean {
        val ok = gameEngine.advanceEndlessWave()
        if (ok) {
            val snap = gameEngine.snapshot()
            _snapshot.value = snap
            lastObservedEndlessWave = snap.endlessWave
            persistEndlessRunIfNeeded()
            scheduleAiTurnIfNeeded()
        }
        return ok
    }

    fun pauseGame() {
        aiTurnJob?.cancel()
        gameEngine.pause()
        _snapshot.value = gameEngine.snapshot()
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
    }

    fun resumeGame() {
        gameEngine.resume()
        _snapshot.value = gameEngine.snapshot()
        scheduleAiTurnIfNeeded()
    }

    fun restartCurrentLevel() {
        aiTurnJob?.cancel()
        flushLiveStats(countGamePlayed = false)
        when (lastGameMode) {
            GameMode.ENDLESS -> startEndlessMode(forceFresh = true)
            GameMode.TWO_PLAYER -> startTwoPlayerMatch()
            GameMode.CAMPAIGN -> startCampaignLevel(lastActiveLevel)
        }
    }

    fun nextLevel() {
        aiTurnJob?.cancel()
        flushLiveStats(countGamePlayed = false)
        if (lastGameMode == GameMode.CAMPAIGN && lastActiveLevel < 120) {
            startCampaignLevel(lastActiveLevel + 1)
        } else if (lastGameMode == GameMode.CAMPAIGN && lastActiveLevel >= 120) {
            gameEngine.markCampaignComplete()
            _snapshot.value = gameEngine.snapshot()
        }
    }

    fun quitGameToMenu() {
        aiTurnJob?.cancel()
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        gameEngine.pause()
        bridge.onSetInActiveGame(false)
        _currentScreen.value = if (lastGameMode == GameMode.CAMPAIGN) {
            CrownCheckersScreen.LEVEL_SELECT
        } else {
            CrownCheckersScreen.HOME
        }
    }

    fun quitGameToHome() {
        aiTurnJob?.cancel()
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        gameEngine.pause()
        bridge.onSetInActiveGame(false)
        _currentScreen.value = CrownCheckersScreen.HOME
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
        _currentScreen.value = CrownCheckersScreen.THEME_EDITOR
    }

    fun openEditThemeEditor(themeId: String) {
        _editingCustomTheme.value = bridge.customThemeStore.getById(themeId)
        _currentScreen.value = CrownCheckersScreen.THEME_EDITOR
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
            _currentScreen.value = CrownCheckersScreen.THEMES
        }
    }

    fun deleteCustomThemeById(themeId: String) {
        scope.launch {
            val existing = bridge.customThemeStore.getById(themeId)
            bridge.customThemeStore.deleteTheme(themeId)
            if (progress.value.selectedThemeId == themeId) {
                repository.selectTheme(GameThemes.ImperialOnyx.id)
            }
            _themeBanner.value = if (existing != null) {
                "Thème « ${existing.name} » supprimé."
            } else {
                "Thème personnalisé supprimé."
            }
            if (_currentScreen.value == CrownCheckersScreen.THEME_EDITOR) {
                _editingCustomTheme.value = null
                _currentScreen.value = CrownCheckersScreen.THEMES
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
        bridge.soundEngine.playCheckerCapture()
        bridge.soundEngine.activeTimbre = prev
    }

    fun resetProgress() {
        scope.launch {
            repository.resetProgressKeepSettings()
            _themeBanner.value = "Progression CrownCheckers réinitialisée."
        }
    }

    fun onAppStop() {
        if (_currentScreen.value == CrownCheckersScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
        }
    }

    private fun persistEndlessRunIfNeeded() {
        if (lastGameMode != GameMode.ENDLESS) return
        val runJson = gameEngine.exportEndlessRunJson()
        if (runJson != null) {
            repository.saveEndlessRunStateAsync(runJson)
        }
    }

    private fun flushLiveStats(countGamePlayed: Boolean) {
        val delta = gameEngine.drainIncrementalStats()
        val snap = gameEngine.snapshot()
        val isEndless = snap.isEndlessMode
        if (delta.captures == 0 && delta.multiCaptures == 0 && delta.kingsPromoted == 0 &&
            delta.moves == 0 && delta.bossesDefeated == 0 && !isEndless && !countGamePlayed
        ) return
        scope.launch {
            statsFlushMutex.withLock {
                val before = repository.progressFlow.first()
                val bestStreak = bridge.sharedAudio.value.bestStreakDays
                repository.recordIncrementalStats(
                    captures = delta.captures,
                    multiCaptures = delta.multiCaptures,
                    kingsPromoted = delta.kingsPromoted,
                    moves = delta.moves,
                    bossesDefeated = delta.bossesDefeated,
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
        aiTurnJob?.cancel()
        if (_currentScreen.value == CrownCheckersScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
        }
        bridge.onSetInActiveGame(false)
        currentScreenJob?.cancel()
    }
}
