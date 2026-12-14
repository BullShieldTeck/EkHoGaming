package re.ekho.gaming.fuse2048.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.fuse2048.engine.BOARD_SIZE
import re.ekho.gaming.fuse2048.engine.CellKind
import re.ekho.gaming.fuse2048.engine.GameRenderSnapshot
import kotlin.math.sin

enum class TargetToolMode {
    NONE,
    HAMMER,
    SWAP
}

fun fuseTileColor(value: Int, theme: GameTheme): Color = when (value) {
    2 -> if (theme.isLight) Color(0xFFE2E8F0) else Color(0xFF334155)          // Slate doux
    4 -> if (theme.isLight) Color(0xFFBAE6FD) else Color(0xFF0369A1)          // Bleu ciel
    8 -> Color(0xFFF59E0B)                                                    // Ambre doré
    16 -> Color(0xFFEA580C)                                                   // Orange vif
    32 -> Color(0xFFEF4444)                                                   // Rouge corail
    64 -> Color(0xFFEC4899)                                                   // Rose magenta
    128 -> Color(0xFFA855F7)                                                  // Violet royal
    256 -> Color(0xFF6366F1)                                                  // Indigo électrique
    512 -> Color(0xFF06B6D4)                                                  // Cyan lagon
    1024 -> Color(0xFF10B981)                                                 // Émeraude vive
    2048 -> Color(0xFFFACC15)                                                 // Or impérial
    4096 -> Color(0xFF84CC16)                                                 // Lime néon
    8192 -> Color(0xFF14B8A6)                                                 // Turquoise profond
    16384 -> Color(0xFFF43F5E)                                                // Rubis éclatant
    else -> lerp(theme.accentPrimary, theme.highlightGold, 0.45f)              // 32768+ Prismatique
}

fun fuseTileTextColor(value: Int, theme: GameTheme): Color = when {
    value == 2 && theme.isLight -> Color(0xFF0F172A)
    value == 4 && theme.isLight -> Color(0xFF0C4A6E)
    value == 2048 || value == 4096 -> Color(0xFF140A05)
    else -> Color.White
}

