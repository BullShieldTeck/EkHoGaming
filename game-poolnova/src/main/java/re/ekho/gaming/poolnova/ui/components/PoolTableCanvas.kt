package re.ekho.gaming.poolnova.ui.components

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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntSize
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.poolnova.engine.BALL_RADIUS
import re.ekho.gaming.poolnova.engine.BallColor
import re.ekho.gaming.poolnova.engine.GameRenderSnapshot
import re.ekho.gaming.poolnova.engine.GameStatus
import re.ekho.gaming.poolnova.engine.PoolBall
import re.ekho.gaming.poolnova.engine.TABLE_HEIGHT
import re.ekho.gaming.poolnova.engine.TABLE_WIDTH
import kotlin.math.cos
import kotlin.math.sin

const val RAIL_MARGIN_UNITS = 0.72f

data class TableLayoutMetrics(
    val unit: Float,
    val feltOriginX: Float,
    val feltOriginY: Float,
    val feltWidthPx: Float,
    val feltHeightPx: Float
)

fun computeTableLayoutMetrics(canvasWidth: Float, canvasHeight: Float): TableLayoutMetrics {
    val totalW = TABLE_WIDTH + RAIL_MARGIN_UNITS * 2f
    val totalH = TABLE_HEIGHT + RAIL_MARGIN_UNITS * 2f
    val unit = minOf(canvasWidth / totalW, canvasHeight / totalH)
    val outerW = totalW * unit
    val outerH = totalH * unit
    val outerX = (canvasWidth - outerW) * 0.5f
    val outerY = (canvasHeight - outerH) * 0.5f
    return TableLayoutMetrics(
        unit = unit,
        feltOriginX = outerX + RAIL_MARGIN_UNITS * unit,
        feltOriginY = outerY + RAIL_MARGIN_UNITS * unit,
        feltWidthPx = TABLE_WIDTH * unit,
        feltHeightPx = TABLE_HEIGHT * unit
    )
}

