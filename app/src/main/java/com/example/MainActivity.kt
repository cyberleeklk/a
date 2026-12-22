package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.auth.AuthScreenTab
import com.example.auth.AuthState
import com.example.auth.EmailAuthRepository
import com.example.auth.EmailVerificationManager
import com.example.auth.ProviderAuthOutcome
import com.example.auth.SecurityHelpers
import com.example.data.local.OnboardingPreferences
import com.example.data.model.AnimeTitle
import com.example.ui.AiAndSocialViewModel
import com.example.ui.DeathAnimeViewModel
import com.example.ui.UiState
import com.example.ui.components.GlassNavDestination
import com.example.ui.components.GlassNavigationBar
import com.example.ui.components.GlassNotification
import com.example.ui.components.GlassNotificationType
import com.example.ui.screens.AdminConsoleScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AiSettingsScreen
import com.example.ui.screens.AiSubtitleStudioScreen
import com.example.ui.screens.AnimeDetailScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CaptionSettingsScreen
import com.example.ui.screens.ChatRoomThreadScreen
import com.example.ui.screens.CollectionsScreen
import com.example.ui.screens.CommunitiesScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.CreatorStudioScreen
import com.example.ui.screens.DirectChatThreadScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.DeveloperPortalScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesInboxScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.PersonalInsightsScreen
import com.example.ui.screens.ProfileEditorScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SecurityCentreScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.UpdateCentreScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.DeathAnimeTheme
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextOnAccent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val COMMUNITY = "community"
    const val DOWNLOADS = "downloads"
    const val PROFILE = "profile"
    const val SEARCH = "search"
    const val DETAIL = "detail/{animeId}"
    const val REWARDS = "rewards"
    const val SUBSCRIPTIONS = "subscriptions"
    const val CREATOR = "creator"
    const val ADMIN = "admin"
    const val DEVELOPER = "developer"
    const val UPDATES = "updates"
    const val SECURITY = "security"
    const val MESSAGES = "messages"
    const val ROOM = "room/{roomId}/{roomName}"
    const val DIRECT_CHAT = "dm/{conversationId}/{title}"
    const val CAPTION_SETTINGS = "caption_settings"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE_EDITOR = "profile_editor"
    const val COLLECTIONS = "collections"
    const val AI_ASSISTANT = "ai_assistant"
    const val SUBTITLE_STUDIO = "subtitle_studio"
    const val AI_SETTINGS = "ai_settings"
    const val WATCHING_INSIGHTS = "watching_insights"
    const val COMMUNITIES = "communities"

    fun detail(animeId: Int): String = "detail/$animeId"
    fun room(roomId: String, roomName: String): String =
        "room/$roomId/${android.net.Uri.encode(roomName.ifBlank { "Live Room" })}"
    fun directChat(conversationId: String, title: String): String =
        "dm/$conversationId/${android.net.Uri.encode(title.ifBlank { "Conversation" })}"
}

