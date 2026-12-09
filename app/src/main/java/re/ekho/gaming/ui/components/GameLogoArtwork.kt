package re.ekho.gaming.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import re.ekho.gaming.core.hub.EkHoGameDefinition

@Composable
fun GameLogoArtwork(
    game: EkHoGameDefinition,
    modifier: Modifier = Modifier
) {
    val accentPrimary = Color(game.accentPrimaryHex)
    val accentSecondary = Color(game.accentSecondaryHex)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF070C1B),
        border = BorderStroke(1.5.dp, accentPrimary.copy(alpha = 0.65f))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF0A1026), Color(0xFF040712)),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )

            when (game.id) {
                "astrastack" -> {
                    // Faint matrix grid lines for immediate Tetris recognition
                    val step = w / 5f
                    for (i in 1..4) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.06f),
                            start = Offset(i * step, 0f),
                            end = Offset(i * step, h),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.06f),
                            start = Offset(0f, i * step),
                            end = Offset(w, i * step),
                            strokeWidth = 1f
                        )
                    }

                    val cell = w * 0.165f
                    val gap = w * 0.018f
                    val unit = cell + gap
                    fun drawBlock(gx: Float, gy: Float, color: Color, alpha: Float = 1f) {
                        drawRoundRect(
                            color = color.copy(alpha = alpha),
                            topLeft = Offset(gx, gy),
                            size = Size(cell, cell),
                            cornerRadius = CornerRadius(cell * 0.24f, cell * 0.24f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.35f * alpha),
                            topLeft = Offset(gx + cell * 0.14f, gy + cell * 0.12f),
                            size = Size(cell * 0.72f, cell * 0.2f),
                            cornerRadius = CornerRadius(cell * 0.1f, cell * 0.1f)
                        )
                    }

                    val baseY = h * 0.77f
                    val leftX = w * 0.10f

                    // Bottom cyan I-piece
                    val cyan = Color(0xFF00F0FF)
                    for (i in 0..3) {
                        drawBlock(leftX + i * unit, baseY, cyan)
                    }
                    // Gold/Orange L-piece
                    val gold = Color(0xFFFFB703)
                    drawBlock(leftX + 4 * unit, baseY, gold)
                    drawBlock(leftX + 4 * unit, baseY - unit, gold)
                    drawBlock(leftX + 3 * unit, baseY - unit, gold)

                    // Emerald square on left
                    val emerald = Color(0xFF10B981)
                    drawBlock(leftX, baseY - unit, emerald)
                    drawBlock(leftX + unit, baseY - unit, emerald)

                    // Ghost landing preview for falling T-tetromino
                    val pink = Color(0xFFFF2E93)
                    val tCenterX = leftX + 2 * unit
                    val ghostY = baseY - 2 * unit
                    drawRoundRect(
                        color = pink.copy(alpha = 0.38f),
                        topLeft = Offset(tCenterX - unit, ghostY),
                        size = Size(cell, cell),
                        cornerRadius = CornerRadius(cell * 0.24f, cell * 0.24f),
                        style = Stroke(width = 1.5f)
                    )
                    drawRoundRect(
                        color = pink.copy(alpha = 0.38f),
                        topLeft = Offset(tCenterX, ghostY),
                        size = Size(cell, cell),
                        cornerRadius = CornerRadius(cell * 0.24f, cell * 0.24f),
                        style = Stroke(width = 1.5f)
                    )

                    // Falling glowing magenta T-tetromino near top
                    val fallTopY = h * 0.13f
                    drawBlock(tCenterX, fallTopY, pink)
                    drawBlock(tCenterX - unit, fallTopY + unit, pink)
                    drawBlock(tCenterX, fallTopY + unit, pink)
                    drawBlock(tCenterX + unit, fallTopY + unit, pink)
                }

                "prismbreak" -> {
                    val rowsColors = listOf(
                        Color(0xFF00F0FF),
                        Color(0xFFA855F7),
                        Color(0xFFFACC15)
                    )
                    val marginX = w * 0.11f
                    val brickGapX = w * 0.03f
                    val cols = 4
                    val bw = (w - marginX * 2f - brickGapX * (cols - 1)) / cols
                    val bh = h * 0.105f
                    val startY = h * 0.14f

                    rowsColors.forEachIndexed { r, rowColor ->
                        for (c in 0 until cols) {
                            // Leave one broken gap to clearly convey brick-breaking impact
                            if (r == 2 && c == 2) continue
                            val bx = marginX + c * (bw + brickGapX)
                            val by = startY + r * (bh + h * 0.045f)
                            drawRoundRect(
                                color = rowColor,
                                topLeft = Offset(bx, by),
                                size = Size(bw, bh),
                                cornerRadius = CornerRadius(bh * 0.35f, bh * 0.35f)
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.38f),
                                topLeft = Offset(bx + bw * 0.12f, by + bh * 0.18f),
                                size = Size(bw * 0.76f, bh * 0.24f),
                                cornerRadius = CornerRadius(bh * 0.15f, bh * 0.15f)
                            )
                        }
                    }

                    // Diagonal motion trail behind ball
                    val ballCenter = Offset(w * 0.62f, h * 0.56f)
                    drawCircle(
                        color = accentPrimary.copy(alpha = 0.16f),
                        radius = w * 0.055f,
                        center = Offset(w * 0.45f, h * 0.70f)
                    )
                    drawCircle(
                        color = accentPrimary.copy(alpha = 0.30f),
                        radius = w * 0.065f,
                        center = Offset(w * 0.53f, h * 0.63f)
                    )

                    // Glowing ball
                    drawCircle(
                        color = accentPrimary.copy(alpha = 0.45f),
                        radius = w * 0.115f,
                        center = ballCenter
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.072f,
                        center = ballCenter
                    )

                    // Glowing paddle at bottom
                    val paddleW = w * 0.56f
                    val paddleH = h * 0.105f
                    val paddleX = (w - paddleW) * 0.5f
                    val paddleY = h * 0.80f
                    drawRoundRect(
                        color = accentPrimary,
                        topLeft = Offset(paddleX, paddleY),
                        size = Size(paddleW, paddleH),
                        cornerRadius = CornerRadius(paddleH * 0.5f, paddleH * 0.5f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(paddleX + paddleW * 0.12f, paddleY + paddleH * 0.24f),
                        size = Size(paddleW * 0.76f, paddleH * 0.38f),
                        cornerRadius = CornerRadius(paddleH * 0.3f, paddleH * 0.3f)
                    )
                }

                "pacnova" -> {
                    val railCol = Color(0xFF00F0FF)
                    drawLine(
                        color = railCol.copy(alpha = 0.72f),
                        start = Offset(w * 0.12f, h * 0.20f),
                        end = Offset(w * 0.88f, h * 0.20f),
                        strokeWidth = w * 0.055f
                    )
                    drawLine(
                        color = railCol.copy(alpha = 0.72f),
                        start = Offset(w * 0.12f, h * 0.80f),
                        end = Offset(w * 0.88f, h * 0.80f),
                        strokeWidth = w * 0.055f
                    )
                    // Chomping PacNova
                    val pacR = w * 0.21f
                    val pacCx = w * 0.31f
                    val pacCy = h * 0.50f
                    drawArc(
                        color = Color(0xFFFACC15),
                        startAngle = 32f,
                        sweepAngle = 296f,
                        useCenter = true,
                        topLeft = Offset(pacCx - pacR, pacCy - pacR),
                        size = Size(pacR * 2f, pacR * 2f)
                    )
                    // Energy pellet & Supernova orb
                    drawCircle(color = Color.White, radius = w * 0.036f, center = Offset(w * 0.56f, pacCy))
                    // Ghost
                    val gx = w * 0.76f
                    val gr = w * 0.145f
                    drawCircle(color = Color(0xFFFF2E93), radius = gr, center = Offset(gx, pacCy - gr * 0.12f))
                    drawRoundRect(
                        color = Color(0xFFFF2E93),
                        topLeft = Offset(gx - gr, pacCy - gr * 0.12f),
                        size = Size(gr * 2f, gr * 1.15f),
                        cornerRadius = CornerRadius(gr * 0.35f, gr * 0.35f)
                    )
                    drawCircle(color = Color.White, radius = gr * 0.28f, center = Offset(gx - gr * 0.35f, pacCy - gr * 0.2f))
                    drawCircle(color = Color.White, radius = gr * 0.28f, center = Offset(gx + gr * 0.35f, pacCy - gr * 0.2f))
                    drawCircle(color = Color(0xFF060913), radius = gr * 0.13f, center = Offset(gx - gr * 0.42f, pacCy - gr * 0.2f))
                    drawCircle(color = Color(0xFF060913), radius = gr * 0.13f, center = Offset(gx + gr * 0.28f, pacCy - gr * 0.2f))
                }

                "jungleblast" -> {
                    val cols = 4
                    val margin = w * 0.12f
                    val gap = w * 0.04f
                    val tile = (w - margin * 2f - gap * (cols - 1)) / cols
                    val palette = listOf(
                        Color(0xFF10B981),
                        Color(0xFF34D399),
                        Color(0xFFFACC15),
                        Color(0xFFF97316)
                    )
                    // 4x4 mini Block Blast cluster + emerald gem & highlight
                    val filled = setOf(
                        0 to 0, 1 to 0, 2 to 0,
                        1 to 1, 2 to 1,
                        0 to 2, 1 to 2, 3 to 2,
                        2 to 3, 3 to 3
                    )
                    for (r in 0 until cols) {
                        for (c in 0 until cols) {
                            val bx = margin + c * (tile + gap)
                            val by = margin + r * (tile + gap)
                            if ((c to r) !in filled) {
                                drawRoundRect(
                                    color = Color(0xFF064E3B).copy(alpha = 0.55f),
                                    topLeft = Offset(bx, by),
                                    size = Size(tile, tile),
                                    cornerRadius = CornerRadius(tile * 0.24f, tile * 0.24f)
                                )
                            } else {
                                val tileCol = palette[(r * 2 + c) % palette.size]
                                drawRoundRect(
                                    color = tileCol,
                                    topLeft = Offset(bx, by),
                                    size = Size(tile, tile),
                                    cornerRadius = CornerRadius(tile * 0.24f, tile * 0.24f)
                                )
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.34f),
                                    topLeft = Offset(bx + tile * 0.14f, by + tile * 0.10f),
                                    size = Size(tile * 0.72f, tile * 0.24f),
                                    cornerRadius = CornerRadius(tile * 0.12f, tile * 0.12f)
                                )
                                if (c == 1 && r == 1) {
                                    // Emerald gem diamond inside block
                                    val cx = bx + tile * 0.5f
                                    val cy = by + tile * 0.5f
                                    drawCircle(
                                        color = Color(0xFFECFDF5),
                                        radius = tile * 0.22f,
                                        center = Offset(cx, cy)
                                    )
                                }
                            }
                        }
                    }
                    // Golden star sparkle accent on top-right empty cell
                    drawCircle(
                        color = Color(0xFFFDE047),
                        radius = w * 0.055f,
                        center = Offset(w * 0.79f, h * 0.21f)
                    )
                }

                else -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentPrimary.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(w * 0.5f, h * 0.5f),
                            radius = w * 0.48f
                        )
                    )
                    drawCircle(
                        color = accentSecondary,
                        radius = w * 0.22f,
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = Stroke(width = w * 0.06f)
                    )
                }
            }
        }
    }
}
