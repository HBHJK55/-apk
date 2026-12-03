package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ChildAvatar
import com.example.domain.model.GradeLevel
import com.example.ui.components.AvatarBadge

@Composable
fun OnboardingScreen(
    onCompleteSetup: (
        parentName: String,
        parentEmail: String,
        parentPin: String,
        childName: String,
        childGrade: Int,
        avatarId: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var parentName by remember { mutableStateOf("") }
    var parentEmail by remember { mutableStateOf("") }
    var parentPin by remember { mutableStateOf("") }
    var childName by remember { mutableStateOf("") }
    var selectedGrade by remember { mutableIntStateOf(4) }
    var selectedAvatar by remember { mutableStateOf(ChildAvatar.ROCKET.id) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_student_1796315749298),
                            contentDescription = "ترحيب تطبيق مدرستي",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                        )
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "أهلاً بكم في مدرستي",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "منصة تعليمية آمنة لطلاب المرحلة الابتدائية في مصر (من الصف الأول إلى السادس)، تعمل محلياً بدون إنترنت وتدعم المزامنة السحابية مستقبلاً.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Parent Account Card
                ElevatedCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "بيانات حساب ولي الأمر",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        OutlinedTextField(
                            value = parentName,
                            onValueChange = { parentName = it; errorMessage = null },
                            label = { Text("اسم ولي الأمر") },
                            placeholder = { Text("مثال: أ. محمد عبد السلام") },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_parent_name")
                        )

                        OutlinedTextField(
                            value = parentEmail,
                            onValueChange = { parentEmail = it },
                            label = { Text("البريد الإلكتروني (اختياري للمزامنة)") },
                            placeholder = { Text("parent@example.com") },
                            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = parentPin,
                            onValueChange = {
                                if (it.length <= 4 && it.all { ch -> ch.isDigit() }) {
                                    parentPin = it
                                    errorMessage = null
                                }
                            },
                            label = { Text("الرمز السري لحماية لوحة ولي الأمر (4 أرقام)") },
                            placeholder = { Text("مثال: 1234") },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_parent_pin")
                        )
                    }
                }

                // First Child Account Card
                ElevatedCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChildCare,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "حساب الطالب الأول",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        OutlinedTextField(
                            value = childName,
                            onValueChange = { childName = it; errorMessage = null },
                            label = { Text("اسم الطالب / الطالبة") },
                            placeholder = { Text("مثال: يوسف") },
                            leadingIcon = { Icon(Icons.Rounded.Face, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_child_name")
                        )

                        Text(
                            text = "اختر الصف الدراسي",
                            style = MaterialTheme.typography.titleSmall
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GradeLevel.entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { grade ->
                                        val isSelected = selectedGrade == grade.number
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { selectedGrade = grade.number },
                                            label = {
                                                Text(
                                                    text = grade.shortTitleAr,
                                                    maxLines = 1
                                                )
                                            },
                                            leadingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            } else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "اختر شخصية الطالب",
                            style = MaterialTheme.typography.titleSmall
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ChildAvatar.entries.forEach { avatar ->
                                val selected = selectedAvatar == avatar.id
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    2.5.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    CircleShape
                                                )
                                            } else Modifier
                                        )
                                        .clickable { selectedAvatar = avatar.id },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AvatarBadge(avatarId = avatar.id, size = 44.dp)
                                }
                            }
                        }
                    }
                }

                if (errorMessage != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage!!,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        when {
                            parentName.isBlank() -> errorMessage = "يرجى إدخال اسم ولي الأمر"
                            parentPin.length != 4 -> errorMessage = "يجب أن يتكون الرمز السري لولي الأمر من 4 أرقام"
                            childName.isBlank() -> errorMessage = "يرجى إدخال اسم الطالب"
                            else -> onCompleteSetup(
                                parentName,
                                parentEmail,
                                parentPin,
                                childName,
                                selectedGrade,
                                selectedAvatar
                            )
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("onboarding_submit_button")
                ) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "ابدأ رحلة التعلم في مدرستي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
