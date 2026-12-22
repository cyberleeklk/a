package com.example.ai

import com.example.data.model.AnimeTitle
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchlistItem
import com.google.firebase.ai.type.Schema
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AIConversationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    fun observeConversations(userId: String): Flow<List<AiConversation>> =
        db.collection("users").document(userId).collection("aiConversations")
            .snapshots()
            .map { snap ->
                snap.toObjects(AiConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }

    fun observeMessages(userId: String, conversationId: String): Flow<List<AiMessageRecord>> =
        db.collection("users").document(userId)
            .collection("aiConversations").document(conversationId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { it.toObjects(AiMessageRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }

    suspend fun createConversation(firstPrompt: String): Result<String> = try {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val ref = db.collection("users").document(uid).collection("aiConversations").document()
        val title = firstPrompt.trim().replace("\n", " ").take(48).ifBlank { "New chat" }
        ref.set(
            mapOf(
                "userId" to uid,
                "title" to title,
                "lastMessagePreview" to firstPrompt.trim().take(120),
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(ref.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun appendMessage(
        conversationId: String,
        role: String,
        text: String,
        modelUsed: String = "",
        isError: Boolean = false,
    ) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val convRef = db.collection("users").document(uid).collection("aiConversations").document(conversationId)
            convRef.collection("messages").add(
                mapOf(
                    "conversationId" to conversationId,
                    "role" to role,
                    "text" to text.take(8000),
                    "modelUsed" to modelUsed.take(64),
                    "error" to isError,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            convRef.update(
                mapOf(
                    "lastMessagePreview" to text.trim().replace("\n", " ").take(120),
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking history sync
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val convRef = db.collection("users").document(uid).collection("aiConversations").document(conversationId)
        val msgs = convRef.collection("messages").get().await()
        for (doc in msgs.documents) doc.reference.delete().await()
        convRef.delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteAllConversations(): Result<Int> = try {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val convs = db.collection("users").document(uid).collection("aiConversations").get().await()
        var removed = 0
        for (c in convs.documents) {
            val msgs = c.reference.collection("messages").get().await()
            for (m in msgs.documents) m.reference.delete().await()
            c.reference.delete().await()
            removed++
        }
        Result.success(removed)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

class AIUsageRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    fun observeUsage(userId: String): Flow<AiUsageSummary> =
        db.collection("users").document(userId).collection("aiUsage").document("current")
            .snapshots()
            .map { snap ->
                val today = dayFmt.format(Date())
                val storedDay = snap.getString("dayKey").orEmpty()
                AiUsageSummary(
                    requestsToday = if (storedDay == today) snap.getLong("requestsToday") ?: 0L else 0L,
                    totalRequests = snap.getLong("totalRequests") ?: 0L,
                    lastRequestAtMs = snap.getLong("lastRequestAtMs") ?: 0L,
                    lastModelUsed = snap.getString("lastModelUsed").orEmpty(),
                )
            }
            .catch { emit(AiUsageSummary()) }

    suspend fun recordRequest(modelUsed: String) {
        val uid = auth.currentUser?.uid ?: return
        val today = dayFmt.format(Date())
        val ref = db.collection("users").document(uid).collection("aiUsage").document("current")
        try {
            val snap = ref.get().await()
            val prevDay = snap.getString("dayKey").orEmpty()
            val todayCount = if (prevDay == today) (snap.getLong("requestsToday") ?: 0L) + 1L else 1L
            val total = (snap.getLong("totalRequests") ?: 0L) + 1L
            ref.set(
                mapOf(
                    "userId" to uid,
                    "dayKey" to today,
                    "requestsToday" to todayCount,
                    "totalRequests" to total,
                    "lastRequestAtMs" to System.currentTimeMillis(),
                    "lastModelUsed" to modelUsed.take(64),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking usage tracking
        }
    }
}

class AnimeAssistantRepository(
    private val router: AIModelRouter,
) {
    fun streamReply(
        enabled: Boolean,
        preferredLanguage: String,
        hideSpoilers: Boolean,
        history: List<Pair<String, String>>,
        userMessage: String,
        userContextSummary: String,
    ): Flow<AiStreamEvent> {
        val langHint = when (preferredLanguage) {
            "si" -> "Reply in natural Sinhala unless the user asks for another language."
            "en" -> "Reply in clear English unless the user asks for another language."
            "ja" -> "Reply in Japanese unless the user asks for another language."
            else -> "Match the user's language (English, Sinhala, or Japanese)."
        }
        val spoilerRule = if (hideSpoilers) "Never reveal plot spoilers unless explicitly requested." else "Avoid unrequested major spoilers."
        val systemPrompt = buildString {
            append(FirebaseGeminiProvider.ANIME_ASSISTANT_SYSTEM_PROMPT)
            append(' ')
            append(langHint)
            append(' ')
            append(spoilerRule)
            if (userContextSummary.isNotBlank()) {
                append("\nVerified user context (do not expose privately):\n")
                append(userContextSummary.take(1200))
            }
        }
        return router.stream(enabled, systemPrompt, history.takeLast(16), userMessage)
    }
}

class AnimeRecommendationRepository(
    private val router: AIModelRouter,
) {
    fun buildInsights(
        watchlist: List<WatchlistItem>,
        history: List<WatchHistoryItem>,
        collectionCount: Int,
    ): PersonalWatchingInsights {
        val genreCounts = mutableMapOf<String, Int>()
        for (item in watchlist) {
            for (g in item.genres) {
                genreCounts[g] = (genreCounts[g] ?: 0) + 1
            }
        }
        val topGenres = genreCounts.entries.sortedByDescending { it.value }.take(6).map { it.key to it.value }
        val completedIds = history.filter { it.completed }.map { it.animeId }.toSet()
        val watchingIds = history.filter { !it.completed }.map { it.animeId }.toSet() - completedIds
        val favCount = watchlist.count { it.favorite }

        val milestones = buildList {
            if (watchlist.isNotEmpty()) add("Saved ${watchlist.size} anime to your watchlist")
            if (favCount >= 1) add("Marked $favCount favorite title(s)")
            if (completedIds.isNotEmpty()) add("Finished ${completedIds.size} watched title(s)")
            if (collectionCount > 0) add("Created $collectionCount personal collection(s)")
        }
        return PersonalWatchingInsights(
            topGenres = topGenres,
            watchlistCount = watchlist.size,
            completedCount = completedIds.size,
            watchingCount = watchingIds.size,
            favoriteCount = favCount,
            collectionCount = collectionCount,
            milestones = milestones,
        )
    }

    /**
     * Real deterministic signal scoring over verified AniList metadata candidates.
     */
    fun scoreCandidates(
        candidates: List<AnimeTitle>,
        preferredGenres: Set<String>,
        watchlistIds: Set<Int>,
        dislikedIds: Set<Int>,
        hiddenIds: Set<Int>,
    ): List<Pair<AnimeTitle, String>> = candidates
        .filter { it.id !in dislikedIds && it.id !in hiddenIds && it.id !in watchlistIds }
        .map { anime ->
            val genreOverlap = anime.genres.count { g -> preferredGenres.any { it.equals(g, ignoreCase = true) } }
            val scoreBoost = (anime.score / 20)
            val total = genreOverlap * 25 + scoreBoost
            val reason = when {
                genreOverlap > 0 -> "Matches ${anime.genres.filter { g -> preferredGenres.any { it.equals(g, ignoreCase = true) } }.take(2).joinToString(" & ")}"
                anime.episodes in 1..13 -> "Short series (${anime.episodes} episodes)"
                anime.score >= 82 -> "Highly rated (${anime.score}%)"
                else -> "Popular pick right now"
            }
            Triple(anime, reason, total)
        }
        .sortedByDescending { it.third }
        .map { it.first to it.second }

    suspend fun explainPicksWithAi(
        enabled: Boolean,
        preferredGenres: Set<String>,
        candidates: List<AnimeTitle>,
    ): List<AnimeRecommendationResult> {
        val sample = candidates.take(8)
        if (sample.isEmpty()) return emptyList()
        val schema = Schema.obj(
            properties = mapOf(
                "picks" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "animeId" to Schema.integer(),
                            "title" to Schema.string(),
                            "reason" to Schema.string(),
                            "matchScore" to Schema.integer(),
                            "category" to Schema.enumeration(listOf("FOR_YOU", "HIDDEN_GEM", "SHORT_SERIES", "SEASONAL")),
                        ),
                    ),
                ),
            ),
        )
        val prompt = buildString {
            append("User preferred genres: ${preferredGenres.joinToString().ifBlank { "Open to anything" }}\n")
            append("Select up to 6 titles ONLY from this verified list and explain briefly why each fits:\n")
            sample.forEach {
                append("- id=${it.id} title=${it.title} genres=${it.genres.joinToString(",")} eps=${it.episodes} score=${it.score}\n")
            }
        }
        val (jsonStr, _) = router.json(
            enabled = enabled,
            systemPrompt = "Return grounded anime recommendations strictly using the provided anime IDs and titles. Never invent new titles.",
            prompt = prompt,
            schema = schema,
        )
        val arr = JSONObject(jsonStr).optJSONArray("picks") ?: JSONArray()
        val allowedIds = sample.map { it.id }.toSet()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = obj.optInt("animeId", -1)
            if (id !in allowedIds) return@mapNotNull null
            AnimeRecommendationResult(
                animeId = id,
                title = obj.optString("title"),
                reason = obj.optString("reason"),
                matchScore = obj.optInt("matchScore", 75).coerceIn(1, 100),
                category = obj.optString("category", "FOR_YOU"),
            )
        }
    }
}

class SemanticAnimeSearchRepository(
    private val router: AIModelRouter,
) {
    suspend fun interpretQuery(enabled: Boolean, naturalQuery: String): SemanticSearchInterpretation {
        val schema = Schema.obj(
            properties = mapOf(
                "keywords" to Schema.array(items = Schema.string()),
                "genres" to Schema.array(items = Schema.string()),
                "formatHint" to Schema.string(),
                "moodSummary" to Schema.string(),
            ),
            optionalProperties = listOf("formatHint"),
        )
        val prompt = "Convert this natural-language anime search into concise search keywords and AniList genres: \"$naturalQuery\""
        val (jsonStr, _) = router.json(
            enabled = enabled,
            systemPrompt = "Extract clean AniList search keywords and standard genres (Action, Adventure, Comedy, Drama, Fantasy, Horror, Mystery, Romance, Sci-Fi, Slice of Life, Sports, Supernatural, Thriller). Never invent fake anime URLs.",
            prompt = prompt,
            schema = schema,
        )
        val obj = JSONObject(jsonStr)
        val kw = obj.optJSONArray("keywords")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotBlank) } }.orEmpty()
        val gn = obj.optJSONArray("genres")?.let { a -> (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotBlank) } }.orEmpty()
        return SemanticSearchInterpretation(
            keywords = kw.take(4),
            genres = gn.take(3),
            formatHint = obj.optString("formatHint"),
            moodSummary = obj.optString("moodSummary"),
        )
    }
}

class SubtitleAIRepository(
    private val router: AIModelRouter,
) {
    suspend fun translateCues(
        enabled: Boolean,
        cues: List<SubtitleCue>,
        sourceLanguage: String,
        targetLanguage: String,
        characterGlossary: String = "",
    ): Map<Int, String> {
        if (cues.isEmpty()) return emptyMap()
        val schema = Schema.obj(
            properties = mapOf(
                "cues" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "index" to Schema.integer(),
                            "text" to Schema.string(),
                        ),
                    ),
                ),
            ),
        )
        val result = mutableMapOf<Int, String>()
        // Chunk in batches of 20 so timestamps & line ordering stay accurate and within maxTokens.
        for (chunk in cues.chunked(20)) {
            val prompt = buildString {
                append("Translate these subtitle cues from $sourceLanguage to $targetLanguage. ")
                append("Keep tone natural, concise for reading speed, and preserve cue indices exactly. ")
                if (characterGlossary.isNotBlank()) {
                    append("Keep these names/terms consistent: $characterGlossary\n")
                }
                append("Cues:\n")
                chunk.forEach { append("[${it.index}] ${it.text.replace("\n", " / ")}\n") }
            }
            val (jsonStr, _) = router.json(
                enabled = enabled,
                systemPrompt = "You are a careful subtitle translator. Never claim this translation is an official studio release. Preserve exact cue numbers.",
                prompt = prompt,
                schema = schema,
                maxTokens = 8192,
            )
            val arr = JSONObject(jsonStr).optJSONArray("cues") ?: continue
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val idx = item.optInt("index", -1)
                val txt = item.optString("text")
                if (idx > 0 && txt.isNotBlank()) result[idx] = txt.replace(" / ", "\n")
            }
        }
        return result
    }
}

class CommunityAIRepository(
    private val router: AIModelRouter,
) {
    suspend fun improvePostDraft(enabled: Boolean, title: String, body: String): CommunityAssistResult {
        val schema = Schema.obj(
            properties = mapOf(
                "improvedText" to Schema.string(),
                "suggestedTags" to Schema.array(items = Schema.string()),
                "moderationFlag" to Schema.enumeration(listOf("OK", "REVIEW_SPAM", "REVIEW_ABUSE", "SPOILER_RISK")),
                "moderationReason" to Schema.string(),
            ),
        )
        val prompt = "Improve clarity while keeping the user's voice. Suggest 3-5 relevant tags and flag any spoiler risk.\nTitle: $title\nDraft: $body"
        val (jsonStr, _) = router.json(
            enabled = enabled,
            systemPrompt = "Help write clearer anime community posts without changing the user's opinion. Flag spam/abuse only as a hint for human review.",
            prompt = prompt,
            schema = schema,
        )
        val obj = JSONObject(jsonStr)
        val tags = obj.optJSONArray("suggestedTags")?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty()
        return CommunityAssistResult(
            improvedText = obj.optString("improvedText"),
            suggestedTags = tags.take(6),
            moderationFlag = obj.optString("moderationFlag", "OK"),
            moderationReason = obj.optString("moderationReason"),
        )
    }

    suspend fun summarizeThreadSpoilerFree(enabled: Boolean, postTitle: String, comments: List<String>): String {
        if (comments.isEmpty()) return "No replies to summarize yet."
        val schema = Schema.obj(properties = mapOf("summary" to Schema.string()))
        val prompt = buildString {
            append("Summarize this anime discussion in 3 short spoiler-free bullet points.\nPost: $postTitle\nReplies:\n")
            comments.take(30).forEach { append("- ${it.take(280)}\n") }
        }
        val (jsonStr, _) = router.json(
            enabled = enabled,
            systemPrompt = "Provide spoiler-free summaries of user discussions. Do not invent facts or opinions.",
            prompt = prompt,
            schema = schema,
        )
        return JSONObject(jsonStr).optString("summary")
    }

    suspend fun translatePost(enabled: Boolean, text: String, targetLanguage: String): String {
        val schema = Schema.obj(properties = mapOf("translated" to Schema.string()))
        val (jsonStr, _) = router.json(
            enabled = enabled,
            systemPrompt = "Translate community post text accurately into $targetLanguage preserving tone.",
            prompt = text.take(2000),
            schema = schema,
        )
        return JSONObject(jsonStr).optString("translated")
    }
}

class CreatorAIRepository(
    private val router: AIModelRouter,
) {
    suspend fun draftUploadKit(
        enabled: Boolean,
        workingTitle: String,
        description: String,
        contentType: String,
        genre: String,
    ): CreatorAssistResult {
        val schema = Schema.obj(
            properties = mapOf(
                "titleSuggestions" to Schema.array(items = Schema.string()),
                "descriptionDraft" to Schema.string(),
                "tags" to Schema.array(items = Schema.string()),
                "thumbnailIdeas" to Schema.array(items = Schema.string()),
                "checklist" to Schema.array(items = Schema.string()),
                "announcementDraft" to Schema.string(),
            ),
        )
        val prompt = "Prepare creator draft metadata for an original authorized video.\n" +
            "Working title: $workingTitle\nType: $contentType\nGenre: $genre\nNotes: $description"
        val (jsonStr, _) = router.json(
            enabled = enabled,
            systemPrompt = "Assist authorized anime creators with drafting titles, descriptions, tags, thumbnail concepts, upload checklists, and announcements. Remind them to confirm rights before publishing.",
            prompt = prompt,
            schema = schema,
        )
        val obj = JSONObject(jsonStr)
        fun arr(key: String) = obj.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.optString(it) } }.orEmpty()
        return CreatorAssistResult(
            titleSuggestions = arr("titleSuggestions").take(4),
            descriptionDraft = obj.optString("descriptionDraft"),
            tags = arr("tags").take(8),
            thumbnailIdeas = arr("thumbnailIdeas").take(3),
            checklist = arr("checklist").take(6),
            announcementDraft = obj.optString("announcementDraft"),
        )
    }
}
