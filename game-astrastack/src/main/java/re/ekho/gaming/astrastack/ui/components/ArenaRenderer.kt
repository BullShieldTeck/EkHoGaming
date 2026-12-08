package re.ekho.gaming.astrastack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import re.ekho.gaming.astrastack.engine.CellKind
import re.ekho.gaming.astrastack.engine.GameConstants
import re.ekho.gaming.astrastack.engine.GameRenderSnapshot
import re.ekho.gaming.astrastack.engine.GridCell
import re.ekho.gaming.astrastack.engine.TetrominoType
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.core.ui.theme.JetBrainsMonoFontFamily
import re.ekho.gaming.core.ui.theme.ThemeBgStyle
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun TetrisMatrixCanvas(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    screenShakeEnabled: Boolean,
    bgPhase: Float,
    backgroundBitmap: ImageBitmap? = null,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val shakeRng = remember { Random(42) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val shakeMag = if (screenShakeEnabled) snapshot.shakeIntensity else 0f
        val shakeDx = if (shakeMag > 0.2f) (shakeRng.nextFloat() - 0.5f) * 2f * shakeMag else 0f
        val shakeDy = if (shakeMag > 0.2f) (shakeRng.nextFloat() - 0.5f) * 2f * shakeMag else 0f

        val pad = 4f
        val availW = (size.width - pad * 2).coerceAtLeast(10f)
        val availH = (size.height - pad * 2).coerceAtLeast(20f)
        val cellSize = minOf(
            availW / GameConstants.COLS.toFloat(),
            availH / GameConstants.VISIBLE_ROWS.toFloat()
        )
        val boardW = cellSize * GameConstants.COLS
        val boardH = cellSize * GameConstants.VISIBLE_ROWS
        val originX = (size.width - boardW) * 0.5f + shakeDx
        val originY = (size.height - boardH) * 0.5f + shakeDy

        val boardRect = RoundRect(
            left = originX,
            top = originY,
            right = originX + boardW,
            bottom = originY + boardH,
            cornerRadius = CornerRadius(14f, 14f)
        )
        val clipBoard = Path().apply { addRoundRect(boardRect) }

        clipPath(clipBoard) {
            if (backgroundBitmap != null) {
                val imgW = backgroundBitmap.width.toFloat().coerceAtLeast(1f)
                val imgH = backgroundBitmap.height.toFloat().coerceAtLeast(1f)
                val cropScale = maxOf(boardW / imgW, boardH / imgH)
                val drawW = (imgW * cropScale).toInt().coerceAtLeast(1)
                val drawH = (imgH * cropScale).toInt().coerceAtLeast(1)
                val dx = (originX + (boardW - drawW) * 0.5f).toInt()
                val dy = (originY + (boardH - drawH) * 0.5f).toInt()
                drawImage(
                    image = backgroundBitmap,
                    dstOffset = IntOffset(dx, dy),
                    dstSize = IntSize(drawW, drawH)
                )
                drawRect(
                    color = Color.Black.copy(alpha = 0.42f),
                    topLeft = Offset(originX, originY),
                    size = Size(boardW, boardH)
                )
            } else {
                val bgFill = when (theme.bgStyle) {
                    ThemeBgStyle.AMOLED_PURE -> Color.Black
                    ThemeBgStyle.PURE_LIGHT -> Color(0xFFF8FAFC)
                    else -> Color.Black.copy(alpha = 0.44f)
                }
                drawRect(
                    color = bgFill,
                    topLeft = Offset(originX, originY),
                    size = Size(boardW, boardH)
                )
            }

            // Matrix subtle grid lines
            val gridLineColor = theme.gridColor.copy(alpha = if (theme.isLight) 0.12f else 0.18f)
            for (c in 1 until GameConstants.COLS) {
                val x = originX + c * cellSize
                drawLine(gridLineColor, Offset(x, originY), Offset(x, originY + boardH), strokeWidth = 1f)
            }
            for (r in 1 until GameConstants.VISIBLE_ROWS) {
                val y = originY + r * cellSize
                drawLine(gridLineColor, Offset(originX, y), Offset(originX + boardW, y), strokeWidth = 1f)
            }

            // Danger top threshold glow when shield charges exist or high stack
            if (snapshot.timers.shieldCharges > 0) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            theme.shieldColor.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(originX, originY + cellSize * 0.1f),
                    end = Offset(originX + boardW, originY + cellSize * 0.1f),
                    strokeWidth = 3f
                )
            }

            // Locked / Seeded grid cells
            val grid = snapshot.visibleGrid
            for (r in grid.indices) {
                val row = grid[r]
                for (c in row.indices) {
                    val cell = row[c]
                    if (cell.isOccupied) {
                        drawMatrixCell(
                            cell = cell,
                            left = originX + c * cellSize,
                            top = originY + r * cellSize,
                            cellSize = cellSize,
                            theme = theme,
                            frameTick = snapshot.frameTick,
                            textMeasurer = textMeasurer
                        )
                    }
                }
            }

            // Ghost Piece preview
            val piece = snapshot.activePiece
            val ghostY = snapshot.ghostY
            if (piece != null && ghostY != null) {
                val pieceColor = theme.brickPalette[piece.type.colorIndex % theme.brickPalette.size]
                val offsets = piece.type.cells(piece.rotation)
                for ((dx, dy) in offsets) {
                    val gx = piece.x + dx
                    val gy = ghostY + dy - GameConstants.HIDDEN_ROWS
                    if (gy in 0 until GameConstants.VISIBLE_ROWS && gx in 0 until GameConstants.COLS) {
                        val inset = cellSize * 0.08f
                        drawRoundRect(
                            color = pieceColor.copy(alpha = 0.16f),
                            topLeft = Offset(originX + gx * cellSize + inset, originY + gy * cellSize + inset),
                            size = Size(cellSize - inset * 2, cellSize - inset * 2),
                            cornerRadius = CornerRadius(cellSize * 0.16f, cellSize * 0.16f)
                        )
                        drawRoundRect(
                            color = pieceColor.copy(alpha = 0.65f),
                            topLeft = Offset(originX + gx * cellSize + inset, originY + gy * cellSize + inset),
                            size = Size(cellSize - inset * 2, cellSize - inset * 2),
                            cornerRadius = CornerRadius(cellSize * 0.16f, cellSize * 0.16f),
                            style = Stroke(width = 1.6f)
                        )
                    }
                }
            }

            // Active falling piece
            if (piece != null) {
                for ((cx, cy, hasBonus) in piece.worldCells()) {
                    val vy = cy - GameConstants.HIDDEN_ROWS
                    if (vy in 0 until GameConstants.VISIBLE_ROWS && cx in 0 until GameConstants.COLS) {
                        val activeCell = GridCell(
                            kind = if (hasBonus) CellKind.BONUS_CRYSTAL else CellKind.NORMAL,
                            colorIndex = piece.type.colorIndex
                        )
                        drawMatrixCell(
                            cell = activeCell,
                            left = originX + cx * cellSize,
                            top = originY + vy * cellSize,
                            cellSize = cellSize,
                            theme = theme,
                            frameTick = snapshot.frameTick,
                            textMeasurer = textMeasurer
                        )
                    }
                }
            }

            // Line clear flashes
            for (flash in snapshot.lineFlashes) {
                val ratio = (flash.life / flash.maxLife).coerceIn(0f, 1f)
                drawRect(
                    color = flash.color.copy(alpha = ratio * 0.72f),
                    topLeft = Offset(originX, originY + flash.visibleRow * cellSize),
                    size = Size(boardW, cellSize)
                )
            }

            // Shockwaves
            for (sw in snapshot.shockwaves) {
                drawCircle(
                    color = sw.color.copy(alpha = sw.alpha.coerceIn(0f, 1f)),
                    radius = sw.radius * cellSize,
                    center = Offset(originX + sw.x * cellSize, originY + sw.y * cellSize),
                    style = Stroke(width = 4.5f)
                )
            }

            // Particles
            for (p in snapshot.particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                val px = originX + p.x * cellSize
                val py = originY + p.y * cellSize
                val pSize = p.size * cellSize
                rotate(degrees = p.rotation, pivot = Offset(px, py)) {
                    drawRect(
                        color = p.color.copy(alpha = alpha),
                        topLeft = Offset(px - pSize * 0.5f, py - pSize * 0.5f),
                        size = Size(pSize, pSize * 0.72f)
                    )
                }
            }

            // Floating popups
            for (pop in snapshot.popups) {
                val alpha = (pop.life / pop.maxLife).coerceIn(0f, 1f)
                val layout = textMeasurer.measure(
                    text = pop.text,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = pop.color.copy(alpha = alpha)
                    )
                )
                val px = (originX + pop.x * cellSize - layout.size.width * 0.5f)
                    .coerceIn(originX + 4f, originX + boardW - layout.size.width - 4f)
                val py = (originY + pop.y * cellSize).coerceIn(originY + 6f, originY + boardH - 26f)
                drawText(textLayoutResult = layout, topLeft = Offset(px, py))
            }
        }

        // Crisp neon border around matrix
        drawRoundRect(
            color = theme.borderGlow.copy(alpha = 0.75f + 0.15f * sin(bgPhase * 6.28f)),
            topLeft = Offset(originX, originY),
            size = Size(boardW, boardH),
            cornerRadius = CornerRadius(14f, 14f),
            style = Stroke(width = 2.6f)
        )
    }
}

