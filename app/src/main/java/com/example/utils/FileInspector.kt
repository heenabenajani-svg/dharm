package com.example.utils

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.example.model.AttachmentItem
import com.example.model.FileCategory
import com.example.model.FolderNode
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID

object FileInspector {

    private val documentExts = setOf(
        "pdf", "doc", "docx", "odt", "rtf", "xls", "xlsx", "csv", "ods",
        "ppt", "pptx", "odp", "txt", "md", "log"
    )
    private val codeExts = setOf(
        "html", "htm", "css", "js", "jsx", "ts", "tsx", "json", "xml", "svg",
        "py", "java", "kt", "kts", "c", "cpp", "h", "hpp", "cs", "php", "rb",
        "go", "rs", "sh", "bat", "sql", "yaml", "yml", "env", "ini", "toml",
        "gradle", "properties"
    )
    private val binaryExecExts = setOf("apk", "aab", "exe", "bin", "iso", "dmg", "msi")
    private val archiveExts = setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2")
    private val imageDesignExts = setOf(
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "ico", "avif",
        "psd", "ai", "fig", "raw", "heic", "tiff"
    )
    private val audioVideoExts = setOf(
        "mp3", "wav", "ogg", "m4a", "aac", "flac", "opus",
        "mp4", "mkv", "webm", "mov", "avi", "3gp"
    )
    private val textInspectableExts = codeExts + setOf("txt", "md", "log", "csv", "svg", "env")

    fun categorizeExtension(ext: String): FileCategory {
        val clean = ext.lowercase().trimStart('.')
        return when {
            clean in documentExts -> FileCategory.DOCUMENT
            clean in codeExts -> FileCategory.CODE
            clean in archiveExts -> FileCategory.ARCHIVE_FOLDER
            clean in imageDesignExts -> FileCategory.IMAGE_DESIGN
            clean in audioVideoExts -> FileCategory.AUDIO_VIDEO
            clean in binaryExecExts -> FileCategory.BINARY_EXEC
            else -> FileCategory.DOCUMENT
        }
    }

