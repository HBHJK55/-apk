package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.*
import com.example.ui.theme.*

data class SubjectVisual(
    val color: Color,
    val icon: ImageVector
)

fun subjectVisualForCode(code: String): SubjectVisual = when (code) {
    "ARABIC" -> SubjectVisual(SubjectColors.Arabic, Icons.Rounded.MenuBook)
    "MATH" -> SubjectVisual(SubjectColors.Math, Icons.Rounded.Calculate)
    "ENGLISH" -> SubjectVisual(SubjectColors.English, Icons.Rounded.Translate)
    "DISCOVER" -> SubjectVisual(SubjectColors.Science, Icons.Rounded.Explore)
    "SCIENCE" -> SubjectVisual(SubjectColors.Science, Icons.Rounded.Science)
    "SOCIAL" -> SubjectVisual(SubjectColors.SocialStudies, Icons.Rounded.Public)
    "ICT" -> SubjectVisual(SubjectColors.Ict, Icons.Rounded.Computer)
    "RELIGION" -> SubjectVisual(SubjectColors.Religion, Icons.Rounded.AutoAwesome)
    "VALUES" -> SubjectVisual(SubjectColors.Values, Icons.Rounded.Favorite)
    "SKILLS" -> SubjectVisual(SubjectColors.Skills, Icons.Rounded.Handyman)
    else -> SubjectVisual(NileBlue, Icons.Rounded.School)
}

fun avatarIconForId(avatarId: String): Pair<ImageVector, Color> = when (ChildAvatar.fromId(avatarId)) {
    ChildAvatar.STAR -> Icons.Rounded.Star to SunnyAmber
    ChildAvatar.OWL -> Icons.Rounded.Psychology to EmeraldTeal
    ChildAvatar.ROCKET -> Icons.Rounded.RocketLaunch to NileBlue
    ChildAvatar.BOOK -> Icons.Rounded.AutoStories to SubjectColors.English
    ChildAvatar.LION -> Icons.Rounded.EmojiEvents to SubjectColors.Math
    ChildAvatar.PALM -> Icons.Rounded.Park to SubjectColors.Religion
}

@Composable
fun AvatarBadge(
    avatarId: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val (icon, tint) = avatarIconForId(avatarId)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(tint.copy(alpha = 0.24f), tint.copy(alpha = 0.12f))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = ChildAvatar.fromId(avatarId).labelAr,
            tint = tint,
            modifier = Modifier.size(size * 0.58f)
        )
    }
}

@Composable
fun VerificationBadge(
    status: VerificationStatus,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (status) {
        VerificationStatus.VERIFIED_OFFICIAL -> Triple(SuccessGreenBg, SuccessGreen, Icons.Rounded.Verified)
        VerificationStatus.PENDING_REVIEW -> Triple(WarningOrangeBg, WarningOrange, Icons.Rounded.HourglassTop)
        VerificationStatus.DRAFT -> Triple(SurfaceSoft, InkSecondary, Icons.Rounded.EditNote)
        VerificationStatus.TEMPLATE_DEMO -> Triple(SunnyAmberLight, SunnyAmberOnContainer, Icons.Rounded.Science)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = status.titleAr,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DifficultyBadge(
    difficulty: DifficultyLevel,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (difficulty) {
        DifficultyLevel.EASY -> SuccessGreenBg to SuccessGreen
        DifficultyLevel.MEDIUM -> SunnyAmberLight to SunnyAmberOnContainer
        DifficultyLevel.HARD -> DangerRedBg to DangerRed
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = difficulty.titleAr,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OfflineBadge(
    isAvailableOffline: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isAvailableOffline) EmeraldTealLight else SurfaceSoft
    val fg = if (isAvailableOffline) EmeraldTealDark else InkSecondary
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isAvailableOffline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (isAvailableOffline) "محفوظ محلياً" else "يتطلب تحميل",
                style = MaterialTheme.typography.labelSmall,
                color = fg
            )
        }
    }
}

@Composable
fun ConnectivityStatusPill(
    isOnline: Boolean,
    offlineOnlyMode: Boolean,
    modifier: Modifier = Modifier
) {
    val (bg, fg, label, icon) = when {
        offlineOnlyMode -> Quad(SunnyAmberLight, SunnyAmberOnContainer, "وضع عدم الاتصال", Icons.Rounded.FlightTakeoff)
        isOnline -> Quad(EmeraldTealLight, EmeraldTealDark, "متصل • جاهز للمزامنة", Icons.Rounded.Wifi)
        else -> Quad(SurfaceSoft, InkSecondary, "يعمل بدون إنترنت", Icons.Rounded.WifiOff)
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1
            )
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
