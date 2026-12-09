package re.ekho.gaming.jungleblast.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.jungleblast.engine.BOARD_SIZE
import re.ekho.gaming.jungleblast.engine.BoardCellState
import re.ekho.gaming.jungleblast.engine.CellKind
import re.ekho.gaming.jungleblast.engine.GameRenderSnapshot
import re.ekho.gaming.jungleblast.engine.TrayPieceState
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

fun jungleTileColor(colorIndex: Int, theme: GameTheme): Color = when ((colorIndex % 6 + 6) % 6) {
    0 -> theme.accentPrimary
    1 -> theme.accentSecondary
    2 -> theme.highlightGold
    3 -> theme.accentTertiary
    4 -> lerp(theme.accentPrimary, theme.highlightGold, 0.45f)
    else -> lerp(theme.accentSecondary, theme.accentTertiary, 0.45f)
}

@Composable
fun BoardArenaCanvas(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    ghostCells: List<Pair<Int, Int>>,
    ghostValid: Boolean,
    ghostColorIndex: Int,
    previewRows: Set<Int>,
    previewCols: Set<Int>,
    bombTargetMode: Boolean,
    bombHoverCell: Pair<Int, Int>?,
    pulsePhase: Float,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.fillMaxSize()) {
        val boardPx = min(size.width, size.height)
        val cellPx = boardPx / BOARD_SIZE
        val pad = cellPx * 0.065f
        val tileSize = cellPx - pad * 2f

        val shakeX = if (snapshot.shakeIntensity > 0.01f) {
            sin(pulsePhase * 42f) * snapshot.shakeIntensity * 7f
        } else 0f
        val shakeY = if (snapshot.shakeIntensity > 0.01f) {
            cos(pulsePhase * 37f) * snapshot.shakeIntensity * 7f
        } else 0f

        val originX = (size.width - boardPx) * 0.5f + shakeX
        val originY = (size.height - boardPx) * 0.5f + shakeY

        // Board backdrop
        drawRoundRect(
            color = theme.surfaceCard.copy(alpha = 0.92f),
            topLeft = Offset(originX - 6f, originY - 6f),
            size = Size(boardPx + 12f, boardPx + 12f),
            cornerRadius = CornerRadius(24f, 24f)
        )

        backgroundBitmap?.let { bmp ->
            drawImage(
                image = bmp,
                dstOffset = androidx.compose.ui.unit.IntOffset(originX.toInt(), originY.toInt()),
                dstSize = IntSize(boardPx.toInt(), boardPx.toInt()),
                alpha = 0.22f
            )
        }

        // Empty cells & subtle checkerboard
        val ghostSet = ghostCells.toSet()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val x = originX + c * cellPx + pad
                val y = originY + r * cellPx + pad
                val isLightQuad = ((r / 4) + (c / 4)) % 2 == 0
                val emptyBg = if (isLightQuad) {
                    theme.bgBottom.copy(alpha = 0.58f)
                } else {
                    theme.bgTop.copy(alpha = 0.72f)
                }
                drawRoundRect(
                    color = emptyBg,
                    topLeft = Offset(x, y),
                    size = Size(tileSize, tileSize),
                    cornerRadius = CornerRadius(tileSize * 0.22f, tileSize * 0.22f)
                )
                drawRoundRect(
                    color = theme.cardBorder.copy(alpha = 0.35f),
                    topLeft = Offset(x, y),
                    size = Size(tileSize, tileSize),
                    cornerRadius = CornerRadius(tileSize * 0.22f, tileSize * 0.22f),
                    style = Stroke(width = 1.2f)
                )

                val cell = snapshot.grid[r][c]
                if (cell.isFilled) {
                    val base = jungleTileColor(cell.colorIndex, theme)
                    val highlighted = (r in previewRows || c in previewCols)
                    drawJungleBlockCell(
                        x = x,
                        y = y,
                        tileSize = tileSize,
                        baseColor = base,
                        cell = cell,
                        theme = theme,
                        highlightedForClear = highlighted,
                        pulsePhase = pulsePhase
                    )
                } else if ((c to r) in ghostSet) {
                    val ghostColor = if (ghostValid) {
                        jungleTileColor(ghostColorIndex, theme)
                    } else {
                        Color(0xFFEF4444)
                    }
                    drawRoundRect(
                        color = ghostColor.copy(alpha = if (ghostValid) 0.44f else 0.32f),
                        topLeft = Offset(x, y),
                        size = Size(tileSize, tileSize),
                        cornerRadius = CornerRadius(tileSize * 0.22f, tileSize * 0.22f)
                    )
                    drawRoundRect(
                        color = ghostColor.copy(alpha = 0.92f),
                        topLeft = Offset(x, y),
                        size = Size(tileSize, tileSize),
                        cornerRadius = CornerRadius(tileSize * 0.22f, tileSize * 0.22f),
                        style = Stroke(width = 2.6f)
                    )
                }
            }
        }

        // Full row / column gold-shimmer clear preview
        val previewAlpha = 0.28f + 0.14f * sin(pulsePhase * 8f)
        previewRows.forEach { r ->
            val y = originY + r * cellPx + 2f
            drawRoundRect(
                color = theme.highlightGold.copy(alpha = previewAlpha),
                topLeft = Offset(originX + 2f, y),
                size = Size(boardPx - 4f, cellPx - 4f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = theme.highlightGold.copy(alpha = 0.85f),
                topLeft = Offset(originX + 2f, y),
                size = Size(boardPx - 4f, cellPx - 4f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = 2.4f)
            )
        }
        previewCols.forEach { c ->
            val x = originX + c * cellPx + 2f
            drawRoundRect(
                color = theme.highlightGold.copy(alpha = previewAlpha),
                topLeft = Offset(x, originY + 2f),
                size = Size(cellPx - 4f, boardPx - 4f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = theme.highlightGold.copy(alpha = 0.85f),
                topLeft = Offset(x, originY + 2f),
                size = Size(cellPx - 4f, boardPx - 4f),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(width = 2.4f)
            )
        }

        // Coco bomb 3x3 target reticle
        if (bombTargetMode) {
            drawRoundRect(
                color = theme.highlightGold.copy(alpha = 0.45f + 0.25f * sin(pulsePhase * 7f)),
                topLeft = Offset(originX - 4f, originY - 4f),
                size = Size(boardPx + 8f, boardPx + 8f),
                cornerRadius = CornerRadius(24f, 24f),
                style = Stroke(width = 4f)
            )
            bombHoverCell?.let { (hc, hr) ->
                val minC = (hc - 1).coerceAtLeast(0)
                val maxC = (hc + 1).coerceAtMost(BOARD_SIZE - 1)
                val minR = (hr - 1).coerceAtLeast(0)
                val maxR = (hr + 1).coerceAtMost(BOARD_SIZE - 1)
                drawRoundRect(
                    color = theme.highlightGold.copy(alpha = 0.32f),
                    topLeft = Offset(originX + minC * cellPx, originY + minR * cellPx),
                    size = Size((maxC - minC + 1) * cellPx, (maxR - minR + 1) * cellPx),
                    cornerRadius = CornerRadius(16f, 16f)
                )
            }
        }

        // Shockwaves
        snapshot.shockwaves.forEach { sw ->
            drawCircle(
                color = sw.color.copy(alpha = sw.alpha * 0.72f),
                radius = sw.radius * cellPx,
                center = Offset(originX + sw.x * cellPx, originY + sw.y * cellPx),
                style = Stroke(width = 4.5f)
            )
        }

        // Particles
        snapshot.particles.forEach { p ->
            drawCircle(
                color = p.color.copy(alpha = p.alpha),
                radius = max(2.2f, p.radius * (cellPx / 48f)),
                center = Offset(originX + p.x * cellPx, originY + p.y * cellPx)
            )
        }

        // Popups
        snapshot.popups.forEach { pop ->
            drawFloatingText(
                textMeasurer = textMeasurer,
                text = pop.text,
                center = Offset(originX + pop.x * cellPx, originY + pop.y * cellPx),
                color = pop.color.copy(alpha = pop.alpha)
            )
        }
    }
}

