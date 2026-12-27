package com.example.ui

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ChronosApp
import com.example.data.model.Alarm
import com.example.data.model.AlarmGroup
import com.example.data.model.AlarmLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import androidx.core.app.NotificationManagerCompat
import com.example.alarm.TimerReceiver

data class ChronosTimer(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Timer",
    val totalSeconds: Long = 300L,
    val remainingSeconds: Long = 300L,
    val isRunning: Boolean = false,
    val isFinished: Boolean = false
)

enum class ClockFaceMode {
    ANALOG,
    DIGITAL,
    DUAL
}

class ChronosViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ChronosApp
    private val repository = app.repository
    private val prefs = application.getSharedPreferences("chronos_user_prefs", Context.MODE_PRIVATE)

    private val _hasLoadedAlarms = MutableStateFlow(false)
    val hasLoadedAlarms: StateFlow<Boolean> = _hasLoadedAlarms.asStateFlow()

    val allAlarms: StateFlow<List<Alarm>> = repository.allAlarms
        .onEach { _hasLoadedAlarms.value = true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allGroups: StateFlow<List<AlarmGroup>> = repository.allGroups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alarmLogs: StateFlow<List<AlarmLog>> = repository.allLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedGroupId = MutableStateFlow<Long?>(null)
    val selectedGroupId: StateFlow<Long?> = _selectedGroupId.asStateFlow()

    // 24-hour military format toggle (12, 13, 14, 15... 23, 24)
    private val _use24HourFormat = MutableStateFlow(prefs.getBoolean("key_use_24_hour", true))
    val use24HourFormat: StateFlow<Boolean> = _use24HourFormat.asStateFlow()

    // Clock Face Display Mode (Analog, Digital, Dual)
    private val _clockFaceMode = MutableStateFlow(
        ClockFaceMode.values().getOrElse(prefs.getInt("key_clock_face_mode", 0)) { ClockFaceMode.ANALOG }
    )
    val clockFaceMode: StateFlow<ClockFaceMode> = _clockFaceMode.asStateFlow()

    // Filtered alarms based on selected group
    val displayedAlarms: StateFlow<List<Alarm>> = combine(allAlarms, selectedGroupId) { alarms, groupId ->
        if (groupId == null) alarms else alarms.filter { it.groupId == groupId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Multiple Timers State (clean slate, no preloaded timers)
    private val _timers = MutableStateFlow<List<ChronosTimer>>(emptyList())
    val timers: StateFlow<List<ChronosTimer>> = _timers.asStateFlow()

    private var timerTickerJob: Job? = null

    private val duplicateSaveLock = Any()
    private val recentAlarmSaves = mutableMapOf<String, Long>()
    private val recentGroupSaves = mutableMapOf<String, Long>()

    init {
        viewModelScope.launch {
            try {
                repository.allAlarms.first()
            } finally {
                _hasLoadedAlarms.value = true
            }
        }
        checkAndResetExpiredGroupSnoozes()
        startTimerTicker()
    }

    fun set24HourFormat(enabled: Boolean) {
        _use24HourFormat.value = enabled
        prefs.edit().putBoolean("key_use_24_hour", enabled).apply()
    }

    fun toggle24HourFormat() {
        set24HourFormat(!_use24HourFormat.value)
    }

    fun setClockFaceMode(mode: ClockFaceMode) {
        _clockFaceMode.value = mode
        prefs.edit().putInt("key_clock_face_mode", mode.ordinal).apply()
    }

    fun selectGroupFilter(groupId: Long?) {
        _selectedGroupId.value = groupId
    }

    fun saveAlarm(alarm: Alarm) {
        if (isDuplicateSave(recentAlarmSaves, alarmSaveKey(alarm))) return
        viewModelScope.launch {
            repository.saveAlarm(alarm)
        }
    }

    fun toggleAlarm(alarmId: Long, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.toggleAlarm(alarmId, isEnabled)
        }
    }

    fun deleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            repository.deleteAlarm(alarm)
        }
    }

    fun duplicateAlarm(alarm: Alarm) {
        viewModelScope.launch {
            val copy = alarm.copy(
                id = 0L,
                name = "${alarm.name} (Copy)",
                isEnabled = true
            )
            repository.saveAlarm(copy)
        }
    }

    fun saveGroup(group: AlarmGroup, applyDefaultsToExistingAlarms: Boolean = false) {
        if (isDuplicateSave(recentGroupSaves, groupSaveKey(group))) return
        viewModelScope.launch {
            repository.saveGroup(group, applyDefaultsToExistingAlarms)
        }
    }

    private fun isDuplicateSave(cache: MutableMap<String, Long>, key: String): Boolean {
        val now = SystemClock.elapsedRealtime()
        synchronized(duplicateSaveLock) {
            cache.entries.removeAll { now - it.value >= DUPLICATE_SAVE_WINDOW_MS }
            val lastSavedAt = cache[key]
            if (lastSavedAt != null && now - lastSavedAt < DUPLICATE_SAVE_WINDOW_MS) {
                return true
            }
            cache[key] = now
            return false
        }
    }

    private fun alarmSaveKey(alarm: Alarm): String = buildString {
        append(alarm.id).append('|')
        append(alarm.name.trim()).append('|')
        append(alarm.hour).append(':').append(alarm.minute).append('|')
        append(alarm.daysOfWeek.sorted().joinToString(",")).append('|')
        append(alarm.groupId).append('|')
        append(alarm.specificDateMillis).append('|')
        append(alarm.isEnabled).append('|')
        append(alarm.soundTitle).append('|')
        append(alarm.soundUri).append('|')
        append(alarm.vibrate).append('|')
        append(alarm.vibrationPattern).append('|')
        append(alarm.gradualVolume).append('|')
        append(alarm.startVolume).append('|')
        append(alarm.maxVolume).append('|')
        append(alarm.gradualDurationSeconds).append('|')
        append(alarm.autoSnoozeEnabled).append('|')
        append(alarm.requireChallengeToStop).append('|')
        append(alarm.autoSnoozeIntervalMinutes).append('|')
        append(alarm.alarmMode).append('|')
        append(alarm.challengeType).append('|')
        append(alarm.challengeDifficulty).append('|')
        append(alarm.mathProblemCount).append('|')
        append(alarm.overrideSilentAndDnd).append('|')
        append(alarm.sunriseEnabled).append('|')
        append(alarm.sunriseDurationMinutes).append('|')
        append(alarm.wakeUpTheme).append('|')
        append(alarm.ringDurationMinutes).append('|')
        append(alarm.missedRepeatMinutes)
    }

    private fun groupSaveKey(group: AlarmGroup): String = buildString {
        append(group.id).append('|')
        append(group.name.trim().lowercase()).append('|')
        append(group.isEnabled).append('|')
        append(group.colorHex).append('|')
        append(group.iconName).append('|')
        append(group.defaultSoundTitle).append('|')
        append(group.defaultSoundUri).append('|')
        append(group.groupChallengeType).append('|')
        append(group.groupChallengeDifficulty).append('|')
        append(group.isSnoozedForToday).append('|')
        append(group.snoozedUntilTimestamp)
    }

    fun toggleGroup(groupId: Long, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.toggleGroup(groupId, isEnabled)
        }
    }

    fun snoozeGroupForToday(groupId: Long, snooze: Boolean) {
        viewModelScope.launch {
            repository.snoozeGroupForToday(groupId, snooze)
        }
    }

    fun deleteGroup(groupId: Long, deleteMemberAlarms: Boolean = false) {
        viewModelScope.launch {
            if (_selectedGroupId.value == groupId) {
                _selectedGroupId.value = null
            }
            repository.deleteGroup(groupId, deleteMemberAlarms)
        }
    }

    fun moveAlarmToGroup(alarmId: Long, newGroupId: Long?) {
        viewModelScope.launch {
            repository.moveAlarmToGroup(alarmId, newGroupId)
        }
    }

    fun checkAndResetExpiredGroupSnoozes() {
        viewModelScope.launch {
            repository.checkAndResetExpiredGroupSnoozes()
        }
    }

    // MULTIPLE TIMERS MANAGEMENT
    /** When each running timer ends, on the SystemClock.elapsedRealtime() clock. */
    private val timerEndTimes = mutableMapOf<String, Long>()

    /** Applies a user change and keeps the system alarm and notification in step. */
    private fun setTimers(updated: List<ChronosTimer>) {
        val old = _timers.value.associateBy { it.id }
        (old.keys - updated.map { it.id }.toSet()).forEach { id ->
            timerEndTimes.remove(id)
            TimerReceiver.cancel(app, id)
        }
        updated.forEach { timer ->
            val before = old[timer.id]
            if (timer.isRunning) {
                val restarted = before == null || !before.isRunning ||
                    before.totalSeconds != timer.totalSeconds ||
                    before.remainingSeconds != timer.remainingSeconds
                if (restarted) {
                    timerEndTimes[timer.id] =
                        SystemClock.elapsedRealtime() + timer.remainingSeconds * 1000L
                }
                val endsAt = timerEndTimes[timer.id]
                if (endsAt != null && (restarted || before?.label != timer.label)) {
                    TimerReceiver.schedule(app, timer.id, timer.label, endsAt)
                }
            } else if (before != null && before != timer && (before.isRunning || before.isFinished)) {
                timerEndTimes.remove(timer.id)
                TimerReceiver.cancel(app, timer.id)
            }
        }
        _timers.value = updated
    }

    private fun startTimerTicker() {
        timerTickerJob?.cancel()
        timerTickerJob = viewModelScope.launch {
            launch { TimerReceiver.cancelledFromNotification.collect { resetTimer(it) } }
            while (isActive) {
                delay(250)
                var justFinished = false
                val now = SystemClock.elapsedRealtime()
                _timers.value = _timers.value.map { timer ->
                    val endsAt = timerEndTimes[timer.id]
                    if (!timer.isRunning || endsAt == null) {
                        timer
                    } else {
                        // Read the clock, so time spent asleep in the background still counts
                        val next = ((endsAt - now + 999L) / 1000L).coerceAtLeast(0L)
                        if (next == 0L) {
                            justFinished = true
                            timer.copy(remainingSeconds = 0, isRunning = false, isFinished = true)
                        } else {
                            timer.copy(remainingSeconds = next)
                        }
                    }
                }
                // The notification rings. This is only for when notifications are blocked.
                if (justFinished && !NotificationManagerCompat.from(app).areNotificationsEnabled()) {
                    try {
                        com.example.alarm.SoundManager.playPreview(app, viewModelScope, "Cosmic Bell", null)
                        com.example.alarm.VibrationHelper.vibratePattern(app, com.example.data.model.VibrationPattern.HEARTBEAT)
                    } catch (_: Exception) {}
                }
            }
        }
    }

    fun addTimer(label: String, totalSeconds: Long) {
        val safeSeconds = totalSeconds.coerceAtLeast(1L)
        val newTimer = ChronosTimer(
            label = label.ifBlank { "Timer" },
            totalSeconds = safeSeconds,
            remainingSeconds = safeSeconds,
            isRunning = false,
            isFinished = false
        )
        setTimers(listOf(newTimer) + _timers.value)
    }

    fun renameTimer(id: String, newName: String) {
        setTimers(_timers.value.map { timer ->
            if (timer.id == id) timer.copy(label = newName.ifBlank { "Timer" }) else timer
        })
    }

    fun startPauseTimer(id: String) {
        setTimers(_timers.value.map { timer ->
            if (timer.id == id) {
                if (timer.isFinished) {
                    timer.copy(remainingSeconds = timer.totalSeconds, isRunning = true, isFinished = false)
                } else {
                    timer.copy(isRunning = !timer.isRunning)
                }
            } else {
                timer
            }
        })
    }

    fun startAllTimers() {
        setTimers(_timers.value.map { timer ->
            if (!timer.isRunning && !timer.isFinished && timer.remainingSeconds > 0) {
                timer.copy(isRunning = true)
            } else if (timer.isFinished) {
                timer.copy(remainingSeconds = timer.totalSeconds, isRunning = true, isFinished = false)
            } else {
                timer
            }
        })
    }

    fun pauseAllTimers() {
        setTimers(_timers.value.map { timer ->
            if (timer.isRunning) timer.copy(isRunning = false) else timer
        })
    }

    fun resetAllTimers() {
        setTimers(_timers.value.map { timer ->
            timer.copy(remainingSeconds = timer.totalSeconds, isRunning = false, isFinished = false)
        })
    }

    fun resetTimer(id: String) {
        setTimers(_timers.value.map { timer ->
            if (timer.id == id) {
                timer.copy(remainingSeconds = timer.totalSeconds, isRunning = false, isFinished = false)
            } else {
                timer
            }
        })
    }

    fun deleteTimer(id: String) {
        setTimers(_timers.value.filter { it.id != id })
    }

    fun addTimeToTimer(id: String, extraSeconds: Long) {
        setTimers(_timers.value.map { timer ->
            if (timer.id == id) {
                val newRemaining = (timer.remainingSeconds + extraSeconds).coerceAtLeast(0L)
                val newTotal = (timer.totalSeconds + extraSeconds).coerceAtLeast(newRemaining)
                timer.copy(remainingSeconds = newRemaining, totalSeconds = newTotal, isFinished = false)
            } else {
                timer
            }
        })
    }

    fun updateTimer(id: String, newLabel: String, newTotalSeconds: Long) {
        val safeSeconds = newTotalSeconds.coerceAtLeast(1L)
        setTimers(_timers.value.map { timer ->
            if (timer.id == id) {
                timer.copy(
                    label = newLabel.ifBlank { timer.label },
                    totalSeconds = safeSeconds,
                    remainingSeconds = safeSeconds,
                    isRunning = false,
                    isFinished = false
                )
            } else {
                timer
            }
        })
    }

    companion object {
        private const val DUPLICATE_SAVE_WINDOW_MS = 2_000L
    }
}
