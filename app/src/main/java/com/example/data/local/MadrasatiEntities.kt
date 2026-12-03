package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.domain.model.ActivityType
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.QuestionType
import com.example.domain.model.SyncStatus
import com.example.domain.model.VerificationStatus

@Entity(tableName = "parent_accounts")
data class ParentAccountEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val email: String,
    val pinHash: String,
    val updatedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC
)

@Entity(tableName = "child_profiles")
data class ChildProfileEntity(
    @PrimaryKey val id: String,
    val parentId: String,
    val name: String,
    val gradeNumber: Int,
    val avatarId: String,
    val totalStars: Int = 0,
    val updatedAt: Long,
    val remoteId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String,
    val gradeNumber: Int,
    val nameAr: String,
    val code: String,
    val descriptionAr: String,
    val displayOrder: Int
)

@Entity(tableName = "units")
data class UnitEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val gradeNumber: Int,
    val semester: Int,
    val unitNumber: Int,
    val titleAr: String,
    val descriptionAr: String,
    val verificationStatus: VerificationStatus,
    val sourceReference: String,
    val updatedAt: Long,
    val remoteId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey val id: String,
    val unitId: String,
    val subjectId: String,
    val gradeNumber: Int,
    val semester: Int,
    val lessonOrder: Int,
    val titleAr: String,
    val summaryAr: String,
    val objectivesText: String,
    val contentBodyAr: String,
    val explanationDetailsAr: String = "",
    val keyConceptsAr: String = "",
    val officialSourceRef: String,
    val verificationStatus: VerificationStatus,
    val isAvailableOffline: Boolean = true,
    val curriculumVersion: Int = 1,
    val updatedAt: Long,
    val remoteId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey val id: String,
    val lessonId: String,
    val unitId: String,
    val subjectId: String,
    val gradeNumber: Int,
    val semester: Int,
    val activityOrder: Int,
    val titleAr: String,
    val activityType: ActivityType,
    val instructionsAr: String,
    val exercisePromptAr: String,
    val expectedAnswerHintAr: String,
    val officialSourceRef: String,
    val verificationStatus: VerificationStatus = VerificationStatus.DRAFT,
    val updatedAt: Long,
    val remoteId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

@Entity(tableName = "activity_completions")
data class ActivityCompletionEntity(
    @PrimaryKey val id: String,
    val childId: String,
    val activityId: String,
    val lessonId: String,
    val isCompleted: Boolean,
    val studentResponseAr: String = "",
    val completedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC
)

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val lessonId: String,
    val unitId: String,
    val subjectId: String,
    val gradeNumber: Int,
    val semester: Int,
    val questionTextAr: String,
    val questionType: QuestionType,
    val difficulty: DifficultyLevel,
    val optionA: String,
    val optionB: String,
    val optionC: String = "",
    val optionD: String = "",
    val correctOptionIndex: Int,
    val explanationAr: String,
    val officialSourceRef: String,
    val verificationStatus: VerificationStatus,
    val updatedAt: Long,
    val remoteId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

@Entity(tableName = "exam_blueprints")
data class ExamBlueprintEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val gradeNumber: Int,
    val semester: Int,
    val titleAr: String,
    val descriptionAr: String,
    val durationMinutes: Int = 20,
    val passingScorePercent: Int = 50,
    val questionCountTarget: Int = 10,
    val verificationStatus: VerificationStatus = VerificationStatus.DRAFT,
    val updatedAt: Long
)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val id: String,
    val childId: String,
    val lessonId: String,
    val isCompleted: Boolean,
    val lastStudiedAt: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC
)

@Entity(tableName = "exam_attempts")
data class ExamAttemptEntity(
    @PrimaryKey val id: String,
    val childId: String,
    val subjectId: String,
    val lessonId: String?,
    val unitId: String?,
    val gradeNumber: Int,
    val examTitleAr: String,
    val difficultyFilter: String,
    val isComprehensive: Boolean = false,
    val totalQuestions: Int,
    val correctCount: Int,
    val scorePercent: Int,
    val starsEarned: Int,
    val easyCorrect: Int,
    val easyTotal: Int,
    val mediumCorrect: Int,
    val mediumTotal: Int,
    val hardCorrect: Int,
    val hardTotal: Int,
    val completedAt: Long,
    val remoteId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.PENDING_SYNC
)

@Entity(tableName = "exam_answer_details")
data class ExamAnswerDetailEntity(
    @PrimaryKey val id: String,
    val attemptId: String,
    val questionId: String,
    val questionTextAr: String,
    val selectedIndex: Int,
    val correctIndex: Int,
    val isCorrect: Boolean,
    val difficulty: DifficultyLevel,
    val explanationAr: String
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val entityType: String,
    val entityId: String,
    val operation: String,
    val payloadJson: String,
    val createdAt: Long,
    val attemptCount: Int = 0,
    val lastError: String? = null,
    val status: SyncStatus = SyncStatus.PENDING_SYNC
)
