package com.example.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOn
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Alarm
import com.example.data.model.AlarmMode
import com.example.data.model.ChallengeDifficulty
import com.example.data.model.ChallengeType
import com.example.data.model.WakeUpTheme
import com.example.ui.components.SwipeWakeSlider
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.AmberMuted
import com.example.ui.theme.AmberPrimary
import com.example.ui.theme.Charcoal
import com.example.ui.theme.CharcoalBorder
import com.example.ui.theme.CharcoalLight
import com.example.ui.theme.ChronosTheme
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TextDisabled
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

class AlarmRingingActivity : ComponentActivity() {
    private fun setScreenBrightness(brightness: Float) {
        try {
            val lp = window.attributes
            lp.screenBrightness = brightness.coerceIn(0.01f, 1.0f)
            window.attributes = lp
        } catch (_: Exception) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Wake screen and show over keyguard
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        setContent {
            ChronosTheme {
                val alarm = AlarmService.currentRingingAlarm ?: Alarm(
                    id = 1L,
                    name = "Alarm",
                    hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                    minute = Calendar.getInstance().get(Calendar.MINUTE)
                )

                AlarmRingingScreen(
                    alarm = alarm,
                    onBrightnessChange = { brightness ->
                        setScreenBrightness(brightness)
                    },
                    onSnooze = {
                        val snoozeIntent = Intent(this, AlarmReceiver::class.java).apply {
                            action = AlarmScheduler.ACTION_SNOOZE_ALARM
                            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
                            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, alarm.autoSnoozeIntervalMinutes)
                        }
                        sendBroadcast(snoozeIntent)
                        finish()
                    },
                    onCustomSnooze = { customMinutes ->
                        val snoozeIntent = Intent(this, AlarmReceiver::class.java).apply {
                            action = AlarmScheduler.ACTION_SNOOZE_ALARM
                            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
                            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, customMinutes)
                        }
                        sendBroadcast(snoozeIntent)
                        finish()
                    },
                    onDismiss = {
                        val dismissIntent = Intent(this, AlarmReceiver::class.java).apply {
                            action = AlarmScheduler.ACTION_DISMISS_ALARM
                            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
                        }
                        sendBroadcast(dismissIntent)
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun AlarmRingingScreen(
    alarm: Alarm,
    onBrightnessChange: (Float) -> Unit = {},
    onSnooze: () -> Unit,
    onCustomSnooze: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    var isChallengeActive by remember { mutableStateOf(false) }
    var challengeCompleted by remember { mutableStateOf(false) }
    var showCustomSnoozeDialog by remember { mutableStateOf(false) }

    val volumePct by VolumeManagementService.volumePercentage.collectAsState()
    val volumeStatus by VolumeManagementService.statusText.collectAsState()
    val isSurge by VolumeManagementService.isSurgePhase.collectAsState()

    val requiresChallengeForDismiss = (alarm.alarmMode == AlarmMode.CHALLENGE_DISMISSAL || alarm.alarmMode == AlarmMode.CHALLENGE_SNOOZE) &&
            alarm.challengeType != ChallengeType.NONE && !challengeCompleted

    val canSnooze = alarm.alarmMode != AlarmMode.GUARANTEED
    val isSunrise = alarm.sunriseEnabled || alarm.alarmMode == AlarmMode.SUNRISE

    var sunriseBrightness by remember { mutableStateOf(if (isSunrise) 0.05f else 1.0f) }

    // Slowly increase screen brightness before/during alarm
    LaunchedEffect(isSunrise) {
        if (isSunrise) {
            val durationSecs = (alarm.sunriseDurationMinutes * 60).coerceIn(30, 1800)
            val startTime = System.currentTimeMillis()
            while (true) {
                val elapsedSecs = (System.currentTimeMillis() - startTime) / 1000f
                val progress = (elapsedSecs / durationSecs).coerceIn(0f, 1f)
                val newBrightness = 0.05f + (0.95f * progress)
                sunriseBrightness = newBrightness
                onBrightnessChange(newBrightness)
                if (progress >= 1f) break
                delay(1000)
            }
        } else {
            onBrightnessChange(1.0f)
        }
    }

    var currentTheme by remember { mutableStateOf(alarm.wakeUpTheme) }
    val themePrimary = Color(currentTheme.primaryColorHex)
    val themeSecondary = Color(currentTheme.secondaryColorHex)
    val themeGlow = Color(currentTheme.glowColorHex)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DeepBlack
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Dynamic Ambient Background based on WakeUpTheme & Sunrise
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isSunrise) {
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF331400),
                                    Color(0xFF6B2600),
                                    Color(0xFFFF6D00).copy(alpha = 0.35f),
                                    Color(0xFF0D0E12)
                                )
                            )
                        } else {
                            androidx.compose.ui.graphics.Brush.radialGradient(
                                colors = listOf(
                                    themeGlow.copy(alpha = 0.40f),
                                    Color(0xFF0B0D13),
                                    DeepBlack
                                )
                            )
                        }
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
            // Top Section: Theme customization switcher + Info
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // Customization Row: Live Theme Selector & Custom Snooze Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = themeGlow.copy(alpha = 0.25f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, themePrimary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable {
                                val all = WakeUpTheme.values()
                                val nextIdx = (all.indexOf(currentTheme) + 1) % all.size
                                currentTheme = all[nextIdx]
                            }
                            .testTag("theme_switcher_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, tint = themePrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(currentTheme.displayName, color = themePrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (canSnooze) {
                        OutlinedButton(
                            onClick = { showCustomSnoozeDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                            modifier = Modifier.testTag("btn_custom_snooze_top")
                        ) {
                            Text("Time Away ⏱️", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(if (isSurge) Color(0x33FFB300) else themeGlow.copy(alpha = 0.2f))
                        .border(2.dp, if (isSurge) AmberPrimary else themePrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = themePrimary,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = alarm.name.ifBlank { "Morning Alarm" },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = alarm.getFormattedTime(),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp, fontWeight = FontWeight.Light),
                    color = themePrimary
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Volume Progress Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSurge) Color(0x33FFB300) else Charcoal,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (isSurge) AmberPrimary else CharcoalBorder)
                ) {
                    Text(
                        text = "🔊 $volumeStatus",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isSurge) AmberGlow else TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Gentle Sunrise Screen Brightness Badge
                if (isSunrise) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0x33FF9800),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF9800))
                    ) {
                        Text(
                            text = "🌅 Sunrise Brightness: ${(sunriseBrightness * 100).toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFE082),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Middle Section: Interactive Challenge or Alarm Badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (requiresChallengeForDismiss && isChallengeActive) {
                    when (alarm.challengeType) {
                        ChallengeType.MATH -> {
                            MathChallengeView(
                                difficulty = alarm.challengeDifficulty,
                                totalProblems = alarm.mathProblemCount.coerceAtLeast(1),
                                onAllSolved = {
                                    challengeCompleted = true
                                    isChallengeActive = false
                                }
                            )
                        }
                        ChallengeType.MEMORY -> {
                            MemoryChallengeView(
                                difficulty = alarm.challengeDifficulty,
                                onSolved = {
                                    challengeCompleted = true
                                    isChallengeActive = false
                                }
                            )
                        }
                        ChallengeType.PATTERN -> {
                            PatternChallengeView(
                                difficulty = alarm.challengeDifficulty,
                                onSolved = {
                                    challengeCompleted = true
                                    isChallengeActive = false
                                }
                            )
                        }
                        ChallengeType.NONE -> {
                            isChallengeActive = false
                        }
                    }
                } else if (requiresChallengeForDismiss) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Charcoal),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = AmberPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${alarm.challengeType.displayName} Required",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Complete the cognitive challenge to silence this alarm and wake up your mind.",
                                fontSize = 12.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { isChallengeActive = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberPrimary, contentColor = DeepBlack),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("btn_start_ringing_challenge")
                            ) {
                                Text("Start Challenge to Dismiss", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Charcoal),
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (challengeCompleted) "✓ Challenge Solved!" else "Time to Rise",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (challengeCompleted) SuccessGreen else TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Ringing sound: ${alarm.soundTitle}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Bottom Action Area: Modern Swipe Wake Slider or Challenge Start
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (requiresChallengeForDismiss && !challengeCompleted) {
                    if (!isChallengeActive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canSnooze) {
                                OutlinedButton(
                                    onClick = onSnooze,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("btn_snooze_alarm"),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, CharcoalBorder)
                                ) {
                                    Icon(Icons.Default.Snooze, contentDescription = null, tint = TextPrimary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Snooze (${alarm.autoSnoozeIntervalMinutes}m)",
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp
                                    )
                                }
                            }

                            Button(
                                onClick = { isChallengeActive = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("btn_start_ringing_challenge"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = themePrimary,
                                    contentColor = DeepBlack
                                ),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Start Challenge to Dismiss", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    // Modern Bidirectional Swipe Wake Slider (Swipe Right: Dismiss, Swipe Left: Snooze)
                    SwipeWakeSlider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        canSnooze = canSnooze,
                        snoozeMinutes = alarm.autoSnoozeIntervalMinutes,
                        onSnooze = onSnooze,
                        onDismiss = onDismiss
                    )
                }
            }
        }

        // Custom Snooze Time Away Dialog (Flexible custom minutes, no presets)
        if (showCustomSnoozeDialog) {
            CustomSnoozeTimeAwayDialog(
                defaultMinutes = alarm.autoSnoozeIntervalMinutes,
                onDismiss = { showCustomSnoozeDialog = false },
                onConfirmSnooze = { customMinutes ->
                    showCustomSnoozeDialog = false
                    onCustomSnooze(customMinutes)
                }
            )
        }
    }
}
}

