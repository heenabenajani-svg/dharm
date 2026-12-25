package com.example.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Selectable 60fps ambient theme atmospheres & kinetic FX layered cleanly on top of any palette.
 */
enum class AtmosphereFx(val label: String, val tagline: String, val badge: String) {
    AUTO("Smart Auto", "Matches your active theme automatically", "AUTO"),
    AURORA_DRIFT("Aurora Drift", "Flowing northern-lights plasma ribbons", "FX"),
    CYBER_MATRIX("Cyber Matrix", "Developer phosphor code rain", "DEV"),
    STARFIELD_WARP("Starfield", "Deep-space twinkling constellation drift", "COSMIC"),
    NEON_RIPPLES("Neon Ripples", "Expanding luminous sonar pulse rings", "PULSE"),
    GOLDEN_BOKEH("Golden Bokeh", "Luxury executive champagne glow orbs", "OWNER"),
    FIREBLAZE_EMBERS("Embers", "Rising volcanic fireblaze sparks", "FIRE"),
    NONE("Pure Clean", "Zero ambient particles for focus mode", "OFF");

    fun resolveFor(themeMode: AppThemeMode): AtmosphereFx {
        if (this != AUTO) return this
        return when (themeMode) {
            AppThemeMode.FIREBLAZE -> FIREBLAZE_EMBERS
            AppThemeMode.EMERALD_MATRIX -> CYBER_MATRIX
            AppThemeMode.ROYAL_VELVET -> GOLDEN_BOKEH
            AppThemeMode.COSMIC_NEON -> STARFIELD_WARP
            AppThemeMode.OBSIDIAN_CYBER -> NEON_RIPPLES
            AppThemeMode.DEEP_DARK, AppThemeMode.AURORA_EMBER -> AURORA_DRIFT
            AppThemeMode.SERENE_IVORY -> GOLDEN_BOKEH
            AppThemeMode.WHITE_GREY, AppThemeMode.LIGHT_DAY -> AURORA_DRIFT
        }
    }
}

private data class StarNode(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val phase: Float
)

private data class MatrixColumn(
    val xFrac: Float,
    val offset: Float,
    val speed: Float,
    val lengthFrac: Float
)

private data class BokehOrb(
    val xFrac: Float,
    val yFrac: Float,
    val radius: Float,
    val speedY: Float,
    val sway: Float,
    val phase: Float,
    val tintIndex: Int
)

/**
 * Non-interactive, GPU-friendly 60fps ambient atmosphere overlay.
 * Automatically pauses when animationLevel == REDUCED or resolved FX == NONE.
 */
