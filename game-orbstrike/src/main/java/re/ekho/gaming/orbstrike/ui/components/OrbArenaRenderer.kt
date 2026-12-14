package re.ekho.gaming.orbstrike.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.IntSize
import re.ekho.gaming.core.ui.theme.GameTheme
import re.ekho.gaming.orbstrike.engine.ARENA_HEIGHT
import re.ekho.gaming.orbstrike.engine.CANNON_X
import re.ekho.gaming.orbstrike.engine.CANNON_Y
import re.ekho.gaming.orbstrike.engine.DANGER_ROW
import re.ekho.gaming.orbstrike.engine.GRID_COLS
import re.ekho.gaming.orbstrike.engine.GRID_ROWS
import re.ekho.gaming.orbstrike.engine.GameRenderSnapshot
import re.ekho.gaming.orbstrike.engine.ORB_RADIUS
import re.ekho.gaming.orbstrike.engine.OrbKind
import re.ekho.gaming.orbstrike.engine.ROW_STEP_Y
import kotlin.math.cos
import kotlin.math.sin

private val DefaultOrbColors = listOf(
    Color(0xFF38BDF8), // Sky Crystal
    Color(0xFFF43F5E), // Coral Rose
    Color(0xFF34D399), // Sea Emerald
    Color(0xFFFACC15), // Solar Gold
    Color(0xFFA855F7), // Aurora Violet
    Color(0xFFFB923C)  // Amber Flame
)

fun orbElementColor(colorIndex: Int, theme: GameTheme): Color {
    val palette = theme.brickPalette
    return if (palette.size >= 6) {
        palette[colorIndex.mod(palette.size)]
    } else {
        DefaultOrbColors[colorIndex.mod(DefaultOrbColors.size)]
    }
}

