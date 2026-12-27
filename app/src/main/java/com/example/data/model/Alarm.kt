package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar

enum class ChallengeType(val displayName: String, val description: String) {
    NONE("None", "Standard dismiss button"),
    MATH("Math Series", "Solve arithmetic problems to stop the alarm"),
    MEMORY("Memory Match", "Memorize card positions to awaken visual memory"),
    PATTERN("Pattern Tap", "Repeat the cognitive sequence")
}

enum class ChallengeDifficulty(val displayName: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard")
}

enum class AlarmMode(val displayName: String, val badgeText: String, val description: String) {
    NORMAL("Normal", "Standard", "Standard gentle or sound alarm with quick snooze"),
    GUARANTEED("Guaranteed Wake-Up", "Guaranteed", "Solve a challenge to stop, no snooze, full volume"),
    CHALLENGE_DISMISSAL("Challenge Dismissal", "Challenge", "Cognitive challenge (Math, Memory, Pattern) required to dismiss"),
    CHALLENGE_SNOOZE("Challenge Snooze", "Earn Snooze", "Must solve a challenge to earn snooze"),
    SUNRISE("Sunrise Wake-Up", "Sunrise", "Gentle screen light simulation before audio")
}

enum class VibrationPattern(val displayName: String) {
    CONSTANT("Constant"),
    PULSE("Pulse"),
    HEARTBEAT("Heartbeat"),
    GRADUAL("Gradual"),
    EARTHQUAKE("Earthquake")
}

enum class WakeUpTheme(
    val displayName: String,
    val description: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val glowColorHex: Long
) {
    INDIGO_DAWN("Indigo Dawn", "Midnight indigo dawn glow", 0xFF8B8CFF, 0xFF6C6CE6, 0x4D8B8CFF),
    SOLAR_AMBER("Solar Amber", "Warm golden dawn glow", 0xFFFFB300, 0xFFFF8F00, 0x4DFFB300),
    CYAN_AURORA("Cyan Aurora", "Cyber neon futuristic radiance", 0xFF00E5FF, 0xFF00B0FF, 0x4D00E5FF),
    NEO_VIOLET("Neo Violet", "Deep celestial twilight", 0xFFB388FF, 0xFF7C4DFF, 0x4DB388FF),
    EMERALD_ZEN("Emerald Zen", "Fresh tranquil morning meadow", 0xFF00E676, 0xFF00C853, 0x4D00E676),
    CRIMSON_PULSE("Crimson Pulse", "High-energy bold waking pulse", 0xFFFF5252, 0xFFFF1744, 0x4DFF5252)
}

@Entity(tableName = "alarms")
data class Alarm(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String = "Alarm",
    val hour: Int = 7,
    val minute: Int = 0,
    val isEnabled: Boolean = true,
    val daysOfWeek: List<Int> = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY),
    val groupId: Long? = null,
    val soundTitle: String = "Cosmic Bell",
    val soundUri: String? = null,
    val vibrate: Boolean = true,
    val vibrationPattern: VibrationPattern = VibrationPattern.HEARTBEAT,
    val gradualVolume: Boolean = true,
    val startVolume: Float = 0.40f,
    val maxVolume: Float = 1.0f,
    val gradualDurationSeconds: Int = 60,
    val autoSnoozeEnabled: Boolean = true,
    val autoSnoozeIntervalMinutes: Int = 5,
    val alarmMode: AlarmMode = AlarmMode.NORMAL,
    val challengeType: ChallengeType = ChallengeType.NONE,
    val challengeDifficulty: ChallengeDifficulty = ChallengeDifficulty.MEDIUM,
    val mathProblemCount: Int = 3,
    val overrideSilentAndDnd: Boolean = true,
    val specificDateMillis: Long? = null,
    val sunriseEnabled: Boolean = false,
    val sunriseDurationMinutes: Int = 10,
    val wakeUpTheme: WakeUpTheme = WakeUpTheme.INDIGO_DAWN,
    @ColumnInfo(defaultValue = "3")
    val ringDurationMinutes: Int = 3,
    @ColumnInfo(defaultValue = "10")
    val missedRepeatMinutes: Int = 10,
    @ColumnInfo(defaultValue = "0")
    val skipUntilMillis: Long = 0L,
    /** Challenge to Snooze only: stopping needs the challenge too. */
    @ColumnInfo(defaultValue = "0")
    val requireChallengeToStop: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun getFormattedTime(use24Hour: Boolean = false): String {
        return if (use24Hour) {
            String.format("%02d:%02d", hour, minute)
        } else {
            val displayHour = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            val amPm = if (hour < 12) "AM" else "PM"
            String.format("%d:%02d %s", displayHour, minute, amPm)
        }
    }

    /** The challenge that must be solved before this alarm can be stopped. */
    fun dismissChallenge(): ChallengeType = when (alarmMode) {
        AlarmMode.GUARANTEED, AlarmMode.CHALLENGE_DISMISSAL ->
            if (challengeType == ChallengeType.NONE) ChallengeType.MATH else challengeType
        AlarmMode.SUNRISE -> challengeType
        AlarmMode.CHALLENGE_SNOOZE -> when {
            !requireChallengeToStop -> ChallengeType.NONE
            challengeType == ChallengeType.NONE -> ChallengeType.MATH
            else -> challengeType
        }
        AlarmMode.NORMAL -> ChallengeType.NONE
    }

    /** Guaranteed never snoozes. Challenge Dismissal can have snooze switched off. */
    fun snoozeAllowed(): Boolean = when (alarmMode) {
        AlarmMode.GUARANTEED -> false
        AlarmMode.CHALLENGE_DISMISSAL -> autoSnoozeEnabled
        else -> true
    }

    fun isOnceOnly(): Boolean = daysOfWeek.isEmpty() && specificDateMillis == null

    fun getRepeatSummary(): String {
        if (specificDateMillis != null) {
            val cal = Calendar.getInstance().apply { timeInMillis = specificDateMillis }
            return String.format(
                java.util.Locale.getDefault(),
                "%tb %te, %tY",
                cal,
                cal,
                cal
            )
        }
        if (daysOfWeek.isEmpty()) return "Once only"
        if (daysOfWeek.size == 7) return "Every day"
        val weekdays = listOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
        val weekend = listOf(Calendar.SATURDAY, Calendar.SUNDAY)
        if (daysOfWeek.containsAll(weekdays) && daysOfWeek.size == 5) return "Weekdays"
        if (daysOfWeek.containsAll(weekend) && daysOfWeek.size == 2) return "Weekends"

        val dayNames = mapOf(
            Calendar.SUNDAY to "Sun",
            Calendar.MONDAY to "Mon",
            Calendar.TUESDAY to "Tue",
            Calendar.WEDNESDAY to "Wed",
            Calendar.THURSDAY to "Thu",
            Calendar.FRIDAY to "Fri",
            Calendar.SATURDAY to "Sat"
        )
        return daysOfWeek.sorted().mapNotNull { dayNames[it] }.joinToString(", ")
    }
}
