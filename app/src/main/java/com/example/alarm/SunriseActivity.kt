package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.delay

/** Silent screen that slowly brightens before a sunrise alarm. Tap to close. */
class SunriseActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val targetMillis = intent.getLongExtra(AlarmScheduler.EXTRA_TARGET_MILLIS, 0L)
        val startMillis = System.currentTimeMillis()
        val durationMillis = (targetMillis - startMillis).coerceAtLeast(1L)

        setContent {
            var progress by remember { mutableFloatStateOf(0f) }
            LaunchedEffect(Unit) {
                while (System.currentTimeMillis() < targetMillis) {
                    progress = ((System.currentTimeMillis() - startMillis).toFloat() / durationMillis)
                        .coerceIn(0f, 1f)
                    val attributes = window.attributes
                    attributes.screenBrightness = 0.02f + 0.98f * progress
                    window.attributes = attributes
                    delay(1000L)
                }
                finish()
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(lerp(Color(0xFF12071F), Color(0xFFFFE0A3), progress))
                    .clickable { finish() },
                contentAlignment = Alignment.BottomCenter
            ) {
                Text(text = "Tap to close", color = Color.Gray, fontSize = 14.sp)
            }
        }
    }

    companion object {
        private const val CHANNEL_ID = "chronos_sunrise_channel"

        private fun notificationId(alarmId: Long) = 4000 + (alarmId % 10000L).toInt()

        fun showNotification(context: Context, alarmId: Long, targetMillis: Long) {
            val remaining = targetMillis - System.currentTimeMillis()
            if (remaining <= 0L) return
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Sunrise light", NotificationManager.IMPORTANCE_HIGH)
                    .apply {
                        setSound(null, null)
                        enableVibration(false)
                    }
            )
            val open = PendingIntent.getActivity(
                context,
                (alarmId + 700000).toInt(),
                Intent(context, SunriseActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(AlarmScheduler.EXTRA_TARGET_MILLIS, targetMillis),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Sunrise started")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setContentIntent(open)
                .setFullScreenIntent(open, true)
                .setAutoCancel(true)
                .setTimeoutAfter(remaining)
                .build()
            try {
                manager.notify(notificationId(alarmId), notification)
            } catch (_: SecurityException) {
            }
        }

        fun cancelNotification(context: Context, alarmId: Long) {
            context.getSystemService(NotificationManager::class.java).cancel(notificationId(alarmId))
        }
    }
}
