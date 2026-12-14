package re.ekho.gaming.rexdash.ui.components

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
import re.ekho.gaming.rexdash.engine.BossState
import re.ekho.gaming.rexdash.engine.CollectibleKind
import re.ekho.gaming.rexdash.engine.GameRenderSnapshot
import re.ekho.gaming.rexdash.engine.ObstacleKind
import re.ekho.gaming.rexdash.engine.ObstacleState
import re.ekho.gaming.rexdash.engine.PowerUpKind
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DinoArenaCanvas(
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
            drawDesertBackdrop(snapshot, theme, backgroundBitmap, pulsePhase, w, h)
            drawGroundTrack(snapshot, theme, w, h)
            drawCollectibles(snapshot, theme, pulsePhase, w, h)
            drawObstacles(snapshot, theme, pulsePhase, w, h)
            drawMeteorStrikes(snapshot, theme, w, h)
            snapshot.boss?.let { drawMechaBoss(it, theme, pulsePhase, w, h) }
            drawRexDash(snapshot, theme, pulsePhase, w, h)
            drawParticles(snapshot, w, h)
        }
    }
}

private fun DrawScope.drawDesertBackdrop(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    val night = snapshot.nightFactor
    val skyTop = lerp(
        lerp(theme.bgTop, theme.accentTertiary.copy(alpha = 0.45f), 0.22f),
        Color(0xFF040512),
        night * 0.72f
    )
    val skyBottom = lerp(theme.bgBottom, Color(0xFF0C1028), night * 0.6f)

    drawRect(
        brush = Brush.verticalGradient(colors = listOf(skyTop, skyBottom)),
        size = size
    )
    if (backgroundBitmap != null) {
        drawImage(
            image = backgroundBitmap,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(w.toInt().coerceAtLeast(1), h.toInt().coerceAtLeast(1)),
            alpha = 0.26f
        )
    }

    // Synthwave sun / cyber moon transitioning with day-night cycle
    val sunY = h * (0.24f + night * 0.10f)
    val sunX = w * 0.62f
    val sunRadius = w * 0.13f
    val sunColor = lerp(theme.highlightGold, Color(0xFFE0F2FE), night)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(sunColor.copy(alpha = 0.35f), Color.Transparent),
            center = Offset(sunX, sunY),
            radius = sunRadius * 2.1f
        ),
        center = Offset(sunX, sunY),
        radius = sunRadius * 2.1f
    )
    drawCircle(
        color = sunColor.copy(alpha = 0.85f),
        radius = sunRadius,
        center = Offset(sunX, sunY)
    )
    if (night < 0.65f) {
        // Retro horizontal sun stripes during dusk/day
        for (s in 0..2) {
            val stripeY = sunY + sunRadius * (0.18f + s * 0.24f)
            drawRect(
                color = skyBottom.copy(alpha = (1f - night) * 0.75f),
                topLeft = Offset(sunX - sunRadius, stripeY),
                size = Size(sunRadius * 2f, sunRadius * 0.09f)
            )
        }
    }

    // Stars visible mostly at night
    val starAlphaBase = (0.18f + night * 0.75f).coerceIn(0.12f, 0.95f)
    for (i in 0 until 28) {
        val sx = (((i * 83 + 17) % 100) / 100f) * w
        val sy = (((i * 37 + 11) % 62) / 100f) * h
        val twinkle = 0.45f + 0.55f * sin(pulsePhase * 2.2f + i)
        drawCircle(
            color = Color.White.copy(alpha = starAlphaBase * twinkle),
            radius = if (i % 4 == 0) 2.2f else 1.3f,
            center = Offset(sx, sy)
        )
    }

    // Parallax desert mesas
    val groundPx = snapshot.groundY * h
    val mesaOffset = (snapshot.trackScrollOffset * w * 0.4f) % w
    val mesaColor = lerp(theme.surfaceElevated, theme.accentPrimary.copy(alpha = 0.18f), 0.25f)
    for (k in -1..2) {
        val baseX = k * (w * 0.45f) - mesaOffset
        val path = Path().apply {
            moveTo(baseX, groundPx)
            lineTo(baseX + w * 0.08f, groundPx - h * 0.14f)
            lineTo(baseX + w * 0.20f, groundPx - h * 0.14f)
            lineTo(baseX + w * 0.29f, groundPx - h * 0.06f)
            lineTo(baseX + w * 0.36f, groundPx - h * 0.09f)
            lineTo(baseX + w * 0.44f, groundPx)
            close()
        }
        drawPath(path = path, color = mesaColor.copy(alpha = 0.45f))
    }

    // Solar storm red tint overlay if active
    if (snapshot.activeEffects.any { it.kind == PowerUpKind.SOLAR_STORM }) {
        drawRect(
            color = DangerRed.copy(alpha = 0.08f + 0.04f * sin(pulsePhase * 10f)),
            size = size
        )
    }
}