@Composable
fun PoolTableCanvas(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    pulsePhase: Float,
    screenShakeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val metrics = computeTableLayoutMetrics(size.width, size.height)
        val unit = metrics.unit
        val railPx = RAIL_MARGIN_UNITS * unit
        val feltW = metrics.feltWidthPx
        val feltH = metrics.feltHeightPx

        val shakeAmp = if (screenShakeEnabled) snapshot.screenShake * unit * 0.16f else 0f
        val shakeX = if (shakeAmp > 0f) sin(pulsePhase * 52f) * shakeAmp else 0f
        val shakeY = if (shakeAmp > 0f) cos(pulsePhase * 47f) * shakeAmp else 0f

        withTransform({
            translate(left = metrics.feltOriginX + shakeX, top = metrics.feltOriginY + shakeY)
        }) {
            // 1. Outer mahogany / neon rail frame
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF2B1B14), Color(0xFF1A100C), Color(0xFF2B1B14))
                ),
                topLeft = Offset(-railPx, -railPx),
                size = Size(feltW + railPx * 2f, feltH + railPx * 2f),
                cornerRadius = CornerRadius(railPx * 0.85f, railPx * 0.85f)
            )
            // Subtle theme accent outer glow border
            drawRoundRect(
                color = theme.accentPrimary.copy(alpha = 0.55f),
                topLeft = Offset(-railPx, -railPx),
                size = Size(feltW + railPx * 2f, feltH + railPx * 2f),
                cornerRadius = CornerRadius(railPx * 0.85f, railPx * 0.85f),
                style = Stroke(width = 2.4f)
            )

            // Rail diamond sight dots
            val dotColor = theme.highlightGold.copy(alpha = 0.65f)
            for (i in 1..3) {
                val tx = feltW * (i / 4f)
                drawCircle(dotColor, radius = railPx * 0.09f, center = Offset(tx, -railPx * 0.5f))
                drawCircle(dotColor, radius = railPx * 0.09f, center = Offset(tx, feltH + railPx * 0.5f))
            }
            for (i in 1..5) {
                if (i == 3) continue
                val ty = feltH * (i / 6f)
                drawCircle(dotColor, radius = railPx * 0.09f, center = Offset(-railPx * 0.5f, ty))
                drawCircle(dotColor, radius = railPx * 0.09f, center = Offset(feltW + railPx * 0.5f, ty))
            }

            // 2. Emerald felt surface
            drawRoundRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0B7A58), Color(0xFF065F46), Color(0xFF033F2E)),
                    center = Offset(feltW * 0.5f, feltH * 0.45f),
                    radius = feltH * 0.72f
                ),
                topLeft = Offset.Zero,
                size = Size(feltW, feltH),
                cornerRadius = CornerRadius(unit * 0.16f, unit * 0.16f)
            )

            // Optional custom background subtle tint over felt
            if (backgroundBitmap != null) {
                drawImage(
                    image = backgroundBitmap,
                    dstSize = IntSize(feltW.toInt().coerceAtLeast(1), feltH.toInt().coerceAtLeast(1)),
                    alpha = 0.16f
                )
            }

            // Inner cushion shadow bevel
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.35f),
                topLeft = Offset.Zero,
                size = Size(feltW, feltH),
                cornerRadius = CornerRadius(unit * 0.16f, unit * 0.16f),
                style = Stroke(width = unit * 0.16f)
            )

            // Felt baulk line & foot spot markings
            val baulkY = feltH * 0.76f
            drawLine(
                color = Color.White.copy(alpha = 0.18f),
                start = Offset(unit * 0.25f, baulkY),
                end = Offset(feltW - unit * 0.25f, baulkY),
                strokeWidth = 1.8f
            )
            drawArc(
                color = Color.White.copy(alpha = 0.18f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(feltW * 0.5f - unit * 1.4f, baulkY - unit * 1.4f),
                size = Size(unit * 2.8f, unit * 2.8f),
                style = Stroke(width = 1.8f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = unit * 0.10f,
                center = Offset(feltW * 0.5f, feltH * 0.34f)
            )

            // 3. Six pockets
            for (pocket in snapshot.pockets) {
                val px = pocket.x * unit
                val py = pocket.y * unit
                val pr = pocket.radius * unit
                drawCircle(
                    color = Color(0xFF3F2A1D),
                    radius = pr * 1.15f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color(0xFF020617),
                    radius = pr * 0.96f,
                    center = Offset(px, py)
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.6f),
                    radius = pr * 0.72f,
                    center = Offset(px, py)
                )
            }

            // 4. Pocket animations
            for (anim in snapshot.pocketAnimations) {
                val t = (anim.life / anim.maxLife).coerceIn(0f, 1f)
                drawPoolBallGraphic(
                    center = Offset(anim.x * unit, anim.y * unit),
                    radius = BALL_RADIUS * unit * t * 0.9f,
                    color = anim.color,
                    alpha = t
                )
            }

            // 5. Aim guideline & Ghost ball
            val guide = snapshot.aimGuide
            if (guide != null && !snapshot.ballsMoving && !snapshot.isAiTurn && snapshot.status == GameStatus.PLAYING) {
                val guideColor = if (snapshot.shotPowerPreview >= 0.10f) theme.highlightGold else Color.White.copy(alpha = 0.85f)
                drawLine(
                    color = guideColor.copy(alpha = 0.78f),
                    start = Offset(guide.startX * unit, guide.startY * unit),
                    end = Offset(guide.hitX * unit, guide.hitY * unit),
                    strokeWidth = 3.0f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 9f), -pulsePhase * 36f)
                )
                // Ghost cue ball at impact point
                drawCircle(
                    color = Color.White.copy(alpha = 0.16f),
                    radius = BALL_RADIUS * unit,
                    center = Offset(guide.hitX * unit, guide.hitY * unit)
                )
                drawCircle(
                    color = guideColor.copy(alpha = 0.82f),
                    radius = BALL_RADIUS * unit,
                    center = Offset(guide.hitX * unit, guide.hitY * unit),
                    style = Stroke(width = 2.2f)
                )
                // Struck ball trajectory preview
                if (guide.targetLineEndX != null && guide.targetLineEndY != null) {
                    val struckBall = snapshot.balls.firstOrNull { it.id == guide.hitBallId }
                    if (struckBall != null) {
                        drawLine(
                            color = theme.accentPrimary.copy(alpha = 0.85f),
                            start = Offset(struckBall.x * unit, struckBall.y * unit),
                            end = Offset(guide.targetLineEndX * unit, guide.targetLineEndY * unit),
                            strokeWidth = 3.2f,
                            cap = StrokeCap.Round
                        )
                    }
                } else if (guide.bounceEndX != null && guide.bounceEndY != null) {
                    drawLine(
                        color = guideColor.copy(alpha = 0.45f),
                        start = Offset(guide.hitX * unit, guide.hitY * unit),
                        end = Offset(guide.bounceEndX * unit, guide.bounceEndY * unit),
                        strokeWidth = 2.2f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
                    )
                }
            }

            // 6. Active balls on table (cue + object balls)
            val ballPxRadius = BALL_RADIUS * unit
            for (ball in snapshot.balls) {
                if (ball.pocketed) continue
                val center = Offset(ball.x * unit, ball.y * unit)
                if (ball.color == BallColor.CUE && snapshot.ballInHand && !snapshot.isAiTurn) {
                    val pulse = 0.5f + 0.5f * sin(pulsePhase * 6f)
                    drawCircle(
                        color = theme.highlightGold.copy(alpha = 0.25f + 0.25f * pulse),
                        radius = ballPxRadius * (1.55f + 0.18f * pulse),
                        center = center
                    )
                    drawCircle(
                        color = theme.highlightGold,
                        radius = ballPxRadius * 1.35f,
                        center = center,
                        style = Stroke(width = 2.4f)
                    )
                }
                // Drop shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.36f),
                    radius = ballPxRadius * 1.02f,
                    center = Offset(center.x + ballPxRadius * 0.16f, center.y + ballPxRadius * 0.20f)
                )
                drawPoolBallGraphic(
                    center = center,
                    radius = ballPxRadius,
                    color = ball.color,
                    alpha = 1f
                )
            }

            // 7. Particles
            for (p in snapshot.particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                val col = when (p.color) {
                    BallColor.YELLOW -> Color(0xFFFACC15)
                    BallColor.RED -> Color(0xFFEF4444)
                    BallColor.EIGHT -> Color(0xFF94A3B8)
                    BallColor.CUE -> Color.White
                }
                drawCircle(
                    color = col.copy(alpha = alpha * 0.9f),
                    radius = p.radius * unit * alpha,
                    center = Offset(p.x * unit, p.y * unit)
                )
            }

            // 8. Cue Stick behind white cue ball
            val cueBall = snapshot.balls.firstOrNull { it.color == BallColor.CUE && !it.pocketed }
            if (cueBall != null && !snapshot.ballsMoving && !snapshot.isAiTurn && snapshot.status == GameStatus.PLAYING) {
                drawCueStick(
                    cueCenter = Offset(cueBall.x * unit, cueBall.y * unit),
                    aimAngleRad = snapshot.aimAngleRad,
                    ballRadiusPx = ballPxRadius,
                    pullPower = snapshot.shotPowerPreview,
                    unit = unit,
                    accent = theme.accentPrimary
                )
            }
        }
    }
}

