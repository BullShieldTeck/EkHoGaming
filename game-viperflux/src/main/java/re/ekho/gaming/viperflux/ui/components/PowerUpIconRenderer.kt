package re.ekho.gaming.viperflux.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import re.ekho.gaming.viperflux.engine.PowerUpType

@Composable
fun PowerUpBadge(
    type: PowerUpType,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp
) {
    Canvas(modifier = modifier.size(size)) {
        drawViperPickup(
            type = type,
            center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
            radius = this.size.minDimension * 0.46f
        )
    }
}

fun DrawScope.drawViperPickup(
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
                type.badgeColor.copy(alpha = if (type.isMalus) 0.72f else 0.36f),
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
        style = Stroke(width = (radius * 0.16f).coerceAtLeast(2f))
    )

    val iconColor = Color.White
    val s = radius * 0.56f
    val strokeW = (radius * 0.15f).coerceAtLeast(2f)

    when (type) {
        PowerUpType.SHIELD -> {
            val shield = Path().apply {
                moveTo(center.x, center.y - s * 0.8f)
                lineTo(center.x + s * 0.7f, center.y - s * 0.48f)
                lineTo(center.x + s * 0.58f, center.y + s * 0.26f)
                lineTo(center.x, center.y + s * 0.84f)
                lineTo(center.x - s * 0.58f, center.y + s * 0.26f)
                lineTo(center.x - s * 0.7f, center.y - s * 0.48f)
                close()
            }
            drawPath(shield, iconColor, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        PowerUpType.SLOW_FLUX -> {
            val glass = Path().apply {
                moveTo(center.x - s * 0.55f, center.y - s * 0.72f)
                lineTo(center.x + s * 0.55f, center.y - s * 0.72f)
                lineTo(center.x, center.y)
                lineTo(center.x + s * 0.55f, center.y + s * 0.72f)
                lineTo(center.x - s * 0.55f, center.y + s * 0.72f)
                lineTo(center.x, center.y)
                close()
            }
            drawPath(glass, iconColor, style = Stroke(strokeW, join = StrokeJoin.Round))
        }
        PowerUpType.MAGNET -> {
            val mag = Path().apply {
                moveTo(center.x - s * 0.5f, center.y - s * 0.65f)
                lineTo(center.x - s * 0.5f, center.y + s * 0.15f)
                cubicTo(
                    center.x - s * 0.5f, center.y + s * 0.85f,
                    center.x + s * 0.5f, center.y + s * 0.85f,
                    center.x + s * 0.5f, center.y + s * 0.15f
                )
                lineTo(center.x + s * 0.5f, center.y - s * 0.65f)
            }
            drawPath(mag, iconColor, style = Stroke(strokeW, cap = StrokeCap.Round))
        }
        PowerUpType.DOUBLE_SCORE -> {
            drawLine(iconColor, Offset(center.x - s * 0.6f, center.y - s * 0.48f), Offset(center.x + s * 0.08f, center.y + s * 0.48f), strokeW, StrokeCap.Round)
            drawLine(iconColor, Offset(center.x + s * 0.08f, center.y - s * 0.48f), Offset(center.x - s * 0.6f, center.y + s * 0.48f), strokeW, StrokeCap.Round)
            drawCircle(iconColor, s * 0.28f, Offset(center.x + s * 0.52f, center.y + s * 0.22f))
        }
        PowerUpType.OVERLOAD -> {
            val bolt = Path().apply {
                moveTo(center.x + s * 0.18f, center.y - s * 0.85f)
                lineTo(center.x - s * 0.45f, center.y + s * 0.05f)
                lineTo(center.x + s * 0.05f, center.y + s * 0.05f)
                lineTo(center.x - s * 0.18f, center.y + s * 0.85f)
                lineTo(center.x + s * 0.45f, center.y - s * 0.05f)
                lineTo(center.x - s * 0.05f, center.y - s * 0.05f)
                close()
            }
            drawPath(bolt, iconColor)
        }
    }
}
