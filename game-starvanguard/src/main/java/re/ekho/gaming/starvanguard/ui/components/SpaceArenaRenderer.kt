package re.ekho.gaming.starvanguard.ui.components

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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import re.ekho.gaming.core.ui.theme.DangerRed
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.starvanguard.engine.BossState
import re.ekho.gaming.starvanguard.engine.EnemyKind
import re.ekho.gaming.starvanguard.engine.EnemyState
import re.ekho.gaming.starvanguard.engine.GameRenderSnapshot
import re.ekho.gaming.starvanguard.engine.PowerUpKind
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpaceArenaCanvas(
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
            drawSpaceBackdrop(theme, backgroundBitmap, pulsePhase, w, h)
            drawBunkers(snapshot, theme, w, h)
            drawDrops(snapshot, theme, pulsePhase, w, h)
            drawProjectiles(snapshot, theme, w, h)
            drawEnemies(snapshot, theme, pulsePhase, w, h)
            snapshot.boss?.let { drawBoss(it, theme, pulsePhase, w, h) }
            drawPlayerShip(snapshot, theme, pulsePhase, w, h)
            drawParticles(snapshot, w, h)
        }
    }
}

private fun DrawScope.drawSpaceBackdrop(
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(theme.bgTop, theme.bgBottom)
        ),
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

    // Subtle radial nebula glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.accentPrimary.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(w * 0.28f, h * 0.25f),
            radius = w * 0.62f
        ),
        center = Offset(w * 0.28f, h * 0.25f),
        radius = w * 0.62f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.accentSecondary.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(w * 0.78f, h * 0.65f),
            radius = w * 0.55f
        ),
        center = Offset(w * 0.78f, h * 0.65f),
        radius = w * 0.55f
    )

    // Parallax scrolling starfield (2 layers)
    val starBase = if (theme.isLight) theme.accentPrimary else Color.White
    for (i in 0 until 42) {
        val layer = if (i % 3 == 0) 1.7f else 0.75f
        val sx = (((i * 73 + 19) % 100) / 100f) * w
        val sy = ((((i * 41 + 7) % 100) / 100f) + pulsePhase * 0.045f * layer) % 1f * h
        val twinkle = 0.35f + 0.55f * (0.5f + 0.5f * sin(pulsePhase * 2.4f + i))
        drawCircle(
            color = starBase.copy(alpha = twinkle * (if (layer > 1f) 0.75f else 0.42f)),
            radius = if (layer > 1f) 2.2f else 1.25f,
            center = Offset(sx, sy)
        )
    }

    // Subtle defense perimeter line
    val lineY = h * 0.84f
    drawLine(
        color = theme.accentPrimary.copy(alpha = 0.16f),
        start = Offset(w * 0.05f, lineY),
        end = Offset(w * 0.95f, lineY),
        strokeWidth = 1.5f
    )
}

