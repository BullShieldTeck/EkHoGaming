package re.ekho.gaming.poolnova.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.CampaignCompleteOverlay
import re.ekho.gaming.core.ui.components.SfxIcon
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.poolnova.engine.BALL_RADIUS
import re.ekho.gaming.poolnova.engine.BallColor
import re.ekho.gaming.poolnova.engine.GameRenderSnapshot
import re.ekho.gaming.poolnova.engine.GameStatus
import re.ekho.gaming.poolnova.engine.MIN_SHOT_POWER
import re.ekho.gaming.poolnova.engine.MatchMode
import re.ekho.gaming.poolnova.ui.components.PoolTableCanvas
import re.ekho.gaming.poolnova.ui.components.computeTableLayoutMetrics
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameScreen(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    sharedAudio: HubSharedAudioState,
    aimSensitivity: Float = 1.0f,
    backgroundBitmap: ImageBitmap?,
    onStepVisuals: (Float) -> Unit,
    onUpdateAim: (Float, Boolean, Float) -> Unit,
    onClearAim: () -> Unit,
    onMoveCueBall: (Float, Float) -> Boolean,
    onShoot: (Float, Float) -> Boolean,
    onAdvanceEndlessWave: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onQuitToMenu: () -> Unit,
    onPlayEndless: () -> Unit,
    onReturnHome: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    musicState: MusicPlaybackState = MusicPlaybackState(),
    onToggleMusic: () -> Unit = {},
    onPreviousMusic: () -> Unit = {},
    onNextMusic: () -> Unit = {},
    onSetMusicVolume: (Float) -> Unit = {},
    onSetSoundVolume: (Float) -> Unit = {},
    onPreviewSfxVolume: () -> Unit = {},
    onSetAimSensitivity: (Float) -> Unit = {}
) {
    val density = LocalDensity.current
    val ballInHandLiftPx = with(density) { 60.dp.toPx() }
    val currentAimSensitivity by rememberUpdatedState(aimSensitivity)
    val latestSnapshot by rememberUpdatedState(snapshot)

    var showQuitConfirm by remember { mutableStateOf(false) }
    var showMechanicsGuide by remember { mutableStateOf(false) }
    var isDraggingPowerBar by remember { mutableStateOf(false) }
    var draggedPower by remember { mutableFloatStateOf(0f) }
    var pulsePhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(snapshot.status) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNs == 0L) 0.016f else ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now
                pulsePhase += dt
                onStepVisuals(dt)
            }
        }
    }

    val handleBackRequest = {
        when {
            showMechanicsGuide -> {
                showMechanicsGuide = false
                onResume()
            }
            snapshot.status == GameStatus.PAUSED -> onResume()
            snapshot.status == GameStatus.CAMPAIGN_COMPLETE -> onReturnHome()
            snapshot.status == GameStatus.VICTORY || snapshot.status == GameStatus.GAME_OVER -> onQuitToMenu()
            else -> {
                onPause()
                showQuitConfirm = true
            }
        }
    }

    BackHandler(onBack = handleBackRequest)

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .widthIn(max = 580.dp)
                .align(Alignment.Center)
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD bar (strictly matching Hub games)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = handleBackRequest, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = theme.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                snapshot.matchMode == MatchMode.LOCAL_2P -> "DUEL 2 JOUEURS"
                                snapshot.isEndlessMode -> "TABLE ${snapshot.endlessWave}"
                                else -> "NIVEAU ${snapshot.levelMeta.number}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.accentPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (snapshot.matchMode == MatchMode.LOCAL_2P) {
                                    "Joueur ${snapshot.activePlayer}"
                                } else {
                                    "${snapshot.score}"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (snapshot.comboStreak >= 2 && snapshot.matchMode != MatchMode.LOCAL_2P) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = theme.highlightGold.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, theme.highlightGold)
                                ) {
                                    Text(
                                        text = "x${snapshot.comboStreak}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.highlightGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(onClick = onToggleMusic, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Couper ou activer la musique",
                            tint = if (sharedAudio.musicEnabled) theme.accentSecondary else theme.textSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            onPause()
                            showMechanicsGuide = true
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = "Aide rapide", tint = theme.highlightGold)
                    }
                    IconButton(onClick = onPause, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = theme.textPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Fixed-height Objective / Boss / Turn Bar (48.dp constant — never shifts table!)
            val yellowsLeft = snapshot.balls.count { !it.pocketed && it.color == BallColor.YELLOW }
            val redsLeft = snapshot.balls.count { !it.pocketed && it.color == BallColor.RED }
            val p1Left = when (snapshot.player1Color) {
                BallColor.YELLOW -> yellowsLeft
                BallColor.RED -> redsLeft
                else -> yellowsLeft
            }
            val p1Total = snapshot.levelMeta.ballsPerSide.coerceAtLeast(1)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = theme.surfaceCard,
                border = BorderStroke(
                    width = if (snapshot.levelMeta.isBoss) 1.4.dp else 1.dp,
                    color = if (snapshot.levelMeta.isBoss) theme.highlightGold.copy(alpha = 0.7f) else theme.cardBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val leftLabel = when {
                            snapshot.matchMode == MatchMode.LOCAL_2P -> {
                                val cLabel = colorGroupLabel(if (snapshot.activePlayer == 1) snapshot.player1Color else snapshot.player2Color)
                                "Tour J${snapshot.activePlayer} • $cLabel"
                            }
                            snapshot.levelMeta.isBoss -> {
                                val who = if (snapshot.activePlayer == 1) "Vous" else snapshot.levelMeta.bossName
                                "$who • ${colorGroupLabel(snapshot.player1Color)}"
                            }
                            snapshot.matchMode == MatchMode.VS_AI -> {
                                val who = if (snapshot.activePlayer == 1) "Votre tour" else "Tour IA"
                                "$who • ${colorGroupLabel(snapshot.player1Color)}"
                            }
                            else -> "Défi Précision • Jaunes ($yellowsLeft) + n°8"
                        }
                        Text(
                            text = leftLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (snapshot.levelMeta.isBoss) theme.highlightGold else theme.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BallCountChip(color = Color(0xFFFACC15), count = yellowsLeft, textColor = theme.textPrimary)
                            BallCountChip(color = Color(0xFFEF4444), count = redsLeft, textColor = theme.textPrimary)
                            if (snapshot.matchMode == MatchMode.PRECISION_SOLO) {
                                Text(
                                    text = "Coups: ${snapshot.shotsRemaining}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (snapshot.shotsRemaining <= 3) DangerRed else theme.accentSecondary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }

                    val progressFraction = ((p1Total - p1Left).toFloat() / p1Total.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (snapshot.levelMeta.isBoss) theme.highlightGold else theme.accentPrimary,
                        trackColor = theme.cardBorder.copy(alpha = 0.55f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Strictly Fixed Pool Table Arena Container (weight 1f)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard.copy(alpha = 0.55f),
                border = BorderStroke(1.2.dp, theme.cardBorder)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(snapshot.status) {
                            if (snapshot.status != GameStatus.PLAYING) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val snap = latestSnapshot
                                if (snap.ballsMoving || snap.isAiTurn) return@awaitEachGesture

                                val metrics = computeTableLayoutMetrics(size.width.toFloat(), size.height.toFloat())
                                val cue = snap.balls.firstOrNull { it.color == BallColor.CUE && !it.pocketed }
                                    ?: return@awaitEachGesture

                                fun toTableCoords(px: Float, py: Float): Pair<Float, Float> {
                                    val tx = (px - metrics.feltOriginX) / metrics.unit
                                    val ty = (py - metrics.feltOriginY) / metrics.unit
                                    return tx to ty
                                }

                                val (downTx, downTy) = toTableCoords(down.position.x, down.position.y)
                                val (liftedDownTx, liftedDownTy) = toTableCoords(
                                    down.position.x,
                                    down.position.y - ballInHandLiftPx
                                )
                                val directGrab = hypot(downTx - cue.x, downTy - cue.y) <= BALL_RADIUS * 3.4f
                                val liftedGrab = hypot(liftedDownTx - cue.x, liftedDownTy - cue.y) <= BALL_RADIUS * 3.4f
                                val draggingCueBall = snap.ballInHand && (directGrab || liftedGrab)

                                if (draggingCueBall) {
                                    down.consume()
                                    // Preserve starting offset when grabbing directly so ball doesn't jump; apply lift on drag
                                    val activeLiftPx = if (directGrab) ballInHandLiftPx * 0.75f else ballInHandLiftPx
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break
                                        change.consume()
                                        val (tx, ty) = toTableCoords(
                                            change.position.x,
                                            change.position.y - activeLiftPx
                                        )
                                        onMoveCueBall(tx, ty)
                                    }
                                } else {
                                    var lastPointerAngle = atan2(downTy - cue.y, downTx - cue.x)
                                    var currentAim = lastPointerAngle
                                    onUpdateAim(currentAim, true, 0f)
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break
                                        change.consume()
                                        val (tx, ty) = toTableCoords(change.position.x, change.position.y)
                                        val curAngle = atan2(ty - cue.y, tx - cue.x)
                                        val delta = atan2(
                                            sin(curAngle - lastPointerAngle),
                                            cos(curAngle - lastPointerAngle)
                                        )
                                        val sens = currentAimSensitivity.coerceIn(0.5f, 2.0f)
                                        currentAim += delta * sens
                                        lastPointerAngle = curAngle
                                        onUpdateAim(currentAim, true, 0f)
                                    }
                                }
                            }
                        }
                ) {
                    val metrics = computeTableLayoutMetrics(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())

                    PoolTableCanvas(
                        snapshot = snapshot,
                        theme = theme,
                        backgroundBitmap = backgroundBitmap,
                        pulsePhase = pulsePhase,
                        screenShakeEnabled = sharedAudio.screenShakeEnabled
                    )

                    // Floating score texts inside table Box (zero layout shift)
                    snapshot.floatingTexts.forEach { ft ->
                        val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                        val pxX = (metrics.feltOriginX + ft.x * metrics.unit).roundToInt()
                        val pxY = (metrics.feltOriginY + ft.y * metrics.unit).roundToInt()
                        Text(
                            text = ft.text,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (ft.isGold) theme.highlightGold else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .offset { IntOffset((pxX - 48).coerceAtLeast(8), pxY.coerceAtLeast(8)) }
                                .alpha(alpha)
                        )
                    }

                    // Floating status / power / ball-in-hand pill inside arena Box (zero layout shift!)
                    when {
                        isDraggingPowerBar -> {
                            val cancelling = draggedPower < MIN_SHOT_POWER
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp, start = 14.dp, end = 14.dp),
                                shape = RoundedCornerShape(50),
                                color = theme.surfaceElevated.copy(alpha = 0.94f),
                                border = BorderStroke(
                                    1.2.dp,
                                    if (cancelling) DangerRed else theme.highlightGold
                                )
                            ) {
                                Text(
                                    text = if (cancelling) {
                                        "Zone Annulation • Relâchez pour annuler le tir"
                                    } else {
                                        "Puissance : ${(draggedPower * 100).toInt()}% • Relâchez pour frapper"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (cancelling) DangerRed else theme.highlightGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        snapshot.ballInHand && !snapshot.ballsMoving && !snapshot.isAiTurn -> {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 10.dp, start = 14.dp, end = 14.dp),
                                shape = RoundedCornerShape(50),
                                color = theme.surfaceElevated.copy(alpha = 0.92f),
                                border = BorderStroke(1.2.dp, theme.highlightGold.copy(alpha = 0.85f))
                            ) {
                                Text(
                                    text = "Bille en main : glissez la blanche pour la placer",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.highlightGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }

                        !snapshot.bannerText.isNullOrBlank() && snapshot.bannerTimer > 0f -> {
                            val alpha = (snapshot.bannerTimer / 0.5f).coerceIn(0f, 1f)
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 10.dp, start = 14.dp, end = 14.dp)
                                    .alpha(alpha),
                                shape = RoundedCornerShape(50),
                                color = theme.surfaceElevated.copy(alpha = 0.92f),
                                border = BorderStroke(1.2.dp, theme.accentPrimary.copy(alpha = 0.75f))
                            ) {
                                Text(
                                    text = snapshot.bannerText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Fixed-height Bottom Cue Pull-Back Power & Cancel Bar (68.dp constant)
            CuePowerControlBar(
                snapshot = snapshot,
                theme = theme,
                isDragging = isDraggingPowerBar,
                power = draggedPower,
                onPowerDragStart = { p ->
                    isDraggingPowerBar = true
                    draggedPower = p
                    onUpdateAim(latestSnapshot.aimAngleRad, true, p)
                },
                onPowerDragChange = { p ->
                    draggedPower = p
                    onUpdateAim(latestSnapshot.aimAngleRad, true, p)
                },
                onPowerRelease = { p ->
                    isDraggingPowerBar = false
                    draggedPower = 0f
                    if (p < MIN_SHOT_POWER) {
                        onClearAim()
                    } else {
                        onShoot(latestSnapshot.aimAngleRad, p)
                    }
                }
            )
        }

        // Unified Pause Overlay Dialog
        if (snapshot.status == GameStatus.PAUSED && !showMechanicsGuide && !showQuitConfirm) {
            AlertDialog(
                onDismissRequest = onResume,
                containerColor = theme.surfaceElevated,
                title = { Text("PAUSE", color = theme.textPrimary, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when {
                                snapshot.matchMode == MatchMode.LOCAL_2P -> "Duel 2 Joueurs • Tour J${snapshot.activePlayer}"
                                snapshot.isEndlessMode -> "Table ${snapshot.endlessWave} • Score ${snapshot.score}"
                                else -> "Niveau ${snapshot.levelMeta.number} • Score ${snapshot.score}"
                            },
                            color = theme.textSecondary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onToggleSound,
                                modifier = Modifier.weight(1f).height(40.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                SfxIcon(enabled = sharedAudio.soundEnabled, tint = theme.accentPrimary, contentDescription = "Bruitages", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (sharedAudio.soundEnabled) "Bruits ON" else "Bruits OFF", fontSize = 11.sp, maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = onToggleHaptics,
                                modifier = Modifier.weight(1f).height(40.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp), tint = if (sharedAudio.hapticsEnabled) theme.accentPrimary else theme.textSecondary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (sharedAudio.hapticsEnabled) "Vibr. ON" else "Vibr. OFF", fontSize = 11.sp, maxLines = 1, softWrap = false)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = onPreviousMusic, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = theme.textPrimary)
                            }
                            Text(
                                text = if (sharedAudio.musicEnabled) musicState.currentTrackTitle else "Musique coupée",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center
                            )
                            IconButton(onClick = onToggleMusic, modifier = Modifier.size(34.dp)) {
                                Icon(
                                    imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = null,
                                    tint = theme.accentSecondary
                                )
                            }
                            IconButton(onClick = onNextMusic, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = theme.textPrimary)
                            }
                        }

                        VolumeSliderRow("Musique ${(sharedAudio.musicVolume * 100).toInt()}%", sharedAudio.musicVolume, theme.accentSecondary, theme, onSetMusicVolume)
                        VolumeSliderRow("Bruitages ${(sharedAudio.soundVolume * 100).toInt()}%", sharedAudio.soundVolume, theme.accentPrimary, theme, onSetSoundVolume, onPreviewSfxVolume)
                        VolumeSliderRow(
                            label = "Sensibilité visée ${(aimSensitivity * 100).toInt()}%",
                            value = ((aimSensitivity - 0.5f) / 1.5f).coerceIn(0f, 1f),
                            accent = theme.highlightGold,
                            theme = theme,
                            onValueChange = { norm -> onSetAimSensitivity(0.5f + norm * 1.5f) }
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accentPrimary, contentColor = theme.onAccentPrimary)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reprendre", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onRestart) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Recommencer", color = theme.textPrimary)
                        }
                        TextButton(onClick = onQuitToMenu) {
                            Text("Quitter", color = DangerRed)
                        }
                    }
                }
            )
        }

        // Quick Mechanics Guide Dialog (Bolt button)
        if (showMechanicsGuide) {
            AlertDialog(
                onDismissRequest = {
                    showMechanicsGuide = false
                    onResume()
                },
                containerColor = theme.surfaceElevated,
                title = { Text("Aide PoolNova", color = theme.textPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickGuideLine(Icons.Rounded.TouchApp, "Visée & Point Fantôme", "Glissez sur la table pour viser avec la bille fantôme d'impact.", theme.accentPrimary, theme)
                        QuickGuideLine(Icons.Rounded.Bolt, "Puissance & Annulation", "Glissez la jauge en bas pour charger le tir. Revenez sous 10% (zone rouge) pour annuler sans tirer.", theme.highlightGold, theme)
                        QuickGuideLine(Icons.Rounded.EmojiEvents, "Règles 8-Pool", "Empochez vos boules (Jaunes ou Rouges) puis la Noire n°8 ! Une faute donne bille en main à l'adversaire.", theme.positiveAccent, theme)
                        QuickGuideLine(Icons.Rounded.Groups, "Bille en Main", "Lorsque vous avez la bille en main, glissez directement la boule blanche pour la replacer sur le tapis.", theme.accentSecondary, theme)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showMechanicsGuide = false
                            onResume()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accentPrimary, contentColor = theme.onAccentPrimary)
                    ) {
                        Text("Reprendre")
                    }
                }
            )
        }

        // Wave Clear Popup (between Endless tables)
        if (snapshot.status == GameStatus.WAVE_CLEAR) {
            val summary = snapshot.waveClearSummary
            if (summary != null) {
                AlertDialog(
                    onDismissRequest = {},
                    containerColor = theme.surfaceElevated,
                    title = {
                        Text(
                            text = if (summary.wasBoss) {
                                "CHAMPION ${summary.bossName.uppercase()} BATTU !"
                            } else {
                                "TABLE ${summary.completedWave} REMPORTÉE !"
                            },
                            color = if (summary.wasBoss) theme.highlightGold else theme.accentPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Bonus de table", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                                Text(
                                    text = "+${summary.bonusScore} pts",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.highlightGold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (summary.rewardText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = theme.positiveAccent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, theme.positiveAccent.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = summary.rewardText,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = theme.positiveAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = theme.surfaceCard,
                                border = BorderStroke(
                                    width = if (summary.nextIsBoss) 1.5.dp else 1.dp,
                                    color = if (summary.nextIsBoss) theme.highlightGold else theme.cardBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "À suivre : ${summary.nextWaveTitle}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (summary.nextIsBoss) theme.highlightGold else theme.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = summary.nextWaveRule,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = onAdvanceEndlessWave,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.accentPrimary,
                                contentColor = theme.onAccentPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Table ${summary.nextWave}", fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = onQuitToMenu) {
                            Text("Sauver & Quitter", color = theme.textSecondary)
                        }
                    }
                )
            }
        }

        // Victory Overlay (Campaign or Local 2P)
        if (snapshot.status == GameStatus.VICTORY) {
            if (snapshot.matchMode == MatchMode.LOCAL_2P) {
                AlertDialog(
                    onDismissRequest = {},
                    containerColor = theme.surfaceElevated,
                    title = {
                        Text(
                            text = "JOUEUR ${snapshot.winnerPlayer ?: 1} GAGNE !",
                            color = theme.highlightGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Manche 8-Pool remportée sur la boule noire n°8 !",
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "Coups joués : ${snapshot.shotsFiredRun} • Boules empochées : ${snapshot.ballsPocketedRun}",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = onRestart,
                            colors = ButtonDefaults.buttonColors(containerColor = theme.accentPrimary, contentColor = theme.onAccentPrimary)
                        ) { Text("Revanche", fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = {
                        TextButton(onClick = onQuitToMenu) { Text("Accueil", color = theme.textSecondary) }
                    }
                )
            } else {
                AlertDialog(
                    onDismissRequest = {},
                    containerColor = theme.surfaceElevated,
                    title = {
                        Text(
                            text = if (snapshot.levelMeta.isBoss) "CHAMPION VAINCU !" else "NIVEAU ${snapshot.levelMeta.number} RÉUSSI !",
                            color = theme.highlightGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                repeat(3) { i ->
                                    Icon(
                                        imageVector = if (i < snapshot.starsEarned) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = null,
                                        tint = if (i < snapshot.starsEarned) theme.highlightGold else theme.textSecondary,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                            Text("Score : ${snapshot.score}", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                text = "Boules : ${snapshot.ballsPocketedRun} • Coups : ${snapshot.shotsFiredRun} • Série : x${snapshot.maxComboRun}",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = onNextLevel,
                            colors = ButtonDefaults.buttonColors(containerColor = theme.accentPrimary, contentColor = theme.onAccentPrimary)
                        ) { Text(if (snapshot.levelMeta.number < 120) "Niveau suivant" else "Clôturer", fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = {
                        Row {
                            IconButton(onClick = onRestart) { Icon(Icons.Rounded.Refresh, contentDescription = "Rejouer", tint = theme.textSecondary) }
                            TextButton(onClick = onQuitToMenu) { Text("Niveaux", color = theme.textSecondary) }
                        }
                    }
                )
            }
        }

        // Game Over Overlay
        if (snapshot.status == GameStatus.GAME_OVER) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = theme.surfaceElevated,
                title = { Text("MANCHE PERDUE", color = DangerRed, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Score final : ${snapshot.score}", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                        if (snapshot.isEndlessMode) {
                            Text("Table atteinte : ${snapshot.endlessWave} • Record : ${snapshot.bestScore}", color = theme.textSecondary)
                        }
                        snapshot.lastFoulMessage?.let { msg ->
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onRestart,
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accentPrimary, contentColor = theme.onAccentPrimary)
                    ) { Text("Rejouer", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = onQuitToMenu) { Text("Menu", color = theme.textSecondary) }
                }
            )
        }

        if (snapshot.status == GameStatus.CAMPAIGN_COMPLETE) {
            CampaignCompleteOverlay(
                gameTitle = "PoolNova",
                subtitle = "120 Niveaux & 12 Champions Boss vaincus !",
                score = snapshot.score,
                earnedStars = snapshot.starsEarned.coerceIn(1, 3),
                statsLine = "Boules empochées : ${snapshot.ballsPocketedRun} • Meilleure série : x${snapshot.maxComboRun}",
                theme = theme,
                onPlayEndless = onPlayEndless,
                onReturnHome = onReturnHome
            )
        }

        if (showQuitConfirm) {
            AlertDialog(
                onDismissRequest = {
                    showQuitConfirm = false
                    onResume()
                },
                containerColor = theme.surfaceElevated,
                title = { Text("Quitter la partie ?", color = theme.textPrimary) },
                text = {
                    Text(
                        text = when {
                            snapshot.isEndlessMode -> "Votre partie Arcade Infini sera automatiquement sauvegardée pour être reprise plus tard."
                            snapshot.matchMode == MatchMode.LOCAL_2P -> "Revenir à l'accueil ?"
                            else -> "Revenir à la sélection des niveaux ?"
                        },
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showQuitConfirm = false
                        onQuitToMenu()
                    }) { Text("Quitter", color = DangerRed, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showQuitConfirm = false
                        onResume()
                    }) { Text("Continuer", color = theme.accentPrimary) }
                }
            )
        }
    }
}

@Composable
private fun CuePowerControlBar(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    isDragging: Boolean,
    power: Float,
    onPowerDragStart: (Float) -> Unit,
    onPowerDragChange: (Float) -> Unit,
    onPowerRelease: (Float) -> Unit
) {
    val canShoot = snapshot.status == GameStatus.PLAYING && !snapshot.ballsMoving && !snapshot.isAiTurn
    val cancelling = isDragging && power < MIN_SHOT_POWER

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        shape = RoundedCornerShape(18.dp),
        color = theme.surfaceCard.copy(alpha = 0.94f),
        border = BorderStroke(
            width = if (isDragging) 1.5.dp else 1.dp,
            color = when {
                cancelling -> DangerRed
                isDragging -> theme.highlightGold
                else -> theme.cardBorder
            }
        )
    ) {
        if (!canShoot) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = when {
                        snapshot.isAiTurn -> "L'adversaire prépare son coup..."
                        snapshot.ballsMoving -> "Boules en mouvement..."
                        else -> "En pause"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .pointerInput(canShoot) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val initialP = (down.position.x / w).coerceIn(0f, 1f)
                            var curPower = initialP
                            onPowerDragStart(curPower)
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    onPowerRelease(curPower)
                                    break
                                }
                                change.consume()
                                curPower = (change.position.x / w).coerceIn(0f, 1f)
                                onPowerDragChange(curPower)
                            }
                        }
                    }
            ) {
                // Track background with cancel zone (< 10%) on the left
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.surfaceElevated)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.14f)
                            .background(DangerRed.copy(alpha = if (cancelling) 0.45f else 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Annuler tir",
                            tint = DangerRed,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.86f)
                    ) {
                        if (isDragging && power >= MIN_SHOT_POWER) {
                            val fillFraction = ((power - MIN_SHOT_POWER) / (1f - MIN_SHOT_POWER)).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fillFraction)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(theme.positiveAccent, theme.highlightGold, DangerRed)
                                        )
                                    )
                            )
                        }
                    }
                }

                // Centered cue label & percentage
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.width(36.dp))
                    Text(
                        text = when {
                            cancelling -> "RELÂCHEZ POUR ANNULER"
                            isDragging -> "PUISSANCE ${(power * 100).toInt()}% • RELÂCHEZ POUR TIRER"
                            else -> "GLISSEZ VERS LA DROITE POUR DOSER & TIRER →"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (cancelling) DangerRed else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
            }
        }
    }
}

@Composable
private fun BallCountChip(color: Color, count: Int, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun QuickGuideLine(
    icon: ImageVector,
    title: String,
    body: String,
    tint: Color,
    theme: GameTheme
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
        }
    }
}

private fun colorGroupLabel(color: BallColor?): String = when (color) {
    BallColor.YELLOW -> "Jaunes"
    BallColor.RED -> "Rouges"
    BallColor.EIGHT -> "Noire n°8"
    else -> "Table ouverte"
}

@Composable
private fun VolumeSliderRow(
    label: String,
    value: Float,
    accent: Color,
    theme: GameTheme,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = theme.cardBorder
            )
        )
    }
}
