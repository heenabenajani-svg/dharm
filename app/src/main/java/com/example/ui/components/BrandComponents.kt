package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.frostedPanel
import com.example.ui.theme.jellyClickable

@Composable
fun MemberAvatar(
    initials: String,
    accentColor: Color,
    isOnline: Boolean = false,
    size: Dp = 44.dp,
    hasUnviewedStory: Boolean = false,
    isChannel: Boolean = false,
    photoUrl: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    PhotoAvatar(
        photoUrl = photoUrl,
        name = initials,
        accentColor = accentColor,
        size = size,
        isOnline = isOnline,
        hasActiveStory = hasUnviewedStory,
        isChannel = isChannel,
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun DharmAiOrb(
    size: Dp = 44.dp,
    isThinking: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val infinite = rememberInfiniteTransition(label = "dharm_orb")
    val spinDeg by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 1200 else 5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_spin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = if (isThinking) 1.12f else 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 420 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )
    val haloBrush = Brush.radialGradient(
        listOf(
            palette.primary.copy(alpha = if (isThinking) 0.42f else 0.24f),
            palette.secondary.copy(alpha = if (isThinking) 0.22f else 0.10f),
            Color.Transparent
        )
    )
    val brush = Brush.sweepGradient(
        listOf(palette.primary, palette.secondary, palette.tertiary, palette.warning, palette.primary)
    )
    Box(
        modifier = modifier
            .size(size)
            .background(haloBrush, CircleShape)
            .graphicsLayer {
                scaleX = pulse
                scaleY = pulse
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = spinDeg }
                .clip(CircleShape)
                .border(width = if (isThinking) 3.2.dp else 2.4.dp, brush = brush, shape = CircleShape)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.5.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(palette.surfaceHighest, palette.surfaceElevated)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Sangam AI",
                tint = palette.secondary,
                modifier = Modifier.size(size * 0.48f)
            )
        }
    }
}

@Composable
fun SangamLiveBadge(
    label: String,
    accentColor: Color = LocalPulsePalette.current.success,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = accentColor.copy(alpha = 0.16f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accentColor.copy(alpha = 0.48f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                ),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SangamPowerCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentColor: Color = LocalPulsePalette.current.primary,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalPulsePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = palette.surfaceElevated,
        shadowElevation = if (palette.isDark) 0.dp else 4.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = if (palette.isDark) 0.56f else 0.36f),
                    palette.hairlineBorder.copy(alpha = 0.72f),
                    palette.secondary.copy(alpha = if (palette.isDark) 0.34f else 0.22f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accentColor.copy(alpha = if (palette.isDark) 0.08f else 0.04f),
                            Color.Transparent
                        )
                    )
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun SangamGradientHeroBanner(
    imageRes: Int,
    eyebrow: String,
    title: String,
    subtitle: String,
    contentDescription: String,
    accentColor: Color = LocalPulsePalette.current.primary,
    height: Dp = 152.dp,
    trailing: (@Composable () -> Unit)? = null,
    footer: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val previewPainter = if (androidx.compose.ui.platform.LocalInspectionMode.current) {
        androidx.compose.ui.res.painterResource(imageRes)
    } else null

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = height),
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF07111A),
        shadowElevation = if (palette.isDark) 2.dp else 10.dp,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                listOf(
                    accentColor.copy(alpha = 0.78f),
                    palette.secondary.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.16f)
                )
            )
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            coil.compose.AsyncImage(
                model = imageRes,
                contentDescription = contentDescription,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xE8050B12),
                                Color(0xB8050B12),
                                Color(0x40050B12)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SangamLiveBadge(label = eyebrow, accentColor = Color(0xFF4ADE80))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.80f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (trailing != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        trailing()
                    }
                }
                if (footer != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = footer
                    )
                }
            }
        }
    }
}

