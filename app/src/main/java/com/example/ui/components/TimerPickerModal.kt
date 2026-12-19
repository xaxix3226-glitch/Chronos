package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.softGlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerPickerModal(
    initialHours: Int = 0,
    initialMinutes: Int = 0,
    initialSeconds: Int = 0,
    initialLabel: String = "",
    onDismiss: () -> Unit,
    onConfirm: (label: String, totalSeconds: Long) -> Unit
) {
    var selectedHours by remember { mutableIntStateOf(initialHours) }
    var selectedMinutes by remember { mutableIntStateOf(initialMinutes) }
    var selectedSeconds by remember { mutableIntStateOf(initialSeconds) }

    var keypadDigits by remember {
        val totalSec = initialHours * 3600 + initialMinutes * 60 + initialSeconds
        if (totalSec <= 0) {
            mutableStateOf("")
        } else {
            val h = totalSec / 3600
            val m = (totalSec % 3600) / 60
            val s = totalSec % 60
            val str = if (h > 0) String.format("%02d%02d%02d", h, m, s) else String.format("%02d%02d", m, s)
            mutableStateOf(str.trimStart('0'))
        }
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = String.format("%02dh %02dm %02ds", selectedHours, selectedMinutes, selectedSeconds),
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = if (totalSeconds > 0) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                },
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
            )

            val keypadRows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("00", "0", "⌫")
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                keypadRows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowKeys.forEach { key ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(16.dp))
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
                                                if (keypadDigits.length < 6 && !(keypadDigits.isEmpty() && key == "0")) {
                                                    keypadDigits += key
                                                    syncFromKeypad()
                                                }
                                            }
                                        }
                                    }
                                    .testTag("keypad_key_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "⌫") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                            contentDescription = "Backspace",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (totalSeconds > 0) {
                            Modifier.softGlow(
                                color = MaterialTheme.colorScheme.primary,
                                radius = 92.dp,
                                alpha = 0.24f
                            )
                        } else {
                            Modifier
                        }
                    )
            ) {
                Button(
                    onClick = {
                        if (totalSeconds > 0) {
                            onConfirm(initialLabel.trim().ifEmpty { "Timer" }, totalSeconds)
                        }
                    },
                    enabled = totalSeconds > 0,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("timer_picker_confirm")
                ) {
                    Text(
                        text = "Start",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("timer_picker_cancel")
            ) {
                Text(
                    text = "Cancel",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        }
    }
}
