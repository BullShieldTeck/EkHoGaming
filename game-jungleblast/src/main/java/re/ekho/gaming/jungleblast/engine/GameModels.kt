package re.ekho.gaming.jungleblast.engine

import androidx.compose.ui.graphics.Color
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes

const val BOARD_SIZE = 8

enum class CellKind {
    EMPTY,
    BLOCK,
    VINE_BLOCK,
    GEM_BLOCK,
    RELIC_BOMB,
    STONE_BLOCK
}

data class BoardCellState(
    val kind: CellKind = CellKind.EMPTY,
    val colorIndex: Int = 0
) {
    val isFilled: Boolean get() = kind != CellKind.EMPTY
}

data class TrayPieceState(
    val uid: Int,
    val shapeId: String,
    val cells: List<Pair<Int, Int>>,
    val width: Int,
    val height: Int,
    val colorIndex: Int,
    val placed: Boolean = false,
    val rotationSteps: Int = 0,
    val isRotatable: Boolean = false
)

enum class GameStatus {
    READY,
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

enum class EndlessWaveArchetype(val badgeLabel: String) {
    CLASSIC_LINES("Lignes"),
    EMERALD_HUNT("Chasse Émeraudes"),
    CREEPING_VINES("Lianes Rampantes"),
    STONE_RELICS("Pierres & Reliques"),
    HEAVY_STORM("Tempête de Blocs"),
    BOSS_GUARDIAN("Gardien Boss")
}

data class WaveClearSummary(
    val completedWave: Int,
    val nextWave: Int,
    val bonusScore: Int,
    val wasBoss: Boolean,
    val bossName: String,
    val rewardText: String,
    val nextWaveTitle: String,
    val nextWaveArchetypeLabel: String,
    val nextWaveRule: String,
    val nextIsBoss: Boolean
)

data class ParticleState(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val alpha: Float,
    val life: Float,
    val maxLife: Float
)

data class ShockwaveState(
    val x: Float,
    val y: Float,
    val radius: Float,
    val maxRadius: Float,
    val color: Color,
    val alpha: Float
)

data class FloatingPopupState(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val alpha: Float
)

sealed interface GameSoundEvent {
    data object BlockPlaced : GameSoundEvent
    data object PieceRotated : GameSoundEvent
    data class LinesCleared(val lines: Int, val combo: Int) : GameSoundEvent
    data object GemCollected : GameSoundEvent
    data object BombBlast : GameSoundEvent
    data object ShuffleUsed : GameSoundEvent
    data object BossHit : GameSoundEvent
    data object Victory : GameSoundEvent
    data object GameOver : GameSoundEvent
}

data class LevelMetadata(
    val number: Int,
    val chapter: Int,
    val chapterTitle: String,
    val title: String,
    val subtitle: String,
    val templateIndex: Int,
    val targetGems: Int,
    val targetLines: Int,
    val targetScore: Int,
    val isBoss: Boolean,
    val bossName: String,
    val bossHp: Int,
    val target2Stars: Int,
    val target3Stars: Int,
    val startShuffleCharges: Int,
    val startBombCharges: Int,
    val waveArchetype: EndlessWaveArchetype = EndlessWaveArchetype.CLASSIC_LINES,
    val vinePressureInterval: Int = 0,
    val stoneCount: Int = 0,
    val heavyPiecesBias: Float = 0f,
    val scoreMultiplier: Float = 1f
)

data class GameRenderSnapshot(
    val boardSize: Int = BOARD_SIZE,
    val grid: List<List<BoardCellState>> = List(BOARD_SIZE) { List(BOARD_SIZE) { BoardCellState() } },
    val tray: List<TrayPieceState> = emptyList(),
    val score: Int = 0,
    val bestScore: Int = 0,
    val comboStreak: Int = 0,
    val maxComboRun: Int = 0,
    val blocksPlacedRun: Int = 0,
    val linesClearedRun: Int = 0,
    val gemsCollectedRun: Int = 0,
    val perfectClearsRun: Int = 0,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val shuffleCharges: Int = 1,
    val bombCharges: Int = 1,
    val hasAnyValidPlacement: Boolean = true,
    val needsRotationToFit: Boolean = false,
    val pieceRotationEnabled: Boolean = false,
    val isEndlessMode: Boolean = false,
    val endlessWave: Int = 1,
    val endlessWaveLines: Int = 0,
    val endlessWaveGems: Int = 0,
    val waveClearSummary: WaveClearSummary? = null,
    val status: GameStatus = GameStatus.READY,
    val starsEarned: Int = 0,
    val shakeIntensity: Float = 0f,
    val particles: List<ParticleState> = emptyList(),
    val shockwaves: List<ShockwaveState> = emptyList(),
    val popups: List<FloatingPopupState> = emptyList(),
    val levelMeta: LevelMetadata = LevelCatalog.forLevel(1),
    val theme: GameTheme = GameThemes.JungleCanopy
)
