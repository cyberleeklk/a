package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PostReactionType(val key: String, val label: String, val emoji: String) {
    LIKE("LIKE", "Like", "👍"),
    LOVE("LOVE", "Love", "❤️"),
    HAHA("HAHA", "Haha", "😄"),
    WOW("WOW", "Wow", "😮"),
    SAD("SAD", "Sad", "😢"),
    SUPPORT("SUPPORT", "Support", "🤝");

    companion object {
        fun fromKey(raw: String): PostReactionType? = entries.firstOrNull { it.key.equals(raw, ignoreCase = true) }
    }
}

@Keep
@IgnoreExtraProperties
data class PostReactionRecord(
    @DocumentId val id: String = "",
    val postId: String = "",
    val userId: String = "",
    val reaction: String = "LIKE",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AnimeCommunity(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "General",
    val rules: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val memberCount: Long = 1L,
    val requiresApproval: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityMemberRecord(
    @DocumentId val id: String = "",
    val communityId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = "MEMBER", // OWNER, ADMIN, MODERATOR, MEMBER
    val status: String = "ACTIVE", // ACTIVE, PENDING
    @ServerTimestamp val joinedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedPostRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    val title: String = "",
    @ServerTimestamp val savedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserFollowRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUid: String = "",
    val targetName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MembershipStatusRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val tier: String = "FREE", // FREE, PREMIUM, ULTIMATE
    val trialEligible: Boolean = false,
    val trialStatus: String = "NOT_AVAILABLE", // NOT_AVAILABLE, ACTIVE, EXPIRED, CANCELLED
    val trialDurationDays: Long = 0L,
    val billingConnected: Boolean = false,
    val startedAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class ModerationAppeal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referenceId: String = "",
    val reason: String = "",
    val status: String = "OPEN", // OPEN, UNDER_REVIEW, RESOLVED
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Immutable
data class OnboardingQuestionnaireState(
    val genres: Set<String> = emptySet(),
    val preferredFormat: String = "Any format",
    val priorities: Set<String> = emptySet(),
    val watchingLanguages: Set<String> = setOf("Japanese", "English"),
    val favoriteAnimeIds: Set<Int> = emptySet(),
    val favoriteCharacters: String = "",
    val watchFrequency: String = "A few times a week",
    val recommendationStyle: String = "A mixture",
    val hideSpoilersByDefault: Boolean = true,
)
