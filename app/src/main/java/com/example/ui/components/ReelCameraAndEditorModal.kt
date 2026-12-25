package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.model.ChatThread
import com.example.model.VideoReelPayload
import com.example.model.VideoReelScenePayload
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

enum class ReelFilterStyle(val label: String) {
    ORIGINAL("Original"),
    VIVID("Vivid"),
    FIREBLAZE("Fireblaze"),
    WARM("Warm"),
    COOL("Cool"),
    BW("B&W"),
    VINTAGE("Vintage")
}

private fun reelColorMatrix(filter: ReelFilterStyle, brightness: Float, contrast: Float): ColorFilter {
    val m = android.graphics.ColorMatrix()
    when (filter) {
        ReelFilterStyle.ORIGINAL -> Unit
        ReelFilterStyle.VIVID -> m.postConcat(android.graphics.ColorMatrix().apply { setSaturation(1.45f) })
        ReelFilterStyle.BW -> m.postConcat(android.graphics.ColorMatrix().apply { setSaturation(0f) })
        ReelFilterStyle.WARM -> m.postConcat(
            android.graphics.ColorMatrix(
                floatArrayOf(
                    1.12f, 0f, 0f, 0f, 12f,
                    0f, 1.02f, 0f, 0f, 4f,
                    0f, 0f, 0.86f, 0f, -8f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ReelFilterStyle.COOL -> m.postConcat(
            android.graphics.ColorMatrix(
                floatArrayOf(
                    0.88f, 0f, 0f, 0f, -8f,
                    0f, 1.03f, 0f, 0f, 5f,
                    0f, 0f, 1.15f, 0f, 14f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        ReelFilterStyle.VINTAGE -> {
            m.postConcat(android.graphics.ColorMatrix().apply { setSaturation(0.55f) })
            m.postConcat(
                android.graphics.ColorMatrix(
                    floatArrayOf(
                        1.10f, 0.06f, 0f, 0f, 16f,
                        0.04f, 1.02f, 0f, 0f, 6f,
                        0f, 0f, 0.80f, 0f, -8f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        ReelFilterStyle.FIREBLAZE -> {
            m.postConcat(android.graphics.ColorMatrix().apply { setSaturation(1.38f) })
            m.postConcat(
                android.graphics.ColorMatrix(
                    floatArrayOf(
                        1.24f, 0.08f, 0f, 0f, 22f,
                        0.02f, 0.96f, 0f, 0f, 4f,
                        0f, 0f, 0.72f, 0f, -14f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }
    val translate = (brightness * 100f) + (-0.5f * contrast + 0.5f) * 255f
    m.postConcat(
        android.graphics.ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    return ColorFilter.colorMatrix(ColorMatrix(m.array))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelCameraAndEditorModal(
    threads: List<ChatThread>,
    defaultChatId: String,
    initialMode: Int = 0, // 0 = Camera, 1 = Gallery, 2 = Edit
    onDismiss: () -> Unit,
    onGenerateAiCaption: (topic: String, onReady: (String) -> Unit) -> Unit,
    onPublishReel: (reel: VideoReelPayload, caption: String, targetChatId: String) -> Unit,
    onToast: (String, String) -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var step by remember(initialMode) { mutableIntStateOf(initialMode) } // 0=Camera, 1=Editor
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var torchOn by remember { mutableStateOf(false) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraControlRef by remember { mutableStateOf<androidx.camera.core.CameraControl?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    // Captured or picked media items (photos + optional real MP4 video)
    val sceneUris = remember { mutableStateListOf<Uri>() }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }

    // Editor controls
    var title by remember { mutableStateOf("") }
    var hookText by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(ReelFilterStyle.ORIGINAL) }
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var rotationDeg by remember { mutableIntStateOf(0) }
    var flipH by remember { mutableStateOf(false) }
    var speedLabel by remember { mutableStateOf("1.0x") }
    var motionStyle by remember { mutableStateOf("ZOOM_IN") }
    var musicMood by remember { mutableStateOf("Trending Beat") }
    var secondsPerScene by remember { mutableFloatStateOf(2.5f) }
    var targetChatId by remember(defaultChatId, threads) {
        mutableStateOf(defaultChatId.ifBlank { threads.firstOrNull()?.id ?: "ch_dharm_ai" })
    }
    var isPublishing by remember { mutableStateOf(false) }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (!granted) onToast("Camera Optional", "You can still pick photos or videos from Gallery!")
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { uris ->
        if (uris.isNotEmpty()) {
            val resolver = context.contentResolver
            uris.forEach { uri ->
                val mime = resolver.getType(uri).orEmpty()
                if (mime.startsWith("video/")) {
                    selectedVideoUri = uri
                } else {
                    sceneUris.add(uri)
                }
            }
            step = 1
        }
    }

    val videoOnlyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            step = 1
        }
    }

    // Automatically open gallery if user tapped "From Gallery"
    LaunchedEffect(initialMode) {
        if (initialMode == 1) {
            mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
        }
    }

    val colorFilter = remember(selectedFilter, brightness, contrast) {
        reelColorMatrix(selectedFilter, brightness, contrast)
    }

    val hasMedia = selectedVideoUri != null || sceneUris.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 780.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(palette.secondary, palette.primary))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MovieCreation, "Reel Studio", tint = Color.Black)
                    }
                    Column {
                        Text(
                            text = "Reel Camera & Editor",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )
                        Text(
                            text = "1. Camera or Gallery  •  2. Edit & Filter  •  3. Post Reel",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("reel_modal_close_btn")) {
                    Icon(Icons.Rounded.Close, "Close reel studio", tint = palette.textMuted)
                }
            }

            // Step Switcher Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(0, "1. Camera", Icons.Rounded.PhotoCamera),
                    Triple(1, "2. Edit (${sceneUris.size + if (selectedVideoUri != null) 1 else 0})", Icons.Rounded.AutoFixHigh)
                ).forEach { (idx, label, icon) ->
                    val active = step == idx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) palette.primary else palette.surfaceElevated,
                        border = BorderStroke(1.dp, if (active) palette.primary else palette.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { step = idx }
                            .testTag("reel_step_tab_$idx")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(icon, null, tint = if (active) palette.onPrimary else palette.textSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = if (active) palette.onPrimary else palette.textSecondary)
                        }
                    }
                }
            }

            if (step == 0) {
                // CAMERA + GALLERY CAPTURE VIEW
                if (hasCameraPerm) {
                    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

                    DisposableEffect(Unit) {
                        onDispose {
                            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
                        }
                    }

                    LaunchedEffect(previewViewRef, lensFacing, lifecycleOwner) {
                        val pv = previewViewRef ?: return@LaunchedEffect
                        val providerFuture = ProcessCameraProvider.getInstance(context)
                        providerFuture.addListener({
                            runCatching {
                                val provider = providerFuture.get()
                                val preview = Preview.Builder().build().also { it.setSurfaceProvider(pv.surfaceProvider) }
                                val capture = ImageCapture.Builder()
                                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                    .build()
                                imageCaptureRef = capture
                                provider.unbindAll()
                                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                                val cam = provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                                cameraControlRef = cam.cameraControl
                                if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                    cam.cameraControl.enableTorch(torchOn)
                                } else {
                                    torchOn = false
                                }
                            }
                        }, ContextCompat.getMainExecutor(context))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(310.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.Black)
                            .border(1.dp, palette.primary.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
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

                        // 9:16 frame hint
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                        ) {
                            Text(
                                text = "9:16 REEL • ${sceneUris.size} frames",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold),
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    torchOn = !torchOn
                                    cameraControlRef?.enableTorch(torchOn)
                                },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f))
                            ) {
                                Icon(if (torchOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff, "Flash", tint = if (torchOn) palette.warning else Color.White)
                            }
                            IconButton(
                                onClick = {
                                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                                },
                                modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f))
                            ) {
                                Icon(Icons.Rounded.Cameraswitch, "Flip camera", tint = Color.White)
                            }
                        }

                        // Shutter capture button
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                },
                                modifier = Modifier.testTag("reel_pick_gallery_btn")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Gallery")
                            }

                            IconButton(
                                onClick = {
                                    val cap = imageCaptureRef ?: return@IconButton
                                    isCapturing = true
                                    val dir = File(context.filesDir, "reel_captures").apply { mkdirs() }
                                    val outFile = File(dir, "reel_frame_${System.currentTimeMillis()}.jpg")
                                    val opts = ImageCapture.OutputFileOptions.Builder(outFile).build()
                                    cap.takePicture(
                                        opts,
                                        ContextCompat.getMainExecutor(context),
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                sceneUris.add(Uri.fromFile(outFile))
                                                isCapturing = false
                                                onToast("Frame Added", "Captured scene #${sceneUris.size}")
                                            }
                                            override fun onError(exception: ImageCaptureException) {
                                                isCapturing = false
                                                onToast("Capture Error", exception.message ?: "Could not capture")
                                            }
                                        }
                                    )
                                },
                                enabled = !isCapturing,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(palette.primary)
                                    .border(3.dp, Color.White, CircleShape)
                                    .testTag("reel_shutter_btn")
                            ) {
                                if (isCapturing) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = Color.Black)
                                } else {
                                    Icon(Icons.Rounded.CameraAlt, "Capture reel frame", tint = Color.Black, modifier = Modifier.size(30.dp))
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    videoOnlyLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                },
                                modifier = Modifier.testTag("reel_pick_video_btn")
                            ) {
                                Icon(Icons.Rounded.Videocam, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Video")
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
                            Icon(Icons.Rounded.VideoCameraFront, null, tint = palette.primary, modifier = Modifier.size(40.dp))
                            Text("Allow Camera to Shoot Reels", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.textPrimary)
                            Text("Capture live scenes or pick up to 8 photos & videos directly from your gallery (zero broad storage permissions).", style = MaterialTheme.typography.bodySmall, color = palette.textMuted, textAlign = TextAlign.Center)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { cameraPermLauncher.launch(Manifest.permission.CAMERA) }) {
                                    Text("Allow Camera")
                                }
                                OutlinedButton(onClick = {
                                    mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                }) {
                                    Text("Pick From Gallery")
                                }
                            }
                        }
                    }
                }

                // Captured scenes strip
                if (sceneUris.isNotEmpty() || selectedVideoUri != null) {
                    Text("Captured & Selected Media", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedVideoUri?.let { vUri ->
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.secondary.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, palette.secondary),
                                    modifier = Modifier.height(74.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.VideoLibrary, null, tint = palette.secondary)
                                        Text("Video Ready", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                        IconButton(onClick = { selectedVideoUri = null }) {
                                            Icon(Icons.Rounded.Close, "Remove video", tint = palette.textMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                        items(sceneUris.indices.toList()) { idx ->
                            val uri = sceneUris[idx]
                            Box(modifier = Modifier.size(74.dp).clip(RoundedCornerShape(12.dp))) {
                                AsyncImage(model = uri, contentDescription = "Scene ${idx + 1}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                IconButton(
                                    onClick = { sceneUris.removeAt(idx) },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .background(Color.Black.copy(alpha = 0.7f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Close, "Remove frame", tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { step = 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("reel_next_edit_btn")
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Next: Edit Reel (Filters, Music & AI Caption)", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // FULL REEL EDITOR VIEW
                if (!hasMedia) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null, tint = palette.primary, modifier = Modifier.size(40.dp))
                            Text("Add a photo or video to start editing", color = palette.textPrimary, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { step = 0 }) { Text("Open Camera") }
                                OutlinedButton(onClick = {
                                    mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                }) { Text("From Gallery") }
                            }
                        }
                    }
                } else {
                    // Live Edited Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        val vUri = selectedVideoUri
                        if (vUri != null) {
                            DharmExoVideoPlayer(
                                mediaUriOrPath = vUri.toString(),
                                modifier = Modifier.fillMaxSize(),
                                autoPlay = true,
                                loop = true,
                                showNativeControls = true
                            )
                        } else if (sceneUris.isNotEmpty()) {
                            AsyncImage(
                                model = sceneUris.first(),
                                contentDescription = "Edited reel preview",
                                contentScale = ContentScale.Crop,
                                colorFilter = colorFilter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        rotationZ = rotationDeg.toFloat()
                                        scaleX = if (flipH) -1f else 1f
                                    }
                            )
                        }
                        if (hookText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                            ) {
                                Text(
                                    text = hookText.trim(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = Color.Black.copy(alpha = 0.68f),
                            modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                        ) {
                            Text(
                                text = "${selectedFilter.label} • $speedLabel • $musicMood",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Filter strip (includes Fireblaze!)
                    Text("Filters & Color Grade", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ReelFilterStyle.entries) { f ->
                            FilterChip(
                                selected = selectedFilter == f,
                                onClick = { selectedFilter = f },
                                label = { Text(f.label) }
                            )
                        }
                    }

                    // Rotate / Flip / Add more media
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Media")
                        }
                        IconButton(onClick = { rotationDeg = (rotationDeg - 90) % 360 }) {
                            Icon(Icons.AutoMirrored.Rounded.RotateLeft, "Rotate left", tint = palette.textPrimary)
                        }
                        IconButton(onClick = { rotationDeg = (rotationDeg + 90) % 360 }) {
                            Icon(Icons.AutoMirrored.Rounded.RotateRight, "Rotate right", tint = palette.textPrimary)
                        }
                        IconButton(onClick = { flipH = !flipH }) {
                            Icon(Icons.Rounded.Flip, "Flip", tint = if (flipH) palette.primary else palette.textPrimary)
                        }
                    }

                    // Speed & Motion
                    Text("Speed & Scene Motion", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("0.5x", "1.0x", "1.5x", "2.0x")) { sp ->
                            FilterChip(selected = speedLabel == sp, onClick = { speedLabel = sp }, label = { Text(sp) })
                        }
                        items(listOf("ZOOM_IN", "ZOOM_OUT", "PAN_RIGHT", "PAN_LEFT")) { mt ->
                            FilterChip(selected = motionStyle == mt, onClick = { motionStyle = mt }, label = { Text(mt.replace("_", " ")) })
                        }
                    }

                    // Music Mood tag
                    Text("Soundtrack Vibe", style = MaterialTheme.typography.labelLarge, color = palette.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Trending Beat", "Fireblaze Drop", "Lo-Fi Focus", "Bollywood Vibe", "Voice Only")) { m ->
                            FilterChip(selected = musicMood == m, onClick = { musicMood = m }, label = { Text(m) })
                        }
                    }

                    // Brightness & Contrast
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Brightness ${(brightness * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                        Text("Scene ${secondsPerScene}s", style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Slider(value = brightness, onValueChange = { brightness = it }, valueRange = -0.4f..0.4f)
                    Slider(value = secondsPerScene, onValueChange = { secondsPerScene = it }, valueRange = 1.5f..5.0f)

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(60) },
                        label = { Text("Reel Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reel_title_input")
                    )
                    OutlinedTextField(
                        value = hookText,
                        onValueChange = { hookText = it.take(80) },
                        label = { Text("On-Screen Hook Text Overlay") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reel_hook_input")
                    )
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        label = { Text("Caption & #hashtags") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("reel_caption_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AssistChip(
                            onClick = {
                                onGenerateAiCaption(title.ifBlank { hookText.ifBlank { "Creative Reel Update" } }) { aiCap ->
                                    caption = aiCap
                                }
                            },
                            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = palette.secondary, modifier = Modifier.size(16.dp)) },
                            label = { Text("AI Caption & Hashtags") },
                            modifier = Modifier.testTag("reel_ai_caption_btn")
                        )
                    }

                    Text("Publish to chat / feed:", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(threads, key = { it.id }) { t ->
                            FilterChip(
                                selected = targetChatId == t.id,
                                onClick = { targetChatId = t.id },
                                label = { Text(t.title.take(16)) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isPublishing) return@Button
                            isPublishing = true
                            scope.launch {
                                val resolvedTitle = title.trim().ifBlank { "My Sangam Reel" }
                                val scenes = if (sceneUris.isNotEmpty()) {
                                    sceneUris.mapIndexed { idx, uri ->
                                        VideoReelScenePayload(
                                            imagePath = uri.toString(),
                                            caption = hookText.trim().ifBlank { "Scene ${idx + 1}" },
                                            motionType = motionStyle
                                        )
                                    }
                                } else {
                                    listOf(
                                        VideoReelScenePayload(
                                            imagePath = selectedVideoUri.toString(),
                                            caption = hookText.trim().ifBlank { resolvedTitle },
                                            motionType = motionStyle
                                        )
                                    )
                                }
                                val totalDur = if (selectedVideoUri != null) 12f else scenes.size * secondsPerScene
                                val payload = VideoReelPayload(
                                    reelId = "reel_${UUID.randomUUID().toString().take(8)}",
                                    title = resolvedTitle,
                                    funnyDirectorNote = "${selectedFilter.label} • $speedLabel • $musicMood",
                                    scenes = scenes,
                                    mp4FilePath = selectedVideoUri?.toString(),
                                    durationSeconds = totalDur,
                                    sceneDurationSeconds = secondsPerScene
                                )
                                onPublishReel(payload, caption.trim().ifBlank { resolvedTitle }, targetChatId)
                                isPublishing = false
                                onDismiss()
                            }
                        },
                        enabled = !isPublishing && hasMedia,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("reel_publish_btn")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Publish Reel Now", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
