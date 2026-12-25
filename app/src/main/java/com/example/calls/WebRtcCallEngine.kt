package com.example.calls

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Capturer
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import kotlin.coroutines.resume

data class WebRtcSessionSnapshot(
    val sdpOfferRef: String,
    val sdpPreviewLine: String,
    val iceUfrag: String,
    val engineReady: Boolean,
    val hasLocalAudio: Boolean = false,
    val hasLocalVideo: Boolean = false,
    val fullSdp: String = ""
)

data class LiveCallMediaState(
    val isActive: Boolean = false,
    val hasMicPermission: Boolean = false,
    val hasCameraPermission: Boolean = false,
    val localAudioActive: Boolean = false,
    val localVideoActive: Boolean = false,
    val remoteVideoActive: Boolean = false,
    val remoteAudioActive: Boolean = false,
    val iceState: String = "NEW",
    val activeAudioRoute: String = "Phone / Earpiece",
    val statusDetail: String = "Ready",
    val eglReady: Boolean = false
)

/**
 * Real, persistent native WebRTC VoIP engine backed by stream-webrtc-android.
 * - Keeps PeerConnection, AudioTrack, Camera2Capturer VideoTrack & EglBase alive for the call duration.
 * - Manages Android AudioManager routing (MODE_IN_COMMUNICATION, speakerphone, mute).
 * - Exposes EglBase & local/remote VideoTracks for live SurfaceViewRenderer rendering.
 * - Supports full SDP Offer/Answer + ICE candidate signaling for Android <-> Android and Android <-> Web.
 */
object WebRtcCallEngine {
    private const val TAG = "WebRtcCallEngine"
    private const val LOCAL_AUDIO_TRACK_ID = "dharm_local_audio_0"
    private const val LOCAL_VIDEO_TRACK_ID = "dharm_local_video_0"
    private const val LOCAL_STREAM_ID = "dharm_local_stream"

    private val iceServers = listOf(
        PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
        PeerConnection.IceServer.builder("stun:stun.services.mozilla.com").createIceServer()
    )

    @Volatile
    private var initialized = false

    private var eglBase: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var dataChannel: DataChannel? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var remoteVideoTrack: VideoTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var audioManager: AudioManager? = null
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeakerState: Boolean = false
    private var usingFrontCamera: Boolean = true
    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null

    private var onLocalIceCandidate: ((IceCandidate) -> Unit)? = null

    private val _mediaState = MutableStateFlow(LiveCallMediaState())
    val mediaState: StateFlow<LiveCallMediaState> = _mediaState.asStateFlow()

    fun getEglBaseContext(): EglBase.Context? = eglBase?.eglBaseContext

    @Synchronized
    private fun ensureInitialized(context: Context): Boolean {
        if (initialized && eglBase != null && factory != null) return true
        return runCatching {
            val appCtx = context.applicationContext
            if (!initialized) {
                val initOptions = PeerConnectionFactory.InitializationOptions
                    .builder(appCtx)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
                PeerConnectionFactory.initialize(initOptions)
                initialized = true
            }
            if (eglBase == null) {
                eglBase = EglBase.create()
            }
            if (factory == null) {
                val eglCtx = eglBase?.eglBaseContext
                val encoderFactory = DefaultVideoEncoderFactory(eglCtx, true, true)
                val decoderFactory = DefaultVideoDecoderFactory(eglCtx)
                factory = PeerConnectionFactory.builder()
                    .setVideoEncoderFactory(encoderFactory)
                    .setVideoDecoderFactory(decoderFactory)
                    .createPeerConnectionFactory()
            }
            audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            true
        }.getOrElse { err ->
            Log.e(TAG, "WebRTC init failed", err)
            false
        }
    }

    fun hasActivePeerConnection(): Boolean = peerConnection != null

    @Synchronized
    fun refreshLocalMediaAfterPermission(
        context: Context,
        callId: String,
        isVideo: Boolean,
        speakerOn: Boolean
    ): Boolean {
        val pc = peerConnection ?: return startLiveSession(context, callId, isVideo, speakerOn)
        val pcFactory = factory ?: return false
        val appCtx = context.applicationContext
        val hasMic = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val hasCam = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

        var audioActive = localAudioTrack != null
        if (hasMic && localAudioTrack == null) {
            runCatching {
                val audioConstraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
                }
                audioSource = pcFactory.createAudioSource(audioConstraints)
                localAudioTrack = pcFactory.createAudioTrack(LOCAL_AUDIO_TRACK_ID, audioSource).also {
                    it.setEnabled(true)
                    pc.addTrack(it, listOf(LOCAL_STREAM_ID))
                }
                audioActive = true
            }
        }

