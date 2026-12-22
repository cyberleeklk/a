package com.example.data.repository

import com.example.data.model.AnimeCommunity
import com.example.data.model.MembershipStatusRecord
import com.example.data.model.OnboardingQuestionnaireState
import com.example.data.model.PostReactionType
import com.example.data.model.SavedPostRecord
import com.example.data.model.UserFollowRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository extending Death Anime with V17 social reactions, follows,
 * saved posts, communities, polls, onboarding survey storage, membership status,
 * and moderation appeals. Zero fabricated engagement counts or fake trial grants.
 */
class SocialV17Repository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in first.")

    private fun displayName(): String =
        auth.currentUser?.displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "Member"

    // --- Post Reactions (1 per user per post, toggleable/removable) ---
    fun observeMyReactions(postId: String): Flow<Map<String, Int>> =
        db.collection("communityPosts").document(postId).collection("reactions")
            .snapshots()
            .map { snap ->
                val counts = mutableMapOf<String, Int>()
                for (doc in snap.documents) {
                    val key = doc.getString("reaction") ?: continue
                    counts[key] = (counts[key] ?: 0) + 1
                }
                counts.toMap()
            }
            .catch { emit(emptyMap()) }

    suspend fun toggleReaction(postId: String, type: PostReactionType): Result<String?> = try {
        val uid = requireUid()
        val ref = db.collection("communityPosts").document(postId).collection("reactions").document(uid)
        val snap = ref.get().await()
        if (snap.exists() && snap.getString("reaction") == type.key) {
            ref.delete().await()
            Result.success(null)
        } else {
            ref.set(
                mapOf(
                    "postId" to postId,
                    "userId" to uid,
                    "reaction" to type.key,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(type.key)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Poll Votes (1 per user per post) ---
    suspend fun votePoll(postId: String, optionIndex: Int): Result<Unit> = try {
        val uid = requireUid()
        db.collection("communityPosts").document(postId).collection("pollVotes").document(uid).set(
            mapOf(
                "postId" to postId,
                "userId" to uid,
                "optionIndex" to optionIndex.toLong(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Saved Posts ---
    fun observeSavedPosts(userId: String): Flow<List<SavedPostRecord>> =
        db.collection("users").document(userId).collection("savedPosts")
            .snapshots()
            .map { it.toObjects(SavedPostRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }

    suspend fun toggleSavePost(postId: String, title: String, currentlySaved: Boolean): Result<Boolean> = try {
        val uid = requireUid()
        val ref = db.collection("users").document(uid).collection("savedPosts").document(postId)
        if (currentlySaved) {
            ref.delete().await()
            Result.success(false)
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "postId" to postId,
                    "title" to title.take(140),
                    "savedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Social Graph (Following / Unfollowing) ---
    fun observeFollowing(userId: String): Flow<List<UserFollowRecord>> =
        db.collection("users").document(userId).collection("following")
            .snapshots()
            .map { it.toObjects(UserFollowRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }

    suspend fun toggleFollow(targetUid: String, targetName: String, currentlyFollowing: Boolean): Result<Boolean> = try {
        val uid = requireUid()
        require(targetUid != uid) { "You can't follow yourself." }
        val ref = db.collection("users").document(uid).collection("following").document(targetUid)
        if (currentlyFollowing) {
            ref.delete().await()
            Result.success(false)
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "targetUid" to targetUid,
                    "targetName" to targetName.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(true)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Anime Communities & Groups ---
    fun observeCommunities(): Flow<List<AnimeCommunity>> =
        db.collection("communities")
            .limit(50)
            .snapshots()
            .map { snap ->
                snap.toObjects(AnimeCommunity::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }

    suspend fun createCommunity(
        name: String,
        description: String,
        category: String,
        rules: String,
        requiresApproval: Boolean,
    ): Result<String> = try {
        val uid = requireUid()
        require(name.trim().length in 3..60) { "Community name must be 3–60 characters." }
        val ref = db.collection("communities").document()
        ref.set(
            mapOf(
                "name" to name.trim().take(60),
                "description" to description.trim().take(400),
                "category" to category.ifBlank { "General" }.take(40),
                "rules" to rules.trim().take(800),
                "ownerUid" to uid,
                "ownerName" to displayName(),
                "memberCount" to 1L,
                "requiresApproval" to requiresApproval,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        ref.collection("members").document(uid).set(
            mapOf(
                "communityId" to ref.id,
                "userId" to uid,
                "displayName" to displayName(),
                "role" to "OWNER",
                "status" to "ACTIVE",
                "joinedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun joinCommunity(community: AnimeCommunity): Result<Unit> = try {
        val uid = requireUid()
        val status = if (community.requiresApproval) "PENDING" else "ACTIVE"
        db.collection("communities").document(community.id)
            .collection("members").document(uid).set(
                mapOf(
                    "communityId" to community.id,
                    "userId" to uid,
                    "displayName" to displayName(),
                    "role" to "MEMBER",
                    "status" to status,
                    "joinedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun leaveCommunity(communityId: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection("communities").document(communityId)
            .collection("members").document(uid).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Onboarding Questionnaire Sync ---
    suspend fun saveOnboardingSurvey(state: OnboardingQuestionnaireState): Result<Unit> = try {
        val uid = requireUid()
        db.collection("users").document(uid).collection("preferences").document("onboarding").set(
            mapOf(
                "userId" to uid,
                "genres" to state.genres.toList().take(15),
                "preferredFormat" to state.preferredFormat.take(40),
                "priorities" to state.priorities.toList().take(6),
                "watchingLanguages" to state.watchingLanguages.toList().take(8),
                "favoriteAnimeIds" to state.favoriteAnimeIds.map { it.toLong() }.take(30),
                "favoriteCharacters" to state.favoriteCharacters.trim().take(300),
                "watchFrequency" to state.watchFrequency.take(40),
                "recommendationStyle" to state.recommendationStyle.take(40),
                "hideSpoilersByDefault" to state.hideSpoilersByDefault,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- Membership & Trial Status (read-only from client; never grants entitlements locally) ---
    fun observeMembershipStatus(userId: String): Flow<MembershipStatusRecord?> =
        db.collection("users").document(userId).collection("membership").document("current")
            .snapshots()
            .map { it.toObject(MembershipStatusRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(null) }

    // --- Moderation Appeals ---
    suspend fun submitAppeal(referenceId: String, reason: String): Result<Unit> = try {
        val uid = requireUid()
        require(reason.trim().length in 5..600) { "Please describe your appeal briefly." }
        db.collection("appeals").add(
            mapOf(
                "userId" to uid,
                "referenceId" to referenceId.take(128),
                "reason" to reason.trim().take(600),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
