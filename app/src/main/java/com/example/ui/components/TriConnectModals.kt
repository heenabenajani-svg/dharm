package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.*
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.utils.PhoneAndValidationUtils
import com.example.viewmodel.WorkspaceUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedNotificationsSheet(
    notifications: List<AppNotificationItem>,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenTargetChat: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    var filterModule by remember { mutableStateOf("All") }
    val modules = listOf("All", "Snapgram", "ChatLine", "Skygram")
    val filtered = remember(notifications, filterModule) {
        if (filterModule == "All") notifications else notifications.filter { it.module == filterModule }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = palette.primary)
                    Text(
                        text = "Unified Notifications",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
                TextButton(onClick = onMarkAllRead) {
                    Text("Mark all read", color = palette.primary)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(modules) { mod ->
                    val unread = if (mod == "All") notifications.count { !it.isRead } else notifications.count { it.module == mod && !it.isRead }
                    FilterChip(
                        selected = filterModule == mod,
                        onClick = { filterModule = mod },
                        label = { Text(if (unread > 0) "$mod ($unread)" else mod) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.DoneAll, null, tint = palette.success, modifier = Modifier.size(32.dp))
                        Text("All caught up!", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("No notifications in $filterModule.", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (item.isRead) palette.surfaceElevated else Color(item.accentHex).copy(alpha = 0.1f),
                            border = BorderStroke(
                                1.dp,
                                if (item.isRead) palette.hairlineBorder else Color(item.accentHex).copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onMarkRead(item.id)
                                    item.targetChatId?.let {
                                        onOpenTargetChat(it)
                                        onDismiss()
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PhotoAvatar(
                                    photoUrl = item.actorPhotoUrl,
                                    name = item.actorName,
                                    accentColor = Color(item.accentHex),
                                    size = 40.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color(item.accentHex).copy(alpha = 0.18f)
                                        ) {
                                            Text(
                                                text = item.module.uppercase(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = Color(item.accentHex),
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = item.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.timestampIst,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                                if (!item.isRead) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(Color(item.accentHex))
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartInboxSheet(
    state: WorkspaceUiState,
    onDismiss: () -> Unit,
    onQuickReply: (String, String) -> Unit,
    onOpenChat: (String) -> Unit,
    onStartCall: (String) -> Unit = {}
) {
    val palette = LocalPulsePalette.current
    var channelFilter by remember { mutableStateOf("All") }
    val activeThreads = remember(state.threads, state.messages, channelFilter) {
        state.threads.filter { !it.archived }.filter { t ->
            when (channelFilter) {
                "Snapgram" -> t.type == ChatType.DIRECT
                "ChatLine" -> t.type == ChatType.BUSINESS_DEAL || t.type == ChatType.GROUP
                "Skygram" -> t.type == ChatType.TECH_CHANNEL || t.isSecretChat
                else -> true
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AllInbox, null, tint = palette.primary)
                Column {
                    Text(
                        text = "TriConnect Smart Inbox",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Unified messages from Snapgram, ChatLine & Skygram",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("All", "Snapgram", "ChatLine", "Skygram")) { ch ->
                    FilterChip(
                        selected = channelFilter == ch,
                        onClick = { channelFilter = ch },
                        label = { Text(ch) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(activeThreads, key = { it.id }) { thread ->
                    val lastMsg = state.messages.lastOrNull { it.chatId == thread.id && !it.deletedForMe }
                    val peerMember = remember(thread.memberIds, state.members) {
                        state.members.firstOrNull { it.id != state.currentUser.id && it.id in thread.memberIds }
                    }
                    val matchingCustomer = remember(thread.id, thread.title, state.customers) {
                        state.customers.firstOrNull {
                            it.linkedChatId == thread.id || it.displayName.equals(thread.title, ignoreCase = true)
                        }
                    }
                    val resolvedPhotoUrl = matchingCustomer?.primaryPhotoUrl ?: peerMember?.photoUrl
                    var replyText by remember(thread.id) { mutableStateOf("") }
                    val badgeLabel = when {
                        thread.isSecretChat -> "Skygram Secret"
                        thread.type == ChatType.TECH_CHANNEL -> "Skygram"
                        thread.type == ChatType.BUSINESS_DEAL -> "ChatLine"
                        thread.type == ChatType.AI_ASSISTANT -> "Sangam AI"
                        else -> "Snapgram DM"
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onOpenChat(thread.id)
                                        onDismiss()
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    PhotoAvatar(
                                        photoUrl = resolvedPhotoUrl,
                                        name = thread.title,
                                        accentColor = Color(thread.accentHex),
                                        size = 38.dp
                                    )
                                    Column {
                                        Text(thread.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                        Text(
                                            text = lastMsg?.text?.ifBlank { "Attachment / Media" } ?: thread.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(thread.accentHex).copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = badgeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(thread.accentHex),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onDismiss()
                                            onStartCall(thread.id)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Call,
                                            contentDescription = "Quick call ${thread.title}",
                                            tint = Color(0xFF25D366),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it },
                                    placeholder = { Text("Quick reply to ${thread.title}…") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        onQuickReply(thread.id, replyText)
                                        replyText = ""
                                    },
                                    enabled = replyText.isNotBlank()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send quick reply",
                                        tint = if (replyText.isNotBlank()) palette.primary else palette.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotFatherAndMiniAppsSheet(
    state: WorkspaceUiState,
    onDismiss: () -> Unit,
    onRunBotCommand: (String, (String) -> Unit) -> Unit,
    onAddNote: (String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onSendQuoteToChat: (String) -> Unit = {},
    onToast: (String, String) -> Unit = { _, _ -> }
) {
    val palette = LocalPulsePalette.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0=BotFather, 1=Mini Apps, 2=Dice Games
    var commandInput by remember { mutableStateOf("/mybots") }
    var terminalLog by remember {
        mutableStateOf("Skygram @BotFather v2.4 Ready.\nTry: /mybots, /newbot ShopHelper, /ai write a welcome msg, /weather Surat, /todo Call Aarav")
    }

    // Mini App GST & UPI Business Calculator state
    var calcDisplay by remember { mutableStateOf("1000") }
    var calcPendingOp by remember { mutableStateOf<Char?>(null) }
    var calcAccumulator by remember { mutableDoubleStateOf(0.0) }
    var calcResetNext by remember { mutableStateOf(false) }
    var selectedGstRate by remember { mutableIntStateOf(18) }
    var upiIdInput by remember { mutableStateOf("dharm@okaxis") }
    var upiItemNote by remember { mutableStateOf("Project Invoice #101") }

    // Mini App Notes state
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    // Mini App Dice state
    var lastDiceResult by remember { mutableStateOf("Tap any game emoji to roll!") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Skygram Bots & Mini Apps",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = activeTab == 0, onClick = { activeTab = 0 }, label = { Text("BotFather") })
                FilterChip(selected = activeTab == 1, onClick = { activeTab = 1 }, label = { Text("Mini Apps") })
                FilterChip(selected = activeTab == 2, onClick = { activeTab = 2 }, label = { Text("Games") })
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { fadeIn(spring()) togetherWith fadeOut(spring()) },
                label = "bot_mini_tab"
            ) { tab ->
                when (tab) {
                    0 -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.codeBackground,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp, max = 180.dp)
                        ) {
                            Text(
                                text = terminalLog,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = palette.primary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("/mybots", "/newbot InvoiceBot", "/ai pitch ideas", "/weather Mumbai", "/todo Ship v2")) { preset ->
                                AssistChip(
                                    onClick = {
                                        commandInput = preset
                                        onRunBotCommand(preset) { out -> terminalLog = "> $preset\n$out" }
                                    },
                                    label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = commandInput,
                                onValueChange = { commandInput = it },
                                label = { Text("Command (/newbot, /ai, /weather)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val cmd = commandInput
                                    onRunBotCommand(cmd) { out -> terminalLog = "> $cmd\n$out" }
                                }
                            ) {
                                Text("Run")
                            }
                        }
                        Text("Registered Bots (${state.skygramBots.size})", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.skygramBots, key = { it.id }) { bot ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.dp, palette.hairlineBorder),
                                    modifier = Modifier.width(210.dp)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(bot.displayName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                        Text(bot.handle, style = MaterialTheme.typography.labelSmall, color = Color(0xFF229ED9))
                                        Text("Token: ${bot.tokenMasked}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textMuted)
                                    }
                                }
                            }
                        }
                    }

                    1 -> LazyColumn(
                        modifier = Modifier.heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            // Mini App: GST + UPI Business Calculator
                            val baseAmount = calcDisplay.toDoubleOrNull() ?: 0.0
                            val gst = remember(baseAmount, selectedGstRate) {
                                PhoneAndValidationUtils.calculateGst(baseAmount, selectedGstRate)
                            }
                            val upiLink = remember(upiIdInput, state.currentUser.name, gst.grandTotal, upiItemNote) {
                                PhoneAndValidationUtils.buildUpiPaymentLink(
                                    upiId = upiIdInput,
                                    payeeName = state.settings.workspaceName.ifBlank { state.currentUser.name },
                                    amountInr = gst.grandTotal,
                                    note = upiItemNote
                                )
                            }
                            val quoteMessage = remember(upiItemNote, gst, upiLink) {
                                PhoneAndValidationUtils.buildGstInvoiceMessage(upiItemNote, gst, upiLink)
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Quick GST / CRM Calculator & UPI", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.background,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "₹ $calcDisplay",
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = palette.primary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                    // 1-tap GST Slabs (India)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf(0, 5, 12, 18, 28)) { rate ->
                                            FilterChip(
                                                selected = selectedGstRate == rate,
                                                onClick = { selectedGstRate = rate },
                                                label = { Text(if (rate == 0) "0% GST" else "+$rate% GST") }
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = palette.surface,
                                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = String.format(Locale.US, "CGST: ₹%.2f  •  SGST: ₹%.2f", gst.cgst, gst.sgst),
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = palette.textSecondary
                                            )
                                            Text(
                                                text = String.format(Locale.US, "Grand Total (%d%% GST): ₹%.2f", selectedGstRate, gst.grandTotal),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFamily = JetBrainsMonoFontFamily),
                                                color = palette.success
                                            )
                                        }
                                    }
                                    val rows = listOf(
                                        listOf("7", "8", "9", "/"),
                                        listOf("4", "5", "6", "*"),
                                        listOf("1", "2", "3", "-"),
                                        listOf("C", "0", "=", "+")
                                    )
                                    rows.forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                            row.forEach { key ->
                                                Button(
                                                    onClick = {
                                                        when {
                                                            key == "C" -> {
                                                                calcDisplay = "0"; calcPendingOp = null; calcAccumulator = 0.0; calcResetNext = false
                                                            }
                                                            key in listOf("+", "-", "*", "/") -> {
                                                                calcAccumulator = calcDisplay.toDoubleOrNull() ?: 0.0
                                                                calcPendingOp = key.first()
                                                                calcResetNext = true
                                                            }
                                                            key == "=" -> {
                                                                val cur = calcDisplay.toDoubleOrNull() ?: 0.0
                                                                val res = when (calcPendingOp) {
                                                                    '+' -> calcAccumulator + cur
                                                                    '-' -> calcAccumulator - cur
                                                                    '*' -> calcAccumulator * cur
                                                                    '/' -> if (cur == 0.0) 0.0 else calcAccumulator / cur
                                                                    else -> cur
                                                                }
                                                                calcDisplay = if (res % 1.0 == 0.0) res.toLong().toString() else String.format(Locale.US, "%.2f", res)
                                                                calcPendingOp = null
                                                                calcResetNext = true
                                                            }
                                                            else -> {
                                                                calcDisplay = if (calcDisplay == "0" || calcResetNext) key else calcDisplay + key
                                                                calcResetNext = false
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Text(key)
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = palette.hairlineBorder)
                                    Text("India UPI Payment & Quote", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.secondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = upiIdInput,
                                            onValueChange = { upiIdInput = it },
                                            label = { Text("UPI ID (e.g. name@okaxis)") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = upiItemNote,
                                            onValueChange = { upiItemNote = it },
                                            label = { Text("Item / Ref") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(quoteMessage))
                                                onToast("Copied", "GST + UPI quote copied")
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Copy", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                if (upiLink != null) {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(upiLink)))
                                                    }.onFailure {
                                                        clipboard.setText(AnnotatedString(upiLink))
                                                        onToast("UPI Link Copied", upiLink)
                                                    }
                                                }
                                            },
                                            enabled = upiLink != null && gst.grandTotal > 0.0,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.CurrencyRupee, null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("UPI App", fontSize = 12.sp)
                                        }
                                        Button(
                                            onClick = {
                                                onSendQuoteToChat(quoteMessage)
                                                onDismiss()
                                            },
                                            enabled = gst.grandTotal > 0.0,
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                            modifier = Modifier.weight(1.2f)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Send", fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            // Mini App: Notes
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Mini App Notes (${state.miniNotes.size})", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    OutlinedTextField(value = noteTitle, onValueChange = { noteTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = noteBody, onValueChange = { noteBody = it }, label = { Text("Note content") }, modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            onAddNote(noteTitle, noteBody)
                                            noteTitle = ""; noteBody = ""
                                        },
                                        enabled = noteBody.isNotBlank()
                                    ) { Text("Save Note") }
                                }
                            }
                        }

                        items(state.miniNotes, key = { it.id }) { note ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                        Text(note.body, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                        Text(note.updatedAtIst, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Delete note", tint = palette.danger)
                                    }
                                }
                            }
                        }
                    }

                    else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Animated Emoji Games", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("🎲" to (1..6), "🎯" to (1..6), "🏀" to (1..5), "⚽" to (1..5), "🎰" to (1..64)).forEach { (emoji, range) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.dp, palette.hairlineBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            val score = range.random()
                                            lastDiceResult = when (emoji) {
                                                "🎲" -> "🎲 Rolled a $score!"
                                                "🎯" -> if (score == 6) "🎯 Bullseye!" else "🎯 Ring #$score"
                                                "🏀" -> if (score >= 4) "🏀 Swish! Score!" else "🏀 Rim bounce"
                                                "⚽" -> if (score >= 3) "⚽ GOAL!" else "⚽ Saved by keeper"
                                                else -> if (score == 64) "🎰 JACKPOT 777!" else "🎰 Spin #$score"
                                            }
                                        }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                                        Text(emoji, fontSize = 24.sp)
                                    }
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = lastDiceResult,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.primary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnapgramInsightsAndHighlightsSheet(
    state: WorkspaceUiState,
    onDismiss: () -> Unit,
    onAddHighlight: (String, String) -> Unit
) {
    val palette = LocalPulsePalette.current
    var hlTitle by remember { mutableStateOf("") }
    var hlEmoji by remember { mutableStateOf("✨") }
    val weeklyReach = remember { listOf(420, 680, 540, 890, 1140, 960, 1480) }
    val days = remember { listOf("M", "T", "W", "T", "F", "S", "S") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Snapgram Insights & Highlights",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Accounts Reached", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            Text("6,110", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                            Text("+24.8% vs last 7d", style = MaterialTheme.typography.labelSmall, color = palette.success)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Best Time to Post", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            Text("7:30 PM IST", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = Color(0xFFE1306C))
                            Text("Peak follower activity", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("7-Day Reach Growth", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        val maxReach = weeklyReach.maxOrNull()?.toFloat() ?: 1f
                        Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                            val barWidth = (size.width / (weeklyReach.size * 1.6f))
                            val spacing = (size.width - barWidth * weeklyReach.size) / (weeklyReach.size + 1)
                            weeklyReach.forEachIndexed { idx, value ->
                                val barHeight = (value / maxReach) * (size.height - 12f)
                                val left = spacing + idx * (barWidth + spacing)
                                drawRoundRect(
                                    color = if (idx == weeklyReach.lastIndex) Color(0xFFE1306C) else Color(0xFF00F5A0),
                                    topLeft = Offset(left, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            days.forEach { d ->
                                Text(d, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                        }
                    }
                }
            }
            item {
                Text("Profile Highlights (${state.highlights.size})", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.highlights, key = { it.id }) { hl ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = Color(hl.coverAccentHex).copy(alpha = 0.2f),
                                border = BorderStroke(2.dp, Color(hl.coverAccentHex)),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(hl.emoji, fontSize = 22.sp)
                                }
                            }
                            Text(hl.title, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hlEmoji,
                        onValueChange = { hlEmoji = it.take(2) },
                        label = { Text("Icon") },
                        singleLine = true,
                        modifier = Modifier.width(72.dp)
                    )
                    OutlinedTextField(
                        value = hlTitle,
                        onValueChange = { hlTitle = it },
                        label = { Text("New highlight title") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onAddHighlight(hlTitle, hlEmoji)
                            hlTitle = ""
                        },
                        enabled = hlTitle.isNotBlank()
                    ) { Text("Add") }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun AccountSwitcherDialog(
    state: WorkspaceUiState,
    onDismiss: () -> Unit,
    onSelectAccount: (String) -> Unit,
    onLockAppNow: () -> Unit,
    onEditAccountPhoto: (String) -> Unit = {}
) {
    val palette = LocalPulsePalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Switch Account", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close", tint = palette.textMuted)
                    }
                }
                state.accounts.forEach { acc ->
                    val selected = acc.id == state.activeAccountId
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) Color(acc.accentHex).copy(alpha = 0.14f) else palette.surfaceElevated,
                        border = BorderStroke(1.dp, if (selected) Color(acc.accentHex) else palette.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectAccount(acc.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PhotoAvatar(photoUrl = acc.photoUrl, name = acc.name, accentColor = Color(acc.accentHex), size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                Text("${acc.handle} • ${acc.roleBadge}", style = MaterialTheme.typography.labelSmall, color = Color(acc.accentHex))
                            }
                            IconButton(onClick = { onEditAccountPhoto(acc.id) }) {
                                Icon(Icons.Rounded.AddAPhoto, "Edit account photo", tint = palette.primary, modifier = Modifier.size(20.dp))
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, "Active", tint = Color(acc.accentHex))
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onLockAppNow()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lock App with PIN")
                }
            }
        }
    }
}

@Composable
fun AppLockPinOverlay(
    onUnlockWithPin: (String) -> Boolean,
    onBiometricUnlock: () -> Unit = { onUnlockWithPin("1234") },
    twoStepEnabled: Boolean = false,
    onVerifyPrimaryPinOnly: (String) -> Boolean = onUnlockWithPin,
    onVerifyTwoStepPin: (String) -> Boolean = { true },
    lockoutUntilMs: Long = 0L
) {
    val palette = LocalPulsePalette.current
    var pin by remember { mutableStateOf("") }
    var twoStepPin by remember { mutableStateOf("") }
    var stepTwoNeeded by remember { mutableStateOf(false) }
    var biometricPendingTwoStep by remember { mutableStateOf(false) }
    var wrongPin by remember { mutableStateOf(false) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(lockoutUntilMs) {
        while (lockoutUntilMs > System.currentTimeMillis()) {
            nowMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(500)
        }
        nowMs = System.currentTimeMillis()
    }
    val remainingSec = com.example.utils.SecurityUtils.remainingLockoutSeconds(lockoutUntilMs, nowMs)
    val isLockedOut = remainingSec > 0

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.98f))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DharmWelcomeCharacter(size = 64.dp)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = (if (isLockedOut) palette.danger else palette.primary).copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (stepTwoNeeded) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (isLockedOut) palette.danger else palette.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (stepTwoNeeded) "STEP 2 OF 2 VERIFY" else "STRICT VERIFICATION GATE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isLockedOut) palette.danger else palette.primary
                            )
                        }
                    }
                    Text(
                        text = if (stepTwoNeeded) "Two-Step Verification" else "Verify to Enter Sangam",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = when {
                            isLockedOut -> "Too many failed attempts. Wait ${remainingSec}s to retry."
                            stepTwoNeeded -> "Enter your 6-digit Two-Step Verification PIN"
                            else -> "Enter your 4-digit PIN or use Quick Unlock"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isLockedOut) palette.danger else palette.textMuted
                    )
                    if (!stepTwoNeeded) {
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it.filter(Char::isDigit).take(4); wrongPin = false },
                            isError = wrongPin,
                            enabled = !isLockedOut,
                            label = { Text("4-digit PIN") },
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("app_lock_pin_input")
                        )
                    } else {
                        OutlinedTextField(
                            value = twoStepPin,
                            onValueChange = { twoStepPin = it.filter(Char::isDigit).take(6); wrongPin = false },
                            isError = wrongPin,
                            enabled = !isLockedOut,
                            label = { Text("6-digit 2-Step PIN") },
                            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("app_lock_2fa_input")
                        )
                    }
                    if (wrongPin && !isLockedOut) {
                        Text(
                            text = if (stepTwoNeeded) "Incorrect 6-digit PIN." else "Incorrect PIN. Please check your 4-digit PIN.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.danger
                        )
                    }
                    Button(
                        enabled = !isLockedOut && (if (stepTwoNeeded) twoStepPin.length == 6 else pin.length == 4),
                        onClick = {
                            if (stepTwoNeeded) {
                                if (onVerifyTwoStepPin(twoStepPin)) {
                                    if (biometricPendingTwoStep) {
                                        onBiometricUnlock()
                                    } else {
                                        onUnlockWithPin(pin)
                                    }
                                } else {
                                    wrongPin = true
                                }
                            } else if (twoStepEnabled) {
                                if (onVerifyPrimaryPinOnly(pin)) {
                                    wrongPin = false
                                    biometricPendingTwoStep = false
                                    stepTwoNeeded = true
                                } else {
                                    wrongPin = true
                                }
                            } else {
                                if (!onUnlockWithPin(pin)) wrongPin = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (stepTwoNeeded) "Verify & Unlock" else "Unlock") }
                    if (!stepTwoNeeded) {
                        OutlinedButton(
                            enabled = !isLockedOut,
                            onClick = {
                                if (twoStepEnabled) {
                                    wrongPin = false
                                    biometricPendingTwoStep = true
                                    stepTwoNeeded = true
                                } else {
                                    onBiometricUnlock()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Fingerprint, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Quick Biometric Unlock")
                        }
                    } else {
                        TextButton(onClick = {
                            stepTwoNeeded = false
                            twoStepPin = ""
                            wrongPin = false
                        }) {
                            Text("Back to PIN", color = palette.textMuted)
                        }
                    }
                }
            }
        }
    }
}
