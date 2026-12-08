package re.ekho.gaming.astrastack.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import re.ekho.gaming.astrastack.engine.PowerUpType

@Composable
fun PowerUpBadge(
    type: PowerUpType,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp
) {
    Canvas(modifier = modifier.size(size)) {
        drawPowerUpCapsule(
            type = type,
            center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
            radius = this.size.minDimension * 0.46f
        )
    }
}

fun DrawScope.drawPowerUpCapsule(
    type: PowerUpType,
    center: Offset,
    radius: Float
) {
    drawCircle(
        color = type.badgeColor.copy(alpha = if (type.isMalus) 0.42f else 0.28f),
        radius = radius * 1.24f,
        center = center
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                type.badgeColor.copy(alpha = if (type.isMalus) 0.72f else 0.35f),
                if (type.isMalus) Color(0xFF4C0519) else Color(0xFF0A1020)
            ),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )

    drawCircle(
        color = type.badgeColor,
        radius = radius,
        center = center,
        style = Stroke(width = (radius * if (type.isMalus) 0.18f else 0.14f).coerceAtLeast(2f))
    )

    val iconColor = Color.White
    val accent = type.badgeColor
    val s = radius * 0.62f
    val strokeW = (radius * 0.14f).coerceAtLeast(2f)

    when (type) {
        PowerUpType.LINE_LASER -> {
            listOf(-s * 0.35f, s * 0.35f).forEach { dy ->
                drawLine(
                    color = accent,
                    start = Offset(center.x - s * 0.85f, center.y + dy),
                    end = Offset(center.x + s * 0.85f, center.y + dy),
                    strokeWidth = strokeW * 1.15f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = iconColor,
                    start = Offset(center.x - s * 0.65f, center.y + dy),
                    end = Offset(center.x + s * 0.65f, center.y + dy),
                    strokeWidth = strokeW * 0.5f,
                    cap = StrokeCap.Round
                )
            }
        }

        PowerUpType.CHAIN_BOMB -> {
            drawCircle(iconColor, s * 0.58f, Offset(center.x - s * 0.08f, center.y + s * 0.14f))
            drawLine(
                color = Color(0xFFFFD166),
                start = Offset(center.x + s * 0.25f, center.y - s * 0.28f),
                end = Offset(center.x + s * 0.62f, center.y - s * 0.68f),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round
            )
            drawCircle(Color(0xFFFFD166), s * 0.2f, Offset(center.x + s * 0.68f, center.y - s * 0.72f))
        }

        PowerUpType.TIME_SLOW -> {
            val glass = Path().apply {
                moveTo(center.x - s * 0.56f, center.y - s * 0.74f)
                lineTo(center.x + s * 0.56f, center.y - s * 0.74f)
                lineTo(center.x, center.y)
                lineTo(center.x + s * 0.56f, center.y + s * 0.74f)
                lineTo(center.x - s * 0.56f, center.y + s * 0.74f)
                lineTo(center.x, center.y)
                close()
            }
            drawPath(glass, iconColor, style = Stroke(strokeW * 0.9f, join = StrokeJoin.Round))
        }

        PowerUpType.OVERFLOW_SHIELD -> {
            val shield = Path().apply {
                moveTo(center.x, center.y - s * 0.82f)
                lineTo(center.x + s * 0.72f, center.y - s * 0.52f)
                lineTo(center.x + s * 0.62f, center.y + s * 0.24f)
                lineTo(center.x, center.y + s * 0.86f)
                lineTo(center.x - s * 0.62f, center.y + s * 0.24f)
                lineTo(center.x - s * 0.72f, center.y - s * 0.52f)
                close()
            }
            drawPath(shield, color = accent.copy(alpha = 0.45f))
            drawPath(shield, color = iconColor, style = Stroke(strokeW, join = StrokeJoin.Round))
        }

        PowerUpType.MAGNET_SETTLE -> {
            // Downward compacting chevron + base bar
            val arrow = Path().apply {
                moveTo(center.x - s * 0.58f, center.y - s * 0.25f)
                lineTo(center.x, center.y + s * 0.32f)
                lineTo(center.x + s * 0.58f, center.y - s * 0.25f)
            }
            drawPath(arrow, iconColor, style = Stroke(strokeW * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(iconColor, Offset(center.x, center.y - s * 0.75f), Offset(center.x, center.y + s * 0.28f), strokeW, cap = StrokeCap.Round)
            drawLine(accent, Offset(center.x - s * 0.68f, center.y + s * 0.68f), Offset(center.x + s * 0.68f, center.y + s * 0.68f), strokeW * 1.2f, cap = StrokeCap.Round)
        }

        PowerUpType.SCORE_DOUBLE -> {
            // Diamond gem prism
            val diamond = Path().apply {
                moveTo(center.x, center.y - s * 0.85f)
                lineTo(center.x + s * 0.7f, center.y)
                lineTo(center.x, center.y + s * 0.85f)
                lineTo(center.x - s * 0.7f, center.y)
                close()
            }
            drawPath(diamond, color = accent.copy(alpha = 0.5f))
            drawPath(diamond, color = iconColor, style = Stroke(strokeW, join = StrokeJoin.Round))
            drawCircle(iconColor, s * 0.2f, center)
        }

        PowerUpType.CLEANSE_PULSE -> {
            drawCircle(accent, s * 0.72f, center, style = Stroke(strokeW * 0.9f))
            drawCircle(iconColor, s * 0.34f, center)
        }

        PowerUpType.GHOST_LOCK -> {
            drawRect(
                color = iconColor,
                topLeft = Offset(center.x - s * 0.45f, center.y - s * 0.45f),
                size = Size(s * 0.9f, s * 0.9f),
                style = Stroke(strokeW)
            )
            drawCircle(accent, s * 0.22f, center)
        }

        PowerUpType.EMERGENCY_PURGE -> {
            val flame = Path().apply {
                moveTo(center.x, center.y - s * 0.9f)
                lineTo(center.x + s * 0.7f, center.y + s * 0.5f)
                lineTo(center.x, center.y + s * 0.2f)
                lineTo(center.x - s * 0.7f, center.y + s * 0.5f)
                close()
            }
            drawPath(flame, color = accent)
            drawPath(flame, color = iconColor, style = Stroke(strokeW * 0.7f, join = StrokeJoin.Round))
        }

        PowerUpType.GRAVITY_SURGE -> {
            val bolt = Path().apply {
                moveTo(center.x + s * 0.22f, center.y - s * 0.85f)
                lineTo(center.x - s * 0.48f, center.y + s * 0.08f)
                lineTo(center.x + s * 0.05f, center.y + s * 0.08f)
                lineTo(center.x - s * 0.24f, center.y + s * 0.85f)
                lineTo(center.x + s * 0.52f, center.y - s * 0.1f)
                lineTo(center.x - s * 0.02f, center.y - s * 0.1f)
                close()
            }
            drawPath(bolt, color = Color(0xFFFFF3B0))
        }

        PowerUpType.BLIND_FOG -> {
            drawLine(iconColor, Offset(center.x - s * 0.75f, center.y - s * 0.75f), Offset(center.x + s * 0.75f, center.y + s * 0.75f), strokeW * 1.1f, cap = StrokeCap.Round)
            drawCircle(accent, s * 0.56f, center, style = Stroke(strokeW * 0.9f))
        }
    }
}
