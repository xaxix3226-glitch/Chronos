package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Alarm
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC")
    fun getAllAlarms(): Flow<List<Alarm>>

    @Query("SELECT * FROM alarms WHERE isEnabled = 1")
    fun getActiveAlarms(): Flow<List<Alarm>>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getAlarmById(id: Long): Alarm?

    @Query("SELECT * FROM alarms WHERE groupId = :groupId")
    fun getAlarmsByGroupId(groupId: Long): Flow<List<Alarm>>

    @Query("SELECT * FROM alarms WHERE groupId = :groupId")
    suspend fun getAlarmsListByGroupId(groupId: Long): List<Alarm>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: Alarm): Long

    @Update
    suspend fun updateAlarm(alarm: Alarm)

    @Delete
    suspend fun deleteAlarm(alarm: Alarm)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteAlarmById(id: Long)

    @Query("UPDATE alarms SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun setAlarmEnabled(id: Long, isEnabled: Boolean)

    @Query("UPDATE alarms SET isEnabled = :isEnabled WHERE groupId = :groupId")
    suspend fun setGroupAlarmsEnabled(groupId: Long, isEnabled: Boolean)

    @Query("DELETE FROM alarms WHERE groupId = :groupId")
    suspend fun deleteAlarmsByGroupId(groupId: Long)

    @Query("UPDATE alarms SET groupId = NULL WHERE groupId = :groupId")
    suspend fun clearGroupIdFromAlarms(groupId: Long)

    @Query("UPDATE alarms SET groupId = :newGroupId WHERE id = :alarmId")
    suspend fun updateAlarmGroup(alarmId: Long, newGroupId: Long?)
}
