package re.ekho.gaming.orbstrike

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
import re.ekho.gaming.orbstrike.data.BadgeCatalog
import re.ekho.gaming.orbstrike.data.OrbStrikeProgress
import re.ekho.gaming.orbstrike.data.OrbStrikeRepository
import re.ekho.gaming.orbstrike.engine.GameEngine
import re.ekho.gaming.orbstrike.engine.GameRenderSnapshot
import re.ekho.gaming.orbstrike.engine.GameSoundEvent
import re.ekho.gaming.orbstrike.engine.OrbKind

enum class OrbStrikeScreen {
    HOME,
    LEVEL_SELECT,
    GAME,
    THEMES,
    THEME_EDITOR,
    STATS_BADGES,
    SETTINGS,
    ABOUT
}

class OrbStrikeSessionController(
    context: Context,
    private val scope: CoroutineScope,
    private val repository: OrbStrikeRepository,
    val bridge: HubGameBridge
) {
    private val appContext = context.applicationContext

    val progress: StateFlow<OrbStrikeProgress> = repository.progressFlow.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = OrbStrikeProgress()
    )

    val activeTheme: StateFlow<GameTheme> = combine(
        progress,
        bridge.customThemes
    ) { prog, customSpecs ->
        resolveTheme(prog.selectedThemeId, customSpecs)
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = GameThemes.AuroraBorealis
    )

    private val _currentScreen = MutableStateFlow(OrbStrikeScreen.HOME)
    val currentScreen: StateFlow<OrbStrikeScreen> = _currentScreen.asStateFlow()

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

    private val gameEngine = GameEngine(
        onSoundEvent = { event -> handleGameSound(event) },
        onHapticLight = { bridge.hapticHelper.lightTap() },
        onHapticMedium = { bridge.hapticHelper.mediumImpact() },
        onHapticHeavy = { bridge.hapticHelper.heavyExplosion() },
        onLevelVictory = { level, stars, score, shots, popped, cascades, specials, maxCombo, isBoss ->
            scope.launch {
                statsFlushMutex.withLock {
                    val before = repository.progressFlow.first()
                    val streakBest = bridge.sharedAudio.value.bestStreakDays
                    repository.recordCampaignVictory(
                        levelNumber = level,
                        starsEarned = stars,
                        score = score,
                        shotsFired = shots,
                        orbsPopped = popped,
                        cascadeDrops = cascades,
                        specialsUsed = specials,
                        maxCombo = maxCombo,
                        isBoss = isBoss
                    )
                    val after = repository.progressFlow.first()
                    bridge.onRecordDailyActivity()
                    evaluateAndShowCelebration(before, after, streakBest)
                }
            }
        },
        onEndlessGameOver = { score, wave, shots, popped, cascades, specials, maxCombo ->
            scope.launch {
                statsFlushMutex.withLock {
                    val before = repository.progressFlow.first()
                    val streakBest = bridge.sharedAudio.value.bestStreakDays
                    repository.recordEndlessRun(
                        score = score,
                        wave = wave,
                        shotsFired = shots,
                        orbsPopped = popped,
                        cascadeDrops = cascades,
                        specialsUsed = specials,
                        maxCombo = maxCombo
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
                        gameEngine.updateTheme(theme)
                        bridge.soundEngine.activeTimbre = prog.soundPackOverride ?: theme.soundTimbre
                        if (_currentScreen.value == OrbStrikeScreen.GAME) {
                            _snapshot.value = gameEngine.snapshot()
                        }
                    }
            }
            launch {
                val persisted = repository.progressFlow.first()
                if (!persisted.tutorialSeen && _currentScreen.value == OrbStrikeScreen.HOME) {
                    _showTutorialDialog.value = true
                }
            }
        }
    }

    private fun resolveTheme(selectedId: String, customSpecs: List<CustomThemeSpec>): GameTheme {
        val rawTheme = if (selectedId.startsWith("custom_")) {
            customSpecs.firstOrNull { it.id == selectedId }?.toGameTheme() ?: GameThemes.AuroraBorealis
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
            GameSoundEvent.OrbShot -> sfx.playOrbShoot()
            GameSoundEvent.WallBounce -> sfx.playWallHit()
            is GameSoundEvent.OrbPop -> sfx.playOrbPop(event.combo)
            is GameSoundEvent.CascadeDrop -> sfx.playPowerUp(isMalus = false)
            GameSoundEvent.StoneCrack -> sfx.playArmorClang()
            GameSoundEvent.BombBlast -> sfx.playExplosion()
            GameSoundEvent.LightningBlast -> sfx.playLaser()
            GameSoundEvent.SwapOrb -> sfx.playPieceRotate()
            GameSoundEvent.BossHit -> sfx.playBossAttack()
            GameSoundEvent.CeilingDrop -> sfx.playPieceLock()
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
        before: OrbStrikeProgress,
        after: OrbStrikeProgress,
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

    fun navigateTo(screen: OrbStrikeScreen) {
        if (_currentScreen.value == OrbStrikeScreen.GAME && screen != OrbStrikeScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
            gameEngine.pause()
            bridge.onSetInActiveGame(false)
        } else if (screen == OrbStrikeScreen.GAME) {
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
        _currentScreen.value = OrbStrikeScreen.GAME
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
        _currentScreen.value = OrbStrikeScreen.GAME
    }

    fun stepVisuals(dt: Float) {
        val prevPopped = _snapshot.value.orbsPoppedRun
        val prevFlying = _snapshot.value.flyingOrb != null
        gameEngine.stepVisuals(dt)
        val snap = gameEngine.snapshot()
        _snapshot.value = snap

        if (prevFlying && snap.flyingOrb == null) {
            if (snap.orbsPoppedRun > prevPopped) {
                flushLiveStats(countGamePlayed = false)
            }
            if (lastRunWasEndless && snap.isEndlessMode) {
                if (snap.endlessWave != lastObservedEndlessWave) {
                    lastObservedEndlessWave = snap.endlessWave
                }
                persistEndlessRunIfNeeded()
            }
        }
    }

    fun computeAimTrajectory(angleRad: Float): List<Pair<Float, Float>> =
        gameEngine.computeAimTrajectory(angleRad)

    fun updateAim(angleRad: Float, aiming: Boolean) {
        gameEngine.updateAim(angleRad, aiming)
        _snapshot.value = gameEngine.snapshot()
    }

    fun clearAim() {
        gameEngine.clearAim()
        _snapshot.value = gameEngine.snapshot()
    }

    fun fireOrb(angleRad: Float): Boolean {
        val ok = gameEngine.fireOrb(angleRad)
        if (ok) {
            _snapshot.value = gameEngine.snapshot()
        }
        return ok
    }

    fun swapOrb(): Boolean {
        val ok = gameEngine.swapCurrentAndNextOrb()
        if (ok) {
            _snapshot.value = gameEngine.snapshot()
            persistEndlessRunIfNeeded()
        }
        return ok
    }

    fun activateSpecialOrb(kind: OrbKind): Boolean {
        val ok = gameEngine.activateSpecialOrb(kind)
        if (ok) {
            _snapshot.value = gameEngine.snapshot()
        }
        return ok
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
        _currentScreen.value = if (lastRunWasEndless) OrbStrikeScreen.HOME else OrbStrikeScreen.LEVEL_SELECT
    }

    fun quitGameToHome() {
        flushLiveStats(countGamePlayed = false)
        persistEndlessRunIfNeeded()
        gameEngine.pause()
        bridge.onSetInActiveGame(false)
        _currentScreen.value = OrbStrikeScreen.HOME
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
        _currentScreen.value = OrbStrikeScreen.THEME_EDITOR
    }

    fun openEditThemeEditor(themeId: String) {
        _editingCustomTheme.value = bridge.customThemeStore.getById(themeId)
        _currentScreen.value = OrbStrikeScreen.THEME_EDITOR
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
            _currentScreen.value = OrbStrikeScreen.THEMES
        }
    }

    fun deleteCustomThemeById(themeId: String) {
        scope.launch {
            val existing = bridge.customThemeStore.getById(themeId)
            bridge.customThemeStore.deleteTheme(themeId)
            if (progress.value.selectedThemeId == themeId) {
                repository.selectTheme(GameThemes.AuroraBorealis.id)
            }
            _themeBanner.value = if (existing != null) {
                "Thème « ${existing.name} » supprimé."
            } else {
                "Thème personnalisé supprimé."
            }
            if (_currentScreen.value == OrbStrikeScreen.THEME_EDITOR) {
                _editingCustomTheme.value = null
                _currentScreen.value = OrbStrikeScreen.THEMES
            }
        }
    }

    fun dismissThemeBanner() {
        _themeBanner.value = null
    }

    fun setSoundPackOverride(timbre: SoundTimbre?) {
        scope.launch { repository.setSoundPackOverride(timbre) }
    }

    fun setAimSensitivity(value: Float) {
        scope.launch { repository.setAimSensitivity(value.coerceIn(0.5f, 2.0f)) }
    }

    fun previewTimbre(timbre: SoundTimbre) {
        val prev = bridge.soundEngine.activeTimbre
        bridge.soundEngine.activeTimbre = timbre
        bridge.soundEngine.playOrbPop(combo = 2)
        bridge.soundEngine.activeTimbre = prev
    }

    fun resetProgress() {
        scope.launch {
            repository.resetProgressKeepSettings()
            _themeBanner.value = "Progression OrbStrike réinitialisée."
        }
    }

    fun onAppStop() {
        if (_currentScreen.value == OrbStrikeScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
        }
    }

    private fun persistEndlessRunIfNeeded() {
        if (!lastRunWasEndless) return
        val runJson = gameEngine.exportEndlessRunJson()
        if (runJson != null) {
            repository.saveEndlessRunStateAsync(runJson)
        }
    }

    private fun flushLiveStats(countGamePlayed: Boolean) {
        val delta = gameEngine.drainIncrementalStats()
        val snap = gameEngine.snapshot()
        val isEndless = snap.isEndlessMode
        if (delta.shotsFired == 0 && delta.orbsPopped == 0 && delta.cascadeDrops == 0 &&
            delta.specialsUsed == 0 && delta.bossesDefeated == 0 && !isEndless && !countGamePlayed
        ) return
        scope.launch {
            statsFlushMutex.withLock {
                val before = repository.progressFlow.first()
                val bestStreak = bridge.sharedAudio.value.bestStreakDays
                repository.recordIncrementalStats(
                    shotsFired = delta.shotsFired,
                    orbsPopped = delta.orbsPopped,
                    cascadeDrops = delta.cascadeDrops,
                    specialsUsed = delta.specialsUsed,
                    maxCombo = delta.maxCombo,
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
        if (_currentScreen.value == OrbStrikeScreen.GAME) {
            flushLiveStats(countGamePlayed = false)
            persistEndlessRunIfNeeded()
        }
        bridge.onSetInActiveGame(false)
        currentScreenJob?.cancel()
    }
}
