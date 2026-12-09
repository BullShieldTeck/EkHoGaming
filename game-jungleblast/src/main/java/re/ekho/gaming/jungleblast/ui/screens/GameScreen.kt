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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Refresh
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
    onUseShuffle: () -> Boolean,
    onUseCocoBomb: (col: Int, row: Int) -> Boolean,
    onTriggerLockedEnd: () -> Boolean,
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

    var showQuitConfirm by remember { mutableStateOf(false) }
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

    BackHandler {
        if (bombTargetMode) {
            bombTargetMode = false
        } else {
            when (snapshot.status) {
                GameStatus.PLAYING -> onPause()
                GameStatus.PAUSED -> onResume()
                else -> showQuitConfirm = true
            }
        }
    }

    val draggedPiece: TrayPieceState? = snapshot.tray.getOrNull(draggingSlot)?.takeIf { !it.placed }
    val cellPx = if (boardSizePx > 0f) boardSizePx / BOARD_SIZE else 0f

    // Compute snap candidate for dragged piece
    fun resolveAnchorForPointer(piece: TrayPieceState, pointerWindow: Offset): Pair<Int, Int>? {
        if (cellPx <= 0f) return null
        val pieceCenterBoardX = (pointerWindow.x - boardOriginInWindow.x)
        val pieceCenterBoardY = (pointerWindow.y - fingerLiftPx - boardOriginInWindow.y)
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
            if (kotlin.math.abs(cc - anchorFloatCol) <= 0.65f &&
                kotlin.math.abs(rr - anchorFloatRow) <= 0.65f &&
                canPlacePiece(draggingSlot, cc, rr)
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
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = theme.surfaceCard.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onPause(); showQuitConfirm = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour", tint = theme.textPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (snapshot.isEndlessMode) {
                                "VAGUE ${snapshot.endlessWave}"
                            } else {
                                "NIV. ${snapshot.levelMeta.number}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.accentSecondary,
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
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(onClick = onToggleMusic, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Musique",
                            tint = if (sharedAudio.musicEnabled) theme.accentSecondary else theme.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onToggleSound, modifier = Modifier.size(34.dp)) {
                        SfxIcon(enabled = sharedAudio.soundEnabled, tint = if (sharedAudio.soundEnabled) theme.accentPrimary else theme.textSecondary, contentDescription = "Bruitages", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onPause, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Pause, contentDescription = "Pause", tint = theme.textPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Objective / Boss Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = theme.surfaceCard.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, if (snapshot.levelMeta.isBoss) theme.highlightGold.copy(alpha = 0.65f) else theme.cardBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                    if (snapshot.levelMeta.isBoss && snapshot.bossMaxHp > 0) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("GARDIEN : ${snapshot.levelMeta.bossName}", style = MaterialTheme.typography.labelMedium, color = theme.highlightGold, fontWeight = FontWeight.Bold)
                            Text("${snapshot.bossHp} / ${snapshot.bossMaxHp} PV", style = MaterialTheme.typography.labelSmall, color = theme.textPrimary)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (snapshot.bossHp.toFloat() / snapshot.bossMaxHp.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                            color = DangerRed,
                            trackColor = theme.bgTop
                        )
                    } else if (snapshot.isEndlessMode) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Arcade Infini • Record ${snapshot.bestScore}", style = MaterialTheme.typography.labelMedium, color = theme.textPrimary, fontWeight = FontWeight.SemiBold)
                            Text("Lignes : ${snapshot.linesClearedRun}", style = MaterialTheme.typography.labelSmall, color = theme.accentSecondary)
                        }
                    } else {
                        val meta = snapshot.levelMeta
                        val goalText = buildString {
                            if (meta.targetGems > 0) append("Gemmes ${snapshot.gemsCollectedRun}/${meta.targetGems}  •  ")
                            if (meta.targetLines > 0) append("Lignes ${snapshot.linesClearedRun}/${meta.targetLines}  •  ")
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
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = theme.accentPrimary,
                            trackColor = theme.bgTop
                        )
                    }
                }
            }

            if (bombTargetMode) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = theme.highlightGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, theme.highlightGold)
                ) {
                    Text(
                        text = "Touchez une case sur la grille pour déclencher la Bombe Coco 3×3 (ou Retour pour annuler)",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.highlightGold,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            } else if (!snapshot.hasAnyValidPlacement && snapshot.status == GameStatus.PLAYING) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DangerRed.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, DangerRed)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Grille bloquée : utilisez un joker !",
                            style = MaterialTheme.typography.labelSmall,
                            color = DangerRed,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { onTriggerLockedEnd() }) {
                            Text("Terminer", color = DangerRed, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 8x8 Square Game Board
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
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Jokers Row: Shuffle & Coco Bomb
            Row(
                modifier = Modifier.fillMaxWidth(),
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

            // 3-Piece Tray
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = theme.surfaceCard.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, theme.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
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
                                .pointerInput(piece.uid, piece.placed, snapshot.status, bombTargetMode) {
                                    if (piece.placed || snapshot.status != GameStatus.PLAYING || bombTargetMode) return@pointerInput
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val origin = slotOriginsInWindow[slotIndex] ?: Offset.Zero
                                        draggingSlot = slotIndex
                                        var currentWindow = origin + down.position
                                        dragPointerInWindow = currentWindow
                                        hoveredAnchor = resolveAnchorForPointer(piece, currentWindow)

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                            if (change == null || !change.pressed) {
                                                val anchor = resolveAnchorForPointer(piece, currentWindow)
                                                if (anchor != null && canPlacePiece(slotIndex, anchor.first, anchor.second)) {
                                                    onPlacePiece(slotIndex, anchor.first, anchor.second)
                                                }
                                                draggingSlot = -1
                                                hoveredAnchor = null
                                                break
                                            }
                                            change.consume()
                                            currentWindow = origin + change.position
                                            dragPointerInWindow = currentWindow
                                            hoveredAnchor = resolveAnchorForPointer(piece, currentWindow)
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
                            }
                        }
                    }
                }
            }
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

        // Pause Overlay
        if (snapshot.status == GameStatus.PAUSED && !showQuitConfirm) {
            AlertDialog(
                onDismissRequest = onResume,
                containerColor = theme.surfaceElevated,
                title = { Text("PAUSE", color = theme.textPrimary, fontWeight = FontWeight.ExtraBold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Volume musique : ${(sharedAudio.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                        Slider(
                            value = sharedAudio.musicVolume.coerceIn(0f, 1f),
                            onValueChange = onSetMusicVolume,
                            colors = SliderDefaults.colors(thumbColor = theme.accentSecondary, activeTrackColor = theme.accentSecondary)
                        )
                        Text("Volume bruitages : ${(sharedAudio.soundVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
                        Slider(
                            value = sharedAudio.soundVolume.coerceIn(0f, 1f),
                            onValueChange = onSetSoundVolume,
                            onValueChangeFinished = onPreviewSfxVolume,
                            colors = SliderDefaults.colors(thumbColor = theme.accentPrimary, activeTrackColor = theme.accentPrimary)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            IconButton(onClick = onPreviousMusic) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Précédente", tint = theme.textPrimary)
                            }
                            IconButton(onClick = onToggleMusic) {
                                Icon(
                                    imageVector = if (sharedAudio.musicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = "Musique",
                                    tint = theme.accentSecondary
                                )
                            }
                            IconButton(onClick = onNextMusic) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Suivante", tint = theme.textPrimary)
                            }
                            IconButton(onClick = onToggleSound) {
                                SfxIcon(enabled = sharedAudio.soundEnabled, tint = theme.accentPrimary, contentDescription = "Bruitages")
                            }
                            IconButton(onClick = onToggleHaptics) {
                                Icon(
                                    Icons.Rounded.Vibration,
                                    contentDescription = "Vibrations",
                                    tint = if (sharedAudio.hapticsEnabled) theme.accentPrimary else theme.textSecondary
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = onResume,
                        colors = ButtonDefaults.buttonColors(containerColor = theme.accentPrimary, contentColor = theme.onAccentPrimary)
                    ) { Text("Reprendre", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onRestart) { Text("Rejouer", color = theme.accentSecondary) }
                        TextButton(onClick = { showQuitConfirm = true }) { Text("Quitter", color = DangerRed) }
                    }
                }
            )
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
                            "Votre partie Arcade Infini sera automatiquement sauvegardée pour reprendre au même endroit."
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
