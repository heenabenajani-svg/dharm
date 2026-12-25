package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.model.CallChannel
import com.example.model.ChatMessage
import com.example.model.ChatType
import com.example.model.LiveDevStatus
import com.example.model.TaskType
import com.example.ui.components.*
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CelebrationBurstOverlay
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LiveAtmosphereOverlay
import com.example.ui.theme.LayoutPreviewMode
import com.example.ui.theme.LocalPulsePalette
import com.example.utils.AppStrings
import com.example.utils.LocalAppStrings
import com.example.viewmodel.WorkspaceUiState
import com.example.viewmodel.WorkspaceViewModel

@Composable
fun PulseDevWorkspaceScreen(
    viewModel: WorkspaceViewModel,
    state: WorkspaceUiState
) {
    val palette = LocalPulsePalette.current
    val localizedStrings = remember(state.settings.language) { AppStrings.forLanguage(state.settings.language) }
    var pendingMp4Export by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingTextExport by remember { mutableStateOf<Pair<String, String>?>(null) }

    val mp4ExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { uri ->
        val pending = pendingMp4Export
        if (uri != null && pending != null) {
            viewModel.exportFileByPath(uri, pending.first, pending.second)
        }
        pendingMp4Export = null
    }

    val textExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val pending = pendingTextExport
        if (uri != null && pending != null) {
            viewModel.exportTextToUri(uri, pending.second, pending.first)
        }
        pendingTextExport = null
    }

    val backupImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importWorkspaceBackupFromUri(uri)
        }
    }

    val exportMp4Action: (String, String) -> Unit = { path, fileName ->
        pendingMp4Export = path to fileName
        mp4ExportLauncher.launch(fileName)
    }

    val triggerExport: (String, String) -> Unit = { exportType, format ->
        val (fileName, content) = viewModel.buildExportContent(exportType, format)
        pendingTextExport = fileName to content
        textExportLauncher.launch(fileName)
    }

    CompositionLocalProvider(LocalAppStrings provides localizedStrings) {

    val partyBurstAction: () -> Unit = {
        viewModel.triggerBurst(listOf("🎉", "🥳", "😂", "🚀", "🔥", "✨", "🍕"), intense = true)
    }

    var currentDestination by remember { mutableStateOf(StudioDestination.CHATS) }
    var studioInitialMode by remember { mutableIntStateOf(0) }
    var showReelCameraModal by remember { mutableStateOf(false) }
    var reelCameraInitialMode by remember { mutableIntStateOf(0) }
    var showRoleMapsModal by remember { mutableStateOf(false) }
    var roleMapsInitialQuery by remember { mutableStateOf("") }
    val totalUnreadCount = remember(state.threads) {
        state.threads.filter { !it.archived }.sumOf { it.unreadCount }
    }
    val unviewedStoriesCount = remember(state.stories) {
        state.stories.count { !it.isViewed }
    }
    val totalCreationsCount = remember(state.messages) {
        state.messages.count {
            !it.deletedForMe && !it.deletedForEveryone &&
                (it.videoReel != null || (it.kind == com.example.model.MessageKind.AI_RESPONSE && it.attachments.isNotEmpty()))
        }
    }

    val openFullStudio: (Int) -> Unit = { mode ->
        studioInitialMode = mode
        currentDestination = StudioDestination.AI_STUDIO
    }

    val executeSuperAiAction: (actionType: String, payload: String, fullText: String) -> Unit = { actionType, payload, fullText ->
        val activeTargetId = state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID
        when (actionType.uppercase()) {
            "CREATE_TASK" -> {
                val title = payload.ifBlank { fullText.lineSequence().firstOrNull().orEmpty().take(72) }.ifBlank { "AI Action Item" }
                viewModel.createTaskMessage(
                    chatId = activeTargetId,
                    title = title,
                    description = fullText.take(360),
                    type = com.example.model.TaskType.TASK,
                    priority = com.example.model.TaskPriority.HIGH,
                    assigneeId = state.currentUser.id
                )
                viewModel.pushToast("Task Added", "Created \"$title\" on Sprint Board")
            }
            "OPEN_MAPS" -> {
                viewModel.setLiveAiCallOpen(false)
                roleMapsInitialQuery = payload.ifBlank { state.settings.userAreaProfile.displayArea }
                showRoleMapsModal = true
            }
            "GENERATE_PHOTO" -> {
                val visualPrompt = payload.ifBlank { fullText.take(160) }
                viewModel.setLiveAiCallOpen(false)
                viewModel.generateAiPhotoToChat(
                    chatId = activeTargetId,
                    prompt = visualPrompt,
                    style = com.example.ai.AiVisualStyle.CINEMATIC,
                    aspect = com.example.ai.AiAspectChoice.SQUARE,
                    referenceImageUri = null,
                    imageSize = com.google.firebase.ai.type.ImageSize.SIZE_1K,
                    modelChoice = com.example.ai.AiImageModelChoice.AUTO_FAST
                )
                viewModel.pushToast("AI Photo Started", "Creating image in chat…")
            }
            "CREATE_DEAL" -> {
                viewModel.setLiveAiCallOpen(false)
                viewModel.setDealModalOpen(true)
            }
            else -> {
                viewModel.sendExplicitTextMessage(activeTargetId, fullText)
                viewModel.pushToast("Sent to Chat", "Delivered to active room")
            }
        }
    }

    // Handle Android system back button cleanly across all overlays, tabs & mobile navigation
    BackHandler(
        enabled = showReelCameraModal ||
            showRoleMapsModal ||
            state.showSmartScannerSheet ||
            state.activePhotoEditTarget != null ||
            state.showIndianDialerSheet ||
            state.showNotificationsCenter ||
            state.showSmartInboxSheet ||
            state.showBotFatherSheet ||
            state.showAccountSwitcherSheet ||
            state.showInsightsSheet ||
            state.activeLightboxPhoto != null ||
            state.revisionHistoryMessage != null ||
            state.activeCall != null ||
            state.activeStoryId != null ||
            state.inspectedAttachment != null ||
            state.showAiMediaModal ||
            state.isChatInfoOpen ||
            state.isFileVaultOpen ||
            state.isSprintBoardOpen ||
            state.isDealsBoardOpen ||
            state.isSettingsOpen ||
            state.isQuickSearchOpen ||
            state.showDealModal ||
            state.showNewRoomModal ||
            state.mobileOpenChatId != null ||
            currentDestination != StudioDestination.CHATS
    ) {
        when {
            showReelCameraModal -> showReelCameraModal = false
            showRoleMapsModal -> showRoleMapsModal = false
            state.showSmartScannerSheet -> viewModel.setSmartScannerOpen(false)
            state.activePhotoEditTarget != null -> viewModel.openPhotoEditor(null)
            state.showIndianDialerSheet -> viewModel.setIndianDialerOpen(false)
            state.showNotificationsCenter -> viewModel.setNotificationsCenterOpen(false)
            state.showSmartInboxSheet -> viewModel.setSmartInboxOpen(false)
            state.showBotFatherSheet -> viewModel.setBotFatherOpen(false)
            state.showAccountSwitcherSheet -> viewModel.setAccountSwitcherOpen(false)
            state.showInsightsSheet -> viewModel.setInsightsOpen(false)
            state.activeLightboxPhoto != null -> viewModel.openPhotoLightbox(null)
            state.revisionHistoryMessage != null -> viewModel.openRevisionHistory(null)
            state.activeStoryId != null -> viewModel.openStory(null)
            state.inspectedAttachment != null -> viewModel.inspectAttachment(null)
            state.showAiMediaModal -> if (!state.isGeneratingMedia) viewModel.closeAiMediaModal()
            state.showDealModal -> viewModel.setDealModalOpen(false)
            state.showNewRoomModal -> viewModel.setNewRoomModalOpen(false)
            state.isChatInfoOpen -> viewModel.setChatInfoOpen(false)
            state.isFileVaultOpen -> viewModel.setFileVaultOpen(false)
            state.isSprintBoardOpen -> viewModel.setSprintBoardOpen(false)
            state.isDealsBoardOpen -> viewModel.setDealsBoardOpen(false)
            state.isSettingsOpen -> viewModel.setSettingsOpen(false)
            state.isQuickSearchOpen -> viewModel.setQuickSearchOpen(false)
            state.activeCall != null -> viewModel.endCall()
            state.mobileOpenChatId != null -> viewModel.closeMobileChat()
            currentDestination != StudioDestination.CHATS -> currentDestination = StudioDestination.CHATS
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .imePadding()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when {
                        event.isCtrlPressed && event.key == Key.K -> {
                            viewModel.setQuickSearchOpen(!state.isQuickSearchOpen)
                            true
                        }
                        event.key == Key.Escape -> {
                            viewModel.openStory(null)
                            viewModel.inspectAttachment(null)
                            viewModel.setChatInfoOpen(false)
                            viewModel.setFileVaultOpen(false)
                            viewModel.setSprintBoardOpen(false)
                            viewModel.setSettingsOpen(false)
                            viewModel.setQuickSearchOpen(false)
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        val isSplitPane = when (state.settings.layoutPreviewMode) {
            LayoutPreviewMode.AUTO -> maxWidth >= 780.dp
            LayoutPreviewMode.DESKTOP_SPLIT -> true
            LayoutPreviewMode.MOBILE_FLOW -> false
        }

        val activeThread = state.selectedThread

        if (isSplitPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                StudioNavigationRail(
                    current = currentDestination,
                    unreadCount = totalUnreadCount,
                    unviewedStoriesCount = unviewedStoriesCount,
                    offlineQueueCount = state.offlineQueue.size,
                    isGeneratingMedia = state.isGeneratingMedia,
                    onSelect = { currentDestination = it },
                    onOpenSettings = { viewModel.setSettingsOpen(true) }
                )

                when (currentDestination) {
                    StudioDestination.FEED -> SocialFeedScreen(
                        state = state,
                        onReactHeart = { msgId -> viewModel.toggleReaction(msgId, "❤️") },
                        onToggleBookmark = viewModel::toggleBookmarkMessage,
                        onAddComment = viewModel::addPostComment,
                        onReplyComment = viewModel::addPostReplyComment,
                        onToggleCommentLike = viewModel::toggleCommentLike,
                        onDeleteComment = viewModel::deletePostComment,
                        onSuggestAiComment = viewModel::suggestSmartCommentForPost,
                        onOpenStory = viewModel::openStory,
                        onCreateStory = { viewModel.setCreateStoryModalOpen(true) },
                        onOpenAiStudio = openFullStudio,
                        onInspectAttachment = viewModel::inspectAttachment,
                        onRemixAttachment = { att ->
                            viewModel.openRemixForAttachment(att)
                            openFullStudio(1)
                        },
                        onExportMp4 = exportMp4Action,
                        onOpenChat = { id ->
                            viewModel.selectChat(id, openOnMobile = true)
                            currentDestination = StudioDestination.CHATS
                        },
                        onShowToast = { t, b -> viewModel.pushToast(t, b) },
                        onOpenInsights = { viewModel.setInsightsOpen(true) },
                        onPublishPhotoPost = viewModel::publishPhotoPostToFeed,
                        onEditPostPhoto = { msgId, att ->
                            viewModel.openPhotoEditor(
                                PhotoEditTarget.MessageAttachmentPhoto(
                                    messageId = msgId,
                                    attachmentId = att.id,
                                    label = "Edit Post Photo",
                                    initialUriString = att.uriString
                                )
                            )
                        },
                        onGenerateAiCaption = viewModel::generateSocialCaptionWithAi,
                        onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                        onOpenReelCreator = { mode ->
                            reelCameraInitialMode = mode
                            showReelCameraModal = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StudioDestination.AI_STUDIO -> AiStudioFullScreen(
                        state = state,
                        initialMode = studioInitialMode,
                        onGeneratePhoto = viewModel::generateAiPhotoToChat,
                        onGenerateVideoReel = viewModel::generateAiVideoReelToChat,
                        onRetryLastMedia = viewModel::retryLastMediaGeneration,
                        onDismissError = viewModel::clearAiError,
                        onInspectAttachment = viewModel::inspectAttachment,
                        onRemixAttachment = { att ->
                            viewModel.openRemixForAttachment(att)
                            studioInitialMode = 1
                        },
                        onExportMp4 = exportMp4Action,
                        onOpenTargetChat = { id ->
                            viewModel.selectChat(id, openOnMobile = true)
                            currentDestination = StudioDestination.CHATS
                        },
                        onAnalyzeImage = viewModel::analyzeImageWithAi,
                        onRewriteText = viewModel::rewriteTextInStudio,
                        onClearStudioText = viewModel::clearStudioTextResults,
                        onSendTextToChat = { chatId, text ->
                            viewModel.sendExplicitTextMessage(chatId, text)
                            viewModel.selectChat(chatId, openOnMobile = true)
                            currentDestination = StudioDestination.CHATS
                        },
                        onOpenLiveAiCall = { viewModel.setLiveAiCallOpen(true) },
                        onToggleDeepThinking = viewModel::toggleAiDeepThinking,
                        onRunSuperWorkAssist = viewModel::runSuperWorkAssist,
                        onExecuteWorkAction = executeSuperAiAction,
                        modifier = Modifier.weight(1f)
                    )
                    StudioDestination.UPDATES -> UpdatesCallsScreen(
                        state = state,
                        onOpenStory = viewModel::openStory,
                        onCreateStory = { viewModel.setCreateStoryModalOpen(true) },
                        onOpenChat = { id ->
                            viewModel.selectChat(id, openOnMobile = true)
                            currentDestination = StudioDestination.CHATS
                        },
                        onStartVoiceCall = { id -> viewModel.startCall(id, isVideo = false) },
                        onStartVideoCall = { id -> viewModel.startCall(id, isVideo = true) },
                        onOpenNewRoom = { viewModel.setNewRoomModalOpen(true) },
                        onOpenVaultSheet = { viewModel.setFileVaultOpen(true) },
                        onSimulateIncomingCall = { isVid -> viewModel.simulateIncomingCall(isVideo = isVid) },
                        onDeleteCallRecord = viewModel::deleteCallRecord,
                        onExportCallLogsCsv = { triggerExport("CALLS", "CSV") },
                        onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                        onCopiedToast = { viewModel.pushToast("Clipboard", it) },
                        onOpenIndianDialer = { viewModel.setIndianDialerOpen(true) },
                        onLogRealCall = viewModel::logRealPhoneCall,
                        modifier = Modifier.weight(1f)
                    )
                    StudioDestination.CRM -> UnifiedCrmScreen(
                        state = state,
                        onSelectCustomer = viewModel::selectCustomer,
                        onLinkOrAddCustomer = viewModel::linkOrAddCustomer,
                        onEditPhone = viewModel::updateCustomerPhone,
                        onToggleOptIn = viewModel::toggleWhatsAppOptIn,
                        onReset24hWindow = viewModel::resetWhatsApp24hWindow,
                        onSendWhatsApp = viewModel::sendWhatsAppChannelMessage,
                        onRetryFailed = viewModel::retryFailedMessage,
                        onStartCall = { custId, isVid, chan ->
                            val cust = state.customers.firstOrNull { it.id == custId }
                            val chatId = cust?.linkedChatId ?: state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID
                            viewModel.startCall(
                                chatId = chatId,
                                isVideo = isVid,
                                channel = chan,
                                peerPhoneOrHandle = cust?.phones?.firstOrNull()?.e164 ?: cust?.telegram?.handle ?: "",
                                customerId = custId
                            )
                        },
                        onMoveBucket = viewModel::moveInstagramBucket,
                        onUpdateIgHandle = viewModel::updateInstagramHandle,
                        onSendOrStageIgDm = viewModel::sendOrStageInstagramDm,
                        onToggleRule = viewModel::toggleCommentToDmRule,
                        onAddRule = viewModel::addCommentToDmRule,
                        onUpdateTgTarget = viewModel::updateTelegramTarget,
                        onSelectTgTopic = viewModel::selectTelegramTopic,
                        onSendTelegram = viewModel::sendTelegramMessage,
                        onPingWebhook = viewModel::pingTelegramWebhook,
                        onToggleSimulateOffline = viewModel::toggleSimulateOffline,
                        onSyncOfflineQueue = viewModel::syncOfflineQueue,
                        onExportData = triggerExport,
                        onCycleLanguage = viewModel::cycleLanguage,
                        onToggleTheme = viewModel::togglePureBlackLight,
                        onOpenLightbox = viewModel::openPhotoLightbox,
                        onToast = { t, b -> viewModel.pushToast(t, b) },
                        onOpenBotFather = { viewModel.setBotFatherOpen(true) },
                        onEditCustomerPhoto = { cust ->
                            viewModel.openPhotoEditor(
                                PhotoEditTarget.CustomerPhoto(
                                    customerId = cust.id,
                                    label = "${cust.displayName} Photo",
                                    initialUriString = cust.primaryPhotoUrl
                                )
                            )
                        },
                        onOpenIndianDialer = { viewModel.setIndianDialerOpen(true) },
                        modifier = Modifier.weight(1f)
                    )
                    StudioDestination.WORKSPACE -> WorkspaceHubScreen(
                        state = state,
                        onOpenAiStudio = openFullStudio,
                        onOpenDealsBoard = { viewModel.setDealsBoardOpen(true) },
                        onOpenSprintBoard = { viewModel.setSprintBoardOpen(true) },
                        onOpenNewDealModal = { viewModel.setDealModalOpen(true) },
                        onOpenNewTaskModal = { viewModel.openTaskModal("", TaskType.TASK) },
                        onOpenNewRoom = { viewModel.setNewRoomModalOpen(true) },
                        onOpenCreateStory = { viewModel.setCreateStoryModalOpen(true) },
                        onOpenSettings = { viewModel.setSettingsOpen(true) },
                        onSelectAiPersona = viewModel::setAiPersona,
                        onSelectTheme = viewModel::setThemeMode,
                        onCycleTaskStatus = viewModel::cycleTaskStatus,
                        onCycleDealStatus = viewModel::cycleDealStatus,
                        onTriggerParty = partyBurstAction,
                        onOpenCrm = { currentDestination = StudioDestination.CRM },
                        onOpenSmartInbox = { viewModel.setSmartInboxOpen(true) },
                        onOpenNotifications = { viewModel.setNotificationsCenterOpen(true) },
                        onOpenBotFather = { viewModel.setBotFatherOpen(true) },
                        onOpenAccountSwitcher = { viewModel.setAccountSwitcherOpen(true) },
                        onOpenIndianDialer = { viewModel.setIndianDialerOpen(true) },
                        onEditMyPhoto = {
                            viewModel.openPhotoEditor(
                                PhotoEditTarget.AccountPhoto(
                                    accountId = state.activeAccountId,
                                    label = "My Profile Photo",
                                    initialUriString = state.currentUser.photoUrl
                                )
                            )
                        },
                        onOpenSmartScanner = { viewModel.setSmartScannerOpen(true) },
                        onSaveAreaProfile = viewModel::updateUserAreaProfile,
                        onCreateRoleRoom = viewModel::createRoleAreaRoom,
                        onAddRoleStarterTasks = viewModel::addRoleStarterTasks,
                        onAddRoleStarterDeal = viewModel::addRoleStarterDeal,
                        onSendRoleTemplateToChat = viewModel::sendRoleTemplateToChat,
                        onTriggerFireblaze = { activateTheme -> viewModel.triggerFireblaze(activateTheme) },
                        onSendFireblazeToChat = { quote ->
                            val targetId = state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID
                            viewModel.sendExplicitTextMessage(targetId, quote)
                            viewModel.selectChat(targetId, openOnMobile = true)
                            currentDestination = StudioDestination.CHATS
                        },
                        onOpenRoleMaps = {
                            roleMapsInitialQuery = ""
                            showRoleMapsModal = true
                        },
                        onOpenReelCreator = { mode ->
                            reelCameraInitialMode = mode
                            showReelCameraModal = true
                        },
                        onUpdateSettings = viewModel::updateSettings,
                        onShowToast = { title, body -> viewModel.pushToast(title, body) },
                        onOpenLiveAiCall = { viewModel.setLiveAiCallOpen(true) },
                        onToggleDeepThinking = viewModel::toggleAiDeepThinking,
                        modifier = Modifier.weight(1f)
                    )
                    StudioDestination.CHATS -> {
                        ChatListPane(
                            state = state,
                            onSelectChat = { viewModel.selectChat(it, openOnMobile = true) },
                            onFilterChange = viewModel::setFilter,
                            onSearchChange = viewModel::updateSearchQuery,
                            onCycleMyStatus = {
                                val all = LiveDevStatus.entries
                                val next = all[(all.indexOf(state.currentUser.status) + 1) % all.size]
                                viewModel.updateMemberStatus(state.currentUser.id, next)
                                viewModel.pushToast("Live Status", "${next.emoji} ${next.label}")
                            },
                            onOpenStory = viewModel::openStory,
                            onOpenCreateStory = { viewModel.setCreateStoryModalOpen(true) },
                            onOpenNewRoom = { viewModel.setNewRoomModalOpen(true) },
                            onOpenDealsBoard = { viewModel.setDealsBoardOpen(true) },
                            onOpenFileVault = { viewModel.setFileVaultOpen(true) },
                            onOpenSprintBoard = { viewModel.setSprintBoardOpen(true) },
                            onOpenSettings = { viewModel.setSettingsOpen(true) },
                            onCycleLayoutMode = {
                                val all = LayoutPreviewMode.entries
                                val next = all[(all.indexOf(state.settings.layoutPreviewMode) + 1) % all.size]
                                viewModel.setLayoutPreviewMode(next)
                                viewModel.pushToast("Layout Mode", next.label)
                            },
                            onOpenAiMediaStudio = openFullStudio,
                            onTriggerParty = partyBurstAction,
                            onTogglePinChat = viewModel::togglePinChat,
                            onToggleMuteChat = viewModel::toggleMuteChat,
                            onToggleArchiveChat = viewModel::toggleArchiveChat,
                            onToggleUnreadChat = viewModel::toggleUnreadChat,
                            onToggleLockChat = viewModel::toggleLockChat,
                            onDeleteChat = viewModel::deleteChatThread,
                            onToggleTheme = viewModel::togglePureBlackLight,
                            onCycleLanguage = viewModel::cycleLanguage,
                            onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                            onOpenNotifications = { viewModel.setNotificationsCenterOpen(true) },
                            onOpenSmartInbox = { viewModel.setSmartInboxOpen(true) },
                            onOpenAccountSwitcher = { viewModel.setAccountSwitcherOpen(true) },
                            onOpenIndianDialer = { viewModel.setIndianDialerOpen(true) },
                            onOpenPrivateNotes = { viewModel.openOrCreatePrivateNotesChat() },
                            onCreatePrivateChat = { title, timerSec -> viewModel.createPrivateVaultChat(title, timerSec) },
                            onOpenLiveAiCall = { viewModel.setLiveAiCallOpen(true) },
                            modifier = Modifier
                                .widthIn(min = 290.dp, max = 380.dp)
                                .weight(0.36f)
                        )

                        VerticalDivider(color = palette.hairlineBorder)

                        ChatRoomPane(
                            state = state,
                            thread = activeThread,
                            showBackButton = false,
                            onBack = {},
                            onOpenChatInfo = { viewModel.setChatInfoOpen(true) },
                            onStartVoiceCall = { activeThread?.let { viewModel.startCall(it.id, isVideo = false) } },
                            onStartVideoCall = { activeThread?.let { viewModel.startCall(it.id, isVideo = true) } },
                            onToggleInChatSearch = viewModel::toggleInChatSearch,
                            onInChatSearchChange = viewModel::updateInChatSearchQuery,
                            onDraftChange = { activeThread?.let { t -> viewModel.updateDraft(t.id, it) } },
                            onSendDraft = { activeThread?.let { viewModel.sendCurrentDraft(it.id) } },
                            onCancelReplyOrEdit = {
                                if (state.editingMessage != null) viewModel.cancelEditing()
                                else viewModel.setReplyTo(null)
                            },
                            onIngestUris = viewModel::ingestUris,
                            onDropTextSnippet = viewModel::stageDroppedTextSnippet,
                            onRemoveStaged = viewModel::removeStagedAttachment,
                            onUpdateStagedCaption = viewModel::updateStagedCaption,
                            onOpenSnippetComposer = { viewModel.setSnippetModalOpen(true) },
                            onOpenPollComposer = { viewModel.setPollModalOpen(true) },
                            onOpenTaskComposer = { viewModel.openTaskModal("", it) },
                            onStartRecording = viewModel::startVoiceRecording,
                            onStopAndSendRecording = { activeThread?.let { viewModel.stopAndSendVoiceRecording(it.id) } },
                            onCancelRecording = viewModel::cancelVoiceRecording,
                            onReplyMessage = viewModel::setReplyTo,
                            onReactMessage = viewModel::toggleReaction,
                            onToggleStarMessage = viewModel::toggleStarMessage,
                            onTogglePinMessage = viewModel::togglePinSnippet,
                            onEditMessage = viewModel::startEditingMessage,
                            onDeleteForMe = { viewModel.deleteMessage(it, forEveryone = false) },
                            onDeleteForEveryone = { viewModel.deleteMessage(it, forEveryone = true) },
                            onForwardMessage = viewModel::openForwardPicker,
                            onConvertToTask = { viewModel.convertMessageToTask(it, TaskType.TASK) },
                            onInspectAttachment = viewModel::inspectAttachment,
                            onToggleVoicePlay = viewModel::toggleVoicePlayback,
                            onVotePoll = viewModel::voteInPoll,
                            onCycleTaskStatus = viewModel::cycleTaskStatus,
                            onCycleDealStatus = viewModel::cycleDealStatus,
                            onAiReviewSnippet = { snippet ->
                                activeThread?.let { viewModel.reviewCodeSnippetWithAi(it.id, snippet) }
                            },
                            onSummarizeWithAi = {
                                activeThread?.let { viewModel.summarizeChatWithAi(it.id) }
                            },
                            onPolishDraftWithAi = { mode ->
                                activeThread?.let { viewModel.polishDraftWithAi(it.id, mode) }
                            },
                            onAiIcebreaker = {
                                activeThread?.let { viewModel.generateFunnyStandupOrIcebreaker(it.id) }
                            },
                            onOpenDealComposer = { viewModel.setDealModalOpen(true) },
                            onOpenAiMediaStudio = { tab -> viewModel.openAiMediaStudio(tab) },
                            onRemixAttachment = viewModel::openRemixForAttachment,
                            onTriggerParty = partyBurstAction,
                            onExportMp4 = exportMp4Action,
                            onAddPostComment = viewModel::addPostComment,
                            onToggleCommentLike = viewModel::toggleCommentLike,
                            onDeletePostComment = viewModel::deletePostComment,
                            onDismissAiError = viewModel::clearAiError,
                            onRetryMediaError = viewModel::retryLastMediaGeneration,
                            onToggleBookmarkMessage = viewModel::toggleBookmarkMessage,
                            onSendDraftSilent = { activeThread?.let { viewModel.sendCurrentDraft(it.id, silent = true) } },
                            onSendDraftViewOnce = { activeThread?.let { viewModel.sendCurrentDraft(it.id, viewOnce = true) } },
                            onCycleVoiceSpeed = viewModel::cycleVoiceSpeed,
                            onMarkViewOnceOpened = viewModel::markViewOnceOpened,
                            onOpenRevisionHistory = viewModel::openRevisionHistory,
                            onRetryFailedMessage = viewModel::retryFailedMessage,
                            onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                            onTranslateMessage = { msgId -> viewModel.translateChatMessage(msgId) },
                            onFetchSmartReplies = { activeThread?.let { viewModel.fetchSmartRepliesForChat(it.id) } },
                            onToggleSecretChat = { activeThread?.let { viewModel.toggleSecretChatMode(it.id) } },
                            onEditStagedPhoto = { att ->
                                viewModel.openPhotoEditor(
                                    PhotoEditTarget.StagedAttachmentPhoto(
                                        attachmentId = att.id,
                                        label = "Edit ${att.name}",
                                        initialUriString = att.uriString
                                    )
                                )
                            },
                            onShareLocation = { activeThread?.let { viewModel.sendQuickLocationToChat(it.id) } },
                            onShareContactCard = { name, contact, org ->
                                activeThread?.let { viewModel.sendContactCardToChat(it.id, name, contact, org) }
                            },
                            onBroadcastMessage = { ids, txt -> viewModel.broadcastMessageToThreads(ids, txt) },
                            onRetryAllFailed = viewModel::retryAllFailedAndOfflineMessages,
                            onQueueDelayedSend = { _, silent, vo -> activeThread?.let { viewModel.queueDelayedSend(it.id, 5, silent, vo) } },
                            onCancelDelayedSend = viewModel::cancelDelayedSend,
                            onFlushDelayedSend = viewModel::flushDelayedSendNow,
                            onSendSplitExpense = { title, total, people -> activeThread?.let { viewModel.sendSplitExpenseCard(it.id, title, total, "₹", people) } },
                            onShowToast = { t, b -> viewModel.pushToast(t, b) },
                            onOpenLiveAiCall = { viewModel.setLiveAiCallOpen(true) },
                            modifier = Modifier.weight(0.64f)
                        )
                    }
                }
            }
        } else {
            val mobileThread = if (currentDestination == StudioDestination.CHATS) {
                state.mobileOpenChatId?.let { id ->
                    state.threads.firstOrNull { it.id == id }
                }
            } else null

            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (currentDestination == StudioDestination.CHATS) {
                        AnimatedContent(
                            targetState = mobileThread,
                            transitionSpec = {
                                if (targetState != null) {
                                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
                                } else {
                                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
                                }
                            },
                            label = "mobile_nav_transition"
                        ) { currentMobileThread ->
                            if (currentMobileThread == null) {
                                ChatListPane(
                                    state = state,
                                    onSelectChat = { viewModel.selectChat(it, openOnMobile = true) },
                                    onFilterChange = viewModel::setFilter,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onCycleMyStatus = {
                                        val all = LiveDevStatus.entries
                                        val next = all[(all.indexOf(state.currentUser.status) + 1) % all.size]
                                        viewModel.updateMemberStatus(state.currentUser.id, next)
                                        viewModel.pushToast("Live Status", "${next.emoji} ${next.label}")
                                    },
                                    onOpenStory = viewModel::openStory,
                                    onOpenCreateStory = { viewModel.setCreateStoryModalOpen(true) },
                                    onOpenNewRoom = { viewModel.setNewRoomModalOpen(true) },
                                    onOpenDealsBoard = { viewModel.setDealsBoardOpen(true) },
                                    onOpenFileVault = { viewModel.setFileVaultOpen(true) },
                                    onOpenSprintBoard = { viewModel.setSprintBoardOpen(true) },
                                    onOpenSettings = { viewModel.setSettingsOpen(true) },
                                    onCycleLayoutMode = {
                                        val all = LayoutPreviewMode.entries
                                        val next = all[(all.indexOf(state.settings.layoutPreviewMode) + 1) % all.size]
                                        viewModel.setLayoutPreviewMode(next)
                                        viewModel.pushToast("Layout Mode", next.label)
                                    },
                                    onOpenAiMediaStudio = openFullStudio,
                                    onTriggerParty = partyBurstAction,
                                    onTogglePinChat = viewModel::togglePinChat,
                                    onToggleMuteChat = viewModel::toggleMuteChat,
                                    onToggleArchiveChat = viewModel::toggleArchiveChat,
                                    onToggleUnreadChat = viewModel::toggleUnreadChat,
                                    onToggleLockChat = viewModel::toggleLockChat,
                                    onDeleteChat = viewModel::deleteChatThread,
                                    onToggleTheme = viewModel::togglePureBlackLight,
                                    onCycleLanguage = viewModel::cycleLanguage,
                                    onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                                    onOpenNotifications = { viewModel.setNotificationsCenterOpen(true) },
                                    onOpenSmartInbox = { viewModel.setSmartInboxOpen(true) },
                                    onOpenAccountSwitcher = { viewModel.setAccountSwitcherOpen(true) },
                                    onOpenIndianDialer = { viewModel.setIndianDialerOpen(true) },
                                    onOpenPrivateNotes = { viewModel.openOrCreatePrivateNotesChat() },
                                    onCreatePrivateChat = { title, timerSec -> viewModel.createPrivateVaultChat(title, timerSec) },
                                    onOpenLiveAiCall = { viewModel.setLiveAiCallOpen(true) }
                                )
                            } else {
                                ChatRoomPane(
                                    state = state,
                                    thread = currentMobileThread,
                                    showBackButton = true,
                                    onBack = viewModel::closeMobileChat,
                                    onOpenChatInfo = { viewModel.setChatInfoOpen(true) },
                                    onStartVoiceCall = { viewModel.startCall(currentMobileThread.id, isVideo = false) },
                                    onStartVideoCall = { viewModel.startCall(currentMobileThread.id, isVideo = true) },
                                    onToggleInChatSearch = viewModel::toggleInChatSearch,
                                    onInChatSearchChange = viewModel::updateInChatSearchQuery,
                                    onDraftChange = { viewModel.updateDraft(currentMobileThread.id, it) },
                                    onSendDraft = { viewModel.sendCurrentDraft(currentMobileThread.id) },
                                    onCancelReplyOrEdit = {
                                        if (state.editingMessage != null) viewModel.cancelEditing()
                                        else viewModel.setReplyTo(null)
                                    },
                                    onIngestUris = viewModel::ingestUris,
                                    onDropTextSnippet = viewModel::stageDroppedTextSnippet,
                                    onRemoveStaged = viewModel::removeStagedAttachment,
                                    onUpdateStagedCaption = viewModel::updateStagedCaption,
                                    onOpenSnippetComposer = { viewModel.setSnippetModalOpen(true) },
                                    onOpenPollComposer = { viewModel.setPollModalOpen(true) },
                                    onOpenTaskComposer = { viewModel.openTaskModal("", it) },
                                    onStartRecording = viewModel::startVoiceRecording,
                                    onStopAndSendRecording = { viewModel.stopAndSendVoiceRecording(currentMobileThread.id) },
                                    onCancelRecording = viewModel::cancelVoiceRecording,
                                    onReplyMessage = viewModel::setReplyTo,
                                    onReactMessage = viewModel::toggleReaction,
                                    onToggleStarMessage = viewModel::toggleStarMessage,
                                    onTogglePinMessage = viewModel::togglePinSnippet,
                                    onEditMessage = viewModel::startEditingMessage,
                                    onDeleteForMe = { viewModel.deleteMessage(it, forEveryone = false) },
                                    onDeleteForEveryone = { viewModel.deleteMessage(it, forEveryone = true) },
                                    onForwardMessage = viewModel::openForwardPicker,
                                    onConvertToTask = { viewModel.convertMessageToTask(it, TaskType.TASK) },
                                    onInspectAttachment = viewModel::inspectAttachment,
                                    onToggleVoicePlay = viewModel::toggleVoicePlayback,
                                    onVotePoll = viewModel::voteInPoll,
                                    onCycleTaskStatus = viewModel::cycleTaskStatus,
                                    onCycleDealStatus = viewModel::cycleDealStatus,
                                    onAiReviewSnippet = { snippet ->
                                        viewModel.reviewCodeSnippetWithAi(currentMobileThread.id, snippet)
                                    },
                                    onSummarizeWithAi = {
                                        viewModel.summarizeChatWithAi(currentMobileThread.id)
                                    },
                                    onPolishDraftWithAi = { mode ->
                                        viewModel.polishDraftWithAi(currentMobileThread.id, mode)
                                    },
                                    onAiIcebreaker = {
                                        viewModel.generateFunnyStandupOrIcebreaker(currentMobileThread.id)
                                    },
                                    onOpenDealComposer = { viewModel.setDealModalOpen(true) },
                                    onOpenAiMediaStudio = { tab -> viewModel.openAiMediaStudio(tab) },
                                    onRemixAttachment = viewModel::openRemixForAttachment,
                                    onTriggerParty = partyBurstAction,
                                    onExportMp4 = exportMp4Action,
                                    onAddPostComment = viewModel::addPostComment,
                                    onToggleCommentLike = viewModel::toggleCommentLike,
                                    onDeletePostComment = viewModel::deletePostComment,
                                    onDismissAiError = viewModel::clearAiError,
                                    onRetryMediaError = viewModel::retryLastMediaGeneration,
                                    onToggleBookmarkMessage = viewModel::toggleBookmarkMessage,
                                    onSendDraftSilent = { viewModel.sendCurrentDraft(currentMobileThread.id, silent = true) },
                                    onSendDraftViewOnce = { viewModel.sendCurrentDraft(currentMobileThread.id, viewOnce = true) },
                                    onCycleVoiceSpeed = viewModel::cycleVoiceSpeed,
                                    onMarkViewOnceOpened = viewModel::markViewOnceOpened,
                                    onOpenRevisionHistory = viewModel::openRevisionHistory,
                                    onRetryFailedMessage = viewModel::retryFailedMessage,
                                    onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                                    onTranslateMessage = { msgId -> viewModel.translateChatMessage(msgId) },
                                    onFetchSmartReplies = { viewModel.fetchSmartRepliesForChat(currentMobileThread.id) },
                                    onToggleSecretChat = { viewModel.toggleSecretChatMode(currentMobileThread.id) },
                                    onEditStagedPhoto = { att ->
                                        viewModel.openPhotoEditor(
                                            PhotoEditTarget.StagedAttachmentPhoto(
                                                attachmentId = att.id,
                                                label = "Edit ${att.name}",
                                                initialUriString = att.uriString
                                            )
                                        )
                                    },
                                    onShareLocation = { viewModel.sendQuickLocationToChat(currentMobileThread.id) },
                                    onShareContactCard = { name, contact, org ->
                                        viewModel.sendContactCardToChat(currentMobileThread.id, name, contact, org)
                                    },
                                    onBroadcastMessage = { ids, txt -> viewModel.broadcastMessageToThreads(ids, txt) },
                                    onRetryAllFailed = viewModel::retryAllFailedAndOfflineMessages,
                                    onQueueDelayedSend = { _, silent, vo -> viewModel.queueDelayedSend(currentMobileThread.id, 5, silent, vo) },
                                    onCancelDelayedSend = viewModel::cancelDelayedSend,
                                    onFlushDelayedSend = viewModel::flushDelayedSendNow,
                                    onSendSplitExpense = { title, total, people -> viewModel.sendSplitExpenseCard(currentMobileThread.id, title, total, "₹", people) },
                                    onShowToast = { t, b -> viewModel.pushToast(t, b) },
                                    onOpenLiveAiCall = { viewModel.setLiveAiCallOpen(true) }
                                )
                            }
                        }
                    } else if (currentDestination == StudioDestination.FEED) {
                        SocialFeedScreen(
                            state = state,
                            onReactHeart = { msgId -> viewModel.toggleReaction(msgId, "❤️") },
                            onToggleBookmark = viewModel::toggleBookmarkMessage,
                            onAddComment = viewModel::addPostComment,
                            onReplyComment = viewModel::addPostReplyComment,
                            onToggleCommentLike = viewModel::toggleCommentLike,
                            onDeleteComment = viewModel::deletePostComment,
                            onSuggestAiComment = viewModel::suggestSmartCommentForPost,
                            onOpenStory = viewModel::openStory,
                            onCreateStory = { viewModel.setCreateStoryModalOpen(true) },
                            onOpenAiStudio = openFullStudio,
                            onInspectAttachment = viewModel::inspectAttachment,
                            onRemixAttachment = { att ->
                                viewModel.openRemixForAttachment(att)
                                openFullStudio(1)
                            },
                            onExportMp4 = exportMp4Action,
                            onOpenChat = { id ->
                                viewModel.selectChat(id, openOnMobile = true)
                                currentDestination = StudioDestination.CHATS
                            },
                            onShowToast = { t, b -> viewModel.pushToast(t, b) },
                            onOpenInsights = { viewModel.setInsightsOpen(true) },
                            onPublishPhotoPost = viewModel::publishPhotoPostToFeed,
                            onEditPostPhoto = { msgId, att ->
                                viewModel.openPhotoEditor(
                                    PhotoEditTarget.MessageAttachmentPhoto(
                                        messageId = msgId,
                                        attachmentId = att.id,
                                        label = "Edit Post Photo",
                                        initialUriString = att.uriString
                                    )
                                )
                            },
                            onGenerateAiCaption = viewModel::generateSocialCaptionWithAi,
                            onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                            onOpenReelCreator = { mode ->
                                reelCameraInitialMode = mode
                                showReelCameraModal = true
                            }
                        )
                    } else if (currentDestination == StudioDestination.AI_STUDIO) {
                        AiStudioFullScreen(
                            state = state,
                            initialMode = studioInitialMode,
                            onGeneratePhoto = viewModel::generateAiPhotoToChat,
                            onGenerateVideoReel = viewModel::generateAiVideoReelToChat,
                            onRetryLastMedia = viewModel::retryLastMediaGeneration,
                            onDismissError = viewModel::clearAiError,
                            onInspectAttachment = viewModel::inspectAttachment,
                            onRemixAttachment = { att ->
                                viewModel.openRemixForAttachment(att)
                                studioInitialMode = 1
                            },
                            onExportMp4 = exportMp4Action,
                            onOpenTargetChat = { id ->
                                viewModel.selectChat(id, openOnMobile = true)
                                currentDestination = StudioDestination.CHATS
                            },
                            onAnalyzeImage = viewModel::analyzeImageWithAi,
                            onRewriteText = viewModel::rewriteTextInStudio,
                            onClearStudioText = viewModel::clearStudioTextResults,
                            onSendTextToChat = { chatId, text ->
                                viewModel.sendExplicitTextMessage(chatId, text)
                                viewModel.selectChat(chatId, openOnMobile = true)
                                currentDestination = StudioDestination.CHATS
                            },
                            onOpenLiveAiCall = { viewModel.setLiveAiCallOpen(true) },
                            onToggleDeepThinking = viewModel::toggleAiDeepThinking,
                            onRunSuperWorkAssist = viewModel::runSuperWorkAssist,
                            onExecuteWorkAction = executeSuperAiAction
                        )
                    } else if (currentDestination == StudioDestination.UPDATES) {
                        UpdatesCallsScreen(
                            state = state,
                            onOpenStory = viewModel::openStory,
                            onCreateStory = { viewModel.setCreateStoryModalOpen(true) },
                            onOpenChat = { id ->
                                viewModel.selectChat(id, openOnMobile = true)
                                currentDestination = StudioDestination.CHATS
                            },
                            onStartVoiceCall = { id -> viewModel.startCall(id, isVideo = false) },
                            onStartVideoCall = { id -> viewModel.startCall(id, isVideo = true) },
                            onOpenNewRoom = { viewModel.setNewRoomModalOpen(true) },
                            onOpenVaultSheet = { viewModel.setFileVaultOpen(true) },
                            onSimulateIncomingCall = { isVid -> viewModel.simulateIncomingCall(isVideo = isVid) },
                            onDeleteCallRecord = viewModel::deleteCallRecord,
                            onExportCallLogsCsv = { triggerExport("CALLS", "CSV") },
                            onOpenPhotoLightbox = viewModel::openPhotoLightbox,
                            onCopiedToast = { viewModel.pushToast("Clipboard", it) },
                            onOpenIndianDialer = { viewModel.setIndianDialerOpen(true) },
                            onLogRealCall = viewModel::logRealPhoneCall
                        )
                    } else if (currentDestination == StudioDestination.CRM) {
                        UnifiedCrmScreen(
                            state = state,
                            onSelectCustomer = viewModel::selectCustomer,
                            onLinkOrAddCustomer = viewModel::linkOrAddCustomer,
                            onEditPhone = viewModel::updateCustomerPhone,
                            onToggleOptIn = viewModel::toggleWhatsAppOptIn,
                            onReset24hWindow = viewModel::resetWhatsApp24hWindow,
                            onSendWhatsApp = viewModel::sendWhatsAppChannelMessage,
                            onRetryFailed = viewModel::retryFailedMessage,
                            onStartCall = { custId, isVid, chan ->
                                val cust = state.customers.firstOrNull { it.id == custId }
                                val chatId = cust?.linkedChatId ?: state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID
                                viewModel.startCall(
                                    chatId = chatId,
                                    isVideo = isVid,
                                    channel = chan,
                                    peerPhoneOrHandle = cust?.phones?.firstOrNull()?.e164 ?: cust?.telegram?.handle ?: "",
                                    customerId = custId
                                )
                            },
                            onMoveBucket = viewModel::moveInstagramBucket,
                            onUpdateIgHandle = viewModel::updateInstagramHandle,
                            onSendOrStageIgDm = viewModel::sendOrStageInstagramDm,
                            onToggleRule = viewModel::toggleCommentToDmRule,
                            onAddRule = viewModel::addCommentToDmRule,
                            onUpdateTgTarget = viewModel::updateTelegramTarget,
                            onSelectTgTopic = viewModel::selectTelegramTopic,
                            onSendTelegram = viewModel::sendTelegramMessage,
                            onPingWebhook = viewModel::pingTelegramWebhook,
                            onToggleSimulateOffline = viewModel::toggleSimulateOffline,
                            onSyncOfflineQueue = viewModel::syncOfflineQueue,
                            onExportData = triggerExport,
                            onCycleLanguage = viewModel::cycleLanguage,
                            onToggleTheme = viewModel::togglePureBlackLight,
                            onOpenLightbox = viewModel::openPhotoLightbox,
                            onToast = { t, b -> viewModel.pushToast(t, b) },
                            onOpenBotFather = { viewModel.setBotFatherOpen(true) },
                            onEditCustomerPhoto = { cust ->
                                viewModel.openPhotoEditor(
                                    PhotoEditTarget.CustomerPhoto(
                                        customerId = cust.id,
                                        label = "${cust.displayName} Photo",
                                        initialUriString = cust.primaryPhotoUrl
                                    )
                                )
                            },
                            onOpenIndianDialer = { viewModel.setIndianDialerOpen(true) },
                            onChatWithCustomer = { cust ->
                                viewModel.openOrStartDirectChatWithPerson(
                                    name = cust.displayName,
                                    subtitle = cust.companyName,
                                    phoneRaw = cust.phones.firstOrNull()?.e164.orEmpty(),
                                    photoUrl = cust.primaryPhotoUrl
                                )
                                currentDestination = StudioDestination.CHATS
                            }
                        )
                    } else {
                        WorkspaceHubScreen(
                            state = state,
                            onOpenAiStudio = openFullStudio,
                            onOpenDealsBoard = { viewModel.setDealsBoardOpen(true) },
                            onOpenSprintBoard = { viewModel.setSprintBoardOpen(true) },
                            onOpenNewDealModal = { viewModel.setDealModalOpen(true) },
                            onOpenNewTaskModal = { viewModel.openTaskModal("", TaskType.TASK) },
                            onOpenNewRoom = { viewModel.setNewRoomModalOpen(true) },
                            onOpenCreateStory = { viewModel.setCreateStoryModalOpen(true) },
                            onOpenSettings = { viewModel.setSettingsOpen(true) },
                            onSelectAiPersona = viewModel::setAiPersona,
                            onSelectTheme = viewModel::setThemeMode,
                            onCycleTaskStatus = viewModel::cycleTaskStatus,
                            onCycleDealStatus = viewModel::cycleDealStatus,
                            onTriggerParty = partyBurstAction,
                            onOpenCrm = { currentDestination = StudioDestination.CRM },
                            onOpenSmartInbox = { viewModel.setSmartInboxOpen(true) },
                            onOpenNotifications = { viewModel.setNotificationsCenterOpen(true) },
                            onOpenBotFather = { viewModel.setBotFatherOpen(true) },
                            onOpenAccountSwitcher = { viewModel.setAccountSwitcherOpen(true) },
                            onOpenIndianDialer = { viewModel.setIndianDialerOpen(true) },
                            onEditMyPhoto = {
                                viewModel.openPhotoEditor(
                                    PhotoEditTarget.AccountPhoto(
                                        accountId = state.activeAccountId,
                                        label = "My Profile Photo",
                                        initialUriString = state.currentUser.photoUrl
                                    )
                                )
                            },
                            onOpenSmartScanner = { viewModel.setSmartScannerOpen(true) },
                            onSaveAreaProfile = viewModel::updateUserAreaProfile,
                            onCreateRoleRoom = viewModel::createRoleAreaRoom,
                            onAddRoleStarterTasks = viewModel::addRoleStarterTasks,
                            onAddRoleStarterDeal = viewModel::addRoleStarterDeal,
                            onSendRoleTemplateToChat = viewModel::sendRoleTemplateToChat,
                            onTriggerFireblaze = { activateTheme -> viewModel.triggerFireblaze(activateTheme) },
                            onSendFireblazeToChat = { quote ->
                                val targetId = state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID
                                viewModel.sendExplicitTextMessage(targetId, quote)
                                viewModel.selectChat(targetId, openOnMobile = true)
                                currentDestination = StudioDestination.CHATS
                            },
                            onOpenRoleMaps = {
                                roleMapsInitialQuery = ""
                                showRoleMapsModal = true
                            },
                            onOpenReelCreator = { mode ->
                                reelCameraInitialMode = mode
                                showReelCameraModal = true
                            },
                            onUpdateSettings = viewModel::updateSettings,
                            onShowToast = { title, body -> viewModel.pushToast(title, body) },
                            onOpenLiveAiCall = { viewModel.setLiveAiCallOpen(true) },
                            onToggleDeepThinking = viewModel::toggleAiDeepThinking
                        )
                    }
                }

                // Persistent Studio Bottom Bar (hidden only when inside a mobile chat thread so composer gets full height)
                AnimatedVisibility(visible = mobileThread == null) {
                    StudioBottomBar(
                        current = currentDestination,
                        unreadCount = totalUnreadCount,
                        creationsCount = totalCreationsCount,
                        unviewedStoriesCount = unviewedStoriesCount,
                        offlineQueueCount = state.offlineQueue.size,
                        isGeneratingMedia = state.isGeneratingMedia,
                        onSelect = { dest ->
                            currentDestination = dest
                            if (dest != StudioDestination.CHATS) {
                                viewModel.closeMobileChat()
                            }
                        }
                    )
                }
            }
        }

        // Desktop Toast Notification Overlay
        DesktopToastOverlay(
            toasts = state.toastQueue,
            onDismiss = viewModel::dismissToast,
            modifier = Modifier.align(Alignment.TopEnd)
        )

        // Active Voice / Video Call Overlay
        AnimatedVisibility(
            visible = state.activeCall != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val overlayContext = androidx.compose.ui.platform.LocalContext.current
            state.activeCall?.let { call ->
                ActiveCallOverlay(
                    call = call,
                    onToggleMute = viewModel::toggleCallMute,
                    onToggleSpeaker = viewModel::toggleCallSpeaker,
                    onToggleCamera = viewModel::toggleCallCamera,
                    onToggleScreenShare = viewModel::toggleCallScreenShare,
                    onEndCall = viewModel::endCall,
                    onAcceptIncoming = viewModel::acceptIncomingCall,
                    onDeclineIncoming = viewModel::declineIncomingCall,
                    onCycleAudioRoute = viewModel::cycleAudioOutputRoute,
                    onFlipCamera = viewModel::toggleCallCameraFacing,
                    onToggleHold = viewModel::toggleCallHold,
                    onRequestVideoUpgrade = viewModel::requestVideoUpgrade,
                    onRespondVideoUpgrade = viewModel::respondVideoUpgrade,
                    onDowngradeVideo = viewModel::downgradeVideoToAudio,
                    onToggleKeypad = viewModel::toggleCallKeypad,
                    onPressDtmf = viewModel::pressDtmfDigit,
                    onAttemptIceRestart = viewModel::attemptIceRestart,
                    onCycleQuality = viewModel::cycleNetworkQuality,
                    onInspectPeerPhoto = viewModel::openPhotoLightbox,
                    onDialCarrierPhone = { phone ->
                        val ok = launchRealIndianCall(overlayContext, phone) { t, b -> viewModel.pushToast(t, b) }
                        if (ok) {
                            viewModel.logRealPhoneCall(
                                peerName = call.peerName,
                                e164Phone = phone,
                                customerId = call.customerId,
                                chatId = call.chatId
                            )
                        }
                    },
                    onAskAiDuringCall = { prompt, onPartial, onFinished ->
                        viewModel.requestLiveVoiceCallAi(
                            spokenRequest = prompt,
                            historyTurns = emptyList(),
                            onPartial = onPartial,
                            onFinished = onFinished
                        )
                    },
                    onSendAiReplyToChat = { reply ->
                        viewModel.sendExplicitTextMessage(call.chatId, reply)
                        viewModel.pushToast("Sent to Chat", "AI Co-Pilot note shared with ${call.peerName}")
                    }
                )
            }
        }

        // Tech Story Fullscreen Viewer
        AnimatedVisibility(
            visible = state.activeStoryId != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            state.activeStoryId?.let { storyId ->
                StoryViewerOverlay(
                    stories = state.stories,
                    activeStoryId = storyId,
                    members = state.members,
                    onSelectStory = viewModel::openStory,
                    onToggleLike = viewModel::toggleLikeStory,
                    onReplyStory = viewModel::replyToStory,
                    onShowToast = { t, b -> viewModel.pushToast(t, b) },
                    onClose = { viewModel.openStory(null) }
                )
            }
        }

        // 60fps Live Atmosphere FX Overlay (supports Aurora, Matrix, Starfield, Ripples, Bokeh, Fireblaze)
        LiveAtmosphereOverlay(
            atmosphereFx = state.settings.atmosphereFx,
            themeMode = state.settings.themeMode,
            animationLevel = state.settings.animationLevel
        )

        // 60fps Funny Emoji & Confetti Burst Overlay (Top Z-Order)
        CelebrationBurstOverlay(
            burstEvent = state.burstEvent,
            animationLevel = state.settings.animationLevel
        )
    }

    // --- Modal Sheets & Dialogs ---
    if (state.isChatInfoOpen && state.selectedThread != null) {
        val t = state.selectedThread!!
        ChatInfoDrawerSheet(
            thread = t,
            messages = state.messages,
            members = state.members,
            onDismiss = { viewModel.setChatInfoOpen(false) },
            onToggleMute = { viewModel.toggleMuteChat(t.id) },
            onTogglePin = { viewModel.togglePinChat(t.id) },
            onToggleArchive = { viewModel.toggleArchiveChat(t.id) },
            onSetWallpaper = { viewModel.setChatWallpaper(t.id, it) },
            onSetDisappearingMode = { viewModel.setDisappearingMode(t.id, it) },
            onToggleLockChat = { viewModel.toggleLockChat(t.id) },
            onSetSecretTimer = { sec -> viewModel.setSecretSelfDestructTimer(t.id, sec) },
            onClearChatHistory = { viewModel.clearChatHistory(t.id) },
            blockedUserIds = state.blockedUserIds,
            onToggleBlockUser = viewModel::toggleBlockUser,
            verifiedContactIds = state.verifiedContactIds,
            currentUserId = state.currentUser.id,
            onToggleVerifyContact = viewModel::toggleContactSecurityVerified,
            onInspectAttachment = viewModel::inspectAttachment,
            onEditMemberPhoto = { member ->
                viewModel.openPhotoEditor(
                    PhotoEditTarget.MemberPhoto(
                        memberId = member.id,
                        label = "${member.name} Photo",
                        initialUriString = member.photoUrl
                    )
                )
            },
            customers = state.customers,
            onDialMember = { member, matchedPhone ->
                viewModel.setChatInfoOpen(false)
                viewModel.setIndianDialerOpen(
                    open = true,
                    prefillPhone = matchedPhone.orEmpty(),
                    prefillName = member.name
                )
            }
        )
    }

    if (state.isFileVaultOpen) {
        FileVaultSheet(
            attachments = state.allVaultAttachments,
            onDismiss = { viewModel.setFileVaultOpen(false) },
            onIngestUrisToChat = viewModel::ingestUris,
            onInspectAttachment = viewModel::inspectAttachment
        )
    }

    if (state.isSprintBoardOpen) {
        SprintTicketBoardSheet(
            tasks = state.allTasks,
            members = state.members,
            onDismiss = { viewModel.setSprintBoardOpen(false) },
            onCycleStatus = viewModel::cycleTaskStatus,
            onOpenNewTaskModal = {
                viewModel.setSprintBoardOpen(false)
                viewModel.openTaskModal("", TaskType.TASK)
            }
        )
    }

    if (state.isDealsBoardOpen) {
        DealsBoardSheet(
            deals = state.allDeals,
            onDismiss = { viewModel.setDealsBoardOpen(false) },
            onCycleStatus = viewModel::cycleDealStatus,
            onOpenNewDealModal = {
                viewModel.setDealsBoardOpen(false)
                viewModel.setDealModalOpen(true)
            }
        )
    }

    if (state.isSettingsOpen) {
        SettingsAndAdminSheet(
            state = state,
            onDismiss = { viewModel.setSettingsOpen(false) },
            onSelectTheme = viewModel::setThemeMode,
            onSelectTexture = viewModel::setTextureStyle,
            onSelectAnimation = viewModel::setAnimationLevel,
            onSelectLayoutMode = viewModel::setLayoutPreviewMode,
            onSelectUserFocusMode = viewModel::setUserFocusMode,
            onSelectAiPersona = viewModel::setAiPersona,
            onToggleStories = { show -> viewModel.updateSettings { it.copy(showStoriesBar = show) } },
            onToggleDesktopToast = { en -> viewModel.updateSettings { it.copy(desktopToastEnabled = en) } },
            onToggleReadReceipts = { en -> viewModel.updateSettings { it.copy(readReceiptsEnabled = en) } },
            onToggleTyping = { en -> viewModel.updateSettings { it.copy(typingIndicatorsEnabled = en) } },
            onUnlockAdmin = viewModel::unlockAdmin,
            onLockAdmin = viewModel::lockAdmin,
            onCreateChannel = { name, topic ->
                viewModel.createNewRoomOrContact(name, topic, ChatType.TECH_CHANNEL)
            },
            onAddMember = { name, role ->
                viewModel.createNewRoomOrContact(name, "", ChatType.DIRECT, contactRole = role)
            },
            onUpdateAdminPin = viewModel::updateAdminPin,
            onResetWorkspace = viewModel::resetToFreshWorkspace,
            onSelectLanguage = viewModel::setLanguage,
            onToggleAppLock = viewModel::toggleAppLock,
            onToggleLiveSimulation = { en -> viewModel.updateSettings { it.copy(liveSimulationEnabled = en) } },
            onOpenAccountSwitcher = { viewModel.setAccountSwitcherOpen(true) },
            onToggleBlockUser = viewModel::toggleBlockUser,
            onEditMyPhoto = {
                viewModel.openPhotoEditor(
                    PhotoEditTarget.AccountPhoto(
                        accountId = state.activeAccountId,
                        label = "My Profile Photo",
                        initialUriString = state.currentUser.photoUrl
                    )
                )
            },
            onUpdateAppLockPin = viewModel::updateAppLockPin,
            onExportFullBackup = {
                val (fileName, json) = viewModel.buildFullWorkspaceBackupJson()
                pendingTextExport = fileName to json
                textExportLauncher.launch(fileName)
            },
            onImportFullBackup = {
                backupImportLauncher.launch(arrayOf("application/json", "*/*"))
            },
            onUpdateSettings = viewModel::updateSettings,
            onUpdateTwoStep = viewModel::updateTwoStepVerification,
            onLockAppNow = viewModel::lockAppNow,
            onRevokeLinkedSession = viewModel::revokeLinkedSession,
            onLogoutOtherLinkedSessions = viewModel::logoutOtherLinkedSessions
        )
    }

    if (state.showAiMediaModal) {
        val activeChatId = state.selectedChatId
        if (activeChatId != null) {
            AiMediaStudioDialog(
                initialTab = state.aiMediaInitialTab,
                initialReferenceUri = state.aiMediaInitialReferenceUri,
                isGenerating = state.isGeneratingMedia,
                progressLabel = state.mediaProgressLabel,
                errorBanner = state.aiErrorBanner,
                onDismissError = viewModel::clearAiError,
                onDismiss = viewModel::closeAiMediaModal,
                onGeneratePhoto = { prompt, style, aspect, refUri, imageSize, modelChoice ->
                    viewModel.generateAiPhotoToChat(activeChatId, prompt, style, aspect, refUri, imageSize, modelChoice)
                },
                onGenerateVideoReel = { prompt, style, aspect, sceneCount, secondsPerScene, modelChoice ->
                    viewModel.generateAiVideoReelToChat(activeChatId, prompt, style, aspect, sceneCount, secondsPerScene, modelChoice)
                }
            )
        }
    }

    if (state.showDealModal) {
        val activeChatId = state.selectedChatId
        if (activeChatId != null) {
            DealProposalComposerDialog(
                isAiGenerating = state.isAiGenerating,
                onDismiss = { viewModel.setDealModalOpen(false) },
                onGenerateAiDeal = { idea, hint, client ->
                    viewModel.generateAiDealProposal(activeChatId, idea, hint, client)
                },
                onCreateManualDeal = { title, summary, budget, weeks, client ->
                    viewModel.createManualDeal(activeChatId, title, summary, budget, weeks, client)
                }
            )
        }
    }

    if (state.showNewRoomModal) {
        NewRoomOrContactDialog(
            onDismiss = { viewModel.setNewRoomModalOpen(false) },
            onCreate = viewModel::createNewRoomOrContact
        )
    }

    if (state.showLiveAiCallSheet) {
        val targetId = state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID
        val targetTitle = state.threads.firstOrNull { it.id == targetId }?.title ?: "Sangam AI"
        val areaProfile = state.settings.userAreaProfile
        val roleTitle = areaProfile.customRoleTitle.ifBlank { com.example.model.UniversalCatalog.roleById(areaProfile.primaryRoleId).title }
        com.example.ui.components.LiveAiCallModal(
            persona = state.settings.aiPersona,
            roleSummary = "$roleTitle • ${areaProfile.shortArea}",
            deepThinkingEnabled = state.settings.aiDeepThinkingEnabled,
            targetChatTitle = targetTitle,
            onToggleDeepThinking = viewModel::toggleAiDeepThinking,
            onAskVoiceAi = viewModel::requestLiveVoiceCallAi,
            onSendToChat = { reply ->
                viewModel.sendExplicitTextMessage(targetId, reply)
            },
            onExecuteAction = executeSuperAiAction,
            onShowToast = { title, body -> viewModel.pushToast(title, body) },
            onDismiss = { viewModel.setLiveAiCallOpen(false) }
        )
    }

    val otpGateContext = androidx.compose.ui.platform.LocalContext.current
    var isStrictOtpVerified by remember {
        mutableStateOf(com.example.ui.components.OtpGateStore.isVerified(otpGateContext))
    }

    if (!isStrictOtpVerified) {
        com.example.ui.components.StrictOtpEntryGateDialog(
            onVerified = {
                isStrictOtpVerified = true
                viewModel.pushToast("Verified", "Welcome to Sangam! OTP verified.")
            }
        )
    } else if (!state.settings.onboardingCompleted) {
        WorkspaceOnboardingDialog(
            onComplete = viewModel::completeOnboarding
        )
    }

    state.inspectedAttachment?.let { item ->
        FileAndFolderPreviewModal(
            item = item,
            onDismiss = { viewModel.inspectAttachment(null) },
            onExportToUri = viewModel::exportAttachment,
            onCopiedToast = { msg -> viewModel.pushToast("Clipboard", msg) },
            onRemixImage = if (com.example.utils.FileInspector.isImagePreviewable(item.extension)) {
                {
                    viewModel.inspectAttachment(null)
                    viewModel.openRemixForAttachment(item)
                }
            } else null
        )
    }

    if (state.showSnippetModal) {
        val activeChatId = state.selectedChatId
        if (activeChatId != null) {
            CodeSnippetComposerDialog(
                onDismiss = { viewModel.setSnippetModalOpen(false) },
                onSend = { title, lang, code ->
                    viewModel.sendCodeSnippet(activeChatId, title, lang, code)
                }
            )
        }
    }

    if (state.showTaskModal) {
        val activeChatId = state.selectedChatId
        if (activeChatId != null) {
            TaskComposerDialog(
                initialTitle = state.taskPrefillTitle,
                initialType = state.taskPrefillType,
                members = state.members,
                onDismiss = viewModel::closeTaskModal,
                onCreate = { title, desc, type, priority, assigneeId ->
                    viewModel.createTaskMessage(activeChatId, title, desc, type, priority, assigneeId)
                }
            )
        }
    }

    if (state.showPollModal) {
        val activeChatId = state.selectedChatId
        if (activeChatId != null) {
            PollComposerDialog(
                onDismiss = { viewModel.setPollModalOpen(false) },
                onCreate = { q, opts -> viewModel.sendPoll(activeChatId, q, opts) }
            )
        }
    }

    if (state.forwardingMessage != null) {
        ForwardMessageDialog(
            threads = state.threads,
            onDismiss = { viewModel.openForwardPicker(null) },
            onForwardTo = viewModel::forwardMessageToChat
        )
    }

    if (state.showCreateStoryModal) {
        CreateStoryDialog(
            onDismiss = { viewModel.setCreateStoryModalOpen(false) },
            onPublish = viewModel::addStoryWithPhoto
        )
    }

    if (state.isQuickSearchOpen) {
        QuickCommandJumpDialog(
            state = state,
            onDismiss = { viewModel.setQuickSearchOpen(false) },
            onSelectChat = { id ->
                viewModel.selectChat(id, openOnMobile = true)
                viewModel.setQuickSearchOpen(false)
            }
        )
    }

    state.activeLightboxPhoto?.let { photoItem ->
        PhotoLightboxDialog(
            item = photoItem,
            onDismiss = { viewModel.openPhotoLightbox(null) },
            onSaveOrShare = { item ->
                val safeName = item.title.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "photo" }
                val meta = "Title: ${item.title}\nDimensions: ${item.dimensions}\nMIME: ${item.mimeType}\nURL: ${item.photoUrl ?: "Initials Fallback"}"
                pendingTextExport = "${safeName}_photo_meta.txt" to meta
                textExportLauncher.launch("${safeName}_photo_meta.txt")
            },
            onCopiedToast = { msg -> viewModel.pushToast("Clipboard", msg) },
            onEditPhoto = {
                viewModel.openPhotoLightbox(null)
                viewModel.openPhotoEditor(
                    PhotoEditTarget.CallbackPhoto(
                        label = "Edit ${photoItem.title}",
                        initialUriString = photoItem.photoUrl,
                        onPhotoSaved = { editedUri ->
                            viewModel.openPhotoLightbox(
                                photoItem.copy(photoUrl = editedUri)
                            )
                            viewModel.pushToast("Photo Edited", "Saved edited copy")
                        }
                    )
                )
            }
        )
    }

    state.revisionHistoryMessage?.let { revMsg ->
        MessageRevisionHistoryDialog(
            message = revMsg,
            onDismiss = { viewModel.openRevisionHistory(null) }
        )
    }

    // --- TriConnect Super-App Modals ---
    if (state.showNotificationsCenter) {
        UnifiedNotificationsSheet(
            notifications = state.notifications,
            onDismiss = { viewModel.setNotificationsCenterOpen(false) },
            onMarkRead = viewModel::markNotificationRead,
            onMarkAllRead = viewModel::markAllNotificationsRead,
            onOpenTargetChat = { id ->
                viewModel.selectChat(id, openOnMobile = true)
                currentDestination = StudioDestination.CHATS
            }
        )
    }

    if (state.showSmartInboxSheet) {
        SmartInboxSheet(
            state = state,
            onDismiss = { viewModel.setSmartInboxOpen(false) },
            onQuickReply = viewModel::quickReplyFromSmartInbox,
            onOpenChat = { id ->
                viewModel.selectChat(id, openOnMobile = true)
                currentDestination = StudioDestination.CHATS
            },
            onStartCall = { chatId -> viewModel.startCall(chatId, isVideo = false) }
        )
    }

    if (state.showBotFatherSheet) {
        BotFatherAndMiniAppsSheet(
            state = state,
            onDismiss = { viewModel.setBotFatherOpen(false) },
            onRunBotCommand = viewModel::runBotFatherCommand,
            onAddNote = viewModel::addMiniNote,
            onDeleteNote = viewModel::deleteMiniNote,
            onSendQuoteToChat = viewModel::sendGstUpiQuoteToActiveChat,
            onToast = { t, b -> viewModel.pushToast(t, b) }
        )
    }

    if (state.showInsightsSheet) {
        SnapgramInsightsAndHighlightsSheet(
            state = state,
            onDismiss = { viewModel.setInsightsOpen(false) },
            onAddHighlight = viewModel::addSnapgramHighlight
        )
    }

    if (state.showAccountSwitcherSheet) {
        AccountSwitcherDialog(
            state = state,
            onDismiss = { viewModel.setAccountSwitcherOpen(false) },
            onSelectAccount = viewModel::switchAccount,
            onLockAppNow = viewModel::lockAppNow,
            onEditAccountPhoto = { accId ->
                val acc = state.accounts.firstOrNull { it.id == accId }
                viewModel.openPhotoEditor(
                    PhotoEditTarget.AccountPhoto(
                        accountId = accId,
                        label = "${acc?.name ?: "Account"} Photo",
                        initialUriString = acc?.photoUrl
                    )
                )
            }
        )
    }

    if (state.isAppLockedScreenVisible) {
        AppLockPinOverlay(
            onUnlockWithPin = viewModel::unlockAppWithPin,
            onBiometricUnlock = viewModel::unlockAppBiometric,
            twoStepEnabled = state.settings.twoStepEnabled && state.settings.twoStepPinHash.isNotBlank(),
            onVerifyPrimaryPinOnly = viewModel::verifyAppLockPinOnly,
            onVerifyTwoStepPin = viewModel::verifyTwoStepPin,
            lockoutUntilMs = state.settings.pinLockoutUntilMs
        )
    }

    // --- Indian (+91) Phone Dialer & Real Calling Sheet ---
    if (state.showIndianDialerSheet) {
        val quickDialContacts = remember(state.customers) {
            state.customers.mapNotNull { cust ->
                val phone = cust.phones.firstOrNull()?.e164 ?: return@mapNotNull null
                QuickDialContact(
                    name = cust.displayName,
                    e164Phone = phone,
                    company = cust.companyName,
                    photoUrl = cust.primaryPhotoUrl
                )
            }
        }
        IndianPhoneDialerSheet(
            initialPhone = state.indianDialerPrefillPhone,
            initialName = state.indianDialerPrefillName,
            quickContacts = quickDialContacts,
            onDismiss = { viewModel.setIndianDialerOpen(false) },
            onSaveIndianContact = viewModel::addIndianNumberAndContact,
            onLogRealCall = { name, e164 ->
                viewModel.logRealPhoneCall(peerName = name, e164Phone = e164)
            },
            onStartVoipCall = { _, e164 ->
                val chatId = state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID
                viewModel.startCall(
                    chatId = chatId,
                    isVideo = false,
                    channel = CallChannel.WHATSAPP_VOIP,
                    peerPhoneOrHandle = e164
                )
            },
            onStartInAppChat = { name, e164, photoUrl ->
                viewModel.openOrStartDirectChatWithPerson(
                    name = name,
                    subtitle = e164,
                    phoneRaw = e164,
                    photoUrl = photoUrl
                )
                currentDestination = StudioDestination.CHATS
            },
            onImportDeviceContacts = viewModel::importDeviceContacts,
            onToast = { t, b -> viewModel.pushToast(t, b) }
        )
    }

    // --- Global Photo Add & Edit Modal ---
    state.activePhotoEditTarget?.let { target ->
        PhotoAddAndEditModal(
            title = target.label,
            initialUriString = target.initialUriString,
            onDismiss = { viewModel.openPhotoEditor(null) },
            onApplyPhoto = { newUri -> viewModel.applyEditedPhoto(target, newUri) }
        )
    }

    // --- CameraX + Bundled ML Kit Smart Lens Scanner Sheet ---
    if (state.showSmartScannerSheet) {
        SmartCameraScannerSheet(
            onDismiss = { viewModel.setSmartScannerOpen(false) },
            onSendResultToChat = { text ->
                viewModel.sendScannerResultToActiveChat(text)
                viewModel.setSmartScannerOpen(false)
                currentDestination = StudioDestination.CHATS
            },
            onDialPhone = { phone ->
                viewModel.setSmartScannerOpen(false)
                viewModel.setIndianDialerOpen(open = true, prefillPhone = phone, prefillName = "Scanned Contact")
            },
            onSaveIndianContact = { name, phone ->
                viewModel.addIndianNumberAndContact(name = name, rawPhone = phone)
            },
            onToast = { t, b -> viewModel.pushToast(t, b) },
            onOpenReelCamera = {
                reelCameraInitialMode = 0
                showReelCameraModal = true
            }
        )
    }

    // --- Camera & Gallery Reel Creator / Editor Modal ---
    if (showReelCameraModal) {
        ReelCameraAndEditorModal(
            threads = state.threads,
            defaultChatId = state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID,
            initialMode = reelCameraInitialMode,
            onDismiss = { showReelCameraModal = false },
            onGenerateAiCaption = viewModel::generateSocialCaptionWithAi,
            onPublishReel = { reel, caption, targetChatId ->
                viewModel.publishCustomReel(reel, caption, targetChatId)
                showReelCameraModal = false
                currentDestination = StudioDestination.FEED
            },
            onToast = { t, b -> viewModel.pushToast(t, b) }
        )
    }

    // --- Google Maps Role Finder Modal (All Roles • Any Area) ---
    if (showRoleMapsModal) {
        RoleGoogleMapsModal(
            areaProfile = state.settings.userAreaProfile,
            initialQuery = roleMapsInitialQuery,
            onDismiss = { showRoleMapsModal = false },
            onSharePinToChat = { pinText ->
                val targetChatId = state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID
                viewModel.sendExplicitTextMessage(targetChatId, pinText)
                showRoleMapsModal = false
                viewModel.selectChat(targetChatId, openOnMobile = true)
                currentDestination = StudioDestination.CHATS
            },
            onDialPhone = { phone ->
                showRoleMapsModal = false
                viewModel.setIndianDialerOpen(open = true, prefillPhone = phone)
            },
            onToast = { t, b -> viewModel.pushToast(t, b) }
        )
    }
    } // end CompositionLocalProvider(LocalAppStrings)
}

@Composable
private fun QuickCommandJumpDialog(
    state: WorkspaceUiState,
    onDismiss: () -> Unit,
    onSelectChat: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    var query by remember { mutableStateOf("") }
    val matched = remember(query, state.threads) {
        val q = query.trim().lowercase()
        state.threads.filter { q.isEmpty() || it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quick Jump (Ctrl+K)", style = MaterialTheme.typography.titleMedium, color = palette.primary)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Type channel or teammate name…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(matched, key = { it.id }) { t ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectChat(t.id) },
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surfaceElevated
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(t.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(t.subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageRevisionHistoryDialog(
    message: ChatMessage,
    onDismiss: () -> Unit
) {
    val palette = LocalPulsePalette.current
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.History, null, tint = palette.primary)
                        Text(
                            text = "Edit Revision History",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close", tint = palette.textMuted)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "CURRENT (${message.timestampLabel})",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = palette.primary
                        )
                        Text(message.text, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    }
                }
                if (message.editHistory.isEmpty()) {
                    Text(
                        text = "No prior edit revisions recorded for this message.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(message.editHistory.reversed()) { rev ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${rev.editedAtIst} • ${rev.editedAtUtc}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = palette.textMuted
                                    )
                                    Text(rev.previousText, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
