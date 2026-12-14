package re.ekho.gaming.rexdash.engine

import androidx.compose.ui.graphics.Color

enum class GameStatus {
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

enum class ObstacleKind(
    val isAerial: Boolean,
    val requiresDuck: Boolean
) {
    SMALL_CACTUS(isAerial = false, requiresDuck = false),
    TALL_CACTUS(isAerial = false, requiresDuck = false),
    CACTUS_CLUSTER(isAerial = false, requiresDuck = false),
    BOULDER(isAerial = false, requiresDuck = false),
    PTERODACTYL_LOW(isAerial = true, requiresDuck = true),
    PTERODACTYL_HIGH(isAerial = true, requiresDuck = false)
}

enum class CollectibleKind {
    FOSSIL,
    ENERGY_METEOR,
    POWER_UP
}

enum class PowerUpKind(
    val title: String,
    val shortLabel: String,
    val isMalus: Boolean,
    val durationSec: Float
) {
    AMBER_SHIELD("Bouclier Ambre", "AMBRE", isMalus = false, durationSec = 0f),
    SLOW_FLUX("Flux Ralenti", "FLUX", isMalus = false, durationSec = 8f),
    FOSSIL_MAGNET("Aimant Fossiles", "AIMANT", isMalus = false, durationSec = 10f),
    DOUBLE_SCORE("Double Score", "×2", isMalus = false, durationSec = 10f),
    SOLAR_STORM("Tempête Solaire", "TEMPÊTE", isMalus = true, durationSec = 6f),
    HYPER_SPEED("Vitesse Accrue", "TURBO!", isMalus = true, durationSec = 6f)
}

enum class EndlessWaveArchetype(
    val title: String,
    val ruleSummary: String
) {
    CACTUS_CANYON("Canyon de Cactus", "Cactus laser en série. Enchaînez les sauts précis !"),
    PTERO_SKIES("Ciel de Ptérodactyles", "Ptérodactyles à 2 altitudes. Baissez-vous sous les rasants !"),
    FOSSIL_RUSH("Ruée Fossile", "Fossiles ambrés, rochers et aimants sur la piste !"),
    SOLAR_SURGE("Sursaut Solaire", "Vitesse accélérée et cycle crépusculaire intense !"),
    MECHA_BOSS("Méca-Dino Boss", "Collectez les Météores d'Énergie pour abattre le Méca-Dino !")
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
    val targetDistanceMeters: Int,
    val baseSpeed: Float,
    val pteroRatio: Float,
    val clusterRatio: Float,
    val boulderRatio: Float,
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

data class ObstacleState(
    val id: Int,
    val kind: ObstacleKind,
    val x: Float,
    val bottomY: Float,
    val width: Float,
    val height: Float,
    val speedScale: Float = 1f,
    val cleared: Boolean = false,
    val hitPlayer: Boolean = false,
    val wingPhase: Float = 0f
)

data class CollectibleState(
    val id: Int,
    val kind: CollectibleKind,
    val powerUpKind: PowerUpKind? = null,
    val x: Float,
    val y: Float,
    val radius: Float = 0.026f
)

data class MeteorStrikeState(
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
    val attackCooldown: Float = 2.4f,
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
    data object Jump : GameSoundEvent()
    data object Duck : GameSoundEvent()
    data object ObstacleCleared : GameSoundEvent()
    data class FossilCollected(val combo: Int) : GameSoundEvent()
    data object MeteorLaunch : GameSoundEvent()
    data object BossHit : GameSoundEvent()
    data object BossAttack : GameSoundEvent()
    data class PowerUpCollected(val isMalus: Boolean) : GameSoundEvent()
    data object ShieldDeflect : GameSoundEvent()
    data object LifeLost : GameSoundEvent()
    data object Victory : GameSoundEvent()
    data object WaveCleared : GameSoundEvent()
}

data class IncrementalStatsDelta(
    val distanceMeters: Int,
    val obstaclesCleared: Int,
    val fossilsCollected: Int,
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
    val playerX: Float,
    val playerY: Float,
    val groundY: Float,
    val isDucking: Boolean,
    val isAirborne: Boolean,
    val runCyclePhase: Float,
    val playerInvulnTimer: Float,
    val lives: Int,
    val maxLives: Int,
    val shieldCharges: Int,
    val activeEffects: List<ActiveEffect>,
    val obstacles: List<ObstacleState>,
    val collectibles: List<CollectibleState>,
    val meteorStrikes: List<MeteorStrikeState>,
    val boss: BossState?,
    val particles: List<ParticleState>,
    val distanceMeters: Int,
    val targetDistanceMeters: Int,
    val trackScrollOffset: Float,
    val nightFactor: Float,
    val score: Int,
    val bestScore: Int,
    val combo: Int,
    val maxComboRun: Int,
    val obstaclesClearedRun: Int,
    val fossilsCollectedRun: Int,
    val powerUpsCollectedRun: Int,
    val starsEarned: Int,
    val statusBanner: String?,
    val statusBannerIsMalus: Boolean,
    val shakeIntensity: Float,
    val elapsedTime: Float,
    val waveClearSummary: WaveClearSummary?
)
