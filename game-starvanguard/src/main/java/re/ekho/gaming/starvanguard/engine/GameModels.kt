package re.ekho.gaming.starvanguard.engine

import androidx.compose.ui.graphics.Color

enum class GameStatus {
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

enum class EnemyKind {
    DRONE,
    ARMORED,
    DIVER,
    INTERCEPTOR
}

enum class FormationKind {
    PHALANX,
    V_WING,
    DIAMOND,
    WAVE_COLUMNS,
    FORTRESS,
    PINCER
}

enum class PowerUpKind(
    val title: String,
    val shortLabel: String,
    val isMalus: Boolean,
    val durationSec: Float
) {
    TRIPLE_SHOT("Tir Triple", "3×", isMalus = false, durationSec = 10f),
    PLASMA_LASER("Laser Plasma", "PLASMA", isMalus = false, durationSec = 8f),
    ENERGY_SHIELD("Bouclier Énergie", "SHIELD", isMalus = false, durationSec = 0f),
    ALLY_DRONE("Drone Allié", "DRONE", isMalus = false, durationSec = 12f),
    OVERHEAT("Surchauffe", "CHAUD", isMalus = true, durationSec = 6f),
    THRUSTER_JAM("Ralentissement", "LENT", isMalus = true, durationSec = 6f)
}

enum class EndlessWaveArchetype(
    val title: String,
    val ruleSummary: String
) {
    SCOUT_SWARM("Essaim d'Éclaireurs", "Escadrille agile en formation V. Maintenez le combo !"),
    ARMORED_PHALANX("Phalange Blindée", "Drones lourds à 2-3 PV. Le Laser Plasma les perce."),
    DIVER_AMBUSH("Embuscade Plongeuse", "Attention aux éclaireurs qui piquent vers le chasseur !"),
    PLASMA_STORM("Tempête de Plasma", "Tirs ennemis accélérés • Protégez vos boucliers."),
    BOSS_MOTHERSHIP("Vaisseau-Mère Boss", "Détruisez le Vaisseau-Mère et esquivez ses salves !")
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
    val formation: FormationKind,
    val rows: Int,
    val cols: Int,
    val armoredRatio: Float,
    val diverRatio: Float,
    val interceptorRatio: Float,
    val enemySpeed: Float,
    val enemyFireInterval: Float,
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

data class EnemyState(
    val id: Int,
    val kind: EnemyKind,
    val x: Float,
    val y: Float,
    val homeX: Float,
    val homeY: Float,
    val hp: Int,
    val maxHp: Int,
    val colorIndex: Int,
    val isDiving: Boolean = false,
    val diveTimer: Float = 0f,
    val diveStartX: Float = 0f,
    val divePhase: Float = 0f,
    val hitFlash: Float = 0f
)

data class BossState(
    val name: String,
    val x: Float,
    val y: Float,
    val vx: Float,
    val hp: Int,
    val maxHp: Int,
    val attackPattern: Int = 0,
    val attackCooldown: Float = 1.4f,
    val hitFlash: Float = 0f,
    val phase: Float = 0f
)

data class ProjectileState(
    val id: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val fromPlayer: Boolean,
    val damage: Int = 1,
    val isPlasma: Boolean = false,
    val isAlly: Boolean = false
)

data class ShieldBunkerState(
    val id: Int,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val hp: Int,
    val maxHp: Int
)

data class PowerUpDropState(
    val id: Int,
    val kind: PowerUpKind,
    val x: Float,
    val y: Float,
    val vy: Float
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
    data object LaserFire : GameSoundEvent()
    data class EnemyHit(val combo: Int, val destroyed: Boolean) : GameSoundEvent()
    data object ArmorClang : GameSoundEvent()
    data object BossHit : GameSoundEvent()
    data object BossAttack : GameSoundEvent()
    data class PowerUpCollected(val isMalus: Boolean) : GameSoundEvent()
    data object ShieldDeflect : GameSoundEvent()
    data object LifeLost : GameSoundEvent()
    data object Victory : GameSoundEvent()
    data object WaveCleared : GameSoundEvent()
}

data class IncrementalStatsDelta(
    val enemiesDestroyed: Int,
    val shotsFired: Int,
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
    val playerInvulnTimer: Float,
    val lives: Int,
    val maxLives: Int,
    val shieldCharges: Int,
    val activeEffects: List<ActiveEffect>,
    val allyDroneActive: Boolean,
    val allyDroneX: Float,
    val enemies: List<EnemyState>,
    val initialEnemyCount: Int,
    val boss: BossState?,
    val projectiles: List<ProjectileState>,
    val bunkers: List<ShieldBunkerState>,
    val drops: List<PowerUpDropState>,
    val particles: List<ParticleState>,
    val score: Int,
    val bestScore: Int,
    val combo: Int,
    val maxComboRun: Int,
    val enemiesDestroyedRun: Int,
    val shotsFiredRun: Int,
    val powerUpsCollectedRun: Int,
    val starsEarned: Int,
    val statusBanner: String?,
    val statusBannerIsMalus: Boolean,
    val shakeIntensity: Float,
    val elapsedTime: Float,
    val waveClearSummary: WaveClearSummary?
)
