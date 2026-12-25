package com.example.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class NormalizedPhoneResult(
    val raw: String,
    val e164: String,
    val formattedPreview: String,
    val countryCode: String,
    val isValid: Boolean,
    val errorReason: String? = null
)

data class NormalizedInstagramHandleResult(
    val canonical: String,
    val displayHandle: String,
    val isValid: Boolean,
    val errorReason: String? = null
)

enum class TelegramTargetKind(val label: String) {
    USER("User"),
    SUPERGROUP_OR_CHANNEL("Supergroup / Channel"),
    BOT("Bot"),
    INVALID("Invalid")
}

data class TelegramTargetResolution(
    val normalizedTarget: String,
    val chatId: Long?,
    val kind: TelegramTargetKind,
    val isValid: Boolean,
    val warning: String? = null
)

data class ValidatedImageResult(
    val isValid: Boolean,
    val width: Int = 0,
    val height: Int = 0,
    val sizeBytes: Long = 0L,
    val mimeType: String = "image/jpeg",
    val warning: String? = null,
    val errorReason: String? = null,
    val processedUriString: String? = null
)

object PhoneAndValidationUtils {

    private val allowedImageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif")
    private const val MAX_IMAGE_BYTES = 16L * 1024L * 1024L
    private const val WARN_IMAGE_BYTES = 5L * 1024L * 1024L

