package com.example.ui.components

import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.alarm.CustomTone
import com.example.alarm.CustomToneManager
import com.example.alarm.SoundManager

private fun formatTime(ms: Int): String =
    String.format("%d:%02d.%d", ms / 60000, ms / 1000 % 60, ms % 1000 / 100)

private fun durationMs(path: String?): Int {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(path)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toIntOrNull() ?: 0
    } catch (_: Exception) {
        0
    } finally {
        retriever.release()
    }
}

/** Pick which part of an imported or recorded sound plays. */
@Composable
fun TrimSoundDialog(tone: CustomTone, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val duration = remember(tone.uriString) { durationMs(Uri.parse(tone.uriString).path) }
    var range by remember(tone.uriString) {
        val saved = CustomToneManager.getSegment(context, tone.uriString)
        mutableStateOf((saved?.first ?: 0).toFloat()..(saved?.second ?: duration).toFloat())
    }
    val start = range.start.toInt()
    val end = range.endInclusive.toInt()
    val longEnough = end - start >= 1000

    DisposableEffect(Unit) { onDispose { SoundManager.stopPreview() } }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Choose the part to play") },
        text = {
            Column {
                if (duration < 1000) {
                    Text("This sound is too short or can't be read.")
                } else {
                    Text("${formatTime(start)} to ${formatTime(end)}")
                    RangeSlider(
                        value = range,
                        onValueChange = {
                            SoundManager.stopPreview()
                            range = it
                        },
                        valueRange = 0f..duration.toFloat(),
                        modifier = androidx.compose.ui.Modifier.testTag("trim_slider")
                    )
                    TextButton(
                        enabled = longEnough,
                        onClick = {
                            SoundManager.playPreview(context, scope, tone.title, tone.uriString, start to end)
                        }
                    ) { Text("Play this part") }
                    if (!longEnough) Text("Pick at least 1 second.")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = duration >= 1000 && longEnough,
                onClick = {
                    val whole = start == 0 && end >= duration
                    CustomToneManager.setSegment(context, tone.uriString, if (whole) null else start to end)
                    onDismiss()
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
