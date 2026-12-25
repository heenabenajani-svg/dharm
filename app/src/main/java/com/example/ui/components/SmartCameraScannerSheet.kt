package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ai.OnDeviceVisionEngine
import com.example.ai.OnDeviceVisionResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.Executors

/**
 * Offline Smart Camera & Document Scanner powered by CameraX + bundled Google ML Kit:
 * - Live QR / India UPI QR scanning in viewfinder
 * - Full English + Hindi/Devanagari OCR for GST bills & cards
 * - On-device TFLite Image Labeling & Face Detection
 * - Direct UPI payment launch, +91 dialer, CRM contact save, & chat sharing
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartCameraScannerSheet(
    onDismiss: () -> Unit,
    onSendResultToChat: (String) -> Unit,
    onDialPhone: (String) -> Unit,
    onSaveIndianContact: (name: String, phone: String) -> Unit,
    onToast: (String, String) -> Unit,
    onOpenReelCamera: (() -> Unit)? = null
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var torchEnabled by remember { mutableStateOf(false) }
    var liveQrHint by remember { mutableStateOf<String?>(null) }
    var isAnalyzing by remember { mutableStateOf(false) }
    var visionResult by remember { mutableStateOf<OnDeviceVisionResult?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraControlRef by remember { mutableStateOf<androidx.camera.core.CameraControl?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isAnalyzing = true
            scope.launch {
                visionResult = OnDeviceVisionEngine.analyzeImageUri(context, uri)
                isAnalyzing = false
            }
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
                .heightIn(max = 740.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.QrCodeScanner, null, tint = palette.primary)
                    }
                    Column {
                        Text(
                            "Smart Lens Scanner",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            "Offline OCR (EN/HI) • UPI QR • Tags • Faces",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("scanner_close_button")
                ) {
                    Icon(Icons.Rounded.Close, "Close scanner", tint = palette.textMuted)
                }
            }

            // Live CameraX Preview OR Permission Gate
            if (hasCameraPermission) {
                val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
                val liveBarcodeScanner = remember { BarcodeScanning.getClient() }
                var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

                DisposableEffect(Unit) {
                    onDispose {
                        runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
                        runCatching { liveBarcodeScanner.close() }
                        analysisExecutor.shutdown()
                    }
                }

                LaunchedEffect(previewViewRef, lensFacing, lifecycleOwner) {
                    val pv = previewViewRef ?: return@LaunchedEffect
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    providerFuture.addListener({
                        runCatching {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(pv.surfaceProvider)
                            }
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .build()
                            imageCaptureRef = capture

                            val resolutionSelector = ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(640, 480),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()

                            val analysis = ImageAnalysis.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            analysis.setAnalyzer(analysisExecutor) { proxy ->
                                @Suppress("UnsafeOptInUsageError")
                                val mediaImg = proxy.image
                                if (mediaImg != null) {
                                    val input = InputImage.fromMediaImage(mediaImg, proxy.imageInfo.rotationDegrees)
                                    liveBarcodeScanner.process(input)
                                        .addOnSuccessListener { codes ->
                                            val first = codes.firstOrNull()?.rawValue
                                            if (!first.isNullOrBlank()) {
                                                liveQrHint = first
                                            }
                                        }
                                        .addOnCompleteListener { proxy.close() }
                                } else {
                                    proxy.close()
                                }
                            }

                            provider.unbindAll()
                            val selector = CameraSelector.Builder()
                                .requireLensFacing(lensFacing)
                                .build()
                            val camera = provider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                                capture,
                                analysis
                            )
                            cameraControlRef = camera.cameraControl
                            if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                camera.cameraControl.enableTorch(torchEnabled)
                            } else {
                                torchEnabled = false
                            }
                        }
                    }, ContextCompat.getMainExecutor(context))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(270.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black)
                        .border(1.dp, palette.primary.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                previewViewRef = this
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Framing reticle
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(168.dp)
                            .border(2.dp, palette.primary.copy(alpha = 0.78f), RoundedCornerShape(20.dp))
                    )

                    // Controls overlay
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                torchEnabled = !torchEnabled
                                cameraControlRef?.enableTorch(torchEnabled)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .testTag("scanner_flash_button")
                        ) {
                            Icon(
                                if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                contentDescription = "Toggle flash",
                                tint = if (torchEnabled) palette.warning else Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                liveQrHint = null
                                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                    CameraSelector.LENS_FACING_FRONT
                                } else {
                                    CameraSelector.LENS_FACING_BACK
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.6f))
                                .testTag("scanner_flip_button")
                        ) {
                            Icon(Icons.Rounded.Cameraswitch, "Flip camera", tint = Color.White)
                        }
                    }

                    // Live QR hint banner
                    liveQrHint?.let { qr ->
                        val upi = remember(qr) { OnDeviceVisionEngine.parseUpiQr(qr) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, palette.primary),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(10.dp)
                                .fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (upi != null) "India UPI QR Detected" else "QR Detected",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primary
                                    )
                                    Text(
                                        if (upi != null) "${upi.payeeName} • ${upi.pa}" else qr.take(64),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                TextButton(onClick = {
                                    if (upi != null) {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(upi.rawUri)))
                                        }.onFailure {
                                            onToast("UPI App", "No UPI app installed to open payment link")
                                        }
                                    } else {
                                        clipboard.setText(AnnotatedString(qr))
                                        onToast("QR Copied", qr.take(40))
                                    }
                                }) {
                                    Text(if (upi != null) "Pay" else "Copy", color = palette.primary)
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, null, tint = palette.primary, modifier = Modifier.size(36.dp))
                        Text(
                            "Enable camera for live QR, UPI & GST bill scanning",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textPrimary
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                            modifier = Modifier.testTag("scanner_grant_camera_button")
                        ) {
                            Text("Allow Camera")
                        }
                    }
                }
            }

            // Action Buttons: Capture Frame & Pick From Gallery
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val cap = imageCaptureRef
                        if (cap == null) {
                            galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            return@Button
                        }
                        isAnalyzing = true
                        val outFile = File(context.cacheDir, "scan_${System.currentTimeMillis()}.jpg")
                        val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                        cap.takePicture(
                            opts,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                    scope.launch {
                                        try {
                                            visionResult = OnDeviceVisionEngine.analyzeImageUri(
                                                context,
                                                Uri.fromFile(outFile)
                                            )
                                        } finally {
                                            runCatching { outFile.delete() }
                                            isAnalyzing = false
                                        }
                                    }
                                }
                                override fun onError(exception: ImageCaptureException) {
                                    runCatching { outFile.delete() }
                                    isAnalyzing = false
                                    onToast("Scanner Error", exception.message ?: "Could not capture frame")
                                }
                            }
                        )
                    },
                    enabled = !isAnalyzing && hasCameraPermission,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scanner_capture_button")
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.DocumentScanner, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Scan Now", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isAnalyzing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("scanner_gallery_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("From Photo", maxLines = 1)
                }
            }

            if (onOpenReelCamera != null) {
                FilledTonalButton(
                    onClick = {
                        onDismiss()
                        onOpenReelCamera()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("scanner_make_reel_button")
                ) {
                    Icon(Icons.Rounded.VideoCall, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Switch to Reel Camera & Editor", fontWeight = FontWeight.Bold)
                }
            }

            // Results Panel
            visionResult?.let { res ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = res.engineSummary,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.primary
                        )

                        if (res.qrCodes.isNotEmpty()) {
                            res.qrCodes.forEach { qr ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = palette.background,
                                    border = BorderStroke(1.dp, palette.hairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(qr.formatLabel, style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                                            Text(
                                                qr.upiPayload?.let { "${it.payeeName} (${it.pa}) ${if (it.amount.isNotBlank()) "₹${it.amount}" else ""}" } ?: qr.rawValue,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary
                                            )
                                        }
                                        if (qr.upiPayload != null) {
                                            TextButton(onClick = {
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(qr.upiPayload.rawUri)))
                                                }.onFailure {
                                                    onToast("UPI", "No UPI app found")
                                                }
                                            }) {
                                                Text("Pay UPI")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (res.detectedIndianPhones.isNotEmpty()) {
                            Text("Detected +91 Numbers", style = MaterialTheme.typography.labelMedium, color = palette.secondary)
                            res.detectedIndianPhones.forEach { phone ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        phone,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = palette.textPrimary
                                    )
                                    Row {
                                        TextButton(onClick = { onDialPhone(phone) }) { Text("Call") }
                                        TextButton(onClick = { onSaveIndianContact("Scanned Contact", phone) }) { Text("Save") }
                                    }
                                }
                            }
                        }

                        if (res.smartTags.isNotEmpty() || res.faceCount > 0) {
                            Text(
                                buildString {
                                    if (res.faceCount > 0) append("Faces: ${res.faceCount} (${res.smilingFaces} smiling) • ")
                                    append(res.smartTags.joinToString(", "))
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }

                        if (res.extractedText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = palette.background,
                                border = BorderStroke(1.dp, palette.hairlineBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = res.extractedText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        val shareText = buildString {
                            appendLine("Smart Lens Scan (${res.engineSummary})")
                            if (res.qrCodes.isNotEmpty()) appendLine("QR: ${res.qrCodes.joinToString { it.rawValue }}")
                            if (res.detectedIndianPhones.isNotEmpty()) appendLine("Phones: ${res.detectedIndianPhones.joinToString()}")
                            if (res.extractedText.isNotBlank()) appendLine("\n${res.extractedText}")
                        }.trim()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(shareText))
                                    onToast("Copied", "Scan result copied to clipboard")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scanner_copy_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy")
                            }
                            Button(
                                onClick = {
                                    onSendResultToChat(shareText)
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scanner_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send to Chat")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
