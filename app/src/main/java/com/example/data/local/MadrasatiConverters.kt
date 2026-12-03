package com.example.data.local

import androidx.room.TypeConverter
import com.example.domain.model.ActivityType
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.QuestionType
import com.example.domain.model.SyncStatus
import com.example.domain.model.VerificationStatus

class MadrasatiConverters {
    @TypeConverter
    fun fromQuestionType(value: QuestionType): String = value.name

    @TypeConverter
    fun toQuestionType(value: String): QuestionType =
        QuestionType.entries.firstOrNull { it.name == value } ?: QuestionType.MULTIPLE_CHOICE

    @TypeConverter
    fun fromDifficultyLevel(value: DifficultyLevel): String = value.name

    @TypeConverter
    fun toDifficultyLevel(value: String): DifficultyLevel =
        DifficultyLevel.entries.firstOrNull { it.name == value } ?: DifficultyLevel.EASY

    @TypeConverter
    fun fromActivityType(value: ActivityType): String = value.name

    @TypeConverter
    fun toActivityType(value: String): ActivityType =
        ActivityType.entries.firstOrNull { it.name == value } ?: ActivityType.INTERACTIVE_DRILL

    @TypeConverter
    fun fromVerificationStatus(value: VerificationStatus): String = value.name

    @TypeConverter
    fun toVerificationStatus(value: String): VerificationStatus =
        VerificationStatus.entries.firstOrNull { it.name == value } ?: VerificationStatus.DRAFT

    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus =
        SyncStatus.entries.firstOrNull { it.name == value } ?: SyncStatus.LOCAL_ONLY
}