@Composable
fun LiveAtmosphereOverlay(
    atmosphereFx: AtmosphereFx,
    themeMode: AppThemeMode,
    animationLevel: AnimationLevel,
    modifier: Modifier = Modifier
) {
    if (animationLevel == AnimationLevel.REDUCED) return
    val resolved = atmosphereFx.resolveFor(themeMode)
    if (resolved == AtmosphereFx.NONE) return

    if (resolved == AtmosphereFx.FIREBLAZE_EMBERS) {
        FireblazeEmberOverlay(
            active = true,
            animationLevel = animationLevel,
            modifier = modifier
        )
        return
    }

    val palette = LocalPulsePalette.current
    val intensity = if (animationLevel == AnimationLevel.ULTRA_FLUID) 1.0f else 0.55f
    val baseAlpha = if (palette.isDark) 0.34f * intensity else 0.14f * intensity

    val stars = remember(animationLevel) {
        val count = if (animationLevel == AnimationLevel.ULTRA_FLUID) 42 else 22
        List(count) { i ->
            StarNode(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                size = Random.nextFloat() * 2.8f + 1.1f,
                speed = Random.nextFloat() * 0.045f + 0.015f,
                phase = i * 0.8f
            )
        }
    }

    val columns = remember(animationLevel) {
        val count = if (animationLevel == AnimationLevel.ULTRA_FLUID) 18 else 10
        List(count) { idx ->
            MatrixColumn(
                xFrac = (idx + 0.5f) / count,
                offset = Random.nextFloat(),
                speed = Random.nextFloat() * 0.22f + 0.12f,
                lengthFrac = Random.nextFloat() * 0.22f + 0.12f
            )
        }
    }

    val bokehOrbs = remember(animationLevel) {
        val count = if (animationLevel == AnimationLevel.ULTRA_FLUID) 16 else 9
        List(count) { idx ->
            BokehOrb(
                xFrac = Random.nextFloat(),
                yFrac = Random.nextFloat(),
                radius = Random.nextFloat() * 44f + 18f,
                speedY = Random.nextFloat() * 0.04f + 0.018f,
                sway = Random.nextFloat() * 0.03f + 0.008f,
                phase = idx * 1.1f,
                tintIndex = idx % 3
            )
        }
    }

    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(resolved, animationLevel) {
        var last = 0L
        while (isActive) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                elapsedSec += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.05f)
                last = now
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (resolved) {
            AtmosphereFx.AURORA_DRIFT -> {
                for (band in 0 until 3) {
                    val phase = elapsedSec * (0.45f + band * 0.15f) + band * 1.8f
                    val baseY = h * (0.20f + band * 0.26f)
                    val path = Path().apply {
                        moveTo(0f, baseY)
                        val steps = 16
                        for (s in 0..steps) {
                            val px = w * (s.toFloat() / steps)
                            val wave = sin(s * 0.55f + phase) * 58f + cos(s * 0.28f - phase * 0.8f) * 28f
                            lineTo(px, baseY + wave)
                        }
                    }
                    val color = when (band) {
                        0 -> palette.primary
                        1 -> palette.secondary
                        else -> palette.tertiary
                    }
                    drawPath(
                        path = path,
                        color = color.copy(alpha = baseAlpha * (0.55f - band * 0.10f)),
                        style = Stroke(width = 76f - band * 14f, cap = StrokeCap.Round)
                    )
                }
            }

            AtmosphereFx.CYBER_MATRIX -> {
                val trailColor = if (palette.isDark) palette.primary else palette.secondary
                columns.forEach { col ->
                    val headY = ((col.offset + elapsedSec * col.speed) % 1.3f) - 0.15f
                    val x = col.xFrac * w
                    val tailStart = ((headY - col.lengthFrac) * h).coerceIn(0f, h)
                    val headPx = (headY * h).coerceIn(0f, h)
                    if (headPx > tailStart) {
                        drawLine(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    trailColor.copy(alpha = baseAlpha * 0.72f),
                                    trailColor.copy(alpha = (baseAlpha * 1.35f).coerceAtMost(0.55f))
                                ),
                                startY = tailStart,
                                endY = headPx
                            ),
                            start = Offset(x, tailStart),
                            end = Offset(x, headPx),
                            strokeWidth = 3.2f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = trailColor.copy(alpha = (baseAlpha * 1.5f).coerceAtMost(0.65f)),
                            radius = 3.4f,
                            center = Offset(x, headPx)
                        )
                    }
                }
            }

            AtmosphereFx.STARFIELD_WARP -> {
                stars.forEachIndexed { idx, s ->
                    val y = ((s.y - elapsedSec * s.speed) % 1f + 1f) % 1f
                    val twinkle = (sin(elapsedSec * 2.8f + s.phase) * 0.5f + 0.5f)
                    val starColor = when (idx % 3) {
                        0 -> Color.White
                        1 -> palette.secondary
                        else -> palette.primary
                    }
                    val center = Offset(s.x * w, y * h)
                    val alpha = (baseAlpha * (0.45f + twinkle * 0.9f)).coerceIn(0.05f, 0.70f)
                    drawCircle(color = starColor.copy(alpha = alpha * 0.35f), radius = s.size * 2.6f, center = center)
                    drawCircle(color = starColor.copy(alpha = alpha), radius = s.size, center = center)
                }
            }

            AtmosphereFx.NEON_RIPPLES -> {
                val center = Offset(w * 0.5f, h * 0.38f)
                val maxR = maxOf(w, h) * 0.65f
                for (r in 0 until 4) {
                    val progress = ((elapsedSec * 0.24f + r * 0.25f) % 1f)
                    val radius = progress * maxR
                    val ringAlpha = ((1f - progress) * baseAlpha * 0.95f).coerceIn(0f, 0.45f)
                    val ringColor = if (r % 2 == 0) palette.primary else palette.secondary
                    drawCircle(
                        color = ringColor.copy(alpha = ringAlpha),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 3.5f * (1f - progress * 0.4f))
                    )
                }
            }

            AtmosphereFx.GOLDEN_BOKEH -> {
                bokehOrbs.forEach { orb ->
                    val yProgress = ((orb.yFrac - elapsedSec * orb.speedY) % 1f + 1f) % 1f
                    val xDrift = (orb.xFrac + sin(elapsedSec * 0.9f + orb.phase) * orb.sway).coerceIn(0.02f, 0.98f)
                    val orbColor = when (orb.tintIndex) {
                        0 -> Color(0xFFF5B731)
                        1 -> palette.primary
                        else -> palette.tertiary
                    }
                    val alpha = ((1f - yProgress * 0.35f) * baseAlpha * 0.72f).coerceIn(0.03f, 0.32f)
                    val c = Offset(xDrift * w, yProgress * h)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(orbColor.copy(alpha = alpha), Color.Transparent),
                            center = c,
                            radius = orb.radius
                        ),
                        radius = orb.radius,
                        center = c
                    )
                }
            }

            else -> Unit
        }
    }
}

/**
 * Animated rotating aurora shimmer border for featured hero cards and active security shields.
 */
fun Modifier.shimmerGlowBorder(
    cornerRadius: Dp = 22.dp,
    strokeWidth: Dp = 1.5.dp,
    enabled: Boolean = true
): Modifier = composed {
    if (!enabled) return@composed this
    val palette = LocalPulsePalette.current
    val transition = rememberInfiniteTransition(label = "shimmer_glow_border")
    val angleDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_angle"
    )
    val rad = angleDeg * (PI / 180.0)
    val c1 = palette.primary.copy(alpha = 0.85f)
    val c2 = palette.secondary.copy(alpha = 0.55f)
    val c3 = palette.tertiary.copy(alpha = 0.72f)
    val brush = Brush.linearGradient(
        colors = listOf(c1, c2, c3, c1),
        start = Offset(
            x = (cos(rad) * 300f).toFloat(),
            y = (sin(rad) * 300f).toFloat()
        ),
        end = Offset(
            x = (cos(rad + PI) * 300f + 500f).toFloat(),
            y = (sin(rad + PI) * 300f + 500f).toFloat()
        )
    )
    this.border(width = strokeWidth, brush = brush, shape = RoundedCornerShape(cornerRadius))
}

/**
 * Gentle floating bob animation for showcase orbs, mascots, and primary hero icons.
 */
fun Modifier.kineticFloat(
    enabled: Boolean = true,
    amplitudePx: Float = 8f,
    durationMs: Int = 2600
): Modifier = composed {
    if (!enabled) return@composed this
    val transition = rememberInfiniteTransition(label = "kinetic_float")
    val offsetY by transition.animateFloat(
        initialValue = -amplitudePx,
        targetValue = amplitudePx,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    this.graphicsLayer {
        translationY = offsetY
    }
}
