package com.example.alarm

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import kotlinx.coroutines.flow.MutableSharedFlow

/** Countdown notification and end-of-timer sound that work while the app is in the background. */
class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.data?.schemeSpecificPart ?: return
        val label = intent.getStringExtra(EXTRA_LABEL) ?: "Timer"
        when (intent.action) {
            ACTION_FINISHED -> ring(context, id, label)
            ACTION_CANCEL -> {
                cancel(context, id)
                cancelledFromNotification.tryEmit(id)
            }
            ACTION_STOP -> manager(context).cancel(id, RINGING)
        }
    }

    companion object {
        private const val ACTION_FINISHED = "com.aistudio.chronosclock.TIMER_FINISHED"
        private const val ACTION_CANCEL = "com.aistudio.chronosclock.TIMER_CANCEL"
        private const val ACTION_STOP = "com.aistudio.chronosclock.TIMER_STOP"
        private const val EXTRA_LABEL = "label"
        private const val COUNTDOWN_CHANNEL = "chronos_timer_countdown"
        private const val RINGING_CHANNEL = "chronos_timer_ringing"
        private const val COUNTDOWN = 1
        private const val RINGING = 2
        private const val RING_LIMIT_MS = 60_000L

        /** Ids of timers cancelled from their notification, so the screen can follow. */
        val cancelledFromNotification = MutableSharedFlow<String>(extraBufferCapacity = 16)

        private fun manager(context: Context) =
            context.getSystemService(NotificationManager::class.java)

        private fun broadcast(context: Context, action: String, id: String, label: String): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                id.hashCode(),
                Intent(context, TimerReceiver::class.java)
                    .setAction(action)
                    .setData(Uri.fromParts("timer", id, null))
                    .putExtra(EXTRA_LABEL, label),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
            context,
            800000,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        /** endsAt is on the SystemClock.elapsedRealtime() clock. */
        fun schedule(context: Context, id: String, label: String, endsAt: Long) {
            val alarms = context.getSystemService(AlarmManager::class.java)
            val finished = broadcast(context, ACTION_FINISHED, id, label)
            try {
                alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endsAt, finished)
            } catch (_: SecurityException) {
                alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, endsAt, finished)
            }

            manager(context).cancel(id, RINGING)
            manager(context).createNotificationChannel(
                NotificationChannel(COUNTDOWN_CHANNEL, "Running timers", NotificationManager.IMPORTANCE_LOW)
            )
            val remaining = endsAt - SystemClock.elapsedRealtime()
            val notification = NotificationCompat.Builder(context, COUNTDOWN_CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(label)
                .setWhen(System.currentTimeMillis() + remaining)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setTimeoutAfter(remaining.coerceAtLeast(1L))
                .setOngoing(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openApp(context))
                .addAction(0, "Cancel", broadcast(context, ACTION_CANCEL, id, label))
                .build()
            post(context, id, COUNTDOWN, notification)
        }

        /** Stops the countdown, the pending alarm and any ringing for this timer. */
        fun cancel(context: Context, id: String) {
            context.getSystemService(AlarmManager::class.java)
                .cancel(broadcast(context, ACTION_FINISHED, id, ""))
            manager(context).cancel(id, COUNTDOWN)
            manager(context).cancel(id, RINGING)
        }

        private fun ring(context: Context, id: String, label: String) {
            val channel = NotificationChannel(RINGING_CHANNEL, "Timer finished", NotificationManager.IMPORTANCE_HIGH)
            channel.setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
            )
            channel.enableVibration(true)
            manager(context).createNotificationChannel(channel)
            manager(context).cancel(id, COUNTDOWN)

            val notification = NotificationCompat.Builder(context, RINGING_CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(label)
                .setContentText("Time's up")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openApp(context))
                .setAutoCancel(true)
                .setTimeoutAfter(RING_LIMIT_MS)
                .addAction(0, "Stop", broadcast(context, ACTION_STOP, id, label))
                .build()
            // Keep repeating the sound until it is stopped
            notification.flags = notification.flags or Notification.FLAG_INSISTENT
            post(context, id, RINGING, notification)
        }

        private fun post(context: Context, id: String, kind: Int, notification: Notification) {
            try {
                manager(context).notify(id, kind, notification)
            } catch (_: SecurityException) {
            }
        }
    }
}
