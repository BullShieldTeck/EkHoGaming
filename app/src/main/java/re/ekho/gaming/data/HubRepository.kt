package re.ekho.gaming.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.core.leaderboard.LeaderboardValidator
import re.ekho.gaming.core.ui.theme.GameThemes
import re.ekho.gaming.core.ui.theme.SoundTimbre
import java.util.Calendar
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.max

private val Context.hubDataStore: DataStore<Preferences> by preferencesDataStore(name = "ekhogaming_hub_save")

data class HubState(
    val installedGameIds: Set<String> = GameRegistry.defaultInstalledIds,
    val hiddenGameIds: Set<String> = emptySet(),
    val gameOrder: List<String> = emptyList(),
    val selectedThemeId: String = HubRepository.THEME_AUTO,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val musicVolume: Float = 0.4f,
    val hapticsEnabled: Boolean = true,
    val screenShakeEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val soundPackOverride: SoundTimbre? = null,
    val unlockAllThemes: Boolean = false,
    val currentStreakDays: Int = 1,
    val bestStreakDays: Int = 1,
    val lastPlayedEpochDay: Long = 0L,
    val streakReminderEnabled: Boolean = false,
    val streakReminderHour: Int = 20,
    val streakReminderMinute: Int = 0,
    val reminderOnboardingSeen: Boolean = false,
    val leaderboardOnboardingSeen: Boolean = false,
    val leaderboardEnabled: Boolean = false,
    val playerPseudo: String = "",
    val playerId: String = ""
) {
    fun toSharedAudioState(): HubSharedAudioState = HubSharedAudioState(
        soundEnabled = soundEnabled,
        musicEnabled = musicEnabled,
        soundVolume = soundVolume,
        musicVolume = musicVolume,
        hapticsEnabled = hapticsEnabled,
        screenShakeEnabled = screenShakeEnabled,
        keepScreenOn = keepScreenOn,
        leaderboardEnabled = leaderboardEnabled,
        soundPackOverride = soundPackOverride,
        unlockAllThemes = unlockAllThemes,
        currentStreakDays = currentStreakDays,
        bestStreakDays = bestStreakDays
    )
}

class HubRepository(private val context: Context) {

    private object Keys {
        val INSTALLED_GAMES_CSV = stringPreferencesKey("installed_games_csv")
        val HIDDEN_GAMES_CSV = stringPreferencesKey("hidden_games_csv")
        val GAME_ORDER_CSV = stringPreferencesKey("game_order_csv")
        val SELECTED_THEME = stringPreferencesKey("hub_selected_theme")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SCREEN_SHAKE_ENABLED = booleanPreferencesKey("screen_shake_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SOUND_PACK_OVERRIDE = stringPreferencesKey("sound_pack_override")
        val UNLOCK_ALL_THEMES = booleanPreferencesKey("unlock_all_themes")
        val CURRENT_STREAK_DAYS = intPreferencesKey("current_streak_days")
        val BEST_STREAK_DAYS = intPreferencesKey("best_streak_days")
        val LAST_PLAYED_EPOCH_DAY = longPreferencesKey("last_played_epoch_day")
        val STREAK_REMINDER_ENABLED = booleanPreferencesKey("streak_reminder_enabled")
        val STREAK_REMINDER_HOUR = intPreferencesKey("streak_reminder_hour")
        val STREAK_REMINDER_MINUTE = intPreferencesKey("streak_reminder_minute")
        val REMINDER_ONBOARDING_SEEN = booleanPreferencesKey("reminder_onboarding_seen")
        val LEADERBOARD_ONBOARDING_SEEN = booleanPreferencesKey("leaderboard_onboarding_seen")
        val LEADERBOARD_ENABLED = booleanPreferencesKey("leaderboard_enabled")
        val PLAYER_PSEUDO = stringPreferencesKey("leaderboard_player_pseudo")
        val PLAYER_ID = stringPreferencesKey("leaderboard_player_id")
    }

