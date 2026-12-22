package com.example.data.deathlegion

import com.example.BuildConfig
import com.example.data.repository.AnimeRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object CredentialSecurityHelper {
    private val random = SecureRandom()

    fun generateCredential(): GeneratedCredential {
        val idBytes = ByteArray(9)
        val secretBytes = ByteArray(24)
        random.nextBytes(idBytes)
        random.nextBytes(secretBytes)
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val publicAppId = "dl_app_" + encoder.encodeToString(idBytes)
        val oneTimeSecret = "dls_" + encoder.encodeToString(secretBytes)
        val prefix = oneTimeSecret.take(10)
        val hash = sha256Hex(oneTimeSecret)
        return GeneratedCredential(
            publicAppId = publicAppId,
            oneTimeSecret = oneTimeSecret,
            keyPrefix = prefix,
            keyHashSha256 = hash,
        )
    }

    fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isValidCallbackUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.isEmpty() || trimmed.startsWith("https://")
    }
}

class DeathLegionAuthRepository(
    private val auth: FirebaseAuth,
    private val apiClient: DeathLegionApiClient,
) {
    val isSignedIn: Boolean get() = auth.currentUser != null
    val isVerified: Boolean get() = auth.currentUser?.isEmailVerified == true
    val currentUid: String? get() = auth.currentUser?.uid

    suspend fun getIdTokenOrNull(): String? = try {
        auth.currentUser?.getIdToken(false)?.await()?.token
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    suspend fun checkHealth(): ServiceIntegrationStatus {
        val start = System.currentTimeMillis()
        val user = auth.currentUser
        return when {
            user == null -> ServiceIntegrationStatus(
                id = "auth",
                name = "Account & Sign-In",
                description = "Email sign-in and session verification",
                state = ConnectionState.AUTH_REQUIRED,
                detail = "No active signed-in session.",
            )
            !user.isEmailVerified -> ServiceIntegrationStatus(
                id = "auth",
                name = "Account & Sign-In",
                description = "Email sign-in and session verification",
                state = ConnectionState.AUTH_REQUIRED,
                detail = "Signed in, awaiting email verification.",
            )
            else -> {
                val tokenOk = getIdTokenOrNull() != null
                val detail = if (apiClient.isConfigured) {
                    "Verified session and external API configured."
                } else {
                    "Verified session active."
                }
                ServiceIntegrationStatus(
                    id = "auth",
                    name = "Account & Sign-In",
                    description = "Email sign-in and session verification",
                    state = if (tokenOk) ConnectionState.CONNECTED else ConnectionState.UNAVAILABLE,
                    detail = if (tokenOk) detail else "Could not refresh session token.",
                    latencyMs = System.currentTimeMillis() - start,
                )
            }
        }
    }
}

class DeathLegionUserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    suspend fun checkHealth(): ServiceIntegrationStatus {
        val uid = auth.currentUser?.uid ?: return ServiceIntegrationStatus(
            id = "user",
            name = "User Profiles",
            description = "Profile sync, preferences, and privacy",
            state = ConnectionState.AUTH_REQUIRED,
            detail = "Sign in to verify profile access.",
        )
        val start = System.currentTimeMillis()
        return try {
            val snap = db.collection("users").document(uid).get().await()
            val elapsed = System.currentTimeMillis() - start
            ServiceIntegrationStatus(
                id = "user",
                name = "User Profiles",
                description = "Profile sync, preferences, and privacy",
                state = ConnectionState.CONNECTED,
                detail = if (snap.exists()) "Profile document reachable." else "Profile ready to initialize.",
                latencyMs = elapsed,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            val mapped = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                ConnectionState.PERMISSION_DENIED
            } else {
                ConnectionState.UNAVAILABLE
            }
            ServiceIntegrationStatus(
                id = "user",
                name = "User Profiles",
                description = "Profile sync, preferences, and privacy",
                state = mapped,
                detail = e.code.name.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                latencyMs = System.currentTimeMillis() - start,
            )
        } catch (_: Exception) {
            ServiceIntegrationStatus(
                id = "user",
                name = "User Profiles",
                description = "Profile sync, preferences, and privacy",
                state = ConnectionState.UNAVAILABLE,
                detail = "Could not reach user profile service.",
                latencyMs = System.currentTimeMillis() - start,
            )
        }
    }
}