@Composable
fun RoleBadge(role: MemberRole, modifier: Modifier = Modifier) {
    val palette = LocalPulsePalette.current
    val badgeColor = when (role) {
        MemberRole.EVERYDAY_USER -> palette.primary
        MemberRole.FRIEND_FAMILY -> palette.tertiary
        MemberRole.CREATOR -> palette.secondary
        MemberRole.BUSINESS_OWNER -> palette.warning
        MemberRole.FOUNDER_CEO -> palette.warning
        MemberRole.CLIENT_PARTNER -> palette.tertiary
        MemberRole.TECH_LEAD -> palette.primary
        MemberRole.FRONTEND_DEV -> palette.secondary
        MemberRole.BACKEND_DEV -> palette.info
        MemberRole.UI_UX_DESIGNER -> palette.tertiary
        MemberRole.QA_ENGINEER -> palette.success
        MemberRole.DEVOPS -> palette.danger
        MemberRole.AI_ASSISTANT -> palette.secondary
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = badgeColor.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.4f))
    ) {
        Text(
            text = role.badgeCode,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun LiveStatusChip(
    status: LiveDevStatus,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val statusColor = when (status) {
        LiveDevStatus.CODING -> palette.primary
        LiveDevStatus.CLOSING_DEAL -> palette.warning
        LiveDevStatus.IN_MEETING -> palette.tertiary
        LiveDevStatus.COFFEE_POWERED -> palette.secondary
        LiveDevStatus.IN_REVIEW -> palette.secondary
        LiveDevStatus.DEBUGGING -> palette.danger
        LiveDevStatus.DEPLOYING -> palette.warning
        LiveDevStatus.FOCUS_MODE -> palette.textMuted
        LiveDevStatus.ONLINE -> palette.success
    }
    Surface(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(100.dp))
                        .jellyClickable(onClick = onClick)
                } else Modifier
            ),
        shape = RoundedCornerShape(100.dp),
        color = statusColor.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = status.emoji, fontSize = 11.sp)
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = statusColor
            )
        }
    }
}

@Composable
fun DeliveryTicks(status: MessageDeliveryStatus) {
    val palette = LocalPulsePalette.current
    val icon = when (status) {
        MessageDeliveryStatus.SENDING -> Icons.Rounded.Schedule
        MessageDeliveryStatus.SENT -> Icons.Rounded.Check
        MessageDeliveryStatus.DELIVERED -> Icons.Rounded.DoneAll
        MessageDeliveryStatus.SEEN -> Icons.Rounded.DoneAll
    }
    val tint = when (status) {
        MessageDeliveryStatus.SEEN -> palette.tickSeen
        else -> palette.textMuted
    }
    Icon(
        imageVector = icon,
        contentDescription = status.name,
        tint = tint,
        modifier = Modifier.size(15.dp)
    )
}

@Composable
fun FileTypeVisualBadge(
    extension: String,
    category: FileCategory,
    isFolder: Boolean = false,
    size: Dp = 40.dp
) {
    val palette = LocalPulsePalette.current
    val (bg, icon) = when {
        isFolder || extension == "folder" -> palette.warning to Icons.Rounded.FolderZip
        category == FileCategory.CODE -> palette.secondary to Icons.Rounded.Code
        category == FileCategory.IMAGE_DESIGN -> palette.tertiary to Icons.Rounded.Image
        category == FileCategory.AUDIO_VIDEO -> palette.primary to Icons.Rounded.AudioFile
        category == FileCategory.BINARY_EXEC -> palette.danger to Icons.Rounded.Android
        category == FileCategory.ARCHIVE_FOLDER -> palette.warning to Icons.Rounded.Inventory2
        else -> palette.info to Icons.Rounded.Description
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp))
            .background(bg.copy(alpha = 0.16f))
            .border(1.dp, bg.copy(alpha = 0.42f), RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = category.label,
                tint = bg,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (isFolder) "DIR" else extension.uppercase().take(4),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = bg
            )
        }
    }
}

@Composable
fun DesktopToastOverlay(
    toasts: List<ToastNotification>,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    Column(
        modifier = modifier
            .widthIn(max = 340.dp)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        toasts.forEach { toast ->
            AnimatedVisibility(
                visible = true,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedPanel(palette, cornerRadius = 14.dp, elevated = true)
                        .clickable { onDismiss(toast.id) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(toast.accentHex))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = toast.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = toast.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { onDismiss(toast.id) },
                        modifier = Modifier.testTag("dismiss_toast_${toast.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss notification",
                            tint = palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
