package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.alarm.AlarmScheduler
import com.example.data.model.Alarm
import com.example.data.model.AlarmGroup
import com.example.ui.ChronosViewModel
import com.example.ui.components.AlarmCard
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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
    val selectedGroup = selectedGroupId?.let { groupsMap[it] }

    // Live Clock Display
    var currentTimeFormatted by remember { mutableStateOf("") }
    LaunchedEffect(use24Hour) {
        while (true) {
            val now = Date()
            val pattern = if (use24Hour) "HH:mm:ss" else "h:mm:ss a"
            currentTimeFormatted = SimpleDateFormat(pattern, Locale.getDefault()).format(now)
            delay(1000)
        }
    }

    // Next upcoming alarm countdown
    val nextAlarmCountdown = remember(allAlarms, allGroups) {
        calculateNextAlarmText(allAlarms, groupsMap)
    }

    Scaffold(
        containerColor = DeepBlack,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Chronos",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(AmberPrimary)
                            )
                        }
                        if (currentTimeFormatted.isNotEmpty()) {
                            Text(
                                text = currentTimeFormatted,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepBlack
                ),
                actions = {
                    Surface(
                        onClick = onManageGroups,
                        shape = RoundedCornerShape(12.dp),
                        color = Charcoal,
                        border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier.padding(end = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = null,
                                tint = AmberPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Groups (${allGroups.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = TextSecondary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onCreateAlarm(selectedGroupId) },
                containerColor = AmberPrimary,
                contentColor = DeepBlack,
                shape = CircleShape,
                modifier = Modifier.testTag("create_alarm_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Alarm", modifier = Modifier.size(28.dp))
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
            // Next Upcoming Alarm Info Banner
            if (nextAlarmCountdown != null) {
                item {
                    Surface(
                        color = Charcoal,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = AmberPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Next Upcoming Alarm",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = nextAlarmCountdown,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Group Filter Tabs Row
            item {
                Column {
                    Text(
                        text = "Alarm Groups",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // "All Alarms" chip
                        item {
                            FilterChip(
                                selected = selectedGroupId == null,
                                onClick = { viewModel.selectGroupFilter(null) },
                                label = { Text("All (${allAlarms.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberPrimary,
                                    selectedLabelColor = DeepBlack,
                                    containerColor = Charcoal,
                                    labelColor = TextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = if (selectedGroupId == null) AmberPrimary else CharcoalBorder,
                                    enabled = true,
                                    selected = selectedGroupId == null
                                )
                            )
                        }

                        // Each individual group chip
                        items(allGroups) { group ->
                            val isSelected = selectedGroupId == group.id
                            val groupColor = try {
                                Color(android.graphics.Color.parseColor(group.colorHex))
                            } catch (_: Exception) {
                                AmberPrimary
                            }
                            val memberCount = allAlarms.count { it.groupId == group.id }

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
                                label = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(group.name)
                                        if (group.isSnoozedForToday) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("💤", fontSize = 10.sp)
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("($memberCount)", color = if (isSelected) DeepBlack else TextSecondary)
                                    }
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = groupColor,
                                    selectedLabelColor = DeepBlack,
                                    containerColor = Charcoal,
                                    labelColor = TextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = if (isSelected) groupColor else CharcoalBorder,
                                    enabled = true,
                                    selected = isSelected
                                )
                            )
                        }
                    }
                }
            }

            // DEDICATED DAY OFF SNOOZE BANNER WHEN A GROUP IS FILTERED
            if (selectedGroup != null) {
                item {
                    val groupColor = try {
                        Color(android.graphics.Color.parseColor(selectedGroup.colorHex))
                    } catch (_: Exception) {
                        AmberPrimary
                    }
                    val isSnoozed = selectedGroup.isSnoozedForToday

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("group_day_off_banner"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSnoozed) CyanAccent.copy(alpha = 0.15f) else Charcoal
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSnoozed) CyanAccent else groupColor.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isSnoozed) Icons.Default.Bedtime else Icons.Default.NotificationsOff,
                                        contentDescription = null,
                                        tint = if (isSnoozed) CyanAccent else AmberPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isSnoozed) "😴 '${selectedGroup.name}' Snoozed for Today" else "Take the Day Off",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSnoozed) CyanAccent else TextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (isSnoozed)
                                        "Alarms in '${selectedGroup.name}' will not ring today. Resumes automatically tomorrow."
                                    else
                                        "Press once to silence all alarms in '${selectedGroup.name}' for today.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Button(
                                onClick = {
                                    viewModel.snoozeGroupForToday(selectedGroup.id, !isSnoozed)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSnoozed) CyanAccent else AmberPrimary,
                                    contentColor = DeepBlack
                                ),
                                modifier = Modifier.testTag("group_day_off_toggle_button")
                            ) {
                                Text(
                                    text = if (isSnoozed) "Resume" else "Day Off",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Alarms List
            if (displayedAlarms.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Alarm,
                                contentDescription = null,
                                tint = TextDisabled,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (selectedGroup != null) "No alarms in '${selectedGroup.name}'" else "No alarms set",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap the + button to create a new alarm",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextDisabled
                            )
                        }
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
                Spacer(modifier = Modifier.height(64.dp))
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
    var earliestAlarmName = ""

    for (alarm in enabledAlarms) {
        val triggerTime = AlarmScheduler.calculateNextTriggerTime(alarm) ?: continue
        if (earliestTrigger == null || triggerTime < earliestTrigger) {
            earliestTrigger = triggerTime
            earliestAlarmName = alarm.name
        }
    }

    if (earliestTrigger == null) return null
    val diffMillis = earliestTrigger - System.currentTimeMillis()
    if (diffMillis <= 0) return null

    val hours = diffMillis / (1000 * 60 * 60)
    val minutes = (diffMillis / (1000 * 60)) % 60

    val timeString = if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    return "$earliestAlarmName rings in $timeString"
}
