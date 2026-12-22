package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val displayName: String = "Death Legion Member",
    val bio: String = "",
    val photoUrl: String = "",
    val bannerUrl: String = "",
    val profileTheme: String = "obsidian",
    val accentHex: String = "#FF6B2B",
    val avatarFrame: String = "none",
    val chatBubbleStyle: String = "glass",
    val favoriteGenres: List<String> = emptyList(),
    val equippedBadgeIds: List<String> = emptyList(),
    val profilePublic: Boolean = true,
    val allowDms: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String = "",
    val animeId: Long = 0L,
    val animeTitle: String = "",
    val postType: String = "DISCUSSION", // DISCUSSION, REVIEW, POLL, CREATOR
    val title: String = "",
    val body: String = "",
    val spoiler: Boolean = false,
    val pollOptions: List<String> = emptyList(),
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val pinned: Boolean = false,
    val moderationStatus: String = "ACTIVE", // ACTIVE, HIDDEN, REMOVED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommunityComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val body: String = "",
    val spoiler: Boolean = false,
    val likeCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val roomType: String = "ANIME", // ANIME, EPISODE, GENERAL, GROUP
    val animeId: Long = 0L,
    val episodeNumber: Long = 0L,
    val name: String = "",
    val description: String = "",
    val coverUrl: String = "",
    val createdBy: String = "",
    val memberCount: Long = 0L,
    val spoilerProtected: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderUsername: String = "",
    val body: String = "",
    val spoiler: Boolean = false,
    val replyToId: String = "",
    val replyToPreview: String = "",
    val reactions: Map<String, Long> = emptyMap(),
    val pinned: Boolean = false,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val moderationStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val conversationType: String = "DIRECT", // DIRECT, GROUP
    val title: String = "",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val lastMessagePreview: String = "",
    val lastSenderId: String = "",
    val requestPendingFor: List<String> = emptyList(),
    val mutedBy: List<String> = emptyList(),
    val archivedBy: List<String> = emptyList(),
    val unreadCountByUid: Map<String, Long> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val body: String = "",
    val replyToId: String = "",
    val replyToPreview: String = "",
    val reactions: Map<String, Long> = emptyMap(),
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val readBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AnimeReview(
    @DocumentId val id: String = "",
    val animeId: Long = 0L,
    val animeTitle: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val rating: Long = 8L, // 1..10
    val headline: String = "",
    val body: String = "",
    val spoiler: Boolean = false,
    val verifiedViewer: Boolean = false,
    val helpfulCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "SYSTEM", // MESSAGE, COMMUNITY, EPISODE, COINS, MODERATION, SYSTEM
    val title: String = "",
    val body: String = "",
    val deepLinkRoute: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserBlock(
    @DocumentId val id: String = "",
    val userId: String = "",
    val blockedUid: String = "",
    val blockedName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST", // POST, COMMENT, MESSAGE, PROFILE, REVIEW, SUBTITLE
    val targetId: String = "",
    val targetAuthorId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN", // OPEN, REVIEWED, RESOLVED, DISMISSED
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SubtitleSubmission(
    @DocumentId val id: String = "",
    val submitterId: String = "",
    val submitterName: String = "",
    val animeId: Long = 0L,
    val animeTitle: String = "",
    val episodeNumber: Long = 1L,
    val languageCode: String = "si", // si, en, ja, ta, hi
    val languageLabel: String = "Sinhala (සිංහල)",
    val format: String = "SRT", // SRT, VTT
    val cueCount: Long = 0L,
    val contentPreview: String = "",
    val rightsConfirmed: Boolean = false,
    val status: String = "PENDING_REVIEW", // PENDING_REVIEW, APPROVED, REJECTED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CoinShopItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "THEME", // THEME, FRAME, BUBBLE, BADGE, EFFECT
    val cosmeticKey: String = "",
    val priceCoins: Long = 0L,
    val previewAccentHex: String = "#FF6B2B",
    val rarity: String = "COMMON", // COMMON, RARE, EPIC, LEGENDARY
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserInventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemId: String = "",
    val name: String = "",
    val category: String = "THEME",
    val cosmeticKey: String = "",
    val rarity: String = "COMMON",
    val equipped: Boolean = false,
    @ServerTimestamp val acquiredAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AnimeCollection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val collectionType: String = "CUSTOM", // WATCHING, COMPLETED, PLAN_TO_WATCH, FAVORITES, DROPPED, CUSTOM
    val description: String = "",
    val itemCount: Long = 0L,
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AchievementBadge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val badgeKey: String = "",
    val title: String = "",
    val description: String = "",
    val rarity: String = "COMMON",
    val verified: Boolean = true,
    @ServerTimestamp val earnedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProfileGalleryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotType: String = "GALLERY", // AVATAR, BANNER, GALLERY
    val imageUrl: String = "",
    val caption: String = "",
    val moderationStatus: String = "PENDING_STORAGE", // PENDING_STORAGE, PENDING_REVIEW, APPROVED, REJECTED
    @ServerTimestamp val createdAt: Timestamp? = null,
)
