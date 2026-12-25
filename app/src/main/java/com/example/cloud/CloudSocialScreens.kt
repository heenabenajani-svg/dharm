package com.example.cloud

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.DharmExoVideoPlayer
import com.example.ui.theme.LocalPulsePalette

@Composable
fun DharmCloudAuthCard(
    onSignedIn: () -> Unit,
    onContinueOffline: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = palette.surfaceElevated,
        shadowElevation = 12.dp,
        border = BorderStroke(
            1.2.dp,
            Brush.linearGradient(
                listOf(palette.primary.copy(alpha = 0.72f), palette.secondary.copy(alpha = 0.48f))
            )
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(palette.primary.copy(alpha = if (palette.isDark) 0.14f else 0.08f), Color.Transparent)
                    )
                )
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(palette.primary, palette.secondary))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CloudSync, contentDescription = "Sangam Cloud Sync", tint = Color.Black, modifier = Modifier.size(32.dp))
            }
            Text(
                "Sign in to Sangam Cloud",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = palette.textPrimary
            )
            Text(
                "Sync your profile, friends, posts, reels, stories, DMs, and live WebRTC calls between Android (sangam.apk) and the Netlify Web App with zero custom server.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textMuted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = palette.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f))
                ) {
                    Text("P2P WebRTC Calls", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = palette.success.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, palette.success.copy(alpha = 0.4f))
                ) {
                    Text("Zero Server", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.success, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }

            errorMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.danger.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = palette.danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
                }
            }

            Button(
                onClick = {
                    isLoading = true
                    errorMessage = null
                    launchInteractiveGoogleSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignedIn = {
                            isLoading = false
                            onSignedIn()
                        },
                        onCancelled = {
                            isLoading = false
                        },
                        onError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        }
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = palette.onPrimary)
                } else {
                    Icon(Icons.Rounded.AccountCircle, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign in with Google", fontWeight = FontWeight.Bold)
                }
            }

            TextButton(
                onClick = onContinueOffline,
                modifier = Modifier.testTag("continue_offline_button")
            ) {
                Text("Continue in Offline Workspace", color = palette.textMuted)
            }

            var showLoginSettings by remember { mutableStateOf(false) }
            OutlinedButton(
                onClick = { showLoginSettings = true },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(44.dp).testTag("login_settings_button")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = "Login settings", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Settings & Admin Access")
            }

            if (showLoginSettings) {
                AlertDialog(
                    onDismissRequest = { showLoginSettings = false },
                    title = { Text("Settings & Help") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("• Language & Theme: Editable inside Workspace Hub → Customize.", style = MaterialTheme.typography.bodySmall)
                            Text("• Privacy & Terms: Scoped device storage, no private chats used for ads.", style = MaterialTheme.typography.bodySmall)
                            Text("• Account Recovery: Verify registered email/SIM inside Verification tab.", style = MaterialTheme.typography.bodySmall)
                            Text("• Secure Admin Access: Separate salted SHA-256 passphrase + MFA inside Workspace Hub → Super Admin (zero hardcoded passwords).", style = MaterialTheme.typography.bodySmall)
                            Text("• App Version: Sangam Cross-Platform v2.0", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    },
                    confirmButton = {
                        Button(onClick = { showLoginSettings = false }, shape = RoundedCornerShape(14.dp)) {
                            Text("Close")
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSocialHubModal(
    currentUserId: String,
    viewModel: CloudSocialViewModel,
    onDismiss: () -> Unit,
    onSignedOut: () -> Unit,
    onStartCloudCall: (peerUid: String, peerName: String, convId: String, isVideo: Boolean) -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val directoryState by viewModel.directoryState.collectAsStateWithLifecycle()
    val requestsState by viewModel.friendRequestsState.collectAsStateWithLifecycle()
    val convsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val notifsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val activeConvId by viewModel.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val activeCommentsPostId by viewModel.activeCommentsPostId.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activeCommentsState.collectAsStateWithLifecycle()
    val toast by viewModel.actionToast.collectAsStateWithLifecycle()

    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Feed", "People", "Chats", "Alerts", "Profile")

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeToast()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.background,
        contentColor = palette.textPrimary
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 520.dp, max = 760.dp),
            containerColor = palette.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    palette.primary.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val isEmailVerified = remember {
                            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.isEmailVerified == true
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.CloudDone, null, tint = palette.primary, modifier = Modifier.size(22.dp))
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Sangam Cloud Live", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E))
                                )
                            }
                            Text(
                                text = if (isEmailVerified) "Verified Google Account • Live Web & Android Sync" else "Synced with Netlify Web & Android",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEmailVerified) palette.success else palette.primary
                            )
                        }
                    }
                    Row {
                        IconButton(
                            onClick = {
                                performGoogleSignOut(credentialManager, scope, onSignedOut)
                            },
                            modifier = Modifier.testTag("cloud_sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, "Sign out", tint = palette.textMuted)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, "Close cloud hub", tint = palette.textMuted)
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                PrimaryTabRow(selectedTabIndex = tabIndex, containerColor = palette.surface) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = tabIndex == idx,
                            onClick = {
                                tabIndex = idx
                                viewModel.openConversation(null)
                                viewModel.openComments(null)
                            },
                            text = { Text(title, maxLines = 1) }
                        )
                    }
                }

                when (tabIndex) {
                    0 -> CloudFeedTab(
                        currentUserId = currentUserId,
                        postsState = postsState,
                        directoryState = directoryState,
                        activeCommentsPostId = activeCommentsPostId,
                        activeCommentsState = activeCommentsState,
                        onPublish = { kind, cap, url, mType -> viewModel.publishPost(kind, cap, url, mType) },
                        onToggleLike = { viewModel.toggleLike(it) },
                        onOpenComments = { viewModel.openComments(it) },
                        onAddComment = { post, txt -> viewModel.addComment(post, txt) },
                        onDeleteComment = { postId, commentId -> viewModel.deleteComment(postId, commentId) },
                        onStartChatWithAuthor = { peer ->
                            viewModel.startDm(peer)
                            tabIndex = 2
                        }
                    )
                    1 -> CloudPeopleTab(
                        currentUserId = currentUserId,
                        myProfile = (profileState as? CloudUiState.Success)?.data,
                        directoryState = directoryState,
                        requestsState = requestsState,
                        onConnectByHandle = { query ->
                            viewModel.connectByHandleOrCode(query) { _, _ ->
                                tabIndex = 2
                            }
                        },
                        onSendRequest = { viewModel.sendFriendRequest(it) },
                        onRespond = { req, accept -> viewModel.respondFriendRequest(req, accept) },
                        onMessage = { peer ->
                            viewModel.startDm(peer)
                            tabIndex = 2
                        },
                        onCallPeer = { peer, isVideo ->
                            val dmConvId = "dm_" + listOf(currentUserId, peer.userId).sorted().joinToString("_").take(96)
                            onStartCloudCall(peer.userId, peer.displayName, dmConvId, isVideo)
                        }
                    )
                    2 -> CloudChatsTab(
                        currentUserId = currentUserId,
                        convsState = convsState,
                        directoryState = directoryState,
                        activeConvId = activeConvId,
                        messagesState = activeMessagesState,
                        onSelectConv = { viewModel.openConversation(it) },
                        onSend = { conv, msg, mType -> viewModel.sendMessage(conv, msg, mType) },
                        onCreateGroup = { title, uids -> viewModel.createGroup(title, uids) },
                        onDeleteMessage = { convId, msgId -> viewModel.deleteMessage(convId, msgId) },
                        onStartCall = { conv, isVideo ->
                            val peer = viewModel.resolvePeerForConversation(conv)
                            if (peer != null) {
                                onStartCloudCall(peer.userId, peer.displayName, conv.id, isVideo)
                            }
                        }
                    )
                    3 -> CloudNotificationsTab(
                        notifsState = notifsState,
                        onMarkSeen = { viewModel.markNotificationSeen(it) }
                    )
                    else -> CloudProfileTab(
                        profileState = profileState,
                        onSave = { name, handle, bio, status -> viewModel.updateProfile(name, handle, bio, status) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudFeedTab(
    currentUserId: String,
    postsState: CloudUiState<List<CloudSocialPost>>,
    directoryState: CloudUiState<List<CloudDirectoryEntry>>,
    activeCommentsPostId: String?,
    activeCommentsState: CloudUiState<List<CloudPostComment>>,
    onPublish: (String, String, String?, String) -> Unit,
    onToggleLike: (CloudSocialPost) -> Unit,
    onOpenComments: (String?) -> Unit,
    onAddComment: (CloudSocialPost, String) -> Unit,
    onDeleteComment: (String, String) -> Unit = { _, _ -> },
    onStartChatWithAuthor: (CloudDirectoryEntry) -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    var caption by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("post") }
    var feedFilter by remember { mutableStateOf("all") }
    var commentDraft by rememberSaveable { mutableStateOf("") }
    var replyTargetName by remember { mutableStateOf<String?>(null) }
    var commentSortNewest by remember { mutableStateOf(true) }
    var likedCommentIds by remember { mutableStateOf(setOf<String>()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("post", "reel", "story", "status")) { k ->
                            FilterChip(
                                selected = kind == k,
                                onClick = { kind = k },
                                label = { Text(k.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        placeholder = { Text("Share a live $kind with Android & Web users…") },
                        modifier = Modifier.fillMaxWidth().testTag("cloud_post_caption_input")
                    )
                    OutlinedTextField(
                        value = mediaUrl,
                        onValueChange = { mediaUrl = it },
                        placeholder = { Text("Optional photo/video HTTPS URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val cleanCaption = com.example.utils.SecurityUtils.sanitizeInputText(caption, 2000)
                            val cleanUrl = mediaUrl.trim().takeIf { com.example.utils.SecurityUtils.isSafeExternalUrl(it) }
                            val mType = when {
                                cleanUrl == null -> "text"
                                cleanUrl.endsWith(".mp4", true) || kind == "reel" -> "video"
                                else -> "image"
                            }
                            onPublish(kind, cleanCaption, cleanUrl, mType)
                            caption = ""
                            mediaUrl = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.align(Alignment.End).testTag("cloud_post_publish_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Publish Live")
                    }
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("all", "post", "reel", "story", "status")) { f ->
                    FilterChip(
                        selected = feedFilter == f,
                        onClick = { feedFilter = f },
                        label = { Text(f.replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
        }

        when (postsState) {
            is CloudUiState.Loading, CloudUiState.Idle -> item { CircularProgressIndicator(color = palette.primary) }
            is CloudUiState.Error -> item { Text(postsState.message, color = palette.danger) }
            is CloudUiState.Success -> {
                val filteredPosts = if (feedFilter == "all") postsState.data else postsState.data.filter { it.kind == feedFilter }
                if (filteredPosts.isEmpty()) {
                    item { Text("No ${if (feedFilter == "all") "cloud" else feedFilter} posts yet. Publish one above!", color = palette.textMuted) }
                }
                items(filteredPosts, key = { it.id }) { post ->
                    val liked = currentUserId in post.likedByUids
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val directoryPeers = (directoryState as? CloudUiState.Success)?.data.orEmpty()
                            val targetPeer = directoryPeers.firstOrNull { it.userId == post.authorId }
                                ?: CloudDirectoryEntry(
                                    userId = post.authorId,
                                    displayName = post.authorName,
                                    handle = post.authorHandle,
                                    photoUrl = post.authorPhotoUrl
                                )
                            val canChatAuthor = post.authorId.isNotBlank() && post.authorId != currentUserId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .let { mod ->
                                        if (canChatAuthor) mod.clickable { onStartChatWithAuthor(targetPeer) } else mod
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(palette.primary.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!post.authorPhotoUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = post.authorPhotoUrl,
                                            contentDescription = post.authorName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = post.authorName.take(2).uppercase(),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.primary
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(post.authorName, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                    Text("@${post.authorHandle} • ${post.kind.uppercase()}", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                                }
                                if (canChatAuthor) {
                                    AssistChip(
                                        onClick = { onStartChatWithAuthor(targetPeer) },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = palette.primary, modifier = Modifier.size(15.dp)) },
                                        label = { Text("Chat", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            if (post.caption.isNotBlank()) {
                                Text(post.caption, color = palette.textPrimary)
                            }
                            if (!post.mediaUrl.isNullOrBlank() && post.mediaType == "image") {
                                AsyncImage(
                                    model = post.mediaUrl,
                                    contentDescription = post.caption,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .let { mod ->
                                            if (canChatAuthor) mod.clickable { onStartChatWithAuthor(targetPeer) } else mod
                                        }
                                )
                            } else if (!post.mediaUrl.isNullOrBlank() && post.mediaType == "video") {
                                DharmExoVideoPlayer(
                                    mediaUriOrPath = post.mediaUrl,
                                    autoPlay = false,
                                    loop = true,
                                    showNativeControls = true,
                                    modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(12.dp))
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { onToggleLike(post) }) {
                                    Icon(
                                        if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Like",
                                        tint = if (liked) palette.danger else palette.textMuted
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("${post.likesCount}", color = palette.textPrimary)
                                }
                                TextButton(onClick = {
                                    onOpenComments(if (activeCommentsPostId == post.id) null else post.id)
                                }) {
                                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Comments", tint = palette.textMuted)
                                    Spacer(Modifier.width(4.dp))
                                    Text("${post.commentsCount}", color = palette.textPrimary)
                                }
                                TextButton(onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${post.authorName} (@${post.authorHandle}) on Sangam: ${post.caption}")
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Sangam Post"))
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share post", tint = palette.textMuted)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share", color = palette.textPrimary)
                                }
                            }
                            if (activeCommentsPostId == post.id) {
                                HorizontalDivider(color = palette.hairlineBorder)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Comments",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.textPrimary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            FilterChip(
                                                selected = commentSortNewest,
                                                onClick = { commentSortNewest = true },
                                                label = { Text("Newest", style = MaterialTheme.typography.labelSmall) }
                                            )
                                            FilterChip(
                                                selected = !commentSortNewest,
                                                onClick = { commentSortNewest = false },
                                                label = { Text("Oldest", style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                    when (activeCommentsState) {
                                        is CloudUiState.Success -> {
                                            if (activeCommentsState.data.isEmpty()) {
                                                Text("No comments yet — tap a quick reply or write below!", style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                                            }
                                            val displayComments = if (commentSortNewest) activeCommentsState.data.reversed() else activeCommentsState.data
                                            displayComments.forEach { c ->
                                                val cLiked = c.id in likedCommentIds
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = palette.surface,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.size(26.dp).clip(CircleShape).background(palette.primary.copy(alpha = 0.2f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(c.authorName.take(1).uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.primary)
                                                        }
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(c.authorName, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                                                            Text(c.text, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                likedCommentIds = if (cLiked) likedCommentIds - c.id else likedCommentIds + c.id
                                                            },
                                                            modifier = Modifier.minimumInteractiveComponentSize()
                                                        ) {
                                                            Icon(
                                                                if (cLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                                contentDescription = "Like comment",
                                                                tint = if (cLiked) palette.danger else palette.textMuted,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                replyTargetName = c.authorName
                                                                if (!commentDraft.startsWith("@${c.authorName}")) {
                                                                    commentDraft = "@${c.authorName} "
                                                                }
                                                            },
                                                            modifier = Modifier.minimumInteractiveComponentSize()
                                                        ) {
                                                            Icon(
                                                                Icons.Rounded.Reply,
                                                                contentDescription = "Reply to ${c.authorName}",
                                                                tint = palette.secondary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                        if (c.authorId == currentUserId) {
                                                            IconButton(
                                                                onClick = { onDeleteComment(post.id, c.id) },
                                                                modifier = Modifier.minimumInteractiveComponentSize()
                                                            ) {
                                                                Icon(Icons.Rounded.DeleteOutline, "Delete comment", tint = palette.danger, modifier = Modifier.size(16.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        is CloudUiState.Error -> Text(activeCommentsState.message, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                                        else -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                    }
                                    if (replyTargetName != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                "Replying to @${replyTargetName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.secondary
                                            )
                                            TextButton(onClick = { replyTargetName = null }) {
                                                Text("Clear", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(listOf("❤️ Love this!", "🔥 Nice!", "👍 Agreed", "👏 Congrats")) { quick ->
                                            AssistChip(
                                                onClick = { onAddComment(post, quick) },
                                                label = { Text(quick, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                    val submitCloudComment = {
                                        if (commentDraft.isNotBlank()) {
                                            onAddComment(post, commentDraft.trim())
                                            commentDraft = ""
                                            replyTargetName = null
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = commentDraft,
                                            onValueChange = { commentDraft = it },
                                            placeholder = { Text("Write a comment…") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(
                                                capitalization = KeyboardCapitalization.Sentences,
                                                imeAction = ImeAction.Send
                                            ),
                                            keyboardActions = KeyboardActions(onSend = { submitCloudComment() }),
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = submitCloudComment, enabled = commentDraft.isNotBlank()) {
                                            Icon(Icons.AutoMirrored.Rounded.Send, "Post comment", tint = if (commentDraft.isNotBlank()) palette.primary else palette.textMuted)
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

@Composable
private fun CloudPeopleTab(
    currentUserId: String,
    myProfile: CloudUserProfile?,
    directoryState: CloudUiState<List<CloudDirectoryEntry>>,
    requestsState: CloudUiState<List<CloudFriendRequest>>,
    onConnectByHandle: (String) -> Unit,
    onSendRequest: (CloudDirectoryEntry) -> Unit,
    onRespond: (CloudFriendRequest, Boolean) -> Unit,
    onMessage: (CloudDirectoryEntry) -> Unit,
    onCallPeer: (CloudDirectoryEntry, Boolean) -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var searchQuery by remember { mutableStateOf("") }
    var directConnectQuery by remember { mutableStateOf("") }
    var linkCopied by remember { mutableStateOf(false) }
    val myHandle = myProfile?.handle?.takeIf { it.isNotBlank() } ?: "user${currentUserId.take(5)}"
    val inviteLink = "https://sangam-workspace.netlify.app/?connect=@$myHandle"
    val incomingRequests = (requestsState as? CloudUiState.Success)?.data
        ?.filter { it.toUserId == currentUserId && it.status == "pending" }
        .orEmpty()

    LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.primary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Devices, null, tint = palette.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Instant Multi-Device Connect", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(
                                "Your ID: @$myHandle • ${currentUserId.take(8)} • Zero server relay",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(inviteLink))
                                linkCopied = true
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("copy_connect_link_btn")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (linkCopied) "Invite Link Copied" else "Copy Invite Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Connect with me live on Sangam (no custom server needed): $inviteLink")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Sangam Connect Link"))
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("share_connect_link_btn")
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = directConnectQuery,
                            onValueChange = { directConnectQuery = it },
                            placeholder = { Text("Enter peer @handle or ID…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("connect_handle_input")
                        )
                        Button(
                            onClick = {
                                if (directConnectQuery.isNotBlank()) {
                                    onConnectByHandle(directConnectQuery)
                                    directConnectQuery = ""
                                }
                            },
                            enabled = directConnectQuery.isNotBlank(),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("connect_now_btn")
                        ) {
                            Text("Connect")
                        }
                    }
                }
            }
        }
        if (incomingRequests.isNotEmpty()) {
            item { Text("Pending Friend Requests", fontWeight = FontWeight.Bold, color = palette.secondary) }
            items(incomingRequests, key = { it.id }) { req ->
                Surface(shape = RoundedCornerShape(14.dp), color = palette.surfaceElevated, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(req.fromDisplayName, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                        Row {
                            TextButton(onClick = { onRespond(req, true) }) { Text("Accept", color = palette.primary) }
                            TextButton(onClick = { onRespond(req, false) }) { Text("Decline", color = palette.danger) }
                        }
                    }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Live Directory (Android & Web)", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search by name or @handle…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        when (directoryState) {
            is CloudUiState.Error -> item { Text(directoryState.message, color = palette.danger) }
            is CloudUiState.Success -> {
                val cleanQ = searchQuery.trim().lowercase()
                val others = directoryState.data.filter {
                    it.userId != currentUserId &&
                        (cleanQ.isEmpty() || it.displayName.lowercase().contains(cleanQ) || it.handle.lowercase().contains(cleanQ))
                }
                if (others.isEmpty()) {
                    item { Text("Share the Netlify Web App or sangam.apk with friends — anyone who signs in appears here live!", color = palette.textMuted) }
                }
                val allRequests = (requestsState as? CloudUiState.Success)?.data.orEmpty()
                items(others, key = { it.userId }) { peer ->
                    val relStatus = allRequests.firstOrNull { peer.userId in it.participantUids }?.status
                    val addLabel = when (relStatus) {
                        "accepted" -> "Friends"
                        "pending" -> "Pending"
                        else -> "Add"
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = palette.surfaceElevated, border = BorderStroke(1.dp, palette.hairlineBorder), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(if (peer.online) palette.success else palette.textMuted.copy(alpha = 0.45f))
                                        )
                                        Text(peer.displayName, color = palette.textPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(
                                        "@${peer.handle} • ${if (peer.online) "Online now" else "Offline"} • ${peer.followersCount} followers",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textMuted
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = { onCallPeer(peer, false) },
                                    modifier = Modifier.testTag("peer_voice_call_${peer.userId}")
                                ) {
                                    Icon(Icons.Rounded.Call, "Voice call ${peer.displayName}", tint = palette.secondary)
                                }
                                IconButton(
                                    onClick = { onCallPeer(peer, true) },
                                    modifier = Modifier.testTag("peer_video_call_${peer.userId}")
                                ) {
                                    Icon(Icons.Rounded.VideoCall, "Video call ${peer.displayName}", tint = palette.primary)
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(
                                    onClick = { onSendRequest(peer) },
                                    enabled = relStatus != "accepted" && relStatus != "pending"
                                ) { Text(addLabel) }
                                FilledTonalButton(onClick = { onMessage(peer) }) {
                                    Text("Chat")
                                }
                            }
                        }
                    }
                }
            }
            else -> item { CircularProgressIndicator(color = palette.primary) }
        }
    }
}

@Composable
private fun CloudChatsTab(
    currentUserId: String,
    convsState: CloudUiState<List<CloudConversation>>,
    directoryState: CloudUiState<List<CloudDirectoryEntry>>,
    activeConvId: String?,
    messagesState: CloudUiState<List<CloudConversationMessage>>,
    onSelectConv: (String?) -> Unit,
    onSend: (CloudConversation, String, String) -> Unit,
    onCreateGroup: (String, List<String>) -> Unit,
    onDeleteMessage: (String, String) -> Unit = { _, _ -> },
    onStartCall: (CloudConversation, Boolean) -> Unit
) {
    val palette = LocalPulsePalette.current
    var draft by remember { mutableStateOf("") }
    var convFilter by remember { mutableStateOf("All") }
    var chatSearch by remember { mutableStateOf("") }
    var showGroupDialog by remember { mutableStateOf(false) }
    var groupTitle by remember { mutableStateOf("") }
    var selectedUids by remember { mutableStateOf(setOf<String>()) }
    val activeConv = (convsState as? CloudUiState.Success)?.data?.firstOrNull { it.id == activeConvId }

    if (showGroupDialog) {
        val members = (directoryState as? CloudUiState.Success)?.data?.filter { it.userId != currentUserId }.orEmpty()
        AlertDialog(
            onDismissRequest = { showGroupDialog = false },
            containerColor = palette.surfaceElevated,
            title = { Text("New Group Chat", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = groupTitle,
                        onValueChange = { groupTitle = it },
                        label = { Text("Group Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (members.isNotEmpty()) {
                        Text("Select Members", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(members, key = { it.userId }) { m ->
                                val picked = m.userId in selectedUids
                                FilterChip(
                                    selected = picked,
                                    onClick = {
                                        selectedUids = if (picked) selectedUids - m.userId else selectedUids + m.userId
                                    },
                                    label = { Text(m.displayName.substringBefore(" ")) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateGroup(groupTitle, selectedUids.toList())
                        groupTitle = ""
                        selectedUids = emptySet()
                        showGroupDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showGroupDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (activeConv != null) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onSelectConv(null) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = palette.textPrimary)
                    }
                    Text(activeConv.title, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onStartCall(activeConv, false) },
                        modifier = Modifier.testTag("cloud_chat_voice_call_btn")
                    ) {
                        Icon(Icons.Rounded.Call, "Voice Call", tint = palette.secondary)
                    }
                    IconButton(
                        onClick = { onStartCall(activeConv, true) },
                        modifier = Modifier.testTag("cloud_chat_video_call_btn")
                    ) {
                        Icon(Icons.Rounded.VideoCall, "Video Call", tint = palette.primary)
                    }
                }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (messagesState) {
                    is CloudUiState.Success -> items(messagesState.data, key = { it.id }) { m ->
                        val mine = m.senderId == currentUserId
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (mine) palette.primary.copy(alpha = 0.22f) else palette.surfaceElevated
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(m.senderName, style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                                        Text(m.text, color = palette.textPrimary)
                                    }
                                    if (mine) {
                                        IconButton(onClick = { onDeleteMessage(activeConv.id, m.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, "Delete message", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is CloudUiState.Error -> item { Text(messagesState.message, color = palette.danger) }
                    else -> item { CircularProgressIndicator(color = palette.primary) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Type a real-time message…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    onSend(activeConv, draft, "text")
                    draft = ""
                }) {
                    Icon(Icons.AutoMirrored.Rounded.Send, "Send", tint = palette.primary)
                }
            }
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = palette.primary, modifier = Modifier.size(18.dp))
                            Text("Real Cloud Chats", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        }
                        TextButton(onClick = { showGroupDialog = true }) {
                            Icon(Icons.Rounded.GroupAdd, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("New Group", color = palette.primary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("All", "DMs", "Groups").forEach { tab ->
                            FilterChip(selected = convFilter == tab, onClick = { convFilter = tab }, label = { Text(tab) })
                        }
                    }
                    OutlinedTextField(
                        value = chatSearch,
                        onValueChange = { chatSearch = it },
                        placeholder = { Text("Search cloud chats…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            when (convsState) {
                is CloudUiState.Error -> item { Text(convsState.message, color = palette.danger) }
                is CloudUiState.Success -> {
                    val cleanQ = chatSearch.trim().lowercase()
                    val visibleConvs = convsState.data.filter { c ->
                        val tabOk = when (convFilter) {
                            "DMs" -> c.kind != "group"
                            "Groups" -> c.kind == "group"
                            else -> true
                        }
                        val qOk = cleanQ.isEmpty() || c.title.lowercase().contains(cleanQ) || c.lastMessage.lowercase().contains(cleanQ)
                        tabOk && qOk
                    }
                    if (visibleConvs.isEmpty()) {
                        item { Text("No cloud chats in this view yet. Go to People and tap Chat on any member.", color = palette.textMuted) }
                    }
                    items(visibleConvs, key = { it.id }) { c ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier.fillMaxWidth().clickable { onSelectConv(c.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(c.title, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text(c.lastMessage, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                else -> item { CircularProgressIndicator(color = palette.primary) }
            }
        }
    }
}

@Composable
private fun CloudNotificationsTab(
    notifsState: CloudUiState<List<CloudNotification>>,
    onMarkSeen: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    LazyColumn(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (notifsState) {
            is CloudUiState.Error -> item { Text(notifsState.message, color = palette.danger) }
            is CloudUiState.Success -> {
                if (notifsState.data.isEmpty()) {
                    item { Text("You're all caught up on cloud alerts.", color = palette.textMuted) }
                }
                items(notifsState.data, key = { it.id }) { n ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (n.seen) palette.surfaceElevated else palette.primary.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth().clickable { if (!n.seen) onMarkSeen(n.id) }
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${n.fromName} • ${n.kind.replace('_', ' ')}", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                            Text(n.summary, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                    }
                }
            }
            else -> item { CircularProgressIndicator(color = palette.primary) }
        }
    }
}

@Composable
private fun CloudProfileTab(
    profileState: CloudUiState<CloudUserProfile>,
    onSave: (String, String, String, String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val profile = (profileState as? CloudUiState.Success)?.data
    var name by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var handle by remember(profile?.handle) { mutableStateOf(profile?.handle.orEmpty()) }
    var bio by remember(profile?.bio) { mutableStateOf(profile?.bio.orEmpty()) }
    var status by remember(profile?.statusText) { mutableStateOf(profile?.statusText.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Edit Cloud Profile", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Handle") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("Status Note") }, modifier = Modifier.fillMaxWidth())
        Button(
            onClick = { onSave(name, handle, bio, status) },
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
            modifier = Modifier.fillMaxWidth().testTag("cloud_profile_save_button")
        ) {
            Text("Save Profile Live")
        }
    }
}
