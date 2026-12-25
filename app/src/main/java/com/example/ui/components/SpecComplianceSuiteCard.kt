package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WorkspaceSettings
import com.example.network.DecentralizedNetworkManager
import com.example.safety.*
import com.example.storage.SocialAppStorageManager
import com.example.ai.DharmAiPersona
import com.example.model.UniversalCatalog
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.DesignSpecs
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun SpecComplianceSuiteCard(
    settings: WorkspaceSettings,
    currentUserId: String,
    onSelectTheme: (AppThemeMode) -> Unit,
    onUpdateSettings: ((WorkspaceSettings) -> WorkspaceSettings) -> Unit,
    onShowToast: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0=Customize, 1=P2P, 2=Storage, 3=Safety/Admin, 4=Specs

    var netSnap by remember { mutableStateOf(DecentralizedNetworkManager.inspectNetwork(context)) }
    var turnDraft by rememberSaveable { mutableStateOf(netSnap.customTurnRelay) }
    var storageSnap by remember { mutableStateOf(SocialAppStorageManager.inspectInventory(context, currentUserId)) }
    var installedPackNames by remember {
        mutableStateOf(SocialAppStorageManager.listOfflinePacks(context).map { it.name }.toSet())
    }

    var scanDraft by rememberSaveable { mutableStateOf("") }
    var incidents by remember { mutableStateOf<List<ModerationIncident>>(emptyList()) }
    var adminLogs by remember { mutableStateOf<List<ImmutableAdminAuditEntry>>(emptyList()) }
    var ownerFrozenUsers by remember { mutableStateOf(setOf<String>()) }
    var adAdvertiser by rememberSaveable { mutableStateOf("") }
    var adClaim by rememberSaveable { mutableStateOf("") }
    var adLabeled by rememberSaveable { mutableStateOf(true) }
    var adVerified by rememberSaveable { mutableStateOf(false) }
    var lastAdEval by remember { mutableStateOf<AdComplianceItem?>(null) }

    Surface(
        shape = RoundedCornerShape(DesignSpecs.CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(DesignSpecs.CardBorderWidth, palette.hairlineBorder),
        modifier = modifier.fillMaxWidth().testTag("spec_compliance_suite_card")
    ) {
        Column(
            modifier = Modifier.padding(DesignSpecs.CardInternalPadding),
            verticalArrangement = Arrangement.spacedBy(DesignSpecs.Space12)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Platform Architecture & Controls",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        "White & Grey System • P2P • Scoped Storage • AI Safety • India Compliance",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(DesignSpecs.Space8)) {
                val tabs = listOf("Customize", "P2P Network", "Device Storage", "Safety & Admin", "Exact Specs")
                items(tabs.indices.toList()) { idx ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(tabs[idx], style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                        modifier = Modifier.heightIn(min = DesignSpecs.CompactButtonHeight).testTag("spec_tab_$idx")
                    )
                }
            }

            when (activeTab) {
                0 -> {
                    // User Customization with Live Preview + Reset / Restore
                    Surface(
                        shape = RoundedCornerShape(DesignSpecs.InputRadius),
                        color = palette.background,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(DesignSpecs.Space12),
                            verticalArrangement = Arrangement.spacedBy(DesignSpecs.Space8)
                        ) {
                            Text("Live Chat Preview (${settings.customChatFontSizeSp.toInt()}sp)", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            Surface(
                                shape = RoundedCornerShape(DesignSpecs.ChatBubbleRadius),
                                color = palette.outgoingBubble,
                                border = BorderStroke(1.dp, palette.outgoingBubbleBorder)
                            ) {
                                Text(
                                    "Clean, accessible White & Grey preview bubble",
                                    fontSize = settings.customChatFontSizeSp.sp,
                                    color = palette.textPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = if (settings.compactLayout) 6.dp else 10.dp)
                                )
                            }
                        }
                    }

                    Text("Chat Font Size: ${settings.customChatFontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                    Slider(
                        value = settings.customChatFontSizeSp,
                        onValueChange = { sz -> onUpdateSettings { it.copy(customChatFontSizeSp = sz) } },
                        valueRange = 13f..20f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Compact Layout Density", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        Switch(
                            checked = settings.compactLayout,
                            onCheckedChange = { c -> onUpdateSettings { it.copy(compactLayout = c) } }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(DesignSpecs.Space8), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val prev = settings.themeMode
                                onUpdateSettings {
                                    it.copy(
                                        previousThemeMode = prev,
                                        themeMode = AppThemeMode.WHITE_GREY,
                                        customChatFontSizeSp = 15f,
                                        compactLayout = false
                                    )
                                }
                                onSelectTheme(AppThemeMode.WHITE_GREY)
                                onShowToast("Reset Complete", "Restored White & Grey defaults")
                            },
                            modifier = Modifier.weight(1f).height(DesignSpecs.ButtonHeight)
                        ) {
                            Text("Reset Default", fontSize = DesignSpecs.ButtonTextSize, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val target = settings.previousThemeMode
                                onSelectTheme(target)
                                onShowToast("Restored", "Switched back to ${target.label}")
                            },
                            modifier = Modifier.weight(1f).height(DesignSpecs.ButtonHeight)
                        ) {
                            Text("Restore Prev", fontSize = DesignSpecs.ButtonTextSize, maxLines = 1)
                        }
                    }
                }

                1 -> {
                    // Decentralized P2P Network Monitor
                    Surface(
                        shape = RoundedCornerShape(DesignSpecs.InputRadius),
                        color = palette.background,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Route: ${netSnap.activeRoute.label}", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            Text("Transport: ${netSnap.transportLabel} • ${netSnap.qualityLabel}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            Text("Peer ID (SHA-256): ${netSnap.peerFingerprint}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.info)
                            Text("STUN: ${netSnap.stunServer}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textSecondary)
                            Text(netSnap.tradeOffNote, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        }
                    }
                    OutlinedTextField(
                        value = turnDraft,
                        onValueChange = { turnDraft = it },
                        label = { Text("Optional TURN / Independent Relay URI") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                DecentralizedNetworkManager.saveCustomTurnRelay(context, turnDraft)
                                netSnap = DecentralizedNetworkManager.inspectNetwork(context)
                                onShowToast("Relay Updated", if (turnDraft.isBlank()) "Using Direct P2P + STUN" else "TURN relay saved")
                            },
                            modifier = Modifier.weight(1f).height(DesignSpecs.ButtonHeight)
                        ) { Text("Save Relay") }
                        OutlinedButton(
                            onClick = {
                                netSnap = DecentralizedNetworkManager.inspectNetwork(context)
                                onShowToast("Network Checked", "${netSnap.transportLabel} • ${netSnap.qualityLabel}")
                            },
                            modifier = Modifier.weight(1f).height(DesignSpecs.ButtonHeight)
                        ) { Text("Refresh") }
                    }
                }

                2 -> {
                    // Device-Based Media Storage (SocialApp/...)
                    Text(
                        "Scoped Storage: ${storageSnap.totalFiles} files • ${storageSnap.totalBytes / 1024} KB",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        "Path: ${storageSnap.rootPath}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Automatic Media Downloads", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        Switch(
                            checked = settings.autoDownloadMedia,
                            onCheckedChange = { a -> onUpdateSettings { it.copy(autoDownloadMedia = a) } }
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        storageSnap.folders.forEach { folder ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(folder.relativePath, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textSecondary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${folder.fileCount} • ${folder.sizeBytes / 1024}KB", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val removed = SocialAppStorageManager.clearTemporary(context)
                                storageSnap = SocialAppStorageManager.inspectInventory(context, currentUserId)
                                onShowToast("Temp Cleared", "Removed $removed temporary files")
                            },
                            modifier = Modifier.weight(1f).height(DesignSpecs.ButtonHeight)
                        ) { Text("Clear Temp") }
                        Button(
                            onClick = {
                                val exported = SocialAppStorageManager.exportInventoryJson(context, currentUserId)
                                storageSnap = SocialAppStorageManager.inspectInventory(context, currentUserId)
                                onShowToast("Exported", exported.name)
                            },
                            modifier = Modifier.weight(1f).height(DesignSpecs.ButtonHeight)
                        ) { Text("Export JSON") }
                    }

                    HorizontalDivider(color = palette.hairlineBorder)
                    Text(
                        "Modular Offline Feature Packs",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        "Add or remove real offline data bundles inside SocialApp/Media/Downloads/ while keeping the base APK lean and Play-Store compatible.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    val availablePacks = remember {
                        listOf(
                            Triple("universal_roles", "Universal Roles & Templates Pack", "${UniversalCatalog.roles.size} global roles, starter tasks & replies"),
                            Triple("design_specs", "White + Grey Exact Specs Pack", "Exact dp/sp/mm tokens & ${DesignSpecs.masterMeasurementSpecs.size} component specs"),
                            Triple("india_compliance", "Trust, Safety & India Compliance Pack", "DPDP / IT Act workflows, ad & child safety policies"),
                            Triple("ai_reel_studio", "Pro AI & Reel Studio Presets Pack", "${DharmAiPersona.entries.size} Pro AI personas & Reel studio configs")
                        )
                    }
                    availablePacks.forEach { (packId, title, desc) ->
                        val isInstalled = installedPackNames.contains("pack_$packId.json")
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(title, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                                    Text(desc, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                }
                                if (isInstalled) {
                                    OutlinedButton(
                                        onClick = {
                                            SocialAppStorageManager.removeOfflinePack(context, packId)
                                            installedPackNames = SocialAppStorageManager.listOfflinePacks(context).map { it.name }.toSet()
                                            storageSnap = SocialAppStorageManager.inspectInventory(context, currentUserId)
                                            onShowToast("Pack Removed", title)
                                        },
                                        modifier = Modifier.height(DesignSpecs.CompactButtonHeight).testTag("remove_pack_$packId")
                                    ) { Text("Remove", style = MaterialTheme.typography.labelSmall) }
                                } else {
                                    Button(
                                        onClick = {
                                            val payloadJson = when (packId) {
                                                "universal_roles" -> {
                                                    val arr = JSONArray()
                                                    UniversalCatalog.roles.forEach { r ->
                                                        arr.put(JSONObject().put("id", r.id).put("title", r.title).put("tagline", r.tagline))
                                                    }
                                                    JSONObject().put("roles", arr).toString()
                                                }
                                                "design_specs" -> {
                                                    val arr = JSONArray()
                                                    DesignSpecs.masterMeasurementSpecs.forEach { s ->
                                                        arr.put(JSONObject().put("id", s.componentId).put("height", s.height).put("radius", s.cornerRadius).put("color", s.colorHex))
                                                    }
                                                    JSONObject().put("hexBg", DesignSpecs.HexMainBg).put("specs", arr).toString()
                                                }
                                                "india_compliance" -> {
                                                    val cats = JSONArray().apply { ModerationCategory.entries.forEach { put(it.label) } }
                                                    val ages = JSONArray().apply { AgeBracket.entries.forEach { put("${it.name}:${it.label}") } }
                                                    JSONObject().put("categories", cats).put("ageBrackets", ages).put("ownerApprovalRequired", true).toString()
                                                }
                                                else -> {
                                                    val personas = JSONArray().apply { DharmAiPersona.entries.forEach { put(JSONObject().put("id", it.name).put("label", it.label)) } }
                                                    JSONObject().put("personas", personas).toString()
                                                }
                                            }
                                            SocialAppStorageManager.installOfflinePack(context, packId, title, payloadJson)
                                            installedPackNames = SocialAppStorageManager.listOfflinePacks(context).map { it.name }.toSet()
                                            storageSnap = SocialAppStorageManager.inspectInventory(context, currentUserId)
                                            onShowToast("Pack Saved Offline", title)
                                        },
                                        modifier = Modifier.height(DesignSpecs.CompactButtonHeight).testTag("install_pack_$packId")
                                    ) { Text("Save", style = MaterialTheme.typography.labelSmall) }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // AI Safety, India Compliance, Owner Super Admin, Ad Safety & Child Safety
                    Text("Age & Child Safety (DPDP Act Defaults)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(AgeBracket.entries) { bracket ->
                            FilterChip(
                                selected = settings.userAgeBracket == bracket.name,
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            userAgeBracket = bracket.name,
                                            allowPersonalizedAds = if (bracket.restrictPersonalizedAds) false else it.allowPersonalizedAds,
                                            silenceUnknownCallers = if (bracket.restrictUnknownDms) true else it.silenceUnknownCallers
                                        )
                                    }
                                    onShowToast("Age Policy Updated", bracket.label)
                                },
                                label = { Text(bracket.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    HorizontalDivider(color = palette.hairlineBorder)
                    Text("Privacy-Preserving AI Moderation Check", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Text("Scans only text submitted inside Sangam — never external device files.", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    OutlinedTextField(
                        value = scanDraft,
                        onValueChange = { scanDraft = it },
                        label = { Text("Paste in-app message or link to check") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val hit = TrustAndSafetyEngine.scanInAppText(scanDraft, "Manual check")
                            if (hit != null) {
                                incidents = listOf(hit) + incidents
                                adminLogs = listOf(
                                    ImmutableAdminAuditEntry(actor = "AI_MODERATION", action = "INCIDENT_CREATED", targetId = hit.id, note = "${hit.category.label} (${hit.risk.label})")
                                ) + adminLogs
                                onShowToast("Flagged (${hit.risk.label})", hit.category.label)
                            } else {
                                onShowToast("Clean", "No known safety policy triggers matched")
                            }
                            scanDraft = ""
                        },
                        enabled = scanDraft.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(DesignSpecs.ButtonHeight)
                    ) { Text("Run Safety Scan") }

                    if (incidents.isNotEmpty()) {
                        Text("Owner Super Admin Incident Queue (${incidents.size})", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.danger)
                        incidents.forEach { inc ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.background,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${inc.category.label} • ${inc.risk.label} • ${inc.status.label}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    Text(inc.evidenceSnippet, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        TextButton(onClick = {
                                            incidents = incidents.map { if (it.id == inc.id) it.copy(status = IncidentStatus.APPEALED) else it }
                                            adminLogs = listOf(ImmutableAdminAuditEntry(actor = "USER", action = "APPEAL_SUBMITTED", targetId = inc.id, note = "User requested review")) + adminLogs
                                        }) { Text("Appeal") }
                                        TextButton(onClick = {
                                            ownerFrozenUsers = ownerFrozenUsers + inc.subjectLabel
                                            incidents = incidents.map { if (it.id == inc.id) it.copy(status = IncidentStatus.RESTRICTED) else it }
                                            adminLogs = listOf(ImmutableAdminAuditEntry(actor = "OWNER_ADMIN", action = "ACCOUNT_FROZEN", targetId = inc.id, note = "Owner temporary hold")) + adminLogs
                                        }) { Text("Freeze", color = palette.warning) }
                                        TextButton(onClick = {
                                            incidents = incidents.map { if (it.id == inc.id) it.copy(status = IncidentStatus.OWNER_DELETED) else it }
                                            adminLogs = listOf(ImmutableAdminAuditEntry(actor = "OWNER_ADMIN", action = "DELETE_APPROVED", targetId = inc.id, note = "Explicit Owner approval logged")) + adminLogs
                                        }) { Text("Approve Delete", color = palette.danger) }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = palette.hairlineBorder)
                    Text("Advertisement Safety Module", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    Text("Private conversations are never used for targeted advertising.", style = MaterialTheme.typography.labelSmall, color = palette.success)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = adAdvertiser, onValueChange = { adAdvertiser = it }, label = { Text("Advertiser") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = adClaim, onValueChange = { adClaim = it }, label = { Text("Ad Claim") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = adLabeled, onCheckedChange = { adLabeled = it })
                            Text("Sponsored Label", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = adVerified, onCheckedChange = { adVerified = it })
                            Text("Verified", style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                        }
                    }
                    Button(
                        onClick = {
                            lastAdEval = TrustAndSafetyEngine.evaluateAdvertisement(adAdvertiser, adClaim, adLabeled, adVerified)
                        },
                        enabled = adClaim.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(DesignSpecs.CompactButtonHeight)
                    ) { Text("Verify Ad Compliance") }
                    lastAdEval?.let { eval ->
                        Text(
                            text = eval.flaggedReason ?: "Compliant: Sponsored disclosure & claims passed basic check.",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (eval.flaggedReason == null) palette.success else palette.warning
                        )
                    }

                    if (adminLogs.isNotEmpty()) {
                        Text("Immutable Audit Log (${adminLogs.size})", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        adminLogs.take(5).forEach { log ->
                            Text("${log.actor} • ${log.action} • ${log.note}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textSecondary)
                        }
                    }
                }

                4 -> {
                    // Exact Measurement Specification Table
                    Text("Component Measurement Specifications (dp / sp / mm ref)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                    DesignSpecs.masterMeasurementSpecs.forEach { spec ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.background,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("${spec.componentId} (${spec.screen})", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                Text("W:${spec.width} H:${spec.height} • R:${spec.cornerRadius} • Font:${spec.fontSize} • Border:${spec.borderWidth} • ${spec.colorHex}", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
