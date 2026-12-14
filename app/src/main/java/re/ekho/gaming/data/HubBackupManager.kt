package re.ekho.gaming.data

import org.json.JSONArray
import org.json.JSONObject
import re.ekho.gaming.astrastack.data.AstraStackRepository
import re.ekho.gaming.core.data.CustomThemeStore
import re.ekho.gaming.core.leaderboard.LeaderboardClient
import re.ekho.gaming.crowncheckers.data.CrownCheckersRepository
import re.ekho.gaming.fuse2048.data.Fuse2048Repository
import re.ekho.gaming.gridduel.data.GridDuelRepository
import re.ekho.gaming.jungleblast.data.JungleBlastRepository
import re.ekho.gaming.orbstrike.data.OrbStrikeRepository
import re.ekho.gaming.pacnova.data.PacNovaRepository
import re.ekho.gaming.poolnova.data.PoolNovaRepository
import re.ekho.gaming.prismbreak.data.PrismBreakRepository
import re.ekho.gaming.rexdash.data.RexDashRepository
import re.ekho.gaming.skywing.data.SkyWingRepository
import re.ekho.gaming.starvanguard.data.StarVanguardRepository
import re.ekho.gaming.viperflux.data.ViperFluxRepository

import kotlin.math.max

data class BackupImportSummary(
    val gamesRestored: Int,
    val customThemesRestored: Int
)

data class BackupMergeSummary(
    val gamesRestored: Int,
    val customThemesRestored: Int,
    val mergedLocalProgress: Boolean
)

data class CloudBackupPayload(
    val compactJson: String,
    val contentHash: String
)

private data class ValidatedBackup(
    val hubObj: JSONObject,
    val gamesObj: JSONObject,
    val themesArr: JSONArray
)

object HubBackupManager {
    private const val SCHEMA_VERSION = 1

    suspend fun exportFullBackupJson(
        hubRepository: HubRepository,
        astraRepository: AstraStackRepository,
        prismRepository: PrismBreakRepository,
        pacNovaRepository: PacNovaRepository,
        jungleBlastRepository: JungleBlastRepository,
        viperFluxRepository: ViperFluxRepository,
        orbStrikeRepository: OrbStrikeRepository,
        fuse2048Repository: Fuse2048Repository,
        starVanguardRepository: StarVanguardRepository,
        skyWingRepository: SkyWingRepository,
        rexDashRepository: RexDashRepository,
        gridDuelRepository: GridDuelRepository,
        crownCheckersRepository: CrownCheckersRepository,
        poolNovaRepository: PoolNovaRepository,
        customThemeStore: CustomThemeStore,
        pretty: Boolean = true
    ): String {
        val root = assembleBackupJson(
            hubObj = hubRepository.exportStateJson(),
            astraObj = astraRepository.exportStateJson(),
            prismObj = prismRepository.exportStateJson(),
            pacNovaObj = pacNovaRepository.exportStateJson(),
            jungleBlastObj = jungleBlastRepository.exportStateJson(),
            viperFluxObj = viperFluxRepository.exportStateJson(),
            orbStrikeObj = orbStrikeRepository.exportStateJson(),
            fuse2048Obj = fuse2048Repository.exportStateJson(),
            starVanguardObj = starVanguardRepository.exportStateJson(),
            skyWingObj = skyWingRepository.exportStateJson(),
            rexDashObj = rexDashRepository.exportStateJson(),
            gridDuelObj = gridDuelRepository.exportStateJson(),
            crownCheckersObj = crownCheckersRepository.exportStateJson(),
            poolNovaObj = poolNovaRepository.exportStateJson(),
            themesArr = customThemeStore.exportAllToJsonArray(),
            exportedAtMillis = System.currentTimeMillis()
        )
        return if (pretty) root.toString(2) else root.toString()
    }

