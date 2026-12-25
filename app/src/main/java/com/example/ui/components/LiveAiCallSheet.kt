package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ai.DharmAiPersona
import com.example.ai.DharmAiRepository
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalPulsePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private data class LiveAiVoiceTurn(
    val id: String = UUID.randomUUID().toString().take(8),
    val isUser: Boolean,
    val text: String,
    val inferredAction: Pair<String, String>? = null
)

private enum class LiveAiVoiceLocale(val label: String, val tag: String, val ttsLocale: Locale) {
    EN_IN("English", "en-IN", Locale("en", "IN")),
    HI_IN("हिन्दी", "hi-IN", Locale("hi", "IN")),
    GU_IN("ગુજરાતી", "gu-IN", Locale("gu", "IN"))
}

@Composable
fun LiveAiCallModal(
    persona: DharmAiPersona,
    roleSummary: String,
    deepThinkingEnabled: Boolean,
    targetChatTitle: String,
    onToggleDeepThinking: () -> Unit,
    onAskVoiceAi: (
        spokenText: String,
        history: List<Pair<Boolean, String>>,
        onPartial: (String) -> Unit,
        onFinished: (Result<String>) -> Unit
    ) -> Unit,
    onSendToChat: (String) -> Unit,
    onExecuteAction: (actionType: String, payload: String, fullText: String) -> Unit = { _, _, _ -> },
    onShowToast: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalPulsePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val listState = rememberLazyListState()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var selectedLocale by remember { mutableStateOf(LiveAiVoiceLocale.EN_IN) }
    var handsFreeLoop by remember { mutableStateOf(true) }
    var speakerEnabled by remember { mutableStateOf(true) }
    var isListening by remember { mutableStateOf(false) }
    var isThinking by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var partialSpeech by remember { mutableStateOf("") }
    var streamingAiText by remember { mutableStateOf("") }
    var errorBanner by remember { mutableStateOf<String?>(null) }
    var typedFallback by remember { mutableStateOf("") }
    var rmsLevel by remember { mutableFloatStateOf(0f) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var ttsReady by remember { mutableStateOf(false) }
    var turns by remember {
        mutableStateOf(
            listOf(
                LiveAiVoiceTurn(
                    isUser = false,
                    text = "Namaste! Sangam AI Voice Call is live. Just speak naturally in English, Hindi, or Gujarati — no commands needed. How can I help with your work today?"
                )
            )
        )
    }

    val recognitionAvailable = remember { SpeechRecognizer.isRecognitionAvailable(context) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            elapsedSeconds += 1
        }
    }
    LaunchedEffect(turns.size, streamingAiText) {
        if (turns.isNotEmpty()) {
            listState.animateScrollToItem(turns.lastIndex)
        }
    }

    var startListeningAction by remember { mutableStateOf<() -> Unit>({}) }
    val currentHandsFree by rememberUpdatedState(handsFreeLoop)
    val currentSpeakerEnabled by rememberUpdatedState(speakerEnabled)
    val currentLocale by rememberUpdatedState(selectedLocale)

    val ttsEngine = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = currentLocale.ttsLocale
                ttsReady = true
            }
        }
        engine
    }

    LaunchedEffect(ttsReady, selectedLocale) {
        if (ttsReady) {
            runCatching { ttsEngine.language = selectedLocale.ttsLocale }
        }
    }

    val speechRecognizer = remember {
        if (recognitionAvailable) SpeechRecognizer.createSpeechRecognizer(context.applicationContext) else null
    }

    fun speakAiResponse(rawText: String) {
        val spoken = DharmAiRepository.formatTextForSpeech(rawText)
        if (!currentSpeakerEnabled || !ttsReady || spoken.isBlank()) {
            isSpeaking = false
            return
        }
        isSpeaking = true
        runCatching {
            ttsEngine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    mainHandler.post { isSpeaking = true }
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post {
                        isSpeaking = false
                        if (currentHandsFree && hasMicPermission && recognitionAvailable) {
                            scope.launch {
                                delay(350L)
                                if (!isListening && !isThinking && !isSpeaking) {
                                    startListeningAction()
                                }
                            }
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post { isSpeaking = false }
                }
            })
            ttsEngine.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "sangam_live_${System.currentTimeMillis()}")
        }.onFailure {
            isSpeaking = false
        }
    }

    fun submitToVoiceAi(promptText: String) {
        val clean = promptText.trim()
        if (clean.isEmpty() || isThinking) return
        errorBanner = null
        partialSpeech = ""
        streamingAiText = ""
        val detectedIntent = DharmAiRepository.inferVoiceAction(clean)
        val snapshotHistory = turns.map { it.isUser to it.text }
        turns = turns + LiveAiVoiceTurn(isUser = true, text = clean)
        isThinking = true
        onAskVoiceAi(
            clean,
            snapshotHistory,
            { partial -> streamingAiText = partial },
            { res ->
                isThinking = false
                streamingAiText = ""
                res.fold(
                    onSuccess = { reply ->
                        turns = turns + LiveAiVoiceTurn(isUser = false, text = reply, inferredAction = detectedIntent)
                        speakAiResponse(reply)
                    },
                    onFailure = { err ->
                        errorBanner = err.message ?: "Live Voice AI could not reply right now."
                    }
                )
            }
        )
    }

    val startListeningLambda: () -> Unit = start@{
        if (!hasMicPermission) {
            errorBanner = "Microphone permission is needed for live voice calls."
            return@start
        }
        val recognizer = speechRecognizer
        if (recognizer == null || !recognitionAvailable) {
            errorBanner = "Voice recognition service is unavailable on this device — type below or check Google Speech services."
            return@start
        }
        runCatching { ttsEngine.stop() }
        isSpeaking = false
        errorBanner = null
        partialSpeech = ""
        isListening = true

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                rmsLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                isListening = false
                rmsLevel = 0f
            }

            override fun onError(error: Int) {
                isListening = false
                rmsLevel = 0f
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        "Didn't catch that clearly. Tap the Mic Orb or speak closer."
                    SpeechRecognizer.ERROR_AUDIO -> "Microphone busy — pause active call or retry."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network needed for speech recognition."
                    else -> "Voice listener paused (code $error). Tap Mic Orb to resume."
                }
                errorBanner = msg
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                rmsLevel = 0f
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty().trim()
                if (heard.isNotBlank()) {
                    submitToVoiceAi(heard)
                } else {
                    errorBanner = "No words detected. Tap Mic Orb to speak."
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) partialSpeech = partial
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLocale.tag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { recognizer.startListening(intent) }.onFailure { err ->
            isListening = false
            errorBanner = err.localizedMessage ?: "Unable to start voice recognizer."
        }
    }
    startListeningAction = startListeningLambda

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            startListeningAction()
        } else {
            errorBanner = "Mic permission denied — you can still type below or grant Microphone in settings."
        }
    }

    LaunchedEffect(Unit) {
        if (hasMicPermission && recognitionAvailable) {
            delay(250L)
            startListeningAction()
        } else if (!hasMicPermission) {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { speechRecognizer?.cancel() }
            runCatching { speechRecognizer?.destroy() }
            runCatching { ttsEngine.stop() }
            runCatching { ttsEngine.shutdown() }
        }
    }

    val pulse = rememberInfiniteTransition(label = "live_ai_orb")
    val orbBreath by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening || isSpeaking || isThinking) 1.16f else 1.04f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "orb_breath"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = palette.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Live Call Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(if (isListening || isSpeaking) palette.success else palette.primary)
                            )
                            Text(
                                text = "Live Voice Call • Sangam AI",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.textPrimary
                            )
                        }
                        Text(
                            text = "${persona.label} • $roleSummary • ${String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onDismiss,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = palette.danger.copy(alpha = 0.16f),
                            contentColor = palette.danger
                        ),
                        modifier = Modifier.testTag("live_ai_call_end_btn")
                    ) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = "End Live AI Call")
                    }
                }

                // Controls Strip: Language, Hands-free Loop, Deep Think, Voice Mute
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(LiveAiVoiceLocale.entries) { loc ->
                        FilterChip(
                            selected = selectedLocale == loc,
                            onClick = { selectedLocale = loc },
                            label = { Text(loc.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = deepThinkingEnabled,
                            onClick = onToggleDeepThinking,
                            leadingIcon = { Icon(Icons.Rounded.Psychology, null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (deepThinkingEnabled) "Deep Think ON" else "Fast AI", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = handsFreeLoop,
                            onClick = { handsFreeLoop = !handsFreeLoop },
                            leadingIcon = { Icon(Icons.Rounded.AllInclusive, null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (handsFreeLoop) "Auto-Listen" else "Tap Mic", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = speakerEnabled,
                            onClick = {
                                speakerEnabled = !speakerEnabled
                                if (!speakerEnabled) {
                                    runCatching { ttsEngine.stop() }
                                    isSpeaking = false
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    if (speakerEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                    null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(if (speakerEnabled) "Voice On" else "Muted", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Central Animated Voice Orb
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(
                        1.2.dp,
                        when {
                            isListening -> palette.success.copy(alpha = 0.7f)
                            isSpeaking -> palette.primary.copy(alpha = 0.7f)
                            isThinking -> palette.secondary.copy(alpha = 0.7f)
                            else -> palette.hairlineBorder
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(92.dp)
                                .scale(orbBreath + (rmsLevel * 0.14f))
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            when {
                                                isListening -> palette.success.copy(alpha = 0.35f)
                                                isSpeaking -> palette.primary.copy(alpha = 0.35f)
                                                isThinking -> palette.secondary.copy(alpha = 0.32f)
                                                else -> palette.primary.copy(alpha = 0.16f)
                                            },
                                            Color.Transparent
                                        )
                                    )
                                )
                                .clickable {
                                    if (isListening) {
                                        runCatching { speechRecognizer?.stopListening() }
                                        isListening = false
                                    } else if (hasMicPermission) {
                                        startListeningAction()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                                .testTag("live_ai_call_mic_orb")
                        ) {
                            val orbFill = when {
                                isListening -> palette.success
                                isSpeaking -> palette.primary
                                isThinking -> palette.secondary
                                else -> palette.surface
                            }
                            val orbIconTint = when {
                                !isListening && !isSpeaking && !isThinking -> palette.primary
                                orbFill.luminance() > 0.48f -> Color(0xFF0F172A)
                                else -> Color.White
                            }
                            Surface(
                                shape = CircleShape,
                                color = orbFill,
                                border = BorderStroke(2.dp, palette.primary.copy(alpha = 0.6f)),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = when {
                                            isListening -> Icons.Rounded.GraphicEq
                                            isSpeaking -> Icons.Rounded.RecordVoiceOver
                                            isThinking -> Icons.Rounded.AutoAwesome
                                            else -> Icons.Rounded.Mic
                                        },
                                        contentDescription = "Tap to speak with Sangam AI",
                                        tint = orbIconTint,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = when {
                                isListening -> "Listening… speak naturally (no command needed)"
                                isThinking -> "Sangam AI is thinking…"
                                isSpeaking -> "Sangam AI is speaking… tap Orb to interrupt"
                                !hasMicPermission -> "Tap Mic Orb to enable voice"
                                else -> "Tap Mic Orb to talk live"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = palette.textPrimary
                        )

                        AnimatedVisibility(visible = partialSpeech.isNotBlank()) {
                            Text(
                                text = "“$partialSpeech”",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondary,
                                maxLines = 2
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = errorBanner != null) {
                    errorBanner?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.danger.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.ErrorOutline, null, tint = palette.danger, modifier = Modifier.size(18.dp))
                                Text(err, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, modifier = Modifier.weight(1f))
                                IconButton(onClick = { errorBanner = null }) {
                                    Icon(Icons.Rounded.Close, "Dismiss", tint = palette.danger, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Live Conversation History
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(turns, key = { it.id }) { turn ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (turn.isUser) palette.primary.copy(alpha = 0.14f) else palette.surfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (turn.isUser) palette.primary.copy(alpha = 0.35f) else palette.hairlineBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (turn.isUser) "You (Voice)" else "Sangam AI",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (turn.isUser) palette.primary else palette.secondary
                                )
                                Text(
                                    text = turn.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary
                                )
                                if (!turn.isUser) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        turn.inferredAction?.let { (actType, actPayload) ->
                                            item {
                                                val actLabel = when (actType) {
                                                    "CREATE_TASK" -> "Create Task"
                                                    "OPEN_MAPS" -> "Open Maps"
                                                    "GENERATE_PHOTO" -> "Create AI Photo"
                                                    "CREATE_DEAL" -> "New Deal"
                                                    else -> "Run Action"
                                                }
                                                FilledTonalButton(
                                                    onClick = { onExecuteAction(actType, actPayload, turn.text) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Bolt, null, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(actLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                        item {
                                            TextButton(onClick = { speakAiResponse(turn.text) }) {
                                                Icon(Icons.Rounded.VolumeUp, null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Speak", fontSize = 11.sp)
                                            }
                                        }
                                        item {
                                            TextButton(onClick = {
                                                clipboard.setText(AnnotatedString(turn.text))
                                                onShowToast("Copied", "Voice answer copied")
                                            }) {
                                                Text("Copy", fontSize = 11.sp)
                                            }
                                        }
                                        item {
                                            TextButton(onClick = {
                                                onSendToChat(turn.text)
                                                onShowToast("Sent", "Shared to $targetChatTitle")
                                            }) {
                                                Text("Send to Chat", fontSize = 11.sp)
                                            }
                                        }
                                        if (turn.inferredAction?.first != "CREATE_TASK") {
                                            item {
                                                TextButton(onClick = {
                                                    onExecuteAction("CREATE_TASK", turn.text.lineSequence().firstOrNull().orEmpty().take(72), turn.text)
                                                }) {
                                                    Text("Save Task", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (streamingAiText.isNotBlank()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surfaceElevated,
                                border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Sangam AI (live…)", style = MaterialTheme.typography.labelSmall, color = palette.secondary)
                                    Spacer(Modifier.height(4.dp))
                                    Text(streamingAiText, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }

                // Plain-Language Quick Work Chips (Zero commands)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(
                        listOf(
                            "Calculate ₹15,000 + 18% GST and draft customer message",
                            "Write a polite Hindi payment follow-up",
                            "Give me a 1-day lesson plan & quiz",
                            "Make a 15-sec festival reel script",
                            "Plan today's top 3 priorities"
                        )
                    ) { q ->
                        AssistChip(
                            onClick = { submitToVoiceAi(q) },
                            label = { Text(q, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                        )
                    }
                }

                // Quiet-Mode Type Input + Send
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = typedFallback,
                        onValueChange = { typedFallback = it },
                        placeholder = { Text("Or ask naturally in any language…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("live_ai_call_text_input")
                    )
                    Button(
                        enabled = typedFallback.isNotBlank() && !isThinking,
                        onClick = {
                            val txt = typedFallback
                            typedFallback = ""
                            submitToVoiceAi(txt)
                        },
                        modifier = Modifier.heightIn(min = 50.dp).testTag("live_ai_call_send_btn")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = "Ask Sangam AI")
                    }
                }
            }
        }
    }
}
