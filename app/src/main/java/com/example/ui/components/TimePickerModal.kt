package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberMuted
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * Modern, Tap-To-Select Time Picker (No dragging).
 * In 24-hour mode, clearly presents 00 through 23 (including 13, 14, 15) without AM/PM.
 * In 12-hour mode, presents 1 through 12 with AM/PM toggle.
 */
@Composable
fun TimePickerModal(
    initialHour: Int,
    initialMinute: Int,
    use24Hour: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    var selectedHour by remember { mutableIntStateOf(initialHour) }
    var selectedMinute by remember { mutableIntStateOf(initialMinute) }
    var isAm by remember { mutableStateOf(initialHour < 12) }

    val scrollState = rememberScrollState()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, AmberPrimary.copy(alpha = 0.5f), RoundedCornerShape(28.dp)),
            colors = CardDefaults.cardColors(containerColor = Charcoal),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = AmberPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (use24Hour) "Set Time (24h Format)" else "Set Time (12h Format)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AmberMuted)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (use24Hour) "24-HOUR" else "12-HOUR",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberPrimary,
                            letterSpacing = 0.5.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Big Digital Display of Current Selection
                val displayHour = if (use24Hour) {
                    selectedHour
                } else {
                    if (selectedHour == 0) 12 else if (selectedHour > 12) selectedHour - 12 else selectedHour
                }

                val timeString = if (use24Hour) {
                    String.format("%02d:%02d", selectedHour, selectedMinute)
                } else {
                    String.format("%d:%02d", displayHour, selectedMinute)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, AmberPrimary.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                    color = CharcoalLight,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = timeString,
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberPrimary,
                            letterSpacing = (-1).sp
                        )

                        if (!use24Hour) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isAm) AmberPrimary else DeepBlack)
                                        .clickable {
                                            isAm = true
                                            if (selectedHour >= 12) selectedHour -= 12
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "AM",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAm) DeepBlack else TextDisabled
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (!isAm) AmberPrimary else DeepBlack)
                                        .clickable {
                                            isAm = false
                                            if (selectedHour < 12) selectedHour += 12
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "PM",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isAm) DeepBlack else TextDisabled
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // SECTION 1: TAP TO SELECT HOUR (NO DRAGGING)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (use24Hour) "TAP HOUR (00 – 23)" else "TAP HOUR (1 – 12)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AmberPrimary,
                        letterSpacing = 1.sp
                    )

                    Text(
                        text = "Single tap • No dragging",
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (use24Hour) {
                    // 24 Hour Grid: 4 rows of 6 columns (00 to 23, clearly showing 13, 14, 15, 16 etc.)
                    val hourChunks = (0..23).toList().chunked(6)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        hourChunks.forEach { rowHours ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowHours.forEach { h ->
                                    val isSelected = selectedHour == h
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) AmberPrimary else CharcoalLight)
                                            .border(
                                                1.dp,
                                                if (isSelected) AmberPrimary else CharcoalBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedHour = h }
                                            .testTag("hour_chip_$h"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = String.format("%02d", h),
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) DeepBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 12 Hour Grid: 2 rows of 6 columns (1 to 12)
                    val hourChunks = (1..12).toList().chunked(6)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        hourChunks.forEach { rowHours ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowHours.forEach { h ->
                                    val actualHour24 = if (isAm) (if (h == 12) 0 else h) else (if (h == 12) 12 else h + 12)
                                    val isSelected = selectedHour == actualHour24
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isSelected) AmberPrimary else CharcoalLight)
                                            .border(
                                                1.dp,
                                                if (isSelected) AmberPrimary else CharcoalBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable { selectedHour = actualHour24 }
                                            .testTag("hour_chip_$h"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$h",
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) DeepBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // SECTION 2: TAP TO SELECT MINUTE
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TAP MINUTE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AmberPrimary,
                        letterSpacing = 1.sp
                    )

                    // Fine-tune buttons (-1m / +1m)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                selectedMinute = if (selectedMinute == 0) 59 else selectedMinute - 1
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "-1 min", tint = AmberPrimary, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = String.format(":%02d", selectedMinute),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = {
                                selectedMinute = (selectedMinute + 1) % 60
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "+1 min", tint = AmberPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 5-minute interval chips: 2 rows of 6 (00, 05, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55)
                val minuteIntervals = listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55).chunked(6)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    minuteIntervals.forEach { rowMinutes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowMinutes.forEach { m ->
                                val isSelected = selectedMinute == m
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) AmberPrimary else CharcoalLight)
                                        .border(
                                            1.dp,
                                            if (isSelected) AmberPrimary else CharcoalBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedMinute = m }
                                        .testTag("minute_chip_$m"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = String.format(":%02d", m),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) DeepBlack else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Quick Nudge Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("-15m" to -15, "-5m" to -5, "+5m" to 5, "+15m" to 15, "+30m" to 30).forEach { (label, delta) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CharcoalLight)
                                .border(1.dp, CharcoalBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    var totalMins = selectedHour * 60 + selectedMinute + delta
                                    if (totalMins < 0) totalMins += 24 * 60
                                    totalMins %= 24 * 60
                                    selectedHour = totalMins / 60
                                    selectedMinute = totalMins % 60
                                    isAm = selectedHour < 12
                                }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = label, fontSize = 11.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("time_picker_cancel")
                    ) {
                        Text("Cancel", color = TextSecondary, fontSize = 14.sp)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = { onConfirm(selectedHour, selectedMinute) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberPrimary,
                            contentColor = DeepBlack
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("time_picker_confirm")
                    ) {
                        Text(
                            text = "Set Time",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
