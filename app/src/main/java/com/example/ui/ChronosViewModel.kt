package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ChronosApp
import com.example.data.model.Alarm
import com.example.data.model.AlarmGroup
import com.example.data.model.AlarmLog
import com.example.data.model.WorldCity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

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

    val allAlarms: StateFlow<List<Alarm>> = repository.allAlarms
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

    // Default world cities
    private val _worldCities = MutableStateFlow(
        listOf(
            WorldCity("1", "New York", "United States", "America/New_York", isPinned = true),
            WorldCity("2", "London", "United Kingdom", "Europe/London", isPinned = true),
            WorldCity("3", "Tokyo", "Japan", "Asia/Tokyo", isPinned = true),
            WorldCity("4", "Paris", "France", "Europe/Paris"),
            WorldCity("5", "Sydney", "Australia", "Australia/Sydney"),
            WorldCity("6", "Dubai", "United Arab Emirates", "Asia/Dubai"),
            WorldCity("7", "Singapore", "Singapore", "Asia/Singapore"),
            WorldCity("8", "San Francisco", "United States", "America/Los_Angeles")
        )
    )
    val worldCities: StateFlow<List<WorldCity>> = _worldCities.asStateFlow()

    init {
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
        viewModelScope.launch {
            repository.saveGroup(group, applyDefaultsToExistingAlarms)
        }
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

    fun togglePinWorldCity(cityId: String) {
        _worldCities.value = _worldCities.value.map {
            if (it.id == cityId) it.copy(isPinned = !it.isPinned) else it
        }
    }

    // MULTIPLE TIMERS MANAGEMENT
    private fun startTimerTicker() {
        timerTickerJob?.cancel()
        timerTickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1000)
                var justFinished = false
                val updated = _timers.value.map { timer ->
                    if (timer.isRunning && timer.remainingSeconds > 0) {
                        val next = timer.remainingSeconds - 1
                        if (next <= 0) {
                            justFinished = true
                            timer.copy(remainingSeconds = 0, isRunning = false, isFinished = true)
                        } else {
                            timer.copy(remainingSeconds = next)
                        }
                    } else {
                        timer
                    }
                }
                _timers.value = updated
                if (justFinished) {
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
        _timers.value = listOf(newTimer) + _timers.value
    }

    fun renameTimer(id: String, newName: String) {
        _timers.value = _timers.value.map { timer ->
            if (timer.id == id) timer.copy(label = newName.ifBlank { "Timer" }) else timer
        }
    }

    fun startPauseTimer(id: String) {
        _timers.value = _timers.value.map { timer ->
            if (timer.id == id) {
                if (timer.isFinished) {
                    timer.copy(remainingSeconds = timer.totalSeconds, isRunning = true, isFinished = false)
                } else {
                    timer.copy(isRunning = !timer.isRunning)
                }
            } else {
                timer
            }
        }
    }

    fun startAllTimers() {
        _timers.value = _timers.value.map { timer ->
            if (!timer.isRunning && !timer.isFinished && timer.remainingSeconds > 0) {
                timer.copy(isRunning = true)
            } else if (timer.isFinished) {
                timer.copy(remainingSeconds = timer.totalSeconds, isRunning = true, isFinished = false)
            } else {
                timer
            }
        }
    }

    fun pauseAllTimers() {
        _timers.value = _timers.value.map { timer ->
            if (timer.isRunning) timer.copy(isRunning = false) else timer
        }
    }

    fun resetAllTimers() {
        _timers.value = _timers.value.map { timer ->
            timer.copy(remainingSeconds = timer.totalSeconds, isRunning = false, isFinished = false)
        }
    }

    fun resetTimer(id: String) {
        _timers.value = _timers.value.map { timer ->
            if (timer.id == id) {
                timer.copy(remainingSeconds = timer.totalSeconds, isRunning = false, isFinished = false)
            } else {
                timer
            }
        }
    }

    fun deleteTimer(id: String) {
        _timers.value = _timers.value.filter { it.id != id }
    }

    fun addTimeToTimer(id: String, extraSeconds: Long) {
        _timers.value = _timers.value.map { timer ->
            if (timer.id == id) {
                val newRemaining = (timer.remainingSeconds + extraSeconds).coerceAtLeast(0L)
                val newTotal = (timer.totalSeconds + extraSeconds).coerceAtLeast(newRemaining)
                timer.copy(remainingSeconds = newRemaining, totalSeconds = newTotal, isFinished = false)
            } else {
                timer
            }
        }
    }

    fun updateTimer(id: String, newLabel: String, newTotalSeconds: Long) {
        val safeSeconds = newTotalSeconds.coerceAtLeast(1L)
        _timers.value = _timers.value.map { timer ->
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
        }
    }
}
