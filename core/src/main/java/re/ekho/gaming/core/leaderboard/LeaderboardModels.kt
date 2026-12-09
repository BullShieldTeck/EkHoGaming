package re.ekho.gaming.core.leaderboard

enum class LeaderboardMode(val apiValue: String, val label: String) {
    CAMPAIGN("campaign", "Campagne"),
    ENDLESS("endless", "Infini")
}

data class LeaderboardEntry(
    val rank: Int,
    val pseudo: String,
    val primaryScore: Int,
    val secondaryScore: Int,
    val badges: Int,
    val highestLevel: Int,
    val gamesCount: Int = 1,
    val updatedAt: String,
    val isMe: Boolean
)

data class LeaderboardBoardData(
    val gameId: String,
    val mode: LeaderboardMode,
    val totalPlayers: Int,
    val entries: List<LeaderboardEntry>,
    val myEntry: LeaderboardEntry?,
    val fetchedAtMs: Long = System.currentTimeMillis()
)

sealed interface LeaderboardLoadState {
    data object Idle : LeaderboardLoadState
    data object Loading : LeaderboardLoadState
    data class Loaded(val data: LeaderboardBoardData) : LeaderboardLoadState
    data object NoInternet : LeaderboardLoadState
    data object NotConfigured : LeaderboardLoadState
    data class Error(val message: String) : LeaderboardLoadState
}

sealed interface PseudoActionResult {
    data class Success(val pseudo: String) : PseudoActionResult
    data class PseudoTaken(val message: String) : PseudoActionResult
    data class InvalidPseudo(val message: String) : PseudoActionResult
    data class InvalidPassword(val message: String) : PseudoActionResult
    data object NoInternet : PseudoActionResult
    data object NotConfigured : PseudoActionResult
    data class Error(val message: String) : PseudoActionResult
}

sealed interface LoginActionResult {
    data class Success(val playerId: String, val pseudo: String, val saveJson: String) : LoginActionResult
    data class AccountNotFound(val message: String) : LoginActionResult
    data class WrongPassword(val message: String) : LoginActionResult
    data class AccountBanned(val message: String) : LoginActionResult
    data class InvalidInput(val message: String) : LoginActionResult
    data object NoInternet : LoginActionResult
    data object NotConfigured : LoginActionResult
    data class Error(val message: String) : LoginActionResult
}

sealed interface PasswordChangeResult {
    data object Success : PasswordChangeResult
    data class WrongPassword(val message: String) : PasswordChangeResult
    data class InvalidPassword(val message: String) : PasswordChangeResult
    data class AccountBanned(val message: String) : PasswordChangeResult
    data object NoInternet : PasswordChangeResult
    data object NotConfigured : PasswordChangeResult
    data class Error(val message: String) : PasswordChangeResult
}

object LeaderboardValidator {
    const val MIN_PSEUDO_LENGTH = 3
    const val MAX_PSEUDO_LENGTH = 16
    const val MIN_PASSWORD_LENGTH = 6
    const val MAX_PASSWORD_LENGTH = 64

    private val allowedCharsRegex = Regex("""[^A-Za-z0-9À-ÖØ-öø-ÿ _.\-]""")
    private val whitespaceRegex = Regex("""\s+""")

    fun sanitizePseudo(raw: String): String {
        var cleaned = allowedCharsRegex.replace(raw, "")
        cleaned = whitespaceRegex.replace(cleaned, " ").trim()
        while (cleaned.isNotEmpty() && cleaned[0] in charArrayOf('=', '+', '-', '@')) {
            cleaned = cleaned.drop(1).trim()
        }
        return if (cleaned.length > MAX_PSEUDO_LENGTH) {
            cleaned.take(MAX_PSEUDO_LENGTH).trimEnd()
        } else {
            cleaned
        }
    }

    fun isValidPseudo(raw: String): Boolean {
        val cleaned = sanitizePseudo(raw)
        return cleaned.length in MIN_PSEUDO_LENGTH..MAX_PSEUDO_LENGTH
    }

    fun isValidPassword(raw: String): Boolean =
        raw.length in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH && raw.any { !it.isWhitespace() }
}
