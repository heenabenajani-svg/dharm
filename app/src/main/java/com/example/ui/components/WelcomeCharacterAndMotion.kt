package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalPulsePalette

/**
 * Animated "Sangam Spark" Welcome Mascot Character:
 * - Smooth 60fps floating bob animation
 * - Friendly blinking eyes & rosy cheeks
 * - Waving right arm
 * - Orbiting spark/ember halo
 */
@Composable
fun DharmWelcomeCharacter(
    size: Dp = 74.dp,
    primaryColor: Color? = null,
    secondaryColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val c1 = primaryColor ?: palette.primary
    val c2 = secondaryColor ?: palette.secondary
    val infinite = rememberInfiniteTransition(label = "welcome_mascot")

    val bob by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mascot_bob"
    )
    val wave by infinite.animateFloat(
        initialValue = -22f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "mascot_wave"
    )
    val blink by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 3600
                1f at 0
                1f at 3200
                0.12f at 3360
                1f at 3520
            },
            RepeatMode.Restart
        ),
        label = "mascot_blink"
    )
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
        label = "mascot_orbit"
    )

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { translationY = bob }
    ) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h * 0.54f

        // Soft glowing aura behind mascot
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c1.copy(alpha = 0.38f), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(cx, cy)
        )

        // Orbiting sparkle dot
        val rad = Math.toRadians(orbitAngle.toDouble())
        val ox = cx + kotlin.math.cos(rad).toFloat() * w * 0.42f
        val oy = cy * 0.85f + kotlin.math.sin(rad).toFloat() * h * 0.14f
        drawCircle(color = Color(0xFFFFB300), radius = w * 0.045f, center = Offset(ox, oy))

        // Antenna & glowing crown orb
        drawLine(
            color = c1,
            start = Offset(cx, h * 0.24f),
            end = Offset(cx, h * 0.11f),
            strokeWidth = w * 0.04f,
            cap = StrokeCap.Round
        )
        drawCircle(color = c2, radius = w * 0.065f, center = Offset(cx, h * 0.09f))

        // Waving right arm
        rotate(degrees = wave, pivot = Offset(w * 0.78f, h * 0.56f)) {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(c1, c2)),
                topLeft = Offset(w * 0.76f, h * 0.38f),
                size = Size(w * 0.12f, h * 0.24f),
                cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
            )
            drawCircle(color = Color(0xFFFFD8A8), radius = w * 0.065f, center = Offset(w * 0.82f, h * 0.36f))
        }

        // Left resting arm
        drawRoundRect(
            color = c1.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.12f, h * 0.50f),
            size = Size(w * 0.11f, h * 0.22f),
            cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
        )

        // Rounded bot/buddy head-body
        drawRoundRect(
            brush = Brush.linearGradient(listOf(c1, c2)),
            topLeft = Offset(w * 0.20f, h * 0.24f),
            size = Size(w * 0.60f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.20f, w * 0.20f)
        )
        // Glossy face visor
        drawRoundRect(
            color = Color(0xFF0A1018),
            topLeft = Offset(w * 0.27f, h * 0.33f),
            size = Size(w * 0.46f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )

        // Blinking eyes
        val eyeH = (w * 0.11f) * blink
        drawRoundRect(
            color = Color(0xFF4ADE80),
            topLeft = Offset(w * 0.34f, h * 0.46f - eyeH / 2f),
            size = Size(w * 0.10f, eyeH.coerceAtLeast(3f)),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawRoundRect(
            color = Color(0xFF4ADE80),
            topLeft = Offset(w * 0.56f, h * 0.46f - eyeH / 2f),
            size = Size(w * 0.10f, eyeH.coerceAtLeast(3f)),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )

        // Rosy cheeks
        drawCircle(color = Color(0xFFFF5C8A).copy(alpha = 0.55f), radius = w * 0.032f, center = Offset(w * 0.34f, h * 0.56f))
        drawCircle(color = Color(0xFFFF5C8A).copy(alpha = 0.55f), radius = w * 0.032f, center = Offset(w * 0.66f, h * 0.56f))

        // Happy smile arc
        drawArc(
            color = Color(0xFFFFFFFF),
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(w * 0.42f, h * 0.51f),
            size = Size(w * 0.16f, h * 0.09f),
            style = Stroke(width = w * 0.028f, cap = StrokeCap.Round)
        )

        // Cute hover shadow below character
        drawOval(
            color = c1.copy(alpha = 0.25f),
            topLeft = Offset(w * 0.28f, h * 0.85f),
            size = Size(w * 0.44f, h * 0.08f)
        )
    }
}

/**
 * Welcome Hero Banner with animated mascot, personalized role greeting, and shimmering quick action buttons.
 */
@Composable
fun WelcomeCharacterBanner(
    userName: String,
    roleTitle: String,
    areaLabel: String,
    onCreateReel: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val bannerAnim = rememberInfiniteTransition(label = "banner_shimmer")
    val shift by bannerAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "banner_grad_shift"
    )
    val glowBorder = Brush.linearGradient(
        colors = listOf(
            palette.primary,
            palette.secondary,
            Color(0xFFFF5722),
            palette.tertiary,
            palette.primary
        ),
        start = Offset(shift * 420f, 0f),
        end = Offset(420f + shift * 220f, 260f)
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.5.dp, glowBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            palette.primary.copy(alpha = 0.16f + shift * 0.08f),
                            palette.surfaceElevated,
                            palette.secondary.copy(alpha = 0.14f + (1f - shift) * 0.08f)
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DharmWelcomeCharacter(size = 74.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Welcome back, ${userName.substringBefore(" ")}! 👋",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Sangam Spark is ready for $roleTitle • $areaLabel. Shoot reels, call live, explore maps & ask unlimited AI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedGlowPillButton(
                    label = "🎬 Reel",
                    accent = Color(0xFFFF3E7F),
                    onClick = onCreateReel,
                    modifier = Modifier.weight(1f)
                )
                AnimatedGlowPillButton(
                    label = "🗺️ Maps",
                    accent = palette.primary,
                    onClick = onOpenMaps,
                    modifier = Modifier.weight(1f)
                )
                AnimatedGlowPillButton(
                    label = "✨ Pro AI",
                    accent = Color(0xFFFFC845),
                    onClick = onOpenAi,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * Tactile spring-bounce animated glowing pill button with continuous sheen shimmer.
 */
@Composable
fun AnimatedGlowPillButton(
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "glow_btn_scale"
    )
    val sheenAnim = rememberInfiniteTransition(label = "pill_sheen")
    val sheenAlpha by sheenAnim.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pill_alpha"
    )
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = accent.copy(alpha = if (pressed) 0.42f else sheenAlpha),
        border = BorderStroke(1.3.dp, accent.copy(alpha = if (pressed) 1f else 0.85f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(100.dp))
            .clickable(interactionSource = interactionSource, indication = ripple(color = accent), onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
        }
    }
}
