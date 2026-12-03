package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ChildProfileEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.SubjectEntity
import com.example.domain.model.GradeLevel
import com.example.domain.model.Semester
import com.example.ui.components.*
import com.example.ui.state.StudentHomeUiState
import com.example.ui.theme.SunnyAmber
import com.example.ui.theme.SunnyAmberLight
import com.example.ui.theme.SunnyAmberOnContainer

@Composable
fun StudentHomeScreen(
    state: StudentHomeUiState,
    onSelectChild: (String) -> Unit,
    onSelectSemester: (Int) -> Unit,
    onOpenSubject: (SubjectEntity) -> Unit,
    onOpenExamResult: (String) -> Unit,
    onOpenExamsHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeChild = state.activeChild
    var showChildPickerDialog by remember { mutableStateOf(false) }

    if (showChildPickerDialog && activeChild != null) {
        AlertDialog(
            onDismissRequest = { showChildPickerDialog = false },
            title = { Text("تبديل حساب الطالب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.preferences.requirePinForChildSwitch) {
                        Text(
                            text = "ملاحظة: يمكن إدارة تبديل الحسابات بحماية أكبر من إعدادات ولي الأمر.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    state.children.forEach { child ->
                        val isCurrent = child.id == activeChild.id
                        Surface(
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectChild(child.id)
                                    showChildPickerDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarBadge(avatarId = child.avatarId, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(child.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        GradeLevel.fromNumber(child.gradeNumber).titleAr,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (isCurrent) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChildPickerDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header with Active Child & Stars
        item {
            if (activeChild != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = state.children.size > 1) {
                                showChildPickerDialog = true
                            }
                            .padding(vertical = 4.dp)
                            .testTag("active_child_header")
                    ) {
                        AvatarBadge(avatarId = activeChild.avatarId, size = 50.dp)
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "أهلاً يا ${activeChild.name}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (state.children.size > 1) {
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "تبديل الطالب",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = GradeLevel.fromNumber(activeChild.gradeNumber).titleAr,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Surface(
                        color = SunnyAmberLight,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "النجوم",
                                tint = SunnyAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${activeChild.totalStars}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SunnyAmberOnContainer
                            )
                        }
                    }
                }
            }
        }

        // Connectivity + Hero Banner
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ConnectivityStatusPill(
                    isOnline = state.isOnline,
                    offlineOnlyMode = state.preferences.offlineOnlyMode
                )

                Card(
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_student_1796315749298),
                            contentDescription = "بانر مدرستي التعليمي",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.08f),
                                            Color.Black.copy(alpha = 0.68f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = "مذاكرتك منظمة وممتعة",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            val studiedCount = state.lessonProgressMap.values.count { it }
                            val totalLessons = state.gradeLessons.count { it.semester == state.selectedSemester }
                            Text(
                                text = "أنجزت $studiedCount من أصل $totalLessons دروس في هذا الفصل • ${state.recentAttempts.size} اختبارات",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }
        }

        // Semester Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Semester.entries.forEach { sem ->
                    val selected = state.selectedSemester == sem.number
                    FilledTonalButton(
                        onClick = { onSelectSemester(sem.number) },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("semester_tab_${sem.number}")
                    ) {
                        Text(
                            text = sem.titleAr,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Grade-Specific Subjects Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المواد الدراسية",
                    style = MaterialTheme.typography.headlineSmall
                )
                TextButton(onClick = onOpenExamsHub) {
                    Text("مركز الاختبارات")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }

        items(state.subjects.chunked(2)) { rowSubjects ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowSubjects.forEach { subject ->
                    val unitCount = state.gradeUnits.count {
                        it.subjectId == subject.id && it.semester == state.selectedSemester
                    }
                    val lessonCount = state.gradeLessons.count {
                        it.subjectId == subject.id && it.semester == state.selectedSemester
                    }
                    SubjectCard(
                        subject = subject,
                        unitCount = unitCount,
                        lessonCount = lessonCount,
                        onClick = { onOpenSubject(subject) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("subject_card_${subject.code}")
                    )
                }
                if (rowSubjects.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Recent Exam Attempts
        if (state.recentAttempts.isNotEmpty()) {
            item {
                Text(
                    text = "أحدث نتائج الاختبارات",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.recentAttempts.take(6)) { attempt ->
                        RecentAttemptMiniCard(
                            attempt = attempt,
                            onClick = { onOpenExamResult(attempt.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectCard(
    subject: SubjectEntity,
    unitCount: Int,
    lessonCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visual = subjectVisualForCode(subject.code)
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = modifier.heightIn(min = 142.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(visual.color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = visual.icon,
                        contentDescription = subject.nameAr,
                        tint = visual.color,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Surface(
                    color = visual.color.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "$lessonCount درس",
                        style = MaterialTheme.typography.labelSmall,
                        color = visual.color,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column {
                Text(
                    text = subject.nameAr,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (unitCount > 0) "$unitCount وحدة دراسية" else "جاهز لإضافة الوحدات",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RecentAttemptMiniCard(
    attempt: ExamAttemptEntity,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.width(210.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${attempt.scorePercent}%",
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (attempt.scorePercent >= 50) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.Star,
                        contentDescription = null,
                        tint = SunnyAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "+${attempt.starsEarned}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            Text(
                text = attempt.examTitleAr,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${attempt.correctCount} من ${attempt.totalQuestions} إجابات صحيحة",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
