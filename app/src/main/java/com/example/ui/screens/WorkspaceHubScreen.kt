package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.DharmAiPersona
import com.example.model.*
import com.example.ui.components.AttachmentCardItem
import com.example.ui.components.DealProposalCardWidget
import com.example.ui.components.DharmAiOrb
import com.example.ui.components.ProRoleMindsetAction
import com.example.ui.components.ProRoleMindsetStudioCard
import com.example.ui.components.SangamGradientHeroBanner
import com.example.ui.components.TaskCardWidget
import com.example.ui.components.VideoReelCardWidget
import com.example.ui.components.WelcomeCharacterBanner
import com.example.ui.components.WorldHubExplorerModal
import com.example.ui.components.WorldHubSummaryCard
import com.example.ui.theme.AnimationLevel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.shimmerGlowBorder
import com.example.ui.theme.workspaceBackdropTexture
import com.example.utils.FileInspector
import com.example.utils.LocalAppStrings
import com.example.viewmodel.WorkspaceUiState

@Composable
fun WorkspaceHubScreen(
    state: WorkspaceUiState,
    onOpenAiStudio: (Int) -> Unit,
    onOpenDealsBoard: () -> Unit,
    onOpenSprintBoard: () -> Unit,
    onOpenNewDealModal: () -> Unit,
    onOpenNewTaskModal: () -> Unit,
    onOpenNewRoom: () -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectAiPersona: (DharmAiPersona) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onCycleTaskStatus: (String) -> Unit,
    onCycleDealStatus: (String) -> Unit,
    onTriggerParty: () -> Unit,
    onOpenCrm: () -> Unit = {},
    onOpenSmartInbox: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenBotFather: () -> Unit = {},
    onOpenAccountSwitcher: () -> Unit = {},
    onOpenIndianDialer: () -> Unit = {},
    onEditMyPhoto: () -> Unit = {},
    onOpenSmartScanner: () -> Unit = {},
    onSaveAreaProfile: (UserAreaProfile) -> Unit = {},
    onCreateRoleRoom: (WorldRoleTemplate) -> Unit = {},
    onAddRoleStarterTasks: (WorldRoleTemplate) -> Unit = {},
    onAddRoleStarterDeal: (WorldRoleTemplate) -> Unit = {},
    onSendRoleTemplateToChat: (String, String) -> Unit = { _, _ -> },
    onTriggerFireblaze: (Boolean) -> Unit = {},
    onSendFireblazeToChat: (String) -> Unit = {},
    onOpenRoleMaps: () -> Unit = {},
    onOpenReelCreator: (Int) -> Unit = { _ -> },
    onUpdateSettings: ((WorkspaceSettings) -> WorkspaceSettings) -> Unit = {},
    onShowToast: (String, String) -> Unit = { _, _ -> },
    onOpenLiveAiCall: () -> Unit = {},
    onToggleDeepThinking: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    var showWorldHubModal by remember { mutableStateOf(false) }
    val totalPipelineUsd = remember(state.allDeals) { state.allDeals.sumOf { it.estimatedBudgetUsd } }
    val aiCreationsCount = remember(state.messages) {
        state.messages.count { !it.deletedForMe && !it.deletedForEveryone && (it.videoReel != null || (it.kind == MessageKind.AI_RESPONSE && it.attachments.isNotEmpty())) }
    }

    if (showWorldHubModal) {
        androidx.activity.compose.BackHandler { showWorldHubModal = false }
        WorldHubExplorerModal(
            profile = state.settings.userAreaProfile,
            onDismiss = { showWorldHubModal = false },
            onSaveProfile = onSaveAreaProfile,
            onCreateRoleRoom = onCreateRoleRoom,
            onAddStarterTasks = onAddRoleStarterTasks,
            onAddStarterDeal = onAddRoleStarterDeal,
            onSendTemplateToChat = onSendRoleTemplateToChat
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .workspaceBackdropTexture(palette, state.settings.textureStyle),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Bold Sangam Command Center Hero Banner
        item {
            SangamGradientHeroBanner(
                imageRes = R.drawable.img_sangam_hero_command_1798187452123,
                eyebrow = if (state.isNetworkOnline) "LIVE • MULTI-DEVICE" else "OFFLINE QUEUE",
                title = "${strings.tabHub} • ${state.settings.workspaceName}",
                subtitle = "Welcome back, ${state.currentUser.name} — real-time P2P calling, chats & AI studio.",
                contentDescription = "Sangam Command Center",
                accentColor = palette.primary,
                height = 144.dp,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            IconButton(onClick = onTriggerParty) {
                                Icon(Icons.Rounded.Celebration, "Party Burst", tint = Color(0xFFFFB74D))
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("hub_settings_button")) {
                                Icon(Icons.Rounded.Tune, "Settings", tint = Color.White)
                            }
                        }
                    }
                },
                footer = {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = palette.primary.copy(alpha = 0.26f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = "${state.threads.size} CHATS",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "$aiCreationsCount AI MEDIA",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            )
        }

        // Live KPI Metrics Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HubMetricCard("Chats", state.threads.size.toString(), Icons.Rounded.Forum, palette.primary, Modifier.weight(1f))
                HubMetricCard("AI Media", aiCreationsCount.toString(), Icons.Rounded.AutoAwesome, palette.secondary, Modifier.weight(1f))
                HubMetricCard("Pipeline", "$$totalPipelineUsd", Icons.Rounded.Handshake, palette.warning, Modifier.weight(1f))
            }
        }

        // Super-Powered AI & Live Voice Call Hero Card (Zero Commands Needed)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surfaceElevated,
                shadowElevation = if (palette.isDark) 0.dp else 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .shimmerGlowBorder(
                        cornerRadius = 24.dp,
                        strokeWidth = 1.4.dp,
                        enabled = state.settings.animationLevel != AnimationLevel.REDUCED
                    )
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    palette.primary.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                                    palette.secondary.copy(alpha = if (palette.isDark) 0.08f else 0.04f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            DharmAiOrb(size = 44.dp, isThinking = state.isAiGenerating)
                            Column {
                                Text(
                                    "Sangam Super AI • All Work",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    "Speak on Live Call or ask in plain words — zero commands",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        FilterChip(
                            selected = state.settings.aiDeepThinkingEnabled,
                            onClick = onToggleDeepThinking,
                            label = {
                                Text(
                                    if (state.settings.aiDeepThinkingEnabled) "Deep ON" else "Fast",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenLiveAiCall,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("hub_live_ai_call_btn")
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Call AI Live", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onOpenAiStudio(4) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("hub_super_work_ai_btn")
                        ) {
                            Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Work AI Studio", maxLines = 1, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Animated Welcome Character Banner
        item {
            val activeRole = remember(state.settings.userAreaProfile.primaryRoleId, state.settings.userAreaProfile.customRoleTitle) {
                UniversalCatalog.roleById(state.settings.userAreaProfile.primaryRoleId)
            }
            WelcomeCharacterBanner(
                userName = state.currentUser.name.substringBefore(" "),
                roleTitle = state.settings.userAreaProfile.customRoleTitle.ifBlank { activeRole.title },
                areaLabel = state.settings.userAreaProfile.shortArea,
                onCreateReel = { onOpenReelCreator(0) },
                onOpenMaps = onOpenRoleMaps,
                onOpenAi = { onOpenAiStudio(4) }
            )
        }

        // Live Atmosphere FX, Developer/Owner/Pro Role Mindsets & Security Shield
        item {
            ProRoleMindsetStudioCard(
                settings = state.settings,
                onUpdateSettings = onUpdateSettings,
                onSelectTheme = onSelectTheme,
                onSelectAiPersona = onSelectAiPersona,
                onTriggerParty = onTriggerParty,
                onQuickAction = { action ->
                    when (action) {
                        ProRoleMindsetAction.AI_STUDIO_CODE -> onOpenAiStudio(1)
                        ProRoleMindsetAction.AI_STUDIO_WORK -> onOpenAiStudio(4)
                        ProRoleMindsetAction.OPEN_CRM -> onOpenCrm()
                        ProRoleMindsetAction.OPEN_DIALER -> onOpenIndianDialer()
                        ProRoleMindsetAction.OPEN_REEL_CREATOR -> onOpenReelCreator(0)
                        ProRoleMindsetAction.OPEN_SPRINT_BOARD -> onOpenSprintBoard()
                        ProRoleMindsetAction.OPEN_NEW_ROOM -> onOpenNewRoom()
                        ProRoleMindsetAction.OPEN_ROLE_MAPS -> onOpenRoleMaps()
                        ProRoleMindsetAction.OPEN_LIVE_AI_CALL -> onOpenLiveAiCall()
                        ProRoleMindsetAction.OPEN_SMART_SCANNER -> onOpenSmartScanner()
                    }
                },
                onShowToast = onShowToast
            )
        }

        // Universal World Hub (All Roles • Any Area)
        item {
            WorldHubSummaryCard(
                profile = state.settings.userAreaProfile,
                onOpenExplorer = { showWorldHubModal = true },
                onQuickCreateRoom = onCreateRoleRoom,
                onOpenGoogleMaps = onOpenRoleMaps
            )
        }

        // Enterprise Platform Suite (Subscription, 5-Sector Directory, Verification, QR Link, Super Admin)
        item {
            com.example.ui.components.EnterpriseSuiteCard(
                currentUserId = state.currentUser.id,
                verifiedPhoneE164 = state.currentUser.handle,
                totalUsersCount = state.members.size,
                totalMessagesCount = state.messages.size,
                totalReelsCount = state.messages.count { it.videoReel != null },
                onShowToast = onShowToast
            )
        }

        // Live API & Connection Center (Firebase + AI Logic + ML Kit + WebRTC + Zero-Key Public REST APIs)
        item {
            com.example.ui.components.LiveApiHubCard(
                onShowToast = onShowToast
            )
        }

        // Complete White+Grey Architecture, Customization, P2P, Storage, AI Safety & Exact Specs
        item {
            com.example.ui.components.SpecComplianceSuiteCard(
                settings = state.settings,
                currentUserId = state.currentUser.id,
                onSelectTheme = onSelectTheme,
                onUpdateSettings = onUpdateSettings,
                onShowToast = onShowToast
            )
        }

        // Smart Lens Scanner Hero Card (CameraX + Offline ML Kit OCR/UPI/Tags)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenSmartScanner)
                    .testTag("hub_smart_scanner_card"),
                shape = RoundedCornerShape(22.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_scanner_hero_1797951525469),
                        contentDescription = "Smart Lens Camera Scanner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.90f),
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.primary.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = "ON-DEVICE ML • CAMERA",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "Smart Lens Scanner",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Scan India UPI QR, GST bills (EN/HI OCR) & +91 numbers offline",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // Bento Quick Actions Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quick Actions", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile(
                        title = "AI Photo Studio",
                        subtitle = "4K gen & remix",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = palette.primary,
                        onClick = { onOpenAiStudio(0) },
                        modifier = Modifier.weight(1f)
                    )
                    BentoTile(
                        title = "AI Video Reel",
                        subtitle = "24fps MP4 export",
                        icon = Icons.Rounded.MovieCreation,
                        accent = palette.tertiary,
                        onClick = { onOpenAiStudio(2) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile(
                        title = "AI Deal Builder",
                        subtitle = "${state.allDeals.size} active proposals",
                        icon = Icons.Rounded.Handshake,
                        accent = palette.warning,
                        onClick = onOpenNewDealModal,
                        modifier = Modifier.weight(1f)
                    )
                    BentoTile(
                        title = "Sprint Tickets",
                        subtitle = "${state.allTasks.size} tracked tasks",
                        icon = Icons.Rounded.AssignmentTurnedIn,
                        accent = palette.success,
                        onClick = onOpenSprintBoard,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile(
                        title = "New Room / DM",
                        subtitle = "Friends & clients",
                        icon = Icons.Rounded.AddComment,
                        accent = palette.secondary,
                        onClick = onOpenNewRoom,
                        modifier = Modifier.weight(1f)
                    )
                    BentoTile(
                        title = "Post Update",
                        subtitle = "Share a story",
                        icon = Icons.Rounded.AddCircleOutline,
                        accent = palette.info,
                        onClick = onOpenCreateStory,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile(
                        title = strings.tabCrm,
                        subtitle = "${state.customers.size} contacts • CL/SG/SK",
                        icon = Icons.Rounded.Contacts,
                        accent = palette.primary,
                        onClick = onOpenCrm,
                        modifier = Modifier.weight(1f)
                    )
                    BentoTile(
                        title = strings.languageLabel,
                        subtitle = state.settings.language.nativeLabel,
                        icon = Icons.Rounded.Translate,
                        accent = palette.secondary,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile(
                        title = "Smart Inbox",
                        subtitle = "Unified CL/SG/SK",
                        icon = Icons.Rounded.AllInbox,
                        accent = palette.secondary,
                        onClick = onOpenSmartInbox,
                        modifier = Modifier.weight(1f)
                    )
                    BentoTile(
                        title = "Notifications",
                        subtitle = "${state.unreadNotificationsCount} unread alerts",
                        icon = Icons.Rounded.NotificationsActive,
                        accent = palette.primary,
                        onClick = onOpenNotifications,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile(
                        title = "Bots & Mini Apps",
                        subtitle = "${state.skygramBots.size} bots • GST & UPI",
                        icon = Icons.Rounded.SmartToy,
                        accent = Color(0xFF229ED9),
                        onClick = onOpenBotFather,
                        modifier = Modifier.weight(1f)
                    )
                    BentoTile(
                        title = "Accounts & Lock",
                        subtitle = state.activeAccount.handle,
                        icon = Icons.Rounded.SwitchAccount,
                        accent = palette.tertiary,
                        onClick = onOpenAccountSwitcher,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BentoTile(
                        title = "India (+91) Call",
                        subtitle = "Dial & save +91 number",
                        icon = Icons.Rounded.PhoneForwarded,
                        accent = Color(0xFF25D366),
                        onClick = onOpenIndianDialer,
                        modifier = Modifier.weight(1f)
                    )
                    BentoTile(
                        title = "My Photo Editor",
                        subtitle = "Filter, crop & caption",
                        icon = Icons.Rounded.AddAPhoto,
                        accent = palette.primary,
                        onClick = onEditMyPhoto,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Sangam AI Personality Switcher Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DharmAiOrb(size = 34.dp)
                        Column {
                            Text("Sangam AI Personality", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            Text("Active: ${state.settings.aiPersona.label}", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DharmAiPersona.entries) { persona ->
                            FilterChip(
                                selected = state.settings.aiPersona == persona,
                                onClick = { onSelectAiPersona(persona) },
                                label = { Text(persona.label) }
                            )
                        }
                    }
                }
            }
        }

        // Creative Fireblaze Studio Card
        item {
            CreativeFireblazeStudioCard(
                isFireblazeActive = state.settings.themeMode == AppThemeMode.FIREBLAZE,
                onIgnite = { onTriggerFireblaze(false) },
                onToggleFireblazeTheme = {
                    if (state.settings.themeMode == AppThemeMode.FIREBLAZE) {
                        onSelectTheme(AppThemeMode.DEEP_DARK)
                    } else {
                        onTriggerFireblaze(true)
                    }
                },
                onSendBlazeCard = { quote ->
                    onTriggerFireblaze(false)
                    onSendFireblazeToChat(quote)
                },
                onOpenAiArt = { onOpenAiStudio(0) }
            )
        }

        // Quick Theme Switcher Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Studio Themes", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppThemeMode.entries) { mode ->
                        val selected = state.settings.themeMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTheme(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        // Active Deals Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Business Deals (${state.allDeals.size})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                TextButton(onClick = onOpenDealsBoard) { Text("View Board") }
            }
            if (state.allDeals.isEmpty()) {
                HubEmptyStrip("No deals yet", "Tap AI Deal Builder above to draft a priced proposal.", palette.warning, onOpenNewDealModal, "New Deal")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.allDeals.take(2).forEach { deal ->
                        DealProposalCardWidget(deal = deal, onCycleStatus = { onCycleDealStatus(deal.dealId) })
                    }
                }
            }
        }

        // Open Tasks Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tasks & Bugs (${state.allTasks.size})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                TextButton(onClick = onOpenSprintBoard) { Text("View Board") }
            }
            if (state.allTasks.isEmpty()) {
                HubEmptyStrip("Zero open tickets", "Track features, client deliverables, or bugs right inside chat.", palette.success, onOpenNewTaskModal, "New Ticket")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.allTasks.take(2).forEach { task ->
                        val assignee = state.members.firstOrNull { it.id == task.assigneeId }
                        TaskCardWidget(task = task, assignee = assignee, onCycleStatus = { onCycleTaskStatus(task.ticketId) })
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
fun VaultFullScreen(
    state: WorkspaceUiState,
    onIngestUrisToChat: (List<Uri>, Boolean) -> Unit,
    onInspectAttachment: (AttachmentItem) -> Unit,
    onRemixAttachment: (AttachmentItem) -> Unit,
    onExportMp4: (String, String) -> Unit,
    onOpenAiStudio: (Int) -> Unit,
    onAddComment: (String, String) -> Unit = { _, _ -> },
    onToggleCommentLike: (String, String) -> Unit = { _, _ -> },
    onDeleteComment: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    var selectedCategory by remember { mutableStateOf<FileCategory?>(null) }
    var showOnlyReels by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) onIngestUrisToChat(uris, false)
    }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) onIngestUrisToChat(uris, false)
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onIngestUrisToChat(listOf(uri), true)
    }

    val allAttachments = remember(state.allVaultAttachments) { state.allVaultAttachments.reversed() }
    val filteredAttachments = remember(allAttachments, selectedCategory) {
        if (selectedCategory == null) allAttachments
        else allAttachments.filter { it.category == selectedCategory }
    }
    val reels = remember(state.messages) {
        state.messages.filter { !it.deletedForMe && !it.deletedForEveryone && it.videoReel != null }.reversed()
    }
    val imageAttachments = remember(filteredAttachments) {
        filteredAttachments.filter { it.uriString != null && FileInspector.isImagePreviewable(it.extension) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .workspaceBackdropTexture(palette, state.settings.textureStyle),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Media & File Vault",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${allAttachments.size} files • ${reels.size} AI reels",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                Button(
                    onClick = { onOpenAiStudio(0) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Upload Action Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VaultUploadTile("Photos", Icons.Rounded.PhotoLibrary, palette.primary, {
                    mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                }, Modifier.weight(1f))
                VaultUploadTile("Files", Icons.Rounded.AttachFile, palette.secondary, {
                    filePicker.launch(arrayOf("*/*"))
                }, Modifier.weight(1f))
                VaultUploadTile("Folder", Icons.Rounded.CreateNewFolder, palette.warning, {
                    folderPicker.launch(null)
                }, Modifier.weight(1f))
            }
        }

        // Category Filter Row
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null && !showOnlyReels,
                        onClick = { selectedCategory = null; showOnlyReels = false },
                        label = { Text("All (${allAttachments.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = showOnlyReels,
                        onClick = { showOnlyReels = true; selectedCategory = null },
                        label = { Text("Video Reels (${reels.size})") }
                    )
                }
                items(FileCategory.entries) { cat ->
                    val count = allAttachments.count { it.category == cat }
                    if (count > 0 || cat == FileCategory.IMAGE_DESIGN || cat == FileCategory.CODE) {
                        FilterChip(
                            selected = !showOnlyReels && selectedCategory == cat,
                            onClick = { showOnlyReels = false; selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text("${cat.label} ($count)") }
                        )
                    }
                }
            }
        }

        if (showOnlyReels) {
            if (reels.isEmpty()) {
                item {
                    HubEmptyStrip("No AI video reels yet", "Generate a cinematic multi-scene MP4 reel in AI Studio.", palette.tertiary, { onOpenAiStudio(2) }, "Open Studio")
                }
            } else {
                items(reels, key = { it.id }) { msg ->
                    msg.videoReel?.let { reel ->
                        VideoReelCardWidget(
                            reel = reel,
                            onExportMp4 = onExportMp4,
                            comments = msg.comments,
                            onAddComment = { text -> onAddComment(msg.id, text) },
                            onToggleCommentLike = { commentId -> onToggleCommentLike(msg.id, commentId) },
                            onDeleteComment = { commentId -> onDeleteComment(msg.id, commentId) }
                        )
                    }
                }
            }
        } else {
            if (imageAttachments.isNotEmpty()) {
                item {
                    Text("Visual Gallery (${imageAttachments.size})", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(imageAttachments, key = { it.id }) { photo ->
                            Box(
                                modifier = Modifier
                                    .size(132.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onInspectAttachment(photo) }
                            ) {
                                AsyncImage(
                                    model = photo.uriString,
                                    contentDescription = photo.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }

            if (filteredAttachments.isEmpty()) {
                item {
                    HubEmptyStrip(
                        "Vault is empty",
                        "Upload photos, code files, folders, or generate AI art to collect everything here.",
                        palette.primary,
                        { filePicker.launch(arrayOf("*/*")) },
                        "Add Files"
                    )
                }
            } else {
                items(filteredAttachments, key = { it.id }) { item ->
                    AttachmentCardItem(
                        item = item,
                        onClick = { onInspectAttachment(item) },
                        onRemix = if (item.uriString != null && FileInspector.isImagePreviewable(item.extension)) {
                            { onRemixAttachment(item) }
                        } else null
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = palette.primary, modifier = Modifier.size(20.dp))
                        Text(
                            text = "About Sangam • Quick Guide",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                    }
                    Text(
                        text = "Sangam connects Android & Web together in one place — designed to be simple for everyone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Text(
                        text = "• Tap any person's photo in Feed, Cloud, Contacts, or Dialer to start chatting right away.\n" +
                            "• Inside Chat: use Camera Snap to take & send a photo, Voice Mic for voice notes, or + for Location Pin, Contact Card, Polls & Multi-Chat Broadcast.\n" +
                            "• Hold or tap any message to Reply, React, Star (saved under Updates), Pin, Edit, or Forward.\n" +
                            "• Sign in with Google on Android & Web to sync posts, comments, contacts & chats live via Firebase.",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun HubMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = palette.surfaceElevated,
        shadowElevation = if (palette.isDark) 0.dp else 4.dp,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(accent.copy(alpha = 0.56f), palette.hairlineBorder.copy(alpha = 0.65f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = if (palette.isDark) 0.12f else 0.06f), Color.Transparent)
                    )
                )
                .padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium), color = palette.textMuted)
        }
    }
}

@Composable
private fun BentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = palette.surfaceElevated,
        shadowElevation = if (palette.isDark) 0.dp else 4.dp,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(accent.copy(alpha = 0.52f), palette.hairlineBorder.copy(alpha = 0.72f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(listOf(accent.copy(alpha = if (palette.isDark) 0.16f else 0.09f), Color.Transparent)))
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(21.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1)
            }
        }
    }
}

@Composable
private fun VaultUploadTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = if (palette.isDark) 0.14f else 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary, maxLines = 1)
        }
    }
}

@Composable
private fun HubEmptyStrip(
    title: String,
    body: String,
    accent: Color,
    onClick: () -> Unit,
    cta: String
) {
    val palette = LocalPulsePalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                Text(body, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.onPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(cta, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            }
        }
    }
}

@Composable
private fun CreativeFireblazeStudioCard(
    isFireblazeActive: Boolean,
    onIgnite: () -> Unit,
    onToggleFireblazeTheme: () -> Unit,
    onSendBlazeCard: (String) -> Unit,
    onOpenAiArt: () -> Unit
) {
    val presets = remember {
        listOf(
            "🔥 Fireblaze Mode" to "🔥 IGNITED: Building unstoppable momentum today — zero limits, pure fireblaze energy!",
            "🌋 Phoenix Spark" to "🌋 Out of pressure comes brilliance. Rise, build, ship, and shine!",
            "⚡ Solar Focus" to "⚡ Locked in. Pure focus, creative clarity, and electric execution.",
            "🧡 Blaze Cheers" to "🧡 Sending warm Fireblaze energy to the whole crew — keep winning!"
        )
    }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var customBlazeText by remember { mutableStateOf(presets.first().second) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF1A0905),
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(listOf(Color(0xFFFF5722), Color(0xFFFFB300), Color(0xFFFF2A6D)))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("creative_fireblaze_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = "Fireblaze", tint = Color(0xFFFF5722))
                    Column {
                        Text(
                            "Creative Fireblaze Studio",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFF8F5)
                        )
                        Text(
                            if (isFireblazeActive) "Ember particles & volcanic palette ACTIVE" else "Ember animations, blaze cards & AI art",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFFB300)
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onToggleFireblazeTheme,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isFireblazeActive) Color(0xFFFF5722) else Color(0xFF2D1009),
                        contentColor = if (isFireblazeActive) Color(0xFF1A0500) else Color(0xFFFFD8C7)
                    ),
                    modifier = Modifier.testTag("fireblaze_theme_toggle")
                ) {
                    Text(if (isFireblazeActive) "Active 🔥" else "Use Theme")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets.indices.toList()) { idx ->
                    FilterChip(
                        selected = selectedIdx == idx,
                        onClick = {
                            selectedIdx = idx
                            customBlazeText = presets[idx].second
                        },
                        label = { Text(presets[idx].first) }
                    )
                }
            }

            OutlinedTextField(
                value = customBlazeText,
                onValueChange = { customBlazeText = it },
                label = { Text("Blaze Message / Quote") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("fireblaze_quote_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        onSendBlazeCard(customBlazeText.trim().ifBlank { presets.first().second })
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF5722),
                        contentColor = Color(0xFF1A0500)
                    ),
                    modifier = Modifier.weight(1f).testTag("ignite_fireblaze_button")
                ) {
                    Icon(Icons.Rounded.Whatshot, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ignite & Send 🔥")
                }
                OutlinedButton(
                    onClick = {
                        onIgnite()
                        onOpenAiArt()
                    },
                    border = BorderStroke(1.dp, Color(0xFFFFB300)),
                    modifier = Modifier.testTag("fireblaze_ai_art_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("AI Blaze Art", color = Color(0xFFFFB300))
                }
            }
        }
    }
}
