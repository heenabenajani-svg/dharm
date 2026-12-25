package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.media.ExifInterface
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.PhoneForwarded
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.model.CallChannel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.utils.PhoneAndValidationUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

sealed class PhotoEditTarget {
    abstract val label: String
    abstract val initialUriString: String?

    data class AccountPhoto(
        val accountId: String,
        override val label: String,
        override val initialUriString: String? = null
    ) : PhotoEditTarget()

    data class MemberPhoto(
        val memberId: String,
        override val label: String,
        override val initialUriString: String? = null
    ) : PhotoEditTarget()

    data class CustomerPhoto(
        val customerId: String,
        override val label: String,
        override val initialUriString: String? = null
    ) : PhotoEditTarget()

    data class StagedAttachmentPhoto(
        val attachmentId: String,
        override val label: String,
        override val initialUriString: String? = null
    ) : PhotoEditTarget()

    data class MessageAttachmentPhoto(
        val messageId: String,
        val attachmentId: String,
        override val label: String,
        override val initialUriString: String? = null
    ) : PhotoEditTarget()

    data class CallbackPhoto(
        override val label: String,
        override val initialUriString: String? = null,
        val onPhotoSaved: (String) -> Unit
    ) : PhotoEditTarget()
}

enum class PhotoFilterPreset(val label: String) {
    ORIGINAL("Original"),
    VIVID("Vivid"),
    BW("B&W"),
    WARM("Warm"),
    COOL("Cool"),
    VINTAGE("Vintage")
}

enum class PhotoCropAspect(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    LANDSCAPE_16_9("16:9", 16f / 9f)
}

