package re.ekho.gaming.orbstrike.engine

const val GRID_COLS = 8
const val GRID_ROWS = 12
const val DANGER_ROW = 11

enum class GameStatus {
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

enum class OrbKind {
    EMPTY,
    NORMAL,
    STONE,
    RAINBOW,
    SOLAR_BOMB,
    LIGHTNING
}

enum class EndlessWaveArchetype(
    val title: String,
    val ruleText: String
) {
    CORAL_DRIFT(
        title = "Dérive Corallienne",
        ruleText = "Éclatez les orbes avant que la nuée n'atteigne la ligne de danger."
    ),
    CASCADE_RUSH(
        title = "Pluie de Cascades",
        ruleText = "Visez les points d'ancrage en haut pour déclencher des chutes massives !"
    ),
    STONE_REEF(
        title = "Récif de Pierre",
        ruleText = "Les Orbes de Pierre demandent 2 éclats adjacents (ou 1 Bombe / Éclair)."
    ),
    SOLAR_TIDE(
        title = "Marée Solaire",
        ruleText = "Descente accélérée : utilisez les rebonds sur les parois et vos spéciaux !"
    ),
    TITAN_BOSS(
        title = "Titan de Corail",
        ruleText = "Chaque éclat frappe le Titan ! Les grosses cascades et spéciaux doublent les dégâts."
    ),
    PRISM_STORM(
        title = "Tempête Prismatique",
        ruleText = "6 couleurs actives et multiplicateur de score augmenté !"
    )
}

data class OrbCell(
    val kind: OrbKind = OrbKind.EMPTY,
    val colorIndex: Int = 0,
    val hp: Int = 1
) {
    val isEmpty: Boolean get() = kind == OrbKind.EMPTY
}

data class CannonOrb(
    val kind: OrbKind = OrbKind.NORMAL,
    val colorIndex: Int = 0
)

data class FlyingOrb(
    val x: Float,          // Normalized arena X in [0f, GRID_COLS.toFloat()]
    val y: Float,          // Normalized arena Y (0 = top ceiling)
    val vx: Float,         // Normalized units / second
    val vy: Float,         // Normalized units / second
    val orb: CannonOrb
)

data class FallingOrbFx(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val kind: OrbKind,
    val colorIndex: Int,
    val life: Float,
    val maxLife: Float
)

data class PopParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val colorIndex: Int,
    val life: Float,
    val maxLife: Float,
    val radius: Float
)

data class FloatingScoreText(
    val x: Float,
    val y: Float,
    val text: String,
    val isGold: Boolean,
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
    val bossName: String = "",
    val bossHp: Int = 0,
    val colorCount: Int = 4,
    val initialRows: Int = 5,
    val shotLimit: Int = 28,
    val descentInterval: Int = 6,
    val stoneRatio: Float = 0f,
    val targetOrbs: Int = 24,
    val targetScore: Int = 1200,
    val target2Stars: Int = 2200,
    val target3Stars: Int = 3400,
    val startRainbowCharges: Int = 1,
    val startBombCharges: Int = 1,
    val startLightningCharges: Int = 0,
    val scoreMultiplier: Float = 1f,
    val waveArchetype: EndlessWaveArchetype = EndlessWaveArchetype.CORAL_DRIFT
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

data class IncrementalStatsDelta(
    val shotsFired: Int = 0,
    val orbsPopped: Int = 0,
    val cascadeDrops: Int = 0,
    val specialsUsed: Int = 0,
    val maxCombo: Int = 0,
    val bossesDefeated: Int = 0
)

sealed class GameSoundEvent {
    data object OrbShot : GameSoundEvent()
    data object WallBounce : GameSoundEvent()
    data class OrbPop(val combo: Int) : GameSoundEvent()
    data class CascadeDrop(val count: Int) : GameSoundEvent()
    data object StoneCrack : GameSoundEvent()
    data object BombBlast : GameSoundEvent()
    data object LightningBlast : GameSoundEvent()
    data object SwapOrb : GameSoundEvent()
    data object BossHit : GameSoundEvent()
    data object CeilingDrop : GameSoundEvent()
    data object Victory : GameSoundEvent()
    data object GameOver : GameSoundEvent()
}

data class GameRenderSnapshot(
    val status: GameStatus,
    val isEndlessMode: Boolean,
    val endlessWave: Int,
    val levelMeta: LevelMetadata,
    val grid: List<List<OrbCell>>,
    val rowParityOffset: Int,
    val currentOrb: CannonOrb,
    val nextOrb: CannonOrb,
    val flyingOrb: FlyingOrb?,
    val aimAngleRad: Float,
    val isAiming: Boolean,
    val score: Int,
    val bestScore: Int,
    val shotsRemaining: Int,
    val shotsFiredRun: Int,
    val shotsUntilDescent: Int,
    val orbsPoppedRun: Int,
    val orbsPoppedWave: Int,
    val cascadeDropsRun: Int,
    val specialsUsedRun: Int,
    val comboStreak: Int,
    val maxComboRun: Int,
    val bossCurrentHp: Int,
    val bossMaxHp: Int,
    val rainbowCharges: Int,
    val bombCharges: Int,
    val lightningCharges: Int,
    val starsEarned: Int,
    val bannerText: String?,
    val bannerTimer: Float,
    val screenShake: Float,
    val fallingOrbs: List<FallingOrbFx>,
    val particles: List<PopParticle>,
    val floatingTexts: List<FloatingScoreText>,
    val waveClearSummary: WaveClearSummary?
)
