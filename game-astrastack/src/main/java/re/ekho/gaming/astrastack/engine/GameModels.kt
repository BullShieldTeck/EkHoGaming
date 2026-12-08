package re.ekho.gaming.astrastack.engine

import androidx.compose.ui.graphics.Color

object GameConstants {
    const val COLS = 10
    const val VISIBLE_ROWS = 20
    const val HIDDEN_ROWS = 2
    const val TOTAL_ROWS = VISIBLE_ROWS + HIDDEN_ROWS // 22 rows total, 2..21 visible
    const val MAX_SHIELD_CHARGES = 3
    const val MAX_LOCK_RESETS = 12
    const val BASE_LOCK_DELAY = 0.52f
}

enum class TetrominoType(
    val colorIndex: Int,
    val shortName: String
) {
    I(0, "I"),
    O(1, "O"),
    T(2, "T"),
    S(3, "S"),
    Z(4, "Z"),
    J(1, "J"),
    L(3, "L");

    /**
     * Returns 4 (dx, dy) offsets relative to piece origin for the given rotation (0..3).
     */
    fun cells(rotation: Int): Array<Pair<Int, Int>> {
        val r = ((rotation % 4) + 4) % 4
        return when (this) {
            I -> when (r) {
                0 -> arrayOf(0 to 1, 1 to 1, 2 to 1, 3 to 1)
                1 -> arrayOf(2 to 0, 2 to 1, 2 to 2, 2 to 3)
                2 -> arrayOf(0 to 2, 1 to 2, 2 to 2, 3 to 2)
                else -> arrayOf(1 to 0, 1 to 1, 1 to 2, 1 to 3)
            }
            O -> arrayOf(1 to 0, 2 to 0, 1 to 1, 2 to 1)
            T -> when (r) {
                0 -> arrayOf(1 to 0, 0 to 1, 1 to 1, 2 to 1)
                1 -> arrayOf(1 to 0, 1 to 1, 2 to 1, 1 to 2)
                2 -> arrayOf(0 to 1, 1 to 1, 2 to 1, 1 to 2)
                else -> arrayOf(1 to 0, 0 to 1, 1 to 1, 1 to 2)
            }
            S -> when (r) {
                0 -> arrayOf(1 to 0, 2 to 0, 0 to 1, 1 to 1)
                1 -> arrayOf(1 to 0, 1 to 1, 2 to 1, 2 to 2)
                2 -> arrayOf(1 to 1, 2 to 1, 0 to 2, 1 to 2)
                else -> arrayOf(0 to 0, 0 to 1, 1 to 1, 1 to 2)
            }
            Z -> when (r) {
                0 -> arrayOf(0 to 0, 1 to 0, 1 to 1, 2 to 1)
                1 -> arrayOf(2 to 0, 1 to 1, 2 to 1, 1 to 2)
                2 -> arrayOf(0 to 1, 1 to 1, 1 to 2, 2 to 2)
                else -> arrayOf(1 to 0, 0 to 1, 1 to 1, 0 to 2)
            }
            J -> when (r) {
                0 -> arrayOf(0 to 0, 0 to 1, 1 to 1, 2 to 1)
                1 -> arrayOf(1 to 0, 2 to 0, 1 to 1, 1 to 2)
                2 -> arrayOf(0 to 1, 1 to 1, 2 to 1, 2 to 2)
                else -> arrayOf(1 to 0, 1 to 1, 0 to 2, 1 to 2)
            }
            L -> when (r) {
                0 -> arrayOf(2 to 0, 0 to 1, 1 to 1, 2 to 1)
                1 -> arrayOf(1 to 0, 1 to 1, 1 to 2, 2 to 2)
                2 -> arrayOf(0 to 1, 1 to 1, 2 to 1, 0 to 2)
                else -> arrayOf(0 to 0, 1 to 0, 1 to 1, 1 to 2)
            }
        }
    }
}

enum class CellKind {
    EMPTY,
    NORMAL,
    CORRUPTED,
    ARMOR,
    EXPLOSIVE,
    BONUS_CRYSTAL,
    GARBAGE
}

data class GridCell(
    val kind: CellKind = CellKind.EMPTY,
    val colorIndex: Int = 0,
    val hp: Int = 1,
    val maxHp: Int = 1,
    val hitFlash: Float = 0f
) {
    val isOccupied: Boolean get() = kind != CellKind.EMPTY
}

