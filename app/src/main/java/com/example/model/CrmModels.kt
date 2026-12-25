package com.example.model

enum class ChannelType(val shortBadge: String, val displayName: String) {
    WHATSAPP("CL", "ChatLine"),
    INSTAGRAM("SG", "Snapgram"),
    TELEGRAM("SK", "Skygram")
}

enum class ButtonUiState {
    IDLE,
    HOVER_FOCUS,
    PRESSED,
    DISABLED,
    LOADING,
    SUCCESS,
    ERROR
}

enum class InstagramAccountType(val label: String) {
    BUSINESS("Business"),
    CREATOR("Creator"),
    PERSONAL("Personal")
}

enum class InstagramBucket(val label: String) {
    PRIMARY("Primary"),
    GENERAL("General"),
    REQUESTS("Requests"),
    ARCHIVED("Archived")
}

enum class TelegramEntityType(val label: String) {
    USER("User"),
    SUPERGROUP("Supergroup"),
    CHANNEL("Channel"),
    BOT("Bot")
}

enum class MediaAssetType {
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    STICKER
}

enum class MediaUploadState {
    PENDING,
    UPLOADING,
    READY,
    FAILED
}

data class MediaAsset(
    val id: String,
    val type: MediaAssetType,
    val url: String? = null,
    val localBlobKey: String? = null,
    val thumbnailUrl: String? = null,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int = 0,
    val height: Int = 0,
    val caption: String = "",
    val isSpoiler: Boolean = false,
    val uploadState: MediaUploadState = MediaUploadState.READY
)

data class PhoneEntry(
    val raw: String,
    val e164: String,
    val countryCode: String,
    val isPrimary: Boolean = true,
    val whatsappVerified: Boolean = false
)

data class InstagramProfile(
    val handle: String,
    val scopedUserId: String,
    val accountType: InstagramAccountType = InstagramAccountType.BUSINESS,
    val isVerified: Boolean = false,
    val avatarUrl: String? = null,
    val followerCount: Int = 0,
    val bioSnippet: String = "",
    val hasActiveStory: Boolean = false,
    val bucket: InstagramBucket = InstagramBucket.PRIMARY,
    val unreadCount: Int = 0
)

data class ForumTopic(
    val threadTopicId: Int,
    val title: String,
    val emoji: String = "💬"
)

data class TelegramProfile(
    val handle: String,
    val chatId: Long,
    val entityType: TelegramEntityType = TelegramEntityType.USER,
    val maskedPhone: String = "Hidden",
    val avatarUrl: String? = null,
    val forumTopics: List<ForumTopic> = emptyList(),
    val activeTopicId: Int = 1
)

data class OptInConsent(
    val whatsapp: Boolean = true,
    val timestampLabel: String = "",
    val source: String = "Chat Inquiry"
)

data class UnifiedCustomer(
    val id: String,
    val primaryPhotoUrl: String? = null,
    val displayName: String,
    val companyName: String = "",
    val phones: List<PhoneEntry> = emptyList(),
    val instagram: InstagramProfile? = null,
    val telegram: TelegramProfile? = null,
    val tags: List<String> = emptyList(),
    val assignedStaff: String = "You",
    val optIn: OptInConsent = OptInConsent(),
    val lastInboundAtMillis: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val linkedChatId: String? = null
) {
    val hasWhatsApp: Boolean get() = phones.any { it.e164.isNotBlank() }
    val hasVoip: Boolean get() = hasWhatsApp || telegram != null
    val hasInstagram: Boolean get() = instagram != null && instagram.handle.isNotBlank()
    val hasTelegram: Boolean get() = telegram != null && (telegram.handle.isNotBlank() || telegram.chatId != 0L)
}

data class MessageEditRevision(
    val previousText: String,
    val editedAtUtc: String,
    val editedAtIst: String
)

enum class CallChannel(val label: String) {
    WHATSAPP_VOIP("ChatLine VoIP"),
    TELEGRAM_VOIP("Skygram VoIP"),
    INTERNAL_WEBRTC("WebRTC HD")
}