private fun DrawScope.drawGroundTrack(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    w: Float,
    h: Float
) {
    val gy = snapshot.groundY * h
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(theme.surfaceCard.copy(alpha = 0.92f), theme.bgBottom)
        ),
        topLeft = Offset(0f, gy),
        size = Size(w, h - gy)
    )
    // Neon ground rail
    drawLine(
        color = theme.accentPrimary,
        start = Offset(0f, gy),
        end = Offset(w, gy),
        strokeWidth = 3.2f
    )
    drawLine(
        color = theme.accentSecondary.copy(alpha = 0.45f),
        start = Offset(0f, gy + 5f),
        end = Offset(w, gy + 5f),
        strokeWidth = 1.5f
    )

    // Scrolling ground dashes & pebbles
    val dashSpacing = w * 0.12f
    val offsetPx = (snapshot.trackScrollOffset * w) % dashSpacing
    var x = -offsetPx
    var idx = 0
    while (x < w + dashSpacing) {
        val yOff = gy + 12f + (idx % 3) * 10f
        drawRoundRect(
            color = theme.accentPrimary.copy(alpha = 0.35f),
            topLeft = Offset(x, yOff),
            size = Size(if (idx % 2 == 0) 22f else 10f, 3f),
            cornerRadius = CornerRadius(2f, 2f)
        )
        x += dashSpacing
        idx++
    }
}

private fun DrawScope.drawCollectibles(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    for (c in snapshot.collectibles) {
        val cx = c.x * w
        val cy = c.y * h
        val r = c.radius * w
        val pulse = 1f + 0.12f * sin(pulsePhase * 7f + c.id)

        when (c.kind) {
            CollectibleKind.FOSSIL -> {
                drawCircle(
                    color = theme.highlightGold.copy(alpha = 0.24f),
                    radius = r * 1.45f * pulse,
                    center = Offset(cx, cy)
                )
                drawCircle(color = theme.highlightGold, radius = r * 0.85f, center = Offset(cx, cy))
                drawCircle(color = Color.White.copy(alpha = 0.7f), radius = r * 0.32f, center = Offset(cx - r * 0.2f, cy - r * 0.2f))
            }
            CollectibleKind.ENERGY_METEOR -> {
                drawCircle(
                    color = theme.accentPrimary.copy(alpha = 0.32f),
                    radius = r * 1.75f * pulse,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = theme.accentPrimary,
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3f)
                )
                drawCircle(color = theme.highlightGold, radius = r * 0.62f, center = Offset(cx, cy))
                drawCircle(color = Color.White, radius = r * 0.28f, center = Offset(cx, cy))
            }
            CollectibleKind.POWER_UP -> {
                val pKind = c.powerUpKind ?: PowerUpKind.AMBER_SHIELD
                val col = when (pKind) {
                    PowerUpKind.AMBER_SHIELD -> theme.highlightGold
                    PowerUpKind.SLOW_FLUX -> theme.accentPrimary
                    PowerUpKind.FOSSIL_MAGNET -> theme.accentSecondary
                    PowerUpKind.DOUBLE_SCORE -> theme.positiveAccent
                    PowerUpKind.SOLAR_STORM, PowerUpKind.HYPER_SPEED -> DangerRed
                }
                drawCircle(color = col.copy(alpha = 0.28f), radius = r * 1.55f * pulse, center = Offset(cx, cy))
                drawRoundRect(
                    color = col,
                    topLeft = Offset(cx - r, cy - r * 0.78f),
                    size = Size(r * 2f, r * 1.56f),
                    cornerRadius = CornerRadius(r * 0.5f, r * 0.5f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(cx - r, cy - r * 0.78f),
                    size = Size(r * 2f, r * 1.56f),
                    cornerRadius = CornerRadius(r * 0.5f, r * 0.5f),
                    style = Stroke(width = 1.8f)
                )
                if (pKind.isMalus) {
                    val s = r * 0.38f
                    drawLine(Color.White, Offset(cx - s, cy - s), Offset(cx + s, cy + s), strokeWidth = 2.4f)
                    drawLine(Color.White, Offset(cx + s, cy - s), Offset(cx - s, cy + s), strokeWidth = 2.4f)
                } else {
                    drawCircle(Color.White, radius = r * 0.34f, center = Offset(cx, cy))
                }
            }
        }
    }
}

