package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberMuted
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.DeepBlack
import kotlin.math.cos
import kotlin.math.sin

enum class AlarmArtworkStyle(val id: String, val title: String, val subtitle: String) {
    FLOWING_SHAPES("flowing_shapes", "Flowing Shapes", "Organic undulating luxury ribbons"),
    ANIMATED_GRADIENTS("animated_gradients", "Celestial Aurora", "Luminous dynamic gradient sweeps"),
    GLOWING_CIRCLES("glowing_circles", "Concentric Halos", "Pulsing resonant energy rings"),
    ABSTRACT_PATTERNS("abstract_patterns", "Horological Gears", "Rotating mechanical watchwork"),
    MINIMALIST_CLOCK("minimalist_clock", "Timepiece Chrono", "Live precision balance oscillation")
}

@Composable
fun AlarmArtworkBackground(
    style: AlarmArtworkStyle,
    modifier: Modifier = Modifier
) {
    when (style) {
        AlarmArtworkStyle.FLOWING_SHAPES -> FlowingShapesArtwork(modifier)
        AlarmArtworkStyle.ANIMATED_GRADIENTS -> AnimatedGradientsArtwork(modifier)
        AlarmArtworkStyle.GLOWING_CIRCLES -> GlowingCirclesArtwork(modifier)
        AlarmArtworkStyle.ABSTRACT_PATTERNS -> AbstractPatternsArtwork(modifier)
        AlarmArtworkStyle.MINIMALIST_CLOCK -> MinimalistClockArtwork(modifier)
    }
}

@Composable
fun FlowingShapesArtwork(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "flowing_shapes")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Flowing Wave Ribbon 1 (Background ambient)
        val path1 = Path().apply {
            moveTo(0f, height * 0.45f)
            val steps = 40
            for (i in 0..steps) {
                val x = (width / steps) * i
                val y = height * 0.45f + sin(phase + i * 0.22f) * 45f + cos(phase * 0.5f + i * 0.15f) * 25f
                lineTo(x, y)
            }
            lineTo(width, height)
            lineTo(0f, height)
            close()
        }
        drawPath(
            path = path1,
            brush = Brush.verticalGradient(
                colors = listOf(AmberPrimary.copy(alpha = 0.12f), Color.Transparent),
                startY = height * 0.35f,
                endY = height
            )
        )

        // Flowing Wave Ribbon 2 (Foreground crest)
        val path2 = Path().apply {
            moveTo(0f, height * 0.52f)
            val steps = 40
            for (i in 0..steps) {
                val x = (width / steps) * i
                val y = height * 0.52f + sin(phase * 1.3f + i * 0.28f + 1.2f) * 55f
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = path2,
            color = AmberPrimary.copy(alpha = 0.35f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )

        // Flowing Wave Ribbon 3 (Subtle secondary crest)
        val path3 = Path().apply {
            val steps = 40
            for (i in 0..steps) {
                val x = (width / steps) * i
                val y = height * 0.58f + cos(phase * 0.8f + i * 0.2f) * 40f
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
        }
        drawPath(
            path = path3,
            color = AmberGlow.copy(alpha = 0.22f),
            style = Stroke(width = 2f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun AnimatedGradientsArtwork(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "aurora_gradient")
    val animOffset by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "animOffset"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        val centerX = width * (0.3f + animOffset * 0.4f)
        val centerY = height * (0.35f + (1f - animOffset) * 0.3f)

        // Radial celestial bloom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AmberPrimary.copy(alpha = 0.20f),
                    AmberMuted.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(centerX, centerY),
                radius = width * 0.85f
            ),
            center = Offset(centerX, centerY),
            radius = width * 0.85f
        )

        // Secondary counter-light
        val counterX = width * (0.8f - animOffset * 0.4f)
        val counterY = height * (0.65f - (1f - animOffset) * 0.25f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AmberGlow.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(counterX, counterY),
                radius = width * 0.65f
            ),
            center = Offset(counterX, counterY),
            radius = width * 0.65f
        )
    }
}

