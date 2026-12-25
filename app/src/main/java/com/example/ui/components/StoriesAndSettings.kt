package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ai.DharmAiPersona
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.WorkspaceUiState
import kotlinx.coroutines.delay

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.utils.SocialShareHelper

@Composable
fun StoryViewerOverlay(
    stories: List<TechStory>,
    activeStoryId: String,
    members: List<TeamMember>,
    onSelectStory: (String) -> Unit,
    onToggleLike: (String) -> Unit = {},
    onReplyStory: (String, String) -> Unit = { _, _ -> },
    onShowToast: (String, String) -> Unit = { _, _ -> },
    onClose: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    val currentIdx = stories.indexOfFirst { it.id == activeStoryId }.coerceAtLeast(0)
    val story = stories[currentIdx]
    val author = members.firstOrNull { it.id == story.authorId }
    var progress by remember(story.id) { mutableFloatStateOf(0f) }
    var replyText by remember(story.id) { mutableStateOf("") }
    var isPaused by remember(story.id) { mutableStateOf(false) }

    val goPrev: () -> Unit = {
        if (currentIdx > 0) onSelectStory(stories[currentIdx - 1].id)
        else progress = 0f
    }
    val goNext: () -> Unit = {
        if (currentIdx + 1 < stories.size) onSelectStory(stories[currentIdx + 1].id)
        else onClose()
    }

    LaunchedEffect(story.id, isPaused, replyText.isNotBlank()) {
        if (isPaused || replyText.isNotBlank()) return@LaunchedEffect
        while (progress < 1f) {
            delay(60)
            progress += 0.011f
        }
        goNext()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(story.accentHex).copy(alpha = 0.28f),
                        palette.background
                    )
                )
            )
            .pointerInput(currentIdx, stories.size) {
                detectTapGestures(
                    onTap = { offset ->
                        if (offset.x < size.width * 0.30f) goPrev()
                        else goNext()
                    },
                    onLongPress = { isPaused = !isPaused }
                )
            }
            .systemBarsPadding()
            .imePadding()
            .padding(18.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Segmented Progress Bars
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                stories.forEachIndexed { idx, _ ->
                    val fill = when {
                        idx < currentIdx -> 1f
                        idx == currentIdx -> progress.coerceIn(0f, 1f)
                        else -> 0f
                    }
                    LinearProgressIndicator(
                        progress = { fill },
                        color = Color(story.accentHex),
                        trackColor = palette.hairlineBorder,
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Author header + Pause + Share WA/IG + Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    MemberAvatar(
                        initials = author?.initials ?: "PD",
                        accentColor = Color(story.accentHex),
                        isOnline = author?.isOnline == true,
                        size = 42.dp,
                        photoUrl = author?.photoUrl
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                author?.name ?: "Sangam",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                maxLines = 1
                            )
                            if (author != null) RoleBadge(role = author.role)
                        }
                        Text(
                            if (isPaused) "Paused • ${story.timestampLabel}" else story.timestampLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { isPaused = !isPaused }) {
                        Icon(
                            if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            if (isPaused) "Resume story" else "Pause story",
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(onClick = {
                        val status = SocialShareHelper.shareToChatLine(
                            context,
                            "${story.title}\n${story.body}",
                            story.mediaUriString,
                            "image/*"
                        )
                        onShowToast("ChatLine Share", status)
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Chat, "Share via ChatLine", tint = Color(0xFF25D366))
                    }
                    IconButton(onClick = {
                        val status = SocialShareHelper.shareToSnapgramStory(
                            context,
                            story.mediaUriString,
                            "image/*",
                            "${story.title} — ${story.body}"
                        )
                        onShowToast("Snapgram Story", status)
                    }) {
                        Icon(Icons.Rounded.AutoStories, "Share to Snapgram Story", tint = Color(0xFFE1306C))
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, "Close story", tint = palette.textPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Story Body (tap left 30% prev, right 70% next hints)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.Center
            ) {
                if (story.mediaUriString != null) {
                    AsyncImage(
                        model = story.mediaUriString,
                        contentDescription = story.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                } else if (story.hasBannerArtwork) {
                    Image(
                        painter = painterResource(id = R.drawable.img_workspace_banner_1797520756142),
                        contentDescription = "Tech workspace release preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(story.accentHex).copy(alpha = 0.18f)
                ) {
                    Text(
                        text = story.changelogTag,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color(story.accentHex),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(story.title, style = MaterialTheme.typography.displaySmall, color = palette.textPrimary)
                Spacer(modifier = Modifier.height(10.dp))
                Text(story.body, style = MaterialTheme.typography.bodyLarge, color = palette.textSecondary)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Visibility, null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Seen by ${story.viewers.size} • Tap left/right to navigate",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }
            }

            // Quick Emoji Reaction Strip
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("❤️", "🔥", "😂", "😮", "👏")) { emoji ->
                    Surface(
                        shape = CircleShape,
                        color = palette.surfaceElevated.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable {
                                onReplyStory(story.id, emoji)
                                onShowToast("Reaction Sent", "$emoji to ${author?.name ?: "Story"}")
                            }
                            .testTag("story_react_$emoji")
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 18.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Reply Input Bar + Heart Like Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    placeholder = { Text("Reply to ${author?.name?.substringBefore(" ") ?: "story"}…") },
                    singleLine = true,
                    shape = RoundedCornerShape(100.dp),
                    modifier = Modifier.weight(1f).testTag("story_reply_input")
                )
                if (replyText.isNotBlank()) {
                    IconButton(
                        onClick = {
                            onReplyStory(story.id, replyText.trim())
                            onShowToast("Reply Sent", "Sent to ${author?.name ?: "Story"}")
                            replyText = ""
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.primary)
                            .testTag("story_reply_send")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, "Send story reply", tint = palette.onPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, if (story.likedByMe) Color(0xFFFF3B6B) else palette.hairlineBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable { onToggleLike(story.id) }
                        .testTag("story_like_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (story.likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like story",
                            tint = if (story.likedByMe) Color(0xFFFF3B6B) else palette.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        if (story.likeCount > 0) {
                            Text(
                                text = story.likeCount.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (story.likedByMe) Color(0xFFFF3B6B) else palette.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateStoryDialog(
    onDismiss: () -> Unit,
    onPublish: (title: String, body: String, tag: String, mediaUri: String?) -> Unit
) {
    val palette = LocalPulsePalette.current
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("CHANGELOG") }
    var storyPhotoUri by remember { mutableStateOf<String?>(null) }
    var showPhotoEditor by remember { mutableStateOf(false) }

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
                Text("Post Story / Status", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (storyPhotoUri != null) 150.dp else 72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceElevated)
                        .clickable { showPhotoEditor = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (storyPhotoUri != null) {
                        AsyncImage(
                            model = storyPhotoUri,
                            contentDescription = "Story photo preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = Color.Black.copy(alpha = 0.72f),
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                        ) {
                            Text("Edit Photo", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null, tint = palette.primary)
                            Text("Add & Edit Story Photo (optional)", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                        }
                    }
                }
                OutlinedTextField(value = tag, onValueChange = { tag = it }, label = { Text("Badge Tag (e.g. RELEASE, UI, QA)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Update details") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onPublish(title, body, tag, storyPhotoUri) },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                    ) {
                        Text("Publish")
                    }
                }
            }
        }
    }

    if (showPhotoEditor) {
        PhotoAddAndEditModal(
            title = "Story Photo Editor",
            initialUriString = storyPhotoUri,
            onDismiss = { showPhotoEditor = false },
            onApplyPhoto = { uri ->
                storyPhotoUri = uri
                showPhotoEditor = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndAdminSheet(
    state: WorkspaceUiState,
    onDismiss: () -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectTexture: (WallpaperTexture) -> Unit,
    onSelectAnimation: (AnimationLevel) -> Unit,
    onSelectLayoutMode: (LayoutPreviewMode) -> Unit,
    onSelectUserFocusMode: (UserFocusMode) -> Unit,
    onSelectAiPersona: (DharmAiPersona) -> Unit,
    onToggleStories: (Boolean) -> Unit,
    onToggleDesktopToast: (Boolean) -> Unit,
    onToggleReadReceipts: (Boolean) -> Unit,
    onToggleTyping: (Boolean) -> Unit,
    onUnlockAdmin: (String) -> Boolean,
    onLockAdmin: () -> Unit,
    onCreateChannel: (String, String) -> Unit,
    onAddMember: (String, MemberRole) -> Unit,
    onUpdateAdminPin: (String) -> Unit,
    onResetWorkspace: () -> Unit,
    onSelectLanguage: (com.example.utils.AppLanguage) -> Unit = {},
    onToggleAppLock: (Boolean) -> Unit = {},
    onToggleLiveSimulation: (Boolean) -> Unit = {},
    onOpenAccountSwitcher: () -> Unit = {},
    onToggleBlockUser: (String) -> Unit = {},
    onEditMyPhoto: () -> Unit = {},
    onUpdateAppLockPin: (String) -> Unit = {},
    onExportFullBackup: () -> Unit = {},
    onImportFullBackup: () -> Unit = {},
    onUpdateSettings: ((WorkspaceSettings) -> WorkspaceSettings) -> Unit = {},
    onUpdateTwoStep: (Boolean, String, String) -> Unit = { _, _, _ -> },
    onLockAppNow: () -> Unit = {},
    onRevokeLinkedSession: (String) -> Unit = {},
    onLogoutOtherLinkedSessions: () -> Unit = {}
) {
    val palette = LocalPulsePalette.current
    val strings = com.example.utils.LocalAppStrings.current
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }
    var newChannelName by remember { mutableStateOf("") }
    var newChannelDesc by remember { mutableStateOf("") }
    var newMemberName by remember { mutableStateOf("") }
    var newMemberRole by remember { mutableStateOf(MemberRole.BUSINESS_OWNER) }
    var newPinInput by remember { mutableStateOf("") }
    var appLockPinDraft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${strings.appName} Studio Settings", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text("${state.settings.workspaceName} • ${strings.darkTheme} default", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, strings.close, tint = palette.textMuted)
                }
            }

            // Own Profile Photo Add / Edit Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PhotoAvatar(
                        photoUrl = state.currentUser.photoUrl,
                        name = state.currentUser.name,
                        accentColor = palette.primary,
                        size = 48.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.currentUser.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Text("Add, filter, crop & caption your photo", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                    OutlinedButton(onClick = onEditMyPhoto) {
                        Icon(Icons.Rounded.AddAPhoto, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit")
                    }
                }
            }

            // Permissions & Privacy Center (Play-Compliant Runtime Manager)
            PermissionsAndPrivacyCenterCard()

            // Language Switcher (English / Gujarati / Hindi)
            Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall, color = palette.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(com.example.utils.AppLanguage.entries) { lang ->
                    FilterChip(
                        selected = state.settings.language == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text("${lang.nativeLabel} (${lang.shortBadge})") },
                        modifier = Modifier.testTag("settings_lang_${lang.code}")
                    )
                }
            }

            // User Mode Switcher (Normal Users, Business Owners, Developers)
            Text("Experience Mode", style = MaterialTheme.typography.titleSmall, color = palette.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(UserFocusMode.entries) { mode ->
                    FilterChip(
                        selected = state.settings.userFocusMode == mode,
                        onClick = { onSelectUserFocusMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            // Sangam AI Personality Switcher
            Text("Sangam AI Personality ✨", style = MaterialTheme.typography.titleSmall, color = palette.secondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DharmAiPersona.entries) { persona ->
                    FilterChip(
                        selected = state.settings.aiPersona == persona,
                        onClick = { onSelectAiPersona(persona) },
                        label = { Text(persona.label) }
                    )
                }
            }

            // 10-Theme Live Swatch Switcher (Serene Ivory & Teal Default)
            Text("Themes (Serene Ivory & Teal Default)", style = MaterialTheme.typography.titleSmall, color = palette.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(AppThemeMode.entries) { mode ->
                    val selected = state.settings.themeMode == mode
                    val previewPalette = when (mode) {
                        AppThemeMode.SERENE_IVORY -> SereneIvoryPalette
                        AppThemeMode.WHITE_GREY -> WhiteGreyPalette
                        AppThemeMode.DEEP_DARK -> DeepDarkPalette
                        AppThemeMode.OBSIDIAN_CYBER -> ObsidianCyberPalette
                        AppThemeMode.ROYAL_VELVET -> RoyalVelvetPalette
                        AppThemeMode.AURORA_EMBER -> AuroraEmberPalette
                        AppThemeMode.EMERALD_MATRIX -> EmeraldMatrixPalette
                        AppThemeMode.COSMIC_NEON -> CosmicNeonPalette
                        AppThemeMode.FIREBLAZE -> FireblazePalette
                        AppThemeMode.LIGHT_DAY -> LightDayPalette
                    }
                    Surface(
                        modifier = Modifier
                            .width(146.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTheme(mode) }
                            .testTag("theme_option_${mode.name.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = previewPalette.surface,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) previewPalette.primary else previewPalette.hairlineBorder
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(previewPalette.primary, previewPalette.secondary, previewPalette.tertiary).forEach { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(11.dp)
                                            .clip(androidx.compose.foundation.shape.CircleShape)
                                            .background(c)
                                    )
                                }
                            }
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = previewPalette.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = if (mode == AppThemeMode.SERENE_IVORY) "Default" else mode.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = previewPalette.textMuted,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Texture Switcher
            Text("Tactile Micro-Texture", style = MaterialTheme.typography.titleSmall, color = palette.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WallpaperTexture.entries) { tex ->
                    FilterChip(
                        selected = state.settings.textureStyle == tex,
                        onClick = { onSelectTexture(tex) },
                        label = { Text(tex.label) }
                    )
                }
            }

            // Animation & Layout Preview Mode
            Text("Viewport Layout Mode", style = MaterialTheme.typography.titleSmall, color = palette.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LayoutPreviewMode.entries) { mode ->
                    FilterChip(
                        selected = state.settings.layoutPreviewMode == mode,
                        onClick = { onSelectLayoutMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }

            Text("Animation Smoothness", style = MaterialTheme.typography.titleSmall, color = palette.primary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AnimationLevel.entries) { lvl ->
                    FilterChip(
                        selected = state.settings.animationLevel == lvl,
                        onClick = { onSelectAnimation(lvl) },
                        label = { Text(lvl.label) }
                    )
                }
            }

            // Toggles
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.hairlineBorder)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    SettingsSwitchRow("Tech Stories / Changelog Bar", state.settings.showStoriesBar, onToggleStories)
                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
                    SettingsSwitchRow("Desktop Toast Notifications", state.settings.desktopToastEnabled, onToggleDesktopToast)
                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
                    SettingsSwitchRow("Read Receipts (Blue Ticks)", state.settings.readReceiptsEnabled, onToggleReadReceipts)
                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
                    SettingsSwitchRow("Live Typing Indicators", state.settings.typingIndicatorsEnabled, onToggleTyping)
                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
                    SettingsSwitchRow("App Lock (4-Digit PIN)", state.settings.appLockEnabled, onToggleAppLock)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = appLockPinDraft,
                            onValueChange = { raw ->
                                appLockPinDraft = raw.filter { it.isDigit() }.take(4)
                            },
                            label = { Text(strings.appLockPinLabel) },
                            placeholder = { Text("Enter new 4-digit PIN") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_app_lock_pin_input")
                        )
                        FilledTonalButton(
                            onClick = {
                                onUpdateAppLockPin(appLockPinDraft)
                                appLockPinDraft = ""
                            },
                            enabled = appLockPinDraft.length == 4,
                            modifier = Modifier.testTag("settings_save_app_lock_pin")
                        ) {
                            Text(strings.save)
                        }
                    }
                    HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.5f))
                    SettingsSwitchRow("Live Presence Simulation", state.settings.liveSimulationEnabled, onToggleLiveSimulation)
                }
            }

            // WhatsApp / Signal-grade Security & Privacy Center
            SecurityAndPrivacyCenterCard(
                state = state,
                onUpdateSettings = onUpdateSettings,
                onUpdateTwoStep = onUpdateTwoStep,
                onLockAppNow = onLockAppNow,
                onRevokeSession = onRevokeLinkedSession,
                onLogoutOtherSessions = onLogoutOtherLinkedSessions
            )

            // Full Workspace Backup Export / Restore Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.CloudDownload, null, tint = palette.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.workspaceBackupTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(
                                "Save or restore all chats, CRM contacts, bots, notes, highlights & media links offline.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onExportFullBackup,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_full_backup_button")
                        ) {
                            Icon(Icons.Rounded.FileUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.exportFullBackup, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onImportFullBackup,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_full_backup_button")
                        ) {
                            Icon(Icons.Rounded.Restore, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.restoreFullBackup, maxLines = 1)
                        }
                    }
                }
            }

            // Multi-Account & Cross-Module Blocked Users
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.hairlineBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Account & Cross-Module Safety", style = MaterialTheme.typography.titleSmall, color = palette.primary)
                            Text("Active: ${state.activeAccount.name} (${state.blockedUserIds.size} blocked)", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                        OutlinedButton(onClick = onOpenAccountSwitcher) {
                            Text("Switch", fontSize = 12.sp)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(state.members.filter { it.id != com.example.data.DharmStarterData.CURRENT_USER_ID && it.id != com.example.data.DharmStarterData.DHARM_AI_ID }) { member ->
                            val isBlocked = member.id in state.blockedUserIds
                            FilterChip(
                                selected = isBlocked,
                                onClick = { onToggleBlockUser(member.id) },
                                label = { Text(if (isBlocked) "Blocked: ${member.name.substringBefore(" ")}" else "Block ${member.name.substringBefore(" ")}") }
                            )
                        }
                    }
                }
            }

            // DHARM ADMIN CONTROL CENTER
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(
                    width = if (state.isAdminUnlocked) 1.5.dp else 1.dp,
                    color = if (state.isAdminUnlocked) palette.primary else palette.hairlineBorder
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.isAdminUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Sangam Admin Control Center",
                                    tint = palette.primary
                                )
                            }
                            Column {
                                Text(
                                    text = "SANGAM ADMIN CONTROL CENTER",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (state.isAdminUnlocked) "STATUS: UNLOCKED" else "STATUS: LOCKED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (state.isAdminUnlocked) palette.primary else palette.warning
                                )
                            }
                        }
                        if (state.isAdminUnlocked) {
                            TextButton(onClick = onLockAdmin) { Text("Lock", color = palette.danger) }
                        }
                    }

                    if (!state.isAdminUnlocked) {
                        Text(
                            text = "Enter your Admin PIN to manage rooms, team contacts, or reset local data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { pinInput = it; pinError = false },
                                label = { Text("Admin PIN") },
                                visualTransformation = PasswordVisualTransformation(),
                                isError = pinError,
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("admin_pin_input")
                            )
                            Button(
                                onClick = {
                                    val ok = onUnlockAdmin(pinInput)
                                    pinError = !ok
                                    if (ok) pinInput = ""
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                modifier = Modifier.testTag("unlock_admin_button")
                            ) {
                                Text("Unlock")
                            }
                        }
                        if (pinError) {
                            Text("Incorrect PIN", style = MaterialTheme.typography.labelSmall, color = palette.danger)
                        }
                    } else {
                        Text("Create New Tech Channel", style = MaterialTheme.typography.labelLarge, color = palette.secondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newChannelName,
                                onValueChange = { newChannelName = it },
                                label = { Text("#channel-name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newChannelDesc,
                                onValueChange = { newChannelDesc = it },
                                label = { Text("Topic") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Button(
                            onClick = {
                                onCreateChannel(newChannelName, newChannelDesc)
                                newChannelName = ""
                                newChannelDesc = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                        ) {
                            Text("Create Tech Channel")
                        }

                        HorizontalDivider(color = palette.hairlineBorder)

                        Text("Add Team Member", style = MaterialTheme.typography.labelLarge, color = palette.secondary)
                        OutlinedTextField(
                            value = newMemberName,
                            onValueChange = { newMemberName = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(MemberRole.entries.filter { it != MemberRole.AI_ASSISTANT }) { role ->
                                FilterChip(
                                    selected = newMemberRole == role,
                                    onClick = { newMemberRole = role },
                                    label = { Text(role.title) }
                                )
                            }
                        }
                        Button(
                            onClick = {
                                onAddMember(newMemberName, newMemberRole)
                                newMemberName = ""
                            }
                        ) {
                            Text("Add Contact & DM")
                        }

                        HorizontalDivider(color = palette.hairlineBorder)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newPinInput,
                                onValueChange = { newPinInput = it },
                                label = { Text("New Admin PIN (4+ chars)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(onClick = {
                                onUpdateAdminPin(newPinInput)
                                newPinInput = ""
                            }) {
                                Text("Save PIN")
                            }
                        }

                        OutlinedButton(
                            onClick = onResetWorkspace,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Fresh Workspace")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalPulsePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun WorkspaceOnboardingDialog(
    onComplete: (ownerName: String, role: MemberRole, company: String, workspaceName: String, adminPin: String, focusMode: UserFocusMode) -> Unit
) {
    val palette = LocalPulsePalette.current
    var ownerName by remember { mutableStateOf("") }
    var focusMode by remember { mutableStateOf(UserFocusMode.ALL_IN_ONE) }
    var role by remember { mutableStateOf(MemberRole.EVERYDAY_USER) }

    Dialog(
        onDismissRequest = {},
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = palette.surface,
            tonalElevation = 10.dp,
            border = BorderStroke(
                1.5.dp,
                Brush.linearGradient(listOf(palette.primary, palette.secondary, palette.tertiary))
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // Cinematic Hero Banner Artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_workspace_banner_1797520756142),
                        contentDescription = "Welcome to Sangam Studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x5505080E),
                                        Color(0xCC05080E),
                                        palette.surface
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DharmAiOrb(size = 48.dp)
                            Column {
                                Text(
                                    text = "Welcome to Sangam",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "CREATIVE AI & WORKSPACE STUDIO",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = palette.primary
                                )
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("4K AI Photo", "MP4 Video Reels", "Smart Chat", "Deals & Vault")) { badge ->
                                Surface(
                                    shape = RoundedCornerShape(100.dp),
                                    color = palette.surfaceElevated.copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = badge,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Choose Your Experience",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )

                    val modeCards = listOf(
                        Triple(UserFocusMode.ALL_IN_ONE, "All-in-One Studio", Icons.Rounded.AutoAwesome),
                        Triple(UserFocusMode.NORMAL_USER, "Friends & AI Fun", Icons.Rounded.Forum),
                        Triple(UserFocusMode.BUSINESS_OWNER, "Business & Deals", Icons.Rounded.Handshake),
                        Triple(UserFocusMode.DEVELOPER, "Developer Hub", Icons.Rounded.Code)
                    )
                    modeCards.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { (m, desc, icon) ->
                                val selected = focusMode == m
                                val accent = if (selected) palette.primary else palette.hairlineBorder
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) palette.primary.copy(alpha = 0.14f) else palette.surfaceElevated,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            focusMode = m
                                            role = when (m) {
                                                UserFocusMode.NORMAL_USER -> MemberRole.EVERYDAY_USER
                                                UserFocusMode.BUSINESS_OWNER -> MemberRole.BUSINESS_OWNER
                                                UserFocusMode.DEVELOPER -> MemberRole.TECH_LEAD
                                                UserFocusMode.ALL_IN_ONE -> MemberRole.EVERYDAY_USER
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) palette.primary else palette.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = desc,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) palette.primary else palette.textPrimary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = ownerName,
                        onValueChange = { ownerName = it },
                        shape = RoundedCornerShape(16.dp),
                        label = { Text("Your Name (optional)") },
                        placeholder = { Text("e.g., Sangam Patel") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                onComplete(
                                    ownerName.ifBlank { "Friend" },
                                    role,
                                    "Sangam",
                                    "Sangam",
                                    "1234",
                                    focusMode
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            ),
                            contentPadding = PaddingValues(vertical = 13.dp, horizontal = 18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_start_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Enter Sangam Studio", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

