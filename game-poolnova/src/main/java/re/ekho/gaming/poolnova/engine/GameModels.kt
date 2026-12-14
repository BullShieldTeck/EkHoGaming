package re.ekho.gaming.poolnova.engine

const val TABLE_WIDTH = 10.0f
const val TABLE_HEIGHT = 18.0f
const val BALL_RADIUS = 0.34f
const val POCKET_RADIUS = 0.62f
const val SIDE_POCKET_RADIUS = 0.66f
const val MIN_SHOT_POWER = 0.10f

enum class GameStatus {
    PLAYING,
    PAUSED,
    WAVE_CLEAR,
    VICTORY,
    GAME_OVER,
    CAMPAIGN_COMPLETE
}

enum class MatchMode {
    PRECISION_SOLO,
    VS_AI,
    LOCAL_2P
}

enum class BallColor {
    CUE,
    YELLOW,
    RED,
    EIGHT
}

enum class EndlessWaveArchetype(
    val title: String,
    val ruleText: String
) {
    OPEN_BREAK(
        title = "Casse Ouverte",
        ruleText = "Empochez une boule jaune ou rouge pour choisir votre couleur, puis la noire n°8 !"
    ),
    SPEED_RACK(
        title = "Table Éclair",
        ruleText = "Enchaînez les empochements sans faute pour multiplier votre série !"
    ),
    TACTICAL_CUSHION(
        title = "Bandes Tactiques",
        ruleText = "L'adversaire joue serré : utilisez les rebonds sur bande et placez vos défenses."
    ),
    PRECISION_DUEL(
        title = "Duel de Précision",
        ruleText = "Rack complet à 15 billes. Chaque faute donne bille en main à l'adversaire !"
    ),
    CHAMPION_BOSS(
        title = "Champion Boss",
        ruleText = "Défiez un Champion du Club EkHo sur table complète. Victoire = gros bonus !"
    ),
    GRAND_MASTERS(
        title = "Masters Néon",
        ruleText = "Vitesse et précision maximales : visez la série parfaite !"
    )
}

data class PoolBall(
    val id: Int,
    val color: BallColor,
    val number: Int,
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val pocketed: Boolean = false
)

data class Pocket(
    val id: Int,
    val x: Float,
    val y: Float,
    val radius: Float
)

data class AimGuide(
    val startX: Float,
    val startY: Float,
    val hitX: Float,
    val hitY: Float,
    val hitBallId: Int?,
    val targetLineEndX: Float?,
    val targetLineEndY: Float?,
    val bounceEndX: Float?,
    val bounceEndY: Float?
)

data class PocketAnimationFx(
    val x: Float,
    val y: Float,
    val color: BallColor,
    val number: Int,
    val life: Float,
    val maxLife: Float
)

data class PopParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: BallColor,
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
    val matchMode: MatchMode,
    val isBoss: Boolean,
    val bossName: String = "",
    val ballsPerSide: Int = 7,
    val blockerReds: Int = 0,
    val shotLimit: Int = 20,
    val aiDispersionRad: Float = 0.06f,
    val targetScore: Int = 1000,
    val target2Stars: Int = 1750,
    val target3Stars: Int = 2500,
    val scoreMultiplier: Float = 1f,
    val waveArchetype: EndlessWaveArchetype = EndlessWaveArchetype.OPEN_BREAK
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
    val ballsPocketed: Int = 0,
    val eightBallsSunk: Int = 0,
    val cleanRacks: Int = 0,
    val aiWins: Int = 0,
    val twoPlayerMatches: Int = 0,
    val maxCombo: Int = 0,
    val bossesDefeated: Int = 0
)

sealed class GameSoundEvent {
    data class CueHit(val power: Float) : GameSoundEvent()
    data class BallCollide(val intensity: Float) : GameSoundEvent()
    data object WallBounce : GameSoundEvent()
    data object Pocket : GameSoundEvent()
    data object Foul : GameSoundEvent()
    data object Victory : GameSoundEvent()
    data object GameOver : GameSoundEvent()
}

data class GameRenderSnapshot(
    val status: GameStatus,
    val isEndlessMode: Boolean,
    val endlessWave: Int,
    val matchMode: MatchMode,
    val levelMeta: LevelMetadata,
    val balls: List<PoolBall>,
    val pockets: List<Pocket>,
    val ballsMoving: Boolean,
    val activePlayer: Int,          // 1 = P1, 2 = P2 or AI
    val winnerPlayer: Int?,         // 1 or 2
    val isTableOpen: Boolean,
    val player1Color: BallColor?,   // YELLOW or RED
    val player2Color: BallColor?,
    val ballInHand: Boolean,
    val foulCommittedInRun: Boolean,
    val lastFoulMessage: String?,
    val aimAngleRad: Float,
    val shotPowerPreview: Float,
    val isAiming: Boolean,
    val aimGuide: AimGuide?,
    val score: Int,
    val bestScore: Int,
    val shotsRemaining: Int,
    val shotsFiredRun: Int,
    val ballsPocketedRun: Int,
    val comboStreak: Int,
    val maxComboRun: Int,
    val starsEarned: Int,
    val bannerText: String?,
    val bannerTimer: Float,
    val screenShake: Float,
    val pocketAnimations: List<PocketAnimationFx>,
    val particles: List<PopParticle>,
    val floatingTexts: List<FloatingScoreText>,
    val waveClearSummary: WaveClearSummary?
) {
    val isAiTurn: Boolean
        get() = matchMode == MatchMode.VS_AI && activePlayer == 2
}
