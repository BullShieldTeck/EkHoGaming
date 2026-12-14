package re.ekho.gaming.fuse2048.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Construction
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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
import re.ekho.gaming.fuse2048.engine.BOARD_SIZE
import re.ekho.gaming.fuse2048.engine.CellKind
import re.ekho.gaming.fuse2048.engine.EndlessWaveArchetype
import re.ekho.gaming.fuse2048.engine.GameRenderSnapshot
import re.ekho.gaming.fuse2048.engine.GameStatus
import re.ekho.gaming.fuse2048.engine.SwipeDirection
import re.ekho.gaming.fuse2048.ui.components.BoardArenaCanvas
import re.ekho.gaming.fuse2048.ui.components.TargetToolMode
import kotlin.math.abs

@Composable
fun GameScreen(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    sharedAudio: HubSharedAudioState,
    backgroundBitmap: ImageBitmap?,
    onStepVisuals: (Float) -> Unit,
    onSwipe: (SwipeDirection) -> Boolean,
    onUseUndo: () -> Boolean,
    onUseHammer: (col: Int, row: Int) -> Boolean,
    onUseSwap: (col1: Int, row1: Int, col2: Int, row2: Int) -> Boolean,
    onTriggerLockedEnd: () -> Boolean,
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
    var toolMode by remember { mutableStateOf(TargetToolMode.NONE) }
    var swapFirst by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var boardWidthPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(snapshot.status) {
        if (snapshot.status != GameStatus.PLAYING) {
            toolMode = TargetToolMode.NONE
            swapFirst = null
        }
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

    LaunchedEffect(snapshot.hasAnyValidMove, snapshot.undoCharges, snapshot.hammerCharges, snapshot.swapCharges, snapshot.status) {
        if (snapshot.status == GameStatus.PLAYING && !snapshot.hasAnyValidMove &&
            !snapshot.canUndo && snapshot.hammerCharges <= 0 && snapshot.swapCharges <= 0
        ) {
            onTriggerLockedEnd()
        }
    }

    val handleBackRequest = {
        when {
            toolMode != TargetToolMode.NONE -> {
                toolMode = TargetToolMode.NONE
                swapFirst = null
            }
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
            // Top HUD bar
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
                        Icon(Icons.Rounded.Bolt, contentDescription = "Guide", tint = theme.highlightGold)
                    }
                    IconButton(onClick = onPause, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = theme.textPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Fixed-height Objective / Boss Bar (48.dp -> zero layout shift!)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = theme.surfaceCard,
                border = BorderStroke(1.dp, if (snapshot.levelMeta.isBoss) theme.highlightGold.copy(alpha = 0.65f) else theme.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    if (snapshot.levelMeta.isBoss && snapshot.bossMaxHp > 0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "BOSS : ${snapshot.levelMeta.bossName} (≥ ${snapshot.levelMeta.bossDamageThreshold})",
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
                    } else if (snapshot.isEndlessMode) {
                        val meta = snapshot.levelMeta
                        val (goalText, pct) = when (meta.waveArchetype) {
                            EndlessWaveArchetype.RUNIC_SEALS -> {
                                val broken = (meta.initialSeals - snapshot.sealsRemaining).coerceAtLeast(0)
                                "Sceaux $broken/${meta.initialSeals} • Rec. ${snapshot.bestScore}" to
                                    (broken.toFloat() / meta.initialSeals.coerceAtLeast(1)).coerceIn(0f, 1f)
                            }
                            EndlessWaveArchetype.CHAIN_SURGE -> {
                                val m = snapshot.endlessWaveMerges.coerceAtMost(meta.endlessWaveMergesTarget)
                                "Fusions $m/${meta.endlessWaveMergesTarget} • Max ${snapshot.highestTileOnBoard}" to
                                    (m.toFloat() / meta.endlessWaveMergesTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
                            }
                            else -> {
                                val tilePct = (snapshot.highestTileOnBoard.toFloat() / meta.targetTile.coerceAtLeast(2)).coerceIn(0f, 1f)
                                val mergePct = if (meta.endlessWaveMergesTarget > 0) {
                                    (snapshot.endlessWaveMerges.toFloat() / meta.endlessWaveMergesTarget).coerceIn(0f, 1f)
                                } else 0f
                                "Cible ${meta.targetTile} (Max ${snapshot.highestTileOnBoard}) • Rec. ${snapshot.bestScore}" to maxOf(tilePct, mergePct)
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = meta.waveArchetype.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.accentSecondary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = goalText,
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textPrimary,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = theme.accentSecondary,
                            trackColor = theme.bgTop
                        )
                    } else {
                        val meta = snapshot.levelMeta
                        val sealsDone = (meta.initialSeals - snapshot.sealsRemaining).coerceAtLeast(0)
                        val tileProgress = (snapshot.highestTileOnBoard.toFloat() / meta.targetTile.coerceAtLeast(2)).coerceIn(0f, 1f)
                        val sealProgress = if (meta.initialSeals > 0) (sealsDone.toFloat() / meta.initialSeals).coerceIn(0f, 1f) else 1f
                        val totalPct = if (meta.initialSeals > 0) tileProgress * 0.7f + sealProgress * 0.3f else tileProgress
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "Objectif : Tuile ${meta.targetTile}" + if (meta.initialSeals > 0) " • Sceaux $sealsDone/${meta.initialSeals}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.accentPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 6.dp)
                            )
                            Text("Max ${snapshot.highestTileOnBoard}", style = MaterialTheme.typography.labelSmall, color = theme.textPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { totalPct.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = theme.accentPrimary,
                            trackColor = theme.bgTop
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // STRICTLY FIXED GAME ZONE (swipe across entire area, floating overlays inside Box)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(toolMode, snapshot.status) {
                        if (toolMode != TargetToolMode.NONE || snapshot.status != GameStatus.PLAYING) return@pointerInput
                        var accX = 0f
                        var accY = 0f
                        var swiped = false
                        val threshold = 42f
                        detectDragGestures(
                            onDragStart = {
                                accX = 0f
                                accY = 0f
                                swiped = false
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (swiped) return@detectDragGestures
                                accX += dragAmount.x
                                accY += dragAmount.y
                                if (abs(accX) >= threshold || abs(accY) >= threshold) {
                                    swiped = true
                                    val dir = if (abs(accX) > abs(accY)) {
                                        if (accX > 0f) SwipeDirection.RIGHT else SwipeDirection.LEFT
                                    } else {
                                        if (accY > 0f) SwipeDirection.DOWN else SwipeDirection.UP
                                    }
                                    onSwipe(dir)
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val squareSize = minOf(maxWidth, maxHeight)

                BoardArenaCanvas(
                    snapshot = snapshot,
                    theme = theme,
                    backgroundBitmap = backgroundBitmap,
                    pulsePhase = pulsePhase,
                    toolMode = toolMode,
                    swapFirstSelection = swapFirst,
                    modifier = Modifier
                        .size(squareSize)
                        .aspectRatio(1f)
                        .onSizeChanged { boardWidthPx = it.width.toFloat() }
                        .pointerInput(toolMode, swapFirst, snapshot.status, boardWidthPx) {
                            if (toolMode == TargetToolMode.NONE || snapshot.status != GameStatus.PLAYING) return@pointerInput
                            detectTapGestures { offset ->
                                if (boardWidthPx <= 0f) return@detectTapGestures
                                val padOuter = boardWidthPx * 0.032f
                                val inner = boardWidthPx - padOuter * 2f
                                if (inner <= 0f) return@detectTapGestures
                                val col = (((offset.x - padOuter) / inner) * BOARD_SIZE).toInt().coerceIn(0, BOARD_SIZE - 1)
                                val row = (((offset.y - padOuter) / inner) * BOARD_SIZE).toInt().coerceIn(0, BOARD_SIZE - 1)
                                when (toolMode) {
                                    TargetToolMode.HAMMER -> {
                                        if (onUseHammer(col, row)) {
                                            toolMode = TargetToolMode.NONE
                                        }
                                    }
                                    TargetToolMode.SWAP -> {
                                        val cell = snapshot.grid[row][col]
                                        if (cell.kind != CellKind.TILE) return@detectTapGestures
                                        val first = swapFirst
                                        if (first == null) {
                                            swapFirst = col to row
                                        } else if (first.first == col && first.second == row) {
                                            swapFirst = null
                                        } else {
                                            if (onUseSwap(first.first, first.second, col, row)) {
                                                toolMode = TargetToolMode.NONE
                                                swapFirst = null
                                            }
                                        }
                                    }
                                    TargetToolMode.NONE -> Unit
                                }
                            }
                        }
                )

                // Floating targeting banner (overlay inside arena Box -> NEVER shifts the board!)
                if (toolMode != TargetToolMode.NONE) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp, start = 8.dp, end = 8.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = theme.surfaceElevated.copy(alpha = 0.96f),
                        border = BorderStroke(1.4.dp, theme.highlightGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when {
                                    toolMode == TargetToolMode.HAMMER -> "Marteau : touchez une tuile ou un sceau à détruire"
                                    swapFirst == null -> "Échange : touchez la 1re tuile à permuter"
                                    else -> "Échange : touchez la 2e tuile à permuter"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.highlightGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = {
                                    toolMode = TargetToolMode.NONE
                                    swapFirst = null
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Annuler", tint = theme.textPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                } else if (snapshot.status == GameStatus.PLAYING && !snapshot.hasAnyValidMove) {
                    // Floating locked-board alert when jokers are still available
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp, start = 10.dp, end = 10.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = theme.surfaceElevated.copy(alpha = 0.96f),
                        border = BorderStroke(1.4.dp, DangerRed)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Grille bloquée : utilisez un Joker !",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            TextButton(
                                onClick = { onTriggerLockedEnd() },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("Terminer", color = DangerRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Fixed-height Joker Action Bar (56.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                JokerActionButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    label = "Annuler",
                    charges = snapshot.undoCharges,
                    enabled = snapshot.status == GameStatus.PLAYING && snapshot.canUndo,
                    active = false,
                    accent = theme.accentSecondary,
                    theme = theme,
                    onClick = {
                        toolMode = TargetToolMode.NONE
                        swapFirst = null
                        onUseUndo()
                    },
                    modifier = Modifier.weight(1f)
                )
                JokerActionButton(
                    icon = Icons.Rounded.Construction,
                    label = "Marteau",
                    charges = snapshot.hammerCharges,
                    enabled = snapshot.status == GameStatus.PLAYING && snapshot.hammerCharges > 0,
                    active = toolMode == TargetToolMode.HAMMER,
                    accent = theme.highlightGold,
                    theme = theme,
                    onClick = {
                        swapFirst = null
                        toolMode = if (toolMode == TargetToolMode.HAMMER) TargetToolMode.NONE else TargetToolMode.HAMMER
                    },
                    modifier = Modifier.weight(1f)
                )
                JokerActionButton(
                    icon = Icons.Rounded.SwapHoriz,
                    label = "Échange",
                    charges = snapshot.swapCharges,
                    enabled = snapshot.status == GameStatus.PLAYING && snapshot.swapCharges > 0,
                    active = toolMode == TargetToolMode.SWAP,
                    accent = theme.accentPrimary,
                    theme = theme,
                    onClick = {
                        swapFirst = null
                        toolMode = if (toolMode == TargetToolMode.SWAP) TargetToolMode.NONE else TargetToolMode.SWAP
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Pause Overlay Dialog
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

        // Quick Mechanics Guide Dialog
        if (showMechanicsGuide) {
            AlertDialog(
                onDismissRequest = {
                    showMechanicsGuide = false
                    onResume()
                },
                containerColor = theme.surfaceElevated,
                title = { Text("Aide Fuse2048", color = theme.textPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickGuideLine(Icons.Rounded.LocalFireDepartment, "Fusionner 4×4", "Glissez dans les 4 directions pour fusionner les tuiles identiques (2 → 4 → ... → 2048).", theme.accentPrimary, theme)
                        QuickGuideLine(Icons.Rounded.AutoAwesome, "Sceaux & Golem Boss", "Fusionnez à côté d'une pierre scellée pour la briser. Les fusions ≥ 32 ou ≥ 64 blessent le Golem Boss.", theme.positiveAccent, theme)
                        QuickGuideLine(Icons.AutoMirrored.Rounded.Undo, "Annuler & Marteau", "Annulez 1 coup ou détruisez une tuile/pierre gênante avec le Marteau.", theme.highlightGold, theme)
                        QuickGuideLine(Icons.Rounded.SwapHoriz, "Échange tactique", "Permutez 2 tuiles pour aligner une grosse fusion décisive.", theme.accentSecondary, theme)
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
                                "${summary.bossName.uppercase()} VAINCU !"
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
                        text = if (snapshot.levelMeta.isBoss) "GOLEM VAINCU !" else "NIVEAU ${snapshot.levelMeta.number} RÉUSSI !",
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
                        Text("Tuile max : ${snapshot.highestTileRun} • Fusions : ${snapshot.mergesRun}", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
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
                title = { Text("FORGE BLOQUÉE !", color = DangerRed, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Score final : ${snapshot.score}", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                        if (snapshot.isEndlessMode) {
                            Text("Vague atteinte : ${snapshot.endlessWave} • Tuile max : ${snapshot.highestTileRun}", color = theme.textSecondary)
                        } else {
                            Text("Retentez cet atelier pour décrocher les 3 étoiles !", color = theme.textSecondary)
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
                gameTitle = "Fuse2048",
                subtitle = "120 Niveaux & 12 Golems de Métal vaincus !",
                score = snapshot.score,
                earnedStars = snapshot.starsEarned.coerceIn(1, 3),
                statsLine = "Tuile max : ${snapshot.highestTileRun} • Fusions : ${snapshot.mergesRun}",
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
private fun JokerActionButton(
    icon: ImageVector,
    label: String,
    charges: Int,
    enabled: Boolean,
    active: Boolean,
    accent: Color,
    theme: GameTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { if (enabled) onClick() },
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(14.dp),
        color = when {
            active -> accent.copy(alpha = 0.24f)
            enabled -> theme.surfaceCard
            else -> theme.surfaceCard.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (active) 1.8.dp else 1.dp,
            color = when {
                active -> accent
                enabled -> accent.copy(alpha = 0.55f)
                else -> theme.cardBorder
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else theme.textSecondary.copy(alpha = 0.45f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled) theme.textPrimary else theme.textSecondary.copy(alpha = 0.5f),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "×$charges",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (enabled) accent else theme.textSecondary.copy(alpha = 0.45f),
                    fontWeight = FontWeight.ExtraBold
                )
            }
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
