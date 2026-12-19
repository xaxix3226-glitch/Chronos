package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.ChronosApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Log.d("BootReceiver", "Re-scheduling alarms on action: ${intent?.action}")
        val app = context.applicationContext as? ChronosApp ?: return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Check and reset expired group snoozes
                val groups = app.database.alarmGroupDao().getAllGroupsList()
                val now = System.currentTimeMillis()
                for (group in groups) {
                    if (group.isSnoozedForToday && group.snoozedUntilTimestamp > 0L && now > group.snoozedUntilTimestamp) {
                        app.database.alarmGroupDao().updateGroup(group.copy(isSnoozedForToday = false, snoozedUntilTimestamp = 0L))
                    }
                }

                val activeAlarms = app.database.alarmDao().getAllAlarms()
                // Collect one emission to reschedule
                activeAlarms.collect { alarms ->
                    val refreshedGroups = app.database.alarmGroupDao().getAllGroupsList().associateBy { it.id }
                    for (alarm in alarms) {
                        if (alarm.isEnabled) {
                            val group = alarm.groupId?.let { refreshedGroups[it] }
                            val isGroupBlocked = group != null && (!group.isEnabled || group.isSnoozedForToday)
                            if (!isGroupBlocked) {
                                AlarmScheduler.scheduleAlarm(context, alarm)
                            }
                        }
                    }
                    return@collect
                }
            } catch (e: Exception) {
                Log.e("BootReceiver", "Error re-scheduling alarms", e)
            }
        }
    }
}
