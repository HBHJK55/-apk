package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.domain.model.*
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.OfflineBadge
import com.example.ui.components.VerificationBadge
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurriculumCmsScreen(
    allSubjects: List<SubjectEntity>,
    observeUnitsForGrade: (Int) -> Flow<List<UnitEntity>>,
    observeLessonsForGrade: (Int) -> Flow<List<LessonEntity>>,
    observeActivitiesForGrade: (Int) -> Flow<List<ActivityEntity>>,
    observeQuestionsForGrade: (Int) -> Flow<List<QuestionEntity>>,
    exportedJson: String?,
    onSaveUnit: (
        existingId: String?, subjectId: String, grade: Int, semester: Int,
        unitNumber: Int, titleAr: String, descAr: String, sourceRef: String, status: VerificationStatus
    ) -> Unit,
    onDeleteUnit: (String) -> Unit,
    onSaveLesson: (
        existingId: String?, unitId: String, subjectId: String, grade: Int, semester: Int,
        order: Int, titleAr: String, summaryAr: String, objectivesText: String,
        bodyAr: String, explanationDetailsAr: String, keyConceptsAr: String,
        officialRef: String, status: VerificationStatus, offline: Boolean
    ) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onSaveActivity: (
        existingId: String?, lessonId: String, unitId: String, subjectId: String,
        grade: Int, semester: Int, order: Int, titleAr: String, type: ActivityType,
        instructionsAr: String, promptAr: String, hintAr: String,
        officialRef: String, status: VerificationStatus
    ) -> Unit,
    onDeleteActivity: (String) -> Unit,
    onSaveQuestion: (
        existingId: String?, lessonId: String, unitId: String, subjectId: String, grade: Int,
        semester: Int, textAr: String, type: QuestionType, difficulty: DifficultyLevel,
        optA: String, optB: String, optC: String, optD: String, correctIdx: Int,
        explanationAr: String, officialRef: String, status: VerificationStatus
    ) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onExportJson: () -> Unit,
    onGenerateSampleJson: (subjectId: String, grade: Int, semester: Int) -> String,
    onDismissExport: () -> Unit,
    onImportJson: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGrade by remember { mutableIntStateOf(4) }
    var selectedSemester by remember { mutableIntStateOf(1) }
    val gradeSubjects = remember(allSubjects, selectedGrade) {
        allSubjects.filter { it.gradeNumber == selectedGrade }
    }
    var selectedSubjectId by remember(selectedGrade, gradeSubjects) {
        mutableStateOf(gradeSubjects.firstOrNull()?.id ?: "")
    }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Units, 1=Lessons, 2=Activities, 3=Questions
    var statusFilter by remember { mutableStateOf<VerificationStatus?>(null) }

    val units by remember(selectedGrade) { observeUnitsForGrade(selectedGrade) }.collectAsState(initial = emptyList())
    val lessons by remember(selectedGrade) { observeLessonsForGrade(selectedGrade) }.collectAsState(initial = emptyList())
    val activities by remember(selectedGrade) { observeActivitiesForGrade(selectedGrade) }.collectAsState(initial = emptyList())
    val questions by remember(selectedGrade) { observeQuestionsForGrade(selectedGrade) }.collectAsState(initial = emptyList())

    val filteredUnits = units.filter {
        it.subjectId == selectedSubjectId && it.semester == selectedSemester &&
            (statusFilter == null || it.verificationStatus == statusFilter)
    }
    val filteredLessons = lessons.filter {
        it.subjectId == selectedSubjectId && it.semester == selectedSemester &&
            (statusFilter == null || it.verificationStatus == statusFilter)
    }
    val filteredActivities = activities.filter {
        it.subjectId == selectedSubjectId && it.semester == selectedSemester &&
            (statusFilter == null || it.verificationStatus == statusFilter)
    }
    val filteredQuestions = questions.filter {
        it.subjectId == selectedSubjectId && it.semester == selectedSemester &&
            (statusFilter == null || it.verificationStatus == statusFilter)
    }

    var showUnitDialog by remember { mutableStateOf(false) }
    var editingUnit by remember { mutableStateOf<UnitEntity?>(null) }

    var showLessonDialog by remember { mutableStateOf(false) }
    var editingLesson by remember { mutableStateOf<LessonEntity?>(null) }

    var showActivityDialog by remember { mutableStateOf(false) }
    var editingActivity by remember { mutableStateOf<ActivityEntity?>(null) }

    var showQuestionDialog by remember { mutableStateOf(false) }
    var editingQuestion by remember { mutableStateOf<QuestionEntity?>(null) }

    var showImportDialog by remember { mutableStateOf(false) }

    if (showUnitDialog) {
        UnitEditorDialog(
            existing = editingUnit,
            nextNumber = filteredUnits.size + 1,
            onDismiss = { showUnitDialog = false; editingUnit = null },
            onSave = { number, title, desc, ref, status ->
                onSaveUnit(editingUnit?.id, selectedSubjectId, selectedGrade, selectedSemester, number, title, desc, ref, status)
                showUnitDialog = false
                editingUnit = null
            }
        )
    }

    if (showLessonDialog) {
        LessonEditorDialog(
            existing = editingLesson,
            availableUnits = units.filter { it.subjectId == selectedSubjectId && it.semester == selectedSemester },
            nextOrder = filteredLessons.size + 1,
            onDismiss = { showLessonDialog = false; editingLesson = null },
            onSave = { unitId, order, title, summary, objectives, body, explanation, concepts, ref, status, offline ->
                onSaveLesson(
                    editingLesson?.id, unitId, selectedSubjectId, selectedGrade, selectedSemester,
                    order, title, summary, objectives, body, explanation, concepts, ref, status, offline
                )
                showLessonDialog = false
                editingLesson = null
            }
        )
    }

    if (showActivityDialog) {
        ActivityEditorDialog(
            existing = editingActivity,
            availableLessons = lessons.filter { it.subjectId == selectedSubjectId && it.semester == selectedSemester },
            nextOrder = filteredActivities.size + 1,
            onDismiss = { showActivityDialog = false; editingActivity = null },
            onSave = { lesson, order, title, type, instructions, prompt, hint, ref, status ->
                onSaveActivity(
                    editingActivity?.id, lesson.id, lesson.unitId, selectedSubjectId,
                    selectedGrade, selectedSemester, order, title, type,
                    instructions, prompt, hint, ref, status
                )
                showActivityDialog = false
                editingActivity = null
            }
        )
    }

    if (showQuestionDialog) {
        QuestionEditorDialog(
            existing = editingQuestion,
            availableLessons = lessons.filter { it.subjectId == selectedSubjectId && it.semester == selectedSemester },
            onDismiss = { showQuestionDialog = false; editingQuestion = null },
            onSave = { lesson, text, type, diff, a, b, c, d, correctIdx, explanation, ref, status ->
                onSaveQuestion(
                    editingQuestion?.id, lesson.id, lesson.unitId, selectedSubjectId,
                    selectedGrade, selectedSemester, text, type, diff,
                    a, b, c, d, correctIdx, explanation, ref, status
                )
                showQuestionDialog = false
                editingQuestion = null
            }
        )
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("نظام استيراد المنهج (JSON)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "الصق حزمة JSON تحتوي على units و lessons و activities و questions. أي محتوى بدون مرجع رسمي موثق سيُحفظ تلقائياً كـ (مسودة غير معتمدة).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = {
                            jsonInput = onGenerateSampleJson(selectedSubjectId, selectedGrade, selectedSemester)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تعبئة قالب JSON نموذجي")
                    }
                    OutlinedTextField(
                        value = jsonInput,
                        onValueChange = { jsonInput = it },
                        label = { Text("محتوى JSON") },
                        minLines = 5,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (jsonInput.isNotBlank()) {
                            onImportJson(jsonInput)
                            showImportDialog = false
                        }
                    }
                ) { Text("استيراد وحفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = onDismissExport,
            title = { Text("حزمة المنهج المُصدَّرة (JSON)") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(text = exportedJson, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = onDismissExport) { Text("إغلاق") } }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("نظام إدارة المنهج والمحتوى", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showImportDialog = true },
                        modifier = Modifier.testTag("cms_import_json_button")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = "استيراد JSON")
                    }
                    IconButton(
                        onClick = onExportJson,
                        modifier = Modifier.testTag("cms_export_json_button")
                    ) {
                        Icon(Icons.Rounded.FileDownload, contentDescription = "تصدير JSON")
                    }
                }
            )
        },
        floatingActionButton = {
            val allUnitsForSubject = units.filter { it.subjectId == selectedSubjectId && it.semester == selectedSemester }
            val allLessonsForSubject = lessons.filter { it.subjectId == selectedSubjectId && it.semester == selectedSemester }
            FloatingActionButton(
                onClick = {
                    when (activeTab) {
                        0 -> { editingUnit = null; showUnitDialog = true }
                        1 -> if (allUnitsForSubject.isNotEmpty()) { editingLesson = null; showLessonDialog = true }
                        2 -> if (allLessonsForSubject.isNotEmpty()) { editingActivity = null; showActivityDialog = true }
                        else -> if (allLessonsForSubject.isNotEmpty()) { editingQuestion = null; showQuestionDialog = true }
                    }
                },
                modifier = Modifier.testTag("cms_add_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "إضافة محتوى")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "سياسة الاعتماد: يبقى أي محتوى تجريبي أو غير مراجع في حالة (مسودة غير معتمدة). لا تُمنح شارة الاعتماد الرسمي إلا بعد توثيق مرجع كتاب الوزارة.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Grade selector
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GradeLevel.entries) { grade ->
                        FilterChip(
                            selected = selectedGrade == grade.number,
                            onClick = { selectedGrade = grade.number },
                            label = { Text(grade.shortTitleAr) }
                        )
                    }
                }
            }

            // Semester selector
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Semester.entries.forEach { sem ->
                        FilterChip(
                            selected = selectedSemester == sem.number,
                            onClick = { selectedSemester = sem.number },
                            label = { Text(sem.titleAr) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Subject selector
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(gradeSubjects, key = { it.id }) { subject ->
                        FilterChip(
                            selected = selectedSubjectId == subject.id,
                            onClick = { selectedSubjectId = subject.id },
                            label = { Text(subject.nameAr) }
                        )
                    }
                }
            }

            // Verification Status Filter
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("الكل") }
                        )
                    }
                    items(listOf(VerificationStatus.DRAFT, VerificationStatus.PENDING_REVIEW, VerificationStatus.VERIFIED_OFFICIAL)) { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.titleAr) }
                        )
                    }
                }
            }

            // 4 CMS Tabs
            item {
                ScrollableTabRow(selectedTabIndex = activeTab, edgePadding = 0.dp) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("الوحدات (${filteredUnits.size})") }
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("الدروس (${filteredLessons.size})") }
                    )
                    Tab(
                        selected = activeTab == 2,
                        onClick = { activeTab = 2 },
                        text = { Text("الأنشطة (${filteredActivities.size})") }
                    )
                    Tab(
                        selected = activeTab == 3,
                        onClick = { activeTab = 3 },
                        text = { Text("بنك الأسئلة (${filteredQuestions.size})") }
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    if (filteredUnits.isEmpty()) {
                        item { EmptyCmsMessage("لا توجد وحدات مطابقة للتصفية الحالية. اضغط + لإضافة وحدة جديدة.") }
                    } else {
                        items(filteredUnits, key = { it.id }) { unit ->
                            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        VerificationBadge(status = unit.verificationStatus)
                                        Text("الوحدة ${unit.unitNumber}: ${unit.titleAr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(unit.sourceReference, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingUnit = unit; showUnitDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل")
                                    }
                                    IconButton(onClick = { onDeleteUnit(unit.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (units.none { it.subjectId == selectedSubjectId && it.semester == selectedSemester }) {
                        item { EmptyCmsMessage("أضف وحدة أولاً قبل إضافة الدروس.") }
                    } else if (filteredLessons.isEmpty()) {
                        item { EmptyCmsMessage("لا توجد دروس مطابقة. اضغط + لإضافة درس وشرحه.") }
                    } else {
                        items(filteredLessons, key = { it.id }) { lesson ->
                            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            VerificationBadge(status = lesson.verificationStatus)
                                            OfflineBadge(isAvailableOffline = lesson.isAvailableOffline)
                                        }
                                        Text(lesson.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(lesson.officialSourceRef, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingLesson = lesson; showLessonDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل")
                                    }
                                    IconButton(onClick = { onDeleteLesson(lesson.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (lessons.none { it.subjectId == selectedSubjectId && it.semester == selectedSemester }) {
                        item { EmptyCmsMessage("أضف درساً أولاً قبل إضافة الأنشطة والتدريبات.") }
                    } else if (filteredActivities.isEmpty()) {
                        item { EmptyCmsMessage("لا توجد أنشطة تدريبية مطابقة. اضغط + لإضافة نشاط أو تمرين تطبيقي.") }
                    } else {
                        items(filteredActivities, key = { it.id }) { act ->
                            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = act.activityType.titleAr,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                            VerificationBadge(status = act.verificationStatus)
                                        }
                                        Text(act.titleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(act.officialSourceRef, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingActivity = act; showActivityDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل")
                                    }
                                    IconButton(onClick = { onDeleteActivity(act.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (lessons.none { it.subjectId == selectedSubjectId && it.semester == selectedSemester }) {
                        item { EmptyCmsMessage("أضف درساً أولاً قبل إضافة الأسئلة.") }
                    } else if (filteredQuestions.isEmpty()) {
                        item { EmptyCmsMessage("لا توجد أسئلة مطابقة. اضغط + لإضافة سؤال لبنك الأسئلة.") }
                    } else {
                        items(filteredQuestions, key = { it.id }) { q ->
                            ElevatedCard(shape = RoundedCornerShape(16.dp)) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            DifficultyBadge(difficulty = q.difficulty)
                                            VerificationBadge(status = q.verificationStatus)
                                        }
                                        Text(q.questionTextAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${q.questionType.titleAr} • ${q.officialSourceRef}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { editingQuestion = q; showQuestionDialog = true }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "تعديل")
                                    }
                                    IconButton(onClick = { onDeleteQuestion(q.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCmsMessage(message: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(18.dp))
    }
}

@Composable
private fun UnitEditorDialog(
    existing: UnitEntity?,
    nextNumber: Int,
    onDismiss: () -> Unit,
    onSave: (Int, String, String, String, VerificationStatus) -> Unit
) {
    var title by remember { mutableStateOf(existing?.titleAr ?: "") }
    var desc by remember { mutableStateOf(existing?.descriptionAr ?: "") }
    var sourceRef by remember { mutableStateOf(existing?.sourceReference ?: "") }
    var unitNum by remember { mutableStateOf((existing?.unitNumber ?: nextNumber).toString()) }
    var status by remember { mutableStateOf(existing?.verificationStatus ?: VerificationStatus.DRAFT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة وحدة دراسية" else "تعديل الوحدة") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = unitNum,
                    onValueChange = { if (it.all { c -> c.isDigit() }) unitNum = it },
                    label = { Text("رقم الوحدة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الوحدة") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("وصف مختصر") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sourceRef, onValueChange = { sourceRef = it }, label = { Text("المرجع الرسمي (مطلوب للاعتماد)") }, modifier = Modifier.fillMaxWidth())
                Text("حالة الاعتماد", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(VerificationStatus.DRAFT, VerificationStatus.PENDING_REVIEW, VerificationStatus.VERIFIED_OFFICIAL)) { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.titleAr) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(unitNum.toIntOrNull() ?: nextNumber, title, desc, sourceRef.ifBlank { "مسودة بدون مرجع" }, status)
                }
            }) { Text("حفظ") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun LessonEditorDialog(
    existing: LessonEntity?,
    availableUnits: List<UnitEntity>,
    nextOrder: Int,
    onDismiss: () -> Unit,
    onSave: (String, Int, String, String, String, String, String, String, String, VerificationStatus, Boolean) -> Unit
) {
    var selectedUnitId by remember { mutableStateOf(existing?.unitId ?: availableUnits.firstOrNull()?.id ?: "") }
    var title by remember { mutableStateOf(existing?.titleAr ?: "") }
    var summary by remember { mutableStateOf(existing?.summaryAr ?: "") }
    var objectives by remember { mutableStateOf(existing?.objectivesText ?: "") }
    var body by remember { mutableStateOf(existing?.contentBodyAr ?: "") }
    var explanationDetails by remember { mutableStateOf(existing?.explanationDetailsAr ?: "") }
    var keyConcepts by remember { mutableStateOf(existing?.keyConceptsAr ?: "") }
    var sourceRef by remember { mutableStateOf(existing?.officialSourceRef ?: "") }
    var status by remember { mutableStateOf(existing?.verificationStatus ?: VerificationStatus.DRAFT) }
    var offline by remember { mutableStateOf(existing?.isAvailableOffline ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة درس وشرح" else "تعديل الدرس والشرح") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("الوحدة:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableUnits) { u ->
                        FilterChip(selected = selectedUnitId == u.id, onClick = { selectedUnitId = u.id }, label = { Text("و${u.unitNumber}: ${u.titleAr}") })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان الدرس") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("ملخص الدرس") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = keyConcepts, onValueChange = { keyConcepts = it }, label = { Text("المفاهيم والمفردات الأساسية") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = objectives, onValueChange = { objectives = it }, label = { Text("الأهداف (كل هدف في سطر)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("نص الدرس") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = explanationDetails, onValueChange = { explanationDetails = it }, label = { Text("الشرح التفصيلي للطالب") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sourceRef, onValueChange = { sourceRef = it }, label = { Text("المرجع الرسمي (كتاب الوزارة والصفحة)") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("متاح بدون إنترنت")
                    Switch(checked = offline, onCheckedChange = { offline = it })
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(VerificationStatus.DRAFT, VerificationStatus.PENDING_REVIEW, VerificationStatus.VERIFIED_OFFICIAL)) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.titleAr) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank() && body.isNotBlank() && selectedUnitId.isNotBlank()) {
                    onSave(
                        selectedUnitId, existing?.lessonOrder ?: nextOrder, title, summary,
                        objectives, body, explanationDetails, keyConcepts,
                        sourceRef.ifBlank { "مسودة بدون مرجع" }, status, offline
                    )
                }
            }) { Text("حفظ الدرس") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun ActivityEditorDialog(
    existing: ActivityEntity?,
    availableLessons: List<LessonEntity>,
    nextOrder: Int,
    onDismiss: () -> Unit,
    onSave: (LessonEntity, Int, String, ActivityType, String, String, String, String, VerificationStatus) -> Unit
) {
    var selectedLesson by remember {
        mutableStateOf(availableLessons.firstOrNull { it.id == existing?.lessonId } ?: availableLessons.first())
    }
    var title by remember { mutableStateOf(existing?.titleAr ?: "") }
    var actType by remember { mutableStateOf(existing?.activityType ?: ActivityType.INTERACTIVE_DRILL) }
    var instructions by remember { mutableStateOf(existing?.instructionsAr ?: "") }
    var prompt by remember { mutableStateOf(existing?.exercisePromptAr ?: "") }
    var hint by remember { mutableStateOf(existing?.expectedAnswerHintAr ?: "") }
    var sourceRef by remember { mutableStateOf(existing?.officialSourceRef ?: "") }
    var status by remember { mutableStateOf(existing?.verificationStatus ?: VerificationStatus.DRAFT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة نشاط وتمرين تطبيقي" else "تعديل النشاط") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("الدرس:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableLessons) { l ->
                        FilterChip(selected = selectedLesson.id == l.id, onClick = { selectedLesson = l }, label = { Text(l.titleAr) })
                    }
                }
                Text("نوع النشاط:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ActivityType.entries) { t ->
                        FilterChip(selected = actType == t, onClick = { actType = t }, label = { Text(t.titleAr) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان النشاط") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("تعليمات التنفيذ") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("نص التمرين أو السؤال") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = hint, onValueChange = { hint = it }, label = { Text("إرشاد الحل لولي الأمر والطالب") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = sourceRef, onValueChange = { sourceRef = it }, label = { Text("المرجع الرسمي") }, modifier = Modifier.fillMaxWidth())
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(VerificationStatus.DRAFT, VerificationStatus.PENDING_REVIEW, VerificationStatus.VERIFIED_OFFICIAL)) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.titleAr) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank() && prompt.isNotBlank()) {
                    onSave(
                        selectedLesson, existing?.activityOrder ?: nextOrder,
                        title, actType, instructions, prompt, hint,
                        sourceRef.ifBlank { "مسودة نشاط غير معتمد" }, status
                    )
                }
            }) { Text("حفظ النشاط") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun QuestionEditorDialog(
    existing: QuestionEntity?,
    availableLessons: List<LessonEntity>,
    onDismiss: () -> Unit,
    onSave: (
        LessonEntity, String, QuestionType, DifficultyLevel,
        String, String, String, String, Int, String, String, VerificationStatus
    ) -> Unit
) {
    var selectedLesson by remember {
        mutableStateOf(availableLessons.firstOrNull { it.id == existing?.lessonId } ?: availableLessons.first())
    }
    var questionText by remember { mutableStateOf(existing?.questionTextAr ?: "") }
    var qType by remember { mutableStateOf(existing?.questionType ?: QuestionType.MULTIPLE_CHOICE) }
    var difficulty by remember { mutableStateOf(existing?.difficulty ?: DifficultyLevel.EASY) }
    var optA by remember { mutableStateOf(existing?.optionA ?: "") }
    var optB by remember { mutableStateOf(existing?.optionB ?: "") }
    var optC by remember { mutableStateOf(existing?.optionC ?: "") }
    var optD by remember { mutableStateOf(existing?.optionD ?: "") }
    var correctIdx by remember { mutableIntStateOf(existing?.correctOptionIndex ?: 0) }
    var explanation by remember { mutableStateOf(existing?.explanationAr ?: "") }
    var officialRef by remember { mutableStateOf(existing?.officialSourceRef ?: "") }
    var status by remember { mutableStateOf(existing?.verificationStatus ?: VerificationStatus.DRAFT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة سؤال لبنك الأسئلة" else "تعديل السؤال") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("الدرس:", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableLessons) { l ->
                        FilterChip(selected = selectedLesson.id == l.id, onClick = { selectedLesson = l }, label = { Text(l.titleAr) })
                    }
                }

                Text("نوع السؤال:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuestionType.entries.forEach { t ->
                        FilterChip(selected = qType == t, onClick = { qType = t; if (t == QuestionType.TRUE_FALSE && correctIdx > 1) correctIdx = 0 }, label = { Text(t.titleAr) })
                    }
                }

                Text("مستوى الصعوبة:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DifficultyLevel.entries.forEach { d ->
                        FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(d.titleAr) })
                    }
                }

                OutlinedTextField(value = questionText, onValueChange = { questionText = it }, label = { Text("نص السؤال") }, modifier = Modifier.fillMaxWidth())

                if (qType == QuestionType.MULTIPLE_CHOICE) {
                    OutlinedTextField(value = optA, onValueChange = { optA = it }, label = { Text("الاختيار أ") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optB, onValueChange = { optB = it }, label = { Text("الاختيار ب") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optC, onValueChange = { optC = it }, label = { Text("الاختيار ج") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = optD, onValueChange = { optD = it }, label = { Text("الاختيار د") }, modifier = Modifier.fillMaxWidth())
                    Text("الإجابة الصحيحة:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("أ" to 0, "ب" to 1, "ج" to 2, "د" to 3).forEach { (lbl, idx) ->
                            FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text(lbl) })
                        }
                    }
                } else {
                    Text("الإجابة الصحيحة:", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = correctIdx == 0, onClick = { correctIdx = 0 }, label = { Text("صح") })
                        FilterChip(selected = correctIdx == 1, onClick = { correctIdx = 1 }, label = { Text("خطأ") })
                    }
                }

                OutlinedTextField(value = explanation, onValueChange = { explanation = it }, label = { Text("التفسير للطالب") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = officialRef, onValueChange = { officialRef = it }, label = { Text("المرجع الرسمي") }, modifier = Modifier.fillMaxWidth())

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(VerificationStatus.DRAFT, VerificationStatus.PENDING_REVIEW, VerificationStatus.VERIFIED_OFFICIAL)) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.titleAr) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (questionText.isNotBlank()) {
                    onSave(
                        selectedLesson, questionText, qType, difficulty,
                        optA.ifBlank { "خيار 1" }, optB.ifBlank { "خيار 2" }, optC, optD,
                        correctIdx, explanation, officialRef.ifBlank { "مسودة بدون مرجع" }, status
                    )
                }
            }) { Text("حفظ السؤال") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
