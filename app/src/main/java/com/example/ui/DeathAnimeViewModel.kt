package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.EmailAuthRepository
import com.example.auth.MultiProviderAuthCoordinator
import com.example.auth.ProviderStatusItem
import com.example.auth.SecurityEventRecord
import com.example.auth.SecurityRepository
import com.example.auth.UserSessionRecord
import com.example.data.local.CaptionFontChoice
import com.example.data.local.CaptionPreferencesStore
import com.example.data.local.CaptionStyleSettings
import com.example.data.local.DownloadEntity
import com.example.data.local.OnboardingPreferencesStore
import com.example.data.model.AiringScheduleItem
import com.example.data.model.AnimeCollection
import com.example.data.model.AnimeFeedBundle
import com.example.data.model.AnimeTitle
import com.example.data.model.BillingRecord
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRoom
import com.example.data.model.CoinLedgerEntry
import com.example.data.model.CoinShopItem
import com.example.data.model.CommunityComment
import com.example.data.model.CommunityPost
import com.example.data.model.Conversation
import com.example.data.model.CreatorSubmission
import com.example.data.model.DirectMessage
import com.example.data.model.ExploreFilters
import com.example.data.model.FeaturedSlide
import com.example.data.model.PlatformConfig
import com.example.data.model.PublicProfile
import com.example.data.model.RewardClaim
import com.example.data.model.UserInventoryItem
import com.example.data.model.UserNotification
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryItem
import com.example.data.model.WatchlistItem
import com.example.data.deathlegion.ApiEndpointDoc
import com.example.data.deathlegion.ApiTestResponse
import com.example.data.deathlegion.AppReleaseInfo
import com.example.data.deathlegion.DeathLegionAuthRepository
import com.example.data.deathlegion.DeathLegionDeveloperRepository
import com.example.data.deathlegion.DeathLegionMediaRepository
import com.example.data.deathlegion.DeathLegionNotificationRepository
import com.example.data.deathlegion.DeathLegionStorageRepository
import com.example.data.deathlegion.DeathLegionUserRepository
import com.example.data.deathlegion.DeveloperApplication
import com.example.data.deathlegion.DeveloperAuditLog
import com.example.data.deathlegion.GeneratedCredential
import com.example.data.deathlegion.ServiceIntegrationStatus
import com.example.data.deathlegion.UpdateChannel
import com.example.data.deathlegion.UpdateCheckResult
import com.example.data.repository.AnimeRepository
import com.example.data.repository.CloudRepository
import com.example.data.repository.SocialRepository
import com.example.ui.components.GlassNotificationType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class BannerMessage(
    val text: String,
    val type: GlassNotificationType = GlassNotificationType.INFO,
)

data class PlayerTarget(
    val animeId: Int,
    val title: String,
    val episodeNumber: Int,
    val episodeTitle: String,
    val streamUrl: String,
    val coverUrl: String,
    val licenseLabel: String,
    val startPositionMs: Long = 0L,
)

