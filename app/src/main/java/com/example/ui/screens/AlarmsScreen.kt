package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import com.example.alarm.AlarmScheduler
import com.example.data.model.Alarm
import com.example.data.model.AlarmGroup
import com.example.ui.ChronosViewModel
import com.example.ui.components.AlarmCard
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmsScreen(
    viewModel: ChronosViewModel,
    onCreateAlarm: (Long?) -> Unit,
    onEditAlarm: (Alarm) -> Unit,
    onManageGroups: () -> Unit,
    onOpenSettings: () -> Unit = {}
) {
    val allAlarms by viewModel.allAlarms.collectAsState()
    val allGroups by viewModel.allGroups.collectAsState()
    val selectedGroupId by viewModel.selectedGroupId.collectAsState()
    val displayedAlarms by viewModel.displayedAlarms.collectAsState()
    val use24Hour by viewModel.use24HourFormat.collectAsState()

    val groupsMap = remember(allGroups) { allGroups.associateBy { it.id } }
    val groupsWithAlarms = remember(allGroups, allAlarms) {
        allGroups.filter { group -> allAlarms.any { it.groupId == group.id } }
    }

    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowTick = System.currentTimeMillis()
        }
    }

    val nextAlarmCountdown = remember(allAlarms, groupsMap, nowTick) {
        calculateNextAlarmText(allAlarms, groupsMap)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Alarms",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (nextAlarmCountdown != null) {
                            Text(
                                text = nextAlarmCountdown,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onCreateAlarm(selectedGroupId) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = CircleShape,
                modifier = Modifier.testTag("create_alarm_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Alarm",
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    ) { innerPadding ->
        if (displayedAlarms.isEmpty() && groupsWithAlarms.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(bottom = 64.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No alarms",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                if (groupsWithAlarms.isNotEmpty()) {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedGroupId == null,
                                    onClick = { viewModel.selectGroupFilter(null) },
                                    label = { Text("All") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                            }

                            items(groupsWithAlarms, key = { it.id }) { group ->
                                val isSelected = selectedGroupId == group.id
                                val groupColor = try {
                                    Color(android.graphics.Color.parseColor(group.colorHex))
                                } catch (_: Exception) {
                                    MaterialTheme.colorScheme.primary
                                }

                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.selectGroupFilter(group.id) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(groupColor)
                                        )
                                    },
                                    label = { Text(group.name) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = groupColor,
                                        selectedLabelColor = Color(0xFF0F1224)
                                    )
                                )
                            }
                        }
                    }
                }

                if (displayedAlarms.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No alarms",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(
                        items = displayedAlarms,
                        key = { it.id }
                    ) { alarm ->
                        val alarmGroup = alarm.groupId?.let { groupsMap[it] }
                        AlarmCard(
                            alarm = alarm,
                            group = alarmGroup,
                            use24Hour = use24Hour,
                            onToggle = { isEnabled -> viewModel.toggleAlarm(alarm.id, isEnabled) },
                            onClick = { onEditAlarm(alarm) },
                            onDelete = { viewModel.deleteAlarm(alarm) },
                            onDuplicate = { viewModel.duplicateAlarm(alarm) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }
}

private fun calculateNextAlarmText(alarms: List<Alarm>, groups: Map<Long, AlarmGroup>): String? {
    val enabledAlarms = alarms.filter { alarm ->
        if (!alarm.isEnabled) return@filter false
        val group = alarm.groupId?.let { groups[it] }
        if (group != null && (!group.isEnabled || group.isSnoozedForToday)) return@filter false
        true
    }
    if (enabledAlarms.isEmpty()) return null

    var earliestTrigger: Long? = null
    for (alarm in enabledAlarms) {
        val triggerTime = AlarmScheduler.calculateNextTriggerTime(alarm) ?: continue
        if (earliestTrigger == null || triggerTime < earliestTrigger) {
            earliestTrigger = triggerTime
        }
    }

    if (earliestTrigger == null) return null
    val diffMillis = earliestTrigger - System.currentTimeMillis()
    if (diffMillis <= 0) return null

    val totalHours = diffMillis / (1000 * 60 * 60)
    val minutes = (diffMillis / (1000 * 60)) % 60

    val duration = if (totalHours > 0) "${totalHours}h ${minutes}m" else "${minutes}m"
    return "Next alarm in $duration"
}