    fun isImagePreviewable(ext: String): Boolean {
        val clean = ext.lowercase().trimStart('.')
        return clean in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "avif")
    }

    fun isAudioVideoPlayable(ext: String): Boolean {
        val clean = ext.lowercase().trimStart('.')
        return clean in audioVideoExts
    }

    fun isTextInspectable(ext: String): Boolean {
        val clean = ext.lowercase().trimStart('.')
        return clean in textInspectableExts
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format("%.2f MB", mb)
        val gb = mb / 1024.0
        return String.format("%.2f GB", gb)
    }

    fun inspectUri(context: Context, uri: Uri, senderName: String = "You"): AttachmentItem {
        val resolver = context.contentResolver
        var fileName = "attachment_${System.currentTimeMillis()}"
        var sizeBytes = 0L

        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx != -1) fileName = cursor.getString(nameIdx) ?: fileName
                if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
            }
        }

        val mime = resolver.getType(uri) ?: "application/octet-stream"
        val ext = fileName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        val category = categorizeExtension(ext)

        val preview = if (isTextInspectable(ext) || mime.startsWith("text/") || mime.contains("json") || mime.contains("xml")) {
            readTextSnippet(context, uri)
        } else {
            null
        }

        return AttachmentItem(
            id = "att_${UUID.randomUUID().toString().take(8)}",
            name = fileName,
            extension = ext.ifEmpty { "file" },
            sizeBytes = sizeBytes,
            category = category,
            mimeType = mime,
            uriString = uri.toString(),
            previewText = preview,
            senderName = senderName
        )
    }

    private fun readTextSnippet(context: Context, uri: Uri, maxChars: Int = 24000): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream)).use { reader ->
                    val sb = StringBuilder()
                    var line = reader.readLine()
                    while (line != null && sb.length < maxChars) {
                        sb.appendLine(line)
                        line = reader.readLine()
                    }
                    if (line != null) sb.appendLine("… (truncated preview)")
                    sb.toString().trimEnd()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Traverses a SAF directory tree (OpenDocumentTree) recursively up to maxDepth / maxNodes,
     * preserving nested folder structure, file counts, extensions, and sizes.
     */
    fun inspectFolderTree(context: Context, treeUri: Uri, senderName: String = "You"): AttachmentItem {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val rootName = docId.substringAfterLast(':').substringAfterLast('/').ifEmpty { "ProjectFolder" }
        val rootNode = buildFolderNode(context, treeUri, docId, rootName, depth = 0, maxDepth = 4)
        val manifestPreview = buildString {
            appendLine("# Folder Manifest: ${rootNode.name}/")
            appendLine("# Folders: ${rootNode.totalFolderCount} | Files: ${rootNode.totalFileCount} | Total Size: ${formatBytes(rootNode.cumulativeSize)}")
            appendLine()
            appendTreeText(rootNode, indent = "", sb = this)
        }

        return AttachmentItem(
            id = "fld_${UUID.randomUUID().toString().take(8)}",
            name = "${rootNode.name}/",
            extension = "folder",
            sizeBytes = rootNode.cumulativeSize,
            category = FileCategory.ARCHIVE_FOLDER,
            mimeType = "inode/directory",
            uriString = treeUri.toString(),
            previewText = manifestPreview,
            folderTree = rootNode,
            senderName = senderName
        )
    }

    private fun buildFolderNode(
        context: Context,
        treeUri: Uri,
        documentId: String,
        displayName: String,
        depth: Int,
        maxDepth: Int
    ): FolderNode {
        if (depth >= maxDepth) {
            return FolderNode(name = displayName, isFolder = true, sizeBytes = 0L)
        }
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
        val children = mutableListOf<FolderNode>()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE
        )

        try {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)

                var count = 0
                while (cursor.moveToNext() && count < 120) {
                    count++
                    val childId = cursor.getString(idCol)
                    val childName = cursor.getString(nameCol) ?: "item"
                    val childMime = cursor.getString(mimeCol) ?: ""
                    val childSize = if (!cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L

                    if (childMime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        children += buildFolderNode(context, treeUri, childId, childName, depth + 1, maxDepth)
                    } else {
                        val ext = childName.substringAfterLast('.', "").lowercase()
                        children += FolderNode(
                            name = childName,
                            isFolder = false,
                            sizeBytes = childSize,
                            extension = ext
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Gracefully handle restricted SAF directories
        }

        val sorted = children.sortedWith(compareByDescending<FolderNode> { it.isFolder }.thenBy { it.name.lowercase() })
        return FolderNode(
            name = displayName,
            isFolder = true,
            sizeBytes = sorted.sumOf { it.cumulativeSize },
            children = sorted
        )
    }

    private fun appendTreeText(node: FolderNode, indent: String, sb: StringBuilder) {
        sb.appendLine("$indent${if (node.isFolder) "📁 ${node.name}/" else "📄 ${node.name} (${formatBytes(node.sizeBytes)})"}")
        node.children.forEachIndexed { idx, child ->
            val branch = if (idx == node.children.lastIndex) "└── " else "├── "
            val nextIndent = indent + if (idx == node.children.lastIndex) "    " else "│   "
            if (child.isFolder) {
                sb.append("$indent$branch")
                sb.appendLine("📁 ${child.name}/ (${child.totalFileCount} files, ${formatBytes(child.cumulativeSize)})")
                child.children.forEach { grandChild ->
                    appendTreeText(grandChild, nextIndent, sb)
                }
            } else {
                sb.appendLine("$indent$branch📄 ${child.name} (${formatBytes(child.sizeBytes)})")
            }
        }
    }

    fun exportAttachmentToUri(context: Context, destinationUri: Uri, item: AttachmentItem): Boolean {
        return try {
            val out = context.contentResolver.openOutputStream(destinationUri) ?: return false
            out.use { outputStream ->
                val sourceUri = item.uriString?.let { Uri.parse(it) }
                if (sourceUri != null && !item.folderTree?.isFolder.orFalse()) {
                    context.contentResolver.openInputStream(sourceUri)?.use { input ->
                        input.copyTo(outputStream)
                        return true
                    }
                }
                val fallbackContent = item.previewText ?: buildString {
                    appendLine("Sangam Exported Artifact")
                    appendLine("Name: ${item.name}")
                    appendLine("Type: ${item.extension.uppercase()} (${item.category.label})")
                    appendLine("Size: ${formatBytes(item.sizeBytes)}")
                }
                outputStream.write(fallbackContent.toByteArray(Charsets.UTF_8))
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun Boolean?.orFalse() = this == true
}
