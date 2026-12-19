package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AlarmEventType(val displayName: String, val iconName: String) {
    TRIGGERED("Rung", "ALARM"),
    DISMISSED("Dismissed", "CHECK"),
    SNOOZED("Snoozed", "SNOOZE"),
    AUTO_SNOOZED("Auto-Snoozed", "REPEAT"),
    BATTERY_WARNING("Low Battery Alarm Guard", "BATTERY"),
    CHALLENGE_COMPLETED("Challenge Completed", "BRAIN"),
    MISSED("Missed", "MISSED")
}

@Entity(tableName = "alarm_logs")
data class AlarmLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val alarmId: Long,
    val alarmName: String,
    val eventType: AlarmEventType,
    val timestamp: Long = System.currentTimeMillis(),
    val details: String = ""
)