    /**
     * Normalizes pasted phone text:
     * - Rejects letters immediately (never silently truncates)
     * - Strips spaces, dashes, brackets
     * - Converts leading 0091 / 0 to +91 when appropriate
     * - Auto-prepends +91 if exactly 10 digits
     */
    fun normalizePhone(rawInput: String): NormalizedPhoneResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return NormalizedPhoneResult(trimmed, "", "", "", false, "Enter a phone number")
        }
        if (trimmed.any { it.isLetter() }) {
            return NormalizedPhoneResult(trimmed, "", "", "", false, "Letters are not allowed in phone numbers")
        }
        val hasPlus = trimmed.startsWith("+")
        val digitsOnly = trimmed.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) {
            return NormalizedPhoneResult(trimmed, "", "", "", false, "Enter digits only")
        }

        val normalizedDigits: String
        val countryCode: String
        when {
            !hasPlus && digitsOnly.length == 10 -> {
                normalizedDigits = "91$digitsOnly"
                countryCode = "+91"
            }
            !hasPlus && digitsOnly.length == 11 && digitsOnly.startsWith("0") -> {
                normalizedDigits = "91${digitsOnly.drop(1)}"
                countryCode = "+91"
            }
            !hasPlus && digitsOnly.startsWith("0091") && digitsOnly.length == 14 -> {
                normalizedDigits = "91${digitsOnly.drop(4)}"
                countryCode = "+91"
            }
            !hasPlus && digitsOnly.startsWith("00") && digitsOnly.length in 10..17 -> {
                normalizedDigits = digitsOnly.drop(2)
                countryCode = "+${normalizedDigits.take(2)}"
            }
            else -> {
                normalizedDigits = digitsOnly
                countryCode = if (normalizedDigits.startsWith("91") && normalizedDigits.length == 12) "+91"
                else "+${normalizedDigits.take(2.coerceAtMost(normalizedDigits.length))}"
            }
        }

        val isIndian10 = normalizedDigits.startsWith("91") && normalizedDigits.length == 12
        val isGenericE164 = normalizedDigits.length in 10..15
        val isValid = if (normalizedDigits.startsWith("91")) isIndian10 else isGenericE164

        val e164 = "+$normalizedDigits"
        val preview = if (isIndian10) {
            val local = normalizedDigits.drop(2)
            "+91 ${local.take(5)} ${local.drop(5)}"
        } else {
            e164
        }

        val error = when {
            normalizedDigits.length < 10 -> "Too short (${normalizedDigits.length} digits; need 10-digit Indian or E.164)"
            normalizedDigits.length > 15 -> "Too long (${normalizedDigits.length} digits; max 15)"
            normalizedDigits.startsWith("91") && normalizedDigits.length != 12 -> "Indian numbers must have 10 local digits after +91"
            else -> null
        }

        return NormalizedPhoneResult(
            raw = rawInput,
            e164 = if (isValid) e164 else "",
            formattedPreview = preview,
            countryCode = countryCode,
            isValid = isValid,
            errorReason = error
        )
    }

    fun buildWaMeUrl(e164Phone: String, message: String): String? {
        val norm = normalizePhone(e164Phone)
        if (!norm.isValid) return null
        val digits = norm.e164.removePrefix("+")
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return if (encoded.isBlank()) "https://dharm.app/chatline/$digits" else "https://dharm.app/chatline/$digits?text=$encoded"
    }

    fun normalizeInstagramHandle(rawInput: String): NormalizedInstagramHandleResult {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return NormalizedInstagramHandleResult("", "", false, "Enter a Snapgram @handle")
        }
        if (trimmed.contains("http://", true) || trimmed.contains("https://", true) || trimmed.contains("/")) {
            return NormalizedInstagramHandleResult("", "", false, "Enter only the @handle, not a full URL")
        }
        if (trimmed.any { it.isWhitespace() }) {
            return NormalizedInstagramHandleResult("", "", false, "Snapgram handles cannot contain spaces")
        }
        val stripped = trimmed.trimStart('@').lowercase(Locale.US)
        if (stripped.all { it.isDigit() || it == '+' || it == '-' }) {
            return NormalizedInstagramHandleResult("", "", false, "Phone numbers are not valid Snapgram handles")
        }
        val validChars = stripped.matches(Regex("^[a-z0-9._]{1,30}$"))
        if (!validChars) {
            return NormalizedInstagramHandleResult("", "", false, "Use 1-30 letters, numbers, dots, or underscores")
        }
        return NormalizedInstagramHandleResult(
            canonical = stripped,
            displayHandle = "@$stripped",
            isValid = true
        )
    }

    fun resolveTelegramTarget(rawInput: String, expectedType: TelegramTargetKind? = null): TelegramTargetResolution {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return TelegramTargetResolution("", null, TelegramTargetKind.INVALID, false, "Enter @handle or numeric chat_id")
        }
        val numericId = trimmed.toLongOrNull()
        if (numericId != null) {
            val kind = when {
                trimmed.startsWith("-100") || numericId < 0L -> TelegramTargetKind.SUPERGROUP_OR_CHANNEL
                numericId > 0L -> TelegramTargetKind.USER
                else -> TelegramTargetKind.INVALID
            }
            val mismatch = if (expectedType != null && expectedType != kind) {
                "Expected ${expectedType.label}, got ${kind.label}"
            } else null
            return TelegramTargetResolution(
                normalizedTarget = trimmed,
                chatId = numericId,
                kind = kind,
                isValid = kind != TelegramTargetKind.INVALID,
                warning = mismatch
            )
        }
        val clean = trimmed.trimStart('@')
        if (!clean.matches(Regex("^[a-zA-Z][a-zA-Z0-9_]{3,31}$"))) {
            return TelegramTargetResolution(
                normalizedTarget = trimmed,
                chatId = null,
                kind = TelegramTargetKind.INVALID,
                isValid = false,
                warning = "Invalid Skygram @handle or numeric chat_id"
            )
        }
        val kind = if (clean.lowercase(Locale.US).endsWith("_bot") || clean.lowercase(Locale.US).endsWith("bot")) {
            TelegramTargetKind.BOT
        } else {
            TelegramTargetKind.USER
        }
        val mismatch = if (expectedType != null && expectedType != kind) {
            "Expected ${expectedType.label}, resolved as ${kind.label}"
        } else null
        return TelegramTargetResolution(
            normalizedTarget = "@${clean.lowercase(Locale.US)}",
            chatId = null,
            kind = kind,
            isValid = true,
            warning = mismatch
        )
    }

    fun maskSecretToken(secret: String): String {
        val clean = secret.trim()
        if (clean.isEmpty()) return "Not configured"
        if (clean.length <= 4) return "****"
        return "****...${clean.takeLast(4)}"
    }

    fun initialsFromName(name: String): String {
        val clean = name.trim().trimStart('@')
        if (clean.isEmpty()) return "U"
        val parts = clean.split(Regex("[\\s._-]+")).filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            clean.length >= 2 -> clean.take(2).uppercase(Locale.US)
            else -> clean.take(1).uppercase(Locale.US)
        }
    }

    fun utcTimestampNow(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(millis))
    }

    fun istTimestampNow(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'IST'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Kolkata")
        return sdf.format(Date(millis))
    }

    /**
     * Prepends UTF-8 BOM (\uFEFF) so Gujarati and Hindi characters render cleanly in Excel.
     */
    fun buildUtf8BomCsv(headers: List<String>, rows: List<List<String>>): String {
        fun escapeCell(value: String): String {
            val safe = value.replace("\"", "\"\"")
            return "\"$safe\""
        }
        val sb = StringBuilder("\uFEFF")
        sb.appendLine(headers.joinToString(",") { escapeCell(it) })
        rows.forEach { row ->
            sb.appendLine(row.joinToString(",") { escapeCell(it) })
        }
        return sb.toString()
    }

    fun validateAndPrepareImage(context: Context, uri: Uri, compressThumbnail: Boolean = true): ValidatedImageResult {
        return runCatching {
            val inspected = FileInspector.inspectUri(context, uri)
            val name = inspected.name
            val ext = inspected.extension.lowercase(Locale.US)
            val mime = inspected.mimeType
            if (ext.isNotEmpty() && ext !in allowedImageExtensions && !mime.startsWith("image/")) {
                return ValidatedImageResult(false, errorReason = "Unsupported image format ($ext). Allowed: JPG, PNG, WEBP, GIF.")
            }
            val sizeBytes = inspected.sizeBytes
            if (sizeBytes > MAX_IMAGE_BYTES) {
                return ValidatedImageResult(false, sizeBytes = sizeBytes, errorReason = "Image exceeds 16 MB limit (${FileInspector.formatBytes(sizeBytes)}).")
            }

            // Read bounds and EXIF orientation
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                runCatching {
                    ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            } ?: ExifInterface.ORIENTATION_NORMAL

            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return ValidatedImageResult(false, errorReason = "Corrupt or unreadable image file.")

            val rotated = applyExifRotation(rawBitmap, orientation)
            val outDir = File(context.cacheDir, "validated_media").apply { mkdirs() }
            val outFile = File(outDir, "img_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                rotated.compress(Bitmap.CompressFormat.JPEG, if (compressThumbnail) 84 else 95, fos)
            }

            val warning = if (sizeBytes > WARN_IMAGE_BYTES) {
                "Large file (${FileInspector.formatBytes(sizeBytes)}) compressed for fast send"
            } else null

            ValidatedImageResult(
                isValid = true,
                width = rotated.width,
                height = rotated.height,
                sizeBytes = outFile.length().coerceAtLeast(sizeBytes),
                mimeType = mime,
                warning = warning,
                processedUriString = Uri.fromFile(outFile).toString()
            )
        }.getOrElse {
            ValidatedImageResult(false, errorReason = it.message ?: "Unable to read selected image")
        }
    }

    private fun applyExifRotation(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    data class GstBreakdown(
        val baseAmount: Double,
        val ratePercent: Int,
        val cgst: Double,
        val sgst: Double,
        val totalTax: Double,
        val grandTotal: Double
    )

    fun calculateGst(baseAmount: Double, ratePercent: Int): GstBreakdown {
        val safeBase = baseAmount.coerceAtLeast(0.0)
        val safeRate = ratePercent.coerceIn(0, 100)
        val tax = safeBase * safeRate / 100.0
        val half = tax / 2.0
        return GstBreakdown(
            baseAmount = safeBase,
            ratePercent = safeRate,
            cgst = half,
            sgst = half,
            totalTax = tax,
            grandTotal = safeBase + tax
        )
    }

    fun buildUpiPaymentLink(
        upiId: String,
        payeeName: String,
        amountInr: Double?,
        note: String = "Sangam Business Payment"
    ): String? {
        val cleanPa = upiId.trim()
        if (cleanPa.isEmpty() || !cleanPa.contains("@") || cleanPa.any { it.isWhitespace() }) return null
        val cleanPn = payeeName.trim().ifBlank { "Sangam Merchant" }
        val cleanTn = note.trim().ifBlank { "Payment" }
        val sb = StringBuilder("upi://pay?")
        sb.append("pa=").append(URLEncoder.encode(cleanPa, "UTF-8").replace("+", "%20"))
        sb.append("&pn=").append(URLEncoder.encode(cleanPn, "UTF-8").replace("+", "%20"))
        if (amountInr != null && amountInr > 0.0) {
            sb.append("&am=").append(String.format(Locale.US, "%.2f", amountInr))
        }
        sb.append("&cu=INR")
        sb.append("&tn=").append(URLEncoder.encode(cleanTn, "UTF-8").replace("+", "%20"))
        return sb.toString()
    }

    fun buildGstInvoiceMessage(
        itemOrClient: String,
        breakdown: GstBreakdown,
        upiLink: String? = null
    ): String {
        val title = itemOrClient.trim().ifBlank { "GST Quote" }
        val fmt = { v: Double -> String.format(Locale.US, "₹%.2f", v) }
        return buildString {
            appendLine("🧾 *$title*")
            appendLine("• Base Amount: ${fmt(breakdown.baseAmount)}")
            if (breakdown.ratePercent > 0) {
                val halfRate = breakdown.ratePercent / 2.0
                val halfLabel = if (halfRate % 1.0 == 0.0) "${halfRate.toInt()}%" else "$halfRate%"
                appendLine("• CGST ($halfLabel): ${fmt(breakdown.cgst)}")
                appendLine("• SGST ($halfLabel): ${fmt(breakdown.sgst)}")
            }
            appendLine("• Total Payable (${breakdown.ratePercent}% GST): *${fmt(breakdown.grandTotal)}*")
            if (!upiLink.isNullOrBlank()) {
                append("💳 Pay via UPI: $upiLink")
            }
        }.trim()
    }
}

