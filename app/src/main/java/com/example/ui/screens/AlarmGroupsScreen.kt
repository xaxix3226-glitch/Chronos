package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AlarmGroup
import com.example.ui.ChronosViewModel
import com.example.ui.components.AlarmGroupCard
import com.example.ui.components.GroupSettingsDialog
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmGroupsScreen(
    viewModel: ChronosViewModel,
    onNavigateBack: () -> Unit,
    onSelectGroupAndShowAlarms: (Long) -> Unit
) {
    val allGroups by viewModel.allGroups.collectAsState()
    val allAlarms by viewModel.allAlarms.collectAsState()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<AlarmGroup?>(null) }
    var groupToDelete by remember { mutableStateOf<AlarmGroup?>(null) }

    Scaffold(
        containerColor = DeepBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Alarm Groups",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepBlack
                ),
                actions = {
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_group_top_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Group",
                            tint = AmberPrimary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = AmberPrimary,
                contentColor = DeepBlack,
                shape = CircleShape,
                modifier = Modifier.testTag("create_group_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Group", modifier = Modifier.size(28.dp))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Explanatory Banner: Advanced Group Settings & Day Off Snooze
            item {
                Surface(
                    color = Charcoal,
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = AmberPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Group Wake-Up Presets & Day Off",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Set a shared wake-up music and challenge for the entire group. When you're not going to work, press 'Take Day Off' to silence all group alarms with a single tap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (allGroups.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = TextDisabled,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No alarm groups created yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Create groups like Work, Weekend, or Gym to control them together",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextDisabled
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { showCreateDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberPrimary,
                                    contentColor = DeepBlack
                                )
                            ) {
                                Text("Create First Group", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(
                    items = allGroups,
                    key = { it.id }
                ) { group ->
                    val memberAlarms = allAlarms.filter { it.groupId == group.id }
                    val activeAlarmsCount = memberAlarms.count { it.isEnabled }

                    AlarmGroupCard(
                        group = group,
                        alarmCount = memberAlarms.size,
                        activeAlarmCount = activeAlarmsCount,
                        onToggle = { isEnabled -> viewModel.toggleGroup(group.id, isEnabled) },
                        onSnoozeToday = { snooze -> viewModel.snoozeGroupForToday(group.id, snooze) },
                        onEditSettings = { editingGroup = group },
                        onDelete = { groupToDelete = group },
                        onClick = { onSelectGroupAndShowAlarms(group.id) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(64.dp))
            }
        }
    }

    // Delete Confirmation Dialog
    groupToDelete?.let { group ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { groupToDelete = null },
            containerColor = Charcoal,
            title = {
                Text("Delete Alarm Group?", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Are you sure you want to delete '${group.name}'? Any alarms in this group will remain saved as un-grouped alarms.",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteGroup(group.id)
                        groupToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                androidx.compose.material3.OutlinedButton(onClick = { groupToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Create Group Dialog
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

    // Edit Group Dialog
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
