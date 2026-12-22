package com.example.ai

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New chat",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AiMessageRecord(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val role: String = "user", // "user" or "model"
    val text: String = "",
    val modelUsed: String = "",
    val error: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Immutable
data class AiSettings(
    val assistantEnabled: Boolean = true,
    val preferredLanguage: String = "auto", // "auto", "en", "si", "ja"
    val voiceAutoSpeak: Boolean = false,
    val personalizationEnabled: Boolean = true,
    val hideSpoilersByDefault: Boolean = true,
)

@Immutable
data class AiUsageSummary(
    val requestsToday: Long = 0L,
    val totalRequests: Long = 0L,
    val lastRequestAtMs: Long = 0L,
    val lastModelUsed: String = "",
)

@Immutable
data class SemanticSearchInterpretation(
    val keywords: List<String> = emptyList(),
    val genres: List<String> = emptyList(),
    val formatHint: String = "",
    val moodSummary: String = "",
)

@Immutable
data class AnimeRecommendationResult(
    val animeId: Int,
    val title: String,
    val reason: String,
    val matchScore: Int,
    val category: String, // "FOR_YOU", "HIDDEN_GEM", "SHORT_SERIES", "SEASONAL"
)

@Immutable
data class SubtitleCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val translatedText: String = "",
)

@Immutable
data class SubtitleIssue(
    val cueIndex: Int,
    val kind: String, // "OVERLAP", "INVALID_TIME", "TOO_FAST", "EMPTY"
    val message: String,
)

@Immutable
data class CommunityAssistResult(
    val improvedText: String = "",
    val suggestedTags: List<String> = emptyList(),
    val summary: String = "",
    val moderationFlag: String = "", // "OK", "REVIEW_SPAM", "REVIEW_ABUSE", "SPOILER_RISK"
    val moderationReason: String = "",
)

@Immutable
data class CreatorAssistResult(
    val titleSuggestions: List<String> = emptyList(),
    val descriptionDraft: String = "",
    val tags: List<String> = emptyList(),
    val thumbnailIdeas: List<String> = emptyList(),
    val checklist: List<String> = emptyList(),
    val announcementDraft: String = "",
)

@Immutable
data class PersonalWatchingInsights(
    val topGenres: List<Pair<String, Int>> = emptyList(),
    val watchlistCount: Int = 0,
    val completedCount: Int = 0,
    val watchingCount: Int = 0,
    val favoriteCount: Int = 0,
    val collectionCount: Int = 0,
    val milestones: List<String> = emptyList(),
)

sealed interface AiCallState<out T> {
    data object Idle : AiCallState<Nothing>
    data object Loading : AiCallState<Nothing>
    data class Streaming(val partialText: String) : AiCallState<Nothing>
    data class Success<T>(val data: T, val modelUsed: String = "") : AiCallState<T>
    data class Error(val message: String, val isRateLimit: Boolean = false) : AiCallState<Nothing>
}
