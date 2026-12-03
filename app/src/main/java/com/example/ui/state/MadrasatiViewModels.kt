package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.*
import com.example.data.repository.MadrasatiRepository
import com.example.data.sync.NetworkMonitor
import com.example.data.sync.SyncExecutionResult
import com.example.domain.model.ActivityType
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.QuestionType
import com.example.domain.model.VerificationStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class StudentHomeUiState(
    val isLoading: Boolean = true,
    val needsOnboarding: Boolean = false,
    val parentAccount: ParentAccountEntity? = null,
    val children: List<ChildProfileEntity> = emptyList(),
    val activeChild: ChildProfileEntity? = null,
    val selectedSemester: Int = 1,
    val subjects: List<SubjectEntity> = emptyList(),
    val gradeLessons: List<LessonEntity> = emptyList(),
    val gradeUnits: List<UnitEntity> = emptyList(),
    val gradeBlueprints: List<ExamBlueprintEntity> = emptyList(),
    val lessonProgressMap: Map<String, Boolean> = emptyMap(),
    val activityCompletionMap: Map<String, ActivityCompletionEntity> = emptyMap(),
    val recentAttempts: List<ExamAttemptEntity> = emptyList(),
    val preferences: AppPreferencesState = AppPreferencesState(),
    val isOnline: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainAppViewModel(
    private val repository: MadrasatiRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    init {
        viewModelScope.launch {
            repository.initializeSeedData()
        }
    }

    private val activeChildFlow: Flow<ChildProfileEntity?> = combine(
        repository.allChildrenFlow,
        repository.preferencesFlow
    ) { children, prefs ->
        children.firstOrNull { it.id == prefs.activeChildId } ?: children.firstOrNull()
    }

    private val subjectsForActiveChild: Flow<List<SubjectEntity>> = activeChildFlow.flatMapLatest { child ->
        if (child == null) flowOf(emptyList())
        else repository.observeSubjectsForGrade(child.gradeNumber)
    }

    private val lessonsForActiveChild: Flow<List<LessonEntity>> = activeChildFlow.flatMapLatest { child ->
        if (child == null) flowOf(emptyList())
        else repository.observeLessonsForGrade(child.gradeNumber)
    }

    private val unitsForActiveChild: Flow<List<UnitEntity>> = activeChildFlow.flatMapLatest { child ->
        if (child == null) flowOf(emptyList())
        else repository.observeUnitsForGrade(child.gradeNumber)
    }

    private val blueprintsForActiveChild: Flow<List<ExamBlueprintEntity>> = activeChildFlow.flatMapLatest { child ->
        if (child == null) flowOf(emptyList())
        else repository.observeExamBlueprintsForGrade(child.gradeNumber)
    }

    private val progressForActiveChild: Flow<Map<String, Boolean>> = activeChildFlow.flatMapLatest { child ->
        if (child == null) flowOf(emptyMap())
        else repository.observeProgressForChild(child.id).map { list ->
            list.associate { it.lessonId to it.isCompleted }
        }
    }

    private val activityCompletionsForActiveChild: Flow<Map<String, ActivityCompletionEntity>> =
        activeChildFlow.flatMapLatest { child ->
            if (child == null) flowOf(emptyMap())
            else repository.observeActivityCompletionsForChild(child.id).map { list ->
                list.associateBy { it.activityId }
            }
        }

    private val attemptsForActiveChild: Flow<List<ExamAttemptEntity>> = activeChildFlow.flatMapLatest { child ->
        if (child == null) flowOf(emptyList())
        else repository.observeExamAttemptsForChild(child.id)
    }

    private val baseFamilyFlow = combine(
        repository.parentAccountFlow,
        repository.allChildrenFlow,
        activeChildFlow,
        repository.preferencesFlow,
        networkMonitor.isOnlineFlow
    ) { parent, children, activeChild, prefs, isOnline ->
        Tuple5(parent, children, activeChild, prefs, isOnline)
    }

    private val curriculumFlow = combine(
        subjectsForActiveChild,
        unitsForActiveChild,
        lessonsForActiveChild,
        blueprintsForActiveChild,
        progressForActiveChild
    ) { subjects, units, lessons, blueprints, progress ->
        Tuple5(subjects, units, lessons, blueprints, progress)
    }

    val uiState: StateFlow<StudentHomeUiState> = combine(
        baseFamilyFlow,
        curriculumFlow,
        activityCompletionsForActiveChild,
        attemptsForActiveChild
    ) { family, curriculum, actCompletions, attempts ->
        val (parent, children, activeChild, prefs, isOnline) = family
        val (subjects, units, lessons, blueprints, progress) = curriculum
        StudentHomeUiState(
            isLoading = false,
            needsOnboarding = parent == null || children.isEmpty(),
            parentAccount = parent,
            children = children,
            activeChild = activeChild,
            selectedSemester = prefs.selectedSemester,
            subjects = subjects,
            gradeUnits = units,
            gradeLessons = lessons,
            gradeBlueprints = blueprints,
            lessonProgressMap = progress,
            activityCompletionMap = actCompletions,
            recentAttempts = attempts,
            preferences = prefs,
            isOnline = isOnline
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StudentHomeUiState(isLoading = true)
    )

    fun completeOnboarding(
        parentName: String,
        parentEmail: String,
        parentPin: String,
        childName: String,
        childGrade: Int,
        avatarId: String
    ) {
        viewModelScope.launch {
            repository.createInitialFamilySetup(
                parentName = parentName,
                parentEmail = parentEmail,
                parentPin = parentPin,
                childName = childName,
                childGrade = childGrade,
                childAvatarId = avatarId
            )
        }
    }

    fun selectActiveChild(childId: String) {
        viewModelScope.launch { repository.setActiveChild(childId) }
    }

    fun selectSemester(semester: Int) {
        viewModelScope.launch { repository.setSelectedSemester(semester) }
    }

    fun observeSubject(subjectId: String): Flow<SubjectEntity?> =
        repository.observeSubject(subjectId)

    fun observeUnits(subjectId: String, semester: Int): Flow<List<UnitEntity>> =
        repository.observeUnits(subjectId, semester)

    fun observeLessons(subjectId: String, semester: Int): Flow<List<LessonEntity>> =
        repository.observeLessonsForSubjectSemester(subjectId, semester)

    fun observeLesson(lessonId: String): Flow<LessonEntity?> =
        repository.observeLesson(lessonId)

    fun observeActivitiesForLesson(lessonId: String): Flow<List<ActivityEntity>> =
        repository.observeActivitiesForLesson(lessonId)

    fun observeQuestionsForLesson(lessonId: String): Flow<List<QuestionEntity>> =
        repository.observeQuestionsForLesson(lessonId)

    fun markLessonStudied(childId: String, lessonId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.markLessonStudied(childId, lessonId, completed)
        }
    }

    fun saveActivityCompletion(
        childId: String,
        activityId: String,
        lessonId: String,
        completed: Boolean,
        studentNote: String
    ) {
        viewModelScope.launch {
            repository.saveActivityCompletion(childId, activityId, lessonId, completed, studentNote)
        }
    }

    fun toggleOfflineLesson(lessonId: String, offline: Boolean) {
        viewModelScope.launch {
            repository.toggleLessonOfflineAvailability(lessonId, offline)
        }
    }

    fun toggleDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkTheme(enabled)
        }
    }
}