private fun DrawScope.drawBunkers(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    w: Float,
    h: Float
) {
    for (b in snapshot.bunkers) {
        val bw = b.width * w
        val bh = b.height * h
        val left = b.x * w - bw * 0.5f
        val top = b.y * h - bh * 0.5f
        val ratio = (b.hp.toFloat() / b.maxHp.coerceAtLeast(1)).coerceIn(0.25f, 1f)
        val baseCol = lerp(DangerRed, theme.shieldColor, ratio)

        drawRoundRect(
            color = baseCol.copy(alpha = 0.25f + ratio * 0.55f),
            topLeft = Offset(left, top),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(bh * 0.35f, bh * 0.35f)
        )
        drawRoundRect(
            color = baseCol.copy(alpha = 0.9f),
            topLeft = Offset(left, top),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(bh * 0.35f, bh * 0.35f),
            style = Stroke(width = 1.8f)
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
    for (d in snapshot.drops) {
        val cx = d.x * w
        val cy = d.y * h
        val radius = w * 0.032f
        val col = when (d.kind) {
            PowerUpKind.TRIPLE_SHOT -> theme.accentSecondary
            PowerUpKind.PLASMA_LASER -> theme.accentPrimary
            PowerUpKind.ENERGY_SHIELD -> theme.positiveAccent
            PowerUpKind.ALLY_DRONE -> theme.highlightGold
            PowerUpKind.OVERHEAT, PowerUpKind.THRUSTER_JAM -> DangerRed
        }
        val pulse = 1f + 0.14f * sin(pulsePhase * 8f + d.id)

        drawCircle(
            color = col.copy(alpha = 0.28f),
            radius = radius * 1.45f * pulse,
            center = Offset(cx, cy)
        )
        drawRoundRect(
            color = col,
            topLeft = Offset(cx - radius, cy - radius * 0.72f),
            size = Size(radius * 2f, radius * 1.44f),
            cornerRadius = CornerRadius(radius * 0.5f, radius * 0.5f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(cx - radius, cy - radius * 0.72f),
            size = Size(radius * 2f, radius * 1.44f),
            cornerRadius = CornerRadius(radius * 0.5f, radius * 0.5f),
            style = Stroke(width = 1.6f)
        )
        // Inner emblem: X for malus, diamond/chevron for bonus
        if (d.kind.isMalus) {
            val s = radius * 0.38f
            drawLine(Color.White, Offset(cx - s, cy - s), Offset(cx + s, cy + s), strokeWidth = 2.4f)
            drawLine(Color.White, Offset(cx + s, cy - s), Offset(cx - s, cy + s), strokeWidth = 2.4f)
        } else {
            drawCircle(Color.White, radius = radius * 0.32f, center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawProjectiles(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    w: Float,
    h: Float
) {
    for (p in snapshot.projectiles) {
        val cx = p.x * w
        val cy = p.y * h
        if (p.fromPlayer) {
            val bw = if (p.isPlasma) w * 0.017f else w * 0.010f
            val bh = if (p.isPlasma) h * 0.036f else h * 0.024f
            val beamColor = when {
                p.isPlasma -> theme.accentPrimary
                p.isAlly -> theme.highlightGold
                else -> theme.accentSecondary
            }
            drawRoundRect(
                color = beamColor.copy(alpha = 0.36f),
                topLeft = Offset(cx - bw * 1.3f, cy - bh * 0.65f),
                size = Size(bw * 2.6f, bh * 1.3f),
                cornerRadius = CornerRadius(bw, bw)
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.5f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bw * 0.5f, bw * 0.5f)
            )
        } else {
            val r = w * 0.013f
            drawCircle(color = DangerRed.copy(alpha = 0.35f), radius = r * 1.8f, center = Offset(cx, cy))
            drawCircle(color = DangerRed, radius = r, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFFFE4E6), radius = r * 0.45f, center = Offset(cx, cy))
        }
    }
}

private fun DrawScope.drawEnemies(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    for (e in snapshot.enemies) {
        drawEnemyShip(e, theme, pulsePhase, w, h)
    }
}

private fun DrawScope.drawEnemyShip(
    e: EnemyState,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    val cx = e.x * w
    val cy = e.y * h
    val rx = w * 0.036f
    val ry = h * 0.022f
    val baseColor = when (e.kind) {
        EnemyKind.ARMORED -> theme.armorColor
        EnemyKind.DIVER -> theme.accentSecondary
        EnemyKind.INTERCEPTOR -> theme.explosiveColor
        EnemyKind.DRONE -> theme.brickPalette.getOrElse(e.colorIndex) { theme.accentPrimary }
    }
    val fill = if (e.hitFlash > 0.1f) lerp(baseColor, Color.White, e.hitFlash.coerceIn(0f, 1f)) else baseColor

    val path = Path().apply {
        when (e.kind) {
            EnemyKind.DIVER -> {
                moveTo(cx, cy + ry * 1.25f)
                lineTo(cx + rx, cy - ry * 0.7f)
                lineTo(cx, cy - ry * 0.25f)
                lineTo(cx - rx, cy - ry * 0.7f)
                close()
            }
            EnemyKind.ARMORED -> {
                moveTo(cx - rx * 0.85f, cy - ry)
                lineTo(cx + rx * 0.85f, cy - ry)
                lineTo(cx + rx * 1.1f, cy + ry * 0.3f)
                lineTo(cx + rx * 0.5f, cy + ry)
                lineTo(cx - rx * 0.5f, cy + ry)
                lineTo(cx - rx * 1.1f, cy + ry * 0.3f)
                close()
            }
            else -> {
                moveTo(cx, cy - ry)
                lineTo(cx + rx, cy)
                lineTo(cx + rx * 0.6f, cy + ry)
                lineTo(cx - rx * 0.6f, cy + ry)
                lineTo(cx - rx, cy)
                close()
            }
        }
    }

    drawPath(path = path, color = fill)
    drawPath(path = path, color = Color.White.copy(alpha = 0.55f), style = Stroke(width = 1.6f))

    // Glowing eye / cockpit core
    val eyePulse = 0.65f + 0.35f * sin(pulsePhase * 5f + e.id)
    drawCircle(
        color = Color.White.copy(alpha = eyePulse),
        radius = rx * 0.22f,
        center = Offset(cx, cy + ry * 0.1f)
    )

    // Armor HP bar for multi-HP enemies
    if (e.maxHp > 1) {
        val barW = rx * 1.6f
        val barH = 3.5f
        val barTop = cy - ry - 7f
        val hpFrac = (e.hp.toFloat() / e.maxHp).coerceIn(0f, 1f)
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.45f),
            topLeft = Offset(cx - barW * 0.5f, barTop),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(2f, 2f)
        )
        drawRoundRect(
            color = theme.highlightGold,
            topLeft = Offset(cx - barW * 0.5f, barTop),
            size = Size(barW * hpFrac, barH),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
}

private fun DrawScope.drawBoss(
    boss: BossState,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    val cx = boss.x * w
    val cy = boss.y * h
    val rx = w * 0.13f
    val ry = h * 0.048f

    val hullColor = if (boss.hitFlash > 0.1f) {
        lerp(theme.accentSecondary, Color.White, boss.hitFlash.coerceIn(0f, 1f))
    } else {
        theme.accentSecondary
    }

    // Outer threat aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.explosiveColor.copy(alpha = 0.25f), Color.Transparent),
            center = Offset(cx, cy),
            radius = rx * 1.35f
        ),
        center = Offset(cx, cy),
        radius = rx * 1.35f
    )

    // Mothership hull
    val hull = Path().apply {
        moveTo(cx, cy - ry)
        lineTo(cx + rx * 0.65f, cy - ry * 0.7f)
        lineTo(cx + rx, cy + ry * 0.15f)
        lineTo(cx + rx * 0.55f, cy + ry)
        lineTo(cx, cy + ry * 0.65f)
        lineTo(cx - rx * 0.55f, cy + ry)
        lineTo(cx - rx, cy + ry * 0.15f)
        lineTo(cx - rx * 0.65f, cy - ry * 0.7f)
        close()
    }
    drawPath(path = hull, color = hullColor)
    drawPath(path = hull, color = theme.highlightGold.copy(alpha = 0.85f), style = Stroke(width = 2.6f))

    // Central reactor core
    val corePulse = 1f + 0.18f * sin(pulsePhase * 7f)
    drawCircle(
        color = theme.highlightGold.copy(alpha = 0.35f),
        radius = ry * 0.65f * corePulse,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = Color.White,
        radius = ry * 0.32f,
        center = Offset(cx, cy)
    )

    // Twin wing cannons
    drawCircle(color = DangerRed, radius = ry * 0.22f, center = Offset(cx - rx * 0.55f, cy + ry * 0.45f))
    drawCircle(color = DangerRed, radius = ry * 0.22f, center = Offset(cx + rx * 0.55f, cy + ry * 0.45f))
}

private fun DrawScope.drawPlayerShip(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    val blinkSkip = snapshot.playerInvulnTimer > 0f && ((pulsePhase * 16f).toInt() % 2 == 0)
    val cx = snapshot.playerX * w
    val cy = snapshot.playerY * h
    val rx = w * 0.048f
    val ry = h * 0.032f

    // Ally Drone if active
    if (snapshot.allyDroneActive) {
        val dx = snapshot.allyDroneX * w
        val dy = cy - ry * 0.25f + sin(pulsePhase * 5f) * 4f
        drawCircle(color = theme.highlightGold.copy(alpha = 0.28f), radius = rx * 0.52f, center = Offset(dx, dy))
        drawCircle(color = theme.highlightGold, radius = rx * 0.28f, center = Offset(dx, dy))
        drawCircle(color = Color.White, radius = rx * 0.12f, center = Offset(dx, dy))
    }

    if (blinkSkip) return

    // Thruster flame
    val flameH = ry * (0.65f + 0.30f * sin(pulsePhase * 28f))
    val flamePath = Path().apply {
        moveTo(cx - rx * 0.24f, cy + ry * 0.65f)
        lineTo(cx, cy + ry * 0.65f + flameH)
        lineTo(cx + rx * 0.24f, cy + ry * 0.65f)
        close()
    }
    drawPath(path = flamePath, color = theme.highlightGold)

    // Wings
    val hasMalus = snapshot.activeEffects.any { it.kind.isMalus }
    val wingColor = if (hasMalus) DangerRed else theme.accentPrimary
    val wings = Path().apply {
        moveTo(cx, cy - ry * 0.65f)
        lineTo(cx + rx, cy + ry * 0.72f)
        lineTo(cx + rx * 0.42f, cy + ry * 0.92f)
        lineTo(cx, cy + ry * 0.42f)
        lineTo(cx - rx * 0.42f, cy + ry * 0.92f)
        lineTo(cx - rx, cy + ry * 0.72f)
        close()
    }
    drawPath(path = wings, color = wingColor)
    drawPath(path = wings, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 1.8f))

    // Fuselage & cockpit
    val fuselage = Path().apply {
        moveTo(cx, cy - ry * 1.15f)
        lineTo(cx + rx * 0.36f, cy + ry * 0.35f)
        lineTo(cx, cy + ry * 0.78f)
        lineTo(cx - rx * 0.36f, cy + ry * 0.35f)
        close()
    }
    drawPath(path = fuselage, color = theme.paddleCore)
    drawCircle(color = theme.accentSecondary, radius = rx * 0.19f, center = Offset(cx, cy - ry * 0.15f))

    // Energy shield dome if charges > 0
    if (snapshot.shieldCharges > 0) {
        val shieldAlpha = 0.45f + 0.25f * sin(pulsePhase * 6f)
        drawCircle(
            color = theme.shieldColor.copy(alpha = 0.14f),
            radius = rx * 1.32f,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = theme.shieldColor.copy(alpha = shieldAlpha),
            radius = rx * 1.32f,
            center = Offset(cx, cy),
            style = Stroke(width = if (snapshot.shieldCharges >= 2) 3.4f else 2.0f)
        )
    }
}

private fun DrawScope.drawParticles(
    snapshot: GameRenderSnapshot,
    w: Float,
    h: Float
) {
    for (p in snapshot.particles) {
        val alpha = (p.life / p.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
        drawCircle(
            color = p.color.copy(alpha = alpha),
            radius = p.size * (0.4f + alpha * 0.6f),
            center = Offset(p.x * w, p.y * h)
        )
    }
}