private fun DrawScope.drawPoolBallGraphic(
    center: Offset,
    radius: Float,
    color: BallColor,
    alpha: Float
) {
    if (radius <= 0.5f) return
    when (color) {
        BallColor.CUE -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, Color(0xFFF1F5F9), Color(0xFFCBD5E1)),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                    radius = radius * 1.35f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            drawCircle(
                color = Color(0xFFEF4444).copy(alpha = 0.65f * alpha),
                radius = radius * 0.14f,
                center = Offset(center.x + radius * 0.22f, center.y + radius * 0.12f)
            )
        }

        BallColor.YELLOW -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFEF08A), Color(0xFFFACC15), Color(0xFFB45309)),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                    radius = radius * 1.38f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
        }

        BallColor.RED -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFCA5A5), Color(0xFFEF4444), Color(0xFF7F1D1D)),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                    radius = radius * 1.38f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
        }

        BallColor.EIGHT -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF475569), Color(0xFF111827), Color(0xFF020617)),
                    center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                    radius = radius * 1.4f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            // White badge + crisp vector "8"
            drawCircle(
                color = Color.White.copy(alpha = 0.94f * alpha),
                radius = radius * 0.44f,
                center = center
            )
            val loopR = radius * 0.14f
            drawCircle(
                color = Color(0xFF0F172A).copy(alpha = alpha),
                radius = loopR,
                center = Offset(center.x, center.y - loopR * 0.85f),
                style = Stroke(width = (radius * 0.09f).coerceAtLeast(1.2f))
            )
            drawCircle(
                color = Color(0xFF0F172A).copy(alpha = alpha),
                radius = loopR * 1.1f,
                center = Offset(center.x, center.y + loopR * 0.9f),
                style = Stroke(width = (radius * 0.09f).coerceAtLeast(1.2f))
            )
        }
    }

    // Glossy specular reflection
    drawCircle(
        color = Color.White.copy(alpha = 0.55f * alpha),
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f)
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.20f * alpha),
        radius = radius,
        center = center,
        style = Stroke(width = 1.2f)
    )
}

