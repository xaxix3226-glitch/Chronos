package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberMuted
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

enum class ClockFaceStyle(val title: String, val subtitle: String) {
    MINIMALIST_DIGITAL("Minimal Digital", "Clean & refined typography"),
    BOLD_DIGITAL("Bold Monolith", "Striking architectural numerals"),
    CLASSIC_ANALOG("Classic Chrono", "Timeless luxury timepiece"),
    MODERN_ANALOG("Modern Orbit", "Minimalist concentric arcs")
}

@Composable
fun rememberCurrentTime(): Calendar {
    val time by produceState(initialValue = Calendar.getInstance()) {
        while (true) {
            value = Calendar.getInstance()
            delay(1000 - (System.currentTimeMillis() % 1000))
        }
    }
    return time
}

@Composable
fun MinimalistDigitalClock(
    calendar: Calendar,
    use24Hour: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)

    val hourStr = if (use24Hour) {
        String.format("%02d", hour)
    } else {
        val h = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
        String.format("%02d", h)
    }
    val minuteStr = String.format("%02d", minute)
    val secondStr = String.format("%02d", second)
    val amPm = if (hour < 12) "AM" else "PM"

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = hourStr,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 76.sp,
                    fontWeight = FontWeight.ExtraLight,
                    letterSpacing = (-2).sp
                ),
                color = TextPrimary
            )

            // Pulsing subtle colon
            val colonAlpha = remember { Animatable(1f) }
            LaunchedEffect(Unit) {
                colonAlpha.animateTo(
                    targetValue = 0.3f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(500, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    )
                )
            }
            Text(
                text = ":",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 72.sp,
                    fontWeight = FontWeight.ExtraLight
                ),
                color = AmberPrimary.copy(alpha = colonAlpha.value),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Text(
                text = minuteStr,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 76.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp
                ),
                color = TextPrimary
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start
            ) {
                if (!use24Hour) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AmberMuted)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = amPm,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AmberPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = secondStr,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = FontFamily.Monospace,
                    color = AmberPrimary
                )
            }
        }
    }
}