class DeathAnimeViewModel(
    private val animeRepository: AnimeRepository,
    private val cloudRepository: CloudRepository,
    private val socialRepository: SocialRepository,
    private val captionPreferencesStore: CaptionPreferencesStore,
    private val onboardingPreferencesStore: OnboardingPreferencesStore,
    private val dlAuthRepository: DeathLegionAuthRepository,
    private val dlUserRepository: DeathLegionUserRepository,
    private val dlMediaRepository: DeathLegionMediaRepository,
    private val dlNotificationRepository: DeathLegionNotificationRepository,
    private val dlStorageRepository: DeathLegionStorageRepository,
    private val dlDeveloperRepository: DeathLegionDeveloperRepository,
    private val emailAuthRepository: EmailAuthRepository,
    private val securityRepository: SecurityRepository,
    private val multiProviderAuthCoordinator: MultiProviderAuthCoordinator,
    val currentUserId: String,
) : ViewModel() {

    val isAdmin: Boolean = cloudRepository.isCurrentUserBootstrappedAdmin()

    private val _homeState = MutableStateFlow<UiState<AnimeFeedBundle>>(UiState.Loading)
    val homeState: StateFlow<UiState<AnimeFeedBundle>> = _homeState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _exploreFilters = MutableStateFlow(ExploreFilters())
    val exploreFilters: StateFlow<ExploreFilters> = _exploreFilters.asStateFlow()

    private val _searchState = MutableStateFlow<UiState<List<AnimeTitle>>>(UiState.Success(emptyList()))
    val searchState: StateFlow<UiState<List<AnimeTitle>>> = _searchState.asStateFlow()

    private val _exploreState = MutableStateFlow<UiState<List<AnimeTitle>>>(UiState.Loading)
    val exploreState: StateFlow<UiState<List<AnimeTitle>>> = _exploreState.asStateFlow()

    private val _calendarState = MutableStateFlow<UiState<List<AiringScheduleItem>>>(UiState.Loading)
    val calendarState: StateFlow<UiState<List<AiringScheduleItem>>> = _calendarState.asStateFlow()

    private val _detailState = MutableStateFlow<UiState<AnimeTitle>>(UiState.Loading)
    val detailState: StateFlow<UiState<AnimeTitle>> = _detailState.asStateFlow()

    private val _activePlayer = MutableStateFlow<PlayerTarget?>(null)
    val activePlayer: StateFlow<PlayerTarget?> = _activePlayer.asStateFlow()

    private val _notification = MutableStateFlow<BannerMessage?>(null)
    val notification: StateFlow<BannerMessage?> = _notification.asStateFlow()

    val searchHistory: StateFlow<List<String>> = animeRepository.observeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = animeRepository.observeDownloads()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val profileState: StateFlow<UiState<UserProfile?>> =
        cloudRepository.observeUserProfile(currentUserId).toUiState("profile")

    val watchlistState: StateFlow<UiState<List<WatchlistItem>>> =
        cloudRepository.observeWatchlist(currentUserId).toUiState("watchlist")

    val historyState: StateFlow<UiState<List<WatchHistoryItem>>> =
        cloudRepository.observeHistory(currentUserId).toUiState("history")

    val coinLedgerState: StateFlow<UiState<List<CoinLedgerEntry>>> =
        cloudRepository.observeCoinLedger(currentUserId).toUiState("coinLedger")

    val rewardClaimsState: StateFlow<UiState<List<RewardClaim>>> =
        cloudRepository.observeRewardClaims(currentUserId).toUiState("rewardClaims")

    val billingState: StateFlow<UiState<List<BillingRecord>>> =
        cloudRepository.observeBillingRecords(currentUserId).toUiState("billingRecords")

    val featuredSlidesState: StateFlow<UiState<List<FeaturedSlide>>> =
        cloudRepository.observeFeaturedSlides().toUiState("featuredSlides")

    val platformConfigState: StateFlow<UiState<PlatformConfig>> =
        cloudRepository.observePlatformConfig().toUiState("platformConfig")

    val myCreatorSubmissionsState: StateFlow<UiState<List<CreatorSubmission>>> =
        cloudRepository.observeMyCreatorSubmissions(currentUserId).toUiState("mySubmissions")

    val adminSubmissionsState: StateFlow<UiState<List<CreatorSubmission>>> =
        if (isAdmin) {
            cloudRepository.observeAllCreatorSubmissionsForAdmin().toUiState("adminSubmissions")
        } else {
            MutableStateFlow<UiState<List<CreatorSubmission>>>(UiState.Success(emptyList())).asStateFlow()
        }

    // --- V3/V5/V6 Social, Captions, Shop, Collections & Notifications ---
    val captionSettings: StateFlow<CaptionStyleSettings> =
        captionPreferencesStore.settingsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            CaptionStyleSettings(),
        )

    val communityPostsState: StateFlow<UiState<List<CommunityPost>>> =
        socialRepository.observeCommunityPosts().toUiState("communityPosts")

    val chatRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        socialRepository.observeChatRooms().toUiState("chatRooms")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        socialRepository.observeMyConversations(currentUserId).toUiState("conversations")

    val notificationsState: StateFlow<UiState<List<UserNotification>>> =
        socialRepository.observeNotifications(currentUserId).toUiState("notifications")

    val shopCatalogState: StateFlow<UiState<List<CoinShopItem>>> =
        socialRepository.observeShopCatalog().toUiState("coinShop")

    val inventoryState: StateFlow<UiState<List<UserInventoryItem>>> =
        socialRepository.observeInventory(currentUserId).toUiState("inventory")

    val collectionsState: StateFlow<UiState<List<AnimeCollection>>> =
        socialRepository.observeCollections(currentUserId).toUiState("collections")

    private val _selectedPostComments = MutableStateFlow<List<CommunityComment>>(emptyList())
    val selectedPostComments: StateFlow<List<CommunityComment>> = _selectedPostComments.asStateFlow()

    private val _activeRoomMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val activeRoomMessages: StateFlow<List<ChatMessage>> = _activeRoomMessages.asStateFlow()

    private val _activeDirectMessages = MutableStateFlow<List<DirectMessage>>(emptyList())
    val activeDirectMessages: StateFlow<List<DirectMessage>> = _activeDirectMessages.asStateFlow()

    private val _discoveredProfiles = MutableStateFlow<List<PublicProfile>>(emptyList())
    val discoveredProfiles: StateFlow<List<PublicProfile>> = _discoveredProfiles.asStateFlow()

    // --- V11/V12 Developer Portal, Service Status & Update Centre ---
    val developerApps: StateFlow<List<DeveloperApplication>> =
        dlDeveloperRepository.observeMyApps(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val adminDeveloperApps: StateFlow<List<DeveloperApplication>> =
        if (isAdmin) {
            dlDeveloperRepository.observeAllAppsForAdmin()
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
        } else {
            MutableStateFlow<List<DeveloperApplication>>(emptyList()).asStateFlow()
        }

    val developerAuditLogs: StateFlow<List<DeveloperAuditLog>> =
        dlDeveloperRepository.observeMyAuditLogs(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val appReleases: StateFlow<List<AppReleaseInfo>> =
        dlDeveloperRepository.observeAppReleases()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val apiDocs: List<ApiEndpointDoc> = dlDeveloperRepository.getImplementedDocs()

    private val _serviceIntegrations = MutableStateFlow<List<ServiceIntegrationStatus>>(emptyList())
    val serviceIntegrations: StateFlow<List<ServiceIntegrationStatus>> = _serviceIntegrations.asStateFlow()

    private val _checkingIntegrations = MutableStateFlow(false)
    val checkingIntegrations: StateFlow<Boolean> = _checkingIntegrations.asStateFlow()

    private val _lastApiTestResponse = MutableStateFlow<ApiTestResponse?>(null)
    val lastApiTestResponse: StateFlow<ApiTestResponse?> = _lastApiTestResponse.asStateFlow()

    private val _oneTimeCredential = MutableStateFlow<GeneratedCredential?>(null)
    val oneTimeCredential: StateFlow<GeneratedCredential?> = _oneTimeCredential.asStateFlow()

    private val _updateCheckResult = MutableStateFlow<UpdateCheckResult?>(null)
    val updateCheckResult: StateFlow<UpdateCheckResult?> = _updateCheckResult.asStateFlow()

    private val _checkingUpdates = MutableStateFlow(false)
    val checkingUpdates: StateFlow<Boolean> = _checkingUpdates.asStateFlow()

    // --- V13/V14 Security, Sessions & Multi-Provider Status ---
    val currentSessionId: String get() = securityRepository.currentSessionId

    val activeSessions: StateFlow<List<UserSessionRecord>> =
        securityRepository.observeSessions(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val securityEvents: StateFlow<List<SecurityEventRecord>> =
        securityRepository.observeSecurityEvents(currentUserId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _linkedProviderStatuses = MutableStateFlow<List<ProviderStatusItem>>(emptyList())
    val linkedProviderStatuses: StateFlow<List<ProviderStatusItem>> = _linkedProviderStatuses.asStateFlow()

    private var commentsJob: Job? = null
    private var roomMsgJob: Job? = null
    private var dmMsgJob: Job? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            cloudRepository.ensureUserProfile()
                .onSuccess { syncPendingOnboardingPreferences() }
                .onFailure { Log.w(TAG, "Profile bootstrap failed: ${it.message}") }
            securityRepository.registerOrTouchCurrentSession(recordSignInEvent = true)
        }
        refreshProviderStatuses()
        loadHomeFeeds()
        loadExploreResults()
        loadAiringCalendar()
    }

    private suspend fun syncPendingOnboardingPreferences() {
        val prefs = onboardingPreferencesStore.preferencesFlow.first()
        if (!prefs.pendingCloudSync) return
        val audioPref = when {
            "Japanese" in prefs.preferredLanguages -> "SUB"
            "English" in prefs.preferredLanguages -> "DUB"
            else -> null
        }
        cloudRepository.applyOnboardingPreferences(
            favoriteAnimeIds = prefs.favoriteAnimeIds,
            favoriteGenres = prefs.favoriteGenres,
            preferredAudio = audioPref,
        ).onSuccess {
            val curCaptions = captionPreferencesStore.settingsFlow.first()
            captionPreferencesStore.save(
                curCaptions.copy(
                    primaryLanguageCode = prefs.subtitleLanguageCode,
                    dualSubtitlesEnabled = prefs.subtitlesEnabled,
                    fontChoice = if (prefs.useSinhalaFont || prefs.subtitleLanguageCode == "si") {
                        CaptionFontChoice.SINHALA_NOTO.key
                    } else {
                        curCaptions.fontChoice
                    },
                ),
            )
            onboardingPreferencesStore.markCloudSynced()
        }
    }

    fun loadHomeFeeds() {
        viewModelScope.launch {
            _homeState.value = UiState.Loading
            animeRepository.loadHomeFeeds()
                .onSuccess { _homeState.value = UiState.Success(it) }
                .onFailure { _homeState.value = UiState.Error(it.localizedMessage ?: "Couldn't load anime right now.") }
        }
    }

    fun loadAiringCalendar(daysAhead: Int = 7) {
        viewModelScope.launch {
            _calendarState.value = UiState.Loading
            animeRepository.loadAiringSchedule(daysAhead)
                .onSuccess { _calendarState.value = UiState.Success(it) }
                .onFailure { _calendarState.value = UiState.Error(it.localizedMessage ?: "Couldn't load the schedule.") }
        }
    }

    fun updateSearchQuery(newQuery: String) {
        _searchQuery.value = newQuery
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _searchState.value = UiState.Success(emptyList())
            return
        }
        searchJob = viewModelScope.launch {
            delay(380L)
            executeSearch(newQuery)
        }
    }

    fun submitSearchNow() {
        searchJob?.cancel()
        viewModelScope.launch {
            executeSearch(_searchQuery.value)
        }
    }

    private suspend fun executeSearch(query: String) {
        _searchState.value = UiState.Loading
        animeRepository.searchAnime(query = query, filters = _exploreFilters.value)
            .onSuccess { _searchState.value = UiState.Success(it) }
            .onFailure { _searchState.value = UiState.Error(it.localizedMessage ?: "Search failed. Check your connection.") }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            animeRepository.clearSearchHistory()
            showNotice("Search history cleared.", GlassNotificationType.INFO)
        }
    }

    fun updateExploreFilters(filters: ExploreFilters) {
        _exploreFilters.value = filters
        loadExploreResults()
    }

    fun loadExploreResults() {
        viewModelScope.launch {
            _exploreState.value = UiState.Loading
            animeRepository.searchAnime(query = "", filters = _exploreFilters.value)
                .onSuccess { _exploreState.value = UiState.Success(it) }
                .onFailure { _exploreState.value = UiState.Error(it.localizedMessage ?: "Unable to load explore catalog.") }
        }
    }

    fun loadAnimeDetails(animeId: Int, fallback: AnimeTitle? = null) {
        viewModelScope.launch {
            if (fallback != null) {
                _detailState.value = UiState.Success(fallback)
                if (animeId >= com.example.data.model.AuthorizedTestStreams.LOCAL_CATALOG_ID_START) {
                    return@launch
                }
            } else {
                _detailState.value = UiState.Loading
            }
            animeRepository.loadAnimeDetails(animeId)
                .onSuccess { detailed ->
                    val merged = detailed.copy(
                        authorizedStreamUrl = fallback?.authorizedStreamUrl ?: detailed.authorizedStreamUrl,
                        streamLicenseLabel = fallback?.streamLicenseLabel ?: detailed.streamLicenseLabel,
                    )
                    _detailState.value = UiState.Success(merged)
                }
                .onFailure { err ->
                    if (fallback == null) {
                        _detailState.value = UiState.Error(err.localizedMessage ?: "Could not load anime details.")
                    }
                }
        }
    }

    fun openPlayer(target: PlayerTarget) {
        _activePlayer.value = target
    }

    fun closePlayer() {
        _activePlayer.value = null
    }

    fun saveProgress(target: PlayerTarget, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            cloudRepository.savePlaybackProgress(
                animeId = target.animeId,
                title = target.title,
                coverUrl = target.coverUrl,
                episodeNumber = target.episodeNumber,
                episodeTitle = target.episodeTitle,
                streamUrl = target.streamUrl,
                positionMs = positionMs,
                durationMs = durationMs,
            )
        }
    }

    fun toggleWatchlist(anime: AnimeTitle, isCurrentlySaved: Boolean) {
        viewModelScope.launch {
            cloudRepository.toggleWatchlist(anime, isCurrentlySaved)
                .onSuccess {
                    showNotice(
                        if (isCurrentlySaved) "Removed from Watchlist" else "Added ${anime.title} to Watchlist",
                        GlassNotificationType.SUCCESS,
                    )
                }
                .onFailure {
                    showNotice(it.localizedMessage ?: "Failed to update watchlist.", GlassNotificationType.ERROR)
                }
        }
    }

    fun toggleFavorite(animeId: Int, favorite: Boolean) {
        viewModelScope.launch {
            cloudRepository.toggleFavorite(animeId, favorite)
                .onFailure { showNotice("Failed to update favorite.", GlassNotificationType.ERROR) }
        }
    }

    fun updatePreferences(
        displayName: String? = null,
        notifyNewEpisodes: Boolean? = null,
        notifyReleases: Boolean? = null,
        autoplayNext: Boolean? = null,
        preferredQuality: String? = null,
        preferredAudio: String? = null,
        reducedMotion: Boolean? = null,
    ) {
        viewModelScope.launch {
            cloudRepository.updatePreferences(
                displayName = displayName,
                notifyNewEpisodes = notifyNewEpisodes,
                notifyReleases = notifyReleases,
                autoplayNext = autoplayNext,
                preferredQuality = preferredQuality,
                preferredAudio = preferredAudio,
                reducedMotion = reducedMotion,
            ).onSuccess {
                if (displayName != null) {
                    showNotice("Profile updated.", GlassNotificationType.SUCCESS)
                }
            }.onFailure {
                showNotice(it.localizedMessage ?: "Could not save preferences.", GlassNotificationType.ERROR)
            }
        }
    }

    fun enqueueDownload(id: String, title: String, subtitle: String, url: String, quality: String, licenseLabel: String) {
        viewModelScope.launch {
            animeRepository.enqueueAuthorizedDownload(id, title, subtitle, url, quality, licenseLabel)
                .onSuccess { showNotice("Download started in Android DownloadManager.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Download failed to start.", GlassNotificationType.ERROR) }
        }
    }

    fun refreshDownloads() {
        viewModelScope.launch {
            animeRepository.refreshDownloadStatuses(downloads.value)
        }
    }

    fun removeDownload(item: DownloadEntity) {
        viewModelScope.launch {
            animeRepository.removeDownload(item)
            showNotice("Removed download.", GlassNotificationType.INFO)
        }
    }

    fun submitRewardClaim(claimType: String, amount: Long, description: String, key: String? = null) {
        viewModelScope.launch {
            cloudRepository.submitRewardClaim(claimType, amount, description, key)
                .onSuccess {
                    showNotice("Claim submitted for server verification.", GlassNotificationType.SUCCESS)
                }
                .onFailure {
                    showNotice(it.localizedMessage ?: "Claim rejected.", GlassNotificationType.ERROR)
                }
        }
    }

    fun submitCreatorContent(
        title: String,
        description: String,
        contentType: String,
        genre: String,
        language: String,
        seasonNumber: Int,
        episodeNumber: Int,
        videoUrl: String,
        localVideoUri: String,
        thumbnailUrl: String,
        subtitleLabel: String,
        subtitleUri: String,
        tags: List<String>,
        rightsDeclaration: String,
        rightsConfirmed: Boolean,
        asDraft: Boolean,
    ) {
        viewModelScope.launch {
            cloudRepository.createCreatorSubmission(
                title = title,
                description = description,
                contentType = contentType,
                genre = genre,
                language = language,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                videoUrl = videoUrl,
                localVideoUri = localVideoUri,
                thumbnailUrl = thumbnailUrl,
                subtitleLabel = subtitleLabel,
                subtitleUri = subtitleUri,
                tags = tags,
                rightsDeclaration = rightsDeclaration,
                rightsConfirmed = rightsConfirmed,
                asDraft = asDraft,
            ).onSuccess {
                showNotice(
                    if (asDraft) "Draft saved." else "Submitted for review.",
                    GlassNotificationType.SUCCESS,
                )
            }.onFailure {
                showNotice(it.localizedMessage ?: "Submission failed.", GlassNotificationType.ERROR)
            }
        }
    }

    fun updateCreatorContent(
        submissionId: String,
        title: String,
        description: String,
        contentType: String,
        genre: String,
        language: String,
        seasonNumber: Int,
        episodeNumber: Int,
        videoUrl: String,
        localVideoUri: String,
        thumbnailUrl: String,
        subtitleLabel: String,
        subtitleUri: String,
        tags: List<String>,
        rightsDeclaration: String,
        submitForReview: Boolean,
    ) {
        viewModelScope.launch {
            cloudRepository.updateCreatorSubmission(
                submissionId = submissionId,
                title = title,
                description = description,
                contentType = contentType,
                genre = genre,
                language = language,
                seasonNumber = seasonNumber,
                episodeNumber = episodeNumber,
                videoUrl = videoUrl,
                localVideoUri = localVideoUri,
                thumbnailUrl = thumbnailUrl,
                subtitleLabel = subtitleLabel,
                subtitleUri = subtitleUri,
                tags = tags,
                rightsDeclaration = rightsDeclaration,
                submitForReview = submitForReview,
            ).onSuccess {
                showNotice(if (submitForReview) "Sent for review." else "Draft updated.", GlassNotificationType.SUCCESS)
            }.onFailure {
                showNotice(it.localizedMessage ?: "Couldn't update submission.", GlassNotificationType.ERROR)
            }
        }
    }

    fun deleteCreatorContent(submissionId: String) {
        viewModelScope.launch {
            cloudRepository.deleteCreatorSubmission(submissionId)
                .onSuccess { showNotice("Submission removed.", GlassNotificationType.INFO) }
                .onFailure { showNotice(it.localizedMessage ?: "Couldn't remove submission.", GlassNotificationType.ERROR) }
        }
    }

    fun reportIssue(animeId: Int, title: String, category: String, details: String) {
        viewModelScope.launch {
            cloudRepository.submitPlaybackIssue(animeId, title, category, details)
                .onSuccess { showNotice("Report logged for review.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Could not submit report.", GlassNotificationType.ERROR) }
        }
    }

    fun adminSaveFeaturedSlide(slide: FeaturedSlide) {
        viewModelScope.launch {
            cloudRepository.saveFeaturedSlide(slide)
                .onSuccess { showNotice("Hero slide published.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Admin access required.", GlassNotificationType.ERROR) }
        }
    }

    fun adminReviewSubmission(submissionId: String, status: String, notes: String = "") {
        viewModelScope.launch {
            cloudRepository.adminReviewSubmission(submissionId, status, notes)
                .onSuccess { showNotice("Review saved.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Review failed.", GlassNotificationType.ERROR) }
        }
    }

    // --- V11/V12 Developer Portal & Update Centre Actions ---
    fun refreshServiceIntegrations() {
        viewModelScope.launch {
            _checkingIntegrations.value = true
            val checks = listOf(
                dlAuthRepository.checkHealth(),
                dlUserRepository.checkHealth(),
                dlMediaRepository.checkHealth(),
                dlNotificationRepository.checkHealth(),
                dlStorageRepository.checkHealth(),
                dlDeveloperRepository.checkExternalApiHealth(),
            )
            _serviceIntegrations.value = checks
            _checkingIntegrations.value = false
        }
    }

    fun registerDeveloperApp(name: String, description: String, callbackUrl: String, scopes: List<String>) {
        viewModelScope.launch {
            dlDeveloperRepository.registerApp(name, description, callbackUrl, scopes)
                .onSuccess { cred ->
                    _oneTimeCredential.value = cred
                    showNotice("App registered. Save your key now.", GlassNotificationType.SUCCESS)
                }
                .onFailure { showNotice(it.localizedMessage ?: "Couldn't register app.", GlassNotificationType.ERROR) }
        }
    }

    fun rotateDeveloperKey(appId: String) {
        viewModelScope.launch {
            dlDeveloperRepository.rotateCredential(appId)
                .onSuccess { cred ->
                    _oneTimeCredential.value = cred
                    showNotice("Key rotated. Save the new key now.", GlassNotificationType.SUCCESS)
                }
                .onFailure { showNotice(it.localizedMessage ?: "Couldn't rotate key.", GlassNotificationType.ERROR) }
        }
    }

    fun setDeveloperAppStatus(appId: String, status: String) {
        viewModelScope.launch {
            dlDeveloperRepository.setAppStatus(appId, status)
                .onSuccess { showNotice("App status updated.", GlassNotificationType.INFO) }
                .onFailure { showNotice(it.localizedMessage ?: "Update failed.", GlassNotificationType.ERROR) }
        }
    }

    fun dismissOneTimeCredential() {
        _oneTimeCredential.value = null
    }

    fun runControlledApiTest(doc: ApiEndpointDoc) {
        viewModelScope.launch {
            _lastApiTestResponse.value = dlDeveloperRepository.runControlledTest(doc)
        }
    }

    fun checkForUpdates(channel: UpdateChannel) {
        viewModelScope.launch {
            _checkingUpdates.value = true
            _updateCheckResult.value = dlDeveloperRepository.checkForUpdates(channel)
            _checkingUpdates.value = false
        }
    }

    fun adminPublishRelease(release: AppReleaseInfo) {
        viewModelScope.launch {
            dlDeveloperRepository.publishRelease(release)
                .onSuccess { showNotice("Release published.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Couldn't publish release.", GlassNotificationType.ERROR) }
        }
    }

    fun adminSavePlatformConfig(config: PlatformConfig) {
        viewModelScope.launch {
            cloudRepository.adminUpdatePlatformConfig(config)
                .onSuccess { showNotice("Monetization settings saved.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Update failed.", GlassNotificationType.ERROR) }
        }
    }

    // --- V13/V14 Security Centre Actions ---
    fun refreshProviderStatuses() {
        val user = emailAuthRepository.currentUser
        val providerIds = user?.providerData?.map { it.providerId }?.toSet().orEmpty()
        _linkedProviderStatuses.value = multiProviderAuthCoordinator.buildProviderStatuses(
            activeFirebaseProviderIds = providerIds,
            emailVerified = user?.isEmailVerified == true,
        )
    }

    fun changePassword(currentPassword: String, newPassword: String) {
        viewModelScope.launch {
            emailAuthRepository.changePassword(currentPassword, newPassword)
                .onSuccess {
                    securityRepository.recordEvent(currentUserId, "PASSWORD_CHANGED", "Password updated.", "MEDIUM")
                    showNotice("Password updated.", GlassNotificationType.SUCCESS)
                }
                .onFailure {
                    showNotice(it.message ?: "Couldn't update password.", GlassNotificationType.ERROR)
                }
        }
    }

    fun requestEmailChange(currentPassword: String, newEmail: String) {
        viewModelScope.launch {
            emailAuthRepository.requestEmailChange(currentPassword, newEmail)
                .onSuccess {
                    securityRepository.recordEvent(currentUserId, "EMAIL_CHANGE_REQUESTED", "Requested email verification link for a new address.", "MEDIUM")
                    showNotice("Verification link sent to the new email address.", GlassNotificationType.SUCCESS)
                }
                .onFailure {
                    showNotice(it.message ?: "Couldn't update email.", GlassNotificationType.ERROR)
                }
        }
    }

    fun revokeSession(sessionId: String) {
        viewModelScope.launch {
            securityRepository.revokeSession(sessionId)
                .onSuccess { showNotice("Session revoked.", GlassNotificationType.INFO) }
                .onFailure { showNotice(it.localizedMessage ?: "Couldn't revoke session.", GlassNotificationType.ERROR) }
        }
    }

    fun revokeOtherSessions() {
        viewModelScope.launch {
            securityRepository.revokeOtherSessions()
                .onSuccess { count ->
                    showNotice(
                        if (count == 0) "No other active sessions." else "Signed out of $count other session(s).",
                        GlassNotificationType.SUCCESS,
                    )
                }
                .onFailure { showNotice(it.localizedMessage ?: "Couldn't revoke sessions.", GlassNotificationType.ERROR) }
        }
    }

    // --- V3/V5/V6 Actions ---
    fun selectPostForComments(postId: String?) {
        commentsJob?.cancel()
        if (postId.isNullOrBlank()) {
            _selectedPostComments.value = emptyList()
            return
        }
        commentsJob = viewModelScope.launch {
            socialRepository.observeComments(postId)
                .catch { _selectedPostComments.value = emptyList() }
                .collect { _selectedPostComments.value = it }
        }
    }

    fun createCommunityPost(title: String, body: String, postType: String, animeTitle: String, spoiler: Boolean) {
        viewModelScope.launch {
            val uname = (profileState.value as? UiState.Success)?.data?.username.orEmpty()
            socialRepository.createCommunityPost(
                title = title,
                body = body,
                postType = postType,
                animeTitle = animeTitle,
                spoiler = spoiler,
                authorUsername = uname,
            ).onSuccess {
                showNotice("Post published to Community.", GlassNotificationType.SUCCESS)
            }.onFailure {
                showNotice(it.localizedMessage ?: "Failed to publish post.", GlassNotificationType.ERROR)
            }
        }
    }

    fun addComment(postId: String, body: String, spoiler: Boolean) {
        viewModelScope.launch {
            val uname = (profileState.value as? UiState.Success)?.data?.username.orEmpty()
            socialRepository.addComment(postId, body, spoiler, uname)
                .onSuccess { showNotice("Reply posted.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Could not post reply.", GlassNotificationType.ERROR) }
        }
    }

    fun createChatRoom(name: String, description: String, roomType: String, spoilerProtected: Boolean) {
        viewModelScope.launch {
            socialRepository.createChatRoom(name, description, roomType, spoilerProtected = spoilerProtected)
                .onSuccess { showNotice("Live room created.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Could not create room.", GlassNotificationType.ERROR) }
        }
    }

    fun observeRoomMessages(roomId: String) {
        roomMsgJob?.cancel()
        roomMsgJob = viewModelScope.launch {
            socialRepository.observeRoomMessages(roomId)
                .catch { _activeRoomMessages.value = emptyList() }
                .collect { _activeRoomMessages.value = it }
        }
    }

    fun sendRoomMessage(roomId: String, body: String, spoiler: Boolean) {
        viewModelScope.launch {
            val uname = (profileState.value as? UiState.Success)?.data?.username.orEmpty()
            socialRepository.sendRoomMessage(roomId, body, spoiler, senderUsername = uname)
                .onFailure { showNotice(it.localizedMessage ?: "Failed to send message.", GlassNotificationType.ERROR) }
        }
    }

    fun deleteOwnRoomMessage(roomId: String, messageId: String) {
        viewModelScope.launch {
            socialRepository.deleteOwnRoomMessage(roomId, messageId)
                .onFailure { showNotice("Could not delete message.", GlassNotificationType.ERROR) }
        }
    }

    fun searchPublicProfiles(query: String) {
        viewModelScope.launch {
            socialRepository.searchPublicProfiles(query)
                .onSuccess { _discoveredProfiles.value = it }
                .onFailure { _discoveredProfiles.value = emptyList() }
        }
    }

    fun startDirectConversation(target: PublicProfile, onReady: (conversationId: String, title: String) -> Unit) {
        viewModelScope.launch {
            socialRepository.createOrGetDirectConversation(target.userId, target.displayName)
                .onSuccess { convId -> onReady(convId, target.displayName) }
                .onFailure { showNotice(it.localizedMessage ?: "Unable to start chat.", GlassNotificationType.ERROR) }
        }
    }

    fun observeDirectMessages(conversationId: String) {
        dmMsgJob?.cancel()
        dmMsgJob = viewModelScope.launch {
            socialRepository.observeDirectMessages(conversationId)
                .catch { _activeDirectMessages.value = emptyList() }
                .collect { _activeDirectMessages.value = it }
        }
    }

    fun sendDirectMessage(conversationId: String, body: String) {
        viewModelScope.launch {
            socialRepository.sendDirectMessage(conversationId, body)
                .onFailure { showNotice(it.localizedMessage ?: "Message failed to send.", GlassNotificationType.ERROR) }
        }
    }

    fun reportContent(targetType: String, targetId: String, authorId: String, reason: String) {
        viewModelScope.launch {
            socialRepository.submitReport(targetType, targetId, authorId, reason, "Submitted from app")
                .onSuccess { showNotice("Report sent to moderation.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Report failed.", GlassNotificationType.ERROR) }
        }
    }

    fun saveCaptionSettings(settings: CaptionStyleSettings) {
        viewModelScope.launch {
            captionPreferencesStore.save(settings)
            showNotice("Caption style saved.", GlassNotificationType.SUCCESS)
        }
    }

    fun resetCaptionSettings() {
        viewModelScope.launch {
            captionPreferencesStore.resetToDefaults()
            showNotice("Captions reset to Sinhala + English defaults.", GlassNotificationType.INFO)
        }
    }

    fun saveProfileV2(
        displayName: String,
        username: String,
        bio: String,
        themeId: String,
        accentHex: String,
        profilePublic: Boolean,
        showHistory: Boolean,
        showFavorites: Boolean,
        allowDms: Boolean,
    ) {
        viewModelScope.launch {
            cloudRepository.updateProfileV2(
                displayName = displayName,
                username = username,
                bio = bio,
                profileTheme = themeId,
                accentHex = accentHex,
                privacyProfilePublic = profilePublic,
                privacyShowHistory = showHistory,
                privacyShowFavorites = showFavorites,
                privacyAllowDms = allowDms,
            ).onSuccess {
                val cur = (profileState.value as? UiState.Success)?.data
                socialRepository.syncPublicProfile(
                    displayName = displayName,
                    username = username,
                    bio = bio,
                    photoUrl = cur?.photoUrl.orEmpty(),
                    bannerUrl = cur?.bannerUrl.orEmpty(),
                    profileTheme = themeId,
                    accentHex = accentHex,
                    avatarFrame = cur?.avatarFrame ?: "none",
                    chatBubbleStyle = cur?.chatBubbleStyle ?: "glass",
                    favoriteGenres = cur?.favoriteGenres.orEmpty(),
                    equippedBadgeIds = cur?.equippedBadgeIds.orEmpty(),
                    profilePublic = profilePublic,
                    allowDms = allowDms,
                )
                showNotice("Profile saved.", GlassNotificationType.SUCCESS)
            }.onFailure {
                showNotice(it.localizedMessage ?: "Couldn't save profile.", GlassNotificationType.ERROR)
            }
        }
    }

    fun queueGalleryMetadata(slotType: String, caption: String) {
        viewModelScope.launch {
            socialRepository.addGalleryMetadataEntry(slotType, caption)
            showNotice("Preview saved on this device.", GlassNotificationType.INFO)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            socialRepository.markNotificationRead(id)
        }
    }

    fun createCollection(name: String, type: String, description: String) {
        viewModelScope.launch {
            socialRepository.createCollection(name, type, description)
                .onSuccess { showNotice("Collection created.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice(it.localizedMessage ?: "Failed to create collection.", GlassNotificationType.ERROR) }
        }
    }

    fun toggleEquipInventoryItem(itemId: String, equipped: Boolean) {
        viewModelScope.launch {
            socialRepository.toggleEquipInventoryItem(itemId, equipped)
                .onSuccess { showNotice(if (equipped) "Item equipped." else "Item unequipped.", GlassNotificationType.SUCCESS) }
                .onFailure { showNotice("Could not update inventory.", GlassNotificationType.ERROR) }
        }
    }

    fun showNotice(text: String, type: GlassNotificationType = GlassNotificationType.INFO) {
        _notification.value = BannerMessage(text, type)
    }

    fun dismissNotice() {
        _notification.value = null
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading,
            )

    private companion object {
        const val TAG = "DeathAnimeVM"
    }
}
