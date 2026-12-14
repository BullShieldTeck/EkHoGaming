package re.ekho.gaming.starvanguard.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.CampaignCompleteOverlay
import re.ekho.gaming.core.ui.components.SfxIcon
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.starvanguard.engine.GameRenderSnapshot
import re.ekho.gaming.starvanguard.engine.GameStatus
import re.ekho.gaming.starvanguard.ui.components.SpaceArenaCanvas
import kotlin.math.abs

@Composable
fun GameScreen(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    sharedAudio: HubSharedAudioState,
    backgroundBitmap: ImageBitmap?,
    onStepSimulation: (Float) -> Unit,
    onDragShip: (Float) -> Unit,
    @Suppress("UNUSED_PARAMETER")
    onSetShipTargetX: (Float) -> Unit,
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
    onPreviewSfxVolume: () -> Unit = {}
) {
    var showQuitConfirm by remember { mutableStateOf(false) }
    var showMechanicsGuide by remember { mutableStateOf(false) }
    var pulsePhase by remember { mutableFloatStateOf(0f) }
    var arenaWidthPx by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(snapshot.status) {
        var lastNs = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNs == 0L) 0.016f else ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = now
                pulsePhase += dt
                onStepSimulation(dt)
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
            // Top HUD bar (fixed height)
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
                            if (snapshot.combo >= 2) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = theme.highlightGold.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, theme.highlightGold)
                                ) {
                                    Text(
                                        text = "x${snapshot.combo}",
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
                        Icon(Icons.Rounded.Bolt, contentDescription = "Guide", tint = theme.highlightGold)
                    }
                    IconButton(onClick = onPause, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = theme.textPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Fixed-height 48.dp Objective / Boss Bar (zero layout shift!)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = theme.surfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (snapshot.boss != null) theme.highlightGold.copy(alpha = 0.7f) else theme.cardBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    val activeBoss = snapshot.boss
                    if (activeBoss != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BOSS : ${activeBoss.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.highlightGold,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${activeBoss.hp}/${activeBoss.maxHp} PV",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (activeBoss.hp.toFloat() / activeBoss.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = theme.highlightGold,
                            trackColor = theme.cardBorder
                        )
                    } else {
                        val remaining = snapshot.enemies.size
                        val total = snapshot.initialEnemyCount.coerceAtLeast(1)
                        val clearedRatio = ((total - remaining).toFloat() / total).coerceIn(0f, 1f)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = snapshot.levelMeta.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Drones : $remaining",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.accentSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { clearedRatio },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = theme.accentPrimary,
                            trackColor = theme.cardBorder
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Strictly fixed Arena container (weight(1f)) — all dynamic alerts float inside this Box!
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = theme.bgTop,
                border = BorderStroke(1.2.dp, theme.accentPrimary.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { size -> arenaWidthPx = size.width.toFloat().coerceAtLeast(1f) }
                        .pointerInput(snapshot.status) {
                            if (snapshot.status != GameStatus.PLAYING) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var prevX = down.position.x
                                // 100 % relative sliding: unlock gameplay on down without teleporting the ship
                                onDragShip(0f)

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) break
                                    val dx = change.position.x - prevX
                                    if (abs(dx) > 0.5f) {
                                        onDragShip(dx / arenaWidthPx)
                                        prevX = change.position.x
                                        change.consume()
                                    }
                                }
                            }
                        }
                ) {
                    SpaceArenaCanvas(
                        snapshot = snapshot,
                        theme = theme,
                        backgroundBitmap = backgroundBitmap,
                        pulsePhase = pulsePhase,
                        screenShakeEnabled = sharedAudio.screenShakeEnabled
                    )

                    // Floating bonus/malus banner (never shifts layout)
                    snapshot.statusBanner?.let { banner ->
                        val bannerColor = if (snapshot.statusBannerIsMalus) DangerRed else theme.positiveAccent
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp),
                            shape = RoundedCornerShape(50),
                            color = theme.surfaceElevated.copy(alpha = 0.92f),
                            border = BorderStroke(1.2.dp, bannerColor)
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (snapshot.statusBannerIsMalus) theme.malusTextColor else bannerColor,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Floating waitingForFirstInput prompt
                    if (snapshot.status == GameStatus.PLAYING && snapshot.waitingForFirstInput) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = theme.surfaceElevated.copy(alpha = 0.92f),
                            border = BorderStroke(1.4.dp, theme.accentPrimary.copy(alpha = 0.85f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RocketLaunch,
                                    contentDescription = null,
                                    tint = theme.accentPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "Glissez pour lancer l'assaut",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (snapshot.isEndlessMode && snapshot.levelMeta.waveRuleText.isNotBlank()) {
                                        snapshot.levelMeta.waveRuleText
                                    } else {
                                        "Tir automatique actif dès le premier geste"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Fixed-height 38.dp bottom telemetry strip (Lives, Shields, Active effects)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                shape = RoundedCornerShape(12.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (i in 1..snapshot.maxLives) {
                            Icon(
                                imageVector = if (i <= snapshot.lives) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = if (i <= snapshot.lives) DangerRed else theme.textSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (snapshot.shieldCharges > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = theme.shieldColor,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "×${snapshot.shieldCharges}",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.shieldColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (snapshot.activeEffects.isEmpty()) {
                            Text(
                                text = "Glissez sur le pavé en bas",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            snapshot.activeEffects.take(3).forEach { eff ->
                                val col = if (eff.kind.isMalus) DangerRed else theme.accentSecondary
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = col.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, col.copy(alpha = 0.75f))
                                ) {
                                    Text(
                                        text = "${eff.kind.shortLabel} ${eff.remainingSec.toInt() + 1}s",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (eff.kind.isMalus) theme.malusTextColor else col,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Dedicated fixed-height 88.dp piloting trackpad (100 % relative drag, avoids thumb occlusion)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp)
                    .pointerInput(snapshot.status) {
                        if (snapshot.status != GameStatus.PLAYING) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val padWidthPx = size.width.toFloat().coerceAtLeast(1f)
                            var prevX = down.position.x
                            onDragShip(0f)

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) break
                                val dx = change.position.x - prevX
                                if (abs(dx) > 0.5f) {
                                    onDragShip(dx / padWidthPx)
                                    prevX = change.position.x
                                    change.consume()
                                }
                            }
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                color = theme.surfaceCard.copy(alpha = 0.82f),
                border = BorderStroke(1.2.dp, theme.accentPrimary.copy(alpha = 0.45f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val shipFraction = snapshot.playerX.coerceIn(0.06f, 0.94f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val railY = size.height * 0.58f
                        val padX = size.width * 0.06f
                        val railW = size.width - padX * 2f
                        drawRoundRect(
                            color = theme.accentPrimary.copy(alpha = 0.18f),
                            topLeft = Offset(padX, railY - 3f),
                            size = Size(railW, 6f),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                        val knobCx = padX + railW * ((shipFraction - 0.06f) / 0.88f).coerceIn(0f, 1f)
                        drawCircle(
                            color = theme.accentPrimary.copy(alpha = 0.28f),
                            radius = 20f,
                            center = Offset(knobCx, railY)
                        )
                        drawRoundRect(
                            color = theme.accentPrimary,
                            topLeft = Offset(knobCx - 22f, railY - 7f),
                            size = Size(44f, 14f),
                            cornerRadius = CornerRadius(7f, 7f)
                        )
                    }
                    Text(
                        text = "◀  GLISSEZ ICI POUR PILOTER  ▶",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                        color = theme.accentPrimary.copy(alpha = 0.88f),
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                    )
                }
            }
        }

        // Unified PAUSE Overlay Dialog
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

        // Quick Mechanics Guide Dialog (Bolt)
        if (showMechanicsGuide) {
            AlertDialog(
                onDismissRequest = {
                    showMechanicsGuide = false
                    onResume()
                },
                containerColor = theme.surfaceElevated,
                title = { Text("Aide StarVanguard", color = theme.textPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickGuideLine(Icons.Rounded.RocketLaunch, "Pilotage fluide", "Glissez sur toute l'arène ; le tir automatique démarre au premier geste.", theme.accentPrimary, theme)
                        QuickGuideLine(Icons.Rounded.Bolt, "Tir Triple & Laser Plasma", "Capsules cyan/violet : augmentent vos canons ou percent les drones blindés.", theme.accentSecondary, theme)
                        QuickGuideLine(Icons.Rounded.Shield, "Bouclier & Drone Allié", "Absorbe un tir ennemi ou déploie un drone ailier qui tire à vos côtés.", theme.positiveAccent, theme)
                        QuickGuideLine(Icons.Rounded.Warning, "Malus Rouges", "Évitez les capsules rouges : Surchauffe (tir lent) et Ralentissement.", DangerRed, theme)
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

        // Endless Wave Clear Popup
        if (snapshot.status == GameStatus.WAVE_CLEAR) {
            val summary = snapshot.waveClearSummary
            if (summary != null) {
                AlertDialog(
                    onDismissRequest = {},
                    containerColor = theme.surfaceElevated,
                    title = {
                        Text(
                            text = if (summary.wasBoss) {
                                "${summary.bossName.uppercase()} DÉTRUIT !"
                            } else {
                                "VAGUE ${summary.completedWave} REPOUSSÉE !"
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
                                Text("Bonus de vague", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                                Text("+${summary.bonusScore} pts", style = MaterialTheme.typography.titleMedium, color = theme.highlightGold, fontWeight = FontWeight.ExtraBold)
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
                            colors = ButtonDefaults.buttonColors(containerColor = theme.accentPrimary, contentColor = theme.onAccentPrimary)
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
                        text = if (snapshot.levelMeta.isBoss) "VAISSEAU-MÈRE DÉTRUIT !" else "SECTEUR ${snapshot.levelMeta.number} LIBÉRÉ !",
                        color = theme.highlightGold,
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                text = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                        Text("Drones détruits : ${snapshot.enemiesDestroyedRun} • Max Combo : x${snapshot.maxComboRun}", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onNextLevel,
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accentPrimary, contentColor = theme.onAccentPrimary)
                    ) { Text(if (snapshot.levelMeta.number < 120) "Secteur suivant" else "Clôturer", fontWeight = FontWeight.Bold) }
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
                title = { Text("CHASSEUR DÉTRUIT !", color = DangerRed, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Score final : ${snapshot.score}", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                        if (snapshot.isEndlessMode) {
                            Text("Vague atteinte : ${snapshot.endlessWave} • Record : ${snapshot.bestScore}", color = theme.textSecondary)
                        } else {
                            Text("Relancez le secteur pour protéger la station EkHo !", color = theme.textSecondary)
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

        // Campaign Complete Overlay
        if (snapshot.status == GameStatus.CAMPAIGN_COMPLETE) {
            CampaignCompleteOverlay(
                gameTitle = "StarVanguard",
                subtitle = "120 Secteurs & 12 Vaisseaux-Mères vaincus !",
                score = snapshot.score,
                earnedStars = snapshot.starsEarned.coerceIn(1, 3),
                statsLine = "Drones détruits : ${snapshot.enemiesDestroyedRun} • Max Combo : x${snapshot.maxComboRun}",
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
                title = { Text("Quitter la mission ?", color = theme.textPrimary) },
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
private fun QuickGuideLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
