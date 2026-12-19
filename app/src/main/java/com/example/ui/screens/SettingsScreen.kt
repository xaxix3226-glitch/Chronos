package com.example.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppearanceMode
import com.example.alarm.CustomToneManager
import com.example.alarm.NudgeReceiver
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    onAppearanceChange: (AppearanceMode) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("chronos_user_prefs", Context.MODE_PRIVATE) }

    var defaultSnoozeMinutes by remember {
        mutableIntStateOf(prefs.getInt("key_default_snooze_minutes", 5).coerceAtLeast(1))
    }
    var defaultRampSeconds by remember {
        mutableIntStateOf(prefs.getInt("key_default_ramp_seconds", 60))
    }
    var speakingClockEnabled by remember {
        mutableStateOf(prefs.getBoolean("key_speaking_clock", false))
    }
    var autoResetDayOff by remember {
        mutableStateOf(prefs.getBoolean("key_auto_reset_day_off", true))
    }
    var eveningNudgeEnabled by remember {
        mutableStateOf(prefs.getBoolean(NudgeReceiver.KEY_NUDGE_ENABLED, false))
    }
    var eveningNudgeHour by remember {
        mutableIntStateOf(prefs.getInt(NudgeReceiver.KEY_NUDGE_HOUR, NudgeReceiver.DEFAULT_HOUR))
    }
    var eveningNudgeMinute by remember {
        mutableIntStateOf(prefs.getInt(NudgeReceiver.KEY_NUDGE_MINUTE, NudgeReceiver.DEFAULT_MINUTE))
    }
    var wakeCheckMinutes by remember {
        mutableIntStateOf(prefs.getInt("key_wake_check_minutes", 0))
    }
    var pendingNudgeTime by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingNudgeTime
        pendingNudgeTime = null
        if (pending != null && granted) {
            eveningNudgeEnabled = true
            eveningNudgeHour = pending.first
            eveningNudgeMinute = pending.second
            prefs.edit()
                .putBoolean(NudgeReceiver.KEY_NUDGE_ENABLED, true)
                .putInt(NudgeReceiver.KEY_NUDGE_HOUR, pending.first)
                .putInt(NudgeReceiver.KEY_NUDGE_MINUTE, pending.second)
                .apply()
            NudgeReceiver.scheduleDailyNudge(context, pending.first, pending.second)
        }
    }

    fun enableNudgeAt(hour: Int, minute: Int) {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingNudgeTime = hour to minute
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            eveningNudgeEnabled = true
            eveningNudgeHour = hour
            eveningNudgeMinute = minute
            prefs.edit()
                .putBoolean(NudgeReceiver.KEY_NUDGE_ENABLED, true)
                .putInt(NudgeReceiver.KEY_NUDGE_HOUR, hour)
                .putInt(NudgeReceiver.KEY_NUDGE_MINUTE, minute)
                .apply()
            NudgeReceiver.scheduleDailyNudge(context, hour, minute)
        }
    }

    fun formatNudgeTime(hour: Int, minute: Int): String {
        val use24Hour = prefs.getBoolean("key_use_24_hour", false)
        return if (use24Hour) {
            String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        } else {
            val displayHour = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            val amPm = if (hour < 12) "AM" else "PM"
            String.format(Locale.getDefault(), "%d:%02d %s", displayHour, minute, amPm)
        }
    }

    var showMySounds by remember { mutableStateOf(false) }
    var expandedRow by remember { mutableStateOf<String?>(null) }

    var savedSoundsCount by remember(showMySounds) {
        mutableIntStateOf(CustomToneManager.getSavedCustomTones(context).size)
    }

    if (showMySounds) {
        MySoundsScreen(onNavigateBack = { showMySounds = false })
        return
    }

    fun toggleRow(key: String) {
        expandedRow = if (expandedRow == key) null else key
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // 1. My Sounds
            SettingsValueRow(
                title = "My Sounds",
                value = if (savedSoundsCount == 0) "None" else "$savedSoundsCount saved",
                onClick = { showMySounds = true },
                testTag = "settings_my_sounds_row"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 2. Default snooze
            SettingsValueRow(
                title = "Default snooze",
                value = "$defaultSnoozeMinutes min",
                onClick = { toggleRow("snooze") },
                testTag = "settings_snooze_row"
            )
            AnimatedVisibility(visible = expandedRow == "snooze") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    listOf(3, 5, 10, 15).forEach { mins ->
                        FilterChip(
                            selected = defaultSnoozeMinutes == mins,
                            onClick = {
                                defaultSnoozeMinutes = mins
                                prefs.edit().putInt("key_default_snooze_minutes", mins).apply()
                            },
                            label = { Text("$mins min") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 3. Volume ramp
            SettingsValueRow(
                title = "Volume ramp",
                value = "$defaultRampSeconds s",
                onClick = { toggleRow("ramp") },
                testTag = "settings_ramp_row"
            )
            AnimatedVisibility(visible = expandedRow == "ramp") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    listOf(30, 60, 90, 120).forEach { secs ->
                        FilterChip(
                            selected = defaultRampSeconds == secs,
                            onClick = {
                                defaultRampSeconds = secs
                                prefs.edit().putInt("key_default_ramp_seconds", secs).apply()
                            },
                            label = { Text("${secs}s") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 4. Speaking clock
            SettingsSwitchRow(
                title = "Speaking clock",
                checked = speakingClockEnabled,
                onCheckedChange = {
                    speakingClockEnabled = it
                    prefs.edit().putBoolean("key_speaking_clock", it).apply()
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 5. Reset day off at midnight
            SettingsSwitchRow(
                title = "Reset day off at midnight",
                checked = autoResetDayOff,
                onCheckedChange = {
                    autoResetDayOff = it
                    prefs.edit().putBoolean("key_auto_reset_day_off", it).apply()
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 6. Evening day-off reminder
            SettingsValueRow(
                title = "Evening day-off reminder",
                value = if (eveningNudgeEnabled) formatNudgeTime(eveningNudgeHour, eveningNudgeMinute) else "Off",
                onClick = { toggleRow("evening_nudge") },
                testTag = "settings_evening_nudge_row"
            )
            AnimatedVisibility(visible = expandedRow == "evening_nudge") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    FilterChip(
                        selected = !eveningNudgeEnabled,
                        onClick = {
                            eveningNudgeEnabled = false
                            prefs.edit().putBoolean(NudgeReceiver.KEY_NUDGE_ENABLED, false).apply()
                            NudgeReceiver.cancelDailyNudge(context)
                        },
                        label = { Text("Off") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    FilterChip(
                        selected = eveningNudgeEnabled,
                        onClick = {
                            val startHour = if (eveningNudgeEnabled) eveningNudgeHour else NudgeReceiver.DEFAULT_HOUR
                            val startMin = if (eveningNudgeEnabled) eveningNudgeMinute else NudgeReceiver.DEFAULT_MINUTE
                            val use24 = prefs.getBoolean("key_use_24_hour", false)
                            TimePickerDialog(
                                context,
                                { _, pickedHour, pickedMinute ->
                                    enableNudgeAt(pickedHour, pickedMinute)
                                },
                                startHour,
                                startMin,
                                use24
                            ).show()
                        },
                        label = {
                            Text(
                                if (eveningNudgeEnabled) {
                                    formatNudgeTime(eveningNudgeHour, eveningNudgeMinute)
                                } else {
                                    "Choose time"
                                }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 7. Are you up? check
            SettingsValueRow(
                title = "Are you up? check",
                value = if (wakeCheckMinutes == 0) "Off" else "$wakeCheckMinutes min",
                onClick = { toggleRow("wake_check") },
                testTag = "settings_wake_check_row"
            )
            AnimatedVisibility(visible = expandedRow == "wake_check") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    listOf(0, 3, 5, 10).forEach { mins ->
                        FilterChip(
                            selected = wakeCheckMinutes == mins,
                            onClick = {
                                wakeCheckMinutes = mins
                                prefs.edit().putInt("key_wake_check_minutes", mins).apply()
                            },
                            label = { Text(if (mins == 0) "Off" else "$mins min") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 6. Appearance
            SettingsValueRow(
                title = "Appearance",
                value = appearanceMode.label,
                onClick = { toggleRow("appearance") },
                testTag = "settings_appearance_row"
            )
            AnimatedVisibility(visible = expandedRow == "appearance") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 14.dp)
                ) {
                    AppearanceMode.values().forEach { mode ->
                        FilterChip(
                            selected = appearanceMode == mode,
                            onClick = { onAppearanceChange(mode) },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 7. Alarm reliability
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .clickable {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                            try {
                                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                context.startActivity(intent)
                            } catch (_: Exception) {
                            }
                        }
                    }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Alarm reliability",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Box(modifier = Modifier.padding(end = 4.dp)) {
                    Text(
                        text = "Check",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}