private fun DrawScope.drawMatrixCell(
    cell: GridCell,
    left: Float,
    top: Float,
    cellSize: Float,
    theme: GameTheme,
    frameTick: Long,
    textMeasurer: TextMeasurer
) {
    val inset = (cellSize * 0.055f).coerceAtLeast(1f)
    val cLeft = left + inset
    val cTop = top + inset
    val cSize = (cellSize - inset * 2).coerceAtLeast(4f)
    val corner = CornerRadius(cSize * 0.18f, cSize * 0.18f)

    val baseColor = when (cell.kind) {
        CellKind.CORRUPTED -> theme.accentTertiary
        CellKind.ARMOR -> theme.armorColor
        CellKind.EXPLOSIVE -> theme.explosiveColor
        CellKind.BONUS_CRYSTAL -> theme.bonusColor
        CellKind.GARBAGE -> Color(0xFF475569)
        else -> theme.brickPalette[cell.colorIndex % theme.brickPalette.size]
    }

    val pulse = if (cell.kind == CellKind.BONUS_CRYSTAL || cell.kind == CellKind.EXPLOSIVE || cell.kind == CellKind.CORRUPTED) {
        0.84f + 0.16f * sin(frameTick * 0.12f)
    } else 1f

    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(baseColor.copy(alpha = 0.96f * pulse), baseColor.copy(alpha = 0.6f * pulse)),
            startY = cTop,
            endY = cTop + cSize
        ),
        topLeft = Offset(cLeft, cTop),
        size = Size(cSize, cSize),
        cornerRadius = corner
    )

    if (cell.hitFlash > 0.05f) {
        drawRoundRect(
            color = Color.White.copy(alpha = cell.hitFlash * 0.65f),
            topLeft = Offset(cLeft, cTop),
            size = Size(cSize, cSize),
            cornerRadius = corner
        )
    }

    // Specular highlight
    drawRoundRect(
        color = Color.White.copy(alpha = 0.34f),
        topLeft = Offset(cLeft + cSize * 0.12f, cTop + cSize * 0.1f),
        size = Size(cSize * 0.76f, (cSize * 0.18f).coerceAtLeast(2f)),
        cornerRadius = CornerRadius(2f, 2f)
    )

    drawRoundRect(
        color = if (cell.kind == CellKind.ARMOR) Color.White.copy(alpha = 0.55f) else baseColor,
        topLeft = Offset(cLeft, cTop),
        size = Size(cSize, cSize),
        cornerRadius = corner,
        style = Stroke(width = if (cell.kind == CellKind.ARMOR) 2.2f else 1.2f)
    )

    when (cell.kind) {
        CellKind.BONUS_CRYSTAL -> {
            val layout = textMeasurer.measure(
                text = "★",
                style = TextStyle(fontSize = (cSize * 0.45f).coerceIn(8f, 16f).sp, color = Color(0xFF0A0D18), fontWeight = FontWeight.Bold)
            )
            drawText(
                layout,
                topLeft = Offset(
                    cLeft + (cSize - layout.size.width) * 0.5f,
                    cTop + (cSize - layout.size.height) * 0.5f
                )
            )
        }
        CellKind.EXPLOSIVE -> {
            val layout = textMeasurer.measure(
                text = "✦",
                style = TextStyle(fontSize = (cSize * 0.42f).coerceIn(8f, 15f).sp, color = Color.White, fontWeight = FontWeight.Bold)
            )
            drawText(
                layout,
                topLeft = Offset(
                    cLeft + (cSize - layout.size.width) * 0.5f,
                    cTop + (cSize - layout.size.height) * 0.5f
                )
            )
        }
        CellKind.ARMOR -> {
            drawCircle(Color.White.copy(alpha = 0.55f), radius = (cSize * 0.09f).coerceAtLeast(1.5f), center = Offset(cLeft + cSize * 0.25f, cTop + cSize * 0.25f))
            drawCircle(Color.White.copy(alpha = 0.55f), radius = (cSize * 0.09f).coerceAtLeast(1.5f), center = Offset(cLeft + cSize * 0.75f, cTop + cSize * 0.75f))
        }
        CellKind.CORRUPTED -> {
            drawLine(
                color = Color.Black.copy(alpha = 0.6f),
                start = Offset(cLeft + cSize * 0.2f, cTop + cSize * 0.2f),
                end = Offset(cLeft + cSize * 0.8f, cTop + cSize * 0.8f),
                strokeWidth = 1.6f
            )
        }
        else -> Unit
    }
}

