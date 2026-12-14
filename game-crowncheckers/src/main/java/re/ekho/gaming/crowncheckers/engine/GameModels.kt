package re.ekho.gaming.crowncheckers.engine

import re.ekho.gaming.core.ui.theme.GameTheme

const val BOARD_SIZE = 8

enum class PieceSide {
    PLAYER,
    OPPONENT;

    fun opposite(): PieceSide = if (this == PLAYER) OPPONENT else PLAYER
}

enum class PieceType {
    PAWN,
    KING
}

data class CheckerPiece(
    val side: PieceSide,
    val type: PieceType = PieceType.PAWN
)

data class BoardPos(
    val row: Int,
    val col: Int
) {
    fun isDarkSquare(): Boolean = (row + col) % 2 == 1
    fun inBounds(): Boolean = row in 0 until BOARD_SIZE && col in 0 until BOARD_SIZE
}

data class CheckerStep(
    val from: BoardPos,
    val to: BoardPos,
    val captured: BoardPos? = null
)

data class CheckerMove(
    val steps: List<CheckerStep>
) {
    val from: BoardPos get() = steps.first().from
    val to: BoardPos get() = steps.last().to
    val isCapture: Boolean get() = steps.any { it.captured != null }
    val captureCount: Int get() = steps.count { it.captured != null }
}

enum class GameMode {
    CAMPAIGN,
    ENDLESS,
    TWO_PLAYER
}

enum class GameStatus {
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

enum class EndlessWaveArchetype(val badgeLabel: String) {
    CLASSIC_DUEL("Duel Classique"),
    DOUBLE_CROWN("Couronnes Doubles"),
    AMBUSH_SKIRMISH("Embuscade Centrale"),
    ROYAL_ENDGAME("Finale Royale"),
    BOSS_SOVEREIGN("Souverain Boss")
}

data class ChapterInfo(
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val bossTitle: String
)

data class BoardPlacement(
    val row: Int,
    val col: Int,
    val side: PieceSide,
    val type: PieceType = PieceType.PAWN
)

data class LevelMetadata(
    val number: Int,
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val aiDepth: Int,
    val targetScore: Int,
    val target2Stars: Int,
    val target3Stars: Int,
    val isBoss: Boolean = false,
    val bossName: String = "",
    val bossHp: Int = 0,
    val waveArchetype: EndlessWaveArchetype = EndlessWaveArchetype.CLASSIC_DUEL,
    val customPlacements: List<BoardPlacement>? = null
)

data class WaveClearSummary(
    val completedWave: Int,
    val nextWave: Int,
    val bonusScore: Int,
    val rewardText: String,
    val nextWaveTitle: String,
    val nextWaveRule: String,
    val wasBoss: Boolean,
    val bossName: String = "",
    val nextIsBoss: Boolean = false
)

sealed class GameSoundEvent {
    data object BoardMove : GameSoundEvent()
    data class CheckerCapture(val chainCount: Int = 1) : GameSoundEvent()
    data object KingPromoted : GameSoundEvent()
    data object BossHit : GameSoundEvent()
    data object Victory : GameSoundEvent()
    data object GameOver : GameSoundEvent()
}

data class IncrementalStatsDelta(
    val captures: Int,
    val multiCaptures: Int,
    val kingsPromoted: Int,
    val moves: Int,
    val bossesDefeated: Int
)

data class GameRenderSnapshot(
    val grid: List<List<CheckerPiece?>>,
    val mode: GameMode,
    val status: GameStatus,
    val levelMeta: LevelMetadata,
    val activeTurn: PieceSide,
    val selectedPos: BoardPos?,
    val chainCapturePos: BoardPos?,
    val mandatoryCaptureSources: Set<BoardPos>,
    val validTargetsForSelected: List<BoardPos>,
    val validCaptureTargetsForSelected: Set<BoardPos>,
    val lastMoveFrom: BoardPos?,
    val lastMoveTo: BoardPos?,
    val lastCapturedCells: List<BoardPos>,
    val score: Int,
    val bestScore: Int,
    val starsEarned: Int,
    val winnerSide: PieceSide?,
    val isDraw: Boolean,
    val playerPiecesCount: Int,
    val opponentPiecesCount: Int,
    val playerKingsCount: Int,
    val opponentKingsCount: Int,
    val bossHp: Int,
    val bossMaxHp: Int,
    val endlessWave: Int,
    val waveClearSummary: WaveClearSummary?,
    val movesRun: Int,
    val capturesRun: Int,
    val multiCapturesRun: Int,
    val kingsPromotedRun: Int,
    val isAiThinking: Boolean,
    val theme: GameTheme
) {
    val isEndlessMode: Boolean get() = mode == GameMode.ENDLESS
    val isTwoPlayerMode: Boolean get() = mode == GameMode.TWO_PLAYER
    val hasMandatoryCapture: Boolean get() = mandatoryCaptureSources.isNotEmpty()
}