    suspend fun exportCloudBackupPayload(
        hubRepository: HubRepository,
        astraRepository: AstraStackRepository,
        prismRepository: PrismBreakRepository,
        pacNovaRepository: PacNovaRepository,
        jungleBlastRepository: JungleBlastRepository,
        viperFluxRepository: ViperFluxRepository,
        orbStrikeRepository: OrbStrikeRepository,
        fuse2048Repository: Fuse2048Repository,
        starVanguardRepository: StarVanguardRepository,
        skyWingRepository: SkyWingRepository,
        rexDashRepository: RexDashRepository,
        gridDuelRepository: GridDuelRepository,
        crownCheckersRepository: CrownCheckersRepository,
        poolNovaRepository: PoolNovaRepository,
        customThemeStore: CustomThemeStore
    ): CloudBackupPayload {
        val hubObj = hubRepository.exportStateJson()
        val astraObj = astraRepository.exportStateJson()
        val prismObj = prismRepository.exportStateJson()
        val pacNovaObj = pacNovaRepository.exportStateJson()
        val jungleBlastObj = jungleBlastRepository.exportStateJson()
        val viperFluxObj = viperFluxRepository.exportStateJson()
        val orbStrikeObj = orbStrikeRepository.exportStateJson()
        val fuse2048Obj = fuse2048Repository.exportStateJson()
        val starVanguardObj = starVanguardRepository.exportStateJson()
        val skyWingObj = skyWingRepository.exportStateJson()
        val rexDashObj = rexDashRepository.exportStateJson()
        val gridDuelObj = gridDuelRepository.exportStateJson()
        val crownCheckersObj = crownCheckersRepository.exportStateJson()
        val poolNovaObj = poolNovaRepository.exportStateJson()
        val themesArr = customThemeStore.exportAllToJsonArray()

        val canonicalRoot = assembleBackupJson(
            hubObj, astraObj, prismObj, pacNovaObj, jungleBlastObj,
            viperFluxObj, orbStrikeObj, fuse2048Obj, starVanguardObj,
            skyWingObj, rexDashObj, gridDuelObj, crownCheckersObj, poolNovaObj,
            themesArr, exportedAtMillis = null
        )
        val contentHash = LeaderboardClient.sha256Hex(canonicalRoot.toString())
        val fullRoot = assembleBackupJson(
            hubObj, astraObj, prismObj, pacNovaObj, jungleBlastObj,
            viperFluxObj, orbStrikeObj, fuse2048Obj, starVanguardObj,
            skyWingObj, rexDashObj, gridDuelObj, crownCheckersObj, poolNovaObj,
            themesArr, exportedAtMillis = System.currentTimeMillis()
        )
        return CloudBackupPayload(
            compactJson = fullRoot.toString(),
            contentHash = contentHash
        )
    }

    private fun assembleBackupJson(
        hubObj: JSONObject,
        astraObj: JSONObject,
        prismObj: JSONObject,
        pacNovaObj: JSONObject,
        jungleBlastObj: JSONObject,
        viperFluxObj: JSONObject,
        orbStrikeObj: JSONObject,
        fuse2048Obj: JSONObject,
        starVanguardObj: JSONObject,
        skyWingObj: JSONObject,
        rexDashObj: JSONObject,
        gridDuelObj: JSONObject,
        crownCheckersObj: JSONObject,
        poolNovaObj: JSONObject,
        themesArr: JSONArray,
        exportedAtMillis: Long?
    ): JSONObject = JSONObject().apply {
        put("schemaVersion", SCHEMA_VERSION)
        put("app", "EkHo Gaming")
        if (exportedAtMillis != null) {
            put("exportedAtMillis", exportedAtMillis)
        }
        put("hub", hubObj)
        put("games", JSONObject().apply {
            put(GameRegistry.GAME_ASTRASTACK, astraObj)
            put(GameRegistry.GAME_PRISMBREAK, prismObj)
            put(GameRegistry.GAME_PACNOVA, pacNovaObj)
            put(GameRegistry.GAME_JUNGLEBLAST, jungleBlastObj)
            put(GameRegistry.GAME_VIPERFLUX, viperFluxObj)
            put(GameRegistry.GAME_ORBSTRIKE, orbStrikeObj)
            put(GameRegistry.GAME_FUSE2048, fuse2048Obj)
            put(GameRegistry.GAME_STARVANGUARD, starVanguardObj)
            put(GameRegistry.GAME_SKYWING, skyWingObj)
            put(GameRegistry.GAME_REXDASH, rexDashObj)
            put(GameRegistry.GAME_GRIDDUEL, gridDuelObj)
            put(GameRegistry.GAME_CROWNCHECKERS, crownCheckersObj)
            put(GameRegistry.GAME_POOLNOVA, poolNovaObj)
        })
        put("customThemes", themesArr)
    }

