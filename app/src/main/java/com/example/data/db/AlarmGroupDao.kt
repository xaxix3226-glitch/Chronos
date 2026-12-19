package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AlarmGroup
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmGroupDao {
    @Query("SELECT * FROM alarm_groups ORDER BY createdAt ASC")
    fun getAllGroups(): Flow<List<AlarmGroup>>

    @Query("SELECT * FROM alarm_groups")
    suspend fun getAllGroupsList(): List<AlarmGroup>

    @Query("SELECT * FROM alarm_groups WHERE id = :id LIMIT 1")
    suspend fun getGroupById(id: Long): AlarmGroup?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: AlarmGroup): Long

    @Update
    suspend fun updateGroup(group: AlarmGroup)

    @Query("UPDATE alarm_groups SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun setGroupEnabled(id: Long, isEnabled: Boolean)

    @Delete
    suspend fun deleteGroup(group: AlarmGroup)

    @Query("DELETE FROM alarm_groups WHERE id = :id")
    suspend fun deleteGroupById(id: Long)

    @Query("DELETE FROM alarm_groups")
    suspend fun deleteAllGroups()
}
