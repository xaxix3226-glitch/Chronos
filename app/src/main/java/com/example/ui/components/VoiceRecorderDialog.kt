package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.alarm.AudioRecorderManager
import com.example.alarm.CustomTone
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VoiceRecorderDialog(
    onDismiss: () -> Unit,
    onToneSaved: (CustomTone) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val recorderManager = remember { AudioRecorderManager(context) }

    DisposableEffect(Unit) {
        onDispose {
            recorderManager.cleanup()
        }
    }

    val isRecording by recorderManager.isRecording.collectAsState()
    val isPlayingPreview by recorderManager.isPlayingPreview.collectAsState()
    val durationMillis by recorderManager.recordingDurationMillis.collectAsState()
    val amplitude by recorderManager.amplitudeFraction.collectAsState()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) {
            recorderManager.startRecording(scope)
        }
    }

    var recordedFileExists by remember { mutableStateOf(false) }
    var toneTitle by remember {
        val dateStr = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date())
        mutableStateOf("Voice Memo ($dateStr)")
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val animatedScale by animateFloatAsState(
        targetValue = if (isRecording) 1f + (amplitude * 0.4f) else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "amplitude_pulse"
    )

    AlertDialog(
        onDismissRequest = {
            recorderManager.cleanup()
            onDismiss()
        },
        containerColor = Charcoal,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = null,
                    tint = AmberPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Record Custom Ringtone",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Record a wake-up message, loved one's voice, song, or sound to wake up to.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Pulsing Mic Visualizer
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .scale(animatedScale)
                        .clip(CircleShape)
                        .background(
                            when {
                                isRecording -> AmberPrimary.copy(alpha = 0.25f)
                                recordedFileExists -> SuccessGreen.copy(alpha = 0.2f)
                                else -> CharcoalLight
                            }
                        )
                        .border(
                            width = 2.dp,
                            color = when {
                                isRecording -> AmberPrimary
                                recordedFileExists -> SuccessGreen
                                else -> CharcoalBorder
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = {
                            if (!hasPermission) {
                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else if (isRecording) {
                                val file = recorderManager.stopRecording()
                                recordedFileExists = (file != null && file.exists())
                            } else {
                                errorMessage = null
                                val started = recorderManager.startRecording(scope)
                                if (started) {
                                    recordedFileExists = false
                                } else {
                                    errorMessage = "Could not initialize microphone"
                                }
                            }
                        },
                        modifier = Modifier
                            .size(70.dp)
                            .testTag("btn_mic_record_toggle")
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (isRecording) "Stop Recording" else "Start Recording",
                            tint = if (isRecording) AmberPrimary else TextPrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Duration Indicator
                val secs = (durationMillis / 1000) % 60
                val mins = (durationMillis / 60000)
                val durationText = String.format(Locale.getDefault(), "%02d:%02d / 01:00", mins, secs)

                Text(
                    text = when {
                        isRecording -> "Recording... $durationText"
                        recordedFileExists -> "Ready to save ($durationText recorded)"
                        else -> "Tap the microphone to begin"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        isRecording -> AmberPrimary
                        recordedFileExists -> SuccessGreen
                        else -> TextSecondary
                    }
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                // If recording has been made: preview button & name input
                if (recordedFileExists && !isRecording) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isPlayingPreview) {
                                    recorderManager.stopPlaybackPreview()
                                } else {
                                    recorderManager.startPlaybackPreview()
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = AmberPrimary
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AmberPrimary)
                        ) {
                            Icon(
                                imageVector = if (isPlayingPreview) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPlayingPreview) "Stop Preview" else "Play Recording")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = toneTitle,
                        onValueChange = { toneTitle = it },
                        label = { Text("Ringtone Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = AmberPrimary,
                            unfocusedBorderColor = CharcoalBorder
                        )
                    )
                }
            }
        },
        confirmButton = {
            if (recordedFileExists && !isRecording) {
                Button(
                    onClick = {
                        val savedTone = recorderManager.saveRecordedTone(toneTitle)
                        if (savedTone != null) {
                            onToneSaved(savedTone)
                            onDismiss()
                        } else {
                            errorMessage = "Failed to save audio file."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberPrimary,
                        contentColor = DeepBlack
                    ),
                    modifier = Modifier.testTag("btn_save_recorded_tone")
                ) {
                    Text("Save as Ringtone", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            Button(
                onClick = {
                    recorderManager.cleanup()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CharcoalLight,
                    contentColor = TextSecondary
                )
            ) {
                Text("Cancel")
            }
        }
    )
}
