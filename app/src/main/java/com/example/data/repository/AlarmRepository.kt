package com.example.data.repository

import android.content.Context
import com.example.alarm.AlarmScheduler
import com.example.data.db.AlarmDao
import com.example.data.db.AlarmGroupDao
import com.example.data.db.AlarmLogDao
import com.example.data.model.Alarm
import com.example.data.model.AlarmGroup
import com.example.data.model.AlarmLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Calendar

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

        if (targetAlarm.isEnabled) {
            val group = targetAlarm.groupId?.let { groupDao.getGroupById(it) }
            val isGroupBlocked = group != null && (!group.isEnabled || group.isSnoozedForToday)
            if (!isGroupBlocked) {
                AlarmScheduler.scheduleAlarm(context, targetAlarm)
            }
        } else {
            AlarmScheduler.cancelAlarm(context, targetAlarm.id)
        }
        insertedId
    }

    suspend fun deleteAlarm(alarm: Alarm) = withContext(Dispatchers.IO) {
        AlarmScheduler.cancelAlarm(context, alarm.id)
        alarmDao.deleteAlarm(alarm)
    }

    suspend fun toggleAlarm(id: Long, isEnabled: Boolean) = withContext(Dispatchers.IO) {
        alarmDao.setAlarmEnabled(id, isEnabled)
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
                    challengeDifficulty = group.groupChallengeDifficulty
                )
                alarmDao.updateAlarm(updated)
                if (updated.isEnabled && !group.isSnoozedForToday && group.isEnabled) {
                    AlarmScheduler.scheduleAlarm(context, updated)
                }
            }
        }
        targetGroupId
    }

    suspend fun snoozeGroupForToday(groupId: Long, snooze: Boolean) = withContext(Dispatchers.IO) {
        val group = groupDao.getGroupById(groupId) ?: return@withContext
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }
        val endOfDay = calendar.timeInMillis
        val updatedGroup = group.copy(
            isSnoozedForToday = snooze,
            snoozedUntilTimestamp = if (snooze) endOfDay else 0L
        )
        groupDao.updateGroup(updatedGroup)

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
    }

    suspend fun moveAlarmToGroup(alarmId: Long, newGroupId: Long?) = withContext(Dispatchers.IO) {
        alarmDao.updateAlarmGroup(alarmId, newGroupId)
    }

    suspend fun clearLogs() = withContext(Dispatchers.IO) {
        logDao.clearLogs()
    }
}
