package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.DharmAiPersona
import com.example.model.UserFocusMode
import com.example.model.WorkspaceSettings
import com.example.ui.theme.AnimationLevel
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.AtmosphereFx
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.kineticFloat
import com.example.ui.theme.shimmerGlowBorder
import com.example.utils.SecurityUtils

enum class ProRoleMindsetAction {
    AI_STUDIO_CODE,
    AI_STUDIO_WORK,
    OPEN_CRM,
    OPEN_DIALER,
    OPEN_REEL_CREATOR,
    OPEN_SPRINT_BOARD,
    OPEN_NEW_ROOM,
    OPEN_ROLE_MAPS,
    OPEN_LIVE_AI_CALL,
    OPEN_SMART_SCANNER
}

data class ProRoleQuickAction(
    val label: String,
    val icon: ImageVector,
    val action: ProRoleMindsetAction
)

data class ProRoleMindset(
    val id: String,
    val title: String,
    val badge: String,
    val tagline: String,
    val icon: ImageVector,
    val recommendedTheme: AppThemeMode,
    val recommendedFx: AtmosphereFx,
    val recommendedMotion: AnimationLevel,
    val focusMode: UserFocusMode,
    val aiPersona: DharmAiPersona,
    val principles: List<String>,
    val quickActions: List<ProRoleQuickAction>
)

