package re.ekho.gaming.gridduel.data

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

private val Context.gridDuelGameDataStore: DataStore<Preferences> by preferencesDataStore(name = "gridduel_game_save")

data class GridDuelProgress(
    val highestUnlockedLevel: Int = 1,
    val levelStars: Map<Int, Int> = emptyMap(),
    val levelBestScores: Map<Int, Int> = emptyMap(),
    val endlessHighScore: Int = 0,
    val endlessBestWave: Int = 1,
    val totalDuelsPlayed: Int = 0,
    val totalWins: Int = 0,
    val totalMovesPlaced: Int = 0,
    val totalThreeInRowWins: Int = 0,
    val totalFourInRowWins: Int = 0,
    val totalPerfectBlocks: Int = 0,
    val bestWinStreak: Int = 0,
    val selectedThemeId: String = GameThemes.ObsidianGlass.id,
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
        if (unlockAllThemes || themeId.startsWith("custom_") || themeId == GameThemes.ObsidianGlass.id) return true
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

class GridDuelRepository(private val context: Context) {

    private val persistScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private object Keys {
        val HIGHEST_LEVEL = intPreferencesKey("highest_level")
        val LEVEL_STARS = stringPreferencesKey("level_stars_csv")
        val LEVEL_SCORES = stringPreferencesKey("level_scores_csv")
        val ENDLESS_HIGH_SCORE = intPreferencesKey("endless_high_score")
        val ENDLESS_BEST_WAVE = intPreferencesKey("endless_best_wave")
        val TOTAL_DUELS_PLAYED = intPreferencesKey("total_duels_played")
        val TOTAL_WINS = intPreferencesKey("total_wins")
        val TOTAL_MOVES_PLACED = intPreferencesKey("total_moves_placed")
        val TOTAL_THREE_WINS = intPreferencesKey("total_three_in_row_wins")
        val TOTAL_FOUR_WINS = intPreferencesKey("total_four_in_row_wins")
        val TOTAL_PERFECT_BLOCKS = intPreferencesKey("total_perfect_blocks")
        val BEST_WIN_STREAK = intPreferencesKey("best_win_streak")
        val SELECTED_THEME = stringPreferencesKey("selected_theme")
        val SOUND_PACK_OVERRIDE = stringPreferencesKey("sound_pack_override")
        val GAMES_PLAYED = intPreferencesKey("games_played")
        val BOSSES_DEFEATED = intPreferencesKey("bosses_defeated")
        val CUSTOM_THEMES_CREATED = intPreferencesKey("custom_themes_created")
        val TUTORIAL_SEEN = booleanPreferencesKey("tutorial_seen")
        val ENDLESS_RUN_JSON = stringPreferencesKey("endless_run_json")
    }

    val progressFlow: Flow<GridDuelProgress> = context.gridDuelGameDataStore.data.map { prefs ->
        val packOverride = prefs[Keys.SOUND_PACK_OVERRIDE]?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { SoundTimbre.valueOf(raw) }.getOrNull()
        }
        GridDuelProgress(
            highestUnlockedLevel = (prefs[Keys.HIGHEST_LEVEL] ?: 1).coerceIn(1, 120),
            levelStars = parseIntMap(prefs[Keys.LEVEL_STARS]),
            levelBestScores = parseIntMap(prefs[Keys.LEVEL_SCORES]),
            endlessHighScore = prefs[Keys.ENDLESS_HIGH_SCORE] ?: 0,
            endlessBestWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 1,
            totalDuelsPlayed = prefs[Keys.TOTAL_DUELS_PLAYED] ?: 0,
            totalWins = prefs[Keys.TOTAL_WINS] ?: 0,
            totalMovesPlaced = prefs[Keys.TOTAL_MOVES_PLACED] ?: 0,
            totalThreeInRowWins = prefs[Keys.TOTAL_THREE_WINS] ?: 0,
            totalFourInRowWins = prefs[Keys.TOTAL_FOUR_WINS] ?: 0,
            totalPerfectBlocks = prefs[Keys.TOTAL_PERFECT_BLOCKS] ?: 0,
            bestWinStreak = prefs[Keys.BEST_WIN_STREAK] ?: 0,
            selectedThemeId = prefs[Keys.SELECTED_THEME] ?: GameThemes.ObsidianGlass.id,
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
        movesPlaced: Int,
        threeInRowWins: Int = 1,
        fourInRowWins: Int = 0,
        perfectBlocks: Int = 0,
        isBoss: Boolean = false
    ) {
        context.gridDuelGameDataStore.edit { prefs ->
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

            prefs[Keys.TOTAL_DUELS_PLAYED] = (prefs[Keys.TOTAL_DUELS_PLAYED] ?: 0) + 1
            prefs[Keys.TOTAL_WINS] = (prefs[Keys.TOTAL_WINS] ?: 0) + 1
            prefs[Keys.TOTAL_MOVES_PLACED] = (prefs[Keys.TOTAL_MOVES_PLACED] ?: 0) + movesPlaced
            prefs[Keys.TOTAL_THREE_WINS] = (prefs[Keys.TOTAL_THREE_WINS] ?: 0) + threeInRowWins
            prefs[Keys.TOTAL_FOUR_WINS] = (prefs[Keys.TOTAL_FOUR_WINS] ?: 0) + fourInRowWins
            prefs[Keys.TOTAL_PERFECT_BLOCKS] = (prefs[Keys.TOTAL_PERFECT_BLOCKS] ?: 0) + perfectBlocks
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            if (isBoss) {
                prefs[Keys.BOSSES_DEFEATED] = (prefs[Keys.BOSSES_DEFEATED] ?: 0) + 1
            }
        }
    }

    suspend fun recordEndlessRun(
        score: Int,
        wave: Int,
        movesPlaced: Int,
        wins: Int,
        threeInRowWins: Int = 0,
        fourInRowWins: Int = 0,
        perfectBlocks: Int = 0,
        maxStreak: Int = 0
    ) {
        context.gridDuelGameDataStore.edit { prefs ->
            val prevBest = prefs[Keys.ENDLESS_HIGH_SCORE] ?: 0
            if (score > prevBest) {
                prefs[Keys.ENDLESS_HIGH_SCORE] = score
            }
            val prevWave = prefs[Keys.ENDLESS_BEST_WAVE] ?: 1
            if (wave > prevWave) {
                prefs[Keys.ENDLESS_BEST_WAVE] = wave
            }
            prefs[Keys.TOTAL_DUELS_PLAYED] = (prefs[Keys.TOTAL_DUELS_PLAYED] ?: 0) + wins.coerceAtLeast(1)
            prefs[Keys.TOTAL_WINS] = (prefs[Keys.TOTAL_WINS] ?: 0) + wins
            prefs[Keys.TOTAL_MOVES_PLACED] = (prefs[Keys.TOTAL_MOVES_PLACED] ?: 0) + movesPlaced
            prefs[Keys.TOTAL_THREE_WINS] = (prefs[Keys.TOTAL_THREE_WINS] ?: 0) + threeInRowWins
            prefs[Keys.TOTAL_FOUR_WINS] = (prefs[Keys.TOTAL_FOUR_WINS] ?: 0) + fourInRowWins
            prefs[Keys.TOTAL_PERFECT_BLOCKS] = (prefs[Keys.TOTAL_PERFECT_BLOCKS] ?: 0) + perfectBlocks
            prefs[Keys.BEST_WIN_STREAK] = max(prefs[Keys.BEST_WIN_STREAK] ?: 0, maxStreak)
            prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
            prefs.remove(Keys.ENDLESS_RUN_JSON)
        }
    }

    suspend fun recordIncrementalStats(
        duelsPlayed: Int,
        wins: Int,
        movesPlaced: Int,
        threeInRowWins: Int,
        fourInRowWins: Int,
        perfectBlocks: Int,
        bossesDefeated: Int,
        maxStreak: Int,
        isEndless: Boolean = false,
        endlessScore: Int = 0,
        endlessWave: Int = 1,
        countGamePlayed: Boolean = false
    ) {
        if (duelsPlayed <= 0 && wins <= 0 && movesPlaced <= 0 && threeInRowWins <= 0 &&
            fourInRowWins <= 0 && perfectBlocks <= 0 && bossesDefeated <= 0 &&
            !isEndless && !countGamePlayed
        ) return

        context.gridDuelGameDataStore.edit { prefs ->
            if (duelsPlayed > 0) {
                prefs[Keys.TOTAL_DUELS_PLAYED] = (prefs[Keys.TOTAL_DUELS_PLAYED] ?: 0) + duelsPlayed
            }
            if (wins > 0) {
                prefs[Keys.TOTAL_WINS] = (prefs[Keys.TOTAL_WINS] ?: 0) + wins
            }
            if (movesPlaced > 0) {
                prefs[Keys.TOTAL_MOVES_PLACED] = (prefs[Keys.TOTAL_MOVES_PLACED] ?: 0) + movesPlaced
            }
            if (threeInRowWins > 0) {
                prefs[Keys.TOTAL_THREE_WINS] = (prefs[Keys.TOTAL_THREE_WINS] ?: 0) + threeInRowWins
            }
            if (fourInRowWins > 0) {
                prefs[Keys.TOTAL_FOUR_WINS] = (prefs[Keys.TOTAL_FOUR_WINS] ?: 0) + fourInRowWins
            }
            if (perfectBlocks > 0) {
                prefs[Keys.TOTAL_PERFECT_BLOCKS] = (prefs[Keys.TOTAL_PERFECT_BLOCKS] ?: 0) + perfectBlocks
            }
            if (bossesDefeated > 0) {
                prefs[Keys.BOSSES_DEFEATED] = (prefs[Keys.BOSSES_DEFEATED] ?: 0) + bossesDefeated
            }
            prefs[Keys.BEST_WIN_STREAK] = max(prefs[Keys.BEST_WIN_STREAK] ?: 0, maxStreak)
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
        context.gridDuelGameDataStore.edit { prefs -> prefs[Keys.SELECTED_THEME] = themeId }
    }

    suspend fun setSoundPackOverride(timbre: SoundTimbre?) {
        context.gridDuelGameDataStore.edit { prefs ->
            if (timbre == null) prefs.remove(Keys.SOUND_PACK_OVERRIDE)
            else prefs[Keys.SOUND_PACK_OVERRIDE] = timbre.name
        }
    }

    suspend fun markCustomThemeCreated() {
        context.gridDuelGameDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_THEMES_CREATED] = (prefs[Keys.CUSTOM_THEMES_CREATED] ?: 0) + 1
        }
    }

    suspend fun markTutorialSeen() {
        context.gridDuelGameDataStore.edit { prefs -> prefs[Keys.TUTORIAL_SEEN] = true }
    }

    fun markTutorialSeenAsync() {
        persistScope.launch { markTutorialSeen() }
    }

    suspend fun saveEndlessRunState(runJson: String?) {
        context.gridDuelGameDataStore.edit { prefs ->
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
        context.gridDuelGameDataStore.edit { prefs ->
            val keepPack = prefs[Keys.SOUND_PACK_OVERRIDE]
            val keepTutorialSeen = prefs[Keys.TUTORIAL_SEEN] ?: false
            prefs.clear()
            if (keepPack != null) {
                prefs[Keys.SOUND_PACK_OVERRIDE] = keepPack
            }
            prefs[Keys.TUTORIAL_SEEN] = keepTutorialSeen
        }
    }

    suspend fun eraseAllSavedData() {
        context.gridDuelGameDataStore.edit { it.clear() }
    }

    suspend fun exportStateJson(): JSONObject {
        val p = progressFlow.first()
        return JSONObject().apply {
            put("highestUnlockedLevel", p.highestUnlockedLevel)
            put("levelStarsCsv", serializeIntMap(p.levelStars))
            put("levelBestScoresCsv", serializeIntMap(p.levelBestScores))
            put("endlessHighScore", p.endlessHighScore)
            put("endlessBestWave", p.endlessBestWave)
            put("totalDuelsPlayed", p.totalDuelsPlayed)
            put("totalWins", p.totalWins)
            put("totalMovesPlaced", p.totalMovesPlaced)
            put("totalThreeInRowWins", p.totalThreeInRowWins)
            put("totalFourInRowWins", p.totalFourInRowWins)
            put("totalPerfectBlocks", p.totalPerfectBlocks)
            put("bestWinStreak", p.bestWinStreak)
            put("selectedThemeId", p.selectedThemeId)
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

        context.gridDuelGameDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.HIGHEST_LEVEL] = obj.optInt("highestUnlockedLevel", 1).coerceIn(1, 120)
            if (starsMap.isNotEmpty()) prefs[Keys.LEVEL_STARS] = serializeIntMap(starsMap)
            if (scoresMap.isNotEmpty()) prefs[Keys.LEVEL_SCORES] = serializeIntMap(scoresMap)
            prefs[Keys.ENDLESS_HIGH_SCORE] = obj.optInt("endlessHighScore", 0).coerceAtLeast(0)
            prefs[Keys.ENDLESS_BEST_WAVE] = obj.optInt("endlessBestWave", 1).coerceAtLeast(1)
            prefs[Keys.TOTAL_DUELS_PLAYED] = obj.optInt("totalDuelsPlayed", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_WINS] = obj.optInt("totalWins", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_MOVES_PLACED] = obj.optInt("totalMovesPlaced", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_THREE_WINS] = obj.optInt("totalThreeInRowWins", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_FOUR_WINS] = obj.optInt("totalFourInRowWins", 0).coerceAtLeast(0)
            prefs[Keys.TOTAL_PERFECT_BLOCKS] = obj.optInt("totalPerfectBlocks", 0).coerceAtLeast(0)
            prefs[Keys.BEST_WIN_STREAK] = obj.optInt("bestWinStreak", 0).coerceAtLeast(0)
            prefs[Keys.SELECTED_THEME] = obj.optString("selectedThemeId", GameThemes.ObsidianGlass.id)
                .ifBlank { GameThemes.ObsidianGlass.id }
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
