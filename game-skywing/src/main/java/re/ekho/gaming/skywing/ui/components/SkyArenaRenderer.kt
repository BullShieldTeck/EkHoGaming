package re.ekho.gaming.skywing.ui.components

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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.skywing.engine.BossState
import re.ekho.gaming.skywing.engine.GameRenderSnapshot
import re.ekho.gaming.skywing.engine.PowerUpKind
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SkyArenaCanvas(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    pulsePhase: Float,
    screenShakeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val shakePx = if (screenShakeEnabled && snapshot.shakeIntensity > 0.01f) {
            snapshot.shakeIntensity * 9f
        } else {
            0f
        }
        val shakeX = if (shakePx > 0f) sin(pulsePhase * 62f) * shakePx else 0f
        val shakeY = if (shakePx > 0f) cos(pulsePhase * 54f) * shakePx else 0f

        translate(left = shakeX, top = shakeY) {
            drawSkyBackdrop(theme, backgroundBitmap, pulsePhase, w, h)
            drawUpdrafts(snapshot, theme, pulsePhase, w, h)
            drawGates(snapshot, theme, w, h)
            drawRings(snapshot, theme, pulsePhase, w, h)
            drawDrops(snapshot, theme, pulsePhase, w, h)
            drawWindBolts(snapshot, w, h)
            snapshot.boss?.let { drawWindTitanBoss(it, theme, pulsePhase, w, h) }
            drawSkyWingBird(snapshot, theme, pulsePhase, w, h)
            drawParticles(snapshot, w, h)
        }
    }
}

private fun DrawScope.drawSkyBackdrop(
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    drawRect(
        brush = Brush.verticalGradient(colors = listOf(theme.bgTop, theme.bgBottom)),
        size = size
    )
    if (backgroundBitmap != null) {
        drawImage(
            image = backgroundBitmap,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
            alpha = 0.28f
        )
    }

    // Soft atmospheric glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.accentPrimary.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(w * 0.30f, h * 0.28f),
            radius = w * 0.65f
        ),
        center = Offset(w * 0.30f, h * 0.28f),
        radius = w * 0.65f
    )

    // Drifting horizontal wind streaks & cloud wisps
    val streakColor = if (theme.isLight) theme.accentPrimary else Color.White
    for (i in 0 until 16) {
        val speed = if (i % 3 == 0) 0.14f else 0.08f
        val rx = 1f - (((i * 37 + 11) % 100) / 100f + pulsePhase * speed) % 1f
        val ry = (((i * 53 + 7) % 88) + 6) / 100f
        val len = w * (0.06f + (i % 4) * 0.025f)
        drawLine(
            color = streakColor.copy(alpha = if (i % 3 == 0) 0.16f else 0.08f),
            start = Offset(rx * w, ry * h),
            end = Offset(rx * w + len, ry * h),
            strokeWidth = if (i % 3 == 0) 2.4f else 1.4f
        )
    }

    // Subtle floor & ceiling wind boundary lines
    drawRect(
        color = theme.accentPrimary.copy(alpha = 0.22f),
        topLeft = Offset(0f, 0f),
        size = Size(w, h * 0.02f)
    )
    drawRect(
        color = theme.accentPrimary.copy(alpha = 0.26f),
        topLeft = Offset(0f, h * 0.96f),
        size = Size(w, h * 0.04f)
    )
}

private fun DrawScope.drawUpdrafts(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    snapshot.updrafts.forEach { u ->
        val left = u.x * w
        val uw = u.width * w
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    theme.accentTertiary.copy(alpha = 0.04f),
                    theme.accentTertiary.copy(alpha = 0.20f),
                    theme.accentTertiary.copy(alpha = 0.05f)
                )
            ),
            topLeft = Offset(left, h * 0.03f),
            size = Size(uw, h * 0.92f)
        )
        // Rising wind chevrons
        for (k in 0 until 5) {
            val yNorm = (1f - ((pulsePhase * 0.7f + k * 0.2f) % 1f)) * 0.88f + 0.06f
            val cy = yNorm * h
            val cx = left + uw * 0.5f
            val path = Path().apply {
                moveTo(cx - uw * 0.28f, cy + 7f)
                lineTo(cx, cy - 5f)
                lineTo(cx + uw * 0.28f, cy + 7f)
            }
            drawPath(
                path = path,
                color = theme.accentSecondary.copy(alpha = 0.55f),
                style = Stroke(width = 2.4f)
            )
        }
    }
}