data class ExamSessionUiState(
    val isLoading: Boolean = true,
    val examTitleAr: String = "",
    val subjectId: String = "",
    val lessonId: String? = null,
    val unitId: String? = null,
    val gradeNumber: Int = 1,
    val selectedDifficulty: String = "ALL",
    val isComprehensive: Boolean = false,
    val timeRemainingSeconds: Int? = null,
    val questions: List<QuestionEntity> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedAnswers: Map<String, Int> = emptyMap(),
    val isSubmitted: Boolean = false,
    val lastAttemptId: String? = null,
    val errorMessage: String? = null
)

class ExamViewModel(
    private val repository: MadrasatiRepository
) : ViewModel() {

    private val _sessionState = MutableStateFlow(ExamSessionUiState())
    val sessionState: StateFlow<ExamSessionUiState> = _sessionState.asStateFlow()
    private var timerJob: Job? = null

    fun startExamSetup(
        subjectId: String,
        lessonId: String?,
        unitId: String?,
        gradeNumber: Int,
        semester: Int,
        examTitleAr: String,
        difficultyFilter: String,
        isComprehensive: Boolean = false,
        durationMinutes: Int? = null
    ) {
        timerJob?.cancel()
        viewModelScope.launch {
            _sessionState.value = ExamSessionUiState(
                isLoading = true,
                examTitleAr = examTitleAr,
                subjectId = subjectId,
                lessonId = lessonId,
                unitId = unitId,
                gradeNumber = gradeNumber,
                selectedDifficulty = difficultyFilter,
                isComprehensive = isComprehensive,
                timeRemainingSeconds = durationMinutes?.times(60)
            )
            val loaded = repository.loadQuestionsForExam(
                lessonId = lessonId,
                subjectId = subjectId,
                semester = semester,
                difficultyFilter = difficultyFilter,
                isComprehensive = isComprehensive
            )
            _sessionState.update {
                it.copy(
                    isLoading = false,
                    questions = loaded,
                    currentQuestionIndex = 0,
                    selectedAnswers = emptyMap(),
                    isSubmitted = false,
                    lastAttemptId = null,
                    errorMessage = if (loaded.isEmpty()) "لا توجد أسئلة متاحة لهذا المستوى حالياً. يمكنك إضافة أسئلة من نظام إدارة المنهج." else null
                )
            }
            if (loaded.isNotEmpty() && durationMinutes != null && durationMinutes > 0) {
                startTimerCountdown()
            }
        }
    }

    private fun startTimerCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _sessionState.value
                if (current.isSubmitted) break
                val rem = current.timeRemainingSeconds ?: break
                if (rem <= 1) {
                    _sessionState.update { it.copy(timeRemainingSeconds = 0) }
                    break
                } else {
                    _sessionState.update { it.copy(timeRemainingSeconds = rem - 1) }
                }
            }
        }
    }

    fun cancelTimer() {
        timerJob?.cancel()
    }

    fun selectAnswer(questionId: String, optionIndex: Int) {
        _sessionState.update { state ->
            state.copy(selectedAnswers = state.selectedAnswers + (questionId to optionIndex))
        }
    }

    fun nextQuestion() {
        _sessionState.update { state ->
            val next = (state.currentQuestionIndex + 1).coerceAtMost((state.questions.size - 1).coerceAtLeast(0))
            state.copy(currentQuestionIndex = next)
        }
    }

    fun previousQuestion() {
        _sessionState.update { state ->
            val prev = (state.currentQuestionIndex - 1).coerceAtLeast(0)
            state.copy(currentQuestionIndex = prev)
        }
    }

    fun submitExam(childId: String, onGraded: (String) -> Unit) {
        val state = _sessionState.value
        if (state.questions.isEmpty() || state.isSubmitted) return
        timerJob?.cancel()
        viewModelScope.launch {
            val graded = repository.submitAndGradeExam(
                childId = childId,
                subjectId = state.subjectId,
                lessonId = state.lessonId,
                unitId = state.unitId,
                gradeNumber = state.gradeNumber,
                examTitleAr = state.examTitleAr,
                difficultyFilter = state.selectedDifficulty,
                isComprehensive = state.isComprehensive,
                questions = state.questions,
                selectedAnswers = state.selectedAnswers
            )
            _sessionState.update {
                it.copy(isSubmitted = true, lastAttemptId = graded.attempt.id)
            }
            onGraded(graded.attempt.id)
        }
    }

    fun observeAttempt(attemptId: String): Flow<ExamAttemptEntity?> =
        repository.observeExamAttempt(attemptId)

    fun observeAttemptDetails(attemptId: String): Flow<List<ExamAnswerDetailEntity>> =
        repository.observeAnswerDetailsForAttempt(attemptId)
}

