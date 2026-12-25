package com.example.ai

import android.content.Context
import android.net.Uri
import com.example.utils.PhoneAndValidationUtils
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class UpiQrPayload(
    val rawUri: String,
    val pa: String,
    val payeeName: String,
    val amount: String,
    val note: String
)

data class ScannedQrResult(
    val rawValue: String,
    val formatLabel: String,
    val upiPayload: UpiQrPayload? = null
)

data class OnDeviceVisionResult(
    val extractedText: String = "",
    val detectedIndianPhones: List<String> = emptyList(),
    val qrCodes: List<ScannedQrResult> = emptyList(),
    val smartTags: List<String> = emptyList(),
    val faceCount: Int = 0,
    val smilingFaces: Int = 0,
    val engineSummary: String = ""
) {
    val hasFindings: Boolean
        get() = extractedText.isNotBlank() ||
            detectedIndianPhones.isNotEmpty() ||
            qrCodes.isNotEmpty() ||
            smartTags.isNotEmpty() ||
            faceCount > 0
}

/**
 * Offline On-Device Vision AI powered by bundled Google ML Kit models:
 * - Latin + Devanagari (Hindi/Sanskrit) OCR for GST bills, cards & notes
 * - QR / Barcode scanning with India UPI QR parser
 * - TFLite Image Labeling for automatic smart tags
 * - Face Detection for portrait & mood insights
 */
object OnDeviceVisionEngine {

    private data class VisionBundle(
        val barcodes: List<Barcode>,
        val latinText: String,
        val devText: String,
        val labels: List<com.google.mlkit.vision.label.ImageLabel>,
        val faces: List<com.google.mlkit.vision.face.Face>
    )

    private suspend fun <T> Task<T>.awaitSafe(): T? = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
        addOnFailureListener { if (cont.isActive) cont.resume(null) }
        addOnCanceledListener { if (cont.isActive) cont.resume(null) }
    }

    fun parseUpiQr(rawValue: String): UpiQrPayload? {
        val trimmed = rawValue.trim()
        if (!trimmed.startsWith("upi://pay", ignoreCase = true)) return null
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val pa = uri.getQueryParameter("pa").orEmpty()
        if (pa.isBlank()) return null
        return UpiQrPayload(
            rawUri = trimmed,
            pa = pa,
            payeeName = uri.getQueryParameter("pn").orEmpty().ifBlank { pa.substringBefore("@") },
            amount = uri.getQueryParameter("am").orEmpty(),
            note = uri.getQueryParameter("tn").orEmpty()
        )
    }

    fun extractIndianPhonesFromText(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return Regex("(?:^|[\\s,:;(])((?:\\+?91[\\s-]?)?[6-9]\\d{4}[\\s-]?\\d{5})(?:$|[\\s,;.)])")
            .findAll(text)
            .mapNotNull { m ->
                val raw = m.groupValues.getOrNull(1).orEmpty()
                val norm = PhoneAndValidationUtils.normalizePhone(raw)
                if (norm.isValid) norm.e164 else null
            }
            .distinct()
            .toList()
    }

    suspend fun analyzeImageUri(context: Context, uri: Uri): OnDeviceVisionResult = withContext(Dispatchers.Default) {
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull()
            ?: return@withContext OnDeviceVisionResult(engineSummary = "Could not open image for ML Kit analysis.")

        val barcodeClient = BarcodeScanning.getClient()
        val latinTextClient = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val devanagariTextClient = TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build())
        val labelerClient = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
        val faceClient = FaceDetection.getClient(
            FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build()
        )

        val (barcodes, latinText, devText, labels, faces) = try {
            coroutineScope {
                val bJob = async { runCatching { barcodeClient.process(image).awaitSafe() }.getOrNull().orEmpty() }
                val lJob = async { runCatching { latinTextClient.process(image).awaitSafe()?.text.orEmpty().trim() }.getOrDefault("") }
                val dJob = async { runCatching { devanagariTextClient.process(image).awaitSafe()?.text.orEmpty().trim() }.getOrDefault("") }
                val tJob = async { runCatching { labelerClient.process(image).awaitSafe() }.getOrNull().orEmpty() }
                val fJob = async { runCatching { faceClient.process(image).awaitSafe() }.getOrNull().orEmpty() }
                VisionBundle(bJob.await(), lJob.await(), dJob.await(), tJob.await(), fJob.await())
            }
        } finally {
            runCatching { barcodeClient.close() }
            runCatching { latinTextClient.close() }
            runCatching { devanagariTextClient.close() }
            runCatching { labelerClient.close() }
            runCatching { faceClient.close() }
        }

        val combinedText = buildList {
            if (latinText.isNotBlank()) add(latinText)
            if (devText.isNotBlank() && devText != latinText && !latinText.contains(devText)) add(devText)
        }.joinToString("\n").trim()

        val qrList = barcodes.mapNotNull { bc ->
            val raw = bc.rawValue?.trim().orEmpty()
            if (raw.isEmpty()) return@mapNotNull null
            val formatLabel = when (bc.valueType) {
                Barcode.TYPE_URL -> "URL"
                Barcode.TYPE_CONTACT_INFO -> "Contact vCard"
                Barcode.TYPE_WIFI -> "Wi-Fi QR"
                Barcode.TYPE_PHONE -> "Phone QR"
                else -> if (raw.startsWith("upi://pay", true)) "India UPI QR" else "QR / Barcode"
            }
            ScannedQrResult(
                rawValue = raw,
                formatLabel = formatLabel,
                upiPayload = parseUpiQr(raw)
            )
        }

        val phones = extractIndianPhonesFromText(
            combinedText + "\n" + qrList.joinToString("\n") { it.rawValue }
        )

        val tags = labels
            .filter { it.confidence >= 0.55f }
            .sortedByDescending { it.confidence }
            .take(6)
            .map { "${it.text} ${(it.confidence * 100).toInt()}%" }

        val smiling = faces.count { (it.smilingProbability ?: 0f) >= 0.65f }

        val summaryParts = buildList {
            if (qrList.isNotEmpty()) add("${qrList.size} QR/UPI")
            if (phones.isNotEmpty()) add("${phones.size} +91 number(s)")
            if (combinedText.isNotBlank()) add("OCR ${combinedText.lines().size} line(s)")
            if (faces.isNotEmpty()) add("${faces.size} face(s)")
            if (tags.isNotEmpty()) add("${tags.size} smart tags")
        }

        OnDeviceVisionResult(
            extractedText = combinedText,
            detectedIndianPhones = phones,
            qrCodes = qrList,
            smartTags = tags,
            faceCount = faces.size,
            smilingFaces = smiling,
            engineSummary = if (summaryParts.isEmpty()) "No text, QR, or tags detected" else summaryParts.joinToString(" • ")
        )
    }
}