private fun DrawScope.drawJungleBlockCell(
    x: Float,
    y: Float,
    tileSize: Float,
    baseColor: Color,
    cell: BoardCellState,
    theme: GameTheme,
    highlightedForClear: Boolean,
    pulsePhase: Float
) {
    val effectiveColor = when (cell.kind) {
        CellKind.VINE_BLOCK -> lerp(baseColor, Color(0xFF15803D), 0.35f)
        CellKind.GEM_BLOCK -> lerp(theme.accentSecondary, Color(0xFF10B981), 0.35f)
        CellKind.RELIC_BOMB -> theme.highlightGold
        CellKind.STONE_BLOCK -> Color(0xFF475569)
        else -> baseColor
    }
    val tintColor = if (highlightedForClear) {
        lerp(effectiveColor, Color.White, 0.32f)
    } else {
        effectiveColor
    }

    // Shadow
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(x + 1.5f, y + 3f),
        size = Size(tileSize, tileSize),
        cornerRadius = CornerRadius(tileSize * 0.22f, tileSize * 0.22f)
    )

    // Beveled block body
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(lerp(tintColor, Color.White, 0.22f), tintColor, lerp(tintColor, Color.Black, 0.22f)),
            start = Offset(x, y),
            end = Offset(x + tileSize, y + tileSize)
        ),
        topLeft = Offset(x, y),
        size = Size(tileSize, tileSize),
        cornerRadius = CornerRadius(tileSize * 0.22f, tileSize * 0.22f)
    )

    // Top inner specular sheen
    drawRoundRect(
        color = Color.White.copy(alpha = 0.28f),
        topLeft = Offset(x + tileSize * 0.12f, y + tileSize * 0.08f),
        size = Size(tileSize * 0.76f, tileSize * 0.24f),
        cornerRadius = CornerRadius(tileSize * 0.12f, tileSize * 0.12f)
    )

    // Special block emblem
    val cx = x + tileSize * 0.5f
    val cy = y + tileSize * 0.5f
    when (cell.kind) {
        CellKind.VINE_BLOCK -> {
            val leaf = Path().apply {
                moveTo(x + tileSize * 0.14f, y + tileSize * 0.82f)
                quadraticTo(cx, y + tileSize * 0.34f, x + tileSize * 0.86f, y + tileSize * 0.18f)
            }
            drawPath(leaf, color = Color(0xFFA7F3D0).copy(alpha = 0.75f), style = Stroke(width = tileSize * 0.1f))
        }
        CellKind.GEM_BLOCK -> {
            val r = tileSize * 0.28f
            val diamond = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r, cy)
                lineTo(cx, cy + r)
                lineTo(cx - r, cy)
                close()
            }
            drawPath(diamond, color = Color(0xFFECFDF5))
            drawPath(diamond, color = Color(0xFF065F46), style = Stroke(width = 2f))
        }
        CellKind.RELIC_BOMB -> {
            val pulse = 1f + 0.12f * sin(pulsePhase * 6f)
            drawCircle(
                color = Color(0xFF78350F),
                radius = tileSize * 0.25f * pulse,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFFFEF08A),
                radius = tileSize * 0.11f * pulse,
                center = Offset(cx, cy)
            )
        }
        CellKind.STONE_BLOCK -> {
            val inset = tileSize * 0.18f
            drawRoundRect(
                color = Color(0xFFE2E8F0).copy(alpha = 0.72f),
                topLeft = Offset(x + inset, y + inset),
                size = Size(tileSize - inset * 2f, tileSize - inset * 2f),
                cornerRadius = CornerRadius(tileSize * 0.1f, tileSize * 0.1f),
                style = Stroke(width = tileSize * 0.09f)
            )
            drawCircle(
                color = Color(0xFF22C55E).copy(alpha = 0.9f),
                radius = tileSize * 0.10f,
                center = Offset(cx, cy)
            )
        }
        else -> Unit
    }

    drawRoundRect(
        color = if (highlightedForClear) theme.highlightGold else Color.White.copy(alpha = 0.22f),
        topLeft = Offset(x, y),
        size = Size(tileSize, tileSize),
        cornerRadius = CornerRadius(tileSize * 0.22f, tileSize * 0.22f),
        style = Stroke(width = if (highlightedForClear) 2.5f else 1.2f)
    )
}