@Composable
fun BoardArenaCanvas(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    pulsePhase: Float,
    toolMode: TargetToolMode,
    swapFirstSelection: Pair<Int, Int>?,
    modifier: Modifier = Modifier
) {
    val valuePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val popupPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier.clip(RoundedCornerShape(20.dp))) {
        val boardW = size.width
        val boardH = size.height
        val padOuter = boardW * 0.032f
        val innerSize = minOf(boardW, boardH) - padOuter * 2f
        val cellGap = innerSize * 0.028f
        val cellSize = (innerSize - cellGap * (BOARD_SIZE - 1)) / BOARD_SIZE

        // Board backdrop
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(theme.surfaceCard.copy(alpha = 0.94f), theme.bgBottom.copy(alpha = 0.96f))
            ),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
        )

        if (backgroundBitmap != null) {
            drawImage(
                image = backgroundBitmap,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(boardW.toInt(), boardH.toInt()),
                alpha = 0.24f
            )
        }

        val pulse = 0.5f + 0.5f * sin(pulsePhase * 5.2f)

        // Draw cells
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val left = padOuter + c * (cellSize + cellGap)
                val top = padOuter + r * (cellSize + cellGap)
                val corner = cellSize * 0.18f

                // Empty slot background
                drawRoundRect(
                    color = if (theme.isLight) Color(0x18000000) else Color(0x28FFFFFF),
                    topLeft = Offset(left, top),
                    size = Size(cellSize, cellSize),
                    cornerRadius = CornerRadius(corner, corner)
                )

                val cell = snapshot.grid[r][c]
                when (cell.kind) {
                    CellKind.EMPTY -> Unit

                    CellKind.SEALED -> {
                        val stoneTop = Color(0xFF475569)
                        val stoneBot = Color(0xFF1E293B)
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(stoneTop, stoneBot),
                                start = Offset(left, top),
                                end = Offset(left + cellSize, top + cellSize)
                            ),
                            topLeft = Offset(left, top),
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(corner, corner)
                        )
                        // Rune cracks
                        val crackColor = if (cell.sealHp >= 2) theme.accentSecondary.copy(alpha = 0.85f) else theme.accentPrimary.copy(alpha = 0.9f)
                        drawLine(
                            color = crackColor,
                            start = Offset(left + cellSize * 0.22f, top + cellSize * 0.24f),
                            end = Offset(left + cellSize * 0.54f, top + cellSize * 0.52f),
                            strokeWidth = 2.6f
                        )
                        drawLine(
                            color = crackColor,
                            start = Offset(left + cellSize * 0.54f, top + cellSize * 0.52f),
                            end = Offset(left + cellSize * 0.78f, top + cellSize * 0.74f),
                            strokeWidth = 2.2f
                        )
                        if (cell.sealHp == 1) {
                            drawLine(
                                color = crackColor,
                                start = Offset(left + cellSize * 0.72f, top + cellSize * 0.26f),
                                end = Offset(left + cellSize * 0.42f, top + cellSize * 0.62f),
                                strokeWidth = 2.2f
                            )
                        }
                        // HP pips at bottom
                        val pipCount = cell.sealHp.coerceIn(1, 2)
                        val pipSpacing = cellSize * 0.18f
                        val startX = left + cellSize * 0.5f - (pipCount - 1) * pipSpacing * 0.5f
                        for (p in 0 until pipCount) {
                            drawCircle(
                                color = theme.highlightGold,
                                radius = cellSize * 0.06f,
                                center = Offset(startX + p * pipSpacing, top + cellSize * 0.84f)
                            )
                        }
                        drawRoundRect(
                            color = if (toolMode == TargetToolMode.HAMMER) {
                                theme.highlightGold.copy(alpha = 0.55f + 0.45f * pulse)
                            } else {
                                Color.White.copy(alpha = 0.24f)
                            },
                            topLeft = Offset(left, top),
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(corner, corner),
                            style = Stroke(width = if (toolMode == TargetToolMode.HAMMER) 3.5f else 1.5f)
                        )
                    }

                    CellKind.TILE -> {
                        val baseColor = fuseTileColor(cell.value, theme)
                        val topColor = lerp(baseColor, Color.White, 0.22f)
                        val botColor = lerp(baseColor, Color.Black, 0.18f)
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(topColor, botColor),
                                start = Offset(left, top),
                                end = Offset(left + cellSize, top + cellSize)
                            ),
                            topLeft = Offset(left, top),
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(corner, corner)
                        )

                        // Glow border for high tiles (>= 128) or selected/targeted tiles
                        val isSwapFirst = swapFirstSelection?.let { it.first == c && it.second == r } == true
                        val borderColor = when {
                            isSwapFirst -> theme.accentPrimary
                            toolMode == TargetToolMode.HAMMER -> theme.highlightGold.copy(alpha = 0.5f + 0.5f * pulse)
                            toolMode == TargetToolMode.SWAP -> theme.accentSecondary.copy(alpha = 0.45f + 0.45f * pulse)
                            cell.value >= 2048 -> Color.White.copy(alpha = 0.9f)
                            cell.value >= 128 -> theme.highlightGold.copy(alpha = 0.72f)
                            else -> Color.White.copy(alpha = 0.22f)
                        }
                        val borderWidth = when {
                            isSwapFirst -> 5f
                            toolMode != TargetToolMode.NONE -> 3f
                            cell.value >= 128 -> 2.6f
                            else -> 1.4f
                        }
                        drawRoundRect(
                            color = borderColor,
                            topLeft = Offset(left, top),
                            size = Size(cellSize, cellSize),
                            cornerRadius = CornerRadius(corner, corner),
                            style = Stroke(width = borderWidth)
                        )

                        // Centered value text
                        val label = cell.value.toString()
                        val textSizeRatio = when (label.length) {
                            1, 2 -> 0.42f
                            3 -> 0.34f
                            4 -> 0.27f
                            else -> 0.22f
                        }
                        valuePaint.textSize = cellSize * textSizeRatio
                        valuePaint.color = fuseTileTextColor(cell.value, theme).toArgb()
                        val textY = top + cellSize * 0.5f - (valuePaint.descent() + valuePaint.ascent()) * 0.5f
                        drawContext.canvas.nativeCanvas.drawText(
                            label,
                            left + cellSize * 0.5f,
                            textY,
                            valuePaint
                        )
                    }
                }
            }
        }

        // Merge burst rings
        snapshot.mergeBursts.forEach { burst ->
            val t = (burst.age / burst.duration).coerceIn(0f, 1f)
            val cx = padOuter + burst.col * (cellSize + cellGap) + cellSize * 0.5f
            val cy = padOuter + burst.row * (cellSize + cellGap) + cellSize * 0.5f
            val radius = cellSize * (0.35f + 0.42f * t)
            drawCircle(
                color = theme.highlightGold.copy(alpha = (1f - t) * 0.75f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 4f * (1f - t) + 1f)
            )
        }

        // Floating popups
        snapshot.popups.forEach { popup ->
            val t = (popup.age / popup.duration).coerceIn(0f, 1f)
            val alpha = (1f - t).coerceIn(0f, 1f)
            val px = padOuter + popup.col * (cellSize + cellGap)
            val py = padOuter + popup.row * (cellSize + cellGap) - t * cellSize * 0.55f
            popupPaint.textSize = cellSize * 0.22f
            popupPaint.color = (if (popup.isGold) theme.highlightGold else Color.White).copy(alpha = alpha).toArgb()
            popupPaint.setShadowLayer(6f, 0f, 2f, Color.Black.copy(alpha = alpha * 0.8f).toArgb())
            drawContext.canvas.nativeCanvas.drawText(popup.text, px, py, popupPaint)
        }

        // Outer frame border
        drawRoundRect(
            color = if (toolMode != TargetToolMode.NONE) theme.highlightGold else theme.cardBorder,
            topLeft = Offset(1f, 1f),
            size = Size(boardW - 2f, boardH - 2f),
            cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
            style = Stroke(width = if (toolMode != TargetToolMode.NONE) 3.5f else 2f)
        )
    }
}
