package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.model.*
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.breathingPulse
import com.example.ui.theme.smoothEntrance
import com.example.utils.SecurityUtils
import com.example.viewmodel.WorkspaceUiState

@Composable
fun SecurityAndPrivacyCenterCard(
    state: WorkspaceUiState,
    onUpdateSettings: ((WorkspaceSettings) -> WorkspaceSettings) -> Unit,
    onUpdateTwoStep: (enabled: Boolean, pin6: String, recoveryEmail: String) -> Unit,
    onLockAppNow: () -> Unit,
    onRevokeSession: (String) -> Unit,
    onLogoutOtherSessions: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val s = state.settings
    var showTwoStepEditor by remember { mutableStateOf(false) }
    var twoStepPinDraft by remember { mutableStateOf("") }
    var recoveryEmailDraft by remember(s.twoStepRecoveryEmail) { mutableStateOf(s.twoStepRecoveryEmail) }

    val score = remember(
        s.appLockEnabled,
        s.twoStepEnabled,
        s.screenshotBlockingGlobal,
        s.securityNotificationsEnabled,
        s.silenceUnknownCallers,
        s.protectCallIpEnabled,
        s.linkSafetyShieldEnabled
    ) {
        SecurityUtils.computeSecurityScore(
            appLockEnabled = s.appLockEnabled,
            twoStepEnabled = s.twoStepEnabled,
            screenshotBlockingGlobal = s.screenshotBlockingGlobal,
            securityNotifications = s.securityNotificationsEnabled,
            silenceUnknownCallers = s.silenceUnknownCallers,
            protectCallIp = s.protectCallIpEnabled,
            linkSafetyEnabled = s.linkSafetyShieldEnabled
        )
    }

    val animatedScoreProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = score / 100f,
        animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.75f, stiffness = 200f),
        label = "security_score_anim"
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth().smoothEntrance(delayMs = 40).testTag("security_center_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .breathingPulse(enabled = score >= 70, minScale = 0.96f, maxScale = 1.05f, durationMs = 2000)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = palette.primary, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Security & Privacy Center",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Protection Score: $score% • WhatsApp & Signal-grade safeguards",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (score >= 70) palette.success else palette.warning
                    )
                }
                FilledTonalButton(
                    onClick = onLockAppNow,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("lock_app_now_button")
                ) {
                    Icon(Icons.Rounded.Lock, null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Lock Now", fontSize = 11.sp, maxLines = 1)
                }
            }

            LinearProgressIndicator(
                progress = { animatedScoreProgress },
                color = if (score >= 70) palette.success else if (score >= 40) palette.warning else palette.danger,
                trackColor = palette.surfaceHighest,
                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(100.dp))
            )

            // 7-Level Security Architecture Matrix (App Store / Google Play Ready)
            val isGoogleSignedIn = remember {
                runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser != null }.getOrDefault(false)
            }
            val levels = listOf(
                Triple("L1", "Google OAuth Identity", isGoogleSignedIn),
                Triple("L2", "Salted App Lock PIN + Lockout", s.appLockEnabled),
                Triple("L3", "Two-Step 6-Digit 2FA PIN", s.twoStepEnabled),
                Triple("L4", "Isolated Private Vault Gate", s.strictVerificationGateEnabled || s.appLockEnabled),
                Triple("L5", "60-Digit E2E Safety Codes", s.securityNotificationsEnabled),
                Triple("L6", "FLAG_SECURE & Call IP Shield", s.screenshotBlockingGlobal && s.protectCallIpEnabled),
                Triple("L7", "App Check & Active Sessions", state.linkedSessions.isNotEmpty() && s.linkSafetyShieldEnabled)
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.32f)),
                modifier = Modifier.fillMaxWidth().testTag("seven_level_security_matrix")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "7-Level Security Shield",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.secondary
                        )
                        Text(
                            "${levels.count { it.third }}/7 Active",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                            color = palette.primary
                        )
                    }
                    levels.forEach { (code, label, active) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = (if (active) palette.success else palette.warning).copy(alpha = 0.18f)
                            ) {
                                Text(
                                    code,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = if (active) palette.success else palette.warning,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(label, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (active) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                                contentDescription = if (active) "Active" else "Pending",
                                tint = if (active) palette.success else palette.textMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            // Two-Step Verification (2FA)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.hairlineBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Two-Step Verification (6-Digit PIN)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (s.twoStepEnabled) "Active • Extra PIN required on unlock" else "Add a 6-digit PIN + optional recovery email",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (s.twoStepEnabled) palette.success else palette.textMuted
                            )
                        }
                        OutlinedButton(
                            onClick = { showTwoStepEditor = !showTwoStepEditor },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("two_step_manage_button")
                        ) {
                            Text(if (showTwoStepEditor) "Hide" else if (s.twoStepEnabled) "Manage" else "Enable", fontSize = 11.sp)
                        }
                    }

                    if (showTwoStepEditor) {
                        OutlinedTextField(
                            value = twoStepPinDraft,
                            onValueChange = { raw -> twoStepPinDraft = raw.filter(Char::isDigit).take(6) },
                            label = { Text(if (s.twoStepEnabled) "New 6-digit PIN (optional)" else "Set 6-digit PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("two_step_pin_input")
                        )
                        OutlinedTextField(
                            value = recoveryEmailDraft,
                            onValueChange = { recoveryEmailDraft = it },
                            label = { Text("Recovery email (optional)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth().testTag("two_step_email_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onUpdateTwoStep(true, twoStepPinDraft, recoveryEmailDraft)
                                    twoStepPinDraft = ""
                                    showTwoStepEditor = false
                                },
                                enabled = twoStepPinDraft.length == 6 || (s.twoStepEnabled && twoStepPinDraft.isEmpty()),
                                modifier = Modifier.weight(1f).testTag("two_step_save_button")
                            ) { Text(if (s.twoStepEnabled) "Save Changes" else "Enable 2-Step") }
                            if (s.twoStepEnabled) {
                                OutlinedButton(
                                    onClick = {
                                        onUpdateTwoStep(false, "", "")
                                        twoStepPinDraft = ""
                                        showTwoStepEditor = false
                                    },
                                    modifier = Modifier.testTag("two_step_disable_button")
                                ) { Text("Turn Off", color = palette.danger) }
                            }
                        }
                    }
                }
            }

            // Core Security Toggles
            SecuritySwitchLine("Screenshot Protection (Global)", "Block screenshots & screen recording app-wide", s.screenshotBlockingGlobal) { en ->
                onUpdateSettings { it.copy(screenshotBlockingGlobal = en) }
            }
            SecuritySwitchLine("Security Notifications", "Alert when a contact's E2E safety number changes", s.securityNotificationsEnabled) { en ->
                onUpdateSettings { it.copy(securityNotificationsEnabled = en) }
            }
            SecuritySwitchLine("Silence Unknown Callers", "Quietly log calls from unknown numbers", s.silenceUnknownCallers) { en ->
                onUpdateSettings { it.copy(silenceUnknownCallers = en) }
            }
            SecuritySwitchLine("Protect IP Address in Calls", "Relay calls to hide your direct IP address", s.protectCallIpEnabled) { en ->
                onUpdateSettings { it.copy(protectCallIpEnabled = en) }
            }
            SecuritySwitchLine("Disable Link Previews", "Stop automatic remote fetching for shared URLs", s.disableLinkPreviews) { en ->
                onUpdateSettings { it.copy(disableLinkPreviews = en) }
            }
            SecuritySwitchLine("Link Safety Shield", "Warn or block unsafe phishing & javascript: links", s.linkSafetyShieldEnabled) { en ->
                onUpdateSettings { it.copy(linkSafetyShieldEnabled = en) }
            }
            SecuritySwitchLine("Strict Verification Gate", "Require PIN + 2-Step / Google verification before entering locked or private spaces", s.strictVerificationGateEnabled) { en ->
                onUpdateSettings { it.copy(strictVerificationGateEnabled = en, appLockEnabled = if (en) true else it.appLockEnabled) }
            }

            // Auto-Lock Timeout
            HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
            Text("Auto-Lock Timeout", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(AutoLockTimeout.entries) { opt ->
                    FilterChip(
                        selected = s.autoLockTimeout == opt,
                        onClick = { onUpdateSettings { it.copy(autoLockTimeout = opt) } },
                        label = { Text(opt.label, fontSize = 11.sp) }
                    )
                }
            }

            // Default Disappearing Timer
            Text("Default Disappearing Messages", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(DisappearingMode.entries) { mode ->
                    FilterChip(
                        selected = s.defaultDisappearingMode == mode,
                        onClick = { onUpdateSettings { it.copy(defaultDisappearingMode = mode) } },
                        label = { Text(mode.label, fontSize = 11.sp) }
                    )
                }
            }

            // Who Can See My Info (WhatsApp Privacy)
            HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
            Text("Who Can See My Personal Info", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.secondary)
            PrivacyAudienceRow("Last Seen & Online", s.lastSeenPrivacy) { a -> onUpdateSettings { it.copy(lastSeenPrivacy = a) } }
            PrivacyAudienceRow("Profile Photo", s.profilePhotoPrivacy) { a -> onUpdateSettings { it.copy(profilePhotoPrivacy = a) } }
            PrivacyAudienceRow("About / Bio", s.aboutPrivacy) { a -> onUpdateSettings { it.copy(aboutPrivacy = a) } }
            PrivacyAudienceRow("Status & Stories", s.statusPrivacy) { a -> onUpdateSettings { it.copy(statusPrivacy = a) } }
            PrivacyAudienceRow("Group Invites", s.groupAddPrivacy) { a -> onUpdateSettings { it.copy(groupAddPrivacy = a) } }

            // Linked Devices / Sessions
            HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Linked Devices (${state.linkedSessions.size})", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                if (state.linkedSessions.any { !it.isCurrentDevice }) {
                    TextButton(onClick = onLogoutOtherSessions, modifier = Modifier.testTag("logout_other_devices_button")) {
                        Text("Log out others", color = palette.danger, fontSize = 12.sp)
                    }
                }
            }
            state.linkedSessions.forEach { sess ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (sess.isCurrentDevice) Icons.Rounded.PhoneAndroid else Icons.Rounded.Devices,
                            contentDescription = null,
                            tint = if (sess.isCurrentDevice) palette.success else palette.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = sess.deviceName + if (sess.isCurrentDevice) " (This device)" else "",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${sess.platform} • ${sess.lastActiveLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                        if (!sess.isCurrentDevice) {
                            TextButton(onClick = { onRevokeSession(sess.id) }) {
                                Text("Log out", color = palette.danger, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecuritySwitchLine(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalPulsePalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PrivacyAudienceRow(
    label: String,
    selected: PrivacyAudience,
    onSelect: (PrivacyAudience) -> Unit
) {
    val palette = LocalPulsePalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(PrivacyAudience.entries) { aud ->
                FilterChip(
                    selected = selected == aud,
                    onClick = { onSelect(aud) },
                    label = { Text(aud.label, fontSize = 11.sp) }
                )
            }
        }
    }
}

@Composable
fun SafetyNumberDialog(
    localUserId: String,
    peerId: String,
    peerName: String,
    isVerified: Boolean,
    onToggleVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val safetyNumber = remember(localUserId, peerId) { SecurityUtils.computeSafetyNumber(localUserId, peerId) }
    val cells = remember(localUserId, peerId) { SecurityUtils.computeFingerprintCells(localUserId, peerId) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, if (isVerified) palette.success else palette.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Verify Security Code",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close security code", tint = palette.textMuted)
                    }
                }
                Text(
                    text = "Compare this visual pattern or 60-digit number with $peerName to confirm end-to-end protection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    textAlign = TextAlign.Center
                )
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cols = 8
                        val cellW = size.width / cols
                        val cellH = size.height / cols
                        for (i in cells.indices) {
                            if (cells[i]) {
                                val r = i / cols
                                val c = i % cols
                                drawRect(
                                    color = Color(0xFF0A0F14),
                                    topLeft = Offset(c * cellW, r * cellH),
                                    size = Size(cellW * 0.92f, cellH * 0.92f)
                                )
                            }
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = safetyNumber,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp
                        ),
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Button(
                    onClick = onToggleVerified,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isVerified) palette.surfaceHighest else palette.success,
                        contentColor = if (isVerified) palette.textPrimary else Color(0xFF052E16)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("toggle_verify_safety_number")
                ) {
                    Icon(if (isVerified) Icons.Rounded.Verified else Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isVerified) "Verified ✓ (Tap to Unmark)" else "Mark as Verified")
                }
            }
        }
    }
}

