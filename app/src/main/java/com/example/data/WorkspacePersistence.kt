package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ai.DharmAiPersona
import com.example.model.*
import com.example.ui.theme.AnimationLevel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AtmosphereFx
import com.example.ui.theme.LayoutPreviewMode
import com.example.ui.theme.WallpaperTexture
import com.example.utils.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.settingsDataStore by preferencesDataStore(name = "dharm_settings")

data class PersistedWorkspaceSnapshot(
    val members: List<TeamMember>,
    val threads: List<ChatThread>,
    val messages: List<ChatMessage>,
    val stories: List<TechStory>,
    val customers: List<UnifiedCustomer> = emptyList(),
    val callRecords: List<CallRecord> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val offlineQueue: List<OfflineQueueItem> = emptyList(),
    val commentToDmRules: List<CommentToDmRule> = emptyList(),
    val telegramWebhook: TelegramWebhookConfig = TelegramWebhookConfig(),
    val accounts: List<AccountProfile> = emptyList(),
    val activeAccountId: String? = null,
    val skygramBots: List<SkygramBotItem> = emptyList(),
    val highlights: List<SnapgramHighlight> = emptyList(),
    val miniNotes: List<MiniAppNoteItem> = emptyList(),
    val blockedUserIds: List<String> = emptyList(),
    val verifiedContactIds: List<String> = emptyList(),
    val linkedSessions: List<LinkedDeviceSession> = emptyList()
)

class WorkspacePersistence(private val context: Context) {

