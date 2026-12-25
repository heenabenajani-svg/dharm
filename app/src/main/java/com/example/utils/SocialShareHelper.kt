package com.example.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Clean Android FileProvider & system share sheet bridge for sharing text,
 * photos, and MP4 video reels from Dharm (ChatLine / Snapgram / Skygram)
 * without binding to any third-party platform package names.
 */
object SocialShareHelper {

    fun resolveShareableUri(context: Context, uriOrPath: String?): Uri? {
        if (uriOrPath.isNullOrBlank()) return null
        return runCatching {
            val parsed = Uri.parse(uriOrPath)
            if (parsed.scheme == "content") {
                parsed
            } else {
                val filePath = if (parsed.scheme == "file") parsed.path ?: uriOrPath else uriOrPath
                val file = File(filePath)
                if (!file.exists()) return null
                val targetFile = if (
                    file.canonicalPath.startsWith(context.filesDir.canonicalPath) ||
                    file.canonicalPath.startsWith(context.cacheDir.canonicalPath)
                ) {
                    file
                } else {
                    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                    File(dir, file.name).also { dest ->
                        file.inputStream().use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                    }
                }
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    targetFile
                )
            }
        }.getOrNull()
    }

    fun shareToChatLine(
        context: Context,
        text: String,
        mediaUriOrPath: String? = null,
        mimeType: String = "text/plain"
    ): String = shareSystemSheet(
        context = context,
        text = text,
        mediaUriOrPath = mediaUriOrPath,
        mimeType = mimeType,
        chooserTitle = "Share from ChatLine"
    )

    fun shareToSnapgramFeed(
        context: Context,
        text: String,
        mediaUriOrPath: String?,
        mimeType: String = "image/*"
    ): String = shareSystemSheet(
        context = context,
        text = text,
        mediaUriOrPath = mediaUriOrPath,
        mimeType = mimeType,
        chooserTitle = "Share Snapgram Post"
    )

    fun shareToSnapgramStory(
        context: Context,
        mediaUriOrPath: String?,
        mimeType: String = "image/*",
        fallbackText: String = ""
    ): String = shareSystemSheet(
        context = context,
        text = fallbackText,
        mediaUriOrPath = mediaUriOrPath,
        mimeType = mimeType,
        chooserTitle = "Share Snapgram Story"
    )

    fun shareSystemSheet(
        context: Context,
        text: String,
        mediaUriOrPath: String? = null,
        mimeType: String = "text/plain",
        chooserTitle: String = "Share from Sangam"
    ): String {
        val uri = resolveShareableUri(context, mediaUriOrPath)
        val intent = Intent(Intent.ACTION_SEND).apply {
            if (uri != null) {
                type = if (mimeType == "text/plain") "image/*" else mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("Sangam share", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            if (text.isNotBlank()) putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(chooser)
            "Opened Share Sheet"
        }.getOrElse { "Unable to open share sheet" }
    }
}
