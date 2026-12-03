package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.*
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.QuestionType
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.VerificationBadge
import com.example.ui.components.subjectVisualForCode
import com.example.ui.state.ExamSessionUiState
import com.example.ui.theme.*

@Composable
fun ExamsHubScreen(
    subjects: List<SubjectEntity>,
    blueprints: List<ExamBlueprintEntity>,
    selectedSemester: Int,
    recentAttempts: List<ExamAttemptEntity>,
    onStartSubjectExam: (SubjectEntity, String) -> Unit,
    onStartComprehensiveExam: (SubjectEntity, ExamBlueprintEntity?) -> Unit,
    onOpenResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDifficulty by remember { mutableStateOf("ALL") }
    val difficultyOptions = listOf(
        "ALL" to "شامل كل المستويات",
        DifficultyLevel.EASY.name to "سهل",
        DifficultyLevel.MEDIUM.name to "متوسط",
        DifficultyLevel.HARD.name to "صعب"
    )
    val semesterBlueprints = remember(blueprints, selectedSemester) {
        blueprints.filter { it.semester == selectedSemester }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "مركز الاختبارات وبنك الأسئلة",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "اختر اختباراً تدريبياً حسب الصعوبة أو ابدأ الاختبار الشامل لكل مادة مع التصحيح التلقائي الفوري.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Comprehensive Exams Carousel
        if (subjects.isNotEmpty()) {
            item {
                Text(
                    text = "الاختبارات الشاملة للمواد (الفصل $selectedSemester)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(subjects, key = { "comp_${it.id}" }) { subject ->
                        val bp = semesterBlueprints.firstOrNull { it.subjectId == subject.id }
                        val visual = subjectVisualForCode(subject.code)
                        ElevatedCard(
                            onClick = { onStartComprehensiveExam(subject, bp) },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = visual.color.copy(alpha = 0.1f)
                            ),
                            modifier = Modifier
                                .width(228.dp)
                                .testTag("comprehensive_exam_card_${subject.code}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = visual.color)
                                    Text(
                                        text = "اختبار شامل",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = visual.color,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = subject.nameAr,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${bp?.durationMinutes ?: 20} دقيقة • جميع وحدات الفصل",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "تدريبات حسب مستوى الصعوبة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(difficultyOptions) { (key, label) ->
                    FilterChip(
                        selected = selectedDifficulty == key,
                        onClick = { selectedDifficulty = key },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.heightIn(min = 44.dp)
                    )
                }
            }
        }

        items(subjects, key = { it.id }) { subject ->
            val visual = subjectVisualForCode(subject.code)
            ElevatedCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(visual.color.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(visual.icon, contentDescription = null, tint = visual.color)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subject.nameAr,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "اختيار من متعدد وصح/خطأ",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { onStartSubjectExam(subject, selectedDifficulty) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("hub_start_exam_${subject.code}")
                    ) {
                        Text("ابدأ")
                    }
                }
            }
        }

        if (recentAttempts.isNotEmpty()) {
            item {
                Text(
                    text = "سجل اختباراتك السابقة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(recentAttempts, key = { it.id }) { attempt ->
                ElevatedCard(
                    onClick = { onOpenResult(attempt.id) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(attempt.examTitleAr, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (attempt.isComprehensive) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "شامل",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${attempt.correctCount}/${attempt.totalQuestions} صحيحة • +${attempt.starsEarned} نجمة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = if (attempt.scorePercent >= 50) SuccessGreenBg else DangerRedBg,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${attempt.scorePercent}%",
                                color = if (attempt.scorePercent >= 50) SuccessGreen else DangerRed,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamPlayScreen(
    state: ExamSessionUiState,
    onChangeDifficulty: (String) -> Unit,
    onSelectAnswer: (String, Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showExitConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(state.timeRemainingSeconds) {
        if (state.timeRemainingSeconds == 0 && state.questions.isNotEmpty() && !state.isSubmitted) {
            onSubmit()
        }
    }

    BackHandler(enabled = !state.isSubmitted && state.questions.isNotEmpty()) {
        showExitConfirm = true
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("إنهاء الاختبار؟") },
            text = { Text("إذا خرجت الآن فلن يتم احتساب نتيجتك الحالية.") },
            confirmButton = {
                TextButton(onClick = { showExitConfirm = false; onExit() }) {
                    Text("خروج")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text("متابعة الاختبار")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.examTitleAr.ifBlank { "الاختبار التفاعلي" },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (state.questions.isNotEmpty() && !state.isSubmitted) showExitConfirm = true
                        else onExit()
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    val rem = state.timeRemainingSeconds
                    if (rem != null) {
                        val mins = rem / 60
                        val secs = rem % 60
                        Surface(
                            color = if (rem <= 60) DangerRedBg else MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "%02d:%02d".format(mins, secs),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!state.isComprehensive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to "شامل",
                        DifficultyLevel.EASY.name to "سهل",
                        DifficultyLevel.MEDIUM.name to "متوسط",
                        DifficultyLevel.HARD.name to "صعب"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = state.selectedDifficulty == key,
                            onClick = { onChangeDifficulty(key) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = "وضع الاختبار الشامل للمادة (+2 نجمة إضافية عند النجاح)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.questions.isEmpty() -> {
                    ElevatedCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Rounded.HelpOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = state.errorMessage ?: "لا توجد أسئلة متاحة حالياً.",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Button(onClick = onExit) {
                                Text("العودة")
                            }
                        }
                    }
                }
                else -> {
                    val question = state.questions[state.currentQuestionIndex]
                    val progress = (state.currentQuestionIndex + 1).toFloat() / state.questions.size.toFloat()
                    val selectedIndex = state.selectedAnswers[question.id]

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "السؤال ${state.currentQuestionIndex + 1} من ${state.questions.size}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "تمت الإجابة على ${state.selectedAnswers.size} من ${state.questions.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ElevatedCard(
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    DifficultyBadge(difficulty = question.difficulty)
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = question.questionType.titleAr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    VerificationBadge(status = question.verificationStatus)
                                }

                                Text(
                                    text = question.questionTextAr,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        QuestionOptionsList(
                            question = question,
                            selectedIndex = selectedIndex,
                            onSelect = { idx -> onSelectAnswer(question.id, idx) }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onPrevious,
                            enabled = state.currentQuestionIndex > 0,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("exam_prev_button")
                        ) {
                            Text("السابق")
                        }

                        if (state.currentQuestionIndex < state.questions.size - 1) {
                            Button(
                                onClick = onNext,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("exam_next_button")
                            ) {
                                Text("التالي")
                            }
                        } else {
                            Button(
                                onClick = onSubmit,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("exam_submit_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تصحيح وإنهاء")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionOptionsList(
    question: QuestionEntity,
    selectedIndex: Int?,
    onSelect: (Int) -> Unit
) {
    val options = if (question.questionType == QuestionType.TRUE_FALSE) {
        listOf("صح", "خطأ")
    } else {
        listOf(question.optionA, question.optionB, question.optionC, question.optionD)
            .filter { it.isNotBlank() }
    }
    val arabicPrefixes = listOf("أ", "ب", "ج", "د")

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.forEachIndexed { idx, optionText ->
            val isSelected = selectedIndex == idx
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
                label = "optionBg"
            )
            val borderColor = if (isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline

            Surface(
                color = bgColor,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelect(idx) }
                    .testTag("exam_option_$idx")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (question.questionType == QuestionType.TRUE_FALSE) {
                                if (idx == 0) "✓" else "✕"
                            } else {
                                arabicPrefixes.getOrElse(idx) { "${idx + 1}" }
                            },
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = optionText,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "مختار",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamResultScreen(
    attempt: ExamAttemptEntity?,
    details: List<ExamAnswerDetailEntity>,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("النتيجة الفورية للاختبار", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBackHome) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (attempt == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    val passed = attempt.scorePercent >= 50
                    ElevatedCard(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (passed) SuccessGreenBg else WarningOrangeBg
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (passed) Icons.Rounded.EmojiEvents else Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = if (passed) SuccessGreen else WarningOrange,
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                text = "${attempt.scorePercent}%",
                                style = MaterialTheme.typography.displayLarge,
                                color = if (passed) SuccessGreen else WarningOrange,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    attempt.scorePercent >= 90 -> "ممتاز يا بطل! أداء رائع"
                                    attempt.scorePercent >= 75 -> "أحسنت! مستوى جيد جداً"
                                    attempt.scorePercent >= 50 -> "جيد! استمر في التدريب"
                                    else -> "تحتاج لمراجعة الدرس والمحاولة مرة أخرى"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "أجبت بشكل صحيح على ${attempt.correctCount} من ${attempt.totalQuestions} أسئلة • ربحت ${attempt.starsEarned} نجوم",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                item {
                    ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("تحليل الأداء حسب مستوى الصعوبة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DifficultyBreakdownChip("سهل", attempt.easyCorrect, attempt.easyTotal, SuccessGreen, Modifier.weight(1f))
                                DifficultyBreakdownChip("متوسط", attempt.mediumCorrect, attempt.mediumTotal, SunnyAmber, Modifier.weight(1f))
                                DifficultyBreakdownChip("صعب", attempt.hardCorrect, attempt.hardTotal, DangerRed, Modifier.weight(1f))
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "مراجعة الإجابات والتفسير",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(details, key = { it.id }) { item ->
                    ElevatedCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DifficultyBadge(difficulty = item.difficulty)
                                Icon(
                                    imageVector = if (item.isCorrect) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                    contentDescription = null,
                                    tint = if (item.isCorrect) SuccessGreen else DangerRed
                                )
                            }
                            Text(
                                text = item.questionTextAr,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (item.explanationAr.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "التفسير: ${item.explanationAr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Button(
                        onClick = onBackHome,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("result_back_home_button")
                    ) {
                        Text("العودة إلى الرئيسية")
                    }
                }
            }
        }
    }
}

@Composable
private fun DifficultyBreakdownChip(
    label: String,
    correct: Int,
    total: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
            Text(
                text = if (total > 0) "$correct / $total" else "—",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
