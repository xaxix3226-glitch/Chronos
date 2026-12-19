package com.example.alarm

import android.content.Context

/**
 * Tracks a single skipped next trigger timestamp per alarm so repeating alarms
 * skip only their upcoming occurrence and resume normally afterwards.
 */
object AlarmSkipStore {
    private const val PREFS_NAME = "chronos_user_prefs"
    private const val KEY_PREFIX = "key_skip_alarm_"

    fun getSkippedMillis(context: Context, alarmId: Long): Long? {
        if (alarmId <= 0L) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val value = prefs.getLong("$KEY_PREFIX$alarmId", 0L)
        return if (value > 0L) value else null
    }

    fun setSkippedMillis(context: Context, alarmId: Long, triggerMillis: Long) {
        if (alarmId <= 0L || triggerMillis <= 0L) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong("$KEY_PREFIX$alarmId", triggerMillis)
            .apply()
    }

    fun clearSkipped(context: Context, alarmId: Long) {
        if (alarmId <= 0L) return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("$KEY_PREFIX$alarmId")
            .apply()
    }
}
