package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiAspectChoice
import com.example.ai.AiImageModelChoice
import com.example.ai.AiVideoComposer
import com.example.ai.AiVisualStyle
import com.example.ai.DharmAiPersona
import com.example.ai.DharmAiRepository
import com.example.ai.SuperWorkAssistResult
import com.example.data.CrmStarterData
import com.example.data.DharmStarterData
import com.example.data.PersistedWorkspaceSnapshot
import com.example.data.WorkspacePersistence
import com.example.model.*
import com.example.ui.components.LightboxPhotoItem
import com.example.ui.components.PhotoEditTarget
import com.example.ui.theme.AnimationLevel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.FunnyBurstEvent
import com.example.ui.theme.LayoutPreviewMode
import com.example.ui.theme.WallpaperTexture
import com.example.utils.AppLanguage
import com.example.utils.FileInspector
import com.example.utils.PhoneAndValidationUtils
import com.example.utils.RichTextFormatter
import com.example.utils.SecurityUtils
import com.example.utils.VoiceRecorderPlayer
import com.google.firebase.ai.type.ImageSize
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

data class WorkspaceUiState(
    val settings: WorkspaceSettings = WorkspaceSettings(),
    val members: List<TeamMember> = DharmStarterData.initialMembers,
    val threads: List<ChatThread> = DharmStarterData.initialThreads,
    val messages: List<ChatMessage> = DharmStarterData.initialMessages,
    val stories: List<TechStory> = DharmStarterData.initialStories,
    val selectedChatId: String? = DharmStarterData.DHARM_AI_CHAT_ID,
    val mobileOpenChatId: String? = null,
    val searchQuery: String = "",
    val inChatSearchQuery: String = "",
    val isInChatSearchOpen: Boolean = false,
    val activeFilter: ChatFilter = ChatFilter.ALL,
    val stagedAttachments: List<AttachmentItem> = emptyList(),
    val replyToMessage: ChatMessage? = null,
    val editingMessage: ChatMessage? = null,
    val forwardingMessage: ChatMessage? = null,
    val inspectedAttachment: AttachmentItem? = null,
    val isRecordingVoice: Boolean = false,
    val recordingSeconds: Int = 0,
    val recordingWaveform: List<Float> = emptyList(),
    val playingVoiceMessageId: String? = null,
    val voicePlaybackProgress: Float = 0f,
    val voicePlaybackSpeed: Float = 1.0f,
    val activeCall: ActiveCallState? = null,
    val activeStoryId: String? = null,
    val isChatInfoOpen: Boolean = false,
    val isFileVaultOpen: Boolean = false,
    val isSprintBoardOpen: Boolean = false,
    val isDealsBoardOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isAdminUnlocked: Boolean = false,
    val isQuickSearchOpen: Boolean = false,
    val showSnippetModal: Boolean = false,
    val showPollModal: Boolean = false,
    val showTaskModal: Boolean = false,
    val showDealModal: Boolean = false,
    val showNewRoomModal: Boolean = false,
    val taskPrefillTitle: String = "",
    val taskPrefillType: TaskType = TaskType.TASK,
    val showCreateStoryModal: Boolean = false,
    val showAiMediaModal: Boolean = false,
    val aiMediaInitialTab: Int = 0,
    val aiMediaInitialReferenceUri: Uri? = null,
    val isAiGenerating: Boolean = false,
    val isGeneratingMedia: Boolean = false,
    val mediaProgressLabel: String? = null,
    val aiErrorBanner: String? = null,
    val canRetryLastMedia: Boolean = false,
    val burstEvent: FunnyBurstEvent? = null,
    val toastQueue: List<ToastNotification> = emptyList(),
    val customers: List<UnifiedCustomer> = CrmStarterData.initialCustomers,
    val selectedCustomerId: String? = CrmStarterData.initialCustomers.firstOrNull()?.id,
    val callRecords: List<CallRecord> = CrmStarterData.initialCallRecords,
    val auditLogs: List<AuditLogEntry> = CrmStarterData.initialAuditLogs,
    val offlineQueue: List<OfflineQueueItem> = emptyList(),
    val waTemplates: List<WhatsAppTemplate> = CrmStarterData.initialTemplates,
    val commentToDmRules: List<CommentToDmRule> = CrmStarterData.initialCommentToDmRules,
    val telegramWebhook: TelegramWebhookConfig = TelegramWebhookConfig(),
    val activeLightboxPhoto: LightboxPhotoItem? = null,
    val revisionHistoryMessage: ChatMessage? = null,
    val debouncedSearchQuery: String = "",
    val notifications: List<AppNotificationItem> = CrmStarterData.initialNotifications,
    val accounts: List<AccountProfile> = CrmStarterData.initialAccounts,
    val activeAccountId: String = CrmStarterData.initialAccounts.first().id,
    val skygramBots: List<SkygramBotItem> = CrmStarterData.initialBots,
    val highlights: List<SnapgramHighlight> = CrmStarterData.initialHighlights,
    val miniNotes: List<MiniAppNoteItem> = CrmStarterData.initialMiniNotes,
    val smartReplies: List<String> = emptyList(),
    val isLoadingSmartReplies: Boolean = false,
    val translatedMessages: Map<String, String> = emptyMap(),
    val isAppLockedScreenVisible: Boolean = false,
    val showNotificationsCenter: Boolean = false,
    val showSmartInboxSheet: Boolean = false,
    val showBotFatherSheet: Boolean = false,
    val showAccountSwitcherSheet: Boolean = false,
    val showInsightsSheet: Boolean = false,
    val blockedUserIds: List<String> = emptyList(),
    val verifiedContactIds: List<String> = emptyList(),
    val linkedSessions: List<LinkedDeviceSession> = listOf(
        LinkedDeviceSession(
            id = "sess_this_device",
            deviceName = "This Android Phone",
            platform = "Sangam Android App",
            locationLabel = "Active device",
            lastActiveLabel = "Online now",
            isCurrentDevice = true
        ),
        LinkedDeviceSession(
            id = "sess_web_companion",
            deviceName = "Sangam Web Companion",
            platform = "Browser Session",
            locationLabel = "Synced via Firebase",
            lastActiveLabel = "Ready to link",
            isCurrentDevice = false
        )
    ),
    val showIndianDialerSheet: Boolean = false,
    val indianDialerPrefillPhone: String = "",
    val indianDialerPrefillName: String = "",
    val activePhotoEditTarget: PhotoEditTarget? = null,
    val showSmartScannerSheet: Boolean = false,
    val pendingDelayedSend: PendingDelayedSend? = null,
    val visionAnalysisResult: String? = null,
    val aiToneRewriteResult: String? = null,
    val superWorkResult: SuperWorkAssistResult? = null,
    val showLiveAiCallSheet: Boolean = false,
    val isNetworkOnline: Boolean = true
) {
    val activeAccount: AccountProfile
        get() = accounts.firstOrNull { it.id == activeAccountId } ?: accounts.first()

    val unreadNotificationsCount: Int
        get() = notifications.count { !it.isRead }

    val currentUser: TeamMember
        get() = members.firstOrNull { it.id == DharmStarterData.CURRENT_USER_ID }
            ?: members.first()

    val selectedThread: ChatThread?
        get() = threads.firstOrNull { it.id == selectedChatId }

    val allVaultAttachments: List<AttachmentItem>
        get() = messages
            .filter { !it.deletedForMe && !it.deletedForEveryone }
            .flatMap { msg ->
                val threadTitle = threads.firstOrNull { it.id == msg.chatId }?.title ?: ""
                val sender = members.firstOrNull { it.id == msg.senderId }?.name ?: "Member"
                msg.attachments.map { att ->
                    att.copy(senderName = sender, chatTitle = threadTitle)
                }
            }

    val allTasks: List<TaskCardPayload>
        get() = messages
            .filter { !it.deletedForMe && !it.deletedForEveryone }
            .mapNotNull { it.taskCard }

    val allDeals: List<DealProposalPayload>
        get() = messages
            .filter { !it.deletedForMe && !it.deletedForEveryone }
            .mapNotNull { it.dealProposal }
}

class WorkspaceViewModel(application: Application) : AndroidViewModel(application) {

    private val persistence = WorkspacePersistence(application)
    private val aiRepository = DharmAiRepository()
    val voiceEngine = VoiceRecorderPlayer(application)

    private val _uiState = MutableStateFlow(WorkspaceUiState())
    val uiState: StateFlow<WorkspaceUiState> = _uiState.asStateFlow()

    private var recordingJob: Job? = null
    private var playbackJob: Job? = null
    private var callTimerJob: Job? = null
    private var persistJob: Job? = null
    private var searchDebounceJob: Job? = null
    private var liveSimulationJob: Job? = null
    private var lastMediaRetryAction: (() -> Unit)? = null
    private var lastBackgroundAtMs: Long = 0L
    private val burstCounter = AtomicLong(1L)

    data class CloudCallCallbacks(
        val onAccept: (callId: String) -> Unit = {},
        val onDecline: (callId: String) -> Unit = {},
        val onEnd: (callId: String) -> Unit = {},
        val onIceRestart: (callId: String) -> Unit = {}
    )

    private var activeCloudCallbacks: CloudCallCallbacks? = null
    private var connectivityManager: android.net.ConnectivityManager? = null
    private var networkCallback: android.net.ConnectivityManager.NetworkCallback? = null

    init {
        registerConnectivityObserver()
        viewModelScope.launch {
            val savedSettings = persistence.loadSettings()
            val savedSnapshot = persistence.loadWorkspaceSnapshot()
            _uiState.update { state ->
                if (savedSnapshot != null) {
                    val restoredAccounts = savedSnapshot.accounts.ifEmpty { CrmStarterData.initialAccounts }
                    val restoredActiveId = savedSnapshot.activeAccountId?.takeIf { id -> restoredAccounts.any { it.id == id } }
                        ?: restoredAccounts.first().id
                    state.copy(
                        settings = savedSettings,
                        isAppLockedScreenVisible = savedSettings.appLockEnabled,
                        members = savedSnapshot.members,
                        threads = savedSnapshot.threads,
                        messages = savedSnapshot.messages,
                        stories = savedSnapshot.stories,
                        customers = savedSnapshot.customers.ifEmpty { CrmStarterData.initialCustomers },
                        selectedCustomerId = savedSnapshot.customers.firstOrNull()?.id ?: state.selectedCustomerId,
                        callRecords = savedSnapshot.callRecords.ifEmpty { CrmStarterData.initialCallRecords },
                        auditLogs = savedSnapshot.auditLogs.ifEmpty { CrmStarterData.initialAuditLogs },
                        offlineQueue = savedSnapshot.offlineQueue,
                        commentToDmRules = savedSnapshot.commentToDmRules.ifEmpty { CrmStarterData.initialCommentToDmRules },
                        telegramWebhook = savedSnapshot.telegramWebhook,
                        accounts = restoredAccounts,
                        activeAccountId = restoredActiveId,
                        skygramBots = savedSnapshot.skygramBots.ifEmpty { CrmStarterData.initialBots },
                        highlights = savedSnapshot.highlights.ifEmpty { CrmStarterData.initialHighlights },
                        miniNotes = savedSnapshot.miniNotes.ifEmpty { CrmStarterData.initialMiniNotes },
                        blockedUserIds = savedSnapshot.blockedUserIds,
                        verifiedContactIds = savedSnapshot.verifiedContactIds,
                        linkedSessions = savedSnapshot.linkedSessions.ifEmpty { state.linkedSessions },
                        selectedChatId = savedSnapshot.threads.firstOrNull()?.id ?: DharmStarterData.DHARM_AI_CHAT_ID
                    )
                } else {
                    state.copy(
                        settings = savedSettings,
                        isAppLockedScreenVisible = savedSettings.appLockEnabled
                    )
                }
            }
            startLiveSimulationLoop()
        }
    }

    private fun registerConnectivityObserver() {
        runCatching {
            val cm = getApplication<Application>().getSystemService(android.net.ConnectivityManager::class.java)
                ?: return
            connectivityManager = cm
            val activeCaps = cm.getNetworkCapabilities(cm.activeNetwork)
            val initiallyOnline = activeCaps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            _uiState.update { it.copy(isNetworkOnline = initiallyOnline) }
            val cb = object : android.net.ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: android.net.Network) {
                    _uiState.update { it.copy(isNetworkOnline = true) }
                    if (!_uiState.value.settings.simulateOffline && _uiState.value.offlineQueue.isNotEmpty()) {
                        syncOfflineQueue()
                    }
                }
                override fun onLost(network: android.net.Network) {
                    val stillOnline = runCatching {
                        cm.getNetworkCapabilities(cm.activeNetwork)
                            ?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                    }.getOrDefault(false)
                    _uiState.update { it.copy(isNetworkOnline = stillOnline) }
                }
            }
            networkCallback = cb
            cm.registerDefaultNetworkCallback(cb)
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkCallback?.let { cb ->
            runCatching { connectivityManager?.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        callTimerJob?.cancel()
        searchDebounceJob?.cancel()
        liveSimulationJob?.cancel()
        recordingJob?.cancel()
        playbackJob?.cancel()
        voiceEngine.stopPlayback()
        voiceEngine.cancelRecording()
    }

    private fun scheduleSnapshotSave() {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(350)
            val s = _uiState.value
            persistence.saveWorkspaceSnapshot(
                PersistedWorkspaceSnapshot(
                    members = s.members,
                    threads = s.threads,
                    messages = s.messages,
                    stories = s.stories,
                    customers = s.customers,
                    callRecords = s.callRecords,
                    auditLogs = s.auditLogs,
                    offlineQueue = s.offlineQueue,
                    commentToDmRules = s.commentToDmRules,
                    telegramWebhook = s.telegramWebhook,
                    accounts = s.accounts,
                    activeAccountId = s.activeAccountId,
                    skygramBots = s.skygramBots,
                    highlights = s.highlights,
                    miniNotes = s.miniNotes,
                    blockedUserIds = s.blockedUserIds,
                    verifiedContactIds = s.verifiedContactIds,
                    linkedSessions = s.linkedSessions
                )
            )
        }
    }

    private fun appendAudit(
        channel: String,
        entityId: String,
        actionType: String,
        oldValue: String,
        newValue: String,
        status: String = "SUCCESS"
    ) {
        val now = System.currentTimeMillis()
        val entry = AuditLogEntry(
            id = "aud_${UUID.randomUUID().toString().take(8)}",
            utcTimestamp = PhoneAndValidationUtils.utcTimestampNow(now),
            istTimestamp = PhoneAndValidationUtils.istTimestampNow(now),
            actorName = _uiState.value.currentUser.name,
            channel = channel,
            entityId = entityId,
            actionType = actionType,
            oldValue = oldValue,
            newValue = newValue,
            status = status
        )
        _uiState.update { state ->
            state.copy(auditLogs = (listOf(entry) + state.auditLogs).take(300))
        }
    }

