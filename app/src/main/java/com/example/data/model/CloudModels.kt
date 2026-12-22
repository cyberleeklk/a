package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Death Legion Member",
    val username: String = "",
    val bio: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val bannerUrl: String = "",
    val profileTheme: String = "obsidian",
    val accentHex: String = "#FF6B2B",
    val avatarFrame: String = "none",
    val chatBubbleStyle: String = "glass",
    val planTier: String = "FREE",
    val coinBalance: Long = 0L,
    val lifetimeEarned: Long = 0L,
    val lifetimeSpent: Long = 0L,
    val favoriteGenres: List<String> = emptyList(),
    val favoriteAnimeIds: List<Long> = emptyList(),
    val equippedBadgeIds: List<String> = emptyList(),
    val privacyProfilePublic: Boolean = true,
    val privacyShowHistory: Boolean = false,
    val privacyShowFavorites: Boolean = true,
    val privacyAllowDms: Boolean = true,
    val notifyNewEpisodes: Boolean = true,
    val notifyReleases: Boolean = true,
    val autoplayNext: Boolean = true,
    val preferredQuality: String = "AUTO",
    val preferredAudio: String = "SUB",
    val reducedMotion: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val animeId: Long = 0L,
    val title: String = "",
    val nativeTitle: String = "",
    val coverUrl: String = "",
    val bannerUrl: String = "",
    val genres: List<String> = emptyList(),
    val format: String = "TV",
    val releaseYear: Long = 0L,
    val episodeCount: Long = 0L,
    val score: Long = 0L,
    val favorite: Boolean = false,
    @ServerTimestamp val addedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toAnimeTitle(): AnimeTitle = AnimeTitle(
        id = animeId.toInt(),
        title = title,
        nativeTitle = nativeTitle,
        coverUrl = coverUrl,
        bannerUrl = bannerUrl.ifBlank { coverUrl },
        genres = genres,
        format = format,
        seasonYear = releaseYear.toInt(),
        episodes = episodeCount.toInt(),
        score = score.toInt(),
    )
}

@Keep
@IgnoreExtraProperties
data class WatchHistoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val animeId: Long = 0L,
    val title: String = "",
    val coverUrl: String = "",
    val episodeNumber: Long = 1L,
    val episodeTitle: String = "",
    val streamUrl: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

@Keep
@IgnoreExtraProperties
data class CoinLedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = "EARN",
    val amount: Long = 0L,
    val reason: String = "",
    val status: String = "CONFIRMED",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RewardClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val claimType: String = "DAILY_CHECKIN",
    val rewardKey: String = "",
    val requestedAmount: Long = 0L,
    val description: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FeaturedSlide(
    @DocumentId val id: String = "",
    val animeId: Long = 0L,
    val title: String = "",
    val nativeTitle: String = "",
    val synopsis: String = "",
    val bannerUrl: String = "",
    val genres: List<String> = emptyList(),
    val releaseYear: Long = 0L,
    val score: Long = 0L,
    val featuredLabel: String = "FEATURED",
    val sortOrder: Long = 0L,
    val enabled: Boolean = true,
    val authorizedStreamUrl: String = "",
    val streamLicenseLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toAnimeTitle(): AnimeTitle = AnimeTitle(
        id = animeId.toInt(),
        title = title,
        nativeTitle = nativeTitle,
        synopsis = synopsis,
        coverUrl = bannerUrl,
        bannerUrl = bannerUrl,
        genres = genres,
        seasonYear = releaseYear.toInt(),
        score = score.toInt(),
        featuredLabel = featuredLabel,
        authorizedStreamUrl = authorizedStreamUrl.ifBlank { null },
        streamLicenseLabel = streamLicenseLabel.ifBlank { null },
    )
}

@Keep
@IgnoreExtraProperties
data class CreatorSubmission(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val title: String = "",
    val description: String = "",
    val contentType: String = "ORIGINAL_ANIME",
    val genre: String = "Action",
    val language: String = "Japanese",
    val seasonNumber: Long = 1L,
    val episodeNumber: Long = 1L,
    val videoUrl: String = "",
    val localVideoUri: String = "",
    val thumbnailUrl: String = "",
    val subtitleLabel: String = "",
    val subtitleUri: String = "",
    val tags: List<String> = emptyList(),
    val rightsDeclaration: String = "",
    val rightsConfirmed: Boolean = false,
    val status: String = "UNDER_REVIEW",
    val processingStage: String = "MODERATION_REVIEW",
    val moderationNotes: String = "",
    val viewsCount: Long = 0L,
    val estimatedRevenueCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val premiumMonthlyLkr: Long = 1490L,
    val ultimateMonthlyLkr: Long = 2990L,
    val premiumMonthlyUsdCents: Long = 499L,
    val ultimateMonthlyUsdCents: Long = 999L,
    val creatorRevenueSharePct: Long = 55L,
    val dailyCheckinCoins: Long = 25L,
    val rewardedAdCoins: Long = 40L,
    val dailyRewardAdLimit: Long = 5L,
    val prerollAdsEnabled: Boolean = true,
    val nativeAdsEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BillingRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planTier: String = "PREMIUM",
    val amountMinor: Long = 0L,
    val currency: String = "LKR",
    val status: String = "ACTIVE",
    val providerOrderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlaybackIssue(
    @DocumentId val id: String = "",
    val userId: String = "",
    val animeId: Long = 0L,
    val title: String = "",
    val category: String = "PLAYBACK_ERROR",
    val details: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
)
