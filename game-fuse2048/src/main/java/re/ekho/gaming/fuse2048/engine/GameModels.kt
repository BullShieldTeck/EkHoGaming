package re.ekho.gaming.fuse2048.engine

import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.GameThemes

const val BOARD_SIZE = 4

enum class SwipeDirection {
    UP,
    DOWN,
    LEFT,
    RIGHT
}

enum class CellKind {
    EMPTY,
    TILE,
    SEALED
}

data class BoardCell(
    val kind: CellKind = CellKind.EMPTY,
    val value: Int = 0,
    val sealHp: Int = 0,
    val isNew: Boolean = false,
    val justMerged: Boolean = false
)

enum class GameStatus {
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

enum class EndlessWaveArchetype(val badgeLabel: String) {
    ALCHEMIST_FORGE("Forge Alchimiste"),
    RUNIC_SEALS("Sceaux Runiques"),
    CHAIN_SURGE("Fusions en Chaîne"),
    TITAN_CRUCIBLE("Creuset Titan"),
    BOSS_GOLEM("Golem de Métal")
}

data class WaveClearSummary(
    val completedWave: Int,
    val nextWave: Int,
    val bonusScore: Int,
    val wasBoss: Boolean,
    val bossName: String = "",
    val rewardText: String = "",
    val nextWaveTitle: String = "",
    val nextWaveRule: String = "",
    val nextIsBoss: Boolean = false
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
    val subtitle: String,
    val targetTile: Int,
    val targetSeals: Int = 0,
    val initialSeals: Int = 0,
    val sealHp: Int = 1,
    val targetScore: Int,
    val target2Stars: Int,
    val target3Stars: Int,
    val startingUndo: Int = 2,
    val startingHammer: Int = 1,
    val startingSwap: Int = 1,
    val isBoss: Boolean = false,
    val bossName: String = "",
    val bossHp: Int = 0,
    val bossDamageThreshold: Int = 32,
    val scoreMultiplier: Float = 1f,
    val waveArchetype: EndlessWaveArchetype = EndlessWaveArchetype.ALCHEMIST_FORGE,
    val endlessWaveMergesTarget: Int = 0
)

data class FloatingPopup(
    val id: Long,
    val col: Float,
    val row: Float,
    val text: String,
    val isGold: Boolean = false,
    val age: Float = 0f,
    val duration: Float = 0.85f
)

data class MergeBurstEffect(
    val id: Long,
    val col: Int,
    val row: Int,
    val tileValue: Int,
    val age: Float = 0f,
    val duration: Float = 0.32f
)

data class IncrementalStatsDelta(
    val merges: Int = 0,
    val sealsBroken: Int = 0,
    val moves: Int = 0,
    val highestTile: Int = 0,
    val maxCombo: Int = 0,
    val bossesDefeated: Int = 0
)

sealed interface GameSoundEvent {
    data object TileMoved : GameSoundEvent
    data class TileMerged(val power: Int) : GameSoundEvent
    data object SealBroken : GameSoundEvent
    data object JokerUsed : GameSoundEvent
    data object BossHit : GameSoundEvent
    data object Victory : GameSoundEvent
    data object GameOver : GameSoundEvent
}

data class GameRenderSnapshot(
    val status: GameStatus = GameStatus.PLAYING,
    val isEndlessMode: Boolean = false,
    val levelMeta: LevelMetadata = LevelCatalog.allMetadata.first(),
    val endlessWave: Int = 1,
    val score: Int = 0,
    val bestScore: Int = 0,
    val highestTileOnBoard: Int = 2,
    val highestTileRun: Int = 2,
    val mergesRun: Int = 0,
    val endlessWaveMerges: Int = 0,
    val sealsBrokenRun: Int = 0,
    val endlessWaveSealsBroken: Int = 0,
    val sealsRemaining: Int = 0,
    val movesRun: Int = 0,
    val comboStreak: Int = 0,
    val maxComboRun: Int = 0,
    val undoCharges: Int = 2,
    val hammerCharges: Int = 1,
    val swapCharges: Int = 1,
    val canUndo: Boolean = false,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val starsEarned: Int = 0,
    val hasAnyValidMove: Boolean = true,
    val grid: List<List<BoardCell>> = List(BOARD_SIZE) { List(BOARD_SIZE) { BoardCell() } },
    val mergeBursts: List<MergeBurstEffect> = emptyList(),
    val popups: List<FloatingPopup> = emptyList(),
    val waveClearSummary: WaveClearSummary? = null,
    val theme: GameTheme = GameThemes.MagmaPulse
)
