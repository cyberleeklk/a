package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AnimeTitle
import com.example.data.model.BillingRecord
import com.example.data.model.CoinLedgerEntry
import com.example.data.model.CreatorSubmission
import com.example.data.model.FeaturedSlide
import com.example.data.model.PlatformConfig
import com.example.data.model.PlaybackIssue
import com.example.data.model.RewardClaim
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchlistItem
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CloudRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in and verify your email before accessing cloud data.")

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    // --- User Profile ---
    suspend fun ensureUserProfile(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val user = auth.currentUser
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user?.displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "Death Legion Member"),
                    "email" to user?.email?.take(120),
                    "photoUrl" to user?.photoUrl?.toString()?.take(500),
                    "planTier" to "FREE",
                    "coinBalance" to 0L,
                    "notifyNewEpisodes" to true,
                    "notifyReleases" to true,
                    "autoplayNext" to true,
                    "preferredQuality" to "AUTO",
                    "preferredAudio" to "SUB",
                    "reducedMotion" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(userId, OperationType.GET, "users/$userId")

    suspend fun updatePreferences(
        displayName: String? = null,
        notifyNewEpisodes: Boolean? = null,
        notifyReleases: Boolean? = null,
        autoplayNext: Boolean? = null,
        preferredQuality: String? = null,
        preferredAudio: String? = null,
        reducedMotion: Boolean? = null,
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = buildMap<String, Any> {
                displayName?.trim()?.takeIf { it.isNotEmpty() }?.let { put("displayName", it.take(80)) }
                notifyNewEpisodes?.let { put("notifyNewEpisodes", it) }
                notifyReleases?.let { put("notifyReleases", it) }
                autoplayNext?.let { put("autoplayNext", it) }
                preferredQuality?.takeIf { it in QUALITY_OPTIONS }?.let { put("preferredQuality", it) }
                preferredAudio?.takeIf { it in AUDIO_OPTIONS }?.let { put("preferredAudio", it) }
                reducedMotion?.let { put("reducedMotion", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileV2(
        displayName: String? = null,
        username: String? = null,
        bio: String? = null,
        profileTheme: String? = null,
        accentHex: String? = null,
        favoriteGenres: List<String>? = null,
        privacyProfilePublic: Boolean? = null,
        privacyShowHistory: Boolean? = null,
        privacyShowFavorites: Boolean? = null,
        privacyAllowDms: Boolean? = null,
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = buildMap<String, Any> {
                displayName?.trim()?.takeIf { it.isNotEmpty() }?.let { put("displayName", it.take(80)) }
                username?.trim()?.let { put("username", it.take(24)) }
                bio?.trim()?.let { put("bio", it.take(300)) }
                profileTheme?.trim()?.takeIf { it.isNotEmpty() }?.let { put("profileTheme", it.take(40)) }
                accentHex?.trim()?.takeIf { it.matches(Regex("^#[0-9A-Fa-f]{6}$")) }?.let { put("accentHex", it.uppercase()) }
                favoriteGenres?.let { put("favoriteGenres", it.take(10)) }
                privacyProfilePublic?.let { put("privacyProfilePublic", it) }
                privacyShowHistory?.let { put("privacyShowHistory", it) }
                privacyShowFavorites?.let { put("privacyShowFavorites", it) }
                privacyAllowDms?.let { put("privacyAllowDms", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun applyOnboardingPreferences(
        favoriteAnimeIds: Set<Int>,
        favoriteGenres: Set<String>,
        preferredAudio: String?,
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = buildMap<String, Any> {
                if (favoriteAnimeIds.isNotEmpty()) put("favoriteAnimeIds", favoriteAnimeIds.map { it.toLong() }.take(30))
                if (favoriteGenres.isNotEmpty()) put("favoriteGenres", favoriteGenres.toList().take(12))
                preferredAudio?.takeIf { it in AUDIO_OPTIONS }?.let { put("preferredAudio", it) }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (updates.size > 1) {
                db.collection("users").document(uid).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Watchlist & Favorites ---
    fun observeWatchlist(userId: String): Flow<List<WatchlistItem>> =
        db.collection("users").document(userId).collection("watchlist")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(WatchlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(userId, OperationType.LIST, "users/$userId/watchlist")

    suspend fun toggleWatchlist(anime: AnimeTitle, currentlySaved: Boolean, favorite: Boolean = false): Result<Unit> {
        var path = "users/unknown/watchlist/${anime.id}"
        return try {
            val uid = requireUserId()
            val docId = anime.id.toString()
            path = "users/$uid/watchlist/$docId"
            val docRef = db.collection("users").document(uid).collection("watchlist").document(docId)
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "animeId" to anime.id.toLong(),
                    "title" to anime.title.take(200),
                    "nativeTitle" to anime.nativeTitle.take(200),
                    "coverUrl" to anime.coverUrl.take(500),
                    "bannerUrl" to anime.bannerUrl.take(500),
                    "genres" to anime.genres.take(8),
                    "format" to anime.format.take(40),
                    "releaseYear" to anime.seasonYear.toLong().coerceIn(0L, 2100L),
                    "episodeCount" to anime.episodes.toLong().coerceIn(0L, 5000L),
                    "score" to anime.score.toLong().coerceIn(0L, 100L),
                    "favorite" to favorite,
                    "addedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFavorite(animeId: Int, favorite: Boolean): Result<Unit> {
        var path = "users/unknown/watchlist/$animeId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/watchlist/$animeId"
            db.collection("users").document(uid).collection("watchlist").document(animeId.toString())
                .update(mapOf("favorite" to favorite, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Watch History / Continue Watching ---
    fun observeHistory(userId: String): Flow<List<WatchHistoryItem>> =
        db.collection("users").document(userId).collection("history")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(WatchHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(userId, OperationType.LIST, "users/$userId/history")

    suspend fun savePlaybackProgress(
        animeId: Int,
        title: String,
        coverUrl: String,
        episodeNumber: Int,
        episodeTitle: String,
        streamUrl: String,
        positionMs: Long,
        durationMs: Long,
    ): Result<Unit> {
        var path = "users/unknown/history/$animeId"
        return try {
            val uid = requireUserId()
            val safeId = animeId.coerceAtLeast(1)
            path = "users/$uid/history/$safeId"
            val docRef = db.collection("users").document(uid).collection("history").document(safeId.toString())
            val existing = docRef.get().await()
            val completed = durationMs > 0L && positionMs >= (durationMs * 0.92f).toLong()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to title.take(200),
                        "coverUrl" to coverUrl.take(500),
                        "episodeNumber" to episodeNumber.coerceIn(1, 5000).toLong(),
                        "episodeTitle" to episodeTitle.take(200),
                        "streamUrl" to streamUrl.take(1000),
                        "positionMs" to positionMs.coerceIn(0L, 36_000_000L),
                        "durationMs" to durationMs.coerceIn(0L, 36_000_000L),
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "animeId" to safeId.toLong(),
                        "title" to title.take(200),
                        "coverUrl" to coverUrl.take(500),
                        "episodeNumber" to episodeNumber.coerceIn(1, 5000).toLong(),
                        "episodeTitle" to episodeTitle.take(200),
                        "streamUrl" to streamUrl.take(1000),
                        "positionMs" to positionMs.coerceIn(0L, 36_000_000L),
                        "durationMs" to durationMs.coerceIn(0L, 36_000_000L),
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- DEATH COINS Ledger (Server-authoritative read) & Reward Claims (PENDING) ---
    fun observeCoinLedger(userId: String): Flow<List<CoinLedgerEntry>> =
        db.collection("users").document(userId).collection("coinLedger")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(CoinLedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(userId, OperationType.LIST, "users/$userId/coinLedger")

    fun observeRewardClaims(userId: String): Flow<List<RewardClaim>> =
        db.collection("users").document(userId).collection("rewardClaims")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(RewardClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(userId, OperationType.LIST, "users/$userId/rewardClaims")

    suspend fun submitRewardClaim(
        claimType: String,
        requestedAmount: Long,
        description: String,
        rewardKey: String? = null,
    ): Result<Unit> {
        var path = "users/unknown/rewardClaims"
        return try {
            val uid = requireUserId()
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val effectiveKey = (rewardKey ?: "${claimType.lowercase()}_$today").replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
            val claimDocId = "${claimType.lowercase()}_${effectiveKey}".take(120)
            path = "users/$uid/rewardClaims/$claimDocId"
            val docRef = db.collection("users").document(uid).collection("rewardClaims").document(claimDocId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("This reward request has already been submitted."))
            }
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "claimType" to claimType,
                    "rewardKey" to effectiveKey,
                    "requestedAmount" to requestedAmount.coerceIn(0L, 5000L),
                    "description" to description.take(200),
                    "status" to "PENDING",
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

    // --- Billing Records (Read-only server-verified receipts) ---
    fun observeBillingRecords(userId: String): Flow<List<BillingRecord>> =
        db.collection("users").document(userId).collection("billingRecords")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap -> snap.toObjects(BillingRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catchLog(userId, OperationType.LIST, "users/$userId/billingRecords")

    // --- Featured Hero Carousel (Backend-driven) ---
    fun observeFeaturedSlides(): Flow<List<FeaturedSlide>> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        emitAll(
            db.collection("featuredSlides")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeaturedSlide::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.enabled }
                }
                .catchLog(uid, OperationType.LIST, "featuredSlides"),
        )
    }

    suspend fun saveFeaturedSlide(slide: FeaturedSlide): Result<Unit> {
        val docId = slide.id.ifBlank { "slide_${slide.animeId}" }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val path = "featuredSlides/$docId"
        return try {
            requireUserId()
            val payload = mapOf(
                "animeId" to slide.animeId.coerceAtLeast(1L),
                "title" to slide.title.take(200).ifBlank { "Featured Anime" },
                "nativeTitle" to slide.nativeTitle.take(200),
                "synopsis" to slide.synopsis.take(600),
                "bannerUrl" to slide.bannerUrl.take(600),
                "genres" to slide.genres.take(6),
                "releaseYear" to slide.releaseYear.coerceIn(0L, 2100L),
                "score" to slide.score.coerceIn(0L, 100L),
                "featuredLabel" to slide.featuredLabel.take(40),
                "sortOrder" to slide.sortOrder.coerceIn(0L, 100L),
                "enabled" to slide.enabled,
                "authorizedStreamUrl" to slide.authorizedStreamUrl.take(1000),
                "streamLicenseLabel" to slide.streamLicenseLabel.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("featuredSlides").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Creator Studio Submissions (Strict owner scoping) ---
    fun observeMyCreatorSubmissions(userId: String): Flow<List<CreatorSubmission>> =
        db.collection("creatorSubmissions")
            .whereEqualTo("creatorId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(CreatorSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catchLog(userId, OperationType.LIST, "creatorSubmissions")

    fun observeAllCreatorSubmissionsForAdmin(): Flow<List<CreatorSubmission>> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        emitAll(
            db.collection("creatorSubmissions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CreatorSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catchLog(uid, OperationType.LIST, "creatorSubmissions"),
        )
    }

    suspend fun createCreatorSubmission(
        title: String,
        description: String,
        contentType: String,
        genre: String,
        language: String,
        seasonNumber: Int,
        episodeNumber: Int,
        videoUrl: String,
        localVideoUri: String = "",
        thumbnailUrl: String,
        subtitleLabel: String = "",
        subtitleUri: String = "",
        tags: List<String> = emptyList(),
        rightsDeclaration: String,
        rightsConfirmed: Boolean,
        asDraft: Boolean = false,
    ): Result<Unit> {
        var path = "creatorSubmissions"
        return try {
            val uid = requireUserId()
            require(rightsConfirmed) { "Confirm you own or have permission to share this content." }
            require(title.trim().length in 2..160) { "Title must be 2–160 characters." }
            val trimmedVideo = videoUrl.trim()
            if (trimmedVideo.isNotEmpty() && !trimmedVideo.startsWith("https://")) {
                return Result.failure(IllegalArgumentException("Video URL must use HTTPS."))
            }
            val docRef = db.collection("creatorSubmissions").document()
            path = docRef.path
            val creatorName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Creator").take(80)
            val status = if (asDraft) "DRAFT" else "UNDER_REVIEW"
            val stage = if (asDraft) "DRAFT" else "MODERATION_REVIEW"
            val payload = mapOf(
                "creatorId" to uid,
                "creatorName" to creatorName,
                "title" to title.trim().take(160),
                "description" to description.trim().ifBlank { "Creator-submitted original media." }.take(1200),
                "contentType" to contentType,
                "genre" to genre.take(40),
                "language" to language.take(40),
                "seasonNumber" to seasonNumber.coerceIn(1, 50).toLong(),
                "episodeNumber" to episodeNumber.coerceIn(1, 1000).toLong(),
                "videoUrl" to trimmedVideo.take(1000),
                "localVideoUri" to localVideoUri.trim().take(600),
                "thumbnailUrl" to thumbnailUrl.trim().take(600),
                "subtitleLabel" to subtitleLabel.trim().take(80),
                "subtitleUri" to subtitleUri.trim().take(600),
                "tags" to tags.map { it.trim().take(32) }.filter { it.isNotEmpty() }.distinct().take(10),
                "rightsDeclaration" to rightsDeclaration.trim().ifBlank { "Creator declares full ownership/authorization." }.take(500),
                "rightsConfirmed" to true,
                "status" to status,
                "processingStage" to stage,
                "moderationNotes" to "",
                "viewsCount" to 0L,
                "estimatedRevenueCents" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCreatorSubmission(
        submissionId: String,
        title: String,
        description: String,
        contentType: String,
        genre: String,
        language: String,
        seasonNumber: Int,
        episodeNumber: Int,
        videoUrl: String,
        localVideoUri: String = "",
        thumbnailUrl: String,
        subtitleLabel: String = "",
        subtitleUri: String = "",
        tags: List<String> = emptyList(),
        rightsDeclaration: String,
        submitForReview: Boolean,
    ): Result<Unit> {
        val path = "creatorSubmissions/$submissionId"
        return try {
            requireUserId()
            require(title.trim().length in 2..160) { "Title must be 2–160 characters." }
            val trimmedVideo = videoUrl.trim()
            if (trimmedVideo.isNotEmpty() && !trimmedVideo.startsWith("https://")) {
                return Result.failure(IllegalArgumentException("Video URL must use HTTPS."))
            }
            val status = if (submitForReview) "UNDER_REVIEW" else "DRAFT"
            val stage = if (submitForReview) "MODERATION_REVIEW" else "DRAFT"
            db.collection("creatorSubmissions").document(submissionId).update(
                mapOf(
                    "title" to title.trim().take(160),
                    "description" to description.trim().ifBlank { "Creator-submitted original media." }.take(1200),
                    "contentType" to contentType,
                    "genre" to genre.take(40),
                    "language" to language.take(40),
                    "seasonNumber" to seasonNumber.coerceIn(1, 50).toLong(),
                    "episodeNumber" to episodeNumber.coerceIn(1, 1000).toLong(),
                    "videoUrl" to trimmedVideo.take(1000),
                    "localVideoUri" to localVideoUri.trim().take(600),
                    "thumbnailUrl" to thumbnailUrl.trim().take(600),
                    "subtitleLabel" to subtitleLabel.trim().take(80),
                    "subtitleUri" to subtitleUri.trim().take(600),
                    "tags" to tags.map { it.trim().take(32) }.filter { it.isNotEmpty() }.distinct().take(10),
                    "rightsDeclaration" to rightsDeclaration.trim().ifBlank { "Creator declares full ownership/authorization." }.take(500),
                    "status" to status,
                    "processingStage" to stage,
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

    suspend fun deleteCreatorSubmission(submissionId: String): Result<Unit> {
        val path = "creatorSubmissions/$submissionId"
        return try {
            requireUserId()
            db.collection("creatorSubmissions").document(submissionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewSubmission(
        submissionId: String,
        newStatus: String,
        moderationNotes: String = "",
    ): Result<Unit> {
        val path = "creatorSubmissions/$submissionId"
        return try {
            requireUserId()
            require(newStatus in setOf("APPROVED", "REJECTED", "UNDER_REVIEW"))
            val stage = when (newStatus) {
                "APPROVED" -> "PUBLISHED"
                "REJECTED" -> "CHANGES_REQUESTED"
                else -> "MODERATION_REVIEW"
            }
            db.collection("creatorSubmissions").document(submissionId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "processingStage" to stage,
                        "moderationNotes" to moderationNotes.trim().take(600),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Platform Config (Monetization Rates) ---
    fun observePlatformConfig(): Flow<PlatformConfig> = flow {
        val uid = auth.currentUser?.uid ?: return@flow
        emitAll(
            db.collection("platformConfig").document("monetization")
                .snapshots()
                .map { snap ->
                    snap.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformConfig()
                }
                .catchLog(uid, OperationType.GET, "platformConfig/monetization"),
        )
    }

    suspend fun adminUpdatePlatformConfig(config: PlatformConfig): Result<Unit> {
        val path = "platformConfig/monetization"
        return try {
            requireUserId()
            db.collection("platformConfig").document("monetization")
                .set(
                    mapOf(
                        "premiumMonthlyLkr" to config.premiumMonthlyLkr.coerceIn(0L, 1_000_000L),
                        "ultimateMonthlyLkr" to config.ultimateMonthlyLkr.coerceIn(0L, 1_000_000L),
                        "premiumMonthlyUsdCents" to config.premiumMonthlyUsdCents.coerceIn(0L, 100_000L),
                        "ultimateMonthlyUsdCents" to config.ultimateMonthlyUsdCents.coerceIn(0L, 100_000L),
                        "creatorRevenueSharePct" to config.creatorRevenueSharePct.coerceIn(0L, 100L),
                        "dailyCheckinCoins" to config.dailyCheckinCoins.coerceIn(0L, 1000L),
                        "rewardedAdCoins" to config.rewardedAdCoins.coerceIn(0L, 1000L),
                        "dailyRewardAdLimit" to config.dailyRewardAdLimit.coerceIn(0L, 50L),
                        "prerollAdsEnabled" to config.prerollAdsEnabled,
                        "nativeAdsEnabled" to config.nativeAdsEnabled,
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

    // --- Playback / Copyright Reports ---
    suspend fun submitPlaybackIssue(
        animeId: Int,
        title: String,
        category: String,
        details: String,
    ): Result<Unit> {
        var path = "users/unknown/playbackIssues"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("playbackIssues").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "animeId" to animeId.coerceAtLeast(0).toLong(),
                    "title" to title.take(200),
                    "category" to category,
                    "details" to details.trim().ifBlank { "No additional details provided." }.take(1000),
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

    private fun <T> Flow<T>.catchLog(expectedUid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "hexaponnaya@gmail.com"
        private val QUALITY_OPTIONS = setOf("AUTO", "1080P", "720P", "480P")
        private val AUDIO_OPTIONS = setOf("SUB", "DUB")
    }
}
