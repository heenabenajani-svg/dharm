package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ai.AiAspectChoice
import com.example.ai.AiVisualStyle
import com.example.model.*
import com.example.ui.theme.FunnyThinkingTicker
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.utils.FileInspector
import com.google.firebase.ai.type.ImageSize

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoDrawerSheet(
    thread: ChatThread,
    messages: List<ChatMessage>,
    members: List<TeamMember>,
    onDismiss: () -> Unit,
    onToggleMute: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleArchive: () -> Unit,
    onSetWallpaper: (ChatWallpaper) -> Unit,
    onSetDisappearingMode: (DisappearingMode) -> Unit = {},
    onToggleLockChat: () -> Unit = {},
    onSetSecretTimer: (Int) -> Unit = {},
    onClearChatHistory: () -> Unit = {},
    blockedUserIds: List<String> = emptyList(),
    onToggleBlockUser: (String) -> Unit = {},
    verifiedContactIds: List<String> = emptyList(),
    currentUserId: String = com.example.data.DharmStarterData.CURRENT_USER_ID,
    onToggleVerifyContact: (String) -> Unit = {},
    onInspectAttachment: (AttachmentItem) -> Unit,
    onEditMemberPhoto: (TeamMember) -> Unit = {},
    customers: List<UnifiedCustomer> = emptyList(),
    onDialMember: (TeamMember, String?) -> Unit = { _, _ -> }
) {
    val palette = LocalPulsePalette.current
    var activeTab by remember { mutableIntStateOf(0) } // 0=Members, 1=Files, 2=Links, 3=Starred
    var showClearConfirm by remember { mutableStateOf(false) }
    var showSafetyDialog by remember { mutableStateOf(false) }
    val threadMessages = remember(messages, thread.id) {
        messages.filter { it.chatId == thread.id && !it.deletedForMe && !it.deletedForEveryone }
    }
    val sharedFiles = remember(threadMessages) { threadMessages.flatMap { it.attachments } }
    val sharedLinks = remember(threadMessages) { threadMessages.mapNotNull { it.linkPreview } }
    val starredMsgs = remember(threadMessages) { threadMessages.filter { it.isStarred } }
    val threadMembers = remember(members, thread.memberIds) {
        members.filter { it.id in thread.memberIds }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 650.dp)
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(thread.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(thread.subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Close info", tint = palette.textMuted)
                }
            }

            // Quick controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onToggleMute, modifier = Modifier.weight(1f)) {
                    Icon(
                        if (thread.muted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (thread.muted) "Unmute" else "Mute", maxLines = 1)
                }
                OutlinedButton(onClick = onTogglePin, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.PushPin, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (thread.pinned) "Unpin" else "Pin", maxLines = 1)
                }
                OutlinedButton(onClick = onToggleArchive, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Archive, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (thread.archived) "Restore" else "Archive", maxLines = 1)
                }
            }

            // Per-chat wallpaper tint
            Text("Per-Chat Accent Tint", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ChatWallpaper.entries) { wp ->
                    val selected = thread.wallpaper == wp
                    FilterChip(
                        selected = selected,
                        onClick = { onSetWallpaper(wp) },
                        label = { Text(wp.label) }
                    )
                }
            }

            // WhatsApp Disappearing Messages & Chat Lock
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.hairlineBorder)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (thread.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = null,
                                tint = if (thread.isLocked) palette.warning else palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text("Chat Lock", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                                Text(
                                    if (thread.isLocked) "Protected & badged in chat list" else "Tap to lock this conversation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                        Switch(
                            checked = thread.isLocked,
                            onCheckedChange = { onToggleLockChat() },
                            modifier = Modifier.testTag("chat_lock_switch")
                        )
                    }
                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = palette.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Disappearing Messages", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DisappearingMode.entries) { mode ->
                            FilterChip(
                                selected = thread.disappearingMode == mode,
                                onClick = { onSetDisappearingMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("disappearing_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EnhancedEncryption,
                            contentDescription = null,
                            tint = if (thread.isSecretChat) palette.primary else palette.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Secret E2E Self-Destruct (blocks screenshots)",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0 to "Off", 10 to "10s", 30 to "30s", 300 to "5m", 86400 to "24h")) { (sec, label) ->
                            val selected = (!thread.isSecretChat && sec == 0) || (thread.isSecretChat && thread.secretSelfDestructSec == sec)
                            FilterChip(
                                selected = selected,
                                onClick = { onSetSecretTimer(sec) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("secret_timer_chip_$sec")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val directPeerId = if (thread.type == ChatType.DIRECT) {
                            thread.memberIds.firstOrNull { it != com.example.data.DharmStarterData.CURRENT_USER_ID && it != com.example.data.DharmStarterData.DHARM_AI_ID }
                        } else null
                        if (directPeerId != null) {
                            val isBlocked = directPeerId in blockedUserIds
                            OutlinedButton(
                                onClick = { onToggleBlockUser(directPeerId) },
                                modifier = Modifier.weight(1f).testTag("chat_info_block_button")
                            ) {
                                Icon(Icons.Rounded.Block, null, tint = if (isBlocked) palette.primary else palette.danger, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isBlocked) "Unblock" else "Block Contact", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            modifier = Modifier.weight(1f).testTag("chat_info_clear_button")
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, null, tint = palette.danger, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Chat", color = palette.danger, maxLines = 1)
                        }
                    }
                    val verifyTargetId = thread.memberIds.firstOrNull { it != currentUserId } ?: thread.id
                    val isVerifiedContact = verifyTargetId in verifiedContactIds
                    OutlinedButton(
                        onClick = { showSafetyDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("chat_info_verify_encryption_button")
                    ) {
                        Icon(
                            imageVector = if (isVerifiedContact) Icons.Rounded.Verified else Icons.Rounded.QrCode2,
                            contentDescription = null,
                            tint = if (isVerifiedContact) palette.success else palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isVerifiedContact) "Encryption Verified ✓ (View Code)" else "Verify Encryption Code (60-digit)",
                            color = if (isVerifiedContact) palette.success else palette.textPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            if (showSafetyDialog) {
                val verifyTargetId = thread.memberIds.firstOrNull { it != currentUserId } ?: thread.id
                val peerName = members.firstOrNull { it.id == verifyTargetId }?.name ?: thread.title
                SafetyNumberDialog(
                    localUserId = currentUserId,
                    peerId = verifyTargetId,
                    peerName = peerName,
                    isVerified = verifyTargetId in verifiedContactIds,
                    onToggleVerified = { onToggleVerifyContact(verifyTargetId) },
                    onDismiss = { showSafetyDialog = false }
                )
            }

            if (showClearConfirm) {
                AlertDialog(
                    onDismissRequest = { showClearConfirm = false },
                    containerColor = palette.surface,
                    title = { Text("Clear chat history?", color = palette.textPrimary) },
                    text = { Text("Remove all messages inside \"${thread.title}\" from this device?", color = palette.textSecondary) },
                    confirmButton = {
                        Button(
                            onClick = {
                                showClearConfirm = false
                                onClearChatHistory()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White)
                        ) { Text("Clear") }
                    },
                    dismissButton = {
                        TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
                    }
                )
            }

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = palette.surfaceElevated,
                contentColor = palette.primary
            ) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Squad (${threadMembers.size})", maxLines = 1) })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Files (${sharedFiles.size})", maxLines = 1) })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Links (${sharedLinks.size})", maxLines = 1) })
                Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("Starred (${starredMsgs.size})", maxLines = 1) })
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (activeTab) {
                    0 -> items(threadMembers, key = { it.id }) { m ->
                        val matchedPhone = remember(m.id, m.name, customers) {
                            customers.firstOrNull { c ->
                                c.displayName.equals(m.name, ignoreCase = true) ||
                                    c.linkedChatId == thread.id
                            }?.phones?.firstOrNull()?.e164
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MemberAvatar(
                                    initials = m.initials,
                                    accentColor = Color(m.accentHex),
                                    isOnline = m.isOnline,
                                    size = 38.dp,
                                    photoUrl = m.photoUrl
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(m.name, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        RoleBadge(role = m.role)
                                    }
                                    Text(matchedPhone ?: m.bio.ifBlank { m.lastSeen }, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (m.role != MemberRole.AI_ASSISTANT) {
                                    IconButton(onClick = { onDialMember(m, matchedPhone) }) {
                                        Icon(Icons.Rounded.PhoneForwarded, "Call ${m.name}", tint = Color(0xFF25D366), modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = { onEditMemberPhoto(m) }) {
                                    Icon(Icons.Rounded.AddAPhoto, "Edit photo", tint = palette.primary, modifier = Modifier.size(18.dp))
                                }
                                LiveStatusChip(status = m.status)
                            }
                        }
                    }
                    1 -> items(sharedFiles, key = { it.id }) { att ->
                        AttachmentCardItem(item = att, onClick = { onInspectAttachment(att) })
                    }
                    2 -> items(sharedLinks) { link ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(link.domain, style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                                Text(link.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(link.url, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    3 -> items(starredMsgs, key = { it.id }) { msg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text(msg.timestampLabel, style = MaterialTheme.typography.labelSmall, color = palette.warning)
                                Text(
                                    text = msg.text.ifBlank { msg.codeSnippet?.title ?: "Voice / File" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SprintTicketBoardSheet(
    tasks: List<TaskCardPayload>,
    members: List<TeamMember>,
    onDismiss: () -> Unit,
    onCycleStatus: (String) -> Unit,
    onOpenNewTaskModal: () -> Unit
) {
    val palette = LocalPulsePalette.current
    var filterStatus by remember { mutableStateOf<TaskStatus?>(null) }

    val filtered = remember(tasks, filterStatus) {
        if (filterStatus == null) tasks else tasks.filter { it.status == filterStatus }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 650.dp)
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Sprint Tasks & Bug Tracker", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text("Tap any status pill to advance Todo -> In Progress -> Done", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
                Button(
                    onClick = onOpenNewTaskModal,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier.testTag("new_ticket_button")
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ticket")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { filterStatus = null },
                        label = { Text("All (${tasks.size})") }
                    )
                }
                items(TaskStatus.entries) { st ->
                    val count = tasks.count { it.status == st }
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = if (filterStatus == st) null else st },
                        label = { Text("${st.label} ($count)") }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.ticketId }) { task ->
                    val assignee = members.firstOrNull { it.id == task.assigneeId }
                    TaskCardWidget(
                        task = task,
                        assignee = assignee,
                        onCycleStatus = { onCycleStatus(task.ticketId) }
                    )
                }
            }
        }
    }
}

@Composable
fun CodeSnippetComposerDialog(
    onDismiss: () -> Unit,
    onSend: (title: String, language: String, code: String) -> Unit
) {
    val palette = LocalPulsePalette.current
    var title by remember { mutableStateOf("SyncEngine.kt") }
    var language by remember { mutableStateOf("Kotlin") }
    var code by remember {
        mutableStateOf(
            """
            suspend fun syncChannel(id: String) {
                val delta = fetchDelta(id)
                emitState(delta)
            }
            """.trimIndent()
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Share Code Snippet", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Filename / Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("Kotlin", "TypeScript", "Python", "SQL", "Bash", "JSON")) { lang ->
                        FilterChip(
                            selected = language == lang,
                            onClick = { language = lang },
                            label = { Text(lang) }
                        )
                    }
                }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Code") },
                    minLines = 5,
                    maxLines = 9,
                    textStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSend(title, language, code) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                    ) {
                        Text("Send Snippet")
                    }
                }
            }
        }
    }
}

@Composable
fun TaskComposerDialog(
    initialTitle: String,
    initialType: TaskType,
    members: List<TeamMember>,
    onDismiss: () -> Unit,
    onCreate: (title: String, desc: String, type: TaskType, priority: TaskPriority, assigneeId: String) -> Unit
) {
    val palette = LocalPulsePalette.current
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(initialType) }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var assigneeId by remember { mutableStateOf(members.firstOrNull()?.id ?: "me") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Create Sprint Ticket", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Ticket Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Acceptance criteria / repro steps") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p.label) })
                    }
                }
                Text("Assign To", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(members) { m ->
                        FilterChip(
                            selected = assigneeId == m.id,
                            onClick = { assigneeId = m.id },
                            label = { Text(m.name.substringBefore(" ")) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onCreate(title, description, type, priority, assigneeId) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                    ) {
                        Text("Create Ticket")
                    }
                }
            }
        }
    }
}

