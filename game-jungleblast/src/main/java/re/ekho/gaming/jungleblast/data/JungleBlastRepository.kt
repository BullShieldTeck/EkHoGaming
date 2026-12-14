package re.ekho.gaming.jungleblast.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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

private val Context.jungleBlastGameDataStore: DataStore<Preferences> by preferencesDataStore(name = "jungleblast_game_save")

data class JungleBlastProgress(
    val highestUnlockedLevel: Int = 1,
    val levelStars: Map<Int, Int> = emptyMap(),
    val levelBestScores: Map<Int, Int> = emptyMap(),
    val endlessHighScore: Int = 0,
    val endlessBestWave: Int = 1,
    val totalLinesCleared: Int = 0,
    val totalGemsCollected: Int = 0,
    val totalBlocksPlaced: Int = 0,
    val maxComboEver: Int = 0,
    val perfectClears: Int = 0,
    val selectedThemeId: String = GameThemes.JungleCanopy.id,
    val soundPackOverride: SoundTimbre? = null,
    val gamesPlayed: Int = 0,
    val bossesDefeated: Int = 0,
    val customThemesCreated: Int = 0,
    val tutorialSeen: Boolean = false,
    val savedEndlessRunJson: String = "",
    val pieceRotationEnabled: Boolean = false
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
        if (unlockAllThemes || themeId.startsWith("custom_") || themeId == GameThemes.JungleCanopy.id) return true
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

class JungleBlastRepository(private val context: Context) {

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private object Keys {
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val LEVEL_STARS = stringPreferencesKey("level_stars_csv")
        val LEVEL_SCORES = stringPreferencesKey("level_scores_csv")
        val ENDLESS_HIGH_SCORE = intPreferencesKey("endless_high_score")
        val ENDLESS_BEST_WAVE = intPreferencesKey("endless_best_wave")
        val TOTAL_LINES_CLEARED = intPreferencesKey("total_lines_cleared")
        val TOTAL_GEMS_COLLECTED = intPreferencesKey("total_gems_collected")
        val TOTAL_BLOCKS_PLACED = intPreferencesKey("total_blocks_placed")
        val MAX_COMBO_EVER = intPreferencesKey("max_combo_ever")
        val PERFECT_CLEARS = intPreferencesKey("perfect_clears")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val SOUND_PACK_OVERRIDE = stringPreferencesKey("sound_pack_override")
        val GAMES_PLAYED = intPreferencesKey("games_played")
        val BOSSES_DEFEATED = intPreferencesKey("bosses_defeated")
        val CUSTOM_THEMES_CREATED = intPreferencesKey("custom_themes_created")
        val TUTORIAL_SEEN = booleanPreferencesKey("tutorial_seen")
        val ENDLESS_RUN_JSON = stringPreferencesKey("endless_run_json")
        val PIECE_ROTATION_ENABLED = booleanPreferencesKey("piece_rotation_enabled")
    }

    val progressFlow: Flow<JungleBlastProgress> = context.jungleBlastGameDataStore.data.map { prefs ->
        val packOverride = prefs[Keys.SOUND_PACK_OVERRIDE]?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { SoundTimbre.valueOf(raw) }.getOrNull()
        }
        JungleBlastProgress(
            highestUnlockedLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceIn(1, 120),
            levelStars = parseIntMap(prefs[Keys.LEVEL_STARS]),
            levelBestScores = parseIntMap(prefs[Keys.LEVEL_SCORES]),
            endlessHighScore = prefs[Keys.ENDLESS_HIGH_SCORE] ?: 0,
            endlessBestWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 1,
            totalLinesCleared = prefs[Keys.TOTAL_LINES_CLEARED] ?: 0,
            totalGemsCollected = prefs[Keys.TOTAL_GEMS_COLLECTED] ?: 0,
            totalBlocksPlaced = prefs[Keys.TOTAL_BLOCKS_PLACED] ?: 0,
            maxComboEver = prefs[Keys.MAX_COMBO_EVER] ?: 0,
            perfectClears = prefs[Keys.PERFECT_CLEARS] ?: 0,
            selectedThemeId = prefs[Keys.SELECTED_THEME] ?: GameThemes.JungleCanopy.id,
            soundPackOverride = packOverride,
            gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
            bossesDefeated = prefs[Keys.BOSSES_DEFEATED] ?: 0,
            customThemesCreated = prefs[Keys.CUSTOM_THEMES_CREATED] ?: 0,
            tutorialSeen = prefs[Keys.TUTORIAL_SEEN] ?: false,
            savedEndlessRunJson = prefs[Keys.ENDLESS_RUN_JSON] ?: "",
            pieceRotationEnabled = prefs[Keys.PIECE_ROTATION_ENABLED] ?: false
        )
    }

    val summaryStatsFlow: Flow<GameSummaryStats> = progressFlow.map { it.toSummaryStats() }

    suspend fun recordCampaignVictory(
        levelNumber: Int,
        starsEarned: Int,
        score: Int,
        blocksPlaced: Int,
        linesCleared: Int,
        gemsCollected: Int = 0,
        maxCombo: Int = 1,
        perfectClears: Int = 0,
        isBoss: Boolean = false
    ) {
        context.jungleBlastGameDataStore.edit { prefs ->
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
            prefs[Keys.TOTAL_GEMS_COLLECTED] = (prefs[Keys.TOTAL_GEMS_COLLECTED] ?: 0) + gemsCollected
            prefs[Keys.TOTAL_BLOCKS_PLACED] = (prefs[Keys.TOTAL_BLOCKS_PLACED] ?: 0) + blocksPlaced
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            if (isBoss) {
                prefs[Keys.BOSSES_DEFEATED] = (prefs[Keys.BOSSES_DEFEATED] ?: 0) + 1
            }
            prefs[Keys.MAX_COMBO_EVER] = max(prefs[Keys.MAX_COMBO_EVER] ?: 0, maxCombo)
            prefs[Keys.PERFECT_CLEARS] = (prefs[Keys.PERFECT_CLEARS] ?: 0) + perfectClears
        }
    }

    suspend fun recordEndlessRun(
        score: Int,
        wave: Int,
        blocksPlaced: Int,
        linesCleared: Int,
        gemsCollected: Int = 0,
        maxCombo: Int = 1,
        perfectClears: Int = 0
    ) {
        context.jungleBlastGameDataStore.edit { prefs ->
            val prevBest = prefs[Keys.ENDLESS_HIGH_SCORE] ?: 0
            if (score > prevBest) {
                prefs[Keys.ENDLESS_HIGH_SCORE] = score
            }
            val prevWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 1
            if (wave > prevWave) {
                prefs[Keys.ENDLESS_BEST_WAVE] = wave
            }
            prefs[Keys.TOTAL_LINES_CLEARED] = (prefs[Keys.TOTAL_LINES_CLEARED] ?: 0) + linesCleared
            prefs[Keys.TOTAL_GEMS_COLLECTED] = (prefs[Keys.TOTAL_GEMS_COLLECTED] ?: 0) + gemsCollected
            prefs[Keys.TOTAL_BLOCKS_PLACED] = (prefs[Keys.TOTAL_BLOCKS_PLACED] ?: 0) + blocksPlaced
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            prefs[Keys.MAX_COMBO_EVER] = max(prefs[Keys.MAX_COMBO_EVER] ?: 0, maxCombo)
            prefs[Keys.PERFECT_CLEARS] = (prefs[Keys.PERFECT_CLEARS] ?: 0) + perfectClears
            prefs.remove(Keys.ENDLESS_RUN_JSON)
        }
    }

    suspend fun recordIncrementalStats(
        blocksPlaced: Int,
        linesCleared: Int,
        gemsCollected: Int,
        perfectClears: Int,
        maxCombo: Int,
        bossesDefeated: Int,
        isEndless: Boolean = false,
        endlessScore: Int = 0,
        endlessWave: Int = 1,
        countGamePlayed: Boolean = false
    ) {
        if (blocksPlaced <= 0 && linesCleared <= 0 && gemsCollected <= 0 &&
            perfectClears <= 0 && bossesDefeated <= 0 && !isEndless && !countGamePlayed
        ) return
        context.jungleBlastGameDataStore.edit { prefs ->
            if (blocksPlaced > 0) {
                prefs[Keys.TOTAL_BLOCKS_PLACED] = (prefs[Keys.TOTAL_BLOCKS_PLACED] ?: 0) + blocksPlaced
            }
            if (linesCleared > 0) {
                prefs[Keys.TOTAL_LINES_CLEARED] = (prefs[Keys.TOTAL_LINES_CLEARED] ?: 0) + linesCleared
            }
            if (gemsCollected > 0) {
                prefs[Keys.TOTAL_GEMS_COLLECTED] = (prefs[Keys.TOTAL_GEMS_COLLECTED] ?: 0) + gemsCollected
            }
            if (perfectClears > 0) {
                prefs[Keys.PERFECT_CLEARS] = (prefs[Keys.PERFECT_CLEARS] ?: 0) + perfectClears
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
        context.jungleBlastGameDataStore.edit { prefs -> prefs[Keys.SELECTED_THEME] = themeId }
    }

    suspend fun setSoundPackOverride(timbre: SoundTimbre?) {
        context.jungleBlastGameDataStore.edit { prefs ->
            if (timbre == null) prefs.remove(Keys.SOUND_PACK_OVERRIDE)
            else prefs[Keys.SOUND_PACK_OVERRIDE] = timbre.name
        }
    }

    suspend fun setPieceRotationEnabled(enabled: Boolean) {
        context.jungleBlastGameDataStore.edit { prefs ->
            prefs[Keys.PIECE_ROTATION_ENABLED] = enabled
        }
    }

    suspend fun markCustomThemeCreated() {
        context.jungleBlastGameDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_THEMES_CREATED] = (prefs[Keys.CUSTOM_THEMES_CREATED] ?: 0) + 1
        }
    }

    suspend fun markTutorialSeen() {
        context.jungleBlastGameDataStore.edit { prefs -> prefs[Keys.TUTORIAL_SEEN] = true }
    }

    fun markTutorialSeenAsync() {
        persistScope.launch { markTutorialSeen() }
    }

    suspend fun saveEndlessRunState(runJson: String?) {
        context.jungleBlastGameDataStore.edit { prefs ->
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
        context.jungleBlastGameDataStore.edit { prefs ->
            val keepPack = prefs[Keys.SOUND_PACK_OVERRIDE]
            val keepTutorialSeen = prefs[Keys.TUTORIAL_SEEN] ?: false
            val keepPieceRotation = prefs[Keys.PIECE_ROTATION_ENABLED] ?: false
            prefs.clear()
            if (keepPack != null) {
                prefs[Keys.SOUND_PACK_OVERRIDE] = keepPack
            }
            prefs[Keys.TUTORIAL_SEEN] = keepTutorialSeen
            prefs[Keys.PIECE_ROTATION_ENABLED] = keepPieceRotation
        }
    }

    suspend fun eraseAllSavedData() {
        context.jungleBlastGameDataStore.edit { it.clear() }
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
            put("totalGemsCollected", p.totalGemsCollected)
            put("totalBlocksPlaced", p.totalBlocksPlaced)
            put("maxComboEver", p.maxComboEver)
            put("perfectClears", p.perfectClears)
            put("selectedThemeId", p.selectedThemeId)
            put("soundPackOverride", p.soundPackOverride?.name ?: "")
            put("gamesPlayed", p.gamesPlayed)
            put("bossesDefeated", p.bossesDefeated)
            put("customThemesCreated", p.customThemesCreated)
            put("tutorialSeen", p.tutorialSeen)
            put("endlessRunJson", p.savedEndlessRunJson)
            put("pieceRotationEnabled", p.pieceRotationEnabled)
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

        context.jungleBlastGameDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.HIGHEST_LEVEL] = obj.optInt("highestUnlockedLevel", 1).coerceIn(1, 120)
            if (starsMap.isNotEmpty()) prefs[Keys.LEVEL_STARS] = serializeIntMap(starsMap)
            if (scoresMap.isNotEmpty()) prefs[Keys.LEVEL_SCORES] = serializeIntMap(scoresMap)
            prefs[Keys.ENDLESS_HIGH_SCORE] = obj.optInt("endlessHighScore", 0).coerceAtLeast(0)
            prefs[Keys.ENDLESS_BEST_WAVE] = obj.optInt("endlessBestWave", 1).coerceAtLeast(1)
            prefs[Keys.TOTAL_LINES_CLEARED] = obj.optInt("totalLinesCleared", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_GEMS_COLLECTED] = obj.optInt("totalGemsCollected", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_BLOCKS_PLACED] = obj.optInt("totalBlocksPlaced", 0).coerceAtLeast(0)
            prefs[Keys.MAX_COMBO_EVER] = obj.optInt("maxComboEver", 0).coerceAtLeast(0)
            prefs[Keys.PERFECT_CLEARS] = obj.optInt("perfectClears", 0).coerceAtLeast(0)
            prefs[Keys.SELECTED_THEME] = obj.optString("selectedThemeId", GameThemes.JungleCanopy.id)
                .ifBlank { GameThemes.JungleCanopy.id }
            if (pack != null) prefs[Keys.SOUND_PACK_OVERRIDE] = pack.name
            prefs[Keys.GAMES_PLAYED] = obj.optInt("gamesPlayed", 0).coerceAtLeast(0)
            prefs[Keys.BOSSES_DEFEATED] = obj.optInt("bossesDefeated", 0).coerceAtLeast(0)
            prefs[Keys.CUSTOM_THEMES_CREATED] = obj.optInt("customThemesCreated", 0).coerceAtLeast(0)
            prefs[Keys.TUTORIAL_SEEN] = obj.optBoolean("tutorialSeen", false)
            if (endlessRunJson.isNotBlank()) prefs[Keys.ENDLESS_RUN_JSON] = endlessRunJson
            prefs[Keys.PIECE_ROTATION_ENABLED] = obj.optBoolean("pieceRotationEnabled", false)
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
