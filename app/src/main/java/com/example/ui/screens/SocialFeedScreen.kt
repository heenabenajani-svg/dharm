package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DharmStarterData
import com.example.model.*
import com.example.ui.components.DharmAiOrb
import com.example.ui.components.LightboxPhotoItem
import com.example.ui.components.MemberAvatar
import com.example.ui.components.PhotoAddAndEditModal
import com.example.ui.components.SmoothIconAction
import com.example.ui.components.VideoReelCardWidget
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.workspaceBackdropTexture
import com.example.utils.FileInspector
import com.example.utils.SocialShareHelper
import com.example.viewmodel.WorkspaceUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocialFeedScreen(
    state: WorkspaceUiState,
    onReactHeart: (String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onAddComment: (String, String) -> Unit,
    onOpenStory: (String) -> Unit,
    onCreateStory: () -> Unit,
    onOpenAiStudio: (Int) -> Unit,
    onInspectAttachment: (AttachmentItem) -> Unit,
    onRemixAttachment: (AttachmentItem) -> Unit,
    onExportMp4: (String, String) -> Unit,
    onOpenChat: (String) -> Unit,
    onShowToast: (String, String) -> Unit,
    onOpenInsights: () -> Unit = {},
    onPublishPhotoPost: (photoUri: String, caption: String, targetChatId: String?) -> Unit = { _, _, _ -> },
    onEditPostPhoto: (messageId: String, attachment: AttachmentItem) -> Unit = { _, _ -> },
    onGenerateAiCaption: (topic: String, onCaptionReady: (String) -> Unit) -> Unit = { _, _ -> },
    onOpenPhotoLightbox: (LightboxPhotoItem) -> Unit = {},
    onReplyComment: (messageId: String, text: String, replyToAuthor: String?) -> Unit = { id, txt, _ -> onAddComment(id, txt) },
    onToggleCommentLike: (messageId: String, commentId: String) -> Unit = { _, _ -> },
    onDeleteComment: (messageId: String, commentId: String) -> Unit = { _, _ -> },
    onSuggestAiComment: (postText: String, onReady: (String) -> Unit) -> Unit = { _, _ -> },
    onOpenReelCreator: (initialMode: Int) -> Unit = { _ -> },
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    var feedTab by remember { mutableIntStateOf(0) } // 0=Feed, 1=Reels, 2=Saved
    var commentTargetMessageId by remember { mutableStateOf<String?>(null) }
    var showCreatePhotoPostDialog by remember { mutableStateOf(false) }

    val mediaPosts = remember(state.messages) {
        state.messages.filter {
            !it.deletedForMe && !it.deletedForEveryone &&
                (it.videoReel != null || it.attachments.any { att -> FileInspector.isImagePreviewable(att.extension) } ||
                    (it.kind == MessageKind.AI_RESPONSE && it.text.length > 40))
        }.reversed()
    }
    val reelsPosts = remember(state.messages) {
        state.messages.filter { !it.deletedForMe && !it.deletedForEveryone && it.videoReel != null }.reversed()
    }
    val savedPosts = remember(state.messages) {
        state.messages.filter { !it.deletedForMe && !it.deletedForEveryone && (it.isBookmarked || it.isStarred) }.reversed()
    }

    val displayedPosts = when (feedTab) {
        1 -> reelsPosts
        2 -> savedPosts
        else -> mediaPosts
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .workspaceBackdropTexture(palette, state.settings.textureStyle)
    ) {
        // Bold Featured Creator & Social Stage Banner
        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            com.example.ui.components.SangamGradientHeroBanner(
                imageRes = R.drawable.img_sangam_social_stage_1798187468579,
                eyebrow = "SOCIAL • REELS LIVE",
                title = "Reels & Feed",
                subtitle = "${reelsPosts.size} Reels • ${mediaPosts.size} Posts • ${savedPosts.size} Saved",
                contentDescription = "Sangam Social Feed & Reels",
                accentColor = Color(0xFFE1306C),
                height = 120.dp,
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            IconButton(onClick = { showCreatePhotoPostDialog = true }, modifier = Modifier.testTag("social_post_photo_button")) {
                                Icon(Icons.Rounded.AddPhotoAlternate, "Post Photo", tint = Color.White)
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            IconButton(onClick = onOpenInsights, modifier = Modifier.testTag("social_insights_button")) {
                                Icon(Icons.Rounded.Insights, "Creator Insights & Highlights", tint = Color(0xFF7DD3FC))
                            }
                        }
                    }
                },
                footer = {
                    Button(
                        onClick = { onOpenReelCreator(0) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE1306C),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(100.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("social_create_reel_camera_btn")
                    ) {
                        Icon(Icons.Rounded.Videocam, "Add Reel", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create Reel", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onCreateStory,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(100.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AddBox, "Post Story", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Story", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                    }
                }
            )
        }

        // Story Tray (IG Gradient Rings)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onCreateStory)
                        .padding(vertical = 2.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        MemberAvatar(
                            initials = state.currentUser.initials,
                            accentColor = palette.primary,
                            size = 54.dp,
                            photoUrl = state.currentUser.photoUrl
                        )
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(palette.primary)
                                .border(2.dp, palette.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, "Add Story", tint = palette.onPrimary, modifier = Modifier.size(12.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Your Story", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary, maxLines = 1)
                }
            }
            items(state.stories, key = { it.id }) { story ->
                val author = state.members.firstOrNull { it.id == story.authorId }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(66.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenStory(story.id) }
                        .padding(vertical = 2.dp)
                ) {
                    MemberAvatar(
                        initials = author?.initials ?: "DM",
                        accentColor = Color(story.accentHex),
                        size = 54.dp,
                        hasUnviewedStory = !story.isViewed,
                        photoUrl = author?.photoUrl
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = author?.name?.substringBefore(" ") ?: "Story",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (story.isViewed) palette.textMuted else palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Snapgram Highlights Row
        if (state.highlights.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(state.highlights, key = { it.id }) { hl ->
                    AssistChip(
                        onClick = onOpenInsights,
                        label = { Text("${hl.emoji} ${hl.title}", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                item {
                    AssistChip(
                        onClick = onOpenInsights,
                        leadingIcon = { Icon(Icons.Rounded.Add, null, modifier = Modifier.size(14.dp)) },
                        label = { Text("Insights", style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        // Feed / Reels / Saved Segmented Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(0, "Feed (${mediaPosts.size})", Icons.Rounded.GridView),
                Triple(1, "Reels (${reelsPosts.size})", Icons.Rounded.PlayCircle),
                Triple(2, "Saved (${savedPosts.size})", Icons.Rounded.Bookmark)
            ).forEach { (idx, label, icon) ->
                val selected = feedTab == idx
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) palette.primary else palette.surfaceElevated,
                    border = BorderStroke(1.dp, if (selected) palette.primary else palette.hairlineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { feedTab = idx }
                        .testTag("social_tab_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            icon, null,
                            tint = if (selected) palette.onPrimary else palette.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) palette.onPrimary else palette.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // How to Add a Reel guide strip inside Reels tab
        AnimatedVisibility(visible = feedTab == 1) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "How to Add a Reel (Camera / Gallery)",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            "1→2→3→4",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = palette.primary
                        )
                    }
                    Text(
                        "1. Capture live camera shots or pick video/photos from Gallery  •  2. Edit filters, speed, crop & music mood  •  3. Generate AI Caption & #hashtags  •  4. Post to Reels & Chats",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onOpenReelCreator(0) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reels_guide_camera_btn")
                        ) {
                            Icon(Icons.Rounded.Videocam, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Camera", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenReelCreator(1) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("reels_guide_gallery_btn")
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gallery Edit", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenAiStudio(2) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("reels_guide_ai_btn")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AI", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (displayedPosts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(28.dp), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 160.dp, height = 210.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.dp, palette.primary.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_reels_showcase_1797951525651),
                            contentDescription = "Sangam AI Reels Showcase",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Text(
                        text = when (feedTab) {
                            1 -> "No Video Reels Yet"
                            2 -> "Nothing Saved Yet"
                            else -> "Your Feed Is Ready"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    Text(
                        text = when (feedTab) {
                            1 -> "Create a multi-scene 24fps AI reel in Studio to watch and share it directly to Snapgram & ChatLine."
                            2 -> "Bookmark or star any post, photo, or reel to keep it in your private collection."
                            else -> "Generate an AI photo or share a photo in any chat to see it appear here."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (feedTab == 0) {
                            OutlinedButton(onClick = { showCreatePhotoPostDialog = true }) {
                                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Post Photo")
                            }
                        }
                        Button(
                            onClick = { onOpenAiStudio(if (feedTab == 1) 2 else 0) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (feedTab == 1) "Create AI Reel" else "Open AI Studio")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(displayedPosts, key = { it.id }) { post ->
                    val author = state.members.firstOrNull { it.id == post.senderId }
                    val thread = state.threads.firstOrNull { it.id == post.chatId }
                    SocialPostCard(
                        post = post,
                        author = author,
                        threadTitle = thread?.title ?: "Sangam",
                        onHeart = { onReactHeart(post.id) },
                        onToggleBookmark = { onToggleBookmark(post.id) },
                        onOpenComments = { commentTargetMessageId = post.id },
                        onInspectAttachment = onInspectAttachment,
                        onRemixAttachment = onRemixAttachment,
                        onEditPhoto = { att -> onEditPostPhoto(post.id, att) },
                        onZoomPhoto = { att ->
                            onOpenPhotoLightbox(
                                LightboxPhotoItem(
                                    title = author?.name ?: "Post Photo",
                                    photoUrl = att.uriString,
                                    fallbackName = author?.name ?: "Sangam",
                                    sizeBytes = att.sizeBytes
                                )
                            )
                        },
                        onExportMp4 = onExportMp4,
                        onOpenChat = { onOpenChat(post.chatId) },
                        onShareWhatsApp = {
                            val media = post.videoReel?.mp4FilePath ?: post.attachments.firstOrNull()?.uriString
                            val mime = if (post.videoReel?.mp4FilePath != null) "video/mp4" else "image/*"
                            val status = SocialShareHelper.shareToChatLine(context, post.text.ifBlank { post.videoReel?.title ?: "Shared from Sangam" }, media, mime)
                            onShowToast("ChatLine Share", status)
                        },
                        onShareInstagramStory = {
                            val media = post.videoReel?.mp4FilePath ?: post.attachments.firstOrNull()?.uriString
                            val mime = if (post.videoReel?.mp4FilePath != null) "video/mp4" else "image/*"
                            val status = SocialShareHelper.shareToSnapgramStory(context, media, mime, post.text)
                            onShowToast("Snapgram Story", status)
                        },
                        onShareInstagramFeed = {
                            val media = post.videoReel?.mp4FilePath ?: post.attachments.firstOrNull()?.uriString
                            val mime = if (post.videoReel?.mp4FilePath != null) "video/mp4" else "image/*"
                            val status = SocialShareHelper.shareToSnapgramFeed(context, post.text, media, mime)
                            onShowToast("Snapgram Feed", status)
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(10.dp)) }
            }
        }
    }

    if (showCreatePhotoPostDialog) {
        SnapgramCreatePhotoPostDialog(
            threads = state.threads,
            defaultChatId = state.selectedChatId ?: com.example.data.DharmStarterData.DHARM_AI_CHAT_ID,
            onDismiss = { showCreatePhotoPostDialog = false },
            onGenerateAiCaption = onGenerateAiCaption,
            onPublish = { photoUri, caption, targetChatId ->
                onPublishPhotoPost(photoUri, caption, targetChatId)
                showCreatePhotoPostDialog = false
            }
        )
    }

    // Reworked Easy Comments Sheet
    commentTargetMessageId?.let { targetId ->
        val post = state.messages.firstOrNull { it.id == targetId }
        if (post != null) {
            var draftComment by rememberSaveable(targetId) { mutableStateOf("") }
            var replyToAuthor by rememberSaveable(targetId) { mutableStateOf<String?>(null) }
            var sortNewestFirst by rememberSaveable(targetId) { mutableStateOf(true) }
            val displayedComments = remember(post.comments, sortNewestFirst) {
                if (sortNewestFirst) post.comments.reversed() else post.comments
            }
            val sendCommentAction = {
                if (draftComment.isNotBlank()) {
                    onReplyComment(post.id, draftComment.trim(), replyToAuthor)
                    draftComment = ""
                    replyToAuthor = null
                }
            }
            ModalBottomSheet(
                onDismissRequest = { commentTargetMessageId = null },
                containerColor = palette.surface,
                contentColor = palette.textPrimary
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 320.dp, max = 590.dp)
                        .padding(horizontal = 18.dp)
                        .imePadding()
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Comments (${post.comments.size})", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            Text("Like, reply @author, delete yours, or tap AI Suggest", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                        FilterChip(
                            selected = sortNewestFirst,
                            onClick = { sortNewestFirst = !sortNewestFirst },
                            label = { Text(if (sortNewestFirst) "Newest" else "Oldest", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("comments_sort_chip")
                        )
                        IconButton(onClick = { commentTargetMessageId = null }) {
                            Icon(Icons.Rounded.Close, "Close comments", tint = palette.textMuted)
                        }
                    }
                    HorizontalDivider(color = palette.hairlineBorder)
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (displayedComments.isEmpty()) {
                            item {
                                Text(
                                    "No comments yet — tap AI Suggest or a quick reaction below!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    modifier = Modifier.padding(vertical = 18.dp)
                                )
                            }
                        } else {
                            items(displayedComments, key = { it.id }) { c ->
                                val isMine = c.authorId.isBlank() || c.authorId == state.currentUser.id
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = palette.surfaceElevated.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier.clickable {
                                                commentTargetMessageId = null
                                                onOpenChat(post.chatId)
                                            }
                                        ) {
                                            MemberAvatar(
                                                initials = c.authorName.take(2).uppercase(),
                                                accentColor = palette.primary,
                                                size = 34.dp
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(c.authorName, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                                Text(c.timestampLabel, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                            }
                                            if (!c.replyToAuthor.isNullOrBlank()) {
                                                Text(
                                                    text = "Replying to @${c.replyToAuthor}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.secondary
                                                )
                                            }
                                            Text(c.text, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = { onToggleCommentLike(post.id, c.id) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (c.likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                                        contentDescription = "Like comment",
                                                        tint = if (c.likedByMe) Color(0xFFFF3B6B) else palette.textMuted,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (c.likeCount > 0) "${c.likeCount}" else "Like",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (c.likedByMe) Color(0xFFFF3B6B) else palette.textMuted
                                                    )
                                                }
                                                TextButton(
                                                    onClick = { replyToAuthor = c.authorName },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text("Reply", style = MaterialTheme.typography.labelSmall, color = palette.primary)
                                                }
                                                if (isMine) {
                                                    TextButton(
                                                        onClick = { onDeleteComment(post.id, c.id) },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Text("Delete", style = MaterialTheme.typography.labelSmall, color = palette.danger)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    AnimatedVisibility(visible = replyToAuthor != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.secondary.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Replying to @${replyToAuthor.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.secondary
                            )
                            TextButton(onClick = { replyToAuthor = null }) {
                                Text("Cancel", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            AssistChip(
                                onClick = {
                                    onSuggestAiComment(post.text) { suggestion ->
                                        draftComment = suggestion
                                    }
                                },
                                leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = palette.secondary, modifier = Modifier.size(15.dp)) },
                                label = { Text("AI Suggest", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)) },
                                modifier = Modifier.testTag("ai_suggest_comment_chip")
                            )
                        }
                        items(listOf("❤️ Love this!", "🔥 Awesome", "👍 Agreed", "👏 Well done!", "🙌 Thanks!")) { quickText ->
                            AssistChip(
                                onClick = { onReplyComment(post.id, quickText, replyToAuthor) },
                                label = { Text(quickText, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draftComment,
                            onValueChange = { draftComment = it },
                            placeholder = { Text(if (replyToAuthor != null) "Reply to @$replyToAuthor…" else "Write a comment…") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Send
                            ),
                            keyboardActions = KeyboardActions(onSend = { sendCommentAction() }),
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier.weight(1f).testTag("feed_comment_input")
                        )
                        IconButton(
                            onClick = sendCommentAction,
                            enabled = draftComment.isNotBlank(),
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(if (draftComment.isNotBlank()) palette.primary else palette.surfaceElevated)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Send,
                                "Post comment",
                                tint = if (draftComment.isNotBlank()) palette.onPrimary else palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SocialPostCard(
    post: ChatMessage,
    author: TeamMember?,
    threadTitle: String,
    onHeart: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenComments: () -> Unit,
    onInspectAttachment: (AttachmentItem) -> Unit,
    onRemixAttachment: (AttachmentItem) -> Unit,
    onEditPhoto: (AttachmentItem) -> Unit,
    onZoomPhoto: (AttachmentItem) -> Unit,
    onExportMp4: (String, String) -> Unit,
    onOpenChat: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onShareInstagramStory: () -> Unit,
    onShareInstagramFeed: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val heartReaction = post.reactions.firstOrNull { it.emoji == "❤️" }
    val likedByMe = heartReaction?.userIds?.contains(DharmStarterData.CURRENT_USER_ID) == true
    val likeCount = heartReaction?.userIds?.size ?: 0
    var showDoubleTapHeart by remember { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }
    val imageAtt = post.attachments.firstOrNull { it.uriString != null && FileInspector.isImagePreviewable(it.extension) }

    LaunchedEffect(showDoubleTapHeart) {
        if (showDoubleTapHeart) {
            delay(650)
            showDoubleTapHeart = false
        }
    }

    val heartScale by animateFloatAsState(
        targetValue = if (showDoubleTapHeart) 1.25f else 0.6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "double_tap_heart"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.hairlineBorder)
    ) {
        Column {
            // IG Author Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenChat)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (post.senderId == DharmStarterData.DHARM_AI_ID) {
                        DharmAiOrb(size = 36.dp)
                    } else {
                        MemberAvatar(
                            initials = author?.initials ?: "DM",
                            accentColor = Color(author?.accentHex ?: 0xFF00F5A0),
                            size = 36.dp,
                            hasUnviewedStory = true,
                            photoUrl = author?.photoUrl
                        )
                    }
                    Column {
                        Text(author?.name ?: "Sangam", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                        Text("$threadTitle • ${post.timestampLabel}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Box {
                    IconButton(onClick = { showShareMenu = true }) {
                        Icon(Icons.Rounded.MoreVert, "Post options", tint = palette.textSecondary)
                    }
                    DropdownMenu(expanded = showShareMenu, onDismissRequest = { showShareMenu = false }) {
                        if (imageAtt != null) {
                            DropdownMenuItem(
                                text = { Text("Edit Photo (Filter / Crop)") },
                                leadingIcon = { Icon(Icons.Rounded.Tune, null, tint = palette.primary) },
                                onClick = { showShareMenu = false; onEditPhoto(imageAtt) }
                            )
                            DropdownMenuItem(
                                text = { Text("Zoom Photo (Lightbox)") },
                                leadingIcon = { Icon(Icons.Rounded.ZoomIn, null, tint = palette.secondary) },
                                onClick = { showShareMenu = false; onZoomPhoto(imageAtt) }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Share via ChatLine") },
                            leadingIcon = { Icon(Icons.Rounded.Chat, null, tint = Color(0xFF25D366)) },
                            onClick = { showShareMenu = false; onShareWhatsApp() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share to Snapgram Story") },
                            leadingIcon = { Icon(Icons.Rounded.AutoStories, null, tint = Color(0xFFE1306C)) },
                            onClick = { showShareMenu = false; onShareInstagramStory() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share to Snapgram Feed") },
                            leadingIcon = { Icon(Icons.Rounded.PhotoCamera, null, tint = palette.tertiary) },
                            onClick = { showShareMenu = false; onShareInstagramFeed() }
                        )
                        if (imageAtt != null) {
                            DropdownMenuItem(
                                text = { Text("Remix with AI") },
                                leadingIcon = { Icon(Icons.Rounded.Brush, null, tint = palette.primary) },
                                onClick = { showShareMenu = false; onRemixAttachment(imageAtt) }
                            )
                        }
                    }
                }
            }

            // Media Viewport with Double-Tap Heart Gesture
            if (post.videoReel != null) {
                Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                    VideoReelCardWidget(
                        reel = post.videoReel,
                        onExportMp4 = onExportMp4,
                        comments = post.comments,
                        onOpenComments = onOpenComments
                    )
                }
            } else if (imageAtt != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .background(Color.Black)
                        .combinedClickable(
                            onClick = { onInspectAttachment(imageAtt) },
                            onDoubleClick = {
                                if (!likedByMe) onHeart()
                                showDoubleTapHeart = true
                            }
                        )
                ) {
                    AsyncImage(
                        model = imageAtt.uriString,
                        contentDescription = imageAtt.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showDoubleTapHeart,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFF3B6B),
                            modifier = Modifier.size(84.dp).graphicsLayer {
                                scaleX = heartScale
                                scaleY = heartScale
                            }
                        )
                    }
                }
            }

            // IG Action Bar (Smooth Animated Like, Comment, Share WA/IG, Bookmark)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SmoothIconAction(
                        icon = if (likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Like post",
                        tint = if (likedByMe) Color(0xFFFF3B6B) else palette.textPrimary,
                        isActive = likedByMe,
                        onClick = onHeart
                    )
                    IconButton(onClick = onOpenComments) {
                        Icon(Icons.Outlined.ChatBubbleOutline, "Comments", tint = palette.textPrimary)
                    }
                    IconButton(onClick = onShareWhatsApp) {
                        Icon(Icons.Rounded.Chat, "Share via ChatLine", tint = Color(0xFF25D366))
                    }
                    IconButton(onClick = onShareInstagramStory) {
                        Icon(Icons.Rounded.AutoStories, "Share to Snapgram Story", tint = Color(0xFFE1306C))
                    }
                }
                SmoothIconAction(
                    icon = if (post.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Save post",
                    tint = if (post.isBookmarked) palette.primary else palette.textPrimary,
                    isActive = post.isBookmarked,
                    onClick = onToggleBookmark
                )
            }

            // Likes + Caption + Comments count
            Column(
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (likeCount > 0) {
                    Text(
                        text = "$likeCount ${if (likeCount == 1) "like" else "likes"}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                }
                if (post.text.isNotBlank()) {
                    Text(
                        text = post.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (post.comments.isNotEmpty() || post.videoReel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onOpenComments),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = if (post.comments.isEmpty()) "Add a comment to this reel…" else "View all ${post.comments.size} comments",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = if (post.comments.isEmpty()) palette.primary else palette.textMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapgramCreatePhotoPostDialog(
    threads: List<ChatThread>,
    defaultChatId: String,
    onDismiss: () -> Unit,
    onGenerateAiCaption: (topic: String, onCaptionReady: (String) -> Unit) -> Unit,
    onPublish: (photoUri: String, caption: String, targetChatId: String?) -> Unit
) {
    val palette = LocalPulsePalette.current
    var photoUri by remember { mutableStateOf<String?>(null) }
    var caption by remember { mutableStateOf("") }
    var selectedChatId by remember { mutableStateOf(defaultChatId) }
    var showPhotoEditor by remember { mutableStateOf(false) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("New Snapgram Photo Post", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close", tint = palette.textMuted)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surfaceElevated)
                        .clickable { showPhotoEditor = true }
                        .testTag("snapgram_post_photo_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    if (photoUri != null) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Selected post photo",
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
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null, tint = palette.primary, modifier = Modifier.size(36.dp))
                            Text("Tap to add & edit photo", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                        }
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption & #hashtags") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("snapgram_post_caption_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AssistChip(
                        onClick = {
                            onGenerateAiCaption(caption.ifBlank { "Studio product update" }) { aiCap ->
                                caption = aiCap
                            }
                        },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = palette.secondary, modifier = Modifier.size(16.dp)) },
                        label = { Text("AI Caption ✨") }
                    )
                    Text("Target chat:", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(threads, key = { it.id }) { t ->
                        FilterChip(
                            selected = selectedChatId == t.id,
                            onClick = { selectedChatId = t.id },
                            label = { Text(t.title.take(18)) }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { photoUri?.let { onPublish(it, caption, selectedChatId) } },
                        enabled = photoUri != null,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.testTag("snapgram_publish_post_button")
                    ) {
                        Text("Publish Photo", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showPhotoEditor) {
        PhotoAddAndEditModal(
            title = "Post Photo Editor",
            initialUriString = photoUri,
            onDismiss = { showPhotoEditor = false },
            onApplyPhoto = { uri ->
                photoUri = uri
                showPhotoEditor = false
            }
        )
    }
}