private val proRoleMindsets: List<ProRoleMindset> = listOf(
    ProRoleMindset(
        id = "developer",
        title = "Developer",
        badge = "DEV",
        tagline = "Code reviews, Matrix FX, strict leak guard & sprint flow",
        icon = Icons.Rounded.Code,
        recommendedTheme = AppThemeMode.EMERALD_MATRIX,
        recommendedFx = AtmosphereFx.CYBER_MATRIX,
        recommendedMotion = AnimationLevel.ULTRA_FLUID,
        focusMode = UserFocusMode.DEVELOPER,
        aiPersona = DharmAiPersona.CODE_GOBLIN,
        principles = listOf(
            "Ship small verified changes with instant AI review",
            "Scan snippets before sharing so keys stay private",
            "Keep sprints, logs & error triage inside one room"
        ),
        quickActions = listOf(
            ProRoleQuickAction("AI Code Review", Icons.Rounded.Terminal, ProRoleMindsetAction.AI_STUDIO_CODE),
            ProRoleQuickAction("Sprint Board", Icons.Rounded.ViewKanban, ProRoleMindsetAction.OPEN_SPRINT_BOARD),
            ProRoleQuickAction("Smart Scanner", Icons.Rounded.DocumentScanner, ProRoleMindsetAction.OPEN_SMART_SCANNER)
        )
    ),
    ProRoleMindset(
        id = "owner",
        title = "Business Owner",
        badge = "OWNER",
        tagline = "Executive gold FX, CRM deals, invoicing & client speed",
        icon = Icons.Rounded.BusinessCenter,
        recommendedTheme = AppThemeMode.ROYAL_VELVET,
        recommendedFx = AtmosphereFx.GOLDEN_BOKEH,
        recommendedMotion = AnimationLevel.BALANCED,
        focusMode = UserFocusMode.BUSINESS_OWNER,
        aiPersona = DharmAiPersona.BOARDROOM_CEO,
        principles = listOf(
            "Track every lead, follow-up & payment in one pipeline",
            "Reply with clear milestones, pricing & next steps",
            "Keep client calls private with unknown-caller shield"
        ),
        quickActions = listOf(
            ProRoleQuickAction("Pipeline CRM", Icons.Rounded.Hub, ProRoleMindsetAction.OPEN_CRM),
            ProRoleQuickAction("+91 Dialer", Icons.Rounded.Call, ProRoleMindsetAction.OPEN_DIALER),
            ProRoleQuickAction("Work AI Studio", Icons.Rounded.Bolt, ProRoleMindsetAction.AI_STUDIO_WORK)
        )
    ),
    ProRoleMindset(
        id = "creator",
        title = "Creator & Media",
        badge = "CREATOR",
        tagline = "Neon ripples, viral hooks, reel studio & fast publishing",
        icon = Icons.Rounded.MovieCreation,
        recommendedTheme = AppThemeMode.COSMIC_NEON,
        recommendedFx = AtmosphereFx.NEON_RIPPLES,
        recommendedMotion = AnimationLevel.ULTRA_FLUID,
        focusMode = UserFocusMode.ALL_IN_ONE,
        aiPersona = DharmAiPersona.CREATOR_DIRECTOR,
        principles = listOf(
            "Hook attention in the first 3 seconds with bold visuals",
            "Turn voice ideas into polished reels & captions fast",
            "Batch daily posts and engage fans in real time"
        ),
        quickActions = listOf(
            ProRoleQuickAction("Create Reel", Icons.Rounded.VideoCall, ProRoleMindsetAction.OPEN_REEL_CREATOR),
            ProRoleQuickAction("Live AI Call", Icons.Rounded.RecordVoiceOver, ProRoleMindsetAction.OPEN_LIVE_AI_CALL),
            ProRoleQuickAction("AI Studio", Icons.Rounded.AutoAwesome, ProRoleMindsetAction.AI_STUDIO_WORK)
        )
    ),
    ProRoleMindset(
        id = "manager",
        title = "Team Lead",
        badge = "LEAD",
        tagline = "Aurora calm, async standups, clarity & team momentum",
        icon = Icons.Rounded.Groups,
        recommendedTheme = AppThemeMode.SERENE_IVORY,
        recommendedFx = AtmosphereFx.AURORA_DRIFT,
        recommendedMotion = AnimationLevel.BALANCED,
        focusMode = UserFocusMode.ALL_IN_ONE,
        aiPersona = DharmAiPersona.WITTY_PRO,
        principles = listOf(
            "Align goals, owners & deadlines in concise updates",
            "Unblock teammates early with async notes & voice calls",
            "Celebrate shipped milestones with quick team bursts"
        ),
        quickActions = listOf(
            ProRoleQuickAction("Sprint Board", Icons.Rounded.ViewKanban, ProRoleMindsetAction.OPEN_SPRINT_BOARD),
            ProRoleQuickAction("Live AI Call", Icons.Rounded.RecordVoiceOver, ProRoleMindsetAction.OPEN_LIVE_AI_CALL),
            ProRoleQuickAction("New Room", Icons.Rounded.AddComment, ProRoleMindsetAction.OPEN_NEW_ROOM)
        )
    ),
    ProRoleMindset(
        id = "teacher",
        title = "Teacher & Coach",
        badge = "EDU",
        tagline = "Clean daylight focus, lesson plans & parent updates",
        icon = Icons.Rounded.School,
        recommendedTheme = AppThemeMode.LIGHT_DAY,
        recommendedFx = AtmosphereFx.AURORA_DRIFT,
        recommendedMotion = AnimationLevel.BALANCED,
        focusMode = UserFocusMode.NORMAL_USER,
        aiPersona = DharmAiPersona.TEACHER_PRO,
        principles = listOf(
            "Explain tough ideas simply with visual step-by-step guides",
            "Share clear homework notes and calm parent updates",
            "Keep class rooms respectful, organized & distraction-free"
        ),
        quickActions = listOf(
            ProRoleQuickAction("Lesson AI", Icons.Rounded.AutoStories, ProRoleMindsetAction.AI_STUDIO_WORK),
            ProRoleQuickAction("Class Room", Icons.Rounded.Groups2, ProRoleMindsetAction.OPEN_NEW_ROOM),
            ProRoleQuickAction("Live AI Voice", Icons.Rounded.Mic, ProRoleMindsetAction.OPEN_LIVE_AI_CALL)
        )
    ),
    ProRoleMindset(
        id = "field_pro",
        title = "Shop, Clinic & Field",
        badge = "LOCAL",
        tagline = "Warm bokeh FX, regional maps, fast billing & dealer hub",
        icon = Icons.Rounded.Storefront,
        recommendedTheme = AppThemeMode.SERENE_IVORY,
        recommendedFx = AtmosphereFx.GOLDEN_BOKEH,
        recommendedMotion = AnimationLevel.BALANCED,
        focusMode = UserFocusMode.BUSINESS_OWNER,
        aiPersona = DharmAiPersona.DISTRIBUTOR_PRO,
        principles = listOf(
            "Serve local customers with fast replies & verified rates",
            "Keep price lists, stock & mandi updates one tap away",
            "Connect nearby shops, clinics & partners on live maps"
        ),
        quickActions = listOf(
            ProRoleQuickAction("Local Maps", Icons.Rounded.Map, ProRoleMindsetAction.OPEN_ROLE_MAPS),
            ProRoleQuickAction("+91 Dialer", Icons.Rounded.Call, ProRoleMindsetAction.OPEN_DIALER),
            ProRoleQuickAction("Pipeline CRM", Icons.Rounded.Hub, ProRoleMindsetAction.OPEN_CRM)
        )
    )
)

