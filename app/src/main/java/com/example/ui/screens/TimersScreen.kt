package com.example.ui.screens

import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.content.pm.PackageManager
import android.Manifest
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.ui.ChronosTimer
import com.example.ui.ChronosViewModel
import com.example.ui.components.StopwatchView
import com.example.ui.components.TimerPickerModal
import com.example.ui.theme.SpaceGroteskFontFamily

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
    val context = LocalContext.current
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Timer",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (subMode == TimersSubMode.COUNTDOWNS) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = CircleShape,
                    modifier = Modifier.testTag("add_timer_fab")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Timer",
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Segmented Pill Switcher (matching PDF pages 5 & 7)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    SegmentedTabOption(
                        label = "Timers",
                        selected = subMode == TimersSubMode.COUNTDOWNS,
                        onClick = { subMode = TimersSubMode.COUNTDOWNS },
                        modifier = Modifier.weight(1f)
                    )
                    SegmentedTabOption(
                        label = "Stopwatch",
                        selected = subMode == TimersSubMode.STOPWATCH,
                        onClick = { subMode = TimersSubMode.STOPWATCH },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (subMode == TimersSubMode.STOPWATCH) {
                StopwatchView(modifier = Modifier.fillMaxSize())
            } else {
                if (timers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.HourglassBottom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No timers",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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

                        item {
                            Spacer(modifier = Modifier.height(72.dp))
                        }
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
                // Android 13 and later need permission before the countdown can show
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun SegmentedTabOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
fun TimerCard(
    timer: ChronosTimer,
    onStartPause: () -> Unit,
    onReset: () -> Unit = {},
    onDelete: () -> Unit,
    onAddOneMin: () -> Unit = {},
    onAddFiveMin: () -> Unit = {},
    onRename: (String) -> Unit = {},
    onEditDuration: (String, Long) -> Unit = { _, _ -> }
) {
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

    val hours = timer.remainingSeconds / 3600
    val minutes = (timer.remainingSeconds % 3600) / 60
    val seconds = timer.remainingSeconds % 60

    val timeString = if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }

    val progress = if (timer.totalSeconds > 0) {
        (timer.remainingSeconds.toFloat() / timer.totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timer_card_${timer.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle cancel X at top-right (matching PDF page 5)
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .testTag("timer_cancel_${timer.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cancel timer",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 28.dp, top = 20.dp, bottom = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timeString,
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            timer.isFinished -> MaterialTheme.colorScheme.error
                            timer.isRunning -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = if (!timer.isRunning) {
                            Modifier.clickable { showEditPickerModal = true }
                        } else {
                            Modifier
                        }
                    )

                    // Circular Pause / Play Button
                    IconButton(
                        onClick = onStartPause,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("timer_start_pause_${timer.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (timer.isRunning) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            border = if (timer.isRunning) {
                                null
                            } else {
                                BorderStroke(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (timer.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (timer.isRunning) "Pause timer" else "Start timer",
                                    tint = if (timer.isRunning) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 16.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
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
