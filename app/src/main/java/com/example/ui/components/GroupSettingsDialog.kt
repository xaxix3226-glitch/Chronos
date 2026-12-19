package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alarm.SoundManager
import com.example.data.model.AlarmGroup
import com.example.data.model.ChallengeDifficulty
import com.example.data.model.ChallengeType

private val GROUP_COLOR_PALETTE = listOf(
    "#8B8CFF" to "Indigo",
    "#4ADEB9" to "Teal",
    "#7CE07C" to "Green",
    "#F5A856" to "Coral",
    "#F4728A" to "Rose",
    "#5BA7F7" to "Blue"
)

val GROUP_TONES = SoundManager.BUILT_IN_SOUNDS

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupSettingsDialog(
    group: AlarmGroup? = null,
    onDismiss: () -> Unit,
    onSave: (AlarmGroup, Boolean) -> Unit,
    onDeleteGroup: ((AlarmGroup) -> Unit)? = null,
    onSnoozeTodayToggle: ((AlarmGroup, Boolean) -> Unit)? = null
) {
    val initialTone = remember(group) { group?.defaultSoundTitle ?: "Cosmic Bell" }
    val initialToneUri = remember(group) { group?.defaultSoundUri }
    val initialChallengeType = remember(group) { group?.groupChallengeType ?: ChallengeType.NONE }
    val initialChallengeDifficulty = remember(group) { group?.groupChallengeDifficulty ?: ChallengeDifficulty.MEDIUM }

    var name by remember(group) { mutableStateOf(group?.name ?: "") }
    var selectedColor by remember(group) { mutableStateOf(group?.colorHex ?: "#8B8CFF") }
    var selectedTone by remember(group) { mutableStateOf(initialTone) }
    var selectedToneUri by remember(group) { mutableStateOf(initialToneUri) }
    var challengeType by remember(group) { mutableStateOf(initialChallengeType) }
    var challengeDifficulty by remember(group) { mutableStateOf(initialChallengeDifficulty) }
    var applyToAllAlarms by remember(group) { mutableStateOf(false) }

    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showChallengeChooser by remember { mutableStateOf(false) }

    val hasSoundOrChallengeChanged = group != null && (
        selectedTone != initialTone ||
            selectedToneUri != initialToneUri ||
            challengeType != initialChallengeType ||
            (challengeType != ChallengeType.NONE && challengeDifficulty != initialChallengeDifficulty)
        )

    DisposableEffect(Unit) {
        onDispose {
            SoundManager.stopPreview()
        }
    }

    if (showDeleteConfirm && group != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Delete group?",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Delete '${group.name}'? Alarms in this group will be kept.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showChallengeChooser) {
        AlertDialog(
            onDismissRequest = { showChallengeChooser = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Challenge",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChallengeType.values().forEach { type ->
                            FilterChip(
                                selected = challengeType == type,
                                onClick = { challengeType = type },
                                label = { Text(if (type == ChallengeType.NONE) "Off" else type.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    if (challengeType != ChallengeType.NONE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ChallengeDifficulty.values().forEach { diff ->
                                FilterChip(
                                    selected = challengeDifficulty == diff,
                                    onClick = { challengeDifficulty = diff },
                                    label = { Text(diff.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChallengeChooser = false }) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Dialog(
        onDismissRequest = {
            SoundManager.stopPreview()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (group == null) "New group" else "Edit group",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    },
                    actions = {
                        if (group != null) {
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.testTag("group_dialog_menu_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "More options",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text("Delete", color = MaterialTheme.colorScheme.error)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            showDeleteConfirm = true
                                        },
                                        modifier = Modifier.testTag("dialog_delete_group_btn")
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = {
                                SoundManager.stopPreview()
                                onDismiss()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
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
                                    groupChallengeDifficulty = challengeDifficulty
                                )
                                onSave(updated, hasSoundOrChallengeChanged && applyToAllAlarms)
                            }
                        },
                        enabled = name.isNotBlank(),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_group_btn")
                    ) {
                        Text(
                            text = "Save group",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Group name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )

                // Colour dots with outer selection ring (matching PDF page 6)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GROUP_COLOR_PALETTE.forEach { (hex, label) ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        val isSelected = selectedColor.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(42.dp)
                                .border(
                                    width = if (isSelected) 2.5.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape
                                )
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.size(1.dp)) // accessibility anchor
                        }
                    }
                }

                // Two flat rows separated by hairlines: Sound & Challenge
                Column(modifier = Modifier.fillMaxWidth()) {
                    SoundPickerRow(
                        selectedTitle = selectedTone,
                        selectedUri = selectedToneUri,
                        onSoundSelected = { title, uri ->
                            selectedTone = title
                            selectedToneUri = uri
                        },
                        flatStyle = true
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    val challengeText = if (challengeType == ChallengeType.NONE) {
                        "Off"
                    } else {
                        "${challengeType.displayName} · ${challengeDifficulty.displayName}"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable { showChallengeChooser = true }
                            .padding(horizontal = 4.dp, vertical = 14.dp)
                            .testTag("group_challenge_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Challenge",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            Text(
                                text = challengeText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Choose challenge",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                }

                // Appears only when editing AND after sound or challenge changed
                if (hasSoundOrChallengeChanged) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { applyToAllAlarms = !applyToAllAlarms },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = applyToAllAlarms,
                            onCheckedChange = { applyToAllAlarms = it }
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Apply to existing alarms",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
