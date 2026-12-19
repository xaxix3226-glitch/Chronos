package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.SleepSound
import com.example.alarm.SleepSoundManager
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BedtimeScreen(
    viewModel: ChronosViewModel
) {
    val scope = rememberCoroutineScope()
    val currentPlayingSoundId by SleepSoundManager.currentPlayingSound.collectAsState()
    val timerRemainingSecs by SleepSoundManager.sleepTimerRemainingSeconds.collectAsState()
    val soundVolume by SleepSoundManager.soundVolume.collectAsState()

    var sleepGoalHours by remember { mutableFloatStateOf(8.0f) }
    var wakeHour by remember { mutableIntStateOf(7) }
    var wakeMinute by remember { mutableIntStateOf(0) }
    var windDownReminderEnabled by remember { mutableStateOf(true) }
    var selectedTimerMinutes by remember { mutableIntStateOf(30) }

    // Wind-down habits checklist
    val routineChecklist = remember {
        mutableStateListOf(
            "Screen-free 30 mins before bed" to false,
            "Dim warm ambient lights" to true,
            "Sip water or herbal chamomile tea" to false,
            "10 minutes mindful breathing / reading" to false
        )
    }

    // Calculated Bedtime
    val totalSleepMinutes = (sleepGoalHours * 60).toInt()
    val wakeTotalMinutes = wakeHour * 60 + wakeMinute
    val bedtimeTotalMinutes = (wakeTotalMinutes - totalSleepMinutes + 1440) % 1440
    val bedtimeHour = bedtimeTotalMinutes / 60
    val bedtimeMinute = bedtimeTotalMinutes % 60
    val bedtimeAmPm = if (bedtimeHour < 12) "AM" else "PM"
    val displayBedtimeHour = if (bedtimeHour % 12 == 0) 12 else bedtimeHour % 12

    val wakeAmPm = if (wakeHour < 12) "AM" else "PM"
    val displayWakeHour = if (wakeHour % 12 == 0) 12 else wakeHour % 12

    Scaffold(
        containerColor = DeepBlack,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Bedtime & Routine",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepBlack)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Sleep Goal & Smart Schedule Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Charcoal),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Target Bedtime",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Calculated for your ${sleepGoalHours}h sleep goal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Surface(
                                color = CyanAccent.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.getDefault(), "%d:%02d %s", displayBedtimeHour, bedtimeMinute, bedtimeAmPm),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Wake Target & Sleep Goal Sliders
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sleep Goal Duration", color = TextSecondary, fontSize = 13.sp)
                            Text("${sleepGoalHours} hours", color = AmberPrimary, fontWeight = FontWeight.Bold)
                        }

                        Slider(
                            value = sleepGoalHours,
                            onValueChange = { sleepGoalHours = ((it * 2).toInt() / 2f) },
                            valueRange = 5.0f..10.0f,
                            steps = 9,
                            colors = SliderDefaults.colors(
                                thumbColor = CyanAccent,
                                activeTrackColor = CyanAccent,
                                inactiveTrackColor = CharcoalLight
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Target Wake-Up Time", color = TextSecondary, fontSize = 13.sp)
                            Text(
                                String.format(Locale.getDefault(), "%d:%02d %s", displayWakeHour, wakeMinute, wakeAmPm),
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Quick Wake Time Chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(6 to 0, 6 to 30, 7 to 0, 7 to 30, 8 to 0).forEach { (h, m) ->
                                val isSelected = wakeHour == h && wakeMinute == m
                                val text = String.format(Locale.getDefault(), "%02d:%02d", h, m)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        wakeHour = h
                                        wakeMinute = m
                                    },
                                    label = { Text(text) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyanAccent,
                                        selectedLabelColor = DeepBlack,
                                        containerColor = CharcoalLight,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }

                        Divider(color = CharcoalBorder.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Wind-Down Bedtime Reminder", color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text("Notifies you 30m before bedtime to relax", color = TextSecondary, fontSize = 12.sp)
                            }
                            Switch(
                                checked = windDownReminderEnabled,
                                onCheckedChange = { windDownReminderEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = DeepBlack,
                                    checkedTrackColor = CyanAccent
                                )
                            )
                        }
                    }
                }
            }

            // Ambient Sleep Sounds Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SelfImprovement, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Ambient Wind-Down Sounds",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    if (currentPlayingSoundId != null) {
                        Button(
                            onClick = { SleepSoundManager.stopSleepSound() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Sleep Timer Duration Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Auto-Off Timer:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    listOf(15, 30, 45, 60, 0).forEach { mins ->
                        val isSelected = selectedTimerMinutes == mins
                        val label = if (mins == 0) "Continuous" else "${mins}m"
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTimerMinutes = mins
                                if (currentPlayingSoundId != null) {
                                    SleepSoundManager.playSleepSound(scope, currentPlayingSoundId!!, mins)
                                }
                            },
                            label = { Text(label, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberPrimary,
                                selectedLabelColor = DeepBlack,
                                containerColor = Charcoal,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
            }

            // Active Playing Sound Floating Bar
            if (currentPlayingSoundId != null) {
                item {
                    val activeSound = SleepSoundManager.AVAILABLE_SOUNDS.find { it.id == currentPlayingSoundId }
                    Surface(
                        color = AmberPrimary.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AmberPrimary)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(activeSound?.icon ?: "🎵", fontSize = 24.sp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Playing: ${activeSound?.name}",
                                            fontWeight = FontWeight.Bold,
                                            color = AmberPrimary,
                                            fontSize = 14.sp
                                        )
                                        if (timerRemainingSecs != null) {
                                            val m = timerRemainingSecs!! / 60
                                            val s = timerRemainingSecs!! % 60
                                            Text(
                                                text = String.format(Locale.getDefault(), "Auto-off in %02d:%02d", m, s),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        } else {
                                            Text("Playing continuously", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                    }
                                }

                                IconButton(onClick = { SleepSoundManager.stopSleepSound() }) {
                                    Icon(Icons.Default.Pause, contentDescription = "Stop", tint = AmberPrimary)
                                }
                            }

                            // Volume slider
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Slider(
                                    value = soundVolume,
                                    onValueChange = { SleepSoundManager.setVolume(it) },
                                    valueRange = 0.1f..1.0f,
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = AmberPrimary,
                                        activeTrackColor = AmberPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Sleep Sounds Cards Grid
            items(
                count = SleepSoundManager.AVAILABLE_SOUNDS.size,
                key = { SleepSoundManager.AVAILABLE_SOUNDS[it].id }
            ) { index ->
                val sound = SleepSoundManager.AVAILABLE_SOUNDS[index]
                val isPlaying = currentPlayingSoundId == sound.id

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isPlaying) {
                                SleepSoundManager.stopSleepSound()
                            } else {
                                SleepSoundManager.playSleepSound(scope, sound.id, selectedTimerMinutes)
                            }
                        }
                        .testTag("sleep_sound_card_${sound.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPlaying) AmberPrimary.copy(alpha = 0.12f) else Charcoal
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (isPlaying) AmberPrimary else CharcoalBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = sound.icon, fontSize = 28.sp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = sound.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPlaying) AmberPrimary else TextPrimary
                                )
                                Text(
                                    text = sound.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isPlaying) AmberPrimary else CharcoalLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = if (isPlaying) DeepBlack else TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Bedtime Wind-Down Checklist
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Charcoal),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Wind-Down Evening Checklist",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        routineChecklist.forEachIndexed { idx, (habit, isChecked) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        routineChecklist[idx] = habit to !isChecked
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isChecked) SuccessGreen else CharcoalLight)
                                        .border(1.dp, if (isChecked) SuccessGreen else CharcoalBorder, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = DeepBlack, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = habit,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isChecked) TextSecondary else TextPrimary,
                                    textDecoration = if (isChecked) androidx.compose.ui.text.style.TextDecoration.LineThrough else null
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(64.dp))
            }
        }
    }
}
