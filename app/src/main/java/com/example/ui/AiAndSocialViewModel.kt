package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AIConversationRepository
import com.example.ai.AIUsageRepository
import com.example.ai.AiCallState
import com.example.ai.AiConversation
import com.example.ai.AiMessageRecord
import com.example.ai.AiSettings
import com.example.ai.AiUsageSummary
import com.example.ai.AiVoiceManager
import com.example.ai.AnimeAssistantRepository
import com.example.ai.AnimeRecommendationRepository
import com.example.ai.CommunityAIRepository
import com.example.ai.CreatorAIRepository
import com.example.ai.PersonalWatchingInsights
import com.example.ai.SemanticAnimeSearchRepository
import com.example.ai.SubtitleAIRepository
import com.example.ai.SubtitleCue
import com.example.ai.SubtitleParser
import com.example.ai.friendlyAiError
import com.example.data.local.AiPreferencesStore
import com.example.data.model.AnimeCommunity
import com.example.data.model.MembershipStatusRecord
import com.example.data.model.PostReactionType
import com.example.data.model.SavedPostRecord
import com.example.data.model.UserFollowRecord
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchlistItem
import com.example.data.repository.SocialV17Repository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Dedicated ViewModel for V16 AI Intelligence (Assistant, Subtitle Studio, Semantic Search,
 * Insights, Community/Creator Assist) and V17 Social Extensions (Reactions, Saved Posts,
 * Follows, Communities, Membership Trial status).
 */
