package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.*
import com.example.domain.model.GradeLevel
import com.example.domain.model.Semester
import com.example.ui.components.OfflineBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.components.subjectVisualForCode
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    subject: SubjectEntity?,
    selectedSemester: Int,
    units: List<UnitEntity>,
    lessons: List<LessonEntity>,
    blueprint: ExamBlueprintEntity?,
    lessonProgressMap: Map<String, Boolean>,
    onSelectSemester: (Int) -> Unit,
    onOpenLesson: (String) -> Unit,
    onStartLessonExam: (LessonEntity) -> Unit,
    onStartSubjectExam: (ExamBlueprintEntity?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = subjectVisualForCode(subject?.code ?: "ARABIC")

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = subject?.nameAr ?: "المادة الدراسية",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (subject != null) {
                            Text(
                                text = GradeLevel.fromNumber(subject.gradeNumber).titleAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("subject_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع"
                        )
                    }
                },
                actions = {
                    if (lessons.isNotEmpty()) {
                        FilledTonalButton(
                            onClick = { onStartSubjectExam(blueprint) },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("subject_exam_button")
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اختبار شامل")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (subject != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(visual.color, visual.color.copy(alpha = 0.78f))
                                    )
                                )
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = visual.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = subject.nameAr,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = subject.descriptionAr,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }

            // Semester Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Semester.entries.forEach { sem ->
                        val active = selectedSemester == sem.number
                        FilterChip(
                            selected = active,
                            onClick = { onSelectSemester(sem.number) },
                            label = { Text(sem.titleAr) },
                            leadingIcon = if (active) {
                                { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        )
                    }
                }
            }

            // Comprehensive Exam Banner Card
            if (blueprint != null && lessons.isNotEmpty()) {
                item {
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(34.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = blueprint.titleAr,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${blueprint.durationMinutes} دقيقة • درجة النجاح ${blueprint.passingScorePercent}%",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Button(
                                onClick = { onStartSubjectExam(blueprint) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("start_comprehensive_blueprint_button")
                            ) {
                                Text("ابدأ")
                            }
                        }
                    }
                }
            }

            if (units.isEmpty()) {
                item {
                    ElevatedCard(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_lessons_1796315748804),
                                contentDescription = "لا توجد وحدات بعد",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Text(
                                text = "لا توجد وحدات مضافة لهذا الفصل بعد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "يمكن لولي الأمر أو المسؤول إضافة الوحدات والدروس والأنشطة من لوحة ولي الأمر -> إدارة المحتوى.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(units, key = { it.id }) { unit ->
                    val unitLessons = lessons.filter { it.unitId == unit.id }
                    UnitExpandableCard(
                        unit = unit,
                        lessons = unitLessons,
                        lessonProgressMap = lessonProgressMap,
                        accentColor = visual.color,
                        onOpenLesson = onOpenLesson,
                        onStartLessonExam = onStartLessonExam
                    )
                }
            }
        }
    }
}

