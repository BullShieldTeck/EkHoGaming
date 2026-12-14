package re.ekho.gaming.gridduel.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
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
import re.ekho.gaming.gridduel.engine.CellOwner
import re.ekho.gaming.gridduel.engine.GameRenderSnapshot
import re.ekho.gaming.gridduel.engine.GameStatus
import re.ekho.gaming.gridduel.ui.components.BoardArenaCanvas
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun GameScreen(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    sharedAudio: HubSharedAudioState,
    backgroundBitmap: ImageBitmap?,
    onStepVisuals: (Float) -> Unit,
    onPlayMove: (col: Int, row: Int) -> Boolean,
    onUseHint: () -> Boolean,
    onSetLocal2PGridSize: (Int) -> Unit,
    onRestartLocal2PRound: () -> Unit,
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
            snapshot.isLocal2PMode -> onQuitToMenu()
            else -> {
                onPause()
                showQuitConfirm = true
            }
        }
    }

    BackHandler(onBack = handleBackRequest)

    val shakeX = if (sharedAudio.screenShakeEnabled && snapshot.shakeIntensity > 0f) {
        (sin(pulsePhase * 48f) * snapshot.shakeIntensity * 10f).roundToInt()
    } else 0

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
            // Unified Top HUD Bar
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
                                snapshot.isLocal2PMode -> "DUEL 2 JOUEURS • MANCHE ${snapshot.local2P.roundNumber}"
                                snapshot.isEndlessMode -> "VAGUE ${snapshot.endlessWave}"
                                else -> "NIVEAU ${snapshot.levelMeta.number}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.accentPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (snapshot.isLocal2PMode) {
                                    "Grille ${snapshot.gridSize}×${snapshot.gridSize}"
                                } else {
                                    "${snapshot.score}"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (snapshot.isEndlessMode && snapshot.endlessStreak >= 2) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = theme.highlightGold.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, theme.highlightGold)
                                ) {
                                    Text(
                                        text = "${snapshot.endlessStreak} série",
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

            // Fixed-height Objective / Boss / 2P Bar (48.dp constant -> zero layout shift!)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = theme.surfaceCard,
                border = BorderStroke(
                    1.dp,
                    if (snapshot.levelMeta.isBoss) theme.highlightGold.copy(alpha = 0.65f) else theme.cardBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    when {
                        snapshot.isLocal2PMode -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "J1 (X) : ${snapshot.local2P.p1Wins}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.accentPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Nuls : ${snapshot.local2P.draws}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textSecondary
                                )
                                Text(
                                    text = "J2 (O) : ${snapshot.local2P.p2Wins}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.accentSecondary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (snapshot.local2P.roundFinished) {
                                    snapshot.local2P.resultLabel
                                } else if (snapshot.currentTurn == CellOwner.PLAYER_X) {
                                    "Au tour de Joueur 1 (X) • ${snapshot.winLength} alignés"
                                } else {
                                    "Au tour de Joueur 2 (O) • ${snapshot.winLength} alignés"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        snapshot.levelMeta.isBoss && snapshot.bossMaxHp > 0 -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = "BOSS : ${snapshot.levelMeta.bossName} (${snapshot.playerBossRounds}-${snapshot.bossRoundsWon})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.highlightGold,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 6.dp)
                                )
                                Text("${snapshot.bossHp} / ${snapshot.bossMaxHp} PV", style = MaterialTheme.typography.labelSmall, color = theme.textPrimary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { (snapshot.bossHp.toFloat() / snapshot.bossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                color = DangerRed,
                                trackColor = theme.bgTop
                            )
                        }

                        snapshot.isEndlessMode -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = snapshot.levelMeta.waveArchetype.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.accentSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${snapshot.gridSize}×${snapshot.gridSize} (${snapshot.winLength} alignés) • Record ${snapshot.bestScore}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.textPrimary,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = snapshot.levelMeta.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        else -> {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    text = snapshot.levelMeta.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.accentSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${snapshot.gridSize}×${snapshot.gridSize} • ${snapshot.winLength} alignés • IA ${snapshot.levelMeta.aiTier.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.textPrimary,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = snapshot.levelMeta.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Fixed-size Square Game Board (all transient banners float INSIDE this Box, never shifting layout!)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val squareModifier = Modifier
                    .fillMaxWidth(0.96f)
                    .aspectRatio(1f)
                    .offset { IntOffset(shakeX, 0) }
                    .testTag("gridduel_board")
                    .pointerInput(snapshot.gridSize, snapshot.status, snapshot.aiThinking, snapshot.local2P.roundFinished) {
                        detectTapGestures { offset ->
                            if (snapshot.status != GameStatus.PLAYING) return@detectTapGestures
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val outerPad = w * 0.05f
                            val gap = w * 0.025f
                            val innerSize = w - outerPad * 2f
                            val cellSize = (innerSize - gap * (snapshot.gridSize - 1)) / snapshot.gridSize
                            val step = cellSize + gap
                            val col = ((offset.x - outerPad) / step).toInt()
                            val row = ((offset.y - outerPad) / step).toInt()
                            if (col in 0 until snapshot.gridSize && row in 0 until snapshot.gridSize) {
                                onPlayMove(col, row)
                            }
                        }
                    }

                Box(modifier = squareModifier) {
                    BoardArenaCanvas(
                        snapshot = snapshot,
                        theme = theme,
                        backgroundBitmap = backgroundBitmap,
                        pulsePhase = pulsePhase
                    )
                }

                // Floating overlays INSIDE the board Box
                when {
                    snapshot.isLocal2PMode && snapshot.local2P.roundFinished -> {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = theme.surfaceElevated.copy(alpha = 0.96f),
                            border = BorderStroke(1.4.dp, theme.highlightGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = snapshot.local2P.resultLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = theme.highlightGold,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Button(
                                    onClick = onRestartLocal2PRound,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.accentPrimary,
                                        contentColor = theme.onAccentPrimary
                                    )
                                ) {
                                    Text("Rejouer", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    snapshot.aiThinking && snapshot.status == GameStatus.PLAYING -> {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(50),
                            color = theme.surfaceElevated.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.75f))
                        ) {
                            Text(
                                text = "L'Oracle réfléchit...",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.accentSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    snapshot.transientBanner.isNotBlank() && snapshot.status == GameStatus.PLAYING -> {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(50),
                            color = theme.surfaceElevated.copy(alpha = 0.94f),
                            border = BorderStroke(1.2.dp, theme.highlightGold)
                        ) {
                            Text(
                                text = snapshot.transientBanner,
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.highlightGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Fixed-height Bottom Tactical Action Row (48.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (snapshot.isLocal2PMode) {
                    OutlinedButton(
                        onClick = { onSetLocal2PGridSize(if (snapshot.gridSize == 3) 4 else 3) },
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, theme.accentSecondary.copy(alpha = 0.75f))
                    ) {
                        Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.accentSecondary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (snapshot.gridSize == 3) "Passer en 4×4" else "Passer en 3×3",
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.textPrimary
                        )
                    }
                    Button(
                        onClick = onRestartLocal2PRound,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accentPrimary,
                            contentColor = theme.onAccentPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Rejouer", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onUseHint() },
                        enabled = snapshot.hintsRemaining > 0 && snapshot.status == GameStatus.PLAYING && !snapshot.aiThinking,
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, theme.highlightGold.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.highlightGold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Indice (${snapshot.hintsRemaining})",
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.textPrimary
                        )
                    }
                    Surface(
                        modifier = Modifier.weight(1f).height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = theme.surfaceCard,
                        border = BorderStroke(1.dp, theme.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = theme.accentSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "IA : ${snapshot.levelMeta.aiTier.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (snapshot.isLocal2PMode) {
                    "Touchez une case vide pour placer X ou O"
                } else {
                    "Vous jouez X (or) • L'Oracle joue O (cyan)"
                },
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 2.dp)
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
                                snapshot.isLocal2PMode -> "Duel 2 Joueurs • Manche ${snapshot.local2P.roundNumber}"
                                snapshot.isEndlessMode -> "Vague ${snapshot.endlessWave} • Score ${snapshot.score}"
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
                title = { Text("Aide GridDuel", color = theme.textPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickGuideLine(Icons.Rounded.Psychology, "IA Minimax & Alpha-Bêta", "Sur 3×3 avancé, l'IA Minimax ne rate aucune victoire ni aucun blocage : exploitez l'ouverture tactique !", theme.accentPrimary, theme)
                        QuickGuideLine(Icons.Rounded.GridOn, "Grilles 4×4 & Cases bloquées", "Alignez 3 ou 4 symboles X selon le niveau. Les cases grises sont verrouillées.", theme.accentSecondary, theme)
                        QuickGuideLine(Icons.Rounded.Shield, "Blocage & Boss Best-of-3", "Bloquer un alignement adverse direct rapporte +65 pts. Les Boss tombent après 2 manches gagnées.", theme.positiveAccent, theme)
                        QuickGuideLine(Icons.Rounded.People, "Indice & Duel 2J", "L'Indice suggère le coup optimal Minimax. En mode 2J, changez entre 3×3 et 4×4 à volonté.", theme.highlightGold, theme)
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
                                "BOSS ${summary.bossName.uppercase()} VAINCU !"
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

        // Victory Overlay (Campaign)
        if (snapshot.status == GameStatus.VICTORY) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = theme.surfaceElevated,
                title = {
                    Text(
                        text = if (snapshot.levelMeta.isBoss) "GRAND MAÎTRE VAINCU !" else "DUEL ${snapshot.levelMeta.number} REMPORTÉ !",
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
                        Text("Coups joués : ${snapshot.movesRun} • Grille ${snapshot.gridSize}×${snapshot.gridSize}", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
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
                title = { Text("DÉFAITE DANS L'ARÈNE !", color = DangerRed, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Score final : ${snapshot.score}", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                        if (snapshot.isEndlessMode) {
                            Text("Vague atteinte : ${snapshot.endlessWave} • Record : ${snapshot.bestScore}", color = theme.textSecondary)
                        } else {
                            Text("L'Oracle a complété son alignement. Analysez ses menaces et retentez le duel !", color = theme.textSecondary)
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
                gameTitle = "GridDuel",
                subtitle = "120 Défis & 12 Grands Maîtres vaincus !",
                score = snapshot.score,
                earnedStars = snapshot.starsEarned.coerceIn(1, 3),
                statsLine = "Coups joués : ${snapshot.movesRun} • Victoires : ${snapshot.winsRun}",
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
