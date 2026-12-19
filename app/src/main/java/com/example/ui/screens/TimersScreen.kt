package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import com.example.ui.components.StopwatchView
import com.example.ui.components.TimerPickerModal
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ChronosTimer
import com.example.ui.ChronosViewModel
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val TIMER_PRESETS = listOf(
    "1 min" to 60L,
    "3 min" to 180L,
    "5 min" to 300L,
    "10 min" to 600L,
    "15 min" to 900L,
    "25 min (Pomodoro)" to 1500L,
    "30 min (Workout)" to 1800L,
    "45 min (Laundry)" to 2700L,
    "60 min (Bake)" to 3600L
)

enum class TimersSubMode {
    COUNTDOWNS,
    STOPWATCH
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimersScreen(viewModel: ChronosViewModel) {
    val timers by viewModel.timers.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var subMode by remember { mutableStateOf(TimersSubMode.COUNTDOWNS) }

    Scaffold(
        containerColor = DeepBlack,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (subMode == TimersSubMode.COUNTDOWNS) Icons.Default.HourglassTop else Icons.Default.HourglassBottom,
                            contentDescription = null,
                            tint = AmberPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (subMode == TimersSubMode.COUNTDOWNS) "Timers" else "Stopwatch",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                },
                actions = {
                    if (subMode == TimersSubMode.COUNTDOWNS) {
                        IconButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("add_timer_top_btn")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add Timer", tint = AmberPrimary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepBlack)
            )
        },
        floatingActionButton = {
            if (subMode == TimersSubMode.COUNTDOWNS) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = AmberPrimary,
                    contentColor = DeepBlack,
                    shape = CircleShape,
                    modifier = Modifier.testTag("add_timer_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New Timer", modifier = Modifier.size(28.dp))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Mode Switcher: Countdowns vs Stopwatch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                FilterChip(
                    selected = subMode == TimersSubMode.COUNTDOWNS,
                    onClick = { subMode = TimersSubMode.COUNTDOWNS },
                    label = { Text("Countdowns (${timers.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberPrimary,
                        selectedLabelColor = DeepBlack,
                        containerColor = Charcoal,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = if (subMode == TimersSubMode.COUNTDOWNS) AmberPrimary else CharcoalBorder,
                        enabled = true,
                        selected = subMode == TimersSubMode.COUNTDOWNS
                    )
                )

                Spacer(modifier = Modifier.width(12.dp))

                FilterChip(
                    selected = subMode == TimersSubMode.STOPWATCH,
                    onClick = { subMode = TimersSubMode.STOPWATCH },
                    label = { Text("Stopwatch & Laps") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberPrimary,
                        selectedLabelColor = DeepBlack,
                        containerColor = Charcoal,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = if (subMode == TimersSubMode.STOPWATCH) AmberPrimary else CharcoalBorder,
                        enabled = true,
                        selected = subMode == TimersSubMode.STOPWATCH
                    )
                )
            }

            if (subMode == TimersSubMode.STOPWATCH) {
                StopwatchView(modifier = Modifier.fillMaxSize())
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
            // Quick Presets Row
            item {
                Column {
                    Text(
                        text = "Quick Presets",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(TIMER_PRESETS) { (label, seconds) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    viewModel.addTimer(label.substringBefore(" ("), seconds)
                                },
                                label = { Text(label, fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp), tint = AmberPrimary)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Charcoal,
                                    labelColor = TextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = CharcoalBorder,
                                    enabled = true,
                                    selected = false
                                )
                            )
                        }
                    }
                }
            }

