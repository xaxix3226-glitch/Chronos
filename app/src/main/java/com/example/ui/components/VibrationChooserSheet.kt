package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.VibrationHelper
import com.example.data.model.VibrationPattern

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibrationChooserSheet(
    selectedPattern: VibrationPattern,
    onPatternSelected: (VibrationPattern) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = {
            VibrationHelper.stopVibration(context)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = "Vibration",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            VibrationPattern.values().forEach { pattern ->
                val isSelected = pattern == selectedPattern
                val barColor = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        )
                        .clickable {
                            onPatternSelected(pattern)
                            VibrationHelper.vibrateOneCycle(context, pattern)
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("vibration_option_${pattern.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = pattern.displayName,
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )

                    VibrationRhythmBars(
                        pattern = pattern,
                        color = barColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    VibrationHelper.stopVibration(context)
                    onDismiss()
                },
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("vibration_chooser_done")
            ) {
                Text(
                    text = "Done",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun VibrationRhythmBars(
    pattern: VibrationPattern,
    color: Color
) {
    // Normalized vertical bar heights (0.25 = quiet dot, 1.0 = full pulse)
    val heights = when (pattern) {
        VibrationPattern.CONSTANT -> listOf(0.55f, 0.55f, 0.55f, 0.55f, 0.55f, 0.55f, 0.55f, 0.55f)
        VibrationPattern.PULSE -> listOf(0.9f, 0.9f, 0.25f, 0.25f, 0.9f, 0.9f, 0.25f, 0.25f)
        VibrationPattern.HEARTBEAT -> listOf(0.95f, 0.25f, 0.7f, 0.25f, 0.25f, 0.25f, 0.25f, 0.25f)
        VibrationPattern.GRADUAL -> listOf(0.25f, 0.25f, 0.4f, 0.55f, 0.7f, 0.85f, 1.0f, 1.0f)
        VibrationPattern.EARTHQUAKE -> listOf(0.4f, 0.25f, 0.65f, 0.35f, 0.9f, 0.4f, 1.0f, 0.8f)
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        heights.forEach { level ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((16f * level).coerceAtLeast(3.5f).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}
