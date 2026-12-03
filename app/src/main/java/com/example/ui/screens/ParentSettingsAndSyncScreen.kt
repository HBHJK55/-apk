package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.ChildProfileEntity
import com.example.domain.model.ChildAvatar
import com.example.domain.model.GradeLevel
import com.example.domain.model.SyncStatus
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ConnectivityStatusPill
import com.example.ui.state.ParentDashboardUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentSettingsAndSyncScreen(
    state: ParentDashboardUiState,
    onSaveChild: (existingId: String?, name: String, grade: Int, avatarId: String) -> Unit,
    onDeleteChild: (String) -> Unit,
    onUpdatePin: (String) -> Unit,
    onToggleOfflineOnly: (Boolean) -> Unit,
    onToggleRequirePinSwitch: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSaveCloudEndpoint: (String) -> Unit,
    onTriggerSync: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showChildDialog by remember { mutableStateOf(false) }
    var editingChild by remember { mutableStateOf<ChildProfileEntity?>(null) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var endpointInput by remember(state.preferences.cloudEndpointUrl) {
        mutableStateOf(state.preferences.cloudEndpointUrl)
    }

    if (showChildDialog) {
        ChildProfileEditorDialog(
            existing = editingChild,
            onDismiss = { showChildDialog = false; editingChild = null },
            onSave = { name, grade, avatar ->
                onSaveChild(editingChild?.id, name, grade, avatar)
                showChildDialog = false
                editingChild = null
            }
        )
    }

    if (showChangePinDialog) {
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinErr by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            title = { Text("تغيير الرمز السري لولي الأمر") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) { newPin = it; pinErr = null } },
                        label = { Text("الرمز السري الجديد (4 أرقام)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) { confirmPin = it; pinErr = null } },
                        label = { Text("تأكيد الرمز السري") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    if (pinErr != null) {
                        Text(pinErr!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    when {
                        newPin.length != 4 -> pinErr = "يجب أن يتكون الرمز من 4 أرقام"
                        newPin != confirmPin -> pinErr = "الرمزان غير متطابقين"
                        else -> {
                            onUpdatePin(newPin)
                            showChangePinDialog = false
                        }
                    }
                }) { Text("تحديث") }
            },
            dismissButton = { TextButton(onClick = { showChangePinDialog = false }) { Text("إلغاء") } }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("الأبناء والأمان والمزامنة", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Children Management Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("حسابات الأبناء (الصف 1 إلى 6)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FilledTonalButton(
                        onClick = { editingChild = null; showChildDialog = true },
                        modifier = Modifier.testTag("add_child_button")
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إضافة طالب")
                    }
                }
            }

            items(state.children, key = { it.id }) { child ->
                ElevatedCard(shape = RoundedCornerShape(18.dp)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AvatarBadge(avatarId = child.avatarId, size = 44.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(child.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${GradeLevel.fromNumber(child.gradeNumber).titleAr} • ${child.totalStars} نجمة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { editingChild = child; showChildDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "تعديل")
                        }
                        if (state.children.size > 1) {
                            IconButton(onClick = { onDeleteChild(child.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف")
                            }
                        }
                    }
                }
            }

            // Security & Preferences Section
            item {
                Text("إعدادات ولي الأمر الآمنة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item {
                ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("الرمز السري لولي الأمر", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("محفوظ بتشفير SHA-256 محلياً", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { showChangePinDialog = true }) {
                                Text("تغيير الرمز")
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("وضع عدم الاتصال الكامل", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("منع أي اتصال خارجي والاكتفاء بالتخزين المحلي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.preferences.offlineOnlyMode,
                                onCheckedChange = onToggleOfflineOnly
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("تنبيه حماية عند تبديل الطالب", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("إرشاد ولي الأمر عند تبديل حسابات الأبناء", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.preferences.requirePinForChildSwitch,
                                onCheckedChange = onToggleRequirePinSwitch
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("المظهر الداكن", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("تبديل ألوان التطبيق للوضع الليلي", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.preferences.isDarkTheme,
                                onCheckedChange = onToggleDarkTheme
                            )
                        }
                    }
                }
            }

            // Cloud Sync Architecture Section
            item {
                Text("مركز المزامنة السحابية المستقبلية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            item {
                val pending = state.syncQueue.count { it.status != SyncStatus.SYNCED }
                ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ConnectivityStatusPill(
                            isOnline = state.isOnline,
                            offlineOnlyMode = state.preferences.offlineOnlyMode
                        )
                        Text(
                            text = "السجلات المنتظرة للمزامنة: $pending سجل (نتائج اختبارات، تعديلات منهج، وحسابات).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        OutlinedTextField(
                            value = endpointInput,
                            onValueChange = { endpointInput = it },
                            label = { Text("رابط خادم المزامنة السحابي (اختياري)") },
                            placeholder = { Text("https://api.madrasati.example.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onSaveCloudEndpoint(endpointInput) },
                                modifier = Modifier.weight(1f)
                            ) { Text("حفظ الرابط") }
                            Button(
                                onClick = onTriggerSync,
                                enabled = !state.isSyncing,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("sync_now_button")
                            ) {
                                Text(if (state.isSyncing) "جاري المزامنة..." else "مزامنة الآن")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChildProfileEditorDialog(
    existing: ChildProfileEntity?,
    onDismiss: () -> Unit,
    onSave: (String, Int, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var grade by remember { mutableIntStateOf(existing?.gradeNumber ?: 1) }
    var avatar by remember { mutableStateOf(existing?.avatarId ?: ChildAvatar.STAR.id) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "إضافة طالب جديد" else "تعديل بيانات الطالب") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم الطالب") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("الصف الدراسي:", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GradeLevel.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { g ->
                                FilterChip(
                                    selected = grade == g.number,
                                    onClick = { grade = g.number },
                                    label = { Text(g.shortTitleAr) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                Text("الشخصية:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ChildAvatar.entries.forEach { av ->
                        val selected = avatar == av.id
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .then(
                                    if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    else Modifier
                                )
                                .clickable { avatar = av.id },
                            contentAlignment = Alignment.Center
                        ) {
                            AvatarBadge(avatarId = av.id, size = 36.dp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (name.isNotBlank()) onSave(name, grade, avatar) }) {
                Text("حفظ")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
