package com.example.cloud

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class CloudSocialRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing cloud sync." }
        return uid
    }

    private fun <T> Flow<T>.guardFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // --- Profile & Directory ---
    suspend fun ensureUserProfileSynced(): Result<CloudUserProfile> {
        var docPath = "users/unauthenticated"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
            val uid = user.uid
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val existing = userRef.get().await()
            val displayName = (user.displayName ?: "Sangam Member").trim().ifBlank { "Sangam Member" }.take(80)
            val baseHandle = (user.email?.substringBefore("@") ?: displayName.lowercase().replace(Regex("[^a-z0-9]"), ""))
                .ifBlank { "user${uid.take(6)}" }
                .take(40)
            val photoUrl = user.photoUrl?.toString()?.take(1000)

            if (!existing.exists()) {
                val privatePayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "handle" to baseHandle,
                    "bio" to "Connected on Sangam Android & Web",
                    "photoUrl" to photoUrl,
                    "email" to user.email?.take(200),
                    "statusText" to "Active now",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(privatePayload).await()
            } else {
                val userUpdates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) userUpdates["photoUrl"] = photoUrl
                userRef.update(userUpdates).await()
            }

            val dirRef = db.collection("directory").document(uid)
            val existingDir = dirRef.get().await()
            if (!existingDir.exists()) {
                val dirPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "handle" to baseHandle,
                    "bio" to "Connected on Sangam Android & Web",
                    "photoUrl" to photoUrl,
                    "statusText" to "Active now",
                    "discoverable" to true,
                    "online" to true,
                    "followersCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                dirRef.set(dirPayload).await()
            } else {
                val dirUpdates = mutableMapOf<String, Any>(
                    "online" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!photoUrl.isNullOrBlank()) dirUpdates["photoUrl"] = photoUrl
                dirRef.update(dirUpdates).await()
            }

            val fresh = userRef.get().await()
                .toObject(CloudUserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: CloudUserProfile(userId = uid, displayName = displayName, handle = baseHandle, bio = "")
            Result.success(fresh)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String, handle: String, bio: String, statusText: String): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().ifBlank { "Sangam Member" }.take(80)
            val cleanHandle = handle.trim().removePrefix("@").replace(" ", "").ifBlank { "user${uid.take(5)}" }.take(40)
            val cleanBio = bio.trim().take(300)
            val cleanStatus = statusText.trim().take(120)
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "statusText" to cleanStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("directory").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "statusText" to cleanStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setPresence(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val docPath = "directory/$uid"
        return try {
            db.collection("directory").document(uid).update(
                mapOf(
                    "online" to online,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Presence update may fail quietly before first profile doc exists or offline
            Log.d("CloudPresence", "Presence update skipped: ${e.message}")
            Result.failure(e)
        }
    }

    fun observeDirectory(): Flow<List<CloudDirectoryEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("directory")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<CloudDirectoryEntry> { it.online }.thenByDescending { it.followersCount })
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "directory")
        )
    }

    suspend fun connectByHandleOrCode(rawQuery: String, myName: String): Result<Pair<CloudDirectoryEntry, String>> {
        return try {
            val uid = requireUserId()
            val clean = rawQuery.trim()
                .substringAfter("connect=", rawQuery.trim())
                .substringBefore("&")
                .removePrefix("@")
                .trim()
                .lowercase()
            require(clean.isNotEmpty()) { "Enter a @handle or Device ID to connect" }
            val snap = db.collection("directory")
                .whereEqualTo("discoverable", true)
                .get()
                .await()
            val candidates = snap.toObjects(CloudDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.userId != uid }
            val match = candidates.firstOrNull {
                it.handle.equals(clean, ignoreCase = true) ||
                    it.userId.equals(clean, ignoreCase = true) ||
                    it.userId.lowercase().startsWith(clean) ||
                    it.displayName.lowercase().contains(clean)
            } ?: return Result.failure(IllegalStateException("No signed-in user found for \"$rawQuery\". Share your invite link so they can sign in once."))

            val convId = createOrOpenDm(match, myName).getOrThrow()
            Result.success(match to convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "directory")
            Result.failure(e)
        }
    }

    // --- Posts / Reels / Stories / Status ---
    fun observePosts(): Flow<List<CloudSocialPost>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudSocialPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<CloudSocialPost> { it.createdAt?.seconds ?: 0L }.thenByDescending { it.createdAt?.nanoseconds ?: 0 })
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "posts")
        )
    }

    suspend fun createPost(
        profile: CloudUserProfile,
        kind: String,
        caption: String,
        mediaUrl: String?,
        mediaType: String
    ): Result<Unit> {
        var docPath = "posts"
        return try {
            val uid = requireUserId()
            val safeKind = kind.takeIf { it in listOf("post", "reel", "story", "status") } ?: "post"
            val safeMediaType = mediaType.takeIf { it in listOf("text", "image", "video") } ?: "text"
            val ref = db.collection("posts").document()
            docPath = ref.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to profile.displayName.ifBlank { "Sangam Member" }.take(80),
                "authorHandle" to profile.handle.ifBlank { "user${uid.take(5)}" }.take(40),
                "authorPhotoUrl" to profile.photoUrl?.take(1000),
                "kind" to safeKind,
                "caption" to caption.trim().take(2000),
                "mediaUrl" to mediaUrl?.trim()?.takeIf { it.isNotBlank() }?.take(2000),
                "mediaType" to safeMediaType,
                "visibility" to "public",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "likedByUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: CloudSocialPost, actorName: String): Result<Unit> {
        val docPath = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            val alreadyLiked = uid in post.likedByUids
            val nextLiked = if (alreadyLiked) post.likedByUids - uid else (post.likedByUids + uid).distinct().take(500)
            val nextCount = if (alreadyLiked) (post.likesCount - 1L).coerceAtLeast(0L) else post.likesCount + 1L
            db.collection("posts").document(post.id).update(
                mapOf(
                    "likesCount" to nextCount,
                    "likedByUids" to nextLiked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!alreadyLiked && post.authorId != uid) {
                sendNotification(post.authorId, uid, actorName, "like", "liked your ${post.kind}")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeComments(postId: String): Flow<List<CloudPostComment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudPostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<CloudPostComment> { it.createdAt?.seconds ?: 0L }.thenBy { it.createdAt?.nanoseconds ?: 0 })
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "posts/$postId/comments")
        )
    }

    suspend fun addComment(post: CloudSocialPost, authorName: String, text: String): Result<Unit> {
        val docPath = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty" }
            val commentRef = db.collection("posts").document(post.id).collection("comments").document()
            commentRef.set(
                mapOf(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorName" to authorName.ifBlank { "Sangam Member" }.take(80),
                    "text" to cleanText,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            try {
                db.collection("posts").document(post.id).update(
                    mapOf(
                        "commentsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Comment document is already saved; never surface secondary counter race as failure
            }
            if (post.authorId != uid) {
                runCatching {
                    sendNotification(post.authorId, uid, authorName, "comment", "commented: ${cleanText.take(80)}")
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        val docPath = "posts/$postId/comments/$commentId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).collection("comments").document(commentId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Friend Requests ---
    fun observeFriendRequests(): Flow<List<CloudFriendRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("friendRequests")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudFriendRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "friendRequests")
        )
    }

    suspend fun sendFriendRequest(target: CloudDirectoryEntry, myName: String): Result<Unit> {
        var docPath = "friendRequests"
        return try {
            val uid = requireUserId()
            require(target.userId != uid) { "Cannot add yourself" }
            val deterministicId = listOf(uid, target.userId).sorted().joinToString("_")
            val ref = db.collection("friendRequests").document(deterministicId)
            docPath = ref.path
            ref.set(
                mapOf(
                    "fromUserId" to uid,
                    "toUserId" to target.userId,
                    "fromDisplayName" to myName.ifBlank { "Sangam Member" }.take(80),
                    "toDisplayName" to target.displayName.ifBlank { "Member" }.take(80),
                    "participantUids" to listOf(uid, target.userId),
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotification(target.userId, uid, myName, "friend_request", "sent you a friend request")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondFriendRequest(request: CloudFriendRequest, accept: Boolean, myName: String): Result<Unit> {
        val docPath = "friendRequests/${request.id}"
        return try {
            val uid = requireUserId()
            val status = if (accept) "accepted" else "declined"
            db.collection("friendRequests").document(request.id).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            if (accept) {
                runCatching {
                    db.collection("directory").document(request.fromUserId).update(
                        mapOf("followersCount" to FieldValue.increment(1L), "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                }
                sendNotification(request.fromUserId, uid, myName, "friend_accepted", "accepted your friend request")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Conversations & Messages ---
    fun observeConversations(): Flow<List<CloudConversation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "conversations")
        )
    }

    suspend fun createOrOpenDm(peer: CloudDirectoryEntry, myName: String): Result<String> {
        var docPath = "conversations"
        return try {
            val uid = requireUserId()
            val convId = "dm_" + listOf(uid, peer.userId).sorted().joinToString("_").take(96)
            val ref = db.collection("conversations").document(convId)
            docPath = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "title" to peer.displayName.ifBlank { "Chat" }.take(80),
                        "kind" to "dm",
                        "participantUids" to listOf(uid, peer.userId).distinct(),
                        "createdBy" to uid,
                        "lastMessage" to "Started a conversation",
                        "lastSenderName" to myName.ifBlank { "Sangam Member" }.take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createGroup(title: String, memberUids: List<String>, creatorName: String): Result<String> {
        var docPath = "conversations"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Group name cannot be empty" }
            val participants = (listOf(uid) + memberUids).filter { it.isNotBlank() }.distinct().take(50)
            val ref = db.collection("conversations").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "title" to cleanTitle,
                    "kind" to "group",
                    "participantUids" to participants,
                    "createdBy" to uid,
                    "lastMessage" to "Group created (${participants.size} members)",
                    "lastSenderName" to creatorName.ifBlank { "Sangam Member" }.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeMessages(convId: String): Flow<List<CloudConversationMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("conversations").document(convId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudConversationMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<CloudConversationMessage> { it.createdAt?.seconds ?: 0L }.thenBy { it.createdAt?.nanoseconds ?: 0 })
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "conversations/$convId/messages")
        )
    }

    suspend fun sendMessage(conv: CloudConversation, senderName: String, text: String, mediaType: String = "text"): Result<Unit> {
        val docPath = "conversations/${conv.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(4000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val safeMedia = mediaType.takeIf { it in listOf("text", "image", "video", "audio", "call") } ?: "text"
            val msgRef = db.collection("conversations").document(conv.id).collection("messages").document()
            msgRef.set(
                mapOf(
                    "convId" to conv.id,
                    "senderId" to uid,
                    "senderName" to senderName.ifBlank { "Sangam Member" }.take(80),
                    "participantUids" to conv.participantUids,
                    "text" to cleanText,
                    "mediaType" to safeMedia,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("conversations").document(conv.id).update(
                mapOf(
                    "lastMessage" to cleanText.take(500),
                    "lastSenderName" to senderName.ifBlank { "Sangam Member" }.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            conv.participantUids.filter { it != uid }.forEach { targetUid ->
                sendNotification(targetUid, uid, senderName, if (safeMedia == "call") "call" else "message", cleanText.take(120))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(convId: String, messageId: String): Result<Unit> {
        val docPath = "conversations/$convId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("conversations").document(convId).collection("messages").document(messageId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Notifications ---
    fun observeNotifications(): Flow<List<CloudNotification>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "users/$uid/notifications")
        )
    }

    suspend fun markNotificationSeen(notifId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid/notifications/$notifId"
        return try {
            db.collection("users").document(uid).collection("notifications").document(notifId)
                .update(mapOf("seen" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun sendNotification(
        targetUserId: String,
        fromUserId: String,
        fromName: String,
        kind: String,
        summary: String
    ) {
        if (targetUserId.isBlank() || targetUserId == fromUserId) return
        runCatching {
            val safeKind = kind.takeIf { it in listOf("like", "comment", "friend_request", "friend_accepted", "message", "call") } ?: "message"
            db.collection("users").document(targetUserId).collection("notifications").document()
                .set(
                    mapOf(
                        "targetUserId" to targetUserId,
                        "fromUserId" to fromUserId,
                        "fromName" to fromName.ifBlank { "Sangam Member" }.take(80),
                        "kind" to safeKind,
                        "summary" to summary.ifBlank { "New activity" }.take(300),
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
        }.onFailure { e ->
            handleFirestoreError(e, OperationType.CREATE, "users/$targetUserId/notifications")
        }
    }

    // --- Real-Time Serverless WebRTC Call Signaling (/callSessions & /candidates) ---
    fun observeCallSessions(): Flow<List<CloudCallSession>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("callSessions")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudCallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "callSessions")
        )
    }

    fun observeCallSession(callId: String): Flow<CloudCallSession?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("callSessions").document(callId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(CloudCallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreErrors(uid, OperationType.GET, "callSessions/$callId")
        )
    }

    fun observeIceCandidates(callId: String): Flow<List<CloudIceCandidate>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("callSessions").document(callId).collection("candidates")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CloudIceCandidate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardFirestoreErrors(uid, OperationType.LIST, "callSessions/$callId/candidates")
        )
    }

    suspend fun createCallSession(
        callId: String,
        convId: String,
        callerName: String,
        callerHandle: String?,
        calleeUid: String,
        calleeName: String,
        videoCall: Boolean,
        offerSdp: String
    ): Result<Unit> {
        val docPath = "callSessions/$callId"
        return try {
            val uid = requireUserId()
            require(calleeUid.isNotBlank() && calleeUid != uid) { "Select another signed-in user to call." }
            require(offerSdp.length in 10..25000) { "WebRTC offer SDP unavailable." }
            val payload = mapOf(
                "callId" to callId,
                "convId" to convId.take(128),
                "callerUid" to uid,
                "callerName" to callerName.trim().ifBlank { "Sangam Member" }.take(80),
                "callerHandle" to callerHandle?.trim()?.takeIf { it.isNotBlank() }?.take(40),
                "calleeUid" to calleeUid.take(128),
                "calleeName" to calleeName.trim().ifBlank { "Peer" }.take(80),
                "participantUids" to listOf(uid, calleeUid),
                "videoCall" to videoCall,
                "status" to "ringing",
                "offerSdp" to offerSdp.take(25000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("callSessions").document(callId).set(payload).await()
            sendNotification(
                targetUserId = calleeUid,
                fromUserId = uid,
                fromName = callerName,
                kind = "call",
                summary = if (videoCall) "Incoming live video call" else "Incoming live voice call"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun answerCallSession(callId: String, answerSdp: String): Result<Unit> {
        val docPath = "callSessions/$callId"
        return try {
            requireUserId()
            require(answerSdp.length in 10..25000) { "Invalid WebRTC answer SDP" }
            db.collection("callSessions").document(callId).update(
                mapOf(
                    "status" to "answered",
                    "answerSdp" to answerSdp.take(25000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun refreshCallOffer(callId: String, offerSdp: String): Result<Unit> {
        val docPath = "callSessions/$callId"
        return try {
            requireUserId()
            require(offerSdp.length in 10..25000) { "Invalid WebRTC re-offer SDP" }
            db.collection("callSessions").document(callId).update(
                mapOf(
                    "offerSdp" to offerSdp.take(25000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCallSessionStatus(callId: String, status: String): Result<Unit> {
        val docPath = "callSessions/$callId"
        return try {
            requireUserId()
            val safeStatus = status.takeIf { it in listOf("ended", "declined") } ?: "ended"
            db.collection("callSessions").document(callId).update(
                mapOf(
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addIceCandidate(
        callId: String,
        participantUids: List<String>,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String
    ): Result<Unit> {
        val docPath = "callSessions/$callId/candidates"
        return try {
            val uid = requireUserId()
            if (candidate.isBlank() || participantUids.size != 2 || uid !in participantUids) {
                return Result.success(Unit)
            }
            val ref = db.collection("callSessions").document(callId).collection("candidates").document()
            ref.set(
                mapOf(
                    "callId" to callId.take(128),
                    "fromUid" to uid,
                    "participantUids" to participantUids,
                    "sdpMid" to sdpMid.take(64),
                    "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 32),
                    "candidate" to candidate.take(2000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
