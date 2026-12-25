package com.example.cloud

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.calls.WebRtcCallEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

class CloudSocialViewModel(
    private val repository: CloudSocialRepository
) : ViewModel() {

    private val _profileState = MutableStateFlow<CloudUiState<CloudUserProfile>>(CloudUiState.Loading)
    val profileState: StateFlow<CloudUiState<CloudUserProfile>> = _profileState.asStateFlow()

    private val _actionToast = MutableStateFlow<String?>(null)
    val actionToast: StateFlow<String?> = _actionToast.asStateFlow()

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _activeCommentsPostId = MutableStateFlow<String?>(null)
    val activeCommentsPostId: StateFlow<String?> = _activeCommentsPostId.asStateFlow()

    private var activeCloudCallId: String? = null
    private var activeCallParticipants: List<String> = emptyList()
    private var callSignalJob: Job? = null
    private var iceSignalJob: Job? = null
    private val seenRemoteCandidateIds = mutableSetOf<String>()

    private fun <T> unwrapFirestoreErrors(flow: kotlinx.coroutines.flow.Flow<List<T>>, fallbackMessage: String): StateFlow<CloudUiState<List<T>>> =
        flow.map<List<T>, CloudUiState<List<T>>> { CloudUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(CloudUiState.Error(rootError.message ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = CloudUiState.Loading
            )

    val postsState: StateFlow<CloudUiState<List<CloudSocialPost>>> =
        unwrapFirestoreErrors(repository.observePosts(), "Failed to sync feed")

    val directoryState: StateFlow<CloudUiState<List<CloudDirectoryEntry>>> =
        unwrapFirestoreErrors(repository.observeDirectory(), "Failed to sync people directory")

    val friendRequestsState: StateFlow<CloudUiState<List<CloudFriendRequest>>> =
        unwrapFirestoreErrors(repository.observeFriendRequests(), "Failed to sync friend requests")

    val conversationsState: StateFlow<CloudUiState<List<CloudConversation>>> =
        unwrapFirestoreErrors(repository.observeConversations(), "Failed to sync messages")

    val notificationsState: StateFlow<CloudUiState<List<CloudNotification>>> =
        unwrapFirestoreErrors(repository.observeNotifications(), "Failed to sync notifications")

    val callSessionsState: StateFlow<CloudUiState<List<CloudCallSession>>> =
        unwrapFirestoreErrors(repository.observeCallSessions(), "Failed to sync calls")

    val incomingCallSessions: StateFlow<List<CloudCallSession>> =
        callSessionsState.map { state ->
            val myUid = Firebase.auth.currentUser?.uid.orEmpty()
            val nowMs = System.currentTimeMillis()
            val sessions = (state as? CloudUiState.Success)?.data.orEmpty()
            sessions.filter { session ->
                val createdMs = session.createdAt?.toDate()?.time
                val isRecent = createdMs == null || (nowMs - createdMs) <= 600_000L
                session.status == "ringing" &&
                    session.callerUid.isNotBlank() &&
                    session.callerUid != myUid &&
                    isRecent
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<CloudUiState<List<CloudConversationMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeMessages(convId)
        }.let { unwrapFirestoreErrors(it, "Failed to load conversation messages") }

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeCommentsState: StateFlow<CloudUiState<List<CloudPostComment>>> =
        _activeCommentsPostId.flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(postId)
        }.let { unwrapFirestoreErrors(it, "Failed to load comments") }

    init {
        syncProfile()
    }

    override fun onCleared() {
        super.onCleared()
        clearSignalingJobs()
    }

    private fun clearSignalingJobs() {
        callSignalJob?.cancel()
        callSignalJob = null
        iceSignalJob?.cancel()
        iceSignalJob = null
        seenRemoteCandidateIds.clear()
        activeCloudCallId = null
        activeCallParticipants = emptyList()
    }

    fun consumeToast() {
        _actionToast.value = null
    }

    fun openConversation(convId: String?) {
        _activeConversationId.value = convId
    }

    fun openComments(postId: String?) {
        _activeCommentsPostId.value = postId
    }

    fun setPresence(online: Boolean) {
        viewModelScope.launch {
            repository.setPresence(online)
        }
    }

    fun syncProfile() {
        viewModelScope.launch {
            _profileState.value = CloudUiState.Loading
            repository.ensureUserProfileSynced()
                .onSuccess { _profileState.value = CloudUiState.Success(it) }
                .onFailure { _profileState.value = CloudUiState.Error(it.message ?: "Profile sync failed") }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, statusText: String) {
        viewModelScope.launch {
            repository.updateProfile(displayName, handle, bio, statusText)
                .onSuccess {
                    _actionToast.value = "Profile saved across Android & Web"
                    syncProfile()
                }
                .onFailure { _actionToast.value = it.message ?: "Could not save profile" }
        }
    }

    fun connectByHandleOrCode(query: String, onConnected: (CloudDirectoryEntry, String) -> Unit = { _, _ -> }) {
        val myName = (_profileState.value as? CloudUiState.Success)?.data?.displayName ?: "Sangam Member"
        viewModelScope.launch {
            repository.connectByHandleOrCode(query, myName)
                .onSuccess { (peer, convId) ->
                    _activeConversationId.value = convId
                    _actionToast.value = "Connected live with ${peer.displayName}"
                    onConnected(peer, convId)
                }
                .onFailure { _actionToast.value = it.message ?: "Could not connect to user" }
        }
    }

    fun resolvePeerForConversation(conv: CloudConversation): CloudDirectoryEntry? {
        val myUid = Firebase.auth.currentUser?.uid.orEmpty()
        val peerUid = conv.participantUids.firstOrNull { it.isNotBlank() && it != myUid } ?: return null
        val dir = (directoryState.value as? CloudUiState.Success)?.data.orEmpty()
        return dir.firstOrNull { it.userId == peerUid } ?: CloudDirectoryEntry(
            userId = peerUid,
            displayName = conv.title.ifBlank { "Sangam Peer" }
        )
    }

    fun startOutgoingCall(
        context: Context,
        peerUid: String,
        peerName: String,
        convId: String,
        videoCall: Boolean,
        onCallStarted: (callId: String, resolvedPeerName: String, resolvedConvId: String, isVideo: Boolean) -> Unit,
        onCallConnected: (callId: String) -> Unit,
        onRemoteTerminated: (callId: String, reason: String) -> Unit
    ) {
        val myUid = Firebase.auth.currentUser?.uid.orEmpty()
        if (myUid.isBlank() || peerUid.isBlank() || peerUid == myUid) {
            _actionToast.value = "Pick another signed-in person to call"
            return
        }
        clearSignalingJobs()
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val participants = listOf(myUid, peerUid)
        activeCloudCallId = callId
        activeCallParticipants = participants

        viewModelScope.launch {
            val profile = (_profileState.value as? CloudUiState.Success)?.data
                ?: repository.ensureUserProfileSynced().getOrNull()
            val myName = profile?.displayName?.ifBlank { "Sangam Member" } ?: "Sangam Member"
            val myHandle = profile?.handle

            val started = withContext(Dispatchers.IO) {
                WebRtcCallEngine.startLiveSession(
                    context = context.applicationContext,
                    callId = callId,
                    isVideo = videoCall,
                    speakerOn = videoCall,
                    onIceCandidate = { candidate ->
                        viewModelScope.launch {
                            repository.addIceCandidate(
                                callId = callId,
                                participantUids = participants,
                                sdpMid = candidate.sdpMid ?: "0",
                                sdpMLineIndex = candidate.sdpMLineIndex,
                                candidate = candidate.sdp
                            )
                        }
                    }
                )
            }
            if (!started) {
                _actionToast.value = "Could not start WebRTC media engine"
                clearSignalingJobs()
                return@launch
            }

            val offer = withContext(Dispatchers.IO) {
                WebRtcCallEngine.createOffer(iceRestart = false)
            }
            if (offer == null || offer.description.isBlank()) {
                WebRtcCallEngine.stopLiveSession()
                _actionToast.value = "Failed to create encrypted WebRTC offer"
                clearSignalingJobs()
                return@launch
            }

            val createRes = repository.createCallSession(
                callId = callId,
                convId = convId.ifBlank { "dm_" + listOf(myUid, peerUid).sorted().joinToString("_").take(96) },
                callerName = myName,
                callerHandle = myHandle,
                calleeUid = peerUid,
                calleeName = peerName,
                videoCall = videoCall,
                offerSdp = offer.description
            )
            if (createRes.isFailure) {
                WebRtcCallEngine.stopLiveSession()
                _actionToast.value = createRes.exceptionOrNull()?.message ?: "Could not reach peer"
                clearSignalingJobs()
                return@launch
            }

            // Also record call invite in conversation history if conv exists in cache
            (conversationsState.value as? CloudUiState.Success)?.data
                ?.firstOrNull { it.id == convId }
                ?.let { conv ->
                    repository.sendMessage(
                        conv = conv,
                        senderName = myName,
                        text = if (videoCall) "Started a live WebRTC video call" else "Started a live WebRTC voice call",
                        mediaType = "call"
                    )
                }

            onCallStarted(callId, peerName, convId, videoCall)

            iceSignalJob = launch {
                repository.observeIceCandidates(callId)
                    .catch { /* handled cleanly when call ends */ }
                    .collect { candidates ->
                        candidates.forEach { cand ->
                            val cid = cand.id.ifBlank { "${cand.fromUid}:${cand.sdpMid}:${cand.sdpMLineIndex}:${cand.candidate.hashCode()}" }
                            if (cand.fromUid != myUid && seenRemoteCandidateIds.add(cid)) {
                                WebRtcCallEngine.addRemoteIceCandidate(
                                    sdpMid = cand.sdpMid,
                                    sdpMLineIndex = cand.sdpMLineIndex,
                                    candidate = cand.candidate
                                )
                            }
                        }
                    }
            }

            var appliedAnswerSdp: String? = null
            callSignalJob = launch {
                repository.observeCallSession(callId)
                    .catch { /* handled cleanly */ }
                    .collect { session ->
                        if (session == null) return@collect
                        if (session.status == "answered" && !session.answerSdp.isNullOrBlank() && session.answerSdp != appliedAnswerSdp) {
                            appliedAnswerSdp = session.answerSdp
                            val ok = withContext(Dispatchers.IO) {
                                WebRtcCallEngine.applyRemoteAnswer(session.answerSdp)
                            }
                            if (ok) {
                                onCallConnected(callId)
                            }
                        } else if (session.status == "declined" || session.status == "ended") {
                            val reason = session.status
                            WebRtcCallEngine.stopLiveSession()
                            clearSignalingJobs()
                            onRemoteTerminated(callId, reason)
                        }
                    }
            }
        }
    }

    fun acceptIncomingCall(
        context: Context,
        session: CloudCallSession,
        onConnected: (String) -> Unit,
        onRemoteTerminated: (String, String) -> Unit
    ) {
        val myUid = Firebase.auth.currentUser?.uid.orEmpty()
        if (myUid.isBlank()) return
        clearSignalingJobs()
        val callId = session.callId.ifBlank { session.id }
        val participants = session.participantUids.ifEmpty { listOf(session.callerUid, myUid) }
        activeCloudCallId = callId
        activeCallParticipants = participants

        viewModelScope.launch {
            val started = withContext(Dispatchers.IO) {
                WebRtcCallEngine.startLiveSession(
                    context = context.applicationContext,
                    callId = callId,
                    isVideo = session.videoCall,
                    speakerOn = session.videoCall,
                    onIceCandidate = { candidate ->
                        viewModelScope.launch {
                            repository.addIceCandidate(
                                callId = callId,
                                participantUids = participants,
                                sdpMid = candidate.sdpMid ?: "0",
                                sdpMLineIndex = candidate.sdpMLineIndex,
                                candidate = candidate.sdp
                            )
                        }
                    }
                )
            }
            if (!started) {
                repository.updateCallSessionStatus(callId, "ended")
                clearSignalingJobs()
                onRemoteTerminated(callId, "ended")
                return@launch
            }

            var handledOffer = session.offerSdp
            val answer = withContext(Dispatchers.IO) {
                WebRtcCallEngine.handleRemoteOfferAndCreateAnswer(session.offerSdp)
            }
            if (answer == null || answer.description.isBlank()) {
                WebRtcCallEngine.stopLiveSession()
                repository.updateCallSessionStatus(callId, "ended")
                clearSignalingJobs()
                onRemoteTerminated(callId, "ended")
                return@launch
            }

            repository.answerCallSession(callId, answer.description)
            onConnected(callId)

            iceSignalJob = launch {
                repository.observeIceCandidates(callId)
                    .catch { }
                    .collect { candidates ->
                        candidates.forEach { cand ->
                            val cid = cand.id.ifBlank { "${cand.fromUid}:${cand.sdpMid}:${cand.sdpMLineIndex}:${cand.candidate.hashCode()}" }
                            if (cand.fromUid != myUid && seenRemoteCandidateIds.add(cid)) {
                                WebRtcCallEngine.addRemoteIceCandidate(
                                    sdpMid = cand.sdpMid,
                                    sdpMLineIndex = cand.sdpMLineIndex,
                                    candidate = cand.candidate
                                )
                            }
                        }
                    }
            }

            callSignalJob = launch {
                repository.observeCallSession(callId)
                    .catch { }
                    .collect { updated ->
                        if (updated == null) return@collect
                        if (updated.offerSdp.isNotBlank() && updated.offerSdp != handledOffer && updated.status == "answered") {
                            handledOffer = updated.offerSdp
                            val reAnswer = withContext(Dispatchers.IO) {
                                WebRtcCallEngine.handleRemoteOfferAndCreateAnswer(updated.offerSdp)
                            }
                            if (reAnswer != null && reAnswer.description.isNotBlank()) {
                                repository.answerCallSession(callId, reAnswer.description)
                            }
                        } else if (updated.status == "ended" || updated.status == "declined") {
                            val reason = updated.status
                            WebRtcCallEngine.stopLiveSession()
                            clearSignalingJobs()
                            onRemoteTerminated(callId, reason)
                        }
                    }
            }
        }
    }

    fun declineIncomingCall(callId: String) {
        if (callId.isBlank()) return
        if (activeCloudCallId == callId) {
            WebRtcCallEngine.stopLiveSession()
            clearSignalingJobs()
        }
        viewModelScope.launch {
            repository.updateCallSessionStatus(callId, "declined")
        }
    }

    fun endCloudCall(callId: String) {
        val targetId = callId.ifBlank { activeCloudCallId.orEmpty() }
        WebRtcCallEngine.stopLiveSession()
        clearSignalingJobs()
        if (targetId.isNotBlank()) {
            viewModelScope.launch {
                repository.updateCallSessionStatus(targetId, "ended")
            }
        }
    }

    fun restartCloudCallIce(callId: String) {
        val targetId = callId.ifBlank { activeCloudCallId.orEmpty() }
        if (targetId.isBlank()) return
        viewModelScope.launch {
            val offer = withContext(Dispatchers.IO) {
                WebRtcCallEngine.createOffer(iceRestart = true)
            }
            if (offer != null && offer.description.isNotBlank()) {
                repository.refreshCallOffer(targetId, offer.description)
                    .onSuccess { _actionToast.value = "Refreshed peer WebRTC route" }
            }
        }
    }

    fun publishPost(kind: String, caption: String, mediaUrl: String?, mediaType: String) {
        val profile = (_profileState.value as? CloudUiState.Success)?.data ?: return
        if (caption.isBlank() && mediaUrl.isNullOrBlank()) {
            _actionToast.value = "Add a caption or media link first"
            return
        }
        viewModelScope.launch {
            repository.createPost(profile, kind, caption, mediaUrl, mediaType)
                .onSuccess { _actionToast.value = "Published live to Sangam Cloud ($kind)" }
                .onFailure { _actionToast.value = it.message ?: "Publish failed" }
        }
    }

    fun toggleLike(post: CloudSocialPost) {
        val myName = (_profileState.value as? CloudUiState.Success)?.data?.displayName ?: "Sangam Member"
        viewModelScope.launch {
            repository.toggleLike(post, myName)
                .onFailure { _actionToast.value = it.message ?: "Could not update like" }
        }
    }

    fun addComment(post: CloudSocialPost, text: String) {
        val myName = (_profileState.value as? CloudUiState.Success)?.data?.displayName ?: "Sangam Member"
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.addComment(post, myName, text)
                .onSuccess { _actionToast.value = "Comment posted live" }
                .onFailure { _actionToast.value = it.message ?: "Comment failed" }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(postId, commentId)
                .onSuccess { _actionToast.value = "Comment deleted" }
                .onFailure { _actionToast.value = it.message ?: "Could not delete comment" }
        }
    }

    fun sendFriendRequest(peer: CloudDirectoryEntry) {
        val myName = (_profileState.value as? CloudUiState.Success)?.data?.displayName ?: "Sangam Member"
        viewModelScope.launch {
            repository.sendFriendRequest(peer, myName)
                .onSuccess { _actionToast.value = "Friend request sent to ${peer.displayName}" }
                .onFailure { _actionToast.value = it.message ?: "Could not send request" }
        }
    }

    fun respondFriendRequest(req: CloudFriendRequest, accept: Boolean) {
        val myName = (_profileState.value as? CloudUiState.Success)?.data?.displayName ?: "Sangam Member"
        viewModelScope.launch {
            repository.respondFriendRequest(req, accept, myName)
                .onSuccess {
                    _actionToast.value = if (accept) "Accepted ${req.fromDisplayName}" else "Declined request"
                }
                .onFailure { _actionToast.value = it.message ?: "Action failed" }
        }
    }

    fun startDm(peer: CloudDirectoryEntry) {
        val myName = (_profileState.value as? CloudUiState.Success)?.data?.displayName ?: "Sangam Member"
        viewModelScope.launch {
            repository.createOrOpenDm(peer, myName)
                .onSuccess { convId -> _activeConversationId.value = convId }
                .onFailure { _actionToast.value = it.message ?: "Could not open chat" }
        }
    }

    fun createGroup(title: String, memberUids: List<String>) {
        val myName = (_profileState.value as? CloudUiState.Success)?.data?.displayName ?: "Sangam Member"
        if (title.isBlank()) {
            _actionToast.value = "Enter a group name first"
            return
        }
        viewModelScope.launch {
            repository.createGroup(title, memberUids, myName)
                .onSuccess { convId ->
                    _activeConversationId.value = convId
                    _actionToast.value = "Group \"$title\" created!"
                }
                .onFailure { _actionToast.value = it.message ?: "Could not create group" }
        }
    }

    fun sendMessage(conv: CloudConversation, text: String, mediaType: String = "text") {
        val myName = (_profileState.value as? CloudUiState.Success)?.data?.displayName ?: "Sangam Member"
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendMessage(conv, myName, text, mediaType)
                .onFailure { _actionToast.value = it.message ?: "Message failed" }
        }
    }

    fun deleteMessage(convId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(convId, messageId)
                .onSuccess { _actionToast.value = "Message unsent" }
                .onFailure { _actionToast.value = it.message ?: "Could not delete message" }
        }
    }

    fun markNotificationSeen(notifId: String) {
        viewModelScope.launch {
            repository.markNotificationSeen(notifId)
        }
    }
}
