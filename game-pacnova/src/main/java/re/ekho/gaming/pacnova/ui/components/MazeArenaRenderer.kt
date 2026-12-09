package re.ekho.gaming.pacnova.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import re.ekho.gaming.core.ui.components.drawThemeBackground
import re.ekho.gaming.pacnova.engine.Direction
import re.ekho.gaming.pacnova.engine.GameRenderSnapshot
import re.ekho.gaming.pacnova.engine.GhostRenderState
import re.ekho.gaming.pacnova.engine.GhostState
import re.ekho.gaming.pacnova.engine.TileKind
import re.ekho.gaming.pacnova.engine.unpackCol
import re.ekho.gaming.pacnova.engine.unpackRow
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun MazeArenaCanvas(
    snapshot: GameRenderSnapshot,
    pulsePhase: Float,
    backgroundBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    val theme = snapshot.theme
    val shape = RoundedCornerShape(18.dp)

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clip(shape)
            .background(theme.bgTop)
            .border(1.5.dp, theme.borderGlow.copy(alpha = 0.55f), shape)
    ) {
        val shakeDx = if (snapshot.shakeIntensity > 0.02f) {
            (Random.nextFloat() * 2f - 1f) * snapshot.shakeIntensity * 7f
        } else 0f
        val shakeDy = if (snapshot.shakeIntensity > 0.02f) {
            (Random.nextFloat() * 2f - 1f) * snapshot.shakeIntensity * 7f
        } else 0f

        translate(shakeDx, shakeDy) {
            drawThemeBackground(theme = theme, phase = pulsePhase, intensity = 0.85f)

            if (backgroundBitmap != null) {
                drawImage(
                    image = backgroundBitmap,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
                    alpha = if (theme.isLight) 0.16f else 0.24f
                )
            }

            if (snapshot.cols <= 0 || snapshot.rows <= 0 || snapshot.tiles.isEmpty()) return@translate

            val tileSize = minOf(size.width / snapshot.cols.toFloat(), size.height / snapshot.rows.toFloat())
            val boardW = tileSize * snapshot.cols
            val boardH = tileSize * snapshot.rows
            val offsetX = (size.width - boardW) * 0.5f
            val offsetY = (size.height - boardH) * 0.5f

            val wallFill = if (theme.isLight) {
                theme.accentPrimary.copy(alpha = 0.18f)
            } else {
                theme.accentPrimary.copy(alpha = 0.15f)
            }
            val wallBorder = theme.accentPrimary.copy(alpha = if (theme.isLight) 0.88f else 0.72f)

            // 1. Maze walls, gate & warp tunnels
            for (r in 0 until snapshot.rows) {
                val rowList = snapshot.tiles[r]
                for (c in 0 until snapshot.cols) {
                    val left = offsetX + c * tileSize
                    val top = offsetY + r * tileSize
                    when (rowList[c]) {
                        TileKind.WALL -> {
                            val pad = tileSize * 0.10f
                            val wallSize = tileSize - pad * 2f
                            drawRoundRect(
                                color = wallFill,
                                topLeft = Offset(left + pad, top + pad),
                                size = Size(wallSize, wallSize),
                                cornerRadius = CornerRadius(tileSize * 0.24f, tileSize * 0.24f)
                            )
                            drawRoundRect(
                                color = wallBorder,
                                topLeft = Offset(left + pad, top + pad),
                                size = Size(wallSize, wallSize),
                                cornerRadius = CornerRadius(tileSize * 0.24f, tileSize * 0.24f),
                                style = Stroke(width = (tileSize * 0.09f).coerceAtLeast(1.4f))
                            )
                        }
                        TileKind.GATE -> {
                            drawLine(
                                color = theme.accentSecondary,
                                start = Offset(left + tileSize * 0.08f, top + tileSize * 0.5f),
                                end = Offset(left + tileSize * 0.92f, top + tileSize * 0.5f),
                                strokeWidth = (tileSize * 0.18f).coerceAtLeast(2.5f),
                                cap = StrokeCap.Round
                            )
                        }
                        TileKind.TUNNEL -> {
                            drawCircle(
                                color = theme.accentSecondary.copy(alpha = 0.24f),
                                radius = tileSize * 0.36f,
                                center = Offset(left + tileSize * 0.5f, top + tileSize * 0.5f)
                            )
                        }
                        TileKind.EMPTY -> Unit
                    }
                }
            }

            // 2. Pellets & Power Orbs
            val pelletColor = if (theme.isLight) Color(0xFF0F172A).copy(alpha = 0.8f) else Color.White.copy(alpha = 0.88f)
            for (packed in snapshot.pellets) {
                val c = unpackCol(packed)
                val r = unpackRow(packed)
                drawCircle(
                    color = pelletColor,
                    radius = (tileSize * 0.12f).coerceAtLeast(2.2f),
                    center = Offset(offsetX + (c + 0.5f) * tileSize, offsetY + (r + 0.5f) * tileSize)
                )
            }

            val orbScale = 0.85f + abs(sin(pulsePhase * 6.28f)) * 0.28f
            val orbColor = if (theme.isLight) Color(0xFFD97706) else theme.highlightGold
            for (packed in snapshot.powerOrbs) {
                val c = unpackCol(packed)
                val r = unpackRow(packed)
                val center = Offset(offsetX + (c + 0.5f) * tileSize, offsetY + (r + 0.5f) * tileSize)
                drawCircle(color = orbColor.copy(alpha = 0.32f), radius = tileSize * 0.38f * orbScale, center = center)
                drawCircle(color = orbColor, radius = tileSize * 0.24f * orbScale, center = center)
            }

            // 3. Tactical Pickups
            for (p in snapshot.pickups) {
                val center = Offset(offsetX + (p.col + 0.5f) * tileSize, offsetY + (p.row + 0.5f) * tileSize)
                drawPacNovaPickup(
                    type = p.type,
                    center = center,
                    radius = tileSize * 0.34f
                )
            }

            // 4. Shockwaves & Particles
            for (sw in snapshot.shockwaves) {
                drawCircle(
                    color = sw.color.copy(alpha = sw.alpha * 0.65f),
                    radius = sw.radius * tileSize,
                    center = Offset(offsetX + sw.x * tileSize, offsetY + sw.y * tileSize),
                    style = Stroke(width = (tileSize * 0.14f).coerceAtLeast(2f))
                )
            }
            for (pt in snapshot.particles) {
                drawCircle(
                    color = pt.color.copy(alpha = pt.alpha),
                    radius = pt.radius * tileSize,
                    center = Offset(offsetX + pt.x * tileSize, offsetY + pt.y * tileSize)
                )
            }

            // 5. PacNova Player
            val pState = snapshot.player
            val px = offsetX + pState.x * tileSize
            val py = offsetY + pState.y * tileSize
            val pacRadius = tileSize * 0.42f
            val pacColor = Color(0xFFFACC15)
            val flashAlpha = if (pState.invulnTimer > 0f && ((pState.invulnTimer * 12f).toInt() % 2 == 0)) 0.42f else 1f

            if (pState.hasShield) {
                drawCircle(
                    color = Color(0xFF10B981).copy(alpha = 0.55f),
                    radius = pacRadius * 1.32f,
                    center = Offset(px, py),
                    style = Stroke(width = (tileSize * 0.10f).coerceAtLeast(2f))
                )
            }
            if (pState.magnetTimer > 0f) {
                drawCircle(
                    color = pacColor.copy(alpha = 0.35f),
                    radius = pacRadius * 1.50f,
                    center = Offset(px, py),
                    style = Stroke(width = (tileSize * 0.08f).coerceAtLeast(1.5f))
                )
            }

            val baseAngle = when (pState.direction) {
                Direction.RIGHT, Direction.NONE -> 0f
                Direction.DOWN -> 90f
                Direction.LEFT -> 180f
                Direction.UP -> 270f
            }
            val mouth = pState.mouthAngleDeg.coerceIn(4f, 48f)
            drawCircle(
                color = pacColor.copy(alpha = 0.24f * flashAlpha),
                radius = pacRadius * 1.25f,
                center = Offset(px, py)
            )
            drawArc(
                color = pacColor.copy(alpha = flashAlpha),
                startAngle = baseAngle + mouth,
                sweepAngle = 360f - mouth * 2f,
                useCenter = true,
                topLeft = Offset(px - pacRadius, py - pacRadius),
                size = Size(pacRadius * 2f, pacRadius * 2f)
            )

            // 6. Ghosts & Archonte Boss
            for (ghost in snapshot.ghosts) {
                drawGhostSprite(
                    ghost = ghost,
                    center = Offset(offsetX + ghost.x * tileSize, offsetY + ghost.y * tileSize),
                    tileSize = tileSize,
                    frightenedRemaining = snapshot.frightenedTimer,
                    freezeActive = pState.freezeTimer > 0f
                )
            }
        }
    }
}