@Composable
private fun UnitExpandableCard(
    unit: UnitEntity,
    lessons: List<LessonEntity>,
    lessonProgressMap: Map<String, Boolean>,
    accentColor: Color,
    onOpenLesson: (String) -> Unit,
    onStartLessonExam: (LessonEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = accentColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "الوحدة ${unit.unitNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        VerificationBadge(status = unit.verificationStatus)
                    }
                    Text(
                        text = unit.titleAr,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (unit.descriptionAr.isNotBlank()) {
                        Text(
                            text = unit.descriptionAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "طي الوحدة" else "عرض دروس الوحدة"
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (lessons.isEmpty()) {
                        Text(
                            text = "لا توجد دروس داخل هذه الوحدة حالياً.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp)
                        )
                    } else {
                        lessons.forEach { lesson ->
                            val isStudied = lessonProgressMap[lesson.id] == true
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isStudied) Icons.Rounded.CheckCircle else Icons.Rounded.PlayCircle,
                                            contentDescription = null,
                                            tint = if (isStudied) MaterialTheme.colorScheme.secondary else accentColor
                                        )
                                        Text(
                                            text = lesson.titleAr,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        VerificationBadge(status = lesson.verificationStatus)
                                        OfflineBadge(isAvailableOffline = lesson.isAvailableOffline)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onOpenLesson(lesson.id) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("open_lesson_${lesson.id}")
                                        ) {
                                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("الشرح والأنشطة")
                                        }
                                        OutlinedButton(
                                            onClick = { onStartLessonExam(lesson) },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("exam_lesson_${lesson.id}")
                                        ) {
                                            Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("اختبار الدرس")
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonViewerScreen(
    lesson: LessonEntity?,
    activities: List<ActivityEntity>,
    activityCompletionMap: Map<String, ActivityCompletionEntity>,
    questionCount: Int,
    isStudied: Boolean,
    onToggleStudied: (Boolean) -> Unit,
    onSaveActivityCompletion: (activityId: String, completed: Boolean, note: String) -> Unit,
    onToggleOffline: (Boolean) -> Unit,
    onStartExam: (LessonEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Explanation, 1 = Activities & Practice

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("الدرس والشرح والتدريبات", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("lesson_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    if (lesson != null) {
                        IconButton(
                            onClick = { onToggleOffline(!lesson.isAvailableOffline) },
                            modifier = Modifier.testTag("toggle_offline_button")
                        ) {
                            Icon(
                                imageVector = if (lesson.isAvailableOffline) Icons.Rounded.CloudDone else Icons.Rounded.CloudDownload,
                                contentDescription = "تبديل الحفظ دون إنترنت",
                                tint = if (lesson.isAvailableOffline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (lesson == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                TabRow(selectedTabIndex = activeTab) {
                    Tab(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        text = { Text("الشرح والمفاهيم") },
                        modifier = Modifier.testTag("lesson_tab_explanation")
                    )
                    Tab(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        text = { Text("الأنشطة والتدريبات (${activities.size})") },
                        modifier = Modifier.testTag("lesson_tab_activities")
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VerificationBadge(status = lesson.verificationStatus)
                        OfflineBadge(isAvailableOffline = lesson.isAvailableOffline)
                    }

                    Text(
                        text = lesson.titleAr,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (activeTab == 0) {
                        if (lesson.summaryAr.isNotBlank()) {
                            Text(
                                text = lesson.summaryAr,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Official Source Reference Card
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "المرجع الموثق للدرس",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(text = lesson.officialSourceRef, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        // Key Concepts
                        if (lesson.keyConceptsAr.isNotBlank()) {
                            ElevatedCard(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.elevatedCardColors(
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "المفاهيم والمفردات الأساسية",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(text = lesson.keyConceptsAr, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }

                        // Learning Objectives
                        val objectives = lesson.objectivesText.lines().filter { it.isNotBlank() }
                        if (objectives.isNotEmpty()) {
                            ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "أهداف التعلم",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    objectives.forEach { obj ->
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.CheckCircleOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(18.dp)
                                            )
                                            Text(text = obj, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        }

                        // Main Content Body
                        ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "نص الدرس",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(text = lesson.contentBodyAr, style = MaterialTheme.typography.bodyLarge)
                            }
                        }

                        // Detailed Explanation
                        if (lesson.explanationDetailsAr.isNotBlank()) {
                            ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Lightbulb,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                        Text(
                                            text = "الشرح المبسط والخطوات",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(text = lesson.explanationDetailsAr, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    } else {
                        // Activities & Practice Exercises Tab
                        if (activities.isEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "لا توجد أنشطة أو تدريبات مضافة لهذا الدرس بعد. يمكن لولي الأمر أو المسؤول إضافتها من نظام إدارة المنهج.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(18.dp)
                                )
                            }
                        } else {
                            activities.forEach { activity ->
                                val completion = activityCompletionMap[activity.id]
                                ActivityPracticeCard(
                                    activity = activity,
                                    completion = completion,
                                    onSaveCompletion = { done, note ->
                                        onSaveActivityCompletion(activity.id, done, note)
                                    }
                                )
                            }
                        }
                    }

                    // Bottom Action Bar inside scroll
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onToggleStudied(!isStudied) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("mark_lesson_studied_button")
                        ) {
                            Icon(
                                imageVector = if (isStudied) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isStudied) "تمت المذاكرة" else "تحديد كمقروء")
                        }

                        Button(
                            onClick = { onStartExam(lesson) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("start_lesson_exam_button")
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("اختبار ($questionCount)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityPracticeCard(
    activity: ActivityEntity,
    completion: ActivityCompletionEntity?,
    onSaveCompletion: (Boolean, String) -> Unit
) {
    var studentNote by remember(completion?.studentResponseAr) {
        mutableStateOf(completion?.studentResponseAr ?: "")
    }
    var showHint by remember { mutableStateOf(false) }
    val isCompleted = completion?.isCompleted == true

    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = activity.activityType.titleAr,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    VerificationBadge(status = activity.verificationStatus)
                }
                if (isCompleted) {
                    Surface(color = SuccessGreenBg, shape = RoundedCornerShape(50)) {
                        Text(
                            text = "منجز ✓",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = "${activity.activityOrder}. ${activity.titleAr}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (activity.instructionsAr.isNotBlank()) {
                Text(
                    text = activity.instructionsAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (activity.exercisePromptAr.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activity.exercisePromptAr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = studentNote,
                onValueChange = { studentNote = it },
                label = { Text("إجابة الطالب / ملاحظات الحل") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (activity.expectedAnswerHintAr.isNotBlank()) {
                TextButton(onClick = { showHint = !showHint }) {
                    Icon(Icons.Rounded.TipsAndUpdates, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showHint) "إخفاء الإرشاد" else "عرض إرشاد الحل")
                }
                AnimatedVisibility(visible = showHint) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activity.expectedAnswerHintAr,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            Button(
                onClick = { onSaveCompletion(!isCompleted, studentNote) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("complete_activity_${activity.id}")
            ) {
                Icon(
                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.TaskAlt,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isCompleted) "تم إتمام النشاط (اضغط للتحديث)" else "حفظ وإتمام النشاط")
            }
        }
    }
}