    suspend fun importFullBackupJson(
        rawJson: String,
        hubRepository: HubRepository,
        astraRepository: AstraStackRepository,
        prismRepository: PrismBreakRepository,
        pacNovaRepository: PacNovaRepository,
        jungleBlastRepository: JungleBlastRepository,
        viperFluxRepository: ViperFluxRepository,
        orbStrikeRepository: OrbStrikeRepository,
        fuse2048Repository: Fuse2048Repository,
        starVanguardRepository: StarVanguardRepository,
        skyWingRepository: SkyWingRepository,
        rexDashRepository: RexDashRepository,
        gridDuelRepository: GridDuelRepository,
        crownCheckersRepository: CrownCheckersRepository,
        poolNovaRepository: PoolNovaRepository,
        customThemeStore: CustomThemeStore
    ): Result<BackupImportSummary> {
        val parsed = parseAndValidateBackup(rawJson).getOrElse { return Result.failure(it) }

        // Apply only after structural validation passes
        hubRepository.importStateJson(parsed.hubObj)

        var gamesRestored = 0
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_ASTRASTACK)?.let {
            astraRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_PRISMBREAK)?.let {
            prismRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_PACNOVA)?.let {
            pacNovaRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_JUNGLEBLAST)?.let {
            jungleBlastRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_VIPERFLUX)?.let {
            viperFluxRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_ORBSTRIKE)?.let {
            orbStrikeRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_FUSE2048)?.let {
            fuse2048Repository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_STARVANGUARD)?.let {
            starVanguardRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_SKYWING)?.let {
            skyWingRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_REXDASH)?.let {
            rexDashRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_GRIDDUEL)?.let {
            gridDuelRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_CROWNCHECKERS)?.let {
            crownCheckersRepository.importStateJson(it)
            gamesRestored++
        }
        parsed.gamesObj.optJSONObject(GameRegistry.GAME_POOLNOVA)?.let {
            poolNovaRepository.importStateJson(it)
            gamesRestored++
        }

        customThemeStore.replaceAllFromJsonArray(parsed.themesArr)

