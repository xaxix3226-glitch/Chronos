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
import com.example.MainActivity
import com.example.data.model.Alarm
import com.example.data.model.AlarmEventType
import com.example.data.model.AlarmLog
import com.example.data.model.AlarmMode
import com.example.data.model.ChallengeType
import com.example.widget.ChronosAlarmWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmService : Service() {
    companion object {
        const val ACTION_START_ALARM = "com.aistudio.chronosclock.ACTION_START_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.aistudio.chronosclock.ACTION_SNOOZE_ALARM"
        const val ACTION_DISMISS_ALARM = "com.aistudio.chronosclock.ACTION_DISMISS_ALARM"
        const val CHANNEL_ID = "chronos_alarm_channel"
        const val MISSED_CHANNEL_ID = "chronos_missed_alarm_channel"
        const val NOTIFICATION_ID = 1001
        const val SNOOZE_NOTIFICATION_ID_BASE = 2000
        const val MISSED_NOTIFICATION_ID_BASE = 3000

        private fun snoozeNotificationId(alarmId: Long): Int {
            return SNOOZE_NOTIFICATION_ID_BASE + (alarmId.coerceAtLeast(0L) % 10000L).toInt()
        }

        private fun missedNotificationId(alarmId: Long): Int {
            return MISSED_NOTIFICATION_ID_BASE + (alarmId.coerceAtLeast(0L) % 10000L).toInt()
        }

        @Volatile
        var currentRingingAlarm: Alarm? = null
            private set

        @Volatile
        var isCurrentRingWakeCheck: Boolean = false
            private set
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var ringTimeoutJob: Job? = null
    private var maxVolumeEnforceJob: Job? = null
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
        val missedRepeatCount = intent.getIntExtra(AlarmScheduler.EXTRA_MISSED_REPEAT_COUNT, 0)
        val isWakeCheck = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_WAKE_CHECK, false)
        val wakeCheckCount = intent.getIntExtra(AlarmScheduler.EXTRA_WAKE_CHECK_COUNT, 0)

        when (action) {
            ACTION_START_ALARM -> handleStartAlarm(alarmId, missedRepeatCount, isWakeCheck, wakeCheckCount)
            ACTION_SNOOZE_ALARM -> handleSnooze(alarmId, snoozeMinutes)
            ACTION_DISMISS_ALARM -> handleDismiss(alarmId)
        }
        return START_NOT_STICKY
    }

    private fun handleStartAlarm(
        alarmId: Long,
        missedRepeatCount: Int,
        isWakeCheck: Boolean,
        wakeCheckCount: Int
    ) {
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
            SunriseActivity.cancelNotification(applicationContext, targetAlarm.id)
            isCurrentRingWakeCheck = isWakeCheck
            cancelSnoozeNotification(targetAlarm.id)
            cancelMissedNotification(targetAlarm.id)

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

            val notification = buildAlarmNotification(targetAlarm, isWakeCheck)
            startForeground(NOTIFICATION_ID, notification)

            val isGuaranteed = !isWakeCheck && targetAlarm.alarmMode == AlarmMode.GUARANTEED
            val fadeDuration = if (isWakeCheck) 60 else targetAlarm.gradualDurationSeconds.coerceIn(10, 1800)

            SoundManager.playAlarmSound(
                context = applicationContext,
                scope = serviceScope,
                soundTitle = targetAlarm.soundTitle,
                soundUri = targetAlarm.soundUri,
                gradualVolume = if (isWakeCheck) true else if (isGuaranteed) false else targetAlarm.gradualVolume,
                startVolume = if (isWakeCheck) 0.12f else if (isGuaranteed) 1.0f else targetAlarm.startVolume.coerceIn(0.05f, 1.0f),
                maxVolume = if (isWakeCheck) 0.60f else if (isGuaranteed) 1.0f else targetAlarm.maxVolume,
                gradualDurationSeconds = fadeDuration,
                overrideSilentAndDnd = if (isWakeCheck) false else if (isGuaranteed) true else targetAlarm.overrideSilentAndDnd
            )

            maxVolumeEnforceJob?.cancel()
            if (isGuaranteed) {
                SoundManager.enforceAudibleAlarmVolume(applicationContext)
                maxVolumeEnforceJob = serviceScope.launch {
                    while (isActive) {
                        delay(1500L)
                        SoundManager.enforceAudibleAlarmVolume(applicationContext)
                    }
                }
            }

            if (targetAlarm.vibrate) {
                VibrationHelper.vibratePattern(applicationContext, targetAlarm.vibrationPattern)
            }

            launchRingingActivity(targetAlarm, isWakeCheck)

            ringTimeoutJob?.cancel()
            if (isWakeCheck) {
                // If nothing is pressed within 2 minutes, ring again, at most 2 more times
                ringTimeoutJob = serviceScope.launch {
                    delay(AlarmScheduler.WAKE_CHECK_RING_TIMEOUT_MS)
                    handleWakeCheckTimeout(targetAlarm.id, wakeCheckCount)
                }
            } else {
                // Ring duration timeout: if unattended until ringDurationMinutes elapses, mark as MISSED
                val ringMinutes = targetAlarm.ringDurationMinutes.coerceAtLeast(1)
                ringTimeoutJob = serviceScope.launch {
                    delay(ringMinutes * 60 * 1000L)
                    handleMissed(targetAlarm, missedRepeatCount)
                }
            }
        }
    }

    private fun handleWakeCheckTimeout(alarmId: Long, currentCount: Int) {
        SoundManager.stopAlarmSound()
        VibrationHelper.stopVibration(applicationContext)
        ringTimeoutJob?.cancel()
        maxVolumeEnforceJob?.cancel()

        if (alarmId > 0 && currentCount < AlarmScheduler.MAX_WAKE_CHECK_REPEATS) {
            AlarmScheduler.scheduleWakeCheck(
                context = applicationContext,
                alarmId = alarmId,
                delayMinutes = 2,
                wakeCheckCount = currentCount + 1
            )
        }

        currentRingingAlarm = null
        isCurrentRingWakeCheck = false
        stopWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleMissed(alarm: Alarm, missedRepeatCount: Int) {
        val alarmName = alarm.name.ifBlank { "Alarm" }
        val formattedTime = alarm.getFormattedTime()

        SoundManager.stopAlarmSound()
        VibrationHelper.stopVibration(applicationContext)
        ringTimeoutJob?.cancel()
        maxVolumeEnforceJob?.cancel()

        showMissedNotification(alarm.id, alarmName, formattedTime)

        val willRepeat = alarm.id > 0 &&
            alarm.missedRepeatMinutes > 0 &&
            missedRepeatCount < AlarmScheduler.MAX_MISSED_REPEATS

        if (willRepeat) {
            AlarmScheduler.scheduleMissedRepeat(
                context = applicationContext,
                alarmId = alarm.id,
                delayMinutes = alarm.missedRepeatMinutes,
                nextRepeatCount = missedRepeatCount + 1
            )
        }

        serviceScope.launch(Dispatchers.IO) {
            val app = applicationContext as? ChronosApp
            if (app != null) {
                app.database.alarmLogDao().insertLog(
                    AlarmLog(
                        alarmId = alarm.id,
                        alarmName = alarmName,
                        eventType = AlarmEventType.MISSED,
                        details = if (willRepeat) {
                            "Missed at $formattedTime; re-ringing in ${alarm.missedRepeatMinutes} min (${missedRepeatCount + 1}/${AlarmScheduler.MAX_MISSED_REPEATS})"
                        } else {
                            "Missed at $formattedTime"
                        }
                    )
                )
                if (!willRepeat && alarm.id > 0) {
                    val stored = app.database.alarmDao().getAlarmById(alarm.id)
                    if (stored != null && stored.isOnceOnly()) {
                        app.database.alarmDao().setAlarmEnabled(alarm.id, false)
                    }
                }
            }
        }

        currentRingingAlarm = null
        isCurrentRingWakeCheck = false
        ChronosAlarmWidget.updateAllAsync(applicationContext)
        stopWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleSnooze(alarmId: Long, snoozeMinutes: Int) {
        val safeSnoozeMinutes = snoozeMinutes.coerceAtLeast(1)
        val canDismissFreely =
            (currentRingingAlarm?.dismissChallenge() ?: ChallengeType.NONE) == ChallengeType.NONE
        val alarmName = currentRingingAlarm?.name?.ifBlank { "Alarm" } ?: "Alarm"

        SoundManager.stopAlarmSound()
        VibrationHelper.stopVibration(applicationContext)
        ringTimeoutJob?.cancel()
        maxVolumeEnforceJob?.cancel()

        if (alarmId > 0) {
            AlarmScheduler.cancelMissedRepeat(applicationContext, alarmId)
            AlarmScheduler.scheduleSnooze(applicationContext, alarmId, safeSnoozeMinutes)
        }

        val snoozeUntilMillis = System.currentTimeMillis() + (safeSnoozeMinutes * 60 * 1000L)
        showSnoozedNotification(alarmId, alarmName, snoozeUntilMillis, canDismissFreely)

        serviceScope.launch(Dispatchers.IO) {
            val app = applicationContext as? ChronosApp
            app?.database?.alarmLogDao()?.insertLog(
                AlarmLog(
                    alarmId = alarmId,
                    alarmName = alarmName,
                    eventType = AlarmEventType.SNOOZED,
                    details = "Snoozed for $safeSnoozeMinutes minutes"
                )
            )
        }

        currentRingingAlarm = null
        stopWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handleDismiss(alarmId: Long) {
        val wasWakeCheck = isCurrentRingWakeCheck
        val dismissedAlarm = currentRingingAlarm
        isCurrentRingWakeCheck = false

        SoundManager.stopAlarmSound()
        VibrationHelper.stopVibration(applicationContext)
        ringTimeoutJob?.cancel()
        maxVolumeEnforceJob?.cancel()
        cancelSnoozeNotification(alarmId)
        cancelMissedNotification(alarmId)
        if (alarmId > 0) {
            AlarmScheduler.cancelMissedRepeat(applicationContext, alarmId)
            AlarmScheduler.cancelWakeCheck(applicationContext, alarmId)
        }

        val wakeCheckMinutes = if (!wasWakeCheck && alarmId > 0) {
            getSharedPreferences("chronos_user_prefs", Context.MODE_PRIVATE)
                .getInt("key_wake_check_minutes", 0)
        } else {
            0
        }

        serviceScope.launch(Dispatchers.IO) {
            val app = applicationContext as? ChronosApp
            var scheduleFollowUpWakeCheck = false
            if (alarmId > 0 && app != null) {
                val alarm = app.database.alarmDao().getAlarmById(alarmId)
                if (alarm != null) {
                    val group = alarm.groupId?.let { app.database.alarmGroupDao().getGroupById(it) }
                    val isDayOff = group != null && (!group.isEnabled || group.isSnoozedForToday)
                    val isSkipped = AlarmSkipStore.getSkippedMillis(applicationContext, alarmId) != null
                    if (!wasWakeCheck && !isDayOff && !isSkipped && wakeCheckMinutes > 0) {
                        scheduleFollowUpWakeCheck = true
                    }

                    if (!wasWakeCheck) {
                        if (alarm.isOnceOnly()) {
                            app.database.alarmDao().setAlarmEnabled(alarmId, false)
                        } else {
                            // Re-schedule next repeating occurrence
                            AlarmScheduler.scheduleAlarm(applicationContext, alarm)
                        }
                    }
                }
            }
            if (scheduleFollowUpWakeCheck) {
                AlarmScheduler.scheduleWakeCheck(
                    context = applicationContext,
                    alarmId = alarmId,
                    delayMinutes = wakeCheckMinutes,
                    wakeCheckCount = 0
                )
            }
            app?.database?.alarmLogDao()?.insertLog(
                AlarmLog(
                    alarmId = alarmId,
                    alarmName = dismissedAlarm?.name ?: "Alarm",
                    eventType = AlarmEventType.DISMISSED,
                    details = if (wasWakeCheck) "Wake check confirmed (I'm up)" else "Dismissed successfully"
                )
            )
            ChronosAlarmWidget.updateAllNow(applicationContext)
        }

        currentRingingAlarm = null
        stopWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun launchRingingActivity(alarm: Alarm, isWakeCheck: Boolean) {
        val ringingIntent = Intent(applicationContext, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmScheduler.EXTRA_IS_WAKE_CHECK, isWakeCheck)
        }
        startActivity(ringingIntent)
    }

    private fun buildAlarmNotification(alarm: Alarm, isWakeCheck: Boolean): Notification {
        val fullScreenIntent = Intent(applicationContext, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmScheduler.EXTRA_IS_WAKE_CHECK, isWakeCheck)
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

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (isWakeCheck) "Are you up?" else alarm.name.ifBlank { "Alarm" })
            .setContentText(if (isWakeCheck) "Tap I'm up to stop" else "Ringing • ${alarm.getFormattedTime()}")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)

        // Tapping the notification always leads back to the ringing screen
        builder.setContentIntent(fullScreenPendingIntent)

        if (!isWakeCheck && alarm.alarmMode != AlarmMode.GUARANTEED && alarm.alarmMode != AlarmMode.CHALLENGE_SNOOZE) {
            builder.addAction(
                android.R.drawable.ic_lock_idle_alarm,
                "Snooze (${alarm.autoSnoozeIntervalMinutes}m)",
                snoozePendingIntent
            )
        }

        // No shortcut around a challenge from the notification shade
        if (isWakeCheck || alarm.dismissChallenge() == ChallengeType.NONE) {
            builder.addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                if (isWakeCheck) "I'm up" else "Dismiss",
                dismissPendingIntent
            )
        }

        return builder.build()
    }

    private fun showSnoozedNotification(
        alarmId: Long,
        alarmName: String,
        snoozeUntilMillis: Long,
        canDismissFreely: Boolean
    ) {
        val formattedTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(snoozeUntilMillis))
        val dismissIntent = Intent(applicationContext, AlarmReceiver::class.java).apply {
            action = AlarmScheduler.ACTION_DISMISS_ALARM
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            (alarmId + 400000).toInt(),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(alarmName)
            .setContentText("Snoozed until $formattedTime")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .apply {
                if (canDismissFreely) {
                    addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismissPendingIntent)
                }
            }
            .build()

        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(snoozeNotificationId(alarmId), notification)
        } catch (e: SecurityException) {
            Log.w("AlarmService", "Could not post snoozed notification", e)
        }
    }

    private fun showMissedNotification(alarmId: Long, alarmName: String, formattedTime: String) {
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            applicationContext,
            (alarmId + 600000).toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, MISSED_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Missed alarm: $alarmName $formattedTime")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .build()

        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(missedNotificationId(alarmId), notification)
        } catch (e: SecurityException) {
            Log.w("AlarmService", "Could not post missed alarm notification", e)
        }
    }

    private fun cancelMissedNotification(alarmId: Long) {
        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.cancel(missedNotificationId(alarmId))
        } catch (_: Exception) {}
    }

    private fun cancelSnoozeNotification(alarmId: Long) {
        try {
            val manager = getSystemService(NotificationManager::class.java)
            manager.cancel(snoozeNotificationId(alarmId))
        } catch (_: Exception) {}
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
            val manager = getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Chronos Alarm Ringing",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High priority alarm sound & full screen notification"
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)

            val missedChannel = NotificationChannel(
                MISSED_CHANNEL_ID,
                "Missed Alarms",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifications shown when an alarm rings out without being answered"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(missedChannel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ringTimeoutJob?.cancel()
        maxVolumeEnforceJob?.cancel()
        stopWakeLock()
    }
}
