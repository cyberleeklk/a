package com.example.data.deathlegion

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Honest connection states for Death Legion services.
 * Never report CONNECTED without a passing verification check.
 */
enum class ConnectionState(val label: String) {
    CONNECTED("Connected"),
    NOT_CONFIGURED("Not configured"),
    AUTH_REQUIRED("Sign in required"),
    UNAVAILABLE("Unavailable"),
    PERMISSION_DENIED("Permission denied"),
}

@Immutable
data class ServiceIntegrationStatus(
    val id: String,
    val name: String,
    val description: String,
    val state: ConnectionState,
    val detail: String,
    val checkedAtMs: Long = System.currentTimeMillis(),
    val latencyMs: Long? = null,
)

enum class UpdateChannel(val wireName: String, val label: String) {
    STABLE("STABLE", "Stable"),
    BETA("BETA", "Beta"),
    INTERNAL("INTERNAL", "Internal"),
}

/**
 * 10-step real processing pipeline shown honestly inside Creator Studio.
 * Content never displays as published unless stage == PUBLISHED and status == APPROVED.
 */
enum class CreatorProcessingStage(val stepIndex: Int, val label: String) {
    UPLOAD_RECEIVED(1, "Upload received"),
    FILE_VALIDATED(2, "File validated"),
    SECURITY_SCAN(3, "Security scan"),
    METADATA_EXTRACTED(4, "Metadata extracted"),
    THUMBNAIL_READY(5, "Thumbnail ready"),
    TRANSCODING(6, "Transcoding"),
    SUBTITLES_PROCESSED(7, "Subtitles processed"),
    MODERATION_REVIEW(8, "Review"),
    PUBLISHING_APPROVED(9, "Approved"),
    PUBLISHED(10, "Published"),
    DRAFT(0, "Draft"),
    CHANGES_REQUESTED(0, "Changes requested");

    companion object {
        fun fromWire(value: String?, status: String): CreatorProcessingStage {
            val match = entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
            if (match != null) return match
            return when (status.uppercase()) {
                "DRAFT" -> DRAFT
                "APPROVED" -> PUBLISHED
                "REJECTED" -> CHANGES_REQUESTED
                else -> MODERATION_REVIEW
            }
        }
    }
}

@Keep
@IgnoreExtraProperties
data class DeveloperApplication(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val description: String = "",
    val callbackUrl: String = "",
    val scopes: List<String> = emptyList(),
    val publicAppId: String = "",
    val keyPrefix: String = "",
    val keyHashSha256: String = "",
    val keyRotatedAtMs: Long = 0L,
    val status: String = "ACTIVE", // ACTIVE, DISABLED, REVOKED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeveloperAuditLog(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val appId: String = "",
    val action: String = "",
    val detail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

/**
 * Generated once upon credential creation or rotation.
 * The raw secret is shown to the developer ONCE and is never persisted or logged.
 */
data class GeneratedCredential(
    val publicAppId: String,
    val oneTimeSecret: String,
    val keyPrefix: String,
    val keyHashSha256: String,
)

@Keep
@IgnoreExtraProperties
data class AppReleaseInfo(
    @DocumentId val id: String = "",
    val versionName: String = "",
    val versionCode: Long = 0L,
    val channel: String = "STABLE",
    val releaseDate: String = "",
    val minSupportedVersionCode: Long = 1L,
    val features: List<String> = emptyList(),
    val improvements: List<String> = emptyList(),
    val fixes: List<String> = emptyList(),
    val securityNotes: List<String> = emptyList(),
    val knownIssues: List<String> = emptyList(),
    val securityUpdate: Boolean = false,
    val storeUrl: String = "",
    val apkUrl: String = "",
    val packageId: String = "",
    val sha256Hex: String = "",
    val signingCertSha256: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface UpdateCheckResult {
    data class UpToDate(val latest: AppReleaseInfo?, val channel: UpdateChannel) : UpdateCheckResult
    data class UpdateAvailable(
        val release: AppReleaseInfo,
        val channel: UpdateChannel,
        val isRequired: Boolean,
        val manifestVerified: Boolean,
        val verificationReason: String,
    ) : UpdateCheckResult
    data class NoReleasesPublished(val channel: UpdateChannel) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

data class ManifestVerification(
    val isVerified: Boolean,
    val reason: String,
)

/**
 * Pure verification checks for direct APK update manifests.
 * Never accepts non-HTTPS URLs, mismatched package IDs, older builds, or missing hashes/certs.
 */
object UpdateManifestVerifier {
    private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")

    fun verify(
        release: AppReleaseInfo,
        currentPackageId: String,
        currentVersionCode: Int,
    ): ManifestVerification {
        if (release.versionCode <= currentVersionCode.toLong()) {
            return ManifestVerification(false, "This build is not newer than your installed version.")
        }
        if (release.storeUrl.isNotBlank() && release.storeUrl.startsWith("https://")) {
            return ManifestVerification(true, "Official store update link verified.")
        }
        if (release.apkUrl.isBlank()) {
            return ManifestVerification(false, "No verified download link is attached to this release.")
        }
        if (!release.apkUrl.startsWith("https://")) {
            return ManifestVerification(false, "Blocked: download link must use HTTPS.")
        }
        if (release.packageId != currentPackageId) {
            return ManifestVerification(false, "Blocked: package identity does not match this app.")
        }
        if (!SHA256_REGEX.matches(release.sha256Hex.trim())) {
            return ManifestVerification(false, "Blocked: missing valid SHA-256 checksum.")
        }
        if (!SHA256_REGEX.matches(release.signingCertSha256.trim())) {
            return ManifestVerification(false, "Blocked: missing valid signing certificate hash.")
        }
        return ManifestVerification(true, "HTTPS source, package ID, checksum, and signing hash verified.")
    }
}

data class ApiEndpointDoc(
    val id: String,
    val method: String,
    val path: String,
    val summary: String,
    val scope: String,
    val authRequired: Boolean,
    val rateLimit: String,
    val sampleResponse: String,
    val liveRunnable: Boolean = false,
)

data class ApiTestResponse(
    val endpointId: String,
    val statusCode: Int?,
    val durationMs: Long,
    val ok: Boolean,
    val summary: String,
    val bodyPreview: String,
)

object DeathLegionScopes {
    val ALL = listOf(
        "profile:read" to "Read public account profile",
        "media:read" to "Read anime metadata and schedules",
        "notifications:read" to "Read account notifications",
        "creator:read" to "Read creator submissions and status",
    )

    val VALID_SET: Set<String> = ALL.map { it.first }.toSet()
}
