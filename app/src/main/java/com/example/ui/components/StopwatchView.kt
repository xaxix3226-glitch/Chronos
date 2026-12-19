package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SpaceGroteskFontFamily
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(72.dp))

        Text(
            text = String.format(Locale.getDefault(), "%02d:%02d.%02d", minutes, seconds, centis),
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 54.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            letterSpacing = (-1).sp
        )

        Spacer(modifier = Modifier.height(36.dp))

        if (!isRunning && elapsedMillis == 0L) {
            Button(
                onClick = {
                    lastStartTime = System.currentTimeMillis()
                    isRunning = true
                },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .width(196.dp)
                    .height(52.dp)
                    .testTag("btn_stopwatch_start_pause")
            ) {
                Text("Start", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (isRunning) {
                            val currentLapTime = elapsedMillis - lastLapTotalMillis
                            laps.add(
                                0,
                                StopwatchLap(
                                    lapNumber = laps.size + 1,
                                    lapTimeMillis = currentLapTime,
                                    totalTimeMillis = elapsedMillis
                                )
                            )
                            lastLapTotalMillis = elapsedMillis
                        } else {
                            isRunning = false
                            elapsedMillis = 0L
                            accumulatedMillis = 0L
                            lastLapTotalMillis = 0L
                            laps.clear()
                        }
                    },
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("btn_stopwatch_lap_reset")
                ) {
                    Text(
                        text = if (isRunning) "Lap" else "Reset",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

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
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        contentColor = if (isRunning) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onPrimary
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("btn_stopwatch_start_pause")
                ) {
                    Text(
                        text = if (isRunning) "Pause" else "Start",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }

        if (laps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(32.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                itemsIndexed(laps, key = { _, lap -> lap.lapNumber }) { _, lap ->
                    val lapMins = (lap.lapTimeMillis / 60000)
                    val lapSecs = (lap.lapTimeMillis / 1000) % 60
                    val lapCentis = (lap.lapTimeMillis % 1000) / 10

                    val totMins = (lap.totalTimeMillis / 60000)
                    val totSecs = (lap.totalTimeMillis / 1000) % 60
                    val totCentis = (lap.totalTimeMillis % 1000) / 10

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.getDefault(), "Lap %d", lap.lapNumber),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(Locale.getDefault(), "%02d:%02d.%02d", lapMins, lapSecs, lapCentis),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = String.format(Locale.getDefault(), "%02d:%02d.%02d", totMins, totSecs, totCentis),
                            fontFamily = SpaceGroteskFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }
            }
        }
    }
}