        var videoActive = localVideoTrack != null
        if (isVideo && hasCam && localVideoTrack == null) {
            videoActive = startLocalCameraLocked(appCtx, pcFactory, pc)
        }

        _mediaState.value = _mediaState.value.copy(
            hasMicPermission = hasMic,
            hasCameraPermission = hasCam,
            localAudioActive = audioActive,
            localVideoActive = videoActive
        )
        return true
    }

    @Synchronized
    fun startLiveSession(
        context: Context,
        callId: String,
        isVideo: Boolean,
        speakerOn: Boolean = isVideo,
        onIceCandidate: ((IceCandidate) -> Unit)? = null
    ): Boolean {
        stopLiveSession()
        onLocalIceCandidate = onIceCandidate
        val appCtx = context.applicationContext

        val hasMic = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val hasCam = ContextCompat.checkSelfPermission(appCtx, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

        if (!ensureInitialized(appCtx)) {
            _mediaState.value = LiveCallMediaState(
                isActive = true,
                hasMicPermission = hasMic,
                hasCameraPermission = hasCam,
                statusDetail = "WebRTC fallback — use Device Dialer for carrier voice"
            )
            return false
        }

        // Configure Android audio routing for real VoIP voice
        audioManager?.let { am ->
            runCatching {
                previousAudioMode = am.mode
                previousSpeakerState = am.isSpeakerphoneOn
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                am.isSpeakerphoneOn = speakerOn
                am.isMicrophoneMute = false
            }
        }

        val pcFactory = factory ?: return false
        val config = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
        }

        peerConnection = runCatching {
            pcFactory.createPeerConnection(
                config,
                object : PeerConnection.Observer {
                    override fun onSignalingChange(newState: PeerConnection.SignalingState?) {
                        Log.d(TAG, "Signaling state: $newState")
                    }

                    override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                        val label = newState?.name ?: "UNKNOWN"
                        Log.d(TAG, "ICE state: $label")
                        val detail = when (newState) {
                            PeerConnection.IceConnectionState.CONNECTED,
                            PeerConnection.IceConnectionState.COMPLETED -> "Live P2P Audio/Video Connected"
                            PeerConnection.IceConnectionState.CHECKING -> "Connecting encrypted peer path…"
                            PeerConnection.IceConnectionState.DISCONNECTED -> "Reconnecting peer audio…"
                            PeerConnection.IceConnectionState.FAILED -> "Direct P2P blocked — try Device Call"
                            else -> "ICE $label"
                        }
                        _mediaState.value = _mediaState.value.copy(
                            iceState = label,
                            statusDetail = detail
                        )
                    }

                    override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                    override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {}
                    override fun onIceCandidate(candidate: IceCandidate?) {
                        if (candidate != null) onLocalIceCandidate?.invoke(candidate)
                    }
                    override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                    override fun onAddStream(stream: MediaStream?) {
                        val vTrack = stream?.videoTracks?.firstOrNull()
                        if (vTrack != null) {
                            remoteVideoTrack = vTrack
                            remoteRenderer?.let { r -> runCatching { vTrack.addSink(r) } }
                            _mediaState.value = _mediaState.value.copy(remoteVideoActive = true)
                        }
                        if (!stream?.audioTracks.isNullOrEmpty()) {
                            _mediaState.value = _mediaState.value.copy(remoteAudioActive = true)
                        }
                    }
                    override fun onRemoveStream(stream: MediaStream?) {}
                    override fun onDataChannel(dc: DataChannel?) {}
                    override fun onRenegotiationNeeded() {}
                    override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                        val track = receiver?.track()
                        if (track is VideoTrack) {
                            remoteVideoTrack = track
                            remoteRenderer?.let { r -> runCatching { track.addSink(r) } }
                            _mediaState.value = _mediaState.value.copy(remoteVideoActive = true)
                        } else if (track is AudioTrack) {
                            _mediaState.value = _mediaState.value.copy(remoteAudioActive = true)
                        }
                    }
                    override fun onTrack(transceiver: RtpTransceiver?) {
                        val track = transceiver?.receiver?.track()
                        if (track is VideoTrack) {
                            remoteVideoTrack = track
                            remoteRenderer?.let { r -> runCatching { track.addSink(r) } }
                            _mediaState.value = _mediaState.value.copy(remoteVideoActive = true)
                        } else if (track is AudioTrack) {
                            _mediaState.value = _mediaState.value.copy(remoteAudioActive = true)
                        }
                    }
                }
            )
        }.getOrNull()

        val pc = peerConnection ?: return false
        dataChannel = runCatching { pc.createDataChannel("dharm-voip-control", DataChannel.Init()) }.getOrNull()

        var audioActive = false
        if (hasMic) {
            runCatching {
                val audioConstraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
                }
                audioSource = pcFactory.createAudioSource(audioConstraints)
                localAudioTrack = pcFactory.createAudioTrack(LOCAL_AUDIO_TRACK_ID, audioSource).also {
                    it.setEnabled(true)
                    pc.addTrack(it, listOf(LOCAL_STREAM_ID))
                }
                audioActive = true
            }.onFailure { Log.e(TAG, "Local audio capture failed", it) }
        }

        var videoActive = false
        if (isVideo && hasCam) {
            videoActive = startLocalCameraLocked(appCtx, pcFactory, pc)
        }

        _mediaState.value = LiveCallMediaState(
            isActive = true,
            hasMicPermission = hasMic,
            hasCameraPermission = hasCam,
            localAudioActive = audioActive,
            localVideoActive = videoActive,
            remoteVideoActive = remoteVideoTrack != null,
            iceState = "GATHERING",
            activeAudioRoute = if (speakerOn) "Speakerphone" else "Phone / Earpiece",
            statusDetail = when {
                isVideo && videoActive && audioActive -> "Live Camera & Mic Active"
                audioActive -> "Live Mic Active (WebRTC Ready)"
                !hasMic -> "Grant Mic permission for live voice"
                else -> "WebRTC Ready"
            },
            eglReady = eglBase != null
        )
        return true
    }

    private fun startLocalCameraLocked(
        appCtx: Context,
        pcFactory: PeerConnectionFactory,
        pc: PeerConnection
    ): Boolean {
        return runCatching {
            val enumerator = Camera2Enumerator(appCtx)
            val deviceName = enumerator.deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
                ?: enumerator.deviceNames.firstOrNull { enumerator.isBackFacing(it) }
                ?: return false
            usingFrontCamera = enumerator.isFrontFacing(deviceName)
            val capturer = enumerator.createCapturer(deviceName, null) ?: return false
            videoCapturer = capturer
            surfaceTextureHelper = SurfaceTextureHelper.create("DharmCallCapture", eglBase?.eglBaseContext)
            videoSource = pcFactory.createVideoSource(capturer.isScreencast)
            capturer.initialize(surfaceTextureHelper, appCtx, videoSource?.capturerObserver)
            capturer.startCapture(720, 1280, 24)
            localVideoTrack = pcFactory.createVideoTrack(LOCAL_VIDEO_TRACK_ID, videoSource).also {
                it.setEnabled(true)
                pc.addTrack(it, listOf(LOCAL_STREAM_ID))
                localRenderer?.let { r -> runCatching { it.addSink(r) } }
            }
            true
        }.getOrElse { err ->
            Log.e(TAG, "Local camera capture failed", err)
            false
        }
    }

    @Synchronized
    fun enableLocalVideo(context: Context, enable: Boolean): Boolean {
        val pc = peerConnection ?: return false
        val pcFactory = factory ?: return false
        if (enable) {
            val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            if (!hasCam) return false
            val ok = if (localVideoTrack != null) {
                localVideoTrack?.setEnabled(true)
                runCatching { videoCapturer?.startCapture(720, 1280, 24) }
                true
            } else {
                startLocalCameraLocked(context.applicationContext, pcFactory, pc)
            }
            _mediaState.value = _mediaState.value.copy(
                hasCameraPermission = hasCam,
                localVideoActive = ok,
                statusDetail = if (ok) "Live Camera Active" else "Camera unavailable"
            )
            return ok
        } else {
            runCatching { localVideoTrack?.setEnabled(false) }
            runCatching { videoCapturer?.stopCapture() }
            _mediaState.value = _mediaState.value.copy(
                localVideoActive = false,
                statusDetail = if (_mediaState.value.localAudioActive) "Audio Only • Camera Off" else "Camera Off"
            )
            return true
        }
    }

    @Synchronized
    fun flipCamera() {
        val capturer = videoCapturer ?: return
        runCatching {
            capturer.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
                override fun onCameraSwitchDone(isFrontCamera: Boolean) {
                    usingFrontCamera = isFrontCamera
                    localRenderer?.setMirror(isFrontCamera)
                }
                override fun onCameraSwitchError(errorDescription: String?) {
                    Log.w(TAG, "Camera switch error: $errorDescription")
                }
            })
        }
    }

    @Synchronized
    fun setMuted(muted: Boolean) {
        runCatching { localAudioTrack?.setEnabled(!muted) }
        runCatching { audioManager?.isMicrophoneMute = muted }
    }

    @Synchronized
    fun setSpeakerphone(speakerOn: Boolean) {
        runCatching {
            audioManager?.let { am ->
                am.mode = AudioManager.MODE_IN_COMMUNICATION
                am.isSpeakerphoneOn = speakerOn
            }
        }
        _mediaState.value = _mediaState.value.copy(
            activeAudioRoute = if (speakerOn) "Speakerphone" else "Phone / Earpiece"
        )
    }

    @Synchronized
    fun attachLocalRenderer(renderer: SurfaceViewRenderer?) {
        localRenderer?.let { old -> runCatching { localVideoTrack?.removeSink(old) } }
        localRenderer = renderer
        if (renderer != null) {
            renderer.setMirror(usingFrontCamera)
            runCatching { localVideoTrack?.addSink(renderer) }
        }
    }

    @Synchronized
    fun attachRemoteRenderer(renderer: SurfaceViewRenderer?) {
        remoteRenderer?.let { old -> runCatching { remoteVideoTrack?.removeSink(old) } }
        remoteRenderer = renderer
        if (renderer != null) {
            runCatching { remoteVideoTrack?.addSink(renderer) }
        }
    }

    suspend fun createOffer(iceRestart: Boolean = false): SessionDescription? {
        val pc = peerConnection ?: return null
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
            if (iceRestart) {
                mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
            }
        }
        val offer = suspendCancellableCoroutine<SessionDescription?> { cont ->
            pc.createOffer(object : SdpObserver {
                override fun onCreateSuccess(sdp: SessionDescription?) {
                    if (cont.isActive) cont.resume(sdp)
                }
                override fun onCreateFailure(error: String?) {
                    Log.e(TAG, "createOffer failed: $error")
                    if (cont.isActive) cont.resume(null)
                }
                override fun onSetSuccess() {}
                override fun onSetFailure(error: String?) {}
            }, constraints)
        } ?: return null

        suspendCancellableCoroutine<Boolean> { cont ->
            pc.setLocalDescription(object : SdpObserver {
                override fun onCreateSuccess(sdp: SessionDescription?) {}
                override fun onCreateFailure(error: String?) {}
                override fun onSetSuccess() {
                    if (cont.isActive) cont.resume(true)
                }
                override fun onSetFailure(error: String?) {
                    Log.e(TAG, "setLocalDescription(offer) failed: $error")
                    if (cont.isActive) cont.resume(false)
                }
            }, offer)
        }
        return offer
    }

    suspend fun handleRemoteOfferAndCreateAnswer(remoteOfferSdp: String): SessionDescription? {
        val pc = peerConnection ?: return null
        val setOk = suspendCancellableCoroutine<Boolean> { cont ->
            pc.setRemoteDescription(object : SdpObserver {
                override fun onCreateSuccess(sdp: SessionDescription?) {}
                override fun onCreateFailure(error: String?) {}
                override fun onSetSuccess() { if (cont.isActive) cont.resume(true) }
                override fun onSetFailure(error: String?) {
                    Log.e(TAG, "setRemoteDescription(offer) failed: $error")
                    if (cont.isActive) cont.resume(false)
                }
            }, SessionDescription(SessionDescription.Type.OFFER, remoteOfferSdp))
        }
        if (!setOk) return null

        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
        }
        val answer = suspendCancellableCoroutine<SessionDescription?> { cont ->
            pc.createAnswer(object : SdpObserver {
                override fun onCreateSuccess(sdp: SessionDescription?) { if (cont.isActive) cont.resume(sdp) }
                override fun onCreateFailure(error: String?) {
                    Log.e(TAG, "createAnswer failed: $error")
                    if (cont.isActive) cont.resume(null)
                }
                override fun onSetSuccess() {}
                override fun onSetFailure(error: String?) {}
            }, constraints)
        } ?: return null

        suspendCancellableCoroutine<Boolean> { cont ->
            pc.setLocalDescription(object : SdpObserver {
                override fun onCreateSuccess(sdp: SessionDescription?) {}
                override fun onCreateFailure(error: String?) {}
                override fun onSetSuccess() { if (cont.isActive) cont.resume(true) }
                override fun onSetFailure(error: String?) {
                    Log.e(TAG, "setLocalDescription(answer) failed: $error")
                    if (cont.isActive) cont.resume(false)
                }
            }, answer)
        }
        return answer
    }

    suspend fun applyRemoteAnswer(remoteAnswerSdp: String): Boolean {
        val pc = peerConnection ?: return false
        return suspendCancellableCoroutine { cont ->
            pc.setRemoteDescription(object : SdpObserver {
                override fun onCreateSuccess(sdp: SessionDescription?) {}
                override fun onCreateFailure(error: String?) {}
                override fun onSetSuccess() { if (cont.isActive) cont.resume(true) }
                override fun onSetFailure(error: String?) {
                    Log.e(TAG, "setRemoteDescription(answer) failed: $error")
                    if (cont.isActive) cont.resume(false)
                }
            }, SessionDescription(SessionDescription.Type.ANSWER, remoteAnswerSdp))
        }
    }

    fun addRemoteIceCandidate(sdpMid: String, sdpMLineIndex: Int, candidate: String) {
        runCatching {
            peerConnection?.addIceCandidate(IceCandidate(sdpMid, sdpMLineIndex, candidate))
        }
    }

    suspend fun createCallOfferSnapshot(
        context: Context,
        callId: String,
        iceRestart: Boolean = false
    ): WebRtcSessionSnapshot {
        val pc = peerConnection
        if (pc == null) {
            // Ensure engine is initialized for callers requesting an offer snapshot
            if (!startLiveSession(context, callId, isVideo = false, speakerOn = false)) {
                return WebRtcSessionSnapshot(
                    sdpOfferRef = "sdp_${callId.takeLast(6)}",
                    sdpPreviewLine = "Opus 48kHz • Use Device Dialer for Carrier Call",
                    iceUfrag = callId.takeLast(4),
                    engineReady = false
                )
            }
        }
        val offer = createOffer(iceRestart = iceRestart)
        val sdpDesc = offer?.description.orEmpty()
        val ufrag = Regex("a=ice-ufrag:(\\S+)").find(sdpDesc)?.groupValues?.getOrNull(1)
            ?: callId.takeLast(4)
        val fingerprint = Regex("a=fingerprint:sha-256 ([0-9A-Fa-f:]{11})").find(sdpDesc)?.groupValues?.getOrNull(1)
            ?.replace(":", "")
            ?.lowercase()
            ?: callId.takeLast(6)
        val st = _mediaState.value
        return WebRtcSessionSnapshot(
            sdpOfferRef = "webrtc_${fingerprint.take(8)}",
            sdpPreviewLine = buildString {
                append("Live WebRTC DTLS-SRTP")
                if (st.localAudioActive) append(" • Mic ON")
                if (st.localVideoActive) append(" • Cam ON")
                append(" • ufrag=$ufrag")
            },
            iceUfrag = ufrag,
            engineReady = sdpDesc.isNotBlank(),
            hasLocalAudio = st.localAudioActive,
            hasLocalVideo = st.localVideoActive,
            fullSdp = sdpDesc
        )
    }

    @Synchronized
    fun stopLiveSession() {
        onLocalIceCandidate = null
        localRenderer?.let { old -> runCatching { localVideoTrack?.removeSink(old) } }
        remoteRenderer?.let { old -> runCatching { remoteVideoTrack?.removeSink(old) } }
        localRenderer = null
        remoteRenderer = null

        runCatching { videoCapturer?.stopCapture() }
        runCatching { videoCapturer?.dispose() }
        videoCapturer = null

        runCatching { surfaceTextureHelper?.dispose() }
        surfaceTextureHelper = null

        runCatching { localVideoTrack?.dispose() }
        localVideoTrack = null
        remoteVideoTrack = null

        runCatching { videoSource?.dispose() }
        videoSource = null

        runCatching { localAudioTrack?.dispose() }
        localAudioTrack = null

        runCatching { audioSource?.dispose() }
        audioSource = null

        runCatching { dataChannel?.close() }
        runCatching { dataChannel?.dispose() }
        dataChannel = null

        runCatching { peerConnection?.close() }
        runCatching { peerConnection?.dispose() }
        peerConnection = null

        audioManager?.let { am ->
            runCatching {
                am.isMicrophoneMute = false
                am.isSpeakerphoneOn = previousSpeakerState
                am.mode = previousAudioMode
            }
        }
        _mediaState.value = LiveCallMediaState()
    }
}