private fun DrawScope.drawGates(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    w: Float,
    h: Float
) {
    val palette = theme.brickPalette
    snapshot.gates.forEach { gate ->
        val gx = gate.x * w
        val gw = gate.width * w
        val gapTop = (gate.gapCenterY - gate.gapHeight * 0.5f) * h
        val gapBot = (gate.gapCenterY + gate.gapHeight * 0.5f) * h
        val baseColor = palette.getOrElse(gate.colorIndex % palette.size) { theme.accentPrimary }
        val trimColor = if (gate.isMoving) theme.highlightGold else theme.accentSecondary
        val capHeight = (w * 0.028f).coerceIn(10f, 18f)
        val capOverhang = 4f

        // Top pillar
        if (gapTop > 2f) {
            drawRoundRect(
                color = baseColor.copy(alpha = 0.88f),
                topLeft = Offset(gx, 0f),
                size = Size(gw, gapTop),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = trimColor,
                topLeft = Offset(gx - capOverhang, (gapTop - capHeight).coerceAtLeast(0f)),
                size = Size(gw + capOverhang * 2f, capHeight),
                cornerRadius = CornerRadius(5f, 5f)
            )
        }

        // Bottom pillar
        if (gapBot < h - 2f) {
            drawRoundRect(
                color = baseColor.copy(alpha = 0.88f),
                topLeft = Offset(gx, gapBot),
                size = Size(gw, h - gapBot),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = trimColor,
                topLeft = Offset(gx - capOverhang, gapBot),
                size = Size(gw + capOverhang * 2f, capHeight),
                cornerRadius = CornerRadius(5f, 5f)
            )
        }
    }
}

private fun DrawScope.drawRings(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    snapshot.rings.forEach { r ->
        val cx = r.x * w
        val cy = r.y * h
        val rad = r.radius * minOf(w, h)
        val pulse = 1f + 0.08f * sin(pulsePhase * 6f + r.id)
        drawCircle(
            color = theme.highlightGold.copy(alpha = 0.22f),
            radius = rad * 1.4f * pulse,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = theme.highlightGold,
            radius = rad * pulse,
            center = Offset(cx, cy),
            style = Stroke(width = 4.2f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.7f),
            radius = rad * 0.45f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f)
        )
    }
}

private fun DrawScope.drawDrops(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    val minDim = minOf(w, h)
    snapshot.drops.forEach { d ->
        val cx = d.x * w
        val cy = d.y * h
        val r = d.radius * minDim
        val color = when {
            d.kind.isMalus -> DangerRed
            d.kind == PowerUpKind.ENERGY_ORB -> theme.highlightGold
            d.kind == PowerUpKind.FEATHER_SHIELD -> theme.shieldColor
            else -> theme.positiveAccent
        }
        val glowPulse = 1f + 0.12f * sin(pulsePhase * 7f + d.id)
        drawCircle(
            color = color.copy(alpha = 0.25f),
            radius = r * 1.45f * glowPulse,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = color,
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.7f),
            radius = r * 0.42f,
            center = Offset(cx - r * 0.25f, cy - r * 0.25f)
        )
    }
}

private fun DrawScope.drawWindBolts(
    snapshot: GameRenderSnapshot,
    w: Float,
    h: Float
) {
    snapshot.windBolts.forEach { wb ->
        val cx = wb.x * w
        val cy = wb.y * h
        drawCircle(
            color = DangerRed.copy(alpha = 0.35f),
            radius = 12f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = DangerRed,
            radius = 6.5f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White,
            radius = 2.8f,
            center = Offset(cx, cy)
        )
    }
}

