package com.example.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class FunnyBurstEvent(
    val id: Long,
    val emojis: List<String>,
    val intense: Boolean = false
)

private data class LiveParticle(
    val emoji: String,
    val xFrac: Float,
    val yFrac: Float,
    val vx: Float,
    val vy: Float,
    val rotSpeed: Float,
    val sizeSp: Float,
    val color: Color,
    val ageSec: Float = 0f,
    val maxAgeSec: Float = 1.6f
)

/**
 * 60fps GPU-friendly funny emoji + confetti burst overlay.
 * Automatically activates whenever users send messages, react, close deals, generate AI media, or hit the Party button.
 */
@Composable
fun CelebrationBurstOverlay(
    burstEvent: FunnyBurstEvent?,
    animationLevel: AnimationLevel,
    modifier: Modifier = Modifier
) {
    if (animationLevel == AnimationLevel.REDUCED) return

    val particles = remember { mutableStateListOf<LiveParticle>() }
    val palette = LocalPulsePalette.current

    LaunchedEffect(burstEvent?.id) {
        if (burstEvent == null) return@LaunchedEffect
        val count = if (burstEvent.intense) 26 else 12
        val colors = listOf(palette.primary, palette.secondary, palette.tertiary, palette.warning, palette.danger)
        repeat(count) { idx ->
            val angle = Random.nextDouble(-Math.PI * 0.9, -Math.PI * 0.1)
            val speed = Random.nextFloat() * 0.7f + 0.35f
            particles += LiveParticle(
                emoji = burstEvent.emojis[idx % burstEvent.emojis.size],
                xFrac = 0.2f + Random.nextFloat() * 0.6f,
                yFrac = 0.78f + Random.nextFloat() * 0.12f,
                vx = (cos(angle) * speed).toFloat() * 0.55f,
                vy = (sin(angle) * speed).toFloat() * 1.15f,
                rotSpeed = (Random.nextFloat() - 0.5f) * 260f,
                sizeSp = Random.nextFloat() * 14f + 16f,
                color = colors[idx % colors.size],
                maxAgeSec = if (burstEvent.intense) 1.9f else 1.25f
            )
        }
        // Keep bounded for blazingly fast rendering even with repeated triggers
        if (particles.size > 60) {
            particles.removeRange(0, particles.size - 60)
        }
    }

    LaunchedEffect(particles.isNotEmpty()) {
        if (particles.isEmpty()) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive && particles.isNotEmpty()) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                val iter = particles.listIterator()
                while (iter.hasNext()) {
                    val p = iter.next()
                    val nextAge = p.ageSec + dt
                    if (nextAge >= p.maxAgeSec) {
                        iter.remove()
                    } else {
                        iter.set(
                            p.copy(
                                xFrac = p.xFrac + p.vx * dt,
                                yFrac = p.yFrac + p.vy * dt,
                                vy = p.vy + 1.35f * dt,
                                ageSec = nextAge
                            )
                        )
                    }
                }
            }
        }
    }

    if (particles.isEmpty()) return

    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxW = constraints.maxWidth.toFloat()
        val maxH = constraints.maxHeight.toFloat()
        // Crisp geometric confetti sparks in Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            particles.forEach { p ->
                val alpha = (1f - (p.ageSec / p.maxAgeSec)).coerceIn(0f, 1f)
                drawCircle(
                    color = p.color.copy(alpha = alpha * 0.55f),
                    radius = 5f,
                    center = Offset(size.width * p.xFrac, size.height * p.yFrac)
                )
            }
        }
        // Bouncy emoji particles
        particles.forEachIndexed { i, p ->
            key(i to p.emoji) {
                val alpha = (1f - (p.ageSec / p.maxAgeSec)).coerceIn(0f, 1f)
                val px = (maxW * p.xFrac).roundToInt()
                val py = (maxH * p.yFrac).roundToInt()
                Text(
                    text = p.emoji,
                    fontSize = p.sizeSp.sp,
                    modifier = Modifier
                        .offset { IntOffset(px, py) }
                        .graphicsLayer {
                            this.alpha = alpha
                            rotationZ = p.rotSpeed * p.ageSec
                            val pop = if (p.ageSec < 0.18f) p.ageSec / 0.18f * 1.15f else 1f
                            scaleX = pop
                            scaleY = pop
                        }
                )
            }
        }
    }
}

/**
 * Tactile jelly-squish & bouncy spring click modifier.
 */