        return Result.success(
            BackupImportSummary(
                gamesRestored = gamesRestored,
                customThemesRestored = parsed.themesArr.length()
            )
        )
    }

    suspend fun mergeCloudBackupJson(
        rawCloudJson: String,
        hubRepository: HubRepository,
        astraRepository: AstraStackRepository,
        prismRepository: PrismBreakRepository,
        pacNovaRepository: PacNovaRepository,
        jungleBlastRepository: JungleBlastRepository,
        viperFluxRepository: ViperFluxRepository,
        orbStrikeRepository: OrbStrikeRepository,
        fuse2048Repository: Fuse2048Repository,
        starVanguardRepository: StarVanguardRepository,
        skyWingRepository: SkyWingRepository,
        rexDashRepository: RexDashRepository,
        gridDuelRepository: GridDuelRepository,
        crownCheckersRepository: CrownCheckersRepository,
        poolNovaRepository: PoolNovaRepository,
        customThemeStore: CustomThemeStore
    ): Result<BackupMergeSummary> {
        val cloud = parseAndValidateBackup(rawCloudJson).getOrElse { return Result.failure(it) }

        val localHub = hubRepository.exportStateJson()
        val localAstra = astraRepository.exportStateJson()
        val localPrism = prismRepository.exportStateJson()
        val localPacNova = pacNovaRepository.exportStateJson()
        val localJungleBlast = jungleBlastRepository.exportStateJson()
        val localViperFlux = viperFluxRepository.exportStateJson()
        val localOrbStrike = orbStrikeRepository.exportStateJson()
        val localFuse2048 = fuse2048Repository.exportStateJson()
        val localStarVanguard = starVanguardRepository.exportStateJson()
        val localSkyWing = skyWingRepository.exportStateJson()
        val localRexDash = rexDashRepository.exportStateJson()
        val localGridDuel = gridDuelRepository.exportStateJson()
        val localCrownCheckers = crownCheckersRepository.exportStateJson()
        val localPoolNova = poolNovaRepository.exportStateJson()
        val localThemes = customThemeStore.exportAllToJsonArray()

        val (mergedHub, hubContributed) = mergeHubStateJson(localHub, cloud.hubObj)
        val (mergedAstra, astraContributed) = mergeGameStateJson(
            localObj = localAstra,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_ASTRASTACK)
        )
        val (mergedPrism, prismContributed) = mergeGameStateJson(
            localObj = localPrism,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_PRISMBREAK)
        )
        val (mergedPacNova, pacNovaContributed) = mergeGameStateJson(
            localObj = localPacNova,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_PACNOVA)
        )
        val (mergedJungleBlast, jungleContributed) = mergeGameStateJson(
            localObj = localJungleBlast,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_JUNGLEBLAST)
        )
        val (mergedViperFlux, viperContributed) = mergeGameStateJson(
            localObj = localViperFlux,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_VIPERFLUX)
        )
        val (mergedOrbStrike, orbContributed) = mergeGameStateJson(
            localObj = localOrbStrike,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_ORBSTRIKE)
        )
        val (mergedFuse2048, fuseContributed) = mergeGameStateJson(
            localObj = localFuse2048,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_FUSE2048)
        )
        val (mergedStarVanguard, starContributed) = mergeGameStateJson(
            localObj = localStarVanguard,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_STARVANGUARD)
        )
        val (mergedSkyWing, skyWingContributed) = mergeGameStateJson(
            localObj = localSkyWing,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_SKYWING)
        )
        val (mergedRexDash, rexDashContributed) = mergeGameStateJson(
            localObj = localRexDash,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_REXDASH)
        )
        val (mergedGridDuel, gridDuelContributed) = mergeGameStateJson(
            localObj = localGridDuel,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_GRIDDUEL)
        )
        val (mergedCrownCheckers, crownCheckersContributed) = mergeGameStateJson(
            localObj = localCrownCheckers,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_CROWNCHECKERS)
        )
        val (mergedPoolNova, poolNovaContributed) = mergeGameStateJson(
            localObj = localPoolNova,
            cloudObj = cloud.gamesObj.optJSONObject(GameRegistry.GAME_POOLNOVA)
        )
        val (mergedThemes, themesContributed) = mergeCustomThemesJsonArray(localThemes, cloud.themesArr)

        hubRepository.importStateJson(mergedHub)
        var gamesRestored = 0
        if (mergedAstra != null) {
            astraRepository.importStateJson(mergedAstra)
            gamesRestored++
        }
        if (mergedPrism != null) {
            prismRepository.importStateJson(mergedPrism)
            gamesRestored++
        }
        if (mergedPacNova != null) {
            pacNovaRepository.importStateJson(mergedPacNova)
            gamesRestored++
        }
        if (mergedJungleBlast != null) {
            jungleBlastRepository.importStateJson(mergedJungleBlast)
            gamesRestored++
        }
        if (mergedViperFlux != null) {
            viperFluxRepository.importStateJson(mergedViperFlux)
            gamesRestored++
        }
        if (mergedOrbStrike != null) {
            orbStrikeRepository.importStateJson(mergedOrbStrike)
            gamesRestored++
        }
        if (mergedFuse2048 != null) {
            fuse2048Repository.importStateJson(mergedFuse2048)
            gamesRestored++
        }
        if (mergedStarVanguard != null) {
            starVanguardRepository.importStateJson(mergedStarVanguard)
            gamesRestored++
        }
        if (mergedSkyWing != null) {
            skyWingRepository.importStateJson(mergedSkyWing)
            gamesRestored++
        }
        if (mergedRexDash != null) {
            rexDashRepository.importStateJson(mergedRexDash)
            gamesRestored++
        }
        if (mergedGridDuel != null) {
            gridDuelRepository.importStateJson(mergedGridDuel)
            gamesRestored++
        }
        if (mergedCrownCheckers != null) {
            crownCheckersRepository.importStateJson(mergedCrownCheckers)
            gamesRestored++
        }
        if (mergedPoolNova != null) {
            poolNovaRepository.importStateJson(mergedPoolNova)
            gamesRestored++
        }
        customThemeStore.replaceAllFromJsonArray(mergedThemes)

        return Result.success(
            BackupMergeSummary(
                gamesRestored = gamesRestored,
                customThemesRestored = mergedThemes.length(),
                mergedLocalProgress = hubContributed || astraContributed || prismContributed ||
                    pacNovaContributed || jungleContributed || viperContributed ||
                    orbContributed || fuseContributed || starContributed ||
                    skyWingContributed || rexDashContributed || gridDuelContributed ||
                    crownCheckersContributed || poolNovaContributed || themesContributed
            )
        )
    }

    private fun parseAndValidateBackup(rawJson: String): Result<ValidatedBackup> {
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
        return Result.success(ValidatedBackup(hubObj, gamesObj, themesArr))
    }

    internal fun mergeHubStateJson(localObj: JSONObject, cloudObj: JSONObject): Pair<JSONObject, Boolean> {
        val merged = JSONObject(cloudObj.toString())

        val installedUnion = mutableSetOf<String>()
        listOf(cloudObj.optJSONArray("installedGameIds"), localObj.optJSONArray("installedGameIds")).forEach { arr ->
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val id = arr.optString(i).trim()
                    if (id.isNotBlank() && GameRegistry.byId(id) != null) {
                        installedUnion.add(id)
                    }
                }
            }
        }
        merged.put("installedGameIds", JSONArray(installedUnion.sorted()))
        merged.put(
            "unlockAllThemes",
            localObj.optBoolean("unlockAllThemes", false) || cloudObj.optBoolean("unlockAllThemes", false)
        )
        merged.put(
            "reminderOnboardingSeen",
            localObj.optBoolean("reminderOnboardingSeen", false) || cloudObj.optBoolean("reminderOnboardingSeen", false)
        )
        merged.put("leaderboardOnboardingSeen", true)

        val localLast = localObj.optLong("lastPlayedEpochDay", 0L).coerceAtLeast(0L)
        val cloudLast = cloudObj.optLong("lastPlayedEpochDay", 0L).coerceAtLeast(0L)
        val localCurr = localObj.optInt("currentStreakDays", 1).coerceAtLeast(1)
        val cloudCurr = cloudObj.optInt("currentStreakDays", 1).coerceAtLeast(1)
        val localBest = localObj.optInt("bestStreakDays", 1).coerceAtLeast(1)
        val cloudBest = cloudObj.optInt("bestStreakDays", 1).coerceAtLeast(1)

        val mergedLast = max(localLast, cloudLast)
        val mergedCurr = when {
            cloudLast > localLast -> cloudCurr
            localLast > cloudLast -> {
                val continued = if (localLast == cloudLast + 1L && cloudLast > 0L) cloudCurr + 1 else localCurr
                max(localCurr, continued)
            }
            else -> max(localCurr, cloudCurr)
        }
        val mergedBest = max(max(localBest, cloudBest), mergedCurr)

        merged.put("lastPlayedEpochDay", mergedLast)
        merged.put("currentStreakDays", mergedCurr)
        merged.put("bestStreakDays", mergedBest)

        val cloudOrder = cloudObj.optJSONArray("gameOrder")?.takeIf { it.length() > 0 }
        val localOrder = localObj.optJSONArray("gameOrder")?.takeIf { it.length() > 0 }
        val orderContributed = cloudOrder == null && localOrder != null
        val chosenOrder = cloudOrder ?: localOrder
        if (chosenOrder != null) {
            merged.put("gameOrder", chosenOrder)
        }

        val contributed = mergedLast > cloudLast || mergedCurr > cloudCurr || mergedBest > cloudBest || orderContributed
        return merged to contributed
    }

    internal fun mergeGameStateJson(
        localObj: JSONObject?,
        cloudObj: JSONObject?
    ): Pair<JSONObject?, Boolean> {
        if (cloudObj == null && localObj == null) return null to false
        if (cloudObj == null) return localObj!! to true
        if (localObj == null) return cloudObj to false

        val merged = JSONObject(cloudObj.toString())
        var contributed = false

        val localLevel = localObj.optInt("highestUnlockedLevel", 1).coerceIn(1, 120)
        val cloudLevel = cloudObj.optInt("highestUnlockedLevel", 1).coerceIn(1, 120)
        if (localLevel > cloudLevel) contributed = true
        merged.put("highestUnlockedLevel", max(localLevel, cloudLevel))

        val (mergedStarsCsv, starsContributed) = mergeCsvIntMaps(
            localObj.optString("levelStarsCsv", ""),
            cloudObj.optString("levelStarsCsv", "")
        )
        if (starsContributed) contributed = true
        merged.put("levelStarsCsv", mergedStarsCsv)

        val (mergedScoresCsv, scoresContributed) = mergeCsvIntMaps(
            localObj.optString("levelBestScoresCsv", ""),
            cloudObj.optString("levelBestScoresCsv", "")
        )
        if (scoresContributed) contributed = true
        merged.put("levelBestScoresCsv", mergedScoresCsv)

        val maxKeys = listOf(
            "endlessHighScore" to 0,
            "endlessBestWave" to 1,
            "totalLinesCleared" to 0,
            "totalQuadsCleared" to 0,
            "totalBricksBroken" to 0,
            "totalPelletsEaten" to 0,
            "totalGhostsEaten" to 0,
            "bestGhostCombo" to 0,
            "totalGemsCollected" to 0,
            "totalBlocksPlaced" to 0,
            "perfectClears" to 0,
            "gamesPlayed" to 0,
            "bossesDefeated" to 0,
            "maxComboEver" to 0,
            "bestCombo" to 0,
            "totalPowerUpsCollected" to 0,
            "totalCoresAbsorbed" to 0,
            "totalPortalsUsed" to 0,
            "maxSnakeLength" to 0,
            "totalOrbsPopped" to 0,
            "totalCascadeDrops" to 0,
            "totalShotsFired" to 0,
            "totalSpecialsUsed" to 0,
            "totalMerges" to 0,
            "highestTileEver" to 0,
            "totalSealsBroken" to 0,
            "totalMoves" to 0,
            "totalEnemiesDestroyed" to 0,
            "totalGatesPassed" to 0,
            "totalRingsCollected" to 0,
            "totalFlaps" to 0,
            "totalDistanceMeters" to 0,
            "totalObstaclesCleared" to 0,
            "totalFossilsCollected" to 0,
            "totalDuelsPlayed" to 0,
            "totalWins" to 0,
            "totalMovesPlaced" to 0,
            "totalThreeInRowWins" to 0,
            "totalFourInRowWins" to 0,
            "totalPerfectBlocks" to 0,
            "bestWinStreak" to 0,
            "totalCaptures" to 0,
            "totalMultiCaptures" to 0,
            "totalKingsPromoted" to 0,
            "totalBallsPocketed" to 0,
            "totalEightBallsSunk" to 0,
            "totalCleanRacks" to 0,
            "totalAiWins" to 0,
            "totalTwoPlayerMatches" to 0,
            "customThemesCreated" to 0
        )
        for ((key, defaultVal) in maxKeys) {
            if (localObj.has(key) || cloudObj.has(key)) {
                val lVal = localObj.optInt(key, defaultVal)
                val cVal = cloudObj.optInt(key, defaultVal)
                if (lVal > cVal) contributed = true
                merged.put(key, max(lVal, cVal))
            }
        }

        val tutorialSeen = localObj.optBoolean("tutorialSeen", false) || cloudObj.optBoolean("tutorialSeen", false)
        merged.put("tutorialSeen", tutorialSeen)

        val localRun = localObj.optString("endlessRunJson", "")
        val cloudRun = cloudObj.optString("endlessRunJson", "")
        when {
            localRun.isBlank() && cloudRun.isBlank() -> merged.remove("endlessRunJson")
            localRun.isNotBlank() && cloudRun.isBlank() -> {
                merged.put("endlessRunJson", localRun)
                contributed = true
            }
            localRun.isBlank() && cloudRun.isNotBlank() -> merged.put("endlessRunJson", cloudRun)
            else -> {
                val (localScore, localWave) = parseEndlessRunMetric(localRun)
                val (cloudScore, cloudWave) = parseEndlessRunMetric(cloudRun)
                val localIsBetter = localScore > cloudScore || (localScore == cloudScore && localWave > cloudWave)
                if (localIsBetter) {
                    merged.put("endlessRunJson", localRun)
                    contributed = true
                } else {
                    merged.put("endlessRunJson", cloudRun)
                }
            }
        }

        return merged to contributed
    }

    internal fun mergeCustomThemesJsonArray(
        localArr: JSONArray,
        cloudArr: JSONArray
    ): Pair<JSONArray, Boolean> {
        val merged = JSONArray()
        val seenIds = mutableSetOf<String>()
        for (i in 0 until cloudArr.length()) {
            val obj = cloudArr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").trim()
            if (id.isNotBlank() && seenIds.add(id)) {
                merged.put(obj)
            }
        }
        var contributed = false
        for (i in 0 until localArr.length()) {
            val obj = localArr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").trim()
            if (id.isNotBlank() && seenIds.add(id)) {
                merged.put(obj)
                contributed = true
            }
        }
        return merged to contributed
    }

    private fun mergeCsvIntMaps(localCsv: String, cloudCsv: String): Pair<String, Boolean> {
        val localMap = parseCsvIntMap(localCsv)
        val cloudMap = parseCsvIntMap(cloudCsv)
        val allKeys = (localMap.keys + cloudMap.keys).sorted()
        var contributed = false
        val merged = mutableMapOf<Int, Int>()
        for (k in allKeys) {
            val l = localMap[k] ?: 0
            val c = cloudMap[k] ?: 0
            if (l > c) contributed = true
            merged[k] = max(l, c)
        }
        val serialized = merged.entries.sortedBy { it.key }.joinToString(";") { "${it.key}:${it.value}" }
        return serialized to contributed
    }

    private fun parseCsvIntMap(raw: String): Map<Int, Int> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val k = parts[0].toIntOrNull()
                val v = parts[1].toIntOrNull()
                if (k != null && v != null) k to v else null
            } else null
        }.toMap()
    }

    private fun parseEndlessRunMetric(rawJson: String): Pair<Int, Int> {
        return runCatching {
            val obj = JSONObject(rawJson)
            val score = obj.optInt("score", 0)
            val wave = obj.optInt("endlessWave", obj.optInt("wave", 1))
            score to wave
        }.getOrDefault(0 to 1)
    }
}