@Composable
fun CustomSnoozeTimeAwayDialog(
    defaultMinutes: Int,
    onDismiss: () -> Unit,
    onConfirmSnooze: (Int) -> Unit
) {
    var selectedMinutes by remember { mutableIntStateOf(defaultMinutes) }
    var textInput by remember { mutableStateOf(defaultMinutes.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Charcoal,
        title = {
            Text("Custom Snooze / Time Away", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Adjust or write exact minutes away before the alarm rings again:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                // Flexible Steppers (No fixed presets)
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
                                    val updated = (selectedMinutes + delta).coerceIn(1, 180)
                                    selectedMinutes = updated
                                    textInput = updated.toString()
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

                // Text field to write exact time
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { newVal ->
                        val digits = newVal.filter { it.isDigit() }.take(3)
                        textInput = digits
                        val parsed = digits.toIntOrNull()
                        if (parsed != null && parsed in 1..180) {
                            selectedMinutes = parsed
                        }
                    },
                    label = { Text("Exact Minutes Away") },
                    placeholder = { Text("e.g. 12, 25, 45") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = CharcoalBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSnooze(selectedMinutes.coerceAtLeast(1)) },
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = DeepBlack)
            ) {
                Text("Snooze for ${selectedMinutes}m", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

// ==========================================
// 1. MATH CHALLENGE VIEW
// ==========================================
@Composable
fun MathChallengeView(
    difficulty: ChallengeDifficulty,
    totalProblems: Int = 3,
    onAllSolved: () -> Unit
) {
    var currentProblemIndex by remember { mutableIntStateOf(1) }
    var num1 by remember { mutableIntStateOf(0) }
    var num2 by remember { mutableIntStateOf(0) }
    var operator by remember { mutableStateOf("+") }
    var userInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    fun generateProblem() {
        userInput = ""
        showError = false
        val range = when (difficulty) {
            ChallengeDifficulty.EASY -> 5..20
            ChallengeDifficulty.MEDIUM -> 15..50
            ChallengeDifficulty.HARD -> 25..120
        }
        num1 = Random.nextInt(range.first, range.last)
        num2 = Random.nextInt(range.first, range.last)
        operator = if (difficulty == ChallengeDifficulty.EASY) "+" else listOf("+", "-", "×").random()
        if (operator == "-" && num1 < num2) {
            val temp = num1
            num1 = num2
            num2 = temp
        }
        if (operator == "×") {
            num1 = Random.nextInt(3, 12)
            num2 = Random.nextInt(3, 12)
        }
    }

    LaunchedEffect(Unit) {
        generateProblem()
    }

    val correctAnswer = when (operator) {
        "+" -> num1 + num2
        "-" -> num1 - num2
        "×" -> num1 * num2
        else -> num1 + num2
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Charcoal),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Math Series ($currentProblemIndex of $totalProblems)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = AmberPrimary,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "$num1 $operator $num2 = ?",
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CharcoalLight)
                    .border(1.dp, if (showError) Color(0xFFEF5350) else AmberPrimary, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userInput.ifBlank { "_" },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (showError) Color(0xFFEF5350) else TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Numeric Keypad
            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "✓")
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                keys.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .size(54.dp, 40.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (key == "✓") AmberPrimary else CharcoalLight)
                                    .clickable {
                                        when (key) {
                                            "C" -> userInput = ""
                                            "✓" -> {
                                                if (userInput.toIntOrNull() == correctAnswer) {
                                                    if (currentProblemIndex >= totalProblems) {
                                                        onAllSolved()
                                                    } else {
                                                        currentProblemIndex++
                                                        generateProblem()
                                                    }
                                                } else {
                                                    showError = true
                                                    userInput = ""
                                                }
                                            }
                                            else -> {
                                                if (userInput.length < 6) {
                                                    userInput += key
                                                    showError = false
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (key == "✓") DeepBlack else TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 2. MEMORY CHALLENGE VIEW
// ==========================================
@Composable
fun MemoryChallengeView(
    difficulty: ChallengeDifficulty,
    onSolved: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val sequenceLength = when (difficulty) {
        ChallengeDifficulty.EASY -> 4
        ChallengeDifficulty.MEDIUM -> 5
        ChallengeDifficulty.HARD -> 6
    }

    val targetSequence = remember {
        List(sequenceLength) { Random.nextInt(0, 4) }
    }

    var activeFlashIndex by remember { mutableStateOf<Int?>(null) }
    var isShowingSequence by remember { mutableStateOf(true) }
    val userSequence = remember { mutableStateListOf<Int>() }
    var isWrong by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isShowingSequence = true
        delay(600)
        for (index in targetSequence) {
            activeFlashIndex = index
            delay(550)
            activeFlashIndex = null
            delay(250)
        }
        isShowingSequence = false
    }

    val colors = listOf(Color(0xFFFFB300), Color(0xFF00B0FF), Color(0xFF4CAF50), Color(0xFFAB47BC))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Charcoal),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isShowingSequence) "Watch the Sequence..." else "Repeat the Sequence (${userSequence.size}/$sequenceLength)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AmberPrimary
            )

            Spacer(modifier = Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                for (row in 0..1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (col in 0..1) {
                            val buttonIndex = row * 2 + col
                            val isFlashed = activeFlashIndex == buttonIndex
                            val buttonColor = colors[buttonIndex]

                            Box(
                                modifier = Modifier
                                    .size(90.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isFlashed) buttonColor else buttonColor.copy(alpha = 0.35f))
                                    .border(
                                        if (isFlashed) 3.dp else 1.dp,
                                        if (isFlashed) Color.White else buttonColor,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .clickable(enabled = !isShowingSequence) {
                                        userSequence.add(buttonIndex)
                                        val currentIndex = userSequence.size - 1
                                        if (targetSequence[currentIndex] != buttonIndex) {
                                            isWrong = true
                                            userSequence.clear()
                                        } else if (userSequence.size == sequenceLength) {
                                            onSolved()
                                        }
                                    }
                            )
                        }
                    }
                }
            }

            if (isWrong) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Incorrect sequence! Tap button to retry.",
                    color = Color(0xFFEF5350),
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ==========================================
// 3. PATTERN CHALLENGE VIEW
// ==========================================
@Composable
fun PatternChallengeView(
    difficulty: ChallengeDifficulty,
    onSolved: () -> Unit
) {
    val totalSteps = when (difficulty) {
        ChallengeDifficulty.EASY -> 3
        ChallengeDifficulty.MEDIUM -> 4
        ChallengeDifficulty.HARD -> 5
    }

    var currentStep by remember { mutableIntStateOf(0) }
    val stepTargets = remember { List(totalSteps) { Random.nextInt(1, 10) } }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Charcoal),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, AmberPrimary.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Tap Target Number (${currentStep + 1}/$totalSteps)",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = AmberPrimary
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Tap number ${stepTargets[currentStep]}",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            val buttons = (1..9).toList()
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                buttons.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { num ->
                            Box(
                                modifier = Modifier
                                    .size(60.dp, 46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(CharcoalLight)
                                    .border(1.dp, CharcoalBorder, RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (num == stepTargets[currentStep]) {
                                            if (currentStep + 1 >= totalSteps) {
                                                onSolved()
                                            } else {
                                                currentStep++
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$num",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
