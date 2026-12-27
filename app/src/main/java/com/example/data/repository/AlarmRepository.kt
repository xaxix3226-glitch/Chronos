package com.example.data.repository

import android.content.Context
import com.example.alarm.AlarmScheduler
import com.example.alarm.AlarmSkipStore
import com.example.alarm.GroupResetReceiver
import com.example.data.db.AlarmDao
import com.example.data.db.AlarmGroupDao
import com.example.data.db.AlarmLogDao
import com.example.data.model.Alarm
import com.example.data.model.AlarmEventType
import com.example.data.model.AlarmGroup
import com.example.data.model.AlarmMode
import com.example.data.model.ChallengeType
import com.example.data.model.AlarmLog
import com.example.widget.ChronosAlarmWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.Calendar

data class NextAlarmInfo(
    val alarm: Alarm,
    val triggerAtMillis: Long
)

class AlarmRepository(
    private val context: Context,
    private val alarmDao: AlarmDao,
    private val groupDao: AlarmGroupDao,
    private val logDao: AlarmLogDao
) {
    val allAlarms: Flow<List<Alarm>> = alarmDao.getAllAlarms()
    val activeAlarms: Flow<List<Alarm>> = alarmDao.getActiveAlarms()
    val allGroups: Flow<List<AlarmGroup>> = groupDao.getAllGroups()
    val allLogs: Flow<List<AlarmLog>> = logDao.getAllLogs()

    suspend fun saveAlarm(alarm: Alarm): Long = withContext(Dispatchers.IO) {
        val insertedId = alarmDao.insertAlarm(alarm)
        val targetAlarm = if (alarm.id == 0L) alarm.copy(id = insertedId) else alarm
        AlarmSkipStore.clearSkipped(context, targetAlarm.id)

        if (targetAlarm.isEnabled) {
            val group = targetAlarm.groupId?.let { groupDao.getGroupById(it) }
            val isGroupBlocked = group != null && (!group.isEnabled || group.isSnoozedForToday)
            if (!isGroupBlocked) {
                AlarmScheduler.scheduleAlarm(context, targetAlarm)
            }
        } else {
            AlarmScheduler.cancelAlarm(context, targetAlarm.id)
        }
        ChronosAlarmWidget.updateAllNow(context)
        insertedId
    }

    suspend fun deleteAlarm(alarm: Alarm) = withContext(Dispatchers.IO) {
        AlarmSkipStore.clearSkipped(context, alarm.id)
        AlarmScheduler.cancelAlarm(context, alarm.id)
        alarmDao.deleteAlarm(alarm)
        ChronosAlarmWidget.updateAllNow(context)
    }

    suspend fun toggleAlarm(id: Long, isEnabled: Boolean) = withContext(Dispatchers.IO) {
        alarmDao.setAlarmEnabled(id, isEnabled)
        AlarmSkipStore.clearSkipped(context, id)
        val alarm = alarmDao.getAlarmById(id) ?: return@withContext
        if (isEnabled) {
            val group = alarm.groupId?.let { groupDao.getGroupById(it) }
            val isGroupBlocked = group != null && (!group.isEnabled || group.isSnoozedForToday)
            if (!isGroupBlocked) {
                AlarmScheduler.scheduleAlarm(context, alarm.copy(isEnabled = true))
            }
        } else {
            AlarmScheduler.cancelAlarm(context, id)
        }
        ChronosAlarmWidget.updateAllNow(context)
    }

    suspend fun skipNextAlarm(alarmId: Long) = withContext(Dispatchers.IO) {
        val alarm = alarmDao.getAlarmById(alarmId) ?: return@withContext
        val now = System.currentTimeMillis()
        val existingSkip = AlarmSkipStore.getSkippedMillis(context, alarmId)?.takeIf { it > now }
        val nextTrigger = AlarmScheduler.calculateNextTriggerTime(alarm, existingSkip) ?: return@withContext

        if (alarm.isOnceOnly() || alarm.specificDateMillis != null) {
            alarmDao.setAlarmEnabled(alarmId, false)
            AlarmSkipStore.clearSkipped(context, alarmId)
            AlarmScheduler.cancelAlarm(context, alarmId)
        } else {
            AlarmSkipStore.setSkippedMillis(context, alarmId, nextTrigger)
            AlarmScheduler.cancelMissedRepeat(context, alarmId)
            AlarmScheduler.cancelWakeCheck(context, alarmId)
            AlarmScheduler.scheduleAlarm(context, alarm)
        }

        try {
            logDao.insertLog(
                AlarmLog(
                    alarmId = alarmId,
                    alarmName = alarm.name,
                    eventType = AlarmEventType.DISMISSED,
                    details = "Skipped next occurrence"
                )
            )
        } catch (_: Exception) {}

        ChronosAlarmWidget.updateAllNow(context)
    }

    suspend fun findNextActiveAlarm(): NextAlarmInfo? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val alarms = alarmDao.getAllAlarms().first()
        val groups = groupDao.getAllGroupsList().associateBy { it.id }

        alarms
            .filter { it.isEnabled }
            .filter { alarm ->
                val group = alarm.groupId?.let { groups[it] }
                if (group == null) {
                    true
                } else {
                    val isSnoozed = group.isSnoozedForToday &&
                        (group.snoozedUntilTimestamp == 0L || now <= group.snoozedUntilTimestamp)
                    group.isEnabled && !isSnoozed
                }
            }
            .mapNotNull { alarm ->
                val skipped = AlarmSkipStore.getSkippedMillis(context, alarm.id)?.takeIf { it > now }
                val trigger = AlarmScheduler.calculateNextTriggerTime(alarm, skipped)
                if (trigger != null && trigger > now) NextAlarmInfo(alarm, trigger) else null
            }
            .minByOrNull { it.triggerAtMillis }
    }

    suspend fun toggleGroup(groupId: Long, isEnabled: Boolean) = withContext(Dispatchers.IO) {
        groupDao.setGroupEnabled(groupId, isEnabled)
        alarmDao.setGroupAlarmsEnabled(groupId, isEnabled)
        val memberAlarms = alarmDao.getAlarmsListByGroupId(groupId)
        for (alarm in memberAlarms) {
            if (isEnabled) {
                val group = groupDao.getGroupById(groupId)
                if (group?.isSnoozedForToday != true) {
                    AlarmScheduler.scheduleAlarm(context, alarm.copy(isEnabled = true))
                }
            } else {
                AlarmScheduler.cancelAlarm(context, alarm.id)
            }
        }
        ChronosAlarmWidget.updateAllNow(context)
    }

    suspend fun saveGroup(group: AlarmGroup, applyToExistingAlarms: Boolean = false): Long = withContext(Dispatchers.IO) {
        val insertedId = groupDao.insertGroup(group)
        val targetGroupId = if (group.id == 0L) insertedId else group.id

        if (applyToExistingAlarms) {
            val memberAlarms = alarmDao.getAlarmsListByGroupId(targetGroupId)
            for (alarm in memberAlarms) {
                val updated = alarm.copy(
                    soundTitle = group.defaultSoundTitle ?: alarm.soundTitle,
                    soundUri = group.defaultSoundUri ?: alarm.soundUri,
                    challengeType = group.groupChallengeType,
                    challengeDifficulty = group.groupChallengeDifficulty,
                    alarmMode = when {
                        group.groupChallengeType != ChallengeType.NONE && alarm.alarmMode == AlarmMode.NORMAL ->
                            AlarmMode.CHALLENGE_DISMISSAL
                        group.groupChallengeType == ChallengeType.NONE &&
                            (alarm.alarmMode == AlarmMode.CHALLENGE_DISMISSAL ||
                                alarm.alarmMode == AlarmMode.CHALLENGE_SNOOZE) -> AlarmMode.NORMAL
                        else -> alarm.alarmMode
                    }
                )
                alarmDao.updateAlarm(updated)
                if (updated.isEnabled && !group.isSnoozedForToday && group.isEnabled) {
                    AlarmScheduler.scheduleAlarm(context, updated)
                }
            }
        }
        ChronosAlarmWidget.updateAllNow(context)
        targetGroupId
    }

    suspend fun snoozeGroupForToday(groupId: Long, snooze: Boolean) = withContext(Dispatchers.IO) {
        val group = groupDao.getGroupById(groupId) ?: return@withContext
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val endOfDay = calendar.timeInMillis
        val updatedGroup = group.copy(
            isSnoozedForToday = snooze,
            snoozedUntilTimestamp = if (snooze) endOfDay else 0L
        )
        groupDao.updateGroup(updatedGroup)

        if (snooze) {
            val resetAtMillis = GroupResetReceiver.nextMidnightMillis(endOfDay)
            GroupResetReceiver.scheduleGroupReset(context, groupId, resetAtMillis)
        } else {
            GroupResetReceiver.cancelGroupReset(context, groupId)
        }

        val memberAlarms = alarmDao.getAlarmsListByGroupId(groupId)
        for (alarm in memberAlarms) {
            if (snooze) {
                AlarmScheduler.cancelAlarm(context, alarm.id)
            } else {
                if (alarm.isEnabled && group.isEnabled) {
                    AlarmScheduler.scheduleAlarm(context, alarm)
                }
            }
        }
        ChronosAlarmWidget.updateAllNow(context)
    }

    suspend fun takeDayOffTomorrow(groupId: Long) = withContext(Dispatchers.IO) {
        val group = groupDao.getGroupById(groupId) ?: return@withContext
        val endOfTomorrow = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val updatedGroup = group.copy(
            isSnoozedForToday = true,
            snoozedUntilTimestamp = endOfTomorrow
        )
        groupDao.updateGroup(updatedGroup)

        val resetAtMillis = GroupResetReceiver.nextMidnightMillis(endOfTomorrow)
        GroupResetReceiver.scheduleGroupReset(context, groupId, resetAtMillis)

        val memberAlarms = alarmDao.getAlarmsListByGroupId(groupId)
        for (alarm in memberAlarms) {
            AlarmScheduler.cancelAlarm(context, alarm.id)
        }
        ChronosAlarmWidget.updateAllNow(context)
    }

    suspend fun checkAndResetExpiredGroupSnoozes() = withContext(Dispatchers.IO) {
        val groups = groupDao.getAllGroupsList()
        val now = System.currentTimeMillis()
        for (group in groups) {
            if (group.isSnoozedForToday && group.snoozedUntilTimestamp > 0L && now > group.snoozedUntilTimestamp) {
                val resetGroup = group.copy(isSnoozedForToday = false, snoozedUntilTimestamp = 0L)
                groupDao.updateGroup(resetGroup)
                if (resetGroup.isEnabled) {
                    val alarms = alarmDao.getAlarmsListByGroupId(resetGroup.id)
                    for (alarm in alarms) {
                        if (alarm.isEnabled) {
                            AlarmScheduler.scheduleAlarm(context, alarm)
                        }
                    }
                }
            }
        }
        ChronosAlarmWidget.updateAllNow(context)
    }

    suspend fun deleteGroup(groupId: Long, deleteMemberAlarms: Boolean = false) = withContext(Dispatchers.IO) {
        if (deleteMemberAlarms) {
            val memberAlarms = alarmDao.getAlarmsListByGroupId(groupId)
            for (alarm in memberAlarms) {
                AlarmScheduler.cancelAlarm(context, alarm.id)
            }
            alarmDao.deleteAlarmsByGroupId(groupId)
        } else {
            alarmDao.clearGroupIdFromAlarms(groupId)
        }
        groupDao.deleteGroupById(groupId)
        ChronosAlarmWidget.updateAllNow(context)
    }

    suspend fun moveAlarmToGroup(alarmId: Long, newGroupId: Long?) = withContext(Dispatchers.IO) {
        alarmDao.updateAlarmGroup(alarmId, newGroupId)
    }

    suspend fun clearLogs() = withContext(Dispatchers.IO) {
        logDao.clearLogs()
    }
}
