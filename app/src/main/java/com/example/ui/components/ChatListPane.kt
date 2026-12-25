package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.DharmStarterData
import com.example.model.*
import com.example.ui.theme.LocalPulsePalette
import com.example.utils.LocalAppStrings
import com.example.viewmodel.WorkspaceUiState

@Composable
fun ChatListPane(
    state: WorkspaceUiState,
    onSelectChat: (String) -> Unit,
    onFilterChange: (ChatFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onCycleMyStatus: () -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenCreateStory: () -> Unit,
    onOpenNewRoom: () -> Unit,
    onOpenDealsBoard: () -> Unit,
    onOpenFileVault: () -> Unit,
    onOpenSprintBoard: () -> Unit,
    onOpenSettings: () -> Unit,
    onCycleLayoutMode: () -> Unit,
    onOpenAiMediaStudio: (Int) -> Unit,
    onTriggerParty: () -> Unit,
    onTogglePinChat: (String) -> Unit,
    onToggleMuteChat: (String) -> Unit,
    onToggleArchiveChat: (String) -> Unit,
    onToggleUnreadChat: (String) -> Unit = {},
    onToggleLockChat: (String) -> Unit = {},
    onDeleteChat: (String) -> Unit = {},
    onToggleTheme: () -> Unit = {},
    onCycleLanguage: () -> Unit = {},
    onOpenPhotoLightbox: (LightboxPhotoItem) -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenSmartInbox: () -> Unit = {},
    onOpenAccountSwitcher: () -> Unit = {},
    onOpenIndianDialer: () -> Unit = {},
    onOpenPrivateNotes: () -> Unit = {},
    onCreatePrivateChat: (String, Int) -> Unit = { _, _ -> },
    onOpenLiveAiCall: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    var pendingUnlockThread by remember { mutableStateOf<ChatThread?>(null) }
    var pendingDeleteThread by remember { mutableStateOf<ChatThread?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var isVaultUnlocked by remember { mutableStateOf(false) }
    var showVaultPinDialog by remember { mutableStateOf(false) }
    var vaultPinDraft by remember { mutableStateOf("") }
    var vaultPinError by remember { mutableStateOf(false) }
    var showNewPrivateChatDialog by remember { mutableStateOf(false) }
    var privateChatTitleDraft by remember { mutableStateOf("") }
    var privateChatTimerSec by remember { mutableIntStateOf(30) }

    LaunchedEffect(state.isAppLockedScreenVisible) {
        if (state.isAppLockedScreenVisible) {
            isVaultUnlocked = false
        }
    }

    val archivedCount = remember(state.threads) {
        state.threads.count { it.archived }
    }
    val realUnreadCount = remember(state.threads) {
        state.threads.count { !it.archived && !it.isSecretChat && !it.isLocked && it.unreadCount > 0 }
    }
    val privateCount = remember(state.threads) {
        state.threads.count { !it.archived && (it.isSecretChat || it.isLocked) }
    }
    val inPrivateVault = state.activeFilter == ChatFilter.SECRET

    val effectiveSearch = if (state.searchQuery.isEmpty()) "" else state.debouncedSearchQuery
    val filteredThreads = remember(
        state.threads,
        state.messages,
        state.activeFilter,
        effectiveSearch
    ) {
        val q = effectiveSearch.trim().lowercase()
        state.threads
            .filter { thread ->
                val isPrivate = thread.isSecretChat || thread.isLocked
                val filterMatch = when (state.activeFilter) {
                    ChatFilter.ALL -> !thread.archived && !isPrivate
                    ChatFilter.UNREAD -> !thread.archived && !isPrivate && thread.unreadCount > 0
                    ChatFilter.DIRECT -> !thread.archived && !isPrivate && (thread.type == ChatType.DIRECT || thread.type == ChatType.AI_ASSISTANT)
                    ChatFilter.GROUPS -> !thread.archived && !isPrivate && thread.type == ChatType.GROUP
                    ChatFilter.TECH_CHANNELS -> !thread.archived && !isPrivate && thread.type == ChatType.TECH_CHANNEL
                    ChatFilter.BUSINESS_DEALS -> !thread.archived && !isPrivate && thread.type == ChatType.BUSINESS_DEAL
                    ChatFilter.STARRED -> !thread.archived && !isPrivate && state.messages.any {
                        it.chatId == thread.id && (it.isStarred || it.isBookmarked) && !it.deletedForMe
                    }
                    ChatFilter.SECRET -> !thread.archived && isPrivate
                    ChatFilter.ARCHIVED -> thread.archived
                }
                val queryMatch = if (q.isEmpty()) true else {
                    thread.title.lowercase().contains(q) ||
                        thread.subtitle.lowercase().contains(q) ||
                        state.messages.any { m ->
                            m.chatId == thread.id && !m.deletedForMe &&
                                (m.text.lowercase().contains(q) ||
                                    m.attachments.any { it.name.lowercase().contains(q) })
                        }
                }
                filterMatch && queryMatch
            }
            .sortedWith(
                compareByDescending<ChatThread> { it.pinned }
                    .thenByDescending { thread ->
                        state.messages.lastOrNull { it.chatId == thread.id && !it.deletedForMe }?.timestampMillis ?: 0L
                    }
            )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Bold Two-Tier Sangam Command Header (clean, uncluttered, spacious)
            Surface(color = palette.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.primary.copy(alpha = if (palette.isDark) 0.12f else 0.06f),
                                    Color.Transparent
                                )
                            )
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            com.example.ui.theme.PulseDevLogo(modifier = Modifier.size(32.dp))
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = strings.appName,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.6).sp
                                        ),
                                        color = palette.textPrimary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (state.isNetworkOnline) Color(0xFF22C55E) else palette.warning)
                                    )
                                }
                                Text(
                                    text = if (state.isNetworkOnline) "Live • Multi-device ready" else "Offline queue active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SmoothIconAction(
                                icon = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (palette.isDark) strings.lightTheme else strings.darkTheme,
                                tint = palette.textPrimary,
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("header_theme_toggle")
                            )
                        SmoothIconAction(
                            icon = Icons.Outlined.CameraAlt,
                            contentDescription = "Camera & AI Photo",
                            tint = palette.textPrimary,
                            onClick = { onOpenAiMediaStudio(0) },
                            modifier = Modifier.testTag("quick_ai_photo_chip")
                        )
                        IconButton(
                            onClick = onOpenFileVault,
                            modifier = Modifier.testTag("open_vault_header_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = "Saved Files & Media",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("chat_list_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More options",
                                    tint = palette.textPrimary
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("New group or chat") },
                                    leadingIcon = { Icon(Icons.Rounded.GroupAdd, null) },
                                    onClick = { showOverflowMenu = false; onOpenNewRoom() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Saved Notes (Private)") },
                                    leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = palette.secondary) },
                                    onClick = { showOverflowMenu = false; onOpenPrivateNotes() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Starred & Saved") },
                                    leadingIcon = { Icon(Icons.Rounded.Star, null, tint = palette.warning) },
                                    onClick = { showOverflowMenu = false; onFilterChange(ChatFilter.STARRED) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Create AI Photo") },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = palette.secondary) },
                                    onClick = { showOverflowMenu = false; onOpenAiMediaStudio(0) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Create AI Video Reel") },
                                    leadingIcon = { Icon(Icons.Rounded.MovieCreation, null, tint = palette.tertiary) },
                                    onClick = { showOverflowMenu = false; onOpenAiMediaStudio(2) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Shared Files & Vault") },
                                    leadingIcon = { Icon(Icons.Rounded.FolderOpen, null) },
                                    onClick = { showOverflowMenu = false; onOpenFileVault() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Notifications (${state.unreadNotificationsCount})") },
                                    leadingIcon = { Icon(Icons.Rounded.NotificationsActive, null, tint = palette.primary) },
                                    onClick = { showOverflowMenu = false; onOpenNotifications() }
                                )
                                DropdownMenuItem(
                                    text = { Text("TriConnect Smart Inbox") },
                                    leadingIcon = { Icon(Icons.Rounded.AllInbox, null, tint = palette.secondary) },
                                    onClick = { showOverflowMenu = false; onOpenSmartInbox() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Dial / Add +91 Number") },
                                    leadingIcon = { Icon(Icons.Rounded.PhoneForwarded, null, tint = Color(0xFF25D366)) },
                                    onClick = { showOverflowMenu = false; onOpenIndianDialer() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Switch Account (${state.activeAccount?.handle ?: "@dharm"})") },
                                    leadingIcon = { Icon(Icons.Rounded.SwitchAccount, null, tint = palette.tertiary) },
                                    onClick = { showOverflowMenu = false; onOpenAccountSwitcher() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Settings & Privacy") },
                                    leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                                    onClick = { showOverflowMenu = false; onOpenSettings() }
                                )
                            }
                        }
                    }
                    }
                    // Tier 2: Crisp Quick-Command Pill Bar (zero crowding!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = palette.primary,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(100.dp))
                                .clickable(onClick = onOpenNewRoom)
                                .testTag("header_add_anyone_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = "Add person or chat",
                                    tint = palette.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "+ Add",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.onPrimary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = palette.secondary.copy(alpha = if (palette.isDark) 0.22f else 0.14f),
                            border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(100.dp))
                                .clickable(onClick = onOpenLiveAiCall)
                                .testTag("header_live_ai_call_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                    contentDescription = "Live Voice Call with Sangam AI",
                                    tint = palette.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "AI Call Live",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(100.dp))
                                .clickable(onClick = onCycleLanguage)
                                .testTag("header_language_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = "Change language",
                                    tint = palette.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = state.settings.language.shortBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primary
                                )
                            }
                        }
                    }
                }
            }

            // Elevated Pill Search Bar
            Surface(color = palette.surface) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = palette.surfaceElevated,
                    shadowElevation = if (palette.isDark) 0.dp else 2.dp,
                    border = BorderStroke(1.dp, palette.hairlineBorder.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 15.dp, vertical = 11.dp)
                    ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = palette.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = strings.searchChatsPlaceholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_search_input")
                            )
                        }
                        if (state.searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.textMuted,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(18.dp)
                                    .clickable { onSearchChange("") }
                            )
                        }
                    }
                }
                }
            }

            // Compact TriConnect Quick Access Strip (Notifications, Smart Inbox, Account Switcher)
            Surface(color = palette.surface) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        AssistChip(
                            onClick = onOpenNewRoom,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PersonAdd,
                                    contentDescription = "Add Anyone",
                                    tint = palette.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "+ Add Anyone",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primary
                                )
                            },
                            modifier = Modifier.testTag("quick_add_anyone_chip")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenNotifications,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Notifications",
                                    tint = if (state.unreadNotificationsCount > 0) palette.primary else palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (state.unreadNotificationsCount > 0) "Alerts (${state.unreadNotificationsCount})" else "Alerts",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            },
                            modifier = Modifier.testTag("quick_notifications_chip")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenSmartInbox,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AllInbox,
                                    contentDescription = "Smart Inbox",
                                    tint = palette.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "Smart Inbox",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            },
                            modifier = Modifier.testTag("quick_smart_inbox_chip")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenIndianDialer,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneForwarded,
                                    contentDescription = "Dial Indian Number",
                                    tint = Color(0xFF25D366),
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "Dial +91",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            },
                            modifier = Modifier.testTag("quick_india_dialer_chip")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenAccountSwitcher,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.SwitchAccount,
                                    contentDescription = "Switch Account",
                                    tint = Color(state.activeAccount?.accentHex ?: 0xFF00F5A0),
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = state.activeAccount?.handle ?: "@dharm",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            },
                            modifier = Modifier.testTag("quick_account_chip")
                        )
                    }
                    item {
                        AssistChip(
                            onClick = onOpenPrivateNotes,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Private Saved Notes",
                                    tint = palette.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = "Private Notes",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                            },
                            modifier = Modifier.testTag("quick_private_notes_chip")
                        )
                    }
                }
            }

            // Telegram-style Compact Stories Strip
            AnimatedVisibility(visible = state.settings.showStoriesBar) {
                Surface(color = palette.surface) {
                    StoriesStrip(
                        stories = state.stories,
                        members = state.members,
                        currentUserInitials = state.currentUser.initials,
                        currentUserPhotoUrl = state.currentUser.photoUrl,
                        onOpenStory = onOpenStory,
                        onCreateStory = onOpenCreateStory
                    )
                }
            }

            // Real Chats vs Private Vault Mode Switcher (strict separation)
            Surface(color = palette.surface) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (!inPrivateVault) palette.primary.copy(alpha = 0.16f) else palette.surfaceElevated,
                        border = BorderStroke(1.dp, if (!inPrivateVault) palette.primary else palette.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onFilterChange(ChatFilter.ALL) }
                            .testTag("mode_tab_real_chats")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Chat,
                                contentDescription = null,
                                tint = if (!inPrivateVault) palette.primary else palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Real Chats",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (!inPrivateVault) palette.primary else palette.textSecondary,
                                maxLines = 1
                            )
                            if (realUnreadCount > 0) {
                                Spacer(Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(palette.primary)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = realUnreadCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = palette.onPrimary
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (inPrivateVault) Color(0xFFA78BFA).copy(alpha = 0.2f) else palette.surfaceElevated,
                        border = BorderStroke(1.dp, if (inPrivateVault) Color(0xFFA78BFA) else palette.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (state.settings.appLockEnabled && !isVaultUnlocked) {
                                    vaultPinDraft = ""
                                    vaultPinError = false
                                    showVaultPinDialog = true
                                } else {
                                    onFilterChange(ChatFilter.SECRET)
                                }
                            }
                            .testTag("mode_tab_private_vault")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (inPrivateVault) Color(0xFFC4B5FD) else palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Private Vault",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (inPrivateVault) Color(0xFFC4B5FD) else palette.textSecondary,
                                maxLines = 1
                            )
                            if (privateCount > 0) {
                                Spacer(Modifier.width(5.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFFA78BFA))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = privateCount.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = Color(0xFF1E1B4B)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showVaultPinDialog) {
                AlertDialog(
                    onDismissRequest = { showVaultPinDialog = false },
                    containerColor = palette.surface,
                    title = { Text("Unlock Private Vault", color = palette.textPrimary) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enter your 4-digit App Lock PIN to open secret and locked chats.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            OutlinedTextField(
                                value = vaultPinDraft,
                                onValueChange = { vaultPinDraft = it.filter(Char::isDigit).take(4); vaultPinError = false },
                                isError = vaultPinError,
                                label = { Text("4-digit PIN") },
                                singleLine = true,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                                modifier = Modifier.fillMaxWidth().testTag("vault_pin_input")
                            )
                            if (vaultPinError) {
                                Text("Incorrect PIN", style = MaterialTheme.typography.labelSmall, color = palette.danger)
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            if (com.example.utils.SecurityUtils.verifySecret(vaultPinDraft, state.settings.appLockPin)) {
                                isVaultUnlocked = true
                                showVaultPinDialog = false
                                onFilterChange(ChatFilter.SECRET)
                            } else {
                                vaultPinError = true
                            }
                        }) { Text("Unlock") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showVaultPinDialog = false }) { Text("Cancel") }
                    }
                )
            }

            AnimatedVisibility(visible = inPrivateVault) {
                Surface(
                    color = Color(0xFF2E1065).copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color(0xFFA78BFA).copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.EnhancedEncryption, null, tint = Color(0xFFC4B5FD), modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Separate Private Vault", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFFEDE9FE))
                            Text("Hidden from Real Chats • Screenshots blocked", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC4B5FD))
                        }
                        TextButton(onClick = {
                            privateChatTitleDraft = ""
                            privateChatTimerSec = 30
                            showNewPrivateChatDialog = true
                        }) {
                            Text("+ Private", color = Color(0xFFC4B5FD), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = onOpenPrivateNotes) {
                            Text("+ Notes", color = Color(0xFFE9D5FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (showNewPrivateChatDialog) {
                AlertDialog(
                    onDismissRequest = { showNewPrivateChatDialog = false },
                    containerColor = palette.surface,
                    title = { Text("New Private Vault Chat", color = palette.textPrimary) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Creates an isolated, PIN-locked secret chat hidden from Real Chats.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                            OutlinedTextField(
                                value = privateChatTitleDraft,
                                onValueChange = { privateChatTitleDraft = it },
                                label = { Text("Contact or Vault Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("new_private_chat_title_input")
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0 to "No timer", 30 to "30s", 300 to "5m").forEach { (sec, label) ->
                                    FilterChip(
                                        selected = privateChatTimerSec == sec,
                                        onClick = { privateChatTimerSec = sec },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val clean = privateChatTitleDraft.trim()
                                if (clean.isNotEmpty()) {
                                    onCreatePrivateChat(clean, privateChatTimerSec)
                                    showNewPrivateChatDialog = false
                                }
                            },
                            enabled = privateChatTitleDraft.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED), contentColor = Color.White)
                        ) { Text("Create Private") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNewPrivateChatDialog = false }) { Text("Cancel") }
                    }
                )
            }

            // Telegram Chat Folder Tabs with Live Unread Badges
            Surface(color = palette.surface) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(ChatFilter.entries.filter { it != ChatFilter.SECRET }) { filter ->
                        val selected = state.activeFilter == filter
                        val badgeCount = when (filter) {
                            ChatFilter.UNREAD -> realUnreadCount
                            ChatFilter.ARCHIVED -> archivedCount
                            ChatFilter.DIRECT -> state.threads.count { !it.archived && !it.isSecretChat && !it.isLocked && (it.type == ChatType.DIRECT || it.type == ChatType.AI_ASSISTANT) && it.unreadCount > 0 }
                            ChatFilter.GROUPS -> state.threads.count { !it.archived && !it.isSecretChat && !it.isLocked && it.type == ChatType.GROUP && it.unreadCount > 0 }
                            else -> 0
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(100.dp))
                                .clickable { onFilterChange(filter) }
                                .testTag("filter_chip_${filter.name.lowercase()}"),
                            shape = RoundedCornerShape(100.dp),
                            color = if (selected) palette.primary.copy(alpha = 0.16f) else palette.surfaceElevated.copy(alpha = 0.7f),
                            border = if (selected) BorderStroke(1.dp, palette.primary.copy(alpha = 0.5f)) else null
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = filter.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) palette.primary else palette.textSecondary
                                )
                                if (badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (selected) palette.primary else palette.textMuted.copy(alpha = 0.3f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = badgeCount.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (selected) palette.onPrimary else palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f), thickness = 0.5.dp)

            // Chats Feed
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp)
            ) {
                // Classic WhatsApp "Archived" top row when viewing All
                if (state.activeFilter == ChatFilter.ALL && archivedCount > 0 && state.searchQuery.isBlank()) {
                    item(key = "archived_banner_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onFilterChange(ChatFilter.ARCHIVED) }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Archive,
                                    contentDescription = "Archived chats",
                                    tint = palette.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "Archived",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary
                                )
                            }
                            Text(
                                text = archivedCount.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary
                            )
                        }
                        HorizontalDivider(
                            color = palette.hairlineBorder.copy(alpha = 0.35f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 74.dp)
                        )
                    }
                }

                if (filteredThreads.isEmpty()) {
                    item(key = "empty_chats_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 72.dp, start = 24.dp, end = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.activeFilter == ChatFilter.ARCHIVED) Icons.Rounded.Archive else Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = if (state.activeFilter == ChatFilter.ARCHIVED) "No archived chats" else "No chats found",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Tap the button below to start a conversation.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                } else {
                    items(filteredThreads, key = { it.id }) { thread ->
                        val lastMessage = state.messages
                            .lastOrNull { it.chatId == thread.id && !it.deletedForMe }
                        val peerMember = if (thread.type == ChatType.DIRECT) {
                            val peerId = thread.memberIds.firstOrNull { it != state.currentUser.id }
                            state.members.firstOrNull { it.id == peerId }
                        } else null
                        val hasStory = peerMember != null && state.stories.any {
                            it.authorId == peerMember.id && !it.isViewed
                        }

                        ChatListItemRow(
                            thread = thread,
                            lastMessage = lastMessage,
                            peerMember = peerMember,
                            hasUnviewedStory = hasStory,
                            isSelected = state.selectedChatId == thread.id,
                            onClick = {
                                if (thread.isLocked) {
                                    pendingUnlockThread = thread
                                } else {
                                    onSelectChat(thread.id)
                                }
                            },
                            onInspectPhoto = {
                                onOpenPhotoLightbox(
                                    LightboxPhotoItem(
                                        title = thread.title,
                                        photoUrl = peerMember?.photoUrl,
                                        fallbackName = thread.title,
                                        accentHex = thread.accentHex
                                    )
                                )
                            },
                            onTogglePin = { onTogglePinChat(thread.id) },
                            onToggleMute = { onToggleMuteChat(thread.id) },
                            onToggleUnread = { onToggleUnreadChat(thread.id) },
                            onToggleLock = { onToggleLockChat(thread.id) },
                            onToggleArchive = { onToggleArchiveChat(thread.id) },
                            onDelete = { pendingDeleteThread = thread }
                        )
                        HorizontalDivider(
                            color = palette.hairlineBorder.copy(alpha = 0.25f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 76.dp)
                        )
                    }
                }
            }
        }

        // Clear '+ Add' Floating Action Button on the front screen
        ExtendedFloatingActionButton(
            onClick = onOpenNewRoom,
            containerColor = palette.primary,
            contentColor = palette.onPrimary,
            shape = RoundedCornerShape(16.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.PersonAdd,
                    contentDescription = "Add Anyone",
                    modifier = Modifier.size(20.dp)
                )
            },
            text = {
                Text(
                    text = "Add",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 18.dp)
                .testTag("open_new_room_button")
        )
    }

    // Real PIN Unlock Gate for Locked Chats
    pendingUnlockThread?.let { lockedThread ->
        var pin by remember { mutableStateOf("") }
        var wrong by remember { mutableStateOf(false) }
        Dialog(onDismissRequest = { pendingUnlockThread = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = palette.warning)
                        Text(
                            "Locked Chat",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                    }
                    Text(
                        "Enter your PIN to open ${lockedThread.title}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { pin = it; wrong = false },
                        label = { Text("PIN") },
                        singleLine = true,
                        isError = wrong,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("unlock_chat_pin_input")
                    )
                    if (wrong) {
                        Text(
                            "Incorrect PIN. Try again.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.danger
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { pendingUnlockThread = null }) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = {
                                val candidate = pin.trim()
                                val matchesAdmin = com.example.utils.SecurityUtils.verifySecret(candidate, state.settings.adminPin)
                                val matchesAppLock = com.example.utils.SecurityUtils.verifySecret(candidate, state.settings.appLockPin)
                                if (matchesAdmin || matchesAppLock) {
                                    val targetId = lockedThread.id
                                    pendingUnlockThread = null
                                    onSelectChat(targetId)
                                } else {
                                    wrong = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            )
                        ) {
                            Text("Unlock")
                        }
                    }
                }
            }
        }
    }

    // Delete Chat Confirmation Dialog
    pendingDeleteThread?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteThread = null },
            containerColor = palette.surface,
            title = { Text("Delete chat?", color = palette.textPrimary) },
            text = {
                Text(
                    "Remove \"${target.title}\" and all messages inside it from this device?",
                    color = palette.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteChat(target.id)
                        pendingDeleteThread = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteThread = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StoriesStrip(
    stories: List<TechStory>,
    members: List<TeamMember>,
    currentUserInitials: String,
    currentUserPhotoUrl: String? = null,
    onOpenStory: (String) -> Unit,
    onCreateStory: () -> Unit
) {
    val palette = LocalPulsePalette.current
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(60.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCreateStory)
                    .padding(vertical = 2.dp)
                    .testTag("create_story_button")
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    MemberAvatar(
                        initials = currentUserInitials,
                        accentColor = palette.primary,
                        size = 48.dp,
                        photoUrl = currentUserPhotoUrl
                    )
                    Box(
                        modifier = Modifier
                            .size(19.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                            .border(2.dp, palette.surface, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add status",
                            tint = palette.onPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "My Story",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1
                )
            }
        }

        items(stories, key = { it.id }) { story ->
            val author = members.firstOrNull { it.id == story.authorId }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(62.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenStory(story.id) }
                    .padding(vertical = 2.dp)
                    .testTag("story_item_${story.id}")
            ) {
                MemberAvatar(
                    initials = author?.initials ?: "DM",
                    accentColor = Color(story.accentHex),
                    isOnline = author?.isOnline == true,
                    size = 48.dp,
                    hasUnviewedStory = !story.isViewed,
                    photoUrl = author?.photoUrl
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = author?.name?.substringBefore(" ") ?: "Friend",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (story.isViewed) palette.textMuted else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatListItemRow(
    thread: ChatThread,
    lastMessage: ChatMessage?,
    peerMember: TeamMember?,
    hasUnviewedStory: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onInspectPhoto: () -> Unit = {},
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleUnread: () -> Unit,
    onToggleLock: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalPulsePalette.current
    var showMenu by remember { mutableStateOf(false) }

    val previewLine = when {
        thread.isLocked -> "Locked message"
        thread.draftText.isNotBlank() -> thread.draftText
        lastMessage == null -> thread.subtitle
        lastMessage.deletedForEveryone -> "This message was deleted"
        lastMessage.isViewOnce && lastMessage.viewOnceOpened -> "Opened"
        lastMessage.isViewOnce -> "1️⃣ View once photo"
        lastMessage.kind == MessageKind.VOICE_NOTE -> "Voice message (${lastMessage.voiceNote?.durationSeconds ?: 0}s)"
        lastMessage.kind == MessageKind.AI_VIDEO_REEL -> "Video reel • ${lastMessage.videoReel?.title ?: "Video"}"
        lastMessage.kind == MessageKind.POLL -> "Poll: ${lastMessage.poll?.question}"
        lastMessage.kind == MessageKind.FILE_BUNDLE || (lastMessage.attachments.isNotEmpty() && lastMessage.text.isBlank()) -> {
            val att = lastMessage.attachments.firstOrNull()
            if (att != null && com.example.utils.FileInspector.isImagePreviewable(att.extension)) "Photo"
            else att?.name ?: "File"
        }
        lastMessage.kind == MessageKind.CODE_SNIPPET -> lastMessage.codeSnippet?.title ?: "Note"
        lastMessage.kind == MessageKind.TASK_CARD -> lastMessage.taskCard?.title ?: "Task"
        lastMessage.kind == MessageKind.DEAL_PROPOSAL -> lastMessage.dealProposal?.title ?: "Proposal"
        else -> lastMessage.text
    }

    val accent = Color(thread.accentHex)
    val avatarInitials = when (thread.type) {
        ChatType.AI_ASSISTANT -> "AI"
        ChatType.TECH_CHANNEL -> thread.title.removePrefix("#").take(2).uppercase()
        ChatType.BUSINESS_DEAL -> thread.title.removePrefix("#").take(2).uppercase()
        ChatType.GROUP -> thread.title.split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
        ChatType.DIRECT -> peerMember?.initials ?: thread.title.take(2).uppercase()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) palette.surfaceElevated.copy(alpha = 0.72f) else Color.Transparent)
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showMenu = true }
            )
            .padding(horizontal = 14.dp, vertical = 11.dp)
            .testTag("chat_row_${thread.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (thread.type == ChatType.AI_ASSISTANT) {
                DharmAiOrb(size = 52.dp)
            } else {
                MemberAvatar(
                    initials = avatarInitials,
                    accentColor = accent,
                    isOnline = peerMember?.isOnline == true,
                    size = 52.dp,
                    hasUnviewedStory = hasUnviewedStory,
                    isChannel = thread.type == ChatType.TECH_CHANNEL,
                    photoUrl = peerMember?.photoUrl,
                    onClick = onInspectPhoto
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (thread.type == ChatType.TECH_CHANNEL) {
                            Icon(
                                imageVector = Icons.Rounded.Campaign,
                                contentDescription = "Channel",
                                tint = palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (thread.type == ChatType.GROUP) {
                            Icon(
                                imageVector = Icons.Rounded.Groups,
                                contentDescription = "Group",
                                tint = palette.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = thread.title.removePrefix("#").replace("-", " ").replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (thread.isLocked) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Locked",
                                tint = palette.warning,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        if (thread.muted) {
                            Icon(
                                imageVector = Icons.Rounded.VolumeOff,
                                contentDescription = "Muted",
                                tint = palette.textMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (thread.disappearingMode != DisappearingMode.OFF) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Disappearing ${thread.disappearingMode.label}",
                                tint = palette.secondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = lastMessage?.timestampLabel ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (thread.unreadCount > 0 && !thread.muted) palette.primary else palette.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (thread.typingMemberName != null) {
                        AnimatedTypingRow(memberName = thread.typingMemberName, modifier = Modifier.weight(1f))
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (lastMessage != null &&
                                !thread.isLocked &&
                                lastMessage.senderId == DharmStarterData.CURRENT_USER_ID &&
                                !lastMessage.deletedForEveryone &&
                                thread.draftText.isBlank()
                            ) {
                                DeliveryTicks(status = lastMessage.deliveryStatus)
                            }
                            if (thread.draftText.isNotBlank() && !thread.isLocked) {
                                Text(
                                    text = "Draft:",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.danger
                                )
                            }
                            Text(
                                text = previewLine,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                color = if (thread.unreadCount > 0) palette.textSecondary else palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        if (thread.pinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = palette.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        if (thread.unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                    .clip(CircleShape)
                                    .background(if (thread.muted) palette.textMuted.copy(alpha = 0.45f) else palette.primary)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (thread.unreadCount > 99) "99+" else thread.unreadCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    color = if (thread.muted) palette.textPrimary else palette.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Classic WhatsApp + Telegram Long-Press Chat Menu
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text(if (thread.pinned) "Unpin chat" else "Pin chat") },
                leadingIcon = { Icon(Icons.Rounded.PushPin, null) },
                onClick = { showMenu = false; onTogglePin() }
            )
            DropdownMenuItem(
                text = { Text(if (thread.unreadCount > 0) "Mark as read" else "Mark as unread") },
                leadingIcon = {
                    Icon(
                        if (thread.unreadCount > 0) Icons.Rounded.MarkChatRead else Icons.Rounded.MarkChatUnread,
                        null
                    )
                },
                onClick = { showMenu = false; onToggleUnread() }
            )
            DropdownMenuItem(
                text = { Text(if (thread.muted) "Unmute" else "Mute notifications") },
                leadingIcon = {
                    Icon(
                        if (thread.muted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        null
                    )
                },
                onClick = { showMenu = false; onToggleMute() }
            )
            DropdownMenuItem(
                text = { Text(if (thread.isLocked) "Unlock chat" else "Lock chat") },
                leadingIcon = { Icon(if (thread.isLocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock, null) },
                onClick = { showMenu = false; onToggleLock() }
            )
            DropdownMenuItem(
                text = { Text(if (thread.archived) "Unarchive" else "Archive") },
                leadingIcon = { Icon(Icons.Rounded.Archive, null) },
                onClick = { showMenu = false; onToggleArchive() }
            )
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text("Delete chat", color = palette.danger) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = palette.danger) },
                onClick = { showMenu = false; onDelete() }
            )
        }
    }
}

@Composable
fun AnimatedTypingRow(memberName: String, modifier: Modifier = Modifier) {
    val palette = LocalPulsePalette.current
    val transition = rememberInfiniteTransition(label = "typing_dots")
    val alpha1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(480), RepeatMode.Reverse), label = "a1"
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "$memberName is typing",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = palette.primary.copy(alpha = 0.7f + 0.3f * alpha1),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(palette.primary.copy(alpha = alpha1))
        )
    }
}
