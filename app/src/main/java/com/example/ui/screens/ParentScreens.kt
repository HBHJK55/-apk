package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.GradeLevel
import com.example.domain.model.SyncStatus
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ConnectivityStatusPill
import com.example.ui.components.subjectVisualForCode
import com.example.ui.state.ParentDashboardUiState
import com.example.ui.theme.DangerRed
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SunnyAmber
import kotlin.math.roundToInt

@Composable
fun ParentPinGateScreen(
    errorMessage: String?,
    onVerifyPin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var enteredPin by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "حماية ولي الأمر",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "بوابة ولي الأمر الآمنة",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "أدخل الرمز السري المكون من 4 أرقام للوصول إلى تقارير التقدم وإدارة المنهج والإعدادات",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(22.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(4) { index ->
                val filled = index < enteredPin.length
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            if (filled) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(26.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("مسح", "0", "⌫")
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { key ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = CircleShape,
                            tonalElevation = 2.dp,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .clickable {
                                    when (key) {
                                        "مسح" -> enteredPin = ""
                                        "⌫" -> if (enteredPin.isNotEmpty()) enteredPin = enteredPin.dropLast(1)
                                        else -> {
                                            if (enteredPin.length < 4) {
                                                enteredPin += key
                                                if (enteredPin.length == 4) {
                                                    val attempt = enteredPin
                                                    enteredPin = ""
                                                    onVerifyPin(attempt)
                                                }
                                            }
                                        }
                                    }
                                }
                                .testTag("pin_key_$key")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "⌫") {
                                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "حذف")
                                } else {
                                    Text(
                                        text = key,
                                        style = if (key == "مسح") MaterialTheme.typography.labelLarge
                                        else MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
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
fun ParentDashboardScreen(
    state: ParentDashboardUiState,
    onSelectChild: (String) -> Unit,
    onOpenCms: () -> Unit,
    onOpenSettingsAndSync: () -> Unit,
    onLockParent: () -> Unit,
    onTriggerSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedChild = state.children.firstOrNull { it.id == state.selectedChildId }
        ?: state.children.firstOrNull()
    val childAttempts = remember(state.allAttempts, selectedChild) {
        if (selectedChild == null) emptyList()
        else state.allAttempts.filter { it.childId == selectedChild.id }
    }
    val childLessonsDone = remember(state.allLessonProgress, selectedChild) {
        if (selectedChild == null) 0
        else state.allLessonProgress.count { it.childId == selectedChild.id && it.isCompleted }
    }
    val childActivitiesDone = remember(state.allActivityCompletions, selectedChild) {
        if (selectedChild == null) 0
        else state.allActivityCompletions.count { it.childId == selectedChild.id && it.isCompleted }
    }
    val childSubjects = remember(state.allSubjects, selectedChild) {
        if (selectedChild == null) emptyList()
        else state.allSubjects.filter { it.gradeNumber == selectedChild.gradeNumber }
    }
    val pendingSyncCount = state.syncQueue.count { it.status != SyncStatus.SYNCED }
    var showFullReportDialog by remember { mutableStateOf(false) }

    if (showFullReportDialog && selectedChild != null) {
        val avgScore = if (childAttempts.isEmpty()) 0 else childAttempts.map { it.scorePercent }.average().roundToInt()
        val compCount = childAttempts.count { it.isComprehensive }
        val easyAcc = accuracyPercent(childAttempts.sumOf { it.easyCorrect }, childAttempts.sumOf { it.easyTotal })
        val medAcc = accuracyPercent(childAttempts.sumOf { it.mediumCorrect }, childAttempts.sumOf { it.mediumTotal })
        val hardAcc = accuracyPercent(childAttempts.sumOf { it.hardCorrect }, childAttempts.sumOf { it.hardTotal })

        AlertDialog(
            onDismissRequest = { showFullReportDialog = false },
            title = { Text("تقرير التقدم التفصيلي — ${selectedChild.name}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(GradeLevel.fromNumber(selectedChild.gradeNumber).titleAr, fontWeight = FontWeight.Bold)
                    HorizontalDivider()
                    Text("• الدروس المذاكرة: $childLessonsDone درس")
                    Text("• الأنشطة والتدريبات المنجزة: $childActivitiesDone نشاط")
                    Text("• إجمالي الاختبارات: ${childAttempts.size} (منها $compCount اختبار شامل)")
                    Text("• المتوسط العام للدرجات: ${if (childAttempts.isEmpty()) "—" else "$avgScore%"}")
                    Text("• إجمالي النجوم المكتسبة: ${selectedChild.totalStars}")
                    HorizontalDivider()
                    Text("الدقة حسب مستوى الصعوبة:", fontWeight = FontWeight.Bold)
                    Text("  - أسئلة سهلة: $easyAcc")
                    Text("  - أسئلة متوسطة: $medAcc")
                    Text("  - أسئلة صعبة: $hardAcc")
                    HorizontalDivider()
                    Text("ملخص المواد:", fontWeight = FontWeight.Bold)
                    childSubjects.forEach { subject ->
                        val subAttempts = childAttempts.filter { it.subjectId == subject.id }
                        val subAvg = if (subAttempts.isEmpty()) "لم يُختبر" else "${subAttempts.map { it.scorePercent }.average().roundToInt()}%"
                        Text("  • ${subject.nameAr}: $subAvg (${subAttempts.size} محاولة)")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFullReportDialog = false }) { Text("إغلاق") }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "لوحة ولي الأمر",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "مرحباً ${state.parentAccount?.fullName ?: "ولي الأمر"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onLockParent,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("lock_parent_button")
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("قفل")
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_parent_banner_1796315748456),
                        contentDescription = "لوحة متابعة ولي الأمر",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ConnectivityStatusPill(
                            isOnline = state.isOnline,
                            offlineOnlyMode = state.preferences.offlineOnlyMode
                        )
                        FilledTonalButton(
                            onClick = onTriggerSync,
                            enabled = !state.isSyncing,
                            modifier = Modifier.testTag("parent_quick_sync_button")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isSyncing) "جاري المزامنة..." else "مزامنة ($pendingSyncCount)")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ParentActionTile(
                    title = "إدارة المنهج والأنشطة",
                    subtitle = "وحدات، دروس، أنشطة، أسئلة، JSON",
                    icon = Icons.Rounded.LibraryBooks,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onOpenCms,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_cms_button")
                )
                ParentActionTile(
                    title = "الأبناء والأمان والمزامنة",
                    subtitle = "الرمز السري، الحسابات، السحابة",
                    icon = Icons.Rounded.SettingsSuggest,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onOpenSettingsAndSync,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_parent_settings_button")
                )
            }
        }

        if (state.children.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تقارير التقدم والأداء",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectedChild != null) {
                        TextButton(
                            onClick = { showFullReportDialog = true },
                            modifier = Modifier.testTag("open_progress_report_button")
                        ) {
                            Icon(Icons.Rounded.Summarize, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("التقرير المفصل")
                        }
                    }
                }
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.children, key = { it.id }) { child ->
                        val selected = selectedChild?.id == child.id
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectChild(child.id) },
                            leadingIcon = { AvatarBadge(avatarId = child.avatarId, size = 26.dp) },
                            label = {
                                Text("${child.name} (${GradeLevel.fromNumber(child.gradeNumber).shortTitleAr})")
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
        }

        if (selectedChild != null) {
            item {
                val avgScore = if (childAttempts.isEmpty()) 0
                else childAttempts.map { it.scorePercent }.average().roundToInt()

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBox(
                            label = "متوسط الدرجات",
                            value = if (childAttempts.isEmpty()) "—" else "$avgScore%",
                            icon = Icons.Rounded.Insights,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBox(
                            label = "الاختبارات",
                            value = "${childAttempts.size}",
                            icon = Icons.Rounded.AssignmentTurnedIn,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBox(
                            label = "النجوم",
                            value = "${selectedChild.totalStars}",
                            icon = Icons.Rounded.Star,
                            iconTint = SunnyAmber,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricBox(
                            label = "الدروس المذاكرة",
                            value = "$childLessonsDone",
                            icon = Icons.Rounded.MenuBook,
                            iconTint = SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MetricBox(
                            label = "الأنشطة المنجزة",
                            value = "$childActivitiesDone",
                            icon = Icons.Rounded.TaskAlt,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Difficulty Mastery Report Card
            if (childAttempts.isNotEmpty()) {
                item {
                    val easyAcc = accuracyRatio(childAttempts.sumOf { it.easyCorrect }, childAttempts.sumOf { it.easyTotal })
                    val medAcc = accuracyRatio(childAttempts.sumOf { it.mediumCorrect }, childAttempts.sumOf { it.mediumTotal })
                    val hardAcc = accuracyRatio(childAttempts.sumOf { it.hardCorrect }, childAttempts.sumOf { it.hardTotal })

                    ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "تقرير الدقة حسب مستوى الصعوبة",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            ProgressRow("الأسئلة السهلة", easyAcc, SuccessGreen)
                            ProgressRow("الأسئلة المتوسطة", medAcc, SunnyAmber)
                            ProgressRow("الأسئلة الصعبة", hardAcc, DangerRed)
                        }
                    }
                }
            }

            item {
                ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "مستوى الإتقان حسب المادة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        childSubjects.forEach { subject ->
                            val subAttempts = childAttempts.filter { it.subjectId == subject.id }
                            val subAvg = if (subAttempts.isEmpty()) 0
                            else subAttempts.map { it.scorePercent }.average().roundToInt()
                            val visual = subjectVisualForCode(subject.code)

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(subject.nameAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (subAttempts.isEmpty()) "لا توجد محاولات" else "$subAvg% (${subAttempts.size})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { subAvg / 100f },
                                    color = visual.color,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun accuracyPercent(correct: Int, total: Int): String =
    if (total == 0) "لا توجد بيانات" else "${((correct.toFloat() / total) * 100f).roundToInt()}% ($correct/$total)"

private fun accuracyRatio(correct: Int, total: Int): Float =
    if (total == 0) 0f else (correct.toFloat() / total).coerceIn(0f, 1f)

@Composable
private fun ProgressRow(label: String, ratio: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("${(ratio * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { ratio },
            color = color,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
private fun ParentActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = containerColor,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.heightIn(min = 112.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = contentColor)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary
) {
    ElevatedCard(shape = RoundedCornerShape(18.dp), modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