@Composable
fun BoldDigitalClock(
    calendar: Calendar,
    use24Hour: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hour = calendar.get(Calendar.HOUR_OF_DAY)
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)

    val hourStr = if (use24Hour) {
        String.format("%02d", hour)
    } else {
        val h = if (hour == 0) 12 else if (hour > 12) hour - 12 else hour
        String.format("%02d", h)
    }
    val minuteStr = String.format("%02d", minute)
    val amPm = if (hour < 12) "AM" else "PM"

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Hours Card
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Charcoal)
                    .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = hourStr,
                    fontSize = 62.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontFamily = FontFamily.SansSerif
                )
            }

            Text(
                text = ":",
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = AmberPrimary
            )

            // Minutes Card
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Charcoal)
                    .border(1.dp, CharcoalBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = minuteStr,
                    fontSize = 62.sp,
                    fontWeight = FontWeight.Bold,
                    color = AmberPrimary,
                    fontFamily = FontFamily.SansSerif
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Second Progress Bar & AM/PM
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            if (!use24Hour) {
                Text(
                    text = amPm,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .width(120.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(CharcoalLight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(fraction = (second + 1) / 60f)
                        .background(AmberPrimary)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = String.format("%02ds", second),
                fontSize = 12.sp,
                color = AmberGlow,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun ClassicAnalogClock(
    calendar: Calendar,
    modifier: Modifier = Modifier
) {
    val hour = calendar.get(Calendar.HOUR)
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)

    Box(
        modifier = modifier
            .size(240.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = this.center
            val radius = size.minDimension / 2f

            // Outer subtle dial bezel
            drawCircle(
                color = Charcoal,
                radius = radius,
                center = center
            )
            drawCircle(
                color = CharcoalBorder,
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = DeepBlack,
                radius = radius - 10.dp.toPx(),
                center = center
            )

            // Hour tick marks
            for (i in 0 until 12) {
                val angle = i * 30.0 * Math.PI / 180.0
                val isMajor = i % 3 == 0
                val tickLength = if (isMajor) 14.dp.toPx() else 8.dp.toPx()
                val tickWidth = if (isMajor) 2.5.dp.toPx() else 1.dp.toPx()
                val tickColor = if (isMajor) AmberPrimary else TextDisabled

                val startX = (center.x + (radius - 16.dp.toPx() - tickLength) * sin(angle)).toFloat()
                val startY = (center.y - (radius - 16.dp.toPx() - tickLength) * cos(angle)).toFloat()
                val endX = (center.x + (radius - 16.dp.toPx()) * sin(angle)).toFloat()
                val endY = (center.y - (radius - 16.dp.toPx()) * cos(angle)).toFloat()

                drawLine(
                    color = tickColor,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Round
                )
            }

            // Calculations for hands
            val hourAngle = (hour * 30f) + (minute * 0.5f)
            val minuteAngle = (minute * 6f) + (second * 0.1f)
            val secondAngle = second * 6f

            // Hour Hand
            rotate(hourAngle, pivot = center) {
                drawLine(
                    color = TextPrimary,
                    start = Offset(center.x, center.y + 12.dp.toPx()),
                    end = Offset(center.x, center.y - (radius * 0.52f)),
                    strokeWidth = 4.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Minute Hand
            rotate(minuteAngle, pivot = center) {
                drawLine(
                    color = TextPrimary,
                    start = Offset(center.x, center.y + 16.dp.toPx()),
                    end = Offset(center.x, center.y - (radius * 0.74f)),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Second Hand (Warm Amber sweep)
            rotate(secondAngle, pivot = center) {
                drawLine(
                    color = AmberPrimary,
                    start = Offset(center.x, center.y + 20.dp.toPx()),
                    end = Offset(center.x, center.y - (radius * 0.85f)),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Center Pin
            drawCircle(
                color = AmberPrimary,
                radius = 5.dp.toPx(),
                center = center
            )
            drawCircle(
                color = DeepBlack,
                radius = 2.dp.toPx(),
                center = center
            )
        }
    }
}

@Composable
fun ModernAnalogClock(
    calendar: Calendar,
    modifier: Modifier = Modifier
) {
    val hour = calendar.get(Calendar.HOUR)
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)

    Box(
        modifier = modifier
            .size(240.dp)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = this.center
            val radius = size.minDimension / 2f

            // Background concentric tracks
            drawCircle(
                color = CharcoalLight,
                radius = radius * 0.9f,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Charcoal,
                radius = radius * 0.65f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = Charcoal,
                radius = radius * 0.4f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Hour Arc (Inner)
            val hourProgress = ((hour * 60 + minute) / 720f) * 360f
            drawArc(
                color = TextPrimary,
                startAngle = -90f,
                sweepAngle = hourProgress,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.4f, center.y - radius * 0.4f),
                size = androidx.compose.ui.geometry.Size(radius * 0.8f, radius * 0.8f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Minute Arc (Middle)
            val minuteProgress = ((minute * 60 + second) / 3600f) * 360f
            drawArc(
                color = TextSecondary,
                startAngle = -90f,
                sweepAngle = minuteProgress,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.65f, center.y - radius * 0.65f),
                size = androidx.compose.ui.geometry.Size(radius * 1.3f, radius * 1.3f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Second Arc (Outer Amber Glow)
            val secondProgress = (second / 60f) * 360f
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(AmberPrimary.copy(alpha = 0.2f), AmberPrimary),
                    center = center
                ),
                startAngle = -90f,
                sweepAngle = secondProgress,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.9f, center.y - radius * 0.9f),
                size = androidx.compose.ui.geometry.Size(radius * 1.8f, radius * 1.8f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Center core
            drawCircle(
                color = AmberPrimary,
                radius = 7.dp.toPx(),
                center = center
            )
        }
    }
}
