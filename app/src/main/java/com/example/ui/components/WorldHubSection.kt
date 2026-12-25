package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette

@Composable
fun WorldHubSummaryCard(
    profile: UserAreaProfile,
    onOpenExplorer: () -> Unit,
    onQuickCreateRoom: (WorldRoleTemplate) -> Unit,
    onOpenGoogleMaps: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val activeRole = remember(profile.primaryRoleId, profile.customRoleTitle, profile.displayArea) {
        if (profile.primaryRoleId == "custom" && profile.customRoleTitle.isNotBlank()) {
            UniversalCatalog.buildCustomRoleTemplate(profile.customRoleTitle, profile.shortArea)
        } else {
            UniversalCatalog.roleById(profile.primaryRoleId)
        }
    }
    val accent = Color(activeRole.accentHex)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenExplorer)
            .testTag("hub_world_roles_card"),
        shape = RoundedCornerShape(22.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.22f),
                            palette.surfaceElevated,
                            palette.primary.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "FOR EVERYONE • ${profile.shortArea.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "${UniversalCatalog.roles.size}+ Roles",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(activeRole.emoji, style = MaterialTheme.typography.headlineSmall)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Universal World Hub",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${activeRole.title} • ${profile.displayArea}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Text(
                    text = "Teachers, owners, distributors, shopkeepers, doctors, farmers, students, creators, families & more — tailored by your area with zero limits.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenExplorer,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("world_hub_open_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = "Open World Hub", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Explore Roles & Area", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (onOpenGoogleMaps != null) {
                        OutlinedButton(
                            onClick = onOpenGoogleMaps,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("world_hub_google_maps_btn"),
                            border = BorderStroke(1.dp, Color(0xFF34A853).copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Map, contentDescription = "Open Google Maps", tint = Color(0xFF34A853), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Maps", color = palette.textPrimary, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = { onQuickCreateRoom(activeRole) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("world_hub_quick_room_btn"),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.GroupAdd, contentDescription = "Create Area Room", tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Room", color = palette.textPrimary, maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldHubExplorerModal(
    profile: UserAreaProfile,
    onDismiss: () -> Unit,
    onSaveProfile: (UserAreaProfile) -> Unit,
    onCreateRoleRoom: (WorldRoleTemplate) -> Unit,
    onAddStarterTasks: (WorldRoleTemplate) -> Unit,
    onAddStarterDeal: (WorldRoleTemplate) -> Unit,
    onSendTemplateToChat: (String, String) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val palette = LocalPulsePalette.current
    val context = LocalContext.current

    var regionId by remember(profile.regionId) { mutableStateOf(profile.regionId) }
    var country by remember(profile.country) { mutableStateOf(profile.country) }
    var stateInput by remember(profile.state) { mutableStateOf(profile.state) }
    var cityInput by remember(profile.city) { mutableStateOf(profile.city) }
    var postalInput by remember(profile.postalCode) { mutableStateOf(profile.postalCode) }
    var customRoleInput by remember(profile.customRoleTitle) { mutableStateOf(profile.customRoleTitle) }
    var primaryRoleId by remember(profile.primaryRoleId) { mutableStateOf(profile.primaryRoleId) }
    var selectedRoleIds by remember(profile.selectedRoleIds) { mutableStateOf(profile.selectedRoleIds) }

    var searchQuery by remember { mutableStateOf("") }
    var activeCategory by remember { mutableStateOf(RoleCategory.ALL) }
    var showAreaEditor by remember { mutableStateOf(profile.city.isBlank()) }
    var snackNotice by remember { mutableStateOf<String?>(null) }

    val draftProfile = UserAreaProfile(
        regionId = regionId,
        country = country,
        state = stateInput,
        city = cityInput,
        postalCode = postalInput,
        primaryRoleId = primaryRoleId,
        selectedRoleIds = selectedRoleIds,
        customRoleTitle = customRoleInput
    )
    val areaLabel = draftProfile.shortArea
    val activePreset = remember(regionId) { UniversalCatalog.presetById(regionId) }
    val filteredRoles = remember(searchQuery, activeCategory) {
        UniversalCatalog.searchRoles(searchQuery, activeCategory)
    }
    val focusedRole = remember(primaryRoleId, customRoleInput, areaLabel) {
        if (primaryRoleId == "custom" && customRoleInput.isNotBlank()) {
            UniversalCatalog.buildCustomRoleTemplate(customRoleInput, areaLabel)
        } else {
            UniversalCatalog.roleById(primaryRoleId)
        }
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        snackNotice = "Copied: $label"
    }

    fun shareText(title: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, "$title\n\n$body\n— Shared via Sangam")
        }
        context.startActivity(Intent.createChooser(intent, "Share template"))
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("world_hub_explorer_modal"),
        color = palette.background
    ) {
        Scaffold(
            containerColor = palette.background,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = palette.surface),
                    navigationIcon = {
                        IconButton(onClick = onDismiss, modifier = Modifier.testTag("world_hub_close_btn")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                        }
                    },
                    title = {
                        Column {
                            Text(
                                "Universal World Hub",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            Text(
                                "${focusedRole.emoji} ${focusedRole.shortTitle} • ${draftProfile.displayArea}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                onSaveProfile(draftProfile)
                                snackNotice = "Saved for ${draftProfile.displayArea}"
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("world_hub_save_btn")
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold, color = palette.primary)
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                snackNotice?.let { note ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.success.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, palette.success.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(note, color = palette.success, style = MaterialTheme.typography.bodySmall)
                                IconButton(
                                    onClick = { snackNotice = null },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss notice", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // 1. Your Area Card (collapsible)
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { showAreaEditor = !showAreaEditor },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = "Your Area", tint = palette.primary)
                                    Column {
                                        Text("Your Area & Region", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                        Text(draftProfile.displayArea, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                    }
                                }
                                Icon(
                                    if (showAreaEditor) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Toggle Area Form",
                                    tint = palette.textSecondary
                                )
                            }

                            AnimatedVisibility(visible = showAreaEditor) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(UniversalCatalog.areaPresets) { preset ->
                                            FilterChip(
                                                selected = regionId == preset.id,
                                                onClick = {
                                                    regionId = preset.id
                                                    country = preset.defaultCountry
                                                },
                                                label = { Text("${preset.emoji} ${preset.label}") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = cityInput,
                                            onValueChange = { cityInput = it },
                                            label = { Text("City / Town / Area") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("world_hub_city_input")
                                        )
                                        OutlinedTextField(
                                            value = postalInput,
                                            onValueChange = { postalInput = it },
                                            label = { Text("PIN / ZIP") },
                                            singleLine = true,
                                            modifier = Modifier.weight(0.65f)
                                        )
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(activePreset.sampleCities) { sampleCity ->
                                            AssistChip(
                                                onClick = { cityInput = sampleCity },
                                                label = { Text(sampleCity) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = stateInput,
                                            onValueChange = { stateInput = it },
                                            label = { Text("State / Province") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = country,
                                            onValueChange = { country = it },
                                            label = { Text("Country") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = customRoleInput,
                                        onValueChange = { customRoleInput = it },
                                        label = { Text("Custom Role / Profession (any role worldwide)") },
                                        placeholder = { Text("e.g. Baker, Coach, Tailor, Export Agent…") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("world_hub_custom_role_input"),
                                        trailingIcon = {
                                            if (customRoleInput.isNotBlank()) {
                                                TextButton(
                                                    onClick = {
                                                        primaryRoleId = "custom"
                                                        onSaveProfile(draftProfile.copy(primaryRoleId = "custom"))
                                                        snackNotice = "Activated custom role: $customRoleInput"
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Text("Use")
                                                }
                                            }
                                        }
                                    )
                                    Button(
                                        onClick = {
                                            onSaveProfile(draftProfile)
                                            showAreaEditor = false
                                            snackNotice = "Personalized for ${draftProfile.displayArea}"
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = Color.Black),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Apply Area", modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Save & Personalize Entire App")
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Active Role Launchpad (Templates + Real One-Tap Actions)
                item {
                    val accent = Color(focusedRole.accentHex)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(focusedRole.emoji, style = MaterialTheme.typography.titleLarge)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${focusedRole.title} Kit",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        "Personalized for $areaLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = accent
                                    )
                                }
                            }

                            Text(focusedRole.tagline, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onCreateRoleRoom(focusedRole) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("world_hub_create_room_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = "Create Area Room", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Area Room", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onAddStarterTasks(focusedRole) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("world_hub_add_tasks_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistAddCheck, contentDescription = "Add Starter Tasks", modifier = Modifier.size(16.dp), tint = palette.textPrimary)
                                    Spacer(Modifier.width(4.dp))
                                    Text("+${focusedRole.sampleTasks.size} Tasks", maxLines = 1, color = palette.textPrimary, style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { onAddStarterDeal(focusedRole) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("world_hub_add_deal_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Handshake, contentDescription = "Add Starter Deal", modifier = Modifier.size(16.dp), tint = palette.warning)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Deal", maxLines = 1, color = palette.textPrimary, style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            HorizontalDivider(color = palette.hairlineBorder)
                            Text(
                                "Ready-to-Send Templates (${focusedRole.templates.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                            focusedRole.templates.forEach { tmpl ->
                                val resolvedBody = UniversalCatalog.formatForArea(tmpl.body, areaLabel)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, palette.hairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            tmpl.title,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            resolvedBody,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textSecondary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TextButton(
                                                onClick = {
                                                    onSendTemplateToChat(tmpl.title, resolvedBody)
                                                    snackNotice = "Sent '${tmpl.title}' to active chat"
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to Chat", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Send")
                                            }
                                            TextButton(
                                                onClick = { copyToClipboard(tmpl.title, resolvedBody) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy template", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Copy")
                                            }
                                            TextButton(
                                                onClick = { shareText(tmpl.title, resolvedBody) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.Share, contentDescription = "Share template", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Share")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Search & Category Filter for All Roles
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Browse Everyone (${filteredRoles.size} roles)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search teacher, distributor, doctor, farmer, tailor, owner…") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search roles") },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("world_hub_search_input")
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(RoleCategory.entries) { cat ->
                                FilterChip(
                                    selected = activeCategory == cat,
                                    onClick = { activeCategory = cat },
                                    label = { Text(cat.label) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                    }
                }

                // 4. Role Cards
                items(filteredRoles, key = { it.id }) { role ->
                    val roleAccent = Color(role.accentHex)
                    val isPrimary = primaryRoleId == role.id
                    val isSaved = selectedRoleIds.contains(role.id)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(if (isPrimary) 1.5.dp else 1.dp, if (isPrimary) roleAccent else palette.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                primaryRoleId = role.id
                                if (!selectedRoleIds.contains(role.id)) {
                                    selectedRoleIds = selectedRoleIds + role.id
                                }
                                onSaveProfile(
                                    draftProfile.copy(
                                        primaryRoleId = role.id,
                                        selectedRoleIds = (selectedRoleIds + role.id).distinct()
                                    )
                                )
                            }
                            .testTag("world_role_card_${role.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(roleAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(role.emoji, style = MaterialTheme.typography.titleLarge)
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        role.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary
                                    )
                                    if (isPrimary) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = roleAccent.copy(alpha = 0.22f)
                                        ) {
                                            Text(
                                                "ACTIVE",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = roleAccent,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    role.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    val next = if (isSaved) {
                                        selectedRoleIds.filterNot { it == role.id }.ifEmpty { listOf(role.id) }
                                    } else {
                                        selectedRoleIds + role.id
                                    }
                                    selectedRoleIds = next
                                    onSaveProfile(draftProfile.copy(selectedRoleIds = next))
                                }
                            ) {
                                Icon(
                                    if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                    contentDescription = if (isSaved) "Saved role" else "Save role",
                                    tint = if (isSaved) roleAccent else palette.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