@Composable
fun OrbArenaCanvas(
    snapshot: GameRenderSnapshot,
    theme: GameTheme,
    backgroundBitmap: ImageBitmap?,
    trajectoryPoints: List<Pair<Float, Float>>,
    pulsePhase: Float,
    screenShakeEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val unit = minOf(size.width / GRID_COLS.toFloat(), size.height / ARENA_HEIGHT)
        val arenaW = unit * GRID_COLS
        val arenaH = unit * ARENA_HEIGHT
        val offsetX = (size.width - arenaW) * 0.5f
        val offsetY = (size.height - arenaH) * 0.5f

        val shakeAmp = if (screenShakeEnabled) snapshot.screenShake * unit * 0.18f else 0f
        val shakeX = if (shakeAmp > 0f) sin(pulsePhase * 52f) * shakeAmp else 0f
        val shakeY = if (shakeAmp > 0f) cos(pulsePhase * 47f) * shakeAmp else 0f

        withTransform({
            translate(left = offsetX + shakeX, top = offsetY + shakeY)
        }) {
            // Optional custom theme background image
            if (backgroundBitmap != null) {
                drawImage(
                    image = backgroundBitmap,
                    dstSize = IntSize(arenaW.toInt().coerceAtLeast(1), arenaH.toInt().coerceAtLeast(1)),
                    alpha = 0.24f
                )
            }

            // Subtle arena interior gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        theme.bgTop.copy(alpha = 0.58f),
                        theme.bgBottom.copy(alpha = 0.72f)
                    )
                ),
                topLeft = Offset.Zero,
                size = Size(arenaW, arenaH)
            )

            // Side crystal walls
            drawLine(
                color = theme.accentPrimary.copy(alpha = 0.45f),
                start = Offset(0f, 0f),
                end = Offset(0f, arenaH),
                strokeWidth = 3f
            )
            drawLine(
                color = theme.accentPrimary.copy(alpha = 0.45f),
                start = Offset(arenaW, 0f),
                end = Offset(arenaW, arenaH),
                strokeWidth = 3f
            )

            // Danger threshold line (just above cannon)
            val dangerY = (ORB_RADIUS + (DANGER_ROW - 0.35f) * ROW_STEP_Y) * unit
            drawLine(
                color = Color(0xFFEF4444).copy(alpha = 0.42f + 0.18f * sin(pulsePhase * 4f)),
                start = Offset(unit * 0.15f, dangerY),
                end = Offset(arenaW - unit * 0.15f, dangerY),
                strokeWidth = 2.4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), pulsePhase * 28f)
            )

            // Aim trajectory dotted guide with bounces
            if (snapshot.isAiming && snapshot.flyingOrb == null && trajectoryPoints.size >= 2) {
                val aimColor = when (snapshot.currentOrb.kind) {
                    OrbKind.RAINBOW -> Color(0xFFE879F9)
                    OrbKind.SOLAR_BOMB -> Color(0xFFF97316)
                    OrbKind.LIGHTNING -> Color(0xFF38BDF8)
                    else -> orbElementColor(snapshot.currentOrb.colorIndex, theme)
                }
                val path = Path().apply {
                    val first = trajectoryPoints.first()
                    moveTo(first.first * unit, first.second * unit)
                    for (i in 1 until trajectoryPoints.size) {
                        val pt = trajectoryPoints[i]
                        lineTo(pt.first * unit, pt.second * unit)
                    }
                }
                drawPath(
                    path = path,
                    color = aimColor.copy(alpha = 0.75f),
                    style = Stroke(
                        width = 3.6f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 11f), -pulsePhase * 45f)
                    )
                )
                val endPt = trajectoryPoints.last()
                drawCircle(
                    color = aimColor.copy(alpha = 0.45f),
                    radius = unit * 0.34f,
                    center = Offset(endPt.first * unit, endPt.second * unit),
                    style = Stroke(width = 2.5f)
                )
            }

            // Hexagonal orb grid
            val orbRadiusPx = ORB_RADIUS * unit * 0.94f
            for (r in 0 until GRID_ROWS) {
                val indented = ((r + snapshot.rowParityOffset) and 1) == 1
                val maxC = if (indented) GRID_COLS - 1 else GRID_COLS
                val cy = (ORB_RADIUS + r * ROW_STEP_Y) * unit
                for (c in 0 until maxC) {
                    val cell = snapshot.grid[r][c]
                    if (cell.isEmpty) continue
                    val cx = (if (indented) c + 1.0f else c + 0.5f) * unit
                    drawOrbSphere(
                        center = Offset(cx, cy),
                        radius = orbRadiusPx,
                        kind = cell.kind,
                        colorIndex = cell.colorIndex,
                        hp = cell.hp,
                        theme = theme,
                        pulsePhase = pulsePhase
                    )
                }
            }

            // Falling cascade orbs
            for (f in snapshot.fallingOrbs) {
                val alpha = (f.life / f.maxLife).coerceIn(0f, 1f)
                drawOrbSphere(
                    center = Offset(f.x * unit, f.y * unit),
                    radius = orbRadiusPx * (0.75f + 0.25f * alpha),
                    kind = f.kind,
                    colorIndex = f.colorIndex,
                    hp = 1,
                    theme = theme,
                    pulsePhase = pulsePhase,
                    alpha = alpha
                )
            }

            // Flying orb
            snapshot.flyingOrb?.let { flying ->
                drawOrbSphere(
                    center = Offset(flying.x * unit, flying.y * unit),
                    radius = orbRadiusPx,
                    kind = flying.orb.kind,
                    colorIndex = flying.orb.colorIndex,
                    hp = 1,
                    theme = theme,
                    pulsePhase = pulsePhase
                )
            }

            // Pop particles
            for (p in snapshot.particles) {
                val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
                val col = orbElementColor(p.colorIndex, theme)
                drawCircle(
                    color = col.copy(alpha = alpha * 0.9f),
                    radius = p.radius * unit * alpha,
                    center = Offset(p.x * unit, p.y * unit)
                )
            }

            // Crystal Cannon Base & Barrel
            val cannonCenter = Offset(CANNON_X * unit, CANNON_Y * unit)
            val barrelLen = unit * 1.05f
            val tipX = cannonCenter.x + cos(snapshot.aimAngleRad) * barrelLen
            val tipY = cannonCenter.y + sin(snapshot.aimAngleRad) * barrelLen

            // Outer glowing ring
            drawCircle(
                color = theme.accentPrimary.copy(alpha = 0.18f),
                radius = unit * 0.92f,
                center = cannonCenter
            )
            drawCircle(
                color = theme.accentPrimary.copy(alpha = 0.55f),
                radius = unit * 0.78f,
                center = cannonCenter,
                style = Stroke(width = 2.4f)
            )
            // Aim pointer barrel
            drawLine(
                color = theme.accentSecondary.copy(alpha = 0.85f),
                start = cannonCenter,
                end = Offset(tipX, tipY),
                strokeWidth = unit * 0.24f,
                cap = StrokeCap.Round
            )

            // Active orb loaded in cannon
            if (snapshot.flyingOrb == null) {
                drawOrbSphere(
                    center = cannonCenter,
                    radius = orbRadiusPx * 0.98f,
                    kind = snapshot.currentOrb.kind,
                    colorIndex = snapshot.currentOrb.colorIndex,
                    hp = 1,
                    theme = theme,
                    pulsePhase = pulsePhase
                )
            }

            // Next orb preview docked on the left of the cannon
            val nextCenter = Offset((CANNON_X - 1.55f) * unit, (CANNON_Y + 0.12f) * unit)
            drawCircle(
                color = theme.surfaceElevated.copy(alpha = 0.8f),
                radius = unit * 0.46f,
                center = nextCenter
            )
            drawOrbSphere(
                center = nextCenter,
                radius = orbRadiusPx * 0.68f,
                kind = snapshot.nextOrb.kind,
                colorIndex = snapshot.nextOrb.colorIndex,
                hp = 1,
                theme = theme,
                pulsePhase = pulsePhase
            )
        }
    }
}

