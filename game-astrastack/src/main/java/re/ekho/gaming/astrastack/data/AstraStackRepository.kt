package re.ekho.gaming.astrastack.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONObject
import re.ekho.gaming.core.data.ControlMode
import re.ekho.gaming.core.hub.GameSummaryStats
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import kotlin.math.max

private val Context.astraGameDataStore: DataStore<Preferences> by preferencesDataStore(name = "ekho_game_astrastack_save")

data class AstraStackProgress(
    val highestUnlockedLevel: Int = 1,
    val levelStars: Map<Int, Int> = emptyMap(),
    val levelBestScores: Map<Int, Int> = emptyMap(),
    val endlessHighScore: Int = 0,
    val endlessBestWave: Int = 1,
    val totalLinesCleared: Int = 0,
    val totalQuadsCleared: Int = 0,
    val selectedThemeId: String = GameThemes.NeonCyber.id,
    val touchSensitivity: Float = 1.0f,
    val controlMode: ControlMode = ControlMode.TOUCH,
    val tiltSensitivity: Float = 1.0f,
    val soundPackOverride: SoundTimbre? = null,
    val gamesPlayed: Int = 0,
    val bossesDefeated: Int = 0,
    val maxComboEver: Int = 0,
    val totalPowerUpsCollected: Int = 0,
    val customThemesCreated: Int = 0,
    val tutorialSeen: Boolean = false,
    val savedEndlessRunJson: String = ""
) {
    val totalStars: Int
        get() = levelStars.values.sum()

    val savedEndlessWave: Int
        get() = runCatching {
            if (savedEndlessRunJson.isBlank()) 0
            else JSONObject(savedEndlessRunJson).optInt("endlessWave", 0)
        }.getOrDefault(0)

    val savedEndlessScore: Int
        get() = runCatching {
            if (savedEndlessRunJson.isBlank()) 0
            else JSONObject(savedEndlessRunJson).optInt("score", 0)
        }.getOrDefault(0)

    val hasSavedEndlessRun: Boolean
        get() = savedEndlessWave > 0

    fun isThemeUnlocked(themeId: String, unlockAllThemes: Boolean = false): Boolean {
        if (unlockAllThemes || themeId.startsWith("custom_")) return true
        val theme = GameThemes.byId(themeId)
        return totalStars >= theme.requiredStars
    }

    fun toSummaryStats(bestStreakDays: Int = 1): GameSummaryStats = GameSummaryStats(
        totalStars = totalStars,
        maxStars = 360,
        highestUnlockedLevel = highestUnlockedLevel,
        endlessHighScore = endlessHighScore,
        unlockedBadges = BadgeCatalog.unlockedIds(this, bestStreakDays).size,
        totalBadges = BadgeCatalog.all.size,
        gamesPlayed = gamesPlayed,
        campaignScoreSum = levelBestScores.values.sum(),
        endlessBestWave = endlessBestWave
    )
}

class AstraStackRepository(private val context: Context) {

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private object Keys {
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val LEVEL_STARS = stringPreferencesKey("level_stars_csv")
        val LEVEL_SCORES = stringPreferencesKey("level_scores_csv")
        val ENDLESS_HIGH_SCORE = intPreferencesKey("endless_high_score")
        val ENDLESS_BEST_WAVE = intPreferencesKey("endless_best_wave")
        val TOTAL_LINES_CLEARED = intPreferencesKey("total_lines_cleared")
        val TOTAL_QUADS_CLEARED = intPreferencesKey("total_quads_cleared")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val TOUCH_SENSITIVITY = floatPreferencesKey("touch_sensitivity")
        val CONTROL_MODE = stringPreferencesKey("control_mode")
        val TILT_SENSITIVITY = floatPreferencesKey("tilt_sensitivity")
        val SOUND_PACK_OVERRIDE = stringPreferencesKey("sound_pack_override")
        val GAMES_PLAYED = intPreferencesKey("games_played")
        val BOSSES_DEFEATED = intPreferencesKey("bosses_defeated")
        val MAX_COMBO_EVER = intPreferencesKey("max_combo_ever")
        val POWERUPS_COLLECTED = intPreferencesKey("total_powerups_collected")
        val CUSTOM_THEMES_CREATED = intPreferencesKey("custom_themes_created")
        val TUTORIAL_SEEN = booleanPreferencesKey("tutorial_seen")
        val ENDLESS_RUN_JSON = stringPreferencesKey("endless_run_json")
    }