data class ActivePiece(
    val type: TetrominoType,
    val x: Int,
    val y: Int,
    val rotation: Int = 0,
    val bonusCellIndex: Int = -1
) {
    fun worldCells(): List<Triple<Int, Int, Boolean>> {
        val offsets = type.cells(rotation)
        return offsets.mapIndexed { idx, (dx, dy) ->
            Triple(x + dx, y + dy, idx == bonusCellIndex)
        }
    }
}

data class SeededCell(
    val col: Int,
    val visibleRow: Int, // 0..19
    val kind: CellKind,
    val colorIndex: Int,
    val hp: Int = if (kind == CellKind.ARMOR) 2 else 1
)

data class ChapterLore(
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val storyText: String,
    val bossName: String
)

data class LevelMetadata(
    val number: Int,
    val chapter: Int,
    val chapterTitle: String,
    val name: String,
    val targetLines: Int,
    val isBoss: Boolean,
    val bossName: String = "",
    val baseFallInterval: Float = 0.75f
)

data class LevelDefinition(
    val meta: LevelMetadata,
    val seededCells: List<SeededCell>,
    val bossMaxHp: Int = 0,
    val bossAttackInterval: Float = 14f
)

data class ActiveTimers(
    val slowRemaining: Float = 0f,
    val scoreDoubleRemaining: Float = 0f,
    val ghostLockRemaining: Float = 0f,
    val gravitySurgeRemaining: Float = 0f,
    val blindFogRemaining: Float = 0f,
    val shieldCharges: Int = 1
)

data class LineClearFlash(
    val visibleRow: Int,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class Particle(
    val x: Float, // normalized 0..10 grid coords
    val y: Float, // normalized 0..20 visible grid coords
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val rotation: Float
)

data class Shockwave(
    val x: Float, // normalized 0..10
    val y: Float, // normalized 0..20
    val radius: Float,
    val maxRadius: Float,
    val color: Color,
    val alpha: Float
)

data class FloatingPopup(
    val x: Float, // normalized 0..10
    val y: Float, // normalized 0..20
    val text: String,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

enum class GameStatus {
    PLAYING,
    PAUSED,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

data class PendingStatsDelta(
    val linesClearedDelta: Int = 0,
    val quadsDelta: Int = 0,
    val blocksClearedDelta: Int = 0,
    val maxCombo: Int = 0,
    val powerUpsDelta: Int = 0,
    val bossesDefeatedDelta: Int = 0,
    val isEndless: Boolean = false,
    val endlessScore: Int = 0,
    val endlessWave: Int = 1
)

sealed interface GameSoundEvent {
    data object PieceMove : GameSoundEvent
    data object PieceRotate : GameSoundEvent
    data object PieceLock : GameSoundEvent
    data object HardDrop : GameSoundEvent
    data class LineClear(val lines: Int, val combo: Int) : GameSoundEvent
    data object ArmorClang : GameSoundEvent
    data object Explosion : GameSoundEvent
    data class PowerUpTriggered(val isMalus: Boolean) : GameSoundEvent
    data object ShieldSaved : GameSoundEvent
    data object BossAttack : GameSoundEvent
    data object GameOver : GameSoundEvent
    data object Victory : GameSoundEvent
}

data class GameRenderSnapshot(
    val status: GameStatus = GameStatus.PLAYING,
    val isEndlessMode: Boolean = false,
    val levelMeta: LevelMetadata? = null,
    val chapterLore: ChapterLore? = null,
    val endlessWave: Int = 1,
    val score: Int = 0,
    val bestScore: Int = 0,
    val linesCleared: Int = 0,
    val targetLines: Int = 10,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val backToBack: Boolean = false,
    val earnedStars: Int = 0,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val bossAttackProgress: Float = 0f,
    val visibleGrid: List<List<GridCell>> = emptyList(),
    val activePiece: ActivePiece? = null,
    val ghostY: Int? = null,
    val holdPiece: TetrominoType? = null,
    val holdUsedThisTurn: Boolean = false,
    val nextQueue: List<TetrominoType> = emptyList(),
    val timers: ActiveTimers = ActiveTimers(),
    val lineFlashes: List<LineClearFlash> = emptyList(),
    val particles: List<Particle> = emptyList(),
    val shockwaves: List<Shockwave> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val shakeIntensity: Float = 0f,
    val frameTick: Long = 0L
)
