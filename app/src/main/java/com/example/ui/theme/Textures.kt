package com.example.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sin

/**
 * Tactile micro-texture & workspace wallpaper surface using high-speed deterministic Canvas patterns.
 */
fun Modifier.workspaceBackdropTexture(
    palette: PulsePalette,
    texture: WallpaperTexture,
    chatOverrideTint: Color? = null
): Modifier = this
    .background(palette.background)
    .drawBehind {
        val w = size.width
        val h = size.height
        val tint = chatOverrideTint ?: palette.primary

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tint.copy(alpha = if (palette.isDark) 0.11f else 0.08f), Color.Transparent),
                center = Offset(w * 0.88f, h * 0.10f),
                radius = maxOf(w, h) * 0.7f
            )
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.secondary.copy(alpha = if (palette.isDark) 0.06f else 0.05f), Color.Transparent),
                center = Offset(w * 0.12f, h * 0.85f),
                radius = maxOf(w, h) * 0.55f
            )
        )

        when (texture) {
            WallpaperTexture.FINE_GRAIN -> {
                val step = 22.dp.toPx()
                val dotColor = if (palette.isDark) Color.White.copy(alpha = 0.032f) else Color.Black.copy(alpha = 0.03f)
                var x = 6f
                var col = 0
                while (x < w) {
                    var y = if (col % 2 == 0) 6f else 17f
                    while (y < h) {
                        drawCircle(color = dotColor, radius = 1.2f, center = Offset(x, y))
                        y += step
                    }
                    x += step
                    col++
                }
            }
            WallpaperTexture.DOT_MATRIX -> {
                val spacing = 22.dp.toPx()
                val dotColor = tint.copy(alpha = if (palette.isDark) 0.11f else 0.09f)
                var x = spacing * 0.5f
                while (x < w) {
                    var y = spacing * 0.5f
                    while (y < h) {
                        drawCircle(color = dotColor, radius = 1.45f, center = Offset(x, y))
                        y += spacing
                    }
                    x += spacing
                }
            }
            WallpaperTexture.CIRCUIT_GRID -> {
                val spacing = 36.dp.toPx()
                val lineColor = palette.hairlineBorder.copy(alpha = if (palette.isDark) 0.36f else 0.45f)
                var x = 0f
                while (x < w) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += spacing
                }
                var y = 0f
                while (y < h) {
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += spacing
                }
            }
            WallpaperTexture.GLASS_AURORA -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.tertiary.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(w * 0.55f, h * 0.45f),
                        radius = maxOf(w, h) * 0.58f
                    )
                )
            }
            WallpaperTexture.NEURAL_WAVES -> {
                val waveColor = tint.copy(alpha = if (palette.isDark) 0.12f else 0.08f)
                val rows = 6
                for (r in 0 until rows) {
                    val baseY = h * (0.14f + r * 0.15f)
                    val path = Path()
                    var x = 0f
                    while (x <= w) {
                        val y = baseY + sin((x / w) * 6.28f + r * 0.9f) * 22f
                        if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                        x += 24f
                    }
                    drawPath(path, color = waveColor, style = Stroke(width = 1.4f))
                }
            }
            WallpaperTexture.SOLID_MINIMAL -> Unit
        }
    }

fun Modifier.frostedPanel(
    palette: PulsePalette,
    cornerRadius: Dp = 22.dp,
    elevated: Boolean = false
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(
        brush = Brush.verticalGradient(
            colors = listOf(
                (if (elevated) palette.surfaceHighest else palette.surfaceElevated).copy(alpha = if (palette.isDark) 0.96f else 0.99f),
                palette.surface.copy(alpha = if (palette.isDark) 0.92f else 0.96f)
            )
        )
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            listOf(
                palette.primary.copy(alpha = if (palette.isDark) 0.55f else 0.36f),
                palette.hairlineBorder.copy(alpha = if (palette.isDark) 0.78f else 0.85f),
                palette.secondary.copy(alpha = if (palette.isDark) 0.48f else 0.30f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )

fun Modifier.floatingDockSurface(
    palette: PulsePalette,
    cornerRadius: Dp = 28.dp
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(
        brush = Brush.verticalGradient(
            colors = if (palette.isDark) {
                listOf(
                    palette.surfaceHighest.copy(alpha = 0.94f),
                    palette.surface.copy(alpha = 0.96f)
                )
            } else {
                listOf(
                    palette.surfaceElevated.copy(alpha = 0.97f),
                    palette.surface.copy(alpha = 0.95f)
                )
            }
        )
    )
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            listOf(
                palette.primary.copy(alpha = if (palette.isDark) 0.46f else 0.28f),
                palette.hairlineBorder.copy(alpha = 0.82f),
                palette.secondary.copy(alpha = if (palette.isDark) 0.38f else 0.24f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )

fun Modifier.auroraAccentBorder(
    palette: PulsePalette,
    cornerRadius: Dp = 20.dp,
    strokeWidth: Dp = 1.3.dp
): Modifier = this.border(
    width = strokeWidth,
    brush = Brush.linearGradient(
        listOf(
            palette.primary.copy(alpha = 0.78f),
            palette.secondary.copy(alpha = 0.68f),
            palette.tertiary.copy(alpha = 0.60f)
        )
    ),
    shape = RoundedCornerShape(cornerRadius)
)

/**
 * Redesigned iconic vector emblem for Dharm:
 * Tri-color aurora rounded tile + geometric spark + lightning chat pulse.
 */
@Composable
fun PulseDevLogo(
    modifier: Modifier = Modifier,
    primaryColor: Color = LocalPulsePalette.current.primary,
    secondaryColor: Color = LocalPulsePalette.current.secondary,
    tertiaryColor: Color = LocalPulsePalette.current.tertiary,
    containerColor: Color = LocalPulsePalette.current.surfaceElevated
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.08f

        drawRoundRect(
            brush = Brush.linearGradient(listOf(containerColor, containerColor.copy(alpha = 0.85f))),
            cornerRadius = CornerRadius(w * 0.30f, w * 0.30f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(primaryColor, secondaryColor, tertiaryColor)),
            cornerRadius = CornerRadius(w * 0.30f, w * 0.30f),
            style = Stroke(width = w * 0.06f)
        )

        val boltPath = Path().apply {
            moveTo(w * 0.56f, pad * 2.1f)
            lineTo(w * 0.30f, h * 0.53f)
            lineTo(w * 0.49f, h * 0.53f)
            lineTo(w * 0.43f, h - pad * 2.1f)
            lineTo(w * 0.72f, h * 0.45f)
            lineTo(w * 0.52f, h * 0.45f)
            close()
        }
        drawPath(
            path = boltPath,
            brush = Brush.linearGradient(listOf(primaryColor, secondaryColor))
        )

        drawCircle(
            color = tertiaryColor,
            radius = w * 0.065f,
            center = Offset(w * 0.76f, h * 0.24f)
        )
    }
}