enum class CallDirection(val label: String) {
    OUTGOING("Outgoing"),
    INCOMING("Incoming")
}

enum class CallType(val label: String) {
    AUDIO("Audio"),
    VIDEO("Video")
}

enum class CallStatus(val label: String) {
    RINGING("Ringing"),
    CONNECTING("Connecting"),
    CONNECTED("Connected"),
    HOLD("On Hold"),
    ENDED("Ended"),
    MISSED("Missed"),
    REJECTED("Declined"),
    BUSY("Busy"),
    FAILED("Failed")
}

enum class NetworkQuality(val label: String, val bars: Int) {
    EXCELLENT("Excellent", 4),
    GOOD("Good", 3),
    FAIR("Fair", 2),
    POOR("Poor", 1)
}

data class CallRecord(
    val id: String,
    val customerId: String,
    val chatId: String,
    val channel: CallChannel = CallChannel.WHATSAPP_VOIP,
    val direction: CallDirection = CallDirection.OUTGOING,
    val type: CallType = CallType.AUDIO,
    val peerName: String,
    val peerPhotoUrl: String? = null,
    val peerPhoneOrHandle: String = "",
    val status: CallStatus = CallStatus.ENDED,
    val durationSec: Int = 0,
    val networkQuality: NetworkQuality = NetworkQuality.EXCELLENT,
    val endReason: String = "Completed",
    val startedAtUtc: String,
    val startedAtIst: String,
    val connectedAtMillis: Long? = null,
    val endedAtMillis: Long? = null,
    val sdpOfferRef: String = "",
    val iceRestartCount: Int = 0
)

data class AuditLogEntry(
    val id: String,
    val utcTimestamp: String,
    val istTimestamp: String,
    val actorName: String,
    val channel: String,
    val entityId: String,
    val actionType: String,
    val oldValue: String,
    val newValue: String,
    val status: String
)

data class OfflineQueueItem(
    val id: String,
    val messageId: String,
    val customerId: String,
    val chatId: String,
    val channel: ChannelType,
    val previewText: String,
    val mediaCount: Int = 0,
    val retryCount: Int = 0,
    val nextBackoffSec: Int = 2,
    val createdAtIst: String,
    val lastError: String? = null
)

data class WhatsAppTemplate(
    val id: String,
    val name: String,
    val category: String,
    val headerPhotoUrl: String? = null,
    val bodyPattern: String,
    val variableCount: Int
)

data class CommentToDmRule(
    val id: String,
    val keyword: String,
    val replyTemplate: String,
    val enabled: Boolean = true,
    val cooldownMinutes: Int = 15,
    val maxPerHour: Int = 20,
    val triggeredThisHour: Int = 0
)

data class TelegramWebhookConfig(
    val botHandle: String = "@dharm_crm_bot",
    val maskedBotToken: String = "****...7f9a",
    val maskedWebhookSecret: String = "****...3c1e",
    val isHealthy: Boolean = true,
    val lastPingLabel: String = "Healthy • 42ms",
    val pendingWebhookRetries: Int = 0
)

data class AppNotificationItem(
    val id: String,
    val module: String, // Snapgram, ChatLine, Skygram
    val title: String,
    val body: String,
    val actorName: String,
    val actorPhotoUrl: String? = null,
    val timestampIst: String,
    val isRead: Boolean = false,
    val targetChatId: String? = null,
    val accentHex: Long = 0xFF00F5A0
)

data class AccountProfile(
    val id: String,
    val name: String,
    val handle: String,
    val roleBadge: String,
    val bio: String,
    val accentHex: Long,
    val photoUrl: String? = null
)

data class SkygramBotItem(
    val id: String,
    val handle: String,
    val displayName: String,
    val description: String,
    val commands: List<String>,
    val tokenMasked: String,
    val isActive: Boolean = true
)

data class SnapgramHighlight(
    val id: String,
    val title: String,
    val emoji: String,
    val coverAccentHex: Long,
    val storyCount: Int
)

data class MiniAppNoteItem(
    val id: String,
    val title: String,
    val body: String,
    val updatedAtIst: String
)
