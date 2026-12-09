package re.ekho.gaming.core.leaderboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object LeaderboardLocalCache {
    private const val CACHE_DIR_NAME = "ekho_leaderboard_cache"

    private fun cacheFile(context: Context, gameId: String, mode: LeaderboardMode): File {
        val dir = File(context.cacheDir, CACHE_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val safeGame = gameId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(dir, "${safeGame}_${mode.apiValue}.json")
    }

    fun save(context: Context, data: LeaderboardBoardData) {
        runCatching {
            val entriesArr = JSONArray()
            for (entry in data.entries) {
                entriesArr.put(entryToJson(entry))
            }
            val root = JSONObject().apply {
                put("ok", true)
                put("gameId", data.gameId)
                put("mode", data.mode.apiValue)
                put("totalPlayers", data.totalPlayers)
                put("fetchedAtMs", data.fetchedAtMs)
                put("entries", entriesArr)
                if (data.myEntry != null) {
                    put("myEntry", entryToJson(data.myEntry))
                }
            }
            cacheFile(context, data.gameId, data.mode).writeText(root.toString(), Charsets.UTF_8)
        }
    }

    fun load(context: Context, gameId: String, mode: LeaderboardMode): LeaderboardBoardData? {
        return runCatching {
            val file = cacheFile(context, gameId, mode)
            if (!file.exists()) return null
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return null
            val fetchedAtMs = runCatching {
                JSONObject(raw).optLong("fetchedAtMs", file.lastModified())
            }.getOrDefault(file.lastModified())
            val parsed = LeaderboardClient.parseLeaderboardJson(raw, gameId, mode, fetchedAtMs)
            (parsed as? LeaderboardLoadState.Loaded)?.data
        }.getOrNull()
    }

    fun clearAll(context: Context) {
        runCatching {
            val dir = File(context.cacheDir, CACHE_DIR_NAME)
            if (dir.exists()) {
                dir.listFiles()?.forEach { it.delete() }
            }
        }
    }

    private fun entryToJson(entry: LeaderboardEntry): JSONObject = JSONObject().apply {
        put("rank", entry.rank)
        put("pseudo", entry.pseudo)
        put("primaryScore", entry.primaryScore)
        put("secondaryScore", entry.secondaryScore)
        put("badges", entry.badges)
        put("highestLevel", entry.highestLevel)
        put("gamesCount", entry.gamesCount)
        put("updatedAt", entry.updatedAt)
        put("isMe", entry.isMe)
    }
}
