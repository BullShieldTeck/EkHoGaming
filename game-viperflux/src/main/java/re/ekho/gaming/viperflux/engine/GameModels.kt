package re.ekho.gaming.viperflux.engine

import androidx.compose.ui.graphics.Color
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes

enum class Direction(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    fun opposite(): Direction = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
    }
}

data class GridPoint(val col: Int, val row: Int)

data class PortalPair(
    val a: GridPoint,
    val b: GridPoint,
    val colorIndex: Int
)

data class EnergyCore(
    val pos: GridPoint,
    val isBossCharge: Boolean = false
)

data class BoardPickup(
    val id: Int,
    val pos: GridPoint,
    val type: PowerUpType,
    val ttl: Float
)

data class ParticleFx(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val size: Float
)

data class FloatingScoreText(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class ChapterInfo(
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val bossTitle: String
)

data class LevelMetadata(
    val number: Int,
    val chapter: Int,
    val title: String,
    val isBoss: Boolean,
    val bossName: String,
    val targetCores: Int,
    val bossHp: Int,
    val baseStepInterval: Float,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val wallPatternIndex: Int,
    val portalCount: Int
)

data class EndlessWaveArchetype(
    val id: String,
    val title: String,
    val ruleText: String,
    val targetCores: Int,
    val isBossWave: Boolean,
    val bossHp: Int,
    val speedMultiplier: Float,
    val wallPatternIndex: Int,
    val portalCount: Int
)

data class EndlessWaveSummary(
    val clearedWave: Int,
    val nextWave: Int,
    val waveBonusPoints: Int,
    val rewardText: String,
    val nextWaveTitle: String,
    val nextWaveRule: String,
    val nextIsBoss: Boolean
)

enum class GameStatus {
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

sealed interface GameSoundEvent {
    data class CoreAbsorbed(val combo: Int) : GameSoundEvent
    data object PortalWarp : GameSoundEvent
    data class PowerUpTriggered(val isMalus: Boolean) : GameSoundEvent
    data object ShieldSaved : GameSoundEvent
    data object BossHit : GameSoundEvent
    data object BossDefeated : GameSoundEvent
    data object WaveCleared : GameSoundEvent
    data object Crash : GameSoundEvent
    data object Victory : GameSoundEvent
}

data class IncrementalStatsDelta(
    val cores: Int = 0,
    val portals: Int = 0,
    val powerUps: Int = 0,
    val bossesDefeated: Int = 0,
    val maxLength: Int = 0,
    val maxCombo: Int = 0
)

data class GameRenderSnapshot(
    val cols: Int = LevelCatalog.GRID_COLS,
    val rows: Int = LevelCatalog.GRID_ROWS,
    val walls: Set<GridPoint> = emptySet(),
    val portals: List<PortalPair> = emptyList(),
    val snake: List<GridPoint> = emptyList(),
    val previousSnake: List<GridPoint> = emptyList(),
    val moveProgress: Float = 1f,
    val direction: Direction = Direction.RIGHT,
    val cores: List<EnergyCore> = emptyList(),
    val pickups: List<BoardPickup> = emptyList(),
    val particles: List<ParticleFx> = emptyList(),
    val floatingTexts: List<FloatingScoreText> = emptyList(),
    val score: Int = 0,
    val bestScore: Int = 0,
    val lives: Int = 3,
    val maxLives: Int = 3,
    val coresCollected: Int = 0,
    val targetCores: Int = 10,
    val comboCount: Int = 0,
    val maxComboRun: Int = 0,
    val maxLengthRun: Int = 3,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val bossHitFlash: Float = 0f,
    val hasShield: Boolean = false,
    val slowTimer: Float = 0f,
    val magnetTimer: Float = 0f,
    val doubleScoreTimer: Float = 0f,
    val overloadTimer: Float = 0f,
    val invulnTimer: Float = 0f,
    val waitingForFirstInput: Boolean = true,
    val screenShake: Float = 0f,
    val status: GameStatus = GameStatus.PLAYING,
    val isEndlessMode: Boolean = false,
    val endlessWave: Int = 1,
    val endlessWaveTitle: String = "",
    val endlessWaveRule: String = "",
    val endlessWaveSummary: EndlessWaveSummary? = null,
    val levelMeta: LevelMetadata = LevelCatalog.allMetadata.first(),
    val starsEarned: Int = 0,
    val theme: GameTheme = GameThemes.SolarTempest
)
