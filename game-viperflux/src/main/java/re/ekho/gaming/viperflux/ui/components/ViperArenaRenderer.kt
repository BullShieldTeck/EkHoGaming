package re.ekho.gaming.viperflux.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import re.ekho.gaming.viperflux.engine.Direction
import re.ekho.gaming.viperflux.engine.GameRenderSnapshot
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun ViperArenaCanvas(
    snapshot: GameRenderSnapshot,
    pulsePhase: Float,
    screenShakeEnabled: Boolean = true,
    backgroundBitmap: ImageBitmap? = null,
    modifier: Modifier = Modifier
) {
    val theme = snapshot.theme
    val pulse = (sin(pulsePhase * 2f * PI.toFloat()) + 1f) * 0.5f

    Canvas(
        modifier = modifier.clip(RoundedCornerShape(18.dp))
    ) {
        val shakeAmp = if (screenShakeEnabled && snapshot.screenShake > 0f) {
            snapshot.screenShake * 10f
        } else 0f
        val shakeX = if (shakeAmp > 0f) sin(pulsePhase * 90f) * shakeAmp else 0f
        val shakeY = if (shakeAmp > 0f) sin(pulsePhase * 125f + 1.4f) * shakeAmp else 0f

        withTransform({
            if (shakeX != 0f || shakeY != 0f) translate(shakeX, shakeY)
        }) {
            val cols = snapshot.cols.coerceAtLeast(1)
            val rows = snapshot.rows.coerceAtLeast(1)
            val cellSize = minOf(size.width / cols, size.height / rows)
            val boardW = cellSize * cols
            val boardH = cellSize * rows
            val offsetX = (size.width - boardW) * 0.5f
            val offsetY = (size.height - boardH) * 0.5f

            // Arena background
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        theme.bgTop.copy(alpha = 0.94f),
                        theme.bgBottom.copy(alpha = 0.96f)
                    )
                ),
                topLeft = Offset(offsetX, offsetY),
                size = Size(boardW, boardH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
            )

            if (backgroundBitmap != null) {
                drawImage(
                    image = backgroundBitmap,
                    dstOffset = IntOffset(offsetX.toInt(), offsetY.toInt()),
                    dstSize = IntSize(boardW.toInt(), boardH.toInt()),
                    alpha = 0.24f
                )
            }

            // Subtle circuit grid
            val gridColor = if (theme.isLight) Color(0x180F172A) else Color(0x16FFFFFF)
            for (c in 1 until cols) {
                val x = offsetX + c * cellSize
                drawLine(gridColor, Offset(x, offsetY), Offset(x, offsetY + boardH), strokeWidth = 1f)
            }
            for (r in 1 until rows) {
                val y = offsetY + r * cellSize
                drawLine(gridColor, Offset(offsetX, y), Offset(offsetX + boardW, y), strokeWidth = 1f)
            }

            // Boss hit flash tint
            if (snapshot.bossHitFlash > 0f) {
                drawRoundRect(
                    color = Color(0xFFF97316).copy(alpha = snapshot.bossHitFlash * 0.22f),
                    topLeft = Offset(offsetX, offsetY),
                    size = Size(boardW, boardH),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
            }

            // Circuit Walls
            val wallFill = if (theme.isLight) Color(0xFF334155) else Color(0xFF1E293B)
            val wallStroke = theme.accentSecondary.copy(alpha = 0.72f)
            val wallPad = cellSize * 0.08f
            val wallCorner = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
            snapshot.walls.forEach { w ->
                val left = offsetX + w.col * cellSize + wallPad
                val top = offsetY + w.row * cellSize + wallPad
                val sz = cellSize - wallPad * 2f
                drawRoundRect(
                    color = wallFill,
                    topLeft = Offset(left, top),
                    size = Size(sz, sz),
                    cornerRadius = wallCorner
                )
                drawRoundRect(
                    color = wallStroke,
                    topLeft = Offset(left, top),
                    size = Size(sz, sz),
                    cornerRadius = wallCorner,
                    style = Stroke(width = (cellSize * 0.08f).coerceAtLeast(1.5f))
                )
                drawCircle(
                    color = wallStroke.copy(alpha = 0.5f),
                    radius = cellSize * 0.10f,
                    center = Offset(left + sz * 0.5f, top + sz * 0.5f)
                )
            }

            // Portals
            snapshot.portals.forEach { pair ->
                val pColor = if (pair.colorIndex == 0) Color(0xFF00F0FF) else Color(0xFFE879F9)
                listOf(pair.a, pair.b).forEach { pt ->
                    val cx = offsetX + (pt.col + 0.5f) * cellSize
                    val cy = offsetY + (pt.row + 0.5f) * cellSize
                    val rOuter = cellSize * (0.38f + pulse * 0.07f)
                    drawCircle(
                        color = pColor.copy(alpha = 0.22f),
                        radius = rOuter * 1.25f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = pColor,
                        radius = rOuter,
                        center = Offset(cx, cy),
                        style = Stroke(width = (cellSize * 0.11f).coerceAtLeast(2f))
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = cellSize * 0.15f,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Pickups (Bonus & Red Malus)
            snapshot.pickups.forEach { pickup ->
                val cx = offsetX + (pickup.pos.col + 0.5f) * cellSize
                val cy = offsetY + (pickup.pos.row + 0.5f) * cellSize
                val r = cellSize * (0.36f + pulse * 0.05f)
                drawViperPickup(type = pickup.type, center = Offset(cx, cy), radius = r)
            }

            // Energy Cores & Boss Charge Cores
            snapshot.cores.forEach { core ->
                val cx = offsetX + (core.pos.col + 0.5f) * cellSize
                val cy = offsetY + (core.pos.row + 0.5f) * cellSize
                val coreColor = if (core.isBossCharge) Color(0xFFF97316) else theme.highlightGold
                val glowRadius = cellSize * (if (core.isBossCharge) 0.58f else 0.48f) * (0.92f + pulse * 0.16f)
                drawCircle(
                    color = coreColor.copy(alpha = if (core.isBossCharge) 0.36f else 0.28f),
                    radius = glowRadius,
                    center = Offset(cx, cy)
                )
                val d = cellSize * (if (core.isBossCharge) 0.34f else 0.28f) * (0.94f + pulse * 0.12f)
                val diamond = Path().apply {
                    moveTo(cx, cy - d)
                    lineTo(cx + d, cy)
                    lineTo(cx, cy + d)
                    lineTo(cx - d, cy)
                    close()
                }
                drawPath(diamond, coreColor)
                drawCircle(
                    color = Color.White,
                    radius = d * 0.38f,
                    center = Offset(cx, cy)
                )
            }

            // Snake (smoothly interpolated)
            val snake = snapshot.snake
            val prev = snapshot.previousSnake
            val t = snapshot.moveProgress.coerceIn(0f, 1f)
            if (snake.isNotEmpty()) {
                val headColor = if (snapshot.overloadTimer > 0f) Color(0xFFEF4444) else theme.accentPrimary
                val tailColor = theme.accentSecondary
                val invulnAlpha = if (snapshot.invulnTimer > 0f && ((pulsePhase * 16f).toInt() % 2 == 0)) 0.55f else 1f

                val interpPoints = snake.mapIndexed { idx, cur ->
                    val prevPt = prev.getOrNull(idx) ?: cur
                    val jumped = abs(cur.col - prevPt.col) > 1 || abs(cur.row - prevPt.row) > 1
                    val ix = if (jumped) cur.col.toFloat() else prevPt.col + (cur.col - prevPt.col) * t
                    val iy = if (jumped) cur.row.toFloat() else prevPt.row + (cur.row - prevPt.row) * t
                    Offset(
                        x = offsetX + (ix + 0.5f) * cellSize,
                        y = offsetY + (iy + 0.5f) * cellSize
                    )
                }

                // Draw body connectors from tail to head
                for (i in interpPoints.lastIndex downTo 1) {
                    val pA = interpPoints[i]
                    val pB = interpPoints[i - 1]
                    val distSq = (pA.x - pB.x) * (pA.x - pB.x) + (pA.y - pB.y) * (pA.y - pB.y)
                    val frac = i.toFloat() / interpPoints.size.coerceAtLeast(1)
                    val segColor = lerpColor(headColor, tailColor, frac).copy(alpha = invulnAlpha)
                    val segRadius = cellSize * (0.40f - frac * 0.14f)
                    if (distSq <= cellSize * cellSize * 2.5f) {
                        drawLine(
                            color = segColor,
                            start = pA,
                            end = pB,
                            strokeWidth = segRadius * 1.9f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(
                        color = segColor,
                        radius = segRadius,
                        center = pA
                    )
                    // Cyber spine node
                    if (i % 2 == 0) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.42f * invulnAlpha),
                            radius = segRadius * 0.28f,
                            center = pA
                        )
                    }
                }

                // Head
                val headCenter = interpPoints.first()
                val headRadius = cellSize * 0.44f

                if (snapshot.magnetTimer > 0f) {
                    drawCircle(
                        color = Color(0xFFFACC15).copy(alpha = 0.18f + pulse * 0.12f),
                        radius = cellSize * 2.1f,
                        center = headCenter,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                if (snapshot.hasShield) {
                    drawCircle(
                        color = Color(0xFF10B981).copy(alpha = 0.28f),
                        radius = headRadius * 1.55f,
                        center = headCenter
                    )
                    drawCircle(
                        color = Color(0xFF10B981),
                        radius = headRadius * 1.45f,
                        center = headCenter,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                drawCircle(
                    color = headColor.copy(alpha = 0.34f * invulnAlpha),
                    radius = headRadius * 1.32f,
                    center = headCenter
                )
                drawCircle(
                    color = headColor.copy(alpha = invulnAlpha),
                    radius = headRadius,
                    center = headCenter
                )

                // Cyber eyes oriented in direction
                val (eye1, eye2) = when (snapshot.direction) {
                    Direction.RIGHT -> Offset(headRadius * 0.34f, -headRadius * 0.34f) to Offset(headRadius * 0.34f, headRadius * 0.34f)
                    Direction.LEFT -> Offset(-headRadius * 0.34f, -headRadius * 0.34f) to Offset(-headRadius * 0.34f, headRadius * 0.34f)
                    Direction.UP -> Offset(-headRadius * 0.34f, -headRadius * 0.34f) to Offset(headRadius * 0.34f, -headRadius * 0.34f)
                    Direction.DOWN -> Offset(-headRadius * 0.34f, headRadius * 0.34f) to Offset(headRadius * 0.34f, headRadius * 0.34f)
                }
                drawCircle(Color.White.copy(alpha = invulnAlpha), headRadius * 0.22f, headCenter + eye1)
                drawCircle(Color.White.copy(alpha = invulnAlpha), headRadius * 0.22f, headCenter + eye2)
                drawCircle(Color(0xFF090D1A).copy(alpha = invulnAlpha), headRadius * 0.11f, headCenter + eye1)
                drawCircle(Color(0xFF090D1A).copy(alpha = invulnAlpha), headRadius * 0.11f, headCenter + eye2)
            }

            // Particles
            snapshot.particles.forEach { p ->
                val alpha = (p.life / p.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.size * cellSize * alpha,
                    center = Offset(offsetX + p.x * cellSize, offsetY + p.y * cellSize)
                )
            }

            // Floating score texts
            if (snapshot.floatingTexts.isNotEmpty()) {
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = (cellSize * 0.52f).coerceIn(18f, 36f)
                    isFakeBoldText = true
                }
                snapshot.floatingTexts.forEach { ft ->
                    val alpha = (ft.life / ft.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                    paint.color = ft.color.copy(alpha = alpha).toArgb()
                    drawContext.canvas.nativeCanvas.drawText(
                        ft.text,
                        offsetX + ft.x * cellSize,
                        offsetY + ft.y * cellSize,
                        paint
                    )
                }
            }

            // Outer glowing arena frame
            drawRoundRect(
                color = if (snapshot.overloadTimer > 0f) Color(0xFFEF4444) else theme.accentPrimary.copy(alpha = 0.72f),
                topLeft = Offset(offsetX, offsetY),
                size = Size(boardW, boardH),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f
    )
}
