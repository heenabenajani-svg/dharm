package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Forward
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import com.example.utils.SecurityUtils
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.DharmStarterData
import com.example.model.*
import com.example.ui.theme.AnimationLevel
import com.example.ui.theme.FunnyPopIn
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.jellyClickable
import com.example.utils.FileInspector
import com.example.utils.RichTextFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubbleItem(
    message: ChatMessage,
    sender: TeamMember?,
    replyTarget: ChatMessage?,
    replySenderName: String?,
    isChannelOrGroup: Boolean,
    members: List<TeamMember>,
    animationLevel: AnimationLevel = AnimationLevel.ULTRA_FLUID,
    isPlayingVoice: Boolean,
    voiceProgress: Float,
    onReply: () -> Unit,
    onReact: (String) -> Unit,
    onToggleStar: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit,
    onDeleteForMe: () -> Unit,
    onDeleteForEveryone: () -> Unit,
    onForward: () -> Unit,
    onConvertToTask: () -> Unit,
    onInspectAttachment: (AttachmentItem) -> Unit,
    onToggleVoicePlay: () -> Unit,
    onVotePoll: (String) -> Unit,
    onCycleTaskStatus: (String) -> Unit,
    onCycleDealStatus: (String) -> Unit,
    onAiReviewSnippet: (CodeSnippetPayload) -> Unit,
    onExportMp4: (String, String) -> Unit = { _, _ -> },
    onRemixAttachment: (AttachmentItem) -> Unit = {},
    onToggleBookmark: () -> Unit = {},
    onShareWhatsApp: () -> Unit = {},
    onShareInstagram: () -> Unit = {},
    isFirstInGroup: Boolean = true,
    isLastInGroup: Boolean = true,
    voicePlaybackSpeed: Float = 1.0f,
    onCycleVoiceSpeed: () -> Unit = {},
    onOpenViewOnce: () -> Unit = {},
    onShowMessageInfo: () -> Unit = {},
    onOpenRevisionHistory: () -> Unit = {},
    onRetryFailed: () -> Unit = {},
    translatedText: String? = null,
    onTranslate: () -> Unit = {},
    onReadAloud: (String) -> Unit = {},
    onAddComment: (String) -> Unit = {},
    onToggleCommentLike: (String) -> Unit = {},
    onDeleteComment: (String) -> Unit = {},
    onCopyText: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dragOffset = remember(message.id) { Animatable(0f) }
    var hapticTriggered by remember(message.id) { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showSpoilerText by remember(message.id) { mutableStateOf(false) }
    var showHeartBurst by remember(message.id) { mutableStateOf(false) }
    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            kotlinx.coroutines.delay(680)
            showHeartBurst = false
        }
    }
    val isMine = message.senderId == DharmStarterData.CURRENT_USER_ID
    val isAiMessage = message.senderId == DharmStarterData.DHARM_AI_ID ||
        message.kind == MessageKind.AI_RESPONSE ||
        message.kind == MessageKind.AI_VIDEO_REEL

    if (message.kind == MessageKind.SYSTEM) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = palette.surfaceElevated.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, palette.hairlineBorder)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        return
    }

    if (message.kind == MessageKind.CALL_LOG) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = null,
                        tint = palette.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary
                    )
                }
            }
        }
        return
    }

    val bubbleShape = RoundedCornerShape(
        topStart = if (!isMine && !isFirstInGroup) 6.dp else 18.dp,
        topEnd = if (isMine && !isFirstInGroup) 6.dp else 18.dp,
        bottomStart = if (isMine) 18.dp else if (isLastInGroup) 4.dp else 6.dp,
        bottomEnd = if (!isMine) 18.dp else if (isLastInGroup) 4.dp else 6.dp
    )

    FunnyPopIn(animationLevel = animationLevel) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(message.id) {
                if (message.deletedForEveryone) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragOffset.value >= 105f) {
                            onReply()
                        }
                        hapticTriggered = false
                        scope.launch { dragOffset.animateTo(0f, spring()) }
                    },
                    onDragCancel = {
                        hapticTriggered = false
                        scope.launch { dragOffset.animateTo(0f, spring()) }
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (dragOffset.value + dragAmount).coerceIn(0f, 150f)
                        if (next >= 105f && !hapticTriggered) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            hapticTriggered = true
                        }
                        scope.launch { dragOffset.snapTo(next) }
                    }
                )
            }
    ) {
        // Swipe-to-Reply Indicator Icon
        if (dragOffset.value > 18f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 14.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = (dragOffset.value / 105f).coerceIn(0.2f, 0.95f))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Reply,
                    contentDescription = null,
                    tint = palette.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
            .padding(
                start = 12.dp,
                end = 12.dp,
                top = if (isFirstInGroup) 5.dp else 1.5.dp,
                bottom = if (isLastInGroup) 4.dp else 1.5.dp
            ),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!isMine && (isChannelOrGroup || isAiMessage)) {
                if (!isLastInGroup) {
                    Spacer(modifier = Modifier.width(32.dp))
                } else if (isAiMessage) {
                    DharmAiOrb(size = 32.dp, isThinking = message.isAiStreaming)
                } else {
                    MemberAvatar(
                        initials = sender?.initials ?: "TM",
                        accentColor = Color(sender?.accentHex ?: 0xFF38BDF8),
                        isOnline = sender?.isOnline == true,
                        size = 32.dp,
                        photoUrl = sender?.photoUrl
                    )
                }
            }

            Box {
                Surface(
                    modifier = Modifier
                        .widthIn(min = 104.dp, max = 330.dp)
                        .clip(bubbleShape)
                        .combinedClickable(
                            onClick = {
                                when {
                                    message.isViewOnce && !message.viewOnceOpened && !message.deletedForEveryone -> onOpenViewOnce()
                                    message.text.contains("||") -> showSpoilerText = !showSpoilerText
                                    else -> showMenu = true
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showMenu = true
                            },
                            onDoubleClick = {
                                if (!message.deletedForEveryone) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showHeartBurst = true
                                    onReact("❤️")
                                }
                            }
                        )
                        .testTag("message_bubble_${message.id}"),
                    shape = bubbleShape,
                    color = when {
                        isAiMessage -> palette.secondary.copy(alpha = if (palette.isDark) 0.11f else 0.08f)
                        isMine -> palette.outgoingBubble
                        else -> palette.incomingBubble
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            isAiMessage -> palette.secondary.copy(alpha = 0.45f)
                            isMine -> palette.outgoingBubbleBorder
                            else -> palette.incomingBubbleBorder
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Header for first incoming message of a group/channel burst
                        if (!isMine && isFirstInGroup && (isChannelOrGroup || isAiMessage) && sender != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = sender.name,
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                                    color = if (isAiMessage) palette.secondary else Color(sender.accentHex)
                                )
                            }
                        }

                        if (message.forwardedFromName != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Forward,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Forwarded from ${message.forwardedFromName}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                    color = palette.textMuted
                                )
                            }
                        }

                        if (replyTarget != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.background.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 9.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(28.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(palette.primary)
                                    )
                                    Column {
                                        Text(
                                            text = replySenderName ?: "Reply",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.primary
                                        )
                                        Text(
                                            text = replyTarget.text.ifBlank {
                                                replyTarget.codeSnippet?.title
                                                    ?: replyTarget.attachments.firstOrNull()?.name
                                                    ?: "Attachment"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (message.deletedForEveryone) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "This message was deleted",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                    color = palette.textMuted
                                )
                            }
                        } else if (message.isViewOnce) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (message.viewOnceOpened) palette.textMuted.copy(alpha = 0.2f) else palette.primary.copy(alpha = 0.22f))
                                        .border(
                                            1.dp,
                                            if (message.viewOnceOpened) palette.textMuted else palette.primary,
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "1",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (message.viewOnceOpened) palette.textMuted else palette.primary
                                    )
                                }
                                Text(
                                    text = if (message.viewOnceOpened) "Opened" else if (message.attachments.isNotEmpty()) "Photo • Tap to view once" else "Tap to view once",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontStyle = if (message.viewOnceOpened) FontStyle.Italic else FontStyle.Normal,
                                        fontWeight = if (message.viewOnceOpened) FontWeight.Normal else FontWeight.Medium
                                    ),
                                    color = if (message.viewOnceOpened) palette.textMuted else palette.textPrimary
                                )
                            }
                        } else {
                            if (message.text.isNotBlank()) {
                                val displayText = if (showSpoilerText) message.text.replace("||", "") else message.text
                                Text(
                                    text = RichTextFormatter.formatMessageText(displayText, palette),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                if (message.text.contains("||") && !showSpoilerText) {
                                    Text(
                                        text = "Tap to reveal spoiler",
                                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                                        color = palette.textMuted
                                    )
                                }
                                if (!translatedText.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.secondary.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth().padding(top = 3.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Translate,
                                                    contentDescription = null,
                                                    tint = palette.secondary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "Translated (AI)",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.secondary
                                                )
                                            }
                                            Text(
                                                text = translatedText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary
                                            )
                                        }
                                    }
                                }
                            }

                            message.codeSnippet?.let { snippet ->
                                CodeSnippetCard(
                                    snippet = snippet,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(snippet.code))
                                        onCopyText("Copied ${snippet.title}")
                                    },
                                    onTogglePin = onTogglePin,
                                    onAiReview = { onAiReviewSnippet(snippet) }
                                )
                            }

                            message.voiceNote?.let { voice ->
                                VoiceNoteCard(
                                    voice = voice,
                                    isPlaying = isPlayingVoice,
                                    progress = voiceProgress,
                                    playbackSpeed = voicePlaybackSpeed,
                                    onCycleSpeed = onCycleVoiceSpeed,
                                    onTogglePlay = onToggleVoicePlay
                                )
                            }

                            if (message.attachments.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    message.attachments.forEach { att ->
                                        AttachmentCardItem(
                                            item = att,
                                            onClick = { onInspectAttachment(att) },
                                            onRemix = if (att.uriString != null && FileInspector.isImagePreviewable(att.extension)) {
                                                { onRemixAttachment(att) }
                                            } else null
                                        )
                                    }
                                }
                            }

                            message.taskCard?.let { task ->
                                val assignee = members.firstOrNull { it.id == task.assigneeId }
                                TaskCardWidget(
                                    task = task,
                                    assignee = assignee,
                                    onCycleStatus = { onCycleTaskStatus(task.ticketId) }
                                )
                            }

                            message.dealProposal?.let { deal ->
                                DealProposalCardWidget(
                                    deal = deal,
                                    onCycleStatus = { onCycleDealStatus(deal.dealId) }
                                )
                            }

                            message.poll?.let { poll ->
                                PollCardWidget(
                                    poll = poll,
                                    onVote = onVotePoll
                                )
                            }

                            message.videoReel?.let { reel ->
                                VideoReelCardWidget(
                                    reel = reel,
                                    onExportMp4 = onExportMp4,
                                    onShareWhatsApp = onShareWhatsApp,
                                    onShareInstagramStory = onShareInstagram,
                                    comments = message.comments,
                                    onAddComment = onAddComment,
                                    onToggleCommentLike = onToggleCommentLike,
                                    onDeleteComment = onDeleteComment
                                )
                            }

                            message.linkPreview?.let { link ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.background.copy(alpha = 0.65f),
                                    border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = link.domain.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = palette.secondary
                                        )
                                        Text(
                                            text = link.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = link.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Metadata footer row
                        Row(
                            modifier = Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (message.isBookmarked) {
                                Icon(
                                    imageVector = Icons.Rounded.Bookmark,
                                    contentDescription = "Saved",
                                    tint = palette.secondary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            if (message.isStarred) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "Starred",
                                    tint = palette.warning,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            if (message.isPinned) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pinned",
                                    tint = palette.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            if (message.isQueuedOffline && !message.deletedForEveryone) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.warning.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "Queued Offline",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = palette.warning,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            if (message.isFailed && !message.deletedForEveryone) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = palette.danger.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onRetryFailed)
                                        .testTag("retry_failed_${message.id}")
                                ) {
                                    Text(
                                        text = "Failed${message.errorCode?.let { " • $it" } ?: ""} • Retry",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                        color = palette.danger,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (message.isEdited && !message.deletedForEveryone) {
                                Text(
                                    text = "edited",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (message.editHistory.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if (message.editHistory.isNotEmpty()) palette.primary else palette.textMuted,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onOpenRevisionHistory() }
                                        .padding(horizontal = 2.dp)
                                )
                            }
                            Text(
                                text = message.timestampLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            if (isMine && !message.deletedForEveryone) {
                                DeliveryTicks(status = message.deliveryStatus)
                            }
                        }
                    }
                }

                // Instagram-style double-tap floating heart spring burst
                androidx.compose.animation.AnimatedVisibility(
                    visible = showHeartBurst,
                    enter = scaleIn(
                        initialScale = 0.2f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    ) + fadeIn(),
                    exit = scaleOut(targetScale = 1.35f) + fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFFF2E63),
                        modifier = Modifier.size(48.dp)
                    )
                }

                // Message Action Dropdown Menu
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    // Quick emoji reaction bar (WhatsApp + Instagram style)
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("❤️", "😂", "😮", "😢", "🙏", "👍", "🔥").forEach { emoji ->
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        showMenu = false
                                        onReact(emoji)
                                    },
                                shape = CircleShape,
                                color = palette.surfaceElevated
                            ) {
                                Text(
                                    text = emoji,
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Reply") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Reply, null) },
                        onClick = { showMenu = false; onReply() }
                    )
                    if (message.text.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text("Copy text") },
                            leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                            onClick = {
                                showMenu = false
                                clipboard.setText(AnnotatedString(message.text))
                                onCopyText("Copied message text")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Translate (AI)") },
                            leadingIcon = { Icon(Icons.Rounded.Translate, null, tint = palette.secondary) },
                            onClick = {
                                showMenu = false
                                onTranslate()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Read aloud") },
                            leadingIcon = { Icon(Icons.Rounded.VolumeUp, null, tint = palette.primary) },
                            onClick = {
                                showMenu = false
                                onReadAloud(message.text)
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (message.isStarred) "Unstar" else "Star message") },
                        leadingIcon = { Icon(Icons.Rounded.Star, null) },
                        onClick = { showMenu = false; onToggleStar() }
                    )
                    DropdownMenuItem(
                        text = { Text(if (message.isBookmarked) "Remove bookmark" else "Save / Bookmark") },
                        leadingIcon = { Icon(Icons.Rounded.Bookmark, null, tint = palette.secondary) },
                        onClick = { showMenu = false; onToggleBookmark() }
                    )
                    DropdownMenuItem(
                        text = { Text("Share via ChatLine") },
                        leadingIcon = { Icon(Icons.Rounded.Chat, null, tint = Color(0xFF25D366)) },
                        onClick = { showMenu = false; onShareWhatsApp() }
                    )
                    DropdownMenuItem(
                        text = { Text("Share to Snapgram") },
                        leadingIcon = { Icon(Icons.Rounded.AutoStories, null, tint = Color(0xFFE1306C)) },
                        onClick = { showMenu = false; onShareInstagram() }
                    )
                    if (message.codeSnippet != null) {
                        DropdownMenuItem(
                            text = { Text(if (message.isPinned) "Unpin snippet" else "Pin to channel") },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                            onClick = { showMenu = false; onTogglePin() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Forward") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Forward, null) },
                        onClick = { showMenu = false; onForward() }
                    )
                    DropdownMenuItem(
                        text = { Text("Info") },
                        leadingIcon = { Icon(Icons.Rounded.Info, null) },
                        onClick = { showMenu = false; onShowMessageInfo() }
                    )
                    DropdownMenuItem(
                        text = { Text("Convert to Task / Bug") },
                        leadingIcon = { Icon(Icons.Rounded.BugReport, null) },
                        onClick = { showMenu = false; onConvertToTask() }
                    )
                    if (isMine && !message.deletedForEveryone && message.text.isNotBlank()) {
                        DropdownMenuItem(
                            text = { Text("Edit message") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                            onClick = { showMenu = false; onEdit() }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Delete for me") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null) },
                        onClick = { showMenu = false; onDeleteForMe() }
                    )
                    if (isMine && !message.deletedForEveryone) {
                        DropdownMenuItem(
                            text = { Text("Delete for everyone", color = palette.danger) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteForever, null, tint = palette.danger) },
                            onClick = { showMenu = false; onDeleteForEveryone() }
                        )
                    }
                }
            }
        }

        // Reaction Pills Row
        if (message.reactions.isNotEmpty() && !message.deletedForEveryone) {
            Row(
                modifier = Modifier.padding(
                    top = 3.dp,
                    start = if (!isMine && isChannelOrGroup) 40.dp else 4.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                message.reactions.forEach { reaction ->
                    val reactedByMe = DharmStarterData.CURRENT_USER_ID in reaction.userIds
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(100.dp))
                            .jellyClickable { onReact(reaction.emoji) },
                        shape = RoundedCornerShape(100.dp),
                        color = if (reactedByMe) palette.primary.copy(alpha = 0.2f) else palette.surfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (reactedByMe) palette.primary.copy(alpha = 0.6f) else palette.hairlineBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = reaction.emoji, fontSize = 12.sp)
                            Text(
                                text = reaction.userIds.size.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (reactedByMe) palette.primary else palette.textSecondary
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
fun CodeSnippetCard(
    snippet: CodeSnippetPayload,
    onCopy: () -> Unit,
    onTogglePin: () -> Unit,
    onAiReview: (() -> Unit)? = null
) {
    val palette = LocalPulsePalette.current
    val lines = remember(snippet.code) { snippet.code.lines() }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = palette.codeBackground,
        border = BorderStroke(1.dp, palette.hairlineBorder)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.surfaceElevated.copy(alpha = if (palette.isDark) 0.85f else 0.95f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = palette.secondary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = snippet.language.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.secondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = snippet.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onAiReview != null) {
                        IconButton(onClick = onAiReview) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Ask Sangam AI to review code",
                                tint = palette.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pin snippet",
                            tint = if (snippet.isPinned) palette.primary else palette.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy code",
                            tint = palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(10.dp)
            ) {
                Column(modifier = Modifier.padding(end = 10.dp)) {
                    lines.indices.forEach { idx ->
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = palette.codeGutter
                        )
                    }
                }
                Column {
                    lines.forEach { line ->
                        Text(
                            text = RichTextFormatter.highlightCodeLine(line.ifEmpty { " " }, palette.isDark),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceNoteCard(
    voice: VoiceNotePayload,
    isPlaying: Boolean,
    progress: Float,
    playbackSpeed: Float = 1.0f,
    onCycleSpeed: () -> Unit = {},
    onTogglePlay: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val currentSec = (voice.durationSeconds * progress).toInt()
    val displaySec = if (isPlaying) currentSec else voice.durationSeconds
    val formatted = String.format("0:%02d", displaySec)
    val speedLabel = when (playbackSpeed) {
        1.5f -> "1.5x"
        2.0f -> "2x"
        else -> "1x"
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.background.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.primary)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                        tint = palette.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    val bars = voice.waveformBars
                    bars.forEachIndexed { idx, amp ->
                        val barProgress = idx.toFloat() / bars.size.coerceAtLeast(1)
                        val active = isPlaying && barProgress <= progress
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((amp * 26f).coerceAtLeast(5f).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (active) palette.primary else palette.textMuted.copy(alpha = 0.45f))
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = formatted,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = palette.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(onClick = onCycleSpeed)
                            .testTag("voice_speed_toggle")
                    ) {
                        Text(
                            text = speedLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (voice.transcriptHint.isNotBlank()) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = voice.transcriptHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AttachmentCardItem(
    item: AttachmentItem,
    onClick: () -> Unit,
    onRemix: (() -> Unit)? = null
) {
    val palette = LocalPulsePalette.current
    val isFolder = item.folderTree != null || item.extension == "folder"
    val showImageThumb = item.uriString != null && FileInspector.isImagePreviewable(item.extension)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = palette.background.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, palette.hairlineBorder)
    ) {
        Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (showImageThumb) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = item.uriString,
                        contentDescription = item.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .clip(RoundedCornerShape(9.dp))
                    )
                    if (onRemix != null) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(100.dp))
                                .jellyClickable(onClick = onRemix)
                                .testTag("remix_attachment_${item.id}"),
                            shape = RoundedCornerShape(100.dp),
                            color = palette.surface.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Brush, null, tint = palette.secondary, modifier = Modifier.size(13.dp))
                                Text("Remix AI", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            }
                        }
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FileTypeVisualBadge(
                    extension = item.extension,
                    category = item.category,
                    isFolder = isFolder
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = if (item.folderTree != null) {
                        "${item.folderTree.totalFolderCount} folders • ${item.folderTree.totalFileCount} files • ${FileInspector.formatBytes(item.sizeBytes)}"
                    } else {
                        "${item.extension.uppercase()} • ${FileInspector.formatBytes(item.sizeBytes)}"
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = "Inspect file",
                    tint = palette.secondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (item.caption.isNotBlank()) {
                Text(
                    text = item.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }
    }
}

@Composable
fun TaskCardWidget(
    task: TaskCardPayload,
    assignee: TeamMember?,
    onCycleStatus: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val typeColor = when (task.type) {
        TaskType.BUG -> palette.danger
        TaskType.FEATURE -> palette.tertiary
        TaskType.TASK -> palette.secondary
    }
    val statusColor = when (task.status) {
        TaskStatus.TODO -> palette.textMuted
        TaskStatus.IN_PROGRESS -> palette.warning
        TaskStatus.DONE -> palette.success
    }

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = palette.background.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, typeColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = typeColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = task.ticketId,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = typeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${task.priority.label} Priority",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(onClick = onCycleStatus),
                    shape = RoundedCornerShape(100.dp),
                    color = statusColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = task.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
            if (assignee != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MemberAvatar(
                        initials = assignee.initials,
                        accentColor = Color(assignee.accentHex),
                        size = 20.dp
                    )
                    Text(
                        text = "Assigned to ${assignee.name}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }
}

@Composable
fun DealProposalCardWidget(
    deal: DealProposalPayload,
    onCycleStatus: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val statusColor = when (deal.status) {
        DealStatus.DISCOVERY -> palette.secondary
        DealStatus.PROPOSAL_SENT -> palette.warning
        DealStatus.IN_BUILD -> palette.primary
        DealStatus.SHIPPED_PAID -> palette.success
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.background.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.warning.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = deal.dealId,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.warning,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = deal.clientName,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }

                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(onClick = onCycleStatus),
                    shape = RoundedCornerShape(100.dp),
                    color = statusColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = deal.status.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "🤝 ${deal.title}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )

            Text(
                text = deal.executiveSummary,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )

            if (deal.funnyTagline.isNotBlank()) {
                Text(
                    text = "\"${deal.funnyTagline}\"",
                    style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                    color = palette.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.surfaceElevated,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Budget", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        Text(
                            text = "$${deal.estimatedBudgetUsd}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.primary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.surfaceElevated,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Timeline", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        Text(
                            text = "${deal.timelineWeeks} weeks",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.secondary
                        )
                    }
                }
            }

            if (deal.milestones.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Milestones",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textMuted
                    )
                    deal.milestones.forEachIndexed { idx, m ->
                        Text(
                            text = "${idx + 1}. $m",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PollCardWidget(
    poll: PollPayload,
    onVote: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val totalVotes = poll.options.sumOf { it.voterIds.size }.coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = palette.background.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, palette.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Poll,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = poll.question,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            }

            poll.options.forEach { opt ->
                val voted = DharmStarterData.CURRENT_USER_ID in opt.voterIds
                val fraction = opt.voterIds.size.toFloat() / totalVotes
                val pct = (fraction * 100).toInt()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceElevated)
                        .border(
                            1.dp,
                            if (voted) palette.primary else palette.hairlineBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onVote(opt.id) }
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .fillMaxWidth(fraction)
                            .background(palette.primary.copy(alpha = if (voted) 0.24f else 0.12f))
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = opt.text,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (voted) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$pct% (${opt.voterIds.size})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (voted) palette.primary else palette.textMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VideoReelCardWidget(
    reel: VideoReelPayload,
    onExportMp4: (String, String) -> Unit,
    onShareWhatsApp: (() -> Unit)? = null,
    onShareInstagramStory: (() -> Unit)? = null,
    comments: List<PostComment> = emptyList(),
    onOpenComments: (() -> Unit)? = null,
    onAddComment: ((String) -> Unit)? = null,
    onToggleCommentLike: ((String) -> Unit)? = null,
    onDeleteComment: ((String) -> Unit)? = null
) {
    val palette = LocalPulsePalette.current
    if (reel.scenes.isEmpty()) return

    var isPlaying by remember { mutableStateOf(true) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var showInlineComments by remember(reel.reelId) { mutableStateOf(false) }
    var commentDraft by remember(reel.reelId) { mutableStateOf("") }
    val sceneDuration = reel.sceneDurationSeconds.coerceIn(1.2f, 6.0f)
    val totalDuration = (reel.scenes.size * sceneDuration).coerceAtLeast(sceneDuration)

    // Preload all scene keyframe bitmaps into memory on Dispatchers.IO to eliminate transition flicker
    val preloadedFrames by produceState<List<ImageBitmap?>>(
        initialValue = List(reel.scenes.size) { null },
        key1 = reel.reelId,
        key2 = reel.scenes
    ) {
        value = withContext(Dispatchers.IO) {
            reel.scenes.map { sc ->
                runCatching {
                    BitmapFactory.decodeFile(sc.imagePath)?.asImageBitmap()
                }.getOrNull()
            }
        }
    }

    LaunchedEffect(isPlaying, reel.reelId, totalDuration) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive && isPlaying) {
            withFrameNanos { now ->
                if (lastNanos == 0L) lastNanos = now
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = now
                elapsedSec = (elapsedSec + dt) % totalDuration
            }
        }
    }

    val sceneIdx = (elapsedSec / sceneDuration).toInt().coerceIn(0, reel.scenes.lastIndex)
    val sceneProgress = ((elapsedSec % sceneDuration) / sceneDuration).coerceIn(0f, 1f)
    val currentScene = reel.scenes[sceneIdx]
    val nextSceneIdx = (sceneIdx + 1).takeIf { it < reel.scenes.size }

    val scale = when (currentScene.motionType.uppercase()) {
        "ZOOM_OUT" -> 1.16f - 0.14f * sceneProgress
        else -> 1.03f + 0.14f * sceneProgress
    }
    val tx = when (currentScene.motionType.uppercase()) {
        "PAN_RIGHT" -> -18f * sceneProgress
        "PAN_LEFT" -> 18f * sceneProgress
        else -> 0f
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.background.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, palette.secondary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = palette.tertiary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "AI VIDEO REEL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.tertiary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = reel.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "${sceneIdx + 1}/${reel.scenes.size}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = palette.secondary
                )
            }

            // Live Media3 ExoPlayer when MP4 exists on disk; smooth 60fps Ken Burns fallback otherwise
            val mp4Exists = remember(reel.mp4FilePath) {
                reel.mp4FilePath?.let { runCatching { File(it).exists() && File(it).length() > 0L }.getOrDefault(false) } ?: false
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(195.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
                    .clickable { if (!mp4Exists) isPlaying = !isPlaying }
            ) {
                if (mp4Exists && reel.mp4FilePath != null) {
                    DharmExoVideoPlayer(
                        mediaUriOrPath = reel.mp4FilePath,
                        autoPlay = true,
                        loop = true,
                        showNativeControls = false,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                val frameBmp = preloadedFrames.getOrNull(sceneIdx)
                if (frameBmp != null) {
                    Image(
                        bitmap = frameBmp,
                        contentDescription = currentScene.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = tx
                            }
                    )
                } else {
                    AsyncImage(
                        model = File(currentScene.imagePath),
                        contentDescription = currentScene.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = tx
                            }
                    )
                }

                // Crossfade incoming scene smoothly during last 18%
                val nextBmp = nextSceneIdx?.let { preloadedFrames.getOrNull(it) }
                if (nextBmp != null && sceneProgress > 0.82f) {
                    val fadeAlpha = ((sceneProgress - 0.82f) / 0.18f).coerceIn(0f, 1f)
                    Image(
                        bitmap = nextBmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = fadeAlpha }
                    )
                }

                // Cinematic bottom caption scrim
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = currentScene.caption,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Play / Pause pill overlay top-right
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .jellyClickable { isPlaying = !isPlaying },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.6f)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause AI reel" else "Play AI reel",
                        tint = Color.White,
                        modifier = Modifier.padding(8.dp).size(18.dp)
                    )
                }
                }
            }

            // Interactive Scene Step Selector Pills
            LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                items(reel.scenes.size) { idx ->
                    val active = idx == sceneIdx
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                elapsedSec = idx * sceneDuration
                            },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) palette.primary.copy(alpha = 0.22f) else palette.surfaceElevated,
                        border = BorderStroke(1.dp, if (active) palette.primary else palette.hairlineBorder)
                    ) {
                        Text(
                            text = "Scene ${idx + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (active) palette.primary else palette.textMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (elapsedSec / totalDuration).coerceIn(0f, 1f) },
                color = palette.primary,
                trackColor = palette.hairlineBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (reel.mp4FilePath != null) "MP4 ready • ${reel.durationSeconds}s" else "Interactive Reel • ${reel.durationSeconds}s",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reel.mp4FilePath != null) palette.success else palette.secondary,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onOpenComments != null || onAddComment != null) {
                        TextButton(
                            onClick = {
                                if (onOpenComments != null) onOpenComments()
                                else showInlineComments = !showInlineComments
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("reel_comments_btn_${reel.reelId}")
                        ) {
                            Icon(
                                imageVector = if (showInlineComments) Icons.Rounded.ChatBubble else Icons.Rounded.ChatBubbleOutline,
                                contentDescription = "Reel comments",
                                tint = palette.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (comments.isEmpty()) "Comment" else "${comments.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary
                            )
                        }
                    }
                    if (onShareWhatsApp != null) {
                        IconButton(onClick = onShareWhatsApp) {
                            Icon(
                                imageVector = Icons.Rounded.Chat,
                                contentDescription = "Share reel via ChatLine",
                                tint = Color(0xFF25D366),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (onShareInstagramStory != null) {
                        IconButton(onClick = onShareInstagramStory) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = "Share reel to Snapgram Story",
                                tint = Color(0xFFE1306C),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (reel.mp4FilePath != null) {
                        Button(
                            onClick = {
                                onExportMp4(
                                    reel.mp4FilePath,
                                    "${reel.title.lowercase().replace(" ", "_")}.mp4"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("export_mp4_${reel.reelId}")
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Save .mp4", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            // Expandable inline Reel Comments section (used in Chats & Media Vault)
            AnimatedVisibility(visible = showInlineComments && onAddComment != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reel Comments (${comments.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            IconButton(onClick = { showInlineComments = false }) {
                                Icon(Icons.Rounded.Close, "Close reel comments", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }

                        if (comments.isEmpty()) {
                            Text(
                                text = "No comments yet — be the first to drop feedback!",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        } else {
                            comments.takeLast(6).forEach { c ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.background.copy(alpha = 0.7f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = c.authorName,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.textPrimary
                                                )
                                                Text(
                                                    text = c.timestampLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.textMuted
                                                )
                                            }
                                            Text(
                                                text = c.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (onToggleCommentLike != null) {
                                                IconButton(onClick = { onToggleCommentLike(c.id) }) {
                                                    Icon(
                                                        imageVector = if (c.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                        contentDescription = "Like comment",
                                                        tint = if (c.likedByMe) Color(0xFFFF3B6B) else palette.textMuted,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            if (onDeleteComment != null) {
                                                IconButton(onClick = { onDeleteComment(c.id) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "Delete comment",
                                                        tint = palette.danger,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Quick reaction chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val quick = listOf("🔥 Fire!", "💯 Love it", "👏 Clean edit", "🚀 Next level")
                            items(quick.size) { i ->
                                val q = quick[i]
                                AssistChip(
                                    onClick = { onAddComment?.invoke(q) },
                                    label = { Text(q, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }

                        // Inline comment composer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = commentDraft,
                                onValueChange = { commentDraft = it.take(500) },
                                placeholder = { Text("Add a comment…", style = MaterialTheme.typography.bodySmall) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("reel_comment_input_${reel.reelId}")
                            )
                            IconButton(
                                onClick = {
                                    val clean = SecurityUtils.sanitizeInputText(commentDraft, 500)
                                    if (clean.isNotEmpty()) {
                                        onAddComment?.invoke(clean)
                                        commentDraft = ""
                                    }
                                },
                                modifier = Modifier.testTag("reel_comment_send_${reel.reelId}")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Post comment",
                                    tint = palette.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