fun Modifier.jellyClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "jelly_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Bouncy funny pop-in container for chat messages and cards.
 */
@Composable
fun FunnyPopIn(
    animationLevel: AnimationLevel,
    content: @Composable () -> Unit
) {
    if (animationLevel == AnimationLevel.REDUCED) {
        content()
        return
    }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)) +
            scaleIn(
                initialScale = if (animationLevel == AnimationLevel.ULTRA_FLUID) 0.84f else 0.94f,
                animationSpec = spring(
                    dampingRatio = if (animationLevel == AnimationLevel.ULTRA_FLUID) Spring.DampingRatioMediumBouncy else Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) +
            slideInVertically(
                initialOffsetY = { it / 5 },
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
            )
    ) {
        content()
    }
}

/**
 * Playful floating / wobbling wrapper for celebration icons, party triggers, and active AI badges.
 */
@Composable
fun FunnyWiggleBox(
    active: Boolean = true,
    amplitudeDeg: Float = 6f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!active) {
        Box(modifier = modifier) { content() }
        return
    }
    val infinite = rememberInfiniteTransition(label = "funny_wiggle")
    val angle by infinite.animateFloat(
        initialValue = -amplitudeDeg,
        targetValue = amplitudeDeg,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wiggle_deg"
    )
    Box(
        modifier = modifier.graphicsLayer { rotationZ = angle }
    ) {
        content()
    }
}

/**
 * Rotating hilarious micro-copy ticker shown while Sangam AI or AI Photo/Video Studio is generating.
 */
@Composable
fun FunnyThinkingTicker(isMediaGeneration: Boolean = false): String {
    val lines = remember(isMediaGeneration) {
        if (isMediaGeneration) {
            listOf(
                "Bribing the pixels with espresso… ☕",
                "Teaching AI how fingers & physics work… 🎨",
                "Polishing cinematic lens flare x9000… ✨",
                "Convincing server hamsters to pedal faster… 🐹",
                "Adding extra drama & sparkle… 🎬"
            )
        } else {
            listOf(
                "Cooking up a genius + funny reply… ⚡",
                "Checking coffee levels & stack overflow… ☕",
                "Translating chaos into profit… 💸",
                "Summoning big-brain energy… 🧠"
            )
        }
    }
    var idx by remember { mutableIntStateOf(0) }
    LaunchedEffect(lines) {
        while (true) {
            delay(2100)
            idx = (idx + 1) % lines.size
        }
    }
    return lines[idx]
}

private data class EmberParticle(
    val xFrac: Float,
    val yFrac: Float,
    val radius: Float,
    val speedY: Float,
    val swayAmp: Float,
    val phase: Float,
    val color: Color
)

/**
 * Ambient rising ember particles & volcanic horizon glow for Fireblaze mode.
 */
@Composable
fun FireblazeEmberOverlay(
    active: Boolean,
    animationLevel: AnimationLevel,
    modifier: Modifier = Modifier
) {
    if (!active || animationLevel == AnimationLevel.REDUCED) return
    val count = if (animationLevel == AnimationLevel.ULTRA_FLUID) 24 else 12
    val embers = remember(count) {
        val colors = listOf(Color(0xFFFF5722), Color(0xFFFFB300), Color(0xFFFF2A6D), Color(0xFFFF8A50))
        List(count) { i ->
            EmberParticle(
                xFrac = Random.nextFloat(),
                yFrac = Random.nextFloat(),
                radius = Random.nextFloat() * 3.8f + 2.0f,
                speedY = Random.nextFloat() * 0.14f + 0.08f,
                swayAmp = Random.nextFloat() * 0.025f + 0.008f,
                phase = i * 0.7f,
                color = colors[i % colors.size]
            )
        }
    }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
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
        embers.forEach { e ->
            val yProgress = ((e.yFrac - elapsedSec * e.speedY) % 1f + 1f) % 1f
            val xDrift = e.xFrac + sin(elapsedSec * 2.2f + e.phase) * e.swayAmp
            val alpha = ((1f - yProgress) * 0.55f).coerceIn(0.08f, 0.55f)
            val center = Offset(size.width * xDrift.coerceIn(0.02f, 0.98f), size.height * yProgress)
            drawCircle(
                color = e.color.copy(alpha = alpha * 0.35f),
                radius = e.radius * 2.6f,
                center = center
            )
            drawCircle(
                color = e.color.copy(alpha = alpha),
                radius = e.radius,
                center = center
            )
        }
    }
}

