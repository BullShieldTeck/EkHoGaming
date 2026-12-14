package re.ekho.gaming.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import re.ekho.gaming.core.ui.theme.GameTheme

enum class ThemePreviewStyle {
    ASTRASTACK,
    PRISMBREAK,
    PACNOVA,
    JUNGLEBLAST,
    VIPERFLUX,
    ORBSTRIKE,
    FUSE2048,
    STARVANGUARD,
    SKYWING,
    REXDASH,
    GRIDDUEL,
    CROWNCHECKERS,
    POOLNOVA,
    GENERIC
}

@Composable
fun CoreThemeMiniPreviewCanvas(
    themeItem: GameTheme,
    previewStyle: ThemePreviewStyle = ThemePreviewStyle.GENERIC,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(82.dp)
) {
    Canvas(
        modifier = modifier.clip(RoundedCornerShape(12.dp))
    ) {
        drawThemeBackground(theme = themeItem, phase = 0.35f, intensity = 1f)
        val palette = themeItem.brickPalette
        if (previewStyle == ThemePreviewStyle.PRISMBREAK) {
            val brickW = (size.width - 48f) / 5f
            palette.forEachIndexed { idx, col ->
                drawRoundRect(
                    color = col,
                    topLeft = Offset(16f + idx * (brickW + 4f), 14f),
                    size = Size(brickW, 14f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
            drawCircle(
                color = themeItem.ballGlow,
                radius = 7f,
                center = Offset(size.width * 0.62f, 46f)
            )
            drawCircle(
                color = themeItem.ballCore,
                radius = 4.5f,
                center = Offset(size.width * 0.62f, 46f)
            )
            drawRoundRect(
                color = themeItem.paddleEdge,
                topLeft = Offset(size.width * 0.36f, size.height - 16f),
                size = Size(size.width * 0.28f, 8f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        } else if (previewStyle == ThemePreviewStyle.PACNOVA) {
            val wallColor = palette.getOrElse(0) { themeItem.accentPrimary }
            val corridorH = size.height * 0.56f
            val topWallY = 12f
            val botWallY = topWallY + corridorH + 8f
            drawRoundRect(
                color = wallColor.copy(alpha = 0.42f),
                topLeft = Offset(14f, topWallY),
                size = Size(size.width - 28f, 6f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawRoundRect(
                color = wallColor.copy(alpha = 0.42f),
                topLeft = Offset(14f, botWallY),
                size = Size(size.width - 28f, 6f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            val cy = topWallY + 6f + corridorH * 0.5f
            val pacX = size.width * 0.24f
            drawCircle(
                color = Color(0xFFFACC15),
                radius = 12f,
                center = Offset(pacX, cy)
            )
            drawArc(
                color = Color(0xFFFACC15),
                startAngle = 32f,
                sweepAngle = 296f,
                useCenter = true,
                topLeft = Offset(pacX - 12f, cy - 12f),
                size = Size(24f, 24f)
            )
            for (i in 1..3) {
                val px = pacX + 20f + i * 16f
                drawCircle(
                    color = if (i == 3) themeItem.highlightGold else Color.White.copy(alpha = 0.85f),
                    radius = if (i == 3) 4.8f else 2.6f,
                    center = Offset(px, cy)
                )
            }
            val gx = size.width * 0.80f
            val ghostCol = palette.getOrElse(1) { themeItem.accentSecondary }
            drawCircle(color = ghostCol, radius = 10.5f, center = Offset(gx, cy - 2f))
            drawRoundRect(
                color = ghostCol,
                topLeft = Offset(gx - 10.5f, cy - 2f),
                size = Size(21f, 12f),
                cornerRadius = CornerRadius(3f, 3f)
            )
            drawCircle(color = Color.White, radius = 2.6f, center = Offset(gx - 3.5f, cy - 3f))
            drawCircle(color = Color.White, radius = 2.6f, center = Offset(gx + 3.5f, cy - 3f))
        } else if (previewStyle == ThemePreviewStyle.JUNGLEBLAST) {
            val cell = 12f
            val gap = 2.2f
            val step = cell + gap
            val startX = (size.width - step * 6f) * 0.5f
            val startY = 12f
            for (r in 0..3) {
                for (c in 0..5) {
                    val x = startX + c * step
                    val y = startY + r * step
                    val filled = (r == 2) || (r == 0 && c in listOf(0, 1, 3, 4)) ||
                        (r == 1 && c in listOf(1, 2, 4, 5)) || (r == 3 && c in listOf(0, 2, 3))
                    if (filled) {
                        val col = if (r == 2) {
                            themeItem.highlightGold
                        } else {
                            palette[(r + c) % palette.size]
                        }
                        drawRoundRect(
                            color = col,
                            topLeft = Offset(x, y),
                            size = Size(cell, cell),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    } else {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.08f),
                            topLeft = Offset(x, y),
                            size = Size(cell, cell),
                            cornerRadius = CornerRadius(3f, 3f)
                        )
                    }
                }
            }
        } else if (previewStyle == ThemePreviewStyle.VIPERFLUX) {
            val seg = 11f
            val step = 13f
            val baseY = size.height * 0.56f
            val snakePoints = listOf(
                0.18f to baseY,
                0.18f + step / size.width to baseY,
                0.18f + (step * 2f) / size.width to baseY,
                0.18f + (step * 3f) / size.width to baseY,
                0.18f + (step * 3f) / size.width to baseY - step,
                0.18f + (step * 4f) / size.width to baseY - step,
                0.18f + (step * 5f) / size.width to baseY - step
            )
            val bodyCol = palette.getOrElse(0) { themeItem.accentPrimary }
            snakePoints.forEachIndexed { idx, (fx, py) ->
                val px = size.width * fx
                val isHead = idx == snakePoints.lastIndex
                drawRoundRect(
                    color = if (isHead) themeItem.highlightGold else bodyCol.copy(alpha = 0.65f + idx * 0.05f),
                    topLeft = Offset(px, py),
                    size = Size(seg, seg),
                    cornerRadius = CornerRadius(3.5f, 3.5f)
                )
            }
            val foodX = size.width * 0.78f
            drawCircle(color = themeItem.accentSecondary.copy(alpha = 0.35f), radius = 10f, center = Offset(foodX, baseY - step + 5f))
            drawCircle(color = themeItem.accentSecondary, radius = 5.5f, center = Offset(foodX, baseY - step + 5f))
        } else if (previewStyle == ThemePreviewStyle.ORBSTRIKE) {
            val r = 8.5f
            val cols = 7
            val startX = (size.width - cols * (r * 2.15f)) * 0.5f + r
            for (row in 0..1) {
                for (c in 0 until cols) {
                    val cx = startX + c * (r * 2.15f) + (if (row == 1) r * 0.9f else 0f)
                    val cy = 16f + row * (r * 1.85f)
                    val orbCol = palette[(row * 2 + c) % palette.size]
                    drawCircle(color = orbCol, radius = r, center = Offset(cx, cy))
                    drawCircle(color = Color.White.copy(alpha = 0.45f), radius = r * 0.32f, center = Offset(cx - r * 0.3f, cy - r * 0.3f))
                }
            }
            val shooterX = size.width * 0.5f
            val shooterY = size.height - 14f
            drawCircle(color = themeItem.accentPrimary, radius = 8f, center = Offset(shooterX, shooterY))
            drawCircle(color = themeItem.highlightGold, radius = 3.5f, center = Offset(shooterX + 14f, shooterY - 14f))
        } else if (previewStyle == ThemePreviewStyle.FUSE2048) {
            val tile = 14f
            val gap = 3f
            val step = tile + gap
            val startX = (size.width - step * 4f) * 0.5f
            val startY = 10f
            for (r in 0..3) {
                for (c in 0..3) {
                    val x = startX + c * step
                    val y = startY + r * step
                    val active = (r == 0 && c in 0..2) || (r == 1 && c in 1..3) || (r == 2 && c == 2) || (r == 3 && c in 0..1)
                    val col = if (active) palette[(r + c * 2) % palette.size] else Color.White.copy(alpha = 0.08f)
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(x, y),
                        size = Size(tile, tile),
                        cornerRadius = CornerRadius(3.5f, 3.5f)
                    )
                }
            }
        } else if (previewStyle == ThemePreviewStyle.STARVANGUARD) {
            val invCol = palette.getOrElse(1) { themeItem.accentSecondary }
            val cols = 5
            val span = (size.width - 56f) / (cols - 1).coerceAtLeast(1)
            for (c in 0 until cols) {
                val ix = 28f + c * span
                drawRoundRect(
                    color = invCol,
                    topLeft = Offset(ix - 8f, 14f + (c % 2) * 8f),
                    size = Size(16f, 9f),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
            val shipX = size.width * 0.5f
            val shipY = size.height - 14f
            drawRoundRect(
                color = themeItem.accentPrimary,
                topLeft = Offset(shipX - 12f, shipY - 4f),
                size = Size(24f, 8f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = themeItem.highlightGold,
                topLeft = Offset(shipX - 2f, shipY - 26f),
                size = Size(4f, 14f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        } else if (previewStyle == ThemePreviewStyle.SKYWING) {
            val pillarCol = palette.getOrElse(0) { themeItem.accentPrimary }
            drawRoundRect(color = pillarCol, topLeft = Offset(size.width * 0.56f, 0f), size = Size(18f, 26f), cornerRadius = CornerRadius(4f, 4f))
            drawRoundRect(color = pillarCol, topLeft = Offset(size.width * 0.56f, 48f), size = Size(18f, size.height - 48f), cornerRadius = CornerRadius(4f, 4f))
            drawCircle(color = themeItem.highlightGold, radius = 9f, center = Offset(size.width * 0.28f, size.height * 0.48f))
            drawCircle(color = Color.White, radius = 2.8f, center = Offset(size.width * 0.30f, size.height * 0.45f))
        } else if (previewStyle == ThemePreviewStyle.REXDASH) {
            val groundY = size.height - 16f
            drawLine(color = themeItem.accentPrimary.copy(alpha = 0.7f), start = Offset(12f, groundY), end = Offset(size.width - 12f, groundY), strokeWidth = 3f)
            drawRoundRect(color = themeItem.highlightGold, topLeft = Offset(size.width * 0.20f, groundY - 22f), size = Size(16f, 22f), cornerRadius = CornerRadius(4f, 4f))
            val cacCol = palette.getOrElse(2) { themeItem.accentSecondary }
            drawRoundRect(color = cacCol, topLeft = Offset(size.width * 0.66f, groundY - 18f), size = Size(10f, 18f), cornerRadius = CornerRadius(3f, 3f))
            drawRoundRect(color = cacCol, topLeft = Offset(size.width * 0.74f, groundY - 12f), size = Size(8f, 12f), cornerRadius = CornerRadius(2.5f, 2.5f))
        } else if (previewStyle == ThemePreviewStyle.GRIDDUEL) {
            val cell = 16f
            val step = cell + 3f
            val sx = (size.width - step * 3f) * 0.5f
            val sy = (size.height - step * 3f) * 0.5f
            for (r in 0..2) {
                for (c in 0..2) {
                    val x = sx + c * step
                    val y = sy + r * step
                    drawRoundRect(color = Color.White.copy(alpha = 0.1f), topLeft = Offset(x, y), size = Size(cell, cell), cornerRadius = CornerRadius(3f, 3f))
                    if ((r + c) % 2 == 0) {
                        drawCircle(color = themeItem.accentPrimary, radius = 4.5f, center = Offset(x + cell * 0.5f, y + cell * 0.5f))
                    } else if (r == 0 && c == 1 || r == 2 && c == 1) {
                        drawCircle(color = themeItem.accentSecondary, radius = 4.5f, center = Offset(x + cell * 0.5f, y + cell * 0.5f))
                    }
                }
            }
        } else if (previewStyle == ThemePreviewStyle.CROWNCHECKERS) {
            val sq = 13f
            val sx = (size.width - sq * 6f) * 0.5f
            val sy = 10f
            for (r in 0..3) {
                for (c in 0..5) {
                    val dark = (r + c) % 2 == 1
                    val x = sx + c * sq
                    val y = sy + r * sq
                    drawRect(color = if (dark) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.14f), topLeft = Offset(x, y), size = Size(sq, sq))
                    if (dark && r == 0) drawCircle(color = themeItem.explosiveColor, radius = 4.2f, center = Offset(x + sq * 0.5f, y + sq * 0.5f))
                    if (dark && r == 3) drawCircle(color = themeItem.highlightGold, radius = 4.2f, center = Offset(x + sq * 0.5f, y + sq * 0.5f))
                }
            }
        } else if (previewStyle == ThemePreviewStyle.POOLNOVA) {
            drawRoundRect(color = Color(0xFF065F46), topLeft = Offset(18f, 10f), size = Size(size.width - 36f, size.height - 20f), cornerRadius = CornerRadius(10f, 10f))
            drawCircle(color = Color(0xFFFACC15), radius = 7f, center = Offset(size.width * 0.36f, size.height * 0.42f))
            drawCircle(color = Color(0xFFEF4444), radius = 7f, center = Offset(size.width * 0.52f, size.height * 0.38f))
            drawCircle(color = Color(0xFF111827), radius = 7f, center = Offset(size.width * 0.64f, size.height * 0.54f))
            drawCircle(color = Color.White, radius = 6.5f, center = Offset(size.width * 0.25f, size.height * 0.58f))
        } else {
            val cell = 14f
            val gap = 2f
            val step = cell + gap
            fun drawBlock(gx: Float, gy: Float, col: Color) {
                drawRoundRect(
                    color = col,
                    topLeft = Offset(gx, gy),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(3.5f, 3.5f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.3f),
                    topLeft = Offset(gx + 2.5f, gy + 2f),
                    size = Size(cell - 5f, 3.2f),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }
            val iCol = palette.getOrElse(0) { themeItem.accentPrimary }
            for (i in 0..3) {
                drawBlock(20f + i * step, size.height - 22f, iCol)
            }
            val tCol = palette.getOrElse(1) { themeItem.accentSecondary }
            val cx = size.width * 0.48f
            drawBlock(cx, 18f, tCol)
            drawBlock(cx - step, 18f + step, tCol)
            drawBlock(cx, 18f + step, tCol)
            drawBlock(cx + step, 18f + step, tCol)

            val lCol = palette.getOrElse(2) { themeItem.highlightGold }
            val rx = size.width * 0.76f
            drawBlock(rx, 24f, lCol)
            drawBlock(rx, 24f + step, lCol)
            drawBlock(rx, 24f + step * 2f, lCol)
            drawBlock(rx + step, 24f + step * 2f, lCol)

            val oCol = palette.getOrElse(3) { themeItem.accentTertiary }
            drawRoundRect(
                color = oCol.copy(alpha = 0.35f),
                topLeft = Offset(24f, 18f),
                size = Size(cell * 2f + gap, cell * 2f + gap),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
    }
}
