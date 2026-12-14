package re.ekho.gaming.orbstrike.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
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
import re.ekho.gaming.orbstrike.engine.ARENA_HEIGHT
import re.ekho.gaming.orbstrike.engine.CANNON_X
import re.ekho.gaming.orbstrike.engine.CANNON_Y
import re.ekho.gaming.orbstrike.engine.GRID_COLS
import re.ekho.gaming.orbstrike.engine.GameRenderSnapshot
import re.ekho.gaming.orbstrike.engine.GameStatus
import re.ekho.gaming.orbstrike.engine.OrbKind
import re.ekho.gaming.orbstrike.ui.components.OrbArenaCanvas
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    sharedAudio: HubSharedAudioState,
    aimSensitivity: Float = 1.0f,
    backgroundBitmap: ImageBitmap?,
    onStepVisuals: (Float) -> Unit,
    computeAimTrajectory: (Float) -> List<Pair<Float, Float>>,
    onUpdateAim: (Float, Boolean) -> Unit,
    onClearAim: () -> Unit,
    onFireOrb: (Float) -> Boolean,
    onSwapOrb: () -> Boolean,
    onActivateSpecialOrb: (OrbKind) -> Boolean,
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
    val dragSlopPx = with(density) { 10.dp.toPx() }
    val currentAimSensitivity by rememberUpdatedState(aimSensitivity)

    var showQuitConfirm by remember { mutableStateOf(false) }
    var showMechanicsGuide by remember { mutableStateOf(false) }
    var aimCancelled by remember { mutableStateOf(false) }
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

    val trajectoryPoints = remember(snapshot.isAiming, snapshot.aimAngleRad, snapshot.grid, snapshot.rowParityOffset) {
        if (snapshot.isAiming && snapshot.flyingOrb == null) {
            computeAimTrajectory(snapshot.aimAngleRad)
        } else {
            emptyList()
        }
    }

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
                            text = if (snapshot.isEndlessMode) "VAGUE ${snapshot.endlessWave}" else "NIVEAU ${snapshot.levelMeta.number}",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.accentPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "${snapshot.score}",
                                style = MaterialTheme.typography.titleLarge,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (snapshot.comboStreak >= 2) {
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

            // Fixed-height Objective / Boss Bar (48.dp constant — never shifts arena!)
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
                        val leftLabel = if (snapshot.levelMeta.isBoss) {
                            "TITAN : ${snapshot.levelMeta.bossName} (${snapshot.bossCurrentHp}/${snapshot.bossMaxHp} PV)"
                        } else {
                            "Orbes : ${snapshot.orbsPoppedWave.coerceAtMost(snapshot.levelMeta.targetOrbs)}/${snapshot.levelMeta.targetOrbs}"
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
                        val rightLabel = if (snapshot.isEndlessMode) {
                            "Descente : ${snapshot.shotsUntilDescent}"
                        } else {
                            "Tirs : ${snapshot.shotsRemaining}"
                        }
                        Text(
                            text = rightLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (!snapshot.isEndlessMode && snapshot.shotsRemaining <= 5) DangerRed else theme.accentSecondary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                    val progressFraction = if (snapshot.levelMeta.isBoss) {
                        if (snapshot.bossMaxHp > 0) snapshot.bossCurrentHp.toFloat() / snapshot.bossMaxHp.toFloat() else 0f
                    } else {
                        (snapshot.orbsPoppedWave.toFloat() / snapshot.levelMeta.targetOrbs.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    }
                    LinearProgressIndicator(
                        progress = { progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (snapshot.levelMeta.isBoss) DangerRed else theme.accentPrimary,
                        trackColor = theme.cardBorder.copy(alpha = 0.55f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Strictly Fixed Game Arena Container (weight 1f)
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
                                val w = size.width.toFloat()
                                val h = size.height.toFloat()
                                val unit = minOf(w / GRID_COLS.toFloat(), h / ARENA_HEIGHT)
                                val offsetX = (w - unit * GRID_COLS) * 0.5f
                                val offsetY = (h - unit * ARENA_HEIGHT) * 0.5f
                                val cannonPxX = offsetX + CANNON_X * unit
                                val cannonPxY = offsetY + CANNON_Y * unit
                                val nextPxX = offsetX + (CANNON_X - 1.55f) * unit
                                val nextPxY = offsetY + (CANNON_Y + 0.12f) * unit

                                val downOnCannon = hypot(down.position.x - cannonPxX, down.position.y - cannonPxY) <= unit * 1.15f ||
                                    hypot(down.position.x - nextPxX, down.position.y - nextPxY) <= unit * 0.9f

                                fun angleFor(posX: Float, posY: Float): Float {
                                    val dx = posX - cannonPxX
                                    val dy = (posY - cannonPxY).coerceAtMost(-unit * 0.25f)
                                    return atan2(dy, dx).coerceIn((-PI + 0.24).toFloat(), (-0.24).toFloat())
                                }

                                var dragged = false
                                val startAngle = angleFor(down.position.x, down.position.y)
                                var lastAngle = startAngle
                                aimCancelled = false
                                if (!downOnCannon) {
                                    onUpdateAim(lastAngle, true)
                                }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) {
                                        val wasCancelled = aimCancelled
                                        aimCancelled = false
                                        if (downOnCannon && !dragged) {
                                            onClearAim()
                                            onSwapOrb()
                                        } else if (wasCancelled) {
                                            onClearAim()
                                        } else {
                                            onFireOrb(lastAngle)
                                        }
                                        break
                                    }
                                    if (!dragged && (change.position - down.position).getDistance() >= dragSlopPx) {
                                        dragged = true
                                    }
                                    if (dragged || !downOnCannon) {
                                        change.consume()
                                        val inCancelZone = change.position.y >= cannonPxY - unit * 0.45f
                                        if (inCancelZone) {
                                            aimCancelled = true
                                            onClearAim()
                                        } else {
                                            aimCancelled = false
                                            val rawAngle = angleFor(change.position.x, change.position.y)
                                            val sens = currentAimSensitivity.coerceIn(0.5f, 2.0f)
                                            lastAngle = (startAngle + (rawAngle - startAngle) * sens)
                                                .coerceIn((-PI + 0.24).toFloat(), (-0.24).toFloat())
                                            onUpdateAim(lastAngle, true)
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    val arenaW = constraints.maxWidth.toFloat()
                    val arenaH = constraints.maxHeight.toFloat()
                    val unit = minOf(arenaW / GRID_COLS.toFloat(), arenaH / ARENA_HEIGHT)
                    val offsetX = (arenaW - unit * GRID_COLS) * 0.5f
                    val offsetY = (arenaH - unit * ARENA_HEIGHT) * 0.5f

                    OrbArenaCanvas(
                        snapshot = snapshot,
                        theme = theme,
                        backgroundBitmap = backgroundBitmap,
                        trajectoryPoints = trajectoryPoints,
                        pulsePhase = pulsePhase,
                        screenShakeEnabled = sharedAudio.screenShakeEnabled
                    )

                    // Floating score texts inside arena Box (zero layout shift)
                    snapshot.floatingTexts.forEach { ft ->
                        val alpha = (ft.life / ft.maxLife).coerceIn(0f, 1f)
                        val pxX = (offsetX + ft.x * unit).roundToInt()
                        val pxY = (offsetY + ft.y * unit).roundToInt()
                        Text(
                            text = ft.text,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (ft.isGold) theme.highlightGold else Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier
                                .offset { IntOffset((pxX - 56).coerceAtLeast(8), pxY.coerceAtLeast(8)) }
                                .alpha(alpha)
                        )
                    }

                    // Floating aim cancel notice inside arena Box (never shifts layout!)
                    if (aimCancelled) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp, start = 14.dp, end = 14.dp),
                            shape = RoundedCornerShape(50),
                            color = theme.surfaceElevated.copy(alpha = 0.94f),
                            border = BorderStroke(1.2.dp, theme.highlightGold.copy(alpha = 0.85f))
                        ) {
                            Text(
                                text = "Relâchez pour annuler le tir et changer de boule",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.highlightGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        val banner = snapshot.bannerText
                        if (!banner.isNullOrBlank() && snapshot.bannerTimer > 0f) {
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
                                    text = banner,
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

            Spacer(modifier = Modifier.height(6.dp))

            // Dedicated fixed-height 56.dp lower aim pad (keeps cannon & next orb unobstructed)
            val cancelThresholdPx = with(density) { 22.dp.toPx() }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .pointerInput(snapshot.status) {
                        if (snapshot.status != GameStatus.PLAYING) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val padW = size.width.toFloat().coerceAtLeast(1f)
                            val normOffset = ((down.position.x / padW) - 0.5f).coerceIn(-0.5f, 0.5f)
                            val startAngle = (-PI * 0.5 + normOffset * 1.15).toFloat()
                                .coerceIn((-PI + 0.24).toFloat(), (-0.24).toFloat())
                            var lastAngle = startAngle
                            var prevX = down.position.x
                            var dragged = false
                            aimCancelled = false
                            onUpdateAim(lastAngle, true)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    val wasCancelled = aimCancelled
                                    aimCancelled = false
                                    if (wasCancelled) {
                                        onClearAim()
                                    } else if (!dragged) {
                                        onClearAim()
                                        onSwapOrb()
                                    } else {
                                        onFireOrb(lastAngle)
                                    }
                                    break
                                }
                                if (!dragged && (change.position - down.position).getDistance() >= dragSlopPx) {
                                    dragged = true
                                }
                                change.consume()
                                val inCancelZone = change.position.y >= down.position.y + cancelThresholdPx
                                if (inCancelZone) {
                                    aimCancelled = true
                                    onClearAim()
                                } else {
                                    aimCancelled = false
                                    val dx = change.position.x - prevX
                                    prevX = change.position.x
                                    val sens = currentAimSensitivity.coerceIn(0.5f, 2.0f)
                                    lastAngle = (lastAngle + (dx / padW) * 2.4f * sens)
                                        .coerceIn((-PI + 0.24).toFloat(), (-0.24).toFloat())
                                    onUpdateAim(lastAngle, true)
                                }
                            }
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                color = theme.surfaceCard.copy(alpha = 0.78f),
                border = BorderStroke(
                    1.dp,
                    if (aimCancelled) theme.highlightGold.copy(alpha = 0.75f)
                    else theme.accentPrimary.copy(alpha = 0.35f)
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (aimCancelled) {
                            "Relâchez pour annuler le tir"
                        } else {
                            "◀  GLISSEZ ICI POUR VISER • BAS = ANNULER  ▶"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = if (aimCancelled) theme.highlightGold else theme.accentPrimary.copy(alpha = 0.88f),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Fixed-height Bottom Special & Swap Controls Bar (64.dp)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(18.dp),
                color = theme.surfaceCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ControlActionPill(
                        icon = Icons.Rounded.SwapHoriz,
                        label = "Échanger",
                        count = null,
                        active = false,
                        enabled = snapshot.status == GameStatus.PLAYING && snapshot.flyingOrb == null,
                        accent = theme.accentPrimary,
                        theme = theme,
                        onClick = { onSwapOrb() },
                        modifier = Modifier.weight(1f)
                    )
                    ControlActionPill(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "Prisme",
                        count = snapshot.rainbowCharges,
                        active = snapshot.currentOrb.kind == OrbKind.RAINBOW,
                        enabled = snapshot.status == GameStatus.PLAYING && snapshot.flyingOrb == null &&
                            (snapshot.rainbowCharges > 0 || snapshot.currentOrb.kind == OrbKind.RAINBOW),
                        accent = Color(0xFFE879F9),
                        theme = theme,
                        onClick = { onActivateSpecialOrb(OrbKind.RAINBOW) },
                        modifier = Modifier.weight(1f)
                    )
                    ControlActionPill(
                        icon = Icons.Rounded.LocalFireDepartment,
                        label = "Bombe",
                        count = snapshot.bombCharges,
                        active = snapshot.currentOrb.kind == OrbKind.SOLAR_BOMB,
                        enabled = snapshot.status == GameStatus.PLAYING && snapshot.flyingOrb == null &&
                            (snapshot.bombCharges > 0 || snapshot.currentOrb.kind == OrbKind.SOLAR_BOMB),
                        accent = Color(0xFFF97316),
                        theme = theme,
                        onClick = { onActivateSpecialOrb(OrbKind.SOLAR_BOMB) },
                        modifier = Modifier.weight(1f)
                    )
                    ControlActionPill(
                        icon = Icons.Rounded.Bolt,
                        label = "Éclair",
                        count = snapshot.lightningCharges,
                        active = snapshot.currentOrb.kind == OrbKind.LIGHTNING,
                        enabled = snapshot.status == GameStatus.PLAYING && snapshot.flyingOrb == null &&
                            (snapshot.lightningCharges > 0 || snapshot.currentOrb.kind == OrbKind.LIGHTNING),
                        accent = Color(0xFF38BDF8),
                        theme = theme,
                        onClick = { onActivateSpecialOrb(OrbKind.LIGHTNING) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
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
                            text = if (snapshot.isEndlessMode) {
                                "Vague ${snapshot.endlessWave} • Score ${snapshot.score}"
                            } else {
                                "Niveau ${snapshot.levelMeta.number} • Score ${snapshot.score}"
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
                title = { Text("Aide OrbStrike", color = theme.textPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickGuideLine(Icons.Rounded.SwapHoriz, "Visée, Annulation & Échange", "Glissez pour viser, ramenez vers le canon pour annuler le tir, ou touchez le canon pour échanger l'orbe.", theme.accentPrimary, theme)
                        QuickGuideLine(Icons.Rounded.AutoAwesome, "Orbe Arc-en-ciel & Cascades", "S'associe à toutes les couleurs adjacentes. Détachez les groupes du plafond pour un bonus cascade !", theme.accentSecondary, theme)
                        QuickGuideLine(Icons.Rounded.LocalFireDepartment, "Bombe Solaire 3×3", "Pulvérise une zone 3×3 et détruit les Orbes de Pierre en 1 coup (au lieu de 2 éclats adjacents).", theme.highlightGold, theme)
                        QuickGuideLine(Icons.Rounded.Bolt, "Éclair Horizontal & Titans", "Efface toute une rangée horizontale et inflige 2 dégâts directs aux Titans de Corail.", theme.positiveAccent, theme)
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

        // Wave Clear Popup (between Endless waves)
        if (snapshot.status == GameStatus.WAVE_CLEAR) {
            val summary = snapshot.waveClearSummary
            if (summary != null) {
                AlertDialog(
                    onDismissRequest = {},
                    containerColor = theme.surfaceElevated,
                    title = {
                        Text(
                            text = if (summary.wasBoss) {
                                "TITAN ${summary.bossName.uppercase()} VAINCU !"
                            } else {
                                "VAGUE ${summary.completedWave} TERMINÉE !"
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
                                Text(
                                    text = "Bonus de vague",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary
                                )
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
                                        text = "Récompense : ${summary.rewardText}",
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
                            Text("Vague ${summary.nextWave}", fontWeight = FontWeight.Bold)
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

        // Victory Overlay
        if (snapshot.status == GameStatus.VICTORY) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = theme.surfaceElevated,
                title = {
                    Text(
                        text = if (snapshot.levelMeta.isBoss) "TITAN VAINCU !" else "NIVEAU ${snapshot.levelMeta.number} RÉUSSI !",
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
                            text = "Orbes : ${snapshot.orbsPoppedRun} • Cascades : ${snapshot.cascadeDropsRun} • Max Combo : x${snapshot.maxComboRun}",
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

        // Game Over Overlay
        if (snapshot.status == GameStatus.GAME_OVER) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = theme.surfaceElevated,
                title = { Text("NUÉE DÉBORDANTE !", color = DangerRed, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Score final : ${snapshot.score}", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                        if (snapshot.isEndlessMode) {
                            Text("Vague atteinte : ${snapshot.endlessWave} • Record : ${snapshot.bestScore}", color = theme.textSecondary)
                        } else {
                            Text("Visez les points d'ancrage en haut pour déclencher des cascades !", color = theme.textSecondary)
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
                gameTitle = "OrbStrike",
                subtitle = "120 Niveaux & 12 Titans de Corail vaincus !",
                score = snapshot.score,
                earnedStars = snapshot.starsEarned.coerceIn(1, 3),
                statsLine = "Orbes éclatés : ${snapshot.orbsPoppedRun} • Cascades : ${snapshot.cascadeDropsRun}",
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
                        text = if (snapshot.isEndlessMode) {
                            "Votre partie Arcade Infini sera automatiquement sauvegardée pour être reprise plus tard."
                        } else {
                            "Revenir à la sélection des niveaux ?"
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
private fun ControlActionPill(
    icon: ImageVector,
    label: String,
    count: Int?,
    active: Boolean,
    enabled: Boolean,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        color = when {
            active -> accent.copy(alpha = 0.28f)
            enabled -> theme.surfaceElevated.copy(alpha = 0.85f)
            else -> theme.surfaceElevated.copy(alpha = 0.35f)
        },
        border = BorderStroke(
            width = if (active) 1.6.dp else 1.dp,
            color = when {
                active -> accent
                enabled -> accent.copy(alpha = 0.45f)
                else -> theme.cardBorder.copy(alpha = 0.4f)
            }
        )
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (enabled) accent else theme.textSecondary.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
                if (count != null) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (enabled) theme.textPrimary else theme.textSecondary.copy(alpha = 0.45f),
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (enabled) theme.textPrimary else theme.textSecondary.copy(alpha = 0.45f),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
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