private fun DrawScope.drawWindTitanBoss(
    boss: BossState,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    val cx = boss.x * w
    val cy = boss.y * h
    val r = minOf(w, h) * 0.088f
    val bodyCol = if (boss.hitFlash > 0.05f) {
        lerp(theme.accentSecondary, Color.White, boss.hitFlash.coerceIn(0f, 1f))
    } else {
        theme.accentSecondary
    }

    // Outer storm aura
    drawCircle(
        color = bodyCol.copy(alpha = 0.20f),
        radius = r * 1.55f,
        center = Offset(cx, cy)
    )

    // Rotating cyclone blades
    rotate(degrees = pulsePhase * 120f, pivot = Offset(cx, cy)) {
        for (i in 0 until 4) {
            rotate(degrees = i * 90f, pivot = Offset(cx, cy)) {
                drawRoundRect(
                    color = theme.accentPrimary.copy(alpha = 0.85f),
                    topLeft = Offset(cx - r * 0.18f, cy - r * 1.32f),
                    size = Size(r * 0.36f, r * 0.52f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
    }

    // Core Titan armor
    drawCircle(color = bodyCol, radius = r, center = Offset(cx, cy))
    drawCircle(color = theme.bgTop, radius = r * 0.56f, center = Offset(cx, cy))
    drawCircle(color = theme.highlightGold, radius = r * 0.30f, center = Offset(cx - r * 0.14f, cy))
}

private fun DrawScope.drawSkyWingBird(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    // Blink during invulnerability
    if (snapshot.birdInvulnTimer > 0f && ((pulsePhase * 18f).toInt() % 2 == 0)) {
        return
    }

    val idleBob = if (snapshot.waitingForFirstInput) sin(pulsePhase * 4.5f) * 6f else 0f
    val cx = snapshot.birdX * w
    val cy = snapshot.birdY * h + idleBob
    val r = minOf(w, h) * 0.036f
    val pitchDeg = (snapshot.birdVy * 52f).coerceIn(-32f, 45f)

    if (snapshot.shieldCharges > 0) {
        drawCircle(
            color = theme.shieldColor.copy(alpha = 0.22f),
            radius = r * 1.65f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = theme.shieldColor,
            radius = r * 1.65f,
            center = Offset(cx, cy),
            style = Stroke(width = 2.6f)
        )
    }

    rotate(degrees = pitchDeg, pivot = Offset(cx, cy)) {
        // Tail feathers
        val tail = Path().apply {
            moveTo(cx - r * 0.7f, cy)
            lineTo(cx - r * 1.55f, cy - r * 0.45f)
            lineTo(cx - r * 1.3f, cy)
            lineTo(cx - r * 1.55f, cy + r * 0.45f)
            close()
        }
        drawPath(tail, color = theme.accentSecondary)

        // Hull body
        drawCircle(
            color = theme.paddleCore,
            radius = r,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = theme.accentPrimary,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 2.8f)
        )

        // Animated mechanical wing
        val wingLift = if (snapshot.flapAnimTimer > 0f) -r * 0.95f else r * 0.15f
        val wing = Path().apply {
            moveTo(cx - r * 0.35f, cy)
            lineTo(cx + r * 0.15f, cy + wingLift)
            lineTo(cx + r * 0.55f, cy + r * 0.15f)
            close()
        }
        drawPath(wing, color = theme.accentPrimary)

        // Golden beak
        val beak = Path().apply {
            moveTo(cx + r * 0.82f, cy - r * 0.24f)
            lineTo(cx + r * 1.55f, cy + r * 0.05f)
            lineTo(cx + r * 0.82f, cy + r * 0.34f)
            close()
        }
        drawPath(beak, color = theme.highlightGold)

        // Visor eye
        drawCircle(
            color = theme.bgTop,
            radius = r * 0.22f,
            center = Offset(cx + r * 0.38f, cy - r * 0.22f)
        )
    }
}

private fun DrawScope.drawParticles(
    snapshot: GameRenderSnapshot,
    w: Float,
    h: Float
) {
    snapshot.particles.forEach { p ->
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(
            color = p.color.copy(alpha = alpha),
            radius = p.size,
            center = Offset(p.x * w, p.y * h)
        )
    }
}
