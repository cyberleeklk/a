package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.ai.AIConversationRepository
import com.example.ai.AIModelRouter
import com.example.ai.AIUsageRepository
import com.example.ai.AiVoiceManager
import com.example.ai.AnimeAssistantRepository
import com.example.ai.AnimeRecommendationRepository
import com.example.ai.CommunityAIRepository
import com.example.ai.CreatorAIRepository
import com.example.ai.FirebaseGeminiProvider
import com.example.ai.SemanticAnimeSearchRepository
import com.example.ai.SubtitleAIRepository
import com.example.auth.EmailAuthRepository
import com.example.data.deathlegion.DeathLegionApiClient
import com.example.data.deathlegion.DeathLegionAuthRepository
import com.example.data.deathlegion.DeathLegionDeveloperRepository
import com.example.data.deathlegion.DeathLegionMediaRepository
import com.example.data.deathlegion.DeathLegionNotificationRepository
import com.example.data.deathlegion.DeathLegionStorageRepository
import com.example.data.deathlegion.DeathLegionUserRepository
import com.example.data.local.AiPreferencesStore
import com.example.data.local.CaptionPreferencesStore
import com.example.data.local.DeathAnimeDatabase
import com.example.data.local.OnboardingPreferencesStore
import com.example.data.repository.AnimeRepository
import com.example.data.repository.CloudRepository
import com.example.data.repository.SocialRepository
import com.example.data.repository.SocialV17Repository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class DeathAnimeApp : Application(), ImageLoaderFactory {

    lateinit var database: DeathAnimeDatabase
        private set

    lateinit var animeRepository: AnimeRepository
        private set

    lateinit var firestore: FirebaseFirestore
        private set

    lateinit var cloudRepository: CloudRepository
        private set

    lateinit var socialRepository: SocialRepository
        private set

    lateinit var captionPreferencesStore: CaptionPreferencesStore
        private set

    lateinit var onboardingPreferencesStore: OnboardingPreferencesStore
        private set

    lateinit var emailAuthRepository: EmailAuthRepository
        private set

    lateinit var secureSessionStore: com.example.auth.SecureSessionStore
        private set

    lateinit var securityRepository: com.example.auth.SecurityRepository
        private set

    lateinit var multiProviderAuthCoordinator: com.example.auth.MultiProviderAuthCoordinator
        private set

    // Death Legion API Ecosystem modules
    lateinit var deathLegionApiClient: DeathLegionApiClient
        private set

    lateinit var deathLegionAuthRepository: DeathLegionAuthRepository
        private set

    lateinit var deathLegionUserRepository: DeathLegionUserRepository
        private set

    lateinit var deathLegionMediaRepository: DeathLegionMediaRepository
        private set

    lateinit var deathLegionNotificationRepository: DeathLegionNotificationRepository
        private set

    lateinit var deathLegionStorageRepository: DeathLegionStorageRepository
        private set

    lateinit var deathLegionDeveloperRepository: DeathLegionDeveloperRepository
        private set

    // V16 AI Intelligence layer
    lateinit var aiPreferencesStore: AiPreferencesStore
        private set

    lateinit var aiConversationRepository: AIConversationRepository
        private set

    lateinit var aiUsageRepository: AIUsageRepository
        private set

    lateinit var animeAssistantRepository: AnimeAssistantRepository
        private set

    lateinit var animeRecommendationRepository: AnimeRecommendationRepository
        private set

    lateinit var semanticAnimeSearchRepository: SemanticAnimeSearchRepository
        private set

    lateinit var subtitleAIRepository: SubtitleAIRepository
        private set

    lateinit var communityAIRepository: CommunityAIRepository
        private set

    lateinit var creatorAIRepository: CreatorAIRepository
        private set

    lateinit var aiVoiceManager: AiVoiceManager
        private set

    // V17 Social Network & Communities repository
    lateinit var socialV17Repository: SocialV17Repository
        private set

    override fun onCreate() {
        super.onCreate()
        database = DeathAnimeDatabase.getInstance(this)
        animeRepository = AnimeRepository(context = this, dao = database.dao())
        val databaseId = getString(R.string.firestore_database_id)
        firestore = FirebaseFirestore.getInstance(databaseId)
        val firebaseAuth = Firebase.auth
        cloudRepository = CloudRepository(db = firestore)
        socialRepository = SocialRepository(db = firestore)
        captionPreferencesStore = CaptionPreferencesStore(this)
        onboardingPreferencesStore = OnboardingPreferencesStore(this)
        emailAuthRepository = EmailAuthRepository()
        secureSessionStore = com.example.auth.SecureSessionStore(this)
        securityRepository = com.example.auth.SecurityRepository(
            db = firestore,
            auth = firebaseAuth,
            sessionStore = secureSessionStore,
            appVersion = BuildConfig.VERSION_NAME,
        )

        // No invented endpoints: external API gateway baseUrl stays empty until configured.
        deathLegionApiClient = DeathLegionApiClient(
            baseUrl = "",
            tokenProvider = {
                try {
                    firebaseAuth.currentUser?.getIdToken(false)?.await()?.token
                } catch (_: Exception) {
                    null
                }
            },
        )
        multiProviderAuthCoordinator = com.example.auth.MultiProviderAuthCoordinator(
            dlApiClient = deathLegionApiClient,
            googleWebClientId = "",
            facebookAppId = "",
        )
        deathLegionAuthRepository = DeathLegionAuthRepository(auth = firebaseAuth, apiClient = deathLegionApiClient)
        deathLegionUserRepository = DeathLegionUserRepository(db = firestore, auth = firebaseAuth)
        deathLegionMediaRepository = DeathLegionMediaRepository(animeRepository = animeRepository)
        deathLegionNotificationRepository = DeathLegionNotificationRepository(db = firestore, auth = firebaseAuth)
        deathLegionStorageRepository = DeathLegionStorageRepository(storageApiBaseUrl = "")
        deathLegionDeveloperRepository = DeathLegionDeveloperRepository(
            db = firestore,
            auth = firebaseAuth,
            apiClient = deathLegionApiClient,
        )

        // V16 AI Layer (lazy Gemini models via Firebase AI Logic; App Check runs in MainActivity.onCreate)
        val geminiProvider = FirebaseGeminiProvider()
        val aiRouter = AIModelRouter(provider = geminiProvider)
        aiPreferencesStore = AiPreferencesStore(this)
        aiConversationRepository = AIConversationRepository(db = firestore, auth = firebaseAuth)
        aiUsageRepository = AIUsageRepository(db = firestore, auth = firebaseAuth)
        animeAssistantRepository = AnimeAssistantRepository(router = aiRouter)
        animeRecommendationRepository = AnimeRecommendationRepository(router = aiRouter)
        semanticAnimeSearchRepository = SemanticAnimeSearchRepository(router = aiRouter)
        subtitleAIRepository = SubtitleAIRepository(router = aiRouter)
        communityAIRepository = CommunityAIRepository(router = aiRouter)
        creatorAIRepository = CreatorAIRepository(router = aiRouter)
        aiVoiceManager = AiVoiceManager(this)

        // V17 Social Network repository
        socialV17Repository = SocialV17Repository(db = firestore, auth = firebaseAuth)
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(128L * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
}
