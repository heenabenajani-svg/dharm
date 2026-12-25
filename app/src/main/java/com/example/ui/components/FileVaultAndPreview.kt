package com.example.ui.components

import android.content.ClipDescription
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.model.AttachmentItem
import com.example.model.FileCategory
import com.example.model.FolderNode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.utils.FileInspector
import com.example.utils.RichTextFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FileVaultSheet(
    attachments: List<AttachmentItem>,
    onDismiss: () -> Unit,
    onIngestUrisToChat: (List<Uri>, Boolean) -> Unit,
    onInspectAttachment: (AttachmentItem) -> Unit
) {
    val palette = LocalPulsePalette.current
    var selectedCategory by remember { mutableStateOf<FileCategory?>(null) }
    var isHovering by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            onIngestUrisToChat(uris, false)
            onDismiss()
        }
    }
    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) {
            onIngestUrisToChat(uris, false)
            onDismiss()
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            onIngestUrisToChat(listOf(uri), true)
            onDismiss()
        }
    }

    val vaultDropTarget = remember {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) { isHovering = true }
            override fun onExited(event: DragAndDropEvent) { isHovering = false }
            override fun onEnded(event: DragAndDropEvent) { isHovering = false }
            override fun onDrop(event: DragAndDropEvent): Boolean {
                isHovering = false
                val clip = event.toAndroidDragEvent().clipData ?: return false
                val uris = (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri }
                if (uris.isNotEmpty()) {
                    onIngestUrisToChat(uris, false)
                    onDismiss()
                    return true
                }
                return false
            }
        }
    }

    val filtered = remember(attachments, selectedCategory) {
        if (selectedCategory == null) attachments
        else attachments.filter { it.category == selectedCategory }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 420.dp, max = 660.dp)
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Universal File & Folder Vault",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "${attachments.size} shared artifacts • All code, media, docs & folder trees",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Close Vault", tint = palette.textMuted)
                }
            }

            // Dropzone & Upload Hub
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .dragAndDropTarget(
                        shouldStartDragAndDrop = { event ->
                            val desc = event.toAndroidDragEvent().clipDescription
                            desc?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true || (desc?.mimeTypeCount ?: 0) > 0
                        },
                        target = vaultDropTarget
                    ),
                shape = RoundedCornerShape(16.dp),
                color = if (isHovering) palette.primary.copy(alpha = 0.14f) else palette.surfaceElevated,
                border = BorderStroke(
                    1.5.dp,
                    if (isHovering) palette.primary else palette.hairlineBorder
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Drop or Stage Any File, Archive, or Folder",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary
                            )
                            Text(
                                text = ".pdf .docx .xlsx .csv .tsx .py .kt .json .fig .apk .zip .mp4 & nested directories",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                            modifier = Modifier.weight(1f).testTag("vault_pick_media")
                        ) {
                            Text("Media", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { filePicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.weight(1f).testTag("vault_pick_files")
                        ) {
                            Text("Files", maxLines = 1)
                        }
                        Button(
                            onClick = { folderPicker.launch(null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primary,
                                contentColor = palette.onPrimary
                            ),
                            modifier = Modifier.weight(1f).testTag("vault_pick_folder")
                        ) {
                            Text("Folder", maxLines = 1)
                        }
                    }
                }
            }

            // Category Filter Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${attachments.size})") }
                    )
                }
                items(FileCategory.entries) { cat ->
                    val count = attachments.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text("${cat.label} ($count)") }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onInspectAttachment(item) },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FileTypeVisualBadge(
                                extension = item.extension,
                                category = item.category,
                                isFolder = item.folderTree != null
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${FileInspector.formatBytes(item.sizeBytes)} • ${item.senderName} in ${item.chatTitle.ifEmpty { "Workspace" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textMuted
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = "Inspect",
                                tint = palette.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FileAndFolderPreviewModal(
    item: AttachmentItem,
    onDismiss: () -> Unit,
    onExportToUri: (Uri, AttachmentItem) -> Unit,
    onCopiedToast: (String) -> Unit,
    onRemixImage: (() -> Unit)? = null
) {
    val palette = LocalPulsePalette.current
    val clipboard = LocalClipboardManager.current
    val suggestedName = remember(item) {
        if (item.folderTree != null) "${item.folderTree.name}_manifest.txt" else item.name
    }
    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri != null) onExportToUri(uri, item)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 640.dp)
                .heightIn(max = 720.dp),
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FileTypeVisualBadge(
                        extension = item.extension,
                        category = item.category,
                        isFolder = item.folderTree != null
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.extension.uppercase()} • ${FileInspector.formatBytes(item.sizeBytes)} • ${item.category.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, "Close preview", tint = palette.textMuted)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = palette.hairlineBorder)
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .heightIn(min = 200.dp, max = 460.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.codeBackground)
                        .border(1.dp, palette.hairlineBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    when {
                        item.uriString != null && FileInspector.isImagePreviewable(item.extension) -> {
                            AsyncImage(
                                model = item.uriString,
                                contentDescription = item.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        item.uriString != null && FileInspector.isAudioVideoPlayable(item.extension) -> {
                            DharmExoVideoPlayer(
                                mediaUriOrPath = item.uriString,
                                autoPlay = true,
                                loop = false,
                                showNativeControls = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                            )
                        }
                        item.folderTree != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${item.folderTree.totalFolderCount} folders • ${item.folderTree.totalFileCount} files • ${FileInspector.formatBytes(item.folderTree.cumulativeSize)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.primary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                FolderTreeView(node = item.folderTree, depth = 0)
                            }
                        }
                        !item.previewText.isNullOrBlank() -> {
                            val lines = item.previewText.lines()
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                lines.forEachIndexed { idx, line ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "${idx + 1}".padStart(3),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                            color = palette.codeGutter
                                        )
                                        Text(
                                            text = RichTextFormatter.highlightCodeLine(line.ifEmpty { " " }, palette.isDark),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 11.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.InsertDriveFile, null, tint = palette.secondary, modifier = Modifier.size(44.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Binary / Packaged Artifact (${item.extension.uppercase()})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Tap Download / Export below to save a copy to device storage.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!item.previewText.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(item.previewText))
                                onCopiedToast("Copied preview content")
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy")
                        }
                    }
                    if (onRemixImage != null && FileInspector.isImagePreviewable(item.extension)) {
                        OutlinedButton(
                            onClick = onRemixImage,
                            modifier = Modifier.weight(1f).testTag("remix_attachment_modal_button")
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Remix AI")
                        }
                    }
                    Button(
                        onClick = { saveLauncher.launch(suggestedName) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("export_attachment_button")
                    ) {
                        Icon(Icons.Rounded.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (item.folderTree != null) "Save Manifest" else "Download")
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderTreeView(node: FolderNode, depth: Int) {
    val palette = LocalPulsePalette.current
    var expanded by remember { mutableStateOf(depth < 2) }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = node.isFolder) { expanded = !expanded }
                .padding(start = (depth * 14).dp, top = 4.dp, bottom = 4.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = when {
                    node.isFolder && expanded -> Icons.Rounded.FolderOpen
                    node.isFolder -> Icons.Rounded.Folder
                    else -> Icons.Rounded.InsertDriveFile
                },
                contentDescription = null,
                tint = if (node.isFolder) palette.warning else palette.secondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (node.isFolder) "${node.name}/" else node.name,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = palette.textPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = FileInspector.formatBytes(node.cumulativeSize),
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = palette.textMuted
            )
        }
        if (node.isFolder && expanded) {
            node.children.forEach { child ->
                FolderTreeView(node = child, depth = depth + 1)
            }
        }
    }
}