private fun DrawScope.drawCueStick(
    cueCenter: Offset,
    aimAngleRad: Float,
    ballRadiusPx: Float,
    pullPower: Float,
    unit: Float,
    accent: Color
) {
    val backDx = -cos(aimAngleRad)
    val backDy = -sin(aimAngleRad)
    val pullbackPx = ballRadiusPx * 1.55f + pullPower * unit * 1.35f
    val tipStart = Offset(
        cueCenter.x + backDx * pullbackPx,
        cueCenter.y + backDy * pullbackPx
    )
    val cueLength = unit * 6.4f
    val buttEnd = Offset(
        tipStart.x + backDx * cueLength,
        tipStart.y + backDy * cueLength
    )
    val ferruleEnd = Offset(
        tipStart.x + backDx * (unit * 0.35f),
        tipStart.y + backDy * (unit * 0.35f)
    )
    val shaftMid = Offset(
        tipStart.x + backDx * (cueLength * 0.45f),
        tipStart.y + backDy * (cueLength * 0.45f)
    )

    // Shadow
    drawLine(
        color = Color.Black.copy(alpha = 0.32f),
        start = Offset(tipStart.x + 3f, tipStart.y + 4f),
        end = Offset(buttEnd.x + 3f, buttEnd.y + 4f),
        strokeWidth = ballRadiusPx * 0.42f,
        cap = StrokeCap.Round
    )
    // Butt (dark ebony + neon ring)
    drawLine(
        color = Color(0xFF1E293B),
        start = shaftMid,
        end = buttEnd,
        strokeWidth = ballRadiusPx * 0.44f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = accent.copy(alpha = 0.85f),
        start = shaftMid,
        end = Offset(shaftMid.x + backDx * (unit * 0.25f), shaftMid.y + backDy * (unit * 0.25f)),
        strokeWidth = ballRadiusPx * 0.46f
    )
    // Maple shaft
    drawLine(
        color = Color(0xFFFDE68A),
        start = ferruleEnd,
        end = shaftMid,
        strokeWidth = ballRadiusPx * 0.30f,
        cap = StrokeCap.Round
    )
    // Ferrule + blue chalk tip
    drawLine(
        color = Color.White,
        start = tipStart,
        end = ferruleEnd,
        strokeWidth = ballRadiusPx * 0.28f,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = Color(0xFF38BDF8),
        radius = ballRadiusPx * 0.16f,
        center = tipStart
    )
}
