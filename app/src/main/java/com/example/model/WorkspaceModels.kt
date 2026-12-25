package com.example.model

import com.example.ai.DharmAiPersona
import com.example.ui.theme.AnimationLevel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AtmosphereFx
import com.example.ui.theme.LayoutPreviewMode
import com.example.ui.theme.WallpaperTexture
import com.example.utils.AppLanguage

enum class MemberRole(val title: String, val badgeCode: String, val isBusinessSide: Boolean = false) {
    EVERYDAY_USER("Personal User", "USER"),
    FRIEND_FAMILY("Friend / Family", "FRND"),
    CREATOR("Creator", "CRTR"),
    BUSINESS_OWNER("Business Owner", "OWNER", isBusinessSide = true),
    FOUNDER_CEO("Founder / CEO", "CEO", isBusinessSide = true),
    CLIENT_PARTNER("Client Partner", "CLIENT", isBusinessSide = true),
    TECH_LEAD("Tech Lead", "LEAD"),
    FRONTEND_DEV("Frontend Dev", "FE"),
    BACKEND_DEV("Backend Dev", "BE"),
    UI_UX_DESIGNER("UI/UX Designer", "UX"),
    QA_ENGINEER("QA Engineer", "QA"),
    DEVOPS("DevOps", "OPS"),
    AI_ASSISTANT("Sangam AI", "AI ✨")
}

enum class UserFocusMode(val label: String, val subtitle: String) {
    ALL_IN_ONE("All-in-One", "Friends + Creators + Dev + Business"),
    NORMAL_USER("Personal & Friends", "Everyday chat, memes, AI photos & reels"),
    BUSINESS_OWNER("Business Owner", "Clients, AI deals, proposals & updates"),
    DEVELOPER("Developer", "Code rooms, bug tickets & AI reviews")
}

enum class LiveDevStatus(val label: String, val emoji: String) {
    CODING("Shipping Code", "⚡"),
    CLOSING_DEAL("Closing Deal", "🤝"),
    IN_MEETING("Client Pitch", "💼"),
    COFFEE_POWERED("Coffee Powered", "☕"),
    IN_REVIEW("In Review", "🔍"),
    DEBUGGING("Bug Hunting", "🐞"),
    DEPLOYING("Deploying", "🚀"),
    FOCUS_MODE("Deep Focus", "🎧"),
    ONLINE("Available", "🟢")
}

data class TeamMember(
    val id: String,
    val name: String,
    val handle: String,
    val role: MemberRole,
    val status: LiveDevStatus,
    val initials: String,
    val accentHex: Long,
    val isOnline: Boolean,
    val lastSeen: String,
    val bio: String = "",
    val company: String = "",
    val photoUrl: String? = null
)

enum class ChatFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    DIRECT("Personal"),
    GROUPS("Groups"),
    TECH_CHANNELS("Channels"),
    BUSINESS_DEALS("Work"),
    STARRED("Starred"),
    SECRET("Private"),
    ARCHIVED("Archived")
}

enum class ChatType {
    AI_ASSISTANT,
    TECH_CHANNEL,
    BUSINESS_DEAL,
    DIRECT,
    GROUP
}

enum class ChatWallpaper(val label: String, val tintHex: Long?) {
    DEFAULT("Workspace Default", null),
    EMERALD_PULSE("Emerald Pulse", 0xFF10F0A8),
    CYBER_CYAN("Cyber Cyan", 0xFF38BDF8),
    VIOLET_MESH("Violet Mesh", 0xFFA78BFA),
    AMBER_OPS("Amber Gold", 0xFFF59E0B)
}

enum class MessageDeliveryStatus {
    SENDING,
    SENT,
    DELIVERED,
    SEEN
}

enum class MessageKind {
    TEXT,
    AI_RESPONSE,
    AI_VIDEO_REEL,
    CODE_SNIPPET,
    VOICE_NOTE,
    FILE_BUNDLE,
    TASK_CARD,
    DEAL_PROPOSAL,
    POLL,
    CALL_LOG,
    SYSTEM
}

