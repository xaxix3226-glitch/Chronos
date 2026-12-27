package com.example.ui.screens

import android.content.Context
import kotlin.math.abs
import com.example.data.model.AlarmGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.alarm.SoundManager
import com.example.alarm.VibrationHelper
import com.example.data.model.Alarm
import com.example.data.model.AlarmMode
import com.example.data.model.ChallengeDifficulty
import com.example.data.model.ChallengeType
import com.example.data.model.VibrationPattern
import com.example.data.model.WakeUpTheme
import com.example.ui.ChronosViewModel
import com.example.ui.components.SoundPickerRow
import com.example.ui.components.VibrationChooserSheet
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

private val DAYS_LIST = listOf(
    Calendar.SUNDAY to "S",
    Calendar.MONDAY to "M",
    Calendar.TUESDAY to "T",
    Calendar.WEDNESDAY to "W",
    Calendar.THURSDAY to "T",
    Calendar.FRIDAY to "F",
    Calendar.SATURDAY to "S"
)

private val ALARM_MODE_OPTIONS = listOf(
    AlarmMode.NORMAL to "Normal",
    AlarmMode.CHALLENGE_DISMISSAL to "Challenge to Dismiss",
    AlarmMode.CHALLENGE_SNOOZE to "Challenge to Snooze",
    AlarmMode.GUARANTEED to "Guaranteed Wake-Up",
    AlarmMode.SUNRISE to "Sunrise"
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

    var label by remember {
        val raw = initialAlarm?.name ?: ""
        mutableStateOf(if (raw == "Alarm") "" else raw)
    }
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

    var soundTitle by remember { mutableStateOf(initialAlarm?.soundTitle ?: "Cosmic Bell") }
    var soundUri by remember { mutableStateOf(initialAlarm?.soundUri) }

    var sunriseEnabled by remember { mutableStateOf(initialAlarm?.sunriseEnabled ?: false) }
    var sunriseDurationMinutes by remember { mutableIntStateOf(initialAlarm?.sunriseDurationMinutes ?: 10) }
    var showSunrisePreview by remember { mutableStateOf(false) }

    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: true) }
    var vibrationPattern by remember { mutableStateOf(initialAlarm?.vibrationPattern ?: VibrationPattern.HEARTBEAT) }

    var gradualVolume by remember { mutableStateOf(initialAlarm?.gradualVolume ?: true) }
    var gradualDurationSeconds by remember { mutableIntStateOf(initialAlarm?.gradualDurationSeconds ?: 60) }
    var startVolume by remember { mutableStateOf(initialAlarm?.startVolume ?: 0.20f) }

    val prefs = remember { context.getSharedPreferences("chronos_user_prefs", Context.MODE_PRIVATE) }
    val defaultSnoozeMinutes = remember { prefs.getInt("key_default_snooze_minutes", 5).coerceAtLeast(1) }
    var autoSnoozeIntervalMinutes by remember {
        mutableIntStateOf(initialAlarm?.autoSnoozeIntervalMinutes ?: defaultSnoozeMinutes)
    }
    var customSnoozeInput by remember {
        mutableStateOf((initialAlarm?.autoSnoozeIntervalMinutes ?: defaultSnoozeMinutes).toString())
    }

    val wakeUpTheme = remember { initialAlarm?.wakeUpTheme ?: WakeUpTheme.INDIGO_DAWN }
    var alarmMode by remember { mutableStateOf(initialAlarm?.alarmMode ?: AlarmMode.NORMAL) }
    var challengeType by remember { mutableStateOf(initialAlarm?.challengeType ?: ChallengeType.NONE) }
    var challengeDifficulty by remember { mutableStateOf(initialAlarm?.challengeDifficulty ?: ChallengeDifficulty.MEDIUM) }
    val problemCount = remember { initialAlarm?.mathProblemCount ?: 3 }
    var ringDurationMinutes by remember { mutableIntStateOf(initialAlarm?.ringDurationMinutes ?: 3) }
    var missedRepeatMinutes by remember { mutableIntStateOf(initialAlarm?.missedRepeatMinutes ?: 10) }
    var allowSnooze by remember {
        // Guaranteed alarms are stored with snooze off, so don't carry that into other modes
        mutableStateOf(
            initialAlarm == null || initialAlarm.alarmMode == AlarmMode.GUARANTEED ||
                initialAlarm.autoSnoozeEnabled
        )
    }
    var challengeToStop by remember { mutableStateOf(initialAlarm?.requireChallengeToStop ?: false) }
    var showVibrationSheet by remember { mutableStateOf(false) }

    // Nothing expanded at first
    var expandedRow by remember { mutableStateOf<String?>(null) }

    fun toggleRow(key: String) {
        expandedRow = if (expandedRow == key) null else key
    }

    fun applyGroup(group: AlarmGroup) {
        selectedGroupId = group.id
        group.defaultSoundTitle?.let {
            soundTitle = it
            soundUri = group.defaultSoundUri
        }
        if (group.groupChallengeType != ChallengeType.NONE) {
            challengeType = group.groupChallengeType
            challengeDifficulty = group.groupChallengeDifficulty
            if (alarmMode == AlarmMode.NORMAL) {
                alarmMode = AlarmMode.CHALLENGE_DISMISSAL
            }
        }
    }

    // A new alarm started from a group takes that group's sound and challenge
    var groupDefaultsApplied by remember { mutableStateOf(initialAlarm != null || defaultGroupId == null) }
    LaunchedEffect(allGroups) {
        if (!groupDefaultsApplied) {
            allGroups.firstOrNull { it.id == defaultGroupId }?.let {
                applyGroup(it)
                groupDefaultsApplied = true
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            SoundManager.stopPreview()
            VibrationHelper.stopVibration(context)
        }
    }

    if (showSunrisePreview) {
        SunriseSimulationDialog(onDismiss = { showSunrisePreview = false })
    }

    if (showVibrationSheet) {
        VibrationChooserSheet(
            selectedPattern = vibrationPattern,
            onPatternSelected = { pattern ->
                vibrationPattern = pattern
                vibrate = true
            },
            onDismiss = { showVibrationSheet = false }
        )
    }

    val selectedGroup = allGroups.firstOrNull { it.id == selectedGroupId }
    val modeDisplayName = ALARM_MODE_OPTIONS.firstOrNull { it.first == alarmMode }?.second ?: "Normal"
    val challengeValueText = if (challengeType == ChallengeType.NONE) {
        "Off"
    } else {
        challengeType.displayName
    }
    val snoozeOff = alarmMode == AlarmMode.GUARANTEED ||
        (alarmMode == AlarmMode.CHALLENGE_DISMISSAL && !allowSnooze)
    val snoozeValueText = if (snoozeOff) {
        "Off"
    } else {
        "$autoSnoozeIntervalMinutes min"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (initialAlarm == null) "New alarm" else "Edit alarm",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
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
                                contentDescription = "Delete alarm",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            SoundManager.stopPreview()
                            val isGuaranteedMode = alarmMode == AlarmMode.GUARANTEED
                            val alarmToSave = (initialAlarm ?: Alarm()).copy(
                                name = label.trim().ifEmpty { "Alarm" },
                                hour = hour,
                                minute = minute,
                                isEnabled = true,
                                daysOfWeek = selectedDays,
                                groupId = selectedGroupId,
                                soundTitle = soundTitle,
                                soundUri = soundUri,
                                alarmMode = alarmMode,
                                challengeType = when (alarmMode) {
                                    AlarmMode.NORMAL -> ChallengeType.NONE
                                    AlarmMode.SUNRISE -> challengeType
                                    else -> if (challengeType == ChallengeType.NONE) ChallengeType.MATH else challengeType
                                },
                                challengeDifficulty = challengeDifficulty,
                                mathProblemCount = problemCount,
                                gradualVolume = if (isGuaranteedMode) false else gradualVolume,
                                gradualDurationSeconds = gradualDurationSeconds,
                                startVolume = if (isGuaranteedMode) 1.0f else startVolume,
                                maxVolume = 1.0f,
                                overrideSilentAndDnd = if (isGuaranteedMode) true else (initialAlarm?.overrideSilentAndDnd ?: true),
                                vibrate = vibrate,
                                vibrationPattern = vibrationPattern,
                                autoSnoozeEnabled = !snoozeOff,
                                requireChallengeToStop = alarmMode == AlarmMode.CHALLENGE_SNOOZE && challengeToStop,
                                autoSnoozeIntervalMinutes = autoSnoozeIntervalMinutes,
                                sunriseEnabled = if (alarmMode == AlarmMode.SUNRISE) true else sunriseEnabled,
                                sunriseDurationMinutes = sunriseDurationMinutes,
                                wakeUpTheme = wakeUpTheme,
                                ringDurationMinutes = ringDurationMinutes,
                                missedRepeatMinutes = missedRepeatMinutes
                            )
                            viewModel.saveAlarm(alarmToSave)
                            onNavigateBack()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_alarm_button"),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "Save alarm",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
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

            // Top: Time Picker Only (matching PDF page 3)
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val displayHour = if (use24Hour) hour else (if (hour % 12 == 0) 12 else hour % 12)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    TimeDigitTile(
                        value = String.format("%02d", displayHour),
                        label = "Hour",
                        onStep = { direction ->
                            if (use24Hour) {
                                hour = Math.floorMod(hour + direction, 24)
                            } else {
                                // Read the current values, not the ones from the last redraw
                                val next = Math.floorMod(hour % 12 + direction, 12)
                                hour = if (isAm) next else next + 12
                            }
                        }
                    )

                    Text(
                        text = ":",
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )

                    TimeDigitTile(
                        value = String.format("%02d", minute),
                        label = "Minute",
                        onStep = { direction -> minute = Math.floorMod(minute + direction, 60) },
                        onVerticalStep = { direction ->
                            // Land on the next multiple of 5
                            val next = if (direction > 0) (minute / 5 + 1) * 5 else ((minute + 4) / 5 - 1) * 5
                            minute = Math.floorMod(next, 60)
                        }
                    )

                    if (!use24Hour) {
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isAm) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (!isAm) {
                                            isAm = true
                                            if (hour >= 12) hour -= 12
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "AM",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (isAm) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (!isAm) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .width(64.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (isAm) {
                                            isAm = false
                                            if (hour < 12) hour += 12
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "PM",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (!isAm) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Repeat
            FlatExpandableRow(
                title = "Repeat",
                value = formatRepeatSummary(selectedDays),
                expanded = expandedRow == "repeat",
                onToggle = { toggleRow("repeat") },
                testTag = "row_repeat"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DAYS_LIST.forEach { (dayInt, dayLetter) ->
                        val isSelected = selectedDays.contains(dayInt)
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .clickable {
                                    selectedDays = if (isSelected) {
                                        selectedDays.filter { it != dayInt }
                                    } else {
                                        selectedDays + dayInt
                                    }
                                },
                            contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = dayLetter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 2. Label
            FlatExpandableRow(
                title = "Label",
                value = label.ifBlank { "None" },
                expanded = expandedRow == "label",
                onToggle = { toggleRow("label") },
                testTag = "row_label"
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    placeholder = { Text("Label") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alarm_label_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    )
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 3. Sound
            SoundPickerRow(
                selectedTitle = soundTitle,
                selectedUri = soundUri,
                onSoundSelected = { title, uri ->
                    soundTitle = title
                    soundUri = uri
                },
                flatStyle = true
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 4. Group
            FlatExpandableRow(
                title = "Group",
                value = selectedGroup?.name ?: "None",
                expanded = expandedRow == "group",
                onToggle = { toggleRow("group") },
                testTag = "row_group"
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedGroupId == null,
                        onClick = { selectedGroupId = null },
                        label = { Text("None") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    allGroups.forEach { group ->
                        val isSelected = selectedGroupId == group.id
                        val groupColor = try {
                            Color(android.graphics.Color.parseColor(group.colorHex))
                        } catch (_: Exception) {
                            MaterialTheme.colorScheme.primary
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = { applyGroup(group) },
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
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 5. Challenge (segmented bar matching PDF page 3)
            FlatExpandableRow(
                title = "Challenge",
                value = challengeValueText,
                expanded = expandedRow == "challenge",
                onToggle = { toggleRow("challenge") },
                testTag = "row_challenge"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp)
                        ) {
                            ChallengeType.values().filter {
                                // Guaranteed Wake-Up always needs a challenge, so no Off there
                                it != ChallengeType.NONE || alarmMode != AlarmMode.GUARANTEED
                            }.forEach { type ->
                                val isSelected = challengeType == type
                                Surface(
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.Transparent
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable {
                                            challengeType = type
                                            if (type == ChallengeType.NONE) {
                                                if (alarmMode == AlarmMode.CHALLENGE_DISMISSAL || alarmMode == AlarmMode.CHALLENGE_SNOOZE) {
                                                    alarmMode = AlarmMode.NORMAL
                                                }
                                            } else {
                                                if (alarmMode == AlarmMode.NORMAL) {
                                                    alarmMode = AlarmMode.CHALLENGE_DISMISSAL
                                                }
                                            }
                                        }
                                        .testTag("challenge_type_chip_${type.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (type == ChallengeType.NONE) "Off" else type.displayName,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Show difficulty only after a challenge is chosen
                    AnimatedVisibility(visible = challengeType != ChallengeType.NONE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Difficulty",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(4.dp)
                                ) {
                                    ChallengeDifficulty.values().forEach { diff ->
                                        val isSelected = challengeDifficulty == diff
                                        Surface(
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                Color.Transparent
                                            },
                                            shape = RoundedCornerShape(20.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 38.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable { challengeDifficulty = diff }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = diff.displayName,
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.onPrimary
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 6. Mode (Sunrise options shown only when Sunrise is chosen)
            FlatExpandableRow(
                title = "Mode",
                value = modeDisplayName,
                expanded = expandedRow == "mode",
                onToggle = { toggleRow("mode") },
                testTag = "row_mode"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ALARM_MODE_OPTIONS.forEach { (mode, labelText) ->
                            val isSelected = alarmMode == mode
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    alarmMode = mode
                                    sunriseEnabled = mode == AlarmMode.SUNRISE
                                    when (mode) {
                                        AlarmMode.CHALLENGE_DISMISSAL,
                                        AlarmMode.CHALLENGE_SNOOZE -> {
                                            if (challengeType == ChallengeType.NONE) {
                                                challengeType = ChallengeType.MATH
                                            }
                                        }
                                        AlarmMode.SUNRISE -> Unit
                                        AlarmMode.GUARANTEED -> {
                                            if (challengeType == ChallengeType.NONE) {
                                                challengeType = ChallengeType.MATH
                                            }
                                            gradualVolume = false
                                            startVolume = 1.0f
                                        }
                                        AlarmMode.NORMAL -> challengeType = ChallengeType.NONE
                                    }
                                },
                                label = { Text(labelText) },
                                modifier = Modifier.testTag("alarm_mode_chip_${mode.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    Text(
                        text = when (alarmMode) {
                            AlarmMode.NORMAL -> "Swipe to stop. Snooze allowed."
                            AlarmMode.CHALLENGE_DISMISSAL -> if (allowSnooze) {
                                "Solve the challenge to stop. Snooze is free."
                            } else {
                                "Solve the challenge to stop. No snooze."
                            }
                            AlarmMode.CHALLENGE_SNOOZE -> if (challengeToStop) {
                                "Solve the challenge to snooze or stop."
                            } else {
                                "Solve the challenge to snooze. Stopping is free."
                            }
                            AlarmMode.GUARANTEED -> "Solve the challenge to stop. No snooze, full volume."
                            AlarmMode.SUNRISE -> "Screen brightens first, then the alarm rings at your set time."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    AnimatedVisibility(visible = alarmMode == AlarmMode.CHALLENGE_DISMISSAL) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Allow snooze",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = allowSnooze,
                                onCheckedChange = { allowSnooze = it },
                                modifier = Modifier.testTag("allow_snooze_switch")
                            )
                        }
                    }

                    AnimatedVisibility(visible = alarmMode == AlarmMode.CHALLENGE_SNOOZE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Challenge to stop too",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = challengeToStop,
                                onCheckedChange = { challengeToStop = it },
                                modifier = Modifier.testTag("challenge_to_stop_switch")
                            )
                        }
                    }

                    AnimatedVisibility(visible = alarmMode == AlarmMode.SUNRISE) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(5, 10, 15, 20, 30).forEach { mins ->
                                    FilterChip(
                                        selected = sunriseDurationMinutes == mins,
                                        onClick = { sunriseDurationMinutes = mins },
                                        label = { Text("${mins}m") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showSunrisePreview = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Preview")
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 7. Snooze
            FlatExpandableRow(
                title = "Snooze",
                value = snoozeValueText,
                expanded = expandedRow == "snooze" && !snoozeOff,
                onToggle = {
                    if (!snoozeOff) toggleRow("snooze")
                },
                testTag = "row_snooze"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(-10, -5, -1, 1, 5, 10).forEach { delta ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clickable {
                                        val newMins = (autoSnoozeIntervalMinutes + delta).coerceIn(1, 180)
                                        autoSnoozeIntervalMinutes = newMins
                                        customSnoozeInput = newMins.toString()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (delta > 0) "+$delta" else "$delta",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (delta > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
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
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 8. Ring for (1, 2, 3, 5, 10, 15 min)
            FlatExpandableRow(
                title = "Ring for",
                value = "$ringDurationMinutes min",
                expanded = expandedRow == "ring_for",
                onToggle = { toggleRow("ring_for") },
                testTag = "row_ring_for"
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1, 2, 3, 5, 10, 15).forEach { mins ->
                        FilterChip(
                            selected = ringDurationMinutes == mins,
                            onClick = {
                                ringDurationMinutes = mins
                                expandedRow = null
                            },
                            label = { Text("$mins min") },
                            modifier = Modifier.testTag("ring_for_chip_$mins"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 9. If missed (Don't repeat, 10, 15, 20, 25, 30 min)
            FlatExpandableRow(
                title = "If missed",
                value = if (missedRepeatMinutes == 0) "Don't repeat" else "$missedRepeatMinutes min",
                expanded = expandedRow == "if_missed",
                onToggle = { toggleRow("if_missed") },
                testTag = "row_if_missed"
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 10, 15, 20, 25, 30).forEach { mins ->
                        FilterChip(
                            selected = missedRepeatMinutes == mins,
                            onClick = {
                                missedRepeatMinutes = mins
                                expandedRow = null
                            },
                            label = { Text(if (mins == 0) "Don't repeat" else "$mins min") },
                            modifier = Modifier.testTag("if_missed_chip_$mins"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            // 10. Vibration (tapping name opens VibrationChooserSheet; inline Switch stays on right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 4.dp, vertical = 10.dp)
                    .testTag("row_vibration"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Vibration",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { showVibrationSheet = true }
                        .padding(vertical = 12.dp)
                        .testTag("vibration_name_button")
                )
                Switch(
                    checked = vibrate,
                    onCheckedChange = { vibrate = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TimeDigitTile(
    value: String,
    label: String,
    onStep: (Int) -> Unit,
    onVerticalStep: (Int) -> Unit = onStep
) {
    val haptics = LocalHapticFeedback.current
    val currentOnStep by rememberUpdatedState(onStep)
    val currentOnVerticalStep by rememberUpdatedState(onVerticalStep)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .size(width = 96.dp, height = 120.dp)
            .pointerInput(Unit) {
                val stepPx = 24.dp.toPx()
                var horizontal: Boolean? = null
                var travelled = 0f
                detectDragGestures(
                    onDragStart = {
                        horizontal = null
                        travelled = 0f
                    }
                ) { change, amount ->
                    change.consume()
                    // Lock to one direction for the whole swipe
                    val isHorizontal = horizontal ?: (abs(amount.x) > abs(amount.y))
                    horizontal = isHorizontal
                    // Right and up both increase
                    travelled += if (isHorizontal) amount.x else -amount.y
                    while (abs(travelled) >= stepPx) {
                        val direction = if (travelled > 0) 1 else -1
                        travelled -= direction * stepPx
                        if (isHorizontal) currentOnStep(direction) else currentOnVerticalStep(direction)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            }
            .semantics {
                contentDescription = "$label $value"
                customActions = listOf(
                    CustomAccessibilityAction("Increase $label") { currentOnStep(1); true },
                    CustomAccessibilityAction("Decrease $label") { currentOnStep(-1); true }
                )
            }
            .testTag("time_tile_${label.lowercase()}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun FlatExpandableRow(
    title: String,
    value: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(onClick = onToggle)
                .padding(horizontal = 4.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 12.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ChevronRight,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = expanded) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 4.dp, bottom = 16.dp)
            ) {
                content()
            }
        }
    }
}

private fun formatRepeatSummary(days: List<Int>): String {
    if (days.isEmpty()) return "Once"
    if (days.size == 7) return "Every day"
    val weekdays = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
    val weekends = listOf(Calendar.SATURDAY, Calendar.SUNDAY)
    if (days.size == 5 && days.containsAll(weekdays)) return "Mon - Fri"
    if (days.size == 2 && days.containsAll(weekends)) return "Sat - Sun"

    val dayNames = mapOf(
        Calendar.SUNDAY to "Sun",
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat"
    )
    return days.sorted().mapNotNull { dayNames[it] }.joinToString(", ")
}

@Composable
fun SunriseSimulationDialog(onDismiss: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "sunrise")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sunrise_pulse"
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
                    text = "Sunrise Preview",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(48.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0F1224).copy(alpha = 0.8f),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
