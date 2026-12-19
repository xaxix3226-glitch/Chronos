package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.softGlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LoadingScreen(modifier: Modifier = Modifier) {
    val primary = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val background = MaterialTheme.colorScheme.background
    val onBackground = MaterialTheme.colorScheme.onBackground

    val transition = rememberInfiniteTransition(label = "loading_dots")
    val dotPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .testTag("loading_screen")
            .semantics { contentDescription = "Loading Chronos" },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .softGlow(color = primary, radius = 148.dp, alpha = 0.26f),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = surface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier.size(104.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        ChronosOutlineClockIcon(
                            color = primary,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Chronos",
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = onBackground
            )

            Spacer(modifier = Modifier.height(44.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val distance = kotlin.math.abs(dotPhase - index).coerceAtMost(1.5f)
                    val dotAlpha = (1f - (distance / 1.5f) * 0.72f).coerceIn(0.28f, 1f)
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(primary)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChronosOutlineClockIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.085f
        val center = Offset(w / 2f, h * 0.54f)
        val radius = w * 0.34f

        // Outer dial ring
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth)
        )

        // Two rounded alarm bells
        val bellRadius = w * 0.095f
        val leftAngle = (-135.0 * PI / 180.0)
        val rightAngle = (-45.0 * PI / 180.0)
        val bellDist = radius + strokeWidth * 0.7f
        drawCircle(
            color = color,
            radius = bellRadius,
            center = Offset(
                center.x + (bellDist * cos(leftAngle)).toFloat(),
                center.y + (bellDist * sin(leftAngle)).toFloat()
            )
        )
        drawCircle(
            color = color,
            radius = bellRadius,
            center = Offset(
                center.x + (bellDist * cos(rightAngle)).toFloat(),
                center.y + (bellDist * sin(rightAngle)).toFloat()
            )
        )

        // Clock hands
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x, center.y - radius * 0.52f),
            strokeWidth = strokeWidth * 0.86f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x + radius * 0.42f, center.y + radius * 0.28f),
            strokeWidth = strokeWidth * 0.86f,
            cap = StrokeCap.Round
        )
    }
}
