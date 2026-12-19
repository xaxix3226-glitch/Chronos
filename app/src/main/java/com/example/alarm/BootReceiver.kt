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
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Check and reset expired group snoozes, and re-schedule midnight reset for any still snoozed
                val groups = app.database.alarmGroupDao().getAllGroupsList()
                val now = System.currentTimeMillis()
                for (group in groups) {
                    if (group.isSnoozedForToday && group.snoozedUntilTimestamp > 0L && now > group.snoozedUntilTimestamp) {
                        app.database.alarmGroupDao().updateGroup(
                            group.copy(isSnoozedForToday = false, snoozedUntilTimestamp = 0L)
                        )
                    } else if (group.isSnoozedForToday) {
                        val referenceMillis = if (group.snoozedUntilTimestamp > 0L) {
                            group.snoozedUntilTimestamp
                        } else {
                            now
                        }
                        GroupResetReceiver.scheduleGroupReset(
                            context = context,
                            groupId = group.id,
                            triggerAtMillis = GroupResetReceiver.nextMidnightMillis(referenceMillis)
                        )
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

                // Re-schedule daily evening day-off reminder if enabled
                val prefs = context.getSharedPreferences(NudgeReceiver.PREFS_NAME, Context.MODE_PRIVATE)
                if (prefs.getBoolean(NudgeReceiver.KEY_NUDGE_ENABLED, false)) {
                    val hour = prefs.getInt(NudgeReceiver.KEY_NUDGE_HOUR, NudgeReceiver.DEFAULT_HOUR)
                    val minute = prefs.getInt(NudgeReceiver.KEY_NUDGE_MINUTE, NudgeReceiver.DEFAULT_MINUTE)
                    NudgeReceiver.scheduleDailyNudge(context, hour, minute)
                }

                // Schedule midnight widget refresh and refresh immediately
                GroupResetReceiver.scheduleMidnightWidgetRefresh(context)
                com.example.widget.ChronosAlarmWidget.updateAllNow(context)
            } catch (e: Exception) {
                Log.e("BootReceiver", "Error re-scheduling alarms", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