    val progressFlow: Flow<AstraStackProgress> = context.astraGameDataStore.data.map { prefs ->
        val controlMode = runCatching {
            ControlMode.valueOf(prefs[Keys.CONTROL_MODE] ?: ControlMode.TOUCH.name)
        }.getOrDefault(ControlMode.TOUCH)
        val packOverride = prefs[Keys.SOUND_PACK_OVERRIDE]?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { SoundTimbre.valueOf(raw) }.getOrNull()
        }

        AstraStackProgress(
            highestUnlockedLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceIn(1, 120),
            levelStars = parseIntMap(prefs[Keys.LEVEL_STARS]),
            levelBestScores = parseIntMap(prefs[Keys.LEVEL_SCORES]),
            endlessHighScore = prefs[Keys.ENDLESS_HIGH_SCORE] ?: 0,
            endlessBestWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 1,
            totalLinesCleared = prefs[Keys.TOTAL_LINES_CLEARED] ?: 0,
            totalQuadsCleared = prefs[Keys.TOTAL_QUADS_CLEARED] ?: 0,
            selectedThemeId = prefs[Keys.SELECTED_THEME] ?: GameThemes.NeonCyber.id,
            touchSensitivity = (prefs[Keys.TOUCH_SENSITIVITY] ?: 1.0f).coerceIn(0.6f, 1.8f),
            controlMode = controlMode,
            tiltSensitivity = (prefs[Keys.TILT_SENSITIVITY] ?: 1.0f).coerceIn(0.6f, 1.8f),
            soundPackOverride = packOverride,
            gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
            bossesDefeated = prefs[Keys.BOSSES_DEFEATED] ?: 0,
            maxComboEver = prefs[Keys.MAX_COMBO_EVER] ?: 0,
            totalPowerUpsCollected = prefs[Keys.POWERUPS_COLLECTED] ?: 0,
            customThemesCreated = prefs[Keys.CUSTOM_THEMES_CREATED] ?: 0,
            tutorialSeen = prefs[Keys.TUTORIAL_SEEN] ?: false,
            savedEndlessRunJson = prefs[Keys.ENDLESS_RUN_JSON] ?: ""
        )
    }

    val summaryStatsFlow: Flow<GameSummaryStats> = progressFlow.map { it.toSummaryStats() }

    suspend fun recordCampaignVictory(
        levelNumber: Int,
        starsEarned: Int,
        score: Int,
        linesCleared: Int,
        quadsCleared: Int,
        maxCombo: Int = 1,
        powerUpsCollected: Int = 0,
        isBoss: Boolean = false
    ) {
        context.astraGameDataStore.edit { prefs ->
            val currentMax = prefs[Keys.HIGHEST_LEVEL] ?: 1
            if (levelNumber >= currentMax && levelNumber < 120) {
                prefs[Keys.HIGHEST_LEVEL] = levelNumber + 1
            }
            val starsMap = parseIntMap(prefs[Keys.LEVEL_STARS]).toMutableMap()
            val prevStars = starsMap[levelNumber] ?: 0
            if (starsEarned > prevStars) {
                starsMap[levelNumber] = starsEarned.coerceIn(1, 3)
            }
            prefs[Keys.LEVEL_STARS] = serializeIntMap(starsMap)

            val scoresMap = parseIntMap(prefs[Keys.LEVEL_SCORES]).toMutableMap()
            val prevScore = scoresMap[levelNumber] ?: 0
            if (score > prevScore) {
                scoresMap[levelNumber] = score
            }
            prefs[Keys.LEVEL_SCORES] = serializeIntMap(scoresMap)

            prefs[Keys.TOTAL_LINES_CLEARED] = (prefs[Keys.TOTAL_LINES_CLEARED] ?: 0) + linesCleared
            prefs[Keys.TOTAL_QUADS_CLEARED] = (prefs[Keys.TOTAL_QUADS_CLEARED] ?: 0) + quadsCleared
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            if (isBoss) {
                prefs[Keys.BOSSES_DEFEATED] = (prefs[Keys.BOSSES_DEFEATED] ?: 0) + 1
            }
            prefs[Keys.MAX_COMBO_EVER] = max(prefs[Keys.MAX_COMBO_EVER] ?: 0, maxCombo)
            prefs[Keys.POWERUPS_COLLECTED] = (prefs[Keys.POWERUPS_COLLECTED] ?: 0) + powerUpsCollected
            prefs.remove(Keys.ENDLESS_RUN_JSON)
        }
    }

    suspend fun recordEndlessRun(
        score: Int,
        wave: Int,
        linesCleared: Int,
        quadsCleared: Int,
        maxCombo: Int = 1,
        powerUpsCollected: Int = 0
    ) {
        context.astraGameDataStore.edit { prefs ->
            val prevBest = prefs[Keys.ENDLESS_HIGH_SCORE] ?: 0
            if (score > prevBest) {
                prefs[Keys.ENDLESS_HIGH_SCORE] = score
            }
            val prevWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 1
            if (wave > prevWave) {
                prefs[Keys.ENDLESS_BEST_WAVE] = wave
            }
            prefs[Keys.TOTAL_LINES_CLEARED] = (prefs[Keys.TOTAL_LINES_CLEARED] ?: 0) + linesCleared
            prefs[Keys.TOTAL_QUADS_CLEARED] = (prefs[Keys.TOTAL_QUADS_CLEARED] ?: 0) + quadsCleared
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            prefs[Keys.MAX_COMBO_EVER] = max(prefs[Keys.MAX_COMBO_EVER] ?: 0, maxCombo)
            prefs[Keys.POWERUPS_COLLECTED] = (prefs[Keys.POWERUPS_COLLECTED] ?: 0) + powerUpsCollected
            prefs.remove(Keys.ENDLESS_RUN_JSON)
        }
    }

    suspend fun recordIncrementalStats(
        linesClearedDelta: Int,
        quadsDelta: Int,
        maxCombo: Int,
        powerUpsDelta: Int,
        bossesDefeatedDelta: Int,
        isEndless: Boolean,
        endlessScore: Int,
        endlessWave: Int,
        countAsGamePlayed: Boolean
    ) {
        if (linesClearedDelta <= 0 &&
            quadsDelta <= 0 &&
            powerUpsDelta <= 0 &&
            bossesDefeatedDelta <= 0 &&
            maxCombo <= 0 &&
            !isEndless &&
            !countAsGamePlayed
        ) return

        context.astraGameDataStore.edit { prefs ->
            if (linesClearedDelta > 0) {
                prefs[Keys.TOTAL_LINES_CLEARED] = (prefs[Keys.TOTAL_LINES_CLEARED] ?: 0) + linesClearedDelta
            }
            if (quadsDelta > 0) {
                prefs[Keys.TOTAL_QUADS_CLEARED] = (prefs[Keys.TOTAL_QUADS_CLEARED] ?: 0) + quadsDelta
            }
            if (powerUpsDelta > 0) {
                prefs[Keys.POWERUPS_COLLECTED] = (prefs[Keys.POWERUPS_COLLECTED] ?: 0) + powerUpsDelta
            }
            if (bossesDefeatedDelta > 0) {
                prefs[Keys.BOSSES_DEFEATED] = (prefs[Keys.BOSSES_DEFEATED] ?: 0) + bossesDefeatedDelta
            }
            if (maxCombo > 0) {
                prefs[Keys.MAX_COMBO_EVER] = max(prefs[Keys.MAX_COMBO_EVER] ?: 0, maxCombo)
            }
            if (isEndless) {
                val prevBest = prefs[Keys.ENDLESS_HIGH_SCORE] ?: 0
                if (endlessScore > prevBest) {
                    prefs[Keys.ENDLESS_HIGH_SCORE] = endlessScore
                }
                val prevWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 1
                if (endlessWave > prevWave) {
                    prefs[Keys.ENDLESS_BEST_WAVE] = endlessWave
                }
            }
            if (countAsGamePlayed) {
                prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            }
        }
    }

    suspend fun recordCustomThemeCreated() {
        context.astraGameDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_THEMES_CREATED] = (prefs[Keys.CUSTOM_THEMES_CREATED] ?: 0) + 1
        }
    }

    suspend fun selectTheme(themeId: String) {
        context.astraGameDataStore.edit { prefs -> prefs[Keys.SELECTED_THEME] = themeId }
    }

    suspend fun setTouchSensitivity(sensitivity: Float) {
        context.astraGameDataStore.edit { prefs -> prefs[Keys.TOUCH_SENSITIVITY] = sensitivity }
    }

    suspend fun setControlMode(mode: ControlMode) {
        context.astraGameDataStore.edit { prefs -> prefs[Keys.CONTROL_MODE] = mode.name }
    }

    suspend fun setTiltSensitivity(sensitivity: Float) {
        context.astraGameDataStore.edit { prefs -> prefs[Keys.TILT_SENSITIVITY] = sensitivity }
    }

    suspend fun setSoundPackOverride(timbre: SoundTimbre?) {
        context.astraGameDataStore.edit { prefs ->
            if (timbre == null) {
                prefs.remove(Keys.SOUND_PACK_OVERRIDE)
            } else {
                prefs[Keys.SOUND_PACK_OVERRIDE] = timbre.name
            }
        }
    }

    suspend fun saveEndlessRunState(json: String?) {
        context.astraGameDataStore.edit { prefs ->
            if (json.isNullOrBlank()) {
                prefs.remove(Keys.ENDLESS_RUN_JSON)
            } else {
                prefs[Keys.ENDLESS_RUN_JSON] = json
            }
        }
    }

    fun saveEndlessRunStateAsync(json: String?) {
        persistScope.launch {
            saveEndlessRunState(json)
        }
    }

    suspend fun markTutorialSeen() {
        context.astraGameDataStore.edit { prefs ->
            prefs[Keys.TUTORIAL_SEEN] = true
        }
    }

    fun markTutorialSeenAsync() {
        persistScope.launch { markTutorialSeen() }
    }

    suspend fun resetProgressKeepSettings() {
        context.astraGameDataStore.edit { prefs ->
            val keepControl = prefs[Keys.CONTROL_MODE] ?: ControlMode.TOUCH.name
            val keepTouch = prefs[Keys.TOUCH_SENSITIVITY] ?: 1.0f
            val keepTilt = prefs[Keys.TILT_SENSITIVITY] ?: 1.0f
            val keepPack = prefs[Keys.SOUND_PACK_OVERRIDE]
            val keepTutorialSeen = prefs[Keys.TUTORIAL_SEEN] ?: false
            prefs.clear()
            prefs[Keys.CONTROL_MODE] = keepControl
            prefs[Keys.TOUCH_SENSITIVITY] = keepTouch
            prefs[Keys.TILT_SENSITIVITY] = keepTilt
            if (keepPack != null) {
                prefs[Keys.SOUND_PACK_OVERRIDE] = keepPack
            }
            prefs[Keys.TUTORIAL_SEEN] = keepTutorialSeen
        }
    }

    suspend fun eraseAllSavedData() {
        context.astraGameDataStore.edit { prefs -> prefs.clear() }
    }

    suspend fun exportStateJson(): JSONObject {
        val p = progressFlow.first()
        return JSONObject().apply {
            put("highestUnlockedLevel", p.highestUnlockedLevel)
            put("levelStarsCsv", serializeIntMap(p.levelStars))
            put("levelBestScoresCsv", serializeIntMap(p.levelBestScores))
            put("endlessHighScore", p.endlessHighScore)
            put("endlessBestWave", p.endlessBestWave)
            put("totalLinesCleared", p.totalLinesCleared)
            put("totalQuadsCleared", p.totalQuadsCleared)
            put("selectedThemeId", p.selectedThemeId)
            put("touchSensitivity", p.touchSensitivity.toDouble())
            put("controlMode", p.controlMode.name)
            put("tiltSensitivity", p.tiltSensitivity.toDouble())
            put("soundPackOverride", p.soundPackOverride?.name ?: "")
            put("gamesPlayed", p.gamesPlayed)
            put("bossesDefeated", p.bossesDefeated)
            put("maxComboEver", p.maxComboEver)
            put("totalPowerUpsCollected", p.totalPowerUpsCollected)
            put("customThemesCreated", p.customThemesCreated)
            put("tutorialSeen", p.tutorialSeen)
            if (p.savedEndlessRunJson.isNotBlank()) {
                put("endlessRunJson", p.savedEndlessRunJson)
            }
        }
    }

    suspend fun importStateJson(obj: JSONObject) {
        val controlMode = runCatching {
            ControlMode.valueOf(obj.optString("controlMode", ControlMode.TOUCH.name))
        }.getOrDefault(ControlMode.TOUCH)
        val starsMap = parseIntMap(obj.optString("levelStarsCsv", ""))
        val scoresMap = parseIntMap(obj.optString("levelBestScoresCsv", ""))
        val packOverride = obj.optString("soundPackOverride", "").takeIf { it.isNotBlank() }?.let {
            runCatching { SoundTimbre.valueOf(it) }.getOrNull()
        }
        context.astraGameDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.HIGHEST_LEVEL] = obj.optInt("highestUnlockedLevel", 1).coerceIn(1, 120)
            prefs[Keys.LEVEL_STARS] = serializeIntMap(starsMap)
            prefs[Keys.LEVEL_SCORES] = serializeIntMap(scoresMap)
            prefs[Keys.ENDLESS_HIGH_SCORE] = obj.optInt("endlessHighScore", 0).coerceAtLeast(0)
            prefs[Keys.ENDLESS_BEST_WAVE] = obj.optInt("endlessBestWave", 1).coerceAtLeast(1)
            prefs[Keys.TOTAL_LINES_CLEARED] = obj.optInt("totalLinesCleared", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_QUADS_CLEARED] = obj.optInt("totalQuadsCleared", 0).coerceAtLeast(0)
            prefs[Keys.SELECTED_THEME] = obj.optString("selectedThemeId", GameThemes.NeonCyber.id).ifBlank { GameThemes.NeonCyber.id }
            prefs[Keys.TOUCH_SENSITIVITY] = obj.optDouble("touchSensitivity", 1.0).toFloat().coerceIn(0.6f, 1.8f)
            prefs[Keys.CONTROL_MODE] = controlMode.name
            prefs[Keys.TILT_SENSITIVITY] = obj.optDouble("tiltSensitivity", 1.0).toFloat().coerceIn(0.6f, 1.8f)
            if (packOverride != null) {
                prefs[Keys.SOUND_PACK_OVERRIDE] = packOverride.name
            }
            prefs[Keys.GAMES_PLAYED] = obj.optInt("gamesPlayed", 0).coerceAtLeast(0)
            prefs[Keys.BOSSES_DEFEATED] = obj.optInt("bossesDefeated", 0).coerceAtLeast(0)
            prefs[Keys.MAX_COMBO_EVER] = obj.optInt("maxComboEver", 0).coerceAtLeast(0)
            prefs[Keys.POWERUPS_COLLECTED] = obj.optInt("totalPowerUpsCollected", 0).coerceAtLeast(0)
            prefs[Keys.CUSTOM_THEMES_CREATED] = obj.optInt("customThemesCreated", 0).coerceAtLeast(0)
            prefs[Keys.TUTORIAL_SEEN] = obj.optBoolean("tutorialSeen", false)
            val savedRun = obj.optString("endlessRunJson", "")
            if (savedRun.isNotBlank()) {
                prefs[Keys.ENDLESS_RUN_JSON] = savedRun
            }
        }
    }

    private fun parseIntMap(raw: String?): Map<Int, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val k = parts[0].toIntOrNull()
                val v = parts[1].toIntOrNull()
                if (k != null && v != null) k to v else null
            } else null
        }.toMap()
    }

    private fun serializeIntMap(map: Map<Int, Int>): String {
        return map.entries.sortedBy { it.key }.joinToString(";") { "${it.key}:${it.value}" }
    }
}
