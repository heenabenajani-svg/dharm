package com.example.ui.screens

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.LightboxPhotoItem
import com.example.ui.components.MemberAvatar
import com.example.ui.components.PhotoAvatar
import com.example.ui.components.launchRealIndianCall
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.workspaceBackdropTexture
import com.example.utils.LocalAppStrings
import com.example.viewmodel.WorkspaceUiState

private enum class CallHistoryFilter {
    ALL, MISSED, AUDIO, VIDEO, FAILED
}

@Composable
fun UpdatesCallsScreen(
    state: WorkspaceUiState,
    onOpenStory: (String) -> Unit,
    onCreateStory: () -> Unit,
    onOpenChat: (String) -> Unit,
    onStartVoiceCall: (String) -> Unit,
    onStartVideoCall: (String) -> Unit,
    onOpenNewRoom: () -> Unit,
    onOpenVaultSheet: () -> Unit,
    onSimulateIncomingCall: (Boolean) -> Unit = {},
    onDeleteCallRecord: (String) -> Unit = {},
    onExportCallLogsCsv: () -> Unit = {},
    onOpenPhotoLightbox: (LightboxPhotoItem) -> Unit = {},
    onCopiedToast: (String) -> Unit = {},
    onOpenIndianDialer: () -> Unit = {},
    onLogRealCall: (peerName: String, e164Phone: String, customerId: String, chatId: String) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0=Status, 1=Calls, 2=Channels, 3=Starred
    var callFilter by remember { mutableStateOf(CallHistoryFilter.ALL) }
    var pendingDeleteCall by remember { mutableStateOf<CallRecord?>(null) }

    val filteredCallRecords = remember(state.callRecords, callFilter) {
        when (callFilter) {
            CallHistoryFilter.ALL -> state.callRecords
            CallHistoryFilter.MISSED -> state.callRecords.filter { it.status == CallStatus.MISSED || it.status == CallStatus.REJECTED }
            CallHistoryFilter.AUDIO -> state.callRecords.filter { it.type == CallType.AUDIO }
            CallHistoryFilter.VIDEO -> state.callRecords.filter { it.type == CallType.VIDEO }
            CallHistoryFilter.FAILED -> state.callRecords.filter { it.status == CallStatus.FAILED || it.status == CallStatus.BUSY }
        }
    }
    val communities = remember(state.threads) {
        state.threads.filter { !it.archived && (it.type == ChatType.TECH_CHANNEL || it.type == ChatType.BUSINESS_DEAL || it.type == ChatType.GROUP) }
    }
    val starredMessages = remember(state.messages) {
        state.messages.filter { (it.isStarred || it.isBookmarked) && !it.deletedForMe && !it.deletedForEveryone }.reversed()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .workspaceBackdropTexture(palette, state.settings.textureStyle)
    ) {
        // Bold Gradient Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            Color(0xFF16A34A).copy(alpha = if (palette.isDark) 0.14f else 0.07f),
                            Color.Transparent
                        )
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${strings.tabUpdates} & ${strings.callHistoryTitle}",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Status • Live P2P VoIP • Channels • Starred",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder)
                    ) {
                        IconButton(onClick = onOpenVaultSheet) {
                            Icon(Icons.Rounded.FolderOpen, "Open Vault", tint = palette.tertiary)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.primary.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f))
                    ) {
                        IconButton(onClick = onOpenNewRoom) {
                            Icon(Icons.Rounded.GroupAdd, "New Channel or Community", tint = palette.primary)
                        }
                    }
                }
            }
        }

        // Sleek Segmented Pill Tab Dock
        Surface(
            shape = RoundedCornerShape(100.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.hairlineBorder.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    0 to "Status",
                    1 to "Calls (${state.callRecords.size})",
                    2 to "Channels",
                    3 to "Starred"
                ).forEach { (idx, label) ->
                    val selected = activeTab == idx
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = if (selected) palette.primary else Color.Transparent,
                        shadowElevation = if (selected && !palette.isDark) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(100.dp))
                            .clickable { activeTab = idx }
                            .testTag("updates_tab_$idx")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                            color = if (selected) palette.onPrimary else palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (activeTab) {
                0 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = palette.surfaceElevated,
                            shadowElevation = if (palette.isDark) 0.dp else 4.dp,
                            border = BorderStroke(1.2.dp, palette.primary.copy(alpha = 0.50f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(onClick = onCreateStory)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    MemberAvatar(
                                        initials = state.currentUser.initials,
                                        accentColor = palette.primary,
                                        size = 48.dp,
                                        photoUrl = state.currentUser.photoUrl
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = palette.onPrimary, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("My Status", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    Text("Tap to share a photo, update, or changelog", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                }
                                Icon(Icons.Rounded.PhotoCamera, null, tint = palette.primary)
                            }
                        }
                    }
                    item {
                        Text("Recent Updates (${state.stories.size})", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                    }
                    items(state.stories, key = { it.id }) { story ->
                        val author = state.members.firstOrNull { it.id == story.authorId }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenStory(story.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MemberAvatar(
                                    initials = author?.initials ?: "DM",
                                    accentColor = Color(story.accentHex),
                                    size = 48.dp,
                                    hasUnviewedStory = !story.isViewed,
                                    photoUrl = author?.photoUrl
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(story.title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1)
                                    Text(
                                        "${author?.name ?: "Dharm"} • ${story.timestampLabel} • ${story.likeCount} ❤️",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(story.accentHex).copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        story.changelogTag.take(10),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(story.accentHex),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        // Prominent India (+91) Real Dialer + Add Number button
                        Button(
                            onClick = onOpenIndianDialer,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.Black),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("calls_open_indian_dialer_button")
                        ) {
                            Icon(Icons.Rounded.PhoneForwarded, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Dial +91 / Add Indian Number", fontWeight = FontWeight.Bold)
                        }
                    }
                    item {
                        // Incoming VoIP Tester + Export CSV Action Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onSimulateIncomingCall(false) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("simulate_incoming_audio_call")
                            ) {
                                Icon(Icons.Rounded.CallReceived, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Incoming", maxLines = 1, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onExportCallLogsCsv,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("export_call_logs_csv_button")
                            ) {
                                Icon(Icons.Rounded.FileDownload, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.exportCsv, maxLines = 1, fontSize = 12.sp)
                            }
                        }
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val chips = listOf(
                                CallHistoryFilter.ALL to strings.callFilterAll,
                                CallHistoryFilter.MISSED to strings.callFilterMissed,
                                CallHistoryFilter.AUDIO to strings.callFilterAudio,
                                CallHistoryFilter.VIDEO to strings.callFilterVideo,
                                CallHistoryFilter.FAILED to strings.callFilterFailed
                            )
                            items(chips) { (filter, label) ->
                                FilterChip(
                                    selected = callFilter == filter,
                                    onClick = { callFilter = filter },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                    if (filteredCallRecords.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Call, null, tint = palette.primary, modifier = Modifier.size(40.dp))
                                Text(strings.noResultsEmpty, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            }
                        }
                    } else {
                        items(filteredCallRecords, key = { it.id }) { record ->
                            val isMissed = record.status == CallStatus.MISSED || record.status == CallStatus.REJECTED || record.status == CallStatus.FAILED
                            val statusColor = if (isMissed) palette.danger else palette.success
                            val mins = record.durationSec / 60
                            val secs = record.durationSec % 60
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PhotoAvatar(
                                        photoUrl = record.peerPhotoUrl,
                                        name = record.peerName,
                                        accentColor = statusColor,
                                        size = 44.dp,
                                        onClick = {
                                            onOpenPhotoLightbox(
                                                LightboxPhotoItem(
                                                    title = record.peerName,
                                                    photoUrl = record.peerPhotoUrl,
                                                    fallbackName = record.peerName,
                                                    timestampIst = record.startedAtIst
                                                )
                                            )
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = record.peerName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (isMissed) palette.danger else palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${record.direction.label} ${record.type.label} • ${record.status.label} (${String.format("%02d:%02d", mins, secs)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor
                                        )
                                        Text(
                                            text = "${record.channel.label} • ${record.networkQuality.label} • ${record.startedAtIst}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                            color = palette.textMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        val resolvedPhone = record.peerPhoneOrHandle.takeIf { it.any(Char::isDigit) }
                                            ?: state.customers.firstOrNull { it.id == record.customerId }?.phones?.firstOrNull()?.e164
                                        Row {
                                            if (!resolvedPhone.isNullOrBlank()) {
                                                IconButton(onClick = {
                                                    val ok = launchRealIndianCall(context, resolvedPhone) { _, b -> onCopiedToast(b) }
                                                    if (ok) onLogRealCall(record.peerName, resolvedPhone, record.customerId, record.chatId)
                                                }) {
                                                    Icon(Icons.Rounded.PhoneForwarded, "Real Phone Call", tint = Color(0xFF25D366))
                                                }
                                            }
                                            IconButton(onClick = { onStartVoiceCall(record.chatId) }) {
                                                Icon(Icons.Rounded.Call, "Audio call back", tint = palette.primary)
                                            }
                                            IconButton(onClick = { onStartVideoCall(record.chatId) }) {
                                                Icon(Icons.Rounded.Videocam, "Video call back", tint = palette.secondary)
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = { onOpenChat(record.chatId) }) {
                                                Icon(Icons.Rounded.ChatBubbleOutline, "Open chat", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = {
                                                clipboard.setText(AnnotatedString(record.id))
                                                onCopiedToast("${strings.copied}: ${record.id}")
                                            }) {
                                                Icon(Icons.Rounded.ContentCopy, "Copy Call ID", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                            }
                                            IconButton(onClick = { pendingDeleteCall = record }) {
                                                Icon(Icons.Rounded.DeleteOutline, strings.delete, tint = palette.danger, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    items(communities, key = { it.id }) { thread ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenChat(thread.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MemberAvatar(
                                    initials = when (thread.type) {
                                        ChatType.TECH_CHANNEL -> "#"
                                        ChatType.BUSINESS_DEAL -> "$"
                                        else -> "GP"
                                    },
                                    accentColor = Color(thread.accentHex),
                                    size = 44.dp,
                                    isChannel = true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(thread.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                        if (thread.isLocked) Icon(Icons.Rounded.Lock, "Locked", tint = palette.warning, modifier = Modifier.size(14.dp))
                                        if (thread.disappearingMode != DisappearingMode.OFF) {
                                            Text(thread.disappearingMode.badge, style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                                        }
                                    }
                                    Text("${thread.memberIds.size} members • ${thread.subtitle}", style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = palette.textMuted)
                            }
                        }
                    }
                }
                else -> {
                    if (starredMessages.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Star, null, tint = palette.warning, modifier = Modifier.size(40.dp))
                                Text("No starred messages", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text("Star or bookmark any message in chat to find it here.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                            }
                        }
                    } else {
                        items(starredMessages, key = { it.id }) { msg ->
                            val thread = state.threads.firstOrNull { it.id == msg.chatId }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onOpenChat(msg.chatId) }
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(thread?.title ?: "Chat", style = MaterialTheme.typography.labelLarge, color = palette.warning)
                                        Text(msg.timestampLabel, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    }
                                    Text(
                                        text = msg.text.ifBlank { msg.codeSnippet?.title ?: msg.videoReel?.title ?: "Attachment" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteCall?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCall = null },
            containerColor = palette.surface,
            title = { Text("Delete call log?", color = palette.textPrimary) },
            text = { Text("Remove call record with ${target.peerName} (${target.startedAtIst})? Audit log remains preserved.", color = palette.textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCallRecord(target.id)
                        pendingDeleteCall = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCall = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}
