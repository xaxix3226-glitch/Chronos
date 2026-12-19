package com.example.alarm

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.ChronosApp
import com.example.data.model.Alarm
import com.example.data.model.AlarmEventType
import com.example.data.model.AlarmLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlarmService : Service() {
    companion object {
        const val ACTION_START_ALARM = "com.aistudio.chronosclock.ACTION_START_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.aistudio.chronosclock.ACTION_SNOOZE_ALARM"
        const val ACTION_DISMISS_ALARM = "com.aistudio.chronosclock.ACTION_DISMISS_ALARM"
        const val CHANNEL_ID = "chronos_alarm_channel"
        const val NOTIFICATION_ID = 1001

        @Volatile
        var currentRingingAlarm: Alarm? = null
            private set
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var unattendedAutoSnoozeJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY
        val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1L)
        val snoozeMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, 5)

        when (action) {
            ACTION_START_ALARM -> handleStartAlarm(alarmId)
            ACTION_SNOOZE_ALARM -> handleSnooze(alarmId, snoozeMinutes)
            ACTION_DISMISS_ALARM -> handleDismiss(alarmId)
        }
        return START_NOT_STICKY
    }

    private fun handleStartAlarm(alarmId: Long) {
        serviceScope.launch(Dispatchers.IO) {
            val app = applicationContext as? ChronosApp
            val alarm = if (alarmId > 0 && app != null) {
                app.database.alarmDao().getAlarmById(alarmId)
            } else null

            val targetAlarm = alarm ?: Alarm(
                id = if (alarmId > 0) alarmId else 1L,
                name = "Alarm",
                hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY),
                minute = java.util.Calendar.getInstance().get(java.util.Calendar.MINUTE)
            )

            // CRITICAL GROUP SNOOZE CHECK: If group is snoozed for today or disabled, abort immediately!
            if (targetAlarm.groupId != null && app != null) {
                val group = app.database.alarmGroupDao().getGroupById(targetAlarm.groupId)
                if (group != null) {
                    val now = System.currentTimeMillis()
                    val isSnoozed = group.isSnoozedForToday && (group.snoozedUntilTimestamp == 0L || now <= group.snoozedUntilTimestamp)
                    if (isSnoozed || !group.isEnabled) {
                        Log.d("AlarmService", "Alarm ${targetAlarm.name} skipped: group '${group.name}' is snoozed for today (Day Off) or disabled.")
                        try {
                            app.database.alarmLogDao().insertLog(
                                AlarmLog(
                                    alarmId = targetAlarm.id,
                                    alarmName = targetAlarm.name,
                                    eventType = AlarmEventType.DISMISSED,
                                    details = if (isSnoozed) "Silenced for today: Group '${group.name}' was snoozed (Day Off)" else "Silenced: Group '${group.name}' is disabled"
                                )
                            )
                        } catch (_: Exception) {}
                        stopSelf()
                        return@launch
                    }
                }
            }

            currentRingingAlarm = targetAlarm

            // Log event
            try {
                app?.database?.alarmLogDao()?.insertLog(
                    AlarmLog(
                        alarmId = targetAlarm.id,
                        alarmName = targetAlarm.name,
                        eventType = AlarmEventType.TRIGGERED,
                        details = "Triggered at ${targetAlarm.getFormattedTime()} (${targetAlarm.alarmMode.displayName})"
                    )
                )
            } catch (_: Exception) {}

            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            try {
                wakeLock?.release()
                wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "chronos:alarm_service_wakelock").apply {
                    setReferenceCounted(false)
                    acquire(15 * 60 * 1000L)
                }
            } catch (e: Exception) {
                Log.e("AlarmService", "WakeLock acquire error", e)
            }

            val notification = buildAlarmNotification(targetAlarm)
            startForeground(NOTIFICATION_ID, notification)

            val fadeDuration = targetAlarm.gradualDurationSeconds.coerceIn(10, 1800)

            SoundManager.playAlarmSound(
                context = applicationContext,
                scope = serviceScope,
                soundTitle = targetAlarm.soundTitle,
                soundUri = targetAlarm.soundUri,
                gradualVolume = targetAlarm.gradualVolume,
                startVolume = targetAlarm.startVolume.coerceIn(0.05f, 1.0f),
                maxVolume = targetAlarm.maxVolume,
                gradualDurationSeconds = fadeDuration,
                overrideSilentAndDnd = targetAlarm.overrideSilentAndDnd
            )

            if (targetAlarm.vibrate) {
                VibrationHelper.vibratePattern(applicationContext, targetAlarm.vibrationPattern)
            }

            launchRingingActivity(targetAlarm)

            // Unattended auto-snooze timer
            if (targetAlarm.autoSnoozeEnabled) {
                unattendedAutoSnoozeJob?.cancel()
                unattendedAutoSnoozeJob = serviceScope.launch {
                    delay(3 * 60 * 1000L) // 3 minutes unattended -> auto-snooze
                    handleSnooze(targetAlarm.id, targetAlarm.autoSnoozeIntervalMinutes)
                }
            }
        }
    }

    private fun handleSnooze(alarmId: Long, snoozeMinutes: Int) {
        SoundManager.stopAlarmSound()
        VibrationHelper.stopVibration(applicationContext)
        unattendedAutoSnoozeJob?.cancel()

        if (alarmId > 0) {
            AlarmScheduler.scheduleSnooze(applicationContext, alarmId, snoozeMinutes)
        }

        serviceScope.launch(Dispatchers.IO) {
            val app = applicationContext as? ChronosApp
            app?.database?.alarmLogDao()?.insertLog(
                AlarmLog(
                    alarmId = alarmId,
                    alarmName = currentRingingAlarm?.name ?: "Alarm",
                    eventType = AlarmEventType.SNOOZED,
                    details = "Snoozed for $snoozeMinutes minutes"
                )
            )
        }

        currentRingingAlarm = null
        stopWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleDismiss(alarmId: Long) {
        SoundManager.stopAlarmSound()
        VibrationHelper.stopVibration(applicationContext)
        unattendedAutoSnoozeJob?.cancel()

        serviceScope.launch(Dispatchers.IO) {
            val app = applicationContext as? ChronosApp
            if (alarmId > 0 && app != null) {
                val alarm = app.database.alarmDao().getAlarmById(alarmId)
                if (alarm != null) {
                    if (alarm.isOnceOnly()) {
                        app.database.alarmDao().setAlarmEnabled(alarmId, false)
                    } else {
                        // Re-schedule next repeating occurrence
                        AlarmScheduler.scheduleAlarm(applicationContext, alarm)
                    }
                }
            }
            app?.database?.alarmLogDao()?.insertLog(
                AlarmLog(
                    alarmId = alarmId,
                    alarmName = currentRingingAlarm?.name ?: "Alarm",
                    eventType = AlarmEventType.DISMISSED,
                    details = "Dismissed successfully"
                )
            )
        }

        currentRingingAlarm = null
        stopWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun launchRingingActivity(alarm: Alarm) {
        val ringingIntent = Intent(applicationContext, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
        }
        startActivity(ringingIntent)
    }

    private fun buildAlarmNotification(alarm: Alarm): Notification {
        val fullScreenIntent = Intent(applicationContext, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            applicationContext,
            alarm.id.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(applicationContext, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_DISMISS_ALARM
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            (alarm.id + 200000).toInt(),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(applicationContext, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_SNOOZE_ALARM
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmScheduler.EXTRA_SNOOZE_MINUTES, alarm.autoSnoozeIntervalMinutes)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            (alarm.id + 300000).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(alarm.name.ifBlank { "Alarm" })
            .setContentText("Ringing • ${alarm.getFormattedTime()}")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(android.R.drawable.ic_lock_idle_alarm, "Snooze (${alarm.autoSnoozeIntervalMinutes}m)", snoozePendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismissPendingIntent)
            .build()
    }

    private fun stopWakeLock() {
        try {
            wakeLock?.let {
                if (it.isHeld) it.release()
            }
        } catch (_: Exception) {}
        wakeLock = null
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Chronos Alarm Ringing",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High priority alarm sound & full screen notification"
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopWakeLock()
    }
}
