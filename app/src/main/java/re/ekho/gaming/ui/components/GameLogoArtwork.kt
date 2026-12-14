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

                "viperflux" -> {
                    val cols = 5
                    val margin = w * 0.11f
                    val gap = w * 0.03f
                    val cell = (w - margin * 2f - gap * (cols - 1)) / cols
                    val snakeCoords = listOf(
                        0 to 3, 1 to 3, 2 to 3, 2 to 2, 2 to 1, 3 to 1
                    )
                    snakeCoords.forEachIndexed { idx, (c, r) ->
                        val bx = margin + c * (cell + gap)
                        val by = margin + r * (cell + gap)
                        val isHead = idx == snakeCoords.lastIndex
                        val col = if (isHead) Color(0xFFFACC15) else Color(0xFFFB923C).copy(alpha = 0.55f + idx * 0.08f)
                        drawRoundRect(
                            color = col,
                            topLeft = Offset(bx, by),
                            size = Size(cell, cell),
                            cornerRadius = CornerRadius(cell * 0.3f, cell * 0.3f)
                        )
                        if (isHead) {
                            drawCircle(Color(0xFF060913), radius = cell * 0.14f, center = Offset(bx + cell * 0.68f, by + cell * 0.34f))
                            drawCircle(Color(0xFF060913), radius = cell * 0.14f, center = Offset(bx + cell * 0.68f, by + cell * 0.66f))
                        }
                    }
                    // Glowing energy core target
                    val fx = margin + 4 * (cell + gap) + cell * 0.5f
                    val fy = margin + 1 * (cell + gap) + cell * 0.5f
                    drawCircle(color = Color(0xFF38BDF8).copy(alpha = 0.35f), radius = cell * 0.62f, center = Offset(fx, fy))
                    drawCircle(color = Color(0xFF38BDF8), radius = cell * 0.36f, center = Offset(fx, fy))
                    drawCircle(color = Color.White, radius = cell * 0.16f, center = Offset(fx, fy))
                }

                "orbstrike" -> {
                    val r = w * 0.115f
                    val orbPalette = listOf(
                        Color(0xFF22D3EE),
                        Color(0xFFA855F7),
                        Color(0xFF34D399),
                        Color(0xFFF43F5E)
                    )
                    val topCenters = listOf(
                        Offset(w * 0.24f, h * 0.22f) to orbPalette[0],
                        Offset(w * 0.50f, h * 0.22f) to orbPalette[1],
                        Offset(w * 0.76f, h * 0.22f) to orbPalette[2],
                        Offset(w * 0.37f, h * 0.42f) to orbPalette[3],
                        Offset(w * 0.63f, h * 0.42f) to orbPalette[0]
                    )
                    topCenters.forEach { (center, col) ->
                        drawCircle(color = col, radius = r, center = center)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.48f),
                            radius = r * 0.32f,
                            center = Offset(center.x - r * 0.3f, center.y - r * 0.3f)
                        )
                    }
                    // Aim trajectory dots
                    drawCircle(color = Color(0xFFFDE047).copy(alpha = 0.7f), radius = w * 0.025f, center = Offset(w * 0.55f, h * 0.60f))
                    drawCircle(color = Color(0xFFFDE047).copy(alpha = 0.5f), radius = w * 0.022f, center = Offset(w * 0.59f, h * 0.52f))
                    // Shooter crystal orb at bottom
                    val sc = Offset(w * 0.50f, h * 0.78f)
                    drawCircle(color = accentPrimary.copy(alpha = 0.35f), radius = r * 1.35f, center = sc)
                    drawCircle(color = accentPrimary, radius = r * 0.95f, center = sc)
                    drawCircle(color = Color.White, radius = r * 0.35f, center = Offset(sc.x - r * 0.24f, sc.y - r * 0.24f))
                }

                "fuse2048" -> {
                    val margin = w * 0.13f
                    val gap = w * 0.06f
                    val tile = (w - margin * 2f - gap) * 0.5f
                    val tileColors = listOf(
                        Color(0xFFFDE047),
                        Color(0xFFFB923C),
                        Color(0xFFEF4444),
                        Color(0xFFA855F7)
                    )
                    val positions = listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1)
                    positions.forEachIndexed { idx, (c, r) ->
                        val bx = margin + c * (tile + gap)
                        val by = margin + r * (tile + gap)
                        drawRoundRect(
                            color = tileColors[idx],
                            topLeft = Offset(bx, by),
                            size = Size(tile, tile),
                            cornerRadius = CornerRadius(tile * 0.24f, tile * 0.24f)
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.36f),
                            topLeft = Offset(bx + tile * 0.14f, by + tile * 0.12f),
                            size = Size(tile * 0.72f, tile * 0.22f),
                            cornerRadius = CornerRadius(tile * 0.10f, tile * 0.10f)
                        )
                        // Geometric value pip indicator (1..4 pips)
                        val cx = bx + tile * 0.5f
                        val cy = by + tile * 0.60f
                        drawCircle(
                            color = Color.White.copy(alpha = 0.92f),
                            radius = tile * (0.11f + idx * 0.03f),
                            center = Offset(cx, cy)
                        )
                    }
                }

                "starvanguard" -> {
                    // Enemy squadron row at top
                    val invCols = listOf(Color(0xFFF43F5E), Color(0xFFA855F7), Color(0xFFF43F5E))
                    invCols.forEachIndexed { idx, col ->
                        val cx = w * (0.24f + idx * 0.26f)
                        val cy = h * (if (idx == 1) 0.20f else 0.28f)
                        drawRoundRect(
                            color = col,
                            topLeft = Offset(cx - w * 0.095f, cy - h * 0.055f),
                            size = Size(w * 0.19f, h * 0.11f),
                            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                        )
                        drawCircle(Color.White, radius = w * 0.022f, center = Offset(cx - w * 0.035f, cy))
                        drawCircle(Color.White, radius = w * 0.022f, center = Offset(cx + w * 0.035f, cy))
                    }
                    // Plasma laser bolt
                    drawRoundRect(
                        color = Color(0xFFFDE047),
                        topLeft = Offset(w * 0.475f, h * 0.39f),
                        size = Size(w * 0.05f, h * 0.20f),
                        cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
                    )
                    // StarVanguard fighter hull at bottom
                    val shipY = h * 0.76f
                    drawRoundRect(
                        color = Color(0xFF38BDF8),
                        topLeft = Offset(w * 0.28f, shipY),
                        size = Size(w * 0.44f, h * 0.11f),
                        cornerRadius = CornerRadius(h * 0.05f, h * 0.05f)
                    )
                    drawRoundRect(
                        color = Color(0xFF00F5D4),
                        topLeft = Offset(w * 0.42f, shipY - h * 0.09f),
                        size = Size(w * 0.16f, h * 0.14f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                    )
                    drawCircle(Color.White, radius = w * 0.042f, center = Offset(w * 0.50f, shipY + h * 0.03f))
                }

                "skywing" -> {
                    // Neon pillars top & bottom
                    val pillarCol = Color(0xFF38BDF8)
                    val px = w * 0.66f
                    val pw = w * 0.16f
                    drawRoundRect(
                        color = pillarCol,
                        topLeft = Offset(px, h * 0.06f),
                        size = Size(pw, h * 0.28f),
                        cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
                    )
                    drawRoundRect(
                        color = pillarCol,
                        topLeft = Offset(px, h * 0.66f),
                        size = Size(pw, h * 0.28f),
                        cornerRadius = CornerRadius(w * 0.035f, w * 0.035f)
                    )
                    // Golden ring in the gap
                    drawCircle(
                        color = Color(0xFFFACC15),
                        radius = w * 0.075f,
                        center = Offset(px + pw * 0.5f, h * 0.50f),
                        style = Stroke(width = w * 0.028f)
                    )
                    // Mechanical bird silhouette on the left
                    val bx = w * 0.31f
                    val by = h * 0.48f
                    drawCircle(color = Color(0xFF00F0FF).copy(alpha = 0.28f), radius = w * 0.19f, center = Offset(bx, by))
                    drawRoundRect(
                        color = Color(0xFF38BDF8),
                        topLeft = Offset(bx - w * 0.14f, by - h * 0.09f),
                        size = Size(w * 0.28f, h * 0.18f),
                        cornerRadius = CornerRadius(h * 0.09f, h * 0.09f)
                    )
                    // Wing
                    drawRoundRect(
                        color = Color(0xFFFACC15),
                        topLeft = Offset(bx - w * 0.10f, by - h * 0.15f),
                        size = Size(w * 0.14f, h * 0.10f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                    // Eye & beak
                    drawCircle(Color.White, radius = w * 0.036f, center = Offset(bx + w * 0.06f, by - h * 0.02f))
                    drawCircle(Color(0xFF060913), radius = w * 0.018f, center = Offset(bx + w * 0.07f, by - h * 0.02f))
                    drawRoundRect(
                        color = Color(0xFFFB923C),
                        topLeft = Offset(bx + w * 0.12f, by - h * 0.015f),
                        size = Size(w * 0.08f, h * 0.045f),
                        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                    )
                }

                "rexdash" -> {
                    // Retro synthwave sun
                    drawCircle(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xFFFACC15), Color(0xFFFF2E93))
                        ),
                        radius = w * 0.21f,
                        center = Offset(w * 0.50f, h * 0.34f)
                    )
                    // Ground horizon line
                    drawLine(
                        color = Color(0xFF22D3EE),
                        start = Offset(w * 0.08f, h * 0.78f),
                        end = Offset(w * 0.92f, h * 0.78f),
                        strokeWidth = w * 0.038f
                    )
                    // Cyber-Rex stylized runner on left
                    val rexCol = Color(0xFF10B981)
                    drawRoundRect(
                        color = rexCol,
                        topLeft = Offset(w * 0.18f, h * 0.44f),
                        size = Size(w * 0.20f, h * 0.24f),
                        cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                    )
                    drawRoundRect(
                        color = rexCol,
                        topLeft = Offset(w * 0.26f, h * 0.35f),
                        size = Size(w * 0.18f, h * 0.13f),
                        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                    )
                    drawCircle(Color.White, radius = w * 0.025f, center = Offset(w * 0.37f, h * 0.40f))
                    // Legs
                    drawRoundRect(color = rexCol, topLeft = Offset(w * 0.21f, h * 0.66f), size = Size(w * 0.05f, h * 0.10f), cornerRadius = CornerRadius(w * 0.02f, w * 0.02f))
                    drawRoundRect(color = rexCol, topLeft = Offset(w * 0.31f, h * 0.66f), size = Size(w * 0.05f, h * 0.10f), cornerRadius = CornerRadius(w * 0.02f, w * 0.02f))
                    // Neon cactus obstacle on right
                    val cacCol = Color(0xFFFF2E93)
                    drawRoundRect(color = cacCol, topLeft = Offset(w * 0.71f, h * 0.52f), size = Size(w * 0.08f, h * 0.25f), cornerRadius = CornerRadius(w * 0.035f, w * 0.035f))
                    drawRoundRect(color = cacCol, topLeft = Offset(w * 0.64f, h * 0.59f), size = Size(w * 0.07f, h * 0.05f), cornerRadius = CornerRadius(w * 0.02f, w * 0.02f))
                    drawRoundRect(color = cacCol, topLeft = Offset(w * 0.79f, h * 0.56f), size = Size(w * 0.07f, h * 0.05f), cornerRadius = CornerRadius(w * 0.02f, w * 0.02f))
                }

                "gridduel" -> {
                    // 3x3 Neon Tic-Tac-Toe grid
                    val gridCol = Color.White.copy(alpha = 0.25f)
                    val gStart = w * 0.16f
                    val gEnd = w * 0.84f
                    val step = (gEnd - gStart) / 3f
                    for (i in 1..2) {
                        val pos = gStart + i * step
                        drawLine(gridCol, Offset(pos, gStart), Offset(pos, gEnd), strokeWidth = w * 0.032f)
                        drawLine(gridCol, Offset(gStart, pos), Offset(gEnd, pos), strokeWidth = w * 0.032f)
                    }
                    // Diagonal winning cyan X marks
                    val xCol = Color(0xFF00F0FF)
                    listOf(0 to 0, 1 to 1, 2 to 2).forEach { (c, r) ->
                        val cx = gStart + (c + 0.5f) * step
                        val cy = gStart + (r + 0.5f) * step
                        val d = step * 0.28f
                        drawLine(xCol, Offset(cx - d, cy - d), Offset(cx + d, cy + d), strokeWidth = w * 0.048f)
                        drawLine(xCol, Offset(cx + d, cy - d), Offset(cx - d, cy + d), strokeWidth = w * 0.048f)
                    }
                    // Magenta O marks
                    val oCol = Color(0xFFFF2E93)
                    listOf(2 to 0, 0 to 2).forEach { (c, r) ->
                        val cx = gStart + (c + 0.5f) * step
                        val cy = gStart + (r + 0.5f) * step
                        drawCircle(oCol, radius = step * 0.28f, center = Offset(cx, cy), style = Stroke(width = w * 0.045f))
                    }
                }

                "crowncheckers" -> {
                    // 4x4 checkerboard mini corner
                    val margin = w * 0.12f
                    val cell = (w - margin * 2f) / 4f
                    for (r in 0 until 4) {
                        for (c in 0 until 4) {
                            val isDark = (r + c) % 2 == 1
                            drawRect(
                                color = if (isDark) Color(0xFF1E293B) else Color(0xFF334155).copy(alpha = 0.55f),
                                topLeft = Offset(margin + c * cell, margin + r * cell),
                                size = Size(cell, cell)
                            )
                        }
                    }
                    // Red/crimson opponent piece top-right
                    val oppCx = margin + 2.5f * cell
                    val oppCy = margin + 0.5f * cell
                    drawCircle(Color(0xFFF43F5E), radius = cell * 0.36f, center = Offset(oppCx, oppCy))
                    drawCircle(Color.White.copy(alpha = 0.35f), radius = cell * 0.22f, center = Offset(oppCx, oppCy), style = Stroke(width = 2f))
                    // Gold crowned King piece center-left
                    val kingCx = margin + 1.5f * cell
                    val kingCy = margin + 2.5f * cell
                    drawCircle(Color(0xFFFACC15).copy(alpha = 0.35f), radius = cell * 0.50f, center = Offset(kingCx, kingCy))
                    drawCircle(Color(0xFFFACC15), radius = cell * 0.38f, center = Offset(kingCx, kingCy))
                    drawCircle(Color(0xFF0F172A), radius = cell * 0.14f, center = Offset(kingCx, kingCy))
                    // Player cyan piece bottom-right
                    val pCx = margin + 3.5f * cell
                    val pCy = margin + 3.5f * cell
                    drawCircle(Color(0xFF00F0FF), radius = cell * 0.34f, center = Offset(pCx, pCy))
                }

                "poolnova" -> {
                    // Emerald felt table border
                    drawRoundRect(
                        color = Color(0xFF065F46),
                        topLeft = Offset(w * 0.10f, h * 0.12f),
                        size = Size(w * 0.80f, h * 0.76f),
                        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
                    )
                    drawRoundRect(
                        color = Color(0xFF10B981).copy(alpha = 0.75f),
                        topLeft = Offset(w * 0.10f, h * 0.12f),
                        size = Size(w * 0.80f, h * 0.76f),
                        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
                        style = Stroke(width = w * 0.032f)
                    )
                    // Corner pockets
                    listOf(
                        Offset(w * 0.13f, h * 0.15f),
                        Offset(w * 0.87f, h * 0.15f),
                        Offset(w * 0.13f, h * 0.85f),
                        Offset(w * 0.87f, h * 0.85f)
                    ).forEach { p ->
                        drawCircle(Color(0xFF030712), radius = w * 0.055f, center = p)
                    }
                    // Yellow & Red 8-Pool balls + Black 8 ball
                    val br = w * 0.105f
                    drawCircle(Color(0xFFFACC15), radius = br, center = Offset(w * 0.36f, h * 0.36f))
                    drawCircle(Color(0xFFEF4444), radius = br, center = Offset(w * 0.64f, h * 0.36f))
                    // Black 8-ball center
                    drawCircle(Color(0xFF09090B), radius = br * 1.15f, center = Offset(w * 0.50f, h * 0.55f))
                    drawCircle(Color.White, radius = br * 0.45f, center = Offset(w * 0.50f, h * 0.55f))
                    // Cue ball & cue stick at bottom
                    drawCircle(Color.White, radius = br * 0.92f, center = Offset(w * 0.34f, h * 0.73f))
                    drawLine(
                        color = Color(0xFFFDE68A),
                        start = Offset(w * 0.46f, h * 0.77f),
                        end = Offset(w * 0.82f, h * 0.86f),
                        strokeWidth = w * 0.038f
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
