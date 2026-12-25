package com.example.data

import com.example.model.*
import com.example.utils.PhoneAndValidationUtils

object CrmStarterData {

    val initialTemplates: List<WhatsAppTemplate> = listOf(
        WhatsAppTemplate(
            id = "tpl_order_confirm",
            name = "order_confirmation_gst",
            category = "UTILITY",
            bodyPattern = "Namaste {{1}}, your order #{{2}} is confirmed and ready for dispatch.",
            variableCount = 2
        ),
        WhatsAppTemplate(
            id = "tpl_payment_reminder",
            name = "invoice_payment_link",
            category = "UTILITY",
            bodyPattern = "Hello {{1}}, invoice {{2}} is ready. Reply PAID once settled.",
            variableCount = 2
        ),
        WhatsAppTemplate(
            id = "tpl_festive_promo",
            name = "vip_launch_offer",
            category = "MARKETING",
            bodyPattern = "Hi {{1}}, exclusive early access to {{2}} is live for you today!",
            variableCount = 2
        )
    )

    val initialCustomers: List<UnifiedCustomer> = listOf(
        UnifiedCustomer(
            id = "cust_aarav",
            displayName = "Aarav Mehta",
            companyName = "Mehta Tech Studio",
            phones = listOf(
                PhoneEntry(
                    raw = "9876543210",
                    e164 = "+919876543210",
                    countryCode = "+91",
                    isPrimary = true,
                    whatsappVerified = true
                )
            ),
            instagram = InstagramProfile(
                handle = "aarav.designs",
                scopedUserId = "ig_1784140091",
                accountType = InstagramAccountType.CREATOR,
                isVerified = true,
                followerCount = 24800,
                bioSnippet = "Product designer & motion reels creator",
                hasActiveStory = true,
                bucket = InstagramBucket.PRIMARY,
                unreadCount = 2
            ),
            telegram = TelegramProfile(
                handle = "@aarav_dev",
                chatId = 514889021L,
                entityType = TelegramEntityType.USER,
                maskedPhone = "+91 98*** **210",
                forumTopics = listOf(
                    ForumTopic(1, "General", "💬"),
                    ForumTopic(14, "Design Assets", "🎨"),
                    ForumTopic(29, "Invoices", "🧾")
                ),
                activeTopicId = 1
            ),
            tags = listOf("VIP", "Design", "Surat"),
            assignedStaff = "You",
            optIn = OptInConsent(
                whatsapp = true,
                timestampLabel = PhoneAndValidationUtils.istTimestampNow(System.currentTimeMillis() - 86_400_000L),
                source = "Website Inquiry"
            ),
            lastInboundAtMillis = System.currentTimeMillis() - 2 * 3_600_000L, // 22h left in 24h window
            linkedChatId = "ch_general"
        ),
        UnifiedCustomer(
            id = "cust_priya",
            displayName = "Priya Shah",
            companyName = "Kaya Textiles & Exports",
            phones = listOf(
                PhoneEntry(
                    raw = "+91 98250 11223",
                    e164 = "+919825011223",
                    countryCode = "+91",
                    isPrimary = true,
                    whatsappVerified = true
                )
            ),
            instagram = InstagramProfile(
                handle = "kayatextiles.in",
                scopedUserId = "ig_1784149922",
                accountType = InstagramAccountType.BUSINESS,
                isVerified = true,
                followerCount = 58400,
                bioSnippet = "Wholesale silk & festive apparel • Pan-India shipping",
                hasActiveStory = true,
                bucket = InstagramBucket.REQUESTS,
                unreadCount = 1
            ),
            telegram = TelegramProfile(
                handle = "@kaya_ops_group",
                chatId = -100192837465L,
                entityType = TelegramEntityType.SUPERGROUP,
                maskedPhone = "Hidden",
                forumTopics = listOf(
                    ForumTopic(1, "General", "💬"),
                    ForumTopic(101, "Dispatch Alerts", "📦"),
                    ForumTopic(108, "GST Billing", "🧾")
                ),
                activeTopicId = 101
            ),
            tags = listOf("Wholesale", "GST", "Ahmedabad"),
            assignedStaff = "You",
            optIn = OptInConsent(
                whatsapp = true,
                timestampLabel = PhoneAndValidationUtils.istTimestampNow(System.currentTimeMillis() - 172_800_000L),
                source = "ChatLine QR"
            ),
            // Expired 24h window (26 hours ago) to demonstrate real Template lock!
            lastInboundAtMillis = System.currentTimeMillis() - 26 * 3_600_000L,
            linkedChatId = "ch_client_deals"
        ),
        UnifiedCustomer(
            id = "cust_dev_community",
            displayName = "Sangam Engineering",
            companyName = "Sangam Core",
            phones = listOf(
                PhoneEntry(
                    raw = "9909912345",
                    e164 = "+919909912345",
                    countryCode = "+91",
                    isPrimary = true,
                    whatsappVerified = true
                )
            ),
            instagram = InstagramProfile(
                handle = "dharm.studio",
                scopedUserId = "ig_1784147733",
                accountType = InstagramAccountType.BUSINESS,
                isVerified = false,
                followerCount = 12300,
                bioSnippet = "AI Media, Messaging & CRM Tools",
                hasActiveStory = false,
                bucket = InstagramBucket.GENERAL,
                unreadCount = 0
            ),
            telegram = TelegramProfile(
                handle = "@dharm_crm_bot",
                chatId = -100998877661L,
                entityType = TelegramEntityType.BOT,
                maskedPhone = "Hidden",
                forumTopics = listOf(
                    ForumTopic(1, "General", "💬"),
                    ForumTopic(42, "Release Builds", "🚀"),
                    ForumTopic(77, "Bug Reports", "🐞")
                ),
                activeTopicId = 42
            ),
            tags = listOf("Engineering", "Bot"),
            assignedStaff = "You",
            optIn = OptInConsent(
                whatsapp = false,
                timestampLabel = "",
                source = "Not opted-in"
            ),
            lastInboundAtMillis = System.currentTimeMillis() - 30 * 60_000L,
            linkedChatId = "ch_dev_engineering"
        )
    )

