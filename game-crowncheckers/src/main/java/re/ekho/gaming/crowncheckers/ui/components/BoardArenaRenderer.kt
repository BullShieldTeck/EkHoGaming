package re.ekho.gaming.crowncheckers.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.crowncheckers.engine.BOARD_SIZE
import re.ekho.gaming.crowncheckers.engine.BoardPos
import re.ekho.gaming.crowncheckers.engine.GameRenderSnapshot
import re.ekho.gaming.crowncheckers.engine.GameStatus
import re.ekho.gaming.crowncheckers.engine.PieceSide
import re.ekho.gaming.crowncheckers.engine.PieceType
import kotlin.math.sin

@Composable
fun BoardArenaCanvas(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    pulsePhase: Float,
    onTapCell: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = (sin(pulsePhase * 4.2f) * 0.5f + 0.5f)
    val darkSquareColor = if (theme.isLight) {
        Color(0xFF334155)
    } else {
        lerp(theme.bgTop, theme.surfaceElevated, 0.36f)
    }
    val lightSquareColor = if (theme.isLight) {
        Color(0xFFE2E8F0)
    } else {
        lerp(theme.surfaceElevated, theme.accentPrimary, 0.14f)
    }
    val playerPieceColor = theme.highlightGold
    val opponentPieceColor = theme.explosiveColor

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(snapshot.status, snapshot.activeTurn, snapshot.mode) {
                detectTapGestures { offset ->
                    if (snapshot.status != GameStatus.PLAYING) return@detectTapGestures
                    val cellPx = (size.width / BOARD_SIZE.toFloat()).coerceAtLeast(1f)
                    val col = (offset.x / cellPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                    val row = (offset.y / cellPx).toInt().coerceIn(0, BOARD_SIZE - 1)
                    onTapCell(row, col)
                }
            }
    ) {
        val boardPx = size.minDimension
        val cellPx = boardPx / BOARD_SIZE.toFloat()

        // Optional custom background image beneath semi-transparent squares
        if (backgroundBitmap != null) {
            drawImage(
                image = backgroundBitmap,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1))
            )
            drawRect(
                color = theme.bgTop.copy(alpha = 0.35f),
                size = size
            )
        }

        // Draw 8x8 squares
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val isDark = (r + c) % 2 == 1
                val topLeft = Offset(c * cellPx, r * cellPx)
                val baseColor = if (isDark) darkSquareColor else lightSquareColor
                val alpha = if (backgroundBitmap != null) (if (isDark) 0.84f else 0.52f) else 1f
                drawRect(
                    color = baseColor.copy(alpha = alpha),
                    topLeft = topLeft,
                    size = Size(cellPx + 0.5f, cellPx + 0.5f)
                )

                val pos = BoardPos(r, c)
                // Last move trail highlight
                if (pos == snapshot.lastMoveFrom || pos == snapshot.lastMoveTo) {
                    drawRect(
                        color = theme.accentPrimary.copy(alpha = 0.22f),
                        topLeft = topLeft,
                        size = Size(cellPx, cellPx)
                    )
                }

                // Selected square highlight
                if (pos == snapshot.selectedPos) {
                    drawRect(
                        color = theme.accentPrimary.copy(alpha = 0.32f),
                        topLeft = topLeft,
                        size = Size(cellPx, cellPx)
                    )
                    drawRect(
                        color = theme.accentPrimary,
                        topLeft = Offset(topLeft.x + 2f, topLeft.y + 2f),
                        size = Size(cellPx - 4f, cellPx - 4f),
                        style = Stroke(width = 3f)
                    )
                }

                // Mandatory capture piece halo
                if (pos in snapshot.mandatoryCaptureSources) {
                    val glowAlpha = 0.45f + pulse * 0.45f
                    drawCircle(
                        color = theme.highlightGold.copy(alpha = glowAlpha),
                        radius = cellPx * 0.44f,
                        center = Offset(topLeft.x + cellPx * 0.5f, topLeft.y + cellPx * 0.5f),
                        style = Stroke(width = 3.2f)
                    )
                }

                // Valid move destination indicator
                if (pos in snapshot.validTargetsForSelected) {
                    val center = Offset(topLeft.x + cellPx * 0.5f, topLeft.y + cellPx * 0.5f)
                    val isCaptureTarget = pos in snapshot.validCaptureTargetsForSelected
                    if (isCaptureTarget) {
                        drawCircle(
                            color = theme.explosiveColor.copy(alpha = 0.28f + pulse * 0.18f),
                            radius = cellPx * 0.38f,
                            center = center
                        )
                        drawCircle(
                            color = theme.highlightGold.copy(alpha = 0.85f),
                            radius = cellPx * 0.24f,
                            center = center,
                            style = Stroke(width = 3.2f)
                        )
                        drawCircle(
                            color = theme.highlightGold,
                            radius = cellPx * 0.10f,
                            center = center
                        )
                    } else {
                        drawCircle(
                            color = theme.accentPrimary.copy(alpha = 0.28f + pulse * 0.16f),
                            radius = cellPx * 0.20f,
                            center = center
                        )
                        drawCircle(
                            color = theme.accentPrimary.copy(alpha = 0.85f),
                            radius = cellPx * 0.12f,
                            center = center
                        )
                    }
                }
            }
        }

        // Draw checker pieces
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val piece = snapshot.grid[r][c] ?: continue
                val cx = c * cellPx + cellPx * 0.5f
                val cy = r * cellPx + cellPx * 0.5f
                val center = Offset(cx, cy)
                val radius = cellPx * 0.37f
                val isSelected = BoardPos(r, c) == snapshot.selectedPos
                val baseCol = if (piece.side == PieceSide.PLAYER) playerPieceColor else opponentPieceColor
                val lightCol = lerp(baseCol, Color.White, 0.35f)
                val darkCol = lerp(baseCol, Color.Black, 0.38f)

                // Drop shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.42f),
                    radius = radius,
                    center = Offset(cx, cy + cellPx * 0.045f)
                )

                // Selected outer glow
                if (isSelected) {
                    drawCircle(
                        color = theme.accentPrimary.copy(alpha = 0.55f + pulse * 0.35f),
                        radius = radius * 1.18f,
                        center = center,
                        style = Stroke(width = 3.5f)
                    )
                }

                // Main sculpted disc
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(lightCol, baseCol, darkCol),
                        center = Offset(cx - radius * 0.28f, cy - radius * 0.28f),
                        radius = radius * 1.45f
                    ),
                    radius = radius,
                    center = center
                )

                // Outer rim
                drawCircle(
                    color = lightCol.copy(alpha = 0.72f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.2f)
                )

                // Inner engraved ring
                drawCircle(
                    color = darkCol.copy(alpha = 0.55f),
                    radius = radius * 0.70f,
                    center = center,
                    style = Stroke(width = 2f)
                )

                // King (Dame) royal crown emblem
                if (piece.type == PieceType.KING) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = radius * 0.54f,
                        center = center
                    )
                    val cw = radius * 0.88f
                    val ch = radius * 0.62f
                    val crownPath = Path().apply {
                        moveTo(cx - cw * 0.50f, cy + ch * 0.42f)
                        lineTo(cx - cw * 0.56f, cy - ch * 0.28f)
                        lineTo(cx - cw * 0.22f, cy + ch * 0.05f)
                        lineTo(cx, cy - ch * 0.48f)
                        lineTo(cx + cw * 0.22f, cy + ch * 0.05f)
                        lineTo(cx + cw * 0.56f, cy - ch * 0.28f)
                        lineTo(cx + cw * 0.50f, cy + ch * 0.42f)
                        close()
                    }
                    drawPath(
                        path = crownPath,
                        color = Color(0xFFFFFBEB)
                    )
                    drawPath(
                        path = crownPath,
                        color = Color(0xFF78350F).copy(alpha = 0.75f),
                        style = Stroke(width = 1.6f)
                    )
                }
            }
        }

        // Outer royal border
        drawRoundRect(
            color = theme.borderGlow.copy(alpha = 0.65f),
            topLeft = Offset(1.5f, 1.5f),
            size = Size(size.width - 3f, size.height - 3f),
            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
            style = Stroke(width = 3f)
        )
    }
}
