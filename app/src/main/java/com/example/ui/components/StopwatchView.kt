package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

data class StopwatchLap(
    val lapNumber: Int,
    val lapTimeMillis: Long,
    val totalTimeMillis: Long
)

@Composable
fun StopwatchView(
    modifier: Modifier = Modifier
) {
    var isRunning by remember { mutableStateOf(false) }
    var elapsedMillis by remember { mutableLongStateOf(0L) }
    var lastStartTime by remember { mutableLongStateOf(0L) }
    var accumulatedMillis by remember { mutableLongStateOf(0L) }

    val laps = remember { mutableStateListOf<StopwatchLap>() }
    var lastLapTotalMillis by remember { mutableLongStateOf(0L) }

    // Centisecond resolution ticker (updates every 15ms)
    LaunchedEffect(isRunning) {
        if (isRunning) {
            lastStartTime = System.currentTimeMillis()
            while (isActive && isRunning) {
                elapsedMillis = accumulatedMillis + (System.currentTimeMillis() - lastStartTime)
                delay(15)
            }
        }
    }

    val minutes = (elapsedMillis / 60000)
    val seconds = (elapsedMillis / 1000) % 60
    val centis = (elapsedMillis % 1000) / 10

    // Fastest and slowest lap identification
    val fastestLapTime = if (laps.size >= 2) laps.minOf { it.lapTimeMillis } else null
    val slowestLapTime = if (laps.size >= 2) laps.maxOf { it.lapTimeMillis } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Big Digital Stopwatch Display
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Charcoal),
            border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds),
                        fontSize = 58.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        letterSpacing = (-1).sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = String.format(Locale.getDefault(), ".%02d", centis),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberPrimary,
                        modifier = Modifier.padding(bottom = 6.dp),
                        fontFamily = FontFamily.Monospace
                    )
                }

                if (laps.isNotEmpty()) {
                    val currentLapTime = elapsedMillis - lastLapTotalMillis
                    val curLapMins = (currentLapTime / 60000)
                    val curLapSecs = (currentLapTime / 1000) % 60
                    val curLapCentis = (currentLapTime % 1000) / 10
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = String.format(
                            Locale.getDefault(),
                            "Lap %d: %02d:%02d.%02d",
                            laps.size + 1,
                            curLapMins,
                            curLapSecs,
                            curLapCentis
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Action Buttons: Lap/Reset and Start/Pause
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Secondary button: Lap (when running) or Reset (when paused)
            OutlinedButton(
                onClick = {
                    if (isRunning) {
                        // Record a Lap
                        val currentLapTime = elapsedMillis - lastLapTotalMillis
                        val newLap = StopwatchLap(
                            lapNumber = laps.size + 1,
                            lapTimeMillis = currentLapTime,
                            totalTimeMillis = elapsedMillis
                        )
                        laps.add(0, newLap)
                        lastLapTotalMillis = elapsedMillis
                    } else {
                        // Reset
                        isRunning = false
                        elapsedMillis = 0L
                        accumulatedMillis = 0L
                        lastLapTotalMillis = 0L
                        laps.clear()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("btn_stopwatch_lap_reset"),
                shape = RoundedCornerShape(16.dp),
                enabled = isRunning || elapsedMillis > 0L,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isRunning || elapsedMillis > 0L) CharcoalBorder else CharcoalBorder.copy(alpha = 0.3f)
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (isRunning) AmberPrimary else TextSecondary,
                    disabledContentColor = TextDisabled
                )
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Flag else Icons.Default.Replay,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRunning) "Lap" else "Reset",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            // Primary Start/Pause Button
            Button(
                onClick = {
                    if (isRunning) {
                        accumulatedMillis = elapsedMillis
                        isRunning = false
                    } else {
                        lastStartTime = System.currentTimeMillis()
                        isRunning = true
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .testTag("btn_stopwatch_start_pause"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isRunning) CharcoalLight else AmberPrimary,
                    contentColor = if (isRunning) TextPrimary else DeepBlack
                )
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRunning) "Pause" else "Start",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Laps Header & List
        if (laps.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("LAP", style = MaterialTheme.typography.labelMedium, color = TextSecondary, fontWeight = FontWeight.Bold)
                Text("SPLIT TIME", style = MaterialTheme.typography.labelMedium, color = TextSecondary, fontWeight = FontWeight.Bold)
                Text("TOTAL TIME", style = MaterialTheme.typography.labelMedium, color = TextSecondary, fontWeight = FontWeight.Bold)
            }

            Divider(color = CharcoalBorder.copy(alpha = 0.5f))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                itemsIndexed(laps, key = { _, lap -> lap.lapNumber }) { _, lap ->
                    val isFastest = lap.lapTimeMillis == fastestLapTime
                    val isSlowest = lap.lapTimeMillis == slowestLapTime

                    val lapColor = when {
                        isFastest -> SuccessGreen
                        isSlowest -> Color(0xFFEF4444)
                        else -> TextPrimary
                    }

                    val lapMins = (lap.lapTimeMillis / 60000)
                    val lapSecs = (lap.lapTimeMillis / 1000) % 60
                    val lapCentis = (lap.lapTimeMillis % 1000) / 10

                    val totMins = (lap.totalTimeMillis / 60000)
                    val totSecs = (lap.totalTimeMillis / 1000) % 60
                    val totCentis = (lap.totalTimeMillis % 1000) / 10

                    Surface(
                        color = when {
                            isFastest -> SuccessGreen.copy(alpha = 0.08f)
                            isSlowest -> Color(0xFFEF4444).copy(alpha = 0.08f)
                            else -> Color.Transparent
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = String.format(Locale.getDefault(), "#%02d", lap.lapNumber),
                                    color = lapColor,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                if (isFastest) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("⚡ Fastest", color = SuccessGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                } else if (isSlowest) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("🐢 Slowest", color = Color(0xFFEF4444), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Text(
                                text = String.format(Locale.getDefault(), "%02d:%02d.%02d", lapMins, lapSecs, lapCentis),
                                color = lapColor,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )

                            Text(
                                text = String.format(Locale.getDefault(), "%02d:%02d.%02d", totMins, totSecs, totCentis),
                                color = TextSecondary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Divider(color = CharcoalBorder.copy(alpha = 0.3f))
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Flag,
                        contentDescription = null,
                        tint = TextDisabled,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Press 'Lap' while running to track split times",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextDisabled
                    )
                }
            }
        }
    }
}