    val hubStateFlow: Flow<HubState> = context.hubDataStore.data.map { prefs ->
        val rawInstalled = prefs[Keys.INSTALLED_GAMES_CSV]
        val installedIds = if (rawInstalled == null) {
            GameRegistry.defaultInstalledIds
        } else {
            parseCsvSet(rawInstalled)
        }
        val hiddenIds = parseCsvSet(prefs[Keys.HIDDEN_GAMES_CSV])
        val gameOrder = parseOrderedCsvList(prefs[Keys.GAME_ORDER_CSV])
            .filter { GameRegistry.byId(it) != null }
            .distinct()
        val packOverride = prefs[Keys.SOUND_PACK_OVERRIDE]?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { SoundTimbre.valueOf(raw) }.getOrNull()
        }

        HubState(
            installedGameIds = installedIds,
            hiddenGameIds = hiddenIds,
            gameOrder = gameOrder,
            selectedThemeId = sanitizeHubThemeId(prefs[Keys.SELECTED_THEME]),
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.4f).coerceIn(0f, 1f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            screenShakeEnabled = prefs[Keys.SCREEN_SHAKE_ENABLED] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            soundPackOverride = packOverride,
            unlockAllThemes = prefs[Keys.UNLOCK_ALL_THEMES] ?: false,
            currentStreakDays = (prefs[Keys.CURRENT_STREAK_DAYS] ?: 1).coerceAtLeast(1),
            bestStreakDays = (prefs[Keys.BEST_STREAK_DAYS] ?: 1).coerceAtLeast(1),
            lastPlayedEpochDay = prefs[Keys.LAST_PLAYED_EPOCH_DAY] ?: 0L,
            streakReminderEnabled = prefs[Keys.STREAK_REMINDER_ENABLED] ?: false,
            streakReminderHour = (prefs[Keys.STREAK_REMINDER_HOUR] ?: 20).coerceIn(0, 23),
            streakReminderMinute = (prefs[Keys.STREAK_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            reminderOnboardingSeen = prefs[Keys.REMINDER_ONBOARDING_SEEN] ?: false,
            leaderboardOnboardingSeen = prefs[Keys.LEADERBOARD_ONBOARDING_SEEN] ?: false,
            leaderboardEnabled = prefs[Keys.LEADERBOARD_ENABLED] ?: false,
            playerPseudo = LeaderboardValidator.sanitizePseudo(prefs[Keys.PLAYER_PSEUDO] ?: ""),
            playerId = (prefs[Keys.PLAYER_ID] ?: "").trim()
        )
    }

    suspend fun installGame(gameId: String) {
        if (GameRegistry.byId(gameId) == null) return
        context.hubDataStore.edit { prefs ->
            val current = readInstalledIds(prefs).toMutableSet()
            current.add(gameId)
            prefs[Keys.INSTALLED_GAMES_CSV] = serializeCsvSet(current)

            val hidden = parseCsvSet(prefs[Keys.HIDDEN_GAMES_CSV]).toMutableSet()
            hidden.remove(gameId)
            prefs[Keys.HIDDEN_GAMES_CSV] = serializeCsvSet(hidden)
        }
    }

    suspend fun uninstallGame(gameId: String) {
        context.hubDataStore.edit { prefs ->
            val current = readInstalledIds(prefs).toMutableSet()
            current.remove(gameId)
            // Keep explicit empty string "" so uninstalling all games persists as emptySet()
            prefs[Keys.INSTALLED_GAMES_CSV] = serializeCsvSet(current)
        }
    }

    suspend fun hideGame(gameId: String) {
        if (GameRegistry.byId(gameId) == null) return
        context.hubDataStore.edit { prefs ->
            val hidden = parseCsvSet(prefs[Keys.HIDDEN_GAMES_CSV]).toMutableSet()
            hidden.add(gameId)
            prefs[Keys.HIDDEN_GAMES_CSV] = serializeCsvSet(hidden)
        }
    }

    suspend fun setGameOrder(orderedIds: List<String>) {
        val validExplicit = orderedIds.filter { GameRegistry.byId(it) != null }.distinct()
        val remaining = GameRegistry.allGames.map { it.id }.filter { it !in validExplicit }
        val mergedOrder = validExplicit + remaining
        context.hubDataStore.edit { prefs ->
            prefs[Keys.GAME_ORDER_CSV] = mergedOrder.joinToString(",")
        }
    }

    suspend fun unhideGame(gameId: String) {
        context.hubDataStore.edit { prefs ->
            val hidden = parseCsvSet(prefs[Keys.HIDDEN_GAMES_CSV]).toMutableSet()
            hidden.remove(gameId)
            prefs[Keys.HIDDEN_GAMES_CSV] = serializeCsvSet(hidden)
        }
    }

    suspend fun selectTheme(themeId: String) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.SELECTED_THEME] = sanitizeHubThemeId(themeId)
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.hubDataStore.edit { prefs -> prefs[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setMusicEnabled(enabled: Boolean) {
        context.hubDataStore.edit { prefs -> prefs[Keys.MUSIC_ENABLED] = enabled }
    }

    suspend fun setSoundVolume(volume: Float) {
        context.hubDataStore.edit { prefs -> prefs[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.hubDataStore.edit { prefs -> prefs[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.hubDataStore.edit { prefs -> prefs[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setScreenShakeEnabled(enabled: Boolean) {
        context.hubDataStore.edit { prefs -> prefs[Keys.SCREEN_SHAKE_ENABLED] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.hubDataStore.edit { prefs -> prefs[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setSoundPackOverride(timbre: SoundTimbre?) {
        context.hubDataStore.edit { prefs ->
            if (timbre == null) {
                prefs.remove(Keys.SOUND_PACK_OVERRIDE)
            } else {
                prefs[Keys.SOUND_PACK_OVERRIDE] = timbre.name
            }
        }
    }

    suspend fun setUnlockAllThemes(enabled: Boolean) {
        context.hubDataStore.edit { prefs -> prefs[Keys.UNLOCK_ALL_THEMES] = enabled }
    }

    suspend fun setStreakReminderEnabled(enabled: Boolean) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.STREAK_REMINDER_ENABLED] = enabled
            prefs[Keys.REMINDER_ONBOARDING_SEEN] = true
        }
    }

    suspend fun setStreakReminderTime(hour: Int, minute: Int) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.STREAK_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.STREAK_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun markReminderOnboardingSeen() {
        context.hubDataStore.edit { prefs -> prefs[Keys.REMINDER_ONBOARDING_SEEN] = true }
    }

    suspend fun markLeaderboardOnboardingSeen() {
        context.hubDataStore.edit { prefs -> prefs[Keys.LEADERBOARD_ONBOARDING_SEEN] = true }
    }

    suspend fun ensurePlayerId(): String {
        val current = hubStateFlow.first().playerId
        if (current.isNotBlank()) return current
        val generated = UUID.randomUUID().toString()
        context.hubDataStore.edit { prefs ->
            val existing = prefs[Keys.PLAYER_ID]?.trim().orEmpty()
            if (existing.isBlank()) {
                prefs[Keys.PLAYER_ID] = generated
            }
        }
        return hubStateFlow.first().playerId.ifBlank { generated }
    }

    suspend fun saveLeaderboardProfile(enabled: Boolean, pseudo: String, playerId: String) {
        val cleanPseudo = LeaderboardValidator.sanitizePseudo(pseudo)
        context.hubDataStore.edit { prefs ->
            prefs[Keys.LEADERBOARD_ENABLED] = enabled
            prefs[Keys.PLAYER_PSEUDO] = cleanPseudo
            prefs[Keys.PLAYER_ID] = playerId.trim()
            if (enabled) {
                prefs[Keys.LEADERBOARD_ONBOARDING_SEEN] = true
            }
        }
    }

    suspend fun disableLeaderboardProfile(clearPlayerId: Boolean = false) {
        context.hubDataStore.edit { prefs ->
            prefs[Keys.LEADERBOARD_ENABLED] = false
            if (clearPlayerId) {
                prefs.remove(Keys.PLAYER_PSEUDO)
                prefs.remove(Keys.PLAYER_ID)
            }
        }
    }

    suspend fun recordDailyActivity(todayEpochDay: Long = currentLocalEpochDay()): Boolean {
        var newDayRecorded = false
        context.hubDataStore.edit { prefs ->
            val lastDay = prefs[Keys.LAST_PLAYED_EPOCH_DAY] ?: 0L
            if (lastDay == todayEpochDay) {
                return@edit
            }
            val prevStreak = (prefs[Keys.CURRENT_STREAK_DAYS] ?: 1).coerceAtLeast(1)
            val prevBest = (prefs[Keys.BEST_STREAK_DAYS] ?: 1).coerceAtLeast(1)
            val nextStreak = when {
                lastDay == 0L -> 1
                lastDay == todayEpochDay - 1L -> prevStreak + 1
                else -> 1
            }
            prefs[Keys.CURRENT_STREAK_DAYS] = nextStreak
            prefs[Keys.BEST_STREAK_DAYS] = max(prevBest, nextStreak)
            prefs[Keys.LAST_PLAYED_EPOCH_DAY] = todayEpochDay
            newDayRecorded = true
        }
        return newDayRecorded
    }

    suspend fun exportStateJson(): JSONObject {
        val s = hubStateFlow.first()
        return JSONObject().apply {
            put("installedGameIds", JSONArray(s.installedGameIds.sorted()))
            put("hiddenGameIds", JSONArray(s.hiddenGameIds.sorted()))
            put("gameOrder", JSONArray(s.gameOrder))
            put("selectedThemeId", s.selectedThemeId)
            put("soundEnabled", s.soundEnabled)
            put("musicEnabled", s.musicEnabled)
            put("soundVolume", s.soundVolume.toDouble())
            put("musicVolume", s.musicVolume.toDouble())
            put("hapticsEnabled", s.hapticsEnabled)
            put("screenShakeEnabled", s.screenShakeEnabled)
            put("keepScreenOn", s.keepScreenOn)
            put("soundPackOverride", s.soundPackOverride?.name ?: "")
            put("unlockAllThemes", s.unlockAllThemes)
            put("currentStreakDays", s.currentStreakDays)
            put("bestStreakDays", s.bestStreakDays)
            put("lastPlayedEpochDay", s.lastPlayedEpochDay)
            put("streakReminderEnabled", s.streakReminderEnabled)
            put("streakReminderHour", s.streakReminderHour)
            put("streakReminderMinute", s.streakReminderMinute)
            put("reminderOnboardingSeen", s.reminderOnboardingSeen)
            put("leaderboardOnboardingSeen", s.leaderboardOnboardingSeen)
            put("leaderboardEnabled", s.leaderboardEnabled)
            put("playerPseudo", s.playerPseudo)
            put("playerId", s.playerId)
        }
    }

    suspend fun importStateJson(obj: JSONObject) {
        val installed = mutableSetOf<String>()
        val installedArr = obj.optJSONArray("installedGameIds")
        if (installedArr != null) {
            for (i in 0 until installedArr.length()) {
                val id = installedArr.optString(i).trim()
                if (id.isNotBlank() && GameRegistry.byId(id) != null) {
                    installed.add(id)
                }
            }
        } else {
            installed.addAll(GameRegistry.defaultInstalledIds)
        }

        val hidden = mutableSetOf<String>()
        val hiddenArr = obj.optJSONArray("hiddenGameIds")
        if (hiddenArr != null) {
            for (i in 0 until hiddenArr.length()) {
                val id = hiddenArr.optString(i).trim()
                if (id.isNotBlank() && GameRegistry.byId(id) != null) {
                    hidden.add(id)
                }
            }
        }

        val importedOrder = mutableListOf<String>()
        val orderArr = obj.optJSONArray("gameOrder")
        if (orderArr != null) {
            for (i in 0 until orderArr.length()) {
                val id = orderArr.optString(i).trim()
                if (id.isNotBlank() && GameRegistry.byId(id) != null && id !in importedOrder) {
                    importedOrder.add(id)
                }
            }
        }

        val packOverride = obj.optString("soundPackOverride", "").takeIf { it.isNotBlank() }?.let {
            runCatching { SoundTimbre.valueOf(it) }.getOrNull()
        }

        context.hubDataStore.edit { prefs ->
            prefs.clear()
            prefs[Keys.INSTALLED_GAMES_CSV] = serializeCsvSet(installed)
            prefs[Keys.HIDDEN_GAMES_CSV] = serializeCsvSet(hidden)
            if (importedOrder.isNotEmpty()) {
                val remaining = GameRegistry.allGames.map { it.id }.filter { it !in importedOrder }
                prefs[Keys.GAME_ORDER_CSV] = (importedOrder + remaining).joinToString(",")
            }
            prefs[Keys.SELECTED_THEME] = sanitizeHubThemeId(
                obj.optString("selectedThemeId", THEME_AUTO)
            )
            prefs[Keys.SOUND_ENABLED] = obj.optBoolean("soundEnabled", true)
            prefs[Keys.MUSIC_ENABLED] = obj.optBoolean("musicEnabled", true)
            prefs[Keys.SOUND_VOLUME] = obj.optDouble("soundVolume", 0.85).toFloat().coerceIn(0f, 1f)
            prefs[Keys.MUSIC_VOLUME] = obj.optDouble("musicVolume", 0.4).toFloat().coerceIn(0f, 1f)
            prefs[Keys.HAPTICS_ENABLED] = obj.optBoolean("hapticsEnabled", true)
            prefs[Keys.SCREEN_SHAKE_ENABLED] = obj.optBoolean("screenShakeEnabled", true)
            prefs[Keys.KEEP_SCREEN_ON] = obj.optBoolean("keepScreenOn", true)
            if (packOverride != null) {
                prefs[Keys.SOUND_PACK_OVERRIDE] = packOverride.name
            }
            prefs[Keys.UNLOCK_ALL_THEMES] = obj.optBoolean("unlockAllThemes", false)
            prefs[Keys.CURRENT_STREAK_DAYS] = obj.optInt("currentStreakDays", 1).coerceAtLeast(1)
            prefs[Keys.BEST_STREAK_DAYS] = obj.optInt("bestStreakDays", 1).coerceAtLeast(1)
            prefs[Keys.LAST_PLAYED_EPOCH_DAY] = obj.optLong("lastPlayedEpochDay", 0L).coerceAtLeast(0L)
            prefs[Keys.STREAK_REMINDER_ENABLED] = obj.optBoolean("streakReminderEnabled", false)
            prefs[Keys.STREAK_REMINDER_HOUR] = obj.optInt("streakReminderHour", 20).coerceIn(0, 23)
            prefs[Keys.STREAK_REMINDER_MINUTE] = obj.optInt("streakReminderMinute", 0).coerceIn(0, 59)
            prefs[Keys.REMINDER_ONBOARDING_SEEN] = obj.optBoolean("reminderOnboardingSeen", false)
            val importedPseudo = LeaderboardValidator.sanitizePseudo(obj.optString("playerPseudo", ""))
            val importedPlayerId = obj.optString("playerId", "").trim()
            val importedLbEnabled = obj.optBoolean("leaderboardEnabled", false) && importedPseudo.isNotBlank() && importedPlayerId.isNotBlank()
            prefs[Keys.LEADERBOARD_ONBOARDING_SEEN] = obj.optBoolean("leaderboardOnboardingSeen", importedLbEnabled)
            prefs[Keys.LEADERBOARD_ENABLED] = importedLbEnabled
            if (importedPseudo.isNotBlank()) {
                prefs[Keys.PLAYER_PSEUDO] = importedPseudo
            }
            if (importedPlayerId.isNotBlank()) {
                prefs[Keys.PLAYER_ID] = importedPlayerId
            }
        }
    }

    suspend fun eraseAllHubData() {
        context.hubDataStore.edit { prefs -> prefs.clear() }
    }

    private fun readInstalledIds(prefs: Preferences): Set<String> {
        val raw = prefs[Keys.INSTALLED_GAMES_CSV] ?: return GameRegistry.defaultInstalledIds
        return parseCsvSet(raw)
    }

    private fun parseCsvSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
    }

    private fun parseOrderedCsvList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }

    private fun serializeCsvSet(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString(",")

    companion object {
        const val THEME_AUTO = "auto"

        fun sanitizeHubThemeId(rawId: String?): String = when (rawId) {
            GameThemes.AmoledPure.id -> GameThemes.AmoledPure.id
            GameThemes.PureLight.id -> GameThemes.PureLight.id
            else -> THEME_AUTO
        }

        fun currentLocalEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
            val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val offsetMillis = cal.get(Calendar.ZONE_OFFSET) + cal.get(Calendar.DST_OFFSET)
            return TimeUnit.MILLISECONDS.toDays(nowMillis + offsetMillis)
        }
    }
}