    val initialCommentToDmRules: List<CommentToDmRule> = listOf(
        CommentToDmRule(
            id = "rule_price",
            keyword = "PRICE",
            replyTemplate = "Namaste! Thanks for commenting PRICE — here is our latest catalog & quote link.",
            enabled = true,
            cooldownMinutes = 15,
            maxPerHour = 25,
            triggeredThisHour = 3
        ),
        CommentToDmRule(
            id = "rule_demo",
            keyword = "LINK",
            replyTemplate = "Sending you the direct link in DM right now!",
            enabled = false,
            cooldownMinutes = 10,
            maxPerHour = 20,
            triggeredThisHour = 0
        )
    )

    val initialCallRecords: List<CallRecord> = listOf(
        CallRecord(
            id = "call_init_1",
            customerId = "cust_aarav",
            chatId = "ch_general",
            channel = CallChannel.WHATSAPP_VOIP,
            direction = CallDirection.INCOMING,
            type = CallType.VIDEO,
            peerName = "Aarav Mehta",
            peerPhoneOrHandle = "+91 98765 43210",
            status = CallStatus.ENDED,
            durationSec = 184,
            networkQuality = NetworkQuality.EXCELLENT,
            endReason = "Completed",
            startedAtUtc = PhoneAndValidationUtils.utcTimestampNow(System.currentTimeMillis() - 7_200_000L),
            startedAtIst = PhoneAndValidationUtils.istTimestampNow(System.currentTimeMillis() - 7_200_000L),
            sdpOfferRef = "sdp_offer_8a21f"
        ),
        CallRecord(
            id = "call_init_2",
            customerId = "cust_priya",
            chatId = "ch_client_deals",
            channel = CallChannel.TELEGRAM_VOIP,
            direction = CallDirection.INCOMING,
            type = CallType.AUDIO,
            peerName = "Priya Shah",
            peerPhoneOrHandle = "+91 98250 11223",
            status = CallStatus.MISSED,
            durationSec = 0,
            networkQuality = NetworkQuality.GOOD,
            endReason = "No answer",
            startedAtUtc = PhoneAndValidationUtils.utcTimestampNow(System.currentTimeMillis() - 18_000_000L),
            startedAtIst = PhoneAndValidationUtils.istTimestampNow(System.currentTimeMillis() - 18_000_000L),
            sdpOfferRef = "sdp_offer_4c90b"
        )
    )

    val initialAuditLogs: List<AuditLogEntry> = listOf(
        AuditLogEntry(
            id = "audit_init_1",
            utcTimestamp = PhoneAndValidationUtils.utcTimestampNow(),
            istTimestamp = PhoneAndValidationUtils.istTimestampNow(),
            actorName = "System",
            channel = "CRM",
            entityId = "cust_aarav",
            actionType = "CROSS_CHANNEL_LINK",
            oldValue = "Unlinked",
            newValue = "WA + IG + TG merged",
            status = "SUCCESS"
        )
    )

