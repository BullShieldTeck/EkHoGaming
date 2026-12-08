package re.ekho.gaming.data

import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.astrastack.data.AstraStackRepository
import re.ekho.gaming.core.data.CustomThemeStore
import re.ekho.gaming.prismbreak.data.PrismBreakRepository

data class BackupImportSummary(
    val gamesRestored: Int,
    val customThemesRestored: Int
)

object HubBackupManager {
    private const val SCHEMA_VERSION = 1

    suspend fun exportFullBackupJson(
        hubRepository: HubRepository,
        astraRepository: AstraStackRepository,
        prismRepository: PrismBreakRepository,
        customThemeStore: CustomThemeStore
    ): String {
        val root = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("app", "EkHo Gaming")
            put("exportedAtMillis", System.currentTimeMillis())
            put("hub", hubRepository.exportStateJson())
            put("games", JSONObject().apply {
                put(GameRegistry.GAME_ASTRASTACK, astraRepository.exportStateJson())
                put(GameRegistry.GAME_PRISMBREAK, prismRepository.exportStateJson())
            })
            put("customThemes", customThemeStore.exportAllToJsonArray())
        }
        return root.toString(2)
    }

    suspend fun importFullBackupJson(
        rawJson: String,
        hubRepository: HubRepository,
        astraRepository: AstraStackRepository,
        prismRepository: PrismBreakRepository,
        customThemeStore: CustomThemeStore
    ): Result<BackupImportSummary> {
        val root = runCatching { JSONObject(rawJson) }.getOrElse { err ->
            return Result.failure(IllegalArgumentException("Fichier JSON invalide : ${err.message}"))
        }

        val version = root.optInt("schemaVersion", -1)
        if (version != SCHEMA_VERSION) {
            return Result.failure(IllegalArgumentException("Version de sauvegarde non supportée ($version)."))
        }

        val hubObj = root.optJSONObject("hub")
            ?: return Result.failure(IllegalArgumentException("Bloc 'hub' manquant dans la sauvegarde."))
        val gamesObj = root.optJSONObject("games")
            ?: return Result.failure(IllegalArgumentException("Bloc 'games' manquant dans la sauvegarde."))
        val themesArr = root.optJSONArray("customThemes") ?: JSONArray()

        // Apply only after structural validation passes
        hubRepository.importStateJson(hubObj)

        var gamesRestored = 0
        gamesObj.optJSONObject(GameRegistry.GAME_ASTRASTACK)?.let {
            astraRepository.importStateJson(it)
            gamesRestored++
        }
        gamesObj.optJSONObject(GameRegistry.GAME_PRISMBREAK)?.let {
            prismRepository.importStateJson(it)
            gamesRestored++
        }

        customThemeStore.replaceAllFromJsonArray(themesArr)

        return Result.success(
            BackupImportSummary(
                gamesRestored = gamesRestored,
                customThemesRestored = themesArr.length()
            )
        )
    }
}