private fun DrawScope.drawGhostSprite(
    ghost: GhostRenderState,
    center: Offset,
    tileSize: Float,
    frightenedRemaining: Float,
    freezeActive: Boolean
) {
    val scale = if (ghost.isBoss) 1.24f else 1.0f
    val r = tileSize * 0.40f * scale

    if (ghost.state == GhostState.EYES_RETURNING) {
        drawGhostEyes(center, r, ghost.direction, pupilColor = Color(0xFF0284C7))
        return
    }

    val isFlashing = ghost.state == GhostState.FRIGHTENED &&
        frightenedRemaining in 0.01f..2.0f &&
        ((frightenedRemaining * 8f).toInt() % 2 == 0)

    val bodyColor = when {
        ghost.state == GhostState.FRIGHTENED && isFlashing -> Color.White
        ghost.state == GhostState.FRIGHTENED -> Color(0xFF2563EB)
        freezeActive -> Color(0xFF93C5FD)
        else -> ghost.color
    }

    if (ghost.isBoss) {
        drawCircle(
            color = bodyColor.copy(alpha = 0.26f),
            radius = r * 1.38f,
            center = center
        )
    }

    // Classic dome + scalloped skirt
    val bodyPath = Path().apply {
        moveTo(center.x - r, center.y + r * 0.9f)
        lineTo(center.x - r, center.y - r * 0.1f)
        cubicTo(
            center.x - r, center.y - r * 1.15f,
            center.x + r, center.y - r * 1.15f,
            center.x + r, center.y - r * 0.1f
        )
        lineTo(center.x + r, center.y + r * 0.9f)
        lineTo(center.x + r * 0.5f, center.y + r * 0.62f)
        lineTo(center.x, center.y + r * 0.9f)
        lineTo(center.x - r * 0.5f, center.y + r * 0.62f)
        close()
    }
    drawPath(bodyPath, bodyColor)

    if (ghost.state == GhostState.FRIGHTENED) {
        val eyeCol = if (isFlashing) Color(0xFF1E3A8A) else Color.White
        drawCircle(eyeCol, r * 0.14f, Offset(center.x - r * 0.32f, center.y - r * 0.2f))
        drawCircle(eyeCol, r * 0.14f, Offset(center.x + r * 0.32f, center.y - r * 0.2f))
        drawLine(
            color = eyeCol,
            start = Offset(center.x - r * 0.45f, center.y + r * 0.28f),
            end = Offset(center.x + r * 0.45f, center.y + r * 0.28f),
            strokeWidth = (r * 0.14f).coerceAtLeast(1.8f),
            cap = StrokeCap.Round
        )
    } else {
        drawGhostEyes(center, r, ghost.direction, pupilColor = Color(0xFF0F172A))
    }

    // Royal crown for Boss Archonte
    if (ghost.isBoss) {
        val crownPath = Path().apply {
            val baseY = center.y - r * 0.92f
            moveTo(center.x - r * 0.48f, baseY)
            lineTo(center.x - r * 0.32f, baseY - r * 0.42f)
            lineTo(center.x, baseY - r * 0.16f)
            lineTo(center.x + r * 0.32f, baseY - r * 0.42f)
            lineTo(center.x + r * 0.48f, baseY)
            close()
        }
        drawPath(crownPath, Color(0xFFFACC15))
    }
}

private fun DrawScope.drawGhostEyes(
    center: Offset,
    r: Float,
    dir: Direction,
    pupilColor: Color
) {
    val lx = center.x - r * 0.34f
    val rx = center.x + r * 0.34f
    val ey = center.y - r * 0.18f
    drawCircle(Color.White, r * 0.24f, Offset(lx, ey))
    drawCircle(Color.White, r * 0.24f, Offset(rx, ey))

    val pxOff = dir.dx * r * 0.09f
    val pyOff = dir.dy * r * 0.09f
    drawCircle(pupilColor, r * 0.12f, Offset(lx + pxOff, ey + pyOff))
    drawCircle(pupilColor, r * 0.12f, Offset(rx + pxOff, ey + pyOff))
}
