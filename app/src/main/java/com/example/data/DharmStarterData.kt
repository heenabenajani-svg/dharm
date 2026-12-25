package com.example.data

import com.example.model.*

object DharmStarterData {

    const val CURRENT_USER_ID = "me"
    const val DHARM_AI_ID = "dharm_ai"
    const val DHARM_AI_CHAT_ID = "ch_dharm_ai"

    val initialMembers: List<TeamMember> = listOf(
        TeamMember(
            id = CURRENT_USER_ID,
            name = "You",
            handle = "@you",
            role = MemberRole.EVERYDAY_USER,
            status = LiveDevStatus.ONLINE,
            initials = "YO",
            accentHex = 0xFF00F5A0,
            isOnline = true,
            lastSeen = "Active now",
            bio = "Sangam Member • Friends, Dev & Business",
            company = "Sangam"
        ),
        TeamMember(
            id = DHARM_AI_ID,
            name = "Sangam AI",
            handle = "@dharm",
            role = MemberRole.AI_ASSISTANT,
            status = LiveDevStatus.COFFEE_POWERED,
            initials = "AI",
            accentHex = 0xFF38BDF8,
            isOnline = true,
            lastSeen = "Always online • Gemini + Nano Banana",
            bio = "Funny Meta-style AI partner for everyday friends, developers & business owners. Creates chats, AI photos & video reels!",
            company = "Sangam Intelligence"
        )
    )

    val initialStories: List<TechStory> = listOf(
        TechStory(
            id = "st_welcome",
            authorId = DHARM_AI_ID,
            title = "Sangam AI Studio ✨",
            body = "Ask @dharm anything in any chat, generate 4K AI photos & meme remixes, or render multi-scene AI video reels with one tap — zero limits!",
            changelogTag = "AI PHOTO & VIDEO • LIVE",
            timestampLabel = "Now",
            accentHex = 0xFF38BDF8,
            viewers = listOf(CURRENT_USER_ID),
            isViewed = false,
            hasBannerArtwork = true
        )
    )

    val initialThreads: List<ChatThread> = listOf(
        ChatThread(
            id = DHARM_AI_CHAT_ID,
            title = "Sangam AI ✨",
            subtitle = "AI Companion • Chat, AI Photos, Photo Edit & Video Reels",
            type = ChatType.AI_ASSISTANT,
            channelTag = "@dharm",
            memberIds = listOf(CURRENT_USER_ID, DHARM_AI_ID),
            pinned = true,
            unreadCount = 0,
            accentHex = 0xFF38BDF8
        ),
        ChatThread(
            id = "ch_general",
            title = "Friends & Hangout 🎉",
            subtitle = "Everyday chat, memes, voice notes, AI photos & reels",
            type = ChatType.GROUP,
            channelTag = "#hangout",
            memberIds = listOf(CURRENT_USER_ID, DHARM_AI_ID),
            pinned = true,
            unreadCount = 0,
            accentHex = 0xFFC084FC
        ),
        ChatThread(
            id = "ch_client_deals",
            title = "#client-deals",
            subtitle = "Business Owners <-> Developers • Proposals, budgets & scope",
            type = ChatType.BUSINESS_DEAL,
            channelTag = "#client-deals",
            memberIds = listOf(CURRENT_USER_ID, DHARM_AI_ID),
            pinned = false,
            unreadCount = 0,
            accentHex = 0xFFFBBF24
        ),
        ChatThread(
            id = "ch_dev_engineering",
            title = "#dev-engineering",
            subtitle = "Code snippets, PRs, folders, bugs & builds",
            type = ChatType.TECH_CHANNEL,
            channelTag = "#dev-engineering",
            memberIds = listOf(CURRENT_USER_ID, DHARM_AI_ID),
            pinned = false,
            unreadCount = 0,
            accentHex = 0xFF00F5A0
        )
    )

    val initialMessages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "m_ai_welcome",
            chatId = DHARM_AI_CHAT_ID,
            senderId = DHARM_AI_ID,
            timestampLabel = "Now",
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.AI_RESPONSE,
            aiModelTag = "Sangam AI • Witty Pro",
            text = "Namaste & welcome to *Sangam*! ⚡\n\nBuilt with zero limits for *everyday friends*, *software developers*, and *business owners*.\n\nTry right now:\n• Tap *🎨 AI Photo* or type `/photo a funny cat DJing in neon lights`\n• Tap *🎬 AI Video* or type `/video a coffee cup conquering Monday morning`\n• Drop *any file or folder*, send voice notes, close `/deal` proposals, or tap *🎉* for instant party confetti!"
        ),
        ChatMessage(
            id = "m_gen_welcome",
            chatId = "ch_general",
            senderId = DHARM_AI_ID,
            timestampLabel = "Now",
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.SYSTEM,
            text = "Welcome to Friends & Hangout 🎉 — Add your real friends, family, or teammates using the + button, drop unlimited photos/files, or summon @dharm!"
        ),
        ChatMessage(
            id = "m_deals_welcome",
            chatId = "ch_client_deals",
            senderId = DHARM_AI_ID,
            timestampLabel = "Now",
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.SYSTEM,
            text = "Welcome to #client-deals — Use the ✨ AI Deal Builder or /deal to turn project ideas into client-ready proposals & milestones."
        ),
        ChatMessage(
            id = "m_dev_welcome",
            chatId = "ch_dev_engineering",
            senderId = DHARM_AI_ID,
            timestampLabel = "Now",
            timestampMillis = System.currentTimeMillis(),
            kind = MessageKind.SYSTEM,
            text = "Welcome to #dev-engineering — Share code snippets, drop project folders, log /bug or /task tickets, or tag @dharm for instant code reviews."
        )
    )
}
