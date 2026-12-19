package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.CustomTone
import com.example.alarm.CustomToneManager
import com.example.alarm.SoundManager
import com.example.data.model.AlarmGroup
import com.example.data.model.ChallengeDifficulty
import com.example.data.model.ChallengeType
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val GROUP_COLOR_PALETTE = listOf(
    "#F59E0B" to "Amber",
    "#06B6D4" to "Cyan",
    "#10B981" to "Emerald",
    "#8B5CF6" to "Purple",
    "#EC4899" to "Rose",
    "#EF4444" to "Coral",
    "#3B82F6" to "Blue"
)

val GROUP_TONES = SoundManager.BUILT_IN_SOUNDS

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupSettingsDialog(
    group: AlarmGroup? = null,
    onDismiss: () -> Unit,
    onSave: (AlarmGroup, Boolean) -> Unit,
    onDeleteGroup: ((AlarmGroup) -> Unit)? = null,
    onSnoozeTodayToggle: ((AlarmGroup, Boolean) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(group?.name ?: "") }
    var selectedColor by remember { mutableStateOf(group?.colorHex ?: "#F59E0B") }
    var selectedTone by remember { mutableStateOf(group?.defaultSoundTitle ?: "Cosmic Bell") }
    var selectedToneUri by remember { mutableStateOf(group?.defaultSoundUri) }

    var customTones by remember { mutableStateOf(CustomToneManager.getSavedCustomTones(context)) }

    var challengeType by remember { mutableStateOf(group?.groupChallengeType ?: ChallengeType.NONE) }
    var challengeDifficulty by remember { mutableStateOf(group?.groupChallengeDifficulty ?: ChallengeDifficulty.MEDIUM) }
    var isSnoozedForToday by remember { mutableStateOf(group?.isSnoozedForToday ?: false) }
    var applyToAllAlarms by remember { mutableStateOf(true) }

    var isPreviewPlaying by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showVoiceRecorderDialog by remember { mutableStateOf(false) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = CustomToneManager.saveCustomToneFromUri(context, uri)
            if (saved != null) {
                customTones = CustomToneManager.getSavedCustomTones(context)
                selectedTone = saved.title
                selectedToneUri = saved.uriString
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            SoundManager.stopPreview()
        }
    }

    if (showVoiceRecorderDialog) {
        VoiceRecorderDialog(
            onDismiss = { showVoiceRecorderDialog = false },
            onToneSaved = { newTone ->
                customTones = CustomToneManager.getSavedCustomTones(context)
                selectedTone = newTone.title
                selectedToneUri = newTone.uriString
                showVoiceRecorderDialog = false
            }
        )
    }

    if (showDeleteConfirm && group != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = Charcoal,
            title = {
                Text("Delete Alarm Group?", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Are you sure you want to delete '${group.name}'? Member alarms will remain available as un-grouped alarms.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteGroup?.invoke(group)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Group", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = {
            SoundManager.stopPreview()
            onDismiss()
        },
        containerColor = Charcoal,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = AmberPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (group == null) "New Alarm Group" else "Group Settings",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                if (group != null) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("dialog_delete_group_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Group",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Group Name Input
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group Name") },
                    placeholder = { Text("e.g. Work Days, Workout, Weekend") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberPrimary,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedLabelColor = AmberPrimary,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                // Color Theme Selector
                Column {
                    Text(
                        text = "Group Color Theme",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        GROUP_COLOR_PALETTE.forEach { (hex, _) ->
                            val color = Color(android.graphics.Color.parseColor(hex))
                            val isSelected = selectedColor.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) TextPrimary else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = hex },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = DeepBlack,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Divider(color = CharcoalBorder.copy(alpha = 0.5f))

                // Group Wake-Up Music / Tone (Built-in and Custom)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = AmberPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Group Wake-Up Music",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }

                        // Preview Sound Button
                        TextButton(
                            onClick = {
                                if (isPreviewPlaying) {
                                    SoundManager.stopPreview()
                                    isPreviewPlaying = false
                                } else {
                                    SoundManager.playPreview(context, scope, selectedTone, selectedToneUri)
                                    isPreviewPlaying = true
                                }
                            },
                            modifier = Modifier.testTag("preview_group_sound_btn")
                        ) {
                            Icon(
                                imageVector = if (isPreviewPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = AmberPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPreviewPlaying) "Stop" else "Preview",
                                color = AmberPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Text(
                        text = "Applies uniform wake-up audio to all alarms in this group",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    // Custom Ringtones List (with Delete Ringtone functionality)
                    if (customTones.isNotEmpty()) {
                        Text(
                            text = "Custom Audio Files",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberPrimary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            customTones.forEach { customTone ->
                                val isSelected = selectedToneUri == customTone.uriString
                                Surface(
                                    color = if (isSelected) AmberPrimary.copy(alpha = 0.2f) else CharcoalLight,
                                    shape = RoundedCornerShape(8.dp),
                                    border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, AmberPrimary) else null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    selectedTone = customTone.title
                                                    selectedToneUri = customTone.uriString
                                                    if (isPreviewPlaying) {
                                                        SoundManager.playPreview(context, scope, customTone.title, customTone.uriString)
                                                    }
                                                },
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = if (isSelected) AmberPrimary else TextSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = customTone.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isSelected) AmberPrimary else TextPrimary,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }

                                        // DELETE RINGTONE BUTTON (User requested: "You can't delete the ringtone")
                                        IconButton(
                                            onClick = {
                                                CustomToneManager.removeCustomTone(context, customTone.uriString)
                                                customTones = CustomToneManager.getSavedCustomTones(context)
                                                if (selectedToneUri == customTone.uriString) {
                                                    selectedTone = "Cosmic Bell"
                                                    selectedToneUri = null
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Ringtone",
                                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // Custom Audio & Voice Recording Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { audioPicker.launch("audio/*") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = AmberPrimary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import Audio", fontSize = 12.sp, color = AmberPrimary)
                        }

                        Button(
                            onClick = { showVoiceRecorderDialog = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberPrimary.copy(alpha = 0.2f),
                                contentColor = AmberPrimary
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, AmberPrimary)
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp), tint = AmberPrimary)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Record Voice", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Built-in Tones
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GROUP_TONES.forEach { tone ->
                            val isSelected = selectedTone == tone && selectedToneUri == null
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTone = tone
                                    selectedToneUri = null
                                    if (isPreviewPlaying) {
                                        SoundManager.playPreview(context, scope, tone, null)
                                    }
                                },
                                label = { Text(tone, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberPrimary,
                                    selectedLabelColor = DeepBlack,
                                    containerColor = CharcoalLight,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }

                Divider(color = CharcoalBorder.copy(alpha = 0.5f))

                // Group Challenge Settings
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Extension,
                            contentDescription = null,
                            tint = AmberGlow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Group Wake-Up Challenge",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Text(
                        text = "Cognitive challenge required to dismiss group alarms",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChallengeType.values().forEach { type ->
                            val isSelected = challengeType == type
                            FilterChip(
                                selected = isSelected,
                                onClick = { challengeType = type },
                                label = { Text(type.displayName, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberGlow,
                                    selectedLabelColor = DeepBlack,
                                    containerColor = CharcoalLight,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }

                    if (challengeType != ChallengeType.NONE) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Challenge Difficulty",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChallengeDifficulty.values().forEach { diff ->
                                val isSelected = challengeDifficulty == diff
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { challengeDifficulty = diff },
                                    label = { Text(diff.displayName, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberPrimary.copy(alpha = 0.8f),
                                        selectedLabelColor = DeepBlack,
                                        containerColor = CharcoalLight,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                // If editing an existing group: Snooze Group for Today / Day Off
                if (group != null) {
                    Divider(color = CharcoalBorder.copy(alpha = 0.5f))

                    Surface(
                        color = if (isSnoozedForToday) CyanAccent.copy(alpha = 0.15f) else CharcoalLight,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSnoozedForToday) CyanAccent else CharcoalBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSnoozedForToday) "😴 Snoozed for Today (Day Off)" else "Day Off (Snooze Group)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSnoozedForToday) CyanAccent else TextPrimary
                                )
                                Text(
                                    text = if (isSnoozedForToday)
                                        "Alarms will not ring today. Resumes tomorrow automatically."
                                    else
                                        "Silence all alarms in '${group.name}' today with one tap.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = {
                                    val nextState = !isSnoozedForToday
                                    isSnoozedForToday = nextState
                                    onSnoozeTodayToggle?.invoke(group, nextState)
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSnoozedForToday) CyanAccent else AmberPrimary,
                                    contentColor = DeepBlack
                                ),
                                modifier = Modifier.testTag("dialog_day_off_toggle")
                            ) {
                                Text(
                                    text = if (isSnoozedForToday) "Resume" else "Take Off",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Apply to all existing member alarms checkbox
                if (group != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { applyToAllAlarms = !applyToAllAlarms },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = applyToAllAlarms,
                            onCheckedChange = { applyToAllAlarms = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = AmberPrimary,
                                checkmarkColor = DeepBlack
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Apply tone and challenge to all existing member alarms in this group",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        SoundManager.stopPreview()
                        val updated = (group ?: AlarmGroup(name = name)).copy(
                            name = name.trim(),
                            colorHex = selectedColor,
                            defaultSoundTitle = selectedTone,
                            defaultSoundUri = selectedToneUri,
                            groupChallengeType = challengeType,
                            groupChallengeDifficulty = challengeDifficulty,
                            isSnoozedForToday = isSnoozedForToday
                        )
                        onSave(updated, applyToAllAlarms)
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = DeepBlack
                ),
                modifier = Modifier.testTag("save_group_btn")
            ) {
                Text("Save Group", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    SoundManager.stopPreview()
                    onDismiss()
                }
            ) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