    private fun currentTimeLabel(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    fun pushToast(title: String, body: String, accentHex: Long = 0xFF10F0A8) {
        if (!_uiState.value.settings.desktopToastEnabled) return
        val toast = ToastNotification(
            id = "toast_${UUID.randomUUID().toString().take(6)}",
            title = title,
            body = body,
            accentHex = accentHex
        )
        _uiState.update { state ->
            state.copy(toastQueue = (state.toastQueue + toast).takeLast(2))
        }
        viewModelScope.launch {
            delay(3200)
            _uiState.update { state ->
                state.copy(toastQueue = state.toastQueue.filterNot { it.id == toast.id })
            }
        }
    }

    fun dismissToast(id: String) {
        _uiState.update { state ->
            state.copy(toastQueue = state.toastQueue.filterNot { it.id == id })
        }
    }

    fun clearAiError() {
        _uiState.update { it.copy(aiErrorBanner = null) }
    }

    fun triggerBurst(
        emojis: List<String> = listOf("🎉", "✨", "⚡", "😂", "🚀", "🔥"),
        intense: Boolean = false
    ) {
        _uiState.update {
            it.copy(
                burstEvent = FunnyBurstEvent(
                    id = burstCounter.incrementAndGet(),
                    emojis = emojis,
                    intense = intense
                )
            )
        }
    }

    fun triggerFireblaze(activateTheme: Boolean = false) {
        if (activateTheme) {
            setThemeMode(AppThemeMode.FIREBLAZE)
        }
        triggerBurst(
            emojis = listOf("🔥", "🌋", "⚡", "✨", "🧡", "💥"),
            intense = true
        )
        pushToast(
            "Fireblaze Ignited 🔥",
            if (activateTheme) "Fireblaze ember theme & particles active!" else "Ember wave unleashed!",
            0xFFFF5722
        )
    }

    // --- Real-Life Workspace Onboarding & Profile ---
    fun completeOnboarding(
        ownerName: String,
        role: MemberRole,
        companyName: String,
        workspaceName: String,
        adminPin: String,
        focusMode: UserFocusMode = UserFocusMode.ALL_IN_ONE
    ) {
        val cleanName = ownerName.trim().ifEmpty { "Friend" }
        val cleanCompany = companyName.trim().ifEmpty { "Sangam" }
        val cleanWorkspace = workspaceName.trim().ifEmpty { if (focusMode == UserFocusMode.NORMAL_USER) "$cleanName's Sangam" else "$cleanCompany Hub" }
        val cleanPin = adminPin.trim().takeIf { it.length >= 4 } ?: "1234"
        val initials = cleanName.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")
            .ifEmpty { cleanName.take(2).uppercase() }

        _uiState.update { state ->
            val updatedMembers = state.members.map { m ->
                if (m.id == DharmStarterData.CURRENT_USER_ID) {
                    m.copy(
                        name = cleanName,
                        handle = "@${cleanName.lowercase().replace(" ", ".")}",
                        role = role,
                        initials = initials,
                        company = cleanCompany,
                        bio = if (role == MemberRole.EVERYDAY_USER || role == MemberRole.FRIEND_FAMILY) {
                            "${role.title} on Sangam ✨"
                        } else "${role.title} at $cleanCompany"
                    )
                } else m
            }
            val nextSettings = state.settings.copy(
                onboardingCompleted = true,
                workspaceName = cleanWorkspace,
                adminPin = cleanPin,
                userFocusMode = focusMode,
                aiPersona = if (focusMode == UserFocusMode.NORMAL_USER) DharmAiPersona.EVERYDAY_BESTIE else state.settings.aiPersona
            )
            viewModelScope.launch { persistence.saveSettings(nextSettings) }
            state.copy(members = updatedMembers, settings = nextSettings)
        }
        scheduleSnapshotSave()
        triggerBurst(listOf("🎉", "⚡", "✨", "🥳", "🚀"), intense = true)
        pushToast("Welcome to Sangam", "$cleanName • $cleanWorkspace ready!")
    }

    // --- Navigation & Layout ---
    fun selectChat(chatId: String, openOnMobile: Boolean = true) {
        _uiState.update { state ->
            state.copy(
                selectedChatId = chatId,
                mobileOpenChatId = if (openOnMobile) chatId else state.mobileOpenChatId,
                isInChatSearchOpen = false,
                inChatSearchQuery = "",
                threads = state.threads.map { t ->
                    if (t.id == chatId) t.copy(unreadCount = 0) else t
                }
            )
        }
        scheduleSnapshotSave()
    }

    fun closeMobileChat() {
        _uiState.update { it.copy(mobileOpenChatId = null, isChatInfoOpen = false) }
    }

    fun setFilter(filter: ChatFilter) {
        _uiState.update { it.copy(activeFilter = filter) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(300)
            _uiState.update { it.copy(debouncedSearchQuery = query) }
        }
    }

    fun toggleInChatSearch() {
        _uiState.update {
            it.copy(
                isInChatSearchOpen = !it.isInChatSearchOpen,
                inChatSearchQuery = if (it.isInChatSearchOpen) "" else it.inChatSearchQuery
            )
        }
    }

    fun updateInChatSearchQuery(query: String) {
        _uiState.update { it.copy(inChatSearchQuery = query) }
    }

    fun updateDraft(chatId: String, draft: String) {
        _uiState.update { state ->
            state.copy(
                threads = state.threads.map {
                    if (it.id == chatId) it.copy(draftText = draft) else it
                }
            )
        }
    }

    // --- Thread Actions & Creating Real Contacts / Rooms ---
    fun togglePinChat(chatId: String) {
        _uiState.update { state ->
            state.copy(threads = state.threads.map { if (it.id == chatId) it.copy(pinned = !it.pinned) else it })
        }
        scheduleSnapshotSave()
    }

    fun toggleArchiveChat(chatId: String) {
        _uiState.update { state ->
            state.copy(threads = state.threads.map { if (it.id == chatId) it.copy(archived = !it.archived) else it })
        }
        scheduleSnapshotSave()
        pushToast("Workspace", "Updated chat archive status")
    }

    fun toggleMuteChat(chatId: String) {
        _uiState.update { state ->
            state.copy(threads = state.threads.map { if (it.id == chatId) it.copy(muted = !it.muted) else it })
        }
        scheduleSnapshotSave()
    }

    fun setChatWallpaper(chatId: String, wallpaper: ChatWallpaper) {
        _uiState.update { state ->
            state.copy(threads = state.threads.map { if (it.id == chatId) it.copy(wallpaper = wallpaper) else it })
        }
        scheduleSnapshotSave()
    }

    fun toggleUnreadChat(chatId: String) {
        var nowUnread = false
        _uiState.update { state ->
            state.copy(
                threads = state.threads.map { t ->
                    if (t.id == chatId) {
                        nowUnread = t.unreadCount == 0
                        t.copy(unreadCount = if (nowUnread) 1 else 0)
                    } else t
                }
            )
        }
        scheduleSnapshotSave()
        pushToast("Chats", if (nowUnread) "Marked as unread" else "Marked as read")
    }

    fun deleteChatThread(chatId: String) {
        _uiState.update { state ->
            val nextThreads = state.threads.filterNot { it.id == chatId }
            val nextSelected = if (state.selectedChatId == chatId) nextThreads.firstOrNull()?.id else state.selectedChatId
            state.copy(
                threads = nextThreads,
                messages = state.messages.filterNot { it.chatId == chatId },
                selectedChatId = nextSelected,
                mobileOpenChatId = if (state.mobileOpenChatId == chatId) null else state.mobileOpenChatId,
                isChatInfoOpen = if (state.selectedChatId == chatId) false else state.isChatInfoOpen
            )
        }
        scheduleSnapshotSave()
        pushToast("Chat Deleted", "Conversation removed")
    }

    fun createNewRoomOrContact(
        title: String,
        subtitle: String,
        type: ChatType,
        contactRole: MemberRole = MemberRole.BUSINESS_OWNER,
        company: String = "",
        photoUrl: String? = null,
        phoneRaw: String = ""
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return

        if (type == ChatType.DIRECT) {
            val phoneNorm = if (phoneRaw.isNotBlank()) PhoneAndValidationUtils.normalizePhone(phoneRaw) else null
            val initials = cleanTitle.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")
                .ifEmpty { cleanTitle.take(2).uppercase() }
            val accent = if (contactRole.isBusinessSide) 0xFFF59E0B else 0xFF10F0A8
            val member = TeamMember(
                id = "u_${UUID.randomUUID().toString().take(6)}",
                name = cleanTitle,
                handle = "@${cleanTitle.lowercase().replace(" ", ".")}",
                role = contactRole,
                status = LiveDevStatus.ONLINE,
                initials = initials,
                accentHex = accent,
                isOnline = true,
                lastSeen = "Connected",
                bio = listOfNotNull(
                    subtitle.takeIf { it.isNotBlank() },
                    phoneNorm?.takeIf { it.isValid }?.formattedPreview,
                    "${contactRole.title}${if (company.isNotBlank()) " • $company" else ""}"
                ).joinToString(" • "),
                company = company,
                photoUrl = photoUrl
            )
            val threadId = "ch_${member.id}"
            val dmThread = ChatThread(
                id = threadId,
                title = member.name,
                subtitle = phoneNorm?.takeIf { it.isValid }?.formattedPreview
                    ?: "${contactRole.title}${if (company.isNotBlank()) " • $company" else ""}",
                type = ChatType.DIRECT,
                memberIds = listOf(DharmStarterData.CURRENT_USER_ID, member.id, DharmStarterData.DHARM_AI_ID),
                accentHex = accent
            )
            if (phoneNorm != null && phoneNorm.isValid) {
                val cust = UnifiedCustomer(
                    id = "cust_${UUID.randomUUID().toString().take(7)}",
                    primaryPhotoUrl = photoUrl,
                    displayName = cleanTitle,
                    companyName = company.trim(),
                    phones = listOf(PhoneEntry(phoneRaw, phoneNorm.e164, phoneNorm.countryCode, isPrimary = true, whatsappVerified = true)),
                    tags = listOf("Contact", "India +91"),
                    optIn = OptInConsent(whatsapp = true, timestampLabel = PhoneAndValidationUtils.istTimestampNow(), source = "New Contact"),
                    linkedChatId = threadId
                )
                _uiState.update { it.copy(customers = listOf(cust) + it.customers, selectedCustomerId = cust.id) }
            }
            val welcome = ChatMessage(
                id = "msg_${UUID.randomUUID().toString().take(6)}",
                chatId = threadId,
                senderId = DharmStarterData.DHARM_AI_ID,
                timestampLabel = currentTimeLabel(),
                timestampMillis = System.currentTimeMillis(),
                kind = MessageKind.SYSTEM,
                text = "Connected with ${member.name} (${contactRole.title}). Tag @dharm anytime for meeting summaries or proposals."
            )
            _uiState.update {
                it.copy(
                    members = it.members + member,
                    threads = listOf(dmThread) + it.threads,
                    messages = it.messages + welcome,
                    selectedChatId = threadId,
                    mobileOpenChatId = threadId,
                    showNewRoomModal = false
                )
            }
            pushToast("Connected", "${member.name} added to Sangam")
        } else {
            val formattedTitle = if (type == ChatType.TECH_CHANNEL || type == ChatType.BUSINESS_DEAL) {
                if (cleanTitle.startsWith("#")) cleanTitle.lowercase().replace(" ", "-")
                else "#${cleanTitle.lowercase().replace(" ", "-")}"
            } else cleanTitle

            val threadId = "ch_${UUID.randomUUID().toString().take(6)}"
            val accent = when (type) {
                ChatType.BUSINESS_DEAL -> 0xFFF59E0B
                ChatType.TECH_CHANNEL -> 0xFF10F0A8
                else -> 0xFFA78BFA
            }
            val thread = ChatThread(
                id = threadId,
                title = formattedTitle,
                subtitle = subtitle.ifBlank {
                    if (type == ChatType.BUSINESS_DEAL) "Business Owner <-> Dev Deal Room" else "Team Collaboration Room"
                },
                type = type,
                channelTag = formattedTitle,
                memberIds = _uiState.value.members.map { it.id },
                accentHex = accent
            )
            val welcome = ChatMessage(
                id = "msg_${UUID.randomUUID().toString().take(6)}",
                chatId = threadId,
                senderId = DharmStarterData.DHARM_AI_ID,
                timestampLabel = currentTimeLabel(),
                timestampMillis = System.currentTimeMillis(),
                kind = MessageKind.SYSTEM,
                text = "Room $formattedTitle is live. Share files, code, deals, or tag @dharm."
            )
            _uiState.update {
                it.copy(
                    threads = listOf(thread) + it.threads,
                    messages = it.messages + welcome,
                    selectedChatId = threadId,
                    mobileOpenChatId = threadId,
                    showNewRoomModal = false
                )
            }
            pushToast("Room Created", formattedTitle)
        }
        scheduleSnapshotSave()
    }

    // --- Attachments & Universal File/Folder Ingestion ---
    fun ingestUris(uris: List<Uri>, isFolderTree: Boolean = false) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    if (isFolderTree) {
                        FileInspector.inspectFolderTree(ctx, uri, _uiState.value.currentUser.name)
                    } else {
                        FileInspector.inspectUri(ctx, uri, _uiState.value.currentUser.name)
                    }
                }
            }
            _uiState.update { state ->
                state.copy(stagedAttachments = state.stagedAttachments + items)
            }
            val label = if (isFolderTree) "Folder tree staged" else "${items.size} file(s) staged"
            pushToast("Universal Vault", "$label ready to send")
        }
    }

    fun stageDroppedTextSnippet(rawText: String) {
        if (rawText.isBlank()) return
        val chatId = _uiState.value.selectedChatId ?: return
        if (rawText.contains("\n") || rawText.contains("{") || rawText.contains("fun ") || rawText.contains("const ")) {
            sendCodeSnippet(
                chatId = chatId,
                title = "dropped_snippet.txt",
                language = "PlainText",
                code = rawText.trim()
            )
            pushToast("Dropped Content", "Created syntax-highlighted snippet")
        } else {
            val current = _uiState.value.threads.firstOrNull { it.id == chatId }?.draftText.orEmpty()
            updateDraft(chatId, if (current.isBlank()) rawText else "$current $rawText")
        }
    }

    fun removeStagedAttachment(id: String) {
        _uiState.update { state ->
            state.copy(stagedAttachments = state.stagedAttachments.filterNot { it.id == id })
        }
    }

    fun updateStagedCaption(id: String, caption: String) {
        _uiState.update { state ->
            state.copy(
                stagedAttachments = state.stagedAttachments.map {
                    if (it.id == id) it.copy(caption = caption) else it
                }
            )
        }
    }

    fun inspectAttachment(item: AttachmentItem?) {
        _uiState.update { it.copy(inspectedAttachment = item) }
    }

    fun exportAttachment(destinationUri: Uri, item: AttachmentItem) {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val ok = FileInspector.exportAttachmentToUri(ctx, destinationUri, item)
            withContext(Dispatchers.Main) {
                if (ok) pushToast("Saved", "Exported ${item.name} to device storage")
                else pushToast("Export Failed", "Could not write ${item.name}", 0xFFFB7185)
            }
        }
    }

    fun exportFileByPath(destinationUri: Uri, sourcePath: String, displayName: String) {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val ok = runCatching {
                val src = File(sourcePath)
                if (!src.exists()) return@runCatching false
                ctx.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    FileInputStream(src).use { input -> input.copyTo(out) }
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                if (ok) {
                    triggerBurst(listOf("🎬", "💾", "✨", "🎉"))
                    pushToast("Saved to Device", "Exported $displayName")
                } else {
                    pushToast("Export Failed", "Could not save $displayName", 0xFFFB7185)
                }
            }
        }
    }

    // --- Messaging, Slash Commands & Sangam AI ---
    fun setReplyTo(message: ChatMessage?) {
        _uiState.update { it.copy(replyToMessage = message, editingMessage = null) }
    }

    fun startEditingMessage(message: ChatMessage) {
        updateDraft(message.chatId, message.text)
        _uiState.update { it.copy(editingMessage = message, replyToMessage = null) }
    }

    fun cancelEditing() {
        val editing = _uiState.value.editingMessage ?: return
        updateDraft(editing.chatId, "")
        _uiState.update { it.copy(editingMessage = null) }
    }

    fun sendCurrentDraft(chatId: String, silent: Boolean = false, viewOnce: Boolean = false) {
        val state = _uiState.value
        val draft = state.threads.firstOrNull { it.id == chatId }?.draftText?.trim().orEmpty()
        val staged = state.stagedAttachments

        if (state.editingMessage != null) {
            if (draft.isNotEmpty()) {
                val target = state.editingMessage
                val now = System.currentTimeMillis()
                val revision = MessageEditRevision(
                    previousText = target.text,
                    editedAtUtc = PhoneAndValidationUtils.utcTimestampNow(now),
                    editedAtIst = PhoneAndValidationUtils.istTimestampNow(now)
                )
                _uiState.update { s ->
                    s.copy(
                        messages = s.messages.map {
                            if (it.id == target.id) {
                                it.copy(
                                    text = draft,
                                    isEdited = true,
                                    editHistory = it.editHistory + revision
                                )
                            } else it
                        },
                        editingMessage = null,
                        threads = s.threads.map { if (it.id == chatId) it.copy(draftText = "") else it }
                    )
                }
                appendAudit("CHAT", target.id, "MESSAGE_EDITED", target.text.take(40), draft.take(40))
                scheduleSnapshotSave()
            }
            return
        }

        if (draft.startsWith("/") && staged.isEmpty()) {
            if (handleSlashCommand(chatId, draft)) {
                updateDraft(chatId, "")
                return
            }
        }

        if (draft.isEmpty() && staged.isEmpty()) return

        val extractedUrl = RichTextFormatter.extractFirstUrl(draft)
        val linkPreview = extractedUrl?.let { url ->
            val domain = url.removePrefix("https://").removePrefix("http://").substringBefore("/")
            LinkPreviewPayload(
                url = url,
                title = "Shared Link • $domain",
                domain = domain,
                description = "Shared in Sangam"
            )
        }

        val kind = if (staged.isNotEmpty()) MessageKind.FILE_BUNDLE else MessageKind.TEXT
        val msgId = "msg_${UUID.randomUUID().toString().take(8)}"
        val offline = state.settings.simulateOffline
        val newMessage = ChatMessage(
            id = msgId,
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = kind,
            text = draft,
            replyToMessageId = state.replyToMessage?.id,
            deliveryStatus = if (offline) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.SENT,
            attachments = staged,
            linkPreview = linkPreview,
            isViewOnce = viewOnce,
            isSilent = silent,
            isQueuedOffline = offline
        )
        if (offline) {
            val queueItem = OfflineQueueItem(
                id = "q_${UUID.randomUUID().toString().take(6)}",
                messageId = msgId,
                customerId = state.selectedCustomerId ?: "",
                chatId = chatId,
                channel = ChannelType.WHATSAPP,
                previewText = draft.ifBlank { "${staged.size} media" },
                mediaCount = staged.size,
                createdAtIst = PhoneAndValidationUtils.istTimestampNow(),
                lastError = "Network offline"
            )
            _uiState.update { it.copy(offlineQueue = listOf(queueItem) + it.offlineQueue) }
            appendAudit("OFFLINE_QUEUE", msgId, "ENQUEUED_OFFLINE", "-", draft.take(40), "QUEUED")
            pushToast("Queued Offline", "Saved to offline sync queue")
        } else if (silent) {
            pushToast("Sent Silently", "Delivered without notification sound")
        } else if (viewOnce) {
            pushToast("View Once", "Recipient can open this message once")
        }

        _uiState.update { s ->
            s.copy(
                messages = s.messages + newMessage,
                stagedAttachments = emptyList(),
                replyToMessage = null,
                threads = s.threads.map {
                    if (it.id == chatId) it.copy(draftText = "") else it
                }
            )
        }
        scheduleSnapshotSave()
        if (draft.contains("🎉") || draft.contains("😂") || draft.contains("🔥") || staged.isNotEmpty()) {
            triggerBurst(listOf("⚡", "✨", "😂", "🚀"))
        }

        if (!offline) {
            // Invoke real Sangam AI automatically if in Sangam AI chat OR user wrote naturally (no command needed!)
            val isAiChat = state.threads.firstOrNull { it.id == chatId }?.type == ChatType.AI_ASSISTANT
            val naturalRequest = DharmAiRepository.detectNaturalAiRequest(draft)
            if ((isAiChat || naturalRequest != null) && draft.isNotBlank()) {
                val cleanedPrompt = naturalRequest ?: draft
                triggerDharmAiStreamReply(chatId, cleanedPrompt)
            } else {
                viewModelScope.launch {
                    delay(200)
                    updateMessageDelivery(msgId, MessageDeliveryStatus.DELIVERED)
                }
            }
        }
    }

    private fun handleSlashCommand(chatId: String, raw: String): Boolean {
        val parts = raw.split(" ", limit = 2)
        val cmd = parts[0].lowercase()
        val arg = parts.getOrNull(1)?.trim().orEmpty()

        return when (cmd) {
            "/ai" -> {
                if (arg.isNotEmpty()) {
                    val userMsg = ChatMessage(
                        id = "msg_${UUID.randomUUID().toString().take(8)}",
                        chatId = chatId,
                        senderId = DharmStarterData.CURRENT_USER_ID,
                        timestampLabel = currentTimeLabel(),
                        timestampMillis = System.currentTimeMillis(),
                        kind = MessageKind.TEXT,
                        text = "@dharm $arg",
                        deliveryStatus = MessageDeliveryStatus.SEEN
                    )
                    _uiState.update { it.copy(messages = it.messages + userMsg) }
                    triggerDharmAiStreamReply(chatId, arg)
                } else {
                    selectChat(DharmStarterData.DHARM_AI_CHAT_ID)
                }
                true
            }
            "/deal" -> {
                _uiState.update { it.copy(showDealModal = true) }
                true
            }
            "/photo" -> {
                if (arg.isNotEmpty()) {
                    generateAiPhotoToChat(chatId, arg, AiVisualStyle.FUNNY_CARTOON, AiAspectChoice.SQUARE, null)
                } else {
                    openAiMediaStudio(0)
                }
                true
            }
            "/video" -> {
                if (arg.isNotEmpty()) {
                    generateAiVideoReelToChat(chatId, arg, AiVisualStyle.FUNNY_CARTOON, AiAspectChoice.LANDSCAPE)
                } else {
                    openAiMediaStudio(2)
                }
                true
            }
            "/party" -> {
                triggerBurst(listOf("🎉", "🥳", "😂", "🚀", "🔥", "✨", "💸", "🍕"), intense = true)
                pushToast("PARTY MODE!", "60fps Confetti cannon deployed 🎉")
                true
            }
            "/joke" -> {
                generateFunnyStandupOrIcebreaker(chatId)
                true
            }
            "/task" -> {
                if (arg.isNotEmpty()) {
                    createTaskMessage(
                        chatId = chatId,
                        title = arg,
                        description = "Logged via /task",
                        type = TaskType.TASK,
                        priority = TaskPriority.MEDIUM,
                        assigneeId = DharmStarterData.CURRENT_USER_ID
                    )
                } else {
                    openTaskModal("", TaskType.TASK)
                }
                true
            }
            "/bug" -> {
                if (arg.isNotEmpty()) {
                    createTaskMessage(
                        chatId = chatId,
                        title = arg,
                        description = "Bug logged via /bug",
                        type = TaskType.BUG,
                        priority = TaskPriority.HIGH,
                        assigneeId = DharmStarterData.CURRENT_USER_ID
                    )
                } else {
                    openTaskModal("", TaskType.BUG)
                }
                true
            }
            "/snippet" -> {
                _uiState.update { it.copy(showSnippetModal = true) }
                true
            }
            "/poll" -> {
                _uiState.update { it.copy(showPollModal = true) }
                true
            }
            "/status" -> {
                val matched = LiveDevStatus.entries.firstOrNull {
                    it.label.equals(arg, ignoreCase = true) || it.name.equals(arg, ignoreCase = true)
                }
                val nextStatus = matched ?: run {
                    val all = LiveDevStatus.entries
                    all[(all.indexOf(_uiState.value.currentUser.status) + 1) % all.size]
                }
                updateMemberStatus(DharmStarterData.CURRENT_USER_ID, nextStatus)
                triggerBurst(listOf(nextStatus.emoji, "✨", "⚡"))
                pushToast("Status Updated", "${nextStatus.emoji} ${nextStatus.label}")
                true
            }
            else -> false
        }
    }

    private fun triggerDharmAiStreamReply(chatId: String, prompt: String) {
        val persona = _uiState.value.settings.aiPersona
        val aiMsgId = "ai_${UUID.randomUUID().toString().take(8)}"
        val history = _uiState.value.messages
            .filter { it.chatId == chatId && !it.deletedForMe && !it.deletedForEveryone && it.text.isNotBlank() }
            .dropLast(1)
            .takeLast(10)
            .map { (it.senderId != DharmStarterData.DHARM_AI_ID) to it.text }

        val placeholderMsg = ChatMessage(
            id = aiMsgId,
            chatId = chatId,
            senderId = DharmStarterData.DHARM_AI_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.AI_RESPONSE,
            text = "Thinking…",
            aiModelTag = "Sangam AI • ${persona.badge}",
            isAiStreaming = true
        )

        _uiState.update {
            it.copy(
                messages = it.messages + placeholderMsg,
                isAiGenerating = true,
                aiErrorBanner = null
            )
        }
        setTypingMember(chatId, "Sangam AI")

        viewModelScope.launch {
            val areaProfile = _uiState.value.settings.userAreaProfile
            val roleLabel = if (areaProfile.primaryRoleId == "custom" && areaProfile.customRoleTitle.isNotBlank()) {
                areaProfile.customRoleTitle
            } else {
                UniversalCatalog.roleById(areaProfile.primaryRoleId).title
            }
            val result = aiRepository.streamAssistantReply(
                persona = persona,
                historyTurns = history,
                userPrompt = prompt,
                roleContext = "$roleLabel in ${areaProfile.displayArea}",
                deepThinking = _uiState.value.settings.aiDeepThinkingEnabled,
                onPartialText = { partial ->
                    _uiState.update { s ->
                        s.copy(
                            messages = s.messages.map { m ->
                                if (m.id == aiMsgId) m.copy(text = partial) else m
                            }
                        )
                    }
                }
            )
            setTypingMember(chatId, null)

            result.fold(
                onSuccess = { finalText ->
                    _uiState.update { s ->
                        s.copy(
                            isAiGenerating = false,
                            messages = s.messages.map { m ->
                                if (m.id == aiMsgId) m.copy(text = finalText, isAiStreaming = false) else m
                            }
                        )
                    }
                    scheduleSnapshotSave()
                },
                onFailure = { err ->
                    val errText = err.message ?: "Sangam AI could not respond."
                    _uiState.update { s ->
                        s.copy(
                            isAiGenerating = false,
                            aiErrorBanner = errText,
                            messages = s.messages.filterNot { it.id == aiMsgId }
                        )
                    }
                    pushToast("Sangam AI Error", errText, 0xFFFB7185)
                }
            )
        }
    }

    fun summarizeChatWithAi(chatId: String) {
        val recent = _uiState.value.messages
            .filter { it.chatId == chatId && !it.deletedForMe && !it.deletedForEveryone && it.text.isNotBlank() }
            .takeLast(20)
        if (recent.isEmpty()) {
            pushToast("Sangam AI", "Send a few messages first so I have something to summarize!")
            return
        }
        val transcript = recent.joinToString("\n") { m ->
            val name = _uiState.value.members.firstOrNull { it.id == m.senderId }?.name ?: "Member"
            "$name: ${m.text}"
        }
        val prompt = "Summarize this Sangam conversation for both developers and business owners. Include: 1) Funny 1-line TL;DR, 2) Key Decisions, 3) Next Action Items.\n\n$transcript"
        triggerDharmAiStreamReply(chatId, prompt)
    }

    private var delayedSendJob: Job? = null

    fun queueDelayedSend(
        chatId: String,
        delaySeconds: Int = 5,
        silent: Boolean = false,
        viewOnce: Boolean = false
    ) {
        val state = _uiState.value
        val draft = state.threads.firstOrNull { it.id == chatId }?.draftText?.trim().orEmpty()
        if (state.stagedAttachments.isNotEmpty() || state.editingMessage != null || draft.startsWith("/")) {
            sendCurrentDraft(chatId, silent = silent, viewOnce = viewOnce)
            return
        }
        if (draft.isEmpty()) return

        delayedSendJob?.cancel()
        val pendingId = "delay_${UUID.randomUUID().toString().take(8)}"
        _uiState.update { s ->
            s.copy(
                threads = s.threads.map { if (it.id == chatId) it.copy(draftText = "") else it },
                pendingDelayedSend = PendingDelayedSend(
                    id = pendingId,
                    chatId = chatId,
                    text = draft,
                    isSilent = silent,
                    isViewOnce = viewOnce,
                    remainingSeconds = delaySeconds.coerceAtLeast(1)
                )
            )
        }
        delayedSendJob = viewModelScope.launch {
            var remaining = delaySeconds.coerceAtLeast(1)
            while (remaining > 0) {
                _uiState.update { s ->
                    val current = s.pendingDelayedSend
                    if (current?.id == pendingId) {
                        s.copy(pendingDelayedSend = current.copy(remainingSeconds = remaining))
                    } else s
                }
                delay(1000L)
                remaining -= 1
            }
            val pending = _uiState.value.pendingDelayedSend
            if (pending?.id == pendingId) {
                _uiState.update { it.copy(pendingDelayedSend = null) }
                sendExplicitTextMessage(pending.chatId, pending.text, pending.isSilent, pending.isViewOnce)
            }
        }
    }

    fun cancelDelayedSend() {
        val pending = _uiState.value.pendingDelayedSend ?: return
        delayedSendJob?.cancel()
        _uiState.update { s ->
            s.copy(
                pendingDelayedSend = null,
                threads = s.threads.map { t ->
                    if (t.id == pending.chatId && t.draftText.isBlank()) {
                        t.copy(draftText = pending.text)
                    } else t
                }
            )
        }
        pushToast("Send Cancelled", "Draft restored to composer")
    }

    fun flushDelayedSendNow() {
        val pending = _uiState.value.pendingDelayedSend ?: return
        delayedSendJob?.cancel()
        _uiState.update { it.copy(pendingDelayedSend = null) }
        sendExplicitTextMessage(pending.chatId, pending.text, pending.isSilent, pending.isViewOnce)
    }

    fun sendExplicitTextMessage(
        chatId: String,
        rawText: String,
        silent: Boolean = false,
        viewOnce: Boolean = false
    ) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return
        val state = _uiState.value
        val offline = state.settings.simulateOffline
        val msgId = "msg_${UUID.randomUUID().toString().take(8)}"
        val extractedUrl = RichTextFormatter.extractFirstUrl(clean)
        val linkPreview = extractedUrl?.let { url ->
            val domain = url.removePrefix("https://").removePrefix("http://").substringBefore("/")
            LinkPreviewPayload(url = url, title = "Shared Link • $domain", domain = domain, description = "Shared in Sangam")
        }
        val msg = ChatMessage(
            id = msgId,
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TEXT,
            text = clean,
            replyToMessageId = state.replyToMessage?.id,
            deliveryStatus = if (offline) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.SENT,
            linkPreview = linkPreview,
            isViewOnce = viewOnce,
            isSilent = silent,
            isQueuedOffline = offline
        )
        if (offline) {
            val queueItem = OfflineQueueItem(
                id = "q_${UUID.randomUUID().toString().take(6)}",
                messageId = msgId,
                customerId = state.selectedCustomerId ?: "",
                chatId = chatId,
                channel = ChannelType.WHATSAPP,
                previewText = clean.take(60),
                mediaCount = 0,
                createdAtIst = PhoneAndValidationUtils.istTimestampNow(),
                lastError = "Network offline"
            )
            _uiState.update { it.copy(offlineQueue = listOf(queueItem) + it.offlineQueue) }
            pushToast("Queued Offline", "Saved to offline sync queue")
        }
        _uiState.update { s ->
            s.copy(
                messages = s.messages + msg,
                replyToMessage = null
            )
        }
        scheduleSnapshotSave()
        if (!offline) {
            val isAiChat = state.threads.firstOrNull { it.id == chatId }?.type == ChatType.AI_ASSISTANT
            val mentionsDharmAi = clean.contains("@dharm", ignoreCase = true) || clean.contains("@ai", ignoreCase = true)
            if (isAiChat || mentionsDharmAi) {
                val cleanedPrompt = clean.replace("@dharm", "", ignoreCase = true)
                    .replace("@ai", "", ignoreCase = true).trim().ifEmpty { clean }
                triggerDharmAiStreamReply(chatId, cleanedPrompt)
            } else {
                viewModelScope.launch {
                    delay(200)
                    updateMessageDelivery(msgId, MessageDeliveryStatus.DELIVERED)
                }
            }
        }
    }

    fun sendSplitExpenseCard(
        chatId: String,
        title: String,
        totalAmount: Double,
        currencySymbol: String,
        splitCount: Int
    ) {
        if (totalAmount <= 0.0 || splitCount < 1) return
        val safeTitle = title.trim().ifBlank { "Group Expense" }
        val perPerson = totalAmount / splitCount
        val cardText = buildString {
            appendLine("💸 Split Expense • $safeTitle")
            appendLine("Total: $currencySymbol${String.format(Locale.US, "%.2f", totalAmount)}")
            appendLine("Split between $splitCount people: $currencySymbol${String.format(Locale.US, "%.2f", perPerson)} each")
            append("Reply ✅ when settled.")
        }
        sendExplicitTextMessage(chatId, cardText)
        pushToast("Expense Card Sent", "$currencySymbol${String.format(Locale.US, "%.2f", perPerson)} per person")
    }

    fun polishDraftWithAi(chatId: String, mode: String) {
        val draft = _uiState.value.threads.firstOrNull { it.id == chatId }?.draftText?.trim().orEmpty()
        if (draft.isBlank()) {
            pushToast("Sangam AI", "Type a quick thought first, then tap ✨ Polish!")
            return
        }
        val persona = _uiState.value.settings.aiPersona
        _uiState.update { it.copy(isAiGenerating = true, aiErrorBanner = null) }
        viewModelScope.launch {
            val areaProfile = _uiState.value.settings.userAreaProfile
            val roleLabel = if (areaProfile.primaryRoleId == "custom" && areaProfile.customRoleTitle.isNotBlank()) {
                areaProfile.customRoleTitle
            } else {
                UniversalCatalog.roleById(areaProfile.primaryRoleId).title
            }
            val roleCtx = "$roleLabel in ${areaProfile.displayArea}"
            val result = when (mode.lowercase()) {
                "hindi" -> aiRepository.translateMessage(draft, "Hindi")
                "gujarati" -> aiRepository.translateMessage(draft, "Gujarati")
                "spanish" -> aiRepository.translateMessage(draft, "Spanish")
                "client" -> aiRepository.rewriteDraftWithTone(draft, "formal", persona, roleCtx)
                "tech" -> aiRepository.generateQuickAssist(
                    persona,
                    "Rewrite this into a crystal-clear technical engineering update/spec. Return ONLY the rewritten message text:\n\n$draft",
                    roleCtx
                )
                else -> aiRepository.rewriteDraftWithTone(draft, mode, persona, roleCtx)
            }
            result.fold(
                onSuccess = { rewritten ->
                    updateDraft(chatId, rewritten.trim())
                    _uiState.update { it.copy(isAiGenerating = false) }
                    pushToast("✨ Draft Polished", "Updated your message in the composer")
                },
                onFailure = { err ->
                    val errText = err.message ?: "Failed to polish draft"
                    _uiState.update { it.copy(isAiGenerating = false, aiErrorBanner = errText) }
                    pushToast("Sangam AI Error", errText, 0xFFFB7185)
                }
            )
        }
    }

    fun reviewCodeSnippetWithAi(chatId: String, snippet: CodeSnippetPayload) {
        val prompt = "Review this ${snippet.language} file (${snippet.title}). Point out any bugs, edge cases, or performance wins, and include one witty engineer remark:\n\n```${snippet.language}\n${snippet.code}\n```"
        triggerDharmAiStreamReply(chatId, prompt)
    }

    fun generateFunnyStandupOrIcebreaker(chatId: String) {
        val prompt = "Generate one short, hilarious, work-safe icebreaker or standup quip that both software developers and business owners will laugh at."
        triggerDharmAiStreamReply(chatId, prompt)
    }

    fun generateAiDealProposal(
        chatId: String,
        projectIdea: String,
        budgetHint: String,
        clientName: String
    ) {
        if (projectIdea.isBlank()) return
        _uiState.update { it.copy(isAiGenerating = true, aiErrorBanner = null) }
        viewModelScope.launch {
            val result = aiRepository.generateStructuredDeal(projectIdea, budgetHint, clientName)
            result.fold(
                onSuccess = { generated ->
                    val deal = DealProposalPayload(
                        dealId = "DEAL-${(_uiState.value.allDeals.size + 101)}",
                        title = generated.title,
                        executiveSummary = generated.executiveSummary,
                        funnyTagline = generated.funnyTagline,
                        estimatedBudgetUsd = generated.estimatedBudgetUsd,
                        timelineWeeks = generated.timelineWeeks,
                        milestones = generated.milestones,
                        clientName = clientName.ifBlank { "Business Partner" },
                        status = DealStatus.PROPOSAL_SENT,
                        channelId = chatId
                    )
                    val msg = ChatMessage(
                        id = "msg_${UUID.randomUUID().toString().take(8)}",
                        chatId = chatId,
                        senderId = DharmStarterData.DHARM_AI_ID,
                        timestampLabel = currentTimeLabel(),
                        timestampMillis = System.currentTimeMillis(),
                        kind = MessageKind.DEAL_PROPOSAL,
                        aiModelTag = "Sangam AI Deal Architect",
                        dealProposal = deal
                    )
                    _uiState.update {
                        it.copy(
                            isAiGenerating = false,
                            showDealModal = false,
                            messages = it.messages + msg
                        )
                    }
                    scheduleSnapshotSave()
                    triggerBurst(listOf("🤝", "💸", "🚀", "✨", "🎉"), intense = true)
                    pushToast("Deal Proposal Ready", "${deal.dealId}: ${deal.title}")
                },
                onFailure = { err ->
                    val errText = err.message ?: "Could not generate deal proposal"
                    _uiState.update { it.copy(isAiGenerating = false, aiErrorBanner = errText) }
                    pushToast("Sangam AI Error", errText, 0xFFFB7185)
                }
            )
        }
    }

    // --- Real AI Photo Generation, Photo Editing/Remix & AI Video Reel Generation ---
    fun generateAiPhotoToChat(
        chatId: String,
        prompt: String,
        style: AiVisualStyle,
        aspect: AiAspectChoice,
        referenceImageUri: Uri?,
        imageSize: ImageSize = ImageSize.SIZE_1K,
        modelChoice: AiImageModelChoice = AiImageModelChoice.AUTO_FAST
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() || _uiState.value.isGeneratingMedia) return
        val ctx = getApplication<Application>()
        val sizeLabel = when (imageSize) {
            ImageSize.SIZE_2K -> "2K HD"
            ImageSize.SIZE_1K -> "1K"
            else -> "4K Ultra"
        }

        lastMediaRetryAction = {
            generateAiPhotoToChat(chatId, cleanPrompt, style, aspect, referenceImageUri, imageSize, modelChoice)
        }

        _uiState.update {
            it.copy(
                showAiMediaModal = false,
                selectedChatId = chatId,
                mobileOpenChatId = chatId,
                isGeneratingMedia = true,
                mediaProgressLabel = if (referenceImageUri != null) {
                    "Remixing photo with ${modelChoice.label}… 🖌️"
                } else {
                    "Painting $sizeLabel AI photo with ${modelChoice.label}… 🎨"
                },
                aiErrorBanner = null,
                canRetryLastMedia = false
            )
        }

        viewModelScope.launch {
            val refBitmap: Bitmap? = if (referenceImageUri != null) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        ctx.contentResolver.openInputStream(referenceImageUri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
            } else null

            val userPromptMsg = ChatMessage(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                chatId = chatId,
                senderId = DharmStarterData.CURRENT_USER_ID,
                timestampLabel = currentTimeLabel(),
                timestampMillis = System.currentTimeMillis(),
                kind = MessageKind.TEXT,
                text = if (refBitmap != null) "🖌️ Remix Photo (${style.label}): $cleanPrompt" else "🎨 Generate Photo (${style.label}): $cleanPrompt",
                deliveryStatus = MessageDeliveryStatus.SEEN
            )
            _uiState.update { it.copy(messages = it.messages + userPromptMsg) }

            val result = aiRepository.generateAiPhoto(
                prompt = cleanPrompt,
                style = style,
                aspect = aspect,
                referenceBitmap = refBitmap,
                imageSize = imageSize,
                preferredModel = modelChoice.modelId,
                fallbackModel = modelChoice.fallbackModelId
            )

            result.fold(
                onSuccess = { bitmap ->
                    val savedFile = AiVideoComposer.saveBitmapAsPng(ctx, bitmap, "dharm_ai_photo")
                    val att = AttachmentItem(
                        id = "att_${UUID.randomUUID().toString().take(8)}",
                        name = savedFile.name,
                        extension = "png",
                        sizeBytes = savedFile.length(),
                        category = FileCategory.IMAGE_DESIGN,
                        mimeType = "image/png",
                        uriString = Uri.fromFile(savedFile).toString(),
                        caption = "$cleanPrompt (${style.label} • $sizeLabel)",
                        senderName = "Sangam AI",
                        chatTitle = _uiState.value.threads.firstOrNull { it.id == chatId }?.title.orEmpty()
                    )
                    val aiPhotoMsg = ChatMessage(
                        id = "msg_${UUID.randomUUID().toString().take(8)}",
                        chatId = chatId,
                        senderId = DharmStarterData.DHARM_AI_ID,
                        timestampLabel = currentTimeLabel(),
                        timestampMillis = System.currentTimeMillis(),
                        kind = MessageKind.AI_RESPONSE,
                        aiModelTag = "${modelChoice.label} • ${style.label}",
                        text = if (refBitmap != null) "Fresh AI Remix served hot! ✨ *Prompt:* $cleanPrompt" else "Generated in *${style.label}* ($sizeLabel • ${aspect.label}) ✨\n*Prompt:* $cleanPrompt",
                        attachments = listOf(att)
                    )
                    _uiState.update {
                        it.copy(
                            isGeneratingMedia = false,
                            mediaProgressLabel = null,
                            showAiMediaModal = false,
                            canRetryLastMedia = false,
                            messages = it.messages + aiPhotoMsg
                        )
                    }
                    scheduleSnapshotSave()
                    triggerBurst(listOf("🎨", "📸", "✨", "😂", "🔥"), intense = true)
                    pushToast("AI Photo Ready!", "Saved ${savedFile.name} into chat")
                },
                onFailure = { err ->
                    val errText = err.message ?: "AI Photo generation failed."
                    _uiState.update {
                        it.copy(
                            isGeneratingMedia = false,
                            mediaProgressLabel = null,
                            aiErrorBanner = errText,
                            canRetryLastMedia = true
                        )
                    }
                    pushToast("AI Photo Error", errText, 0xFFFB7185)
                }
            )
        }
    }

    fun generateAiVideoReelToChat(
        chatId: String,
        prompt: String,
        style: AiVisualStyle,
        aspect: AiAspectChoice = AiAspectChoice.LANDSCAPE,
        sceneCount: Int = 3,
        secondsPerScene: Float = 2.5f,
        modelChoice: AiImageModelChoice = AiImageModelChoice.AUTO_FAST
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() || _uiState.value.isGeneratingMedia) return
        val ctx = getApplication<Application>()
        val clampedScenes = sceneCount.coerceIn(2, 8)
        val clampedSpeed = secondsPerScene.coerceIn(1.0f, 5.0f)

        lastMediaRetryAction = {
            generateAiVideoReelToChat(chatId, cleanPrompt, style, aspect, clampedScenes, clampedSpeed, modelChoice)
        }

        _uiState.update {
            it.copy(
                showAiMediaModal = false,
                selectedChatId = chatId,
                mobileOpenChatId = chatId,
                isGeneratingMedia = true,
                mediaProgressLabel = "Writing ${clampedScenes}-scene video script… 🎬",
                aiErrorBanner = null,
                canRetryLastMedia = false
            )
        }

        viewModelScope.launch {
            val userPromptMsg = ChatMessage(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                chatId = chatId,
                senderId = DharmStarterData.CURRENT_USER_ID,
                timestampLabel = currentTimeLabel(),
                timestampMillis = System.currentTimeMillis(),
                kind = MessageKind.TEXT,
                text = "🎬 Generate ${clampedScenes}-Scene AI Video Reel (${style.label}): $cleanPrompt",
                deliveryStatus = MessageDeliveryStatus.SEEN
            )
            _uiState.update { it.copy(messages = it.messages + userPromptMsg) }

            val storyboardRes = aiRepository.generateAiVideoStoryboard(cleanPrompt, style, clampedScenes)
            val storyboard = storyboardRes.getOrElse { err ->
                val msg = err.message ?: "Failed to write video script."
                _uiState.update {
                    it.copy(
                        isGeneratingMedia = false,
                        mediaProgressLabel = null,
                        aiErrorBanner = msg,
                        canRetryLastMedia = true
                    )
                }
                pushToast("AI Video Error", msg, 0xFFFB7185)
                return@launch
            }

            _uiState.update {
                it.copy(mediaProgressLabel = "Generating ${storyboard.scenes.size} scenes with ${modelChoice.label}… 🎨")
            }
            val keyframesRes = aiRepository.generateVideoKeyframesParallel(storyboard.scenes, style, aspect, modelChoice)
            val bitmaps = keyframesRes.getOrElse { err ->
                val msg = err.message ?: "Failed to synthesize video frames."
                _uiState.update {
                    it.copy(
                        isGeneratingMedia = false,
                        mediaProgressLabel = null,
                        aiErrorBanner = msg,
                        canRetryLastMedia = true
                    )
                }
                pushToast("AI Video Error", msg, 0xFFFB7185)
                return@launch
            }

            _uiState.update {
                it.copy(mediaProgressLabel = "Encoding 24fps MP4 Video Reel (${aspect.label})… 🚀")
            }

            val savedPaths = bitmaps.mapIndexed { idx, bmp ->
                AiVideoComposer.saveBitmapAsPng(ctx, bmp, "reel_scene_${idx + 1}").absolutePath
            }
            val mp4File = AiVideoComposer.encodeVideoReelToMp4(
                context = ctx,
                framePaths = savedPaths,
                captions = storyboard.scenes.map { it.caption },
                motionTypes = storyboard.scenes.map { it.motionType },
                title = storyboard.title,
                aspect = aspect,
                secondsPerScene = clampedSpeed
            )

            val reelPayload = VideoReelPayload(
                reelId = "REEL-${UUID.randomUUID().toString().take(6).uppercase()}",
                title = storyboard.title,
                funnyDirectorNote = storyboard.funnyDirectorNote,
                scenes = storyboard.scenes.mapIndexed { idx, sc ->
                    VideoReelScenePayload(
                        imagePath = savedPaths[idx],
                        caption = sc.caption,
                        motionType = sc.motionType
                    )
                },
                mp4FilePath = mp4File?.absolutePath,
                durationSeconds = storyboard.scenes.size * clampedSpeed,
                sceneDurationSeconds = clampedSpeed
            )

            val reelMsg = ChatMessage(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                chatId = chatId,
                senderId = DharmStarterData.DHARM_AI_ID,
                timestampLabel = currentTimeLabel(),
                timestampMillis = System.currentTimeMillis(),
                kind = MessageKind.AI_VIDEO_REEL,
                aiModelTag = "Sangam AI Director • ${style.label}",
                text = storyboard.funnyDirectorNote,
                videoReel = reelPayload
            )

            _uiState.update {
                it.copy(
                    isGeneratingMedia = false,
                    mediaProgressLabel = null,
                    showAiMediaModal = false,
                    canRetryLastMedia = false,
                    messages = it.messages + reelMsg
                )
            }
            scheduleSnapshotSave()
            triggerBurst(listOf("🎬", "🍿", "🚀", "✨", "🎉", "😂"), intense = true)
            pushToast("AI Video Reel Ready!", "${storyboard.title} (${storyboard.scenes.size} scenes)")
        }
    }

    fun createManualDeal(
        chatId: String,
        title: String,
        summary: String,
        budgetUsd: Int,
        weeks: Int,
        clientName: String
    ) {
        if (title.isBlank()) return
        val deal = DealProposalPayload(
            dealId = "DEAL-${(_uiState.value.allDeals.size + 101)}",
            title = title.trim(),
            executiveSummary = summary.ifBlank { "Developer & Business Owner scope agreement." },
            funnyTagline = "Built without breaking Friday deployments.",
            estimatedBudgetUsd = budgetUsd.coerceAtLeast(0),
            timelineWeeks = weeks.coerceAtLeast(1),
            milestones = listOf("Discovery & Architecture", "Core Build & QA", "Launch & Handover"),
            clientName = clientName.ifBlank { "Partner" },
            status = DealStatus.PROPOSAL_SENT,
            channelId = chatId
        )
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.DEAL_PROPOSAL,
            dealProposal = deal
        )
        _uiState.update { it.copy(messages = it.messages + msg, showDealModal = false) }
        scheduleSnapshotSave()
        pushToast("Deal Created", deal.title)
    }

    fun cycleDealStatus(dealId: String) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    val d = msg.dealProposal
                    if (d != null && d.dealId == dealId) {
                        val all = DealStatus.entries
                        val next = all[(all.indexOf(d.status) + 1) % all.size]
                        msg.copy(dealProposal = d.copy(status = next))
                    } else msg
                }
            )
        }
        scheduleSnapshotSave()
    }

    private fun updateMessageDelivery(msgId: String, status: MessageDeliveryStatus) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map {
                    if (it.id == msgId) it.copy(deliveryStatus = status) else it
                }
            )
        }
    }

    private fun setTypingMember(chatId: String, name: String?) {
        _uiState.update { state ->
            state.copy(
                threads = state.threads.map {
                    if (it.id == chatId) it.copy(typingMemberName = name) else it
                }
            )
        }
    }

    fun sendCodeSnippet(chatId: String, title: String, language: String, code: String) {
        if (code.isBlank()) return
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.CODE_SNIPPET,
            deliveryStatus = MessageDeliveryStatus.SENT,
            codeSnippet = CodeSnippetPayload(
                title = title.ifBlank { "snippet.${language.lowercase()}" },
                language = language,
                code = code.trimEnd()
            )
        )
        _uiState.update { it.copy(messages = it.messages + msg, showSnippetModal = false) }
        scheduleSnapshotSave()
    }

    fun createTaskMessage(
        chatId: String,
        title: String,
        description: String,
        type: TaskType,
        priority: TaskPriority,
        assigneeId: String
    ) {
        if (title.isBlank()) return
        val prefix = when (type) {
            TaskType.BUG -> "BUG"
            TaskType.TASK -> "TASK"
            TaskType.FEATURE -> "FEAT"
        }
        val num = (_uiState.value.allTasks.size + 101)
        val ticket = TaskCardPayload(
            ticketId = "$prefix-$num",
            title = title.trim(),
            description = description.trim(),
            type = type,
            priority = priority,
            status = TaskStatus.TODO,
            assigneeId = assigneeId,
            channelId = chatId
        )
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TASK_CARD,
            deliveryStatus = MessageDeliveryStatus.SENT,
            taskCard = ticket
        )
        _uiState.update {
            it.copy(
                messages = it.messages + msg,
                showTaskModal = false,
                taskPrefillTitle = ""
            )
        }
        scheduleSnapshotSave()
        pushToast("Ticket Created", "${ticket.ticketId}: ${ticket.title}")
    }

    fun convertMessageToTask(message: ChatMessage, type: TaskType = TaskType.TASK) {
        val snippetText = message.text.ifBlank {
            message.codeSnippet?.title ?: message.attachments.firstOrNull()?.name ?: "Follow-up item"
        }
        _uiState.update {
            it.copy(
                showTaskModal = true,
                taskPrefillTitle = snippetText.take(72),
                taskPrefillType = type
            )
        }
    }

    fun cycleTaskStatus(ticketId: String) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    val card = msg.taskCard
                    if (card != null && card.ticketId == ticketId) {
                        val next = when (card.status) {
                            TaskStatus.TODO -> TaskStatus.IN_PROGRESS
                            TaskStatus.IN_PROGRESS -> TaskStatus.DONE
                            TaskStatus.DONE -> TaskStatus.TODO
                        }
                        msg.copy(taskCard = card.copy(status = next))
                    } else msg
                }
            )
        }
        scheduleSnapshotSave()
    }

    fun sendPoll(chatId: String, question: String, options: List<String>) {
        val cleanOpts = options.map { it.trim() }.filter { it.isNotEmpty() }
        if (question.isBlank() || cleanOpts.size < 2) return
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.POLL,
            deliveryStatus = MessageDeliveryStatus.SENT,
            poll = PollPayload(
                question = question.trim(),
                options = cleanOpts.mapIndexed { idx, label ->
                    PollOption(id = "opt_$idx", text = label)
                }
            )
        )
        _uiState.update { it.copy(messages = it.messages + msg, showPollModal = false) }
        scheduleSnapshotSave()
    }

    fun voteInPoll(messageId: String, optionId: String) {
        val me = DharmStarterData.CURRENT_USER_ID
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId && msg.poll != null) {
                        val updatedOptions = msg.poll.options.map { opt ->
                            val withoutMe = opt.voterIds.filterNot { it == me }
                            if (opt.id == optionId) {
                                val alreadyVoted = me in opt.voterIds
                                opt.copy(voterIds = if (alreadyVoted) withoutMe else withoutMe + me)
                            } else {
                                if (msg.poll.allowMultiple) opt else opt.copy(voterIds = withoutMe)
                            }
                        }
                        msg.copy(poll = msg.poll.copy(options = updatedOptions))
                    } else msg
                }
            )
        }
        scheduleSnapshotSave()
    }

    // --- Message Actions ---
    fun toggleReaction(messageId: String, emoji: String) {
        val me = DharmStarterData.CURRENT_USER_ID
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id != messageId) return@map msg
                    val existing = msg.reactions.firstOrNull { it.emoji == emoji }
                    val updatedReactions = if (existing == null) {
                        msg.reactions + MessageReaction(emoji, listOf(me))
                    } else {
                        msg.reactions.mapNotNull { r ->
                            if (r.emoji != emoji) r
                            else {
                                val nextUsers = if (me in r.userIds) r.userIds - me else r.userIds + me
                                if (nextUsers.isEmpty()) null else r.copy(userIds = nextUsers)
                            }
                        }
                    }
                    msg.copy(reactions = updatedReactions)
                }
            )
        }
        scheduleSnapshotSave()
        triggerBurst(listOf(emoji, "✨"))
    }

    fun toggleStarMessage(messageId: String) {
        _uiState.update { state ->
            state.copy(messages = state.messages.map { if (it.id == messageId) it.copy(isStarred = !it.isStarred) else it })
        }
        scheduleSnapshotSave()
    }

    fun togglePinSnippet(messageId: String) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) {
                        val nextPin = !msg.isPinned
                        msg.copy(isPinned = nextPin, codeSnippet = msg.codeSnippet?.copy(isPinned = nextPin))
                    } else msg
                }
            )
        }
        scheduleSnapshotSave()
    }

    fun deleteMessage(messageId: String, forEveryone: Boolean) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map {
                    if (it.id != messageId) it
                    else if (forEveryone) it.copy(deletedForEveryone = true, text = "", attachments = emptyList(), codeSnippet = null)
                    else it.copy(deletedForMe = true)
                }
            )
        }
        scheduleSnapshotSave()
    }

    fun openForwardPicker(message: ChatMessage?) {
        _uiState.update { it.copy(forwardingMessage = message) }
    }

    fun forwardMessageToChat(targetChatId: String) {
        val src = _uiState.value.forwardingMessage ?: return
        val senderName = _uiState.value.members.firstOrNull { it.id == src.senderId }?.name ?: "Member"
        val copy = src.copy(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = targetChatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            reactions = emptyList(),
            forwardedFromName = senderName,
            deliveryStatus = MessageDeliveryStatus.SENT
        )
        _uiState.update { it.copy(messages = it.messages + copy, forwardingMessage = null) }
        scheduleSnapshotSave()
        val destTitle = _uiState.value.threads.firstOrNull { it.id == targetChatId }?.title ?: "chat"
        pushToast("Forwarded", "Sent message to $destTitle")
    }

    // --- Voice Notes ---
    fun startVoiceRecording(hasAudioPermission: Boolean) {
        if (_uiState.value.isRecordingVoice) return
        voiceEngine.startRecording(hasAudioPermission)
        _uiState.update {
            it.copy(isRecordingVoice = true, recordingSeconds = 0, recordingWaveform = listOf(0.3f))
        }
        recordingJob?.cancel()
        recordingJob = viewModelScope.launch {
            while (_uiState.value.isRecordingVoice) {
                delay(250)
                val amp = voiceEngine.getAmplitudeNormalized()
                _uiState.update { s ->
                    val nextTicks = s.recordingWaveform.size + 1
                    s.copy(
                        recordingSeconds = (nextTicks * 250) / 1000,
                        recordingWaveform = (s.recordingWaveform + amp).takeLast(32)
                    )
                }
            }
        }
    }

    fun stopAndSendVoiceRecording(chatId: String) {
        if (!_uiState.value.isRecordingVoice) return
        recordingJob?.cancel()
        val path = voiceEngine.stopRecording()
        val duration = maxOf(1, _uiState.value.recordingSeconds)
        val bars = _uiState.value.recordingWaveform.ifEmpty {
            listOf(0.35f, 0.7f, 0.55f, 0.85f, 0.45f, 0.65f, 0.8f, 0.4f)
        }
        val paddedBars = if (bars.size < 18) List(18) { idx -> bars[idx % bars.size] } else bars.takeLast(24)

        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.VOICE_NOTE,
            deliveryStatus = MessageDeliveryStatus.SENT,
            voiceNote = VoiceNotePayload(
                durationSeconds = duration,
                waveformBars = paddedBars,
                audioFilePath = path,
                transcriptHint = if (path != null) "Voice memo (${duration}s)" else "Voice note (${duration}s)"
            )
        )
        _uiState.update {
            it.copy(isRecordingVoice = false, recordingSeconds = 0, recordingWaveform = emptyList(), messages = it.messages + msg)
        }
        scheduleSnapshotSave()
    }

    fun cancelVoiceRecording() {
        recordingJob?.cancel()
        voiceEngine.cancelRecording()
        _uiState.update { it.copy(isRecordingVoice = false, recordingSeconds = 0, recordingWaveform = emptyList()) }
    }

    fun cycleVoiceSpeed() {
        val next = when (_uiState.value.voicePlaybackSpeed) {
            1.0f -> 1.5f
            1.5f -> 2.0f
            else -> 1.0f
        }
        voiceEngine.setPlaybackSpeed(next)
        _uiState.update { it.copy(voicePlaybackSpeed = next) }
    }

    fun toggleVoicePlayback(message: ChatMessage) {
        val voice = message.voiceNote ?: return
        if (_uiState.value.playingVoiceMessageId == message.id) {
            playbackJob?.cancel()
            voiceEngine.stopPlayback()
            _uiState.update { it.copy(playingVoiceMessageId = null, voicePlaybackProgress = 0f) }
            return
        }

        val speed = _uiState.value.voicePlaybackSpeed
        playbackJob?.cancel()
        voiceEngine.stopPlayback()
        _uiState.update { it.copy(playingVoiceMessageId = message.id, voicePlaybackProgress = 0f) }

        voiceEngine.playAudioFile(voice.audioFilePath, speed = speed) {
            playbackJob?.cancel()
            _uiState.update { it.copy(playingVoiceMessageId = null, voicePlaybackProgress = 0f) }
        }

        val totalMs = maxOf(1500, voice.durationSeconds * 1000)
        playbackJob = viewModelScope.launch {
            val stepMs = 80L
            var elapsed = 0f
            while (elapsed < totalMs && _uiState.value.playingVoiceMessageId == message.id) {
                delay(stepMs)
                elapsed += stepMs * _uiState.value.voicePlaybackSpeed
                _uiState.update { it.copy(voicePlaybackProgress = (elapsed / totalMs).coerceIn(0f, 1f)) }
            }
            if (_uiState.value.playingVoiceMessageId == message.id) {
                voiceEngine.stopPlayback()
                _uiState.update { it.copy(playingVoiceMessageId = null, voicePlaybackProgress = 0f) }
            }
        }
    }

    // --- VoIP Calls (WhatsApp & Telegram WebRTC Engine) ---
    fun startCall(
        chatId: String,
        isVideo: Boolean,
        channel: CallChannel = CallChannel.WHATSAPP_VOIP,
        direction: CallDirection = CallDirection.OUTGOING,
        peerPhoneOrHandle: String = "",
        customerId: String = ""
    ) {
        if (_uiState.value.activeCall != null) {
            pushToast("Call Already Active", "Finish or hold the current call first", 0xFFF59E0B)
            return
        }
        val thread = _uiState.value.threads.firstOrNull { it.id == chatId }
        val customer = _uiState.value.customers.firstOrNull {
            it.id == customerId || it.linkedChatId == chatId
        }
        val peerMember = thread?.let { t ->
            val peerId = t.memberIds.firstOrNull { it != _uiState.value.currentUser.id }
            _uiState.value.members.firstOrNull { it.id == peerId }
        }
        val resolvedName = customer?.displayName ?: thread?.title ?: "Contact"
        val resolvedPhoto = customer?.primaryPhotoUrl ?: peerMember?.photoUrl
        val resolvedHandle = peerPhoneOrHandle.ifBlank {
            customer?.phones?.firstOrNull()?.e164 ?: customer?.telegram?.handle ?: ""
        }
        val resolvedCallId = "call_${UUID.randomUUID().toString().take(8)}"
        val sdpRef = "sdp_${UUID.randomUUID().toString().take(6)}"

        callTimerJob?.cancel()
        _uiState.update {
            it.copy(
                activeCall = ActiveCallState(
                    callId = resolvedCallId,
                    chatId = chatId,
                    customerId = customer?.id ?: customerId,
                    peerName = resolvedName,
                    peerSubtitle = "${channel.label} • ${if (isVideo) "Video" else "Voice"} • Ringing…",
                    peerPhotoUrl = resolvedPhoto,
                    peerPhoneOrHandle = resolvedHandle,
                    channel = channel,
                    direction = direction,
                    isVideo = isVideo,
                    status = CallStatus.RINGING,
                    isRinging = true,
                    isCameraOn = isVideo,
                    sdpOfferRef = sdpRef
                )
            )
        }
        appendAudit(channel.label, resolvedCallId, "CALL_OUTGOING_START", "-", "$resolvedName (${if (isVideo) "Video" else "Audio"})")

        callTimerJob = viewModelScope.launch {
            val rtc = withContext(Dispatchers.IO) {
                com.example.calls.WebRtcCallEngine.startLiveSession(
                    context = getApplication(),
                    callId = resolvedCallId,
                    isVideo = isVideo,
                    speakerOn = isVideo
                )
                com.example.calls.WebRtcCallEngine.createCallOfferSnapshot(
                    context = getApplication(),
                    callId = resolvedCallId,
                    iceRestart = false
                )
            }
            _uiState.update { s ->
                s.activeCall?.let { call ->
                    s.copy(
                        activeCall = call.copy(
                            status = CallStatus.CONNECTED,
                            isRinging = false,
                            sdpOfferRef = rtc.sdpOfferRef,
                            peerSubtitle = "${call.channel.label} • ${rtc.sdpPreviewLine}"
                        )
                    )
                } ?: s
            }
            startCallTimerLoop()
        }
    }

    private fun startCallTimerLoop() {
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            while (_uiState.value.activeCall != null) {
                delay(1000)
                _uiState.update { s ->
                    val call = s.activeCall ?: return@update s
                    if (call.status == CallStatus.CONNECTED && !call.isOnHold && !call.isReconnecting) {
                        s.copy(activeCall = call.copy(elapsedSeconds = call.elapsedSeconds + 1))
                    } else s
                }
            }
        }
    }

    fun simulateIncomingCall(customerId: String? = null, isVideo: Boolean = false) {
        if (_uiState.value.activeCall != null) {
            pushToast("Busy", "Already on another call", 0xFFF59E0B)
            return
        }
        val customer = _uiState.value.customers.firstOrNull { it.id == customerId }
            ?: _uiState.value.customers.firstOrNull()
        val chatId = customer?.linkedChatId ?: _uiState.value.selectedChatId ?: DharmStarterData.DHARM_AI_CHAT_ID
        val callId = "call_${UUID.randomUUID().toString().take(8)}"
        callTimerJob?.cancel()
        _uiState.update {
            it.copy(
                activeCall = ActiveCallState(
                    callId = callId,
                    chatId = chatId,
                    customerId = customer?.id.orEmpty(),
                    peerName = customer?.displayName ?: "Incoming Caller",
                    peerSubtitle = if (isVideo) "Incoming Encrypted Video Call…" else "Incoming Encrypted Voice Call…",
                    peerPhotoUrl = customer?.primaryPhotoUrl,
                    peerPhoneOrHandle = customer?.phones?.firstOrNull()?.e164.orEmpty(),
                    channel = CallChannel.WHATSAPP_VOIP,
                    direction = CallDirection.INCOMING,
                    isVideo = isVideo,
                    status = CallStatus.RINGING,
                    isRinging = true,
                    isIncomingWaiting = true,
                    isCameraOn = isVideo,
                    sdpOfferRef = "sdp_in_${UUID.randomUUID().toString().take(5)}"
                )
            )
        }
    }

    fun presentOutgoingCloudCall(
        callId: String,
        peerName: String,
        convId: String,
        isVideo: Boolean,
        callbacks: CloudCallCallbacks
    ) {
        if (_uiState.value.activeCall != null) {
            pushToast("Call Already Active", "Finish the current call first", 0xFFF59E0B)
            return
        }
        callTimerJob?.cancel()
        activeCloudCallbacks = callbacks
        val targetChatId = convId.ifBlank { _uiState.value.selectedChatId ?: DharmStarterData.DHARM_AI_CHAT_ID }
        _uiState.update {
            it.copy(
                activeCall = ActiveCallState(
                    callId = callId,
                    chatId = targetChatId,
                    peerName = peerName.ifBlank { "Sangam Peer" },
                    peerSubtitle = "Sangam Cloud WebRTC • Ringing peer device…",
                    channel = CallChannel.WHATSAPP_VOIP,
                    direction = CallDirection.OUTGOING,
                    isVideo = isVideo,
                    status = CallStatus.RINGING,
                    isRinging = true,
                    isIncomingWaiting = false,
                    isCameraOn = isVideo,
                    isSpeakerOn = isVideo,
                    audioOutputRoute = if (isVideo) "Speakerphone" else "Phone / Earpiece",
                    sdpOfferRef = "cloud_$callId"
                )
            )
        }
        appendAudit("CLOUD_WEBRTC", callId, "CLOUD_CALL_OUTGOING", "-", "$peerName (${if (isVideo) "Video" else "Audio"})")
    }

    fun presentIncomingCloudCall(
        callId: String,
        peerName: String,
        peerHandle: String,
        convId: String,
        isVideo: Boolean,
        callbacks: CloudCallCallbacks
    ) {
        val existing = _uiState.value.activeCall
        if (existing != null) return
        callTimerJob?.cancel()
        activeCloudCallbacks = callbacks
        val targetChatId = convId.ifBlank { _uiState.value.selectedChatId ?: DharmStarterData.DHARM_AI_CHAT_ID }
        _uiState.update {
            it.copy(
                activeCall = ActiveCallState(
                    callId = callId,
                    chatId = targetChatId,
                    peerName = peerName.ifBlank { "Incoming Caller" },
                    peerSubtitle = if (isVideo) "Incoming Cloud Video Call…" else "Incoming Cloud Voice Call…",
                    peerPhoneOrHandle = peerHandle,
                    channel = CallChannel.WHATSAPP_VOIP,
                    direction = CallDirection.INCOMING,
                    isVideo = isVideo,
                    status = CallStatus.RINGING,
                    isRinging = true,
                    isIncomingWaiting = true,
                    isCameraOn = isVideo,
                    isSpeakerOn = isVideo,
                    audioOutputRoute = if (isVideo) "Speakerphone" else "Phone / Earpiece",
                    sdpOfferRef = "cloud_$callId"
                )
            )
        }
        appendAudit("CLOUD_WEBRTC", callId, "CLOUD_CALL_INCOMING", "-", "$peerName (${if (isVideo) "Video" else "Audio"})")
    }

    fun markCloudCallConnected(callId: String) {
        val call = _uiState.value.activeCall ?: return
        if (call.callId != callId) return
        _uiState.update { s ->
            s.activeCall?.let { current ->
                s.copy(
                    activeCall = current.copy(
                        isIncomingWaiting = false,
                        isRinging = false,
                        status = CallStatus.CONNECTED,
                        peerSubtitle = "Live P2P Audio/Video Connected"
                    )
                )
            } ?: s
        }
        startCallTimerLoop()
    }

    fun terminateCloudCallRemotely(callId: String, reason: String) {
        val call = _uiState.value.activeCall ?: return
        if (call.callId != callId) return
        activeCloudCallbacks = null
        endCallInternal(
            call = call,
            overrideStatus = if (reason == "declined") CallStatus.REJECTED else CallStatus.ENDED,
            overrideReason = if (reason == "declined") "Declined by peer" else "Ended by peer"
        )
        pushToast(
            title = if (reason == "declined") "Call Declined" else "Call Ended",
            body = "${call.peerName} ${if (reason == "declined") "declined the call" else "ended the call"}"
        )
    }

    fun acceptIncomingCall() {
        val call = _uiState.value.activeCall ?: return
        val cloudCb = activeCloudCallbacks
        if (cloudCb != null) {
            _uiState.update {
                it.copy(
                    activeCall = call.copy(
                        isIncomingWaiting = false,
                        isRinging = false,
                        status = CallStatus.CONNECTED,
                        peerSubtitle = "Cloud WebRTC • Connecting P2P…"
                    )
                )
            }
            appendAudit(call.channel.label, call.callId, "CALL_ACCEPTED", "RINGING", "CONNECTED")
            startCallTimerLoop()
            cloudCb.onAccept(call.callId)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            com.example.calls.WebRtcCallEngine.startLiveSession(
                context = getApplication(),
                callId = call.callId,
                isVideo = call.isVideo,
                speakerOn = call.isVideo
            )
        }
        _uiState.update {
            it.copy(
                activeCall = call.copy(
                    isIncomingWaiting = false,
                    isRinging = false,
                    status = CallStatus.CONNECTED,
                    peerSubtitle = "${call.channel.label} • Live WebRTC Audio/Video"
                )
            )
        }
        appendAudit(call.channel.label, call.callId, "CALL_ACCEPTED", "RINGING", "CONNECTED")
        startCallTimerLoop()
    }

    fun declineIncomingCall(quickReplyText: String? = null) {
        val call = _uiState.value.activeCall ?: return
        val cloudCb = activeCloudCallbacks
        activeCloudCallbacks = null
        cloudCb?.onDecline?.invoke(call.callId)
        callTimerJob?.cancel()
        com.example.calls.WebRtcCallEngine.stopLiveSession()
        val now = System.currentTimeMillis()
        val record = CallRecord(
            id = call.callId.ifBlank { "call_${UUID.randomUUID().toString().take(8)}" },
            customerId = call.customerId,
            chatId = call.chatId,
            channel = call.channel,
            direction = CallDirection.INCOMING,
            type = if (call.isVideo) CallType.VIDEO else CallType.AUDIO,
            peerName = call.peerName,
            peerPhotoUrl = call.peerPhotoUrl,
            peerPhoneOrHandle = call.peerPhoneOrHandle,
            status = CallStatus.REJECTED,
            durationSec = 0,
            networkQuality = call.networkQuality,
            endReason = if (quickReplyText != null) "Declined with quick reply" else "Declined",
            startedAtUtc = PhoneAndValidationUtils.utcTimestampNow(now),
            startedAtIst = PhoneAndValidationUtils.istTimestampNow(now),
            sdpOfferRef = call.sdpOfferRef,
            iceRestartCount = call.iceRestartCount
        )
        _uiState.update { state ->
            val extraMsg = if (!quickReplyText.isNullOrBlank()) {
                listOf(
                    ChatMessage(
                        id = "msg_${UUID.randomUUID().toString().take(8)}",
                        chatId = call.chatId,
                        senderId = DharmStarterData.CURRENT_USER_ID,
                        timestampLabel = currentTimeLabel(),
                        timestampMillis = now,
                        kind = MessageKind.TEXT,
                        text = quickReplyText,
                        deliveryStatus = MessageDeliveryStatus.SENT
                    )
                )
            } else emptyList()
            state.copy(
                activeCall = null,
                callRecords = listOf(record) + state.callRecords,
                messages = state.messages + extraMsg
            )
        }
        appendAudit(call.channel.label, record.id, "CALL_DECLINED", "RINGING", quickReplyText ?: "DECLINED")
        scheduleSnapshotSave()
        if (!quickReplyText.isNullOrBlank()) {
            pushToast("Quick Reply Sent", quickReplyText)
        }
    }

    fun toggleCallMute() = updateCall {
        val next = !it.isMuted
        com.example.calls.WebRtcCallEngine.setMuted(next)
        it.copy(isMuted = next)
    }

    fun toggleCallSpeaker() = updateCall {
        val next = !it.isSpeakerOn
        com.example.calls.WebRtcCallEngine.setSpeakerphone(next)
        it.copy(
            isSpeakerOn = next,
            audioOutputRoute = if (next) "Speakerphone" else "Phone / Earpiece"
        )
    }

    fun cycleAudioOutputRoute() = updateCall { call ->
        val routes = listOf("Phone / Earpiece", "Speakerphone", "Bluetooth Headset")
        val nextIdx = (routes.indexOf(call.audioOutputRoute) + 1) % routes.size
        val nextRoute = routes[nextIdx]
        val speaker = nextRoute == "Speakerphone"
        com.example.calls.WebRtcCallEngine.setSpeakerphone(speaker)
        call.copy(audioOutputRoute = nextRoute, isSpeakerOn = speaker)
    }

    fun toggleCallCamera() = updateCall {
        val next = !it.isCameraOn
        com.example.calls.WebRtcCallEngine.enableLocalVideo(getApplication(), next)
        it.copy(isCameraOn = next)
    }

    fun toggleCallCameraFacing() = updateCall {
        val next = !it.cameraFacingFront
        com.example.calls.WebRtcCallEngine.flipCamera()
        pushToast("Camera", if (next) "Front camera active" else "Rear camera active")
        it.copy(cameraFacingFront = next)
    }

    fun toggleCallScreenShare() = updateCall { it.copy(isScreenSharing = !it.isScreenSharing) }

    fun toggleCallHold() = updateCall { call ->
        val nextHold = !call.isOnHold
        com.example.calls.WebRtcCallEngine.setMuted(nextHold || call.isMuted)
        call.copy(
            isOnHold = nextHold,
            status = if (nextHold) CallStatus.HOLD else CallStatus.CONNECTED
        )
    }

    fun requestVideoUpgrade() = updateCall { call ->
        if (call.isVideo) call else call.copy(pendingVideoUpgradeRequest = true)
    }

    fun respondVideoUpgrade(accept: Boolean) = updateCall { call ->
        if (accept) {
            com.example.calls.WebRtcCallEngine.enableLocalVideo(getApplication(), true)
            pushToast("Video Enabled", "Live camera activated on call")
            call.copy(pendingVideoUpgradeRequest = false, isVideo = true, isCameraOn = true)
        } else {
            pushToast("Stayed on Audio", "Video upgrade declined")
            call.copy(pendingVideoUpgradeRequest = false)
        }
    }

    fun downgradeVideoToAudio() = updateCall {
        com.example.calls.WebRtcCallEngine.enableLocalVideo(getApplication(), false)
        pushToast("Audio Only", "Camera disabled — stayed connected")
        it.copy(isVideo = false, isCameraOn = false)
    }

    fun toggleCallKeypad() = updateCall { it.copy(showKeypad = !it.showKeypad) }

    fun pressDtmfDigit(digit: String) = updateCall {
        it.copy(dtmfBuffer = (it.dtmfBuffer + digit).takeLast(18))
    }

    fun cycleNetworkQuality() = updateCall { call ->
        val all = NetworkQuality.entries
        val next = all[(all.indexOf(call.networkQuality) + 1) % all.size]
        call.copy(networkQuality = next)
    }

    fun attemptIceRestart() {
        val call = _uiState.value.activeCall ?: return
        if (call.iceRestartCount >= 3) {
            pushToast("ICE Restart Limit", "Max 3 reconnect attempts reached", 0xFFFB7185)
            return
        }
        val nextCount = call.iceRestartCount + 1
        _uiState.update {
            it.copy(
                activeCall = call.copy(
                    isReconnecting = true,
                    iceRestartCount = nextCount,
                    networkQuality = NetworkQuality.FAIR
                )
            )
        }
        appendAudit(call.channel.label, call.callId, "ICE_RESTART", "Attempt ${call.iceRestartCount}", "Attempt $nextCount")
        val cloudCb = activeCloudCallbacks
        if (cloudCb != null) {
            cloudCb.onIceRestart(call.callId)
            viewModelScope.launch {
                delay(900)
                updateCall { c ->
                    c.copy(
                        isReconnecting = false,
                        networkQuality = NetworkQuality.GOOD,
                        peerSubtitle = "Cloud WebRTC • ICE Restart #$nextCount"
                    )
                }
            }
            return
        }
        viewModelScope.launch {
            val rtc = withContext(Dispatchers.IO) {
                com.example.calls.WebRtcCallEngine.createCallOfferSnapshot(
                    context = getApplication(),
                    callId = call.callId,
                    iceRestart = true
                )
            }
            delay(900)
            updateCall { c ->
                c.copy(
                    isReconnecting = false,
                    networkQuality = NetworkQuality.GOOD,
                    sdpOfferRef = rtc.sdpOfferRef,
                    peerSubtitle = "${c.channel.label} • ${rtc.sdpPreviewLine}"
                )
            }
            pushToast("Call Reconnected", "ICE restart #$nextCount (${rtc.iceUfrag})")
        }
    }

    private fun updateCall(transform: (ActiveCallState) -> ActiveCallState) {
        _uiState.update { s -> s.activeCall?.let { s.copy(activeCall = transform(it)) } ?: s }
    }

    fun endCall() {
        val cloudCb = activeCloudCallbacks
        activeCloudCallbacks = null
        val call = _uiState.value.activeCall
        if (call != null) {
            cloudCb?.onEnd?.invoke(call.callId)
        } else {
            callTimerJob?.cancel()
            com.example.calls.WebRtcCallEngine.stopLiveSession()
            return
        }
        endCallInternal(call = call, overrideStatus = null, overrideReason = null)
    }

    private fun endCallInternal(
        call: ActiveCallState,
        overrideStatus: CallStatus?,
        overrideReason: String?
    ) {
        callTimerJob?.cancel()
        com.example.calls.WebRtcCallEngine.stopLiveSession()
        val durationLabel = String.format("%02d:%02d", call.elapsedSeconds / 60, call.elapsedSeconds % 60)
        val kindLabel = if (call.isVideo) "Video Call" else "Voice Call"
        val now = System.currentTimeMillis()
        val finalStatus = overrideStatus ?: when {
            call.isRinging && call.direction == CallDirection.OUTGOING -> CallStatus.MISSED
            else -> CallStatus.ENDED
        }
        val record = CallRecord(
            id = call.callId.ifBlank { "call_${UUID.randomUUID().toString().take(8)}" },
            customerId = call.customerId,
            chatId = call.chatId,
            channel = call.channel,
            direction = call.direction,
            type = if (call.isVideo) CallType.VIDEO else CallType.AUDIO,
            peerName = call.peerName,
            peerPhotoUrl = call.peerPhotoUrl,
            peerPhoneOrHandle = call.peerPhoneOrHandle,
            status = finalStatus,
            durationSec = call.elapsedSeconds,
            networkQuality = call.networkQuality,
            endReason = overrideReason ?: if (finalStatus == CallStatus.MISSED) "Unanswered" else "Completed",
            startedAtUtc = PhoneAndValidationUtils.utcTimestampNow(now - call.elapsedSeconds * 1000L),
            startedAtIst = PhoneAndValidationUtils.istTimestampNow(now - call.elapsedSeconds * 1000L),
            endedAtMillis = now,
            sdpOfferRef = call.sdpOfferRef,
            iceRestartCount = call.iceRestartCount
        )
        val logMsg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = call.chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = now,
            kind = MessageKind.CALL_LOG,
            text = "${call.channel.label} $kindLabel • ${finalStatus.label} • $durationLabel",
            deliveryStatus = MessageDeliveryStatus.SEEN
        )
        _uiState.update {
            it.copy(
                activeCall = null,
                callRecords = listOf(record) + it.callRecords,
                messages = it.messages + logMsg
            )
        }
        appendAudit(call.channel.label, record.id, "CALL_ENDED", "ACTIVE", "${finalStatus.label} ($durationLabel)")
        scheduleSnapshotSave()
    }

    fun deleteCallRecord(callId: String) {
        _uiState.update { state ->
            state.copy(callRecords = state.callRecords.filterNot { it.id == callId })
        }
        appendAudit("VOIP", callId, "CALL_LOG_DELETED", "Present", "Soft-deleted from UI")
        scheduleSnapshotSave()
        pushToast("Call Log Removed", "Deleted entry (audit preserved)")
    }

    // --- Stories ---
    fun openStory(storyId: String?) {
        _uiState.update { state ->
            state.copy(
                activeStoryId = storyId,
                stories = if (storyId != null) {
                    state.stories.map { if (it.id == storyId) it.copy(isViewed = true) else it }
                } else state.stories
            )
        }
        if (storyId != null) scheduleSnapshotSave()
    }

    fun addStory(title: String, body: String, tag: String) {
        addStoryWithPhoto(title, body, tag, null)
    }

    fun addStoryWithPhoto(title: String, body: String, tag: String, mediaUri: String?) {
        if (title.isBlank() || body.isBlank()) return
        val story = TechStory(
            id = "st_${UUID.randomUUID().toString().take(6)}",
            authorId = DharmStarterData.CURRENT_USER_ID,
            title = title.trim(),
            body = body.trim(),
            changelogTag = tag.ifBlank { "UPDATE" }.uppercase(),
            timestampLabel = "Just now",
            accentHex = 0xFF10F0A8,
            viewers = emptyList(),
            isViewed = false,
            mediaUriString = mediaUri
        )
        _uiState.update { it.copy(stories = listOf(story) + it.stories, showCreateStoryModal = false) }
        appendAudit("STORY", story.id, "STORY_PUBLISHED", "-", story.title)
        scheduleSnapshotSave()
        pushToast("Story Published", story.title)
    }

    // --- Modals & Drawers ---
    fun setChatInfoOpen(open: Boolean) = _uiState.update { it.copy(isChatInfoOpen = open) }
    fun setFileVaultOpen(open: Boolean) = _uiState.update { it.copy(isFileVaultOpen = open) }
    fun setSprintBoardOpen(open: Boolean) = _uiState.update { it.copy(isSprintBoardOpen = open) }
    fun setDealsBoardOpen(open: Boolean) = _uiState.update { it.copy(isDealsBoardOpen = open) }
    fun setSettingsOpen(open: Boolean) = _uiState.update { it.copy(isSettingsOpen = open) }
    fun setQuickSearchOpen(open: Boolean) = _uiState.update { it.copy(isQuickSearchOpen = open) }
    fun setSnippetModalOpen(open: Boolean) = _uiState.update { it.copy(showSnippetModal = open) }
    fun setPollModalOpen(open: Boolean) = _uiState.update { it.copy(showPollModal = open) }
    fun setDealModalOpen(open: Boolean) = _uiState.update { it.copy(showDealModal = open) }
    fun setNewRoomModalOpen(open: Boolean) = _uiState.update { it.copy(showNewRoomModal = open) }
    fun openTaskModal(prefillTitle: String = "", type: TaskType = TaskType.TASK) {
        _uiState.update { it.copy(showTaskModal = true, taskPrefillTitle = prefillTitle, taskPrefillType = type) }
    }
    fun closeTaskModal() = _uiState.update { it.copy(showTaskModal = false) }
    fun setCreateStoryModalOpen(open: Boolean) = _uiState.update { it.copy(showCreateStoryModal = open) }
    fun openAiMediaStudio(tab: Int = 0, referenceUri: Uri? = null) = _uiState.update {
        it.copy(
            showAiMediaModal = true,
            aiMediaInitialTab = tab.coerceIn(0, 2),
            aiMediaInitialReferenceUri = referenceUri,
            aiErrorBanner = null
        )
    }

    fun openRemixForAttachment(item: AttachmentItem) {
        val uri = item.uriString?.let { runCatching { Uri.parse(it) }.getOrNull() }
        openAiMediaStudio(tab = 1, referenceUri = uri)
    }

    fun retryLastMediaGeneration() {
        val action = lastMediaRetryAction
        if (action != null && !_uiState.value.isGeneratingMedia) {
            action.invoke()
        }
    }

    fun closeAiMediaModal() = _uiState.update { it.copy(showAiMediaModal = false) }

    // --- Settings & Admin Controls ---
    fun updateSettings(transform: (WorkspaceSettings) -> WorkspaceSettings) {
        _uiState.update { state ->
            val next = transform(state.settings)
            viewModelScope.launch { persistence.saveSettings(next) }
            state.copy(settings = next)
        }
    }

    fun setThemeMode(mode: AppThemeMode) = updateSettings { it.copy(themeMode = mode) }
    fun setTextureStyle(texture: WallpaperTexture) = updateSettings { it.copy(textureStyle = texture) }
    fun setAnimationLevel(level: AnimationLevel) = updateSettings { it.copy(animationLevel = level) }
    fun setLayoutPreviewMode(mode: LayoutPreviewMode) = updateSettings { it.copy(layoutPreviewMode = mode) }
    fun setUserFocusMode(mode: UserFocusMode) {
        updateSettings { it.copy(userFocusMode = mode) }
        pushToast("Mode Updated", "${mode.label} enabled")
    }
    fun setAiPersona(persona: DharmAiPersona) {
        updateSettings { it.copy(aiPersona = persona) }
        pushToast("Sangam AI Mode", "${persona.label} activated")
    }

    fun unlockAdmin(pinInput: String): Boolean {
        val ok = SecurityUtils.verifySecret(pinInput, _uiState.value.settings.adminPin)
        if (ok) {
            if (!SecurityUtils.isHashedSecret(_uiState.value.settings.adminPin)) {
                updateSettings { it.copy(adminPin = SecurityUtils.hashSecretStrong(pinInput)) }
            }
            _uiState.update { it.copy(isAdminUnlocked = true) }
            pushToast("Admin Unlocked", "Workspace admin controls enabled")
        }
        return ok
    }

    fun lockAdmin() = _uiState.update { it.copy(isAdminUnlocked = false) }

    fun updateAdminPin(newPin: String) {
        val clean = newPin.filter(Char::isDigit).take(6)
        if (clean.length < 4) return
        updateSettings { it.copy(adminPin = SecurityUtils.hashSecretStrong(clean)) }
        appendAudit("SECURITY", "ADMIN_PIN", "ADMIN_PIN_CHANGED", "****", "****")
        pushToast("Security", "Admin PIN updated securely")
    }

    fun updateMemberStatus(memberId: String, status: LiveDevStatus) {
        _uiState.update { state ->
            state.copy(members = state.members.map { if (it.id == memberId) it.copy(status = status) else it })
        }
        scheduleSnapshotSave()
    }

    // --- WhatsApp & Instagram Social Features ---
    fun setDisappearingMode(chatId: String, mode: DisappearingMode) {
        _uiState.update { state ->
            state.copy(
                threads = state.threads.map {
                    if (it.id == chatId) it.copy(disappearingMode = mode) else it
                }
            )
        }
        scheduleSnapshotSave()
        pushToast("Disappearing Messages", if (mode == DisappearingMode.OFF) "Turned off" else "Auto-expire: ${mode.label}")
    }

    fun toggleLockChat(chatId: String) {
        var nowLocked = false
        _uiState.update { state ->
            state.copy(
                threads = state.threads.map {
                    if (it.id == chatId) {
                        nowLocked = !it.isLocked
                        it.copy(isLocked = nowLocked)
                    } else it
                }
            )
        }
        scheduleSnapshotSave()
        pushToast("Chat Lock", if (nowLocked) "Protected with Admin PIN" else "Chat unlocked")
    }

    fun toggleBookmarkMessage(messageId: String) {
        var saved = false
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map {
                    if (it.id == messageId) {
                        saved = !it.isBookmarked
                        it.copy(isBookmarked = saved)
                    } else it
                }
            )
        }
        scheduleSnapshotSave()
        pushToast("Saved", if (saved) "Bookmarked to your IG collection" else "Removed from saved")
    }

    fun markViewOnceOpened(messageId: String) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map {
                    if (it.id == messageId) it.copy(viewOnceOpened = true) else it
                }
            )
        }
        scheduleSnapshotSave()
    }

    fun addPostComment(messageId: String, text: String) {
        addPostReplyComment(messageId, text, null)
    }

    fun addPostReplyComment(messageId: String, text: String, replyToAuthor: String? = null) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val me = _uiState.value.currentUser
        val newComment = PostComment(
            id = "cmt_${UUID.randomUUID().toString().take(8)}",
            authorName = me.name,
            text = clean,
            timestampLabel = currentTimeLabel(),
            authorId = me.id,
            replyToAuthor = replyToAuthor?.trim()?.takeIf { it.isNotEmpty() }
        )
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) msg.copy(comments = msg.comments + newComment) else msg
                }
            )
        }
        scheduleSnapshotSave()
    }

    fun toggleCommentLike(messageId: String, commentId: String) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(
                            comments = msg.comments.map { c ->
                                if (c.id == commentId) {
                                    val nextLiked = !c.likedByMe
                                    c.copy(
                                        likedByMe = nextLiked,
                                        likeCount = (c.likeCount + if (nextLiked) 1 else -1).coerceAtLeast(0)
                                    )
                                } else c
                            }
                        )
                    } else msg
                }
            )
        }
        scheduleSnapshotSave()
    }

    fun deletePostComment(messageId: String, commentId: String) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(comments = msg.comments.filterNot { it.id == commentId })
                    } else msg
                }
            )
        }
        scheduleSnapshotSave()
        pushToast("Comment Removed", "Comment deleted")
    }

    fun suggestSmartCommentForPost(postText: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            aiRepository.suggestSmartComment(postText)
                .onSuccess { suggestion -> onReady(suggestion.trim()) }
                .onFailure { err ->
                    pushToast("Sangam AI", err.message ?: "Could not suggest comment", 0xFFFB7185)
                }
        }
    }

    fun toggleLikeStory(storyId: String) {
        var liked = false
        _uiState.update { state ->
            state.copy(
                stories = state.stories.map { st ->
                    if (st.id == storyId) {
                        liked = !st.likedByMe
                        st.copy(
                            likedByMe = liked,
                            likeCount = (st.likeCount + if (liked) 1 else -1).coerceAtLeast(0)
                        )
                    } else st
                }
            )
        }
        scheduleSnapshotSave()
        if (liked) triggerBurst(listOf("❤️", "🔥", "✨"), intense = false)
    }

    fun replyToStory(storyId: String, replyText: String) {
        val clean = replyText.trim()
        if (clean.isEmpty()) return
        val story = _uiState.value.stories.firstOrNull { it.id == storyId } ?: return
        val targetChatId = _uiState.value.threads.firstOrNull {
            it.type == ChatType.DIRECT && story.authorId in it.memberIds
        }?.id ?: _uiState.value.threads.firstOrNull()?.id ?: DharmStarterData.DHARM_AI_CHAT_ID
        val newMsg = ChatMessage(
            id = "m_${UUID.randomUUID().toString().take(8)}",
            chatId = targetChatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TEXT,
            text = "Replied to story \"${story.title}\": $clean",
            deliveryStatus = MessageDeliveryStatus.SENT
        )
        _uiState.update { it.copy(messages = it.messages + newMsg) }
        scheduleSnapshotSave()
        pushToast("Story Reply Sent", clean)
        if (targetChatId == DharmStarterData.DHARM_AI_CHAT_ID) {
            triggerDharmAiStreamReply(targetChatId, clean)
        }
    }

    // --- Language, Pure Black / Light Toggle & Lightbox ---
    fun setLanguage(lang: AppLanguage) {
        updateSettings { it.copy(language = lang) }
        appendAudit("SYSTEM", lang.code, "LANGUAGE_CHANGED", _uiState.value.settings.language.code, lang.code)
        pushToast("Language", "${lang.nativeLabel} (${lang.shortBadge})")
    }

    fun cycleLanguage() {
        val all = AppLanguage.entries
        val next = all[(all.indexOf(_uiState.value.settings.language) + 1) % all.size]
        setLanguage(next)
    }

    fun togglePureBlackLight() {
        val current = _uiState.value.settings.themeMode
        val next = if (current == AppThemeMode.LIGHT_DAY) AppThemeMode.DEEP_DARK else AppThemeMode.LIGHT_DAY
        setThemeMode(next)
        appendAudit("SYSTEM", "theme", "THEME_TOGGLED", current.label, next.label)
        pushToast("Theme", next.label)
    }

    fun openPhotoLightbox(item: LightboxPhotoItem?) {
        _uiState.update { it.copy(activeLightboxPhoto = item) }
    }

    fun openRevisionHistory(message: ChatMessage?) {
        _uiState.update { it.copy(revisionHistoryMessage = message) }
    }

    fun toggleSimulateOffline() {
        val next = !_uiState.value.settings.simulateOffline
        updateSettings { it.copy(simulateOffline = next) }
        appendAudit("NETWORK", "offline_mode", "SIMULATE_OFFLINE", (!next).toString(), next.toString())
        pushToast(if (next) "Offline Mode Enabled" else "Back Online", if (next) "Outgoing sends will queue" else "Ready to sync")
        if (!next && _uiState.value.offlineQueue.isNotEmpty()) {
            syncOfflineQueue()
        }
    }

    fun retryFailedMessage(messageId: String) {
        val msg = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return
        val nextRetry = msg.retryCount + 1
        val backoffSec = when (nextRetry) {
            1 -> 2
            2 -> 5
            3 -> 10
            else -> 30
        }
        _uiState.update { s ->
            s.copy(
                messages = s.messages.map {
                    if (it.id == messageId) {
                        it.copy(
                            retryCount = nextRetry,
                            isFailed = false,
                            isQueuedOffline = false,
                            deliveryStatus = MessageDeliveryStatus.SENDING
                        )
                    } else it
                }
            )
        }
        appendAudit("CHAT", messageId, "RETRY_FAILED_MSG", "retry=${msg.retryCount}", "retry=$nextRetry (${backoffSec}s backoff)")
        viewModelScope.launch {
            delay(500)
            updateMessageDelivery(messageId, MessageDeliveryStatus.DELIVERED)
            _uiState.update { s ->
                s.copy(offlineQueue = s.offlineQueue.filterNot { it.messageId == messageId })
            }
            scheduleSnapshotSave()
            pushToast("Delivered", "Retry #$nextRetry succeeded")
        }
    }

    fun syncOfflineQueue() {
        val pending = _uiState.value.offlineQueue
        if (pending.isEmpty()) {
            pushToast("Offline Queue", "Everything is already synced")
            return
        }
        if (_uiState.value.settings.simulateOffline) {
            updateSettings { it.copy(simulateOffline = false) }
        }
        viewModelScope.launch {
            val ids = pending.map { it.messageId }.toSet()
            delay(450)
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map { msg ->
                        if (msg.id in ids) {
                            msg.copy(
                                isQueuedOffline = false,
                                isFailed = false,
                                deliveryStatus = MessageDeliveryStatus.DELIVERED
                            )
                        } else msg
                    },
                    offlineQueue = emptyList()
                )
            }
            appendAudit("OFFLINE_QUEUE", "batch_${ids.size}", "SYNC_OFFLINE_QUEUE", "${ids.size} queued", "0 queued")
            scheduleSnapshotSave()
            pushToast("Sync Complete", "Delivered ${ids.size} queued message(s)")
        }
    }

    fun retryAllFailedAndOfflineMessages() {
        val failedIds = _uiState.value.messages
            .filter { it.isFailed || it.isQueuedOffline }
            .map { it.id }
            .toSet()
        if (_uiState.value.settings.simulateOffline) {
            updateSettings { it.copy(simulateOffline = false) }
        }
        if (failedIds.isEmpty() && _uiState.value.offlineQueue.isEmpty()) {
            pushToast("All Synced", "No pending or failed messages")
            return
        }
        viewModelScope.launch {
            delay(400L)
            _uiState.update { s ->
                s.copy(
                    messages = s.messages.map { msg ->
                        if (msg.id in failedIds) {
                            msg.copy(
                                isFailed = false,
                                isQueuedOffline = false,
                                deliveryStatus = MessageDeliveryStatus.DELIVERED,
                                retryCount = msg.retryCount + 1
                            )
                        } else msg
                    },
                    offlineQueue = emptyList()
                )
            }
            scheduleSnapshotSave()
            pushToast("Outbox Sent", "Delivered ${failedIds.size} queued/failed message(s)")
        }
    }

    fun analyzeImageWithAi(uri: Uri, question: String) {
        _uiState.update { it.copy(isAiGenerating = true, aiErrorBanner = null, visionAnalysisResult = null) }
        viewModelScope.launch {
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            }
            if (bmp == null) {
                _uiState.update { it.copy(isAiGenerating = false, aiErrorBanner = "Could not load selected image.") }
                return@launch
            }
            val persona = _uiState.value.settings.aiPersona
            val res = aiRepository.analyzeImageWithGemini(bmp, question, persona)
            res.fold(
                onSuccess = { text ->
                    _uiState.update { it.copy(isAiGenerating = false, visionAnalysisResult = text.trim()) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isAiGenerating = false, aiErrorBanner = err.message ?: "Vision analysis failed.")
                    }
                }
            )
        }
    }

    fun rewriteTextInStudio(draft: String, toneOrLang: String) {
        if (draft.isBlank()) {
            pushToast("Sangam AI", "Enter or paste some text first.")
            return
        }
        _uiState.update { it.copy(isAiGenerating = true, aiErrorBanner = null, aiToneRewriteResult = null) }
        viewModelScope.launch {
            val persona = _uiState.value.settings.aiPersona
            val res = if (toneOrLang.startsWith("Translate:", ignoreCase = true)) {
                val lang = toneOrLang.substringAfter(":").trim().ifBlank { "English" }
                aiRepository.translateMessage(draft, lang)
            } else {
                aiRepository.rewriteDraftWithTone(draft, toneOrLang, persona)
            }
            res.fold(
                onSuccess = { out ->
                    _uiState.update { it.copy(isAiGenerating = false, aiToneRewriteResult = out.trim()) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isAiGenerating = false, aiErrorBanner = err.message ?: "Text rewrite failed.")
                    }
                }
            )
        }
    }

    fun clearStudioTextResults() {
        _uiState.update { it.copy(visionAnalysisResult = null, aiToneRewriteResult = null, superWorkResult = null) }
    }

    fun toggleAiDeepThinking() {
        val next = !_uiState.value.settings.aiDeepThinkingEnabled
        updateSettings { it.copy(aiDeepThinkingEnabled = next) }
        scheduleSnapshotSave()
        pushToast(
            if (next) "🧠 Super AI Deep Think ON" else "⚡ Fast AI Mode ON",
            if (next) "Gemini will reason deeper across all work & voice calls" else "Optimized for instant replies"
        )
    }

    fun setLiveAiCallOpen(open: Boolean) {
        _uiState.update { it.copy(showLiveAiCallSheet = open) }
    }

    fun runSuperWorkAssist(userRequest: String) {
        val clean = userRequest.trim()
        if (clean.isEmpty()) {
            pushToast("Sangam Super AI", "Describe what you need in plain words — no commands needed!")
            return
        }
        _uiState.update { it.copy(isAiGenerating = true, aiErrorBanner = null, superWorkResult = null) }
        viewModelScope.launch {
            val s = _uiState.value
            val areaProfile = s.settings.userAreaProfile
            val roleLabel = if (areaProfile.primaryRoleId == "custom" && areaProfile.customRoleTitle.isNotBlank()) {
                areaProfile.customRoleTitle
            } else {
                UniversalCatalog.roleById(areaProfile.primaryRoleId).title
            }
            val res = aiRepository.generateSuperWorkAssist(
                persona = s.settings.aiPersona,
                userRequest = clean,
                roleContext = "$roleLabel in ${areaProfile.displayArea}",
                deepThinking = s.settings.aiDeepThinkingEnabled
            )
            res.fold(
                onSuccess = { result ->
                    _uiState.update { it.copy(isAiGenerating = false, superWorkResult = result) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(isAiGenerating = false, aiErrorBanner = err.message ?: "Super Work AI failed.")
                    }
                }
            )
        }
    }

    fun requestLiveVoiceCallAi(
        spokenRequest: String,
        historyTurns: List<Pair<Boolean, String>>,
        onPartial: (String) -> Unit = {},
        onFinished: (Result<String>) -> Unit
    ) {
        viewModelScope.launch {
            val s = _uiState.value
            val areaProfile = s.settings.userAreaProfile
            val roleLabel = if (areaProfile.primaryRoleId == "custom" && areaProfile.customRoleTitle.isNotBlank()) {
                areaProfile.customRoleTitle
            } else {
                UniversalCatalog.roleById(areaProfile.primaryRoleId).title
            }
            val res = aiRepository.generateLiveCallReply(
                persona = s.settings.aiPersona,
                historyTurns = historyTurns,
                spokenRequest = spokenRequest,
                roleContext = "$roleLabel in ${areaProfile.displayArea}",
                deepThinking = s.settings.aiDeepThinkingEnabled,
                onPartialText = onPartial
            )
            onFinished(res)
        }
    }

    // --- Unified CRM & Omnichannel Modules (WhatsApp / Instagram / Telegram) ---
    fun selectCustomer(customerId: String) {
        _uiState.update { it.copy(selectedCustomerId = customerId) }
    }

    fun linkOrAddCustomer(
        displayName: String,
        companyName: String,
        rawPhone: String,
        rawIgHandle: String,
        rawTgTarget: String,
        tagsCsv: String,
        photoUrl: String? = null
    ) {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) {
            pushToast("Customer Required", "Display name cannot be empty", 0xFFFB7185)
            return
        }
        val phoneRes = if (rawPhone.isNotBlank()) PhoneAndValidationUtils.normalizePhone(rawPhone) else null
        if (phoneRes != null && !phoneRes.isValid) {
            pushToast("Invalid Phone", phoneRes.errorReason ?: "Invalid format", 0xFFFB7185)
            return
        }
        val igRes = if (rawIgHandle.isNotBlank()) PhoneAndValidationUtils.normalizeInstagramHandle(rawIgHandle) else null
        if (igRes != null && !igRes.isValid) {
            pushToast("Invalid Snapgram Handle", igRes.errorReason ?: "Invalid handle", 0xFFFB7185)
            return
        }
        val tgRes = if (rawTgTarget.isNotBlank()) PhoneAndValidationUtils.resolveTelegramTarget(rawTgTarget) else null
        if (tgRes != null && !tgRes.isValid) {
            pushToast("Invalid Skygram Target", tgRes.warning ?: "Invalid target", 0xFFFB7185)
            return
        }

        // Merge if an existing customer matches normalized E.164 phone or IG handle
        val existingMatch = _uiState.value.customers.firstOrNull { cust ->
            (phoneRes != null && cust.phones.any { it.e164 == phoneRes.e164 }) ||
                (igRes != null && cust.instagram?.handle == igRes.canonical)
        }

        val parsedTags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (existingMatch != null) {
            val merged = existingMatch.copy(
                primaryPhotoUrl = photoUrl ?: existingMatch.primaryPhotoUrl,
                displayName = cleanName,
                companyName = companyName.ifBlank { existingMatch.companyName },
                phones = if (phoneRes != null && existingMatch.phones.none { it.e164 == phoneRes.e164 }) {
                    existingMatch.phones + PhoneEntry(rawPhone, phoneRes.e164, phoneRes.countryCode, isPrimary = existingMatch.phones.isEmpty(), whatsappVerified = true)
                } else existingMatch.phones,
                instagram = if (igRes != null) {
                    (existingMatch.instagram ?: InstagramProfile(igRes.canonical, "ig_${UUID.randomUUID().toString().take(8)}")).copy(handle = igRes.canonical)
                } else existingMatch.instagram,
                telegram = if (tgRes != null) {
                    (existingMatch.telegram ?: TelegramProfile(tgRes.normalizedTarget, tgRes.chatId ?: 0L)).copy(
                        handle = tgRes.normalizedTarget,
                        chatId = tgRes.chatId ?: existingMatch.telegram?.chatId ?: 0L
                    )
                } else existingMatch.telegram,
                tags = (existingMatch.tags + parsedTags).distinct(),
                updatedAt = System.currentTimeMillis()
            )
            _uiState.update { state ->
                state.copy(
                    customers = state.customers.map { if (it.id == existingMatch.id) merged else it },
                    selectedCustomerId = existingMatch.id
                )
            }
            appendAudit("CRM", existingMatch.id, "CUSTOMER_MERGED", existingMatch.displayName, merged.displayName)
            scheduleSnapshotSave()
            pushToast("Customer Merged", "Linked channels onto ${merged.displayName}")
            return
        }

        val custId = "cust_${UUID.randomUUID().toString().take(7)}"
        val linkedChatId = "ch_${custId}"
        val newCustomer = UnifiedCustomer(
            id = custId,
            primaryPhotoUrl = photoUrl,
            displayName = cleanName,
            companyName = companyName.trim(),
            phones = phoneRes?.let {
                listOf(PhoneEntry(rawPhone, it.e164, it.countryCode, isPrimary = true, whatsappVerified = true))
            } ?: emptyList(),
            instagram = igRes?.let {
                InstagramProfile(handle = it.canonical, scopedUserId = "ig_${UUID.randomUUID().toString().take(8)}")
            },
            telegram = tgRes?.let {
                TelegramProfile(
                    handle = it.normalizedTarget,
                    chatId = it.chatId ?: kotlin.math.abs(it.normalizedTarget.hashCode().toLong()),
                    entityType = when (it.kind) {
                        com.example.utils.TelegramTargetKind.SUPERGROUP_OR_CHANNEL -> TelegramEntityType.SUPERGROUP
                        com.example.utils.TelegramTargetKind.BOT -> TelegramEntityType.BOT
                        else -> TelegramEntityType.USER
                    }
                )
            },
            tags = parsedTags,
            optIn = OptInConsent(whatsapp = phoneRes != null, timestampLabel = PhoneAndValidationUtils.istTimestampNow(), source = "CRM Entry"),
            linkedChatId = linkedChatId
        )
        _uiState.update { state ->
            state.copy(
                customers = listOf(newCustomer) + state.customers,
                selectedCustomerId = custId
            )
        }
        appendAudit("CRM", custId, "CUSTOMER_CREATED", "-", newCustomer.displayName)
        scheduleSnapshotSave()
        pushToast("Customer Linked", newCustomer.displayName)
    }

    fun updateCustomerPhone(customerId: String, rawPhone: String, reason: String) {
        val norm = PhoneAndValidationUtils.normalizePhone(rawPhone)
        if (!norm.isValid) {
            pushToast("Invalid Phone", norm.errorReason ?: "Invalid format", 0xFFFB7185)
            return
        }
        val cleanReason = reason.trim().ifEmpty { "Manual CRM update" }
        var oldNumber = ""
        _uiState.update { state ->
            state.copy(
                customers = state.customers.map { cust ->
                    if (cust.id != customerId) cust else {
                        oldNumber = cust.phones.firstOrNull()?.e164 ?: "None"
                        cust.copy(
                            phones = listOf(
                                PhoneEntry(
                                    raw = rawPhone,
                                    e164 = norm.e164,
                                    countryCode = norm.countryCode,
                                    isPrimary = true,
                                    whatsappVerified = true
                                )
                            ),
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                }
            )
        }
        appendAudit("WHATSAPP", customerId, "PHONE_UPDATED", oldNumber, "${norm.e164} ($cleanReason)")
        scheduleSnapshotSave()
        pushToast("Phone Updated", norm.formattedPreview)
    }

    fun toggleWhatsAppOptIn(customerId: String) {
        var newState = false
        _uiState.update { state ->
            state.copy(
                customers = state.customers.map { cust ->
                    if (cust.id != customerId) cust else {
                        newState = !cust.optIn.whatsapp
                        cust.copy(
                            optIn = OptInConsent(
                                whatsapp = newState,
                                timestampLabel = PhoneAndValidationUtils.istTimestampNow(),
                                source = if (newState) "CRM Opt-In Verified" else "Opted Out in CRM"
                            ),
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                }
            )
        }
        appendAudit("WHATSAPP", customerId, "OPT_IN_CHANGED", (!newState).toString(), newState.toString())
        scheduleSnapshotSave()
        pushToast("Opt-In Updated", if (newState) "Opt-In Enabled" else "Opt-In Disabled")
    }

    fun resetWhatsApp24hWindow(customerId: String) {
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            state.copy(
                customers = state.customers.map {
                    if (it.id == customerId) it.copy(lastInboundAtMillis = now, updatedAt = now) else it
                }
            )
        }
        appendAudit("WHATSAPP", customerId, "INBOUND_WINDOW_REFRESHED", "Expired/Old", "24:00:00 Open")
        scheduleSnapshotSave()
        pushToast("24h Window Open", "Customer inbound reply logged")
    }

    fun sendWhatsAppChannelMessage(
        customerId: String,
        text: String,
        template: WhatsAppTemplate? = null,
        simulateFailure: Boolean = false
    ): Boolean {
        val customer = _uiState.value.customers.firstOrNull { it.id == customerId } ?: return false
        val phone = customer.phones.firstOrNull()?.e164.orEmpty()
        if (!PhoneAndValidationUtils.normalizePhone(phone).isValid) {
            pushToast("Invalid Phone", "Enter a valid phone number first", 0xFFFB7185)
            return false
        }
        val windowRemainingMs = (customer.lastInboundAtMillis + 24 * 3_600_000L) - System.currentTimeMillis()
        if (windowRemainingMs <= 0L && template == null) {
            pushToast("24h Window Closed", "Select an approved ChatLine template", 0xFFF59E0B)
            return false
        }
        if (template != null && template.category == "MARKETING" && !customer.optIn.whatsapp) {
            pushToast("Opt-In Required", "Enable ChatLine Opt-In consent first", 0xFFFB7185)
            return false
        }
        if (text.isBlank() && template == null) return false

        val chatId = customer.linkedChatId ?: _uiState.value.selectedChatId ?: DharmStarterData.DHARM_AI_CHAT_ID
        val offline = _uiState.value.settings.simulateOffline
        val msgId = "msg_${UUID.randomUUID().toString().take(8)}"
        val msg = ChatMessage(
            id = msgId,
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TEXT,
            text = text.trim(),
            channel = ChannelType.WHATSAPP,
            templateId = template?.id,
            deliveryStatus = if (offline || simulateFailure) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.SENT,
            isQueuedOffline = offline,
            isFailed = simulateFailure,
            errorCode = if (simulateFailure) "WA_131026" else null,
            errorMessage = if (simulateFailure) "Recipient gateway timeout — tap Retry" else null
        )

        _uiState.update { state ->
            val queue = if (offline || simulateFailure) {
                listOf(
                    OfflineQueueItem(
                        id = "q_${UUID.randomUUID().toString().take(6)}",
                        messageId = msgId,
                        customerId = customerId,
                        chatId = chatId,
                        channel = ChannelType.WHATSAPP,
                        previewText = text.take(48),
                        createdAtIst = PhoneAndValidationUtils.istTimestampNow(),
                        lastError = msg.errorMessage ?: "Offline queued"
                    )
                ) + state.offlineQueue
            } else state.offlineQueue

            state.copy(
                messages = state.messages + msg,
                offlineQueue = queue
            )
        }
        appendAudit(
            "WHATSAPP",
            msgId,
            if (template != null) "WA_TEMPLATE_SEND" else "WA_MESSAGE_SEND",
            phone,
            text.take(50),
            status = when {
                simulateFailure -> "FAILED"
                offline -> "QUEUED"
                else -> "SENT"
            }
        )
        scheduleSnapshotSave()
        if (!offline && !simulateFailure) {
            viewModelScope.launch {
                delay(280)
                updateMessageDelivery(msgId, MessageDeliveryStatus.DELIVERED)
            }
            pushToast("ChatLine Sent", "Dispatched to $phone")
        } else if (simulateFailure) {
            pushToast("Delivery Failed (WA_131026)", "Saved for 1-tap retry", 0xFFFB7185)
        } else {
            pushToast("Queued Offline", "Saved to offline queue")
        }
        return !simulateFailure
    }

    fun updateInstagramHandle(customerId: String, rawHandle: String): Boolean {
        val norm = PhoneAndValidationUtils.normalizeInstagramHandle(rawHandle)
        if (!norm.isValid) {
            pushToast("Invalid Snapgram Handle", norm.errorReason ?: "Invalid handle", 0xFFFB7185)
            return false
        }
        var oldHandle = ""
        _uiState.update { state ->
            state.copy(
                customers = state.customers.map { cust ->
                    if (cust.id != customerId) cust else {
                        oldHandle = cust.instagram?.handle ?: "None"
                        val currentIg = cust.instagram ?: InstagramProfile(norm.canonical, "ig_${UUID.randomUUID().toString().take(8)}")
                        cust.copy(
                            instagram = currentIg.copy(handle = norm.canonical),
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                }
            )
        }
        appendAudit("INSTAGRAM", customerId, "IG_HANDLE_UPDATED", "@$oldHandle", norm.displayHandle)
        scheduleSnapshotSave()
        pushToast("Snapgram Updated", norm.displayHandle)
        return true
    }

    fun moveInstagramBucket(customerId: String, bucket: InstagramBucket) {
        var oldBucket = ""
        _uiState.update { state ->
            state.copy(
                customers = state.customers.map { cust ->
                    if (cust.id != customerId || cust.instagram == null) cust else {
                        oldBucket = cust.instagram.bucket.label
                        cust.copy(
                            instagram = cust.instagram.copy(
                                bucket = bucket,
                                unreadCount = if (bucket == InstagramBucket.ARCHIVED) 0 else cust.instagram.unreadCount
                            ),
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                }
            )
        }
        appendAudit("INSTAGRAM", customerId, "IG_BUCKET_MOVED", oldBucket, bucket.label)
        scheduleSnapshotSave()
        pushToast("Snapgram Inbox", "Moved to ${bucket.label}")
    }

    fun sendOrStageInstagramDm(
        customerId: String,
        text: String,
        isManualHandoff: Boolean,
        storyContext: String? = null
    ) {
        val customer = _uiState.value.customers.firstOrNull { it.id == customerId } ?: return
        val ig = customer.instagram ?: return
        val clean = text.trim()
        if (clean.isEmpty()) return
        val chatId = customer.linkedChatId ?: _uiState.value.selectedChatId ?: DharmStarterData.DHARM_AI_CHAT_ID
        val fullText = if (!storyContext.isNullOrBlank()) "[$storyContext] $clean" else clean
        val offline = _uiState.value.settings.simulateOffline && !isManualHandoff
        val msgId = "msg_${UUID.randomUUID().toString().take(8)}"

        val msg = ChatMessage(
            id = msgId,
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TEXT,
            text = if (isManualHandoff) "[IG Handoff Ready for @${ig.handle}] $fullText" else fullText,
            channel = ChannelType.INSTAGRAM,
            deliveryStatus = if (offline) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.SENT,
            isQueuedOffline = offline
        )
        _uiState.update { state ->
            state.copy(
                messages = state.messages + msg,
                customers = state.customers.map { c ->
                    if (c.id == customerId && c.instagram != null) {
                        c.copy(instagram = c.instagram.copy(unreadCount = 0))
                    } else c
                }
            )
        }
        appendAudit(
            "INSTAGRAM",
            msgId,
            if (isManualHandoff) "IG_MANUAL_HANDOFF_PREPARED" else "IG_DM_SENT",
            "@${ig.handle}",
            fullText.take(50)
        )
        scheduleSnapshotSave()
        if (!isManualHandoff && !offline) {
            viewModelScope.launch {
                delay(240)
                updateMessageDelivery(msgId, MessageDeliveryStatus.SEEN)
            }
            pushToast("Snapgram DM Sent", "Sent to @${ig.handle}")
        }
    }

    fun toggleCommentToDmRule(ruleId: String) {
        var nextEnabled = false
        _uiState.update { state ->
            state.copy(
                commentToDmRules = state.commentToDmRules.map { rule ->
                    if (rule.id == ruleId) {
                        nextEnabled = !rule.enabled
                        rule.copy(enabled = nextEnabled)
                    } else rule
                }
            )
        }
        appendAudit("INSTAGRAM", ruleId, "COMMENT_TO_DM_TOGGLED", (!nextEnabled).toString(), nextEnabled.toString())
        scheduleSnapshotSave()
    }

    fun addCommentToDmRule(keyword: String, replyTemplate: String) {
        val cleanKw = keyword.trim().uppercase()
        val cleanTpl = replyTemplate.trim()
        if (cleanKw.isEmpty() || cleanTpl.isEmpty()) return
        val rule = CommentToDmRule(
            id = "rule_${UUID.randomUUID().toString().take(6)}",
            keyword = cleanKw,
            replyTemplate = cleanTpl,
            enabled = true
        )
        _uiState.update { it.copy(commentToDmRules = listOf(rule) + it.commentToDmRules) }
        appendAudit("INSTAGRAM", rule.id, "COMMENT_TO_DM_CREATED", "-", cleanKw)
        scheduleSnapshotSave()
        pushToast("Rule Added", "Keyword: $cleanKw")
    }

    fun logSocialAction(customerId: String, channel: String, actionType: String, detail: String) {
        appendAudit(channel, customerId, actionType, "-", detail)
        scheduleSnapshotSave()
        pushToast(channel, detail)
    }

    fun updateTelegramTarget(customerId: String, rawTarget: String): Boolean {
        val res = PhoneAndValidationUtils.resolveTelegramTarget(rawTarget)
        if (!res.isValid) {
            pushToast("Invalid Skygram Target", res.warning ?: "Invalid format", 0xFFFB7185)
            return false
        }
        var oldTarget = ""
        _uiState.update { state ->
            state.copy(
                customers = state.customers.map { cust ->
                    if (cust.id != customerId) cust else {
                        oldTarget = cust.telegram?.handle ?: cust.telegram?.chatId?.toString() ?: "None"
                        val base = cust.telegram ?: TelegramProfile(res.normalizedTarget, res.chatId ?: 0L)
                        val mappedType = when (res.kind) {
                            com.example.utils.TelegramTargetKind.SUPERGROUP_OR_CHANNEL -> TelegramEntityType.SUPERGROUP
                            com.example.utils.TelegramTargetKind.BOT -> TelegramEntityType.BOT
                            else -> TelegramEntityType.USER
                        }
                        cust.copy(
                            telegram = base.copy(
                                handle = res.normalizedTarget,
                                chatId = res.chatId ?: base.chatId,
                                entityType = mappedType
                            ),
                            updatedAt = System.currentTimeMillis()
                        )
                    }
                }
            )
        }
        appendAudit("TELEGRAM", customerId, "TG_TARGET_UPDATED", oldTarget, "${res.normalizedTarget} (${res.kind.label})")
        scheduleSnapshotSave()
        pushToast("Skygram Resolved", "${res.kind.label}: ${res.normalizedTarget}")
        return true
    }

    fun selectTelegramTopic(customerId: String, topicId: Int) {
        _uiState.update { state ->
            state.copy(
                customers = state.customers.map { cust ->
                    if (cust.id == customerId && cust.telegram != null) {
                        cust.copy(telegram = cust.telegram.copy(activeTopicId = topicId))
                    } else cust
                }
            )
        }
        scheduleSnapshotSave()
    }

    fun sendTelegramMessage(
        customerId: String,
        text: String,
        topicId: Int,
        silent: Boolean,
        spoiler: Boolean,
        mediaCount: Int = 0
    ): Boolean {
        val customer = _uiState.value.customers.firstOrNull { it.id == customerId } ?: return false
        val tg = customer.telegram ?: return false
        val clean = text.trim()
        if (clean.isEmpty() && mediaCount == 0) return false
        val formatted = if (spoiler && clean.isNotEmpty() && !clean.contains("||")) "||$clean||" else clean
        val offline = _uiState.value.settings.simulateOffline
        val chatId = customer.linkedChatId ?: _uiState.value.selectedChatId ?: DharmStarterData.DHARM_AI_CHAT_ID
        val msgId = "msg_${UUID.randomUUID().toString().take(8)}"

        val msg = ChatMessage(
            id = msgId,
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TEXT,
            text = if (mediaCount > 0) "$formatted [Album: $mediaCount photos]" else formatted,
            channel = ChannelType.TELEGRAM,
            isSilent = silent,
            threadTopicId = topicId,
            deliveryStatus = if (offline) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.SENT,
            isQueuedOffline = offline
        )
        _uiState.update { state ->
            val queue = if (offline) {
                listOf(
                    OfflineQueueItem(
                        id = "q_${UUID.randomUUID().toString().take(6)}",
                        messageId = msgId,
                        customerId = customerId,
                        chatId = chatId,
                        channel = ChannelType.TELEGRAM,
                        previewText = formatted.take(48),
                        mediaCount = mediaCount,
                        createdAtIst = PhoneAndValidationUtils.istTimestampNow(),
                        lastError = "Offline queued"
                    )
                ) + state.offlineQueue
            } else state.offlineQueue
            state.copy(messages = state.messages + msg, offlineQueue = queue)
        }
        appendAudit("TELEGRAM", msgId, "TG_MESSAGE_SENT", "${tg.handle} (topic:$topicId)", formatted.take(50))
        scheduleSnapshotSave()
        if (!offline) {
            viewModelScope.launch {
                delay(220)
                updateMessageDelivery(msgId, MessageDeliveryStatus.DELIVERED)
            }
            pushToast(if (silent) "Sent Silently" else "Skygram Sent", "${tg.handle} • Topic #$topicId")
        } else {
            pushToast("Queued Offline", "Skygram message queued")
        }
        return true
    }

    fun pingTelegramWebhook() {
        val latency = (28..64).random()
        val cfg = _uiState.value.telegramWebhook.copy(
            isHealthy = !_uiState.value.settings.simulateOffline,
            lastPingLabel = if (_uiState.value.settings.simulateOffline) "Offline • Queued" else "Healthy • ${latency}ms",
            pendingWebhookRetries = if (_uiState.value.settings.simulateOffline) 1 else 0
        )
        _uiState.update { it.copy(telegramWebhook = cfg) }
        appendAudit("TELEGRAM", cfg.botHandle, "WEBHOOK_PING", "-", cfg.lastPingLabel)
        scheduleSnapshotSave()
        pushToast("Skygram Webhook", cfg.lastPingLabel)
    }

    /**
     * Generates real UTF-8 BOM CSV or JSON exports (secrets/tokens NEVER included).
     */
    fun buildExportContent(exportType: String, format: String): Pair<String, String> {
        val s = _uiState.value
        val ts = PhoneAndValidationUtils.istTimestampNow().replace(":", "-").replace(" ", "_")
        return if (format.equals("CSV", ignoreCase = true)) {
            when (exportType) {
                "CALLS" -> {
                    val headers = listOf("Call ID", "Peer", "Phone/Handle", "Channel", "Direction", "Type", "Status", "Duration(s)", "Quality", "UTC", "IST")
                    val rows = s.callRecords.map { c ->
                        listOf(c.id, c.peerName, c.peerPhoneOrHandle, c.channel.label, c.direction.label, c.type.label, c.status.label, c.durationSec.toString(), c.networkQuality.label, c.startedAtUtc, c.startedAtIst)
                    }
                    "dharm_calls_$ts.csv" to PhoneAndValidationUtils.buildUtf8BomCsv(headers, rows)
                }
                "AUDIT" -> {
                    val headers = listOf("Audit ID", "UTC", "IST", "Actor", "Channel", "Entity ID", "Action", "Old", "New", "Status")
                    val rows = s.auditLogs.map { a ->
                        listOf(a.id, a.utcTimestamp, a.istTimestamp, a.actorName, a.channel, a.entityId, a.actionType, a.oldValue, a.newValue, a.status)
                    }
                    "dharm_audit_$ts.csv" to PhoneAndValidationUtils.buildUtf8BomCsv(headers, rows)
                }
                else -> {
                    val headers = listOf("ID", "Name", "Company", "Phone E164", "Snapgram", "Skygram", "Opt-In", "Tags")
                    val rows = s.customers.map { c ->
                        listOf(c.id, c.displayName, c.companyName, c.phones.firstOrNull()?.e164.orEmpty(), c.instagram?.handle.orEmpty(), c.telegram?.handle.orEmpty(), c.optIn.whatsapp.toString(), c.tags.joinToString("; "))
                    }
                    "dharm_crm_$ts.csv" to PhoneAndValidationUtils.buildUtf8BomCsv(headers, rows)
                }
            }
        } else {
            val root = JSONObject().apply {
                put("exportedAtUtc", PhoneAndValidationUtils.utcTimestampNow())
                put("exportedAtIst", PhoneAndValidationUtils.istTimestampNow())
                put("exportType", exportType)
                put("customers", JSONArray().apply {
                    s.customers.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("displayName", c.displayName)
                            put("companyName", c.companyName)
                            put("phones", JSONArray(c.phones.map { it.e164 }))
                            put("instagram", c.instagram?.handle.orEmpty())
                            put("telegram", c.telegram?.handle.orEmpty())
                            put("whatsappOptIn", c.optIn.whatsapp)
                        })
                    }
                })
                put("calls", JSONArray().apply {
                    s.callRecords.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("peerName", c.peerName)
                            put("channel", c.channel.label)
                            put("status", c.status.label)
                            put("durationSec", c.durationSec)
                            put("ist", c.startedAtIst)
                        })
                    }
                })
                put("auditLogsCount", s.auditLogs.size)
            }
            "dharm_crm_${exportType.lowercase()}_$ts.json" to root.toString(2)
        }
    }

    fun exportTextToUri(destinationUri: Uri, content: String, label: String) {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val ok = runCatching {
                ctx.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                if (ok) {
                    appendAudit("EXPORT", label, "EXPORT_DATA", "-", label)
                    pushToast("Exported", label)
                } else {
                    pushToast("Export Failed", "Could not save $label", 0xFFFB7185)
                }
            }
        }
    }

    fun resetToFreshWorkspace() {
        viewModelScope.launch { persistence.clearWorkspaceSnapshot() }
        _uiState.update { state ->
            state.copy(
                members = DharmStarterData.initialMembers,
                threads = DharmStarterData.initialThreads,
                messages = DharmStarterData.initialMessages,
                stories = DharmStarterData.initialStories,
                customers = CrmStarterData.initialCustomers,
                callRecords = CrmStarterData.initialCallRecords,
                auditLogs = CrmStarterData.initialAuditLogs,
                offlineQueue = emptyList(),
                commentToDmRules = CrmStarterData.initialCommentToDmRules,
                notifications = CrmStarterData.initialNotifications,
                skygramBots = CrmStarterData.initialBots,
                highlights = CrmStarterData.initialHighlights,
                miniNotes = CrmStarterData.initialMiniNotes,
                selectedChatId = DharmStarterData.DHARM_AI_CHAT_ID,
                stagedAttachments = emptyList(),
                settings = state.settings.copy(onboardingCompleted = false)
            )
        }
        pushToast("Workspace Cleared", "Ready for fresh Sangam setup")
    }

    // --- Real-Time Presence & Notification Simulator ---
    private fun startLiveSimulationLoop() {
        liveSimulationJob?.cancel()
        liveSimulationJob = viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(18_000L)
                tick++
                val state = _uiState.value
                if (!state.settings.liveSimulationEnabled || state.settings.simulateOffline) continue
                val peers = state.members.filter {
                    it.id != DharmStarterData.CURRENT_USER_ID &&
                        it.id != DharmStarterData.DHARM_AI_ID &&
                        it.id !in state.blockedUserIds
                }
                if (peers.isEmpty()) continue
                val peer = peers[tick % peers.size]
                // Smoothly toggle presence without cluttering chat feed
                _uiState.update { s ->
                    s.copy(
                        members = s.members.map { m ->
                            if (m.id == peer.id) m.copy(isOnline = !m.isOnline, lastSeen = if (m.isOnline) "just now" else "online") else m
                        }
                    )
                }
            }
        }
    }

    // --- Unified Notifications Center ---
    fun setNotificationsCenterOpen(open: Boolean) = _uiState.update { it.copy(showNotificationsCenter = open) }

    fun markNotificationRead(id: String) {
        _uiState.update { s ->
            s.copy(notifications = s.notifications.map { if (it.id == id) it.copy(isRead = true) else it })
        }
    }

    fun markAllNotificationsRead() {
        _uiState.update { s ->
            s.copy(notifications = s.notifications.map { it.copy(isRead = true) })
        }
        pushToast("Notifications", "All marked as read")
    }

    fun pushModuleNotification(module: String, title: String, body: String, actorName: String, targetChatId: String?, accentHex: Long) {
        val item = AppNotificationItem(
            id = "notif_${UUID.randomUUID().toString().take(8)}",
            module = module,
            title = title,
            body = body,
            actorName = actorName,
            timestampIst = PhoneAndValidationUtils.istTimestampNow(),
            isRead = false,
            targetChatId = targetChatId,
            accentHex = accentHex
        )
        _uiState.update { s -> s.copy(notifications = listOf(item) + s.notifications.take(49)) }
    }

    // --- Smart Inbox ---
    fun setSmartInboxOpen(open: Boolean) = _uiState.update { it.copy(showSmartInboxSheet = open) }

    fun quickReplyFromSmartInbox(chatId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TEXT,
            text = clean,
            deliveryStatus = if (_uiState.value.settings.simulateOffline) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.SENT,
            isQueuedOffline = _uiState.value.settings.simulateOffline
        )
        _uiState.update { s ->
            s.copy(
                messages = s.messages + msg,
                threads = s.threads.map { if (it.id == chatId) it.copy(unreadCount = 0) else it }
            )
        }
        appendAudit("SMART_INBOX", chatId, "QUICK_REPLY", "-", clean.take(48))
        scheduleSnapshotSave()
        pushToast("Smart Inbox Reply Sent", clean.take(32))
    }

    // --- Account Switcher & App Lock PIN ---
    fun setAccountSwitcherOpen(open: Boolean) = _uiState.update { it.copy(showAccountSwitcherSheet = open) }

    fun switchAccount(accountId: String) {
        val acc = _uiState.value.accounts.firstOrNull { it.id == accountId } ?: return
        _uiState.update { s ->
            s.copy(
                activeAccountId = accountId,
                showAccountSwitcherSheet = false,
                members = s.members.map { m ->
                    if (m.id == DharmStarterData.CURRENT_USER_ID) {
                        m.copy(
                            name = acc.name,
                            initials = PhoneAndValidationUtils.initialsFromName(acc.name),
                            accentHex = acc.accentHex,
                            bio = acc.bio
                        )
                    } else m
                }
            )
        }
        appendAudit("ACCOUNT", accountId, "SWITCH_ACCOUNT", "-", "${acc.name} (${acc.roleBadge})")
        scheduleSnapshotSave()
        pushToast("Switched Account", "${acc.name} • ${acc.roleBadge}")
    }

    fun toggleAppLock(enabled: Boolean) {
        updateSettings { it.copy(appLockEnabled = enabled, pinFailedAttempts = 0, pinLockoutUntilMs = 0L) }
        appendAudit("SECURITY", "APP_LOCK", "APP_LOCK_TOGGLED", (!enabled).toString(), enabled.toString())
        pushToast("App Lock", if (enabled) "PIN protection enabled" else "PIN lock disabled")
    }

    fun unlockAppWithPin(pin: String): Boolean {
        val s = _uiState.value.settings
        val now = System.currentTimeMillis()
        if (SecurityUtils.isLockedOut(s.pinLockoutUntilMs, now)) {
            val sec = SecurityUtils.remainingLockoutSeconds(s.pinLockoutUntilMs, now)
            pushToast("Too Many Attempts", "Try again in ${sec}s", 0xFFFB7185)
            return false
        }
        val valid = SecurityUtils.verifySecret(pin, s.appLockPin)
        if (valid) {
            val upgradedHash = if (SecurityUtils.isHashedSecret(s.appLockPin)) s.appLockPin else SecurityUtils.hashSecretStrong(pin)
            updateSettings { it.copy(appLockPin = upgradedHash, pinFailedAttempts = 0, pinLockoutUntilMs = 0L) }
            _uiState.update { it.copy(isAppLockedScreenVisible = false) }
            appendAudit("SECURITY", "APP_LOCK", "APP_LOCK_UNLOCKED", "-", "PIN verified")
            pushToast("Unlocked", "Welcome back")
        } else {
            val attempts = s.pinFailedAttempts + 1
            val lockoutUntil = SecurityUtils.computeLockoutUntil(attempts, now)
            updateSettings { it.copy(pinFailedAttempts = attempts, pinLockoutUntilMs = lockoutUntil) }
            if (lockoutUntil > 0L) {
                appendAudit("SECURITY", "APP_LOCK", "APP_LOCK_LOCKOUT", "-", "5 failed attempts (30s cooldown)", "BLOCKED")
                pushToast("Locked Out", "Wait 30 seconds before trying again", 0xFFFB7185)
            }
        }
        return valid
    }

    fun verifyAppLockPinOnly(pin: String): Boolean {
        val s = _uiState.value.settings
        val now = System.currentTimeMillis()
        if (SecurityUtils.isLockedOut(s.pinLockoutUntilMs, now)) {
            val sec = SecurityUtils.remainingLockoutSeconds(s.pinLockoutUntilMs, now)
            pushToast("Too Many Attempts", "Try again in ${sec}s", 0xFFFB7185)
            return false
        }
        val valid = SecurityUtils.verifySecret(pin, s.appLockPin)
        if (!valid) {
            val attempts = s.pinFailedAttempts + 1
            val lockoutUntil = SecurityUtils.computeLockoutUntil(attempts, now)
            updateSettings { it.copy(pinFailedAttempts = attempts, pinLockoutUntilMs = lockoutUntil) }
            if (lockoutUntil > 0L) {
                appendAudit("SECURITY", "APP_LOCK", "APP_LOCK_LOCKOUT", "-", "5 failed attempts (30s cooldown)", "BLOCKED")
            }
        }
        return valid
    }

    fun unlockAppBiometric() {
        val s = _uiState.value.settings
        if (SecurityUtils.isLockedOut(s.pinLockoutUntilMs)) {
            val sec = SecurityUtils.remainingLockoutSeconds(s.pinLockoutUntilMs)
            pushToast("Too Many Attempts", "Wait ${sec}s before unlocking", 0xFFFB7185)
            return
        }
        updateSettings { it.copy(pinFailedAttempts = 0, pinLockoutUntilMs = 0L) }
        _uiState.update { it.copy(isAppLockedScreenVisible = false) }
        appendAudit("SECURITY", "APP_LOCK", "APP_LOCK_BIOMETRIC_UNLOCK", "-", "Unlocked")
        pushToast("Unlocked", "Welcome back")
    }

    fun lockAppNow() {
        updateSettings { it.copy(appLockEnabled = true) }
        _uiState.update { it.copy(isAppLockedScreenVisible = true) }
    }

    fun onAppBackgrounded() {
        lastBackgroundAtMs = System.currentTimeMillis()
    }

    fun onAppResumed() {
        val s = _uiState.value.settings
        if (!s.appLockEnabled || lastBackgroundAtMs == 0L) return
        val elapsed = System.currentTimeMillis() - lastBackgroundAtMs
        if (elapsed >= s.autoLockTimeout.timeoutMs) {
            _uiState.update { it.copy(isAppLockedScreenVisible = true) }
        }
    }

    fun updateTwoStepVerification(enabled: Boolean, pin6: String = "", recoveryEmail: String = "") {
        val cleanPin = pin6.filter(Char::isDigit).take(6)
        val cleanEmail = recoveryEmail.trim()
        if (enabled && cleanPin.isNotEmpty() && cleanPin.length != 6) {
            pushToast("Invalid 2-Step PIN", "Enter a 6-digit verification PIN", 0xFFFB7185)
            return
        }
        if (enabled && cleanPin.isEmpty() && _uiState.value.settings.twoStepPinHash.isBlank()) {
            pushToast("Set 6-Digit PIN", "Choose a 6-digit PIN to enable Two-Step Verification", 0xFFFB7185)
            return
        }
        updateSettings { s ->
            s.copy(
                twoStepEnabled = enabled,
                twoStepPinHash = if (cleanPin.length == 6) SecurityUtils.hashSecretStrong(cleanPin) else if (!enabled) "" else s.twoStepPinHash,
                twoStepRecoveryEmail = if (cleanEmail.isNotBlank() || !enabled) cleanEmail else s.twoStepRecoveryEmail
            )
        }
        appendAudit("SECURITY", "TWO_STEP", if (enabled) "TWO_STEP_ENABLED" else "TWO_STEP_DISABLED", "-", "Updated")
        pushToast("Two-Step Verification", if (enabled) "Protected with 6-digit PIN" else "Two-Step Verification turned off")
    }

    fun verifyTwoStepPin(candidatePin: String): Boolean {
        val hash = _uiState.value.settings.twoStepPinHash
        return hash.isNotBlank() && SecurityUtils.verifySecret(candidatePin, hash)
    }

    fun toggleContactSecurityVerified(peerId: String) {
        val peerName = _uiState.value.members.firstOrNull { it.id == peerId }?.name ?: peerId
        var nowVerified = false
        _uiState.update { s ->
            val next = s.verifiedContactIds.toMutableList()
            nowVerified = if (peerId in next) {
                next.remove(peerId)
                false
            } else {
                next.add(peerId)
                true
            }
            s.copy(verifiedContactIds = next)
        }
        appendAudit("SECURITY", peerId, if (nowVerified) "SAFETY_NUMBER_VERIFIED" else "SAFETY_NUMBER_UNVERIFIED", "-", peerName)
        scheduleSnapshotSave()
        pushToast(if (nowVerified) "Contact Verified" else "Verification Removed", peerName)
    }

    fun revokeLinkedSession(sessionId: String) {
        var removedName = ""
        _uiState.update { s ->
            val target = s.linkedSessions.firstOrNull { it.id == sessionId && !it.isCurrentDevice }
            if (target == null) return@update s
            removedName = target.deviceName
            s.copy(linkedSessions = s.linkedSessions.filterNot { it.id == sessionId })
        }
        if (removedName.isNotBlank()) {
            appendAudit("SECURITY", sessionId, "LINKED_DEVICE_REVOKED", removedName, "Signed out")
            scheduleSnapshotSave()
            pushToast("Device Signed Out", "$removedName removed from linked devices")
        }
    }

    fun logoutOtherLinkedSessions() {
        var removedCount = 0
        _uiState.update { s ->
            val kept = s.linkedSessions.filter { it.isCurrentDevice }
            removedCount = s.linkedSessions.size - kept.size
            s.copy(linkedSessions = kept)
        }
        if (removedCount > 0) {
            appendAudit("SECURITY", "SESSIONS", "LOGOUT_OTHER_DEVICES", "$removedCount active", "0 other devices")
            scheduleSnapshotSave()
            pushToast("Security Updated", "Signed out $removedCount other device(s)")
        } else {
            pushToast("All Clear", "Only this device is signed in")
        }
    }

    fun toggleBlockUser(memberId: String) {
        val memberName = _uiState.value.members.firstOrNull { it.id == memberId }?.name ?: memberId
        var blocked = false
        _uiState.update { s ->
            val current = s.blockedUserIds.toMutableList()
            blocked = if (memberId in current) {
                current.remove(memberId)
                false
            } else {
                current.add(memberId)
                true
            }
            s.copy(blockedUserIds = current)
        }
        appendAudit("SAFETY", memberId, if (blocked) "USER_BLOCKED" else "USER_UNBLOCKED", "-", memberName)
        scheduleSnapshotSave()
        pushToast(if (blocked) "User Blocked" else "User Unblocked", memberName)
    }

    fun updateAppLockPin(newPin: String) {
        val clean = newPin.filter(Char::isDigit).take(4)
        if (clean.length != 4) {
            pushToast("Invalid PIN", "Enter 4 digits for App Lock PIN", 0xFFFB7185)
            return
        }
        updateSettings {
            it.copy(
                appLockPin = SecurityUtils.hashSecretStrong(clean),
                pinFailedAttempts = 0,
                pinLockoutUntilMs = 0L
            )
        }
        appendAudit("SECURITY", "APP_LOCK", "APP_LOCK_PIN_CHANGED", "****", "****")
        pushToast("App Lock PIN Updated", "Your new PIN is stored securely")
    }

    // --- Secret Chat Mode (Skygram) ---
    fun toggleSecretChatMode(chatId: String, selfDestructSec: Int = 30) {
        var nowSecret = false
        _uiState.update { s ->
            s.copy(
                threads = s.threads.map { t ->
                    if (t.id == chatId) {
                        nowSecret = !t.isSecretChat
                        t.copy(
                            isSecretChat = nowSecret,
                            secretSelfDestructSec = if (nowSecret) selfDestructSec else 0
                        )
                    } else t
                }
            )
        }
        appendAudit("SKYGRAM", chatId, "SECRET_CHAT_TOGGLED", (!nowSecret).toString(), if (nowSecret) "${selfDestructSec}s E2E" else "OFF")
        scheduleSnapshotSave()
        pushToast("Secret Chat", if (nowSecret) "Enabled (${selfDestructSec}s self-destruct)" else "Disabled")
    }

    fun setSecretSelfDestructTimer(chatId: String, selfDestructSec: Int) {
        val enabled = selfDestructSec > 0
        _uiState.update { s ->
            s.copy(
                threads = s.threads.map { t ->
                    if (t.id == chatId) {
                        t.copy(isSecretChat = enabled, secretSelfDestructSec = selfDestructSec)
                    } else t
                }
            )
        }
        appendAudit("PRIVACY", chatId, "SECRET_TIMER_SET", "-", "${selfDestructSec}s")
        scheduleSnapshotSave()
        pushToast(
            "Privacy Timer",
            if (enabled) "Secret self-destruct set to ${selfDestructSec}s" else "Secret self-destruct turned off"
        )
    }

    fun clearChatHistory(chatId: String) {
        _uiState.update { s ->
            s.copy(
                messages = s.messages.map { m ->
                    if (m.chatId == chatId) m.copy(deletedForMe = true) else m
                }
            )
        }
        appendAudit("PRIVACY", chatId, "CHAT_CLEARED", "-", "Cleared all messages")
        scheduleSnapshotSave()
        pushToast("Chat Cleared", "Messages cleared from this device")
    }

    fun openOrCreatePrivateNotesChat(): String {
        val notesId = "thread_private_notes"
        val existing = _uiState.value.threads.firstOrNull { it.id == notesId }
        if (existing == null) {
            val notesThread = ChatThread(
                id = notesId,
                title = "Saved Notes (Private)",
                subtitle = "Your private PIN-protected self-space",
                type = ChatType.DIRECT,
                channelTag = "PRIVATE",
                memberIds = listOf(DharmStarterData.CURRENT_USER_ID),
                pinned = true,
                accentHex = 0xFFA78BFA,
                isLocked = true,
                isSecretChat = true,
                secretSelfDestructSec = 0
            )
            val welcome = ChatMessage(
                id = "msg_notes_welcome",
                chatId = notesId,
                senderId = DharmStarterData.CURRENT_USER_ID,
                timestampLabel = currentTimeLabel(),
                timestampMillis = System.currentTimeMillis(),
                kind = MessageKind.TEXT,
                text = "🔒 Welcome to your Private Saved Notes! Screenshots are blocked while viewing, and this space stays locked with your PIN.",
                deliveryStatus = MessageDeliveryStatus.SEEN
            )
            _uiState.update { s ->
                s.copy(
                    threads = listOf(notesThread) + s.threads,
                    messages = s.messages + welcome,
                    activeFilter = ChatFilter.SECRET,
                    selectedChatId = notesId,
                    mobileOpenChatId = notesId
                )
            }
            scheduleSnapshotSave()
        } else {
            _uiState.update { s ->
                s.copy(
                    activeFilter = ChatFilter.SECRET,
                    selectedChatId = notesId,
                    mobileOpenChatId = notesId
                )
            }
        }
        return notesId
    }

    fun createPrivateVaultChat(title: String, selfDestructSec: Int = 30): String {
        val clean = title.trim().ifBlank { "Secret Vault Chat" }
        val chatId = "priv_${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        val initials = clean.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString("")
            .ifEmpty { clean.take(2).uppercase() }
        val memberId = "u_${UUID.randomUUID().toString().take(6)}"
        val peer = TeamMember(
            id = memberId,
            name = clean,
            handle = "@${clean.lowercase().replace(Regex("[^a-z0-9]"), ".")}",
            role = MemberRole.EVERYDAY_USER,
            status = LiveDevStatus.ONLINE,
            initials = initials,
            accentHex = 0xFFA78BFA,
            isOnline = true,
            lastSeen = "Private Vault"
        )
        val thread = ChatThread(
            id = chatId,
            title = clean,
            subtitle = if (selfDestructSec > 0) "Private Vault • ${selfDestructSec}s timer" else "Private Vault • PIN Locked",
            type = ChatType.DIRECT,
            channelTag = "PRIVATE",
            memberIds = listOf(DharmStarterData.CURRENT_USER_ID, memberId),
            pinned = false,
            accentHex = 0xFFA78BFA,
            isLocked = true,
            isSecretChat = true,
            secretSelfDestructSec = selfDestructSec
        )
        val welcome = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = now,
            kind = MessageKind.SYSTEM,
            text = "🛡️ Private Vault chat created with $clean. Hidden from Real Chats & protected with PIN + screenshot guard.",
            deliveryStatus = MessageDeliveryStatus.SEEN
        )
        _uiState.update { s ->
            s.copy(
                members = s.members + peer,
                threads = listOf(thread) + s.threads,
                messages = s.messages + welcome,
                activeFilter = ChatFilter.SECRET,
                selectedChatId = chatId,
                mobileOpenChatId = chatId
            )
        }
        appendAudit("PRIVACY", chatId, "PRIVATE_VAULT_CREATED", "-", clean)
        scheduleSnapshotSave()
        pushToast("Private Vault", "$clean added to Private Vault")
        return chatId
    }

    // --- Snapgram Highlights & Insights ---
    fun setInsightsOpen(open: Boolean) = _uiState.update { it.copy(showInsightsSheet = open) }

    fun addSnapgramHighlight(title: String, emoji: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val item = SnapgramHighlight(
            id = "hl_${UUID.randomUUID().toString().take(6)}",
            title = clean,
            emoji = emoji.ifBlank { "✨" },
            coverAccentHex = 0xFFE1306C,
            storyCount = _uiState.value.stories.size.coerceAtLeast(1)
        )
        _uiState.update { s -> s.copy(highlights = listOf(item) + s.highlights) }
        appendAudit("SNAPGRAM", item.id, "HIGHLIGHT_CREATED", "-", clean)
        scheduleSnapshotSave()
        pushToast("Highlight Added", "${item.emoji} $clean")
    }

    // --- Skygram BotFather & Mini Apps ---
    fun setBotFatherOpen(open: Boolean) = _uiState.update { it.copy(showBotFatherSheet = open) }

    fun runBotFatherCommand(
        rawCommand: String,
        onBotOutput: (String) -> Unit
    ) {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return
        when {
            cmd.startsWith("/newbot", ignoreCase = true) -> {
                val botName = cmd.removePrefix("/newbot").trim().ifBlank { "CreatorHelper" }
                val handle = "@${botName.lowercase().replace(Regex("[^a-z0-9]"), "_")}_bot"
                val newBot = SkygramBotItem(
                    id = "bot_${UUID.randomUUID().toString().take(6)}",
                    handle = handle,
                    displayName = botName,
                    description = "Custom Skygram Bot created via @BotFather",
                    commands = listOf("/start", "/help", "/status"),
                    tokenMasked = "${(100000..999999).random()}:AAK...${UUID.randomUUID().toString().take(4)}"
                )
                _uiState.update { s -> s.copy(skygramBots = listOf(newBot) + s.skygramBots) }
                appendAudit("SKYGRAM", newBot.id, "BOTFATHER_NEWBOT", "-", handle)
                scheduleSnapshotSave()
                onBotOutput("Created $botName ($handle)\nToken: ${newBot.tokenMasked}\nCommands: /start, /help, /status")
            }
            cmd.startsWith("/mybots", ignoreCase = true) -> {
                val list = _uiState.value.skygramBots.joinToString("\n") { "• ${it.displayName} (${it.handle}) — ${it.tokenMasked}" }
                onBotOutput("Active Bots:\n$list")
            }
            cmd.startsWith("/weather", ignoreCase = true) -> {
                val city = cmd.removePrefix("/weather").trim().ifBlank { "Surat" }
                onBotOutput("SkyCast Forecast for $city: 29°C Clear • Humidity 52% • Wind 11 km/h NW")
            }
            cmd.startsWith("/todo", ignoreCase = true) -> {
                val task = cmd.removePrefix("/todo").trim().ifBlank { "Review sprint tasks" }
                addMiniNote("Bot Todo", task)
                onBotOutput("Added to your Mini App Notes: \"$task\"")
            }
            cmd.startsWith("/ai", ignoreCase = true) -> {
                val query = cmd.removePrefix("/ai").trim().ifBlank { "Give me 3 productivity tips" }
                viewModelScope.launch {
                    onBotOutput("Thinking with Sangam AI (Gemini)...")
                    val res = aiRepository.generateQuickAssist(_uiState.value.settings.aiPersona, query)
                    res.onSuccess { reply ->
                        onBotOutput(reply)
                    }.onFailure { err ->
                        onBotOutput("AI Error: ${err.message ?: "Request failed"}")
                    }
                }
            }
            else -> {
                onBotOutput("Supported commands:\n/newbot <name>\n/mybots\n/ai <prompt>\n/weather <city>\n/todo <task>")
            }
        }
    }

    fun addMiniNote(title: String, body: String) {
        val cleanTitle = title.trim().ifBlank { "Quick Note" }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return
        val note = MiniAppNoteItem(
            id = "note_${UUID.randomUUID().toString().take(6)}",
            title = cleanTitle,
            body = cleanBody,
            updatedAtIst = PhoneAndValidationUtils.istTimestampNow()
        )
        _uiState.update { s -> s.copy(miniNotes = listOf(note) + s.miniNotes) }
        appendAudit("MINI_APP", note.id, "NOTE_CREATED", "-", cleanTitle)
        scheduleSnapshotSave()
    }

    fun deleteMiniNote(id: String) {
        _uiState.update { s -> s.copy(miniNotes = s.miniNotes.filterNot { it.id == id }) }
        scheduleSnapshotSave()
    }

    fun sendGstUpiQuoteToActiveChat(quoteText: String) {
        val clean = quoteText.trim()
        if (clean.isEmpty()) return
        val chatId = _uiState.value.selectedChatId ?: DharmStarterData.DHARM_AI_CHAT_ID
        val chatTitle = _uiState.value.threads.firstOrNull { it.id == chatId }?.title ?: "Chat"
        val offline = _uiState.value.settings.simulateOffline
        val msg = ChatMessage(
            id = "msg_quote_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TEXT,
            text = clean,
            channel = ChannelType.WHATSAPP,
            deliveryStatus = if (offline) MessageDeliveryStatus.SENDING else MessageDeliveryStatus.SENT,
            isQueuedOffline = offline
        )
        _uiState.update { s -> s.copy(messages = s.messages + msg) }
        appendAudit("BUSINESS_TOOL", chatId, "GST_UPI_QUOTE_SENT", "-", clean.take(48))
        scheduleSnapshotSave()
        pushToast("Quote Sent 🧾", "Dispatched to $chatTitle")
    }

    fun buildFullWorkspaceBackupJson(): Pair<String, String> {
        val s = _uiState.value
        val ts = PhoneAndValidationUtils.istTimestampNow().replace(":", "-").replace(" ", "_")
        val json = persistence.serializeSnapshotToJson(
            PersistedWorkspaceSnapshot(
                members = s.members,
                threads = s.threads,
                messages = s.messages,
                stories = s.stories,
                customers = s.customers,
                callRecords = s.callRecords,
                auditLogs = s.auditLogs,
                offlineQueue = s.offlineQueue,
                commentToDmRules = s.commentToDmRules,
                telegramWebhook = s.telegramWebhook,
                accounts = s.accounts,
                activeAccountId = s.activeAccountId,
                skygramBots = s.skygramBots,
                highlights = s.highlights,
                miniNotes = s.miniNotes,
                blockedUserIds = s.blockedUserIds
            ),
            prettyIndent = true
        )
        return "dharm_full_backup_$ts.json" to json
    }

    fun importWorkspaceBackupFromUri(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val raw = runCatching {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            val restored = raw?.let { persistence.deserializeSnapshotFromJson(it) }
            if (restored != null) {
                persistence.saveWorkspaceSnapshot(restored)
                withContext(Dispatchers.Main) {
                    val restoredAccounts = restored.accounts.ifEmpty { CrmStarterData.initialAccounts }
                    val activeId = restored.activeAccountId?.takeIf { id -> restoredAccounts.any { it.id == id } }
                        ?: restoredAccounts.first().id
                    _uiState.update { state ->
                        state.copy(
                            members = restored.members,
                            threads = restored.threads,
                            messages = restored.messages,
                            stories = restored.stories,
                            customers = restored.customers.ifEmpty { CrmStarterData.initialCustomers },
                            selectedCustomerId = restored.customers.firstOrNull()?.id ?: state.selectedCustomerId,
                            callRecords = restored.callRecords.ifEmpty { CrmStarterData.initialCallRecords },
                            auditLogs = restored.auditLogs.ifEmpty { CrmStarterData.initialAuditLogs },
                            offlineQueue = restored.offlineQueue,
                            commentToDmRules = restored.commentToDmRules.ifEmpty { CrmStarterData.initialCommentToDmRules },
                            telegramWebhook = restored.telegramWebhook,
                            accounts = restoredAccounts,
                            activeAccountId = activeId,
                            skygramBots = restored.skygramBots.ifEmpty { CrmStarterData.initialBots },
                            highlights = restored.highlights.ifEmpty { CrmStarterData.initialHighlights },
                            miniNotes = restored.miniNotes.ifEmpty { CrmStarterData.initialMiniNotes },
                            blockedUserIds = restored.blockedUserIds,
                            selectedChatId = restored.threads.firstOrNull()?.id ?: DharmStarterData.DHARM_AI_CHAT_ID
                        )
                    }
                    appendAudit("BACKUP", "RESTORE", "FULL_BACKUP_RESTORED", "-", "${restored.threads.size} chats / ${restored.customers.size} contacts")
                    pushToast("Backup Restored ✅", "${restored.threads.size} chats & ${restored.customers.size} contacts loaded")
                }
            } else {
                withContext(Dispatchers.Main) {
                    pushToast("Restore Failed", "Selected file is not a valid Sangam backup JSON", 0xFFFB7185)
                }
            }
        }
    }

    // --- Gemini AI Smart Replies, Translation & Caption Suggestions ---
    fun fetchSmartRepliesForChat(chatId: String) {
        val lastIncoming = _uiState.value.messages
            .lastOrNull { it.chatId == chatId && !it.deletedForMe && !it.deletedForEveryone && it.text.isNotBlank() }
            ?: return
        _uiState.update { it.copy(isLoadingSmartReplies = true) }
        viewModelScope.launch {
            val res = aiRepository.generateSmartReplies(lastIncoming.text)
            res.onSuccess { suggestions ->
                _uiState.update { it.copy(smartReplies = suggestions, isLoadingSmartReplies = false) }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoadingSmartReplies = false, aiErrorBanner = err.message) }
                pushToast("Smart Replies", err.message ?: "Unavailable", 0xFFFB7185)
            }
        }
    }

    fun translateChatMessage(messageId: String, targetLanguage: String = _uiState.value.settings.language.nativeLabel) {
        val msg = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return
        if (msg.text.isBlank()) return
        viewModelScope.launch {
            pushToast("Sangam AI", "Translating to $targetLanguage…")
            val res = aiRepository.translateMessage(msg.text, targetLanguage)
            res.onSuccess { translated ->
                _uiState.update { s ->
                    s.copy(translatedMessages = s.translatedMessages + (messageId to translated))
                }
                appendAudit("AI_TRANSLATE", messageId, "MESSAGE_TRANSLATED", "-", targetLanguage)
            }.onFailure { err ->
                pushToast("Translation Failed", err.message ?: "Error translating", 0xFFFB7185)
            }
        }
    }

    fun generateSocialCaptionWithAi(topic: String, onCaptionReady: (String) -> Unit) {
        val clean = topic.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val res = aiRepository.generateSocialCaption(clean)
            res.onSuccess { caption ->
                onCaptionReady(caption)
                pushToast("AI Caption Ready", "Generated with hashtags")
            }.onFailure { err ->
                pushToast("Caption Error", err.message ?: "Failed", 0xFFFB7185)
            }
        }
    }

    // --- Photo Add & Edit Across ALL Entities ---
    fun openPhotoEditor(target: PhotoEditTarget?) {
        _uiState.update { it.copy(activePhotoEditTarget = target) }
    }

    fun applyEditedPhoto(target: PhotoEditTarget, newUri: String) {
        when (target) {
            is PhotoEditTarget.AccountPhoto -> updateAccountPhoto(target.accountId, newUri)
            is PhotoEditTarget.MemberPhoto -> updateMemberPhoto(target.memberId, newUri)
            is PhotoEditTarget.CustomerPhoto -> updateCustomerPhoto(target.customerId, newUri)
            is PhotoEditTarget.StagedAttachmentPhoto -> replaceStagedAttachmentUri(target.attachmentId, newUri)
            is PhotoEditTarget.MessageAttachmentPhoto -> updateMessagePhotoAttachment(target.messageId, target.attachmentId, newUri)
            is PhotoEditTarget.CallbackPhoto -> target.onPhotoSaved(newUri)
        }
        _uiState.update { it.copy(activePhotoEditTarget = null) }
    }

    fun updateMessagePhotoAttachment(messageId: String, attachmentId: String, newUri: String) {
        _uiState.update { s ->
            s.copy(
                messages = s.messages.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(
                            attachments = msg.attachments.map { att ->
                                if (att.id == attachmentId) att.copy(uriString = newUri) else att
                            },
                            isEdited = true
                        )
                    } else msg
                }
            )
        }
        appendAudit("PHOTO", messageId, "POST_PHOTO_EDITED", "-", newUri.takeLast(32))
        scheduleSnapshotSave()
        pushToast("Photo Updated", "Saved edited photo to post")
    }

    fun publishPhotoPostToFeed(
        photoUri: String,
        caption: String,
        targetChatId: String? = null
    ) {
        val cleanUri = photoUri.trim()
        if (cleanUri.isEmpty()) return
        val resolvedChatId = targetChatId?.takeIf { id -> _uiState.value.threads.any { it.id == id } }
            ?: _uiState.value.selectedChatId
            ?: DharmStarterData.DHARM_AI_CHAT_ID
        val threadTitle = _uiState.value.threads.firstOrNull { it.id == resolvedChatId }?.title ?: "Snapgram Feed"
        val now = System.currentTimeMillis()
        val timeLabel = currentTimeLabel()
        val photoAtt = AttachmentItem(
            id = "att_post_${UUID.randomUUID().toString().take(8)}",
            name = "Snapgram_Photo_${now % 10000}.jpg",
            extension = "jpg",
            sizeBytes = 240_000L,
            category = FileCategory.IMAGE_DESIGN,
            mimeType = "image/jpeg",
            uriString = cleanUri,
            caption = caption.trim(),
            senderName = _uiState.value.currentUser.name,
            chatTitle = threadTitle
        )
        val postMsg = ChatMessage(
            id = "msg_post_${UUID.randomUUID().toString().take(8)}",
            chatId = resolvedChatId,
            senderId = _uiState.value.currentUser.id,
            text = caption.trim().ifBlank { "Shared a photo from Sangam 📸" },
            timestampLabel = timeLabel,
            timestampMillis = now,
            kind = MessageKind.FILE_BUNDLE,
            attachments = listOf(photoAtt)
        )
        _uiState.update { s ->
            s.copy(messages = s.messages + postMsg)
        }
        appendAudit("SNAPGRAM", postMsg.id, "PHOTO_POST_PUBLISHED", "-", threadTitle)
        scheduleSnapshotSave()
        pushToast("Photo Published 📸", "Added to Snapgram Feed & $threadTitle")
    }

    fun updateAccountPhoto(accountId: String, photoUri: String) {
        _uiState.update { s ->
            val isActive = s.activeAccountId == accountId
            s.copy(
                accounts = s.accounts.map { acc ->
                    if (acc.id == accountId) acc.copy(photoUrl = photoUri) else acc
                },
                members = if (isActive) {
                    s.members.map { m ->
                        if (m.id == DharmStarterData.CURRENT_USER_ID) m.copy(photoUrl = photoUri) else m
                    }
                } else s.members
            )
        }
        appendAudit("PHOTO", accountId, "ACCOUNT_PHOTO_UPDATED", "-", photoUri.takeLast(32))
        scheduleSnapshotSave()
        pushToast("Profile Photo Updated", "Saved edited photo")
    }

    fun updateMemberPhoto(memberId: String, photoUri: String) {
        _uiState.update { s ->
            val targetName = s.members.firstOrNull { it.id == memberId }?.name
            s.copy(
                members = s.members.map { m ->
                    if (m.id == memberId) m.copy(photoUrl = photoUri) else m
                },
                customers = s.customers.map { c ->
                    if (targetName != null && c.displayName.equals(targetName, ignoreCase = true) && c.primaryPhotoUrl == null) {
                        c.copy(primaryPhotoUrl = photoUri)
                    } else c
                }
            )
        }
        appendAudit("PHOTO", memberId, "MEMBER_PHOTO_UPDATED", "-", photoUri.takeLast(32))
        scheduleSnapshotSave()
        pushToast("Contact Photo Updated", "Applied everywhere")
    }

    fun updateCustomerPhoto(customerId: String, photoUri: String) {
        _uiState.update { s ->
            val target = s.customers.firstOrNull { it.id == customerId }
            s.copy(
                customers = s.customers.map { c ->
                    if (c.id == customerId) c.copy(primaryPhotoUrl = photoUri, updatedAt = System.currentTimeMillis()) else c
                },
                members = s.members.map { m ->
                    if (target != null && m.name.equals(target.displayName, ignoreCase = true)) m.copy(photoUrl = photoUri) else m
                },
                callRecords = s.callRecords.map { r ->
                    if (r.customerId == customerId) r.copy(peerPhotoUrl = photoUri) else r
                }
            )
        }
        appendAudit("PHOTO", customerId, "CUSTOMER_PHOTO_UPDATED", "-", photoUri.takeLast(32))
        scheduleSnapshotSave()
        pushToast("Customer Photo Updated", "Synced across CRM & Calls")
    }

    fun replaceStagedAttachmentUri(attachmentId: String, newUri: String) {
        _uiState.update { s ->
            s.copy(
                stagedAttachments = s.stagedAttachments.map { att ->
                    if (att.id == attachmentId) att.copy(uriString = newUri) else att
                }
            )
        }
        pushToast("Photo Edited", "Ready to send in chat")
    }

    // --- Indian (+91) Phone Numbers & Real Phone Dialing ---
    fun setIndianDialerOpen(open: Boolean, prefillPhone: String = "", prefillName: String = "") {
        _uiState.update {
            it.copy(
                showIndianDialerSheet = open,
                indianDialerPrefillPhone = if (open) prefillPhone else "",
                indianDialerPrefillName = if (open) prefillName else ""
            )
        }
    }

    fun addIndianNumberAndContact(
        name: String,
        rawPhone: String,
        company: String = "",
        photoUri: String? = null
    ) {
        val norm = PhoneAndValidationUtils.normalizePhone(rawPhone)
        if (!norm.isValid) {
            pushToast("Invalid Number", norm.errorReason ?: "Enter a 10-digit Indian number", 0xFFFB7185)
            return
        }
        val cleanName = name.trim().ifBlank { norm.formattedPreview }
        createNewRoomOrContact(
            title = cleanName,
            subtitle = norm.formattedPreview,
            type = ChatType.DIRECT,
            contactRole = MemberRole.BUSINESS_OWNER,
            company = company,
            photoUrl = photoUri,
            phoneRaw = norm.e164
        )
        appendAudit("INDIA_DIAL", norm.e164, "INDIAN_CONTACT_SAVED", "-", "$cleanName (${norm.formattedPreview})")
        pushToast("Saved +91 Contact", "$cleanName • ${norm.formattedPreview}")
    }

    fun logRealPhoneCall(
        peerName: String,
        e164Phone: String,
        customerId: String = "",
        chatId: String = ""
    ) {
        val now = System.currentTimeMillis()
        val norm = PhoneAndValidationUtils.normalizePhone(e164Phone)
        val displayPhone = if (norm.isValid) norm.e164 else e164Phone
        val resolvedCustomer = _uiState.value.customers.firstOrNull {
            it.id == customerId || it.phones.any { p -> p.e164 == displayPhone }
        }
        val record = CallRecord(
            id = "call_${UUID.randomUUID().toString().take(8)}",
            customerId = resolvedCustomer?.id ?: customerId,
            chatId = chatId.ifBlank { resolvedCustomer?.linkedChatId ?: _uiState.value.selectedChatId ?: DharmStarterData.DHARM_AI_CHAT_ID },
            channel = CallChannel.WHATSAPP_VOIP,
            direction = CallDirection.OUTGOING,
            type = CallType.AUDIO,
            peerName = peerName.ifBlank { resolvedCustomer?.displayName ?: displayPhone },
            peerPhotoUrl = resolvedCustomer?.primaryPhotoUrl,
            peerPhoneOrHandle = displayPhone,
            status = CallStatus.CONNECTED,
            durationSec = 0,
            networkQuality = NetworkQuality.EXCELLENT,
            startedAtUtc = PhoneAndValidationUtils.utcTimestampNow(now),
            startedAtIst = PhoneAndValidationUtils.istTimestampNow(now),
            connectedAtMillis = now,
            endReason = "Dialed via Phone app"
        )
        _uiState.update { s ->
            s.copy(callRecords = listOf(record) + s.callRecords)
        }
        appendAudit("REAL_CALL", record.id, "ACTION_DIAL_PLACED", "-", "${record.peerName} ($displayPhone)")
        scheduleSnapshotSave()
    }

    fun setSmartScannerOpen(open: Boolean) {
        _uiState.update { it.copy(showSmartScannerSheet = open) }
    }

    fun sendScannerResultToActiveChat(scanSummary: String) {
        val clean = scanSummary.trim()
        if (clean.isEmpty()) return
        val targetChatId = _uiState.value.selectedChatId
            ?: _uiState.value.threads.firstOrNull()?.id
            ?: return
        updateDraft(targetChatId, clean)
        sendCurrentDraft(targetChatId)
        appendAudit("SMART_LENS", targetChatId, "OCR_QR_SHARED", "-", clean.take(60))
    }

    // --- Universal World Hub (All Roles • Any Area) ---
    fun updateUserAreaProfile(profile: UserAreaProfile) {
        val cleanRoles = profile.selectedRoleIds
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(profile.primaryRoleId.ifBlank { "owner" }) }
            .distinct()
        val cleanPrimary = profile.primaryRoleId.ifBlank { cleanRoles.first() }
        val mergedRoles = (listOf(cleanPrimary) + cleanRoles).distinct()
        updateSettings {
            it.copy(
                areaRegionId = profile.regionId.ifBlank { "global" },
                areaCountry = profile.country.trim().ifBlank { "Global" },
                areaState = profile.state.trim(),
                areaCity = profile.city.trim(),
                areaPostalCode = profile.postalCode.trim(),
                primaryRoleId = cleanPrimary,
                selectedRoleIdsCsv = mergedRoles.joinToString(","),
                customRoleTitle = profile.customRoleTitle.trim().take(60)
            )
        }
        pushToast("Area & Role Saved", "${UniversalCatalog.roleById(cleanPrimary).shortTitle} • ${profile.displayArea}")
    }

    fun toggleRoleSelection(roleId: String) {
        val current = _uiState.value.settings.userAreaProfile
        val updated = if (current.selectedRoleIds.contains(roleId)) {
            current.selectedRoleIds.filterNot { it == roleId }.ifEmpty { listOf(roleId) }
        } else {
            current.selectedRoleIds + roleId
        }
        val primary = if (updated.contains(current.primaryRoleId)) current.primaryRoleId else updated.first()
        updateUserAreaProfile(current.copy(selectedRoleIds = updated, primaryRoleId = primary))
    }

    fun setPrimaryRole(roleId: String) {
        val current = _uiState.value.settings.userAreaProfile
        val nextSelected = (listOf(roleId) + current.selectedRoleIds).distinct()
        updateUserAreaProfile(current.copy(primaryRoleId = roleId, selectedRoleIds = nextSelected))
    }

    fun createRoleAreaRoom(role: WorldRoleTemplate) {
        val area = _uiState.value.settings.userAreaProfile.shortArea
        val roomTitle = UniversalCatalog.formatForArea(role.roomTitleFormat, area)
        val roomSub = "${role.emoji} ${UniversalCatalog.formatForArea(role.roomSubtitle, area)}"
        createNewRoomOrContact(
            title = roomTitle,
            subtitle = roomSub,
            type = ChatType.GROUP,
            contactRole = role.mappedMemberRole,
            company = area
        )
        appendAudit("WORLD_HUB", role.id, "ROLE_ROOM_CREATED", "-", roomTitle)
        pushToast("Area Room Ready", roomTitle)
    }

    fun addRoleStarterTasks(role: WorldRoleTemplate) {
        val area = _uiState.value.settings.userAreaProfile.shortArea
        val chatId = _uiState.value.selectedChatId ?: _uiState.value.threads.firstOrNull()?.id ?: return
        role.sampleTasks.forEach { raw ->
            createTaskMessage(
                chatId = chatId,
                title = UniversalCatalog.formatForArea(raw, area),
                description = "${role.emoji} ${role.title} • $area",
                type = TaskType.TASK,
                priority = TaskPriority.MEDIUM,
                assigneeId = DharmStarterData.CURRENT_USER_ID
            )
        }
        appendAudit("WORLD_HUB", role.id, "STARTER_TASKS_ADDED", "-", "${role.sampleTasks.size} tasks for $area")
        pushToast("Tasks Added", "${role.sampleTasks.size} ${role.shortTitle} tasks added to board")
    }

    fun addRoleStarterDeal(role: WorldRoleTemplate) {
        val area = _uiState.value.settings.userAreaProfile.shortArea
        val chatId = _uiState.value.selectedChatId ?: _uiState.value.threads.firstOrNull()?.id ?: return
        val deal = role.sampleDeal
        createManualDeal(
            chatId = chatId,
            title = UniversalCatalog.formatForArea(deal.title, area),
            summary = "${role.emoji} ${UniversalCatalog.formatForArea(deal.summary, area)}",
            budgetUsd = deal.suggestedAmountUsd,
            weeks = deal.weeks,
            clientName = "$area Partner"
        )
        appendAudit("WORLD_HUB", role.id, "STARTER_DEAL_ADDED", "-", deal.title)
    }

    fun sendRoleTemplateToChat(templateTitle: String, templateBody: String) {
        val targetChatId = _uiState.value.selectedChatId
            ?: _uiState.value.threads.firstOrNull()?.id
            ?: return
        updateDraft(targetChatId, templateBody)
        sendCurrentDraft(targetChatId)
        appendAudit("WORLD_HUB", targetChatId, "TEMPLATE_SENT", "-", templateTitle)
        pushToast("Sent to Chat", templateTitle)
    }

    // --- Photo-Click-to-Chat & WhatsApp-Style Inside Messaging Helpers ---

    fun openOrStartDirectChatWithPerson(
        name: String,
        subtitle: String = "",
        phoneRaw: String = "",
        photoUrl: String? = null
    ): String {
        val state = _uiState.value
        val cleanName = name.trim().ifBlank { "Sangam Contact" }
        val cleanPhone = phoneRaw.trim()

        // Try existing customer-linked thread or matching DM thread first
        val matchingCustomer = state.customers.firstOrNull { c ->
            (cleanPhone.isNotBlank() && c.phones.any { it.e164 == cleanPhone || it.raw == cleanPhone }) ||
                c.displayName.equals(cleanName, ignoreCase = true)
        }
        val linkedId = matchingCustomer?.linkedChatId?.takeIf { id -> state.threads.any { it.id == id } }
        val matchingThread = linkedId ?: state.threads.firstOrNull { t ->
            t.type == ChatType.DIRECT && (
                t.title.equals(cleanName, ignoreCase = true) ||
                    (cleanPhone.isNotBlank() && t.subtitle.contains(cleanPhone))
                )
        }?.id

        if (matchingThread != null) {
            _uiState.update {
                it.copy(
                    selectedChatId = matchingThread,
                    mobileOpenChatId = matchingThread,
                    showIndianDialerSheet = false
                )
            }
            pushToast("Chat Opened", cleanName)
            scheduleSnapshotSave()
            return matchingThread
        }

        createNewRoomOrContact(
            title = cleanName,
            subtitle = subtitle.ifBlank { cleanPhone.ifBlank { "Direct Sangam Chat" } },
            type = ChatType.DIRECT,
            phoneRaw = cleanPhone,
            company = subtitle,
            photoUrl = photoUrl
        )
        _uiState.update { it.copy(showIndianDialerSheet = false) }
        return _uiState.value.selectedChatId.orEmpty()
    }

    fun broadcastMessageToThreads(threadIds: List<String>, messageText: String): Int {
        val cleanText = messageText.trim()
        val state = _uiState.value
        val validIds = threadIds.distinct().filter { tid -> state.threads.any { it.id == tid } }
        if (cleanText.isEmpty() || validIds.isEmpty()) return 0

        val now = System.currentTimeMillis()
        val staged = state.stagedAttachments
        val newMessages = validIds.map { tid ->
            ChatMessage(
                id = "msg_${UUID.randomUUID().toString().take(8)}",
                chatId = tid,
                senderId = DharmStarterData.CURRENT_USER_ID,
                timestampLabel = currentTimeLabel(),
                timestampMillis = now,
                kind = if (staged.isNotEmpty()) MessageKind.FILE_BUNDLE else MessageKind.TEXT,
                text = "📢 [Broadcast]\n$cleanText",
                attachments = staged,
                deliveryStatus = MessageDeliveryStatus.DELIVERED
            )
        }
        _uiState.update { s ->
            s.copy(
                messages = s.messages + newMessages,
                stagedAttachments = emptyList()
            )
        }
        appendAudit("BROADCAST", "multi_${validIds.size}", "BROADCAST_SENT", "-", "${validIds.size} chats: ${cleanText.take(40)}")
        pushToast("Broadcast Sent", "Delivered to ${validIds.size} chats")
        triggerBurst(listOf("📢", "✨", "⚡"))
        scheduleSnapshotSave()
        return validIds.size
    }

    fun sendQuickLocationToChat(chatId: String, customNote: String = "") {
        val settings = _uiState.value.settings
        val area = settings.userAreaProfile
        val role = UniversalCatalog.roleById(area.primaryRoleId)
        val noteLine = customNote.trim().takeIf { it.isNotEmpty() }?.let { "\nNote: $it" }.orEmpty()
        val cardText = buildString {
            append("📍 Live Area & Location Pin\n")
            append("${area.city.ifBlank { area.shortArea }}, ${area.country}\n")
            append("Language: ${settings.language.nativeLabel} • Role: ${role.emoji} ${role.title}")
            append(noteLine)
        }
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TEXT,
            text = cardText,
            deliveryStatus = MessageDeliveryStatus.DELIVERED
        )
        _uiState.update { it.copy(messages = it.messages + msg) }
        appendAudit("CHAT", chatId, "LOCATION_SHARED", "-", area.shortArea)
        pushToast("Location Shared", area.shortArea)
        scheduleSnapshotSave()
    }

    fun sendContactCardToChat(chatId: String, name: String, phoneOrHandle: String, roleOrCompany: String = "") {
        val cleanName = name.trim().ifBlank { "Contact" }
        val cleanContact = phoneOrHandle.trim().ifBlank { "@dharm" }
        val extra = roleOrCompany.trim().takeIf { it.isNotEmpty() }?.let { "\nRole / Org: $it" }.orEmpty()
        val cardText = "🪪 Contact Card\nName: $cleanName\nContact: $cleanContact$extra"
        val msg = ChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            senderId = DharmStarterData.CURRENT_USER_ID,
            timestampLabel = currentTimeLabel(),
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.TEXT,
            text = cardText,
            deliveryStatus = MessageDeliveryStatus.DELIVERED
        )
        _uiState.update { it.copy(messages = it.messages + msg) }
        appendAudit("CHAT", chatId, "CONTACT_SHARED", "-", cleanName)
        pushToast("Contact Shared", cleanName)
        scheduleSnapshotSave()
    }

    fun publishCustomReel(
        reel: VideoReelPayload,
        caption: String,
        targetChatId: String
    ) {
        val resolvedChatId = targetChatId.takeIf { id -> _uiState.value.threads.any { it.id == id } }
            ?: _uiState.value.selectedChatId
            ?: DharmStarterData.DHARM_AI_CHAT_ID
        val threadTitle = _uiState.value.threads.firstOrNull { it.id == resolvedChatId }?.title ?: "Reels"
        val now = System.currentTimeMillis()
        val msg = ChatMessage(
            id = "msg_reel_${UUID.randomUUID().toString().take(8)}",
            chatId = resolvedChatId,
            senderId = _uiState.value.currentUser.id,
            text = caption.trim().ifBlank { "🎬 ${reel.title}" },
            timestampLabel = currentTimeLabel(),
            timestampMillis = now,
            kind = MessageKind.AI_VIDEO_REEL,
            videoReel = reel,
            deliveryStatus = MessageDeliveryStatus.DELIVERED
        )
        _uiState.update { s ->
            s.copy(messages = s.messages + msg)
        }
        appendAudit("REELS", msg.id, "CUSTOM_REEL_PUBLISHED", "-", "${reel.title} -> $threadTitle")
        scheduleSnapshotSave()
        triggerBurst(listOf("🎬", "🔥", "✨", "🚀"), intense = true)
        pushToast("Reel Published 🎬", "Live in Reels Feed & $threadTitle")
    }

    fun importDeviceContacts(contacts: List<Pair<String, String>>): Int {
        if (contacts.isEmpty()) return 0
        val existingPhones = _uiState.value.customers
            .flatMap { it.phones }
            .map { it.e164.filter(Char::isDigit).takeLast(10) }
            .toMutableSet()
        val newCustomers = mutableListOf<UnifiedCustomer>()
        val newMembers = mutableListOf<TeamMember>()
        val newThreads = mutableListOf<ChatThread>()
        val now = System.currentTimeMillis()
        val paletteHexes = listOf(0xFF00F5A0, 0xFF38BDF8, 0xFFF59E0B, 0xFFA78BFA, 0xFFFB7185, 0xFF22D3EE)

        contacts.forEachIndexed { idx, (rawName, rawPhone) ->
            val digits = rawPhone.filter(Char::isDigit)
            val tail10 = digits.takeLast(10)
            if (tail10.length < 7 || tail10 in existingPhones) return@forEachIndexed
            existingPhones.add(tail10)
            val cleanName = rawName.trim().ifBlank { rawPhone.trim() }
            val countryCode = if (rawPhone.trim().startsWith("+")) {
                rawPhone.trim().takeWhile { it == '+' || it.isDigit() }.dropLast(tail10.length).ifBlank { "+91" }
            } else {
                "+91"
            }
            val e164 = when {
                rawPhone.trim().startsWith("+") -> "+$digits"
                digits.length == 10 -> "+91$digits"
                else -> "+$digits"
            }
            val initials = cleanName.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifBlank { "C" }
            val accent = paletteHexes[idx % paletteHexes.size]
            val cid = "cust_dev_${tail10}_${UUID.randomUUID().toString().take(4)}"
            val mid = "mem_dev_${tail10}_${UUID.randomUUID().toString().take(4)}"
            val tid = "ch_dev_${tail10}_${UUID.randomUUID().toString().take(4)}"

            newMembers.add(
                TeamMember(
                    id = mid,
                    name = cleanName,
                    handle = "@${cleanName.lowercase().filter { it.isLetterOrDigit() }.take(14).ifBlank { tail10.takeLast(4) }}",
                    role = MemberRole.FRIEND_FAMILY,
                    status = LiveDevStatus.ONLINE,
                    initials = initials,
                    accentHex = accent,
                    isOnline = false,
                    lastSeen = "From device contacts",
                    bio = "Imported real device contact"
                )
            )
            newCustomers.add(
                UnifiedCustomer(
                    id = cid,
                    displayName = cleanName,
                    phones = listOf(
                        PhoneEntry(
                            raw = rawPhone,
                            e164 = e164,
                            countryCode = countryCode,
                            isPrimary = true
                        )
                    ),
                    linkedChatId = tid,
                    createdAt = now,
                    updatedAt = now
                )
            )
            newThreads.add(
                ChatThread(
                    id = tid,
                    title = cleanName,
                    subtitle = e164,
                    type = ChatType.DIRECT,
                    memberIds = listOf(DharmStarterData.CURRENT_USER_ID, mid),
                    accentHex = accent
                )
            )
        }

        if (newCustomers.isEmpty()) {
            pushToast("Contacts Synced", "All selected device contacts are already saved")
            return 0
        }

        _uiState.update { s ->
            s.copy(
                members = s.members + newMembers,
                customers = s.customers + newCustomers,
                threads = s.threads + newThreads
            )
        }
        appendAudit("CONTACTS", "bulk_${newCustomers.size}", "DEVICE_CONTACTS_IMPORTED", "-", "${newCustomers.size} real contacts")
        scheduleSnapshotSave()
        pushToast("Imported ${newCustomers.size} Contacts", "Ready for Chat, WebRTC & SIM Calling")
        return newCustomers.size
    }
}