@Composable
fun MiniTetrominoCanvas(
    type: TetrominoType?,
    theme: GameTheme,
    dimmed: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (type == null) return@Canvas
        val cells = type.cells(0)
        val minX = cells.minOf { it.first }
        val maxX = cells.maxOf { it.first }
        val minY = cells.minOf { it.second }
        val maxY = cells.maxOf { it.second }
        val spanW = (maxX - minX + 1).coerceAtLeast(1)
        val spanH = (maxY - minY + 1).coerceAtLeast(1)

        val cell = minOf(size.width / (spanW + 0.6f), size.height / (spanH + 0.6f))
        val totalW = spanW * cell
        val totalH = spanH * cell
        val startX = (size.width - totalW) * 0.5f
        val startY = (size.height - totalH) * 0.5f
        val col = theme.brickPalette[type.colorIndex % theme.brickPalette.size]
            .copy(alpha = if (dimmed) 0.4f else 0.96f)

        for ((dx, dy) in cells) {
            val left = startX + (dx - minX) * cell + 1f
            val top = startY + (dy - minY) * cell + 1f
            val sz = (cell - 2f).coerceAtLeast(3f)
            drawRoundRect(
                color = col,
                topLeft = Offset(left, top),
                size = Size(sz, sz),
                cornerRadius = CornerRadius(sz * 0.2f, sz * 0.2f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = if (dimmed) 0.15f else 0.35f),
                topLeft = Offset(left + 1f, top + 1f),
                size = Size(sz - 2f, (sz * 0.22f).coerceAtLeast(1.5f)),
                cornerRadius = CornerRadius(1.5f, 1.5f)
            )
        }
    }
}
