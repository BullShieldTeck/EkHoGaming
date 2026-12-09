package re.ekho.gaming.core.leaderboard

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import re.ekho.gaming.core.update.UpdateChecker
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object LeaderboardClient {
    private const val TIMEOUT_MS = 12_000
    private const val MAX_REDIRECTS = 5
    const val MAX_CLOUD_SAVE_CHARS = 45_000
    const val GLOBAL_GAME_ID = "global"

    fun sha256Hex(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                append(String.format("%02x", b.toInt() and 0xFF))
            }
        }
    }

    fun passwordProofHex(rawPassword: String): String = sha256Hex("ekho_pw_v1|$rawPassword")

    fun hmacSha256Hex(payload: String, secret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val digest = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
        return buildString(digest.size * 2) {
            for (b in digest) {
                append(String.format("%02x", b.toInt() and 0xFF))
            }
        }
    }

    fun parseLeaderboardJson(
        jsonBody: String,
        expectedGameId: String,
        expectedMode: LeaderboardMode,
        nowMs: Long = System.currentTimeMillis()
    ): LeaderboardLoadState {
        return runCatching {
            val root = JSONObject(jsonBody)
            if (!root.optBoolean("ok", false)) {
                val err = root.optString("error", "").ifBlank { "Réponse serveur invalide." }
                return LeaderboardLoadState.Error(err)
            }
            val entries = mutableListOf<LeaderboardEntry>()
            val arr = root.optJSONArray("entries")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    entries.add(parseEntry(item))
                }
            }
            val myEntry = root.optJSONObject("myEntry")?.let { parseEntry(it) }
            val totalPlayers = root.optInt("totalPlayers", entries.size)
            LeaderboardLoadState.Loaded(
                LeaderboardBoardData(
                    gameId = root.optString("gameId", expectedGameId).ifBlank { expectedGameId },
                    mode = expectedMode,
                    totalPlayers = totalPlayers,
                    entries = entries,
                    myEntry = myEntry,
                    fetchedAtMs = nowMs
                )
            )
        }.getOrElse {
            LeaderboardLoadState.Error("Impossible de lire le classement.")
        }
    }

    fun parsePseudoResponseJson(jsonBody: String, fallbackPseudo: String): PseudoActionResult {
        return runCatching {
            val root = JSONObject(jsonBody)
            if (root.optBoolean("ok", false)) {
                val finalPseudo = root.optString("pseudo", fallbackPseudo).ifBlank { fallbackPseudo }
                return PseudoActionResult.Success(finalPseudo)
            }
            val code = root.optString("code", "").trim()
            val errorMsg = root.optString("error", "").ifBlank { "Impossible d'enregistrer ce pseudo." }
            when (code) {
                "PSEUDO_TAKEN" -> PseudoActionResult.PseudoTaken(errorMsg)
                "INVALID_PSEUDO" -> PseudoActionResult.InvalidPseudo(errorMsg)
                "PASSWORD_REQUIRED", "INVALID_PASSWORD" -> PseudoActionResult.InvalidPassword(errorMsg)
                else -> PseudoActionResult.Error(errorMsg)
            }
        }.getOrElse {
            PseudoActionResult.Error("Réponse serveur illisible.")
        }
    }

    fun parseLoginResponseJson(jsonBody: String): LoginActionResult {
        return runCatching {
            val root = JSONObject(jsonBody)
            if (root.optBoolean("ok", false)) {
                val playerId = root.optString("playerId", "").trim()
                val pseudo = root.optString("pseudo", "").trim()
                val saveJson = root.optString("saveJson", "")
                if (playerId.isBlank() || pseudo.isBlank()) {
                    return LoginActionResult.Error("Réponse de connexion incomplète.")
                }
                return LoginActionResult.Success(
                    playerId = playerId,
                    pseudo = pseudo,
                    saveJson = saveJson
                )
            }
            val code = root.optString("code", "").trim()
            val errorMsg = root.optString("error", "").ifBlank { "Impossible de se connecter." }
            when (code) {
                "ACCOUNT_NOT_FOUND" -> LoginActionResult.AccountNotFound(errorMsg)
                "WRONG_PASSWORD" -> LoginActionResult.WrongPassword(errorMsg)
                "ACCOUNT_BANNED" -> LoginActionResult.AccountBanned(errorMsg)
                "INVALID_PSEUDO", "INVALID_PASSWORD" -> LoginActionResult.InvalidInput(errorMsg)
                else -> LoginActionResult.Error(errorMsg)
            }
        }.getOrElse {
            LoginActionResult.Error("Réponse serveur illisible.")
        }
    }

    fun parsePasswordChangeResponseJson(jsonBody: String): PasswordChangeResult {
        return runCatching {
            val root = JSONObject(jsonBody)
            if (root.optBoolean("ok", false)) {
                return PasswordChangeResult.Success
            }
            val code = root.optString("code", "").trim()
            val errorMsg = root.optString("error", "").ifBlank { "Impossible de modifier le mot de passe." }
            when (code) {
                "WRONG_PASSWORD" -> PasswordChangeResult.WrongPassword(errorMsg)
                "INVALID_PASSWORD", "PASSWORD_REQUIRED" -> PasswordChangeResult.InvalidPassword(errorMsg)
                "ACCOUNT_BANNED" -> PasswordChangeResult.AccountBanned(errorMsg)
                else -> PasswordChangeResult.Error(errorMsg)
            }
        }.getOrElse {
            PasswordChangeResult.Error("Réponse serveur illisible.")
        }
    }

    suspend fun fetchLeaderboard(
        context: Context,
        baseUrl: String,
        gameId: String,
        mode: LeaderboardMode,
        playerId: String = "",
        limit: Int = 50,
        userAgent: String = "EkHoGaming-Android"
    ): LeaderboardLoadState = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank()) return@withContext LeaderboardLoadState.NotConfigured
        if (!UpdateChecker.hasInternetConnection(context)) return@withContext LeaderboardLoadState.NoInternet

        try {
            val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
            val query = buildString {
                append(baseUrl)
                append(if (baseUrl.contains("?")) "&" else "?")
                append("action=leaderboard")
                append("&gameId=").append(enc(gameId))
                append("&mode=").append(enc(mode.apiValue))
                if (playerId.isNotBlank()) {
                    append("&playerId=").append(enc(playerId))
                }
                append("&limit=").append(limit.coerceIn(1, 100))
            }
            val (code, body) = executeGet(query, userAgent)
            if (code in 200..299) {
                parseLeaderboardJson(body, gameId, mode)
            } else {
                LeaderboardLoadState.Error("Erreur serveur HTTP $code.")
            }
        } catch (_: UnknownHostException) {
            LeaderboardLoadState.NoInternet
        } catch (_: ConnectException) {
            LeaderboardLoadState.NoInternet
        } catch (_: SocketTimeoutException) {
            LeaderboardLoadState.NoInternet
        } catch (_: NoRouteToHostException) {
            LeaderboardLoadState.NoInternet
        } catch (_: Exception) {
            LeaderboardLoadState.Error("Impossible de charger le classement pour le moment.")
        }
    }

    suspend fun registerAccount(
        context: Context,
        baseUrl: String,
        secret: String,
        playerId: String,
        pseudo: String,
        rawPassword: String,
        userAgent: String = "EkHoGaming-Android"
    ): PseudoActionResult = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || secret.isBlank()) return@withContext PseudoActionResult.NotConfigured
        val cleanPseudo = LeaderboardValidator.sanitizePseudo(pseudo)
        if (cleanPseudo.length !in LeaderboardValidator.MIN_PSEUDO_LENGTH..LeaderboardValidator.MAX_PSEUDO_LENGTH) {
            return@withContext PseudoActionResult.InvalidPseudo(
                "Le pseudo doit contenir entre ${LeaderboardValidator.MIN_PSEUDO_LENGTH} et ${LeaderboardValidator.MAX_PSEUDO_LENGTH} caractères."
            )
        }
        if (!LeaderboardValidator.isValidPassword(rawPassword)) {
            return@withContext PseudoActionResult.InvalidPassword(
                "Le mot de passe doit contenir au moins ${LeaderboardValidator.MIN_PASSWORD_LENGTH} caractères."
            )
        }
        if (!UpdateChecker.hasInternetConnection(context)) return@withContext PseudoActionResult.NoInternet

        try {
            val ts = System.currentTimeMillis()
            val passwordProof = passwordProofHex(rawPassword)
            val sig = hmacSha256Hex("register|$playerId|$cleanPseudo|$passwordProof|$ts", secret)
            val json = JSONObject().apply {
                put("action", "register")
                put("playerId", playerId)
                put("pseudo", cleanPseudo)
                put("passwordProof", passwordProof)
                put("ts", ts)
                put("sig", sig)
            }.toString()

            val (code, body) = executePostJson(baseUrl, json, userAgent)
            if (code in 200..299) {
                parsePseudoResponseJson(body, cleanPseudo)
            } else {
                PseudoActionResult.Error("Erreur serveur HTTP $code.")
            }
        } catch (_: UnknownHostException) {
            PseudoActionResult.NoInternet
        } catch (_: ConnectException) {
            PseudoActionResult.NoInternet
        } catch (_: SocketTimeoutException) {
            PseudoActionResult.NoInternet
        } catch (_: NoRouteToHostException) {
            PseudoActionResult.NoInternet
        } catch (_: Exception) {
            PseudoActionResult.Error("Création du compte impossible pour le moment.")
        }
    }

    suspend fun renamePseudo(
        context: Context,
        baseUrl: String,
        secret: String,
        playerId: String,
        pseudo: String,
        userAgent: String = "EkHoGaming-Android"
    ): PseudoActionResult = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || secret.isBlank()) return@withContext PseudoActionResult.NotConfigured
        val cleanPseudo = LeaderboardValidator.sanitizePseudo(pseudo)
        if (cleanPseudo.length !in LeaderboardValidator.MIN_PSEUDO_LENGTH..LeaderboardValidator.MAX_PSEUDO_LENGTH) {
            return@withContext PseudoActionResult.InvalidPseudo(
                "Le pseudo doit contenir entre ${LeaderboardValidator.MIN_PSEUDO_LENGTH} et ${LeaderboardValidator.MAX_PSEUDO_LENGTH} caractères."
            )
        }
        if (!UpdateChecker.hasInternetConnection(context)) return@withContext PseudoActionResult.NoInternet

        try {
            val ts = System.currentTimeMillis()
            val sig = hmacSha256Hex("rename|$playerId|$cleanPseudo|$ts", secret)
            val json = JSONObject().apply {
                put("action", "rename")
                put("playerId", playerId)
                put("pseudo", cleanPseudo)
                put("ts", ts)
                put("sig", sig)
            }.toString()

            val (code, body) = executePostJson(baseUrl, json, userAgent)
            if (code in 200..299) {
                parsePseudoResponseJson(body, cleanPseudo)
            } else {
                PseudoActionResult.Error("Erreur serveur HTTP $code.")
            }
        } catch (_: UnknownHostException) {
            PseudoActionResult.NoInternet
        } catch (_: ConnectException) {
            PseudoActionResult.NoInternet
        } catch (_: SocketTimeoutException) {
            PseudoActionResult.NoInternet
        } catch (_: NoRouteToHostException) {
            PseudoActionResult.NoInternet
        } catch (_: Exception) {
            PseudoActionResult.Error("Impossible de modifier ce pseudo pour le moment.")
        }
    }

    suspend fun loginAccount(
        context: Context,
        baseUrl: String,
        secret: String,
        pseudo: String,
        rawPassword: String,
        userAgent: String = "EkHoGaming-Android"
    ): LoginActionResult = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || secret.isBlank()) return@withContext LoginActionResult.NotConfigured
        val cleanPseudo = LeaderboardValidator.sanitizePseudo(pseudo)
        if (cleanPseudo.length !in LeaderboardValidator.MIN_PSEUDO_LENGTH..LeaderboardValidator.MAX_PSEUDO_LENGTH) {
            return@withContext LoginActionResult.InvalidInput(
                "Le pseudo doit contenir entre ${LeaderboardValidator.MIN_PSEUDO_LENGTH} et ${LeaderboardValidator.MAX_PSEUDO_LENGTH} caractères."
            )
        }
        if (!LeaderboardValidator.isValidPassword(rawPassword)) {
            return@withContext LoginActionResult.InvalidInput(
                "Le mot de passe doit contenir au moins ${LeaderboardValidator.MIN_PASSWORD_LENGTH} caractères."
            )
        }
        if (!UpdateChecker.hasInternetConnection(context)) return@withContext LoginActionResult.NoInternet

        try {
            val ts = System.currentTimeMillis()
            val passwordProof = passwordProofHex(rawPassword)
            val sig = hmacSha256Hex("login|$cleanPseudo|$passwordProof|$ts", secret)
            val json = JSONObject().apply {
                put("action", "login")
                put("pseudo", cleanPseudo)
                put("passwordProof", passwordProof)
                put("ts", ts)
                put("sig", sig)
            }.toString()

            val (code, body) = executePostJson(baseUrl, json, userAgent)
            if (code in 200..299) {
                parseLoginResponseJson(body)
            } else {
                LoginActionResult.Error("Erreur serveur HTTP $code.")
            }
        } catch (_: UnknownHostException) {
            LoginActionResult.NoInternet
        } catch (_: ConnectException) {
            LoginActionResult.NoInternet
        } catch (_: SocketTimeoutException) {
            LoginActionResult.NoInternet
        } catch (_: NoRouteToHostException) {
            LoginActionResult.NoInternet
        } catch (_: Exception) {
            LoginActionResult.Error("Connexion impossible pour le moment.")
        }
    }

    suspend fun changePassword(
        context: Context,
        baseUrl: String,
        secret: String,
        playerId: String,
        currentPassword: String,
        newPassword: String,
        userAgent: String = "EkHoGaming-Android"
    ): PasswordChangeResult = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || secret.isBlank()) return@withContext PasswordChangeResult.NotConfigured
        if (playerId.isBlank()) return@withContext PasswordChangeResult.Error("Compte introuvable.")
        if (!LeaderboardValidator.isValidPassword(currentPassword)) {
            return@withContext PasswordChangeResult.InvalidPassword("Mot de passe actuel invalide.")
        }
        if (!LeaderboardValidator.isValidPassword(newPassword)) {
            return@withContext PasswordChangeResult.InvalidPassword(
                "Le nouveau mot de passe doit contenir au moins ${LeaderboardValidator.MIN_PASSWORD_LENGTH} caractères."
            )
        }
        if (currentPassword == newPassword) {
            return@withContext PasswordChangeResult.InvalidPassword(
                "Le nouveau mot de passe doit être différent de l'actuel."
            )
        }
        if (!UpdateChecker.hasInternetConnection(context)) return@withContext PasswordChangeResult.NoInternet

        try {
            val ts = System.currentTimeMillis()
            val currentProof = passwordProofHex(currentPassword)
            val newProof = passwordProofHex(newPassword)
            val sig = hmacSha256Hex("change_password|$playerId|$currentProof|$newProof|$ts", secret)
            val json = JSONObject().apply {
                put("action", "change_password")
                put("playerId", playerId)
                put("currentPasswordProof", currentProof)
                put("newPasswordProof", newProof)
                put("ts", ts)
                put("sig", sig)
            }.toString()

            val (code, body) = executePostJson(baseUrl, json, userAgent)
            if (code in 200..299) {
                parsePasswordChangeResponseJson(body)
            } else {
                PasswordChangeResult.Error("Erreur serveur HTTP $code.")
            }
        } catch (_: UnknownHostException) {
            PasswordChangeResult.NoInternet
        } catch (_: ConnectException) {
            PasswordChangeResult.NoInternet
        } catch (_: SocketTimeoutException) {
            PasswordChangeResult.NoInternet
        } catch (_: NoRouteToHostException) {
            PasswordChangeResult.NoInternet
        } catch (_: Exception) {
            PasswordChangeResult.Error("Modification du mot de passe impossible pour le moment.")
        }
    }

    suspend fun uploadCloudSave(
        context: Context,
        baseUrl: String,
        secret: String,
        playerId: String,
        pseudo: String,
        saveJson: String,
        userAgent: String = "EkHoGaming-Android"
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || secret.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not configured"))
        }
        if (!UpdateChecker.hasInternetConnection(context)) {
            return@withContext Result.failure(IllegalStateException("Offline"))
        }
        val cleanPseudo = LeaderboardValidator.sanitizePseudo(pseudo)
        if (!LeaderboardValidator.isValidPseudo(cleanPseudo)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid pseudo"))
        }
        if (saveJson.isBlank() || saveJson.length > MAX_CLOUD_SAVE_CHARS) {
            return@withContext Result.failure(IllegalArgumentException("Cloud save invalid or too large"))
        }

        runCatching {
            val ts = System.currentTimeMillis()
            val saveHash = sha256Hex(saveJson)
            val payload = "save_cloud|$playerId|${saveJson.length}|$saveHash|$ts"
            val sig = hmacSha256Hex(payload, secret)
            val json = JSONObject().apply {
                put("action", "save_cloud")
                put("playerId", playerId)
                put("pseudo", cleanPseudo)
                put("saveJson", saveJson)
                put("ts", ts)
                put("sig", sig)
            }.toString()

            val (code, body) = executePostJson(baseUrl, json, userAgent)
            if (code !in 200..299) {
                error("HTTP $code")
            }
            val root = JSONObject(body)
            if (!root.optBoolean("ok", false)) {
                error(root.optString("error", "Erreur de sauvegarde Cloud"))
            }
            true
        }
    }

    suspend fun submitScore(
        context: Context,
        baseUrl: String,
        secret: String,
        playerId: String,
        pseudo: String,
        gameId: String,
        mode: LeaderboardMode,
        primaryScore: Int,
        secondaryScore: Int,
        badges: Int,
        highestLevel: Int,
        appVersion: String,
        userAgent: String = "EkHoGaming-Android"
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || secret.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not configured"))
        }
        if (!UpdateChecker.hasInternetConnection(context)) {
            return@withContext Result.failure(IllegalStateException("Offline"))
        }
        val cleanPseudo = LeaderboardValidator.sanitizePseudo(pseudo)
        if (cleanPseudo.length !in LeaderboardValidator.MIN_PSEUDO_LENGTH..LeaderboardValidator.MAX_PSEUDO_LENGTH) {
            return@withContext Result.failure(IllegalArgumentException("Invalid pseudo"))
        }

        runCatching {
            val ts = System.currentTimeMillis()
            val payload = "submit|$playerId|$gameId|${mode.apiValue}|$primaryScore|$secondaryScore|$badges|$highestLevel|$ts"
            val sig = hmacSha256Hex(payload, secret)
            val json = JSONObject().apply {
                put("action", "submit")
                put("playerId", playerId)
                put("pseudo", cleanPseudo)
                put("gameId", gameId)
                put("mode", mode.apiValue)
                put("primaryScore", primaryScore)
                put("secondaryScore", secondaryScore)
                put("badges", badges)
                put("highestLevel", highestLevel)
                put("appVersion", appVersion)
                put("ts", ts)
                put("sig", sig)
            }.toString()

            val (code, body) = executePostJson(baseUrl, json, userAgent)
            if (code !in 200..299) {
                error("HTTP $code")
            }
            val root = JSONObject(body)
            if (!root.optBoolean("ok", false)) {
                error(root.optString("error", "Erreur d'envoi"))
            }
            true
        }
    }

    suspend fun deletePlayerData(
        context: Context,
        baseUrl: String,
        secret: String,
        playerId: String,
        userAgent: String = "EkHoGaming-Android"
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        if (baseUrl.isBlank() || secret.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Not configured"))
        }
        if (!UpdateChecker.hasInternetConnection(context)) {
            return@withContext Result.failure(IllegalStateException("Offline"))
        }
        runCatching {
            val ts = System.currentTimeMillis()
            val sig = hmacSha256Hex("delete_player|$playerId|$ts", secret)
            val json = JSONObject().apply {
                put("action", "delete_player")
                put("playerId", playerId)
                put("ts", ts)
                put("sig", sig)
            }.toString()

            val (code, body) = executePostJson(baseUrl, json, userAgent)
            if (code !in 200..299) {
                error("HTTP $code")
            }
            val root = JSONObject(body)
            if (!root.optBoolean("ok", false)) {
                error(root.optString("error", "Erreur de suppression"))
            }
            true
        }
    }

    private fun parseEntry(obj: JSONObject): LeaderboardEntry = LeaderboardEntry(
        rank = obj.optInt("rank", 0),
        pseudo = obj.optString("pseudo", "Joueur"),
        primaryScore = obj.optInt("primaryScore", 0),
        secondaryScore = obj.optInt("secondaryScore", 0),
        badges = obj.optInt("badges", 0),
        highestLevel = obj.optInt("highestLevel", 1),
        gamesCount = obj.optInt("gamesCount", 1).coerceAtLeast(1),
        updatedAt = obj.optString("updatedAt", ""),
        isMe = obj.optBoolean("isMe", false)
    )

    private fun executeGet(urlString: String, userAgent: String): Pair<Int, String> {
        var currentUrl = urlString
        for (hop in 0 until MAX_REDIRECTS) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", userAgent)
            }
            try {
                val code = conn.responseCode
                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = conn.getHeaderField("Location")
                    if (!location.isNullOrBlank()) {
                        currentUrl = URL(URL(currentUrl), location).toString()
                        continue
                    }
                }
                val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                return code to body
            } finally {
                conn.disconnect()
            }
        }
        error("Too many redirects")
    }

    private fun executePostJson(baseUrl: String, jsonBody: String, userAgent: String): Pair<Int, String> {
        val conn = (URL(baseUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = false
            doOutput = true
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", userAgent)
        }
        try {
            conn.outputStream.use { out ->
                out.write(jsonBody.toByteArray(Charsets.UTF_8))
            }
            val code = conn.responseCode
            // Google Apps Script responds with 302 pointing to script.googleusercontent.com (must be fetched via GET)
            if (code in listOf(301, 302, 303, 307, 308)) {
                val location = conn.getHeaderField("Location")
                if (!location.isNullOrBlank()) {
                    val target = URL(URL(baseUrl), location).toString()
                    return executeGet(target, userAgent)
                }
            }
            val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return code to body
        } finally {
            conn.disconnect()
        }
    }
}
