package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AchievementBadge
import com.example.data.model.AnimeCollection
import com.example.data.model.AnimeReview
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.CoinShopItem
import com.example.data.model.CommunityComment
import com.example.data.model.CommunityPost
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.ProfileGalleryEntry
import com.example.data.model.PublicProfile
import com.example.data.model.SubtitleSubmission
import com.example.data.model.UserBlock
import com.example.data.model.UserInventoryItem
import com.example.data.model.UserNotification
import com.example.data.model.UserReport
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for V3/V5/V6 social, community, live chat, direct messaging,
 * reviews, notifications, moderation, captions submissions, shop, inventory,
 * collections, achievements, and profile gallery features.
 */
class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in and verify your email first.")

    private fun currentDisplayName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "Death Legion Member"

    // --- Public Profiles (No email/PII exposed) ---
    suspend fun syncPublicProfile(
        displayName: String,
        username: String,
        bio: String,
        photoUrl: String,
        bannerUrl: String,
        profileTheme: String,
        accentHex: String,
        avatarFrame: String,
        chatBubbleStyle: String,
        favoriteGenres: List<String>,
        equippedBadgeIds: List<String>,
        profilePublic: Boolean,
        allowDms: Boolean,
    ): Result<Unit> {
        var path = "publicProfiles/unknown"
        return try {
            val uid = requireUid()
            path = "publicProfiles/$uid"
            val cleanUser = username.trim().take(24)
            val payload = mapOf(
                "userId" to uid,
                "username" to cleanUser,
                "usernameLower" to cleanUser.lowercase(),
                "displayName" to displayName.trim().ifBlank { currentDisplayName() }.take(80),
                "bio" to bio.trim().take(300),
                "photoUrl" to photoUrl.take(500),
                "bannerUrl" to bannerUrl.take(500),
                "profileTheme" to profileTheme.ifBlank { "obsidian" }.take(40),
                "accentHex" to accentHex.ifBlank { "#FF6B2B" }.take(9),
                "avatarFrame" to avatarFrame.ifBlank { "none" }.take(40),
                "chatBubbleStyle" to chatBubbleStyle.ifBlank { "glass" }.take(40),
                "favoriteGenres" to favoriteGenres.take(10),
                "equippedBadgeIds" to equippedBadgeIds.take(6),
                "profilePublic" to profilePublic,
                "allowDms" to allowDms,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("publicProfiles").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observePublicProfile(userId: String): Flow<PublicProfile?> =
        db.collection("publicProfiles").document(userId)
            .snapshots()
            .map { it.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.GET, "publicProfiles/$userId")

    suspend fun searchPublicProfiles(query: String): Result<List<PublicProfile>> {
        return try {
            requireUid()
            val q = query.trim().lowercase()
            val snap = db.collection("publicProfiles")
                .whereEqualTo("profilePublic", true)
                .limit(50)
                .get()
                .await()
            val all = snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val filtered = if (q.isEmpty()) all else all.filter {
                it.usernameLower.contains(q) || it.displayName.lowercase().contains(q)
            }
            Result.success(filtered)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "publicProfiles")
            Result.failure(e)
        }
    }

    // --- Community Posts & Comments ---
    fun observeCommunityPosts(animeId: Long? = null): Flow<List<CommunityPost>> {
        val base = db.collection("communityPosts")
            .whereEqualTo("moderationStatus", "ACTIVE")
        val query = if (animeId != null && animeId > 0L) {
            base.whereEqualTo("animeId", animeId)
        } else {
            base
        }
        return query.limit(60)
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<CommunityPost> { it.pinned }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .catchLog(OperationType.LIST, "communityPosts")
    }

    suspend fun createCommunityPost(
        title: String,
        body: String,
        postType: String,
        animeId: Long = 0L,
        animeTitle: String = "",
        spoiler: Boolean = false,
        pollOptions: List<String> = emptyList(),
        authorUsername: String = "",
    ): Result<Unit> {
        var path = "communityPosts"
        return try {
            val uid = requireUid()
            require(title.trim().length in 2..140) { "Post title must be 2–140 characters." }
            require(body.trim().length in 2..2000) { "Post body must be 2–2000 characters." }
            val ref = db.collection("communityPosts").document()
            path = ref.path
            ref.set(
                mapOf(
                    "authorId" to uid,
                    "authorName" to currentDisplayName(),
                    "authorUsername" to authorUsername.trim().take(24),
                    "authorAvatarUrl" to (auth.currentUser?.photoUrl?.toString().orEmpty()).take(500),
                    "animeId" to animeId.coerceAtLeast(0L),
                    "animeTitle" to animeTitle.take(160),
                    "postType" to postType,
                    "title" to title.trim().take(140),
                    "body" to body.trim().take(2000),
                    "spoiler" to spoiler,
                    "pollOptions" to pollOptions.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(6),
                    "likeCount" to 0L,
                    "commentCount" to 0L,
                    "pinned" to false,
                    "moderationStatus" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityPost(postId: String): Result<Unit> {
        val path = "communityPosts/$postId"
        return try {
            requireUid()
            db.collection("communityPosts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeComments(postId: String): Flow<List<CommunityComment>> =
        db.collection("communityPosts").document(postId).collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { it.toObjects(CommunityComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "communityPosts/$postId/comments")

    suspend fun addComment(
        postId: String,
        body: String,
        spoiler: Boolean = false,
        authorUsername: String = "",
    ): Result<Unit> {
        val path = "communityPosts/$postId/comments"
        return try {
            val uid = requireUid()
            require(body.trim().length in 1..1000) { "Comment cannot be empty." }
            db.collection("communityPosts").document(postId).collection("comments").add(
                mapOf(
                    "postId" to postId,
                    "authorId" to uid,
                    "authorName" to currentDisplayName(),
                    "authorUsername" to authorUsername.trim().take(24),
                    "body" to body.trim().take(1000),
                    "spoiler" to spoiler,
                    "likeCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Real-Time Chat Rooms (Anime / Episode / General / Group) ---
    fun observeChatRooms(): Flow<List<ChatRoom>> =
        db.collection("chatRooms")
            .whereEqualTo("active", true)
            .limit(40)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catchLog(OperationType.LIST, "chatRooms")

    suspend fun createChatRoom(
        name: String,
        description: String,
        roomType: String = "ANIME",
        animeId: Long = 0L,
        episodeNumber: Long = 0L,
        coverUrl: String = "",
        spoilerProtected: Boolean = false,
    ): Result<String> {
        var path = "chatRooms"
        return try {
            val uid = requireUid()
            require(name.trim().length in 2..80) { "Room name must be 2–80 characters." }
            val ref = db.collection("chatRooms").document()
            path = ref.path
            ref.set(
                mapOf(
                    "roomType" to roomType,
                    "animeId" to animeId.coerceAtLeast(0L),
                    "episodeNumber" to episodeNumber.coerceIn(0L, 5000L),
                    "name" to name.trim().take(80),
                    "description" to description.trim().take(280),
                    "coverUrl" to coverUrl.take(500),
                    "createdBy" to uid,
                    "memberCount" to 1L,
                    "spoilerProtected" to spoilerProtected,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeRoomMessages(roomId: String): Flow<List<ChatMessage>> =
        db.collection("chatRooms").document(roomId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(120)
            .snapshots()
            .map { it.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "chatRooms/$roomId/messages")

    suspend fun sendRoomMessage(
        roomId: String,
        body: String,
        spoiler: Boolean = false,
        replyToId: String = "",
        replyToPreview: String = "",
        senderUsername: String = "",
    ): Result<Unit> {
        val path = "chatRooms/$roomId/messages"
        return try {
            val uid = requireUid()
            require(body.trim().isNotEmpty() && body.length <= 1000) { "Message must be 1–1000 characters." }
            db.collection("chatRooms").document(roomId).collection("messages").add(
                mapOf(
                    "roomId" to roomId,
                    "senderId" to uid,
                    "senderName" to currentDisplayName(),
                    "senderUsername" to senderUsername.trim().take(24),
                    "body" to body.trim().take(1000),
                    "spoiler" to spoiler,
                    "replyToId" to replyToId.take(128),
                    "replyToPreview" to replyToPreview.take(120),
                    "reactions" to emptyMap<String, Long>(),
                    "pinned" to false,
                    "edited" to false,
                    "deleted" to false,
                    "moderationStatus" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnRoomMessage(roomId: String, messageId: String): Result<Unit> {
        val path = "chatRooms/$roomId/messages/$messageId"
        return try {
            requireUid()
            db.collection("chatRooms").document(roomId).collection("messages").document(messageId)
                .update(
                    mapOf(
                        "body" to "[Message deleted]",
                        "deleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Direct Messages & Moderated Group Conversations ---
    fun observeMyConversations(userId: String): Flow<List<Conversation>> =
        db.collection("conversations")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catchLog(OperationType.LIST, "conversations")

    suspend fun createOrGetDirectConversation(
        targetUid: String,
        targetName: String,
    ): Result<String> {
        var path = "conversations"
        return try {
            val uid = requireUid()
            require(targetUid.isNotBlank() && targetUid != uid) { "Select another member to message." }
            val pair = listOf(uid, targetUid).sorted()
            val deterministicId = "dm_${pair[0]}_${pair[1]}".take(120)
            path = "conversations/$deterministicId"
            val ref = db.collection("conversations").document(deterministicId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "conversationType" to "DIRECT",
                        "title" to "",
                        "memberUids" to pair,
                        "memberNames" to mapOf(uid to currentDisplayName(), targetUid to targetName.take(80)),
                        "lastMessagePreview" to "",
                        "lastSenderId" to "",
                        "requestPendingFor" to listOf(targetUid),
                        "mutedBy" to emptyList<String>(),
                        "archivedBy" to emptyList<String>(),
                        "unreadCountByUid" to mapOf(uid to 0L, targetUid to 0L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(deterministicId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeDirectMessages(conversationId: String): Flow<List<DirectMessage>> =
        db.collection("conversations").document(conversationId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(120)
            .snapshots()
            .map { it.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "conversations/$conversationId/messages")

    suspend fun sendDirectMessage(
        conversationId: String,
        body: String,
        replyToId: String = "",
        replyToPreview: String = "",
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages"
        return try {
            val uid = requireUid()
            require(body.trim().isNotEmpty() && body.length <= 1500) { "Message must be 1–1500 characters." }
            val convRef = db.collection("conversations").document(conversationId)
            convRef.collection("messages").add(
                mapOf(
                    "conversationId" to conversationId,
                    "senderId" to uid,
                    "senderName" to currentDisplayName(),
                    "body" to body.trim().take(1500),
                    "replyToId" to replyToId.take(128),
                    "replyToPreview" to replyToPreview.take(120),
                    "reactions" to emptyMap<String, Long>(),
                    "edited" to false,
                    "deleted" to false,
                    "readBy" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            runCatching {
                convRef.update(
                    mapOf(
                        "lastMessagePreview" to body.trim().take(120),
                        "lastSenderId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Anime Reviews ---
    fun observeAnimeReviews(animeId: Long): Flow<List<AnimeReview>> =
        db.collection("animeReviews")
            .whereEqualTo("animeId", animeId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AnimeReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catchLog(OperationType.LIST, "animeReviews")

    suspend fun submitAnimeReview(
        animeId: Long,
        animeTitle: String,
        rating: Int,
        headline: String,
        body: String,
        spoiler: Boolean,
        verifiedViewer: Boolean,
    ): Result<Unit> {
        var path = "animeReviews"
        return try {
            val uid = requireUid()
            require(rating in 1..10)
            require(body.trim().length in 5..2000) { "Write at least 5 characters for your review." }
            val docId = "rev_${animeId}_$uid".take(120)
            path = "animeReviews/$docId"
            db.collection("animeReviews").document(docId).set(
                mapOf(
                    "animeId" to animeId,
                    "animeTitle" to animeTitle.take(160),
                    "authorId" to uid,
                    "authorName" to currentDisplayName(),
                    "rating" to rating.toLong(),
                    "headline" to headline.trim().ifBlank { "$rating/10 Review" }.take(120),
                    "body" to body.trim().take(2000),
                    "spoiler" to spoiler,
                    "verifiedViewer" to verifiedViewer,
                    "helpfulCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Notifications ---
    fun observeNotifications(userId: String): Flow<List<UserNotification>> =
        db.collection("users").document(userId).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { it.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "users/$userId/notifications")

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/unknown/notifications/$notificationId"
        return try {
            val uid = requireUid()
            path = "users/$uid/notifications/$notificationId"
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Blocks & Reports ---
    fun observeBlockedUsers(userId: String): Flow<List<UserBlock>> =
        db.collection("users").document(userId).collection("blocks")
            .snapshots()
            .map { it.toObjects(UserBlock::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "users/$userId/blocks")

    suspend fun blockUser(blockedUid: String, blockedName: String): Result<Unit> {
        var path = "users/unknown/blocks/$blockedUid"
        return try {
            val uid = requireUid()
            path = "users/$uid/blocks/$blockedUid"
            db.collection("users").document(uid).collection("blocks").document(blockedUid).set(
                mapOf(
                    "userId" to uid,
                    "blockedUid" to blockedUid,
                    "blockedName" to blockedName.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        var path = "users/unknown/blocks/$blockedUid"
        return try {
            val uid = requireUid()
            path = "users/$uid/blocks/$blockedUid"
            db.collection("users").document(uid).collection("blocks").document(blockedUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetAuthorId: String,
        reason: String,
        details: String,
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUid()
            val ref = db.collection("reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "targetAuthorId" to targetAuthorId.take(128),
                    "reason" to reason.take(120),
                    "details" to details.trim().take(800),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeReportsForAdmin(): Flow<List<UserReport>> =
        db.collection("reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .snapshots()
            .map { it.toObjects(UserReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "reports")

    // --- Subtitle Contributions ---
    fun observeSubtitleSubmissionsForAdmin(): Flow<List<SubtitleSubmission>> =
        db.collection("subtitleSubmissions")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .snapshots()
            .map { it.toObjects(SubtitleSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "subtitleSubmissions")

    suspend fun submitSubtitleContribution(
        animeId: Long,
        animeTitle: String,
        episodeNumber: Int,
        languageCode: String,
        languageLabel: String,
        format: String,
        cueCount: Int,
        contentPreview: String,
        rightsConfirmed: Boolean,
    ): Result<Unit> {
        var path = "subtitleSubmissions"
        return try {
            val uid = requireUid()
            require(rightsConfirmed) { "Confirm you hold translation rights or permission." }
            require(cueCount > 0) { "Subtitle file must contain at least one valid cue." }
            val ref = db.collection("subtitleSubmissions").document()
            path = ref.path
            ref.set(
                mapOf(
                    "submitterId" to uid,
                    "submitterName" to currentDisplayName(),
                    "animeId" to animeId,
                    "animeTitle" to animeTitle.take(160),
                    "episodeNumber" to episodeNumber.coerceIn(1, 5000).toLong(),
                    "languageCode" to languageCode.take(10),
                    "languageLabel" to languageLabel.take(60),
                    "format" to format.take(10),
                    "cueCount" to cueCount.toLong(),
                    "contentPreview" to contentPreview.take(1000),
                    "rightsConfirmed" to true,
                    "status" to "PENDING_REVIEW",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Coin Shop, Inventory, Collections, Achievements, Gallery ---
    fun observeShopCatalog(): Flow<List<CoinShopItem>> =
        db.collection("coinShopItems")
            .whereEqualTo("enabled", true)
            .snapshots()
            .map { it.toObjects(CoinShopItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "coinShopItems")

    fun observeInventory(userId: String): Flow<List<UserInventoryItem>> =
        db.collection("users").document(userId).collection("inventory")
            .snapshots()
            .map { it.toObjects(UserInventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "users/$userId/inventory")

    suspend fun toggleEquipInventoryItem(itemId: String, equipped: Boolean): Result<Unit> {
        var path = "users/unknown/inventory/$itemId"
        return try {
            val uid = requireUid()
            path = "users/$uid/inventory/$itemId"
            db.collection("users").document(uid).collection("inventory").document(itemId)
                .update(mapOf("equipped" to equipped)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeCollections(userId: String): Flow<List<AnimeCollection>> =
        db.collection("users").document(userId).collection("collections")
            .snapshots()
            .map { snap ->
                snap.toObjects(AnimeCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catchLog(OperationType.LIST, "users/$userId/collections")

    suspend fun createCollection(
        name: String,
        collectionType: String = "CUSTOM",
        description: String = "",
        publicVisible: Boolean = true,
    ): Result<Unit> {
        var path = "users/unknown/collections"
        return try {
            val uid = requireUid()
            require(name.trim().length in 2..60) { "Collection name must be 2–60 characters." }
            val ref = db.collection("users").document(uid).collection("collections").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim().take(60),
                    "collectionType" to collectionType,
                    "description" to description.trim().take(240),
                    "itemCount" to 0L,
                    "publicVisible" to publicVisible,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeAchievements(userId: String): Flow<List<AchievementBadge>> =
        db.collection("users").document(userId).collection("achievements")
            .snapshots()
            .map { it.toObjects(AchievementBadge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "users/$userId/achievements")

    fun observeGallery(userId: String): Flow<List<ProfileGalleryEntry>> =
        db.collection("users").document(userId).collection("gallery")
            .snapshots()
            .map { it.toObjects(ProfileGalleryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(OperationType.LIST, "users/$userId/gallery")

    suspend fun addGalleryMetadataEntry(slotType: String, caption: String): Result<Unit> {
        var path = "users/unknown/gallery"
        return try {
            val uid = requireUid()
            val ref = db.collection("users").document(uid).collection("gallery").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "slotType" to slotType,
                    "imageUrl" to "",
                    "caption" to caption.trim().take(120),
                    "moderationStatus" to "PENDING_STORAGE",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun <T> Flow<T>.catchLog(op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser != null) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }
}
