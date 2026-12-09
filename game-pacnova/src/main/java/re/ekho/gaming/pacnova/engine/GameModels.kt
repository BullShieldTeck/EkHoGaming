package re.ekho.gaming.pacnova.engine

import androidx.compose.ui.graphics.Color
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes

enum class Direction(val dx: Int, val dy: Int) {
    NONE(0, 0),
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    fun opposite(): Direction = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
        NONE -> NONE
    }
}

enum class TileKind {
    WALL,
    EMPTY,
    GATE,
    TUNNEL
}

enum class GhostPersonality {
    TRAQUEUR,
    EMBUCHE,
    STRATEGE,
    ERRANT,
    ARCHONTE_BOSS
}

enum class GhostState {
    HOUSE,
    NORMAL,
    FRIGHTENED,
    EYES_RETURNING
}

enum class GameStatus {
    READY,
    PLAYING,
    PAUSED,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

data class GridCell(val col: Int, val row: Int)

data class PlayerRenderState(
    val x: Float = 7.5f,
    val y: Float = 13.5f,
    val direction: Direction = Direction.RIGHT,
    val desiredDirection: Direction = Direction.RIGHT,
    val mouthAngleDeg: Float = 26f,
    val hasShield: Boolean = false,
    val turboTimer: Float = 0f,
    val magnetTimer: Float = 0f,
    val doubleScoreTimer: Float = 0f,
    val freezeTimer: Float = 0f,
    val invulnTimer: Float = 0f
)

data class GhostRenderState(
    val id: Int,
    val x: Float,
    val y: Float,
    val direction: Direction,
    val personality: GhostPersonality,
    val state: GhostState,
    val color: Color,
    val isBoss: Boolean = false,
    val releaseTimer: Float = 0f
)

data class MazePickupState(
    val id: Int,
    val col: Int,
    val row: Int,
    val type: PowerUpType,
    val remainingSec: Float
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
    data class PelletChomp(val alt: Boolean) : GameSoundEvent
    data object PowerOrb : GameSoundEvent
    data class GhostEaten(val combo: Int) : GameSoundEvent
    data class PowerUpTriggered(val isMalus: Boolean) : GameSoundEvent
    data object ShieldSaved : GameSoundEvent
    data object BossHit : GameSoundEvent
    data object BossAttack : GameSoundEvent
    data object LifeLost : GameSoundEvent
    data object Victory : GameSoundEvent
}

data class LevelMetadata(
    val number: Int,
    val chapter: Int,
    val chapterTitle: String,
    val title: String,
    val subtitle: String,
    val templateIndex: Int,
    val basePlayerSpeed: Float,
    val baseGhostSpeed: Float,
    val frightenedDuration: Float,
    val ghostCount: Int,
    val isBoss: Boolean,
    val bossName: String,
    val bossHp: Int,
    val target2Stars: Int,
    val target3Stars: Int,
    val allowMalus: Boolean
)

data class GameRenderSnapshot(
    val cols: Int = 15,
    val rows: Int = 19,
    val tiles: List<List<TileKind>> = emptyList(),
    val pellets: Set<Long> = emptySet(),
    val powerOrbs: Set<Long> = emptySet(),
    val totalInitialPellets: Int = 0,
    val eatenPellets: Int = 0,
    val player: PlayerRenderState = PlayerRenderState(),
    val ghosts: List<GhostRenderState> = emptyList(),
    val pickups: List<MazePickupState> = emptyList(),
    val particles: List<ParticleState> = emptyList(),
    val shockwaves: List<ShockwaveState> = emptyList(),
    val popups: List<FloatingPopupState> = emptyList(),
    val score: Int = 0,
    val bestScore: Int = 0,
    val lives: Int = 3,
    val livesLostRun: Int = 0,
    val ghostsEatenRun: Int = 0,
    val ghostCombo: Int = 0,
    val maxGhostComboRun: Int = 0,
    val powerUpsCollectedRun: Int = 0,
    val frightenedTimer: Float = 0f,
    val frightenedDuration: Float = 6f,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val isEndlessMode: Boolean = false,
    val endlessWave: Int = 1,
    val status: GameStatus = GameStatus.READY,
    val waitingForFirstInput: Boolean = false,
    val starsEarned: Int = 0,
    val shakeIntensity: Float = 0f,
    val levelMeta: LevelMetadata = LevelCatalog.forLevel(1),
    val theme: GameTheme = GameThemes.NeonCyber
)

fun packCell(col: Int, row: Int): Long = (col.toLong() shl 16) or (row.toLong() and 0xFFFFL)
fun unpackCol(packed: Long): Int = (packed shr 16).toInt()
fun unpackRow(packed: Long): Int = (packed and 0xFFFFL).toInt()
