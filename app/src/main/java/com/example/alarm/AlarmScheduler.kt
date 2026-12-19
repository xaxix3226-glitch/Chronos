package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.model.Alarm
import java.util.Calendar

object AlarmScheduler {
    const val ACTION_TRIGGER_ALARM = "com.aistudio.chronosclock.ACTION_TRIGGER_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.aistudio.chronosclock.ACTION_SNOOZE_ALARM"
    const val ACTION_DISMISS_ALARM = "com.aistudio.chronosclock.ACTION_DISMISS_ALARM"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_IS_SUNRISE = "extra_is_sunrise"
    const val EXTRA_TARGET_MILLIS = "extra_target_millis"

    fun calculateNextTriggerTime(alarm: Alarm): Long? {
        val now = Calendar.getInstance()

        // 1. Calendar Date-specific alarm
        if (alarm.specificDateMillis != null) {
            val target = Calendar.getInstance().apply {
                timeInMillis = alarm.specificDateMillis
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return if (target.timeInMillis > now.timeInMillis) target.timeInMillis else null
        }

        // 2. Once-only alarm
        if (alarm.isOnceOnly()) {
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (target.timeInMillis <= now.timeInMillis) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis
        }

        // 3. Repeating alarm
        var minTriggerTime: Long = Long.MAX_VALUE
        for (dayOfWeek in alarm.daysOfWeek) {
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val currentDay = now.get(Calendar.DAY_OF_WEEK)
            var daysToAdd = (dayOfWeek - currentDay + 7) % 7
            if (daysToAdd == 0 && target.timeInMillis <= now.timeInMillis) {
                daysToAdd = 7
            }
            target.add(Calendar.DAY_OF_YEAR, daysToAdd)
            if (target.timeInMillis < minTriggerTime) {
                minTriggerTime = target.timeInMillis
            }
        }
        return if (minTriggerTime != Long.MAX_VALUE) minTriggerTime else null
    }

    fun scheduleAlarm(context: Context, alarm: Alarm) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (!alarm.isEnabled) {
            cancelAlarm(context, alarm.id)
            return
        }

        val targetTime = calculateNextTriggerTime(alarm) ?: run {
            cancelAlarm(context, alarm.id)
            return
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_IS_SUNRISE, false)
            putExtra(EXTRA_TARGET_MILLIS, targetTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val showIntent = Intent(context, AlarmRingingActivity::class.java).apply {
                    putExtra(EXTRA_ALARM_ID, alarm.id)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val showPendingIntent = PendingIntent.getActivity(
                    context,
                    (alarm.id + 100000).toInt(),
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val alarmClockInfo = AlarmManager.AlarmClockInfo(targetTime, showPendingIntent)
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, targetTime, pendingIntent)
            }
        } catch (e: Exception) {
            Log.e("AlarmScheduler", "Failed to schedule alarm", e)
        }
        // Schedule Pre-Alarm Gentle Sunrise if enabled (slowly increases screen brightness before audio alarm triggers)
        if (alarm.sunriseEnabled) {
            val sunriseLeadMillis = alarm.sunriseDurationMinutes * 60 * 1000L
            val sunriseTime = targetTime - sunriseLeadMillis
            if (sunriseTime > System.currentTimeMillis()) {
                val sunriseIntent = Intent(context, AlarmReceiver::class.java).apply {
                    action = ACTION_TRIGGER_ALARM
                    putExtra(EXTRA_ALARM_ID, alarm.id)
                    putExtra(EXTRA_IS_SUNRISE, true)
                    putExtra(EXTRA_TARGET_MILLIS, targetTime)
                }
                val sunrisePendingIntent = PendingIntent.getBroadcast(
                    context,
                    (alarm.id + 500000).toInt(),
                    sunriseIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, sunriseTime, sunrisePendingIntent)
                    } else {
                        alarmManager.setExact(AlarmManager.RTC_WAKEUP, sunriseTime, sunrisePendingIntent)
                    }
                    Log.d("AlarmScheduler", "Scheduled gentle sunrise pre-alarm for ${alarm.name} at $sunriseTime")
                } catch (e: Exception) {
                    Log.w("AlarmScheduler", "Failed to schedule pre-alarm sunrise", e)
                }
            }
        }
    }

    fun scheduleSnooze(context: Context, alarmId: Long, snoozeMinutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerTime = System.currentTimeMillis() + (snoozeMinutes * 60 * 1000L)

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_IS_SUNRISE, false)
            putExtra(EXTRA_TARGET_MILLIS, triggerTime)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val showIntent = Intent(context, AlarmRingingActivity::class.java).apply {
                    putExtra(EXTRA_ALARM_ID, alarmId)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val showPendingIntent = PendingIntent.getActivity(
                    context,
                    (alarmId + 100000).toInt(),
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerTime, showPendingIntent), pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
        } catch (e: Exception) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        }
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)

        val sunrisePendingIntent = PendingIntent.getBroadcast(
            context,
            (alarmId + 500000).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(sunrisePendingIntent)
    }
}