    val initialNotifications: List<AppNotificationItem> = listOf(
        AppNotificationItem(
            id = "notif_1",
            module = "Snapgram",
            title = "Aarav Mehta liked your reel",
            body = "\"This launch trailer lighting is clean 🔥\"",
            actorName = "Aarav Mehta",
            timestampIst = PhoneAndValidationUtils.istTimestampNow(System.currentTimeMillis() - 900_000L),
            isRead = false,
            targetChatId = "ch_general",
            accentHex = 0xFFE1306C
        ),
        AppNotificationItem(
            id = "notif_2",
            module = "ChatLine",
            title = "Priya Shah • ChatLine Business",
            body = "Sent GST invoice confirmation request for Order #4821",
            actorName = "Priya Shah",
            timestampIst = PhoneAndValidationUtils.istTimestampNow(System.currentTimeMillis() - 1_800_000L),
            isRead = false,
            targetChatId = "ch_client_deals",
            accentHex = 0xFF25D366
        ),
        AppNotificationItem(
            id = "notif_3",
            module = "Skygram",
            title = "@DharmAi_bot • Bot Update",
            body = "Webhook ping healthy (42ms) • Topic #14 active",
            actorName = "Sangam AI Bot",
            timestampIst = PhoneAndValidationUtils.istTimestampNow(System.currentTimeMillis() - 3_600_000L),
            isRead = true,
            targetChatId = "ch_dharm_ai",
            accentHex = 0xFF229ED9
        )
    )

    val initialAccounts: List<AccountProfile> = listOf(
        AccountProfile(
            id = "acc_personal",
            name = "You (Personal)",
            handle = "@dharm.user",
            roleBadge = "Personal",
            bio = "Building apps, photography & weekend chai.",
            accentHex = 0xFF00F5A0
        ),
        AccountProfile(
            id = "acc_creator",
            name = "Sangam Studio",
            handle = "@dharm.reels",
            roleBadge = "Creator",
            bio = "4K AI reels, UI teardowns & motion art.",
            accentHex = 0xFFE1306C
        ),
        AccountProfile(
            id = "acc_business",
            name = "Mehta & Co CRM",
            handle = "@mehta.exports",
            roleBadge = "Business",
            bio = "Official GST orders, ChatLine CRM & support desk.",
            accentHex = 0xFF38BDF8
        )
    )

    val initialBots: List<SkygramBotItem> = listOf(
        SkygramBotItem(
            id = "bot_ai",
            handle = "@dharm_ai_bot",
            displayName = "Sangam AI Assistant",
            description = "Gemini-powered assistant for code, writing, translation, and brainstorming.",
            commands = listOf("/start", "/ai", "/translate", "/quiz", "/caption"),
            tokenMasked = "819204:AAH...f92x"
        ),
        SkygramBotItem(
            id = "bot_todo",
            handle = "@sprint_todo_bot",
            displayName = "Sprint & Todo Bot",
            description = "Track daily tasks, bug tickets, and team reminders.",
            commands = listOf("/start", "/todo", "/done", "/summary"),
            tokenMasked = "745112:BBK...c41m"
        ),
        SkygramBotItem(
            id = "bot_weather",
            handle = "@skycast_weather_bot",
            displayName = "SkyCast Weather Bot",
            description = "Instant city forecasts and travel alerts.",
            commands = listOf("/start", "/weather Mumbai", "/weather Surat", "/forecast"),
            tokenMasked = "630981:CCQ...9a7p"
        )
    )

    val initialHighlights: List<SnapgramHighlight> = listOf(
        SnapgramHighlight("hl_1", "Launches", "🚀", 0xFF00F5A0, 6),
        SnapgramHighlight("hl_2", "AI Art", "✨", 0xFFE1306C, 12),
        SnapgramHighlight("hl_3", "Client Wins", "🤝", 0xFFFBBF24, 4),
        SnapgramHighlight("hl_4", "BTS Studio", "🎬", 0xFF38BDF8, 8)
    )

    val initialMiniNotes: List<MiniAppNoteItem> = listOf(
        MiniAppNoteItem(
            id = "note_1",
            title = "Q4 Product Launch Checklist",
            body = "1. Finalize 9:16 reel\n2. Enable ChatLine 24h order template\n3. Verify GST export CSV",
            updatedAtIst = PhoneAndValidationUtils.istTimestampNow()
        )
    )
}
