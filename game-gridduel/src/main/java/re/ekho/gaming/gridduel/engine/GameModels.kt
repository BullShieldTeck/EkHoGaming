package re.ekho.gaming.gridduel.engine

enum class CellOwner {
    EMPTY,
    PLAYER_X,
    PLAYER_O,
    BLOCKED
}

enum class GameStatus {
    READY,
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

enum class GameMode {
    CAMPAIGN,
    ENDLESS,
    LOCAL_2P
}

enum class AiTier(val label: String) {
    TACTICAL("Stratège"),
    MASTER("Maître"),
    GRANDMASTER("Grand Maître")
}

enum class EndlessWaveArchetype(val badgeLabel: String) {
    CLASSIC_3X3("3×3 Classique"),
    RAPID_3X3("3×3 Rapide"),
    TACTICAL_4X4("4×4 Tactique"),
    BLOCKED_4X4("4×4 Blocs"),
    BOSS_MASTER("Grand Maître Boss")
}

data class LevelMetadata(
    val number: Int,
    val chapter: Int,
    val chapterTitle: String,
    val title: String,
    val subtitle: String,
    val gridSize: Int,
    val winLength: Int,
    val aiTier: AiTier,
    val aiMaxDepth: Int,
    val blockedCells: List<Pair<Int, Int>> = emptyList(),
    val prefilledX: List<Pair<Int, Int>> = emptyList(),
    val prefilledO: List<Pair<Int, Int>> = emptyList(),
    val isBoss: Boolean = false,
    val bossName: String = "",
    val bossHp: Int = 0,
    val targetScore: Int = 400,
    val target2Stars: Int = 650,
    val target3Stars: Int = 950,
    val startHints: Int = 2,
    val waveArchetype: EndlessWaveArchetype = EndlessWaveArchetype.CLASSIC_3X3,
    val scoreMultiplier: Float = 1f
)

data class WaveClearSummary(
    val completedWave: Int,
    val nextWave: Int,
    val bonusScore: Int,
    val rewardText: String,
    val wasBoss: Boolean,
    val bossName: String,
    val nextWaveTitle: String,
    val nextWaveRule: String,
    val nextIsBoss: Boolean
)

data class Local2PStats(
    val p1Wins: Int = 0,
    val p2Wins: Int = 0,
    val draws: Int = 0,
    val roundNumber: Int = 1,
    val lastRoundWinner: CellOwner? = null,
    val roundFinished: Boolean = false,
    val resultLabel: String = ""
)

sealed class GameSoundEvent {
    data object MovePlaced : GameSoundEvent()
    data object HintUsed : GameSoundEvent()
    data object BossHit : GameSoundEvent()
    data object RoundDraw : GameSoundEvent()
    data object Victory : GameSoundEvent()
    data object GameOver : GameSoundEvent()
}

data class IncrementalStatsDelta(
    val duelsPlayed: Int,
    val wins: Int,
    val movesPlaced: Int,
    val threeInRowWins: Int,
    val fourInRowWins: Int,
    val perfectBlocks: Int,
    val bossesDefeated: Int,
    val maxStreak: Int
)

data class GameRenderSnapshot(
    val grid: List<List<CellOwner>>,
    val gridSize: Int,
    val winLength: Int,
    val winningLine: List<Pair<Int, Int>>,
    val lastMoveCell: Pair<Int, Int>?,
    val hintCell: Pair<Int, Int>?,
    val status: GameStatus,
    val mode: GameMode,
    val currentTurn: CellOwner,
    val aiThinking: Boolean,
    val levelMeta: LevelMetadata,
    val endlessWave: Int,
    val endlessStreak: Int,
    val score: Int,
    val bestScore: Int,
    val bossHp: Int,
    val bossMaxHp: Int,
    val playerBossRounds: Int,
    val bossRoundsWon: Int,
    val roundIndex: Int,
    val movesRun: Int,
    val winsRun: Int,
    val hintsRemaining: Int,
    val starsEarned: Int,
    val local2P: Local2PStats,
    val waveClearSummary: WaveClearSummary?,
    val transientBanner: String,
    val shakeIntensity: Float
) {
    val isEndlessMode: Boolean
        get() = mode == GameMode.ENDLESS

    val isLocal2PMode: Boolean
        get() = mode == GameMode.LOCAL_2P
}