private val MAIN_DESTINATIONS = listOf(
    GlassNavDestination(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    GlassNavDestination(Routes.EXPLORE, "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
    GlassNavDestination(Routes.COMMUNITY, "Community", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_community"),
    GlassNavDestination(Routes.DOWNLOADS, "Downloads", Icons.Rounded.Download, Icons.Outlined.Download, "nav_downloads"),
    GlassNavDestination(Routes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App Check MUST run before setContent, ViewModels, or any Firebase AI Logic call.
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val startRoute = intent?.getStringExtra("start_route")
        setContent {
            DeathAnimeRoot(initialShortcutRoute = startRoute)
        }
    }
}

@Composable
private fun DeathAnimeRoot(initialShortcutRoute: String? = null) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as DeathAnimeApp }
    val authRepo: EmailAuthRepository = app.emailAuthRepository
    val scope = rememberCoroutineScope()
    val verificationManager = remember(scope) { EmailVerificationManager(scope) }
    val verifyCooldown by verificationManager.verificationCooldown.collectAsStateWithLifecycle()
    val resetCooldown by verificationManager.resetCooldown.collectAsStateWithLifecycle()

    var authState by remember {
        val existing = authRepo.currentUser
        mutableStateOf<AuthState>(
            when {
                existing == null -> AuthState.Unauthenticated
                existing.isEmailVerified -> AuthState.Verified(existing)
                else -> AuthState.VerificationPending(email = existing.email.orEmpty())
            },
        )
    }

    // Reload FirebaseUser live when returning to foreground during VerificationPending
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && authState is AuthState.VerificationPending) {
                scope.launch {
                    authRepo.reloadCurrentUser()
                        .onSuccess { fresh ->
                            if (fresh != null && fresh.isEmailVerified) {
                                verificationManager.clearVerificationCooldown()
                                authState = AuthState.Verified(fresh)
                            }
                        }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            verificationManager.clearAll()
        }
    }

    // Keep cooldown seconds mirrored inside VerificationPending state
    LaunchedEffect(verifyCooldown) {
        val current = authState
        if (current is AuthState.VerificationPending && current.cooldownSeconds != verifyCooldown) {
            authState = current.copy(cooldownSeconds = verifyCooldown)
        }
    }

    val onboardingPrefs by app.onboardingPreferencesStore.preferencesFlow
        .collectAsStateWithLifecycle(initialValue = null)
    var preferredAuthTab by remember { mutableStateOf(AuthScreenTab.LOGIN) }
    val recentAuthAttempts = remember { mutableStateListOf<Long>() }

    val verifiedState = authState as? AuthState.Verified
    if (verifiedState == null) {
        DeathAnimeTheme {
            val loadedOnboarding = onboardingPrefs
            if (authState is AuthState.Unauthenticated && loadedOnboarding == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(com.example.ui.theme.ObsidianVoid),
                )
            } else if (authState is AuthState.Unauthenticated && loadedOnboarding?.completedOrSkipped == false) {
                OnboardingFlowScreen(
                    animeRepository = app.animeRepository,
                    onFinishToRegister = { animeIds, genres, langs, subLang, subsEnabled, sinhalaFont ->
                        preferredAuthTab = AuthScreenTab.REGISTER
                        scope.launch {
                            app.onboardingPreferencesStore.saveSelections(
                                favoriteAnimeIds = animeIds,
                                favoriteGenres = genres,
                                preferredLanguages = langs,
                                subtitleLanguageCode = subLang,
                                subtitlesEnabled = subsEnabled,
                                useSinhalaFont = sinhalaFont,
                            )
                        }
                    },
                    onSkipToLogin = {
                        preferredAuthTab = AuthScreenTab.LOGIN
                        scope.launch {
                            app.onboardingPreferencesStore.markCompleted()
                        }
                    },
                )
            } else {
            AuthScreen(
                authState = authState,
                initialTab = preferredAuthTab,
                resetCooldownSeconds = resetCooldown,
                googleConfigured = app.multiProviderAuthCoordinator.isGoogleConfigured,
                facebookConfigured = app.multiProviderAuthCoordinator.isFacebookConfigured,
                deathLegionConfigured = app.multiProviderAuthCoordinator.isDeathLegionConfigured,
                onLoginSubmit = { email, password ->
                    val risk = SecurityHelpers.assessAttemptRisk(recentAuthAttempts)
                    if (risk.shouldCooldown) {
                        authState = AuthState.AuthError(
                            message = risk.reason,
                            returnToRegister = false,
                        )
                        return@AuthScreen
                    }
                    recentAuthAttempts.add(System.currentTimeMillis())
                    scope.launch {
                        authState = AuthState.LoginLoading
                        authRepo.signInWithEmail(email, password)
                            .onSuccess { user ->
                                recentAuthAttempts.clear()
                                if (user.isEmailVerified) {
                                    verificationManager.clearVerificationCooldown()
                                    app.securityRepository.registerOrTouchCurrentSession(recordSignInEvent = true)
                                    authState = AuthState.Verified(user)
                                } else {
                                    authState = AuthState.VerificationPending(
                                        email = user.email.orEmpty(),
                                        cooldownSeconds = verifyCooldown,
                                        feedbackMessage = "Your email isn't verified yet. Check your inbox or resend the link.",
                                        isErrorFeedback = false,
                                    )
                                }
                            }
                            .onFailure { err ->
                                authState = AuthState.AuthError(
                                    message = err.message ?: "Unable to sign in.",
                                    returnToRegister = false,
                                )
                            }
                    }
                },
                onProviderClick = { provider ->
                    val msg = when (val outcome = app.multiProviderAuthCoordinator.attemptExternalSignIn(provider)) {
                        is ProviderAuthOutcome.NotConfigured -> outcome.message
                        is ProviderAuthOutcome.Error -> outcome.message
                    }
                    authState = AuthState.AuthError(
                        message = msg,
                        returnToRegister = false,
                    )
                },
                onRegisterSubmit = { username, email, password ->
                    val risk = SecurityHelpers.assessAttemptRisk(recentAuthAttempts)
                    if (risk.shouldCooldown) {
                        authState = AuthState.AuthError(
                            message = risk.reason,
                            returnToRegister = true,
                        )
                        return@AuthScreen
                    }
                    recentAuthAttempts.add(System.currentTimeMillis())
                    scope.launch {
                        authState = AuthState.RegistrationLoading
                        authRepo.registerWithEmail(username, email, password)
                            .onSuccess { user ->
                                recentAuthAttempts.clear()
                                app.securityRepository.reserveUsername(username)
                                verificationManager.startVerificationCooldown()
                                authState = AuthState.VerificationPending(
                                    email = user.email.orEmpty(),
                                    cooldownSeconds = 60,
                                    feedbackMessage = "Verification link sent! Open it, then return here.",
                                    isErrorFeedback = false,
                                )
                            }
                            .onFailure { err ->
                                authState = AuthState.AuthError(
                                    message = err.message ?: "Registration failed.",
                                    returnToRegister = true,
                                )
                            }
                    }
                },
                onCheckUsernameAvailable = { username, onResult ->
                    scope.launch {
                        app.securityRepository.isUsernameAvailable(username)
                            .onSuccess { onResult(it) }
                            .onFailure { onResult(null) }
                    }
                },
                onForgotPasswordSubmit = { email ->
                    scope.launch {
                        authState = AuthState.PasswordRecovery(email = email, isSending = true, cooldownSeconds = resetCooldown)
                        authRepo.sendPasswordReset(email)
                            .onSuccess {
                                verificationManager.startResetCooldown()
                                authState = AuthState.PasswordRecovery(
                                    email = email,
                                    isSending = false,
                                    emailSent = true,
                                    cooldownSeconds = 60,
                                    feedbackMessage = "If that account exists, a reset email has been sent.",
                                    isErrorFeedback = false,
                                )
                            }
                            .onFailure { err ->
                                authState = AuthState.PasswordRecovery(
                                    email = email,
                                    isSending = false,
                                    emailSent = false,
                                    cooldownSeconds = resetCooldown,
                                    feedbackMessage = err.message ?: "Could not send reset email.",
                                    isErrorFeedback = true,
                                )
                            }
                    }
                },
                onRefreshVerification = {
                    val cur = authState as? AuthState.VerificationPending ?: return@AuthScreen
                    scope.launch {
                        authState = cur.copy(isChecking = true, feedbackMessage = null)
                        authRepo.reloadCurrentUser()
                            .onSuccess { fresh ->
                                if (fresh == null) {
                                    authState = AuthState.SessionExpired()
                                } else if (fresh.isEmailVerified) {
                                    verificationManager.clearVerificationCooldown()
                                    authState = AuthState.Verified(fresh)
                                } else {
                                    authState = cur.copy(
                                        isChecking = false,
                                        feedbackMessage = "Not verified yet. Open the link in your email inbox and try again.",
                                        isErrorFeedback = false,
                                    )
                                }
                            }
                            .onFailure { err ->
                                authState = cur.copy(
                                    isChecking = false,
                                    feedbackMessage = err.message ?: "Network error while checking status.",
                                    isErrorFeedback = true,
                                )
                            }
                    }
                },
                onResendVerification = {
                    val cur = authState as? AuthState.VerificationPending ?: return@AuthScreen
                    if (verifyCooldown > 0) return@AuthScreen
                    scope.launch {
                        authState = cur.copy(isSending = true, feedbackMessage = null)
                        authRepo.sendVerificationEmail()
                            .onSuccess {
                                verificationManager.startVerificationCooldown()
                                authState = cur.copy(
                                    isSending = false,
                                    cooldownSeconds = 60,
                                    feedbackMessage = "Fresh verification email sent.",
                                    isErrorFeedback = false,
                                )
                            }
                            .onFailure { err ->
                                authState = cur.copy(
                                    isSending = false,
                                    feedbackMessage = err.message ?: "Could not resend verification email.",
                                    isErrorFeedback = true,
                                )
                            }
                    }
                },
                onSignOutToAuth = {
                    authRepo.signOut()
                    verificationManager.clearAll()
                    authState = AuthState.Unauthenticated
                },
                onOpenForgotPassword = { prefill ->
                    authState = AuthState.PasswordRecovery(email = prefill, cooldownSeconds = resetCooldown)
                },
                onReturnToLogin = {
                    authState = AuthState.Unauthenticated
                },
                onClearError = {
                    if (authState is AuthState.AuthError || authState is AuthState.SessionExpired) {
                        authState = AuthState.Unauthenticated
                    }
                },
            )
            }
        }
    } else {
        val user = verifiedState.user
        key(user.uid) {
            val viewModel: DeathAnimeViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val deathApp = checkNotNull(this[APPLICATION_KEY]) as DeathAnimeApp
                        DeathAnimeViewModel(
                            animeRepository = deathApp.animeRepository,
                            cloudRepository = deathApp.cloudRepository,
                            socialRepository = deathApp.socialRepository,
                            captionPreferencesStore = deathApp.captionPreferencesStore,
                            onboardingPreferencesStore = deathApp.onboardingPreferencesStore,
                            dlAuthRepository = deathApp.deathLegionAuthRepository,
                            dlUserRepository = deathApp.deathLegionUserRepository,
                            dlMediaRepository = deathApp.deathLegionMediaRepository,
                            dlNotificationRepository = deathApp.deathLegionNotificationRepository,
                            dlStorageRepository = deathApp.deathLegionStorageRepository,
                            dlDeveloperRepository = deathApp.deathLegionDeveloperRepository,
                            emailAuthRepository = deathApp.emailAuthRepository,
                            securityRepository = deathApp.securityRepository,
                            multiProviderAuthCoordinator = deathApp.multiProviderAuthCoordinator,
                            currentUserId = user.uid,
                        )
                    }
                },
            )
            val aiViewModel: AiAndSocialViewModel = viewModel(
                key = "ai_${user.uid}",
                factory = viewModelFactory {
                    initializer {
                        val deathApp = checkNotNull(this[APPLICATION_KEY]) as DeathAnimeApp
                        AiAndSocialViewModel(
                            aiPreferencesStore = deathApp.aiPreferencesStore,
                            conversationRepository = deathApp.aiConversationRepository,
                            usageRepository = deathApp.aiUsageRepository,
                            assistantRepository = deathApp.animeAssistantRepository,
                            recommendationRepository = deathApp.animeRecommendationRepository,
                            semanticSearchRepository = deathApp.semanticAnimeSearchRepository,
                            subtitleAIRepository = deathApp.subtitleAIRepository,
                            communityAIRepository = deathApp.communityAIRepository,
                            creatorAIRepository = deathApp.creatorAIRepository,
                            voiceManager = deathApp.aiVoiceManager,
                            socialV17Repository = deathApp.socialV17Repository,
                            currentUserId = user.uid,
                        )
                    }
                },
            )
            AuthenticatedAppShell(
                viewModel = viewModel,
                aiViewModel = aiViewModel,
                initialShortcutRoute = initialShortcutRoute,
                onSignOutComplete = {
                    app.securityRepository.rotateLocalSession()
                    Firebase.auth.signOut()
                    verificationManager.clearAll()
                    authState = AuthState.Unauthenticated
                },
                onDeleteAccount = { currentPassword ->
                    scope.launch {
                        authRepo.deleteCurrentAccount(currentPassword)
                            .onSuccess {
                                verificationManager.clearAll()
                                authState = AuthState.Unauthenticated
                            }
                            .onFailure { err ->
                                viewModel.showNotice(
                                    err.message ?: "Account deletion failed.",
                                    GlassNotificationType.ERROR,
                                )
                            }
                    }
                },
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    viewModel: DeathAnimeViewModel,
    aiViewModel: AiAndSocialViewModel,
    initialShortcutRoute: String? = null,
    onSignOutComplete: () -> Unit,
    onDeleteAccount: (currentPassword: String) -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val reducedMotion = (profileState as? UiState.Success)?.data?.reducedMotion ?: false

    val homeState by viewModel.homeState.collectAsStateWithLifecycle()
    val featuredSlidesState by viewModel.featuredSlidesState.collectAsStateWithLifecycle()
    val watchlistState by viewModel.watchlistState.collectAsStateWithLifecycle()
    val historyState by viewModel.historyState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val searchHistory by viewModel.searchHistory.collectAsStateWithLifecycle()
    val exploreFilters by viewModel.exploreFilters.collectAsStateWithLifecycle()
    val exploreState by viewModel.exploreState.collectAsStateWithLifecycle()
    val calendarState by viewModel.calendarState.collectAsStateWithLifecycle()
    val detailState by viewModel.detailState.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val coinLedgerState by viewModel.coinLedgerState.collectAsStateWithLifecycle()
    val rewardClaimsState by viewModel.rewardClaimsState.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val platformConfigState by viewModel.platformConfigState.collectAsStateWithLifecycle()
    val myCreatorSubmissionsState by viewModel.myCreatorSubmissionsState.collectAsStateWithLifecycle()
    val adminSubmissionsState by viewModel.adminSubmissionsState.collectAsStateWithLifecycle()
    val activePlayer by viewModel.activePlayer.collectAsStateWithLifecycle()
    val notification by viewModel.notification.collectAsStateWithLifecycle()

    // V3/V5/V6 collected state
    val captionSettings by viewModel.captionSettings.collectAsStateWithLifecycle()
    val communityPostsState by viewModel.communityPostsState.collectAsStateWithLifecycle()
    val chatRoomsState by viewModel.chatRoomsState.collectAsStateWithLifecycle()
    val selectedPostComments by viewModel.selectedPostComments.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val activeRoomMessages by viewModel.activeRoomMessages.collectAsStateWithLifecycle()
    val activeDirectMessages by viewModel.activeDirectMessages.collectAsStateWithLifecycle()
    val discoveredProfiles by viewModel.discoveredProfiles.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val shopCatalogState by viewModel.shopCatalogState.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()
    val collectionsState by viewModel.collectionsState.collectAsStateWithLifecycle()
    val developerApps by viewModel.developerApps.collectAsStateWithLifecycle()
    val adminDeveloperApps by viewModel.adminDeveloperApps.collectAsStateWithLifecycle()
    val developerAuditLogs by viewModel.developerAuditLogs.collectAsStateWithLifecycle()
    val appReleases by viewModel.appReleases.collectAsStateWithLifecycle()
    val serviceIntegrations by viewModel.serviceIntegrations.collectAsStateWithLifecycle()
    val checkingIntegrations by viewModel.checkingIntegrations.collectAsStateWithLifecycle()
    val lastApiTestResponse by viewModel.lastApiTestResponse.collectAsStateWithLifecycle()
    val oneTimeCredential by viewModel.oneTimeCredential.collectAsStateWithLifecycle()
    val updateCheckResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val checkingUpdates by viewModel.checkingUpdates.collectAsStateWithLifecycle()
    val activeSessions by viewModel.activeSessions.collectAsStateWithLifecycle()
    val securityEvents by viewModel.securityEvents.collectAsStateWithLifecycle()
    val linkedProviderStatuses by viewModel.linkedProviderStatuses.collectAsStateWithLifecycle()

    // V16 AI Intelligence & V17 Social collected state
    val aiSettings by aiViewModel.aiSettings.collectAsStateWithLifecycle()
    val aiUsageSummary by aiViewModel.usageSummary.collectAsStateWithLifecycle()
    val aiConversations by aiViewModel.conversations.collectAsStateWithLifecycle()
    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()
    val aiStreamState by aiViewModel.streamState.collectAsStateWithLifecycle()
    val activeConversationId by aiViewModel.activeConversationId.collectAsStateWithLifecycle()
    val isListeningVoice by aiViewModel.isListeningVoice.collectAsStateWithLifecycle()
    val subtitleCues by aiViewModel.subtitleCues.collectAsStateWithLifecycle()
    val isTranslatingSubtitles by aiViewModel.isTranslatingSubtitles.collectAsStateWithLifecycle()
    val subtitleError by aiViewModel.subtitleError.collectAsStateWithLifecycle()
    val semanticSummary by aiViewModel.semanticSummary.collectAsStateWithLifecycle()
    val isSemanticSearching by aiViewModel.isSemanticSearching.collectAsStateWithLifecycle()
    val communities by aiViewModel.communities.collectAsStateWithLifecycle()
    val savedPosts by aiViewModel.savedPosts.collectAsStateWithLifecycle()
    val membershipStatus by aiViewModel.membershipStatus.collectAsStateWithLifecycle()

    val savedPostIds = remember(savedPosts) { savedPosts.map { it.postId }.toSet() }
    val userContextSummary = remember(watchlistState, profileState) {
        val profile = (profileState as? UiState.Success)?.data
        val watchlist = (watchlistState as? UiState.Success)?.data.orEmpty()
        buildString {
            if (watchlist.isNotEmpty()) {
                append("Watchlist titles: ")
                append(watchlist.take(12).joinToString(", ") { it.title })
                append(". ")
            }
            if (profile != null && profile.preferredAudio.isNotBlank()) {
                append("Preferred audio: ${profile.preferredAudio}.")
            }
        }.trim()
    }

    LaunchedEffect(initialShortcutRoute) {
        when (initialShortcutRoute) {
            Routes.SEARCH, Routes.DOWNLOADS, Routes.UPDATES -> {
                navController.navigate(initialShortcutRoute) { launchSingleTop = true }
            }
        }
    }

    val unreadMessagesCount = remember(conversationsState, viewModel.currentUserId) {
        (conversationsState as? UiState.Success)?.data?.sumOf {
            (it.unreadCountByUid[viewModel.currentUserId] ?: 0L).toInt()
        } ?: 0
    }

    LaunchedEffect(notification) {
        if (notification != null) {
            delay(3600L)
            viewModel.dismissNotice()
        }
    }

    val openAnimeDetail: (AnimeTitle) -> Unit = { anime ->
        viewModel.loadAnimeDetails(anime.id, fallback = anime)
        navController.navigate(Routes.detail(anime.id)) {
            launchSingleTop = true
        }
    }

    val showBottomBar = activePlayer == null && currentRoute in MAIN_DESTINATIONS.map { it.route }

    DeathAnimeTheme(reducedMotion = reducedMotion) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid),
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                enterTransition = {
                    if (reducedMotion) fadeIn(tween(80))
                    else fadeIn(tween(com.example.ui.liquid.LiquidMotionTokens.NORMAL_MS, easing = com.example.ui.liquid.LiquidMotionTokens.AppleFluidEase)) +
                        androidx.compose.animation.scaleIn(
                            initialScale = 0.975f,
                            animationSpec = tween(com.example.ui.liquid.LiquidMotionTokens.NORMAL_MS, easing = com.example.ui.liquid.LiquidMotionTokens.AppleFluidEase),
                        )
                },
                exitTransition = {
                    if (reducedMotion) fadeOut(tween(60))
                    else fadeOut(tween(180, easing = com.example.ui.liquid.LiquidMotionTokens.AppleExitEase)) +
                        androidx.compose.animation.scaleOut(
                            targetScale = 1.015f,
                            animationSpec = tween(180, easing = com.example.ui.liquid.LiquidMotionTokens.AppleExitEase),
                        )
                },
                popEnterTransition = {
                    if (reducedMotion) fadeIn(tween(80))
                    else fadeIn(tween(com.example.ui.liquid.LiquidMotionTokens.NORMAL_MS, easing = com.example.ui.liquid.LiquidMotionTokens.AppleFluidEase)) +
                        androidx.compose.animation.scaleIn(
                            initialScale = 0.985f,
                            animationSpec = tween(com.example.ui.liquid.LiquidMotionTokens.NORMAL_MS, easing = com.example.ui.liquid.LiquidMotionTokens.AppleFluidEase),
                        )
                },
                popExitTransition = {
                    if (reducedMotion) fadeOut(tween(60))
                    else fadeOut(tween(180, easing = com.example.ui.liquid.LiquidMotionTokens.AppleExitEase)) +
                        androidx.compose.animation.scaleOut(
                            targetScale = 0.97f,
                            animationSpec = tween(180, easing = com.example.ui.liquid.LiquidMotionTokens.AppleExitEase),
                        )
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        homeState = homeState,
                        featuredSlidesState = featuredSlidesState,
                        watchlistState = watchlistState,
                        historyState = historyState,
                        profileState = profileState,
                        platformConfigState = platformConfigState,
                        onAnimeClick = openAnimeDetail,
                        onToggleWatchlist = viewModel::toggleWatchlist,
                        onPlayStream = viewModel::openPlayer,
                        onDownloadStream = { stream ->
                            viewModel.enqueueDownload(
                                id = stream.id,
                                title = stream.title,
                                subtitle = stream.subtitle,
                                url = stream.url,
                                quality = "1080P",
                                licenseLabel = stream.license,
                            )
                        },
                        onOpenRewards = { navController.navigate(Routes.REWARDS) },
                        onOpenExplore = {
                            navController.navigate(Routes.EXPLORE) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onRetry = viewModel::loadHomeFeeds,
                    )
                }

                composable(Routes.EXPLORE) {
                    val watchlistIds = remember(watchlistState) {
                        (watchlistState as? UiState.Success)?.data?.map { it.animeId.toInt() }?.toSet().orEmpty()
                    }
                    ExploreScreen(
                        exploreState = exploreState,
                        calendarState = calendarState,
                        watchlistIds = watchlistIds,
                        filters = exploreFilters,
                        onFiltersChange = viewModel::updateExploreFilters,
                        onAnimeClick = openAnimeDetail,
                        onOpenSearch = { navController.navigate(Routes.SEARCH) },
                        onRetry = viewModel::loadExploreResults,
                        onRetryCalendar = viewModel::loadAiringCalendar,
                    )
                }

                composable(Routes.COMMUNITY) {
                    CommunityScreen(
                        postsState = communityPostsState,
                        roomsState = chatRoomsState,
                        commentsForSelectedPost = selectedPostComments,
                        unreadMessagesCount = unreadMessagesCount,
                        savedPostIds = savedPostIds,
                        onSelectPostForComments = viewModel::selectPostForComments,
                        onCreatePost = viewModel::createCommunityPost,
                        onAddComment = viewModel::addComment,
                        onCreateRoom = viewModel::createChatRoom,
                        onOpenRoom = { room ->
                            viewModel.observeRoomMessages(room.id)
                            navController.navigate(Routes.room(room.id, room.name))
                        },
                        onOpenMessages = { navController.navigate(Routes.MESSAGES) },
                        onOpenCommunities = { navController.navigate(Routes.COMMUNITIES) },
                        onToggleReaction = aiViewModel::toggleReaction,
                        onToggleSavePost = aiViewModel::toggleSavePost,
                        onReportContent = viewModel::reportContent,
                    )
                }

                composable(Routes.SEARCH) {
                    SearchScreen(
                        query = searchQuery,
                        searchState = searchState,
                        searchHistory = searchHistory,
                        semanticSummary = semanticSummary,
                        isSemanticSearching = isSemanticSearching,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSearchSubmit = viewModel::submitSearchNow,
                        onSemanticSearch = { naturalQuery ->
                            aiViewModel.runSemanticSearch(naturalQuery) { keyword ->
                                viewModel.updateSearchQuery(keyword)
                                viewModel.submitSearchNow()
                            }
                        },
                        onClearHistory = viewModel::clearSearchHistory,
                        onAnimeClick = openAnimeDetail,
                    )
                }

                composable(Routes.DOWNLOADS) {
                    DownloadsScreen(
                        downloads = downloads,
                        onRefreshStatuses = viewModel::refreshDownloads,
                        onEnqueueDownload = { stream, quality ->
                            viewModel.enqueueDownload(
                                id = "${stream.id}_$quality",
                                title = stream.title,
                                subtitle = stream.subtitle,
                                url = stream.url,
                                quality = quality,
                                licenseLabel = stream.license,
                            )
                        },
                        onPlayOffline = viewModel::openPlayer,
                        onRemoveDownload = viewModel::removeDownload,
                    )
                }

                composable(Routes.PROFILE) {
                    ProfileScreen(
                        profileState = profileState,
                        watchlistItems = (watchlistState as? UiState.Success)?.data.orEmpty(),
                        isAdmin = viewModel.isAdmin,
                        onOpenRewards = { navController.navigate(Routes.REWARDS) },
                        onOpenSubscriptions = { navController.navigate(Routes.SUBSCRIPTIONS) },
                        onOpenCreatorStudio = { navController.navigate(Routes.CREATOR) },
                        onOpenAdminConsole = { navController.navigate(Routes.ADMIN) },
                        onOpenDeveloperPortal = { navController.navigate(Routes.DEVELOPER) },
                        onOpenUpdates = { navController.navigate(Routes.UPDATES) },
                        onOpenSecurity = {
                            viewModel.refreshProviderStatuses()
                            navController.navigate(Routes.SECURITY)
                        },
                        onOpenAiAssistant = { navController.navigate(Routes.AI_ASSISTANT) },
                        onOpenSubtitleStudio = { navController.navigate(Routes.SUBTITLE_STUDIO) },
                        onOpenWatchingInsights = { navController.navigate(Routes.WATCHING_INSIGHTS) },
                        onOpenCommunities = { navController.navigate(Routes.COMMUNITIES) },
                        onOpenAiSettings = { navController.navigate(Routes.AI_SETTINGS) },
                        onOpenProfileEditor = { navController.navigate(Routes.PROFILE_EDITOR) },
                        onOpenCollections = { navController.navigate(Routes.COLLECTIONS) },
                        onOpenCaptionSettings = { navController.navigate(Routes.CAPTION_SETTINGS) },
                        onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                        onOpenMessages = { navController.navigate(Routes.MESSAGES) },
                        onUpdatePreferences = viewModel::updatePreferences,
                        onSignOut = onSignOutComplete,
                        onDeleteAccount = onDeleteAccount,
                    )
                }

                composable(
                    route = Routes.DETAIL,
                    arguments = listOf(navArgument("animeId") { type = NavType.IntType }),
                ) {
                    AnimeDetailScreen(
                        detailState = detailState,
                        watchlistItems = (watchlistState as? UiState.Success)?.data.orEmpty(),
                        onBack = { navController.popBackStack() },
                        onToggleWatchlist = viewModel::toggleWatchlist,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onOpenAnime = openAnimeDetail,
                        onPlayStream = viewModel::openPlayer,
                        onReportIssue = viewModel::reportIssue,
                    )
                }

                composable(Routes.REWARDS) {
                    RewardsScreen(
                        profileState = profileState,
                        ledgerState = coinLedgerState,
                        claimsState = rewardClaimsState,
                        platformConfigState = platformConfigState,
                        shopItems = (shopCatalogState as? UiState.Success)?.data.orEmpty(),
                        inventoryItems = (inventoryState as? UiState.Success)?.data.orEmpty(),
                        onSubmitClaim = viewModel::submitRewardClaim,
                        onToggleEquipItem = viewModel::toggleEquipInventoryItem,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.MESSAGES) {
                    MessagesInboxScreen(
                        currentUserId = viewModel.currentUserId,
                        conversationsState = conversationsState,
                        discoveredProfiles = discoveredProfiles,
                        onSearchUsers = viewModel::searchPublicProfiles,
                        onOpenConversation = { conv ->
                            val other = conv.title.ifBlank {
                                conv.memberNames.entries.firstOrNull { it.key != viewModel.currentUserId }?.value ?: "Chat"
                            }
                            viewModel.observeDirectMessages(conv.id)
                            navController.navigate(Routes.directChat(conv.id, other))
                        },
                        onStartDirectChat = { target ->
                            viewModel.startDirectConversation(target) { convId, title ->
                                viewModel.observeDirectMessages(convId)
                                navController.navigate(Routes.directChat(convId, title))
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = Routes.ROOM,
                    arguments = listOf(
                        navArgument("roomId") { type = NavType.StringType },
                        navArgument("roomName") { type = NavType.StringType },
                    ),
                ) { entry ->
                    val roomId = entry.arguments?.getString("roomId").orEmpty()
                    val roomName = android.net.Uri.decode(entry.arguments?.getString("roomName").orEmpty())
                    ChatRoomThreadScreen(
                        roomName = roomName,
                        currentUserId = viewModel.currentUserId,
                        messages = activeRoomMessages,
                        onSendMessage = { body, spoiler -> viewModel.sendRoomMessage(roomId, body, spoiler) },
                        onDeleteOwnMessage = { msgId -> viewModel.deleteOwnRoomMessage(roomId, msgId) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = Routes.DIRECT_CHAT,
                    arguments = listOf(
                        navArgument("conversationId") { type = NavType.StringType },
                        navArgument("title") { type = NavType.StringType },
                    ),
                ) { entry ->
                    val convId = entry.arguments?.getString("conversationId").orEmpty()
                    val title = android.net.Uri.decode(entry.arguments?.getString("title").orEmpty())
                    DirectChatThreadScreen(
                        title = title,
                        currentUserId = viewModel.currentUserId,
                        messages = activeDirectMessages,
                        onSendMessage = { body -> viewModel.sendDirectMessage(convId, body) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.CAPTION_SETTINGS) {
                    CaptionSettingsScreen(
                        currentSettings = captionSettings,
                        onSave = viewModel::saveCaptionSettings,
                        onReset = viewModel::resetCaptionSettings,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.NOTIFICATIONS) {
                    NotificationsScreen(
                        notificationsState = notificationsState,
                        onMarkRead = viewModel::markNotificationRead,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.PROFILE_EDITOR) {
                    ProfileEditorScreen(
                        profile = (profileState as? UiState.Success)?.data,
                        onSaveProfile = viewModel::saveProfileV2,
                        onQueueImageMetadata = viewModel::queueGalleryMetadata,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.COLLECTIONS) {
                    CollectionsScreen(
                        collectionsState = collectionsState,
                        onCreateCollection = viewModel::createCollection,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.SUBSCRIPTIONS) {
                    SubscriptionsScreen(
                        profileState = profileState,
                        billingState = billingState,
                        platformConfigState = platformConfigState,
                        membershipStatus = membershipStatus,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.AI_ASSISTANT) {
                    AiAssistantScreen(
                        settings = aiSettings,
                        conversations = aiConversations,
                        messages = aiMessages,
                        streamState = aiStreamState,
                        activeConversationId = activeConversationId,
                        isListeningVoice = isListeningVoice,
                        onSendMessage = { prompt ->
                            aiViewModel.sendPrompt(prompt, userContextSummary)
                        },
                        onStopGenerating = aiViewModel::stopGenerating,
                        onRetryLast = { aiViewModel.retryLast(userContextSummary) },
                        onNewConversation = aiViewModel::startNewConversation,
                        onSelectConversation = aiViewModel::selectConversation,
                        onDeleteConversation = aiViewModel::deleteConversation,
                        onStartVoiceInput = {
                            aiViewModel.startVoiceInput { transcript ->
                                if (transcript.isNotBlank()) {
                                    aiViewModel.sendPrompt(transcript, userContextSummary)
                                }
                            }
                        },
                        onStopVoiceInput = aiViewModel::stopVoiceInput,
                        onSpeakText = aiViewModel::speakText,
                        onStopSpeaking = aiViewModel::stopSpeaking,
                        onOpenSettings = { navController.navigate(Routes.AI_SETTINGS) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.SUBTITLE_STUDIO) {
                    AiSubtitleStudioScreen(
                        cues = subtitleCues,
                        isTranslating = isTranslatingSubtitles,
                        errorMessage = subtitleError,
                        onImportRaw = aiViewModel::importSubtitles,
                        onTranslate = aiViewModel::translateSubtitles,
                        onUpdateCueTranslation = aiViewModel::updateCueTranslation,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.AI_SETTINGS) {
                    AiSettingsScreen(
                        settings = aiSettings,
                        usage = aiUsageSummary,
                        onUpdateSettings = aiViewModel::updateAiSettings,
                        onClearRecommendationSignals = aiViewModel::clearRecommendationSignals,
                        onDeleteAllConversations = aiViewModel::deleteAllConversations,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.WATCHING_INSIGHTS) {
                    val insights = remember(watchlistState, historyState, collectionsState) {
                        aiViewModel.buildInsights(
                            watchlist = (watchlistState as? UiState.Success)?.data.orEmpty(),
                            history = (historyState as? UiState.Success)?.data.orEmpty(),
                            collectionCount = (collectionsState as? UiState.Success)?.data?.size ?: 0,
                        )
                    }
                    PersonalInsightsScreen(
                        insights = insights,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.COMMUNITIES) {
                    CommunitiesScreen(
                        communities = communities,
                        currentUserId = viewModel.currentUserId,
                        onCreateCommunity = aiViewModel::createCommunity,
                        onJoinCommunity = aiViewModel::joinCommunity,
                        onLeaveCommunity = aiViewModel::leaveCommunity,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.CREATOR) {
                    CreatorStudioScreen(
                        submissionsState = myCreatorSubmissionsState,
                        platformConfigState = platformConfigState,
                        onSubmitContent = viewModel::submitCreatorContent,
                        onUpdateContent = viewModel::updateCreatorContent,
                        onDeleteContent = viewModel::deleteCreatorContent,
                        onPreviewStream = viewModel::openPlayer,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.DEVELOPER) {
                    DeveloperPortalScreen(
                        apps = developerApps,
                        auditLogs = developerAuditLogs,
                        integrations = serviceIntegrations,
                        checkingIntegrations = checkingIntegrations,
                        docs = viewModel.apiDocs,
                        lastTestResponse = lastApiTestResponse,
                        oneTimeCredential = oneTimeCredential,
                        onDismissCredential = viewModel::dismissOneTimeCredential,
                        onRefreshIntegrations = viewModel::refreshServiceIntegrations,
                        onRegisterApp = viewModel::registerDeveloperApp,
                        onRotateKey = viewModel::rotateDeveloperKey,
                        onToggleAppStatus = viewModel::setDeveloperAppStatus,
                        onRunEndpointTest = viewModel::runControlledApiTest,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.UPDATES) {
                    UpdateCentreScreen(
                        isAdmin = viewModel.isAdmin,
                        releases = appReleases,
                        updateResult = updateCheckResult,
                        isChecking = checkingUpdates,
                        onCheckUpdates = viewModel::checkForUpdates,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.SECURITY) {
                    val user = Firebase.auth.currentUser
                    SecurityCentreScreen(
                        email = user?.email.orEmpty(),
                        emailVerified = user?.isEmailVerified == true,
                        currentSessionId = viewModel.currentSessionId,
                        providers = linkedProviderStatuses,
                        sessions = activeSessions,
                        securityEvents = securityEvents,
                        onChangePassword = viewModel::changePassword,
                        onChangeEmail = viewModel::requestEmailChange,
                        onRevokeSession = viewModel::revokeSession,
                        onRevokeOtherSessions = viewModel::revokeOtherSessions,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.ADMIN) {
                    val pendingCount = (adminSubmissionsState as? UiState.Success)?.data
                        ?.count { it.status == "PENDING_REVIEW" || it.status == "PENDING" } ?: 0
                    AdminConsoleScreen(
                        isAdmin = viewModel.isAdmin,
                        platformConfigState = platformConfigState,
                        adminSubmissionsState = adminSubmissionsState,
                        adminDeveloperApps = adminDeveloperApps,
                        providerStatuses = linkedProviderStatuses,
                        pendingReviewCount = pendingCount,
                        onSaveConfig = viewModel::adminSavePlatformConfig,
                        onSaveHeroSlide = viewModel::adminSaveFeaturedSlide,
                        onReviewSubmission = viewModel::adminReviewSubmission,
                        onRevokeDeveloperApp = { appId -> viewModel.setDeveloperAppStatus(appId, "REVOKED") },
                        onPublishRelease = viewModel::adminPublishRelease,
                        onBack = { navController.popBackStack() },
                    )
                }
            }

            // Floating Compact Anime Assistant Button
            AnimatedVisibility(
                visible = showBottomBar && aiSettings.assistantEnabled,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 96.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(EmberOrange)
                        .border(1.dp, TextOnAccent.copy(alpha = 0.28f), CircleShape)
                        .clickable { navController.navigate(Routes.AI_ASSISTANT) { launchSingleTop = true } }
                        .testTag("floating_ai_assistant_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "Open Anime Assistant",
                        tint = TextOnAccent,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Floating Apple Liquid Glass Bottom Navigation Capsule
            AnimatedVisibility(
                visible = showBottomBar,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(140)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                GlassNavigationBar(
                    destinations = MAIN_DESTINATIONS,
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }

            // Fullscreen Media3 ExoPlayer Overlay
            val playerTarget = activePlayer
            if (playerTarget != null) {
                VideoPlayerScreen(
                    target = playerTarget,
                    onSaveProgress = { pos, dur -> viewModel.saveProgress(playerTarget, pos, dur) },
                    onClose = viewModel::closePlayer,
                )
            }

            // Floating Liquid Glass Toast Notification
            GlassNotification(
                message = notification?.text,
                type = notification?.type ?: GlassNotificationType.INFO,
                onDismiss = viewModel::dismissNotice,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 56.dp),
            )
        }
    }
}
