package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.cloud.CloudSocialHubModal
import com.example.cloud.CloudSocialRepository
import com.example.cloud.CloudSocialViewModel
import com.example.cloud.DharmCloudAuthCard
import com.example.cloud.attemptSilentGoogleSignIn
import com.example.ui.screens.PulseDevWorkspaceScreen
import com.example.ui.theme.PulseDevTheme
import com.example.ui.theme.breathingPulse
import com.example.ui.theme.springPressScale
import com.example.utils.configureAppCheck
import com.example.viewmodel.WorkspaceViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            val workspaceViewModel: WorkspaceViewModel = viewModel()
            val state by workspaceViewModel.uiState.collectAsStateWithLifecycle()

            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            var showCloudAuthDialog by remember { mutableStateOf(false) }
            var showCloudHub by remember { mutableStateOf(false) }

            DisposableEffect(Unit) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                    if (auth.currentUser == null) {
                        showCloudHub = false
                    }
                }
                Firebase.auth.addAuthStateListener(listener)
                onDispose { Firebase.auth.removeAuthStateListener(listener) }
            }

            val activeViewedThreadId = state.mobileOpenChatId ?: state.selectedChatId
            val activeViewedThread = remember(state.threads, activeViewedThreadId) {
                state.threads.firstOrNull { it.id == activeViewedThreadId }
            }
            val requireSecureWindow = state.isAppLockedScreenVisible ||
                state.settings.screenshotBlockingGlobal ||
                activeViewedThread?.isSecretChat == true ||
                activeViewedThread?.isLocked == true

            DisposableEffect(requireSecureWindow) {
                if (requireSecureWindow) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                onDispose { }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> workspaceViewModel.onAppBackgrounded()
                        Lifecycle.Event.ON_START -> workspaceViewModel.onAppResumed()
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(Unit) {
                attemptSilentGoogleSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignedIn = { currentUser = Firebase.auth.currentUser },
                    onUnauthenticated = { /* Stay in offline workspace until user taps Cloud Sync */ }
                )
            }

            PulseDevTheme(themeMode = state.settings.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PulseDevWorkspaceScreen(
                        viewModel = workspaceViewModel,
                        state = state
                    )

                    // Sleek Cloud Sync Status Pill (bottom-start above floating pill dock)
                    val cloudFabInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    val cloudPalette = com.example.ui.theme.LocalPulsePalette.current
                    Surface(
                        onClick = {
                            if (currentUser != null) {
                                showCloudHub = true
                            } else {
                                showCloudAuthDialog = true
                            }
                        },
                        interactionSource = cloudFabInteraction,
                        shape = RoundedCornerShape(100.dp),
                        color = if (currentUser != null) cloudPalette.primary else cloudPalette.surfaceElevated,
                        contentColor = if (currentUser != null) cloudPalette.onPrimary else cloudPalette.textPrimary,
                        shadowElevation = 10.dp,
                        border = BorderStroke(
                            1.dp,
                            if (currentUser != null) cloudPalette.primary.copy(alpha = 0.8f) else cloudPalette.primary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .safeDrawingPadding()
                            .padding(bottom = 96.dp, start = 14.dp)
                            .springPressScale(cloudFabInteraction, 0.92f)
                            .breathingPulse(enabled = currentUser != null, minScale = 0.98f, maxScale = 1.03f, durationMs = 2400)
                            .testTag("cloud_sync_fab")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (currentUser != null) Color(0xFF4ADE80)
                                        else cloudPalette.primary
                                    )
                            )
                            Icon(
                                imageVector = if (currentUser != null) Icons.Rounded.CloudDone else Icons.Rounded.CloudSync,
                                contentDescription = if (currentUser != null) "Open Sangam Cloud Live" else "Sign in to Sangam Cloud",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (showCloudAuthDialog && currentUser == null) {
                        androidx.compose.ui.window.Dialog(onDismissRequest = { showCloudAuthDialog = false }) {
                            DharmCloudAuthCard(
                                onSignedIn = {
                                    currentUser = Firebase.auth.currentUser
                                    showCloudAuthDialog = false
                                    showCloudHub = true
                                },
                                onContinueOffline = { showCloudAuthDialog = false }
                            )
                        }
                    }

                    // Strict auth-gated Firestore ViewModel instantiation keyed by UID (active even when hub is closed for live incoming calls)
                    currentUser?.uid?.takeIf { it.isNotBlank() }?.let { uid ->
                        key(uid) {
                            val cloudViewModel: CloudSocialViewModel = viewModel(
                                key = uid,
                                factory = viewModelFactory {
                                    initializer {
                                        CloudSocialViewModel(CloudSocialRepository(context.applicationContext))
                                    }
                                }
                            )
                            val incomingCalls by cloudViewModel.incomingCallSessions.collectAsStateWithLifecycle()

                            DisposableEffect(lifecycleOwner, uid) {
                                val presenceObserver = LifecycleEventObserver { _, event ->
                                    when (event) {
                                        Lifecycle.Event.ON_START -> cloudViewModel.setPresence(true)
                                        Lifecycle.Event.ON_STOP -> cloudViewModel.setPresence(false)
                                        else -> Unit
                                    }
                                }
                                lifecycleOwner.lifecycle.addObserver(presenceObserver)
                                cloudViewModel.setPresence(true)
                                onDispose {
                                    lifecycleOwner.lifecycle.removeObserver(presenceObserver)
                                }
                            }

                            LaunchedEffect(incomingCalls) {
                                val incoming = incomingCalls.firstOrNull() ?: return@LaunchedEffect
                                val incomingId = incoming.callId.ifBlank { incoming.id }
                                if (state.activeCall == null && incomingId.isNotBlank()) {
                                    workspaceViewModel.presentIncomingCloudCall(
                                        callId = incomingId,
                                        peerName = incoming.callerName.ifBlank { "Sangam Peer" },
                                        peerHandle = incoming.callerHandle?.let { "@$it" }.orEmpty(),
                                        convId = incoming.convId,
                                        isVideo = incoming.videoCall,
                                        callbacks = WorkspaceViewModel.CloudCallCallbacks(
                                            onAccept = { acceptedCallId ->
                                                cloudViewModel.acceptIncomingCall(
                                                    context = context,
                                                    session = incoming,
                                                    onConnected = { cid -> workspaceViewModel.markCloudCallConnected(cid) },
                                                    onRemoteTerminated = { cid, reason -> workspaceViewModel.terminateCloudCallRemotely(cid, reason) }
                                                )
                                            },
                                            onDecline = { declinedCallId ->
                                                cloudViewModel.declineIncomingCall(declinedCallId)
                                            },
                                            onEnd = { endedCallId ->
                                                cloudViewModel.endCloudCall(endedCallId)
                                            },
                                            onIceRestart = { restartCallId ->
                                                cloudViewModel.restartCloudCallIce(restartCallId)
                                            }
                                        )
                                    )
                                }
                            }

                            if (showCloudHub) {
                                CloudSocialHubModal(
                                    currentUserId = uid,
                                    viewModel = cloudViewModel,
                                    onDismiss = { showCloudHub = false },
                                    onSignedOut = {
                                        cloudViewModel.setPresence(false)
                                        currentUser = null
                                        showCloudHub = false
                                    },
                                    onStartCloudCall = { peerUid, peerName, convId, isVideo ->
                                        showCloudHub = false
                                        cloudViewModel.startOutgoingCall(
                                            context = context,
                                            peerUid = peerUid,
                                            peerName = peerName,
                                            convId = convId,
                                            videoCall = isVideo,
                                            onCallStarted = { cid, resolvedPeer, resolvedConv, vid ->
                                                workspaceViewModel.presentOutgoingCloudCall(
                                                    callId = cid,
                                                    peerName = resolvedPeer,
                                                    convId = resolvedConv,
                                                    isVideo = vid,
                                                    callbacks = WorkspaceViewModel.CloudCallCallbacks(
                                                        onEnd = { endedCallId -> cloudViewModel.endCloudCall(endedCallId) },
                                                        onIceRestart = { restartCallId -> cloudViewModel.restartCloudCallIce(restartCallId) }
                                                    )
                                                )
                                            },
                                            onCallConnected = { cid ->
                                                workspaceViewModel.markCloudCallConnected(cid)
                                            },
                                            onRemoteTerminated = { cid, reason ->
                                                workspaceViewModel.terminateCloudCallRemotely(cid, reason)
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
