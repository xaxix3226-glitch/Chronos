package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AlarmGroup
import com.example.ui.ChronosViewModel
import com.example.ui.components.AlarmGroupCard
import com.example.ui.components.GroupSettingsDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmGroupsScreen(
    viewModel: ChronosViewModel,
    onNavigateBack: () -> Unit,
    onSelectGroupAndShowAlarms: (Long) -> Unit,
    onAddAlarm: (Long) -> Unit
) {
    val allGroups by viewModel.allGroups.collectAsState()
    val allAlarms by viewModel.allAlarms.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<AlarmGroup?>(null) }
    var showRemoveDuplicatesDialog by remember { mutableStateOf(false) }

    val emptyDuplicateGroups = remember(allGroups, allAlarms) {
        val alarmCounts = allAlarms.groupingBy { it.groupId }.eachCount()
        allGroups
            .groupBy { it.name.trim().lowercase() }
            .values
            .filter { it.size > 1 }
            .flatMap { sameNameGroups ->
                val ordered = sameNameGroups.sortedWith(compareBy<AlarmGroup> { it.createdAt }.thenBy { it.id })
                val hasNonEmpty = ordered.any { (alarmCounts[it.id] ?: 0) > 0 }
                val empty = ordered.filter { (alarmCounts[it.id] ?: 0) == 0 }
                if (hasNonEmpty) empty else empty.drop(1)
            }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Groups",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                actions = {
                    if (allGroups.isNotEmpty()) {
                        IconButton(
                            onClick = { showCreateDialog = true },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(48.dp)
                                .testTag("create_group_top_btn")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add group",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (allGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No groups",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    FilledTonalIconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .size(56.dp)
                            .testTag("create_group_empty_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add group",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (emptyDuplicateGroups.isNotEmpty()) {
                    item {
                        OutlinedButton(
                            onClick = { showRemoveDuplicatesDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("remove_empty_duplicates_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Remove empty duplicates",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                items(
                    items = allGroups,
                    key = { it.id }
                ) { group ->
                    val memberAlarms = allAlarms.filter { it.groupId == group.id }
                    AlarmGroupCard(
                        group = group,
                        alarmCount = memberAlarms.size,
                        activeAlarmCount = memberAlarms.count { it.isEnabled },
                        onToggle = { isEnabled -> viewModel.toggleGroup(group.id, isEnabled) },
                        onSnoozeToday = { snooze -> viewModel.snoozeGroupForToday(group.id, snooze) },
                        onEditSettings = { editingGroup = group },
                        onDelete = { viewModel.deleteGroup(group.id) },
                        onClick = { onSelectGroupAndShowAlarms(group.id) },
                        onAddAlarm = { onAddAlarm(group.id) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showRemoveDuplicatesDialog) {
        val duplicateNames = emptyDuplicateGroups
            .map { it.name.trim() }
            .distinct()
            .joinToString(", ")
        AlertDialog(
            onDismissRequest = { showRemoveDuplicatesDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Remove empty duplicates?",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Delete ${emptyDuplicateGroups.size} empty duplicate group(s) ($duplicateNames)? Alarms will not be changed.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = emptyDuplicateGroups.toList()
                        toDelete.forEach { group ->
                            viewModel.deleteGroup(group.id, deleteMemberAlarms = false)
                        }
                        showRemoveDuplicatesDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_remove_empty_duplicates_btn")
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDuplicatesDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCreateDialog) {
        GroupSettingsDialog(
            group = null,
            onDismiss = { showCreateDialog = false },
            onSave = { newGroup, applyToExisting ->
                viewModel.saveGroup(newGroup, applyToExisting)
                showCreateDialog = false
            }
        )
    }

    editingGroup?.let { group ->
        GroupSettingsDialog(
            group = group,
            onDismiss = { editingGroup = null },
            onSave = { updatedGroup, applyToExisting ->
                viewModel.saveGroup(updatedGroup, applyToExisting)
                editingGroup = null
            },
            onDeleteGroup = { targetGroup ->
                viewModel.deleteGroup(targetGroup.id)
                editingGroup = null
            },
            onSnoozeTodayToggle = { targetGroup, snooze ->
                viewModel.snoozeGroupForToday(targetGroup.id, snooze)
            }
        )
    }
}