class AiAndSocialViewModel(
    private val aiPreferencesStore: AiPreferencesStore,
    private val conversationRepository: AIConversationRepository,
    private val usageRepository: AIUsageRepository,
    private val assistantRepository: AnimeAssistantRepository,
    private val recommendationRepository: AnimeRecommendationRepository,
    private val semanticSearchRepository: SemanticAnimeSearchRepository,
    private val subtitleAIRepository: SubtitleAIRepository,
    private val communityAIRepository: CommunityAIRepository,
    private val creatorAIRepository: CreatorAIRepository,
    private val voiceManager: AiVoiceManager,
    private val socialV17Repository: SocialV17Repository,
    val currentUserId: String,
) : ViewModel() {

    val aiSettings: StateFlow<AiSettings> = aiPreferencesStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AiSettings())

    val usageSummary: StateFlow<AiUsageSummary> = usageRepository.observeUsage(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AiUsageSummary())

    val conversations: StateFlow<List<AiConversation>> = conversationRepository.observeConversations(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _messages = MutableStateFlow<List<AiMessageRecord>>(emptyList())
    val messages: StateFlow<List<AiMessageRecord>> = _messages.asStateFlow()

    private val _streamState = MutableStateFlow<AiCallState<String>>(AiCallState.Idle)
    val streamState: StateFlow<AiCallState<String>> = _streamState.asStateFlow()

    private val _isListeningVoice = MutableStateFlow(false)
    val isListeningVoice: StateFlow<Boolean> = _isListeningVoice.asStateFlow()

    // Subtitle Studio state
    private val _subtitleCues = MutableStateFlow<List<SubtitleCue>>(emptyList())
    val subtitleCues: StateFlow<List<SubtitleCue>> = _subtitleCues.asStateFlow()

    private val _isTranslatingSubtitles = MutableStateFlow(false)
    val isTranslatingSubtitles: StateFlow<Boolean> = _isTranslatingSubtitles.asStateFlow()

    private val _subtitleError = MutableStateFlow<String?>(null)
    val subtitleError: StateFlow<String?> = _subtitleError.asStateFlow()

    // Semantic search state
    private val _semanticSummary = MutableStateFlow<String?>(null)
    val semanticSummary: StateFlow<String?> = _semanticSummary.asStateFlow()

    private val _isSemanticSearching = MutableStateFlow(false)
    val isSemanticSearching: StateFlow<Boolean> = _isSemanticSearching.asStateFlow()

    // V17 Social state
    val communities: StateFlow<List<AnimeCommunity>> = socialV17Repository.observeCommunities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedPosts: StateFlow<List<SavedPostRecord>> = socialV17Repository.observeSavedPosts(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val following: StateFlow<List<UserFollowRecord>> = socialV17Repository.observeFollowing(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val membershipStatus: StateFlow<MembershipStatusRecord?> = socialV17Repository.observeMembershipStatus(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private var messagesJob: Job? = null
    private var streamJob: Job? = null
    private var lastUserPrompt: String = ""

    fun startNewConversation() {
        stopGenerating()
        messagesJob?.cancel()
        _activeConversationId.value = null
        _messages.value = emptyList()
        _streamState.value = AiCallState.Idle
    }

    fun selectConversation(conversationId: String) {
        stopGenerating()
        _activeConversationId.value = conversationId
        _streamState.value = AiCallState.Idle
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            conversationRepository.observeMessages(currentUserId, conversationId).collect {
                _messages.value = it
            }
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            conversationRepository.deleteConversation(conversationId)
            if (_activeConversationId.value == conversationId) {
                startNewConversation()
            }
        }
    }

    fun deleteAllConversations() {
        viewModelScope.launch {
            conversationRepository.deleteAllConversations()
            startNewConversation()
        }
    }

    fun sendPrompt(prompt: String, userContextSummary: String = "") {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return
        val curSettings = aiSettings.value
        lastUserPrompt = trimmed
        stopGenerating()

        streamJob = viewModelScope.launch {
            _streamState.value = AiCallState.Loading
            var convId = _activeConversationId.value
            if (convId == null) {
                convId = conversationRepository.createConversation(trimmed).getOrNull()
                if (convId != null) {
                    _activeConversationId.value = convId
                    selectConversation(convId)
                }
            }
            val historySnapshot = _messages.value.map { it.role to it.text }
            if (convId != null) {
                conversationRepository.appendMessage(convId, "user", trimmed)
            } else {
                _messages.value = _messages.value + AiMessageRecord(role = "user", text = trimmed)
            }

            try {
                var finalText = ""
                var modelUsed = ""
                assistantRepository.streamReply(
                    enabled = curSettings.assistantEnabled,
                    preferredLanguage = curSettings.preferredLanguage,
                    hideSpoilers = curSettings.hideSpoilersByDefault,
                    history = historySnapshot,
                    userMessage = trimmed,
                    userContextSummary = if (curSettings.personalizationEnabled) userContextSummary else "",
                ).collect { ev ->
                    finalText = ev.accumulatedText
                    modelUsed = ev.modelUsed
                    _streamState.value = AiCallState.Streaming(ev.accumulatedText)
                }
                if (finalText.isNotBlank()) {
                    if (convId != null) {
                        conversationRepository.appendMessage(convId, "model", finalText, modelUsed = modelUsed)
                    } else {
                        _messages.value = _messages.value + AiMessageRecord(role = "model", text = finalText, modelUsed = modelUsed)
                    }
                    usageRepository.recordRequest(modelUsed)
                    _streamState.value = AiCallState.Idle
                    if (curSettings.voiceAutoSpeak) {
                        voiceManager.speak(finalText, curSettings.preferredLanguage)
                    }
                } else {
                    _streamState.value = AiCallState.Error("The assistant returned an empty reply.")
                }
            } catch (e: CancellationException) {
                _streamState.value = AiCallState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI assistant failed", e)
                val msg = friendlyAiError(e)
                _streamState.value = AiCallState.Error(msg, isRateLimit = "limit" in msg.lowercase())
            }
        }
    }

    fun retryLast(userContextSummary: String = "") {
        if (lastUserPrompt.isNotBlank()) sendPrompt(lastUserPrompt, userContextSummary)
    }

    fun stopGenerating() {
        streamJob?.cancel()
        streamJob = null
        if (_streamState.value is AiCallState.Loading || _streamState.value is AiCallState.Streaming) {
            _streamState.value = AiCallState.Idle
        }
    }

    fun startVoiceInput(onTranscript: (String) -> Unit) {
        val tag = when (aiSettings.value.preferredLanguage) {
            "si" -> "si-LK"
            "ja" -> "ja-JP"
            else -> "en-US"
        }
        voiceManager.startListening(
            languageTag = tag,
            onResult = onTranscript,
            onError = { _streamState.value = AiCallState.Error(it) },
            onListeningChanged = { _isListeningVoice.value = it },
        )
    }

    fun stopVoiceInput() = voiceManager.stopListening()
    fun speakText(text: String) = voiceManager.speak(text, aiSettings.value.preferredLanguage)
    fun stopSpeaking() = voiceManager.stopSpeaking()

    fun updateAiSettings(settings: AiSettings) {
        viewModelScope.launch { aiPreferencesStore.saveSettings(settings) }
    }

    fun clearRecommendationSignals() {
        viewModelScope.launch { aiPreferencesStore.clearRecommendationSignals() }
    }

    // --- Subtitle Studio ---
    fun importSubtitles(raw: String) {
        val parsed = SubtitleParser.parse(raw)
        _subtitleCues.value = parsed
        _subtitleError.value = if (parsed.isEmpty()) "No valid SRT or WebVTT cues found in that file." else null
    }

    fun updateCueTranslation(cueIndex: Int, newText: String) {
        _subtitleCues.value = _subtitleCues.value.map {
            if (it.index == cueIndex) it.copy(translatedText = newText) else it
        }
    }

    fun translateSubtitles(sourceLang: String, targetLang: String, glossary: String) {
        val current = _subtitleCues.value
        if (current.isEmpty()) return
        viewModelScope.launch {
            _isTranslatingSubtitles.value = true
            _subtitleError.value = null
            try {
                val map = subtitleAIRepository.translateCues(
                    enabled = aiSettings.value.assistantEnabled,
                    cues = current,
                    sourceLanguage = sourceLang,
                    targetLanguage = targetLang,
                    characterGlossary = glossary,
                )
                _subtitleCues.value = SubtitleParser.applyTranslations(current, map)
                usageRepository.recordRequest("subtitle-translate")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Subtitle translation failed", e)
                _subtitleError.value = friendlyAiError(e)
            } finally {
                _isTranslatingSubtitles.value = false
            }
        }
    }

    // --- Semantic Search ---
    fun runSemanticSearch(naturalQuery: String, onSearchQueryReady: (String) -> Unit) {
        viewModelScope.launch {
            _isSemanticSearching.value = true
            _semanticSummary.value = null
            try {
                val interp = semanticSearchRepository.interpretQuery(aiSettings.value.assistantEnabled, naturalQuery)
                val keywordQuery = interp.keywords.firstOrNull().orEmpty().ifBlank { interp.genres.firstOrNull().orEmpty() }
                _semanticSummary.value = interp.moodSummary.ifBlank {
                    "Matched: ${(interp.keywords + interp.genres).joinToString(", ")}"
                }
                usageRepository.recordRequest("semantic-search")
                if (keywordQuery.isNotBlank()) onSearchQueryReady(keywordQuery)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _semanticSummary.value = friendlyAiError(e)
            } finally {
                _isSemanticSearching.value = false
            }
        }
    }

    fun buildInsights(watchlist: List<WatchlistItem>, history: List<WatchHistoryItem>, collectionCount: Int): PersonalWatchingInsights =
        recommendationRepository.buildInsights(watchlist, history, collectionCount)

    // --- V17 Social Actions ---
    fun toggleReaction(postId: String, type: PostReactionType) {
        viewModelScope.launch { socialV17Repository.toggleReaction(postId, type) }
    }

    fun toggleSavePost(postId: String, title: String, currentlySaved: Boolean) {
        viewModelScope.launch { socialV17Repository.toggleSavePost(postId, title, currentlySaved) }
    }

    fun createCommunity(name: String, desc: String, category: String, rules: String, approval: Boolean) {
        viewModelScope.launch { socialV17Repository.createCommunity(name, desc, category, rules, approval) }
    }

    fun joinCommunity(community: AnimeCommunity) {
        viewModelScope.launch { socialV17Repository.joinCommunity(community) }
    }

    fun leaveCommunity(communityId: String) {
        viewModelScope.launch { socialV17Repository.leaveCommunity(communityId) }
    }

    override fun onCleared() {
        stopGenerating()
        voiceManager.release()
        super.onCleared()
    }

    private companion object {
        const val TAG = "AiAndSocialVM"
    }
}