enum class FileCategory(val label: String) {
    DOCUMENT("Documents"),
    CODE("Code & Web"),
    ARCHIVE_FOLDER("Archives & Folders"),
    IMAGE_DESIGN("Images & Design"),
    AUDIO_VIDEO("Audio & Video"),
    BINARY_EXEC("Builds & Binaries")
}

data class FolderNode(
    val name: String,
    val isFolder: Boolean,
    val sizeBytes: Long,
    val extension: String = "",
    val children: List<FolderNode> = emptyList()
) {
    val totalFileCount: Int
        get() = if (!isFolder) 1 else children.sumOf { it.totalFileCount }

    val totalFolderCount: Int
        get() = if (!isFolder) 0 else 1 + children.sumOf { it.totalFolderCount }

    val cumulativeSize: Long
        get() = if (!isFolder) sizeBytes else children.sumOf { it.cumulativeSize }
}

data class AttachmentItem(
    val id: String,
    val name: String,
    val extension: String,
    val sizeBytes: Long,
    val category: FileCategory,
    val mimeType: String = "application/octet-stream",
    val uriString: String? = null,
    val previewText: String? = null,
    val folderTree: FolderNode? = null,
    val caption: String = "",
    val uploadProgress: Float = 1f,
    val senderName: String = "You",
    val chatTitle: String = ""
)

data class CodeSnippetPayload(
    val title: String,
    val language: String,
    val code: String,
    val isPinned: Boolean = false
)

data class VoiceNotePayload(
    val durationSeconds: Int,
    val waveformBars: List<Float>,
    val audioFilePath: String? = null,
    val transcriptHint: String = ""
)

enum class TaskType(val label: String) {
    BUG("Bug"),
    TASK("Task"),
    FEATURE("Feature")
}

