package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.calls.WebRtcCallEngine
import com.example.model.ActiveCallState
import com.example.model.NetworkQuality
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import com.example.utils.LocalAppStrings
import com.example.utils.PhoneAndValidationUtils
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer

@Composable
fun ActiveCallOverlay(
    call: ActiveCallState,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleCamera: () -> Unit,
    onToggleScreenShare: () -> Unit,
    onEndCall: () -> Unit,
    onAcceptIncoming: () -> Unit = {},
    onDeclineIncoming: (String?) -> Unit = {},
    onCycleAudioRoute: () -> Unit = onToggleSpeaker,
    onFlipCamera: () -> Unit = {},
    onToggleHold: () -> Unit = {},
    onRequestVideoUpgrade: () -> Unit = {},
    onRespondVideoUpgrade: (Boolean) -> Unit = {},
    onDowngradeVideo: () -> Unit = {},
    onToggleKeypad: () -> Unit = {},
    onPressDtmf: (String) -> Unit = {},
    onAttemptIceRestart: () -> Unit = {},
    onCycleQuality: () -> Unit = {},
    onInspectPeerPhoto: (LightboxPhotoItem) -> Unit = {},
    onDialCarrierPhone: ((String) -> Unit)? = null,
    onAskAiDuringCall: (
        prompt: String,
        onPartial: (String) -> Unit,
        onFinished: (Result<String>) -> Unit
    ) -> Unit = { _, _, cb -> cb(Result.failure(IllegalStateException("AI Co-Pilot unavailable"))) },
    onSendAiReplyToChat: (String) -> Unit = {}
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val mediaState by WebRtcCallEngine.mediaState.collectAsState()
    var showInCallAi by remember { mutableStateOf(false) }
    var inCallAiPrompt by remember { mutableStateOf("") }
    var inCallAiAnswer by remember { mutableStateOf<String?>(null) }
    var inCallAiBusy by remember { mutableStateOf(false) }
    var inCallAiListening by remember { mutableStateOf(false) }
    var inCallAiError by remember { mutableStateOf<String?>(null) }
    var inCallTtsReady by remember { mutableStateOf(false) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasMicPermission = results[Manifest.permission.RECORD_AUDIO] == true || hasMicPermission
        hasCameraPermission = results[Manifest.permission.CAMERA] == true || hasCameraPermission
        if (hasMicPermission || hasCameraPermission) {
            WebRtcCallEngine.refreshLocalMediaAfterPermission(
                context = context,
                callId = call.callId,
                isVideo = call.isVideo && call.isCameraOn,
                speakerOn = call.isSpeakerOn
            )
        }
    }

    // Prompt runtime permissions automatically when a live call opens without them
    LaunchedEffect(call.callId, call.isVideo) {
        val needed = buildList {
            if (!hasMicPermission) add(Manifest.permission.RECORD_AUDIO)
            if (call.isVideo && !hasCameraPermission) add(Manifest.permission.CAMERA)
        }
        if (needed.isNotEmpty()) {
            mediaPermissionLauncher.launch(needed.toTypedArray())
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(1050), RepeatMode.Reverse),
        label = "pulse_scale"
    )

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 75) }.getOrNull()
    }
    val callTts = remember {
        var eng: TextToSpeech? = null
        eng = TextToSpeech(context.applicationContext) { st ->
            if (st == TextToSpeech.SUCCESS) {
                eng?.language = java.util.Locale.getDefault()
                inCallTtsReady = true
            }
        }
        eng
    }
    val callRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
        } else null
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching { toneGenerator?.release() }
            runCatching { callRecognizer?.cancel(); callRecognizer?.destroy() }
            runCatching { callTts.stop(); callTts.shutdown() }
        }
    }

    fun submitInCallAi(query: String) {
        val clean = query.trim()
        if (clean.isEmpty() || inCallAiBusy) return
        inCallAiError = null
        inCallAiBusy = true
        onAskAiDuringCall(
            "During a live call with ${call.peerName}, respond concisely for immediate call help: $clean",
            { partial -> inCallAiAnswer = partial },
            { res ->
                inCallAiBusy = false
                res.fold(
                    onSuccess = { inCallAiAnswer = it },
                    onFailure = { inCallAiError = it.message ?: "AI Co-Pilot error" }
                )
            }
        )
    }

    fun listenForInCallAi() {
        if (!hasMicPermission) {
            mediaPermissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
            return
        }
        val rec = callRecognizer
        if (rec == null) {
            inCallAiError = "Speech recognizer unavailable — type your question below."
            return
        }
        inCallAiError = null
        inCallAiListening = true
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { inCallAiListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { inCallAiListening = false }
            override fun onError(error: Int) {
                inCallAiListening = false
                inCallAiError = "Voice capture paused (code $error). Try again or type."
            }
            override fun onResults(results: Bundle?) {
                inCallAiListening = false
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                if (heard.isNotEmpty()) {
                    inCallAiPrompt = heard
                    submitInCallAi(heard)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val p = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (p.isNotBlank()) inCallAiPrompt = p
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching { rec.startListening(intent) }.onFailure {
            inCallAiListening = false
            inCallAiError = it.localizedMessage ?: "Mic busy during call"
        }
    }

    val statusText = when {
        call.isIncomingWaiting -> strings.callRinging
        call.isReconnecting -> strings.callReconnecting
        call.isOnHold -> strings.callOnHold
        call.isRinging -> strings.callRinging
        else -> String.format("%02d:%02d", call.elapsedSeconds / 60, call.elapsedSeconds % 60)
    }

    val qualityColor = when (call.networkQuality) {
        NetworkQuality.EXCELLENT -> palette.success
        NetworkQuality.GOOD -> palette.primary
        NetworkQuality.FAIR -> palette.warning
        NetworkQuality.POOR -> palette.danger
    }

    val showLiveLocalVideo = call.isVideo && call.isCameraOn && hasCameraPermission && mediaState.eglReady && mediaState.localVideoActive
    val showLiveRemoteVideo = call.isVideo && mediaState.eglReady && mediaState.remoteVideoActive

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        palette.background.copy(alpha = 0.99f),
                        palette.surfaceElevated.copy(alpha = 0.98f),
                        palette.background.copy(alpha = 0.99f)
                    )
                )
            )
    ) {
        // Real full-screen video background (remote peer stream when connected, else live local camera!)
        if (showLiveRemoteVideo || showLiveLocalVideo) {
            val eglCtx = remember(mediaState.eglReady) { WebRtcCallEngine.getEglBaseContext() }
            if (eglCtx != null) {
                if (showLiveRemoteVideo) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).apply {
                                init(eglCtx, null)
                                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                                setEnableHardwareScaler(true)
                                WebRtcCallEngine.attachRemoteRenderer(this)
                            }
                        },
                        onRelease = { renderer ->
                            WebRtcCallEngine.attachRemoteRenderer(null)
                            runCatching { renderer.release() }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).apply {
                                init(eglCtx, null)
                                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                                setEnableHardwareScaler(true)
                                setMirror(call.cameraFacingFront)
                                WebRtcCallEngine.attachLocalRenderer(this)
                            }
                        },
                        update = { renderer ->
                            renderer.setMirror(call.cameraFacingFront)
                        },
                        onRelease = { renderer ->
                            WebRtcCallEngine.attachLocalRenderer(null)
                            runCatching { renderer.release() }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Subtle dark readability scrim over live camera
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.58f),
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                // If remote video is live AND local video is on, show corner PiP preview!
                if (showLiveRemoteVideo && showLiveLocalVideo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .systemBarsPadding()
                            .padding(top = 64.dp, end = 16.dp)
                            .size(width = 104.dp, height = 148.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, palette.primary, RoundedCornerShape(16.dp))
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                SurfaceViewRenderer(ctx).apply {
                                    init(eglCtx, null)
                                    setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                                    setEnableHardwareScaler(true)
                                    setZOrderMediaOverlay(true)
                                    setMirror(call.cameraFacingFront)
                                    WebRtcCallEngine.attachLocalRenderer(this)
                                }
                            },
                            update = { it.setMirror(call.cameraFacingFront) },
                            onRelease = { renderer ->
                                WebRtcCallEngine.attachLocalRenderer(null)
                                runCatching { renderer.release() }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // Foreground HUD overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(20.dp)
        ) {
            // Top security badge + Network quality indicator
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = palette.surfaceElevated.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${call.channel.label} • E2E",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = palette.surfaceElevated.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, qualityColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(100.dp))
                            .clickable(onClick = onCycleQuality)
                            .testTag("call_network_quality_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.SignalCellularAlt, null, tint = qualityColor, modifier = Modifier.size(14.dp))
                            Text(
                                text = call.networkQuality.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = qualityColor
                            )
                        }
                    }
                }

                // Live Real-Engine Hardware Status Pill
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    border = BorderStroke(
                        1.dp,
                        if (mediaState.localAudioActive || mediaState.localVideoActive) palette.success.copy(alpha = 0.7f)
                        else palette.warning.copy(alpha = 0.7f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (mediaState.localAudioActive || mediaState.localVideoActive) palette.success
                                    else palette.warning
                                )
                        )
                        Text(
                            text = mediaState.statusDetail,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!hasMicPermission || (call.isVideo && !hasCameraPermission)) {
                    FilledTonalButton(
                        onClick = {
                            val req = buildList {
                                if (!hasMicPermission) add(Manifest.permission.RECORD_AUDIO)
                                if (call.isVideo && !hasCameraPermission) add(Manifest.permission.CAMERA)
                            }
                            if (req.isNotEmpty()) mediaPermissionLauncher.launch(req.toTypedArray())
                        },
                        modifier = Modifier.testTag("call_grant_media_permissions_btn")
                    ) {
                        Icon(Icons.Rounded.Mic, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enable Real Mic & Camera")
                    }
                }

                if (call.isOnHold) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.warning.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, palette.warning)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.PauseCircle, null, tint = palette.warning, modifier = Modifier.size(16.dp))
                            Text(
                                text = "${strings.callOnHold} — Audio & video paused",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.warning
                            )
                        }
                    }
                }

                if (call.isMuted) {
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = palette.danger.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, palette.danger)
                    ) {
                        Text(
                            text = strings.callMuted,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.danger,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Center Peer Card (compact when live video fills background!)
            Column(
                modifier = Modifier
                    .align(if (showLiveLocalVideo || showLiveRemoteVideo) Alignment.TopCenter else Alignment.Center)
                    .padding(top = if (showLiveLocalVideo || showLiveRemoteVideo) 108.dp else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!showLiveLocalVideo && !showLiveRemoteVideo) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .scale(if (call.isRinging) pulseScale else 1.04f)
                                .clip(CircleShape)
                                .background(palette.primary.copy(alpha = 0.14f))
                        )
                        PhotoAvatar(
                            photoUrl = call.peerPhotoUrl,
                            name = call.peerName,
                            accentColor = palette.primary,
                            size = 98.dp,
                            isOnline = !call.isOnHold,
                            onClick = {
                                onInspectPeerPhoto(
                                    LightboxPhotoItem(
                                        title = call.peerName,
                                        photoUrl = call.peerPhotoUrl,
                                        fallbackName = call.peerName,
                                        timestampIst = PhoneAndValidationUtils.istTimestampNow()
                                    )
                                )
                            }
                        )
                    }
                }

                Text(
                    text = call.peerName,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (showLiveLocalVideo || showLiveRemoteVideo) Color.White else palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (call.peerPhoneOrHandle.isNotBlank()) {
                    Text(
                        text = call.peerPhoneOrHandle,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = if (showLiveLocalVideo || showLiveRemoteVideo) Color.White.copy(alpha = 0.85f) else palette.textSecondary
                    )
                }
                Text(
                    text = call.peerSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (showLiveLocalVideo || showLiveRemoteVideo) Color.White.copy(alpha = 0.8f) else palette.textMuted,
                    maxLines = 2
                )

                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = if (call.isOnHold) palette.warning.copy(alpha = 0.22f) else palette.primary.copy(alpha = 0.22f)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (call.isOnHold) palette.warning else palette.primary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                    )
                }

                if (!call.isVideo) {
                    Text(
                        text = "Audio Output: ${mediaState.activeAudioRoute}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                }

                // Direct SIM / Carrier Phone Dial action when number available (Real device help!)
                if (onDialCarrierPhone != null && call.peerPhoneOrHandle.any(Char::isDigit) && !call.isIncomingWaiting) {
                    OutlinedButton(
                        onClick = { onDialCarrierPhone(call.peerPhoneOrHandle) },
                        shape = RoundedCornerShape(100.dp),
                        border = BorderStroke(1.dp, Color(0xFF25D366)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Black.copy(alpha = 0.45f),
                            contentColor = Color(0xFF25D366)
                        ),
                        modifier = Modifier.testTag("call_carrier_phone_btn")
                    ) {
                        Icon(Icons.Rounded.PhoneForwarded, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Dial via Device SIM (${call.peerPhoneOrHandle})", fontSize = 12.sp, maxLines = 1)
                    }
                }

                if (call.networkQuality == NetworkQuality.FAIR || call.networkQuality == NetworkQuality.POOR || call.iceRestartCount > 0) {
                    OutlinedButton(
                        onClick = onAttemptIceRestart,
                        enabled = !call.isReconnecting && call.iceRestartCount < 3,
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.testTag("call_ice_restart_button")
                    ) {
                        Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ICE Restart (${call.iceRestartCount}/3)", fontSize = 12.sp)
                    }
                }

                // DTMF Dialpad Overlay
                AnimatedVisibility(visible = call.showKeypad) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surfaceElevated.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, palette.hairlineBorder),
                        modifier = Modifier.widthIn(max = 320.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = call.dtmfBuffer.ifBlank { "DTMF Keypad" },
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = palette.primary
                            )
                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("*", "0", "#")
                            )
                            rows.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    row.forEach { digit ->
                                        val toneType = when (digit) {
                                            "1" -> ToneGenerator.TONE_DTMF_1
                                            "2" -> ToneGenerator.TONE_DTMF_2
                                            "3" -> ToneGenerator.TONE_DTMF_3
                                            "4" -> ToneGenerator.TONE_DTMF_4
                                            "5" -> ToneGenerator.TONE_DTMF_5
                                            "6" -> ToneGenerator.TONE_DTMF_6
                                            "7" -> ToneGenerator.TONE_DTMF_7
                                            "8" -> ToneGenerator.TONE_DTMF_8
                                            "9" -> ToneGenerator.TONE_DTMF_9
                                            "0" -> ToneGenerator.TONE_DTMF_0
                                            "*" -> ToneGenerator.TONE_DTMF_S
                                            else -> ToneGenerator.TONE_DTMF_P
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.surfaceHighest,
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    runCatching { toneGenerator?.startTone(toneType, 140) }
                                                    onPressDtmf(digit)
                                                }
                                                .testTag("dtmf_key_$digit")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = digit,
                                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Live In-Call AI Co-Pilot Card
                AnimatedVisibility(visible = showInCallAi && !call.isIncomingWaiting) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surfaceElevated.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.65f)),
                        modifier = Modifier.widthIn(max = 380.dp).fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Live Call AI Co-Pilot",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.secondary
                                )
                                IconButton(onClick = { showInCallAi = false }) {
                                    Icon(Icons.Rounded.Close, "Close AI Co-Pilot", tint = palette.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = "Private assist — listens only when you tap Voice Ask.",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("Draft follow-up", "18% GST help", "Hindi translate").forEach { quick ->
                                    AssistChip(
                                        onClick = { submitInCallAi(quick) },
                                        label = { Text(quick, fontSize = 11.sp, maxLines = 1) }
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = inCallAiPrompt,
                                    onValueChange = { inCallAiPrompt = it },
                                    placeholder = { Text("Ask AI anything during call…", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { listenForInCallAi() },
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (inCallAiListening) palette.success.copy(alpha = 0.25f) else palette.primary.copy(alpha = 0.16f))
                                ) {
                                    Icon(
                                        imageVector = if (inCallAiListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                        contentDescription = "Voice ask AI during call",
                                        tint = if (inCallAiListening) palette.success else palette.primary
                                    )
                                }
                                Button(
                                    enabled = inCallAiPrompt.isNotBlank() && !inCallAiBusy,
                                    onClick = { submitInCallAi(inCallAiPrompt) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(if (inCallAiBusy) "…" else "Ask", fontSize = 12.sp)
                                }
                            }
                            inCallAiError?.let { err ->
                                Text(err, style = MaterialTheme.typography.labelSmall, color = palette.danger)
                            }
                            inCallAiAnswer?.let { ans ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = palette.surface,
                                    border = BorderStroke(1.dp, palette.hairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(ans, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            TextButton(
                                                enabled = inCallTtsReady,
                                                onClick = {
                                                    val clean = com.example.ai.DharmAiRepository.formatTextForSpeech(ans)
                                                    callTts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "call_ai_${System.currentTimeMillis()}")
                                                }
                                            ) {
                                                Icon(Icons.Rounded.VolumeUp, null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Speak", fontSize = 11.sp)
                                            }
                                            TextButton(onClick = { onSendAiReplyToChat(ans) }) {
                                                Text("Send to Chat", fontSize = 11.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Controls Dock
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = palette.surfaceElevated.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, palette.hairlineBorder)
            ) {
                if (call.isIncomingWaiting) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("I'll call you back", "In a meeting").forEach { quick ->
                                OutlinedButton(
                                    onClick = { onDeclineIncoming(quick) },
                                    shape = RoundedCornerShape(100.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(quick, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Button(
                                onClick = { onDeclineIncoming(null) },
                                colors = ButtonDefaults.buttonColors(containerColor = palette.danger, contentColor = Color.White),
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier.heightIn(min = 50.dp).testTag("decline_incoming_call")
                            ) {
                                Icon(Icons.Rounded.CallEnd, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.callDecline, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onAcceptIncoming,
                                colors = ButtonDefaults.buttonColors(containerColor = palette.success, contentColor = Color.Black),
                                shape = RoundedCornerShape(100.dp),
                                modifier = Modifier.heightIn(min = 50.dp).testTag("accept_incoming_call")
                            ) {
                                Icon(Icons.Rounded.Call, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.callAccept, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CallControlBtn(
                                icon = if (call.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                label = if (call.isMuted) strings.callMuted else strings.callMute,
                                active = call.isMuted,
                                activeColor = palette.danger,
                                onClick = onToggleMute
                            )
                            CallControlBtn(
                                icon = when (call.audioOutputRoute) {
                                    "Bluetooth Headset" -> Icons.Rounded.BluetoothAudio
                                    "Speakerphone" -> Icons.Rounded.VolumeUp
                                    else -> Icons.Rounded.Hearing
                                },
                                label = strings.callSpeaker,
                                active = call.isSpeakerOn || call.audioOutputRoute == "Bluetooth Headset",
                                onClick = onCycleAudioRoute
                            )
                            CallControlBtn(
                                icon = if (call.isVideo && call.isCameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                                label = strings.callCamera,
                                active = call.isVideo && call.isCameraOn,
                                onClick = {
                                    if (!call.isVideo) onRequestVideoUpgrade() else onToggleCamera()
                                }
                            )
                            if (call.isVideo) {
                                CallControlBtn(
                                    icon = Icons.Rounded.Cameraswitch,
                                    label = strings.callFlip,
                                    active = !call.cameraFacingFront,
                                    onClick = onFlipCamera
                                )
                            } else {
                                CallControlBtn(
                                    icon = Icons.Rounded.Dialpad,
                                    label = strings.callKeypad,
                                    active = call.showKeypad,
                                    onClick = onToggleKeypad
                                )
                            }
                            IconButton(
                                onClick = onEndCall,
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(palette.danger)
                                    .testTag("end_call_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CallEnd,
                                    contentDescription = strings.callEnd,
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CallControlBtn(
                                icon = if (call.isOnHold) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                label = if (call.isOnHold) strings.callResume else strings.callHold,
                                active = call.isOnHold,
                                activeColor = palette.warning,
                                onClick = onToggleHold
                            )
                            CallControlBtn(
                                icon = Icons.Rounded.ScreenShare,
                                label = "Share",
                                active = call.isScreenSharing,
                                onClick = onToggleScreenShare
                            )
                            if (onDialCarrierPhone != null && call.peerPhoneOrHandle.any(Char::isDigit)) {
                                CallControlBtn(
                                    icon = Icons.Rounded.PhoneForwarded,
                                    label = "SIM Call",
                                    active = false,
                                    activeColor = Color(0xFF25D366),
                                    onClick = { onDialCarrierPhone(call.peerPhoneOrHandle) }
                                )
                            }
                            CallControlBtn(
                                icon = Icons.Rounded.AutoAwesome,
                                label = "AI Call",
                                active = showInCallAi,
                                activeColor = palette.secondary,
                                onClick = { showInCallAi = !showInCallAi }
                            )
                            if (call.isVideo) {
                                CallControlBtn(
                                    icon = Icons.Rounded.PhoneInTalk,
                                    label = strings.callDowngradeAudio,
                                    active = false,
                                    onClick = onDowngradeVideo
                                )
                                CallControlBtn(
                                    icon = Icons.Rounded.Dialpad,
                                    label = strings.callKeypad,
                                    active = call.showKeypad,
                                    onClick = onToggleKeypad
                                )
                            } else {
                                CallControlBtn(
                                    icon = Icons.Rounded.VideoCall,
                                    label = strings.callUpgradeVideo,
                                    active = false,
                                    onClick = onRequestVideoUpgrade
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (call.pendingVideoUpgradeRequest) {
        Dialog(onDismissRequest = { onRespondVideoUpgrade(false) }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PhotoAvatar(
                        photoUrl = call.peerPhotoUrl,
                        name = call.peerName,
                        accentColor = palette.primary,
                        size = 64.dp
                    )
                    Text(
                        text = "Switch to Video Call?",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Live camera will start immediately after confirming video upgrade with ${call.peerName}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onRespondVideoUpgrade(false) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.callDecline)
                        }
                        Button(
                            onClick = { onRespondVideoUpgrade(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                            modifier = Modifier.weight(1f).testTag("confirm_video_upgrade_button")
                        ) {
                            Text("Accept Video", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlBtn(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color? = null,
    onClick: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val tint = activeColor ?: palette.primary
    val scale by animateFloatAsState(
        targetValue = if (active) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.55f),
        label = "call_btn_scale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.scale(scale)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .clip(CircleShape)
                .background(if (active) tint.copy(alpha = 0.22f) else palette.surface)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) tint else palette.textPrimary
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) tint else palette.textMuted,
            maxLines = 1
        )
    }
}
