package re.ekho.gaming.gridduel.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.gridduel.engine.CellOwner
import re.ekho.gaming.gridduel.engine.GameRenderSnapshot
import kotlin.math.sin

@Composable
fun BoardArenaCanvas(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    pulsePhase: Float,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    val gridSize = snapshot.gridSize.coerceIn(3, 4)
    val winSet = snapshot.winningLine.toSet()

    Canvas(modifier = modifier) {
        val boardW = size.width
        val boardH = size.height

        // Outer glass / obsidian container
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    theme.surfaceCard.copy(alpha = 0.94f),
                    theme.surfaceElevated.copy(alpha = 0.96f)
                )
            ),
            topLeft = Offset.Zero,
            size = Size(boardW, boardH),
            cornerRadius = CornerRadius(22f, 22f)
        )

        if (backgroundBitmap != null) {
            drawImage(
                image = backgroundBitmap,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(boardW.toInt(), boardH.toInt()),
                alpha = 0.25f
            )
        }

        drawRoundRect(
            color = theme.accentPrimary.copy(alpha = 0.38f),
            topLeft = Offset(1.5f, 1.5f),
            size = Size(boardW - 3f, boardH - 3f),
            cornerRadius = CornerRadius(22f, 22f),
            style = Stroke(width = 3f)
        )

        val outerPad = boardW * 0.05f
        val gap = boardW * 0.025f
        val innerSize = boardW - outerPad * 2f
        val cellSize = (innerSize - gap * (gridSize - 1)) / gridSize
        val cellCorner = cellSize * 0.16f

        val pulseAlpha = 0.45f + 0.35f * sin(pulsePhase * 4.5f)

        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                val cellLeft = outerPad + c * (cellSize + gap)
                val cellTop = outerPad + r * (cellSize + gap)
                val owner = snapshot.grid.getOrNull(r)?.getOrNull(c) ?: CellOwner.EMPTY
                val isWinCell = (c to r) in winSet
                val isLastMove = snapshot.lastMoveCell == (c to r)
                val isHintCell = snapshot.hintCell == (c to r)

                val tileBg = when {
                    owner == CellOwner.BLOCKED -> theme.armorColor.copy(alpha = 0.45f)
                    isWinCell && owner == CellOwner.PLAYER_X -> theme.accentPrimary.copy(alpha = 0.24f)
                    isWinCell && owner == CellOwner.PLAYER_O -> theme.accentSecondary.copy(alpha = 0.24f)
                    isHintCell -> theme.highlightGold.copy(alpha = 0.18f)
                    else -> theme.bgBottom.copy(alpha = 0.56f)
                }

                drawRoundRect(
                    color = tileBg,
                    topLeft = Offset(cellLeft, cellTop),
                    size = Size(cellSize, cellSize),
                    cornerRadius = CornerRadius(cellCorner, cellCorner)
                )

                val borderColor = when {
                    isWinCell -> theme.highlightGold
                    isHintCell -> theme.highlightGold.copy(alpha = pulseAlpha)
                    isLastMove -> theme.textPrimary.copy(alpha = 0.55f)
                    owner == CellOwner.BLOCKED -> theme.armorColor.copy(alpha = 0.75f)
                    else -> theme.cardBorder
                }
                val borderWidth = if (isWinCell || isHintCell) 3.5f else if (isLastMove) 2.5f else 1.5f
                drawRoundRect(
                    color = borderColor,
                    topLeft = Offset(cellLeft, cellTop),
                    size = Size(cellSize, cellSize),
                    cornerRadius = CornerRadius(cellCorner, cellCorner),
                    style = Stroke(width = borderWidth)
                )

                val cx = cellLeft + cellSize * 0.5f
                val cy = cellTop + cellSize * 0.5f
                val symbolRadius = cellSize * 0.27f
                val strokeW = (cellSize * 0.105f).coerceIn(7f, 16f)

                when (owner) {
                    CellOwner.PLAYER_X -> {
                        val xColor = theme.accentPrimary
                        drawLine(
                            color = xColor.copy(alpha = 0.28f),
                            start = Offset(cx - symbolRadius, cy - symbolRadius),
                            end = Offset(cx + symbolRadius, cy + symbolRadius),
                            strokeWidth = strokeW * 1.65f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = xColor.copy(alpha = 0.28f),
                            start = Offset(cx + symbolRadius, cy - symbolRadius),
                            end = Offset(cx - symbolRadius, cy + symbolRadius),
                            strokeWidth = strokeW * 1.65f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = xColor,
                            start = Offset(cx - symbolRadius, cy - symbolRadius),
                            end = Offset(cx + symbolRadius, cy + symbolRadius),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = xColor,
                            start = Offset(cx + symbolRadius, cy - symbolRadius),
                            end = Offset(cx - symbolRadius, cy + symbolRadius),
                            strokeWidth = strokeW,
                            cap = StrokeCap.Round
                        )
                    }

                    CellOwner.PLAYER_O -> {
                        val oColor = theme.accentSecondary
                        drawCircle(
                            color = oColor.copy(alpha = 0.26f),
                            radius = symbolRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = strokeW * 1.65f)
                        )
                        drawCircle(
                            color = oColor,
                            radius = symbolRadius,
                            center = Offset(cx, cy),
                            style = Stroke(width = strokeW)
                        )
                    }

                    CellOwner.BLOCKED -> {
                        val padIn = cellSize * 0.22f
                        val x1 = cellLeft + padIn
                        val y1 = cellTop + padIn
                        val x2 = cellLeft + cellSize - padIn
                        val y2 = cellTop + cellSize - padIn
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(x1, y1),
                            end = Offset(x2, y2),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.22f),
                            start = Offset(x2, y1),
                            end = Offset(x1, y2),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }

                    CellOwner.EMPTY -> {
                        if (isHintCell) {
                            drawCircle(
                                color = theme.highlightGold.copy(alpha = pulseAlpha * 0.7f),
                                radius = cellSize * 0.14f,
                                center = Offset(cx, cy)
                            )
                        }
                    }
                }
            }
        }

        // Winning line highlight across matched cells
        if (snapshot.winningLine.size >= 2) {
            val first = snapshot.winningLine.first()
            val last = snapshot.winningLine.last()
            val startX = outerPad + first.first * (cellSize + gap) + cellSize * 0.5f
            val startY = outerPad + first.second * (cellSize + gap) + cellSize * 0.5f
            val endX = outerPad + last.first * (cellSize + gap) + cellSize * 0.5f
            val endY = outerPad + last.second * (cellSize + gap) + cellSize * 0.5f
            val winColor = theme.highlightGold

            drawLine(
                color = winColor.copy(alpha = 0.38f),
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = 18f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = winColor,
                start = Offset(startX, startY),
                end = Offset(endX, endY),
                strokeWidth = 8f,
                cap = StrokeCap.Round
            )
        }
    }
}