enum class TaskPriority(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

enum class TaskStatus(val label: String) {
    TODO("Todo"),
    IN_PROGRESS("In Progress"),
    DONE("Done")
}

data class TaskCardPayload(
    val ticketId: String,
    val title: String,
    val description: String,
    val type: TaskType,
    val priority: TaskPriority,
    val status: TaskStatus,
    val assigneeId: String,
    val channelId: String = ""
)

enum class DealStatus(val label: String) {
    DISCOVERY("Discovery"),
    PROPOSAL_SENT("Proposal Sent"),
    IN_BUILD("In Build"),
    SHIPPED_PAID("Shipped & Paid")
}

data class DealProposalPayload(
    val dealId: String,
    val title: String,
    val executiveSummary: String,
    val funnyTagline: String,
    val estimatedBudgetUsd: Int,
    val timelineWeeks: Int,
    val milestones: List<String>,
    val clientName: String,
    val status: DealStatus = DealStatus.PROPOSAL_SENT,
    val channelId: String = ""
)

data class PollOption(
    val id: String,
    val text: String,
    val voterIds: List<String> = emptyList()
)

data class PollPayload(
    val question: String,
    val options: List<PollOption>,
    val allowMultiple: Boolean = false
)

data class LinkPreviewPayload(
    val url: String,
    val title: String,
    val domain: String,
    val description: String
)

data class VideoReelScenePayload(
    val imagePath: String,
    val caption: String,
    val motionType: String = "ZOOM_IN"
)

data class VideoReelPayload(
    val reelId: String,
    val title: String,
    val funnyDirectorNote: String,
    val scenes: List<VideoReelScenePayload>,
    val mp4FilePath: String? = null,
    val durationSeconds: Float = 7.5f,
    val sceneDurationSeconds: Float = 2.5f
)

data class MessageReaction(
    val emoji: String,
    val userIds: List<String>
)

data class PostComment(
    val id: String,
    val authorName: String,
    val text: String,
    val timestampLabel: String,
    val authorId: String = "",
    val likedByMe: Boolean = false,
    val likeCount: Int = 0,
    val replyToAuthor: String? = null
)

data class PendingDelayedSend(
    val id: String,
    val chatId: String,
    val text: String,
    val isSilent: Boolean = false,
    val isViewOnce: Boolean = false,
    val remainingSeconds: Int = 5
)

enum class DisappearingMode(val label: String, val badge: String) {
    OFF("Off", ""),
    HOURS_24("24 Hours", "24h"),
    DAYS_7("7 Days", "7d"),
    DAYS_90("90 Days", "90d")
}

data class ChatMessage(
    val id: String,
    val chatId: String,
    val senderId: String,
    val timestampLabel: String,
    val timestampMillis: Long,
    val kind: MessageKind,
    val text: String = "",
    val replyToMessageId: String? = null,
    val reactions: List<MessageReaction> = emptyList(),
    val isEdited: Boolean = false,
    val deletedForEveryone: Boolean = false,
    val deletedForMe: Boolean = false,
    val isStarred: Boolean = false,
    val isPinned: Boolean = false,
    val deliveryStatus: MessageDeliveryStatus = MessageDeliveryStatus.SEEN,
    val attachments: List<AttachmentItem> = emptyList(),
    val codeSnippet: CodeSnippetPayload? = null,
    val voiceNote: VoiceNotePayload? = null,
    val taskCard: TaskCardPayload? = null,
    val dealProposal: DealProposalPayload? = null,
    val poll: PollPayload? = null,
    val linkPreview: LinkPreviewPayload? = null,
    val videoReel: VideoReelPayload? = null,
    val forwardedFromName: String? = null,
    val aiModelTag: String? = null,
    val isAiStreaming: Boolean = false,
    val isViewOnce: Boolean = false,
    val viewOnceOpened: Boolean = false,
    val isBookmarked: Boolean = false,
    val comments: List<PostComment> = emptyList(),
    val channel: ChannelType? = null,
    val editHistory: List<MessageEditRevision> = emptyList(),
    val isSilent: Boolean = false,
    val isQueuedOffline: Boolean = false,
    val isFailed: Boolean = false,
    val errorCode: String? = null,
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val threadTopicId: Int? = null,
    val templateId: String? = null
)

data class ChatThread(
    val id: String,
    val title: String,
    val subtitle: String,
    val type: ChatType,
    val channelTag: String = "",
    val memberIds: List<String>,
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val muted: Boolean = false,
    val unreadCount: Int = 0,
    val typingMemberName: String? = null,
    val wallpaper: ChatWallpaper = ChatWallpaper.DEFAULT,
    val draftText: String = "",
    val accentHex: Long = 0xFF10F0A8,
    val disappearingMode: DisappearingMode = DisappearingMode.OFF,
    val isLocked: Boolean = false,
    val isSecretChat: Boolean = false,
    val secretSelfDestructSec: Int = 0
)

data class TechStory(
    val id: String,
    val authorId: String,
    val title: String,
    val body: String,
    val changelogTag: String,
    val timestampLabel: String,
    val accentHex: Long,
    val viewers: List<String>,
    val isViewed: Boolean = false,
    val hasBannerArtwork: Boolean = false,
    val likedByMe: Boolean = false,
    val likeCount: Int = 0,
    val mediaUriString: String? = null
)

data class ActiveCallState(
    val callId: String = "",
    val chatId: String,
    val customerId: String = "",
    val peerName: String,
    val peerSubtitle: String,
    val peerPhotoUrl: String? = null,
    val peerPhoneOrHandle: String = "",
    val channel: CallChannel = CallChannel.WHATSAPP_VOIP,
    val direction: CallDirection = CallDirection.OUTGOING,
    val isVideo: Boolean,
    val status: CallStatus = CallStatus.RINGING,
    val isRinging: Boolean = true,
    val isIncomingWaiting: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = false,
    val audioOutputRoute: String = "Phone / Earpiece",
    val isCameraOn: Boolean = true,
    val cameraFacingFront: Boolean = true,
    val isScreenSharing: Boolean = false,
    val isOnHold: Boolean = false,
    val isReconnecting: Boolean = false,
    val iceRestartCount: Int = 0,
    val networkQuality: NetworkQuality = NetworkQuality.EXCELLENT,
    val pendingVideoUpgradeRequest: Boolean = false,
    val showKeypad: Boolean = false,
    val dtmfBuffer: String = "",
    val sdpOfferRef: String = "",
    val elapsedSeconds: Int = 0
)

data class ToastNotification(
    val id: String,
    val title: String,
    val body: String,
    val accentHex: Long = 0xFF10F0A8
)

enum class PrivacyAudience(val label: String) {
    EVERYONE("Everyone"),
    CONTACTS("My Contacts"),
    NOBODY("Nobody")
}

enum class AutoLockTimeout(val label: String, val timeoutMs: Long) {
    IMMEDIATE("Immediately", 0L),
    ONE_MIN("1 minute", 60_000L),
    FIVE_MIN("5 minutes", 5 * 60_000L),
    THIRTY_MIN("30 minutes", 30 * 60_000L)
}

data class LinkedDeviceSession(
    val id: String,
    val deviceName: String,
    val platform: String,
    val locationLabel: String,
    val lastActiveLabel: String,
    val isCurrentDevice: Boolean = false
)

data class WorkspaceSettings(
    val themeMode: AppThemeMode = AppThemeMode.SERENE_IVORY,
    val previousThemeMode: AppThemeMode = AppThemeMode.WHITE_GREY,
    val customChatFontSizeSp: Float = 15f,
    val compactLayout: Boolean = false,
    val autoDownloadMedia: Boolean = true,
    val allowPersonalizedAds: Boolean = false,
    val privateChatsNeverUsedForAds: Boolean = true,
    val userAgeBracket: String = "ADULT_18_PLUS",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val textureStyle: WallpaperTexture = WallpaperTexture.SOLID_MINIMAL,
    val animationLevel: AnimationLevel = AnimationLevel.BALANCED,
    val layoutPreviewMode: LayoutPreviewMode = LayoutPreviewMode.AUTO,
    val aiPersona: DharmAiPersona = DharmAiPersona.WITTY_PRO,
    val userFocusMode: UserFocusMode = UserFocusMode.ALL_IN_ONE,
    val showStoriesBar: Boolean = true,
    val desktopToastEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val readReceiptsEnabled: Boolean = true,
    val typingIndicatorsEnabled: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val simulateOffline: Boolean = false,
    val appLockEnabled: Boolean = false,
    val appLockPin: String = "1234",
    val liveSimulationEnabled: Boolean = true,
    val fontScaleMultiplier: Float = 1.0f,
    val soundEffectsEnabled: Boolean = true,
    val workspaceName: String = "Sangam",
    val adminPin: String = "1234",
    val areaRegionId: String = "india",
    val areaCountry: String = "India",
    val areaState: String = "",
    val areaCity: String = "",
    val areaPostalCode: String = "",
    val primaryRoleId: String = "owner",
    val selectedRoleIdsCsv: String = "owner,teacher,distributor",
    val customRoleTitle: String = "",
    val twoStepEnabled: Boolean = false,
    val twoStepPinHash: String = "",
    val twoStepRecoveryEmail: String = "",
    val securityNotificationsEnabled: Boolean = true,
    val screenshotBlockingGlobal: Boolean = false,
    val silenceUnknownCallers: Boolean = false,
    val protectCallIpEnabled: Boolean = true,
    val disableLinkPreviews: Boolean = false,
    val linkSafetyShieldEnabled: Boolean = true,
    val lastSeenPrivacy: PrivacyAudience = PrivacyAudience.CONTACTS,
    val profilePhotoPrivacy: PrivacyAudience = PrivacyAudience.EVERYONE,
    val aboutPrivacy: PrivacyAudience = PrivacyAudience.EVERYONE,
    val statusPrivacy: PrivacyAudience = PrivacyAudience.CONTACTS,
    val groupAddPrivacy: PrivacyAudience = PrivacyAudience.CONTACTS,
    val defaultDisappearingMode: DisappearingMode = DisappearingMode.OFF,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilMs: Long = 0L,
    val strictVerificationGateEnabled: Boolean = false,
    val aiDeepThinkingEnabled: Boolean = true,
    val atmosphereFx: AtmosphereFx = AtmosphereFx.AUTO
) {
    val userAreaProfile: UserAreaProfile
        get() = UserAreaProfile(
            regionId = areaRegionId,
            country = areaCountry,
            state = areaState,
            city = areaCity,
            postalCode = areaPostalCode,
            primaryRoleId = primaryRoleId,
            selectedRoleIds = selectedRoleIdsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf(primaryRoleId) },
            customRoleTitle = customRoleTitle
        )
}
