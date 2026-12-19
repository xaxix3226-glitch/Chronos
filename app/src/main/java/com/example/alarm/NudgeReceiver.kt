package com.example.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.ChronosApp
import com.example.MainActivity
import com.example.data.model.Alarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class NudgeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as? ChronosApp ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_EVENING_NUDGE -> {
                        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        val enabled = prefs.getBoolean(KEY_NUDGE_ENABLED, false)
                        if (enabled) {
                            val hour = prefs.getInt(KEY_NUDGE_HOUR, DEFAULT_HOUR)
                            val minute = prefs.getInt(KEY_NUDGE_MINUTE, DEFAULT_MINUTE)
                            scheduleDailyNudge(context, hour, minute)
                            postTomorrowGroupNudges(context, app)
                        }
                    }
                    ACTION_TAKE_DAY_OFF_TOMORROW -> {
                        val groupId = intent.getLongExtra(EXTRA_GROUP_ID, -1L)
                        if (groupId > 0L) {
                            cancelNudgeNotification(context, groupId)
                            app.repository.takeDayOffTomorrow(groupId)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling nudge action $action", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun postTomorrowGroupNudges(context: Context, app: ChronosApp) {
        ensureNotificationChannel(context)
        val groups = app.database.alarmGroupDao().getAllGroupsList()
        val now = Calendar.getInstance()
        val tomorrowStart = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tomorrowEnd = Calendar.getInstance().apply {
            timeInMillis = tomorrowStart.timeInMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val tomorrowDayOfWeek = tomorrowStart.get(Calendar.DAY_OF_WEEK)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val use24Hour = prefs.getBoolean("key_use_24_hour", false)

        for (group in groups) {
            if (!group.isEnabled) continue
            // Skip groups already set to take tomorrow off
            if (group.isSnoozedForToday && group.snoozedUntilTimestamp >= tomorrowStart.timeInMillis) {
                continue
            }

            val groupAlarms = app.database.alarmDao().getAlarmsListByGroupId(group.id)
            val earliestTomorrow = groupAlarms
                .filter { it.isEnabled }
                .mapNotNull { alarm ->
                    tomorrowTriggerTimeOrNull(context, alarm, now.timeInMillis, tomorrowStart.timeInMillis, tomorrowEnd.timeInMillis, tomorrowDayOfWeek)
                }
                .minByOrNull { it.first }

            if (earliestTomorrow != null) {
                val alarm = earliestTomorrow.second
                val timeLabel = formatShortTime(alarm.hour, alarm.minute, use24Hour)
                postGroupNudgeNotification(context, group.id, group.name, timeLabel)
            }
        }
    }

    private fun tomorrowTriggerTimeOrNull(
        context: Context,
        alarm: Alarm,
        nowMillis: Long,
        tomorrowStartMillis: Long,
        tomorrowEndMillis: Long,
        tomorrowDayOfWeek: Int
    ): Pair<Long, Alarm>? {
        val skipped = AlarmSkipStore.getSkippedMillis(context, alarm.id)?.takeIf { it > nowMillis }
        val trigger = AlarmScheduler.calculateNextTriggerTime(alarm, skipped) ?: return null
        if (trigger in tomorrowStartMillis..tomorrowEndMillis) {
            return trigger to alarm
        }
        if (alarm.daysOfWeek.contains(tomorrowDayOfWeek)) {
            val candidate = Calendar.getInstance().apply {
                timeInMillis = tomorrowStartMillis
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            if (skipped == null || kotlin.math.abs(candidate - skipped) >= 60_000L) {
                return candidate to alarm
            }
        }
        return null
    }

    private fun formatShortTime(hour: Int, minute: Int, use24Hour: Boolean): String {
        return if (use24Hour) {
            String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
        } else {
            val displayHour = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            String.format(Locale.getDefault(), "%d:%02d", displayHour, minute)
        }
    }

    private fun postGroupNudgeNotification(
        context: Context,
        groupId: Long,
        groupName: String,
        timeLabel: String
    ) {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            (NUDGE_OPEN_OFFSET + groupId).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dayOffIntent = Intent(context, NudgeReceiver::class.java).apply {
            action = ACTION_TAKE_DAY_OFF_TOMORROW
            putExtra(EXTRA_GROUP_ID, groupId)
        }
        val dayOffPending = PendingIntent.getBroadcast(
            context,
            (NUDGE_DAY_OFF_OFFSET + groupId).toInt(),
            dayOffIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, NUDGE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$groupName ring at $timeLabel tomorrow")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .addAction(0, "Take day off", dayOffPending)
            .build()

        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.notify(notificationId(groupId), notification)
        } catch (e: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS denied; skipping nudge for $groupName", e)
        }
    }

    private fun cancelNudgeNotification(context: Context, groupId: Long) {
        try {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.cancel(notificationId(groupId))
        } catch (_: Exception) {}
    }

    companion object {
        private const val TAG = "NudgeReceiver"
        const val PREFS_NAME = "chronos_user_prefs"
        const val KEY_NUDGE_ENABLED = "key_evening_nudge_enabled"
        const val KEY_NUDGE_HOUR = "key_evening_nudge_hour"
        const val KEY_NUDGE_MINUTE = "key_evening_nudge_minute"
        const val DEFAULT_HOUR = 20
        const val DEFAULT_MINUTE = 0

        const val ACTION_EVENING_NUDGE = "com.aistudio.chronosclock.ACTION_EVENING_NUDGE"
        const val ACTION_TAKE_DAY_OFF_TOMORROW = "com.aistudio.chronosclock.ACTION_TAKE_DAY_OFF_TOMORROW"
        const val EXTRA_GROUP_ID = "extra_group_id"
        const val NUDGE_CHANNEL_ID = "chronos_nudge_channel"

        private const val NUDGE_REQUEST_CODE = 950001
        private const val NUDGE_OPEN_OFFSET = 951000
        private const val NUDGE_DAY_OFF_OFFSET = 952000
        private const val NOTIFICATION_ID_BASE = 4000

        private fun notificationId(groupId: Long): Int {
            return NOTIFICATION_ID_BASE + (groupId.coerceAtLeast(0L) % 10000L).toInt()
        }

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java)
                val channel = NotificationChannel(
                    NUDGE_CHANNEL_ID,
                    "Day-off Reminders",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Evening reminders before group alarms ring tomorrow"
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun scheduleDailyNudge(context: Context, hour: Int, minute: Int) {
            ensureNotificationChannel(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val nextTrigger = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                set(Calendar.MINUTE, minute.coerceIn(0, 59))
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }.timeInMillis

            val intent = Intent(context, NudgeReceiver::class.java).apply {
                action = ACTION_EVENING_NUDGE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                NUDGE_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        nextTrigger,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, nextTrigger, pendingIntent)
                }
                Log.d(TAG, "Scheduled evening nudge at $hour:${String.format("%02d", minute)} ($nextTrigger)")
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pendingIntent)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, nextTrigger, pendingIntent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule evening nudge", e)
            }
        }

        fun cancelDailyNudge(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, NudgeReceiver::class.java).apply {
                action = ACTION_EVENING_NUDGE
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                NUDGE_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
