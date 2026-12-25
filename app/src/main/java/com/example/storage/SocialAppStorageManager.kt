package com.example.storage

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class StorageFolderStat(
    val relativePath: String,
    val fileCount: Int,
    val sizeBytes: Long
)

data class StorageInventorySnapshot(
    val rootPath: String,
    val totalFiles: Int,
    val totalBytes: Long,
    val folders: List<StorageFolderStat>
)

/**
 * Android Scoped-Storage manager organizing media inside the exact requested SocialApp/ tree.
 * Never requests READ_EXTERNAL_STORAGE / READ_MEDIA_* permissions.
 */
object SocialAppStorageManager {
    private val baseRelativeFolders = listOf(
        "SocialApp/Media/Images",
        "SocialApp/Media/Videos",
        "SocialApp/Media/VoiceMessages",
        "SocialApp/Media/Audio",
        "SocialApp/Media/Documents",
        "SocialApp/Media/Downloads",
        "SocialApp/Media/Shared",
        "SocialApp/Profile",
        "SocialApp/Stories",
        "SocialApp/Temporary",
        "SocialApp/ExportedData"
    )

    fun appScopedRoot(context: Context): File {
        return context.getExternalFilesDir(null) ?: context.filesDir
    }

    fun ensureHierarchy(context: Context, userId: String = "default"): File {
        val root = appScopedRoot(context)
        val safeUser = sanitizeSegment(userId).ifBlank { "default" }
        baseRelativeFolders.forEach { rel ->
            File(root, rel).mkdirs()
        }
        listOf("Images", "Videos", "Audio", "Documents").forEach { cat ->
            File(root, "SocialApp/ChatMedia/$safeUser/$cat").mkdirs()
        }
        return File(root, "SocialApp")
    }

    fun sanitizeSegment(raw: String): String {
        return raw.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
    }

    fun sha256OfFile(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun inspectInventory(context: Context, userId: String = "default"): StorageInventorySnapshot {
        val socialRoot = ensureHierarchy(context, userId)
        val baseRoot = appScopedRoot(context)
        val safeUser = sanitizeSegment(userId).ifBlank { "default" }
        val allPaths = baseRelativeFolders + listOf(
            "SocialApp/ChatMedia/$safeUser/Images",
            "SocialApp/ChatMedia/$safeUser/Videos",
            "SocialApp/ChatMedia/$safeUser/Audio",
            "SocialApp/ChatMedia/$safeUser/Documents"
        )
        var totalFiles = 0
        var totalBytes = 0L
        val stats = allPaths.map { rel ->
            val dir = File(baseRoot, rel)
            val files = dir.listFiles()?.filter { it.isFile }.orEmpty()
            val bytes = files.sumOf { it.length() }
            totalFiles += files.size
            totalBytes += bytes
            StorageFolderStat(rel, files.size, bytes)
        }
        return StorageInventorySnapshot(
            rootPath = socialRoot.absolutePath,
            totalFiles = totalFiles,
            totalBytes = totalBytes,
            folders = stats
        )
    }

    fun clearTemporary(context: Context): Int {
        val tempDir = File(appScopedRoot(context), "SocialApp/Temporary")
        val files = tempDir.listFiles()?.filter { it.isFile }.orEmpty()
        var removed = 0
        files.forEach { if (it.delete()) removed++ }
        return removed
    }

    fun exportInventoryJson(context: Context, userId: String = "default"): File {
        val snap = inspectInventory(context, userId)
        val arr = JSONArray()
        snap.folders.forEach { f ->
            arr.put(
                JSONObject()
                    .put("path", f.relativePath)
                    .put("fileCount", f.fileCount)
                    .put("sizeBytes", f.sizeBytes)
            )
        }
        val payload = JSONObject()
            .put("exportedAtMillis", System.currentTimeMillis())
            .put("rootPath", snap.rootPath)
            .put("totalFiles", snap.totalFiles)
            .put("totalBytes", snap.totalBytes)
            .put("folders", arr)
        val outFile = File(appScopedRoot(context), "SocialApp/ExportedData/storage_inventory.json")
        outFile.parentFile?.mkdirs()
        outFile.writeText(payload.toString(2))
        return outFile
    }

    fun listOfflinePacks(context: Context): List<File> {
        val dir = File(appScopedRoot(context), "SocialApp/Media/Downloads")
        if (!dir.exists()) return emptyList()
        return dir.listFiles()?.filter { it.isFile && it.name.startsWith("pack_") }.orEmpty().sortedBy { it.name }
    }

    fun installOfflinePack(context: Context, packId: String, title: String, contentJson: String): File {
        val dir = File(appScopedRoot(context), "SocialApp/Media/Downloads")
        dir.mkdirs()
        val safeId = sanitizeSegment(packId).ifBlank { "default" }
        val file = File(dir, "pack_$safeId.json")
        val wrapped = JSONObject()
            .put("packId", safeId)
            .put("title", title)
            .put("installedAtMillis", System.currentTimeMillis())
            .put("payload", JSONObject(contentJson))
        file.writeText(wrapped.toString(2))
        return file
    }

    fun removeOfflinePack(context: Context, packId: String): Boolean {
        val safeId = sanitizeSegment(packId)
        val file = File(appScopedRoot(context), "SocialApp/Media/Downloads/pack_$safeId.json")
        return file.exists() && file.delete()
    }
}