data class ParentDashboardUiState(
    val isPinUnlocked: Boolean = false,
    val pinError: String? = null,
    val parentAccount: ParentAccountEntity? = null,
    val children: List<ChildProfileEntity> = emptyList(),
    val selectedChildId: String? = null,
    val allSubjects: List<SubjectEntity> = emptyList(),
    val allAttempts: List<ExamAttemptEntity> = emptyList(),
    val allLessonProgress: List<LessonProgressEntity> = emptyList(),
    val allActivityCompletions: List<ActivityCompletionEntity> = emptyList(),
    val syncQueue: List<SyncQueueEntity> = emptyList(),
    val preferences: AppPreferencesState = AppPreferencesState(),
    val isOnline: Boolean = false,
    val isSyncing: Boolean = false,
    val syncFeedbackMessage: String? = null,
    val exportedJsonPreview: String? = null
)

class ParentViewModel(
    private val repository: MadrasatiRepository,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    private val _isUnlocked = MutableStateFlow(false)
    private val _pinError = MutableStateFlow<String?>(null)
    private val _selectedChildId = MutableStateFlow<String?>(null)
    private val _isSyncing = MutableStateFlow(false)
    private val _syncFeedback = MutableStateFlow<String?>(null)
    private val _exportedJson = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        repository.parentAccountFlow,
        repository.allChildrenFlow,
        repository.allSubjectsFlow,
        repository.allExamAttemptsFlow,
        repository.syncQueueFlow
    ) { parent, children, subjects, attempts, queue ->
        Tuple5(parent, children, subjects, attempts, queue)
    }

    private val progressDataFlow = combine(
        repository.allLessonProgressFlow,
        repository.allActivityCompletionsFlow
    ) { lessonsProg, actCompletions ->
        lessonsProg to actCompletions
    }

    private val localControlFlow = combine(
        _isUnlocked,
        _pinError,
        _selectedChildId,
        _isSyncing,
        _syncFeedback
    ) { unlocked, pinErr, selChild, syncing, feedback ->
        Tuple5(unlocked, pinErr, selChild, syncing, feedback)
    }

    val uiState: StateFlow<ParentDashboardUiState> = combine(
        baseDataFlow,
        progressDataFlow,
        localControlFlow,
        repository.preferencesFlow,
        networkMonitor.isOnlineFlow,
        _exportedJson
    ) { flows ->
        @Suppress("UNCHECKED_CAST")
        val base = flows[0] as Tuple5<ParentAccountEntity?, List<ChildProfileEntity>, List<SubjectEntity>, List<ExamAttemptEntity>, List<SyncQueueEntity>>
        @Suppress("UNCHECKED_CAST")
        val progPair = flows[1] as Pair<List<LessonProgressEntity>, List<ActivityCompletionEntity>>
        @Suppress("UNCHECKED_CAST")
        val ctrl = flows[2] as Tuple5<Boolean, String?, String?, Boolean, String?>
        val prefs = flows[3] as AppPreferencesState
        val isOnline = flows[4] as Boolean
        val exported = flows[5] as String?

        val (parent, children, subjects, attempts, queue) = base
        val (lessonsProg, actCompletions) = progPair
        val (unlocked, pinErr, selChild, syncing, feedback) = ctrl
        val resolvedChildId = selChild?.takeIf { id -> children.any { it.id == id } }
            ?: prefs.activeChildId
            ?: children.firstOrNull()?.id

        ParentDashboardUiState(
            isPinUnlocked = unlocked,
            pinError = pinErr,
            parentAccount = parent,
            children = children,
            selectedChildId = resolvedChildId,
            allSubjects = subjects,
            allAttempts = attempts,
            allLessonProgress = lessonsProg,
            allActivityCompletions = actCompletions,
            syncQueue = queue,
            preferences = prefs,
            isOnline = isOnline,
            isSyncing = syncing,
            syncFeedbackMessage = feedback,
            exportedJsonPreview = exported
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ParentDashboardUiState()
    )

    fun verifyPin(pin: String) {
        viewModelScope.launch {
            val valid = repository.verifyParentPin(pin)
            if (valid) {
                _pinError.value = null
                _isUnlocked.value = true
            } else {
                _pinError.value = "الرمز السري غير صحيح. حاول مرة أخرى."
            }
        }
    }

    fun lockParentArea() {
        _isUnlocked.value = false
        _pinError.value = null
    }

    fun selectAnalyticsChild(childId: String) {
        _selectedChildId.value = childId
    }

    fun saveChild(existingId: String?, name: String, grade: Int, avatarId: String) {
        viewModelScope.launch {
            repository.addOrUpdateChild(existingId, name, grade, avatarId)
        }
    }

    fun deleteChild(childId: String) {
        viewModelScope.launch { repository.deleteChild(childId) }
    }

    fun updateParentPin(newPin: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repository.updateParentPin(newPin)
            _syncFeedback.value = "تم تحديث الرمز السري لولي الأمر بنجاح."
            onDone()
        }
    }

    fun setOfflineOnlyMode(enabled: Boolean) {
        viewModelScope.launch { repository.setOfflineOnlyMode(enabled) }
    }

    fun setRequirePinForChildSwitch(enabled: Boolean) {
        viewModelScope.launch { repository.setRequirePinForChildSwitch(enabled) }
    }

    fun saveCloudEndpoint(url: String) {
        viewModelScope.launch {
            repository.setCloudEndpointUrl(url)
            _syncFeedback.value = "تم حفظ عنوان خادم المزامنة السحابية."
        }
    }

    fun triggerSync() {
        viewModelScope.launch {
            _isSyncing.value = true
            when (val res = repository.triggerCloudSync()) {
                is SyncExecutionResult.Success -> _syncFeedback.value = res.messageAr
                is SyncExecutionResult.OfflineOrDisabled -> _syncFeedback.value = res.messageAr
                is SyncExecutionResult.EndpointNotConfigured -> _syncFeedback.value = res.messageAr
                is SyncExecutionResult.Error -> _syncFeedback.value = res.messageAr
            }
            _isSyncing.value = false
        }
    }

    fun clearFeedback() {
        _syncFeedback.value = null
    }

    fun observeUnitsForGrade(grade: Int): Flow<List<UnitEntity>> =
        repository.observeUnitsForGrade(grade)

    fun observeLessonsForGrade(grade: Int): Flow<List<LessonEntity>> =
        repository.observeLessonsForGrade(grade)

    fun observeActivitiesForGrade(grade: Int): Flow<List<ActivityEntity>> =
        repository.observeActivitiesForGrade(grade)

    fun observeQuestionsForGrade(grade: Int): Flow<List<QuestionEntity>> =
        repository.observeQuestionsForGrade(grade)

    fun saveUnit(
        existingId: String?,
        subjectId: String,
        gradeNumber: Int,
        semester: Int,
        unitNumber: Int,
        titleAr: String,
        descriptionAr: String,
        sourceRef: String,
        status: VerificationStatus
    ) {
        viewModelScope.launch {
            repository.saveUnit(
                existingId, subjectId, gradeNumber, semester, unitNumber,
                titleAr, descriptionAr, sourceRef, status
            )
            _syncFeedback.value = "تم حفظ الوحدة في قاعدة البيانات المحلية."
        }
    }

    fun deleteUnit(unitId: String) {
        viewModelScope.launch { repository.deleteUnit(unitId) }
    }

    fun saveLesson(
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
        status: VerificationStatus,
        availableOffline: Boolean
    ) {
        viewModelScope.launch {
            repository.saveLesson(
                existingId, unitId, subjectId, gradeNumber, semester, lessonOrder,
                titleAr, summaryAr, objectivesText, contentBodyAr,
                explanationDetailsAr, keyConceptsAr, officialSourceRef,
                status, availableOffline
            )
            _syncFeedback.value = "تم حفظ الدرس وشرحه للعمل دون إنترنت."
        }
    }

    fun deleteLesson(lessonId: String) {
        viewModelScope.launch { repository.deleteLesson(lessonId) }
    }

    fun saveActivity(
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
        status: VerificationStatus
    ) {
        viewModelScope.launch {
            repository.saveActivity(
                existingId, lessonId, unitId, subjectId, gradeNumber, semester,
                activityOrder, titleAr, activityType, instructionsAr, exercisePromptAr,
                expectedAnswerHintAr, officialSourceRef, status
            )
            _syncFeedback.value = "تم حفظ النشاط التدريبي محلياً."
        }
    }

    fun deleteActivity(activityId: String) {
        viewModelScope.launch { repository.deleteActivity(activityId) }
    }

    fun saveQuestion(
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
        status: VerificationStatus
    ) {
        viewModelScope.launch {
            repository.saveQuestion(
                existingId, lessonId, unitId, subjectId, gradeNumber, semester,
                questionTextAr, questionType, difficulty, optionA, optionB, optionC, optionD,
                correctOptionIndex, explanationAr, officialSourceRef, status
            )
            _syncFeedback.value = "تم حفظ السؤال في بنك الأسئلة المحلي."
        }
    }

    fun deleteQuestion(questionId: String) {
        viewModelScope.launch { repository.deleteQuestion(questionId) }
    }

    fun exportCurriculumJson() {
        viewModelScope.launch {
            _exportedJson.value = repository.exportCurriculumJson()
        }
    }

    fun generateSampleTemplate(subjectId: String, gradeNumber: Int, semester: Int): String =
        repository.buildSampleTemplateJson(subjectId, gradeNumber, semester)

    fun dismissExportedJson() {
        _exportedJson.value = null
    }

    fun importCurriculumJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.importCurriculumJson(rawJson)
            _syncFeedback.value = result.fold(
                onSuccess = { it },
                onFailure = { it.message ?: "فشل استيراد الحزمة" }
            )
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)

class MadrasatiViewModelFactory(
    private val repository: MadrasatiRepository,
    private val networkMonitor: NetworkMonitor
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainAppViewModel::class.java) ->
                MainAppViewModel(repository, networkMonitor) as T
            modelClass.isAssignableFrom(ExamViewModel::class.java) ->
                ExamViewModel(repository) as T
            modelClass.isAssignableFrom(ParentViewModel::class.java) ->
                ParentViewModel(repository, networkMonitor) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
