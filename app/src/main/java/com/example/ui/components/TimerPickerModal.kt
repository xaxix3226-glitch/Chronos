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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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

enum class TimerInputMode {
    TAP_GRID,
    KEYPAD
}

/**
 * Modern, Tap-To-Select & Keypad Timer Picker Modal.
 * Mirrors the intuitive, clean aesthetic of TimePickerModal for seamless timer configuration.
 */
@Composable
fun TimerPickerModal(
    initialHours: Int = 0,
    initialMinutes: Int = 5,
    initialSeconds: Int = 0,
    initialLabel: String = "",
    onDismiss: () -> Unit,
    onConfirm: (label: String, totalSeconds: Long) -> Unit
) {
    var label by remember { mutableStateOf(initialLabel) }
    var selectedHours by remember { mutableIntStateOf(initialHours) }
    var selectedMinutes by remember { mutableIntStateOf(initialMinutes) }
    var selectedSeconds by remember { mutableIntStateOf(initialSeconds) }
    var inputMode by remember { mutableStateOf(TimerInputMode.TAP_GRID) }

    // Keypad digits buffer (e.g., "0500" for 5m 00s)
    var keypadDigits by remember {
        val totalSec = initialHours * 3600 + initialMinutes * 60 + initialSeconds
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        val str = if (h > 0) String.format("%02d%02d%02d", h, m, s) else String.format("%02d%02d", m, s)
        mutableStateOf(str.trimStart('0').ifEmpty { "" })
    }

    fun syncFromKeypad() {
        val padded = keypadDigits.padStart(6, '0')
        val len = padded.length
        val s = padded.substring(len - 2).toIntOrNull() ?: 0
        val m = padded.substring(len - 4, len - 2).toIntOrNull() ?: 0
        val h = padded.substring(0, len - 4).toIntOrNull() ?: 0
        selectedHours = h.coerceIn(0, 99)
        selectedMinutes = m.coerceIn(0, 59)
        selectedSeconds = s.coerceIn(0, 59)
    }

    val totalSeconds = (selectedHours * 3600L) + (selectedMinutes * 60L) + selectedSeconds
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
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            tint = AmberPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Set Timer",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    // Mode Switcher (Tap Grid vs Keypad)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(CharcoalLight)
                            .padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (inputMode == TimerInputMode.TAP_GRID) AmberPrimary else Color.Transparent)
                                .clickable { inputMode = TimerInputMode.TAP_GRID }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.GridView,
                                    contentDescription = null,
                                    tint = if (inputMode == TimerInputMode.TAP_GRID) DeepBlack else TextSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Tap Grid",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (inputMode == TimerInputMode.TAP_GRID) DeepBlack else TextSecondary
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (inputMode == TimerInputMode.KEYPAD) AmberPrimary else Color.Transparent)
                                .clickable { inputMode = TimerInputMode.KEYPAD }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Dialpad,
                                    contentDescription = null,
                                    tint = if (inputMode == TimerInputMode.KEYPAD) DeepBlack else TextSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Keypad",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (inputMode == TimerInputMode.KEYPAD) DeepBlack else TextSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Timer Label Field
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    placeholder = { Text("Timer label (e.g. Focus, Tea, Pasta)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberPrimary,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = CharcoalLight,
                        unfocusedContainerColor = CharcoalLight
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Quick Label Suggestion Chips
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(listOf("Focus", "Tea", "Workout", "Pasta", "Laundry", "Power Nap")) { suggestion ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (label == suggestion) AmberMuted else CharcoalLight)
                                .border(
                                    1.dp,
                                    if (label == suggestion) AmberPrimary else CharcoalBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { label = suggestion }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = suggestion,
                                fontSize = 11.sp,
                                fontWeight = if (label == suggestion) FontWeight.Bold else FontWeight.Normal,
                                color = if (label == suggestion) AmberPrimary else TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Big Digital Display of Current Timer Selection
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, AmberPrimary.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
                    color = CharcoalLight,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            // Hours
                            Text(
                                text = String.format("%02d", selectedHours),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberPrimary
                            )
                            Text(
                                text = "h ",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )

                            // Minutes
                            Text(
                                text = String.format("%02d", selectedMinutes),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberPrimary
                            )
                            Text(
                                text = "m ",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )

                            // Seconds
                            Text(
                                text = String.format("%02d", selectedSeconds),
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberPrimary
                            )
                            Text(
                                text = "s",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        val summaryText = buildString {
                            if (selectedHours > 0) append("${selectedHours}h ")
                            if (selectedMinutes > 0 || selectedHours > 0) append("${selectedMinutes}m ")
                            append("${selectedSeconds}s total")
                        }
                        Text(
                            text = summaryText,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Fast 1-Tap Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "QUICK PRESETS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AmberPrimary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "1-Tap",
                        fontSize = 10.sp,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(
                        listOf(
                            "1m" to (0 to 1),
                            "3m" to (0 to 3),
                            "5m" to (0 to 5),
                            "10m" to (0 to 10),
                            "15m" to (0 to 15),
                            "25m" to (0 to 25),
                            "30m" to (0 to 30),
                            "45m" to (0 to 45),
                            "1h" to (1 to 0)
                        )
                    ) { (chipLabel, duration) ->
                        val (h, m) = duration
                        val isCurrent = selectedHours == h && selectedMinutes == m && selectedSeconds == 0
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isCurrent) AmberPrimary else CharcoalLight)
                                .border(
                                    1.dp,
                                    if (isCurrent) AmberPrimary else CharcoalBorder,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    selectedHours = h
                                    selectedMinutes = m
                                    selectedSeconds = 0
                                    keypadDigits = String.format("%02d%02d", m, 0).trimStart('0')
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = chipLabel,
                                fontSize = 12.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (isCurrent) DeepBlack else TextPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (inputMode == TimerInputMode.TAP_GRID) {
                    // === TAP SELECT GRID MODE ===

                    // SECTION 1: TAP TO SELECT HOURS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HOURS (00 – 12)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberPrimary,
                            letterSpacing = 1.sp
                        )

                        // Fine-tune hours
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (selectedHours > 0) selectedHours-- },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "-1h", tint = AmberPrimary, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = "${selectedHours}h",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberPrimary,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            IconButton(
                                onClick = { if (selectedHours < 23) selectedHours++ },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "+1h", tint = AmberPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val hourChips = listOf(0, 1, 2, 3, 4, 5, 6, 8, 10, 12).chunked(5)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        hourChips.forEach { rowHours ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowHours.forEach { h ->
                                    val isSelected = selectedHours == h
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) AmberPrimary else CharcoalLight)
                                            .border(
                                                1.dp,
                                                if (isSelected) AmberPrimary else CharcoalBorder,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { selectedHours = h }
                                            .testTag("timer_hour_chip_$h"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${h}h",
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) DeepBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // SECTION 2: TAP TO SELECT MINUTES
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MINUTES (00 – 55)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberPrimary,
                            letterSpacing = 1.sp
                        )

                        // Fine-tune minutes
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (selectedMinutes > 0) selectedMinutes-- else selectedMinutes = 59 },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "-1m", tint = AmberPrimary, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = String.format(":%02d", selectedMinutes),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberPrimary,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            IconButton(
                                onClick = { selectedMinutes = (selectedMinutes + 1) % 60 },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "+1m", tint = AmberPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val minuteChips = listOf(0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55).chunked(6)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        minuteChips.forEach { rowMinutes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowMinutes.forEach { m ->
                                    val isSelected = selectedMinutes == m
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) AmberPrimary else CharcoalLight)
                                            .border(
                                                1.dp,
                                                if (isSelected) AmberPrimary else CharcoalBorder,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable { selectedMinutes = m }
                                            .testTag("timer_minute_chip_$m"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = String.format("%02d", m),
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) DeepBlack else TextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // SECTION 3: TAP TO SELECT SECONDS
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SECONDS (00 – 45)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberPrimary,
                            letterSpacing = 1.sp
                        )

                        // Fine-tune seconds
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (selectedSeconds >= 5) selectedSeconds -= 5 else selectedSeconds = 0 },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "-5s", tint = AmberPrimary, modifier = Modifier.size(14.dp))
                            }
                            Text(
                                text = String.format("%02ds", selectedSeconds),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmberPrimary,
                                modifier = Modifier.padding(horizontal = 2.dp)
                            )
                            IconButton(
                                onClick = { selectedSeconds = (selectedSeconds + 5) % 60 },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "+5s", tint = AmberPrimary, modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 15, 30, 45).forEach { s ->
                            val isSelected = selectedSeconds == s
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) AmberPrimary else CharcoalLight)
                                    .border(
                                        1.dp,
                                        if (isSelected) AmberPrimary else CharcoalBorder,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { selectedSeconds = s }
                                    .testTag("timer_sec_chip_$s"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = String.format("%02ds", s),
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) DeepBlack else TextPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Quick Nudge Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("-5m" to -300, "-1m" to -60, "+1m" to 60, "+5m" to 300, "+15m" to 900).forEach { (nudgeLabel, deltaSecs) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CharcoalLight)
                                    .border(1.dp, CharcoalBorder, RoundedCornerShape(8.dp))
                                    .clickable {
                                        var newTotal = totalSeconds + deltaSecs
                                        if (newTotal < 0) newTotal = 0
                                        selectedHours = (newTotal / 3600).toInt()
                                        selectedMinutes = ((newTotal % 3600) / 60).toInt()
                                        selectedSeconds = (newTotal % 60).toInt()
                                    }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = nudgeLabel,
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                } else {
                    // === KEYPAD INPUT MODE ===
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val keypadRows = listOf(
                            listOf("1", "2", "3"),
                            listOf("4", "5", "6"),
                            listOf("7", "8", "9"),
                            listOf("00", "0", "⌫")
                        )

                        keypadRows.forEach { rowKeys ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowKeys.forEach { key ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (key == "⌫") CharcoalLight.copy(alpha = 0.7f) else CharcoalLight)
                                            .border(1.dp, CharcoalBorder, RoundedCornerShape(14.dp))
                                            .clickable {
                                                when (key) {
                                                    "⌫" -> {
                                                        if (keypadDigits.isNotEmpty()) {
                                                            keypadDigits = keypadDigits.dropLast(1)
                                                            syncFromKeypad()
                                                        }
                                                    }
                                                    "00" -> {
                                                        if (keypadDigits.isNotEmpty() && keypadDigits.length <= 4) {
                                                            keypadDigits += "00"
                                                            syncFromKeypad()
                                                        }
                                                    }
                                                    else -> {
                                                        if (keypadDigits.length < 6) {
                                                            keypadDigits += key
                                                            syncFromKeypad()
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("keypad_key_$key"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (key == "⌫") {
                                            Icon(
                                                imageVector = Icons.Default.Backspace,
                                                contentDescription = "Backspace",
                                                tint = AmberPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary,
                                                fontFamily = SpaceGroteskFontFamily
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Clear Button
                        TextButton(
                            onClick = {
                                keypadDigits = ""
                                selectedHours = 0
                                selectedMinutes = 0
                                selectedSeconds = 0
                            }
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Digits", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("timer_picker_cancel")
                    ) {
                        Text("Cancel", color = TextSecondary, fontSize = 14.sp)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = {
                            if (totalSeconds > 0) {
                                onConfirm(label.trim().ifEmpty { "Timer" }, totalSeconds)
                            }
                        },
                        enabled = totalSeconds > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberPrimary,
                            contentColor = DeepBlack,
                            disabledContainerColor = CharcoalLight,
                            disabledContentColor = TextDisabled
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("timer_picker_confirm")
                    ) {
                        Icon(
                            imageVector = Icons.Default.HourglassTop,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Start Timer",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
