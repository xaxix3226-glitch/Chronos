package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness5
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

enum class SunriseTheme(
    val title: String,
    val nightColor: Color,
    val horizonGlow: Color,
    val sunColor: Color,
    val morningSky: Color
) {
    GOLDEN_DAWN(
        "Golden Dawn",
        Color(0xFF0A0A14),
        Color(0xFFCC5500),
        Color(0xFFFFB300),
        Color(0xFFFFE082)
    ),
    CRIMSON_HORIZON(
        "Crimson Horizon",
        Color(0xFF0F0814),
        Color(0xFFC2185B),
        Color(0xFFFF7043),
        Color(0xFFFFCCBC)
    ),
    NORDIC_SKY(
        "Nordic Sky",
        Color(0xFF08101E),
        Color(0xFF3F51B5),
        Color(0xFFFFD54F),
        Color(0xFFE1F5FE)
    ),
    FOREST_MIST(
        "Forest Mist",
        Color(0xFF06140E),
        Color(0xFF2E7D32),
        Color(0xFFFFCA28),
        Color(0xFFE8F5E9)
    );

    companion object {
        fun fromName(name: String): SunriseTheme {
            return values().find { it.title.equals(name, ignoreCase = true) } ?: GOLDEN_DAWN
        }
    }
}

/**
 * Animated Sunrise Canvas rendering a circadian light bloom and rising sun.
 * progress is 0f (pre-dawn midnight) to 1f (brilliant full daylight morning).
 */
@Composable
fun SunriseSimulationCanvas(
    progress: Float,
    theme: SunriseTheme,
    modifier: Modifier = Modifier
) {
    val clampedProgress = progress.coerceIn(0f, 1f)

    // Ray pulse animation
    val rayRotation = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        rayRotation.animateTo(
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(25000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            )
        )
    }

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // 1. Dynamic Circadian Gradient Sky
        // Interpolate colors based on progress
        val currentSkyTop = lerpColor(theme.nightColor, theme.nightColor.copy(alpha = 0.85f), clampedProgress * 0.5f)
        val currentSkyMiddle = lerpColor(theme.nightColor, theme.horizonGlow, clampedProgress * 0.8f)
        val currentSkyBottom = lerpColor(theme.nightColor, theme.morningSky, clampedProgress)

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(currentSkyTop, currentSkyMiddle, currentSkyBottom),
                startY = 0f,
                endY = height
            )
        )

        // 2. Rising Sun Position
        // Starts below horizon (height * 0.85f) and rises up to center (height * 0.40f)
        val startY = height * 0.82f
        val targetY = height * 0.38f
        val sunY = startY - (startY - targetY) * clampedProgress
        val sunX = width / 2f
        val baseRadius = width * 0.18f
        val sunRadius = baseRadius * (0.8f + clampedProgress * 0.35f)

        // 3. Radiant Sun Rays & Corona (appears as progress increases)
        if (clampedProgress > 0.05f) {
            val rayAlpha = ((clampedProgress - 0.05f) / 0.95f).coerceIn(0f, 0.75f)
            val rayCount = 16
            val rayLength = sunRadius * (1.4f + clampedProgress * 0.8f)
            val angleStep = (2 * Math.PI / rayCount).toFloat()
            val currentRot = Math.toRadians(rayRotation.value.toDouble()).toFloat()

            for (i in 0 until rayCount) {
                val angle = i * angleStep + currentRot
                val startOffset = Offset(
                    x = sunX + cos(angle) * (sunRadius * 1.05f),
                    y = sunY + sin(angle) * (sunRadius * 1.05f)
                )
                val endOffset = Offset(
                    x = sunX + cos(angle) * rayLength,
                    y = sunY + sin(angle) * rayLength
                )
                drawLine(
                    color = theme.sunColor.copy(alpha = rayAlpha * 0.45f),
                    start = startOffset,
                    end = endOffset,
                    strokeWidth = 3.dp.toPx()
                )
            }

            // Corona outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.sunColor.copy(alpha = rayAlpha * 0.6f),
                        theme.horizonGlow.copy(alpha = rayAlpha * 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(sunX, sunY),
                    radius = sunRadius * 2.2f
                ),
                radius = sunRadius * 2.2f,
                center = Offset(sunX, sunY)
            )
        }

        // 4. Glowing Sun Core
        val coreAlpha = (0.2f + clampedProgress * 0.8f).coerceIn(0.2f, 1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = coreAlpha),
                    theme.sunColor.copy(alpha = coreAlpha),
                    theme.horizonGlow.copy(alpha = coreAlpha * 0.7f)
                ),
                center = Offset(sunX, sunY),
                radius = sunRadius
            ),
            radius = sunRadius,
            center = Offset(sunX, sunY)
        )

        // 5. Horizon Mist & Silhouette layer at bottom
        val mistAlpha = (0.3f + clampedProgress * 0.5f).coerceIn(0f, 0.9f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    theme.horizonGlow.copy(alpha = mistAlpha * 0.4f),
                    theme.morningSky.copy(alpha = mistAlpha * 0.2f)
                ),
                startY = height * 0.65f,
                endY = height
            )
        )
    }
}

/**
 * Overlay status bar showing live Sunrise time progress and gradual volume percentage.
 */
@Composable
fun SunriseStatusCard(
    progress: Float,
    elapsedSeconds: Int,
    totalSeconds: Int,
    liveVolume: Float,
    themeTitle: String,
    modifier: Modifier = Modifier
) {
    val progressPct = (progress * 100).toInt()
    val volumePct = (liveVolume * 100).toInt()
    val elapsedMin = elapsedSeconds / 60
    val elapsedSec = elapsedSeconds % 60
    val totalMin = totalSeconds / 60

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xBB121218))
            .border(1.dp, Color(0x44FFB300), RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.WbSunny,
                        contentDescription = null,
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SUNRISE SIMULATION • $themeTitle",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFB300),
                        letterSpacing = 1.sp
                    )
                }

                Text(
                    text = String.format("%02d:%02d / %02d:00", elapsedMin, elapsedSec, totalMin),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Light Bloom Progress Bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = Color(0xFFFFB300),
                trackColor = Color.White.copy(alpha = 0.15f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Audio Fade-in Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = Color(0xFF81C784),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Gentle Fade-In: $volumePct% volume (zero jarring jump)",
                        fontSize = 12.sp,
                        color = Color(0xFFE0E0E0)
                    )
                }

                Text(
                    text = if (progress >= 1f) "Awake Peak" else "$progressPct% Light",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (progress >= 1f) Color(0xFFFFB300) else Color(0xFFAAAAAA)
                )
            }
        }
    }
}

private fun lerpColor(c1: Color, c2: Color, t: Float): Color {
    val factor = t.coerceIn(0f, 1f)
    return Color(
        red = c1.red + (c2.red - c1.red) * factor,
        green = c1.green + (c2.green - c1.green) * factor,
        blue = c1.blue + (c2.blue - c1.blue) * factor,
        alpha = c1.alpha + (c2.alpha - c1.alpha) * factor
    )
}