private fun buildAndroidColorMatrix(
    brightness: Float,
    contrast: Float,
    preset: PhotoFilterPreset
): ColorMatrix {
    val result = ColorMatrix()
    when (preset) {
        PhotoFilterPreset.ORIGINAL -> Unit
        PhotoFilterPreset.VIVID -> {
            val sat = ColorMatrix().apply { setSaturation(1.42f) }
            result.postConcat(sat)
        }
        PhotoFilterPreset.BW -> {
            val sat = ColorMatrix().apply { setSaturation(0f) }
            result.postConcat(sat)
        }
        PhotoFilterPreset.WARM -> {
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.10f, 0f, 0f, 0f, 12f,
                        0f, 1.02f, 0f, 0f, 4f,
                        0f, 0f, 0.88f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        PhotoFilterPreset.COOL -> {
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        0.90f, 0f, 0f, 0f, -8f,
                        0f, 1.02f, 0f, 0f, 4f,
                        0f, 0f, 1.14f, 0f, 12f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        PhotoFilterPreset.VINTAGE -> {
            val sat = ColorMatrix().apply { setSaturation(0.55f) }
            result.postConcat(sat)
            result.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.08f, 0.08f, 0f, 0f, 14f,
                        0.04f, 1.02f, 0f, 0f, 8f,
                        0f, 0f, 0.82f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    val translate = (brightness * 100f) + (-0.5f * contrast + 0.5f) * 255f
    val bc = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    result.postConcat(bc)
    return result
}

private fun decodeScaledBitmapWithExif(context: Context, uri: Uri, maxDim: Int = 1440): Bitmap? {
    return runCatching {
        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return null

        val exifDeg = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        val largest = maxOf(raw.width, raw.height)
        val scale = if (largest > maxDim) maxDim.toFloat() / largest else 1f
        if (exifDeg == 0f && scale >= 0.99f) return raw

        val m = Matrix().apply {
            if (scale < 0.99f) postScale(scale, scale)
            if (exifDeg != 0f) postRotate(exifDeg)
        }
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
    }.getOrNull()
}

suspend fun saveEditedPhotoToInternalStorage(
    context: Context,
    sourceUri: Uri,
    brightness: Float,
    contrast: Float,
    filter: PhotoFilterPreset,
    rotationDeg: Int,
    flipH: Boolean,
    cropAspect: PhotoCropAspect,
    caption: String
): Uri? = withContext(Dispatchers.IO) {
    runCatching {
        val base = decodeScaledBitmapWithExif(context, sourceUri, maxDim = 1440) ?: return@withContext null

        // Rotate + Flip
        val transform = Matrix().apply {
            if (flipH) postScale(-1f, 1f)
            if (rotationDeg % 360 != 0) postRotate(rotationDeg.toFloat())
        }
        val oriented = if (flipH || rotationDeg % 360 != 0) {
            Bitmap.createBitmap(base, 0, 0, base.width, base.height, transform, true)
        } else {
            base
        }

        // Aspect center crop
        val cropped = if (cropAspect.ratio != null) {
            val targetRatio = cropAspect.ratio
            val srcRatio = oriented.width.toFloat() / oriented.height.toFloat().coerceAtLeast(1f)
            val cropW: Int
            val cropH: Int
            if (srcRatio > targetRatio) {
                cropH = oriented.height
                cropW = (cropH * targetRatio).roundToInt().coerceIn(1, oriented.width)
            } else {
                cropW = oriented.width
                cropH = (cropW / targetRatio).roundToInt().coerceIn(1, oriented.height)
            }
            val startX = ((oriented.width - cropW) / 2).coerceAtLeast(0)
            val startY = ((oriented.height - cropH) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(oriented, startX, startY, cropW, cropH)
        } else {
            oriented
        }

        // Apply color matrix + optional caption overlay
        val out = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(buildAndroidColorMatrix(brightness, contrast, filter))
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)

        val cleanCaption = caption.trim()
        if (cleanCaption.isNotEmpty()) {
            val barH = (out.height * 0.14f).coerceIn(56f, 160f)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(175, 0, 0, 0)
            }
            canvas.drawRect(0f, out.height - barH, out.width.toFloat(), out.height.toFloat(), bgPaint)

            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textAlign = Paint.Align.CENTER
                textSize = (barH * 0.36f).coerceIn(20f, 44f)
                isFakeBoldText = true
            }
            val textBounds = Rect()
            textPaint.getTextBounds(cleanCaption, 0, cleanCaption.length, textBounds)
            val maxChars = (out.width / (textPaint.textSize * 0.56f)).toInt().coerceAtLeast(12)
            val displayText = if (cleanCaption.length > maxChars) cleanCaption.take(maxChars - 1) + "…" else cleanCaption
            val y = out.height - (barH / 2f) + (textBounds.height() / 2f)
            canvas.drawText(displayText, out.width / 2f, y, textPaint)
        }

        val dir = File(context.filesDir, "edited_photos").apply { mkdirs() }
        val file = File(dir, "dharm_photo_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { fos ->
            out.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        Uri.fromFile(file)
    }.getOrNull()
}

@Composable
fun PhotoAddAndEditModal(
    title: String,
    initialUriString: String?,
    onDismiss: () -> Unit,
    onApplyPhoto: (String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember(initialUriString) {
        mutableStateOf(initialUriString?.let { runCatching { Uri.parse(it) }.getOrNull() })
    }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var filter by remember { mutableStateOf(PhotoFilterPreset.ORIGINAL) }
    var rotationDeg by remember { mutableIntStateOf(0) }
    var flipH by remember { mutableStateOf(false) }
    var cropAspect by remember { mutableStateOf(PhotoCropAspect.ORIGINAL) }
    var caption by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            rotationDeg = 0
            flipH = false
            brightness = 0f
            contrast = 1f
            filter = PhotoFilterPreset.ORIGINAL
            errorMsg = null
        }
    }

    LaunchedEffect(selectedUri) {
        previewBitmap = selectedUri?.let { uri ->
            withContext(Dispatchers.IO) {
                decodeScaledBitmapWithExif(context, uri, maxDim = 960)
            }
        }
    }

    val composeColorFilter = remember(brightness, contrast, filter) {
        val m = buildAndroidColorMatrix(brightness, contrast, filter)
        ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(m.array))
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Add photo, filter, crop, rotate & caption",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                    IconButton(onClick = { if (!isSaving) onDismiss() }) {
                        Icon(Icons.Rounded.Close, "Close photo editor", tint = palette.textMuted)
                    }
                }

                // Preview Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.background)
                        .clickable {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("photo_editor_preview_box"),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Edited photo preview",
                            colorFilter = composeColorFilter,
                            contentScale = if (cropAspect == PhotoCropAspect.ORIGINAL) ContentScale.Fit else ContentScale.Crop,
                            modifier = Modifier
                                .let { base ->
                                    val targetRatio = cropAspect.ratio
                                    if (targetRatio != null) base.aspectRatio(targetRatio, matchHeightConstraintsFirst = true)
                                    else base.fillMaxSize()
                                }
                                .graphicsLayer {
                                    rotationZ = rotationDeg.toFloat()
                                    scaleX = if (flipH) -1f else 1f
                                }
                        )
                        if (caption.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = caption.trim(),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else if (selectedUri != null) {
                        AsyncImage(
                            model = selectedUri,
                            contentDescription = "Selected photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Pick photo",
                                tint = palette.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Tap to pick a photo from your device",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Zero storage permission • JPG, PNG, WEBP",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                    }
                }

                // Pick / Rotate / Flip Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).testTag("photo_editor_pick_button")
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (selectedUri == null) "Pick Photo" else "Change", maxLines = 1)
                    }
                    IconButton(
                        onClick = { rotationDeg = (rotationDeg - 90) % 360 },
                        enabled = selectedUri != null
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateLeft, "Rotate left", tint = if (selectedUri != null) palette.textPrimary else palette.textMuted)
                    }
                    IconButton(
                        onClick = { rotationDeg = (rotationDeg + 90) % 360 },
                        enabled = selectedUri != null
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, "Rotate right", tint = if (selectedUri != null) palette.textPrimary else palette.textMuted)
                    }
                    IconButton(
                        onClick = { flipH = !flipH },
                        enabled = selectedUri != null
                    ) {
                        Icon(Icons.Rounded.Flip, "Flip horizontal", tint = if (flipH) palette.primary else palette.textPrimary)
                    }
                }

                // Filter Presets
                Text("Filters", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PhotoFilterPreset.entries) { preset ->
                        FilterChip(
                            selected = filter == preset,
                            onClick = { filter = preset },
                            label = { Text(preset.label) }
                        )
                    }
                }

                // Crop Aspect Presets
                Text("Crop Aspect", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PhotoCropAspect.entries) { aspect ->
                        FilterChip(
                            selected = cropAspect == aspect,
                            onClick = { cropAspect = aspect },
                            label = { Text(aspect.label) }
                        )
                    }
                }

                // Brightness & Contrast Sliders
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Brightness", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                        Text("${(brightness * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textMuted)
                    }
                    Slider(
                        value = brightness,
                        onValueChange = { brightness = it },
                        valueRange = -0.45f..0.45f
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Contrast", style = MaterialTheme.typography.labelMedium, color = palette.textSecondary)
                        Text("${(contrast * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = palette.textMuted)
                    }
                    Slider(
                        value = contrast,
                        onValueChange = { contrast = it },
                        valueRange = 0.6f..1.6f
                    )
                }

                // Optional Watermark / Caption Overlay
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(60) },
                    label = { Text("Caption overlay on photo (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("photo_editor_caption_input")
                )

                errorMsg?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = palette.danger)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            brightness = 0f
                            contrast = 1f
                            filter = PhotoFilterPreset.ORIGINAL
                            rotationDeg = 0
                            flipH = false
                            cropAspect = PhotoCropAspect.ORIGINAL
                            caption = ""
                        },
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset")
                    }
                    Button(
                        onClick = {
                            val src = selectedUri ?: return@Button
                            isSaving = true
                            errorMsg = null
                            scope.launch {
                                val saved = saveEditedPhotoToInternalStorage(
                                    context = context,
                                    sourceUri = src,
                                    brightness = brightness,
                                    contrast = contrast,
                                    filter = filter,
                                    rotationDeg = rotationDeg,
                                    flipH = flipH,
                                    cropAspect = cropAspect,
                                    caption = caption
                                )
                                isSaving = false
                                if (saved != null) {
                                    onApplyPhoto(saved.toString())
                                } else {
                                    // Fallback to original picked URI if bitmap decode fails
                                    onApplyPhoto(src.toString())
                                }
                            }
                        },
                        enabled = selectedUri != null && !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.weight(1.4f).testTag("photo_editor_save_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.onPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Saving…")
                        } else {
                            Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Photo")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Launches Android's system Phone Dialer pre-filled with the normalized Indian (+91) or E.164 number.
 * Uses ACTION_DIAL (zero dangerous permissions, Google Play policy compliant).
 */
fun launchRealIndianCall(
    context: Context,
    rawOrE164Phone: String,
    onFallbackToast: (String, String) -> Unit
): Boolean {
    val norm = PhoneAndValidationUtils.normalizePhone(rawOrE164Phone)
    if (!norm.isValid) {
        onFallbackToast("Invalid Number", norm.errorReason ?: "Enter a valid 10-digit Indian phone number")
        return false
    }
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${norm.e164}")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        onFallbackToast("Calling ${norm.formattedPreview}", "Opened Android Phone dialer")
        true
    }.getOrElse {
        onFallbackToast("Dialer Unavailable", "Copy number: ${norm.e164}")
        false
    }
}

