package com.example.ui.components

import android.Manifest
import android.content.ClipDescription
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.DharmStarterData
import com.example.model.*
import com.example.ui.theme.FunnyThinkingTicker
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.breathingPulse
import com.example.ui.theme.springPressScale
import com.example.ui.theme.workspaceBackdropTexture
import com.example.utils.FileInspector
import com.example.utils.LocalAppStrings
import com.example.utils.SocialShareHelper
import com.example.viewmodel.WorkspaceUiState
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatRoomPane(
    state: WorkspaceUiState,
    thread: ChatThread?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenChatInfo: () -> Unit,
    onStartVoiceCall: () -> Unit,
    onStartVideoCall: () -> Unit,
    onToggleInChatSearch: () -> Unit,
    onInChatSearchChange: (String) -> Unit,
    onDraftChange: (String) -> Unit,
    onSendDraft: () -> Unit,
    onCancelReplyOrEdit: () -> Unit,
    onIngestUris: (List<Uri>, Boolean) -> Unit,
    onDropTextSnippet: (String) -> Unit,
    onRemoveStaged: (String) -> Unit,
    onUpdateStagedCaption: (String, String) -> Unit,
    onOpenSnippetComposer: () -> Unit,
    onOpenPollComposer: () -> Unit,
    onOpenTaskComposer: (TaskType) -> Unit,
    onStartRecording: (Boolean) -> Unit,
    onStopAndSendRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onReplyMessage: (ChatMessage) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onToggleStarMessage: (String) -> Unit,
    onTogglePinMessage: (String) -> Unit,
    onEditMessage: (ChatMessage) -> Unit,
    onDeleteForMe: (String) -> Unit,
    onDeleteForEveryone: (String) -> Unit,
    onForwardMessage: (ChatMessage) -> Unit,
    onConvertToTask: (ChatMessage) -> Unit,
    onInspectAttachment: (AttachmentItem) -> Unit,
    onToggleVoicePlay: (ChatMessage) -> Unit,
    onVotePoll: (String, String) -> Unit,
    onCycleTaskStatus: (String) -> Unit,
    onCycleDealStatus: (String) -> Unit,
    onAiReviewSnippet: (CodeSnippetPayload) -> Unit,
    onSummarizeWithAi: () -> Unit,
    onPolishDraftWithAi: (String) -> Unit,
    onAiIcebreaker: () -> Unit,
    onOpenDealComposer: () -> Unit,
    onOpenAiMediaStudio: (Int) -> Unit,
    onRemixAttachment: (AttachmentItem) -> Unit,
    onTriggerParty: () -> Unit,
    onExportMp4: (String, String) -> Unit,
    onDismissAiError: () -> Unit,
    onRetryMediaError: () -> Unit,
    onToggleBookmarkMessage: (String) -> Unit = {},
    onSendDraftSilent: () -> Unit = onSendDraft,
    onSendDraftViewOnce: () -> Unit = onSendDraft,
    onCycleVoiceSpeed: () -> Unit = {},
    onMarkViewOnceOpened: (String) -> Unit = {},
    onOpenRevisionHistory: (ChatMessage) -> Unit = {},
    onRetryFailedMessage: (String) -> Unit = {},
    onOpenPhotoLightbox: (LightboxPhotoItem) -> Unit = {},
    onTranslateMessage: (String) -> Unit = {},
    onFetchSmartReplies: () -> Unit = {},
    onToggleSecretChat: () -> Unit = {},
    onEditStagedPhoto: (AttachmentItem) -> Unit = {},
    onShareLocation: () -> Unit = {},
    onShareContactCard: (name: String, phoneOrHandle: String, org: String) -> Unit = { _, _, _ -> },
    onBroadcastMessage: (threadIds: List<String>, text: String) -> Unit = { _, _ -> },
    onRetryAllFailed: () -> Unit = {},
    onQueueDelayedSend: (text: String, isSilent: Boolean, isViewOnce: Boolean) -> Unit = { _, _, _ -> },
    onCancelDelayedSend: () -> Unit = {},
    onFlushDelayedSend: () -> Unit = {},
    onSendSplitExpense: (title: String, totalAmount: Double, peopleCount: Int) -> Unit = { _, _, _ -> },
    onShowToast: (String, String) -> Unit,
    onOpenLiveAiCall: () -> Unit = {},
    onAddPostComment: (String, String) -> Unit = { _, _ -> },
    onToggleCommentLike: (String, String) -> Unit = { _, _ -> },
    onDeletePostComment: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    if (thread == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .workspaceBackdropTexture(palette, state.settings.textureStyle),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 24.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChatBubbleOutline,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = strings.selectChatTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = strings.selectChatSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
            }
        }
        return
    }

    val threadMessages = remember(state.messages, thread.id) {
        state.messages.filter { m -> m.chatId == thread.id && !m.deletedForMe }
    }

    val searchQueryTrimmed = state.inChatSearchQuery.trim().lowercase()
    val searchMatches = remember(threadMessages, searchQueryTrimmed) {
        if (searchQueryTrimmed.isEmpty()) emptyList()
        else threadMessages.mapIndexedNotNull { idx, m ->
            val hit = m.text.lowercase().contains(searchQueryTrimmed) ||
                (m.codeSnippet?.title?.lowercase()?.contains(searchQueryTrimmed) == true) ||
                (m.taskCard?.title?.lowercase()?.contains(searchQueryTrimmed) == true) ||
                m.attachments.any { it.name.lowercase().contains(searchQueryTrimmed) }
            if (hit) idx else null
        }
    }
    var activeMatchIdx by remember(thread.id, searchQueryTrimmed) {
        mutableIntStateOf(if (searchMatches.isNotEmpty()) searchMatches.lastIndex else 0)
    }

    val listState = rememberLazyListState()
    LaunchedEffect(thread.id, threadMessages.size) {
        if (threadMessages.isNotEmpty() && searchQueryTrimmed.isEmpty()) {
            listState.animateScrollToItem(threadMessages.lastIndex)
        }
    }
    LaunchedEffect(searchMatches, activeMatchIdx) {
        if (searchMatches.isNotEmpty()) {
            val safeIdx = activeMatchIdx.coerceIn(0, searchMatches.lastIndex)
            listState.animateScrollToItem(searchMatches[safeIdx])
        }
    }
    val showScrollToBottom by remember(threadMessages.size) {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            threadMessages.isNotEmpty() && lastVisible < threadMessages.lastIndex - 1
        }
    }

    // SAF & Photo Picker Launchers (Zero broad storage permissions!)
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isNotEmpty()) onIngestUris(uris, false)
    }
    val universalFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onIngestUris(uris, false)
    }
    val folderTreePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) onIngestUris(listOf(uri), true)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartRecording(true)
        } else {
            onShowToast("Mic Permission Needed", "Enable Microphone in Settings → Permissions Center to record voice notes")
        }
    }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val snapped = pendingCameraUri
        pendingCameraUri = null
        if (success && snapped != null) {
            onIngestUris(listOf(snapped), false)
            onShowToast("Photo Ready", "Camera snap added to chat — tap Send!")
        }
    }

    val startCameraCapture: () -> Unit = {
        runCatching {
            val dir = File(context.cacheDir, "camera_snaps").apply { mkdirs() }
            val photoFile = File(dir, "dharm_snap_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure { err ->
            pendingCameraUri = null
            onShowToast("Camera Unavailable", err.message ?: "Could not open camera")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCameraCapture()
        } else {
            onShowToast("Camera Permission Needed", "Enable Camera in Settings → Permissions Center or use Gallery")
        }
    }

    val triggerCameraSnap: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var isDragHovering by remember { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var showContactShareDialog by remember { mutableStateOf(false) }
    var showSplitExpenseDialog by remember { mutableStateOf(false) }
    var viewOnceRevealMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showEmojiBar by remember { mutableStateOf(false) }
    var showSendOptions by remember { mutableStateOf(false) }
    var viewOnceStaged by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var engine: android.speech.tts.TextToSpeech? = null
        engine = android.speech.tts.TextToSpeech(context.applicationContext) { status ->
            if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }
    val speakText: (String) -> Unit = { text ->
        if (ttsReady && text.isNotBlank()) {
            tts.speak(text.take(800), android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "dharm_tts_${System.currentTimeMillis()}")
            onShowToast("Read Aloud", "Reading message aloud…")
        } else {
            onShowToast("Read Aloud", "Text-to-Speech is preparing, try again in a moment")
        }
    }

    val dragTarget = remember {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) {
                isDragHovering = true
            }
            override fun onEntered(event: DragAndDropEvent) {
                isDragHovering = true
            }
            override fun onExited(event: DragAndDropEvent) {
                isDragHovering = false
            }
            override fun onEnded(event: DragAndDropEvent) {
                isDragHovering = false
            }
            override fun onDrop(event: DragAndDropEvent): Boolean {
                isDragHovering = false
                val androidEvent = event.toAndroidDragEvent()
                val clip = androidEvent.clipData ?: return false
                val uris = mutableListOf<Uri>()
                val texts = StringBuilder()
                for (i in 0 until clip.itemCount) {
                    val item = clip.getItemAt(i)
                    if (item.uri != null) {
                        uris += item.uri
                    } else if (!item.text.isNullOrBlank()) {
                        texts.appendLine(item.text.toString())
                    }
                }
                if (uris.isNotEmpty()) {
                    onIngestUris(uris, false)
                }
                if (texts.isNotBlank()) {
                    onDropTextSnippet(texts.toString())
                }
                return uris.isNotEmpty() || texts.isNotBlank()
            }
        }
    }

    val peerMember = if (thread.type == ChatType.DIRECT) {
        val peerId = thread.memberIds.firstOrNull { it != state.currentUser.id }
        state.members.firstOrNull { it.id == peerId }
    } else null

    val pinnedMessage = remember(threadMessages) {
        threadMessages.lastOrNull { it.isPinned && !it.deletedForEveryone }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .workspaceBackdropTexture(
                palette = palette,
                texture = state.settings.textureStyle,
                chatOverrideTint = thread.wallpaper.tintHex?.let { Color(it) }
            )
            .dragAndDropTarget(
                shouldStartDragAndDrop = { event ->
                    val desc = event.toAndroidDragEvent().clipDescription
                    desc?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true || (desc?.mimeTypeCount ?: 0) > 0
                },
                target = dragTarget
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Elevated Glassmorphic Top Chat Header
            Surface(
                color = palette.glassOverlay,
                tonalElevation = 4.dp,
                shadowElevation = if (palette.isDark) 0.dp else 4.dp
            ) {
                Column(
                    modifier = Modifier.background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                palette.primary.copy(alpha = if (palette.isDark) 0.10f else 0.05f),
                                Color.Transparent
                            )
                        )
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenChatInfo)
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            if (showBackButton) {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.testTag("chat_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back to chats",
                                        tint = palette.textPrimary
                                    )
                                }
                            }
                            if (thread.type == ChatType.AI_ASSISTANT) {
                                DharmAiOrb(size = 40.dp, isThinking = state.isAiGenerating || state.isGeneratingMedia)
                            } else {
                                MemberAvatar(
                                    initials = when (thread.type) {
                                        ChatType.TECH_CHANNEL -> "#"
                                        ChatType.BUSINESS_DEAL -> "$"
                                        else -> peerMember?.initials ?: thread.title.take(2).uppercase()
                                    },
                                    accentColor = Color(thread.accentHex),
                                    isOnline = peerMember?.isOnline ?: (thread.type == ChatType.TECH_CHANNEL || thread.type == ChatType.BUSINESS_DEAL),
                                    size = 40.dp,
                                    isChannel = thread.type == ChatType.TECH_CHANNEL || thread.type == ChatType.BUSINESS_DEAL,
                                    photoUrl = peerMember?.photoUrl,
                                    onClick = {
                                        onOpenPhotoLightbox(
                                            LightboxPhotoItem(
                                                title = thread.title,
                                                photoUrl = peerMember?.photoUrl,
                                                fallbackName = peerMember?.name ?: thread.title,
                                                accentHex = thread.accentHex
                                            )
                                        )
                                    }
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = thread.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (thread.isLocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Locked chat",
                                            tint = palette.warning,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    if (thread.isSecretChat) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.primary.copy(alpha = 0.16f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.EnhancedEncryption,
                                                    contentDescription = "Secret Chat",
                                                    tint = palette.primary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = if (thread.secretSelfDestructSec > 0) "E2E ${thread.secretSelfDestructSec}s" else "E2E Private",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = palette.primary
                                                )
                                            }
                                        }
                                    }
                                    if (thread.disappearingMode != DisappearingMode.OFF) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = palette.secondary.copy(alpha = 0.16f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Timer,
                                                    contentDescription = "Disappearing ${thread.disappearingMode.label}",
                                                    tint = palette.secondary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Text(
                                                    text = thread.disappearingMode.badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = palette.secondary
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = when {
                                        thread.typingMemberName != null -> "typing…"
                                        thread.type == ChatType.AI_ASSISTANT -> "always ready"
                                        peerMember != null -> if (peerMember.isOnline) "online" else "last seen ${peerMember.lastSeen}"
                                        else -> "${thread.memberIds.size} members"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        thread.typingMemberName != null -> palette.primary
                                        peerMember?.isOnline == true -> palette.success
                                        else -> palette.textMuted
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (thread.type == ChatType.AI_ASSISTANT) onOpenLiveAiCall()
                                    else onStartVoiceCall()
                                },
                                modifier = Modifier.testTag("voice_call_button")
                            ) {
                                Icon(
                                    imageVector = if (thread.type == ChatType.AI_ASSISTANT) Icons.Rounded.RecordVoiceOver else Icons.Rounded.Call,
                                    contentDescription = if (thread.type == ChatType.AI_ASSISTANT) "Live Voice Call with Sangam AI" else "Voice Call",
                                    tint = if (thread.type == ChatType.AI_ASSISTANT) palette.secondary else palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onStartVideoCall,
                                modifier = Modifier.testTag("video_call_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Video Call",
                                    tint = palette.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            IconButton(
                                onClick = onToggleSecretChat,
                                modifier = Modifier.testTag("toggle_secret_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EnhancedEncryption,
                                    contentDescription = "Toggle Secret Chat",
                                    tint = if (thread.isSecretChat) palette.primary else palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onToggleInChatSearch,
                                modifier = Modifier.testTag("in_chat_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search inside chat",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onOpenChatInfo,
                                modifier = Modifier.testTag("chat_info_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "Chat info drawer",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Distinct visual separation between Private Vault and Real Chats
                    val isPrivateThread = thread.isSecretChat || thread.isLocked
                    AnimatedVisibility(visible = isPrivateThread) {
                        Surface(
                            color = Color(0xFF2E1065).copy(alpha = 0.7f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Shield, null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(14.dp))
                                Text(
                                    text = "PRIVATE VAULT • End-to-End Protected • Screenshots Blocked",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = Color(0xFFEDE9FE),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Outbox Retry All Banner
                    val failedOrQueuedCount = remember(threadMessages, state.offlineQueue) {
                        threadMessages.count { it.isFailed || it.isQueuedOffline } + state.offlineQueue.size
                    }
                    AnimatedVisibility(visible = failedOrQueuedCount > 0) {
                        Surface(color = palette.warning.copy(alpha = 0.16f), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$failedOrQueuedCount queued/failed message(s)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.warning
                                )
                                TextButton(onClick = onRetryAllFailed, modifier = Modifier.testTag("retry_all_outbox_button")) {
                                    Icon(Icons.Rounded.Refresh, null, tint = palette.warning, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Retry All", color = palette.warning, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = state.isInChatSearchOpen) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surfaceElevated)
                                .border(1.dp, palette.hairlineBorder, RoundedCornerShape(14.dp))
                                .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(
                                value = state.inChatSearchQuery,
                                onValueChange = onInChatSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("in_chat_search_input"),
                                decorationBox = { inner ->
                                    if (state.inChatSearchQuery.isEmpty()) {
                                        Text(
                                            text = strings.searchInChatPlaceholder,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                    inner()
                                }
                            )
                            if (searchQueryTrimmed.isNotEmpty()) {
                                Text(
                                    text = if (searchMatches.isEmpty()) "0" else "${activeMatchIdx.coerceIn(0, searchMatches.lastIndex) + 1}/${searchMatches.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (searchMatches.isEmpty()) palette.danger else palette.textSecondary,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                IconButton(
                                    onClick = {
                                        if (searchMatches.isNotEmpty()) {
                                            activeMatchIdx = if (activeMatchIdx <= 0) searchMatches.lastIndex else activeMatchIdx - 1
                                        }
                                    },
                                    enabled = searchMatches.isNotEmpty(),
                                    modifier = Modifier.testTag("in_chat_search_prev")
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, "Previous match", tint = if (searchMatches.isEmpty()) palette.textMuted else palette.textPrimary, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = {
                                        if (searchMatches.isNotEmpty()) {
                                            activeMatchIdx = if (activeMatchIdx >= searchMatches.lastIndex) 0 else activeMatchIdx + 1
                                        }
                                    },
                                    enabled = searchMatches.isNotEmpty(),
                                    modifier = Modifier.testTag("in_chat_search_next")
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, "Next match", tint = if (searchMatches.isEmpty()) palette.textMuted else palette.textPrimary, modifier = Modifier.size(20.dp))
                                }
                            }
                            IconButton(onClick = onToggleInChatSearch) {
                                Icon(Icons.Rounded.Close, "Close search", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (pinnedMessage != null) {
                        val pinnedIdx = threadMessages.indexOfFirst { it.id == pinnedMessage.id }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.primary.copy(alpha = 0.08f))
                                .clickable(enabled = pinnedIdx >= 0) {
                                    scope.launch { listState.animateScrollToItem(pinnedIdx) }
                                }
                                .padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(22.dp)
                                    .background(palette.primary, RoundedCornerShape(4.dp))
                            )
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = pinnedMessage.codeSnippet?.title ?: pinnedMessage.text.ifBlank { "Pinned media" },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.7f))
                }
            }

            // Messages Feed with Scroll-to-Bottom FAB
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    itemsIndexed(threadMessages, key = { _, m -> m.id }) { index, message ->
                        val prev = threadMessages.getOrNull(index - 1)
                        val next = threadMessages.getOrNull(index + 1)
                        val showDateSeparator = prev == null || !isSameCalendarDay(prev.timestampMillis, message.timestampMillis)
                        val isGroupable = message.kind != MessageKind.SYSTEM && message.kind != MessageKind.CALL_LOG
                        val isFirstInGroup = !isGroupable || prev == null || showDateSeparator ||
                            prev.senderId != message.senderId ||
                            prev.kind == MessageKind.SYSTEM || prev.kind == MessageKind.CALL_LOG ||
                            (message.timestampMillis - prev.timestampMillis) > 5 * 60_000L
                        val isLastInGroup = !isGroupable || next == null ||
                            !isSameCalendarDay(message.timestampMillis, next.timestampMillis) ||
                            next.senderId != message.senderId ||
                            next.kind == MessageKind.SYSTEM || next.kind == MessageKind.CALL_LOG ||
                            (next.timestampMillis - message.timestampMillis) > 5 * 60_000L

                        if (showDateSeparator) {
                            DateSeparatorPill(label = formatDateHeader(message.timestampMillis))
                        }

                        val sender = state.members.firstOrNull { it.id == message.senderId }
                        val replyTarget = message.replyToMessageId?.let { rid ->
                            state.messages.firstOrNull { it.id == rid }
                        }
                        val replySenderName = replyTarget?.let { rt ->
                            state.members.firstOrNull { it.id == rt.senderId }?.name
                        }
                        val isSearchHighlight = searchMatches.isNotEmpty() &&
                            searchMatches.getOrNull(activeMatchIdx.coerceIn(0, searchMatches.lastIndex)) == index

                        Box(
                            modifier = Modifier
                                .animateItem()
                                .let { mod ->
                                    if (isSearchHighlight) {
                                        mod.background(palette.primary.copy(alpha = 0.14f))
                                    } else {
                                        mod
                                    }
                                }
                        ) {
                            MessageBubbleItem(
                                message = message,
                                sender = sender,
                                replyTarget = replyTarget,
                                replySenderName = replySenderName,
                                isChannelOrGroup = thread.type != ChatType.DIRECT,
                                members = state.members,
                                animationLevel = state.settings.animationLevel,
                                isPlayingVoice = state.playingVoiceMessageId == message.id,
                                voiceProgress = if (state.playingVoiceMessageId == message.id) state.voicePlaybackProgress else 0f,
                                isFirstInGroup = isFirstInGroup,
                                isLastInGroup = isLastInGroup,
                                voicePlaybackSpeed = state.voicePlaybackSpeed,
                                onCycleVoiceSpeed = onCycleVoiceSpeed,
                                onOpenViewOnce = {
                                    onMarkViewOnceOpened(message.id)
                                    val firstAtt = message.attachments.firstOrNull()
                                    if (firstAtt != null) {
                                        onInspectAttachment(firstAtt)
                                    } else {
                                        viewOnceRevealMessage = message
                                    }
                                },
                                onShowMessageInfo = { infoMessage = message },
                                onOpenRevisionHistory = { onOpenRevisionHistory(message) },
                                onRetryFailed = { onRetryFailedMessage(message.id) },
                                translatedText = state.translatedMessages[message.id],
                                onTranslate = { onTranslateMessage(message.id) },
                                onReply = { onReplyMessage(message) },
                                onReact = { emoji -> onReactMessage(message.id, emoji) },
                                onToggleStar = { onToggleStarMessage(message.id) },
                                onTogglePin = { onTogglePinMessage(message.id) },
                                onEdit = { onEditMessage(message) },
                                onDeleteForMe = { onDeleteForMe(message.id) },
                                onDeleteForEveryone = { onDeleteForEveryone(message.id) },
                                onForward = { onForwardMessage(message) },
                                onConvertToTask = { onConvertToTask(message) },
                                onInspectAttachment = onInspectAttachment,
                                onToggleVoicePlay = { onToggleVoicePlay(message) },
                                onVotePoll = { optId -> onVotePoll(message.id, optId) },
                                onCycleTaskStatus = onCycleTaskStatus,
                                onCycleDealStatus = onCycleDealStatus,
                                onAiReviewSnippet = onAiReviewSnippet,
                                onExportMp4 = onExportMp4,
                                onRemixAttachment = onRemixAttachment,
                                onToggleBookmark = { onToggleBookmarkMessage(message.id) },
                                onReadAloud = speakText,
                                onAddComment = { text -> onAddPostComment(message.id, text) },
                                onToggleCommentLike = { commentId -> onToggleCommentLike(message.id, commentId) },
                                onDeleteComment = { commentId -> onDeletePostComment(message.id, commentId) },
                                onShareWhatsApp = {
                                    val media = message.videoReel?.mp4FilePath ?: message.attachments.firstOrNull()?.uriString
                                    val mime = if (message.videoReel?.mp4FilePath != null) "video/mp4" else "image/*"
                                    val status = SocialShareHelper.shareToChatLine(
                                        context,
                                        message.text.ifBlank { message.videoReel?.title ?: "Shared from Sangam" },
                                        media,
                                        mime
                                    )
                                    onShowToast("ChatLine Share", status)
                                },
                                onShareInstagram = {
                                    val media = message.videoReel?.mp4FilePath ?: message.attachments.firstOrNull()?.uriString
                                    val mime = if (message.videoReel?.mp4FilePath != null) "video/mp4" else "image/*"
                                    val status = SocialShareHelper.shareToSnapgramStory(
                                        context,
                                        media,
                                        mime,
                                        message.text.ifBlank { message.videoReel?.title ?: "" }
                                    )
                                    onShowToast("Snapgram Story", status)
                                },
                                onCopyText = { msg -> onShowToast("Clipboard", msg) }
                            )
                        }
                    }

                    if (threadMessages.size <= 1 && state.inChatSearchQuery.isBlank()) {
                        item(key = "room_starter_actions") {
                            RoomStarterActionsCard(
                                thread = thread,
                                onPromptFill = { onDraftChange(it) },
                                onOpenLiveAiCall = onOpenLiveAiCall,
                                onOpenAiPhoto = { onOpenAiMediaStudio(0) },
                                onOpenAiVideo = { onOpenAiMediaStudio(2) },
                                onOpenDeal = onOpenDealComposer,
                                onOpenSnippet = onOpenSnippetComposer,
                                onOpenPoll = onOpenPollComposer,
                                onAiIcebreaker = onAiIcebreaker,
                                onTriggerParty = onTriggerParty
                            )
                        }
                    }

                    if (thread.typingMemberName != null) {
                        item(key = "typing_indicator_footer") {
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.dp, palette.hairlineBorder)
                                ) {
                                    AnimatedTypingRow(
                                        memberName = thread.typingMemberName,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showScrollToBottom,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 12.dp)
                ) {
                    SmallFloatingActionButton(
                        onClick = {
                            scope.launch {
                                if (threadMessages.isNotEmpty()) {
                                    listState.animateScrollToItem(threadMessages.lastIndex)
                                }
                            }
                        },
                        shape = CircleShape,
                        containerColor = palette.surfaceElevated,
                        contentColor = palette.textPrimary,
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, palette.hairlineBorder, CircleShape)
                            .testTag("scroll_to_bottom_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Scroll to latest message",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Smart Reply Suggestions Strip (only shown when explicitly populated)
            AnimatedVisibility(visible = state.smartReplies.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(state.smartReplies) { suggestion ->
                        SuggestionChip(
                            onClick = { onDraftChange(suggestion) },
                            label = {
                                Text(
                                    text = suggestion,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            // Pre-send Attachment & Folder-Tree Staging Bar
            AnimatedVisibility(visible = state.stagedAttachments.isNotEmpty()) {
                StagedAttachmentsBar(
                    attachments = state.stagedAttachments,
                    onRemove = onRemoveStaged,
                    onInspect = onInspectAttachment,
                    onUpdateCaption = onUpdateStagedCaption,
                    onEditPhoto = onEditStagedPhoto
                )
            }

            // Slash Command Suggestions
            AnimatedVisibility(visible = thread.draftText.startsWith("/") && !thread.draftText.contains(" ")) {
                SlashCommandBar(
                    query = thread.draftText,
                    onPickCommand = { cmd ->
                        when (cmd) {
                            "/photo" -> {
                                onDraftChange("")
                                onOpenAiMediaStudio(0)
                            }
                            "/video" -> {
                                onDraftChange("")
                                onOpenAiMediaStudio(2)
                            }
                            "/party" -> {
                                onDraftChange("")
                                onTriggerParty()
                            }
                            "/snippet" -> {
                                onDraftChange("")
                                onOpenSnippetComposer()
                            }
                            "/poll" -> {
                                onDraftChange("")
                                onOpenPollComposer()
                            }
                            "/task" -> {
                                onDraftChange("")
                                onOpenTaskComposer(TaskType.TASK)
                            }
                            "/bug" -> {
                                onDraftChange("")
                                onOpenTaskComposer(TaskType.BUG)
                            }
                            else -> onDraftChange("$cmd ")
                        }
                    }
                )
            }

            // Quick Emoji & Formatting Strip (Telegram + WhatsApp)
            AnimatedVisibility(visible = showEmojiBar) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surfaceElevated)
                ) {
                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.6f))
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            FormatChip(
                                label = "B",
                                bold = true,
                                onClick = { onDraftChange(wrapDraftToken(thread.draftText, "*", "*")) }
                            )
                        }
                        item {
                            FormatChip(
                                label = "I",
                                italic = true,
                                onClick = { onDraftChange(wrapDraftToken(thread.draftText, "_", "_")) }
                            )
                        }
                        item {
                            FormatChip(
                                label = "S",
                                strikethrough = true,
                                onClick = { onDraftChange(wrapDraftToken(thread.draftText, "~", "~")) }
                            )
                        }
                        item {
                            FormatChip(
                                label = "Spoiler",
                                onClick = { onDraftChange(wrapDraftToken(thread.draftText, "||", "||")) }
                            )
                        }
                        item {
                            AssistChip(
                                onClick = {
                                    showEmojiBar = false
                                    onPolishDraftWithAi("client")
                                },
                                enabled = !state.isAiGenerating && thread.draftText.isNotBlank(),
                                leadingIcon = {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = palette.secondary, modifier = Modifier.size(14.dp))
                                },
                                label = { Text("Polish", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        items(listOf("❤️", "😂", "🔥", "👍", "😍", "🙏", "🎉", "😮", "😢", "🚀", "✅", "👀")) { emoji ->
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onDraftChange(thread.draftText + emoji) },
                                shape = RoundedCornerShape(10.dp),
                                color = palette.surfaceHighest
                            ) {
                                Text(
                                    text = emoji,
                                    fontSize = 18.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    // AI Tone Rewriter & Quick Reply Presets Row
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(listOf("formal" to "✨ Formal", "funny" to "😂 Funny", "short" to "✂ Short", "grammar" to "✓ Grammar", "hindi" to "HI", "gujarati" to "GU")) { (tone, label) ->
                            AssistChip(
                                onClick = {
                                    showEmojiBar = false
                                    onPolishDraftWithAi(tone)
                                },
                                enabled = !state.isAiGenerating && thread.draftText.isNotBlank(),
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        items(listOf("On my way!", "Received ✅", "Please send quote", "Call me in 5 min", "Thanks! 🙏")) { preset ->
                            SuggestionChip(
                                onClick = { onDraftChange(preset) },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // 5-Second Undo Send Countdown Bar
            AnimatedVisibility(visible = state.pendingDelayedSend != null && state.pendingDelayedSend.chatId == thread.id) {
                state.pendingDelayedSend?.let { pending ->
                    Surface(
                        color = palette.primary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.ScheduleSend, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sending in ${pending.remainingSeconds}s…", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                                Text(pending.text, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton(onClick = onFlushDelayedSend) { Text("Send Now", color = palette.primary, fontSize = 11.sp) }
                            TextButton(onClick = onCancelDelayedSend) { Text("Cancel", color = palette.danger, fontSize = 11.sp) }
                        }
                    }
                }
            }

            // Reply / Edit Context Banner
            AnimatedVisibility(visible = state.replyToMessage != null || state.editingMessage != null) {
                val label = if (state.editingMessage != null) {
                    "Editing message"
                } else {
                    val name = state.members.firstOrNull { it.id == state.replyToMessage?.senderId }?.name ?: "Message"
                    "Replying to $name"
                }
                val preview = state.editingMessage?.text
                    ?: state.replyToMessage?.text?.ifBlank { state.replyToMessage.codeSnippet?.title ?: "Attachment" }
                    ?: ""
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surfaceElevated)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(26.dp)
                                .background(palette.primary, RoundedCornerShape(4.dp))
                        )
                        Column {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary
                            )
                            Text(
                                text = preview,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onCancelReplyOrEdit) {
                        Icon(Icons.Rounded.Close, "Cancel", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Sangam AI Error Banner (Real Error Surfacing + 1-Tap Retry)
            AnimatedVisibility(visible = state.aiErrorBanner != null) {
                state.aiErrorBanner?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.danger.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = palette.danger,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.canRetryLastMedia) {
                                Button(
                                    onClick = onRetryMediaError,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Retry", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                            IconButton(onClick = onDismissAiError) {
                                Icon(Icons.Rounded.Close, "Dismiss AI error", tint = palette.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // Live Funny Sangam AI / Media Generation Ticker
            AnimatedVisibility(visible = state.isAiGenerating || state.isGeneratingMedia) {
                val funnyLine = FunnyThinkingTicker(isMediaGeneration = state.isGeneratingMedia)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.secondary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DharmAiOrb(size = 28.dp, isThinking = true)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.mediaProgressLabel ?: funnyLine,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.mediaProgressLabel != null) {
                                Text(
                                    text = funnyLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Clean WhatsApp + Telegram Composer Bar
            Surface(
                color = palette.glassOverlay,
                tonalElevation = 4.dp
            ) {
                Column {
                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.6f))
                    if (state.isRecordingVoice) {
                        VoiceRecordingBar(
                            seconds = state.recordingSeconds,
                            waveform = state.recordingWaveform,
                            onCancel = onCancelRecording,
                            onSend = onStopAndSendRecording
                        )
                    } else {
                        val canSend = thread.draftText.isNotBlank() || state.stagedAttachments.isNotEmpty()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    IconButton(
                                        onClick = { showEmojiBar = !showEmojiBar },
                                        modifier = Modifier.testTag("toggle_emoji_format_button")
                                    ) {
                                        Icon(
                                            imageVector = if (showEmojiBar) Icons.Rounded.Mood else Icons.Outlined.EmojiEmotions,
                                            contentDescription = "Emojis and formatting",
                                            tint = if (showEmojiBar) palette.primary else palette.textMuted,
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 13.dp)
                                    ) {
                                        var localComposerValue by remember(thread.id) {
                                            mutableStateOf(
                                                TextFieldValue(
                                                    text = thread.draftText,
                                                    selection = TextRange(thread.draftText.length)
                                                )
                                            )
                                        }
                                        LaunchedEffect(thread.draftText) {
                                            if (thread.draftText != localComposerValue.text) {
                                                localComposerValue = TextFieldValue(
                                                    text = thread.draftText,
                                                    selection = TextRange(thread.draftText.length)
                                                )
                                            }
                                        }
                                        if (localComposerValue.text.isEmpty()) {
                                            Text(
                                                text = strings.typeMessagePlaceholder,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = localComposerValue,
                                            onValueChange = { next ->
                                                localComposerValue = next
                                                if (next.text != thread.draftText) {
                                                    onDraftChange(next.text)
                                                }
                                            },
                                            maxLines = 5,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                                            cursorBrush = SolidColor(palette.primary),
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Sentences,
                                                imeAction = ImeAction.Send
                                            ),
                                            keyboardActions = KeyboardActions(onSend = {
                                                if (viewOnceStaged) {
                                                    onSendDraftViewOnce()
                                                    viewOnceStaged = false
                                                } else {
                                                    onSendDraft()
                                                }
                                            }),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("message_composer_input")
                                        )
                                    }

                                    if (canSend) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    viewOnceStaged = !viewOnceStaged
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                .testTag("view_once_toggle"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(if (viewOnceStaged) palette.primary else Color.Transparent)
                                                    .border(
                                                        width = 1.6.dp,
                                                        color = if (viewOnceStaged) palette.primary else palette.textMuted,
                                                        shape = CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "1",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                                                    color = if (viewOnceStaged) palette.onPrimary else palette.textMuted
                                                )
                                            }
                                        }
                                    }

                                    if (thread.draftText.isNotEmpty()) {
                                        IconButton(onClick = { onDraftChange("") }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = "Clear message",
                                                tint = palette.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { showAttachSheet = true },
                                        modifier = Modifier.testTag("open_attach_hub_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AttachFile,
                                            contentDescription = "Attach photos, location, contact, broadcast or files",
                                            tint = palette.textMuted,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    if (thread.draftText.isEmpty()) {
                                        IconButton(
                                            onClick = triggerCameraSnap,
                                            modifier = Modifier.testTag("composer_camera_snap_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CameraAlt,
                                                contentDescription = "Snap photo directly to chat",
                                                tint = palette.primary,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (canSend) {
                                val sendInteractionSource = remember { MutableInteractionSource() }
                                Box {
                                    Surface(
                                        shape = CircleShape,
                                        color = palette.primary,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .springPressScale(interactionSource = sendInteractionSource, pressedScale = 0.88f)
                                            .breathingPulse(minScale = 1.0f, maxScale = 1.055f, durationMs = 1800)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                interactionSource = sendInteractionSource,
                                                indication = androidx.compose.material3.ripple(),
                                                onClick = {
                                                    if (viewOnceStaged) {
                                                        onSendDraftViewOnce()
                                                        viewOnceStaged = false
                                                    } else {
                                                        onSendDraft()
                                                    }
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    showSendOptions = true
                                                }
                                            )
                                            .testTag("send_message_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Send message (hold for silent or view once)",
                                                tint = palette.onPrimary,
                                                modifier = Modifier.size(21.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showSendOptions,
                                        onDismissRequest = { showSendOptions = false },
                                        containerColor = palette.surfaceElevated
                                    ) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Rounded.NotificationsOff, null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                                            text = { Text("Send without sound", color = palette.textPrimary) },
                                            onClick = {
                                                showSendOptions = false
                                                onSendDraftSilent()
                                                viewOnceStaged = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Rounded.LooksOne, null, tint = palette.primary, modifier = Modifier.size(18.dp)) },
                                            text = { Text("Send as view once", color = palette.textPrimary) },
                                            onClick = {
                                                showSendOptions = false
                                                onSendDraftViewOnce()
                                                viewOnceStaged = false
                                            }
                                        )
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Rounded.Undo, null, tint = palette.secondary, modifier = Modifier.size(18.dp)) },
                                            text = { Text("Send with 5s Undo", color = palette.textPrimary) },
                                            onClick = {
                                                showSendOptions = false
                                                if (thread.draftText.isNotBlank()) {
                                                    onQueueDelayedSend(thread.draftText, false, viewOnceStaged)
                                                    viewOnceStaged = false
                                                }
                                            }
                                        )
                                    }
                                }
                            } else {
                                val micInteractionSource = remember { MutableInteractionSource() }
                                IconButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) {
                                            onStartRecording(true)
                                        } else {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    interactionSource = micInteractionSource,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .springPressScale(interactionSource = micInteractionSource, pressedScale = 0.90f)
                                        .clip(CircleShape)
                                        .background(palette.primary)
                                        .testTag("record_voice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Mic,
                                        contentDescription = "Record voice note",
                                        tint = palette.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Drag-and-Drop Glow Overlay
        if (isDragHovering) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background.copy(alpha = 0.84f))
                    .border(3.dp, palette.primary, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = "Drop Files, Archives, Code, or Folders",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Supports .pdf, .fig, .apk, .zip, .tsx, .mp4, .csv & raw code blocks",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        // Universal Attachment Hub Sheet
        if (showAttachSheet) {
            UniversalAttachSheet(
                onDismiss = { showAttachSheet = false },
                onSnapCameraPhoto = {
                    showAttachSheet = false
                    triggerCameraSnap()
                },
                onPickPhotosVideos = {
                    showAttachSheet = false
                    mediaPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
                onPickAnyFiles = {
                    showAttachSheet = false
                    universalFilePickerLauncher.launch(arrayOf("*/*"))
                },
                onPickFolderTree = {
                    showAttachSheet = false
                    folderTreePickerLauncher.launch(null)
                },
                onOpenSnippet = {
                    showAttachSheet = false
                    onOpenSnippetComposer()
                },
                onOpenTask = { type ->
                    showAttachSheet = false
                    onOpenTaskComposer(type)
                },
                onOpenPoll = {
                    showAttachSheet = false
                    onOpenPollComposer()
                },
                onOpenDeal = {
                    showAttachSheet = false
                    onOpenDealComposer()
                },
                onOpenAiPhoto = {
                    showAttachSheet = false
                    onOpenAiMediaStudio(0)
                },
                onOpenAiVideo = {
                    showAttachSheet = false
                    onOpenAiMediaStudio(2)
                },
                onShareLocation = {
                    showAttachSheet = false
                    onShareLocation()
                },
                onOpenContactShare = {
                    showAttachSheet = false
                    showContactShareDialog = true
                },
                onOpenBroadcast = {
                    showAttachSheet = false
                    showBroadcastDialog = true
                },
                onSummarizeChat = {
                    showAttachSheet = false
                    onSummarizeWithAi()
                },
                onAiIcebreaker = {
                    showAttachSheet = false
                    onAiIcebreaker()
                },
                onTriggerParty = {
                    showAttachSheet = false
                    onTriggerParty()
                },
                onOpenSplitExpense = {
                    showAttachSheet = false
                    showSplitExpenseDialog = true
                }
            )
        }

        if (showSplitExpenseDialog) {
            var expTitle by remember { mutableStateOf("") }
            var expTotal by remember { mutableStateOf("") }
            var expPeople by remember { mutableStateOf("2") }
            AlertDialog(
                onDismissRequest = { showSplitExpenseDialog = false },
                containerColor = palette.surface,
                title = { Text("Split Expense Card", color = palette.textPrimary) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = expTitle, onValueChange = { expTitle = it }, label = { Text("What's it for? (e.g. Dinner)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = expTotal, onValueChange = { expTotal = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Total amount (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = expPeople, onValueChange = { expPeople = it.filter(Char::isDigit).take(2) }, label = { Text("Number of people") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        enabled = expTotal.toDoubleOrNull() != null && (expTotal.toDoubleOrNull() ?: 0.0) > 0,
                        onClick = {
                            onSendSplitExpense(
                                expTitle.ifBlank { "Shared Expense" },
                                expTotal.toDoubleOrNull() ?: 0.0,
                                (expPeople.toIntOrNull() ?: 2).coerceAtLeast(1)
                            )
                            showSplitExpenseDialog = false
                        }
                    ) { Text("Send Split") }
                },
                dismissButton = { TextButton(onClick = { showSplitExpenseDialog = false }) { Text("Cancel") } }
            )
        }

        viewOnceRevealMessage?.let { vo ->
            AlertDialog(
                onDismissRequest = { viewOnceRevealMessage = null },
                containerColor = palette.surface,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LooksOne, null, tint = palette.primary)
                        Text("View-Once Message", color = palette.textPrimary)
                    }
                },
                text = { Text(vo.text.ifBlank { "(Opened once)" }, color = palette.textPrimary) },
                confirmButton = {
                    Button(onClick = { viewOnceRevealMessage = null }) { Text("Close & Hide") }
                }
            )
        }

        if (showBroadcastDialog) {
            InChatBroadcastDialog(
                threads = state.threads.filter { !it.archived },
                initialThreadId = thread.id,
                onDismiss = { showBroadcastDialog = false },
                onSendBroadcast = { ids, text ->
                    showBroadcastDialog = false
                    onBroadcastMessage(ids, text)
                }
            )
        }

        if (showContactShareDialog) {
            InChatShareContactDialog(
                members = state.members.filter { it.id != DharmStarterData.CURRENT_USER_ID },
                customers = state.customers,
                onDismiss = { showContactShareDialog = false },
                onShareContact = { name, contact, org ->
                    showContactShareDialog = false
                    onShareContactCard(name, contact, org)
                }
            )
        }

        // Real Message Info Dialog (WhatsApp / Telegram)
        infoMessage?.let { target ->
            MessageInfoDialog(
                message = target,
                members = state.members,
                disappearingMode = thread.disappearingMode,
                onDismiss = { infoMessage = null }
            )
        }
    }
}

@Composable
private fun StagedAttachmentsBar(
    attachments: List<AttachmentItem>,
    onRemove: (String) -> Unit,
    onInspect: (AttachmentItem) -> Unit,
    onUpdateCaption: (String, String) -> Unit,
    onEditPhoto: (AttachmentItem) -> Unit = {}
) {
    val palette = LocalPulsePalette.current
    Surface(
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Staged (${attachments.size}) • Tap to preview or add caption",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.primary
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(attachments, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier
                            .width(220.dp)
                            .clickable { onInspect(item) }
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (item.uriString != null && FileInspector.isImagePreviewable(item.extension)) {
                                    AsyncImage(
                                        model = item.uriString,
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    FileTypeVisualBadge(
                                        extension = item.extension,
                                        category = item.category,
                                        isFolder = item.folderTree != null,
                                        size = 38.dp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = FileInspector.formatBytes(item.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                                if (item.uriString != null && FileInspector.isImagePreviewable(item.extension)) {
                                    IconButton(onClick = { onEditPhoto(item) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit staged photo",
                                            tint = palette.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(onClick = { onRemove(item.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cancel,
                                        contentDescription = "Remove attachment",
                                        tint = palette.danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { item.uploadProgress },
                                color = palette.primary,
                                trackColor = palette.hairlineBorder,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )

                            BasicTextField(
                                value = item.caption,
                                onValueChange = { onUpdateCaption(item.id, it) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.labelSmall.copy(color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.primary),
                                decorationBox = { inner ->
                                    if (item.caption.isEmpty()) {
                                        Text(
                                            text = "Optional caption…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlashCommandBar(
    query: String,
    onPickCommand: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val commands = listOf(
        "/photo" to "Generate or edit an AI Photo (Nano Banana)",
        "/video" to "Render an AI Video Reel + MP4",
        "/party" to "Launch 60fps celebratory confetti burst!",
        "/ai" to "Ask Sangam AI (Gemini) in this room",
        "/deal" to "Open AI Business Deal Proposal Builder",
        "/joke" to "Generate a funny icebreaker for friends or team",
        "/task" to "Create a Sprint Task card",
        "/bug" to "Log a high-priority Bug ticket",
        "/snippet" to "Insert syntax-highlighted code",
        "/poll" to "Launch a vote poll",
        "/status" to "Cycle or set your live status"
    ).filter { it.first.startsWith(query.lowercase()) }

    if (commands.isEmpty()) return

    Surface(
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.hairlineBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            commands.forEach { (cmd, desc) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPickCommand(cmd) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = cmd,
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = palette.primary
                    )
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceRecordingBar(
    seconds: Int,
    waveform: List<Float>,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    val palette = LocalPulsePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(onClick = onCancel) {
            Icon(Icons.Rounded.Delete, "Discard recording", tint = palette.danger)
        }
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(palette.danger)
        )
        Text(
            text = String.format("0:%02d", seconds),
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = palette.textPrimary
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .height(28.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            waveform.takeLast(24).forEach { amp ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((amp * 24f).coerceAtLeast(4f).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(palette.primary)
                )
            }
        }
        IconButton(
            onClick = onSend,
            modifier = Modifier
                .clip(CircleShape)
                .background(palette.primary)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Send, "Send voice note", tint = palette.onPrimary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniversalAttachSheet(
    onDismiss: () -> Unit,
    onSnapCameraPhoto: () -> Unit,
    onPickPhotosVideos: () -> Unit,
    onPickAnyFiles: () -> Unit,
    onPickFolderTree: () -> Unit,
    onOpenSnippet: () -> Unit,
    onOpenTask: (TaskType) -> Unit,
    onOpenPoll: () -> Unit,
    onOpenDeal: () -> Unit,
    onOpenAiPhoto: () -> Unit,
    onOpenAiVideo: () -> Unit,
    onShareLocation: () -> Unit,
    onOpenContactShare: () -> Unit,
    onOpenBroadcast: () -> Unit,
    onSummarizeChat: () -> Unit = {},
    onAiIcebreaker: () -> Unit = {},
    onTriggerParty: () -> Unit = {},
    onOpenSplitExpense: () -> Unit = {}
) {
    val palette = LocalPulsePalette.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Universal Share, Camera, AI & Chat Tools",
                style = MaterialTheme.typography.titleLarge,
                color = palette.textPrimary
            )
            Text(
                text = "Camera Snap, Gallery, Location, Contact Card, Broadcast, Polls & AI Studio",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachActionTile(
                    icon = Icons.Outlined.CameraAlt,
                    label = "Camera Snap",
                    tint = palette.success,
                    onClick = onSnapCameraPhoto,
                    modifier = Modifier.weight(1f)
                )
                AttachActionTile(
                    icon = Icons.Rounded.PhotoLibrary,
                    label = "Gallery",
                    tint = palette.primary,
                    onClick = onPickPhotosVideos,
                    modifier = Modifier.weight(1f)
                )
                AttachActionTile(
                    icon = Icons.Rounded.LocationOn,
                    label = "Location",
                    tint = palette.danger,
                    onClick = onShareLocation,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachActionTile(
                    icon = Icons.Rounded.Contacts,
                    label = "Contact",
                    tint = palette.secondary,
                    onClick = onOpenContactShare,
                    modifier = Modifier.weight(1f)
                )
                AttachActionTile(
                    icon = Icons.Rounded.Campaign,
                    label = "Broadcast",
                    tint = palette.warning,
                    onClick = onOpenBroadcast,
                    modifier = Modifier.weight(1f)
                )
                AttachActionTile(
                    icon = Icons.Rounded.Poll,
                    label = "Poll",
                    tint = palette.success,
                    onClick = onOpenPoll,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachActionTile(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "AI Photo",
                    tint = palette.secondary,
                    onClick = onOpenAiPhoto,
                    modifier = Modifier.weight(1f)
                )
                AttachActionTile(
                    icon = Icons.Rounded.MovieCreation,
                    label = "AI Reel",
                    tint = palette.tertiary,
                    onClick = onOpenAiVideo,
                    modifier = Modifier.weight(1f)
                )
                AttachActionTile(
                    icon = Icons.Rounded.AttachFile,
                    label = "Any File",
                    tint = palette.primary,
                    onClick = onPickAnyFiles,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AttachActionTile(
                    icon = Icons.Rounded.CreateNewFolder,
                    label = "Folder Tree",
                    tint = palette.warning,
                    onClick = onPickFolderTree,
                    modifier = Modifier.weight(1f)
                )
                AttachActionTile(
                    icon = Icons.Rounded.Code,
                    label = "Snippet",
                    tint = palette.primary,
                    onClick = onOpenSnippet,
                    modifier = Modifier.weight(1f)
                )
                AttachActionTile(
                    icon = Icons.Rounded.Handshake,
                    label = "AI Deal",
                    tint = palette.warning,
                    onClick = onOpenDeal,
                    modifier = Modifier.weight(1f)
                )
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    AssistChip(
                        onClick = onSummarizeChat,
                        leadingIcon = { Icon(Icons.Rounded.Summarize, null, tint = palette.primary, modifier = Modifier.size(16.dp)) },
                        label = { Text("Summarize chat", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onAiIcebreaker,
                        leadingIcon = { Icon(Icons.Rounded.Mood, null, tint = palette.secondary, modifier = Modifier.size(16.dp)) },
                        label = { Text("Icebreaker", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                item {
                    AssistChip(
                        onClick = { onOpenTask(TaskType.BUG) },
                        leadingIcon = { Icon(Icons.Rounded.BugReport, null, tint = palette.danger, modifier = Modifier.size(16.dp)) },
                        label = { Text("Bug / Task", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenSplitExpense,
                        leadingIcon = { Icon(Icons.Rounded.Payments, null, tint = palette.success, modifier = Modifier.size(16.dp)) },
                        label = { Text("Split Bill", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onTriggerParty,
                        leadingIcon = { Icon(Icons.Rounded.Celebration, null, tint = palette.warning, modifier = Modifier.size(16.dp)) },
                        label = { Text("Celebrate", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun InChatBroadcastDialog(
    threads: List<ChatThread>,
    initialThreadId: String,
    onDismiss: () -> Unit,
    onSendBroadcast: (List<String>, String) -> Unit
) {
    val palette = LocalPulsePalette.current
    var broadcastText by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(setOf(initialThreadId)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Broadcast to Multiple Chats",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close broadcast", tint = palette.textMuted)
                    }
                }
                OutlinedTextField(
                    value = broadcastText,
                    onValueChange = { broadcastText = it },
                    label = { Text("Broadcast announcement / update") },
                    placeholder = { Text("E.g. New stock arrived / class timing updated...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Select recipients (${selectedIds.size} selected):",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.secondary
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(threads, key = { it.id }) { t ->
                        val picked = t.id in selectedIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (picked) palette.primary.copy(alpha = 0.14f) else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (picked) palette.primary else palette.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedIds = if (picked) selectedIds - t.id else selectedIds + t.id
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Checkbox(
                                    checked = picked,
                                    onCheckedChange = null
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(t.subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(6.dp))
                    Button(
                        onClick = { onSendBroadcast(selectedIds.toList(), broadcastText) },
                        enabled = broadcastText.isNotBlank() && selectedIds.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                    ) {
                        Icon(Icons.Rounded.Campaign, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send (${selectedIds.size})")
                    }
                }
            }
        }
    }
}

@Composable
private fun InChatShareContactDialog(
    members: List<TeamMember>,
    customers: List<UnifiedCustomer>,
    onDismiss: () -> Unit,
    onShareContact: (name: String, contact: String, org: String) -> Unit
) {
    val palette = LocalPulsePalette.current
    var customName by remember { mutableStateOf("") }
    var customContact by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Share Contact Card",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close contact share", tint = palette.textMuted)
                    }
                }
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customContact,
                    onValueChange = { customContact = it },
                    label = { Text("Phone or @handle") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onShareContact(customName, customContact, "") },
                    enabled = customName.isNotBlank() && customContact.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send Custom Contact Card")
                }

                Text("Or tap any directory / saved contact:", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                LazyColumn(
                    modifier = Modifier.heightIn(max = 210.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(customers, key = { it.id }) { cust ->
                        val phone = cust.phones.firstOrNull()?.e164 ?: cust.instagram?.handle?.let { "@$it" } ?: cust.telegram?.handle ?: "@dharm"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onShareContact(cust.displayName, phone, cust.companyName) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PhotoAvatar(photoUrl = cust.primaryPhotoUrl, name = cust.displayName, accentColor = palette.primary, size = 34.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cust.displayName, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    Text("$phone${if (cust.companyName.isNotBlank()) " • ${cust.companyName}" else ""}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                }
                            }
                        }
                    }
                    items(members, key = { it.id }) { m ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onShareContact(m.name, m.handle, m.company.ifBlank { m.role.title }) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PhotoAvatar(photoUrl = m.photoUrl, name = m.name, accentColor = Color(m.accentHex), size = 34.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.name, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                    Text("${m.handle} • ${m.role.title}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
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
private fun AttachActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.hairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RoomStarterActionsCard(
    thread: ChatThread,
    onPromptFill: (String) -> Unit,
    onOpenLiveAiCall: () -> Unit,
    onOpenAiPhoto: () -> Unit,
    onOpenAiVideo: () -> Unit,
    onOpenDeal: () -> Unit,
    onOpenSnippet: () -> Unit,
    onOpenPoll: () -> Unit,
    onAiIcebreaker: () -> Unit,
    onTriggerParty: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val accent = Color(thread.accentHex)
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.surfaceElevated.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when (thread.type) {
                            ChatType.AI_ASSISTANT -> Icons.Rounded.AutoAwesome
                            ChatType.BUSINESS_DEAL -> Icons.Rounded.Handshake
                            ChatType.TECH_CHANNEL -> Icons.Rounded.Code
                            else -> Icons.Rounded.Celebration
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = when (thread.type) {
                            ChatType.AI_ASSISTANT -> "Quick Studio Starters"
                            ChatType.BUSINESS_DEAL -> "Deal Room Shortcuts"
                            ChatType.TECH_CHANNEL -> "Engineering Shortcuts"
                            else -> "Kick Off the Conversation"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Tap any card to launch immediately",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }

            when (thread.type) {
                ChatType.AI_ASSISTANT -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StarterTile("Live Voice Call", "Speak naturally, no cmds", Icons.Rounded.RecordVoiceOver, palette.success, onOpenLiveAiCall, Modifier.weight(1f))
                        StarterTile("Generate Photo", "4K art & posters", Icons.Rounded.AutoAwesome, palette.primary, onOpenAiPhoto, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StarterTile("Make Video Reel", "Multi-scene MP4", Icons.Rounded.MovieCreation, palette.tertiary, onOpenAiVideo, Modifier.weight(1f))
                        StarterTile("Tell a Joke", "Break the ice", Icons.Rounded.Mood, palette.secondary, onAiIcebreaker, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StarterTile("GST & Invoice", "Ask in plain words", Icons.Rounded.ReceiptLong, palette.warning, { onPromptFill("Hey AI make an 18% GST invoice for ₹15,000") }, Modifier.weight(1f))
                    }
                }
                ChatType.BUSINESS_DEAL -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StarterTile("AI Deal Proposal", "Budget & timeline", Icons.Rounded.Handshake, palette.warning, onOpenDeal, Modifier.weight(1f))
                        StarterTile("Launch Poll", "Align stakeholders", Icons.Rounded.Poll, palette.secondary, onOpenPoll, Modifier.weight(1f))
                    }
                }
                ChatType.TECH_CHANNEL -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StarterTile("Share Code", "AI review ready", Icons.Rounded.Code, palette.primary, onOpenSnippet, Modifier.weight(1f))
                        StarterTile("Team Poll", "Quick vote", Icons.Rounded.Poll, palette.secondary, onOpenPoll, Modifier.weight(1f))
                    }
                }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StarterTile("Share AI Photo", "Instant studio", Icons.Rounded.AutoAwesome, palette.primary, onOpenAiPhoto, Modifier.weight(1f))
                        StarterTile("Launch Party", "Confetti burst", Icons.Rounded.Celebration, palette.danger, onTriggerParty, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1)
            }
        }
    }
}

@Composable
private fun DateSeparatorPill(label: String) {
    val palette = LocalPulsePalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(100.dp),
            color = palette.surfaceElevated.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, palette.hairlineBorder.copy(alpha = 0.6f))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun FormatChip(
    label: String,
    bold: Boolean = false,
    italic: Boolean = false,
    strikethrough: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalPulsePalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.surfaceHighest,
        border = BorderStroke(1.dp, palette.hairlineBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (strikethrough) TextDecoration.LineThrough else TextDecoration.None
            ),
            color = palette.primary,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun MessageInfoDialog(
    message: ChatMessage,
    members: List<TeamMember>,
    disappearingMode: DisappearingMode,
    onDismiss: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val senderName = members.firstOrNull { it.id == message.senderId }?.name ?: "You"
    val fullDate = remember(message.timestampMillis) {
        SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date(message.timestampMillis))
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Message Info",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close message info", tint = palette.textMuted)
                    }
                }

                if (message.text.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                InfoRow(label = "From", value = senderName)
                InfoRow(label = "Sent", value = fullDate)
                InfoRow(
                    label = "Status",
                    value = when (message.deliveryStatus) {
                        MessageDeliveryStatus.SENDING -> "Sending…"
                        MessageDeliveryStatus.SENT -> "Sent ✓"
                        MessageDeliveryStatus.DELIVERED -> "Delivered ✓✓"
                        MessageDeliveryStatus.SEEN -> "Read ✓✓"
                    }
                )
                if (message.isEdited) InfoRow(label = "Edited", value = "Yes")
                if (message.isViewOnce) {
                    InfoRow(
                        label = "View Once",
                        value = if (message.viewOnceOpened) "Opened" else "Unopened"
                    )
                }
                if (disappearingMode != DisappearingMode.OFF) {
                    InfoRow(label = "Auto-delete", value = disappearingMode.label)
                }

                if (message.reactions.isNotEmpty()) {
                    HorizontalDivider(color = palette.hairlineBorder)
                    Text(
                        text = "Reactions",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    message.reactions.forEach { reaction ->
                        val names = reaction.userIds.mapNotNull { id ->
                            members.firstOrNull { it.id == id }?.name
                        }.joinToString(", ").ifBlank { "${reaction.userIds.size}" }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = reaction.emoji, fontSize = 16.sp)
                            Text(
                                text = names,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val palette = LocalPulsePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary
        )
    }
}

private fun wrapDraftToken(draft: String, open: String, close: String): String {
    return if (draft.isBlank()) "$open$close" else "$draft $open$close"
}

private fun isSameCalendarDay(aMillis: Long, bMillis: Long): Boolean {
    val ca = Calendar.getInstance().apply { timeInMillis = aMillis }
    val cb = Calendar.getInstance().apply { timeInMillis = bMillis }
    return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR) &&
        ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR)
}

private fun formatDateHeader(millis: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = millis }
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> "Today"
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> "Yesterday"
        else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))
    }
}
