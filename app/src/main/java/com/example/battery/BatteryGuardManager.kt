package com.example.battery

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.BatteryManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.ChronosApp
import com.example.MainActivity
import com.example.alarm.AlarmScheduler
import com.example.data.model.Alarm
import com.example.data.model.AlarmEventType
import com.example.data.model.AlarmLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

data class BatteryInfo(
    val percentage: Int,
    val isCharging: Boolean,
    val statusText: String
)

object BatteryGuardManager {
    const val CHANNEL_ID = "chronos_battery_guard_channel"
    const val NOTIFICATION_ID = 99881
    const val ACTION_BATTERY_ALERT = "com.example.ACTION_BATTERY_ALERT"

    fun getBatteryInfo(context: Context): BatteryInfo {
        val batteryStatus: Intent? = IntentFilter(Intent.ACTION_BATTERY_CHANGED).let { filter ->
            context.registerReceiver(null, filter)
        }

        val level: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) {
            ((level / scale.toFloat()) * 100).toInt()
        } else {
            100
        }

        val status: Int = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging: Boolean = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

        val statusText = when {
            status == BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            status == BatteryManager.BATTERY_STATUS_FULL -> "Fully Charged"
            else -> "Discharging (On Battery)"
        }

        return BatteryInfo(
            percentage = batteryPct,
            isCharging = isCharging,
            statusText = statusText
        )
    }

    /**
     * Active time window: from 6:00 PM (18:00) through the night until 10:00 AM.
     */
    fun isWithinGuardTimeWindow(): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour >= 18 || hour < 10
    }

    /**
     * Checks if there is an active alarm set between now and 10:00 AM next morning,
     * within approximately 1 to 8 hours away.
     */
    fun findUpcomingMorningAlarm(alarms: List<Alarm>): Pair<Alarm, Long>? {
        val now = System.currentTimeMillis()
        var earliest: Pair<Alarm, Long>? = null

        for (alarm in alarms.filter { it.isEnabled }) {
            val nextTrigger = AlarmScheduler.calculateNextTriggerTime(alarm) ?: continue
            val diffMillis = nextTrigger - now
            if (diffMillis > 0 && diffMillis <= 10 * 3600 * 1000L) { // within 10 hours
                val cal = Calendar.getInstance().apply { timeInMillis = nextTrigger }
                val targetHour = cal.get(Calendar.HOUR_OF_DAY)
                // Morning alarm target (between 4:00 AM and 10:30 AM)
                if (targetHour in 4..10) {
                    if (earliest == null || nextTrigger < earliest.second) {
                        earliest = Pair(alarm, nextTrigger)
                    }
                }
            }
        }
        return earliest
    }

    /**
     * Evaluates risk and auto-triggers low-battery alarm alert if:
     * - In active window (6:00 PM - 10:00 AM)
     * - Morning alarm is scheduled (e.g. ~5 hours away)
     * - Phone is not charging and battery <= 20%
     */
    fun checkAndTriggerIfNeeded(
        context: Context,
        scope: CoroutineScope,
        alarms: List<Alarm>,
        forceTest: Boolean = false,
        onTriggered: ((String) -> Unit)? = null
    ) {
        val batteryInfo = getBatteryInfo(context)
        val inWindow = isWithinGuardTimeWindow()
        val morningAlarmPair = findUpcomingMorningAlarm(alarms)

        val targetAlarm = morningAlarmPair?.first ?: alarms.firstOrNull { it.isEnabled }
        val targetMillis = morningAlarmPair?.second ?: (System.currentTimeMillis() + 5 * 3600 * 1000L)
        val hoursRemaining = ((targetMillis - System.currentTimeMillis()) / (3600 * 1000.0)).coerceAtLeast(0.5)
        val hoursFormatted = String.format("%.1f", hoursRemaining)

        val alarmTimeStr = targetAlarm?.getFormattedTime() ?: "07:00 AM"

        val shouldTrigger = forceTest || (
                inWindow &&
                !batteryInfo.isCharging &&
                batteryInfo.percentage <= 20 &&
                morningAlarmPair != null
        )

        if (shouldTrigger) {
            val message = "Recharge phone as your alarm is set for $alarmTimeStr in ~$hoursFormatted hrs and battery is at ${batteryInfo.percentage}%. Connect your charger now so your alarm will still ring!"

            // Launch AlarmService as a real audible alarm so it wakes the user even if they are asleep
            try {
                val serviceIntent = Intent(context, com.example.alarm.AlarmService::class.java).apply {
                    action = com.example.alarm.AlarmService.ACTION_START_ALARM
                    putExtra(com.example.alarm.AlarmScheduler.EXTRA_ALARM_ID, targetAlarm?.id ?: -99L)
                    putExtra("extra_is_battery_guard_trigger", true)
                    putExtra("extra_battery_guard_message", message)
                }
                androidx.core.content.ContextCompat.startForegroundService(context, serviceIntent)
            } catch (e: Exception) {
                Log.e("BatteryGuard", "Failed to start AlarmService foreground alarm, falling back to notification", e)
                triggerBatteryAlarmNotification(context, alarmTimeStr, message)
            }
            onTriggered?.invoke(message)

            // Log event in database without canceling the morning alarm
            scope.launch(Dispatchers.IO) {
                try {
                    val app = context.applicationContext as? ChronosApp
                    app?.database?.alarmLogDao()?.insertLog(
                        AlarmLog(
                            alarmId = targetAlarm?.id ?: 0L,
                            alarmName = targetAlarm?.name ?: "Morning Alarm",
                            eventType = AlarmEventType.BATTERY_WARNING,
                            details = "Low Battery Alarm Triggered: ${batteryInfo.percentage}% battery. Warning sent to recharge phone before $alarmTimeStr."
                        )
                    )
                } catch (e: Exception) {
                    Log.e("BatteryGuard", "Error logging battery alarm trigger", e)
                }
            }
        }
    }

    private fun triggerBatteryAlarmNotification(context: Context, alarmTimeStr: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Low Battery Morning Alarm Guard",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority alerts to recharge phone so morning alarms ring successfully"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 200, 300, 200, 500)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("show_battery_alert_dialog", true)
            putExtra("battery_alert_msg", message)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentTitle("⚠️ Recharge Phone: Alarm at $alarmTimeStr")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setVibrate(longArrayOf(0, 350, 250, 350, 250, 600))
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }
}