private fun DrawScope.drawOrbSphere(
    center: Offset,
    radius: Float,
    kind: OrbKind,
    colorIndex: Int,
    hp: Int,
    theme: GameTheme,
    pulsePhase: Float,
    alpha: Float = 1f
) {
    when (kind) {
        OrbKind.STONE -> {
            val stoneBase = if (hp >= 2) Color(0xFF64748B) else Color(0xFF94A3B8)
            val stoneDark = Color(0xFF334155)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(lerp(stoneBase, Color.White, 0.25f), stoneBase, stoneDark),
                    center = Offset(center.x - radius * 0.3f, center.y - radius * 0.3f),
                    radius = radius * 1.4f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.35f * alpha),
                radius = radius,
                center = center,
                style = Stroke(width = 2f)
            )
            if (hp == 1) {
                // Cracked fissure lines
                drawLine(
                    color = Color(0xFF0F172A).copy(alpha = 0.85f * alpha),
                    start = Offset(center.x - radius * 0.45f, center.y - radius * 0.25f),
                    end = Offset(center.x + radius * 0.1f, center.y + radius * 0.1f),
                    strokeWidth = 2.4f
                )
                drawLine(
                    color = Color(0xFF0F172A).copy(alpha = 0.85f * alpha),
                    start = Offset(center.x + radius * 0.1f, center.y + radius * 0.1f),
                    end = Offset(center.x + radius * 0.42f, center.y - radius * 0.15f),
                    strokeWidth = 2.2f
                )
            }
        }

        OrbKind.RAINBOW -> {
            val shimmer = (sin(pulsePhase * 6f) * 0.5f + 0.5f)
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF38BDF8),
                        Color(0xFFA855F7),
                        Color(0xFFF43F5E),
                        Color(0xFFFACC15),
                        Color(0xFF34D399),
                        Color(0xFF38BDF8)
                    ),
                    center = center
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            drawCircle(
                color = Color.White.copy(alpha = (0.55f + 0.3f * shimmer) * alpha),
                radius = radius * 0.42f,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.75f * alpha),
                radius = radius,
                center = center,
                style = Stroke(width = 2.2f)
            )
        }

        OrbKind.SOLAR_BOMB -> {
            val pulse = (sin(pulsePhase * 8f) * 0.5f + 0.5f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFEF08A), Color(0xFFF97316), Color(0xFF991B1B)),
                    center = center,
                    radius = radius * 1.2f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            drawCircle(
                color = Color(0xFFFACC15).copy(alpha = (0.5f + 0.4f * pulse) * alpha),
                radius = radius * (0.72f + 0.12f * pulse),
                center = center,
                style = Stroke(width = 2.5f)
            )
        }

        OrbKind.LIGHTNING -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8), Color(0xFF1D4ED8)),
                    center = center,
                    radius = radius * 1.25f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            // Horizontal bolt motif
            drawLine(
                color = Color(0xFFFEF08A).copy(alpha = 0.95f * alpha),
                start = Offset(center.x - radius * 0.55f, center.y),
                end = Offset(center.x + radius * 0.55f, center.y),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.7f * alpha),
                radius = radius,
                center = center,
                style = Stroke(width = 2f)
            )
        }

        else -> {
            val base = orbElementColor(colorIndex, theme)
            val highlight = lerp(base, Color.White, 0.48f)
            val deep = lerp(base, Color.Black, 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(highlight, base, deep),
                    center = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f),
                    radius = radius * 1.38f
                ),
                radius = radius,
                center = center,
                alpha = alpha
            )
            // Glossy crystal specular dot
            drawCircle(
                color = Color.White.copy(alpha = 0.55f * alpha),
                radius = radius * 0.24f,
                center = Offset(center.x - radius * 0.3f, center.y - radius * 0.32f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.32f * alpha),
                radius = radius,
                center = center,
                style = Stroke(width = 1.4f)
            )
        }
    }
}
