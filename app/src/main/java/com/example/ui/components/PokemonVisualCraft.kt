package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.example.data.model.PokemonType
import com.example.ui.theme.DarkScaffoldBg
import com.example.ui.theme.InkObsidian

/**
 * Adaptive Contrast Ink: sharp Obsidian (#0F172A) on bright elemental colors,
 * crisp pure white (#FFFFFF) on deep/saturated elemental colors.
 */
fun PokemonType.adaptiveInkColor(): Color = when (this) {
    PokemonType.GROUND,
    PokemonType.ELECTRIC,
    PokemonType.ICE,
    PokemonType.FAIRY,
    PokemonType.NORMAL,
    PokemonType.STEEL,
    PokemonType.GRASS -> InkObsidian
    else -> Color.White
}

/**
 * Soft top luminous highlight for rich elemental gradients and pills.
 */
fun PokemonType.luminousTopColor(): Color = lerp(this.color, Color.White, 0.22f)

/**
 * Slightly deepened bottom tone for rich elemental pill depth.
 */
fun PokemonType.deepBottomColor(): Color = lerp(this.color, Color.Black, 0.16f)

/**
 * Ultra-clean geometric Pokéball vector watermark rendered at subtle ambient opacity (0.04f–0.07f).
 * Gives authentic Pokémon studio identity to cards, hero banners, arenas, and drawer headers.
 */
@Composable
fun PokeballWatermark(
    modifier: Modifier = Modifier,
    tint: Color = Color.White,
    alpha: Float = 0.055f,
    strokeFraction: Float = 0.09f
) {
    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        if (diameter <= 0f) return@Canvas
        val radius = diameter * 0.44f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val center = Offset(cx, cy)
        val strokeW = (diameter * strokeFraction).coerceAtLeast(1.8f)
        val drawColor = tint.copy(alpha = alpha)

        val innerRingR = radius * 0.34f
        val coreDotR = radius * 0.15f
        val bandGap = strokeW * 1.15f

        // Upper & lower outer semicircle arcs leaving a clean horizontal equator channel
        val arcTopLeft = Offset(cx - radius, cy - radius)
        val arcSize = Size(radius * 2f, radius * 2f)
        drawArc(
            color = drawColor,
            startAngle = 192f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        drawArc(
            color = drawColor,
            startAngle = 12f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Left & right equator bars connecting outer ring to center button ring
        drawLine(
            color = drawColor,
            start = Offset(cx - radius + strokeW * 0.2f, cy),
            end = Offset(cx - innerRingR - bandGap * 0.35f, cy),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = drawColor,
            start = Offset(cx + innerRingR + bandGap * 0.35f, cy),
            end = Offset(cx + radius - strokeW * 0.2f, cy),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )

        // Center ring & core button
        drawCircle(
            color = drawColor,
            radius = innerRingR,
            center = center,
            style = Stroke(width = strokeW * 0.82f)
        )
        drawCircle(
            color = drawColor,
            radius = coreDotR,
            center = center
        )
    }
}

/**
 * Dynamic radial elemental aura placed behind Pokémon sprites so every Pokémon
 * radiates its signature elemental energy against Midnight Indigo / Elevated Slate surfaces.
 */
@Composable
fun ElementalRadialGlow(
    primaryColor: Color,
    secondaryColor: Color? = null,
    modifier: Modifier = Modifier,
    intensity: Float = 0.26f
) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension * 0.54f
        if (radius <= 0f) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)

        if (secondaryColor != null && secondaryColor != primaryColor) {
            // Dual-element split ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = intensity),
                        primaryColor.copy(alpha = intensity * 0.35f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.38f, size.height * 0.44f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width * 0.38f, size.height * 0.44f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryColor.copy(alpha = intensity * 0.9f),
                        secondaryColor.copy(alpha = intensity * 0.3f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.64f, size.height * 0.56f),
                    radius = radius * 0.92f
                ),
                radius = radius * 0.92f,
                center = Offset(size.width * 0.64f, size.height * 0.56f)
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = intensity),
                        primaryColor.copy(alpha = intensity * 0.32f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }
    }
}

/**
 * Deep Midnight Indigo canvas with an ultra-subtle ambient top radial tint so screens feel rich and dimensional.
 */
@Composable
fun AmbientScreenBackdrop(
    tintColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(DarkScaffoldBg, tintColor, 0.08f),
                        DarkScaffoldBg,
                        DarkScaffoldBg
                    )
                )
            )
    )
}