            // Timers List Header & Batch Controls
            if (timers.isNotEmpty()) {
                item {
                    val runningCount = timers.count { it.isRunning }
                    Surface(
                        color = Charcoal,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Multiple Timers (${timers.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "$runningCount concurrent timers running",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (runningCount > 0) AmberPrimary else TextSecondary
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { viewModel.startAllTimers() },
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = DeepBlack),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Start All", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.pauseAllTimers() },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Pause All", fontSize = 11.sp, color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.resetAllTimers() },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Reset All", fontSize = 11.sp, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Timers List
            if (timers.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.HourglassBottom,
                                contentDescription = null,
                                tint = TextDisabled,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No active timers",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap a preset above or press + to create custom concurrent timers",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextDisabled
                            )
                        }
                    }
                }
            } else {
                items(timers, key = { it.id }) { timer ->
                    TimerCard(
                        timer = timer,
                        onStartPause = { viewModel.startPauseTimer(timer.id) },
                        onReset = { viewModel.resetTimer(timer.id) },
                        onDelete = { viewModel.deleteTimer(timer.id) },
                        onAddOneMin = { viewModel.addTimeToTimer(timer.id, 60L) },
                        onAddFiveMin = { viewModel.addTimeToTimer(timer.id, 300L) },
                        onRename = { newName -> viewModel.renameTimer(timer.id, newName) },
                        onEditDuration = { newLabel, newTotalSecs ->
                            viewModel.updateTimer(timer.id, newLabel, newTotalSecs)
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(64.dp))
            }
        }
    }
}
}

    if (showAddDialog) {
        TimerPickerModal(
            onDismiss = { showAddDialog = false },
            onConfirm = { label, totalSecs ->
                viewModel.addTimer(label, totalSecs)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun TimerCard(
    timer: ChronosTimer,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit,
    onAddOneMin: () -> Unit,
    onAddFiveMin: () -> Unit = {},
    onRename: (String) -> Unit = {},
    onEditDuration: (String, Long) -> Unit = { _, _ -> }
) {
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameText by remember(timer.label) { mutableStateOf(timer.label) }
    var showEditPickerModal by remember { mutableStateOf(false) }

    if (showEditPickerModal) {
        val h = (timer.totalSeconds / 3600).toInt()
        val m = ((timer.totalSeconds % 3600) / 60).toInt()
        val s = (timer.totalSeconds % 60).toInt()
        TimerPickerModal(
            initialHours = h,
            initialMinutes = m,
            initialSeconds = s,
            initialLabel = timer.label,
            onDismiss = { showEditPickerModal = false },
            onConfirm = { newLabel, newTotalSecs ->
                onEditDuration(newLabel, newTotalSecs)
                showEditPickerModal = false
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Timer", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Timer Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AmberPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRename(renameText.trim())
                        showRenameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = DeepBlack)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Button(
                    onClick = { showRenameDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = CharcoalLight, contentColor = TextSecondary)
                ) {
                    Text("Cancel")
                }
            },
            containerColor = Charcoal
        )
    }

    val progress = if (timer.totalSeconds > 0) {
        (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val hours = timer.remainingSeconds / 3600
    val minutes = (timer.remainingSeconds % 3600) / 60
    val seconds = timer.remainingSeconds % 60

    val timeString = if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timer_card_${timer.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Charcoal),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            when {
                timer.isFinished -> MaterialTheme.colorScheme.error
                timer.isRunning -> AmberPrimary
                else -> CharcoalBorder
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header: Title & Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { showRenameDialog = true }
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    timer.isFinished -> MaterialTheme.colorScheme.error
                                    timer.isRunning -> AmberPrimary
                                    else -> TextDisabled
                                }
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timer.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete Timer",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Finished Alert Banner
            if (timer.isFinished) {
                Surface(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Timer finished!",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Big Timer Display with Circular Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.clickable { showEditPickerModal = true }
                ) {
                    Text(
                        text = timeString,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (timer.isFinished) MaterialTheme.colorScheme.error else TextPrimary
                    )
                    val totalMins = timer.totalSeconds / 60
                    Text(
                        text = "Duration: ${totalMins}m • Tap to adjust",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Box(
                    modifier = Modifier.size(60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        color = when {
                            timer.isFinished -> MaterialTheme.colorScheme.error
                            timer.isRunning -> AmberPrimary
                            else -> CharcoalBorder
                        },
                        strokeWidth = 5.dp,
                        trackColor = CharcoalLight
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons (Start/Pause, Reset, +1 Min, +5 Min)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartPause,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timer.isRunning) CharcoalLight else AmberPrimary,
                        contentColor = if (timer.isRunning) TextPrimary else DeepBlack
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            timer.isFinished -> "Restart"
                            timer.isRunning -> "Pause"
                            else -> "Start"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Replay, contentDescription = "Reset", modifier = Modifier.size(18.dp), tint = TextSecondary)
                }

                OutlinedButton(
                    onClick = onAddOneMin,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+1m", color = AmberPrimary, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onAddFiveMin,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("+5m", color = AmberPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CreateCustomTimerDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Long) -> Unit
) {
    TimerPickerModal(
        onDismiss = onDismiss,
        onConfirm = onCreate
    )
}
