package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import com.example.model.*
import com.example.ui.components.ChannelAvailabilityChips
import com.example.ui.components.LightboxPhotoItem
import com.example.ui.components.PhotoAvatar
import com.example.ui.components.SevenStateActionButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.utils.LocalAppStrings
import com.example.utils.PhoneAndValidationUtils
import com.example.viewmodel.WorkspaceUiState
import kotlinx.coroutines.delay

@Composable
fun WhatsAppCrmSection(
    customer: UnifiedCustomer?,
    state: WorkspaceUiState,
    onEditPhone: (String, String, String) -> Unit,
    onToggleOptIn: (String) -> Unit,
    onReset24hWindow: (String) -> Unit,
    onSendWhatsApp: (String, String, WhatsAppTemplate?, Boolean) -> Boolean,
    onRetryFailed: (String) -> Unit,
    onStartCall: (String, Boolean, CallChannel) -> Unit,
    onOpenLightbox: (LightboxPhotoItem) -> Unit,
    onToast: (String, String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    if (customer == null) {
        Text(strings.noResultsEmpty, color = palette.textMuted)
        return
    }

    var draft by remember(customer.id) { mutableStateOf("") }
    var selectedTemplate by remember(customer.id) { mutableStateOf<WhatsAppTemplate?>(null) }
    var var1 by remember(customer.id) { mutableStateOf(customer.displayName) }
    var var2 by remember(customer.id) { mutableStateOf("ORD-4092") }
    var showEditPhoneDialog by remember { mutableStateOf(false) }
    var simulateNextFail by remember { mutableStateOf(false) }
    var sendButtonState by remember(customer.id) { mutableStateOf(ButtonUiState.IDLE) }

    // Live 1-second countdown ticker for 24-Hour Service Window
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(customer.id, customer.lastInboundAtMillis) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val remainingMs = ((customer.lastInboundAtMillis + 24 * 3_600_000L) - nowMillis).coerceAtLeast(0L)
    val isWindowOpen = remainingMs > 0L
    val remHours = (remainingMs / 3_600_000L).toInt()
    val remMins = ((remainingMs % 3_600_000L) / 60_000L).toInt()
    val remSecs = ((remainingMs % 60_000L) / 1000L).toInt()
    val countdownLabel = String.format("%02d:%02d:%02d", remHours, remMins, remSecs)

    val primaryPhone = customer.phones.firstOrNull()?.e164.orEmpty()
    val normPhone = remember(primaryPhone) { PhoneAndValidationUtils.normalizePhone(primaryPhone) }

    val waMessages = remember(state.messages, customer.linkedChatId) {
        state.messages.filter {
            !it.deletedForMe &&
                (it.channel == ChannelType.WHATSAPP || it.chatId == customer.linkedChatId)
        }.takeLast(6).reversed()
    }

    val renderedTemplateText = remember(selectedTemplate, var1, var2) {
        selectedTemplate?.bodyPattern
            ?.replace("{{1}}", var1.trim())
            ?.replace("{{2}}", var2.trim())
            .orEmpty()
    }

    val effectiveBody = if (!isWindowOpen || selectedTemplate != null) renderedTemplateText else draft
    val canSendReason: String? = when {
        !normPhone.isValid -> strings.disabledValidPhoneHint
        !isWindowOpen && selectedTemplate == null -> strings.windowExpiredLock
        selectedTemplate != null && selectedTemplate?.category == "MARKETING" && !customer.optIn.whatsapp -> strings.disabledOptInHint
        effectiveBody.isBlank() -> strings.disabledMessageEmptyHint
        else -> null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Customer Header + Phone Normalization + 24h Window Countdown
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PhotoAvatar(
                        photoUrl = customer.primaryPhotoUrl,
                        name = customer.displayName,
                        accentColor = Color(0xFF25D366),
                        size = 50.dp,
                        isOnline = isWindowOpen,
                        onClick = {
                            onOpenLightbox(
                                LightboxPhotoItem(
                                    title = customer.displayName,
                                    photoUrl = customer.primaryPhotoUrl,
                                    fallbackName = customer.displayName
                                )
                            )
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(customer.displayName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Text(
                            text = if (normPhone.isValid) normPhone.formattedPreview else "No verified ChatLine number",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (normPhone.isValid) Color(0xFF25D366) else palette.danger
                        )
                    }
                    IconButton(onClick = {
                        if (normPhone.isValid) {
                            clipboard.setText(AnnotatedString(normPhone.e164))
                            onToast(strings.copied, normPhone.e164)
                        }
                    }) {
                        Icon(Icons.Rounded.ContentCopy, strings.copy, tint = palette.textSecondary)
                    }
                    IconButton(onClick = { showEditPhoneDialog = true }, modifier = Modifier.testTag("edit_phone_button")) {
                        Icon(Icons.Rounded.Edit, strings.editPhone, tint = palette.primary)
                    }
                }

                // 24h Service Window Badge & Opt-in Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = (if (isWindowOpen) palette.success else palette.danger).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, if (isWindowOpen) palette.success else palette.danger)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, null, tint = if (isWindowOpen) palette.success else palette.danger, modifier = Modifier.size(15.dp))
                            Text(
                                text = "${strings.serviceWindow24h}: $countdownLabel",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                color = if (isWindowOpen) palette.success else palette.danger
                            )
                        }
                    }

                    TextButton(onClick = { onReset24hWindow(customer.id) }) {
                        Text(if (isWindowOpen) "Refresh 24h" else "Simulate Inbound", fontSize = 11.sp)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.optInConsent, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        Text(
                            text = if (customer.optIn.whatsapp) "${customer.optIn.source} • ${customer.optIn.timestampLabel}" else "Opt-in OFF (marketing blocked)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                    Switch(
                        checked = customer.optIn.whatsapp,
                        onCheckedChange = { onToggleOptIn(customer.id) }
                    )
                }

                // Quick Actions: Open wa.me, Voice Call, Video Call
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val url = PhoneAndValidationUtils.buildWaMeUrl(primaryPhone, effectiveBody)
                            if (url != null) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    onToast("ChatLine", "Opened ChatLine direct link")
                                }.onFailure {
                                    clipboard.setText(AnnotatedString(url))
                                    onToast(strings.copied, url)
                                }
                            }
                        },
                        enabled = normPhone.isValid,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.openChatLine, maxLines = 1, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            com.example.ui.components.launchRealIndianCall(context, primaryPhone, onToast)
                        },
                        enabled = normPhone.isValid,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PhoneForwarded, "Real Phone Call", tint = Color(0xFF25D366), modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = { onStartCall(customer.linkedChatId ?: "ch_general", false, CallChannel.WHATSAPP_VOIP) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Call, "VoIP Call", tint = Color(0xFF25D366), modifier = Modifier.size(18.dp))
                    }
                    OutlinedButton(
                        onClick = { onStartCall(customer.linkedChatId ?: "ch_general", true, CallChannel.WHATSAPP_VOIP) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Videocam, "Video Call", tint = palette.primary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Template Selector & Variable Preview Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(
                1.dp,
                if (!isWindowOpen && selectedTemplate == null) palette.warning else palette.hairlineBorder
            )
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.templateSelector, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                if (!isWindowOpen) {
                    Text(strings.windowExpiredLock, style = MaterialTheme.typography.labelSmall, color = palette.warning)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTemplate == null,
                            onClick = { selectedTemplate = null },
                            label = { Text("Freeform") },
                            enabled = isWindowOpen
                        )
                    }
                    items(state.waTemplates, key = { it.id }) { tpl ->
                        FilterChip(
                            selected = selectedTemplate?.id == tpl.id,
                            onClick = { selectedTemplate = tpl },
                            label = { Text("${tpl.name} (${tpl.category})") }
                        )
                    }
                }

                if (selectedTemplate != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = var1,
                            onValueChange = { var1 = it },
                            label = { Text("{{1}} Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = var2,
                            onValueChange = { var2 = it },
                            label = { Text("{{2}} Ref") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    // Template Preview Card WITH Contact Header Photo
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PhotoAvatar(
                                photoUrl = selectedTemplate?.headerPhotoUrl ?: customer.primaryPhotoUrl,
                                name = customer.displayName,
                                accentColor = Color(0xFF25D366),
                                size = 40.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(selectedTemplate?.name.orEmpty(), style = MaterialTheme.typography.labelSmall, color = Color(0xFF25D366))
                                Text(renderedTemplateText, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it; sendButtonState = ButtonUiState.IDLE },
                        label = { Text(strings.typeMessagePlaceholder) },
                        enabled = isWindowOpen,
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("wa_composer_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Simulate network error", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    Switch(checked = simulateNextFail, onCheckedChange = { simulateNextFail = it })
                }

                val computedButtonState = when {
                    canSendReason != null -> ButtonUiState.DISABLED
                    else -> sendButtonState
                }
                SevenStateActionButton(
                    label = strings.send,
                    icon = Icons.AutoMirrored.Rounded.Send,
                    state = computedButtonState,
                    disabledReason = canSendReason,
                    errorText = if (sendButtonState == ButtonUiState.ERROR) "WA_131026: Gateway timeout" else null,
                    accentColor = Color(0xFF25D366),
                    onClick = {
                        val ok = onSendWhatsApp(customer.id, effectiveBody, selectedTemplate, simulateNextFail)
                        sendButtonState = if (ok) ButtonUiState.SUCCESS else ButtonUiState.ERROR
                        if (ok && selectedTemplate == null) draft = ""
                    },
                    onRetry = {
                        simulateNextFail = false
                        val ok = onSendWhatsApp(customer.id, effectiveBody, selectedTemplate, false)
                        sendButtonState = if (ok) ButtonUiState.SUCCESS else ButtonUiState.ERROR
                    },
                    testTag = "wa_send_button"
                )
            }
        }

        // Recent WhatsApp Dispatches with Ticks / Failed Retry
        waMessages.forEach { msg ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, if (msg.isFailed) palette.danger else palette.hairlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(msg.text.ifBlank { "Media" }, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        Text(
                            text = when {
                                msg.isFailed -> "${msg.errorCode ?: "ERR"} • Retry #${msg.retryCount}"
                                msg.isQueuedOffline -> strings.queuedOffline
                                else -> "${msg.timestampLabel} • ${msg.deliveryStatus.name}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                msg.isFailed -> palette.danger
                                msg.isQueuedOffline -> palette.warning
                                else -> palette.textMuted
                            }
                        )
                    }
                    if (msg.isFailed || msg.isQueuedOffline) {
                        Button(
                            onClick = { onRetryFailed(msg.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(strings.retry, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (showEditPhoneDialog) {
        var phoneInput by remember { mutableStateOf(primaryPhone) }
        var reason by remember { mutableStateOf("Updated verified customer line") }
        val previewNorm = remember(phoneInput) { PhoneAndValidationUtils.normalizePhone(phoneInput) }

        Dialog(onDismissRequest = { showEditPhoneDialog = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.hairlineBorder)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.editPhone, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Text("Old: ${primaryPhone.ifBlank { "None" }}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("+91 or 10-digit Indian phone") },
                        singleLine = true,
                        isError = !previewNorm.isValid && phoneInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_phone_input")
                    )
                    Text(
                        text = if (previewNorm.isValid) "Normalized: ${previewNorm.formattedPreview}" else (previewNorm.errorReason ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (previewNorm.isValid) palette.success else palette.danger
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Audit Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showEditPhoneDialog = false }) { Text(strings.cancel) }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                onEditPhone(customer.id, phoneInput, reason)
                                showEditPhoneDialog = false
                            },
                            enabled = previewNorm.isValid && reason.isNotBlank()
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InstagramCrmSection(
    customer: UnifiedCustomer?,
    allCustomers: List<UnifiedCustomer>,
    rules: List<CommentToDmRule>,
    onSelectCustomer: (String) -> Unit,
    onMoveBucket: (String, InstagramBucket) -> Unit,
    onUpdateHandle: (String, String) -> Boolean,
    onSendOrStageDm: (String, String, Boolean, String?) -> Unit,
    onToggleRule: (String) -> Unit,
    onAddRule: (String, String) -> Unit,
    onOpenLightbox: (LightboxPhotoItem) -> Unit,
    onToast: (String, String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var selectedBucket by remember { mutableStateOf(InstagramBucket.PRIMARY) }
    var dmText by remember { mutableStateOf("") }
    var aspectMode by remember { mutableStateOf("4:5") }
    var showHandoffModal by remember { mutableStateOf(false) }
    var newRuleKw by remember { mutableStateOf("") }
    var newRuleTpl by remember { mutableStateOf("") }
    var editingHandle by remember(customer?.id) { mutableStateOf(customer?.instagram?.handle.orEmpty()) }
    val handleCheck = remember(editingHandle) { PhoneAndValidationUtils.normalizeInstagramHandle(editingHandle) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Bucket Tabs with Live Unread Counters
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(InstagramBucket.entries) { bucket ->
                val unread = allCustomers.sumOf {
                    if (it.instagram?.bucket == bucket) it.instagram.unreadCount else 0
                }
                val label = when (bucket) {
                    InstagramBucket.PRIMARY -> strings.igPrimary
                    InstagramBucket.GENERAL -> strings.igGeneral
                    InstagramBucket.REQUESTS -> strings.igRequests
                    InstagramBucket.ARCHIVED -> strings.igArchived
                }
                FilterChip(
                    selected = selectedBucket == bucket,
                    onClick = { selectedBucket = bucket },
                    label = { Text(if (unread > 0) "$label ($unread)" else label) }
                )
            }
        }

        val bucketCustomers = allCustomers.filter { it.instagram != null && it.instagram.bucket == selectedBucket }
        if (bucketCustomers.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(bucketCustomers, key = { it.id }) { cust ->
                    FilterChip(
                        selected = cust.id == customer?.id,
                        onClick = { onSelectCustomer(cust.id) },
                        label = { Text("@${cust.instagram?.handle.orEmpty()}") }
                    )
                }
            }
        }

        if (customer != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, Color(0xFFE1306C).copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PhotoAvatar(
                            photoUrl = customer.instagram?.avatarUrl ?: customer.primaryPhotoUrl,
                            name = customer.displayName,
                            accentColor = Color(0xFFE1306C),
                            size = 52.dp,
                            hasActiveStory = customer.instagram?.hasActiveStory == true,
                            onClick = {
                                onOpenLightbox(
                                    LightboxPhotoItem(
                                        title = "@${customer.instagram?.handle ?: customer.displayName}",
                                        photoUrl = customer.instagram?.avatarUrl ?: customer.primaryPhotoUrl,
                                        fallbackName = customer.displayName
                                    )
                                )
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("@${customer.instagram?.handle ?: "not_set"}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                if (customer.instagram?.isVerified == true) {
                                    Icon(Icons.Rounded.Verified, "Verified", tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = "${customer.instagram?.accountType?.label ?: "Business"} • ${customer.instagram?.followerCount ?: 0} followers",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                            Text(
                                text = customer.instagram?.bioSnippet.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = {
                            val handle = "@${customer.instagram?.handle.orEmpty()}"
                            clipboard.setText(AnnotatedString(handle))
                            onToast(strings.copied, handle)
                        }) {
                            Icon(Icons.Rounded.ContentCopy, strings.copy, tint = palette.textSecondary)
                        }
                    }

                    // Handle Normalizer Input
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editingHandle,
                            onValueChange = { editingHandle = it },
                            label = { Text("Snapgram @handle") },
                            singleLine = true,
                            isError = !handleCheck.isValid && editingHandle.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onUpdateHandle(customer.id, editingHandle) },
                            enabled = handleCheck.isValid
                        ) {
                            Text(strings.save)
                        }
                    }
                    if (!handleCheck.isValid && editingHandle.isNotBlank()) {
                        Text(handleCheck.errorReason.orEmpty(), style = MaterialTheme.typography.labelSmall, color = palette.danger)
                    }

                    // Story Reply Context Card & Carousel Aspect Ratio Selector
                    if (customer.instagram?.hasActiveStory == true) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, Color(0xFFD62976).copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PhotoAvatar(
                                    photoUrl = customer.primaryPhotoUrl,
                                    name = customer.displayName,
                                    accentColor = Color(0xFFD62976),
                                    size = 38.dp,
                                    hasActiveStory = true
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.igStoryReply, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color(0xFFE1306C))
                                    Text("Replying to @${customer.instagram.handle}'s active 24h story", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                }
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Media Aspect:", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        listOf("1:1", "4:5", "9:16").forEach { ratio ->
                            FilterChip(selected = aspectMode == ratio, onClick = { aspectMode = ratio }, label = { Text(ratio) })
                        }
                    }

                    OutlinedTextField(
                        value = dmText,
                        onValueChange = { dmText = it },
                        label = { Text("Snapgram DM / Manual Handoff Caption") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                onSendOrStageDm(customer.id, dmText, false, strings.igStoryReply)
                                dmText = ""
                            },
                            enabled = dmText.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE1306C), contentColor = Color.White),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.igSendDm)
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(dmText))
                                onSendOrStageDm(customer.id, dmText, true, null)
                                showHandoffModal = true
                            },
                            enabled = dmText.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("3-Step Handoff", maxLines = 1)
                        }
                    }

                    // Bucket Quick Move
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(InstagramBucket.entries) { targetBucket ->
                            if (targetBucket != customer.instagram?.bucket) {
                                AssistChip(
                                    onClick = { onMoveBucket(customer.id, targetBucket) },
                                    label = { Text("Move -> ${targetBucket.label}") }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Comment-to-DM Automation Rules
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.igCommentToDm, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                rules.forEach { rule ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keyword: ${rule.keyword}", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                            Text(rule.replyTemplate, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 2)
                            Text("Cooldown: ${rule.cooldownMinutes}m • Limit: ${rule.triggeredThisHour}/${rule.maxPerHour}/hr", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                        Switch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule.id) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newRuleKw, onValueChange = { newRuleKw = it }, label = { Text("Keyword") }, singleLine = true, modifier = Modifier.weight(0.35f))
                    OutlinedTextField(value = newRuleTpl, onValueChange = { newRuleTpl = it }, label = { Text("Auto-DM Reply") }, singleLine = true, modifier = Modifier.weight(0.65f))
                }
                Button(
                    onClick = {
                        onAddRule(newRuleKw, newRuleTpl)
                        newRuleKw = ""
                        newRuleTpl = ""
                    },
                    enabled = newRuleKw.isNotBlank() && newRuleTpl.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+ ${strings.igCommentToDm}")
                }
            }
        }
    }

    if (showHandoffModal && customer?.instagram != null) {
        AlertDialog(
            onDismissRequest = { showHandoffModal = false },
            containerColor = palette.surface,
            title = { Text("Snapgram Manual DM Handoff", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("1. Photo validated ($aspectMode aspect ratio ready)", color = palette.success)
                    Text("2. Caption copied to clipboard", color = palette.success)
                    Text("3. Paste directly in @${customer.instagram.handle} SG DM (Not marked 'Sent' until pasted)", color = palette.textSecondary)
                }
            },
            confirmButton = {
                Button(onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://dharm.app/snapgram/${customer.instagram.handle}")))
                    }
                    showHandoffModal = false
                }) {
                    Text("Open Snapgram")
                }
            },
            dismissButton = {
                TextButton(onClick = { showHandoffModal = false }) { Text(strings.close) }
            }
        )
    }
}

