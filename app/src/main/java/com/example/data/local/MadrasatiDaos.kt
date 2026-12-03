package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM parent_accounts LIMIT 1")
    fun observeParentAccount(): Flow<ParentAccountEntity?>

    @Query("SELECT * FROM parent_accounts LIMIT 1")
    suspend fun getParentAccountOnce(): ParentAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParentAccount(parent: ParentAccountEntity)

    @Query("SELECT * FROM child_profiles ORDER BY gradeNumber ASC, name ASC")
    fun observeAllChildren(): Flow<List<ChildProfileEntity>>

    @Query("SELECT * FROM child_profiles WHERE id = :childId")
    fun observeChild(childId: String): Flow<ChildProfileEntity?>

    @Query("SELECT * FROM child_profiles WHERE id = :childId")
    suspend fun getChildOnce(childId: String): ChildProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChild(child: ChildProfileEntity)

    @Query("DELETE FROM child_profiles WHERE id = :childId")
    suspend fun deleteChild(childId: String)

    @Query("UPDATE child_profiles SET totalStars = totalStars + :delta, syncStatus = :syncStatus, updatedAt = :updatedAt WHERE id = :childId")
    suspend fun addStarsToChild(childId: String, delta: Int, syncStatus: SyncStatus, updatedAt: Long)
}

@Dao
interface CurriculumDao {
    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun countSubjects(): Int

    @Query("SELECT COUNT(*) FROM activities")
    suspend fun countActivities(): Int

