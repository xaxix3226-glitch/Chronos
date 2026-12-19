package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarm_groups")
data class AlarmGroup(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val isEnabled: Boolean = true,
    val colorHex: String = "#F5A623",
    val iconName: String = "alarm",
    val defaultSoundTitle: String? = null,
    val defaultSoundUri: String? = null,
    val groupChallengeType: ChallengeType = ChallengeType.NONE,
    val groupChallengeDifficulty: ChallengeDifficulty = ChallengeDifficulty.MEDIUM,
    val isSnoozedForToday: Boolean = false,
    val snoozedUntilTimestamp: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