class DeathLegionMediaRepository(
    private val animeRepository: AnimeRepository,
) {
    suspend fun checkHealth(): ServiceIntegrationStatus {
        val start = System.currentTimeMillis()
        return animeRepository.loadAiringSchedule(daysAhead = 1).fold(
            onSuccess = { list ->
                ServiceIntegrationStatus(
                    id = "media",
                    name = "Anime Catalogue",
                    description = "Metadata, artwork, and airing schedule",
                    state = ConnectionState.CONNECTED,
                    detail = "Live schedule reachable (${list.size} entries today).",
                    latencyMs = System.currentTimeMillis() - start,
                )
            },
            onFailure = {
                ServiceIntegrationStatus(
                    id = "media",
                    name = "Anime Catalogue",
                    description = "Metadata, artwork, and airing schedule",
                    state = ConnectionState.UNAVAILABLE,
                    detail = "Catalogue service could not be reached.",
                    latencyMs = System.currentTimeMillis() - start,
                )
            },
        )
    }
}

class DeathLegionNotificationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
) {
    suspend fun checkHealth(): ServiceIntegrationStatus {
        val uid = auth.currentUser?.uid ?: return ServiceIntegrationStatus(
            id = "notifications",
            name = "Notifications",
            description = "Account alerts and release announcements",
            state = ConnectionState.AUTH_REQUIRED,
            detail = "Sign in to verify notification inbox.",
        )
        val start = System.currentTimeMillis()
        return try {
            val snap = db.collection("users").document(uid).collection("notifications").limit(1).get().await()
            ServiceIntegrationStatus(
                id = "notifications",
                name = "Notifications",
                description = "Account alerts and release announcements",
                state = ConnectionState.CONNECTED,
                detail = if (snap.isEmpty) "Inbox reachable (no unread alerts)." else "Inbox active.",
                latencyMs = System.currentTimeMillis() - start,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            ServiceIntegrationStatus(
                id = "notifications",
                name = "Notifications",
                description = "Account alerts and release announcements",
                state = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) ConnectionState.PERMISSION_DENIED else ConnectionState.UNAVAILABLE,
                detail = "Could not verify notification inbox.",
                latencyMs = System.currentTimeMillis() - start,
            )
        } catch (_: Exception) {
            ServiceIntegrationStatus(
                id = "notifications",
                name = "Notifications",
                description = "Account alerts and release announcements",
                state = ConnectionState.UNAVAILABLE,
                detail = "Notification service unavailable.",
                latencyMs = System.currentTimeMillis() - start,
            )
        }
    }
}

class DeathLegionStorageRepository(
    private val storageApiBaseUrl: String = "",
) {
    fun checkHealth(): ServiceIntegrationStatus =
        if (storageApiBaseUrl.startsWith("https://")) {
            ServiceIntegrationStatus(
                id = "storage",
                name = "Media Storage",
                description = "Cloud image and creator video hosting",
                state = ConnectionState.UNAVAILABLE,
                detail = "Configured endpoint requires server-side upload verification.",
            )
        } else {
            ServiceIntegrationStatus(
                id = "storage",
                name = "Media Storage",
                description = "Cloud image and creator video hosting",
                state = ConnectionState.NOT_CONFIGURED,
                detail = "Cloud file storage is not provisioned yet. Local previews only.",
            )
        }
}

class DeathLegionDeveloperRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val apiClient: DeathLegionApiClient,
) {
    fun observeMyApps(userId: String): Flow<List<DeveloperApplication>> =
        db.collection("developerApps")
            .whereEqualTo("ownerUid", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(DeveloperApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }

    fun observeAllAppsForAdmin(): Flow<List<DeveloperApplication>> =
        db.collection("developerApps")
            .snapshots()
            .map { snap ->
                snap.toObjects(DeveloperApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }

    fun observeMyAuditLogs(userId: String): Flow<List<DeveloperAuditLog>> =
        db.collection("developerAuditLogs")
            .whereEqualTo("ownerUid", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(DeveloperAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }

    fun observeAppReleases(): Flow<List<AppReleaseInfo>> =
        db.collection("appReleases")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppReleaseInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.published }
                    .sortedByDescending { it.versionCode }
            }
            .catch { emit(emptyList()) }

    suspend fun registerApp(
        name: String,
        description: String,
        callbackUrl: String,
        scopes: List<String>,
    ): Result<GeneratedCredential> = try {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val cleanName = name.trim()
        require(cleanName.length in 2..60) { "App name must be 2–60 characters." }
        require(CredentialSecurityHelper.isValidCallbackUrl(callbackUrl)) { "Callback URL must use HTTPS." }
        val filteredScopes = scopes.filter { it in DeathLegionScopes.VALID_SET }.distinct()
        require(filteredScopes.isNotEmpty()) { "Select at least one permission scope." }

        val cred = CredentialSecurityHelper.generateCredential()
        val docRef = db.collection("developerApps").document()
        docRef.set(
            mapOf(
                "ownerUid" to uid,
                "name" to cleanName,
                "description" to description.trim().take(300),
                "callbackUrl" to callbackUrl.trim().take(300),
                "scopes" to filteredScopes,
                "publicAppId" to cred.publicAppId,
                "keyPrefix" to cred.keyPrefix,
                "keyHashSha256" to cred.keyHashSha256,
                "keyRotatedAtMs" to System.currentTimeMillis(),
                "status" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        logAudit(uid, docRef.id, "APP_CREATED", "Registered $cleanName with ${filteredScopes.size} scopes.")
        Result.success(cred)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun rotateCredential(appId: String): Result<GeneratedCredential> = try {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val cred = CredentialSecurityHelper.generateCredential()
        db.collection("developerApps").document(appId).update(
            mapOf(
                "keyPrefix" to cred.keyPrefix,
                "keyHashSha256" to cred.keyHashSha256,
                "keyRotatedAtMs" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        logAudit(uid, appId, "KEY_ROTATED", "Rotated key to prefix ${cred.keyPrefix}...")
        Result.success(cred)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun setAppStatus(appId: String, status: String): Result<Unit> = try {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        require(status in setOf("ACTIVE", "DISABLED", "REVOKED")) { "Invalid status." }
        db.collection("developerApps").document(appId).update(
            mapOf(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        logAudit(uid, appId, "STATUS_$status", "Updated app status to $status.")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun publishRelease(release: AppReleaseInfo): Result<Unit> = try {
        require(release.versionName.isNotBlank()) { "Version name is required." }
        require(release.versionCode > 0L) { "Version code must be positive." }
        val docId = "v${release.versionCode}_${release.channel.lowercase()}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        db.collection("appReleases").document(docId).set(
            mapOf(
                "versionName" to release.versionName.trim().take(40),
                "versionCode" to release.versionCode,
                "channel" to release.channel.uppercase(),
                "releaseDate" to release.releaseDate.trim().take(32),
                "minSupportedVersionCode" to release.minSupportedVersionCode.coerceAtLeast(1L),
                "features" to release.features.take(15),
                "improvements" to release.improvements.take(15),
                "fixes" to release.fixes.take(15),
                "securityNotes" to release.securityNotes.take(10),
                "knownIssues" to release.knownIssues.take(10),
                "securityUpdate" to release.securityUpdate,
                "storeUrl" to release.storeUrl.trim().take(400),
                "apkUrl" to release.apkUrl.trim().take(400),
                "packageId" to release.packageId.trim().ifBlank { BuildConfig.APPLICATION_ID }.take(120),
                "sha256Hex" to release.sha256Hex.trim().take(64),
                "signingCertSha256" to release.signingCertSha256.trim().take(64),
                "published" to true,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun checkForUpdates(channel: UpdateChannel): UpdateCheckResult {
        return try {
            val snap = db.collection("appReleases").get().await()
            val releases = snap.toObjects(AppReleaseInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.published && it.channel.equals(channel.wireName, ignoreCase = true) }
                .sortedByDescending { it.versionCode }
            val latest = releases.firstOrNull()
                ?: return UpdateCheckResult.NoReleasesPublished(channel)
            if (latest.versionCode > BuildConfig.VERSION_CODE.toLong()) {
                val verification = UpdateManifestVerifier.verify(
                    release = latest,
                    currentPackageId = BuildConfig.APPLICATION_ID,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                )
                UpdateCheckResult.UpdateAvailable(
                    release = latest,
                    channel = channel,
                    isRequired = BuildConfig.VERSION_CODE.toLong() < latest.minSupportedVersionCode,
                    manifestVerified = verification.isVerified,
                    verificationReason = verification.reason,
                )
            } else {
                UpdateCheckResult.UpToDate(latest = latest, channel = channel)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.localizedMessage ?: "Couldn't check for updates.")
        }
    }

    suspend fun checkExternalApiHealth(): ServiceIntegrationStatus {
        if (!apiClient.isConfigured) {
            return ServiceIntegrationStatus(
                id = "external_api",
                name = "External API Gateway",
                description = "Optional custom REST endpoint",
                state = ConnectionState.NOT_CONFIGURED,
                detail = "No external API base URL is configured in this build.",
            )
        }
        val res = apiClient.get("/health", requireAuth = false, maxRetries = 0)
        return ServiceIntegrationStatus(
            id = "external_api",
            name = "External API Gateway",
            description = "Optional custom REST endpoint",
            state = res.connectionState,
            detail = res.errorMessage ?: "Responded HTTP ${res.statusCode}.",
            latencyMs = res.durationMs,
        )
    }

    suspend fun runControlledTest(doc: ApiEndpointDoc): ApiTestResponse {
        val start = System.currentTimeMillis()
        if (!doc.liveRunnable) {
            val res = apiClient.get(doc.path, requireAuth = doc.authRequired, maxRetries = 0)
            return ApiTestResponse(
                endpointId = doc.id,
                statusCode = res.statusCode,
                durationMs = res.durationMs,
                ok = res.ok,
                summary = res.errorMessage ?: "HTTP ${res.statusCode}",
                bodyPreview = res.body.ifBlank { res.connectionState.label },
            )
        }
        return try {
            val uid = auth.currentUser?.uid
            when (doc.id) {
                "profile_get" -> {
                    if (uid == null) {
                        ApiTestResponse(doc.id, 401, 0L, false, "Sign in required", "No active session.")
                    } else {
                        val snap = db.collection("users").document(uid).get().await()
                        val elapsed = System.currentTimeMillis() - start
                        val preview = buildString {
                            append("{\n")
                            append("  \"exists\": ${snap.exists()},\n")
                            append("  \"planTier\": \"${snap.getString("planTier") ?: "FREE"}\",\n")
                            append("  \"preferredAudio\": \"${snap.getString("preferredAudio") ?: "SUB"}\"\n")
                            append("}")
                        }
                        ApiTestResponse(doc.id, 200, elapsed, true, "OK", preview)
                    }
                }
                "apps_list" -> {
                    if (uid == null) {
                        ApiTestResponse(doc.id, 401, 0L, false, "Sign in required", "No active session.")
                    } else {
                        val snap = db.collection("developerApps").whereEqualTo("ownerUid", uid).get().await()
                        val elapsed = System.currentTimeMillis() - start
                        ApiTestResponse(doc.id, 200, elapsed, true, "OK", "{\n  \"count\": ${snap.size()}\n}")
                    }
                }
                "releases_list" -> {
                    val snap = db.collection("appReleases").get().await()
                    val elapsed = System.currentTimeMillis() - start
                    ApiTestResponse(doc.id, 200, elapsed, true, "OK", "{\n  \"publishedCount\": ${snap.size()}\n}")
                }
                else -> ApiTestResponse(doc.id, null, 0L, false, "Read-only", "Not runnable in app.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ApiTestResponse(
                endpointId = doc.id,
                statusCode = 500,
                durationMs = System.currentTimeMillis() - start,
                ok = false,
                summary = e.localizedMessage ?: "Error",
                bodyPreview = "",
            )
        }
    }

    fun getImplementedDocs(): List<ApiEndpointDoc> = listOf(
        ApiEndpointDoc(
            id = "profile_get",
            method = "READ",
            path = "/users/{uid}",
            summary = "Read the signed-in user's profile and playback preferences.",
            scope = "profile:read",
            authRequired = true,
            rateLimit = "60 req / min",
            sampleResponse = "{ \"exists\": true, \"planTier\": \"FREE\", \"preferredAudio\": \"SUB\" }",
            liveRunnable = true,
        ),
        ApiEndpointDoc(
            id = "apps_list",
            method = "LIST",
            path = "/developerApps?ownerUid={uid}",
            summary = "List registered developer applications owned by the current account.",
            scope = "creator:read",
            authRequired = true,
            rateLimit = "30 req / min",
            sampleResponse = "{ \"count\": 0 }",
            liveRunnable = true,
        ),
        ApiEndpointDoc(
            id = "releases_list",
            method = "LIST",
            path = "/appReleases",
            summary = "Fetch published release metadata and changelog entries.",
            scope = "media:read",
            authRequired = true,
            rateLimit = "30 req / min",
            sampleResponse = "{ \"publishedCount\": 0 }",
            liveRunnable = true,
        ),
        ApiEndpointDoc(
            id = "gateway_health",
            method = "GET",
            path = "/health",
            summary = "External API gateway health probe (requires configured HTTPS base URL).",
            scope = "none",
            authRequired = false,
            rateLimit = "10 req / min",
            sampleResponse = "{ \"status\": \"ok\" }",
            liveRunnable = false,
        ),
    )

    private suspend fun logAudit(uid: String, appId: String, action: String, detail: String) {
        try {
            db.collection("developerAuditLogs").add(
                mapOf(
                    "ownerUid" to uid,
                    "appId" to appId,
                    "action" to action,
                    "detail" to detail.take(240),
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        } catch (_: Exception) {
            // Best-effort audit record
        }
    }
}