    @Query("SELECT COUNT(*) FROM exam_blueprints")
    suspend fun countExamBlueprints(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Query("SELECT * FROM subjects WHERE gradeNumber = :gradeNumber ORDER BY displayOrder ASC")
    fun observeSubjectsForGrade(gradeNumber: Int): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE id = :subjectId")
    fun observeSubject(subjectId: String): Flow<SubjectEntity?>

    @Query("SELECT * FROM subjects ORDER BY gradeNumber ASC, displayOrder ASC")
    fun observeAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM units WHERE subjectId = :subjectId AND semester = :semester ORDER BY unitNumber ASC")
    fun observeUnits(subjectId: String, semester: Int): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units WHERE gradeNumber = :gradeNumber ORDER BY semester ASC, unitNumber ASC")
    fun observeUnitsForGrade(gradeNumber: Int): Flow<List<UnitEntity>>

    @Query("SELECT * FROM units ORDER BY gradeNumber ASC, semester ASC, unitNumber ASC")
    suspend fun getAllUnitsOnce(): List<UnitEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnits(units: List<UnitEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUnit(unit: UnitEntity)

    @Query("DELETE FROM units WHERE id = :unitId")
    suspend fun deleteUnit(unitId: String)

    @Query("SELECT * FROM lessons WHERE subjectId = :subjectId AND semester = :semester ORDER BY lessonOrder ASC")
    fun observeLessonsForSubjectSemester(subjectId: String, semester: Int): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE gradeNumber = :gradeNumber ORDER BY semester ASC, lessonOrder ASC")
    fun observeLessonsForGrade(gradeNumber: Int): Flow<List<LessonEntity>>

    @Query("SELECT * FROM lessons WHERE id = :lessonId")
    fun observeLesson(lessonId: String): Flow<LessonEntity?>

    @Query("SELECT * FROM lessons WHERE id = :lessonId")
    suspend fun getLessonOnce(lessonId: String): LessonEntity?

    @Query("SELECT * FROM lessons ORDER BY gradeNumber ASC, semester ASC, lessonOrder ASC")
    suspend fun getAllLessonsOnce(): List<LessonEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessons(lessons: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLesson(lesson: LessonEntity)

    @Query("DELETE FROM lessons WHERE id = :lessonId")
    suspend fun deleteLesson(lessonId: String)

    @Query("UPDATE lessons SET isAvailableOffline = :offline, updatedAt = :updatedAt WHERE id = :lessonId")
    suspend fun updateLessonOfflineFlag(lessonId: String, offline: Boolean, updatedAt: Long)

    // Activities & Practice Exercises
    @Query("SELECT * FROM activities WHERE lessonId = :lessonId ORDER BY activityOrder ASC")
    fun observeActivitiesForLesson(lessonId: String): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE gradeNumber = :gradeNumber ORDER BY semester ASC, activityOrder ASC")
    fun observeActivitiesForGrade(gradeNumber: Int): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities ORDER BY gradeNumber ASC, semester ASC, activityOrder ASC")
    suspend fun getAllActivitiesOnce(): List<ActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivities(activities: List<ActivityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE id = :activityId")
    suspend fun deleteActivity(activityId: String)

    // Questions
    @Query("SELECT * FROM questions WHERE lessonId = :lessonId ORDER BY difficulty ASC")
    fun observeQuestionsForLesson(lessonId: String): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions WHERE lessonId = :lessonId")
    suspend fun getQuestionsForLessonOnce(lessonId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId AND semester = :semester")
    suspend fun getQuestionsForSubjectSemesterOnce(subjectId: String, semester: Int): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE gradeNumber = :gradeNumber")
    fun observeQuestionsForGrade(gradeNumber: Int): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions")
    suspend fun getAllQuestionsOnce(): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestion(question: QuestionEntity)

    @Query("DELETE FROM questions WHERE id = :questionId")
    suspend fun deleteQuestion(questionId: String)

    // Comprehensive Exam Blueprints
    @Query("SELECT * FROM exam_blueprints WHERE subjectId = :subjectId AND semester = :semester LIMIT 1")
    fun observeExamBlueprint(subjectId: String, semester: Int): Flow<ExamBlueprintEntity?>

    @Query("SELECT * FROM exam_blueprints WHERE gradeNumber = :gradeNumber")
    fun observeExamBlueprintsForGrade(gradeNumber: Int): Flow<List<ExamBlueprintEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamBlueprints(blueprints: List<ExamBlueprintEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamBlueprint(blueprint: ExamBlueprintEntity)
}

@Dao
interface ExamAndProgressDao {
    @Query("SELECT * FROM lesson_progress WHERE childId = :childId")
    fun observeProgressForChild(childId: String): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(progress: LessonProgressEntity)

    @Query("SELECT * FROM activity_completions WHERE childId = :childId")
    fun observeActivityCompletionsForChild(childId: String): Flow<List<ActivityCompletionEntity>>

    @Query("SELECT * FROM activity_completions")
    fun observeAllActivityCompletions(): Flow<List<ActivityCompletionEntity>>

    @Query("SELECT * FROM lesson_progress")
    fun observeAllLessonProgress(): Flow<List<LessonProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivityCompletion(completion: ActivityCompletionEntity)

    @Query("SELECT * FROM exam_attempts WHERE childId = :childId ORDER BY completedAt DESC")
    fun observeExamAttemptsForChild(childId: String): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts ORDER BY completedAt DESC")
    fun observeAllExamAttempts(): Flow<List<ExamAttemptEntity>>

    @Query("SELECT * FROM exam_attempts WHERE id = :attemptId")
    fun observeExamAttempt(attemptId: String): Flow<ExamAttemptEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamAttempt(attempt: ExamAttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExamAnswerDetails(details: List<ExamAnswerDetailEntity>)

    @Query("SELECT * FROM exam_answer_details WHERE attemptId = :attemptId")
    fun observeAnswerDetailsForAttempt(attemptId: String): Flow<List<ExamAnswerDetailEntity>>

    @Query("UPDATE exam_attempts SET syncStatus = :status WHERE id = :attemptId")
    suspend fun updateAttemptSyncStatus(attemptId: String, status: SyncStatus)
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue ORDER BY createdAt DESC")
    fun observeSyncQueue(): Flow<List<SyncQueueEntity>>

    @Query("SELECT * FROM sync_queue WHERE status != :syncedStatus ORDER BY createdAt ASC")
    suspend fun getPendingItems(syncedStatus: SyncStatus = SyncStatus.SYNCED): List<SyncQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = :status, attemptCount = attemptCount + 1, lastError = :error WHERE id = :id")
    suspend fun updateQueueItemStatus(id: String, status: SyncStatus, error: String?)

    @Query("DELETE FROM sync_queue WHERE status = :syncedStatus")
    suspend fun clearSynced(syncedStatus: SyncStatus = SyncStatus.SYNCED)
}