@Composable
fun PollComposerDialog(
    onDismiss: () -> Unit,
    onCreate: (question: String, options: List<String>) -> Unit
) {
    val palette = LocalPulsePalette.current
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Launch Team Poll", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Question") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option 1") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option 2") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option 3 (optional)") }, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onCreate(question, listOf(opt1, opt2, opt3)) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                    ) {
                        Text("Post Poll")
                    }
                }
            }
        }
    }
}

@Composable
fun ForwardMessageDialog(
    threads: List<ChatThread>,
    onDismiss: () -> Unit,
    onForwardTo: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Forward Message To…", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(threads.filter { !it.archived }, key = { it.id }) { t ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onForwardTo(t.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(t.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Icon(Icons.Rounded.Send, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealsBoardSheet(
    deals: List<DealProposalPayload>,
    onDismiss: () -> Unit,
    onCycleStatus: (String) -> Unit,
    onOpenNewDealModal: () -> Unit
) {
    val palette = LocalPulsePalette.current
    var filterStatus by remember { mutableStateOf<DealStatus?>(null) }

    val filtered = remember(deals, filterStatus) {
        if (filterStatus == null) deals else deals.filter { it.status == filterStatus }
    }
    val totalPipelineUsd = remember(deals) { deals.sumOf { it.estimatedBudgetUsd } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 650.dp)
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Business & Client Deals", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text(
                        "Active Pipeline: $$totalPipelineUsd • Tap status to advance",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.warning
                    )
                }
                Button(
                    onClick = onOpenNewDealModal,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.warning, contentColor = Color(0xFF1F1200)),
                    modifier = Modifier.testTag("new_deal_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("AI Deal")
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { filterStatus = null },
                        label = { Text("All (${deals.size})") }
                    )
                }
                items(DealStatus.entries) { st ->
                    val count = deals.count { it.status == st }
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = if (filterStatus == st) null else st },
                        label = { Text("${st.label} ($count)") }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Handshake, null, tint = palette.warning, modifier = Modifier.size(40.dp))
                        Text("No deals yet", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            "Tap 'AI Deal' to turn any client idea into a priced proposal & sprint roadmap.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.dealId }) { deal ->
                        DealProposalCardWidget(
                            deal = deal,
                            onCycleStatus = { onCycleStatus(deal.dealId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DealProposalComposerDialog(
    isAiGenerating: Boolean,
    onDismiss: () -> Unit,
    onGenerateAiDeal: (projectIdea: String, budgetHint: String, clientName: String) -> Unit,
    onCreateManualDeal: (title: String, summary: String, budgetUsd: Int, weeks: Int, clientName: String) -> Unit
) {
    val palette = LocalPulsePalette.current
    var useAi by remember { mutableStateOf(true) }
    var clientName by remember { mutableStateOf("") }
    var projectIdea by remember { mutableStateOf("") }
    var budgetHint by remember { mutableStateOf("$8,000") }
    var manualTitle by remember { mutableStateOf("") }
    var manualSummary by remember { mutableStateOf("") }
    var manualBudget by remember { mutableStateOf("5000") }
    var manualWeeks by remember { mutableStateOf("4") }

    Dialog(onDismissRequest = { if (!isAiGenerating) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("🤝 Business Deal Builder", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = useAi,
                        onClick = { useAi = true },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(15.dp)) },
                        label = { Text("✨ AI Architect") }
                    )
                    FilterChip(
                        selected = !useAi,
                        onClick = { useAi = false },
                        label = { Text("Manual Entry") }
                    )
                }

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Business Owner / Client Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (useAi) {
                    OutlinedTextField(
                        value = projectIdea,
                        onValueChange = { projectIdea = it },
                        label = { Text("Project Idea / Goal") },
                        placeholder = { Text("e.g., B2B inventory mobile app + real-time dashboard") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = budgetHint,
                        onValueChange = { budgetHint = it },
                        label = { Text("Budget / Timeline Hint (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = manualTitle,
                        onValueChange = { manualTitle = it },
                        label = { Text("Deal Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = manualSummary,
                        onValueChange = { manualSummary = it },
                        label = { Text("Scope Summary") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = manualBudget,
                            onValueChange = { manualBudget = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Budget USD") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = manualWeeks,
                            onValueChange = { manualWeeks = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Weeks") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isAiGenerating) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isAiGenerating,
                        onClick = {
                            if (useAi) {
                                onGenerateAiDeal(projectIdea, budgetHint, clientName)
                            } else {
                                onCreateManualDeal(
                                    manualTitle,
                                    manualSummary,
                                    manualBudget.toIntOrNull() ?: 5000,
                                    manualWeeks.toIntOrNull() ?: 4,
                                    clientName
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                    ) {
                        if (isAiGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = palette.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Drafting…")
                        } else {
                            Text(if (useAi) "Generate AI Proposal" else "Post Deal Card")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NewRoomOrContactDialog(
    onDismiss: () -> Unit,
    onCreate: (title: String, subtitle: String, type: ChatType, role: MemberRole, company: String, photoUrl: String?, phoneRaw: String) -> Unit
) {
    val palette = LocalPulsePalette.current
    var type by remember { mutableStateOf(ChatType.DIRECT) }
    var title by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var phoneRaw by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var showPhotoEditor by remember { mutableStateOf(false) }
    var role by remember { mutableStateOf(MemberRole.BUSINESS_OWNER) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Add Anyone or Create Room", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                Text("Add any friend, family member, customer, student, or team group", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            ChatType.DIRECT to "Add Person",
                            ChatType.GROUP to "Group Chat",
                            ChatType.BUSINESS_DEAL to "Deal Room",
                            ChatType.TECH_CHANNEL to "Channel"
                        )
                    ) { (t, label) ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(label) })
                    }
                }

                if (type == ChatType.DIRECT) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceElevated)
                                .clickable { showPhotoEditor = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (photoUri != null) {
                                AsyncImage(
                                    model = photoUri,
                                    contentDescription = "Selected contact photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.AddAPhoto, "Add contact photo", tint = palette.primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (photoUri == null) "Add Photo (optional)" else "Edit Photo", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                            Text("Tap to pick from gallery, crop or filter", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                        OutlinedButton(onClick = { showPhotoEditor = true }) {
                            Text(if (photoUri == null) "Add" else "Edit")
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(if (type == ChatType.DIRECT) "Person's Name (e.g. Rahul Patel)" else "Room / Group Name")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("add_anyone_name_input")
                )

                if (type == ChatType.DIRECT) {
                    OutlinedTextField(
                        value = phoneRaw,
                        onValueChange = { phoneRaw = it },
                        label = { Text("Phone, @handle, or Email (optional)") },
                        placeholder = { Text("+91 98765 43210 or @rahul") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("add_anyone_phone_input")
                    )
                    OutlinedTextField(
                        value = company,
                        onValueChange = { company = it },
                        label = { Text("City / Area / Business (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Who are they? (optional)", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MemberRole.entries.filter { it != MemberRole.AI_ASSISTANT }) { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.title) })
                        }
                    }
                }

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text(if (type == ChatType.DIRECT) "Quick Note (optional)" else "Topic / Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onCreate(title, subtitle, type, role, company, photoUri, phoneRaw) },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.testTag("add_anyone_create_button")
                    ) {
                        Text(if (type == ChatType.DIRECT) "Add & Open Chat" else "Create Room")
                    }
                }
            }
        }
    }

    if (showPhotoEditor) {
        PhotoAddAndEditModal(
            title = "Contact Photo",
            initialUriString = photoUri,
            onDismiss = { showPhotoEditor = false },
            onApplyPhoto = { uri ->
                photoUri = uri
                showPhotoEditor = false
            }
        )
    }
}

@Composable
fun AiMediaStudioDialog(
    initialTab: Int,
    initialReferenceUri: Uri? = null,
    isGenerating: Boolean,
    progressLabel: String?,
    errorBanner: String?,
    onDismissError: () -> Unit,
    onDismiss: () -> Unit,
    onGeneratePhoto: (
        prompt: String,
        style: AiVisualStyle,
        aspect: AiAspectChoice,
        referenceUri: Uri?,
        imageSize: ImageSize,
        modelChoice: com.example.ai.AiImageModelChoice
    ) -> Unit,
    onGenerateVideoReel: (
        prompt: String,
        style: AiVisualStyle,
        aspect: AiAspectChoice,
        sceneCount: Int,
        secondsPerScene: Float,
        modelChoice: com.example.ai.AiImageModelChoice
    ) -> Unit
) {
    val palette = LocalPulsePalette.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0=Photo, 1=Remix, 2=Video Reel
    var prompt by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(AiVisualStyle.FUNNY_CARTOON) }
    var modelChoice by remember { mutableStateOf(com.example.ai.AiImageModelChoice.AUTO_FAST) }
    var aspect by remember(initialTab) {
        mutableStateOf(if (initialTab == 2) AiAspectChoice.LANDSCAPE else AiAspectChoice.SQUARE)
    }
    var imageSize by remember { mutableStateOf(ImageSize.SIZE_1K) }
    var sceneCount by remember { mutableIntStateOf(4) }
    var secondsPerScene by remember { mutableFloatStateOf(2.5f) }
    var refImageUri by remember(initialReferenceUri) { mutableStateOf(initialReferenceUri) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) refImageUri = uri
    }

    val funnyTicker = FunnyThinkingTicker(isMediaGeneration = true)
    val starterPrompts = remember(activeTab) {
        when (activeTab) {
            1 -> listOf(
                "3D superhero movie poster remix",
                "Neon cyberpunk sunglasses & glow",
                "Luxury studio magazine portrait"
            )
            2 -> listOf(
                "Sleepy coffee mug becoming startup CEO",
                "Dramatic cat conquering a dev desk",
                "Two best friends launching a pizza rocket"
            )
            else -> listOf(
                "Cat DJ at a neon rooftop party",
                "Happy dev with holographic screens & coffee",
                "Luxury gold product hero on obsidian glass"
            )
        }
    }

    val totalVideoSeconds = remember(sceneCount, secondsPerScene) {
        String.format("%.1f", sceneCount * secondsPerScene)
    }

    Dialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 540.dp)
                .border(
                    width = 1.5.dp,
                    brush = androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(
                            palette.primary.copy(alpha = 0.72f),
                            palette.secondary.copy(alpha = 0.65f),
                            palette.tertiary.copy(alpha = 0.58f)
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                palette.secondary.copy(alpha = if (palette.isDark) 0.12f else 0.06f),
                                Color.Transparent,
                                palette.primary.copy(alpha = if (palette.isDark) 0.06f else 0.03f)
                            )
                        )
                    )
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Studio Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        DharmAiOrb(size = 42.dp, isThinking = isGenerating)
                        Column {
                            Text(
                                text = "AI Media Studio",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${modelChoice.label} • Real Photo & 24fps MP4 Video",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = palette.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (!isGenerating) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, "Close AI Studio", tint = palette.textMuted)
                        }
                    }
                }

                // Segmented Pill Mode Switcher
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.background.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, palette.hairlineBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val modes = listOf(
                            Triple(0, "Photo", Icons.Rounded.AutoAwesome),
                            Triple(1, "Remix", Icons.Rounded.Brush),
                            Triple(2, "Video Reel", Icons.Rounded.MovieCreation)
                        )
                        modes.forEach { (idx, label, icon) ->
                            val selected = activeTab == idx
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) palette.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isGenerating) {
                                        activeTab = idx
                                        if (idx == 2) aspect = AiAspectChoice.LANDSCAPE
                                    }
                                    .testTag("studio_mode_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) palette.onPrimary else palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.onPrimary else palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Reference Image Picker for Remix Tab
                if (activeTab == 1) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, if (refImageUri != null) palette.secondary.copy(alpha = 0.6f) else palette.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !isGenerating) {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (refImageUri != null) {
                                AsyncImage(
                                    model = refImageUri,
                                    contentDescription = "Selected photo to edit",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.primary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, null, tint = palette.primary, modifier = Modifier.size(26.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (refImageUri != null) "Photo loaded • Tap to replace" else "Select a photo to remix",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Or tap 'Remix AI' on any image inside chat",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }

                // Prompt Composer
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    enabled = !isGenerating,
                    shape = RoundedCornerShape(16.dp),
                    label = {
                        Text(
                            when (activeTab) {
                                1 -> "Describe how to remix this photo…"
                                2 -> "Describe your $sceneCount-scene video story…"
                                else -> "Describe your AI photo…"
                            }
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("ai_media_prompt_input")
                )

                // Quick Ideas
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(starterPrompts) { idea ->
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(100.dp))
                                .clickable(enabled = !isGenerating) { prompt = idea }
                        ) {
                            Text(
                                text = "✨ $idea",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // AI Engine Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AI Engine", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Text(
                        text = modelChoice.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                        color = palette.secondary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    com.example.ai.AiImageModelChoice.entries.forEach { engine ->
                        val selected = modelChoice == engine
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.secondary.copy(alpha = 0.2f) else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (selected) palette.secondary else palette.hairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isGenerating) { modelChoice = engine }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = engine.label,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) palette.secondary else palette.textPrimary,
                                    maxLines = 1
                                )
                                Text(
                                    text = engine.badge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Art Direction Style
                Text("Visual Style", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AiVisualStyle.entries) { st ->
                        FilterChip(
                            selected = style == st,
                            onClick = { if (!isGenerating) style = st },
                            label = { Text(st.label, maxLines = 1) }
                        )
                    }
                }

                // Aspect Ratio
                Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AiAspectChoice.entries.forEach { ratio ->
                        val selected = aspect == ratio
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.primary.copy(alpha = 0.18f) else palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (selected) palette.primary else palette.hairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !isGenerating) { aspect = ratio }
                        ) {
                            Text(
                                text = ratio.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
                                color = if (selected) palette.primary else palette.textSecondary,
                                maxLines = 1,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Video Reel vs Photo Resolution Controls
                if (activeTab == 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Scenes & Pacing", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.tertiary.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "${totalVideoSeconds}s • 24fps MP4",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = palette.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(2, 3, 4, 5, 6, 8)) { count ->
                            FilterChip(
                                selected = sceneCount == count,
                                onClick = { if (!isGenerating) sceneCount = count },
                                label = { Text("$count Scenes") }
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(1.5f to "1.5s Snappy", 2.5f to "2.5s Classic", 3.5f to "3.5s Cinema", 5.0f to "5s Slow")) { (sec, label) ->
                            FilterChip(
                                selected = secondsPerScene == sec,
                                onClick = { if (!isGenerating) secondsPerScene = sec },
                                label = { Text(label) }
                            )
                        }
                    }
                } else {
                    Text("Output Resolution", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ImageSize.SIZE_1K to "1K Fast",
                            ImageSize.SIZE_2K to "2K HD",
                            ImageSize.SIZE_4K to "4K Ultra"
                        ).forEach { (sz, label) ->
                            val selected = imageSize == sz
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) palette.primary.copy(alpha = 0.18f) else palette.surfaceElevated,
                                border = BorderStroke(1.dp, if (selected) palette.primary else palette.hairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = !isGenerating) { imageSize = sz }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal),
                                    color = if (selected) palette.primary else palette.textSecondary,
                                    maxLines = 1,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }

                // Error Banner
                if (errorBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.danger.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = errorBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.danger,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissError) {
                                Icon(Icons.Rounded.Close, "Dismiss error", tint = palette.danger, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Live Generation Progress Card
                if (isGenerating) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.secondary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = palette.secondary)
                            Column {
                                Text(progressLabel ?: "Synthesizing AI Magic…", style = MaterialTheme.typography.labelLarge, color = palette.secondary)
                                Text(funnyTicker, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                    }
                }

                // Primary Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isGenerating,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.35f)
                    ) {
                        Text("Close", maxLines = 1)
                    }
                    Button(
                        enabled = !isGenerating && prompt.isNotBlank() && (activeTab != 1 || refImageUri != null),
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            if (activeTab == 2) {
                                onGenerateVideoReel(prompt, style, aspect, sceneCount, secondsPerScene, modelChoice)
                            } else {
                                onGeneratePhoto(
                                    prompt,
                                    style,
                                    aspect,
                                    if (activeTab == 1) refImageUri else null,
                                    imageSize,
                                    modelChoice
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary
                        ),
                        modifier = Modifier
                            .weight(0.65f)
                            .testTag("ai_media_generate_button")
                    ) {
                        Icon(
                            imageVector = if (activeTab == 2) Icons.Rounded.MovieCreation else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (activeTab) {
                                1 -> "Remix Photo"
                                2 -> "Create ${sceneCount}-Scene Reel"
                                else -> "Generate Photo"
                            },
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