@Composable
fun PermissionsAndPrivacyCenterCard() {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    var refreshKey by remember { mutableIntStateOf(0) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refreshKey++ }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refreshKey++ }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refreshKey++ }

    val cameraGranted = remember(refreshKey) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val micGranted = remember(refreshKey) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    val notifGranted = remember(refreshKey) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.hairlineBorder),
        modifier = Modifier.fillMaxWidth().testTag("permissions_center_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AdminPanelSettings, null, tint = palette.primary)
                    Column {
                        Text("Permissions Center", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Text("Zero broad storage access • Photo Picker only", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                }
                TextButton(onClick = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    runCatching { context.startActivity(intent) }
                }) {
                    Text("App Info", fontSize = 11.sp)
                }
            }

            PermissionStatusRow(
                icon = Icons.Rounded.CameraAlt,
                title = "Camera",
                subtitle = "Photos, snaps & QR/document scanner",
                granted = cameraGranted,
                onRequest = { cameraLauncher.launch(Manifest.permission.CAMERA) }
            )
            PermissionStatusRow(
                icon = Icons.Rounded.Mic,
                title = "Microphone",
                subtitle = "Voice notes & calls",
                granted = micGranted,
                onRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            )
            PermissionStatusRow(
                icon = Icons.Rounded.Notifications,
                title = "Notifications",
                subtitle = "Message & security alerts",
                granted = notifGranted,
                onRequest = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )
        }
    }
}

@Composable
fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    val palette = LocalPulsePalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, null, tint = if (granted) palette.success else palette.warning, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            }
            if (granted) {
                Surface(shape = RoundedCornerShape(100.dp), color = palette.success.copy(alpha = 0.16f)) {
                    Text(
                        "Allowed",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.success,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onRequest,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Allow", fontSize = 11.sp)
                }
            }
        }
    }
}
