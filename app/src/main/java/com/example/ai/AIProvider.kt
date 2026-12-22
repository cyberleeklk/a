package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

const val PRIMARY_GEMINI_MODEL = "gemini-4-hydrogen"
const val FALLBACK_GEMINI_MODEL = "gemini-3.5-flash-lite"

private const val TAG = "AiProvider"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiStreamEvent(
    val accumulatedText: String,
    val modelUsed: String,
    val done: Boolean = false,
)

interface AIProvider {
    fun streamText(
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String,
    ): Flow<AiStreamEvent>

    suspend fun generateStructuredJson(
        systemPrompt: String,
        prompt: String,
        schema: Schema,
        maxTokens: Int = 4096,
    ): Pair<String, String>
}

class FirebaseGeminiProvider : AIProvider {

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String,
        responseSchema: Schema? = null,
        maxTokens: Int = 4096,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemPrompt) },
        generationConfig = generationConfig {
            if (responseSchema != null) {
                responseMimeType = "application/json"
                this.responseSchema = responseSchema
            }
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
    )

    private val defaultPrimary by lazy {
        createModel(
            modelName = PRIMARY_GEMINI_MODEL,
            level = ThinkingLevel.LOW,
            systemPrompt = ANIME_ASSISTANT_SYSTEM_PROMPT,
        )
    }

    private val defaultFallback by lazy {
        createModel(
            modelName = FALLBACK_GEMINI_MODEL,
            level = ThinkingLevel.MINIMAL,
            systemPrompt = ANIME_ASSISTANT_SYSTEM_PROMPT,
        )
    }

    override fun streamText(
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String,
    ): Flow<AiStreamEvent> = flow {
        val useDefault = systemPrompt == ANIME_ASSISTANT_SYSTEM_PROMPT
        val primary = if (useDefault) defaultPrimary else createModel(PRIMARY_GEMINI_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = if (useDefault) defaultFallback else createModel(FALLBACK_GEMINI_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

        val chatHistory: List<Content> = history.map { (role, msg) ->
            content(role = if (role == "model") "model" else "user") { text(msg) }
        }

        suspend fun streamFrom(model: GenerativeModel, modelName: String): String {
            val acc = StringBuilder()
            val chat = model.startChat(history = chatHistory)
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    emit(AiStreamEvent(accumulatedText = acc.toString(), modelUsed = modelName, done = false))
                }
            }
            return acc.toString()
        }

        try {
            val finalText = withTimeout(PRIMARY_TIMEOUT_MS) {
                streamFrom(primary, PRIMARY_GEMINI_MODEL)
            }
            if (finalText.isBlank()) throw IllegalStateException("The model returned an empty response.")
            emit(AiStreamEvent(accumulatedText = finalText, modelUsed = PRIMARY_GEMINI_MODEL, done = true))
            return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_GEMINI_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                Log.e(TAG, "Non-transient AI failure on primary model", e)
                throw e
            }
            Log.w(TAG, "Transient failure on primary model; failing over to $FALLBACK_GEMINI_MODEL", e)
        }

        val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
            streamFrom(fallback, FALLBACK_GEMINI_MODEL)
        }
        if (fallbackText.isBlank()) throw IllegalStateException("The model returned an empty response.")
        emit(AiStreamEvent(accumulatedText = fallbackText, modelUsed = FALLBACK_GEMINI_MODEL, done = true))
    }

    override suspend fun generateStructuredJson(
        systemPrompt: String,
        prompt: String,
        schema: Schema,
        maxTokens: Int,
    ): Pair<String, String> {
        val primary = createModel(PRIMARY_GEMINI_MODEL, ThinkingLevel.LOW, systemPrompt, schema, maxTokens)
        val fallback = createModel(FALLBACK_GEMINI_MODEL, ThinkingLevel.MINIMAL, systemPrompt, schema, maxTokens)

        suspend fun run(model: GenerativeModel): String {
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            return buffer.toString()
        }

        try {
            val raw = withTimeout(PRIMARY_TIMEOUT_MS) { run(primary) }
            if (raw.isBlank()) throw IllegalStateException("Empty JSON response.")
            return raw to PRIMARY_GEMINI_MODEL
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Structured JSON primary timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                Log.e(TAG, "Non-transient structured JSON error", e)
                throw e
            }
            Log.w(TAG, "Structured JSON primary hit transient error; falling back", e)
        }

        val raw = withTimeout(FALLBACK_TIMEOUT_MS) { run(fallback) }
        if (raw.isBlank()) throw IllegalStateException("Empty JSON response from fallback model.")
        return raw to FALLBACK_GEMINI_MODEL
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
        }
        return false
    }

    companion object {
        const val ANIME_ASSISTANT_SYSTEM_PROMPT =
            "You are the helpful anime companion inside Death Anime by Death Legion Team. " +
                "Respond clearly and warmly in the user's language (English, Sinhala, or Japanese). " +
                "Never invent fake anime titles, episode numbers, release dates, or streaming URLs. " +
                "If streaming availability isn't confirmed in the provided metadata, say so honestly. " +
                "Avoid spoilers unless the user explicitly asks for them."
    }
}

/**
 * Lightweight router enforcing per-user enable toggle and short cooldown rate-limiting.
 */
class AIModelRouter(
    private val provider: AIProvider,
    private val minIntervalMs: Long = 1_500L,
) {
    private var lastCallEpochMs: Long = 0L

    fun stream(
        enabled: Boolean,
        systemPrompt: String,
        history: List<Pair<String, String>>,
        userMessage: String,
    ): Flow<AiStreamEvent> {
        if (!enabled) throw IllegalStateException("Assistant features are turned off in AI Settings.")
        val now = System.currentTimeMillis()
        if (now - lastCallEpochMs < minIntervalMs) {
            throw IllegalStateException("Please wait a moment before sending another request.")
        }
        lastCallEpochMs = now
        return provider.streamText(systemPrompt, history, userMessage)
    }

    suspend fun json(
        enabled: Boolean,
        systemPrompt: String,
        prompt: String,
        schema: Schema,
        maxTokens: Int = 4096,
    ): Pair<String, String> {
        if (!enabled) throw IllegalStateException("Assistant features are turned off in AI Settings.")
        val now = System.currentTimeMillis()
        if (now - lastCallEpochMs < minIntervalMs) {
            throw IllegalStateException("Please wait a moment before sending another request.")
        }
        lastCallEpochMs = now
        return provider.generateStructuredJson(systemPrompt, prompt, schema, maxTokens)
    }
}

fun friendlyAiError(e: Exception): String {
    val msg = e.message.orEmpty()
    val low = msg.lowercase()
    return when {
        e is TimeoutCancellationException -> "That took too long. Check your connection and try again."
        "app check" in low || "403" in low -> "Assistant access couldn't be verified right now. Please try again in a moment."
        "quota" in low || "429" in low || "rate" in low -> "AI limit reached for now. Please wait a moment and retry."
        "unable to resolve host" in low || "network" in low || "offline" in low -> "No internet connection. Reconnect and try again."
        msg.isNotBlank() -> msg
        else -> "Couldn't reach the assistant right now. Please try again."
    }
}