@Composable
fun ProRoleMindsetStudioCard(
    settings: WorkspaceSettings,
    onUpdateSettings: ((WorkspaceSettings) -> WorkspaceSettings) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectAiPersona: (DharmAiPersona) -> Unit,
    onTriggerParty: () -> Unit,
    onQuickAction: (ProRoleMindsetAction) -> Unit,
    onShowToast: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val motionEnabled = settings.animationLevel != AnimationLevel.REDUCED
    var selectedMindsetId by remember { mutableStateOf("developer") }
    var leakInput by remember { mutableStateOf("") }
    val activeMindset = remember(selectedMindsetId) {
        proRoleMindsets.firstOrNull { it.id == selectedMindsetId } ?: proRoleMindsets.first()
    }
    val leakFindings = remember(leakInput) { SecurityUtils.detectSensitiveLeaks(leakInput) }
    val securityScore = remember(settings) {
        SecurityUtils.computeSecurityScore(
            appLockEnabled = settings.appLockEnabled,
            twoStepEnabled = settings.twoStepEnabled,
            screenshotBlockingGlobal = settings.screenshotBlockingGlobal,
            securityNotifications = settings.securityNotificationsEnabled,
            silenceUnknownCallers = settings.silenceUnknownCallers,
            protectCallIp = settings.protectCallIpEnabled,
            linkSafetyEnabled = settings.linkSafetyShieldEnabled
        )
    }
    val isStrictLockdownOn = settings.appLockEnabled &&
        settings.screenshotBlockingGlobal &&
        settings.securityNotificationsEnabled &&
        settings.silenceUnknownCallers &&
        settings.protectCallIpEnabled &&
        settings.linkSafetyShieldEnabled &&
        settings.strictVerificationGateEnabled

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surfaceElevated,
        shadowElevation = if (palette.isDark) 0.dp else 5.dp,
        modifier = modifier
            .fillMaxWidth()
            .shimmerGlowBorder(cornerRadius = 24.dp, strokeWidth = 1.4.dp, enabled = motionEnabled)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            palette.primary.copy(alpha = if (palette.isDark) 0.12f else 0.06f),
                            palette.surfaceElevated
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .kineticFloat(enabled = motionEnabled, amplitudePx = 3f, durationMs = 2400)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(palette.primary, palette.secondary))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Live FX and Pro Mindsets", tint = palette.onPrimary, modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Text(
                            "Live FX • Role Mindsets • Shield",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            "60fps atmospheres, pro workflows & on-device protection",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (securityScore >= 75) palette.success.copy(alpha = 0.16f) else palette.warning.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (securityScore >= 75) palette.success.copy(alpha = 0.5f) else palette.warning.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "$securityScore%",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                        color = if (securityScore >= 75) palette.success else palette.warning,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 1. Live Atmosphere FX Picker
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Live Atmosphere FX (${settings.atmosphereFx.resolveFor(settings.themeMode).label})",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AtmosphereFx.entries) { fx ->
                        val selected = settings.atmosphereFx == fx
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdateSettings { it.copy(atmosphereFx = fx) }
                                onShowToast("Live FX Updated", "${fx.label} — ${fx.tagline}")
                            },
                            label = { Text(fx.label, maxLines = 1, softWrap = false) },
                            leadingIcon = {
                                Icon(
                                    imageVector = fxIconFor(fx),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("fx_chip_${fx.name.lowercase()}")
                        )
                    }
                }
                // Motion Speed Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimationLevel.entries.forEach { level ->
                        val selected = settings.animationLevel == level
                        val shortLabel = when (level) {
                            AnimationLevel.ULTRA_FLUID -> "Ultra 60fps"
                            AnimationLevel.BALANCED -> "Balanced"
                            AnimationLevel.REDUCED -> "Calm"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) palette.primary else palette.surface,
                            border = BorderStroke(1.dp, if (selected) palette.primary else palette.hairlineBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onUpdateSettings { it.copy(animationLevel = level) }
                                    onShowToast("Motion Level", shortLabel)
                                }
                                .testTag("motion_chip_${level.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                                Text(
                                    shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) palette.onPrimary else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.6f))

            // 2. Developer, Owner & Professional Role Mindset Suite
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Pro Role Mindset Studio",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(proRoleMindsets, key = { it.id }) { mindset ->
                        val selected = mindset.id == activeMindset.id
                        FilterChip(
                            selected = selected,
                            onClick = { selectedMindsetId = mindset.id },
                            label = { Text(mindset.title, maxLines = 1, softWrap = false) },
                            leadingIcon = {
                                Icon(mindset.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("mindset_tab_${mindset.id}")
                        )
                    }
                }

                AnimatedContent(
                    targetState = activeMindset,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "mindset_detail"
                ) { mindset ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(mindset.icon, contentDescription = null, tint = palette.primary, modifier = Modifier.size(20.dp))
                                    }
                                    Column {
                                        Text(
                                            "${mindset.title} Mindset",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            mindset.tagline,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted,
                                            maxLines = 2
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.secondary.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        mindset.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                        color = palette.secondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            mindset.principles.forEach { principle ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.success,
                                        modifier = Modifier.padding(top = 2.dp).size(16.dp)
                                    )
                                    Text(
                                        principle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textPrimary
                                    )
                                }
                            }

                            // Quick Role Action Chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                mindset.quickActions.forEach { qa ->
                                    OutlinedButton(
                                        onClick = { onQuickAction(qa.action) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, palette.hairlineBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(qa.icon, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            qa.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onSelectTheme(mindset.recommendedTheme)
                                    onSelectAiPersona(mindset.aiPersona)
                                    onUpdateSettings {
                                        it.copy(
                                            atmosphereFx = mindset.recommendedFx,
                                            animationLevel = mindset.recommendedMotion,
                                            userFocusMode = mindset.focusMode
                                        )
                                    }
                                    onTriggerParty()
                                    onShowToast(
                                        "${mindset.title} Mode Active",
                                        "Theme, ${mindset.recommendedFx.label} FX & ${mindset.aiPersona.label} applied."
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("apply_mindset_btn")
                            ) {
                                Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Apply ${mindset.title} Theme + ${mindset.recommendedFx.label}",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.6f))

            // 3. Strict Security Lockdown & Offline Secret Leak Guard
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = "Strict Security Shield",
                            tint = if (isStrictLockdownOn) palette.success else palette.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                "Security Shield & Leak Guard",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                "Checks text on-device only — nothing leaves your phone",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            onUpdateSettings {
                                it.copy(
                                    appLockEnabled = true,
                                    screenshotBlockingGlobal = true,
                                    securityNotificationsEnabled = true,
                                    silenceUnknownCallers = true,
                                    protectCallIpEnabled = true,
                                    linkSafetyShieldEnabled = true,
                                    strictVerificationGateEnabled = true
                                )
                            }
                            onTriggerParty()
                            onShowToast(
                                "Strict Protection Enabled",
                                "App lock, screenshot guard, caller shield & link check are now active."
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("strict_lockdown_btn")
                    ) {
                        Icon(
                            if (isStrictLockdownOn) Icons.Rounded.VerifiedUser else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isStrictLockdownOn) "Shield Active" else "Lock Down",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                OutlinedTextField(
                    value = leakInput,
                    onValueChange = { leakInput = SecurityUtils.sanitizeInputText(it, 1500) },
                    label = { Text("Paste text or code snippet to check before sharing") },
                    placeholder = { Text("Checks for keys, tokens, passwords or OTPs locally") },
                    trailingIcon = {
                        if (leakInput.isNotEmpty()) {
                            IconButton(onClick = { leakInput = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear check text")
                            }
                        }
                    },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("leak_scanner_input")
                )

                if (leakInput.isNotBlank()) {
                    if (leakFindings.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.success.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, palette.success.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "Clean text", tint = palette.success, modifier = Modifier.size(18.dp))
                                Text(
                                    "Clean — no sensitive keys, tokens, or passwords spotted.",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.success
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            leakFindings.forEach { finding ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.danger.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = "Review needed", tint = palette.danger, modifier = Modifier.size(18.dp))
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                "Review: ${finding.category}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = palette.danger
                                            )
                                            Text(
                                                finding.recommendation,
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
        }
    }
}

private fun fxIconFor(fx: AtmosphereFx): ImageVector = when (fx) {
    AtmosphereFx.AUTO -> Icons.Rounded.AutoAwesome
    AtmosphereFx.AURORA_DRIFT -> Icons.Rounded.Waves
    AtmosphereFx.CYBER_MATRIX -> Icons.Rounded.Terminal
    AtmosphereFx.STARFIELD_WARP -> Icons.Rounded.NightsStay
    AtmosphereFx.NEON_RIPPLES -> Icons.Rounded.Radar
    AtmosphereFx.GOLDEN_BOKEH -> Icons.Rounded.BlurOn
    AtmosphereFx.FIREBLAZE_EMBERS -> Icons.Rounded.LocalFireDepartment
    AtmosphereFx.NONE -> Icons.Rounded.VisibilityOff
}