private fun DrawScope.drawFloatingText(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    color: Color
) {
    val result = textMeasurer.measure(
        text = text,
        style = TextStyle(
            color = color,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold
        )
    )
    drawText(
        textLayoutResult = result,
        topLeft = Offset(
            (center.x - result.size.width * 0.5f).coerceIn(4f, size.width - result.size.width - 4f),
            (center.y - result.size.height * 0.5f).coerceIn(4f, size.height - result.size.height - 4f)
        )
    )
}

@Composable
fun TrayPieceCanvas(
    piece: TrayPieceState,
    theme: GameTheme,
    boxSize: Dp = 74.dp,
    alpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    val tileColor = jungleTileColor(piece.colorIndex, theme)
    Canvas(modifier = modifier.size(boxSize)) {
        val maxDim = max(piece.width, piece.height).coerceAtLeast(1)
        val gridDim = max(maxDim, 4)
        val cellPx = size.minDimension / gridDim
        val pad = cellPx * 0.08f
        val tileSize = cellPx - pad * 2f

        val offsetX = (size.width - piece.width * cellPx) * 0.5f
        val offsetY = (size.height - piece.height * cellPx) * 0.5f

        for ((dc, dr) in piece.cells) {
            val x = offsetX + dc * cellPx + pad
            val y = offsetY + dr * cellPx + pad
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        lerp(tileColor, Color.White, 0.22f).copy(alpha = alpha),
                        tileColor.copy(alpha = alpha)
                    ),
                    start = Offset(x, y),
                    end = Offset(x + tileSize, y + tileSize)
                ),
                topLeft = Offset(x, y),
                size = Size(tileSize, tileSize),
                cornerRadius = CornerRadius(tileSize * 0.24f, tileSize * 0.24f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f * alpha),
                topLeft = Offset(x, y),
                size = Size(tileSize, tileSize),
                cornerRadius = CornerRadius(tileSize * 0.24f, tileSize * 0.24f),
                style = Stroke(width = 1.2f)
            )
        }
    }
}
