package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.*
import com.example.ui.components.ChannelAvailabilityChips
import com.example.ui.components.LightboxPhotoItem
import com.example.ui.components.PhotoAvatar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.workspaceBackdropTexture
import com.example.utils.AppLanguage
import com.example.utils.LocalAppStrings
import com.example.viewmodel.WorkspaceUiState

@Composable
fun UnifiedCrmScreen(
    state: WorkspaceUiState,
    onSelectCustomer: (String) -> Unit,
    onLinkOrAddCustomer: (String, String, String, String, String, String, String?) -> Unit,
    onEditPhone: (String, String, String) -> Unit,
    onToggleOptIn: (String) -> Unit,
    onReset24hWindow: (String) -> Unit,
    onSendWhatsApp: (String, String, WhatsAppTemplate?, Boolean) -> Boolean,
    onRetryFailed: (String) -> Unit,
    onStartCall: (String, Boolean, CallChannel) -> Unit,
    onMoveBucket: (String, InstagramBucket) -> Unit,
    onUpdateIgHandle: (String, String) -> Boolean,
    onSendOrStageIgDm: (String, String, Boolean, String?) -> Unit,
    onToggleRule: (String) -> Unit,
    onAddRule: (String, String) -> Unit,
    onUpdateTgTarget: (String, String) -> Boolean,
    onSelectTgTopic: (String, Int) -> Unit,
    onSendTelegram: (String, String, Int, Boolean, Boolean, Int) -> Boolean,
    onPingWebhook: () -> Unit,
    onToggleSimulateOffline: () -> Unit,
    onSyncOfflineQueue: () -> Unit,
    onExportData: (String, String) -> Unit,
    onCycleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenLightbox: (LightboxPhotoItem) -> Unit,
    onToast: (String, String) -> Unit,
    onOpenBotFather: () -> Unit = {},
    onEditCustomerPhoto: (UnifiedCustomer) -> Unit = {},
    onOpenIndianDialer: () -> Unit = {},
    onChatWithCustomer: (UnifiedCustomer) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    var activeModule by remember { mutableIntStateOf(0) } // 0=CRM, 1=WA, 2=IG, 3=TG, 4=Audit&Queue
    var showAddCustomerModal by remember { mutableStateOf(false) }

    val selectedCustomer = remember(state.customers, state.selectedCustomerId) {
        state.customers.firstOrNull { it.id == state.selectedCustomerId } ?: state.customers.firstOrNull()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .workspaceBackdropTexture(palette, state.settings.textureStyle)
    ) {
        // Bold Gradient CRM Command Header
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(
                            Color(0xFF0284C7).copy(alpha = if (palette.isDark) 0.14f else 0.08f),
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.unifiedCrmTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.unifiedCrmSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(
                        onClick = onCycleLanguage,
                        label = { Text(state.settings.language.shortBadge, fontWeight = FontWeight.Bold) },
                        leadingIcon = { Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("crm_language_chip")
                    )
                    Surface(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder)
                    ) {
                        IconButton(onClick = onToggleTheme, modifier = Modifier.testTag("crm_theme_toggle")) {
                            Icon(
                                imageVector = if (palette.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = if (palette.isDark) strings.lightTheme else strings.darkTheme,
                                tint = palette.primary
                            )
                        }
                    }
                }
            }
        }

        // 5 Module Pills
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                0 to "${strings.crmDirectory} (${state.customers.size})",
                1 to strings.whatsappCrm,
                2 to strings.instagramDm,
                3 to strings.telegramBot,
                4 to "${strings.auditAndQueue} (${state.offlineQueue.size})"
            )
            items(tabs) { (idx, label) ->
                val selected = activeModule == idx
                FilterChip(
                    selected = selected,
                    onClick = { activeModule = idx },
                    label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                    modifier = Modifier.testTag("crm_subtab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeModule) {
                0 -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showAddCustomerModal = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("add_merge_customer_button")
                                ) {
                                    Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Link / Add Contact", maxLines = 1, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onOpenIndianDialer,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.Black),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("crm_open_india_dialer_button")
                                ) {
                                    Icon(Icons.Rounded.PhoneForwarded, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("+91 Call", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onExportData("CRM", "CSV") },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(strings.exportCsv, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { onExportData("CRM", "JSON") },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(strings.exportJson, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    items(state.customers, key = { it.id }) { cust ->
                        val isSelected = cust.id == selectedCustomer?.id
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) palette.surfaceHighest else palette.surfaceElevated,
                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) palette.primary else palette.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelectCustomer(cust.id) }
                                .testTag("crm_customer_card_${cust.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    PhotoAvatar(
                                        photoUrl = cust.primaryPhotoUrl,
                                        name = cust.displayName,
                                        accentColor = palette.primary,
                                        size = 48.dp,
                                        hasActiveStory = cust.instagram?.hasActiveStory == true,
                                        onClick = { onChatWithCustomer(cust) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cust.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                        Text(
                                            text = listOfNotNull(
                                                cust.companyName.takeIf { it.isNotBlank() },
                                                cust.phones.firstOrNull()?.e164,
                                                cust.instagram?.handle?.let { "@$it" }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onChatWithCustomer(cust) }) {
                                        Icon(Icons.AutoMirrored.Rounded.Chat, "Open chat with ${cust.displayName}", tint = palette.primary, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = { onEditCustomerPhoto(cust) }) {
                                        Icon(Icons.Rounded.AddAPhoto, "Edit customer photo", tint = palette.secondary, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = {
                                        onSelectCustomer(cust.id)
                                        onStartCall(cust.linkedChatId ?: "ch_general", false, CallChannel.WHATSAPP_VOIP)
                                    }) {
                                        Icon(Icons.Rounded.Call, "Quick Call", tint = Color(0xFF25D366))
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ChannelAvailabilityChips(customer = cust)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AssistChip(onClick = { onSelectCustomer(cust.id); activeModule = 1 }, label = { Text("WA", fontSize = 11.sp) })
                                        AssistChip(onClick = { onSelectCustomer(cust.id); activeModule = 2 }, label = { Text("IG", fontSize = 11.sp) })
                                        AssistChip(onClick = { onSelectCustomer(cust.id); activeModule = 3 }, label = { Text("TG", fontSize = 11.sp) })
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        CustomerSelectorStrip(state.customers, selectedCustomer?.id, onSelectCustomer)
                        Spacer(modifier = Modifier.height(10.dp))
                        WhatsAppCrmSection(
                            customer = selectedCustomer,
                            state = state,
                            onEditPhone = onEditPhone,
                            onToggleOptIn = onToggleOptIn,
                            onReset24hWindow = onReset24hWindow,
                            onSendWhatsApp = onSendWhatsApp,
                            onRetryFailed = onRetryFailed,
                            onStartCall = onStartCall,
                            onOpenLightbox = onOpenLightbox,
                            onToast = onToast
                        )
                    }
                }
                2 -> {
                    item {
                        InstagramCrmSection(
                            customer = selectedCustomer,
                            allCustomers = state.customers,
                            rules = state.commentToDmRules,
                            onSelectCustomer = onSelectCustomer,
                            onMoveBucket = onMoveBucket,
                            onUpdateHandle = onUpdateIgHandle,
                            onSendOrStageDm = onSendOrStageIgDm,
                            onToggleRule = onToggleRule,
                            onAddRule = onAddRule,
                            onOpenLightbox = onOpenLightbox,
                            onToast = onToast
                        )
                    }
                }
                3 -> {
                    item {
                        CustomerSelectorStrip(state.customers, selectedCustomer?.id, onSelectCustomer)
                        Spacer(modifier = Modifier.height(10.dp))
                        TelegramCrmSection(
                            customer = selectedCustomer,
                            state = state,
                            onUpdateTarget = onUpdateTgTarget,
                            onSelectTopic = onSelectTgTopic,
                            onSendTelegram = onSendTelegram,
                            onPingWebhook = onPingWebhook,
                            onOpenLightbox = onOpenLightbox,
                            onToast = onToast,
                            onOpenBotFather = onOpenBotFather
                        )
                    }
                }
                else -> {
                    // Offline Sync Queue & Simulate Offline Toggle
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, if (state.settings.simulateOffline) palette.warning else palette.hairlineBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(strings.offlineQueueTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                        Text("${state.offlineQueue.size} pending message(s)", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(strings.simulateOffline, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                        Switch(
                                            checked = state.settings.simulateOffline,
                                            onCheckedChange = { onToggleSimulateOffline() },
                                            modifier = Modifier.testTag("simulate_offline_switch")
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onSyncOfflineQueue,
                                        enabled = state.offlineQueue.isNotEmpty(),
                                        modifier = Modifier.weight(1f).testTag("sync_offline_queue_button")
                                    ) {
                                        Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.syncNow)
                                    }
                                    OutlinedButton(onClick = { onExportData("AUDIT", "CSV") }) {
                                        Text(strings.exportCsv)
                                    }
                                    OutlinedButton(onClick = { onExportData("AUDIT", "JSON") }) {
                                        Text(strings.exportJson)
                                    }
                                }
                            }
                        }
                    }

                    if (state.offlineQueue.isNotEmpty()) {
                        items(state.offlineQueue, key = { it.id }) { q ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.warning.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, palette.warning.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${q.channel.shortBadge} • ${q.previewText}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                        Text("${q.createdAtIst} • ${q.lastError ?: strings.queuedOffline}", style = MaterialTheme.typography.labelSmall, color = palette.warning)
                                    }
                                    TextButton(onClick = { onRetryFailed(q.messageId) }) {
                                        Text(strings.retry)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("${strings.auditTrailTitle} (${state.auditLogs.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                    }
                    items(state.auditLogs.take(40), key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${log.channel} • ${log.actionType}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                                    Text(log.status, style = MaterialTheme.typography.labelSmall, color = if (log.status == "FAILED") palette.danger else palette.success)
                                }
                                Text("${log.oldValue} -> ${log.newValue}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                Text(
                                    text = "${log.actorName} • ${log.istTimestamp} / ${log.utcTimestamp}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 10.sp),
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCustomerModal) {
        var name by remember { mutableStateOf("") }
        var company by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var ig by remember { mutableStateOf("") }
        var tg by remember { mutableStateOf("") }
        var tags by remember { mutableStateOf("Lead") }
        var photoUri by remember { mutableStateOf<String?>(null) }
        var showPhotoEditor by remember { mutableStateOf(false) }

        Dialog(onDismissRequest = { showAddCustomerModal = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.hairlineBorder)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Link / Merge Omnichannel Customer", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PhotoAvatar(
                            photoUrl = photoUri,
                            name = name.ifBlank { "C" },
                            accentColor = palette.primary,
                            size = 46.dp,
                            onClick = { showPhotoEditor = true }
                        )
                        OutlinedButton(onClick = { showPhotoEditor = true }) {
                            Icon(Icons.Rounded.AddAPhoto, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (photoUri == null) "Add Photo" else "Edit Photo")
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name*") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ChatLine Phone (+91 / 10-digit)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = ig, onValueChange = { ig = it }, label = { Text("Snapgram @handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tg, onValueChange = { tg = it }, label = { Text("Skygram @handle / chat_id") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = tags, onValueChange = { tags = it }, label = { Text("Tags (comma separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showAddCustomerModal = false }) { Text(strings.cancel) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onLinkOrAddCustomer(name, company, phone, ig, tg, tags, photoUri)
                                showAddCustomerModal = false
                            },
                            enabled = name.isNotBlank()
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }
        }

        if (showPhotoEditor) {
            com.example.ui.components.PhotoAddAndEditModal(
                title = "Customer Photo",
                initialUriString = photoUri,
                onDismiss = { showPhotoEditor = false },
                onApplyPhoto = { uri ->
                    photoUri = uri
                    showPhotoEditor = false
                }
            )
        }
    }
}

@Composable
private fun CustomerSelectorStrip(
    customers: List<UnifiedCustomer>,
    selectedId: String?,
    onSelect: (String) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(customers, key = { it.id }) { cust ->
            FilterChip(
                selected = cust.id == selectedId,
                onClick = { onSelect(cust.id) },
                label = { Text(cust.displayName) }
            )
        }
    }
}
