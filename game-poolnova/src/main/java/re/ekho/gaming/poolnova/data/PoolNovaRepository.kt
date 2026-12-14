package re.ekho.gaming.poolnova.data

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
import re.ekho.gaming.core.hub.GameSummaryStats
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import kotlin.math.max

private val Context.poolNovaGameDataStore: DataStore<Preferences> by preferencesDataStore(name = "poolnova_game_save")

data class PoolNovaProgress(
    val highestUnlockedLevel: Int = 1,
    val levelStars: Map<Int, Int> = emptyMap(),
    val levelBestScores: Map<Int, Int> = emptyMap(),
    val endlessHighScore: Int = 0,
    val endlessBestWave: Int = 1,
    val totalBallsPocketed: Int = 0,
    val totalEightBallsSunk: Int = 0,
    val totalCleanRacks: Int = 0,
    val totalAiWins: Int = 0,
    val totalTwoPlayerMatches: Int = 0,
    val totalShotsFired: Int = 0,
    val maxComboEver: Int = 0,
    val selectedThemeId: String = GameThemes.PrismApotheosis.id,
    val aimSensitivity: Float = 1.0f,
    val soundPackOverride: SoundTimbre? = null,
    val gamesPlayed: Int = 0,
    val bossesDefeated: Int = 0,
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
        if (unlockAllThemes || themeId.startsWith("custom_") || themeId == GameThemes.PrismApotheosis.id) return true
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

class PoolNovaRepository(private val context: Context) {

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private object Keys {
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val LEVEL_STARS = stringPreferencesKey("level_stars_csv")
        val LEVEL_SCORES = stringPreferencesKey("level_scores_csv")
        val ENDLESS_HIGH_SCORE = intPreferencesKey("endless_high_score")
        val ENDLESS_BEST_WAVE = intPreferencesKey("endless_best_wave")
        val TOTAL_BALLS_POCKETED = intPreferencesKey("total_balls_pocketed")
        val TOTAL_EIGHT_BALLS_SUNK = intPreferencesKey("total_eight_balls_sunk")
        val TOTAL_CLEAN_RACKS = intPreferencesKey("total_clean_racks")
        val TOTAL_AI_WINS = intPreferencesKey("total_ai_wins")
        val TOTAL_TWO_PLAYER_MATCHES = intPreferencesKey("total_two_player_matches")
        val TOTAL_SHOTS_FIRED = intPreferencesKey("total_shots_fired")
        val MAX_COMBO_EVER = intPreferencesKey("max_combo_ever")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val AIM_SENSITIVITY = floatPreferencesKey("aim_sensitivity")
        val SOUND_PACK_OVERRIDE = stringPreferencesKey("sound_pack_override")
        val GAMES_PLAYED = intPreferencesKey("games_played")
        val BOSSES_DEFEATED = intPreferencesKey("bosses_defeated")
        val CUSTOM_THEMES_CREATED = intPreferencesKey("custom_themes_created")
        val TUTORIAL_SEEN = booleanPreferencesKey("tutorial_seen")
        val ENDLESS_RUN_JSON = stringPreferencesKey("endless_run_json")
    }

    val progressFlow: Flow<PoolNovaProgress> = context.poolNovaGameDataStore.data.map { prefs ->
        val packOverride = prefs[Keys.SOUND_PACK_OVERRIDE]?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { SoundTimbre.valueOf(raw) }.getOrNull()
        }
        PoolNovaProgress(
            highestUnlockedLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceIn(1, 120),
            levelStars = parseIntMap(prefs[Keys.LEVEL_STARS]),
            levelBestScores = parseIntMap(prefs[Keys.LEVEL_SCORES]),
            endlessHighScore = prefs[Keys.ENDLESS_HIGH_SCORE] ?: 0,
            endlessBestWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 1,
            totalBallsPocketed = prefs[Keys.TOTAL_BALLS_POCKETED] ?: 0,
            totalEightBallsSunk = prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] ?: 0,
            totalCleanRacks = prefs[Keys.TOTAL_CLEAN_RACKS] ?: 0,
            totalAiWins = prefs[Keys.TOTAL_AI_WINS] ?: 0,
            totalTwoPlayerMatches = prefs[Keys.TOTAL_TWO_PLAYER_MATCHES] ?: 0,
            totalShotsFired = prefs[Keys.TOTAL_SHOTS_FIRED] ?: 0,
            maxComboEver = prefs[Keys.MAX_COMBO_EVER] ?: 0,
            selectedThemeId = prefs[Keys.SELECTED_THEME] ?: GameThemes.PrismApotheosis.id,
            aimSensitivity = (prefs[Keys.AIM_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 2.0f),
            soundPackOverride = packOverride,
            gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
            bossesDefeated = prefs[Keys.BOSSES_DEFEATED] ?: 0,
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
        shotsFired: Int,
        ballsPocketed: Int,
        eightBallsSunk: Int = 1,
        cleanRack: Boolean = false,
        aiWin: Boolean = false,
        maxCombo: Int = 1,
        isBoss: Boolean = false
    ) {
        context.poolNovaGameDataStore.edit { prefs ->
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

            prefs[Keys.TOTAL_BALLS_POCKETED] = (prefs[Keys.TOTAL_BALLS_POCKETED] ?: 0) + ballsPocketed
            prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] = (prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] ?: 0) + eightBallsSunk
            if (cleanRack) {
                prefs[Keys.TOTAL_CLEAN_RACKS] = (prefs[Keys.TOTAL_CLEAN_RACKS] ?: 0) + 1
            }
            if (aiWin) {
                prefs[Keys.TOTAL_AI_WINS] = (prefs[Keys.TOTAL_AI_WINS] ?: 0) + 1
            }
            prefs[Keys.TOTAL_SHOTS_FIRED] = (prefs[Keys.TOTAL_SHOTS_FIRED] ?: 0) + shotsFired
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            if (isBoss) {
                prefs[Keys.BOSSES_DEFEATED] = (prefs[Keys.BOSSES_DEFEATED] ?: 0) + 1
            }
            prefs[Keys.MAX_COMBO_EVER] = max(prefs[Keys.MAX_COMBO_EVER] ?: 0, maxCombo)
        }
    }

    suspend fun recordEndlessRun(
        score: Int,
        wave: Int,
        shotsFired: Int,
        ballsPocketed: Int,
        eightBallsSunk: Int = 0,
        cleanRacks: Int = 0,
        aiWins: Int = 0,
        maxCombo: Int = 1
    ) {
        context.poolNovaGameDataStore.edit { prefs ->
            val prevBest = prefs[Keys.ENDLESS_HIGH_SCORE] ?: 0
            if (score > prevBest) {
                prefs[Keys.ENDLESS_HIGH_SCORE] = score
            }
            val prevWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 1
            if (wave > prevWave) {
                prefs[Keys.ENDLESS_BEST_WAVE] = wave
            }
            prefs[Keys.TOTAL_BALLS_POCKETED] = (prefs[Keys.TOTAL_BALLS_POCKETED] ?: 0) + ballsPocketed
            prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] = (prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] ?: 0) + eightBallsSunk
            prefs[Keys.TOTAL_CLEAN_RACKS] = (prefs[Keys.TOTAL_CLEAN_RACKS] ?: 0) + cleanRacks
            prefs[Keys.TOTAL_AI_WINS] = (prefs[Keys.TOTAL_AI_WINS] ?: 0) + aiWins
            prefs[Keys.TOTAL_SHOTS_FIRED] = (prefs[Keys.TOTAL_SHOTS_FIRED] ?: 0) + shotsFired
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            prefs[Keys.MAX_COMBO_EVER] = max(prefs[Keys.MAX_COMBO_EVER] ?: 0, maxCombo)
            prefs.remove(Keys.ENDLESS_RUN_JSON)
        }
    }

    suspend fun recordTwoPlayerMatch(
        shotsFired: Int,
        ballsPocketed: Int,
        eightBallsSunk: Int = 1
    ) {
        context.poolNovaGameDataStore.edit { prefs ->
            prefs[Keys.TOTAL_TWO_PLAYER_MATCHES] = (prefs[Keys.TOTAL_TWO_PLAYER_MATCHES] ?: 0) + 1
            prefs[Keys.TOTAL_SHOTS_FIRED] = (prefs[Keys.TOTAL_SHOTS_FIRED] ?: 0) + shotsFired
            prefs[Keys.TOTAL_BALLS_POCKETED] = (prefs[Keys.TOTAL_BALLS_POCKETED] ?: 0) + ballsPocketed
            prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] = (prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] ?: 0) + eightBallsSunk
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
        }
    }

    suspend fun recordIncrementalStats(
        shotsFired: Int,
        ballsPocketed: Int,
        eightBallsSunk: Int,
        cleanRacks: Int,
        aiWins: Int,
        twoPlayerMatches: Int = 0,
        maxCombo: Int,
        bossesDefeated: Int,
        isEndless: Boolean = false,
        endlessScore: Int = 0,
        endlessWave: Int = 1,
        countGamePlayed: Boolean = false
    ) {
        if (shotsFired <= 0 && ballsPocketed <= 0 && eightBallsSunk <= 0 &&
            cleanRacks <= 0 && aiWins <= 0 && twoPlayerMatches <= 0 &&
            bossesDefeated <= 0 && !isEndless && !countGamePlayed
        ) return
        context.poolNovaGameDataStore.edit { prefs ->
            if (shotsFired > 0) {
                prefs[Keys.TOTAL_SHOTS_FIRED] = (prefs[Keys.TOTAL_SHOTS_FIRED] ?: 0) + shotsFired
            }
            if (ballsPocketed > 0) {
                prefs[Keys.TOTAL_BALLS_POCKETED] = (prefs[Keys.TOTAL_BALLS_POCKETED] ?: 0) + ballsPocketed
            }
            if (eightBallsSunk > 0) {
                prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] = (prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] ?: 0) + eightBallsSunk
            }
            if (cleanRacks > 0) {
                prefs[Keys.TOTAL_CLEAN_RACKS] = (prefs[Keys.TOTAL_CLEAN_RACKS] ?: 0) + cleanRacks
            }
            if (aiWins > 0) {
                prefs[Keys.TOTAL_AI_WINS] = (prefs[Keys.TOTAL_AI_WINS] ?: 0) + aiWins
            }
            if (twoPlayerMatches > 0) {
                prefs[Keys.TOTAL_TWO_PLAYER_MATCHES] = (prefs[Keys.TOTAL_TWO_PLAYER_MATCHES] ?: 0) + twoPlayerMatches
            }
            if (bossesDefeated > 0) {
                prefs[Keys.BOSSES_DEFEATED] = (prefs[Keys.BOSSES_DEFEATED] ?: 0) + bossesDefeated
            }
            prefs[Keys.MAX_COMBO_EVER] = max(prefs[Keys.MAX_COMBO_EVER] ?: 0, maxCombo)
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
            if (countGamePlayed) {
                prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            }
        }
    }

    suspend fun selectTheme(themeId: String) {
        context.poolNovaGameDataStore.edit { prefs -> prefs[Keys.SELECTED_THEME] = themeId }
    }

    suspend fun setAimSensitivity(value: Float) {
        context.poolNovaGameDataStore.edit { prefs ->
            prefs[Keys.AIM_SENSITIVITY] = value.coerceIn(0.5f, 2.0f)
        }
    }

    suspend fun setSoundPackOverride(timbre: SoundTimbre?) {
        context.poolNovaGameDataStore.edit { prefs ->
            if (timbre == null) prefs.remove(Keys.SOUND_PACK_OVERRIDE)
            else prefs[Keys.SOUND_PACK_OVERRIDE] = timbre.name
        }
    }

    suspend fun markCustomThemeCreated() {
        context.poolNovaGameDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_THEMES_CREATED] = (prefs[Keys.CUSTOM_THEMES_CREATED] ?: 0) + 1
        }
    }

    suspend fun markTutorialSeen() {
        context.poolNovaGameDataStore.edit { prefs -> prefs[Keys.TUTORIAL_SEEN] = true }
    }

    fun markTutorialSeenAsync() {
        persistScope.launch { markTutorialSeen() }
    }

    suspend fun saveEndlessRunState(runJson: String?) {
        context.poolNovaGameDataStore.edit { prefs ->
            if (runJson.isNullOrBlank()) {
                prefs.remove(Keys.ENDLESS_RUN_JSON)
            } else {
                prefs[Keys.ENDLESS_RUN_JSON] = runJson
            }
        }
    }

    fun saveEndlessRunStateAsync(runJson: String?) {
        persistScope.launch { saveEndlessRunState(runJson) }
    }

    suspend fun resetProgressKeepSettings() {
        context.poolNovaGameDataStore.edit { prefs ->
            val keepPack = prefs[Keys.SOUND_PACK_OVERRIDE]
            val keepAimSensitivity = prefs[Keys.AIM_SENSITIVITY] ?: 1.0f
            val keepTutorialSeen = prefs[Keys.TUTORIAL_SEEN] ?: false
            prefs.clear()
            if (keepPack != null) {
                prefs[Keys.SOUND_PACK_OVERRIDE] = keepPack
            }
            prefs[Keys.AIM_SENSITIVITY] = keepAimSensitivity
            prefs[Keys.TUTORIAL_SEEN] = keepTutorialSeen
        }
    }

    suspend fun eraseAllSavedData() {
        context.poolNovaGameDataStore.edit { it.clear() }
    }

    suspend fun exportStateJson(): JSONObject {
        val p = progressFlow.first()
        return JSONObject().apply {
            put("highestUnlockedLevel", p.highestUnlockedLevel)
            put("levelStarsCsv", serializeIntMap(p.levelStars))
            put("levelBestScoresCsv", serializeIntMap(p.levelBestScores))
            put("endlessHighScore", p.endlessHighScore)
            put("endlessBestWave", p.endlessBestWave)
            put("totalBallsPocketed", p.totalBallsPocketed)
            put("totalEightBallsSunk", p.totalEightBallsSunk)
            put("totalCleanRacks", p.totalCleanRacks)
            put("totalAiWins", p.totalAiWins)
            put("totalTwoPlayerMatches", p.totalTwoPlayerMatches)
            put("totalShotsFired", p.totalShotsFired)
            put("maxComboEver", p.maxComboEver)
            put("selectedThemeId", p.selectedThemeId)
            put("aimSensitivity", p.aimSensitivity.toDouble())
            put("soundPackOverride", p.soundPackOverride?.name ?: "")
            put("gamesPlayed", p.gamesPlayed)
            put("bossesDefeated", p.bossesDefeated)
            put("customThemesCreated", p.customThemesCreated)
            put("tutorialSeen", p.tutorialSeen)
            put("endlessRunJson", p.savedEndlessRunJson)
        }
    }

    suspend fun importStateJson(obj: JSONObject) {
        val starsMap = parseIntMap(obj.optString("levelStarsCsv", ""))
        val scoresMap = parseIntMap(obj.optString("levelBestScoresCsv", ""))
        val packRaw = obj.optString("soundPackOverride", "").trim()
        val pack = packRaw.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { SoundTimbre.valueOf(raw) }.getOrNull()
        }
        val endlessRunJson = obj.optString("endlessRunJson", "").trim()

        context.poolNovaGameDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.HIGHEST_LEVEL] = obj.optInt("highestUnlockedLevel", 1).coerceIn(1, 120)
            if (starsMap.isNotEmpty()) prefs[Keys.LEVEL_STARS] = serializeIntMap(starsMap)
            if (scoresMap.isNotEmpty()) prefs[Keys.LEVEL_SCORES] = serializeIntMap(scoresMap)
            prefs[Keys.ENDLESS_HIGH_SCORE] = obj.optInt("endlessHighScore", 0).coerceAtLeast(0)
            prefs[Keys.ENDLESS_BEST_WAVE] = obj.optInt("endlessBestWave", 1).coerceAtLeast(1)
            prefs[Keys.TOTAL_BALLS_POCKETED] = obj.optInt("totalBallsPocketed", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_EIGHT_BALLS_SUNK] = obj.optInt("totalEightBallsSunk", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_CLEAN_RACKS] = obj.optInt("totalCleanRacks", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_AI_WINS] = obj.optInt("totalAiWins", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_TWO_PLAYER_MATCHES] = obj.optInt("totalTwoPlayerMatches", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_SHOTS_FIRED] = obj.optInt("totalShotsFired", 0).coerceAtLeast(0)
            prefs[Keys.MAX_COMBO_EVER] = obj.optInt("maxComboEver", 0).coerceAtLeast(0)
            prefs[Keys.SELECTED_THEME] = obj.optString("selectedThemeId", GameThemes.PrismApotheosis.id)
                .ifBlank { GameThemes.PrismApotheosis.id }
            prefs[Keys.AIM_SENSITIVITY] = obj.optDouble("aimSensitivity", 1.0).toFloat().coerceIn(0.5f, 2.0f)
            if (pack != null) prefs[Keys.SOUND_PACK_OVERRIDE] = pack.name
            prefs[Keys.GAMES_PLAYED] = obj.optInt("gamesPlayed", 0).coerceAtLeast(0)
            prefs[Keys.BOSSES_DEFEATED] = obj.optInt("bossesDefeated", 0).coerceAtLeast(0)
            prefs[Keys.CUSTOM_THEMES_CREATED] = obj.optInt("customThemesCreated", 0).coerceAtLeast(0)
            prefs[Keys.TUTORIAL_SEEN] = obj.optBoolean("tutorialSeen", false)
            if (endlessRunJson.isNotBlank()) prefs[Keys.ENDLESS_RUN_JSON] = endlessRunJson
        }
    }

    private fun parseIntMap(raw: String?): Map<Int, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = mutableMapOf<Int, Int>()
        raw.split(";", ",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val k = parts[0].toIntOrNull()
                val v = parts[1].toIntOrNull()
                if (k != null && v != null) result[k] = v
            }
        }
        return result
    }

    private fun serializeIntMap(map: Map<Int, Int>): String =
        map.entries.sortedBy { it.key }.joinToString(";") { "${it.key}:${it.value}" }
}