data class QuickDialContact(
    val name: String,
    val e164Phone: String,
    val company: String = "",
    val photoUrl: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndianPhoneDialerSheet(
    initialPhone: String = "",
    initialName: String = "",
    quickContacts: List<QuickDialContact> = emptyList(),
    onDismiss: () -> Unit,
    onSaveIndianContact: (name: String, phoneRaw: String, company: String, photoUri: String?) -> Unit,
    onLogRealCall: (peerName: String, e164Phone: String) -> Unit,
    onStartVoipCall: (peerName: String, e164Phone: String) -> Unit,
    onStartInAppChat: ((peerName: String, e164Phone: String, photoUrl: String?) -> Unit)? = null,
    onImportDeviceContacts: ((List<Pair<String, String>>) -> Int)? = null,
    onToast: (String, String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val dialCodes = remember {
        listOf(
            Triple("+91", "IN", 10),
            Triple("+1", "US", 10),
            Triple("+44", "UK", 10),
            Triple("+971", "UAE", 9),
            Triple("+65", "SG", 8),
            Triple("+61", "AU", 9),
            Triple("+81", "JP", 10)
        )
    }

    var selectedCode by remember { mutableStateOf("+91") }
    var searchFilter by remember { mutableStateOf("") }
    var digits by remember(initialPhone) {
        val raw = initialPhone.trim()
        val matched = dialCodes.firstOrNull { raw.startsWith(it.first) }
        val code = matched?.first ?: "+91"
        val body = raw.removePrefix(code).filter(Char::isDigit).take(15)
        mutableStateOf(
            if (code == "+91" && body.startsWith("91") && body.length == 12) body.drop(2) else body.takeLast(12)
        )
    }
    var contactName by remember(initialName) { mutableStateOf(initialName) }
    var company by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var showPhotoEditor by remember { mutableStateOf(false) }

    val activeMeta = remember(selectedCode) { dialCodes.firstOrNull { it.first == selectedCode } ?: dialCodes.first() }
    val candidate = remember(selectedCode, digits) { if (digits.isBlank()) "" else "$selectedCode$digits" }
    val norm = remember(selectedCode, digits) {
        if (selectedCode == "+91") {
            PhoneAndValidationUtils.normalizePhone(candidate)
        } else {
            val clean = digits.filter(Char::isDigit)
            val ok = clean.length in 7..14
            val e164 = if (ok) "$selectedCode$clean" else ""
            com.example.utils.NormalizedPhoneResult(
                raw = candidate,
                e164 = e164,
                countryCode = selectedCode,
                formattedPreview = if (ok) "$selectedCode $clean" else candidate,
                isValid = ok,
                errorReason = if (ok) null else "Enter 7–14 digits"
            )
        }
    }
    val filteredContacts = remember(quickContacts, searchFilter) {
        val q = searchFilter.trim().lowercase()
        if (q.isEmpty()) quickContacts else quickContacts.filter {
            it.name.lowercase().contains(q) || it.company.lowercase().contains(q) || it.e164Phone.contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Dialpad, "Universal Dialer", tint = palette.primary)
                    }
                    Column {
                        Text(
                            text = "Universal Dialer & Contacts",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Global & India (+91) • Add photo • Direct call & VoIP",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Close dialer", tint = palette.textMuted)
                }
            }

            // Country code quick chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(dialCodes) { (code, region, _) ->
                    FilterChip(
                        selected = selectedCode == code,
                        onClick = { selectedCode = code },
                        label = { Text("$region $code", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            // Real Device Contacts Import (optional runtime READ_CONTACTS permission)
            if (onImportDeviceContacts != null) {
                val scope = rememberCoroutineScope()
                var isImporting by remember { mutableStateOf(false) }
                val readRealContacts: () -> Unit = {
                    isImporting = true
                    scope.launch(Dispatchers.IO) {
                        val imported = mutableListOf<Pair<String, String>>()
                        runCatching {
                            context.contentResolver.query(
                                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                                arrayOf(
                                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                                    ContactsContract.CommonDataKinds.Phone.NUMBER
                                ),
                                null,
                                null,
                                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
                            )?.use { cursor ->
                                val nameCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                                val numCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                while (cursor.moveToNext()) {
                                    val n = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                                    val p = if (numCol >= 0) cursor.getString(numCol).orEmpty() else ""
                                    if (p.filter(Char::isDigit).length >= 7) {
                                        imported.add(n to p)
                                    }
                                }
                            }
                        }
                        withContext(Dispatchers.Main) {
                            isImporting = false
                            if (imported.isEmpty()) {
                                onToast("Phone Contacts", "No phone numbers found on this device")
                            } else {
                                onImportDeviceContacts(imported)
                            }
                        }
                    }
                }
                val contactsPermLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) readRealContacts()
                    else onToast("Permission Needed", "Allow Contacts permission to sync real device contacts")
                }
                FilledTonalButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) readRealContacts() else contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dialer_import_device_contacts_btn")
                ) {
                    if (isImporting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Contacts, contentDescription = "Sync Device Contacts", modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isImporting) "Importing Device Contacts…" else "Import All Real Device Contacts (${quickContacts.size} saved)",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (quickContacts.isNotEmpty()) {
                OutlinedTextField(
                    value = searchFilter,
                    onValueChange = { searchFilter = it },
                    placeholder = { Text("Search saved contacts by name or number…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, "Search contacts") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialer_search_input")
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filteredContacts) { qc ->
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairlineBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(100.dp))
                                .clickable {
                                    val hit = dialCodes.firstOrNull { qc.e164Phone.startsWith(it.first) }
                                    selectedCode = hit?.first ?: "+91"
                                    val rest = qc.e164Phone.removePrefix(selectedCode).filter(Char::isDigit)
                                    digits = rest
                                    contactName = qc.name
                                    company = qc.company
                                    if (!qc.photoUrl.isNullOrBlank()) photoUri = qc.photoUrl
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PhotoAvatar(
                                    photoUrl = qc.photoUrl,
                                    name = qc.name,
                                    accentColor = palette.primary,
                                    size = 30.dp,
                                    onClick = if (onStartInAppChat != null) {
                                        { onStartInAppChat(qc.name, qc.e164Phone, qc.photoUrl) }
                                    } else null
                                )
                                Text(
                                    text = qc.name.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.textPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Prominent Contact Photo Slot + Name + Business/Area
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceElevated)
                            .clickable { showPhotoEditor = true }
                            .testTag("dialer_add_photo_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (photoUri != null) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Contact photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(Icons.Rounded.AddAPhoto, "Add contact photo", tint = palette.primary, modifier = Modifier.size(26.dp))
                        }
                    }
                    Text(
                        text = if (photoUri != null) "Edit Photo" else "Add Photo",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.primary
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = contactName,
                        onValueChange = { contactName = it },
                        label = { Text("Contact Name (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("dialer_name_input")
                    )
                    OutlinedTextField(
                        value = company,
                        onValueChange = { company = it },
                        label = { Text("Role / Business / Area (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Number Display Bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(
                    1.dp,
                    when {
                        digits.isEmpty() -> palette.hairlineBorder
                        norm.isValid -> palette.success
                        else -> palette.warning
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = selectedCode,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                        color = palette.primary
                    )
                    Text(
                        text = if (digits.isEmpty()) "Tap digits below" else {
                            if (digits.length > 5) "${digits.take(5)} ${digits.drop(5)}" else digits
                        },
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (digits.isEmpty()) palette.textMuted else palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (digits.isNotEmpty()) {
                        IconButton(onClick = { digits = digits.dropLast(1) }) {
                            Icon(Icons.AutoMirrored.Rounded.Backspace, "Backspace", tint = palette.textSecondary)
                        }
                    }
                }
            }

            Text(
                text = when {
                    digits.isEmpty() -> "Ready • ${activeMeta.second} ($selectedCode) or pick any country above"
                    norm.isValid -> "Ready to call: ${norm.formattedPreview}"
                    else -> norm.errorReason ?: "Enter a valid phone number"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (norm.isValid) palette.success else palette.textMuted
            )

            // Visual Keypad (3x4)
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("CLR", "0", "PASTE")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        when (key) {
                                            "CLR" -> digits = ""
                                            "PASTE" -> {
                                                val text = clipboard.getText()?.text.orEmpty().trim()
                                                val hit = dialCodes.firstOrNull { text.startsWith(it.first) }
                                                if (hit != null) {
                                                    selectedCode = hit.first
                                                    digits = text.removePrefix(hit.first).filter(Char::isDigit).take(14)
                                                } else if (selectedCode == "+91") {
                                                    val pNorm = PhoneAndValidationUtils.normalizePhone(text)
                                                    digits = if (pNorm.isValid) pNorm.e164.removePrefix("+91").takeLast(10)
                                                    else text.filter(Char::isDigit).takeLast(10)
                                                } else {
                                                    digits = text.filter(Char::isDigit).take(14)
                                                }
                                            }
                                            else -> if (digits.length < 14) digits += key
                                        }
                                    }
                                    .testTag("dialer_key_$key")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        style = if (key.length == 1) {
                                            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                        } else {
                                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        },
                                        color = if (key == "CLR") palette.danger else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Primary Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val name = contactName.trim().ifBlank { norm.formattedPreview }
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${norm.e164}")).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        val ok = runCatching {
                            context.startActivity(intent)
                            onToast("Calling ${norm.formattedPreview}", "Opened Android Phone dialer")
                            true
                        }.getOrElse {
                            clipboard.setText(AnnotatedString(norm.e164))
                            onToast("Copied Number", norm.e164)
                            false
                        }
                        if (ok) onLogRealCall(name, norm.e164)
                    },
                    enabled = norm.isValid,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.success, contentColor = Color.Black),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialer_real_call_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.PhoneForwarded, contentDescription = "Call Now", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Call Now", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        val name = contactName.trim().ifBlank { norm.formattedPreview }
                        onSaveIndianContact(name, norm.e164, company.trim(), photoUri)
                        onDismiss()
                    },
                    enabled = norm.isValid,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialer_save_contact_button")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "Save Contact", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Contact")
                }
            }

            // Secondary Actions (VoIP, ChatLine, Copy)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val name = contactName.trim().ifBlank { norm.formattedPreview }
                        onStartVoipCall(name, norm.e164)
                        onDismiss()
                    },
                    enabled = norm.isValid,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.WifiCalling3, contentDescription = "VoIP Call", tint = palette.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("VoIP", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(norm.e164))
                        onToast("Copied", norm.formattedPreview)
                    },
                    enabled = norm.isValid,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Number", tint = palette.secondary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val name = contactName.trim().ifBlank { norm.formattedPreview }
                        if (onStartInAppChat != null) {
                            onStartInAppChat(name, norm.e164, photoUri)
                            onDismiss()
                        } else {
                            val url = PhoneAndValidationUtils.buildWaMeUrl(norm.e164, "Hi from Sangam!")
                            if (url != null) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    onToast("ChatLine", "Opened chat with ${norm.formattedPreview}")
                                }.onFailure {
                                    clipboard.setText(AnnotatedString(url))
                                    onToast("Copied Link", url)
                                }
                            }
                        }
                    },
                    enabled = norm.isValid,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dialer_chat_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = "Open Chat", tint = palette.success, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Chat", maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (showPhotoEditor) {
        PhotoAddAndEditModal(
            title = "Contact Photo",
            initialUriString = photoUri,
            onDismiss = { showPhotoEditor = false },
            onApplyPhoto = { uri ->
                photoUri = uri
                showPhotoEditor = false
            }
        )
    }
}
