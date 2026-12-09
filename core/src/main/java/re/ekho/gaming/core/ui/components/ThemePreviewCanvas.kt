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
