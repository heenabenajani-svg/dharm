package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ai.AiAspectChoice
import com.example.ai.AiImageModelChoice
import com.example.ai.AiVisualStyle
import com.example.model.AttachmentItem
import com.example.model.ChatMessage
import com.example.model.FileCategory
import com.example.model.MessageKind
import com.example.ui.components.DharmAiOrb
import com.example.ui.components.VideoReelCardWidget
import com.example.ui.theme.FunnyThinkingTicker
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.workspaceBackdropTexture
import com.example.utils.FileInspector
import com.example.viewmodel.WorkspaceUiState
import com.google.firebase.ai.type.ImageSize

private data class StudioInspiration(
    val title: String,
    val prompt: String,
    val style: AiVisualStyle,
    val aspect: AiAspectChoice,
    val mode: Int,
    val c1: Long,
    val c2: Long
)

@Composable
fun AiStudioFullScreen(
    state: WorkspaceUiState,
    initialMode: Int = 0,
    onGeneratePhoto: (
        chatId: String,
        prompt: String,
        style: AiVisualStyle,
        aspect: AiAspectChoice,
        referenceUri: Uri?,
        imageSize: ImageSize,
        modelChoice: AiImageModelChoice
    ) -> Unit,
    onGenerateVideoReel: (
        chatId: String,
        prompt: String,
        style: AiVisualStyle,
        aspect: AiAspectChoice,
        sceneCount: Int,
        secondsPerScene: Float,
        modelChoice: AiImageModelChoice
    ) -> Unit,
    onRetryLastMedia: () -> Unit,
    onDismissError: () -> Unit,
    onInspectAttachment: (AttachmentItem) -> Unit,
    onRemixAttachment: (AttachmentItem) -> Unit,
    onExportMp4: (String, String) -> Unit,
    onOpenTargetChat: (String) -> Unit,
    onAnalyzeImage: (Uri, String) -> Unit = { _, _ -> },
    onRewriteText: (String, String) -> Unit = { _, _ -> },
    onClearStudioText: () -> Unit = {},
    onSendTextToChat: (String, String) -> Unit = { _, _ -> },
    onOpenLiveAiCall: () -> Unit = {},
    onToggleDeepThinking: () -> Unit = {},
    onRunSuperWorkAssist: (String) -> Unit = {},
    onExecuteWorkAction: (actionType: String, payload: String, draftText: String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val studioContext = androidx.compose.ui.platform.LocalContext.current
    var activeMode by remember(initialMode) { mutableIntStateOf(initialMode) } // 0=Photo, 1=Remix, 2=Video, 3=Gallery, 4=Ask&Edit
    var superWorkInput by remember { mutableStateOf("") }
    var visionQuestion by remember { mutableStateOf("What is in this photo? Give key details.") }
    var visionImageUri by remember { mutableStateOf<Uri?>(null) }
    var toneInputText by remember { mutableStateOf("") }
    var selectedTone by remember { mutableStateOf("formal") }
    var ttsReady by remember { mutableStateOf(false) }
    val studioTts = remember {
        var eng: android.speech.tts.TextToSpeech? = null
        eng = android.speech.tts.TextToSpeech(studioContext.applicationContext) { st ->
            if (st == android.speech.tts.TextToSpeech.SUCCESS) {
                eng?.language = java.util.Locale.getDefault()
                ttsReady = true
            }
        }
        eng
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { studioTts.stop(); studioTts.shutdown() } }
    }
    val visionPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) visionImageUri = uri }
    var prompt by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(AiVisualStyle.CINEMATIC) }
    var modelChoice by remember { mutableStateOf(AiImageModelChoice.AUTO_FAST) }
    var aspect by remember { mutableStateOf(AiAspectChoice.SQUARE) }
    var imageSize by remember { mutableStateOf(ImageSize.SIZE_1K) }
    var sceneCount by remember { mutableIntStateOf(4) }
    var secondsPerScene by remember { mutableFloatStateOf(2.5f) }
    var refImageUri by remember(state.aiMediaInitialReferenceUri) { mutableStateOf(state.aiMediaInitialReferenceUri) }
    var targetChatId by remember(state.selectedChatId, state.threads) {
        mutableStateOf(state.selectedChatId ?: state.threads.firstOrNull()?.id ?: "ch_dharm_ai")
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            refImageUri = uri
            activeMode = 1
        }
    }

    val aiPhotos = remember(state.messages) {
        state.messages
            .filter { !it.deletedForMe && !it.deletedForEveryone && it.kind == MessageKind.AI_RESPONSE }
            .flatMap { it.attachments }
            .filter { FileInspector.isImagePreviewable(it.extension) || it.category == FileCategory.IMAGE_DESIGN }
            .reversed()
    }
    val aiVideos = remember(state.messages) {
        state.messages
            .filter { !it.deletedForMe && !it.deletedForEveryone && it.videoReel != null }
            .reversed()
    }

    val inspirations = remember {
        listOf(
            StudioInspiration(
                "Teacher Class Poster",
                "Warm bright modern classroom illustration showing welcoming books, glowing lightbulb, globe and clean desk for school admission banner",
                AiVisualStyle.FUNNY_CARTOON, AiAspectChoice.PORTRAIT, 0, 0xFF38BDF8, 0xFF00F5A0
            ),
            StudioInspiration(
                "Distributor Promo",
                "Clean commercial logistics warehouse with neatly stacked boxes, golden sunlight and sleek delivery truck ready for regional wholesale dispatch",
                AiVisualStyle.PRODUCT_STUDIO, AiAspectChoice.LANDSCAPE, 0, 0xFF10F0A8, 0xFFF59E0B
            ),
            StudioInspiration(
                "Shop Festival Offer",
                "Vibrant festive retail showcase banner with gift boxes, warm marigold bokeh lights, glowing ribbons and premium modern dark background",
                AiVisualStyle.CINEMATIC, AiAspectChoice.SQUARE, 0, 0xFFFB7185, 0xFFF59E0B
            ),
            StudioInspiration(
                "Farmer Harvest Card",
                "Golden sunrise over lush green farm fields with fresh harvest basket, rich natural sunlight and crisp editorial photography style",
                AiVisualStyle.CINEMATIC, AiAspectChoice.LANDSCAPE, 0, 0xFF4ADE80, 0xFFF5B731
            ),
            StudioInspiration(
                "Neon Rooftop DJ",
                "Stylized cat wearing holographic headphones DJing on a futuristic neon Tokyo rooftop at night, volumetric laser lights",
                AiVisualStyle.CYBER_NEON, AiAspectChoice.PORTRAIT, 0, 0xFF00F5A0, 0xFF38BDF8
            ),
            StudioInspiration(
                "Obsidian Product Hero",
                "Luxury matte-black flagship smartphone floating over rippled dark obsidian water with emerald and gold rim lighting",
                AiVisualStyle.PRODUCT_STUDIO, AiAspectChoice.SQUARE, 0, 0xFFF5B731, 0xFF00F5A0
            ),
            StudioInspiration(
                "Coffee CEO Movie",
                "Dramatic sleepy espresso mug wearing tiny sunglasses waking up and launching a neon tech startup inside a skyscraper",
                AiVisualStyle.FUNNY_CARTOON, AiAspectChoice.LANDSCAPE, 2, 0xFFC084FC, 0xFF38BDF8
            ),
            StudioInspiration(
                "Sunset Anime Valley",
                "Expressive traveler standing on a glowing floating bridge above clouds at golden hour sunset, wind-swept scarf",
                AiVisualStyle.ANIME_3D, AiAspectChoice.LANDSCAPE, 0, 0xFFFF6B4A, 0xFFFBBF24
            ),
            StudioInspiration(
                "Pizza Rocket Launch",
                "Two cheering best friends piloting a giant glowing cheesy pizza rocket past neon stars toward the moon",
                AiVisualStyle.MEME_COMIC, AiAspectChoice.LANDSCAPE, 2, 0xFFFF2E93, 0xFF38BDF8
            )
        )
    }

    val targetThread = state.threads.firstOrNull { it.id == targetChatId }
    val funnyTicker = FunnyThinkingTicker(isMediaGeneration = true)
    val totalVideoSeconds = remember(sceneCount, secondsPerScene) {
        String.format("%.1f", sceneCount * secondsPerScene)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .workspaceBackdropTexture(palette, state.settings.textureStyle)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Studio Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(148.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                1.2.dp,
                                Brush.linearGradient(listOf(palette.primary, palette.secondary, palette.tertiary)),
                                RoundedCornerShape(24.dp)
                            )
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_workspace_banner_1797520756142),
                            contentDescription = "Sangam AI Media Studio",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xE605080E),
                                            Color(0xB305080E),
                                            Color(0x5505080E)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DharmAiOrb(size = 40.dp, isThinking = state.isGeneratingMedia)
                                Column {
                                    Text(
                                        text = "AI Media Studio",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White
                                    )
                                    Text(
                                        text = "4K Photos • Remix • 24fps MP4 Video Reels",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = palette.primary
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioStatPill("${aiPhotos.size} Photos", palette.secondary)
                                StudioStatPill("${aiVideos.size} Reels", palette.tertiary)
                                StudioStatPill(modelChoice.badge, palette.primary)
                            }
                        }
                    }
                }

                // Unlimited Pro AI Role Quick Strip
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surfaceElevated,
                        shadowElevation = if (palette.isDark) 0.dp else 5.dp,
                        border = BorderStroke(
                            1.1.dp,
                            Brush.linearGradient(
                                listOf(
                                    palette.primary.copy(alpha = 0.58f),
                                    palette.secondary.copy(alpha = 0.42f)
                                )
                            )
                        ),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            palette.secondary.copy(alpha = if (palette.isDark) 0.12f else 0.06f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Pro AI • All Roles • No App Limits",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary
                                )
                                Text(
                                    "Firebase AI Logic",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = palette.secondary
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onOpenLiveAiCall,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.primary,
                                        contentColor = palette.onPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f).testTag("studio_live_ai_call_button")
                                ) {
                                    Icon(Icons.Rounded.RecordVoiceOver, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Call AI Live", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                FilterChip(
                                    selected = state.settings.aiDeepThinkingEnabled,
                                    onClick = onToggleDeepThinking,
                                    leadingIcon = { Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(16.dp)) },
                                    label = {
                                        Text(
                                            if (state.settings.aiDeepThinkingEnabled) "Deep Think ON" else "Fast AI",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                )
                            }
                            Text(
                                "Talk live on voice call or type plain words for any work—GST bills, teaching, wholesale deals, farming, clinic notes, reels, or code. Zero slash commands needed.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(
                                    listOf(
                                        "Teacher" to "Create a 1-day lesson plan, 5 quiz questions, and parent WhatsApp summary",
                                        "Distributor" to "Draft a wholesale dealer price list reminder with GST & dispatch terms",
                                        "Owner" to "Write a festival retail offer banner copy and WhatsApp broadcast",
                                        "Clinic" to "Write a calm appointment reminder & clinic timing message template",
                                        "Farmer" to "Plan weekly crop care checklist and local mandi buyer negotiation tips",
                                        "Creator" to "Write a 3-second viral Reel hook, shot list, caption & 5 hashtags"
                                    )
                                ) { (roleTag, quickPrompt) ->
                                    AssistChip(
                                        onClick = {
                                            superWorkInput = quickPrompt
                                            prompt = quickPrompt
                                            toneInputText = quickPrompt
                                            activeMode = 4
                                        },
                                        label = { Text(roleTag, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Segmented 4-Mode Switcher
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                Triple(0, "Photo", Icons.Rounded.AutoAwesome),
                                Triple(1, "Remix", Icons.Rounded.Brush),
                                Triple(2, "Video", Icons.Rounded.MovieCreation),
                                Triple(3, "Gallery", Icons.Rounded.Collections),
                                Triple(4, "Ask", Icons.Rounded.QuestionAnswer)
                            ).forEach { (idx, label, icon) ->
                                val selected = activeMode == idx
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) palette.primary else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !state.isGeneratingMedia || idx == 3 || idx == 4) {
                                            activeMode = idx
                                            if (idx == 2) aspect = AiAspectChoice.LANDSCAPE
                                        }
                                        .testTag("full_studio_mode_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) palette.onPrimary else palette.textSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) palette.onPrimary else palette.textSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Progress & Error Banner
                item {
                    AnimatedVisibility(visible = state.isGeneratingMedia) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.secondary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    strokeWidth = 2.8.dp,
                                    color = palette.secondary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = state.mediaProgressLabel ?: "Synthesizing AI creation…",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.secondary
                                    )
                                    Text(
                                        text = funnyTicker,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                    AnimatedVisibility(visible = state.aiErrorBanner != null) {
                        state.aiErrorBanner?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.danger.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, null, tint = palette.danger, modifier = Modifier.size(20.dp))
                                    Text(err, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                    if (state.canRetryLastMedia) {
                                        Button(
                                            onClick = onRetryLastMedia,
                                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text("Retry", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                        }
                                    }
                                    IconButton(onClick = onDismissError) {
                                        Icon(Icons.Rounded.Close, "Dismiss error", tint = palette.danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeMode == 3) {
                    // GALLERY MODE
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Generated Video Reels (${aiVideos.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            if (aiVideos.isEmpty()) {
                                EmptyStudioCard(
                                    icon = Icons.Rounded.MovieCreation,
                                    title = "No video reels yet",
                                    body = "Create a multi-scene 24fps MP4 reel in the Video tab.",
                                    cta = "Create Reel",
                                    accent = palette.tertiary,
                                    onClick = { activeMode = 2 }
                                )
                            } else {
                                aiVideos.forEach { msg: ChatMessage ->
                                    msg.videoReel?.let { reel ->
                                        VideoReelCardWidget(reel = reel, onExportMp4 = onExportMp4)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Generated AI Photos (${aiPhotos.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            if (aiPhotos.isEmpty()) {
                                EmptyStudioCard(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = "No AI photos yet",
                                    body = "Turn any idea into crisp 1K, 2K, or 4K artwork in seconds.",
                                    cta = "Create Photo",
                                    accent = palette.primary,
                                    onClick = { activeMode = 0 }
                                )
                            } else {
                                aiPhotos.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { photo ->
                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = palette.surfaceElevated,
                                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(0.95f)
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .clickable { onInspectAttachment(photo) }
                                            ) {
                                                Box(modifier = Modifier.fillMaxSize()) {
                                                    AsyncImage(
                                                        model = photo.uriString,
                                                        contentDescription = photo.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .align(Alignment.BottomCenter)
                                                            .background(
                                                                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))
                                                            )
                                                            .padding(10.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text(
                                                                text = photo.caption.ifBlank { photo.name },
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color.White,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            IconButton(
                                                                onClick = {
                                                                    onRemixAttachment(photo)
                                                                    activeMode = 1
                                                                }
                                                            ) {
                                                                Icon(
                                                                    Icons.Rounded.Brush,
                                                                    "Remix photo",
                                                                    tint = palette.primary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // CREATE / REMIX / VIDEO MODE
                    if (activeMode == 1) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(
                                    1.2.dp,
                                    if (refImageUri != null) palette.secondary else palette.hairlineBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(enabled = !state.isGeneratingMedia) {
                                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    if (refImageUri != null) {
                                        AsyncImage(
                                            model = refImageUri,
                                            contentDescription = "Source photo for remix",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(14.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(palette.primary.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.AddPhotoAlternate, null, tint = palette.primary, modifier = Modifier.size(30.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = if (refImageUri != null) "Photo ready to remix" else "Pick a source photo",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Transform lighting, style, outfits, or turn it into a 3D movie poster.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Prompt Editor Card
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Creative Prompt", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                if (prompt.isNotBlank()) {
                                    TextButton(onClick = { prompt = "" }) {
                                        Text("Clear", color = palette.textMuted)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = prompt,
                                onValueChange = { prompt = it },
                                enabled = !state.isGeneratingMedia,
                                shape = RoundedCornerShape(18.dp),
                                placeholder = {
                                    Text(
                                        when (activeMode) {
                                            1 -> "e.g. Turn into a glossy cyberpunk movie poster with neon rain…"
                                            2 -> "e.g. Dramatic cat becoming CEO of a neon coffee startup…"
                                            else -> "e.g. Luxury emerald perfume bottle on obsidian glass, dramatic rim light…"
                                        }
                                    )
                                },
                                minLines = 3,
                                maxLines = 5,
                                modifier = Modifier.fillMaxWidth().testTag("full_studio_prompt_input")
                            )
                        }
                    }

                    // Prompt Inspiration Cards
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "One-Tap Inspiration",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(inspirations) { card ->
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = palette.surfaceElevated,
                                        border = BorderStroke(1.dp, Color(card.c1).copy(alpha = 0.4f)),
                                        modifier = Modifier
                                            .width(196.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable(enabled = !state.isGeneratingMedia) {
                                                prompt = card.prompt
                                                style = card.style
                                                aspect = card.aspect
                                                if (activeMode != 1) activeMode = card.mode
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(card.c1).copy(alpha = 0.16f), Color(card.c2).copy(alpha = 0.08f))
                                                    )
                                                )
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = if (card.mode == 2) "VIDEO REEL" else "AI PHOTO",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = Color(card.c1)
                                                )
                                                Icon(
                                                    imageVector = if (card.mode == 2) Icons.Rounded.MovieCreation else Icons.Rounded.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = Color(card.c1),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = card.title,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = card.prompt,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Visual Style Swatch Cards
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Art Direction Style",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(AiVisualStyle.entries) { st ->
                                    val selected = style == st
                                    val (accentA, accentB, icon) = when (st) {
                                        AiVisualStyle.FUNNY_CARTOON -> Triple(Color(0xFF38BDF8), Color(0xFFC084FC), Icons.Rounded.Mood)
                                        AiVisualStyle.CINEMATIC -> Triple(Color(0xFFF5B731), Color(0xFFFF6B4A), Icons.Rounded.CameraRoll)
                                        AiVisualStyle.PRODUCT_STUDIO -> Triple(Color(0xFF00F5A0), Color(0xFF38BDF8), Icons.Rounded.Diamond)
                                        AiVisualStyle.CYBER_NEON -> Triple(Color(0xFF00FFE0), Color(0xFFFF2E93), Icons.Rounded.Bolt)
                                        AiVisualStyle.ANIME_3D -> Triple(Color(0xFFF472B6), Color(0xFF818CF8), Icons.Rounded.Flare)
                                        AiVisualStyle.MEME_COMIC -> Triple(Color(0xFFFACC15), Color(0xFFFF4D6D), Icons.Rounded.Celebration)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = palette.surfaceElevated,
                                        border = BorderStroke(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) accentA else palette.hairlineBorder
                                        ),
                                        modifier = Modifier
                                            .width(126.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable(enabled = !state.isGeneratingMedia) { style = st }
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(accentA.copy(alpha = if (selected) 0.28f else 0.14f), accentB.copy(alpha = 0.05f))
                                                    )
                                                )
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(RoundedCornerShape(9.dp))
                                                    .background(accentA.copy(alpha = 0.22f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(icon, null, tint = accentA, modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = st.label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Aspect Ratio Frame Tiles
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Frame Ratio", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AiAspectChoice.entries.forEach { ratio ->
                                    val selected = aspect == ratio
                                    val (wDp, hDp) = when (ratio) {
                                        AiAspectChoice.SQUARE -> 22.dp to 22.dp
                                        AiAspectChoice.LANDSCAPE -> 30.dp to 17.dp
                                        AiAspectChoice.PORTRAIT -> 16.dp to 26.dp
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) palette.primary.copy(alpha = 0.16f) else palette.surfaceElevated,
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) palette.primary else palette.hairlineBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable(enabled = !state.isGeneratingMedia) { aspect = ratio }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = wDp, height = hDp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .border(
                                                        1.8.dp,
                                                        if (selected) palette.primary else palette.textMuted,
                                                        RoundedCornerShape(4.dp)
                                                    )
                                            )
                                            Text(
                                                text = ratio.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) palette.primary else palette.textSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // AI Engine + Resolution / Video Pacing
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("AI Engine", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AiImageModelChoice.entries.forEach { engine ->
                                    val selected = modelChoice == engine
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) palette.secondary.copy(alpha = 0.2f) else palette.surfaceElevated,
                                        border = BorderStroke(
                                            if (selected) 1.5.dp else 1.dp,
                                            if (selected) palette.secondary else palette.hairlineBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = !state.isGeneratingMedia) { modelChoice = engine }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = engine.label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) palette.secondary else palette.textPrimary,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = engine.badge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                                color = palette.textMuted
                                            )
                                        }
                                    }
                                }
                            }

                            if (activeMode == 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Scenes & Pacing", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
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
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(2, 3, 4, 5, 6, 8)) { count ->
                                        FilterChip(
                                            selected = sceneCount == count,
                                            onClick = { if (!state.isGeneratingMedia) sceneCount = count },
                                            label = { Text("$count Scenes") }
                                        )
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf(1.5f to "1.5s Snappy", 2.5f to "2.5s Classic", 3.5f to "3.5s Cinema", 5.0f to "5s Slow")) { (sec, label) ->
                                        FilterChip(
                                            selected = secondsPerScene == sec,
                                            onClick = { if (!state.isGeneratingMedia) secondsPerScene = sec },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            } else {
                                Text("Output Quality", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        ImageSize.SIZE_1K to "1K Fast",
                                        ImageSize.SIZE_2K to "2K HD",
                                        ImageSize.SIZE_4K to "4K Ultra"
                                    ).forEach { (sz, label) ->
                                        val selected = imageSize == sz
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) palette.primary.copy(alpha = 0.18f) else palette.surfaceElevated,
                                            border = BorderStroke(
                                                if (selected) 1.5.dp else 1.dp,
                                                if (selected) palette.primary else palette.hairlineBorder
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(enabled = !state.isGeneratingMedia) { imageSize = sz }
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (selected) palette.primary else palette.textSecondary,
                                                maxLines = 1,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Destination Room Picker
                    item {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Deliver Creation To", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.threads.filter { !it.archived }, key = { it.id }) { t ->
                                    FilterChip(
                                        selected = targetChatId == t.id,
                                        onClick = { targetChatId = t.id },
                                        label = { Text(t.title, maxLines = 1) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (activeMode == 4) {
                    item(key = "ask_and_edit_studio") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Super-Powered Universal Work AI Card (Zero Slash Commands)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.2.dp, palette.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                "Super Work AI (No Commands Needed)",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = palette.textPrimary
                                            )
                                            Text(
                                                "Describe any task in plain words — bills, teaching, quotes, reels, translations, or plans.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.textMuted
                                            )
                                        }
                                        IconButton(
                                            onClick = onOpenLiveAiCall,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(palette.primary.copy(alpha = 0.16f))
                                        ) {
                                            Icon(Icons.Rounded.RecordVoiceOver, "Talk Live with AI", tint = palette.primary)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = superWorkInput,
                                        onValueChange = { superWorkInput = it },
                                        label = { Text("Tell Sangam AI what you need…") },
                                        placeholder = { Text("e.g. Make an 18% GST bill for ₹12,500 for Patel Traders") },
                                        minLines = 2,
                                        maxLines = 4,
                                        modifier = Modifier.fillMaxWidth().testTag("studio_super_work_input")
                                    )
                                    Button(
                                        enabled = superWorkInput.isNotBlank() && !state.isAiGenerating,
                                        onClick = { onRunSuperWorkAssist(superWorkInput) },
                                        modifier = Modifier.fillMaxWidth().testTag("studio_super_work_btn")
                                    ) {
                                        Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (state.isAiGenerating) "Working on it…" else "Complete Work with Super AI")
                                    }
                                    state.superWorkResult?.let { work ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = palette.surface,
                                            border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.45f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Surface(
                                                    shape = RoundedCornerShape(100.dp),
                                                    color = palette.secondary.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        work.workCategory,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = palette.secondary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                                    )
                                                }
                                                if (work.summary.isNotBlank()) {
                                                    Text(work.summary, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = palette.textPrimary)
                                                }
                                                if (work.readyToSendDraft.isNotBlank()) {
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = palette.surfaceElevated,
                                                        border = BorderStroke(1.dp, palette.hairlineBorder),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Text(
                                                            work.readyToSendDraft,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.textPrimary,
                                                            modifier = Modifier.padding(10.dp)
                                                        )
                                                    }
                                                }
                                                if (work.nextSteps.isNotEmpty()) {
                                                    work.nextSteps.forEach { step ->
                                                        Text("• $step", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                                    }
                                                }
                                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    item {
                                                        OutlinedButton(
                                                            enabled = ttsReady,
                                                            onClick = {
                                                                val speech = com.example.ai.DharmAiRepository.formatTextForSpeech(
                                                                    work.spokenReply.ifBlank { work.summary.ifBlank { work.readyToSendDraft } }
                                                                )
                                                                studioTts.speak(speech, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "super_work_tts")
                                                            }
                                                        ) {
                                                            Icon(Icons.Rounded.VolumeUp, null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(4.dp))
                                                            Text("Speak")
                                                        }
                                                    }
                                                    item {
                                                        OutlinedButton(onClick = {
                                                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(work.readyToSendDraft.ifBlank { work.summary }))
                                                        }) { Text("Copy") }
                                                    }
                                                    item {
                                                        val draftBody = work.readyToSendDraft.ifBlank { work.summary }
                                                        Button(onClick = {
                                                            if (work.actionType == "SEND_TO_CHAT") {
                                                                onSendTextToChat(targetChatId, draftBody)
                                                            } else {
                                                                onExecuteWorkAction(work.actionType, work.actionPayload, draftBody)
                                                            }
                                                        }) { Text(work.suggestedActionLabel) }
                                                    }
                                                    if (work.actionType != "SEND_TO_CHAT") {
                                                        item {
                                                            OutlinedButton(onClick = {
                                                                onSendTextToChat(targetChatId, work.readyToSendDraft.ifBlank { work.summary })
                                                            }) { Text("Post to Chat") }
                                                        }
                                                    }
                                                    item {
                                                        TextButton(onClick = onClearStudioText) { Text("Clear") }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Vision Q&A Card
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Ask AI About Any Photo", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(
                                            onClick = { visionPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                            modifier = Modifier.testTag("studio_vision_pick_button")
                                        ) {
                                            Icon(Icons.Rounded.ImageSearch, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (visionImageUri == null) "Pick Photo" else "Change Photo")
                                        }
                                        if (visionImageUri != null) {
                                            AsyncImage(
                                                model = visionImageUri,
                                                contentDescription = "Selected photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = visionQuestion,
                                        onValueChange = { visionQuestion = it },
                                        label = { Text("Ask a question") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf("Summarize text in photo", "Read bill & total", "Write Instagram caption", "Translate to English")) { q ->
                                            AssistChip(onClick = { visionQuestion = q }, label = { Text(q, style = MaterialTheme.typography.labelSmall) })
                                        }
                                    }
                                    Button(
                                        enabled = visionImageUri != null && !state.isAiGenerating,
                                        onClick = { visionImageUri?.let { onAnalyzeImage(it, visionQuestion) } },
                                        modifier = Modifier.fillMaxWidth().testTag("studio_vision_analyze_button")
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (state.isAiGenerating) "Analyzing…" else "Analyze Photo with AI")
                                    }
                                    state.visionAnalysisResult?.let { result ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.surface,
                                            border = BorderStroke(1.dp, palette.hairlineBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(result, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(result)) }) { Text("Copy") }
                                                    Button(onClick = { onSendTextToChat(targetChatId, result) }) { Text("Send to Chat") }
                                                    TextButton(onClick = onClearStudioText) { Text("Clear") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // AI Text & Tone Rewriter Card
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("AI Text & Tone Studio", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                    OutlinedTextField(
                                        value = toneInputText,
                                        onValueChange = { toneInputText = it },
                                        label = { Text("Paste or type your message") },
                                        minLines = 3,
                                        maxLines = 5,
                                        modifier = Modifier.fillMaxWidth().testTag("studio_tone_input")
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf("formal" to "Formal", "casual" to "Casual", "funny" to "Funny", "short" to "Short", "grammar" to "Fix Grammar", "client" to "Sales Pitch", "hindi" to "Hindi", "gujarati" to "Gujarati")) { (key, label) ->
                                            FilterChip(
                                                selected = selectedTone == key,
                                                onClick = { selectedTone = key },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                    Button(
                                        enabled = toneInputText.isNotBlank() && !state.isAiGenerating,
                                        onClick = { onRewriteText(toneInputText, selectedTone) },
                                        modifier = Modifier.fillMaxWidth().testTag("studio_tone_rewrite_button")
                                    ) {
                                        Icon(Icons.Rounded.EditNote, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (state.isAiGenerating) "Rewriting…" else "Rewrite with AI")
                                    }
                                    state.aiToneRewriteResult?.let { rewritten ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = palette.surface,
                                            border = BorderStroke(1.dp, palette.hairlineBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(rewritten, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    OutlinedButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(rewritten)) }) { Text("Copy") }
                                                    Button(onClick = { onSendTextToChat(targetChatId, rewritten) }) { Text("Send to Chat") }
                                                    TextButton(onClick = onClearStudioText) { Text("Clear") }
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

            // Pinned Bottom Generate CTA Bar (for Create / Remix / Video)
            if (activeMode != 3 && activeMode != 4) {
                Surface(
                    color = palette.glassOverlay,
                    tonalElevation = 6.dp
                ) {
                    Column {
                        HorizontalDivider(color = palette.hairlineBorder.copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (targetThread != null) {
                                OutlinedButton(
                                    onClick = { onOpenTargetChat(targetThread.id) },
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Forum, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Open Chat", maxLines = 1)
                                }
                            }
                            Button(
                                enabled = !state.isGeneratingMedia && prompt.isNotBlank() && (activeMode != 1 || refImageUri != null),
                                shape = RoundedCornerShape(16.dp),
                                onClick = {
                                    if (activeMode == 2) {
                                        onGenerateVideoReel(targetChatId, prompt, style, aspect, sceneCount, secondsPerScene, modelChoice)
                                    } else {
                                        onGeneratePhoto(
                                            targetChatId,
                                            prompt,
                                            style,
                                            aspect,
                                            if (activeMode == 1) refImageUri else null,
                                            imageSize,
                                            modelChoice
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary,
                                    contentColor = palette.onPrimary
                                ),
                                contentPadding = PaddingValues(vertical = 13.dp, horizontal = 18.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("full_studio_generate_button")
                            ) {
                                if (state.isGeneratingMedia) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Generating…", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(
                                        imageVector = if (activeMode == 2) Icons.Rounded.MovieCreation else Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Text(
                                        text = when (activeMode) {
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
        }
    }
}

@Composable
private fun StudioStatPill(text: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(100.dp),
        color = accent.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyStudioCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    cta: String,
    accent: Color,
    onClick: () -> Unit
) {
    val palette = LocalPulsePalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                Text(body, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
            }
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = palette.onPrimary),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(cta, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1)
            }
        }
    }
}
