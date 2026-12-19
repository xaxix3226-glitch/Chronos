package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.ChronosApp
import com.example.widget.ChronosAlarmWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Calendar

class GroupResetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val groupId = intent?.getLongExtra(EXTRA_GROUP_ID, -1L) ?: -1L
        Log.d(TAG, "Received group reset broadcast: action=${intent?.action}, groupId=$groupId")

        val app = context.applicationContext as? ChronosApp ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.repository.checkAndResetExpiredGroupSnoozes()
                ChronosAlarmWidget.updateAllNow(context)
                scheduleMidnightWidgetRefresh(context)
            } catch (e: Exception) {
                Log.e(TAG, "Error resetting expired group snoozes", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "GroupResetReceiver"
        const val ACTION_RESET_GROUP_SNOOZE = "com.aistudio.chronosclock.ACTION_RESET_GROUP_SNOOZE"
        const val ACTION_REFRESH_WIDGET_MIDNIGHT = "com.aistudio.chronosclock.ACTION_REFRESH_WIDGET_MIDNIGHT"
        const val EXTRA_GROUP_ID = "extra_group_id"
        private const val REQUEST_CODE_OFFSET = 900000
        private const val MIDNIGHT_WIDGET_REQUEST_CODE = 909999

        fun nextMidnightMillis(referenceMillis: Long = System.currentTimeMillis()): Long {
            return Calendar.getInstance().apply {
                timeInMillis = referenceMillis
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 5)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        fun scheduleGroupReset(context: Context, groupId: Long, triggerAtMillis: Long) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, GroupResetReceiver::class.java).apply {
                action = ACTION_RESET_GROUP_SNOOZE
                putExtra(EXTRA_GROUP_ID, groupId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                (REQUEST_CODE_OFFSET + groupId).toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
                Log.d(TAG, "Scheduled midnight reset for group $groupId at $triggerAtMillis")
            } catch (e: SecurityException) {
                Log.w(TAG, "Exact alarm permission denied; falling back for group $groupId", e)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule midnight reset for group $groupId", e)
            }
        }

        fun cancelGroupReset(context: Context, groupId: Long) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, GroupResetReceiver::class.java).apply {
                action = ACTION_RESET_GROUP_SNOOZE
                putExtra(EXTRA_GROUP_ID, groupId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                (REQUEST_CODE_OFFSET + groupId).toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d(TAG, "Cancelled midnight reset for group $groupId")
        }

        fun scheduleMidnightWidgetRefresh(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val triggerAtMillis = nextMidnightMillis()
            val intent = Intent(context, GroupResetReceiver::class.java).apply {
                action = ACTION_REFRESH_WIDGET_MIDNIGHT
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                MIDNIGHT_WIDGET_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                } else {
                    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to schedule midnight widget refresh", e)
            }
        }
    }
}
