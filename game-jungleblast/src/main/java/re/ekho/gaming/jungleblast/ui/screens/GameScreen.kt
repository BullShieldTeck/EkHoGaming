package re.ekho.gaming.jungleblast.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Shuffle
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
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
import re.ekho.gaming.jungleblast.engine.BOARD_SIZE
import re.ekho.gaming.jungleblast.engine.GameRenderSnapshot
import re.ekho.gaming.jungleblast.engine.GameStatus
import re.ekho.gaming.jungleblast.engine.TrayPieceState
import re.ekho.gaming.jungleblast.ui.components.BoardArenaCanvas
import re.ekho.gaming.jungleblast.ui.components.TrayPieceCanvas
import re.ekho.gaming.jungleblast.ui.components.jungleTileColor
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    sharedAudio: HubSharedAudioState,
    backgroundBitmap: ImageBitmap?,
    onStepVisuals: (Float) -> Unit,
    canPlacePiece: (slotIndex: Int, anchorCol: Int, anchorRow: Int) -> Boolean,
    previewClearLines: (slotIndex: Int, anchorCol: Int, anchorRow: Int) -> Pair<Set<Int>, Set<Int>>,
    onPlacePiece: (slotIndex: Int, anchorCol: Int, anchorRow: Int) -> Boolean,
    onRotatePiece: (slotIndex: Int) -> Boolean,
    onUseShuffle: () -> Boolean,
    onUseCocoBomb: (col: Int, row: Int) -> Boolean,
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
    val density = LocalDensity.current
    val fingerLiftPx = with(density) { 74.dp.toPx() }
    val dragSlopPx = with(density) { 10.dp.toPx() }

    var showQuitConfirm by remember { mutableStateOf(false) }
    var showMechanicsGuide by remember { mutableStateOf(false) }
    var pulsePhase by remember { mutableFloatStateOf(0f) }
    var bombTargetMode by remember { mutableStateOf(false) }

    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var boardOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var boardSizePx by remember { mutableFloatStateOf(0f) }
    val slotOriginsInWindow = remember { mutableStateMapOf<Int, Offset>() }

    var draggingSlot by remember { mutableIntStateOf(-1) }
    var dragPointerInWindow by remember { mutableStateOf(Offset.Zero) }
    var hoveredAnchor by remember { mutableStateOf<Pair<Int, Int>?>(null) }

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

    LaunchedEffect(snapshot.hasAnyValidPlacement, snapshot.shuffleCharges, snapshot.bombCharges, snapshot.status) {
        if (snapshot.status == GameStatus.PLAYING && !snapshot.hasAnyValidPlacement &&
            snapshot.shuffleCharges <= 0 && snapshot.bombCharges <= 0
        ) {
            onTriggerLockedEnd()
        }
    }

    val handleBackRequest = {
        when {
            bombTargetMode -> bombTargetMode = false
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

    val draggedPiece: TrayPieceState? = snapshot.tray.getOrNull(draggingSlot)?.takeIf { !it.placed }
    val cellPx = if (boardSizePx > 0f) boardSizePx / BOARD_SIZE else 0f

    fun resolveAnchorForPointer(slotIdx: Int, piece: TrayPieceState, pointerWindow: Offset): Pair<Int, Int>? {
        if (cellPx <= 0f) return null
        val pieceCenterBoardX = pointerWindow.x - boardOriginInWindow.x
        val pieceCenterBoardY = pointerWindow.y - fingerLiftPx - boardOriginInWindow.y
        val anchorFloatCol = pieceCenterBoardX / cellPx - piece.width * 0.5f
        val anchorFloatRow = pieceCenterBoardY / cellPx - piece.height * 0.5f
        val exactCol = anchorFloatCol.roundToInt()
        val exactRow = anchorFloatRow.roundToInt()

        val candidates = listOf(
            exactCol to exactRow,
            (exactCol + 1) to exactRow,
            (exactCol - 1) to exactRow,
            exactCol to (exactRow + 1),
            exactCol to (exactRow - 1)
        )
        for ((cc, rr) in candidates) {
            if (abs(cc - anchorFloatCol) <= 0.65f &&
                abs(rr - anchorFloatRow) <= 0.65f &&
                canPlacePiece(slotIdx, cc, rr)
            ) {
                return cc to rr
            }
        }
        return if (exactCol in -2..BOARD_SIZE && exactRow in -2..BOARD_SIZE) exactCol to exactRow else null
    }

    val ghostValid = if (draggedPiece != null && hoveredAnchor != null) {
        canPlacePiece(draggingSlot, hoveredAnchor!!.first, hoveredAnchor!!.second)
    } else false

    val ghostCells = if (draggedPiece != null && hoveredAnchor != null) {
        val (ac, ar) = hoveredAnchor!!
        draggedPiece.cells.map { (dc, dr) -> (ac + dc) to (ar + dr) }
            .filter { (c, r) -> c in 0 until BOARD_SIZE && r in 0 until BOARD_SIZE }
    } else emptyList()

    val (previewRows, previewCols) = if (ghostValid && hoveredAnchor != null) {
        previewClearLines(draggingSlot, hoveredAnchor!!.first, hoveredAnchor!!.second)
    } else {
        emptySet<Int>() to emptySet()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOriginInWindow = it.positionInWindow() }
    ) {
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
            // Top HUD bar (matching PacNova/Hub games)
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

            // Fixed-height Objective / Boss Bar (never resizes -> zero layout shift!)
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
                                text = "BOSS : ${snapshot.levelMeta.bossName}",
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
                        val (goalText, wavePct) = if (meta.targetGems > 0) {
                            val gems = snapshot.endlessWaveGems.coerceAtMost(meta.targetGems)
                            "Gemmes $gems/${meta.targetGems} • Record ${snapshot.bestScore}" to
                                (gems.toFloat() / meta.targetGems.coerceAtLeast(1)).coerceIn(0f, 1f)
                        } else {
                            val lines = snapshot.endlessWaveLines.coerceAtMost(meta.targetLines)
                            "Lignes $lines/${meta.targetLines} • Record ${snapshot.bestScore}" to
                                (lines.toFloat() / meta.targetLines.coerceAtLeast(1)).coerceIn(0f, 1f)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = "${meta.waveArchetype.badgeLabel}",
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
                            progress = { wavePct },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = theme.accentSecondary,
                            trackColor = theme.bgTop
                        )
                    } else {
                        val meta = snapshot.levelMeta
                        val goalText = buildString {
                            if (meta.targetGems > 0) append("Gemmes ${snapshot.gemsCollectedRun}/${meta.targetGems} • ")
                            if (meta.targetLines > 0) append("Lignes ${snapshot.linesClearedRun}/${meta.targetLines} • ")
                            append("Score ${snapshot.score}/${meta.targetScore}")
                        }
                        val scorePct = (snapshot.score.toFloat() / meta.targetScore.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(meta.title, style = MaterialTheme.typography.labelSmall, color = theme.accentSecondary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(goalText, style = MaterialTheme.typography.labelSmall, color = theme.textPrimary, maxLines = 1)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { scorePct },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = theme.accentPrimary,
                            trackColor = theme.bgTop
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Fixed-position 8x8 Square Game Board (all transient notices float INSIDE this Box, never shifting layout!)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val squareModifier = Modifier
                    .fillMaxWidth(0.98f)
                    .aspectRatio(1f)
                    .onGloballyPositioned { coords ->
                        boardOriginInWindow = coords.positionInWindow()
                        boardSizePx = coords.size.width.toFloat()
                    }
                    .pointerInput(bombTargetMode, snapshot.status, boardSizePx) {
                        if (bombTargetMode && snapshot.status == GameStatus.PLAYING) {
                            detectTapGestures { offset ->
                                val cPx = (size.width / BOARD_SIZE.toFloat()).coerceAtLeast(1f)
                                val col = (offset.x / cPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                                val row = (offset.y / cPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                                if (onUseCocoBomb(col, row)) {
                                    bombTargetMode = false
                                }
                            }
                        }
                    }

                Box(modifier = squareModifier) {
                    BoardArenaCanvas(
                        snapshot = snapshot,
                        theme = theme,
                        backgroundBitmap = backgroundBitmap,
                        ghostCells = ghostCells,
                        ghostValid = ghostValid,
                        ghostColorIndex = draggedPiece?.colorIndex ?: 0,
                        previewRows = previewRows,
                        previewCols = previewCols,
                        bombTargetMode = bombTargetMode,
                        bombHoverCell = null,
                        pulsePhase = pulsePhase
                    )
                }

                // Floating overlay banner anchored at bottom of the fixed board container (never shifts board!)
                when {
                    bombTargetMode -> {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(50),
                            color = theme.surfaceElevated.copy(alpha = 0.94f),
                            border = BorderStroke(1.2.dp, theme.highlightGold)
                        ) {
                            Text(
                                text = "Touchez une case pour la Bombe Coco 3×3",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.highlightGold,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }

                    !snapshot.hasAnyValidPlacement && snapshot.status == GameStatus.PLAYING -> {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = theme.surfaceElevated.copy(alpha = 0.96f),
                            border = BorderStroke(1.2.dp, DangerRed)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Grille bloquée : utilisez un joker !",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DangerRed,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = { onTriggerLockedEnd() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("Terminer", color = DangerRed, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }

                    snapshot.needsRotationToFit && snapshot.status == GameStatus.PLAYING -> {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(50),
                            color = theme.surfaceElevated.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.75f))
                        ) {
                            Text(
                                text = "Astuce : touchez une pièce pour la pivoter à 90°",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.accentSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Jokers Row: Shuffle & Coco Bomb (fixed height)
            Row(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        bombTargetMode = false
                        onUseShuffle()
                    },
                    enabled = snapshot.shuffleCharges > 0 && snapshot.status == GameStatus.PLAYING,
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, theme.accentSecondary.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.accentSecondary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mélanger (${snapshot.shuffleCharges})", style = MaterialTheme.typography.labelMedium, color = theme.textPrimary)
                }
                OutlinedButton(
                    onClick = { bombTargetMode = !bombTargetMode },
                    enabled = snapshot.bombCharges > 0 && snapshot.status == GameStatus.PLAYING,
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, if (bombTargetMode) theme.highlightGold else theme.accentPrimary.copy(alpha = 0.7f))
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp), tint = theme.highlightGold)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (bombTargetMode) "Annuler Bombe" else "Bombe Coco (${snapshot.bombCharges})",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (bombTargetMode) theme.highlightGold else theme.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3-Piece Tray (Tap = Rotate 90°, Drag = Place on Grid)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(102.dp)
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    snapshot.tray.forEachIndexed { slotIndex, piece ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(92.dp)
                                .onGloballyPositioned { coords ->
                                    slotOriginsInWindow[slotIndex] = coords.positionInWindow()
                                }
                                .pointerInput(piece.uid, piece.placed, piece.rotationSteps, snapshot.status, snapshot.pieceRotationEnabled, bombTargetMode) {
                                    if (piece.placed || snapshot.status != GameStatus.PLAYING || bombTargetMode) return@pointerInput
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val startLocal = down.position
                                        var hasDragged = false
                                        val origin = slotOriginsInWindow[slotIndex] ?: Offset.Zero
                                        var currentWindow = origin + down.position

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                            if (change == null || !change.pressed) {
                                                if (!hasDragged) {
                                                    if (snapshot.pieceRotationEnabled) {
                                                        onRotatePiece(slotIndex)
                                                    }
                                                } else {
                                                    val anchor = resolveAnchorForPointer(slotIndex, piece, currentWindow)
                                                    if (anchor != null && canPlacePiece(slotIndex, anchor.first, anchor.second)) {
                                                        onPlacePiece(slotIndex, anchor.first, anchor.second)
                                                    }
                                                }
                                                draggingSlot = -1
                                                hoveredAnchor = null
                                                break
                                            }
                                            if (!hasDragged && (change.position - startLocal).getDistance() >= dragSlopPx) {
                                                hasDragged = true
                                                draggingSlot = slotIndex
                                            }
                                            if (hasDragged) {
                                                change.consume()
                                                currentWindow = origin + change.position
                                                dragPointerInWindow = currentWindow
                                                hoveredAnchor = resolveAnchorForPointer(slotIndex, piece, currentWindow)
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!piece.placed && draggingSlot != slotIndex) {
                                TrayPieceCanvas(
                                    piece = piece,
                                    theme = theme,
                                    boxSize = 76.dp,
                                    alpha = if (snapshot.status == GameStatus.PLAYING) 1f else 0.45f
                                )
                                if (snapshot.pieceRotationEnabled && piece.isRotatable) {
                                    Icon(
                                        imageVector = Icons.Rounded.RotateRight,
                                        contentDescription = "Pivoter",
                                        tint = theme.accentSecondary.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = if (snapshot.pieceRotationEnabled) {
                    "Touchez une pièce pour pivoter • Glissez sur la grille"
                } else {
                    "Glissez une pièce sur la grille"
                },
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }

        // Floating dragged piece overlay scaled to board cells
        if (draggedPiece != null && cellPx > 0f) {
            val drawCell = cellPx * 0.92f
            val totalW = draggedPiece.width * drawCell
            val totalH = draggedPiece.height * drawCell
            val localTopLeftX = (dragPointerInWindow.x - rootOriginInWindow.x) - totalW * 0.5f
            val localTopLeftY = (dragPointerInWindow.y - fingerLiftPx - rootOriginInWindow.y) - totalH * 0.5f
            val tileColor = jungleTileColor(draggedPiece.colorIndex, theme)

            Canvas(
                modifier = Modifier
                    .offset { IntOffset(localTopLeftX.roundToInt(), localTopLeftY.roundToInt()) }
                    .size(
                        with(density) { totalW.toDp() },
                        with(density) { totalH.toDp() }
                    )
            ) {
                val pad = drawCell * 0.065f
                val tileSize = drawCell - pad * 2f
                for ((dc, dr) in draggedPiece.cells) {
                    val x = dc * drawCell + pad
                    val y = dr * drawCell + pad
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(lerp(tileColor, Color.White, 0.25f), tileColor),
                            start = Offset(x, y),
                            end = Offset(x + tileSize, y + tileSize)
                        ),
                        topLeft = Offset(x, y),
                        size = Size(tileSize, tileSize),
                        cornerRadius = CornerRadius(tileSize * 0.22f, tileSize * 0.22f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.45f),
                        topLeft = Offset(x, y),
                        size = Size(tileSize, tileSize),
                        cornerRadius = CornerRadius(tileSize * 0.22f, tileSize * 0.22f),
                        style = Stroke(width = 1.6f)
                    )
                }
            }
        }

        // Pause Overlay Dialog (matching PacNova/Hub games)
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

        // Quick Mechanics Guide Dialog (matching PacNova's Bolt Guide)
        if (showMechanicsGuide) {
            AlertDialog(
                onDismissRequest = {
                    showMechanicsGuide = false
                    onResume()
                },
                containerColor = theme.surfaceElevated,
                title = { Text("Aide JungleBlast", color = theme.textPrimary, fontWeight = FontWeight.Bold) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickGuideLine(Icons.Rounded.RotateRight, "Rotation 90° (option)", "Désactivée par défaut : activable dans les Réglages pour pivoter les pièces d'un tap.", theme.accentPrimary, theme)
                        QuickGuideLine(Icons.Rounded.GridView, "Combos & Parfait", "Complétez lignes + colonnes d'un coup ou videz toute la grille (+1 200 pts).", theme.accentSecondary, theme)
                        QuickGuideLine(Icons.Rounded.AutoAwesome, "Gemmes, Reliques & Pierres", "Alignez une gemme pour l'extraire ; les Pierres Moussues demandent 2 coups (ou 1 Bombe).", theme.positiveAccent, theme)
                        QuickGuideLine(Icons.Rounded.LocalFireDepartment, "Bombe Coco & Mélanger", "Utilisez vos jokers en cas de plateau serré ou contre les Boss.", theme.highlightGold, theme)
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
                                "GARDIEN ${summary.bossName.uppercase()} VAINCU !"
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
                        text = if (snapshot.levelMeta.isBoss) "GARDIEN VAINCU !" else "NIVEAU ${snapshot.levelMeta.number} RÉUSSI !",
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
                        Text("Lignes : ${snapshot.linesClearedRun} • Max Combo : x${snapshot.maxComboRun}", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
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
                title = { Text("GRILLE BLOQUÉE !", color = DangerRed, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Score final : ${snapshot.score}", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, fontWeight = FontWeight.Bold)
                        if (snapshot.isEndlessMode) {
                            Text("Vague atteinte : ${snapshot.endlessWave} • Record : ${snapshot.bestScore}", color = theme.textSecondary)
                        } else {
                            Text("Retentez la clairière pour décrocher les 3 étoiles !", color = theme.textSecondary)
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
                gameTitle = "JungleBlast",
                subtitle = "120 Niveaux & 12 Gardiens vaincus !",
                score = snapshot.score,
                earnedStars = snapshot.starsEarned.coerceIn(1, 3),
                statsLine = "Lignes complétées : ${snapshot.linesClearedRun} • Gemmes : ${snapshot.gemsCollectedRun}",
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