    private val snapshotFile: File
        get() = File(context.filesDir, "dharm_workspace_v1.json")

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("app_language")
        val TEXTURE = stringPreferencesKey("texture_style")
        val ANIMATION = stringPreferencesKey("animation_level")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val AI_PERSONA = stringPreferencesKey("ai_persona")
        val SHOW_STORIES = booleanPreferencesKey("show_stories")
        val DESKTOP_TOAST = booleanPreferencesKey("desktop_toast")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val READ_RECEIPTS = booleanPreferencesKey("read_receipts")
        val TYPING_INDICATORS = booleanPreferencesKey("typing_indicators")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val SIMULATE_OFFLINE = booleanPreferencesKey("simulate_offline")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_PIN = stringPreferencesKey("app_lock_pin")
        val WORKSPACE_NAME = stringPreferencesKey("workspace_name")
        val ADMIN_PIN = stringPreferencesKey("admin_pin")
        val USER_FOCUS_MODE = stringPreferencesKey("user_focus_mode")
        val AREA_REGION_ID = stringPreferencesKey("area_region_id")
        val AREA_COUNTRY = stringPreferencesKey("area_country")
        val AREA_STATE = stringPreferencesKey("area_state")
        val AREA_CITY = stringPreferencesKey("area_city")
        val AREA_POSTAL = stringPreferencesKey("area_postal_code")
        val PRIMARY_ROLE_ID = stringPreferencesKey("primary_role_id")
        val SELECTED_ROLES_CSV = stringPreferencesKey("selected_roles_csv")
        val CUSTOM_ROLE_TITLE = stringPreferencesKey("custom_role_title")
        val TWO_STEP_ENABLED = booleanPreferencesKey("two_step_enabled")
        val TWO_STEP_PIN_HASH = stringPreferencesKey("two_step_pin_hash")
        val TWO_STEP_RECOVERY_EMAIL = stringPreferencesKey("two_step_recovery_email")
        val SECURITY_NOTIFS = booleanPreferencesKey("security_notifications")
        val SCREENSHOT_BLOCK_GLOBAL = booleanPreferencesKey("screenshot_block_global")
        val SILENCE_UNKNOWN_CALLERS = booleanPreferencesKey("silence_unknown_callers")
        val PROTECT_CALL_IP = booleanPreferencesKey("protect_call_ip")
        val DISABLE_LINK_PREVIEWS = booleanPreferencesKey("disable_link_previews")
        val LINK_SAFETY_SHIELD = booleanPreferencesKey("link_safety_shield")
        val LAST_SEEN_PRIVACY = stringPreferencesKey("last_seen_privacy")
        val PROFILE_PHOTO_PRIVACY = stringPreferencesKey("profile_photo_privacy")
        val ABOUT_PRIVACY = stringPreferencesKey("about_privacy")
        val STATUS_PRIVACY = stringPreferencesKey("status_privacy")
        val GROUP_ADD_PRIVACY = stringPreferencesKey("group_add_privacy")
        val DEFAULT_DISAPPEARING = stringPreferencesKey("default_disappearing_mode")
        val AUTO_LOCK_TIMEOUT = stringPreferencesKey("auto_lock_timeout")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LOCKOUT_UNTIL = longPreferencesKey("pin_lockout_until")
        val STRICT_VERIFICATION_GATE = booleanPreferencesKey("strict_verification_gate")
        val AI_DEEP_THINKING = booleanPreferencesKey("ai_deep_thinking")
        val ATMOSPHERE_FX = stringPreferencesKey("atmosphere_fx")
    }

    suspend fun loadSettings(): WorkspaceSettings {
        return try {
            context.settingsDataStore.data.map { prefs ->
                WorkspaceSettings(
                    themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                        AppThemeMode.entries.firstOrNull { it.name == name }
                    } ?: AppThemeMode.SERENE_IVORY,
                    language = prefs[Keys.LANGUAGE]?.let { name ->
                        AppLanguage.entries.firstOrNull { it.name == name }
                    } ?: AppLanguage.ENGLISH,
                    textureStyle = prefs[Keys.TEXTURE]?.let { name ->
                        WallpaperTexture.entries.firstOrNull { it.name == name }
                    } ?: WallpaperTexture.SOLID_MINIMAL,
                    animationLevel = prefs[Keys.ANIMATION]?.let { name ->
                        AnimationLevel.entries.firstOrNull { it.name == name }
                    } ?: AnimationLevel.BALANCED,
                    layoutPreviewMode = prefs[Keys.LAYOUT_MODE]?.let { name ->
                        LayoutPreviewMode.entries.firstOrNull { it.name == name }
                    } ?: LayoutPreviewMode.AUTO,
                    aiPersona = prefs[Keys.AI_PERSONA]?.let { name ->
                        DharmAiPersona.entries.firstOrNull { it.name == name }
                    } ?: DharmAiPersona.WITTY_PRO,
                    userFocusMode = prefs[Keys.USER_FOCUS_MODE]?.let { name ->
                        UserFocusMode.entries.firstOrNull { it.name == name }
                    } ?: UserFocusMode.ALL_IN_ONE,
                    showStoriesBar = prefs[Keys.SHOW_STORIES] ?: true,
                    desktopToastEnabled = prefs[Keys.DESKTOP_TOAST] ?: true,
                    notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
                    readReceiptsEnabled = prefs[Keys.READ_RECEIPTS] ?: true,
                    typingIndicatorsEnabled = prefs[Keys.TYPING_INDICATORS] ?: true,
                    onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
                    simulateOffline = prefs[Keys.SIMULATE_OFFLINE] ?: false,
                    appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
                    appLockPin = prefs[Keys.APP_LOCK_PIN]?.takeIf { it.isNotBlank() } ?: "1234",
                    workspaceName = prefs[Keys.WORKSPACE_NAME] ?: "Sangam",
                    adminPin = prefs[Keys.ADMIN_PIN]?.takeIf { it.isNotBlank() } ?: "1234",
                    areaRegionId = prefs[Keys.AREA_REGION_ID] ?: "india",
                    areaCountry = prefs[Keys.AREA_COUNTRY] ?: "India",
                    areaState = prefs[Keys.AREA_STATE] ?: "",
                    areaCity = prefs[Keys.AREA_CITY] ?: "",
                    areaPostalCode = prefs[Keys.AREA_POSTAL] ?: "",
                    primaryRoleId = prefs[Keys.PRIMARY_ROLE_ID] ?: "owner",
                    selectedRoleIdsCsv = prefs[Keys.SELECTED_ROLES_CSV] ?: "owner,teacher,distributor",
                    customRoleTitle = prefs[Keys.CUSTOM_ROLE_TITLE] ?: "",
                    twoStepEnabled = prefs[Keys.TWO_STEP_ENABLED] ?: false,
                    twoStepPinHash = prefs[Keys.TWO_STEP_PIN_HASH] ?: "",
                    twoStepRecoveryEmail = prefs[Keys.TWO_STEP_RECOVERY_EMAIL] ?: "",
                    securityNotificationsEnabled = prefs[Keys.SECURITY_NOTIFS] ?: true,
                    screenshotBlockingGlobal = prefs[Keys.SCREENSHOT_BLOCK_GLOBAL] ?: false,
                    silenceUnknownCallers = prefs[Keys.SILENCE_UNKNOWN_CALLERS] ?: false,
                    protectCallIpEnabled = prefs[Keys.PROTECT_CALL_IP] ?: true,
                    disableLinkPreviews = prefs[Keys.DISABLE_LINK_PREVIEWS] ?: false,
                    linkSafetyShieldEnabled = prefs[Keys.LINK_SAFETY_SHIELD] ?: true,
                    lastSeenPrivacy = prefs[Keys.LAST_SEEN_PRIVACY]?.let { name -> PrivacyAudience.entries.firstOrNull { it.name == name } } ?: PrivacyAudience.CONTACTS,
                    profilePhotoPrivacy = prefs[Keys.PROFILE_PHOTO_PRIVACY]?.let { name -> PrivacyAudience.entries.firstOrNull { it.name == name } } ?: PrivacyAudience.EVERYONE,
                    aboutPrivacy = prefs[Keys.ABOUT_PRIVACY]?.let { name -> PrivacyAudience.entries.firstOrNull { it.name == name } } ?: PrivacyAudience.EVERYONE,
                    statusPrivacy = prefs[Keys.STATUS_PRIVACY]?.let { name -> PrivacyAudience.entries.firstOrNull { it.name == name } } ?: PrivacyAudience.CONTACTS,
                    groupAddPrivacy = prefs[Keys.GROUP_ADD_PRIVACY]?.let { name -> PrivacyAudience.entries.firstOrNull { it.name == name } } ?: PrivacyAudience.CONTACTS,
                    defaultDisappearingMode = prefs[Keys.DEFAULT_DISAPPEARING]?.let { name -> DisappearingMode.entries.firstOrNull { it.name == name } } ?: DisappearingMode.OFF,
                    autoLockTimeout = prefs[Keys.AUTO_LOCK_TIMEOUT]?.let { name -> AutoLockTimeout.entries.firstOrNull { it.name == name } } ?: AutoLockTimeout.IMMEDIATE,
                    pinFailedAttempts = prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
                    pinLockoutUntilMs = prefs[Keys.PIN_LOCKOUT_UNTIL] ?: 0L,
                    strictVerificationGateEnabled = prefs[Keys.STRICT_VERIFICATION_GATE] ?: false,
                    aiDeepThinkingEnabled = prefs[Keys.AI_DEEP_THINKING] ?: true,
                    atmosphereFx = prefs[Keys.ATMOSPHERE_FX]?.let { name ->
                        AtmosphereFx.entries.firstOrNull { it.name == name }
                    } ?: AtmosphereFx.AUTO
                )
            }.first()
        } catch (_: Exception) {
            WorkspaceSettings()
        }
    }

    suspend fun saveSettings(settings: WorkspaceSettings) {
        try {
            context.settingsDataStore.edit { prefs ->
                prefs[Keys.THEME_MODE] = settings.themeMode.name
                prefs[Keys.LANGUAGE] = settings.language.name
                prefs[Keys.TEXTURE] = settings.textureStyle.name
                prefs[Keys.ANIMATION] = settings.animationLevel.name
                prefs[Keys.LAYOUT_MODE] = settings.layoutPreviewMode.name
                prefs[Keys.AI_PERSONA] = settings.aiPersona.name
                prefs[Keys.USER_FOCUS_MODE] = settings.userFocusMode.name
                prefs[Keys.SHOW_STORIES] = settings.showStoriesBar
                prefs[Keys.DESKTOP_TOAST] = settings.desktopToastEnabled
                prefs[Keys.NOTIFICATIONS] = settings.notificationsEnabled
                prefs[Keys.READ_RECEIPTS] = settings.readReceiptsEnabled
                prefs[Keys.TYPING_INDICATORS] = settings.typingIndicatorsEnabled
                prefs[Keys.ONBOARDING_DONE] = settings.onboardingCompleted
                prefs[Keys.SIMULATE_OFFLINE] = settings.simulateOffline
                prefs[Keys.APP_LOCK_ENABLED] = settings.appLockEnabled
                prefs[Keys.APP_LOCK_PIN] = settings.appLockPin
                prefs[Keys.WORKSPACE_NAME] = settings.workspaceName
                prefs[Keys.ADMIN_PIN] = settings.adminPin
                prefs[Keys.AREA_REGION_ID] = settings.areaRegionId
                prefs[Keys.AREA_COUNTRY] = settings.areaCountry
                prefs[Keys.AREA_STATE] = settings.areaState
                prefs[Keys.AREA_CITY] = settings.areaCity
                prefs[Keys.AREA_POSTAL] = settings.areaPostalCode
                prefs[Keys.PRIMARY_ROLE_ID] = settings.primaryRoleId
                prefs[Keys.SELECTED_ROLES_CSV] = settings.selectedRoleIdsCsv
                prefs[Keys.CUSTOM_ROLE_TITLE] = settings.customRoleTitle
                prefs[Keys.TWO_STEP_ENABLED] = settings.twoStepEnabled
                prefs[Keys.TWO_STEP_PIN_HASH] = settings.twoStepPinHash
                prefs[Keys.TWO_STEP_RECOVERY_EMAIL] = settings.twoStepRecoveryEmail
                prefs[Keys.SECURITY_NOTIFS] = settings.securityNotificationsEnabled
                prefs[Keys.SCREENSHOT_BLOCK_GLOBAL] = settings.screenshotBlockingGlobal
                prefs[Keys.SILENCE_UNKNOWN_CALLERS] = settings.silenceUnknownCallers
                prefs[Keys.PROTECT_CALL_IP] = settings.protectCallIpEnabled
                prefs[Keys.DISABLE_LINK_PREVIEWS] = settings.disableLinkPreviews
                prefs[Keys.LINK_SAFETY_SHIELD] = settings.linkSafetyShieldEnabled
                prefs[Keys.LAST_SEEN_PRIVACY] = settings.lastSeenPrivacy.name
                prefs[Keys.PROFILE_PHOTO_PRIVACY] = settings.profilePhotoPrivacy.name
                prefs[Keys.ABOUT_PRIVACY] = settings.aboutPrivacy.name
                prefs[Keys.STATUS_PRIVACY] = settings.statusPrivacy.name
                prefs[Keys.GROUP_ADD_PRIVACY] = settings.groupAddPrivacy.name
                prefs[Keys.DEFAULT_DISAPPEARING] = settings.defaultDisappearingMode.name
                prefs[Keys.AUTO_LOCK_TIMEOUT] = settings.autoLockTimeout.name
                prefs[Keys.PIN_FAILED_ATTEMPTS] = settings.pinFailedAttempts
                prefs[Keys.PIN_LOCKOUT_UNTIL] = settings.pinLockoutUntilMs
                prefs[Keys.STRICT_VERIFICATION_GATE] = settings.strictVerificationGateEnabled
                prefs[Keys.AI_DEEP_THINKING] = settings.aiDeepThinkingEnabled
                prefs[Keys.ATMOSPHERE_FX] = settings.atmosphereFx.name
            }
        } catch (_: Exception) {
        }
    }

    fun serializeSnapshotToJson(snapshot: PersistedWorkspaceSnapshot, prettyIndent: Boolean = false): String {
        val root = JSONObject()
        root.put("backupVersion", 2)
        root.put("members", JSONArray().apply {
            snapshot.members.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("handle", m.handle)
                    put("role", m.role.name)
                    put("status", m.status.name)
                    put("initials", m.initials)
                    put("accentHex", m.accentHex)
                    put("isOnline", m.isOnline)
                    put("lastSeen", m.lastSeen)
                    put("bio", m.bio)
                    put("company", m.company)
                    m.photoUrl?.let { put("photoUrl", it) }
                })
            }
        })
        root.put("threads", JSONArray().apply {
            snapshot.threads.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("subtitle", t.subtitle)
                    put("type", t.type.name)
                    put("channelTag", t.channelTag)
                    put("memberIds", JSONArray(t.memberIds))
                    put("pinned", t.pinned)
                    put("archived", t.archived)
                    put("muted", t.muted)
                    put("unreadCount", t.unreadCount)
                    put("wallpaper", t.wallpaper.name)
                    put("draftText", t.draftText)
                    put("accentHex", t.accentHex)
                    put("disappearingMode", t.disappearingMode.name)
                    put("isLocked", t.isLocked)
                    put("isSecretChat", t.isSecretChat)
                    put("secretSelfDestructSec", t.secretSelfDestructSec)
                })
            }
        })
        root.put("stories", JSONArray().apply {
            snapshot.stories.forEach { st ->
                put(JSONObject().apply {
                    put("id", st.id)
                    put("authorId", st.authorId)
                    put("title", st.title)
                    put("body", st.body)
                    put("changelogTag", st.changelogTag)
                    put("timestampLabel", st.timestampLabel)
                    put("accentHex", st.accentHex)
                    put("viewers", JSONArray(st.viewers))
                    put("isViewed", st.isViewed)
                    put("hasBannerArtwork", st.hasBannerArtwork)
                    put("likedByMe", st.likedByMe)
                    put("likeCount", st.likeCount)
                    st.mediaUriString?.let { put("mediaUriString", it) }
                })
            }
        })
        root.put("messages", JSONArray().apply {
            snapshot.messages.filter { !it.isAiStreaming }.forEach { msg ->
                put(encodeMessage(msg))
            }
        })
        root.put("customers", encodeCustomers(snapshot.customers))
        root.put("callRecords", encodeCallRecords(snapshot.callRecords))
        root.put("auditLogs", encodeAuditLogs(snapshot.auditLogs))
        root.put("offlineQueue", encodeOfflineQueue(snapshot.offlineQueue))
        root.put("commentToDmRules", encodeCommentToDmRules(snapshot.commentToDmRules))
        root.put("telegramWebhook", encodeTelegramWebhook(snapshot.telegramWebhook))
        root.put("accounts", encodeAccounts(snapshot.accounts))
        snapshot.activeAccountId?.let { root.put("activeAccountId", it) }
        root.put("skygramBots", encodeBots(snapshot.skygramBots))
        root.put("highlights", encodeHighlights(snapshot.highlights))
        root.put("miniNotes", encodeMiniNotes(snapshot.miniNotes))
        root.put("blockedUserIds", JSONArray(snapshot.blockedUserIds))
        root.put("verifiedContactIds", JSONArray(snapshot.verifiedContactIds))
        root.put("linkedSessions", encodeLinkedSessions(snapshot.linkedSessions))
        return if (prettyIndent) root.toString(2) else root.toString()
    }

    fun deserializeSnapshotFromJson(jsonText: String): PersistedWorkspaceSnapshot? {
        return try {
            val root = JSONObject(jsonText)
            val members = parseMembers(root.optJSONArray("members"))
            val threads = parseThreads(root.optJSONArray("threads"))
            val stories = parseStories(root.optJSONArray("stories"))
            val messages = parseMessages(root.optJSONArray("messages"))
            val customers = parseCustomers(root.optJSONArray("customers")).ifEmpty { CrmStarterData.initialCustomers }
            val callRecords = parseCallRecords(root.optJSONArray("callRecords")).ifEmpty { CrmStarterData.initialCallRecords }
            val auditLogs = parseAuditLogs(root.optJSONArray("auditLogs")).ifEmpty { CrmStarterData.initialAuditLogs }
            val offlineQueue = parseOfflineQueue(root.optJSONArray("offlineQueue"))
            val rules = parseCommentToDmRules(root.optJSONArray("commentToDmRules")).ifEmpty { CrmStarterData.initialCommentToDmRules }
            val webhook = parseTelegramWebhook(root.optJSONObject("telegramWebhook"))
            val accounts = parseAccounts(root.optJSONArray("accounts")).ifEmpty { CrmStarterData.initialAccounts }
            val activeAccountId = root.optString("activeAccountId", "").takeIf { it.isNotBlank() }
            val bots = parseBots(root.optJSONArray("skygramBots")).ifEmpty { CrmStarterData.initialBots }
            val highlights = parseHighlights(root.optJSONArray("highlights")).ifEmpty { CrmStarterData.initialHighlights }
            val miniNotes = parseMiniNotes(root.optJSONArray("miniNotes")).ifEmpty { CrmStarterData.initialMiniNotes }
            val blockedArr = root.optJSONArray("blockedUserIds")
            val blocked = if (blockedArr == null) emptyList() else (0 until blockedArr.length()).map { blockedArr.getString(it) }
            val verifiedArr = root.optJSONArray("verifiedContactIds")
            val verified = if (verifiedArr == null) emptyList() else (0 until verifiedArr.length()).map { verifiedArr.getString(it) }
            val sessions = parseLinkedSessions(root.optJSONArray("linkedSessions"))
            if (members.isEmpty() || threads.isEmpty()) null
            else PersistedWorkspaceSnapshot(
                members = members,
                threads = threads,
                messages = messages,
                stories = stories,
                customers = customers,
                callRecords = callRecords,
                auditLogs = auditLogs,
                offlineQueue = offlineQueue,
                commentToDmRules = rules,
                telegramWebhook = webhook,
                accounts = accounts,
                activeAccountId = activeAccountId,
                skygramBots = bots,
                highlights = highlights,
                miniNotes = miniNotes,
                blockedUserIds = blocked,
                verifiedContactIds = verified,
                linkedSessions = sessions
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveWorkspaceSnapshot(snapshot: PersistedWorkspaceSnapshot) = withContext(Dispatchers.IO) {
        try {
            snapshotFile.writeText(serializeSnapshotToJson(snapshot))
        } catch (_: Exception) {
        }
    }

    suspend fun loadWorkspaceSnapshot(): PersistedWorkspaceSnapshot? = withContext(Dispatchers.IO) {
        if (!snapshotFile.exists()) return@withContext null
        return@withContext deserializeSnapshotFromJson(snapshotFile.readText())
    }

    suspend fun clearWorkspaceSnapshot() = withContext(Dispatchers.IO) {
        try {
            if (snapshotFile.exists()) snapshotFile.delete()
        } catch (_: Exception) {
        }
    }

    private fun encodeMessage(m: ChatMessage): JSONObject = JSONObject().apply {
        put("id", m.id)
        put("chatId", m.chatId)
        put("senderId", m.senderId)
        put("timestampLabel", m.timestampLabel)
        put("timestampMillis", m.timestampMillis)
        put("kind", m.kind.name)
        put("text", m.text)
        m.replyToMessageId?.let { put("replyToMessageId", it) }
        put("isEdited", m.isEdited)
        put("deletedForEveryone", m.deletedForEveryone)
        put("deletedForMe", m.deletedForMe)
        put("isStarred", m.isStarred)
        put("isPinned", m.isPinned)
        put("deliveryStatus", m.deliveryStatus.name)
        m.forwardedFromName?.let { put("forwardedFromName", it) }
        m.aiModelTag?.let { put("aiModelTag", it) }
        put("isViewOnce", m.isViewOnce)
        put("viewOnceOpened", m.viewOnceOpened)
        put("isBookmarked", m.isBookmarked)
        m.channel?.let { put("channel", it.name) }
        put("isSilent", m.isSilent)
        put("isQueuedOffline", m.isQueuedOffline)
        put("isFailed", m.isFailed)
        m.errorCode?.let { put("errorCode", it) }
        m.errorMessage?.let { put("errorMessage", it) }
        put("retryCount", m.retryCount)
        m.threadTopicId?.let { put("threadTopicId", it) }
        m.templateId?.let { put("templateId", it) }
        put("editHistory", JSONArray().apply {
            m.editHistory.forEach { rev ->
                put(JSONObject().apply {
                    put("previousText", rev.previousText)
                    put("editedAtUtc", rev.editedAtUtc)
                    put("editedAtIst", rev.editedAtIst)
                })
            }
        })
        put("comments", JSONArray().apply {
            m.comments.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("authorName", c.authorName)
                    put("text", c.text)
                    put("timestampLabel", c.timestampLabel)
                })
            }
        })
        put("reactions", JSONArray().apply {
            m.reactions.forEach { r ->
                put(JSONObject().apply {
                    put("emoji", r.emoji)
                    put("userIds", JSONArray(r.userIds))
                })
            }
        })
        m.codeSnippet?.let { s ->
            put("codeSnippet", JSONObject().apply {
                put("title", s.title)
                put("language", s.language)
                put("code", s.code)
                put("isPinned", s.isPinned)
            })
        }
        m.voiceNote?.let { v ->
            put("voiceNote", JSONObject().apply {
                put("durationSeconds", v.durationSeconds)
                put("waveformBars", JSONArray(v.waveformBars.map { it.toDouble() }))
                v.audioFilePath?.let { put("audioFilePath", it) }
                put("transcriptHint", v.transcriptHint)
            })
        }
        m.taskCard?.let { t ->
            put("taskCard", JSONObject().apply {
                put("ticketId", t.ticketId)
                put("title", t.title)
                put("description", t.description)
                put("type", t.type.name)
                put("priority", t.priority.name)
                put("status", t.status.name)
                put("assigneeId", t.assigneeId)
                put("channelId", t.channelId)
            })
        }
        m.dealProposal?.let { d ->
            put("dealProposal", JSONObject().apply {
                put("dealId", d.dealId)
                put("title", d.title)
                put("executiveSummary", d.executiveSummary)
                put("funnyTagline", d.funnyTagline)
                put("estimatedBudgetUsd", d.estimatedBudgetUsd)
                put("timelineWeeks", d.timelineWeeks)
                put("milestones", JSONArray(d.milestones))
                put("clientName", d.clientName)
                put("status", d.status.name)
                put("channelId", d.channelId)
            })
        }
        m.poll?.let { p ->
            put("poll", JSONObject().apply {
                put("question", p.question)
                put("allowMultiple", p.allowMultiple)
                put("options", JSONArray().apply {
                    p.options.forEach { o ->
                        put(JSONObject().apply {
                            put("id", o.id)
                            put("text", o.text)
                            put("voterIds", JSONArray(o.voterIds))
                        })
                    }
                })
            })
        }
        m.linkPreview?.let { l ->
            put("linkPreview", JSONObject().apply {
                put("url", l.url)
                put("title", l.title)
                put("domain", l.domain)
                put("description", l.description)
            })
        }
        m.videoReel?.let { r ->
            put("videoReel", JSONObject().apply {
                put("reelId", r.reelId)
                put("title", r.title)
                put("funnyDirectorNote", r.funnyDirectorNote)
                r.mp4FilePath?.let { put("mp4FilePath", it) }
                put("durationSeconds", r.durationSeconds.toDouble())
                put("scenes", JSONArray().apply {
                    r.scenes.forEach { sc ->
                        put(JSONObject().apply {
                            put("imagePath", sc.imagePath)
                            put("caption", sc.caption)
                            put("motionType", sc.motionType)
                        })
                    }
                })
            })
        }
        put("attachments", JSONArray().apply {
            m.attachments.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("extension", a.extension)
                    put("sizeBytes", a.sizeBytes)
                    put("category", a.category.name)
                    put("mimeType", a.mimeType)
                    a.uriString?.let { put("uriString", it) }
                    a.previewText?.let { put("previewText", it) }
                    put("caption", a.caption)
                    put("senderName", a.senderName)
                    put("chatTitle", a.chatTitle)
                })
            }
        })
    }

    private fun parseMembers(arr: JSONArray?): List<TeamMember> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            TeamMember(
                id = o.getString("id"),
                name = o.getString("name"),
                handle = o.optString("handle", "@member"),
                role = MemberRole.entries.firstOrNull { it.name == o.optString("role") } ?: MemberRole.FRONTEND_DEV,
                status = LiveDevStatus.entries.firstOrNull { it.name == o.optString("status") } ?: LiveDevStatus.ONLINE,
                initials = o.optString("initials", "MB"),
                accentHex = o.optLong("accentHex", 0xFF10F0A8),
                isOnline = o.optBoolean("isOnline", true),
                lastSeen = o.optString("lastSeen", "Active"),
                bio = o.optString("bio", ""),
                company = o.optString("company", ""),
                photoUrl = if (o.has("photoUrl")) o.optString("photoUrl") else null
            )
        }
    }

    private fun parseThreads(arr: JSONArray?): List<ChatThread> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val mIdsArr = o.optJSONArray("memberIds")
            val mIds = if (mIdsArr == null) emptyList() else (0 until mIdsArr.length()).map { mIdsArr.getString(it) }
            ChatThread(
                id = o.getString("id"),
                title = o.getString("title"),
                subtitle = o.optString("subtitle", ""),
                type = ChatType.entries.firstOrNull { it.name == o.optString("type") } ?: ChatType.GROUP,
                channelTag = o.optString("channelTag", ""),
                memberIds = mIds,
                pinned = o.optBoolean("pinned", false),
                archived = o.optBoolean("archived", false),
                muted = o.optBoolean("muted", false),
                unreadCount = o.optInt("unreadCount", 0),
                wallpaper = ChatWallpaper.entries.firstOrNull { it.name == o.optString("wallpaper") } ?: ChatWallpaper.DEFAULT,
                draftText = o.optString("draftText", ""),
                accentHex = o.optLong("accentHex", 0xFF10F0A8),
                disappearingMode = DisappearingMode.entries.firstOrNull { it.name == o.optString("disappearingMode") } ?: DisappearingMode.OFF,
                isLocked = o.optBoolean("isLocked", false),
                isSecretChat = o.optBoolean("isSecretChat", false),
                secretSelfDestructSec = o.optInt("secretSelfDestructSec", 0)
            )
        }
    }

    private fun parseStories(arr: JSONArray?): List<TechStory> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val vArr = o.optJSONArray("viewers")
            val viewers = if (vArr == null) emptyList() else (0 until vArr.length()).map { vArr.getString(it) }
            TechStory(
                id = o.getString("id"),
                authorId = o.optString("authorId", DharmStarterData.CURRENT_USER_ID),
                title = o.getString("title"),
                body = o.getString("body"),
                changelogTag = o.optString("changelogTag", "UPDATE"),
                timestampLabel = o.optString("timestampLabel", "Now"),
                accentHex = o.optLong("accentHex", 0xFF10F0A8),
                viewers = viewers,
                isViewed = o.optBoolean("isViewed", false),
                hasBannerArtwork = o.optBoolean("hasBannerArtwork", false),
                likedByMe = o.optBoolean("likedByMe", false),
                likeCount = o.optInt("likeCount", 0),
                mediaUriString = if (o.has("mediaUriString")) o.optString("mediaUriString") else null
            )
        }
    }

    private fun parseMessages(arr: JSONArray?): List<ChatMessage> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val rArr = o.optJSONArray("reactions")
            val reactions = if (rArr == null) emptyList() else (0 until rArr.length()).mapNotNull { idx ->
                val ro = rArr.optJSONObject(idx) ?: return@mapNotNull null
                val uArr = ro.optJSONArray("userIds")
                val users = if (uArr == null) emptyList() else (0 until uArr.length()).map { uArr.getString(it) }
                MessageReaction(ro.getString("emoji"), users)
            }
            val snippet = o.optJSONObject("codeSnippet")?.let { s ->
                CodeSnippetPayload(
                    title = s.optString("title", "snippet"),
                    language = s.optString("language", "Kotlin"),
                    code = s.optString("code", ""),
                    isPinned = s.optBoolean("isPinned", false)
                )
            }
            val voice = o.optJSONObject("voiceNote")?.let { v ->
                val bArr = v.optJSONArray("waveformBars")
                val bars = if (bArr == null) listOf(0.5f) else (0 until bArr.length()).map { bArr.getDouble(it).toFloat() }
                VoiceNotePayload(
                    durationSeconds = v.optInt("durationSeconds", 1),
                    waveformBars = bars,
                    audioFilePath = if (v.has("audioFilePath")) v.optString("audioFilePath") else null,
                    transcriptHint = v.optString("transcriptHint", "")
                )
            }
            val task = o.optJSONObject("taskCard")?.let { t ->
                TaskCardPayload(
                    ticketId = t.getString("ticketId"),
                    title = t.getString("title"),
                    description = t.optString("description", ""),
                    type = TaskType.entries.firstOrNull { it.name == t.optString("type") } ?: TaskType.TASK,
                    priority = TaskPriority.entries.firstOrNull { it.name == t.optString("priority") } ?: TaskPriority.MEDIUM,
                    status = TaskStatus.entries.firstOrNull { it.name == t.optString("status") } ?: TaskStatus.TODO,
                    assigneeId = t.optString("assigneeId", DharmStarterData.CURRENT_USER_ID),
                    channelId = t.optString("channelId", "")
                )
            }
            val deal = o.optJSONObject("dealProposal")?.let { d ->
                val mArr = d.optJSONArray("milestones")
                val ms = if (mArr == null) emptyList() else (0 until mArr.length()).map { mArr.getString(it) }
                DealProposalPayload(
                    dealId = d.getString("dealId"),
                    title = d.getString("title"),
                    executiveSummary = d.optString("executiveSummary", ""),
                    funnyTagline = d.optString("funnyTagline", ""),
                    estimatedBudgetUsd = d.optInt("estimatedBudgetUsd", 5000),
                    timelineWeeks = d.optInt("timelineWeeks", 4),
                    milestones = ms,
                    clientName = d.optString("clientName", "Partner"),
                    status = DealStatus.entries.firstOrNull { it.name == d.optString("status") } ?: DealStatus.PROPOSAL_SENT,
                    channelId = d.optString("channelId", "")
                )
            }
            val poll = o.optJSONObject("poll")?.let { p ->
                val oArr = p.optJSONArray("options")
                val opts = if (oArr == null) emptyList() else (0 until oArr.length()).mapNotNull { idx ->
                    val oo = oArr.optJSONObject(idx) ?: return@mapNotNull null
                    val vArr = oo.optJSONArray("voterIds")
                    val voters = if (vArr == null) emptyList() else (0 until vArr.length()).map { vArr.getString(it) }
                    PollOption(oo.getString("id"), oo.getString("text"), voters)
                }
                PollPayload(p.getString("question"), opts, p.optBoolean("allowMultiple", false))
            }
            val link = o.optJSONObject("linkPreview")?.let { l ->
                LinkPreviewPayload(l.getString("url"), l.getString("title"), l.getString("domain"), l.optString("description", ""))
            }
            val reel = o.optJSONObject("videoReel")?.let { r ->
                val sArr = r.optJSONArray("scenes")
                val scenes = if (sArr == null) emptyList() else (0 until sArr.length()).mapNotNull { idx ->
                    val so = sArr.optJSONObject(idx) ?: return@mapNotNull null
                    VideoReelScenePayload(
                        imagePath = so.getString("imagePath"),
                        caption = so.optString("caption", ""),
                        motionType = so.optString("motionType", "ZOOM_IN")
                    )
                }
                VideoReelPayload(
                    reelId = r.getString("reelId"),
                    title = r.optString("title", "Sangam AI Reel"),
                    funnyDirectorNote = r.optString("funnyDirectorNote", ""),
                    scenes = scenes,
                    mp4FilePath = if (r.has("mp4FilePath")) r.optString("mp4FilePath") else null,
                    durationSeconds = r.optDouble("durationSeconds", 7.5).toFloat()
                )
            }
            val attArr = o.optJSONArray("attachments")
            val attachments = if (attArr == null) emptyList() else (0 until attArr.length()).mapNotNull { idx ->
                val ao = attArr.optJSONObject(idx) ?: return@mapNotNull null
                AttachmentItem(
                    id = ao.getString("id"),
                    name = ao.getString("name"),
                    extension = ao.optString("extension", "file"),
                    sizeBytes = ao.optLong("sizeBytes", 0L),
                    category = FileCategory.entries.firstOrNull { it.name == ao.optString("category") } ?: FileCategory.DOCUMENT,
                    mimeType = ao.optString("mimeType", "application/octet-stream"),
                    uriString = if (ao.has("uriString")) ao.optString("uriString") else null,
                    previewText = if (ao.has("previewText")) ao.optString("previewText") else null,
                    caption = ao.optString("caption", ""),
                    senderName = ao.optString("senderName", "You"),
                    chatTitle = ao.optString("chatTitle", "")
                )
            }

            val cArr = o.optJSONArray("comments")
            val comments = if (cArr == null) emptyList() else (0 until cArr.length()).mapNotNull { idx ->
                val co = cArr.optJSONObject(idx) ?: return@mapNotNull null
                PostComment(
                    id = co.optString("id", "c_$idx"),
                    authorName = co.optString("authorName", "Member"),
                    text = co.optString("text", ""),
                    timestampLabel = co.optString("timestampLabel", "")
                )
            }

            val revArr = o.optJSONArray("editHistory")
            val revisions = if (revArr == null) emptyList() else (0 until revArr.length()).mapNotNull { idx ->
                val ro = revArr.optJSONObject(idx) ?: return@mapNotNull null
                MessageEditRevision(
                    previousText = ro.optString("previousText", ""),
                    editedAtUtc = ro.optString("editedAtUtc", ""),
                    editedAtIst = ro.optString("editedAtIst", "")
                )
            }

            ChatMessage(
                id = o.getString("id"),
                chatId = o.getString("chatId"),
                senderId = o.getString("senderId"),
                timestampLabel = o.optString("timestampLabel", ""),
                timestampMillis = o.optLong("timestampMillis", 0L),
                kind = MessageKind.entries.firstOrNull { it.name == o.optString("kind") } ?: MessageKind.TEXT,
                text = o.optString("text", ""),
                replyToMessageId = if (o.has("replyToMessageId")) o.optString("replyToMessageId") else null,
                reactions = reactions,
                isEdited = o.optBoolean("isEdited", false),
                deletedForEveryone = o.optBoolean("deletedForEveryone", false),
                deletedForMe = o.optBoolean("deletedForMe", false),
                isStarred = o.optBoolean("isStarred", false),
                isPinned = o.optBoolean("isPinned", false),
                deliveryStatus = MessageDeliveryStatus.entries.firstOrNull { it.name == o.optString("deliveryStatus") } ?: MessageDeliveryStatus.SEEN,
                attachments = attachments,
                codeSnippet = snippet,
                voiceNote = voice,
                taskCard = task,
                dealProposal = deal,
                poll = poll,
                linkPreview = link,
                videoReel = reel,
                forwardedFromName = if (o.has("forwardedFromName")) o.optString("forwardedFromName") else null,
                aiModelTag = if (o.has("aiModelTag")) o.optString("aiModelTag") else null,
                isViewOnce = o.optBoolean("isViewOnce", false),
                viewOnceOpened = o.optBoolean("viewOnceOpened", false),
                isBookmarked = o.optBoolean("isBookmarked", false),
                comments = comments,
                channel = if (o.has("channel")) ChannelType.entries.firstOrNull { it.name == o.optString("channel") } else null,
                editHistory = revisions,
                isSilent = o.optBoolean("isSilent", false),
                isQueuedOffline = o.optBoolean("isQueuedOffline", false),
                isFailed = o.optBoolean("isFailed", false),
                errorCode = if (o.has("errorCode")) o.optString("errorCode") else null,
                errorMessage = if (o.has("errorMessage")) o.optString("errorMessage") else null,
                retryCount = o.optInt("retryCount", 0),
                threadTopicId = if (o.has("threadTopicId")) o.optInt("threadTopicId") else null,
                templateId = if (o.has("templateId")) o.optString("templateId") else null
            )
        }
    }

    private fun encodeCustomers(customers: List<UnifiedCustomer>): JSONArray = JSONArray().apply {
        customers.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id)
                c.primaryPhotoUrl?.let { put("primaryPhotoUrl", it) }
                put("displayName", c.displayName)
                put("companyName", c.companyName)
                put("tags", JSONArray(c.tags))
                put("assignedStaff", c.assignedStaff)
                put("lastInboundAtMillis", c.lastInboundAtMillis)
                put("createdAt", c.createdAt)
                put("updatedAt", c.updatedAt)
                c.linkedChatId?.let { put("linkedChatId", it) }
                put("optIn", JSONObject().apply {
                    put("whatsapp", c.optIn.whatsapp)
                    put("timestampLabel", c.optIn.timestampLabel)
                    put("source", c.optIn.source)
                })
                put("phones", JSONArray().apply {
                    c.phones.forEach { p ->
                        put(JSONObject().apply {
                            put("raw", p.raw)
                            put("e164", p.e164)
                            put("countryCode", p.countryCode)
                            put("isPrimary", p.isPrimary)
                            put("whatsappVerified", p.whatsappVerified)
                        })
                    }
                })
                c.instagram?.let { ig ->
                    put("instagram", JSONObject().apply {
                        put("handle", ig.handle)
                        put("scopedUserId", ig.scopedUserId)
                        put("accountType", ig.accountType.name)
                        put("isVerified", ig.isVerified)
                        ig.avatarUrl?.let { put("avatarUrl", it) }
                        put("followerCount", ig.followerCount)
                        put("bioSnippet", ig.bioSnippet)
                        put("hasActiveStory", ig.hasActiveStory)
                        put("bucket", ig.bucket.name)
                        put("unreadCount", ig.unreadCount)
                    })
                }
                c.telegram?.let { tg ->
                    put("telegram", JSONObject().apply {
                        put("handle", tg.handle)
                        put("chatId", tg.chatId)
                        put("entityType", tg.entityType.name)
                        put("maskedPhone", tg.maskedPhone)
                        tg.avatarUrl?.let { put("avatarUrl", it) }
                        put("activeTopicId", tg.activeTopicId)
                        put("forumTopics", JSONArray().apply {
                            tg.forumTopics.forEach { ft ->
                                put(JSONObject().apply {
                                    put("threadTopicId", ft.threadTopicId)
                                    put("title", ft.title)
                                    put("emoji", ft.emoji)
                                })
                            }
                        })
                    })
                }
            })
        }
    }

    private fun parseCustomers(arr: JSONArray?): List<UnifiedCustomer> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val pArr = o.optJSONArray("phones")
            val phones = if (pArr == null) emptyList() else (0 until pArr.length()).mapNotNull { idx ->
                val po = pArr.optJSONObject(idx) ?: return@mapNotNull null
                PhoneEntry(
                    raw = po.optString("raw", ""),
                    e164 = po.optString("e164", ""),
                    countryCode = po.optString("countryCode", "+91"),
                    isPrimary = po.optBoolean("isPrimary", true),
                    whatsappVerified = po.optBoolean("whatsappVerified", false)
                )
            }
            val tArr = o.optJSONArray("tags")
            val tags = if (tArr == null) emptyList() else (0 until tArr.length()).map { tArr.getString(it) }
            val optObj = o.optJSONObject("optIn")
            val optIn = OptInConsent(
                whatsapp = optObj?.optBoolean("whatsapp", true) ?: true,
                timestampLabel = optObj?.optString("timestampLabel", "") ?: "",
                source = optObj?.optString("source", "Chat") ?: "Chat"
            )
            val ig = o.optJSONObject("instagram")?.let { io ->
                InstagramProfile(
                    handle = io.optString("handle", ""),
                    scopedUserId = io.optString("scopedUserId", ""),
                    accountType = InstagramAccountType.entries.firstOrNull { it.name == io.optString("accountType") } ?: InstagramAccountType.BUSINESS,
                    isVerified = io.optBoolean("isVerified", false),
                    avatarUrl = if (io.has("avatarUrl")) io.optString("avatarUrl") else null,
                    followerCount = io.optInt("followerCount", 0),
                    bioSnippet = io.optString("bioSnippet", ""),
                    hasActiveStory = io.optBoolean("hasActiveStory", false),
                    bucket = InstagramBucket.entries.firstOrNull { it.name == io.optString("bucket") } ?: InstagramBucket.PRIMARY,
                    unreadCount = io.optInt("unreadCount", 0)
                )
            }
            val tg = o.optJSONObject("telegram")?.let { to ->
                val ftArr = to.optJSONArray("forumTopics")
                val topics = if (ftArr == null) emptyList() else (0 until ftArr.length()).mapNotNull { idx ->
                    val fto = ftArr.optJSONObject(idx) ?: return@mapNotNull null
                    ForumTopic(
                        threadTopicId = fto.optInt("threadTopicId", 1),
                        title = fto.optString("title", "General"),
                        emoji = fto.optString("emoji", "💬")
                    )
                }
                TelegramProfile(
                    handle = to.optString("handle", ""),
                    chatId = to.optLong("chatId", 0L),
                    entityType = TelegramEntityType.entries.firstOrNull { it.name == to.optString("entityType") } ?: TelegramEntityType.USER,
                    maskedPhone = to.optString("maskedPhone", "Hidden"),
                    avatarUrl = if (to.has("avatarUrl")) to.optString("avatarUrl") else null,
                    forumTopics = topics,
                    activeTopicId = to.optInt("activeTopicId", 1)
                )
            }
            UnifiedCustomer(
                id = o.getString("id"),
                primaryPhotoUrl = if (o.has("primaryPhotoUrl")) o.optString("primaryPhotoUrl") else null,
                displayName = o.getString("displayName"),
                companyName = o.optString("companyName", ""),
                phones = phones,
                instagram = ig,
                telegram = tg,
                tags = tags,
                assignedStaff = o.optString("assignedStaff", "You"),
                optIn = optIn,
                lastInboundAtMillis = o.optLong("lastInboundAtMillis", System.currentTimeMillis()),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                linkedChatId = if (o.has("linkedChatId")) o.optString("linkedChatId") else null
            )
        }
    }

    private fun encodeCallRecords(records: List<CallRecord>): JSONArray = JSONArray().apply {
        records.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id)
                put("customerId", c.customerId)
                put("chatId", c.chatId)
                put("channel", c.channel.name)
                put("direction", c.direction.name)
                put("type", c.type.name)
                put("peerName", c.peerName)
                c.peerPhotoUrl?.let { put("peerPhotoUrl", it) }
                put("peerPhoneOrHandle", c.peerPhoneOrHandle)
                put("status", c.status.name)
                put("durationSec", c.durationSec)
                put("networkQuality", c.networkQuality.name)
                put("endReason", c.endReason)
                put("startedAtUtc", c.startedAtUtc)
                put("startedAtIst", c.startedAtIst)
                put("sdpOfferRef", c.sdpOfferRef)
                put("iceRestartCount", c.iceRestartCount)
            })
        }
    }

    private fun parseCallRecords(arr: JSONArray?): List<CallRecord> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            CallRecord(
                id = o.getString("id"),
                customerId = o.optString("customerId", ""),
                chatId = o.optString("chatId", ""),
                channel = CallChannel.entries.firstOrNull { it.name == o.optString("channel") } ?: CallChannel.WHATSAPP_VOIP,
                direction = CallDirection.entries.firstOrNull { it.name == o.optString("direction") } ?: CallDirection.OUTGOING,
                type = CallType.entries.firstOrNull { it.name == o.optString("type") } ?: CallType.AUDIO,
                peerName = o.optString("peerName", "Call"),
                peerPhotoUrl = if (o.has("peerPhotoUrl")) o.optString("peerPhotoUrl") else null,
                peerPhoneOrHandle = o.optString("peerPhoneOrHandle", ""),
                status = CallStatus.entries.firstOrNull { it.name == o.optString("status") } ?: CallStatus.ENDED,
                durationSec = o.optInt("durationSec", 0),
                networkQuality = NetworkQuality.entries.firstOrNull { it.name == o.optString("networkQuality") } ?: NetworkQuality.EXCELLENT,
                endReason = o.optString("endReason", "Completed"),
                startedAtUtc = o.optString("startedAtUtc", ""),
                startedAtIst = o.optString("startedAtIst", ""),
                sdpOfferRef = o.optString("sdpOfferRef", ""),
                iceRestartCount = o.optInt("iceRestartCount", 0)
            )
        }
    }

    private fun encodeAuditLogs(logs: List<AuditLogEntry>): JSONArray = JSONArray().apply {
        logs.takeLast(500).forEach { a ->
            put(JSONObject().apply {
                put("id", a.id)
                put("utcTimestamp", a.utcTimestamp)
                put("istTimestamp", a.istTimestamp)
                put("actorName", a.actorName)
                put("channel", a.channel)
                put("entityId", a.entityId)
                put("actionType", a.actionType)
                put("oldValue", a.oldValue)
                put("newValue", a.newValue)
                put("status", a.status)
            })
        }
    }

    private fun parseAuditLogs(arr: JSONArray?): List<AuditLogEntry> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            AuditLogEntry(
                id = o.getString("id"),
                utcTimestamp = o.optString("utcTimestamp", ""),
                istTimestamp = o.optString("istTimestamp", ""),
                actorName = o.optString("actorName", "You"),
                channel = o.optString("channel", "CRM"),
                entityId = o.optString("entityId", ""),
                actionType = o.optString("actionType", ""),
                oldValue = o.optString("oldValue", ""),
                newValue = o.optString("newValue", ""),
                status = o.optString("status", "SUCCESS")
            )
        }
    }

    private fun encodeOfflineQueue(items: List<OfflineQueueItem>): JSONArray = JSONArray().apply {
        items.forEach { q ->
            put(JSONObject().apply {
                put("id", q.id)
                put("messageId", q.messageId)
                put("customerId", q.customerId)
                put("chatId", q.chatId)
                put("channel", q.channel.name)
                put("previewText", q.previewText)
                put("mediaCount", q.mediaCount)
                put("retryCount", q.retryCount)
                put("nextBackoffSec", q.nextBackoffSec)
                put("createdAtIst", q.createdAtIst)
                q.lastError?.let { put("lastError", it) }
            })
        }
    }

    private fun parseOfflineQueue(arr: JSONArray?): List<OfflineQueueItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            OfflineQueueItem(
                id = o.getString("id"),
                messageId = o.optString("messageId", ""),
                customerId = o.optString("customerId", ""),
                chatId = o.optString("chatId", ""),
                channel = ChannelType.entries.firstOrNull { it.name == o.optString("channel") } ?: ChannelType.WHATSAPP,
                previewText = o.optString("previewText", ""),
                mediaCount = o.optInt("mediaCount", 0),
                retryCount = o.optInt("retryCount", 0),
                nextBackoffSec = o.optInt("nextBackoffSec", 2),
                createdAtIst = o.optString("createdAtIst", ""),
                lastError = if (o.has("lastError")) o.optString("lastError") else null
            )
        }
    }

    private fun encodeCommentToDmRules(rules: List<CommentToDmRule>): JSONArray = JSONArray().apply {
        rules.forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("keyword", r.keyword)
                put("replyTemplate", r.replyTemplate)
                put("enabled", r.enabled)
                put("cooldownMinutes", r.cooldownMinutes)
                put("maxPerHour", r.maxPerHour)
                put("triggeredThisHour", r.triggeredThisHour)
            })
        }
    }

    private fun parseCommentToDmRules(arr: JSONArray?): List<CommentToDmRule> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            CommentToDmRule(
                id = o.getString("id"),
                keyword = o.optString("keyword", ""),
                replyTemplate = o.optString("replyTemplate", ""),
                enabled = o.optBoolean("enabled", false),
                cooldownMinutes = o.optInt("cooldownMinutes", 15),
                maxPerHour = o.optInt("maxPerHour", 20),
                triggeredThisHour = o.optInt("triggeredThisHour", 0)
            )
        }
    }

    private fun encodeTelegramWebhook(w: TelegramWebhookConfig): JSONObject = JSONObject().apply {
        put("botHandle", w.botHandle)
        put("maskedBotToken", w.maskedBotToken)
        put("maskedWebhookSecret", w.maskedWebhookSecret)
        put("isHealthy", w.isHealthy)
        put("lastPingLabel", w.lastPingLabel)
        put("pendingWebhookRetries", w.pendingWebhookRetries)
    }

    private fun parseTelegramWebhook(o: JSONObject?): TelegramWebhookConfig {
        if (o == null) return TelegramWebhookConfig()
        return TelegramWebhookConfig(
            botHandle = o.optString("botHandle", "@dharm_crm_bot"),
            maskedBotToken = o.optString("maskedBotToken", "****...7f9a"),
            maskedWebhookSecret = o.optString("maskedWebhookSecret", "****...3c1e"),
            isHealthy = o.optBoolean("isHealthy", true),
            lastPingLabel = o.optString("lastPingLabel", "Healthy • 42ms"),
            pendingWebhookRetries = o.optInt("pendingWebhookRetries", 0)
        )
    }

    private fun encodeAccounts(accounts: List<AccountProfile>): JSONArray = JSONArray().apply {
        accounts.forEach { a ->
            put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("handle", a.handle)
                put("roleBadge", a.roleBadge)
                put("bio", a.bio)
                put("accentHex", a.accentHex)
                a.photoUrl?.let { put("photoUrl", it) }
            })
        }
    }

    private fun parseAccounts(arr: JSONArray?): List<AccountProfile> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            AccountProfile(
                id = o.getString("id"),
                name = o.optString("name", "User"),
                handle = o.optString("handle", "@dharm"),
                roleBadge = o.optString("roleBadge", "Owner"),
                bio = o.optString("bio", ""),
                accentHex = o.optLong("accentHex", 0xFF00F5A0),
                photoUrl = if (o.has("photoUrl")) o.optString("photoUrl") else null
            )
        }
    }

    private fun encodeBots(bots: List<SkygramBotItem>): JSONArray = JSONArray().apply {
        bots.forEach { b ->
            put(JSONObject().apply {
                put("id", b.id)
                put("handle", b.handle)
                put("displayName", b.displayName)
                put("description", b.description)
                put("commands", JSONArray(b.commands))
                put("tokenMasked", b.tokenMasked)
                put("isActive", b.isActive)
            })
        }
    }

    private fun parseBots(arr: JSONArray?): List<SkygramBotItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val cArr = o.optJSONArray("commands")
            val cmds = if (cArr == null) listOf("/start") else (0 until cArr.length()).map { cArr.getString(it) }
            SkygramBotItem(
                id = o.getString("id"),
                handle = o.optString("handle", "@bot"),
                displayName = o.optString("displayName", "Bot"),
                description = o.optString("description", ""),
                commands = cmds,
                tokenMasked = o.optString("tokenMasked", "000000:AAK..."),
                isActive = o.optBoolean("isActive", true)
            )
        }
    }

    private fun encodeHighlights(items: List<SnapgramHighlight>): JSONArray = JSONArray().apply {
        items.forEach { h ->
            put(JSONObject().apply {
                put("id", h.id)
                put("title", h.title)
                put("emoji", h.emoji)
                put("coverAccentHex", h.coverAccentHex)
                put("storyCount", h.storyCount)
            })
        }
    }

    private fun parseHighlights(arr: JSONArray?): List<SnapgramHighlight> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            SnapgramHighlight(
                id = o.getString("id"),
                title = o.optString("title", "Highlight"),
                emoji = o.optString("emoji", "✨"),
                coverAccentHex = o.optLong("coverAccentHex", 0xFFE1306C),
                storyCount = o.optInt("storyCount", 1)
            )
        }
    }

    private fun encodeMiniNotes(notes: List<MiniAppNoteItem>): JSONArray = JSONArray().apply {
        notes.forEach { n ->
            put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("body", n.body)
                put("updatedAtIst", n.updatedAtIst)
            })
        }
    }

    private fun parseMiniNotes(arr: JSONArray?): List<MiniAppNoteItem> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            MiniAppNoteItem(
                id = o.getString("id"),
                title = o.optString("title", "Note"),
                body = o.optString("body", ""),
                updatedAtIst = o.optString("updatedAtIst", "")
            )
        }
    }

    private fun encodeLinkedSessions(items: List<LinkedDeviceSession>): JSONArray = JSONArray().apply {
        items.forEach { s ->
            put(JSONObject().apply {
                put("id", s.id)
                put("deviceName", s.deviceName)
                put("platform", s.platform)
                put("locationLabel", s.locationLabel)
                put("lastActiveLabel", s.lastActiveLabel)
                put("isCurrentDevice", s.isCurrentDevice)
            })
        }
    }

    private fun parseLinkedSessions(arr: JSONArray?): List<LinkedDeviceSession> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            LinkedDeviceSession(
                id = o.optString("id", "sess_$i"),
                deviceName = o.optString("deviceName", "Device"),
                platform = o.optString("platform", "Android"),
                locationLabel = o.optString("locationLabel", "Local"),
                lastActiveLabel = o.optString("lastActiveLabel", "Active"),
                isCurrentDevice = o.optBoolean("isCurrentDevice", false)
            )
        }
    }
}
