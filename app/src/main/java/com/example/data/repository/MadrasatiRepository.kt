package com.example.data.repository

import com.example.data.local.*
import com.example.data.sync.SyncManager
import com.example.domain.grading.ExamGradingEngine
import com.example.domain.grading.GradedExamResult
import com.example.domain.model.ActivityType
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.QuestionType
import com.example.domain.model.SyncStatus
import com.example.domain.model.VerificationStatus
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.util.UUID

class MadrasatiRepository(
    private val accountDao: AccountDao,
    private val curriculumDao: CurriculumDao,
    private val examDao: ExamAndProgressDao,
    private val syncQueueDao: SyncQueueDao,
    private val securePreferences: SecurePreferences,
    private val syncManager: SyncManager
) {
    val preferencesFlow: Flow<AppPreferencesState> = securePreferences.preferencesFlow
    val parentAccountFlow: Flow<ParentAccountEntity?> = accountDao.observeParentAccount()
    val allChildrenFlow: Flow<List<ChildProfileEntity>> = accountDao.observeAllChildren()
    val allSubjectsFlow: Flow<List<SubjectEntity>> = curriculumDao.observeAllSubjects()
    val allExamAttemptsFlow: Flow<List<ExamAttemptEntity>> = examDao.observeAllExamAttempts()
    val allLessonProgressFlow: Flow<List<LessonProgressEntity>> = examDao.observeAllLessonProgress()
    val allActivityCompletionsFlow: Flow<List<ActivityCompletionEntity>> = examDao.observeAllActivityCompletions()
    val syncQueueFlow: Flow<List<SyncQueueEntity>> = syncQueueDao.observeSyncQueue()

    suspend fun initializeSeedData() {
        CurriculumSeedHelper.seedInitialStructureIfNeeded(curriculumDao)
    }

    suspend fun createInitialFamilySetup(
        parentName: String,
        parentEmail: String,
        parentPin: String,
        childName: String,
        childGrade: Int,
        childAvatarId: String
    ): ChildProfileEntity {
        val now = System.currentTimeMillis()
        val pinHash = securePreferences.saveParentPin(parentPin)
        val parentId = UUID.randomUUID().toString()
        val parent = ParentAccountEntity(
            id = parentId,
            fullName = parentName.trim(),
            email = parentEmail.trim(),
            pinHash = pinHash,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING_SYNC
        )
        accountDao.upsertParentAccount(parent)

        val child = ChildProfileEntity(
            id = UUID.randomUUID().toString(),
            parentId = parentId,
            name = childName.trim(),
            gradeNumber = childGrade.coerceIn(1, 6),
            avatarId = childAvatarId,
            totalStars = 0,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING_SYNC
        )
        accountDao.upsertChild(child)
        securePreferences.setActiveChildId(child.id)

        enqueueEntity("CHILD_PROFILE", child.id, "UPSERT", JSONObject().apply {
            put("name", child.name)
            put("gradeNumber", child.gradeNumber)
        }.toString())

        return child
    }

    suspend fun addOrUpdateChild(
        existingId: String?,
        name: String,
        gradeNumber: Int,
        avatarId: String
    ): ChildProfileEntity {
        val parent = accountDao.getParentAccountOnce()
        val existing = existingId?.let { accountDao.getChildOnce(it) }
        val now = System.currentTimeMillis()
        val child = ChildProfileEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            parentId = parent?.id ?: "local_parent",
            name = name.trim(),
            gradeNumber = gradeNumber.coerceIn(1, 6),
            avatarId = avatarId,
            totalStars = existing?.totalStars ?: 0,
            updatedAt = now,
            remoteId = existing?.remoteId,
            syncStatus = SyncStatus.PENDING_SYNC
        )
        accountDao.upsertChild(child)
        if (existing == null) {
            securePreferences.setActiveChildId(child.id)
        }
        enqueueEntity("CHILD_PROFILE", child.id, "UPSERT", JSONObject().apply {
            put("name", child.name)
            put("gradeNumber", child.gradeNumber)
        }.toString())
        return child
    }

    suspend fun deleteChild(childId: String) = accountDao.deleteChild(childId)
    suspend fun setActiveChild(childId: String) = securePreferences.setActiveChildId(childId)
    suspend fun setSelectedSemester(semester: Int) = securePreferences.setSelectedSemester(semester)
    suspend fun verifyParentPin(pin: String): Boolean = securePreferences.verifyParentPin(pin)

    suspend fun updateParentPin(newPin: String) {
        val hash = securePreferences.saveParentPin(newPin)
        val parent = accountDao.getParentAccountOnce()
        if (parent != null) {
            accountDao.upsertParentAccount(parent.copy(pinHash = hash, updatedAt = System.currentTimeMillis()))
        }
    }

    fun observeSubjectsForGrade(gradeNumber: Int): Flow<List<SubjectEntity>> =
        curriculumDao.observeSubjectsForGrade(gradeNumber)

    fun observeSubject(subjectId: String): Flow<SubjectEntity?> =
        curriculumDao.observeSubject(subjectId)

    fun observeUnits(subjectId: String, semester: Int): Flow<List<UnitEntity>> =
        curriculumDao.observeUnits(subjectId, semester)

    fun observeUnitsForGrade(gradeNumber: Int): Flow<List<UnitEntity>> =
        curriculumDao.observeUnitsForGrade(gradeNumber)

    fun observeLessonsForSubjectSemester(subjectId: String, semester: Int): Flow<List<LessonEntity>> =
        curriculumDao.observeLessonsForSubjectSemester(subjectId, semester)

    fun observeLessonsForGrade(gradeNumber: Int): Flow<List<LessonEntity>> =
        curriculumDao.observeLessonsForGrade(gradeNumber)

    fun observeLesson(lessonId: String): Flow<LessonEntity?> =
        curriculumDao.observeLesson(lessonId)

    fun observeActivitiesForLesson(lessonId: String): Flow<List<ActivityEntity>> =
        curriculumDao.observeActivitiesForLesson(lessonId)

    fun observeActivitiesForGrade(gradeNumber: Int): Flow<List<ActivityEntity>> =
        curriculumDao.observeActivitiesForGrade(gradeNumber)

    fun observeQuestionsForLesson(lessonId: String): Flow<List<QuestionEntity>> =
        curriculumDao.observeQuestionsForLesson(lessonId)

    fun observeQuestionsForGrade(gradeNumber: Int): Flow<List<QuestionEntity>> =
        curriculumDao.observeQuestionsForGrade(gradeNumber)

    fun observeExamBlueprintsForGrade(gradeNumber: Int): Flow<List<ExamBlueprintEntity>> =
        curriculumDao.observeExamBlueprintsForGrade(gradeNumber)

    fun observeProgressForChild(childId: String): Flow<List<LessonProgressEntity>> =
        examDao.observeProgressForChild(childId)

    fun observeActivityCompletionsForChild(childId: String): Flow<List<ActivityCompletionEntity>> =
        examDao.observeActivityCompletionsForChild(childId)

    fun observeExamAttemptsForChild(childId: String): Flow<List<ExamAttemptEntity>> =
        examDao.observeExamAttemptsForChild(childId)

    fun observeExamAttempt(attemptId: String): Flow<ExamAttemptEntity?> =
        examDao.observeExamAttempt(attemptId)

    fun observeAnswerDetailsForAttempt(attemptId: String): Flow<List<ExamAnswerDetailEntity>> =
        examDao.observeAnswerDetailsForAttempt(attemptId)

    suspend fun markLessonStudied(childId: String, lessonId: String, completed: Boolean) {
        examDao.upsertLessonProgress(
            LessonProgressEntity(
                id = "${childId}_${lessonId}",
                childId = childId,
                lessonId = lessonId,
                isCompleted = completed,
                lastStudiedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING_SYNC
            )
        )
    }

    suspend fun saveActivityCompletion(
        childId: String,
        activityId: String,
        lessonId: String,
        completed: Boolean,
        studentNote: String
    ) {
        examDao.upsertActivityCompletion(
            ActivityCompletionEntity(
                id = "${childId}_${activityId}",
                childId = childId,
                activityId = activityId,
                lessonId = lessonId,
                isCompleted = completed,
                studentResponseAr = studentNote.trim(),
                completedAt = System.currentTimeMillis(),
                syncStatus = SyncStatus.PENDING_SYNC
            )
        )
    }

    suspend fun toggleLessonOfflineAvailability(lessonId: String, availableOffline: Boolean) {
        curriculumDao.updateLessonOfflineFlag(lessonId, availableOffline, System.currentTimeMillis())
    }

    suspend fun loadQuestionsForExam(
        lessonId: String?,
        subjectId: String,
        semester: Int,
        difficultyFilter: String,
        isComprehensive: Boolean = false
    ): List<QuestionEntity> {
        val base = if (!lessonId.isNullOrBlank() && !isComprehensive) {
            curriculumDao.getQuestionsForLessonOnce(lessonId)
        } else {
            curriculumDao.getQuestionsForSubjectSemesterOnce(subjectId, semester)
        }
        val filtered = when (difficultyFilter) {
            DifficultyLevel.EASY.name -> base.filter { it.difficulty == DifficultyLevel.EASY }
            DifficultyLevel.MEDIUM.name -> base.filter { it.difficulty == DifficultyLevel.MEDIUM }
            DifficultyLevel.HARD.name -> base.filter { it.difficulty == DifficultyLevel.HARD }
            else -> base
        }
        return if (isComprehensive) filtered.sortedBy { it.difficulty.ordinal } else filtered
    }

    suspend fun submitAndGradeExam(
        childId: String,
        subjectId: String,
        lessonId: String?,
        unitId: String?,
        gradeNumber: Int,
        examTitleAr: String,
        difficultyFilter: String,
        isComprehensive: Boolean,
        questions: List<QuestionEntity>,
        selectedAnswers: Map<String, Int>
    ): GradedExamResult {
        val result = ExamGradingEngine.gradeExam(
            childId = childId,
            subjectId = subjectId,
            lessonId = lessonId,
            unitId = unitId,
            gradeNumber = gradeNumber,
            examTitleAr = examTitleAr,
            difficultyFilter = difficultyFilter,
            isComprehensive = isComprehensive,
            questions = questions,
            selectedAnswers = selectedAnswers
        )
        examDao.insertExamAttempt(result.attempt)
        examDao.insertExamAnswerDetails(result.answerDetails)

        if (result.attempt.starsEarned > 0) {
            accountDao.addStarsToChild(
                childId = childId,
                delta = result.attempt.starsEarned,
                syncStatus = SyncStatus.PENDING_SYNC,
                updatedAt = System.currentTimeMillis()
            )
        }

        enqueueEntity("EXAM_ATTEMPT", result.attempt.id, "UPSERT", JSONObject().apply {
            put("childId", childId)
            put("subjectId", subjectId)
            put("scorePercent", result.attempt.scorePercent)
            put("isComprehensive", isComprehensive)
            put("completedAt", result.attempt.completedAt)
        }.toString())

        return result
    }

    // Content Management System (CMS) CRUD
    suspend fun saveUnit(
        existingId: String?,
        subjectId: String,
        gradeNumber: Int,
        semester: Int,
        unitNumber: Int,
        titleAr: String,
        descriptionAr: String,
        sourceReference: String,
        verificationStatus: VerificationStatus
    ): UnitEntity {
        val safeStatus = if (verificationStatus == VerificationStatus.VERIFIED_OFFICIAL && sourceReference.isBlank()) {
            VerificationStatus.DRAFT
        } else verificationStatus

        val unit = UnitEntity(
            id = existingId ?: "u_${UUID.randomUUID()}",
            subjectId = subjectId,
            gradeNumber = gradeNumber,
            semester = semester,
            unitNumber = unitNumber,
            titleAr = titleAr.trim(),
            descriptionAr = descriptionAr.trim(),
            verificationStatus = safeStatus,
            sourceReference = sourceReference.trim(),
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_SYNC
        )
        curriculumDao.upsertUnit(unit)
        enqueueEntity("UNIT", unit.id, "UPSERT", JSONObject().apply {
            put("titleAr", unit.titleAr)
            put("gradeNumber", unit.gradeNumber)
        }.toString())
        return unit
    }

    suspend fun deleteUnit(unitId: String) = curriculumDao.deleteUnit(unitId)

    suspend fun saveLesson(
        existingId: String?,
        unitId: String,
        subjectId: String,
        gradeNumber: Int,
        semester: Int,
        lessonOrder: Int,
        titleAr: String,
        summaryAr: String,
        objectivesText: String,
        contentBodyAr: String,
        explanationDetailsAr: String,
        keyConceptsAr: String,
        officialSourceRef: String,
        verificationStatus: VerificationStatus,
        isAvailableOffline: Boolean
    ): LessonEntity {
        val safeStatus = if (verificationStatus == VerificationStatus.VERIFIED_OFFICIAL && officialSourceRef.isBlank()) {
            VerificationStatus.DRAFT
        } else verificationStatus

        val lesson = LessonEntity(
            id = existingId ?: "l_${UUID.randomUUID()}",
            unitId = unitId,
            subjectId = subjectId,
            gradeNumber = gradeNumber,
            semester = semester,
            lessonOrder = lessonOrder,
            titleAr = titleAr.trim(),
            summaryAr = summaryAr.trim(),
            objectivesText = objectivesText.trim(),
            contentBodyAr = contentBodyAr.trim(),
            explanationDetailsAr = explanationDetailsAr.trim(),
            keyConceptsAr = keyConceptsAr.trim(),
            officialSourceRef = officialSourceRef.trim(),
            verificationStatus = safeStatus,
            isAvailableOffline = isAvailableOffline,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_SYNC
        )
        curriculumDao.upsertLesson(lesson)
        enqueueEntity("LESSON", lesson.id, "UPSERT", JSONObject().apply {
            put("titleAr", lesson.titleAr)
            put("verificationStatus", lesson.verificationStatus.name)
        }.toString())
        return lesson
    }

    suspend fun deleteLesson(lessonId: String) = curriculumDao.deleteLesson(lessonId)

    suspend fun saveActivity(
        existingId: String?,
        lessonId: String,
        unitId: String,
        subjectId: String,
        gradeNumber: Int,
        semester: Int,
        activityOrder: Int,
        titleAr: String,
        activityType: ActivityType,
        instructionsAr: String,
        exercisePromptAr: String,
        expectedAnswerHintAr: String,
        officialSourceRef: String,
        verificationStatus: VerificationStatus
    ): ActivityEntity {
        val safeStatus = if (verificationStatus == VerificationStatus.VERIFIED_OFFICIAL && officialSourceRef.isBlank()) {
            VerificationStatus.DRAFT
        } else verificationStatus

        val activity = ActivityEntity(
            id = existingId ?: "act_${UUID.randomUUID()}",
            lessonId = lessonId,
            unitId = unitId,
            subjectId = subjectId,
            gradeNumber = gradeNumber,
            semester = semester,
            activityOrder = activityOrder,
            titleAr = titleAr.trim(),
            activityType = activityType,
            instructionsAr = instructionsAr.trim(),
            exercisePromptAr = exercisePromptAr.trim(),
            expectedAnswerHintAr = expectedAnswerHintAr.trim(),
            officialSourceRef = officialSourceRef.trim(),
            verificationStatus = safeStatus,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_SYNC
        )
        curriculumDao.upsertActivity(activity)
        enqueueEntity("ACTIVITY", activity.id, "UPSERT", JSONObject().apply {
            put("titleAr", activity.titleAr)
            put("lessonId", activity.lessonId)
        }.toString())
        return activity
    }

    suspend fun deleteActivity(activityId: String) = curriculumDao.deleteActivity(activityId)

    suspend fun saveQuestion(
        existingId: String?,
        lessonId: String,
        unitId: String,
        subjectId: String,
        gradeNumber: Int,
        semester: Int,
        questionTextAr: String,
        questionType: QuestionType,
        difficulty: DifficultyLevel,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        correctOptionIndex: Int,
        explanationAr: String,
        officialSourceRef: String,
        verificationStatus: VerificationStatus
    ): QuestionEntity {
        val safeStatus = if (verificationStatus == VerificationStatus.VERIFIED_OFFICIAL && officialSourceRef.isBlank()) {
            VerificationStatus.DRAFT
        } else verificationStatus

        val question = QuestionEntity(
            id = existingId ?: "q_${UUID.randomUUID()}",
            lessonId = lessonId,
            unitId = unitId,
            subjectId = subjectId,
            gradeNumber = gradeNumber,
            semester = semester,
            questionTextAr = questionTextAr.trim(),
            questionType = questionType,
            difficulty = difficulty,
            optionA = if (questionType == QuestionType.TRUE_FALSE) "صح" else optionA.trim(),
            optionB = if (questionType == QuestionType.TRUE_FALSE) "خطأ" else optionB.trim(),
            optionC = if (questionType == QuestionType.TRUE_FALSE) "" else optionC.trim(),
            optionD = if (questionType == QuestionType.TRUE_FALSE) "" else optionD.trim(),
            correctOptionIndex = correctOptionIndex,
            explanationAr = explanationAr.trim(),
            officialSourceRef = officialSourceRef.trim(),
            verificationStatus = safeStatus,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING_SYNC
        )
        curriculumDao.upsertQuestion(question)
        enqueueEntity("QUESTION", question.id, "UPSERT", JSONObject().apply {
            put("lessonId", question.lessonId)
            put("difficulty", question.difficulty.name)
        }.toString())
        return question
    }

    suspend fun deleteQuestion(questionId: String) = curriculumDao.deleteQuestion(questionId)

    suspend fun setOfflineOnlyMode(enabled: Boolean) = securePreferences.setOfflineOnlyMode(enabled)
    suspend fun setRequirePinForChildSwitch(enabled: Boolean) = securePreferences.setRequirePinForChildSwitch(enabled)
    suspend fun setCloudEndpointUrl(url: String) = securePreferences.setCloudEndpointUrl(url)
    suspend fun setDarkTheme(enabled: Boolean) = securePreferences.setDarkTheme(enabled)

    suspend fun triggerCloudSync() = syncManager.triggerSync()
    suspend fun exportCurriculumJson() = syncManager.exportCurriculumPackageJson()
    fun buildSampleTemplateJson(subjectId: String, gradeNumber: Int, semester: Int) =
        syncManager.buildSampleImportTemplateJson(subjectId, gradeNumber, semester)
    suspend fun importCurriculumJson(json: String) = syncManager.importCurriculumPackageJson(json)

    private suspend fun enqueueEntity(
        entityType: String,
        entityId: String,
        operation: String,
        payloadJson: String
    ) {
        syncManager.enqueueChange(entityType, entityId, operation, payloadJson)
    }
}