private fun DrawScope.drawObstacles(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    val cactusColor = theme.positiveAccent
    for (o in snapshot.obstacles) {
        val cx = o.x * w
        val ow = o.width * w
        val oh = o.height * h
        val bottom = o.bottomY * h
        val top = bottom - oh

        when (o.kind) {
            ObstacleKind.SMALL_CACTUS, ObstacleKind.TALL_CACTUS -> {
                drawSingleCactus(cx, top, ow, oh, cactusColor)
            }
            ObstacleKind.CACTUS_CLUSTER -> {
                drawSingleCactus(cx - ow * 0.26f, top + oh * 0.14f, ow * 0.42f, oh * 0.86f, cactusColor)
                drawSingleCactus(cx + ow * 0.24f, top, ow * 0.46f, oh, theme.accentSecondary)
            }
            ObstacleKind.BOULDER -> {
                val path = Path().apply {
                    moveTo(cx - ow * 0.5f, bottom)
                    lineTo(cx - ow * 0.40f, top + oh * 0.32f)
                    lineTo(cx - ow * 0.08f, top)
                    lineTo(cx + ow * 0.36f, top + oh * 0.20f)
                    lineTo(cx + ow * 0.5f, bottom)
                    close()
                }
                drawPath(path = path, color = theme.armorColor)
                drawPath(path = path, color = theme.accentTertiary.copy(alpha = 0.85f), style = Stroke(width = 2.2f))
                drawLine(
                    color = theme.accentPrimary.copy(alpha = 0.7f),
                    start = Offset(cx - ow * 0.1f, top + oh * 0.25f),
                    end = Offset(cx + ow * 0.16f, bottom - oh * 0.2f),
                    strokeWidth = 2f
                )
            }
            ObstacleKind.PTERODACTYL_LOW, ObstacleKind.PTERODACTYL_HIGH -> {
                drawPterodactyl(o, cx, top, ow, oh, theme, pulsePhase)
            }
        }
    }
}

