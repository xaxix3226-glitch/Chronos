package com.example.data.db

import androidx.room.TypeConverter
import com.example.data.model.AlarmEventType
import com.example.data.model.AlarmMode
import com.example.data.model.ChallengeDifficulty
import com.example.data.model.ChallengeType
import com.example.data.model.VibrationPattern
import com.example.data.model.WakeUpTheme

class Converters {
    @TypeConverter
    fun fromIntList(list: List<Int>?): String {
        return list?.joinToString(",") ?: ""
    }

    @TypeConverter
    fun toIntList(data: String?): List<Int> {
        if (data.isNullOrBlank()) return emptyList()
        return data.split(",").mapNotNull { it.trim().toIntOrNull() }
    }

    @TypeConverter
    fun fromAlarmMode(mode: AlarmMode?): String {
        return mode?.name ?: AlarmMode.NORMAL.name
    }

    @TypeConverter
    fun toAlarmMode(name: String?): AlarmMode {
        return try {
            if (name != null) AlarmMode.valueOf(name) else AlarmMode.NORMAL
        } catch (_: Exception) {
            AlarmMode.NORMAL
        }
    }

    @TypeConverter
    fun fromChallengeType(type: ChallengeType?): String {
        return type?.name ?: ChallengeType.NONE.name
    }

    @TypeConverter
    fun toChallengeType(name: String?): ChallengeType {
        return try {
            if (name != null) ChallengeType.valueOf(name) else ChallengeType.NONE
        } catch (_: Exception) {
            ChallengeType.NONE
        }
    }

    @TypeConverter
    fun fromChallengeDifficulty(diff: ChallengeDifficulty?): String {
        return diff?.name ?: ChallengeDifficulty.MEDIUM.name
    }

    @TypeConverter
    fun toChallengeDifficulty(name: String?): ChallengeDifficulty {
        return try {
            if (name != null) ChallengeDifficulty.valueOf(name) else ChallengeDifficulty.MEDIUM
        } catch (_: Exception) {
            ChallengeDifficulty.MEDIUM
        }
    }

    @TypeConverter
    fun fromVibrationPattern(pattern: VibrationPattern?): String {
        return pattern?.name ?: VibrationPattern.HEARTBEAT.name
    }

    @TypeConverter
    fun toVibrationPattern(name: String?): VibrationPattern {
        return try {
            if (name != null) VibrationPattern.valueOf(name) else VibrationPattern.HEARTBEAT
        } catch (_: Exception) {
            VibrationPattern.HEARTBEAT
        }
    }

    @TypeConverter
    fun fromAlarmEventType(type: AlarmEventType?): String {
        return type?.name ?: AlarmEventType.TRIGGERED.name
    }

    @TypeConverter
    fun toAlarmEventType(name: String?): AlarmEventType {
        return try {
            if (name != null) AlarmEventType.valueOf(name) else AlarmEventType.TRIGGERED
        } catch (_: Exception) {
            AlarmEventType.TRIGGERED
        }
    }

    @TypeConverter
    fun fromWakeUpTheme(theme: WakeUpTheme?): String {
        return theme?.name ?: WakeUpTheme.INDIGO_DAWN.name
    }

    @TypeConverter
    fun toWakeUpTheme(name: String?): WakeUpTheme {
        return try {
            if (name != null) WakeUpTheme.valueOf(name) else WakeUpTheme.INDIGO_DAWN
        } catch (_: Exception) {
            WakeUpTheme.INDIGO_DAWN
        }
    }
}
