package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        Log.d("AlarmReceiver", "Received intent: ${intent.action}, alarmId: $alarmId")

        when (intent.action) {
            AlarmScheduler.ACTION_TRIGGER_ALARM -> {
                // The early sunrise trigger is light only. The alarm rings at its own time.
                if (intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SUNRISE, false)) {
                    val targetMillis = intent.getLongExtra(AlarmScheduler.EXTRA_TARGET_MILLIS, 0L)
                    SunriseActivity.showNotification(context, alarmId, targetMillis)
                    return
                }
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_START_ALARM
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_IS_SUNRISE, intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_SUNRISE, false))
                    putExtra(AlarmScheduler.EXTRA_TARGET_MILLIS, intent.getLongExtra(AlarmScheduler.EXTRA_TARGET_MILLIS, 0L))
                    putExtra(AlarmScheduler.EXTRA_MISSED_REPEAT_COUNT, intent.getIntExtra(AlarmScheduler.EXTRA_MISSED_REPEAT_COUNT, 0))
                    putExtra(AlarmScheduler.EXTRA_IS_WAKE_CHECK, intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_WAKE_CHECK, false))
                    putExtra(AlarmScheduler.EXTRA_WAKE_CHECK_COUNT, intent.getIntExtra(AlarmScheduler.EXTRA_WAKE_CHECK_COUNT, 0))
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }
            AlarmScheduler.ACTION_SNOOZE_ALARM -> {
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_SNOOZE_ALARM
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 5))
                }
                context.startService(serviceIntent)
            }
            AlarmScheduler.ACTION_DISMISS_ALARM -> {
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    action = AlarmService.ACTION_DISMISS_ALARM
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                }
                context.startService(serviceIntent)
            }
        }
    }
}