private fun DrawScope.drawSingleCactus(
    cx: Float,
    top: Float,
    ow: Float,
    oh: Float,
    color: Color
) {
    val trunkW = ow * 0.46f
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - trunkW * 0.5f, top),
        size = Size(trunkW, oh),
        cornerRadius = CornerRadius(trunkW * 0.4f, trunkW * 0.4f)
    )
    // Left & right cyber arms
    val armW = trunkW * 0.7f
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - ow * 0.5f, top + oh * 0.28f),
        size = Size(armW, oh * 0.34f),
        cornerRadius = CornerRadius(armW * 0.4f, armW * 0.4f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - ow * 0.5f, top + oh * 0.52f),
        size = Size(ow * 0.5f, armW * 0.75f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(cx + ow * 0.5f - armW, top + oh * 0.20f),
        size = Size(armW, oh * 0.36f),
        cornerRadius = CornerRadius(armW * 0.4f, armW * 0.4f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(cx, top + oh * 0.46f),
        size = Size(ow * 0.5f, armW * 0.75f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    // Neon highlight core
    drawLine(
        color = Color.White.copy(alpha = 0.65f),
        start = Offset(cx, top + 4f),
        end = Offset(cx, top + oh - 4f),
        strokeWidth = 1.6f
    )
}

private fun DrawScope.drawPterodactyl(
    obs: ObstacleState,
    cx: Float,
    top: Float,
    ow: Float,
    oh: Float,
    theme: GameTheme,
    pulsePhase: Float
) {
    val flap = sin(obs.wingPhase + pulsePhase * 2f) * oh * 0.42f
    val bodyY = top + oh * 0.52f
    val wingCol = if (obs.kind.requiresDuck) DangerRed else theme.accentSecondary
    val bodyCol = if (obs.kind.requiresDuck) theme.malusTextColor else theme.accentPrimary

    // Body + beak pointing left
    val bodyPath = Path().apply {
        moveTo(cx - ow * 0.52f, bodyY) // beak tip
        lineTo(cx - ow * 0.14f, bodyY - oh * 0.24f)
        lineTo(cx + ow * 0.36f, bodyY - oh * 0.10f)
        lineTo(cx + ow * 0.48f, bodyY + oh * 0.12f)
        lineTo(cx - ow * 0.14f, bodyY + oh * 0.20f)
        close()
    }
    drawPath(path = bodyPath, color = bodyCol)

    // Animated flapping wing
    val wingPath = Path().apply {
        moveTo(cx - ow * 0.08f, bodyY - oh * 0.06f)
        lineTo(cx + ow * 0.14f, bodyY - oh * 0.52f + flap)
        lineTo(cx + ow * 0.34f, bodyY + oh * 0.04f)
        close()
    }
    drawPath(path = wingPath, color = wingCol)
    drawPath(path = wingPath, color = Color.White.copy(alpha = 0.6f), style = Stroke(width = 1.6f))

    // Glowing eye
    drawCircle(
        color = Color.White,
        radius = 2.6f,
        center = Offset(cx - ow * 0.22f, bodyY - oh * 0.06f)
    )
}

private fun DrawScope.drawMeteorStrikes(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    w: Float,
    h: Float
) {
    for (m in snapshot.meteorStrikes) {
        val mx = m.x * w
        val my = m.y * h
        drawLine(
            color = theme.accentPrimary.copy(alpha = 0.65f),
            start = Offset(mx - 24f, my),
            end = Offset(mx, my),
            strokeWidth = 6f
        )
        drawCircle(color = theme.highlightGold, radius = 9f, center = Offset(mx, my))
        drawCircle(color = Color.White, radius = 4.5f, center = Offset(mx, my))
    }
}

private fun DrawScope.drawMechaBoss(
    boss: BossState,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    val bx = boss.x * w
    val by = boss.y * h
    val bw = w * 0.15f
    val bh = h * 0.22f
    val flash = boss.hitFlash > 0.1f
    val hullColor = if (flash) Color.White else theme.explosiveColor
    val trimColor = if (flash) theme.highlightGold else theme.accentSecondary

    // Shadow aura
    drawCircle(
        color = hullColor.copy(alpha = 0.20f),
        radius = bw * 0.85f,
        center = Offset(bx, by - bh * 0.55f)
    )

    // Mecha legs animated
    val stride = sin(boss.phase * 2.2f) * 8f
    drawRoundRect(
        color = hullColor.copy(alpha = 0.85f),
        topLeft = Offset(bx - bw * 0.24f + stride, by - bh * 0.34f),
        size = Size(bw * 0.18f, bh * 0.34f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = hullColor.copy(alpha = 0.85f),
        topLeft = Offset(bx + bw * 0.06f - stride, by - bh * 0.34f),
        size = Size(bw * 0.18f, bh * 0.34f),
        cornerRadius = CornerRadius(4f, 4f)
    )

    // Armored torso
    drawRoundRect(
        color = hullColor,
        topLeft = Offset(bx - bw * 0.38f, by - bh * 0.78f),
        size = Size(bw * 0.76f, bh * 0.50f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    // Mecha head facing left
    drawRoundRect(
        color = hullColor,
        topLeft = Offset(bx - bw * 0.56f, by - bh * 1.02f),
        size = Size(bw * 0.56f, bh * 0.34f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    // Glowing core & visor
    drawCircle(
        color = theme.highlightGold,
        radius = bw * 0.12f,
        center = Offset(bx - bw * 0.05f, by - bh * 0.54f)
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(bx - bw * 0.48f, by - bh * 0.92f),
        size = Size(bw * 0.22f, bh * 0.08f),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = trimColor,
        topLeft = Offset(bx - bw * 0.38f, by - bh * 0.78f),
        size = Size(bw * 0.76f, bh * 0.50f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 2.4f)
    )
}

private fun DrawScope.drawRexDash(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    pulsePhase: Float,
    w: Float,
    h: Float
) {
    if (snapshot.playerInvulnTimer > 0f && ((pulsePhase * 18f).toInt() % 2 == 0)) {
        return
    }
    val px = snapshot.playerX * w
    val py = snapshot.playerY * h
    val ducking = snapshot.isDucking && !snapshot.isAirborne
    val dinoW = if (ducking) w * 0.095f else w * 0.068f
    val dinoH = if (ducking) h * 0.072f else h * 0.135f
    val bodyCol = theme.textPrimary
    val visorCol = theme.accentPrimary
    val accentCol = theme.accentSecondary

    // Magnet aura
    if (snapshot.activeEffects.any { it.kind == PowerUpKind.FOSSIL_MAGNET }) {
        drawCircle(
            color = accentCol.copy(alpha = 0.22f),
            radius = dinoW * 1.25f,
            center = Offset(px, py - dinoH * 0.5f),
            style = Stroke(width = 2f)
        )
    }

    // Amber shield bubble
    if (snapshot.shieldCharges > 0) {
        drawCircle(
            color = theme.highlightGold.copy(alpha = 0.18f),
            radius = dinoW * 1.1f,
            center = Offset(px, py - dinoH * 0.52f)
        )
        drawCircle(
            color = theme.highlightGold,
            radius = dinoW * 1.1f,
            center = Offset(px, py - dinoH * 0.52f),
            style = Stroke(width = 2.4f)
        )
    }

    if (ducking) {
        // Aerodynamic crouching cyber T-Rex
        drawRoundRect(
            color = bodyCol,
            topLeft = Offset(px - dinoW * 0.50f, py - dinoH * 0.88f),
            size = Size(dinoW * 0.85f, dinoH * 0.56f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Forward head
        drawRoundRect(
            color = bodyCol,
            topLeft = Offset(px + dinoW * 0.10f, py - dinoH * 0.96f),
            size = Size(dinoW * 0.44f, dinoH * 0.46f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        // Tail
        drawRoundRect(
            color = accentCol,
            topLeft = Offset(px - dinoW * 0.64f, py - dinoH * 0.74f),
            size = Size(dinoW * 0.22f, dinoH * 0.24f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Visor
        drawRoundRect(
            color = visorCol,
            topLeft = Offset(px + dinoW * 0.26f, py - dinoH * 0.86f),
            size = Size(dinoW * 0.22f, dinoH * 0.14f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    } else {
        // Tail
        drawRoundRect(
            color = accentCol,
            topLeft = Offset(px - dinoW * 0.68f, py - dinoH * 0.54f),
            size = Size(dinoW * 0.34f, dinoH * 0.18f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Torso
        drawRoundRect(
            color = bodyCol,
            topLeft = Offset(px - dinoW * 0.40f, py - dinoH * 0.72f),
            size = Size(dinoW * 0.66f, dinoH * 0.48f),
            cornerRadius = CornerRadius(8f, 8f)
        )
        // Head facing right
        drawRoundRect(
            color = bodyCol,
            topLeft = Offset(px - dinoW * 0.14f, py - dinoH),
            size = Size(dinoW * 0.72f, dinoH * 0.36f),
            cornerRadius = CornerRadius(7f, 7f)
        )
        // Cyber visor
        drawRoundRect(
            color = visorCol,
            topLeft = Offset(px + dinoW * 0.18f, py - dinoH * 0.90f),
            size = Size(dinoW * 0.32f, dinoH * 0.10f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        // Spine cyber glow
        drawRoundRect(
            color = visorCol.copy(alpha = 0.85f),
            topLeft = Offset(px - dinoW * 0.42f, py - dinoH * 0.68f),
            size = Size(dinoW * 0.12f, dinoH * 0.32f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }

    // Running legs animation
    val legSwing = if (snapshot.isAirborne) 0f else sin(snapshot.runCyclePhase) * 6f
    val legH = dinoH * 0.26f
    val legW = dinoW * 0.20f
    drawRoundRect(
        color = bodyCol,
        topLeft = Offset(px - dinoW * 0.22f + legSwing, py - legH),
        size = Size(legW, legH),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = accentCol,
        topLeft = Offset(px + dinoW * 0.04f - legSwing, py - legH),
        size = Size(legW, legH),
        cornerRadius = CornerRadius(3f, 3f)
    )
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
            radius = p.size,
            center = Offset(p.x * w, p.y * h)
        )
    }
}
