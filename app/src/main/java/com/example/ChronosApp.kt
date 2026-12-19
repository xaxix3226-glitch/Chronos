package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.data.db.AppDatabase
import com.example.data.repository.AlarmRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ChronosApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy { AlarmRepository(this, database.alarmDao(), database.alarmGroupDao(), database.alarmLogDao()) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        applicationScope.launch(Dispatchers.IO) {
            try {
                repository.checkAndResetExpiredGroupSnoozes()
                com.example.alarm.GroupResetReceiver.scheduleMidnightWidgetRefresh(this@ChronosApp)
                val prefs = getSharedPreferences(com.example.alarm.NudgeReceiver.PREFS_NAME, Context.MODE_PRIVATE)
                if (prefs.getBoolean(com.example.alarm.NudgeReceiver.KEY_NUDGE_ENABLED, false)) {
                    val h = prefs.getInt(com.example.alarm.NudgeReceiver.KEY_NUDGE_HOUR, com.example.alarm.NudgeReceiver.DEFAULT_HOUR)
                    val m = prefs.getInt(com.example.alarm.NudgeReceiver.KEY_NUDGE_MINUTE, com.example.alarm.NudgeReceiver.DEFAULT_MINUTE)
                    com.example.alarm.NudgeReceiver.scheduleDailyNudge(this@ChronosApp, h, m)
                }
            } catch (_: Exception) {}
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val alarmChannel = NotificationChannel(
                "chronos_alarm_channel",
                "Alarm Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Wake-up alarms and alerts"
                setBypassDnd(true)
                enableVibration(true)
            }

            val serviceChannel = NotificationChannel(
                "chronos_service_channel",
                "Alarm Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing alarm service"
            }

            manager.createNotificationChannel(alarmChannel)
            manager.createNotificationChannel(serviceChannel)
        }
    }
}
