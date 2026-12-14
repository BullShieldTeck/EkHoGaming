package re.ekho.gaming.skywing.engine

import androidx.compose.ui.graphics.Color

enum class GameStatus {
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

enum class PowerUpKind(
    val title: String,
    val shortLabel: String,
    val isMalus: Boolean,
    val durationSec: Float
) {
    FEATHER_SHIELD("Bouclier Plume", "BOUCLIER", isMalus = false, durationSec = 0f),
    SLOW_FLOW("Flux Ralenti", "RALENTI", isMalus = false, durationSec = 8f),
    RING_MAGNET("Aimant à Anneaux", "AIMANT", isMalus = false, durationSec = 10f),
    ENERGY_ORB("Orbe d'Énergie", "ORBE", isMalus = false, durationSec = 0f),
    HEADWIND_GUST("Rafale Contraire", "RAFALE", isMalus = true, durationSec = 5.5f),
    HEAVY_GRAVITY("Gravité Lourde", "LOURD", isMalus = true, durationSec = 5.5f)
}

enum class EndlessWaveArchetype(
    val title: String,
    val ruleSummary: String
) {
    SKY_BREEZE("Brise des Archipels", "Piliers fixes & anneaux dorés. Maintenez votre rythme !"),
    MOVING_PILLARS("Piliers Oscillants", "Les portes célestes coulissent verticalement."),
    UPDRAFT_CANYON("Canyon Ascendant", "Exploitez les courants d'altitude pour rester en vol."),
    STORM_GALE("Bourrasque d'Altitude", "Vitesse accrue • Évitez les capsules rouges de rafale !"),
    WIND_TITAN_BOSS("Titan du Vent Boss", "Franchissez les portes ou captez les Orbes dorées pour vaincre le Titan !")
}

data class ChapterMetadata(
    val chapter: Int,
    val title: String,
    val subtitle: String,
    val bossTitle: String
)

data class LevelMetadata(
    val number: Int,
    val chapter: Int,
    val title: String,
    val gatesTarget: Int,
    val scrollSpeed: Float,
    val gapHeight: Float,
    val movingGateRatio: Float,
    val updraftRatio: Float,
    val ringRatio: Float,
    val gravityScale: Float,
    val targetScore: Int,
    val target2Stars: Int,
    val target3Stars: Int,
    val isBoss: Boolean = false,
    val bossName: String = "",
    val bossHp: Int = 0,
    val waveArchetype: EndlessWaveArchetype? = null,
    val waveRuleText: String = "",
    val scoreMultiplier: Float = 1f
)

data class PipeGateState(
    val id: Int,
    val x: Float,
    val width: Float,
    val baseGapCenterY: Float,
    val gapCenterY: Float,
    val gapHeight: Float,
    val isMoving: Boolean,
    val oscAmp: Float,
    val oscSpeed: Float,
    val oscPhase: Float,
    val colorIndex: Int,
    val passed: Boolean = false
)

data class SkyRingState(
    val id: Int,
    val x: Float,
    val y: Float,
    val radius: Float = 0.032f,
    val collected: Boolean = false
)

data class UpdraftState(
    val id: Int,
    val x: Float,
    val width: Float,
    val strength: Float
)

data class PowerUpDropState(
    val id: Int,
    val kind: PowerUpKind,
    val x: Float,
    val y: Float,
    val radius: Float = 0.030f
)

data class WindBoltState(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float
)

data class BossState(
    val name: String,
    val x: Float,
    val y: Float,
    val hp: Int,
    val maxHp: Int,
    val attackCooldown: Float = 2.0f,
    val hitFlash: Float = 0f,
    val phase: Float = 0f
)

data class ParticleState(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color
)

data class ActiveEffect(
    val kind: PowerUpKind,
    val remainingSec: Float,
    val maxSec: Float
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

sealed class GameSoundEvent {
    data object WingFlap : GameSoundEvent()
    data class GatePassed(val combo: Int) : GameSoundEvent()
    data class RingCollected(val combo: Int) : GameSoundEvent()
    data object BossHit : GameSoundEvent()
    data object BossAttack : GameSoundEvent()
    data class PowerUpCollected(val isMalus: Boolean) : GameSoundEvent()
    data object ShieldDeflect : GameSoundEvent()
    data object LifeLost : GameSoundEvent()
    data object Victory : GameSoundEvent()
    data object WaveCleared : GameSoundEvent()
}

data class IncrementalStatsDelta(
    val gatesPassed: Int,
    val ringsCollected: Int,
    val flaps: Int,
    val powerUpsCollected: Int,
    val bossesDefeated: Int,
    val maxCombo: Int
)

data class GameRenderSnapshot(
    val levelMeta: LevelMetadata,
    val status: GameStatus,
    val waitingForFirstInput: Boolean,
    val isEndlessMode: Boolean,
    val endlessWave: Int,
    val birdX: Float,
    val birdY: Float,
    val birdVy: Float,
    val birdInvulnTimer: Float,
    val flapAnimTimer: Float,
    val lives: Int,
    val maxLives: Int,
    val shieldCharges: Int,
    val activeEffects: List<ActiveEffect>,
    val gates: List<PipeGateState>,
    val rings: List<SkyRingState>,
    val updrafts: List<UpdraftState>,
    val drops: List<PowerUpDropState>,
    val windBolts: List<WindBoltState>,
    val boss: BossState?,
    val particles: List<ParticleState>,
    val gatesPassedInLevel: Int,
    val score: Int,
    val bestScore: Int,
    val combo: Int,
    val maxComboRun: Int,
    val gatesPassedRun: Int,
    val ringsCollectedRun: Int,
    val flapsRun: Int,
    val powerUpsCollectedRun: Int,
    val starsEarned: Int,
    val statusBanner: String?,
    val statusBannerIsMalus: Boolean,
    val shakeIntensity: Float,
    val elapsedTime: Float,
    val waveClearSummary: WaveClearSummary?
)
