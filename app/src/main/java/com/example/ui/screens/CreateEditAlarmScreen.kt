package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import com.example.ui.components.VoiceRecorderDialog
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alarm.CustomToneManager
import com.example.alarm.SoundManager
import com.example.alarm.VibrationHelper
import com.example.data.model.Alarm
import com.example.data.model.AlarmMode
import com.example.data.model.ChallengeDifficulty
import com.example.data.model.ChallengeType
import com.example.data.model.VibrationPattern
import com.example.data.model.WakeUpTheme
import com.example.ui.ChronosViewModel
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
import kotlinx.coroutines.launch
import java.util.Calendar

private val DAYS_LIST = listOf(
    Calendar.SUNDAY to "Sun",
    Calendar.MONDAY to "Mon",
    Calendar.TUESDAY to "Tue",
    Calendar.WEDNESDAY to "Wed",
    Calendar.THURSDAY to "Thu",
    Calendar.FRIDAY to "Fri",
    Calendar.SATURDAY to "Sat"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateEditAlarmScreen(
    viewModel: ChronosViewModel,
    initialAlarm: Alarm? = null,
    defaultGroupId: Long? = null,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allGroups by viewModel.allGroups.collectAsState()
    val use24Hour by viewModel.use24HourFormat.collectAsState()

    var hour by remember { mutableIntStateOf(initialAlarm?.hour ?: 7) }
    var minute by remember { mutableIntStateOf(initialAlarm?.minute ?: 0) }
    var isAm by remember { mutableStateOf((initialAlarm?.hour ?: 7) < 12) }

    var label by remember { mutableStateOf(initialAlarm?.name ?: "Alarm") }
    var selectedDays by remember {
        mutableStateOf(
            initialAlarm?.daysOfWeek ?: listOf(
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY
            )
        )
    }

    var selectedGroupId by remember {
        mutableStateOf(initialAlarm?.groupId ?: defaultGroupId)
    }

    // Audio / Ringtone
    var soundTitle by remember { mutableStateOf(initialAlarm?.soundTitle ?: "Cosmic Bell") }
    var soundUri by remember { mutableStateOf(initialAlarm?.soundUri) }
    var customTones by remember { mutableStateOf(CustomToneManager.getSavedCustomTones(context)) }

    // Sunrise Awakening
    var sunriseEnabled by remember { mutableStateOf(initialAlarm?.sunriseEnabled ?: false) }
    var sunriseDurationMinutes by remember { mutableIntStateOf(initialAlarm?.sunriseDurationMinutes ?: 10) }
    var showSunrisePreview by remember { mutableStateOf(false) }

    // Vibration Pattern
    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: true) }
    var vibrationPattern by remember { mutableStateOf(initialAlarm?.vibrationPattern ?: VibrationPattern.HEARTBEAT) }

    // Volume Ramp
    var gradualVolume by remember { mutableStateOf(initialAlarm?.gradualVolume ?: true) }
    var gradualDurationSeconds by remember { mutableIntStateOf(initialAlarm?.gradualDurationSeconds ?: 60) }
    var startVolume by remember { mutableStateOf(initialAlarm?.startVolume ?: 0.20f) }

    // Custom Snooze (Time Away)
    var autoSnoozeIntervalMinutes by remember { mutableIntStateOf(initialAlarm?.autoSnoozeIntervalMinutes ?: 5) }
    var customSnoozeInput by remember { mutableStateOf(initialAlarm?.autoSnoozeIntervalMinutes?.toString() ?: "5") }

    // Wake-Up Screen Visual Theme
    var wakeUpTheme by remember { mutableStateOf(initialAlarm?.wakeUpTheme ?: WakeUpTheme.SOLAR_AMBER) }

    // Challenges
    var challengeType by remember { mutableStateOf(initialAlarm?.challengeType ?: ChallengeType.NONE) }
    var challengeDifficulty by remember { mutableStateOf(initialAlarm?.challengeDifficulty ?: ChallengeDifficulty.MEDIUM) }
    var problemCount by remember { mutableIntStateOf(initialAlarm?.mathProblemCount ?: 3) }

    var isPreviewPlaying by remember { mutableStateOf(false) }
    var showVoiceRecorderDialog by remember { mutableStateOf(false) }

    // Audio file picker launcher
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val saved = CustomToneManager.saveCustomToneFromUri(context, uri)
            if (saved != null) {
                customTones = CustomToneManager.getSavedCustomTones(context)
                soundTitle = saved.title
                soundUri = saved.uriString
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            SoundManager.stopPreview()
            VibrationHelper.stopVibration(context)
        }
    }

    // Sunrise Simulation Preview Dialog
    if (showSunrisePreview) {
        SunriseSimulationDialog(onDismiss = { showSunrisePreview = false })
    }

    // In-App Voice & Sound Recording Dialog
    if (showVoiceRecorderDialog) {
        VoiceRecorderDialog(
            onDismiss = { showVoiceRecorderDialog = false },
            onToneSaved = { newTone ->
                customTones = CustomToneManager.getSavedCustomTones(context)
                soundTitle = newTone.title
                soundUri = newTone.uriString
                showVoiceRecorderDialog = false
            }
        )
    }

    Scaffold(
        containerColor = DeepBlack,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (initialAlarm == null) "New Alarm" else "Edit Alarm",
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepBlack),
                actions = {
                    if (initialAlarm != null) {
                        IconButton(
                            onClick = {
                                viewModel.deleteAlarm(initialAlarm)
                                onNavigateBack()
                            },
                            modifier = Modifier.testTag("delete_alarm_top_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Alarm",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // TIME PICKER CARD (Supports 12h and 24h formats: 12, 13, 14, 15... 23, 24)
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Charcoal),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(CharcoalBorder)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val displayHour = if (use24Hour) hour else (if (hour % 12 == 0) 12 else hour % 12)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        // Hour Box
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CharcoalLight,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = String.format("%02d", displayHour),
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Column(modifier = Modifier.padding(start = 6.dp)) {
                                    IconButton(
                                        onClick = {
                                            if (use24Hour) {
                                                hour = (hour + 1) % 24
                                            } else {
                                                val newDisplay = if (displayHour == 12) 1 else displayHour + 1
                                                hour = if (isAm) (if (newDisplay == 12) 0 else newDisplay) else (if (newDisplay == 12) 12 else newDisplay + 12)
                                            }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Text("▲", color = AmberPrimary, fontSize = 12.sp)
                                    }
                                    IconButton(
                                        onClick = {
                                            if (use24Hour) {
                                                hour = if (hour - 1 < 0) 23 else hour - 1
                                            } else {
                                                val newDisplay = if (displayHour == 1) 12 else displayHour - 1
                                                hour = if (isAm) (if (newDisplay == 12) 0 else newDisplay) else (if (newDisplay == 12) 12 else newDisplay + 12)
                                            }
                                        },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Text("▼", color = AmberPrimary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        Text(
                            text = ":",
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                            color = AmberPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )

                        // Minute Box
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CharcoalLight,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = String.format("%02d", minute),
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Column(modifier = Modifier.padding(start = 6.dp)) {
                                    IconButton(
                                        onClick = { minute = (minute + 5) % 60 },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Text("▲", color = AmberPrimary, fontSize = 12.sp)
                                    }
                                    IconButton(
                                        onClick = { minute = if (minute - 5 < 0) 55 else minute - 5 },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Text("▼", color = AmberPrimary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        // AM/PM Selector (only when 12-hour format is active)
                        if (!use24Hour) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isAm) AmberPrimary else CharcoalLight,
                                    modifier = Modifier.clickable {
                                        if (!isAm) {
                                            isAm = true
                                            if (hour >= 12) hour -= 12
                                        }
                                    }
                                ) {
                                    Text(
                                        text = "AM",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAm) DeepBlack else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (!isAm) AmberPrimary else CharcoalLight,
                                    modifier = Modifier.clickable {
                                        if (isAm) {
                                            isAm = false
                                            if (hour < 12) hour += 12
                                        }
                                    }
                                ) {
                                    Text(
                                        text = "PM",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isAm) DeepBlack else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (use24Hour) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "24-Hour Military Format (00:00 - 23:59)",
                            fontSize = 11.sp,
                            color = AmberPrimary
                        )
                    }
                }
            }

            // Alarm Label
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Alarm Label") },
                placeholder = { Text("e.g. Wake Up, Stand Up, Gym") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_label_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberPrimary,
                    unfocusedBorderColor = CharcoalBorder,
                    focusedLabelColor = AmberPrimary,
                    unfocusedLabelColor = TextSecondary,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            // Repeat Days
            Column {
                Text(
                    text = "Repeat Days",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DAYS_LIST.forEach { (dayInt, dayName) ->
                        val isSelected = selectedDays.contains(dayInt)
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) AmberPrimary else CharcoalLight,
                            border = if (!isSelected) androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder) else null,
                            modifier = Modifier
                                .size(40.dp)
                                .clickable {
                                    selectedDays = if (isSelected) {
                                        selectedDays.filter { it != dayInt }
                                    } else {
                                        selectedDays + dayInt
                                    }
                                },
                            contentColor = if (isSelected) DeepBlack else TextPrimary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = dayName.take(1),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            Divider(color = CharcoalBorder.copy(alpha = 0.5f))

            // 🌅 GENTLE SUNRISE AWAKENING SECTION
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (sunriseEnabled) Color(0x22FF9800) else Charcoal
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (sunriseEnabled) Color(0xFFFF9800) else CharcoalBorder
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.WbSunny,
                                contentDescription = null,
                                tint = Color(0xFFFFB74D),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Gentle Sunrise Awakening",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Gradually illuminates screen with warm dawn radiance",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = sunriseEnabled,
                            onCheckedChange = { sunriseEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DeepBlack,
                                checkedTrackColor = Color(0xFFFF9800)
                            )
                        )
                    }

                    if (sunriseEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Sunrise Light Duration (Before Audio Rings):",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 15, 20, 30).forEach { mins ->
                                val isSelected = sunriseDurationMinutes == mins
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { sunriseDurationMinutes = mins },
                                    label = { Text("${mins}m") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFFF9800),
                                        selectedLabelColor = DeepBlack,
                                        containerColor = CharcoalLight,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { showSunrisePreview = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFFFB74D))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Preview Sunrise Ambient Light", color = Color(0xFFFFB74D), fontSize = 12.sp)
                        }
                    }
                }
            }

            Divider(color = CharcoalBorder.copy(alpha = 0.5f))

            // 📳 WAKE-UP VIBRATION SECTION
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Charcoal),
                border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = null,
                                tint = AmberPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Wake-Up Vibration",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Custom tactile vibration pattern",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = vibrate,
                            onCheckedChange = { vibrate = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DeepBlack,
                                checkedTrackColor = AmberPrimary
                            )
                        )
                    }

                    if (vibrate) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Vibration Pattern:",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VibrationPattern.values().forEach { pattern ->
                                val isSelected = vibrationPattern == pattern
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        vibrationPattern = pattern
                                        VibrationHelper.vibratePattern(context, pattern)
                                    },
                                    label = { Text(pattern.displayName) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AmberPrimary,
                                        selectedLabelColor = DeepBlack,
                                        containerColor = CharcoalLight,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                VibrationHelper.vibratePattern(context, vibrationPattern)
                                scope.launch {
                                    delay(2000)
                                    VibrationHelper.stopVibration(context)
                                }
                            }
                        ) {
                            Icon(Icons.Default.Vibration, contentDescription = null, tint = AmberPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Test Vibration Pattern", color = AmberPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }

            Divider(color = CharcoalBorder.copy(alpha = 0.5f))

            // 🎵 WAKE-UP SOUND & CUSTOM RINGTONES (with Delete Ringtone)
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
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Wake-Up Sound & Music",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    TextButton(
                        onClick = {
                            if (isPreviewPlaying) {
                                SoundManager.stopPreview()
                                isPreviewPlaying = false
                            } else {
                                SoundManager.playPreview(context, scope, soundTitle, soundUri)
                                isPreviewPlaying = true
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = AmberPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPreviewPlaying) "Stop" else "Preview", color = AmberPrimary, fontSize = 12.sp)
                    }
                }

                // Custom Ringtones
                if (customTones.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Your Custom Ringtones",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        customTones.forEach { customTone ->
                            val isSelected = soundUri == customTone.uriString
                            Surface(
                                color = if (isSelected) AmberPrimary.copy(alpha = 0.2f) else Charcoal,
                                shape = RoundedCornerShape(10.dp),
                                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, AmberPrimary) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable {
                                                soundTitle = customTone.title
                                                soundUri = customTone.uriString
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
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = customTone.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) AmberPrimary else TextPrimary,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }

                                    // DELETE RINGTONE BUTTON
                                    IconButton(
                                        onClick = {
                                            CustomToneManager.removeCustomTone(context, customTone.uriString)
                                            customTones = CustomToneManager.getSavedCustomTones(context)
                                            if (soundUri == customTone.uriString) {
                                                soundTitle = "Cosmic Bell"
                                                soundUri = null
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Ringtone",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { audioPicker.launch("audio/*") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_import_custom_audio"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = AmberPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import .mp3", color = AmberPrimary, fontSize = 12.sp)
                    }

                    Button(
                        onClick = { showVoiceRecorderDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_record_custom_voice"),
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

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Built-in Melodies",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoundManager.BUILT_IN_SOUNDS.forEach { tone ->
                        val isSelected = soundTitle == tone && soundUri == null
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                soundTitle = tone
                                soundUri = null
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

            // 🌱 GRADUAL VOLUME RAMP (20, 10 Minutes in the Garden)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Charcoal),
                border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = null,
                                tint = Color(0xFF34D399),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Gradual Volume Ramp",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Gentle volume escalation for peaceful awakening",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Switch(
                            checked = gradualVolume,
                            onCheckedChange = { gradualVolume = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DeepBlack,
                                checkedTrackColor = Color(0xFF34D399)
                            )
                        )
                    }

                    if (gradualVolume) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Ramp Duration:",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                30 to "30s",
                                60 to "1 min",
                                300 to "5 min",
                                600 to "10 min in the garden",
                                1200 to "20 min in the garden"
                            ).forEach { (secs, text) ->
                                val isSelected = gradualDurationSeconds == secs
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { gradualDurationSeconds = secs },
                                    label = { Text(text) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF34D399),
                                        selectedLabelColor = DeepBlack,
                                        containerColor = CharcoalLight,
                                        labelColor = TextPrimary
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Divider(color = CharcoalBorder.copy(alpha = 0.5f))

            // 💤 CUSTOM SNOOZE / "TIME AWAY" (Fully flexible, no fixed presets)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Charcoal),
                border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bedtime,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Custom Snooze / Time Away",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Set any exact duration for snooze / time away (1 - 180 min)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Stepper Adjustment Row (Flexible custom minutes, no fixed presets)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(-10, -5, -1, 1, 5, 10).forEach { delta ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CharcoalLight,
                                border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
                                modifier = Modifier
                                    .clickable {
                                        val newMins = (autoSnoozeIntervalMinutes + delta).coerceIn(1, 180)
                                        autoSnoozeIntervalMinutes = newMins
                                        customSnoozeInput = newMins.toString()
                                    }
                            ) {
                                Text(
                                    text = if (delta > 0) "+$delta" else "$delta",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (delta > 0) CyanAccent else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Direct exact minutes input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customSnoozeInput,
                            onValueChange = { newVal ->
                                val filtered = newVal.filter { it.isDigit() }.take(3)
                                customSnoozeInput = filtered
                                val parsed = filtered.toIntOrNull()
                                if (parsed != null && parsed in 1..180) {
                                    autoSnoozeIntervalMinutes = parsed
                                }
                            },
                            label = { Text("Custom Snooze Minutes") },
                            placeholder = { Text("e.g. 7, 13, 24") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanAccent,
                                unfocusedBorderColor = CharcoalBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CyanAccent.copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "${autoSnoozeIntervalMinutes}m away",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Divider(color = CharcoalBorder.copy(alpha = 0.5f))

            // 🎨 WAKE-UP SCREEN VISUAL THEME CUSTOMIZATION
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Charcoal),
                border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = Color(wakeUpTheme.primaryColorHex),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Wake-Up Screen Visual Theme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Choose ambient colors and atmosphere for the ringing screen",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Theme Selection Cards
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        WakeUpTheme.values().forEach { themeOption ->
                            val isSelected = wakeUpTheme == themeOption
                            val themeColor = Color(themeOption.primaryColorHex)

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) CharcoalLight else Charcoal,
                                border = androidx.compose.foundation.BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) themeColor else CharcoalBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { wakeUpTheme = themeOption }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(themeColor)
                                            .border(2.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = themeOption.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) themeColor else TextPrimary
                                        )
                                        Text(
                                            text = themeOption.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                    if (isSelected) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = themeColor.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "ACTIVE",
                                                color = themeColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Divider(color = CharcoalBorder.copy(alpha = 0.5f))

            // Wake-Up Challenge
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
                        text = "Wake-Up Challenge",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            // Group Assignment
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = AmberPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Assign to Group",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedGroupId == null,
                        onClick = { selectedGroupId = null },
                        label = { Text("None (Single)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AmberPrimary,
                            selectedLabelColor = DeepBlack,
                            containerColor = CharcoalLight,
                            labelColor = TextPrimary
                        )
                    )

                    allGroups.forEach { group ->
                        val isSelected = selectedGroupId == group.id
                        val groupColor = try {
                            Color(android.graphics.Color.parseColor(group.colorHex))
                        } catch (_: Exception) {
                            AmberPrimary
                        }

                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedGroupId = group.id
                                group.defaultSoundTitle?.let { soundTitle = it }
                                group.defaultSoundUri?.let { soundUri = it }
                                if (group.groupChallengeType != ChallengeType.NONE) {
                                    challengeType = group.groupChallengeType
                                    challengeDifficulty = group.groupChallengeDifficulty
                                }
                            },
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
                                selectedLabelColor = DeepBlack,
                                containerColor = CharcoalLight,
                                labelColor = TextPrimary
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Save Alarm Button
            Button(
                onClick = {
                    SoundManager.stopPreview()
                    val alarmToSave = (initialAlarm ?: Alarm()).copy(
                        name = label.trim().ifEmpty { "Alarm" },
                        hour = hour,
                        minute = minute,
                        isEnabled = true,
                        daysOfWeek = selectedDays,
                        groupId = selectedGroupId,
                        soundTitle = soundTitle,
                        soundUri = soundUri,
                        alarmMode = when {
                            sunriseEnabled -> AlarmMode.SUNRISE
                            challengeType != ChallengeType.NONE -> AlarmMode.CHALLENGE_DISMISSAL
                            else -> AlarmMode.NORMAL
                        },
                        challengeType = challengeType,
                        challengeDifficulty = challengeDifficulty,
                        mathProblemCount = problemCount,
                        gradualVolume = gradualVolume,
                        gradualDurationSeconds = gradualDurationSeconds,
                        startVolume = startVolume,
                        vibrate = vibrate,
                        vibrationPattern = vibrationPattern,
                        autoSnoozeIntervalMinutes = autoSnoozeIntervalMinutes,
                        sunriseEnabled = sunriseEnabled,
                        sunriseDurationMinutes = sunriseDurationMinutes,
                        wakeUpTheme = wakeUpTheme
                    )
                    viewModel.saveAlarm(alarmToSave)
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_alarm_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberPrimary,
                    contentColor = DeepBlack
                )
            ) {
                Text(
                    text = if (initialAlarm == null) "Create Alarm" else "Save Changes",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            // Direct Delete Alarm Button
            if (initialAlarm != null) {
                OutlinedButton(
                    onClick = {
                        viewModel.deleteAlarm(initialAlarm)
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_alarm_bottom_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Alarm", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun SunriseSimulationDialog(onDismiss: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition()
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1A0A00),
                            Color(0xFF6B2D00),
                            Color(0xFFFF6D00),
                            Color(0xFFFFB74D),
                            Color(0xFFFFF9C4)
                        ),
                        startY = 0f,
                        endY = 1600f * pulse
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size((120 + 40 * pulse).dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFD54F), Color(0xFFFF9800), Color.Transparent)
                            )
                        )
                )
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = "🌅 Gentle Sunrise Light",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Natural dawn radiance illuminates the room before audio alarm triggers",
                    fontSize = 14.sp,
                    color = Color(0xFFFFE0B2),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(48.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeepBlack.copy(alpha = 0.8f),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Close Preview", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
