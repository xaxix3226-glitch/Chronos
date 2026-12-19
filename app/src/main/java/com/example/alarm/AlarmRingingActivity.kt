package com.example.alarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppearanceMode
import com.example.data.model.Alarm
import com.example.data.model.AlarmMode
import com.example.data.model.ChallengeDifficulty
import com.example.data.model.ChallengeType
import com.example.data.model.WakeUpTheme
import com.example.ui.components.SwipeWakeSlider
import com.example.ui.theme.ChronosTheme
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.softGlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class AlarmRingingActivity : ComponentActivity() {
    private var wakeCheckState by mutableStateOf(false)

    private fun setScreenBrightness(brightness: Float) {
        try {
            val lp = window.attributes
            lp.screenBrightness = brightness.coerceIn(0.01f, 1.0f)
            window.attributes = lp
        } catch (_: Exception) {}
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        wakeCheckState = AlarmService.isCurrentRingWakeCheck ||
            intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_WAKE_CHECK, false)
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

        wakeCheckState = AlarmService.isCurrentRingWakeCheck ||
            intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_WAKE_CHECK, false)

        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences("chronos_user_prefs", Context.MODE_PRIVATE) }
            val appearanceMode = remember {
                val saved = prefs.getString("key_appearance_mode", AppearanceMode.SYSTEM.name)
                AppearanceMode.values().firstOrNull { it.name == saved } ?: AppearanceMode.SYSTEM
            }
            val darkTheme = when (appearanceMode) {
                AppearanceMode.SYSTEM -> isSystemInDarkTheme()
                AppearanceMode.DARK -> true
                AppearanceMode.LIGHT -> false
            }

            ChronosTheme(darkTheme = darkTheme) {
                val alarm = AlarmService.currentRingingAlarm ?: Alarm(
                    id = 1L,
                    name = "Alarm",
                    hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                    minute = Calendar.getInstance().get(Calendar.MINUTE)
                )

                AlarmRingingScreen(
                    alarm = alarm,
                    isWakeCheck = wakeCheckState,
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
    isWakeCheck: Boolean = false,
    onBrightnessChange: (Float) -> Unit = {},
    onSnooze: () -> Unit,
    onCustomSnooze: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    if (isWakeCheck) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Are you up?",
                    fontFamily = SpaceGroteskFontFamily,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("wake_check_title")
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(32.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .testTag("btn_im_up")
                ) {
                    Text(
                        text = "I'm up",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("chronos_user_prefs", Context.MODE_PRIVATE) }
    val use24Hour = remember { prefs.getBoolean("key_use_24_hour", false) }

    var isChallengeActive by remember { mutableStateOf(false) }
    var challengeCompleted by remember { mutableStateOf(false) }
    var pendingSnoozeMinutes by remember { mutableStateOf<Int?>(null) }

    val isGuaranteed = alarm.alarmMode == AlarmMode.GUARANTEED
    val requiresChallengeForDismiss = alarm.alarmMode == AlarmMode.CHALLENGE_DISMISSAL &&
        alarm.challengeType != ChallengeType.NONE && !challengeCompleted
    val requiresChallengeForSnooze = alarm.alarmMode == AlarmMode.CHALLENGE_SNOOZE &&
        alarm.challengeType != ChallengeType.NONE

    val canSnooze = !isGuaranteed
    val isSunrise = alarm.sunriseEnabled || alarm.alarmMode == AlarmMode.SUNRISE

    // Map legacy SOLAR_AMBER saved alarms to INDIGO_DAWN so nothing orange appears unexpectedly
    val initialTheme = remember(alarm.wakeUpTheme) {
        if (alarm.wakeUpTheme == WakeUpTheme.SOLAR_AMBER) WakeUpTheme.INDIGO_DAWN else alarm.wakeUpTheme
    }
    val accentColor = if (initialTheme == WakeUpTheme.INDIGO_DAWN) {
        MaterialTheme.colorScheme.primary
    } else {
        Color(initialTheme.primaryColorHex)
    }

    // Slowly increase screen brightness for Sunrise mode
    LaunchedEffect(isSunrise) {
        if (isSunrise) {
            val durationSecs = (alarm.sunriseDurationMinutes * 60).coerceIn(30, 1800)
            val startTime = System.currentTimeMillis()
            while (true) {
                val elapsedSecs = (System.currentTimeMillis() - startTime) / 1000f
                val progress = (elapsedSecs / durationSecs).coerceIn(0f, 1f)
                val newBrightness = 0.05f + (0.95f * progress)
                onBrightnessChange(newBrightness)
                if (progress >= 1f) break
                delay(1000)
            }
        } else {
            onBrightnessChange(1.0f)
        }
    }

    // Slow 4-second breathing pulse for soft glow behind time (only glow #1 of 3 in app)
    val glowTransition = rememberInfiniteTransition(label = "ringing_glow")
    val glowAlpha by glowTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ringing_glow_alpha"
    )

    val dayOfWeek = remember {
        SimpleDateFormat("EEEE", Locale.getDefault()).format(Date())
    }
    val timeDigits = remember(alarm.hour, alarm.minute, use24Hour) {
        if (use24Hour) {
            String.format("%02d:%02d", alarm.hour, alarm.minute)
        } else {
            val displayHour = when {
                alarm.hour == 0 -> 12
                alarm.hour > 12 -> alarm.hour - 12
                else -> alarm.hour
            }
            String.format("%d:%02d", displayHour, alarm.minute)
        }
    }
    val amPmLabel = remember(alarm.hour, use24Hour) {
        if (use24Hour) "" else if (alarm.hour < 12) "AM" else "PM"
    }

    val isSnoozeChallengeActive = requiresChallengeForSnooze && isChallengeActive && pendingSnoozeMinutes != null
    val showingChallenge = isSnoozeChallengeActive || (requiresChallengeForDismiss && isChallengeActive)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isSunrise && !showingChallenge) {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF281A38),
                                    MaterialTheme.colorScheme.background,
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            if (showingChallenge) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        when (alarm.challengeType) {
                            ChallengeType.MATH -> {
                                MathChallengeView(
                                    difficulty = alarm.challengeDifficulty,
                                    totalProblems = alarm.mathProblemCount.coerceAtLeast(1),
                                    accentColor = accentColor,
                                    onAllSolved = {
                                        if (isSnoozeChallengeActive) {
                                            val mins = pendingSnoozeMinutes ?: alarm.autoSnoozeIntervalMinutes
                                            pendingSnoozeMinutes = null
                                            isChallengeActive = false
                                            onCustomSnooze(mins)
                                        } else {
                                            challengeCompleted = true
                                            isChallengeActive = false
                                        }
                                    }
                                )
                            }
                            ChallengeType.MEMORY -> {
                                MemoryChallengeView(
                                    difficulty = alarm.challengeDifficulty,
                                    accentColor = accentColor,
                                    onSolved = {
                                        if (isSnoozeChallengeActive) {
                                            val mins = pendingSnoozeMinutes ?: alarm.autoSnoozeIntervalMinutes
                                            pendingSnoozeMinutes = null
                                            isChallengeActive = false
                                            onCustomSnooze(mins)
                                        } else {
                                            challengeCompleted = true
                                            isChallengeActive = false
                                        }
                                    }
                                )
                            }
                            ChallengeType.PATTERN -> {
                                PatternChallengeView(
                                    difficulty = alarm.challengeDifficulty,
                                    accentColor = accentColor,
                                    onSolved = {
                                        if (isSnoozeChallengeActive) {
                                            val mins = pendingSnoozeMinutes ?: alarm.autoSnoozeIntervalMinutes
                                            pendingSnoozeMinutes = null
                                            isChallengeActive = false
                                            onCustomSnooze(mins)
                                        } else {
                                            challengeCompleted = true
                                            isChallengeActive = false
                                        }
                                    }
                                )
                            }
                            ChallengeType.NONE -> {
                                isChallengeActive = false
                            }
                        }
                    }

                    if (isSnoozeChallengeActive) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    pendingSnoozeMinutes = null
                                    isChallengeActive = false
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_cancel_snooze_challenge")
                            ) {
                                Text(
                                    text = "Cancel",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 15.sp
                                )
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_dismiss_free")
                            ) {
                                Text(
                                    text = "Stop alarm",
                                    color = accentColor,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            } else {
                // Minimalist ringing layout matching reference PDF pages 1 & 2
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    // Center block: day of week, big time with pulsing softGlow, AM/PM, label
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = dayOfWeek,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Box(
                            modifier = Modifier
                                .softGlow(
                                    color = accentColor,
                                    radius = 195.dp,
                                    alpha = glowAlpha
                                )
                                .padding(horizontal = 24.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = timeDigits,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 80.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    letterSpacing = (-2).sp
                                )
                                if (amPmLabel.isNotEmpty()) {
                                    Text(
                                        text = amPmLabel,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        val labelText = alarm.name.trim()
                        if (labelText.isNotEmpty() && labelText != "Alarm") {
                            Text(
                                text = labelText,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (requiresChallengeForDismiss) {
                            Spacer(modifier = Modifier.height(14.dp))
                            val hintText = when (alarm.challengeType) {
                                ChallengeType.MATH -> {
                                    val count = alarm.mathProblemCount.coerceAtLeast(1)
                                    if (count == 1) "Solve 1 problem to stop" else "Solve $count problems to stop"
                                }
                                ChallengeType.MEMORY -> "Repeat the pattern to stop"
                                ChallengeType.PATTERN -> "Complete the rounds to stop"
                                ChallengeType.NONE -> ""
                            }
                            if (hintText.isNotEmpty()) {
                                Text(
                                    text = hintText,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Bottom controls: single slider OR Solve to stop button + quiet Snooze line
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (requiresChallengeForDismiss) {
                            Button(
                                onClick = { isChallengeActive = true },
                                shape = RoundedCornerShape(32.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .testTag("btn_start_ringing_challenge")
                            ) {
                                Text(
                                    text = "Solve to stop",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            SwipeWakeSlider(
                                modifier = Modifier.fillMaxWidth(),
                                canSnooze = canSnooze,
                                snoozeMinutes = alarm.autoSnoozeIntervalMinutes,
                                accentColor = accentColor,
                                onAccentColor = MaterialTheme.colorScheme.onPrimary,
                                onDismiss = onDismiss
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (canSnooze) {
                            TextButton(
                                onClick = {
                                    if (requiresChallengeForSnooze) {
                                        pendingSnoozeMinutes = alarm.autoSnoozeIntervalMinutes
                                        isChallengeActive = true
                                    } else {
                                        onSnooze()
                                    }
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("btn_snooze_alarm")
                            ) {
                                Text(
                                    text = "Snooze ${alarm.autoSnoozeIntervalMinutes} min",
                                    color = accentColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.height(48.dp))
                        }
                    }
                }
            }
        }
    }
}

// ==========================================
// 1. MATH CHALLENGE VIEW (Page 2 right)
// ==========================================
private enum class MathTemplate {
    MUL_ADD,
    ADD_MUL,
    MUL_SUB_MUL,
    MISSING_NUMBER,
    PERCENTAGE,
    NUMBER_SERIES
}

private enum class MathProblemTier(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

private data class MathProblem(
    val prompt: String,
    val answer: Int,
    val template: MathTemplate,
    val tier: MathProblemTier
)

private fun tierForProblemIndex(problemIndex: Int, totalProblems: Int): MathProblemTier {
    return when {
        problemIndex <= 1 -> MathProblemTier.EASY
        totalProblems >= 2 && problemIndex >= totalProblems -> MathProblemTier.HARD
        else -> MathProblemTier.MEDIUM
    }
}

private fun generateMathProblem(
    baseDifficulty: ChallengeDifficulty,
    tier: MathProblemTier,
    previousTemplate: MathTemplate?
): MathProblem {
    val candidates = MathTemplate.values().filter { it != previousTemplate }
    val template = candidates.random()

    val baseShift = when (baseDifficulty) {
        ChallengeDifficulty.EASY -> 0
        ChallengeDifficulty.MEDIUM -> 1
        ChallengeDifficulty.HARD -> 2
    }
    val tierShift = when (tier) {
        MathProblemTier.EASY -> 0
        MathProblemTier.MEDIUM -> 1
        MathProblemTier.HARD -> 2
    }
    val scale = (baseShift + tierShift).coerceIn(0, 4)

    return when (template) {
        MathTemplate.MUL_ADD -> {
            val (aRange, bRange, cRange) = when (scale) {
                0 -> Triple(2..9, 2..9, 3..25)
                1 -> Triple(3..12, 4..12, 10..60)
                2 -> Triple(6..15, 6..15, 25..140)
                3 -> Triple(8..22, 7..19, 40..250)
                else -> Triple(12..30, 11..25, 120..500)
            }
            val a = Random.nextInt(aRange.first, aRange.last + 1)
            val b = Random.nextInt(bRange.first, bRange.last + 1)
            val c = Random.nextInt(cRange.first, cRange.last + 1)
            MathProblem(
                prompt = "$a × $b + $c",
                answer = a * b + c,
                template = template,
                tier = tier
            )
        }

        MathTemplate.ADD_MUL -> {
            val (aRange, bRange, cRange) = when (scale) {
                0 -> Triple(2..9, 2..9, 2..6)
                1 -> Triple(4..18, 4..15, 3..9)
                2 -> Triple(12..45, 8..35, 4..12)
                3 -> Triple(25..85, 15..65, 5..14)
                else -> Triple(40..150, 30..120, 7..18)
            }
            val a = Random.nextInt(aRange.first, aRange.last + 1)
            val b = Random.nextInt(bRange.first, bRange.last + 1)
            val c = Random.nextInt(cRange.first, cRange.last + 1)
            MathProblem(
                prompt = "($a + $b) × $c",
                answer = (a + b) * c,
                template = template,
                tier = tier
            )
        }

        MathTemplate.MUL_SUB_MUL -> {
            val (hiRange, loRange) = when (scale) {
                0 -> Pair(4..9, 2..6)
                1 -> Pair(6..12, 3..9)
                2 -> Pair(8..16, 4..12)
                3 -> Pair(11..22, 5..15)
                else -> Pair(15..30, 7..20)
            }
            var a = Random.nextInt(hiRange.first, hiRange.last + 1)
            var b = Random.nextInt(hiRange.first, hiRange.last + 1)
            var c = Random.nextInt(loRange.first, loRange.last + 1)
            var d = Random.nextInt(loRange.first, loRange.last + 1)
            if (a * b <= c * d) {
                val tmpA = a
                val tmpB = b
                a = c + 2
                b = d + 2
                c = tmpA.coerceAtMost(a - 1).coerceAtLeast(2)
                d = tmpB.coerceAtMost(b - 1).coerceAtLeast(2)
            }
            MathProblem(
                prompt = "($a × $b) − ($c × $d)",
                answer = a * b - c * d,
                template = template,
                tier = tier
            )
        }

        MathTemplate.MISSING_NUMBER -> {
            val (aRange, ansRange) = when (scale) {
                0 -> Pair(8..45, 6..45)
                1 -> Pair(15..85, 15..95)
                2 -> Pair(40..250, 35..250)
                3 -> Pair(120..480, 90..480)
                else -> Pair(250..850, 200..950)
            }
            val a = Random.nextInt(aRange.first, aRange.last + 1)
            val answer = Random.nextInt(ansRange.first, ansRange.last + 1)
            val total = answer + a
            MathProblem(
                prompt = "? + $a = $total",
                answer = answer,
                template = template,
                tier = tier
            )
        }

        MathTemplate.PERCENTAGE -> {
            val (pct, base) = when (scale) {
                0 -> {
                    val p = listOf(10, 20, 25, 50).random()
                    val b = 20 * Random.nextInt(1, 5)
                    p to b
                }
                1 -> {
                    val p = listOf(10, 15, 20, 25, 50).random()
                    val b = 20 * Random.nextInt(2, 6)
                    p to b
                }
                2 -> {
                    val p = listOf(10, 15, 20, 25, 30, 40, 75).random()
                    val b = 20 * Random.nextInt(4, 16)
                    p to b
                }
                3 -> {
                    if (Random.nextBoolean()) {
                        val p = listOf(15, 25, 35, 45, 60, 75).random()
                        val b = 20 * Random.nextInt(10, 35)
                        p to b
                    } else {
                        val p = listOf(12, 18, 22, 24, 32, 45).random()
                        val b = 100 * Random.nextInt(2, 9)
                        p to b
                    }
                }
                else -> {
                    val p = listOf(12, 14, 16, 18, 22, 24, 35, 45, 55, 65, 75, 85).random()
                    val b = 100 * Random.nextInt(3, 15)
                    p to b
                }
            }
            MathProblem(
                prompt = "$pct% of $base",
                answer = (pct * base) / 100,
                template = template,
                tier = tier
            )
        }

        MathTemplate.NUMBER_SERIES -> {
            val patternChoice = when (scale) {
                0 -> Random.nextInt(0, 2)
                1 -> Random.nextInt(0, 3)
                else -> Random.nextInt(1, 4)
            }
            val terms = mutableListOf<Int>()
            val answer: Int
            when (patternChoice) {
                0 -> {
                    val start = if (scale == 0) Random.nextInt(2, 16) else Random.nextInt(5, 35)
                    val step = if (scale == 0) Random.nextInt(2, 10) else Random.nextInt(4, 16)
                    var current = start
                    repeat(4) {
                        terms.add(current)
                        current += step
                    }
                    answer = current
                }
                1 -> {
                    val start = when (scale) {
                        0 -> Random.nextInt(1, 5)
                        1 -> Random.nextInt(1, 7)
                        2 -> Random.nextInt(2, 11)
                        3 -> Random.nextInt(3, 16)
                        else -> Random.nextInt(5, 25)
                    }
                    val k = when (scale) {
                        0 -> Random.nextInt(0, 3)
                        1 -> Random.nextInt(1, 4)
                        2 -> Random.nextInt(1, 6)
                        3 -> Random.nextInt(2, 10)
                        else -> Random.nextInt(3, 16)
                    }
                    var current = start
                    repeat(4) {
                        terms.add(current)
                        current = current * 2 + k
                    }
                    answer = current
                }
                2 -> {
                    val start = when (scale) {
                        1 -> Random.nextInt(1, 11)
                        2 -> Random.nextInt(4, 26)
                        3 -> Random.nextInt(10, 51)
                        else -> Random.nextInt(20, 100)
                    }
                    val d = when (scale) {
                        1 -> Random.nextInt(2, 5)
                        2 -> Random.nextInt(3, 8)
                        3 -> Random.nextInt(5, 13)
                        else -> Random.nextInt(9, 20)
                    }
                    var current = start
                    for (i in 1..4) {
                        terms.add(current)
                        current += d * i
                    }
                    answer = current
                }
                else -> {
                    val mult = when (scale) {
                        2 -> listOf(2, 3).random()
                        3 -> 3
                        else -> listOf(3, 4).random()
                    }
                    val start = if (scale == 2) Random.nextInt(2, 9) else Random.nextInt(2, 12)
                    var current = start
                    repeat(4) {
                        terms.add(current)
                        current *= mult
                    }
                    answer = current
                }
            }
            MathProblem(
                prompt = "${terms.joinToString(", ")}, ?",
                answer = answer,
                template = template,
                tier = tier
            )
        }
    }
}

@Composable
fun MathChallengeView(
    difficulty: ChallengeDifficulty,
    totalProblems: Int = 3,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onAllSolved: () -> Unit
) {
    val safeTotal = totalProblems.coerceAtLeast(1)
    var currentProblemIndex by remember { mutableIntStateOf(1) }
    var lastTemplate by remember { mutableStateOf<MathTemplate?>(null) }
    var currentProblem by remember(difficulty, safeTotal) {
        val initial = generateMathProblem(
            baseDifficulty = difficulty,
            tier = tierForProblemIndex(1, safeTotal),
            previousTemplate = null
        )
        lastTemplate = initial.template
        mutableStateOf(initial)
    }
    var userInput by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    fun nextProblem(nextIndex: Int) {
        val next = generateMathProblem(
            baseDifficulty = difficulty,
            tier = tierForProblemIndex(nextIndex, safeTotal),
            previousTemplate = lastTemplate
        )
        lastTemplate = next.template
        currentProblem = next
        userInput = ""
        showError = false
    }

    fun submitAnswer() {
        if (userInput.toIntOrNull() == currentProblem.answer) {
            if (currentProblemIndex >= safeTotal) {
                onAllSolved()
            } else {
                currentProblemIndex++
                nextProblem(currentProblemIndex)
            }
        } else {
            showError = true
            userInput = ""
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Problem $currentProblemIndex of $safeTotal",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Segmented horizontal progress bars matching PDF page 2
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.width(156.dp)
        ) {
            repeat(safeTotal) { index ->
                val isFilled = index < currentProblemIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (isFilled) accentColor else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(44.dp))

        Text(
            text = currentProblem.prompt,
            fontFamily = SpaceGroteskFontFamily,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("math_problem_text")
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Answer box
        Box(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .height(68.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surface)
                .then(
                    if (showError) {
                        Modifier.border(
                            1.5.dp,
                            MaterialTheme.colorScheme.error,
                            RoundedCornerShape(18.dp)
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("math_answer_box"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = userInput.ifBlank { "" },
                fontFamily = SpaceGroteskFontFamily,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = if (showError) MaterialTheme.colorScheme.error else accentColor
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(modifier = Modifier.height(20.dp), contentAlignment = Alignment.Center) {
            if (showError) {
                Text(
                    text = "Wrong answer — try again",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("math_error_text")
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3×4 Keypad matching PDF page 2: 1–9, -, 0, ←
        val keys = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("-", "0", "⌫")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            keys.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    row.forEach { key ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .weight(1f)
                                .height(58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    when (key) {
                                        "⌫" -> {
                                            if (userInput.isNotEmpty()) {
                                                userInput = userInput.dropLast(1)
                                            }
                                            showError = false
                                        }
                                        "-" -> {
                                            if (userInput.isEmpty()) {
                                                userInput = "-"
                                                showError = false
                                            }
                                        }
                                        else -> {
                                            if (userInput.length < 7) {
                                                userInput += key
                                                showError = false
                                            }
                                        }
                                    }
                                }
                                .testTag("math_key_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "⌫") {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Backspace",
                                        tint = accentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(
                                        text = key,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { submitAnswer() },
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("math_check_button")
        ) {
            Text(
                text = "Check",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// ==========================================
// 2. MEMORY CHALLENGE VIEW (3×3 Grid, Page 3 left)
// ==========================================
private fun generateMemorySequence(length: Int, previous: List<Int>): List<Int> {
    var candidate: List<Int>
    var tries = 0
    do {
        candidate = List(length) { Random.nextInt(0, 9) }
        tries++
    } while (candidate == previous && tries < 20)
    return candidate
}

@Composable
fun MemoryChallengeView(
    difficulty: ChallengeDifficulty,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onSolved: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val sequenceLength = when (difficulty) {
        ChallengeDifficulty.EASY -> 5
        ChallengeDifficulty.MEDIUM -> 7
        ChallengeDifficulty.HARD -> 9
    }

    var attemptId by remember { mutableIntStateOf(0) }
    var targetSequence by remember { mutableStateOf(generateMemorySequence(sequenceLength, emptyList())) }

    var activeFlashIndex by remember { mutableStateOf<Int?>(null) }
    var flashStepIndex by remember { mutableIntStateOf(-1) }
    var isShowingSequence by remember { mutableStateOf(true) }
    var isResetting by remember { mutableStateOf(false) }
    val userSequence = remember { mutableStateListOf<Int>() }
    var isWrong by remember { mutableStateOf(false) }

    LaunchedEffect(attemptId) {
        isShowingSequence = true
        isResetting = false
        flashStepIndex = -1
        userSequence.clear()
        delay(550)
        for ((step, index) in targetSequence.withIndex()) {
            flashStepIndex = step
            activeFlashIndex = index
            delay(460)
            activeFlashIndex = null
            delay(200)
        }
        flashStepIndex = -1
        isShowingSequence = false
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = when {
                isResetting -> "Try the new pattern"
                isShowingSequence -> "Watch the pattern"
                else -> "Repeat the pattern"
            },
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (isWrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Dot progress indicator matching PDF page 3
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(sequenceLength) { dotIndex ->
                val isLit = if (isShowingSequence) {
                    dotIndex <= flashStepIndex
                } else {
                    dotIndex < userSequence.size
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isLit) accentColor else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(44.dp))

        // Clean 3×3 grid of rounded tiles flashing accent color
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            for (row in 0..2) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (col in 0..2) {
                        val buttonIndex = row * 3 + col
                        val isFlashed = activeFlashIndex == buttonIndex
                        val tileColor = when {
                            isFlashed && isWrong -> MaterialTheme.colorScheme.error
                            isFlashed -> accentColor
                            else -> MaterialTheme.colorScheme.surface
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tileColor)
                                .testTag("memory_tile_$buttonIndex")
                                .clickable(enabled = !isShowingSequence && !isResetting) {
                                    isWrong = false
                                    val expectedIndex = targetSequence[userSequence.size]
                                    if (expectedIndex != buttonIndex) {
                                        isWrong = true
                                        isResetting = true
                                        val oldSeq = targetSequence
                                        userSequence.clear()
                                        coroutineScope.launch {
                                            activeFlashIndex = buttonIndex
                                            delay(350)
                                            activeFlashIndex = null
                                            delay(550)
                                            isWrong = false
                                            targetSequence = generateMemorySequence(sequenceLength, oldSeq)
                                            attemptId++
                                        }
                                    } else {
                                        userSequence.add(buttonIndex)
                                        coroutineScope.launch {
                                            activeFlashIndex = buttonIndex
                                            delay(150)
                                            if (activeFlashIndex == buttonIndex) {
                                                activeFlashIndex = null
                                            }
                                        }
                                        if (userSequence.size == sequenceLength) {
                                            onSolved()
                                        }
                                    }
                                }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(44.dp))

        Text(
            text = when {
                isResetting -> "Wrong square"
                isShowingSequence -> "Then repeat it"
                else -> "${sequenceLength - userSequence.size} left"
            },
            fontSize = 14.sp,
            color = if (isWrong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// ==========================================
// 3. PATTERN CHALLENGE VIEW (Shuffled Rules, Page 3 right)
// ==========================================
private enum class PatternRule(val prompt: String) {
    LARGEST("Tap the largest number"),
    EVENS_IN_ORDER("Tap the even numbers in order"),
    ASCENDING_ORDER("Tap numbers in ascending order")
}

private data class PatternRound(
    val rule: PatternRule,
    val numbers: List<Int>,
    val expectedSequence: List<Int>
)

private fun generatePatternRound(
    previousRule: PatternRule?,
    previousNumbers: List<Int>
): PatternRound {
    val availableRules = PatternRule.values().filter { it != previousRule }
    val rule = availableRules[Random.nextInt(availableRules.size)]

    var numbers: List<Int>
    var tries = 0
    do {
        val evens = (2..98 step 2).shuffled().take(3)
        val odds = (1..99 step 2).shuffled().take(3)
        val extras = (1..99).filter { it !in evens && it !in odds }.shuffled().take(3)
        numbers = (evens + odds + extras).shuffled()
        tries++
    } while (
        tries < 25 &&
        (numbers == previousNumbers || numbers == numbers.sorted() || numbers.count { it % 2 == 0 } < 3)
    )

    val expected = when (rule) {
        PatternRule.LARGEST -> listOf(numbers.maxOrNull() ?: numbers.first())
        PatternRule.EVENS_IN_ORDER -> numbers.filter { it % 2 == 0 }.sorted()
        PatternRule.ASCENDING_ORDER -> numbers.sorted()
    }

    return PatternRound(rule = rule, numbers = numbers, expectedSequence = expected)
}

@Composable
fun PatternChallengeView(
    difficulty: ChallengeDifficulty,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onSolved: () -> Unit
) {
    val totalRounds = when (difficulty) {
        ChallengeDifficulty.EASY -> 3
        ChallengeDifficulty.MEDIUM -> 4
        ChallengeDifficulty.HARD -> 5
    }

    var currentRoundIndex by remember { mutableIntStateOf(0) }
    var round by remember { mutableStateOf(generatePatternRound(null, emptyList())) }
    val tappedNumbers = remember { mutableStateListOf<Int>() }
    var errorText by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = round.rule.prompt,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Round ${currentRoundIndex + 1} of $totalRounds",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(36.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            round.numbers.chunked(3).forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    row.forEach { num ->
                        val isAlreadyTapped = num in tappedNumbers
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isAlreadyTapped) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .testTag("pattern_num_$num")
                                .clickable(enabled = !isAlreadyTapped) {
                                    val nextExpected = round.expectedSequence[tappedNumbers.size]
                                    if (num == nextExpected) {
                                        errorText = null
                                        tappedNumbers.add(num)
                                        if (tappedNumbers.size == round.expectedSequence.size) {
                                            if (currentRoundIndex + 1 >= totalRounds) {
                                                onSolved()
                                            } else {
                                                val prevRule = round.rule
                                                val prevNums = round.numbers
                                                currentRoundIndex++
                                                tappedNumbers.clear()
                                                round = generatePatternRound(prevRule, prevNums)
                                            }
                                        }
                                    } else {
                                        val prevRule = round.rule
                                        val prevNums = round.numbers
                                        tappedNumbers.clear()
                                        round = generatePatternRound(prevRule, prevNums)
                                        errorText = "Wrong tap — try the new board"
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$num",
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAlreadyTapped) accentColor else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        Box(modifier = Modifier.height(22.dp), contentAlignment = Alignment.Center) {
            if (errorText != null) {
                Text(
                    text = errorText ?: "",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