@Composable
fun GlowingCirclesArtwork(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "glowing_rings")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.38f)
        val maxRadius = size.width * 0.72f

        // Draw 3 expanding concentric rings with trailing fade
        for (i in 0 until 3) {
            val offsetProgress = (pulse + i * 0.333f) % 1f
            val currentRadius = offsetProgress * maxRadius
            val alpha = (1f - offsetProgress).coerceIn(0f, 1f) * 0.4f

            drawCircle(
                color = AmberPrimary.copy(alpha = alpha),
                radius = currentRadius,
                center = center,
                style = Stroke(width = 2.5f * (1f - offsetProgress * 0.5f))
            )
        }

        // Inner glowing core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AmberPrimary.copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = center,
                radius = 110f
            ),
            radius = 110f,
            center = center
        )
    }
}

@Composable
fun AbstractPatternsArtwork(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "horology_gears")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.36f)

        // Outer Gear Ring (Slow clockwise)
        rotate(degrees = rotation, pivot = center) {
            drawCircle(
                color = AmberPrimary.copy(alpha = 0.15f),
                radius = 140f,
                center = center,
                style = Stroke(width = 2f)
            )

            // Gear Teeth
            val teeth = 16
            for (i in 0 until teeth) {
                val angle = (i * (360f / teeth)) * (Math.PI / 180.0)
                val x1 = center.x + (140f * cos(angle)).toFloat()
                val y1 = center.y + (140f * sin(angle)).toFloat()
                val x2 = center.x + (152f * cos(angle)).toFloat()
                val y2 = center.y + (152f * sin(angle)).toFloat()
                drawLine(
                    color = AmberPrimary.copy(alpha = 0.22f),
                    start = Offset(x1, y1),
                    end = Offset(x2, y2),
                    strokeWidth = 3f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Inner Constellation Ring (Counter-clockwise)
        rotate(degrees = -rotation * 1.5f, pivot = center) {
            drawCircle(
                color = AmberGlow.copy(alpha = 0.10f),
                radius = 90f,
                center = center,
                style = Stroke(width = 1.5f)
            )

            // Dial nodes
            val nodes = 8
            for (i in 0 until nodes) {
                val angle = (i * (360f / nodes)) * (Math.PI / 180.0)
                val x = center.x + (90f * cos(angle)).toFloat()
                val y = center.y + (90f * sin(angle)).toFloat()
                drawCircle(
                    color = AmberPrimary.copy(alpha = 0.3f),
                    radius = 4f,
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
fun MinimalistClockArtwork(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "minimalist_timepiece")
    val pendulumAngle by transition.animateFloat(
        initialValue = -18f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pendulum"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height * 0.34f)

        // Precision dial ring
        drawCircle(
            color = AmberPrimary.copy(alpha = 0.18f),
            radius = 125f,
            center = center,
            style = Stroke(width = 1.5f)
        )

        // 12 hour ticks
        for (i in 0 until 12) {
            val angle = (i * 30f) * (Math.PI / 180.0)
            val isQuarter = i % 3 == 0
            val innerR = if (isQuarter) 110f else 117f
            val x1 = center.x + (innerR * cos(angle)).toFloat()
            val y1 = center.y + (innerR * sin(angle)).toFloat()
            val x2 = center.x + (125f * cos(angle)).toFloat()
            val y2 = center.y + (125f * sin(angle)).toFloat()

            drawLine(
                color = if (isQuarter) AmberPrimary.copy(alpha = 0.6f) else AmberPrimary.copy(alpha = 0.25f),
                start = Offset(x1, y1),
                end = Offset(x2, y2),
                strokeWidth = if (isQuarter) 2.5f else 1.2f
            )
        }

        // Oscillating balance arm / escapement
        rotate(degrees = pendulumAngle, pivot = center) {
            drawLine(
                color = AmberPrimary.copy(alpha = 0.45f),
                start = center,
                end = Offset(center.x, center.y + 100f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = AmberPrimary.copy(alpha = 0.7f),
                radius = 8f,
                center = Offset(center.x, center.y + 100f)
            )
        }
    }
}
