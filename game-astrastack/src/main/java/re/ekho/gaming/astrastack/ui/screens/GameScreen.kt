package re.ekho.gaming.astrastack.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.astrastack.R
import re.ekho.gaming.core.R as CoreR
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.data.ControlMode
import re.ekho.gaming.core.hub.HubSharedAudioState
import re.ekho.gaming.astrastack.data.AstraStackProgress
import re.ekho.gaming.astrastack.engine.GameRenderSnapshot
import re.ekho.gaming.astrastack.engine.GameStatus
import re.ekho.gaming.astrastack.engine.PowerUpType
import re.ekho.gaming.core.ui.components.AnimatedThemeBackground
import re.ekho.gaming.core.ui.components.CampaignCompleteOverlay
import re.ekho.gaming.astrastack.ui.components.MiniTetrominoCanvas
import re.ekho.gaming.astrastack.ui.components.PowerUpBadge
import re.ekho.gaming.core.ui.components.SfxIcon
import re.ekho.gaming.astrastack.ui.components.TetrisMatrixCanvas
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme

@Composable
fun GameScreen(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    progress: AstraStackProgress,
    sharedAudio: HubSharedAudioState = HubSharedAudioState(),
    backgroundBitmap: ImageBitmap? = null,
    isTiltAvailable: Boolean = true,
    onStepSimulation: (Float) -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onRotateCW: () -> Unit,
    onSoftDropStep: () -> Unit,
    onHardDrop: () -> Unit,
    onHoldPiece: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onQuitToMenu: () -> Unit,
    onPlayEndless: () -> Unit = {},
    onReturnHome: () -> Unit = onQuitToMenu,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onSetControlMode: (ControlMode) -> Unit,
    onSetTouchSensitivity: (Float) -> Unit,
    onSetTiltSensitivity: (Float) -> Unit,
    musicState: MusicPlaybackState = MusicPlaybackState(),
    onToggleMusic: () -> Unit = {},
    onPreviousMusic: () -> Unit = {},
    onNextMusic: () -> Unit = {},
    onSetMusicVolume: (Float) -> Unit = {},
    onSetSoundVolume: (Float) -> Unit = {},
    onPreviewSfxVolume: () -> Unit = {}
) {
    var showBonusGuide by remember { mutableStateOf(false) }
    var showQuitConfirm by remember { mutableStateOf(false) }

    val handleBackRequest: () -> Unit = {
        when {
            showQuitConfirm -> showQuitConfirm = false
            showBonusGuide -> {
                showBonusGuide = false
                onResume()
            }
            snapshot.status == GameStatus.CAMPAIGN_COMPLETE -> {
                onReturnHome()
            }
            snapshot.status == GameStatus.VICTORY ||
                snapshot.status == GameStatus.GAME_OVER -> {
                onQuitToMenu()
            }
            else -> {
                onPause()
                showQuitConfirm = true
            }
        }
    }

    BackHandler(onBack = handleBackRequest)

    LaunchedEffect(snapshot.status) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = (frameNanos - lastNanos) / 1_000_000_000f
                    onStepSimulation(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    val bgTransition = rememberInfiniteTransition(label = "arena_bg")
    val bgPhase by bgTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arena_bg_phase"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedThemeBackground(theme = theme)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(top = 6.dp, bottom = 6.dp)
        ) {
            GameHudBar(
                snapshot = snapshot,
                theme = theme,
                soundEnabled = sharedAudio.soundEnabled,
                musicEnabled = sharedAudio.musicEnabled,
                hapticsEnabled = sharedAudio.hapticsEnabled,
                onBackClick = handleBackRequest,
                onToggleSound = onToggleSound,
                onToggleMusic = onToggleMusic,
                onToggleHaptics = onToggleHaptics,
                onOpenBonusGuide = {
                    onPause()
                    showBonusGuide = true
                },
                onPause = onPause
            )

            // Fixed-height status & boss strip (never shifts matrix height)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 24.dp)
                    .padding(horizontal = 10.dp)
            ) {
                ActiveEffectsAndBossStrip(snapshot = snapshot, theme = theme)
            }

            // Center Playfield Row: [Hold + Stats] | [10x20 Matrix] | [Next 3]
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                var dragAccumX by remember { mutableFloatStateOf(0f) }
                var dragAccumY by remember { mutableFloatStateOf(0f) }
                var hardDroppedDuringDrag by remember { mutableStateOf(false) }

                val touchStepPx = (78f / progress.touchSensitivity).coerceIn(36f, 130f)

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Side Column: HOLD + Objective/Shields
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        SidePieceSlot(
                            title = "RÉSERVE",
                            type = snapshot.holdPiece,
                            theme = theme,
                            dimmed = snapshot.holdUsedThisTurn,
                            onClick = onHoldPiece,
                            modifier = Modifier.testTag("hud_hold_slot")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.surfaceCard,
                            border = BorderStroke(1.dp, theme.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (snapshot.bossMaxHp > 0) "DÉGÂTS" else "LIGNES",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                                    color = theme.textSecondary
                                )
                                Text(
                                    text = if (snapshot.bossMaxHp > 0) {
                                        "${snapshot.linesCleared}"
                                    } else {
                                        "${snapshot.linesCleared}/${snapshot.targetLines}"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                    color = theme.accentPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Central 10x20 Tetris Matrix (fixed aspect 1:2)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(0.5f, matchHeightConstraintsFirst = true)
                                .pointerInput(Unit) {
                                    detectTapGestures(onTap = { onRotateCW() })
                                }
                                .pointerInput(touchStepPx) {
                                    detectDragGestures(
                                        onDragStart = {
                                            dragAccumX = 0f
                                            dragAccumY = 0f
                                            hardDroppedDuringDrag = false
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (hardDroppedDuringDrag) return@detectDragGestures
                                            dragAccumX += dragAmount.x
                                            dragAccumY += dragAmount.y

                                            while (dragAccumX >= touchStepPx) {
                                                onMoveRight()
                                                dragAccumX -= touchStepPx
                                            }
                                            while (dragAccumX <= -touchStepPx) {
                                                onMoveLeft()
                                                dragAccumX += touchStepPx
                                            }
                                            if (dragAccumY >= touchStepPx * 2.4f) {
                                                onHardDrop()
                                                hardDroppedDuringDrag = true
                                            } else if (dragAccumY >= touchStepPx * 0.8f) {
                                                onSoftDropStep()
                                                dragAccumY -= touchStepPx * 0.8f
                                            }
                                        }
                                    )
                                }
                        ) {
                            TetrisMatrixCanvas(
                                snapshot = snapshot,
                                theme = theme,
                                screenShakeEnabled = sharedAudio.screenShakeEnabled,
                                bgPhase = bgPhase,
                                backgroundBitmap = backgroundBitmap
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // Right Side Column: NEXT 3 pieces
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Top
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = theme.surfaceCard,
                            border = BorderStroke(1.dp, theme.cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "SUIVANTS",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                                    color = theme.accentSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                val nextList = snapshot.nextQueue
                                for (i in 0 until 3) {
                                    MiniTetrominoCanvas(
                                        type = nextList.getOrNull(i),
                                        theme = theme,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                            .padding(vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Ergonomic Bottom Arcade Controls (works seamlessly alongside touch gestures & tilt)
            ArcadeControlsBar(
                theme = theme,
                holdDisabled = snapshot.holdUsedThisTurn,
                isTiltActive = progress.controlMode == ControlMode.TILT && isTiltAvailable,
                onMoveLeft = onMoveLeft,
                onMoveRight = onMoveRight,
                onRotate = onRotateCW,
                onSoftDrop = onSoftDropStep,
                onHardDrop = onHardDrop,
                onHold = onHoldPiece
            )
        }

        // Bonus Guide Modal
        if (showBonusGuide) {
            BonusGuideModal(
                theme = theme,
                onClose = {
                    showBonusGuide = false
                    onResume()
                }
            )
        } else if (snapshot.status == GameStatus.PAUSED && !showQuitConfirm) {
            GameOverlayModal(
                title = stringResource(CoreR.string.title_paused),
                subtitle = snapshot.levelMeta?.name ?: "Arcade Infini",
                theme = theme
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Live Control Mode + Sensitivity Controls right inside Pause menu
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = theme.surfaceCard,
                        border = BorderStroke(1.dp, theme.cardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "MODE DE CONTRÔLE",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.accentPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val touchSelected = progress.controlMode == ControlMode.TOUCH
                                OutlinedButton(
                                    onClick = { onSetControlMode(ControlMode.TOUCH) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("pause_control_touch"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    border = BorderStroke(
                                        width = if (touchSelected) 1.6.dp else 1.dp,
                                        color = if (touchSelected) theme.accentPrimary else theme.cardBorder
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (touchSelected) theme.accentPrimary.copy(alpha = 0.2f) else Color.Transparent,
                                        contentColor = theme.textPrimary
                                    )
                                ) {
                                    Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Tactile",
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                val tiltSelected = progress.controlMode == ControlMode.TILT && isTiltAvailable
                                OutlinedButton(
                                    onClick = { if (isTiltAvailable) onSetControlMode(ControlMode.TILT) },
                                    enabled = isTiltAvailable,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .testTag("pause_control_tilt"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    border = BorderStroke(
                                        width = if (tiltSelected) 1.6.dp else 1.dp,
                                        color = if (tiltSelected) theme.accentSecondary else theme.cardBorder
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (tiltSelected) theme.accentSecondary.copy(alpha = 0.2f) else Color.Transparent,
                                        contentColor = theme.textPrimary
                                    )
                                ) {
                                    Icon(Icons.Rounded.ScreenRotation, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isTiltAvailable) "Inclinaison" else "Absent",
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (progress.controlMode == ControlMode.TILT && isTiltAvailable) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Sensibilité inclinaison", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                    Text(
                                        "${(progress.tiltSensitivity * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = theme.accentSecondary
                                    )
                                }
                                Slider(
                                    value = progress.tiltSensitivity,
                                    onValueChange = onSetTiltSensitivity,
                                    valueRange = 0.6f..1.8f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = theme.accentSecondary,
                                        activeTrackColor = theme.accentSecondary
                                    )
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Sensibilité glissement", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                    Text(
                                        "${(progress.touchSensitivity * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = theme.accentPrimary
                                    )
                                }
                                Slider(
                                    value = progress.touchSensitivity,
                                    onValueChange = onSetTouchSensitivity,
                                    valueRange = 0.6f..1.8f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = theme.accentPrimary,
                                        activeTrackColor = theme.accentPrimary
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Audio & Music Controls inside Pause Menu
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = theme.surfaceCard,
                        border = BorderStroke(1.dp, theme.cardBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "AUDIO & MUSIQUE",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = theme.accentSecondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (sharedAudio.musicEnabled) {
                                            musicState.currentTrackTitle.ifBlank { "Open Lo-Fi" }
                                        } else {
                                            "Musique coupée"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = theme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = onPreviousMusic,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("pause_music_prev")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Piste précédente",
                                        tint = theme.textPrimary
                                    )
                                }
                                IconButton(
                                    onClick = onToggleMusic,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("pause_music_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                        contentDescription = "Activer ou couper la musique",
                                        tint = if (sharedAudio.musicEnabled) theme.accentSecondary else theme.textSecondary
                                    )
                                }
                                IconButton(
                                    onClick = onNextMusic,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("pause_music_next")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Piste suivante",
                                        tint = theme.textPrimary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Volume musique", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                Text(
                                    "${(sharedAudio.musicVolume * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.accentSecondary
                                )
                            }
                            Slider(
                                value = sharedAudio.musicVolume,
                                onValueChange = onSetMusicVolume,
                                valueRange = 0f..1f,
                                enabled = sharedAudio.musicEnabled,
                                modifier = Modifier.testTag("pause_music_volume"),
                                colors = SliderDefaults.colors(
                                    thumbColor = theme.accentSecondary,
                                    activeTrackColor = theme.accentSecondary
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Volume bruitages", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        "${(sharedAudio.soundVolume * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = theme.accentPrimary
                                    )
                                    IconButton(
                                        onClick = onToggleSound,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .testTag("pause_sound_toggle")
                                    ) {
                                        SfxIcon(
                                            enabled = sharedAudio.soundEnabled,
                                            tint = if (sharedAudio.soundEnabled) theme.accentPrimary else theme.textSecondary,
                                            contentDescription = "Activer ou couper les bruitages",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Slider(
                                value = sharedAudio.soundVolume,
                                onValueChange = onSetSoundVolume,
                                onValueChangeFinished = onPreviewSfxVolume,
                                valueRange = 0f..1f,
                                enabled = sharedAudio.soundEnabled,
                                modifier = Modifier.testTag("pause_sound_volume"),
                                colors = SliderDefaults.colors(
                                    thumbColor = theme.accentPrimary,
                                    activeTrackColor = theme.accentPrimary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onResume,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("resume_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accentPrimary,
                            contentColor = theme.onAccentPrimary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(CoreR.string.action_resume), style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showBonusGuide = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pause_bonus_guide_button"),
                        border = BorderStroke(1.dp, theme.accentPrimary.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = theme.accentPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Aperçu des bonus", color = theme.textPrimary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onRestart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("restart_button"),
                        border = BorderStroke(1.dp, theme.cardBorder),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = theme.textPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(CoreR.string.action_restart), color = theme.textPrimary)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { showQuitConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("quit_menu_button"),
                        border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Quitter la partie", color = theme.textPrimary)
                    }
                }
            }
        } else {
            when (snapshot.status) {
                GameStatus.CAMPAIGN_COMPLETE -> {
                    CampaignCompleteOverlay(
                        gameTitle = "ASTRASTACK",
                        subtitle = snapshot.levelMeta?.name ?: "",
                        score = snapshot.score,
                        earnedStars = snapshot.earnedStars,
                        statsLine = "${snapshot.linesCleared} lignes • Combo Max x${snapshot.maxCombo.coerceAtLeast(1)}",
                        theme = theme,
                        onPlayEndless = onPlayEndless,
                        onReturnHome = onReturnHome
                    )
                }

                GameStatus.VICTORY -> {
                    GameOverlayModal(
                        title = stringResource(R.string.astra_title_victory),
                        subtitle = snapshot.levelMeta?.name ?: "",
                        theme = theme
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (i in 1..3) {
                                Icon(
                                    imageVector = if (i <= snapshot.earnedStars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = null,
                                    tint = if (i <= snapshot.earnedStars) theme.highlightGold else theme.textSecondary.copy(alpha = 0.35f),
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "SCORE : ${snapshot.score}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = theme.accentPrimary
                        )
                        Text(
                            text = "${snapshot.linesCleared} lignes • Combo Max x${snapshot.maxCombo.coerceAtLeast(1)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textSecondary
                        )
                        val meta = snapshot.levelMeta
                        if (snapshot.earnedStars >= 3) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Objectif 3★ réussi !",
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.positiveAccent,
                                textAlign = TextAlign.Center
                            )
                        } else if (meta != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Pour 3★ : atteignez ${re.ekho.gaming.astrastack.engine.GameEngine.threeStarScoreTarget(meta)} pts ou un Combo x4",
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.highlightGold,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onNextLevel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("next_level_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.accentPrimary,
                                contentColor = theme.onAccentPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(CoreR.string.action_next_level), style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(CoreR.string.action_restart), color = theme.textPrimary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onQuitToMenu,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(CoreR.string.action_quit_menu), color = theme.textPrimary)
                        }
                    }
                }

                GameStatus.GAME_OVER -> {
                    GameOverlayModal(
                        title = stringResource(R.string.astra_title_gameover),
                        subtitle = if (snapshot.isEndlessMode) "Vague atteinte : ${snapshot.endlessWave}" else snapshot.levelMeta?.name ?: "",
                        theme = theme
                    ) {
                        Text(
                            text = "SCORE : ${snapshot.score}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = theme.accentSecondary
                        )
                        Text(
                            text = "Record : ${snapshot.bestScore}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textSecondary
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onRestart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("gameover_restart_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.accentPrimary,
                                contentColor = theme.onAccentPrimary
                            ),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(CoreR.string.action_restart), style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onQuitToMenu,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(stringResource(CoreR.string.action_quit_menu), color = theme.textPrimary)
                        }
                    }
                }

                else -> Unit
            }
        }

        if (showQuitConfirm) {
            AlertDialog(
                onDismissRequest = { showQuitConfirm = false },
                containerColor = theme.surfaceElevated,
                title = { Text("Quitter la partie ?", color = theme.textPrimary) },
                text = {
                    Text(
                        "Votre partie en cours sera interrompue.",
                        color = theme.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showQuitConfirm = false
                        onQuitToMenu()
                    }) {
                        Text("Quitter", color = DangerRed)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showQuitConfirm = false }) {
                        Text("Continuer", color = theme.accentPrimary)
                    }
                }
            )
        }
    }
}

@Composable
private fun SidePieceSlot(
    title: String,
    type: re.ekho.gaming.astrastack.engine.TetrominoType?,
    theme: GameTheme,
    dimmed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = theme.surfaceCard,
        border = BorderStroke(1.dp, if (dimmed) theme.cardBorder else theme.accentPrimary.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                color = theme.accentPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            MiniTetrominoCanvas(
                type = type,
                theme = theme,
                dimmed = dimmed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            )
        }
    }
}

@Composable
private fun ArcadeControlsBar(
    theme: GameTheme,
    holdDisabled: Boolean,
    isTiltActive: Boolean,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onRotate: () -> Unit,
    onSoftDrop: () -> Unit,
    onHardDrop: () -> Unit,
    onHold: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        shape = RoundedCornerShape(18.dp),
        color = theme.surfaceCard.copy(alpha = 0.85f),
        border = BorderStroke(
            1.dp,
            if (isTiltActive) theme.accentSecondary.copy(alpha = 0.45f) else theme.cardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArcadeKeyButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDesc = "Gauche",
                accent = theme.accentPrimary,
                theme = theme,
                onClick = onMoveLeft,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_move_left")
            )
            ArcadeKeyButton(
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDesc = "Droite",
                accent = theme.accentPrimary,
                theme = theme,
                onClick = onMoveRight,
                modifier = Modifier
                    .weight(1f)
                    .testTag("btn_move_right")
            )
            ArcadeKeyButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDesc = "Descente douce",
                accent = theme.textPrimary,
                theme = theme,
                onClick = onSoftDrop,
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("btn_soft_drop")
            )
            ArcadeKeyButton(
                icon = Icons.Rounded.KeyboardDoubleArrowDown,
                contentDesc = "Chute directe",
                accent = theme.accentSecondary,
                theme = theme,
                filled = true,
                onClick = onHardDrop,
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("btn_hard_drop")
            )
            ArcadeKeyButton(
                icon = Icons.AutoMirrored.Rounded.RotateRight,
                contentDesc = "Pivoter",
                accent = theme.accentPrimary,
                theme = theme,
                filled = true,
                onClick = onRotate,
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("btn_rotate")
            )
            ArcadeKeyButton(
                icon = Icons.Rounded.SwapHoriz,
                contentDesc = "Réserve",
                accent = if (holdDisabled) theme.textSecondary else theme.highlightGold,
                theme = theme,
                onClick = onHold,
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("btn_hold")
            )
        }
    }
}

@Composable
private fun ArcadeKeyButton(
    icon: ImageVector,
    contentDesc: String,
    accent: Color,
    theme: GameTheme,
    filled: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (filled) accent.copy(alpha = 0.22f) else theme.surfaceElevated,
        border = BorderStroke(if (filled) 1.5.dp else 1.dp, accent.copy(alpha = if (filled) 0.85f else 0.35f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun GameHudBar(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    hapticsEnabled: Boolean,
    onBackClick: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleMusic: () -> Unit,
    onToggleHaptics: () -> Unit,
    onOpenBonusGuide: () -> Unit,
    onPause: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = theme.surfaceCard,
        border = BorderStroke(1.dp, theme.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("hud_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Retour",
                        tint = theme.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = if (snapshot.isEndlessMode) "VAGUE ${snapshot.endlessWave}" else "NIV. ${snapshot.levelMeta?.number ?: 1}",
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                        color = theme.accentPrimary
                    )
                    Text(
                        text = "${snapshot.score}",
                        style = MaterialTheme.typography.titleLarge,
                        color = theme.textPrimary
                    )
                }
            }

            // Combo & Shield charges indicator
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.height(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (snapshot.combo >= 2) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = theme.accentSecondary.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, theme.accentSecondary)
                        ) {
                            Text(
                                text = "x${snapshot.combo} COMBO",
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                color = theme.accentSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "BOUCLIERS",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 9.sp),
                            color = theme.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    val charges = snapshot.timers.shieldCharges
                    if (charges == 0) {
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                            color = theme.textSecondary.copy(alpha = 0.5f)
                        )
                    } else {
                        for (i in 1..charges) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Bouclier",
                                tint = theme.shieldColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenBonusGuide,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("hud_bonus_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "Aperçu des bonus",
                        tint = theme.highlightGold,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onToggleMusic,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("hud_music_toggle")
                ) {
                    Icon(
                        imageVector = if (musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = "Musique",
                        tint = if (musicEnabled) theme.accentSecondary else theme.textSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("hud_sound_toggle")
                ) {
                    SfxIcon(
                        enabled = soundEnabled,
                        tint = if (soundEnabled) theme.accentPrimary else theme.textSecondary.copy(alpha = 0.55f),
                        contentDescription = "Bruitages",
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onToggleHaptics,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("hud_haptics_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = "Vibrations",
                        tint = if (hapticsEnabled) theme.accentPrimary else theme.textSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("hud_pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = "Pause",
                        tint = theme.textPrimary,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveEffectsAndBossStrip(
    snapshot: GameRenderSnapshot,
    theme: GameTheme
) {
    val t = snapshot.timers
    val pills = buildList {
        if (t.scoreDoubleRemaining > 0f) add(PowerUpType.SCORE_DOUBLE to "${t.scoreDoubleRemaining.toInt()}s")
        if (t.slowRemaining > 0f) add(PowerUpType.TIME_SLOW to "${t.slowRemaining.toInt()}s")
        if (t.ghostLockRemaining > 0f) add(PowerUpType.GHOST_LOCK to "${t.ghostLockRemaining.toInt()}s")
        if (t.gravitySurgeRemaining > 0f) add(PowerUpType.GRAVITY_SURGE to "${t.gravitySurgeRemaining.toInt()}s")
        if (t.blindFogRemaining > 0f) add(PowerUpType.BLIND_FOG to "${t.blindFogRemaining.toInt()}s")
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (snapshot.bossMaxHp > 0 && snapshot.bossHp > 0) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = snapshot.levelMeta?.bossName?.ifBlank { "Gardien" } ?: "Gardien",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.accentSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${snapshot.bossHp} / ${snapshot.bossMaxHp} PV",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { (snapshot.bossHp.toFloat() / snapshot.bossMaxHp.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = theme.accentSecondary,
                    trackColor = theme.cardBorder
                )
            }
        } else if (pills.isEmpty()) {
            Text(
                text = snapshot.chapterLore?.let { "Secteur ${it.chapter} • ${it.title}" } ?: "",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                color = theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (pills.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            ) {
                pills.take(4).forEach { (type, timerText) ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (theme.isLight) theme.surfaceElevated else type.badgeColor.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, type.badgeColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PowerUpBadge(type = type, size = 16.dp)
                            Text(
                                text = timerText,
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                color = theme.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BonusGuideModal(
    theme: GameTheme,
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .testTag("bonus_guide_modal"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(18.dp)
                .widthIn(max = 420.dp)
                .heightIn(max = 620.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = theme.surfaceElevated,
            border = BorderStroke(1.5.dp, theme.accentPrimary.copy(alpha = 0.7f))
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "GUIDE DES CRISTAUX BONUS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = theme.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Effacez une ligne contenant ★ pour activer un effet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.accentPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PowerUpType.entries.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PowerUpBadge(type = p, size = 34.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (p.isMalus) "${p.label} (Malus)" else p.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (p.isMalus) theme.malusTextColor else theme.textPrimary
                                )
                                Text(
                                    text = p.description,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onClose,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("bonus_guide_resume_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.accentPrimary,
                        contentColor = theme.onAccentPrimary
                    )
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reprendre la partie", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
private fun GameOverlayModal(
    title: String,
    subtitle: String,
    theme: GameTheme,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 380.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = theme.surfaceElevated,
            border = BorderStroke(1.5.dp, theme.accentPrimary.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = theme.textPrimary,
                    textAlign = TextAlign.Center
                )
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.accentPrimary,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                content()
            }
        }
    }
}