@Composable
fun TelegramCrmSection(
    customer: UnifiedCustomer?,
    state: WorkspaceUiState,
    onUpdateTarget: (String, String) -> Boolean,
    onSelectTopic: (String, Int) -> Unit,
    onSendTelegram: (String, String, Int, Boolean, Boolean, Int) -> Boolean,
    onPingWebhook: () -> Unit,
    onOpenLightbox: (LightboxPhotoItem) -> Unit,
    onToast: (String, String) -> Unit,
    onOpenBotFather: () -> Unit = {}
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    if (customer == null) return

    var targetInput by remember(customer.id) { mutableStateOf(customer.telegram?.handle ?: customer.telegram?.chatId?.toString().orEmpty()) }
    val targetRes = remember(targetInput) { PhoneAndValidationUtils.resolveTelegramTarget(targetInput) }
    var tgText by remember(customer.id) { mutableStateOf("") }
    var silent by remember(customer.id) { mutableStateOf(false) }
    var spoiler by remember(customer.id) { mutableStateOf(false) }
    var albumCount by remember(customer.id) { mutableIntStateOf(0) }
    val topics = customer.telegram?.forumTopics?.ifEmpty {
        listOf(ForumTopic(1, "General", "💬"))
    } ?: listOf(ForumTopic(1, "General", "💬"))
    val activeTopicId = customer.telegram?.activeTopicId ?: 1

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Webhook & Masked Secrets Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, Color(0xFF229ED9).copy(alpha = 0.45f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (state.telegramWebhook.isHealthy) palette.success else palette.danger)
                        )
                        Text(strings.tgWebhookHealth, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    }
                    OutlinedButton(onClick = onPingWebhook) {
                        Text("Ping", fontSize = 12.sp)
                    }
                }
                Text(
                    text = "${state.telegramWebhook.botHandle} • ${state.telegramWebhook.lastPingLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
                Text(
                    text = "Bot Token: ${state.telegramWebhook.maskedBotToken}  |  Webhook Secret: ${state.telegramWebhook.maskedWebhookSecret}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = palette.textMuted
                )
                OutlinedButton(
                    onClick = onOpenBotFather,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("open_botfather_button")
                ) {
                    Icon(Icons.Rounded.SmartToy, null, tint = Color(0xFF229ED9), modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open @BotFather, Mini Apps & Games (${state.skygramBots.size})")
                }
            }
        }

        // Target Resolver + Forum Topics + Spoiler/Silent Composer
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = palette.surfaceElevated,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PhotoAvatar(
                        photoUrl = customer.telegram?.avatarUrl ?: customer.primaryPhotoUrl,
                        name = customer.displayName,
                        accentColor = Color(0xFF229ED9),
                        size = 48.dp,
                        onClick = {
                            onOpenLightbox(
                                LightboxPhotoItem(
                                    title = customer.telegram?.handle ?: customer.displayName,
                                    photoUrl = customer.telegram?.avatarUrl ?: customer.primaryPhotoUrl,
                                    fallbackName = customer.displayName
                                )
                            )
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(customer.displayName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Text(
                            text = "${customer.telegram?.entityType?.label ?: "User"} • chat_id: ${customer.telegram?.chatId ?: 0L}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = Color(0xFF229ED9)
                        )
                    }
                    IconButton(onClick = {
                        val link = "https://dharm.app/skygram/${customer.telegram?.handle?.removePrefix("@").orEmpty()}"
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
                            .onFailure { clipboard.setText(AnnotatedString(link)); onToast(strings.copied, link) }
                    }) {
                        Icon(Icons.Rounded.OpenInNew, "Open Skygram Link", tint = Color(0xFF229ED9))
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetInput,
                        onValueChange = { targetInput = it },
                        label = { Text("@handle or -100... chat_id") },
                        singleLine = true,
                        isError = !targetRes.isValid && targetInput.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onUpdateTarget(customer.id, targetInput) },
                        enabled = targetRes.isValid
                    ) {
                        Text(strings.save)
                    }
                }
                Text(
                    text = if (targetRes.isValid) "Detected: ${targetRes.kind.label} (${targetRes.normalizedTarget})" else (targetRes.warning ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (targetRes.isValid) palette.success else palette.danger
                )

                // Forum Topic Selector
                Text(strings.tgForumTopic, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(topics, key = { it.threadTopicId }) { topic ->
                        FilterChip(
                            selected = activeTopicId == topic.threadTopicId,
                            onClick = { onSelectTopic(customer.id, topic.threadTopicId) },
                            label = { Text("${topic.emoji} ${topic.title}") }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = silent,
                        onClick = { silent = !silent },
                        label = { Text(strings.tgSilentSend) },
                        leadingIcon = { Icon(Icons.Rounded.NotificationsOff, null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = spoiler,
                        onClick = { spoiler = !spoiler },
                        label = { Text(strings.tgSpoilerBlur) },
                        leadingIcon = { Icon(Icons.Rounded.BlurOn, null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = albumCount > 0,
                        onClick = { albumCount = (albumCount + 1) % 5 },
                        label = { Text(if (albumCount > 0) "Album ($albumCount)" else "+ Album") }
                    )
                }

                OutlinedTextField(
                    value = tgText,
                    onValueChange = { tgText = it },
                    label = { Text(strings.typeMessagePlaceholder) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                SevenStateActionButton(
                    label = strings.send,
                    icon = Icons.AutoMirrored.Rounded.Send,
                    state = if (tgText.isBlank() && albumCount == 0) ButtonUiState.DISABLED else ButtonUiState.IDLE,
                    disabledReason = if (tgText.isBlank() && albumCount == 0) strings.disabledMessageEmptyHint else null,
                    accentColor = Color(0xFF229ED9),
                    onClick = {
                        if (onSendTelegram(customer.id, tgText, activeTopicId, silent, spoiler, albumCount)) {
                            tgText = ""
                            albumCount = 0
                        }
                    },
                    testTag = "tg_send_button"
                )
            }
        }
    }
}
