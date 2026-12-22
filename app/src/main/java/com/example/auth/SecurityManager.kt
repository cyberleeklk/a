package com.example.auth

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

@Keep
@IgnoreExtraProperties
data class UserSessionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceLabel: String = "",
    val platform: String = "Android",
    val osVersion: String = "",
    val appVersion: String = "",
    val revoked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SecurityEventRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val eventType: String = "",
    val summary: String = "",
    val riskLevel: String = "LOW", // LOW, MEDIUM, HIGH
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class RiskLevel { LOW, MEDIUM, HIGH }

data class RegistrationRiskAssessment(
    val level: RiskLevel,
    val shouldCooldown: Boolean,
    val cooldownSeconds: Int,
    val reason: String,
)

/**
 * Pure privacy-safe helpers for email masking, normalization, and non-discriminatory
 * registration/login risk evaluation. Never bans solely on shared devices or networks.
 */
object SecurityHelpers {
    fun maskEmail(email: String): String {
        val trimmed = email.trim()
        val at = trimmed.indexOf('@')
        if (at <= 0 || at == trimmed.lastIndex) return "***"
        val local = trimmed.substring(0, at)
        val domain = trimmed.substring(at + 1)
        val maskedLocal = when {
            local.length <= 1 -> "*"
            local.length == 2 -> "${local.first()}*"
            else -> "${local.first()}${"*".repeat((local.length - 2).coerceAtMost(5))}${local.last()}"
        }
        return "$maskedLocal@$domain"
    }

    fun normalizeEmail(email: String): String = email.trim().lowercase()

    fun normalizeUsername(username: String): String =
        username.trim().lowercase().replace(Regex("[^a-z0-9._\\-]"), "")

    /**
     * Evaluates recent attempt timestamps from this app session.
     * Uses cooldowns rather than permanent bans so legitimate shared-device families
     * or school/workplace networks are never unfairly locked out.
     */
    fun assessAttemptRisk(recentAttemptEpochMs: List<Long>, nowMs: Long = System.currentTimeMillis()): RegistrationRiskAssessment {
        val lastMinute = recentAttemptEpochMs.count { nowMs - it in 0..60_000L }
        val lastFiveMin = recentAttemptEpochMs.count { nowMs - it in 0..300_000L }
        return when {
            lastMinute >= 5 -> RegistrationRiskAssessment(
                level = RiskLevel.HIGH,
                shouldCooldown = true,
                cooldownSeconds = 60,
                reason = "Too many attempts in a short time. Please wait a minute.",
            )
            lastFiveMin >= 8 -> RegistrationRiskAssessment(
                level = RiskLevel.MEDIUM,
                shouldCooldown = true,
                cooldownSeconds = 30,
                reason = "Slow down briefly before trying again.",
            )
            else -> RegistrationRiskAssessment(
                level = RiskLevel.LOW,
                shouldCooldown = false,
                cooldownSeconds = 0,
                reason = "",
            )
        }
    }
}

/**
 * Android Keystore-backed AES-GCM encrypted store for local session identifier only.
 * Never stores passwords or plaintext OAuth tokens.
 */
class SecureSessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getOrCreateSessionId(): String {
        val existingEnc = prefs.getString(KEY_SESSION_ID_ENC, null)
        if (!existingEnc.isNullOrBlank()) {
            val decrypted = decrypt(existingEnc)
            if (!decrypted.isNullOrBlank()) return decrypted
        }
        val fresh = "sess_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val encrypted = encrypt(fresh)
        if (encrypted != null) {
            prefs.edit().putString(KEY_SESSION_ID_ENC, encrypted).apply()
        }
        return fresh
    }

    fun rotateSessionId(): String {
        val fresh = "sess_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val encrypted = encrypt(fresh)
        if (encrypted != null) {
            prefs.edit().putString(KEY_SESSION_ID_ENC, encrypted).apply()
        }
        return fresh
    }

    private fun getOrCreateKey(): SecretKey? = try {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        gen.generateKey()
    } catch (_: Exception) {
        null
    }

    private fun encrypt(plain: String): String? = try {
        val key = getOrCreateKey() ?: return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val ct = Base64.encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        "$iv:$ct"
    } catch (_: Exception) {
        null
    }

    private fun decrypt(packed: String): String? = try {
        val parts = packed.split(":")
        if (parts.size != 2) return null
        val key = getOrCreateKey() ?: return null
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ct = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        String(cipher.doFinal(ct), Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val PREFS_NAME = "death_anime_secure_session"
        const val KEY_SESSION_ID_ENC = "enc_session_id"
        const val KEY_ALIAS = "death_anime_session_aes256"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

/**
 * Firestore-backed session tracking, security audit events, and username uniqueness checks.
 */
class SecurityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val sessionStore: SecureSessionStore,
    private val appVersion: String,
) {
    val currentSessionId: String
        get() = sessionStore.getOrCreateSessionId()

    fun observeSessions(userId: String): Flow<List<UserSessionRecord>> =
        db.collection("users").document(userId).collection("sessions")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserSessionRecord::class.java)
                    .filter { !it.revoked }
                    .sortedByDescending { it.lastActiveAt?.seconds ?: 0L }
            }
            .catch { emit(emptyList()) }

    fun observeSecurityEvents(userId: String): Flow<List<SecurityEventRecord>> =
        db.collection("users").document(userId).collection("securityEvents")
            .snapshots()
            .map { snap ->
                snap.toObjects(SecurityEventRecord::class.java)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .take(30)
            }
            .catch { emit(emptyList()) }

    suspend fun registerOrTouchCurrentSession(recordSignInEvent: Boolean = false) {
        val uid = auth.currentUser?.uid ?: return
        val sid = currentSessionId
        val deviceLabel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}".take(60)
        try {
            val docRef = db.collection("users").document(uid).collection("sessions").document(sid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "deviceLabel" to deviceLabel,
                        "platform" to "Android",
                        "osVersion" to "Android ${Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT}",
                        "appVersion" to appVersion.take(24),
                        "revoked" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                if (recordSignInEvent) {
                    recordEvent(uid, "NEW_SESSION", "Signed in on $deviceLabel", "LOW")
                }
            } else {
                docRef.update(mapOf("lastActiveAt" to FieldValue.serverTimestamp())).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking best-effort tracking
        }
    }

    suspend fun revokeSession(sessionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return try {
            db.collection("users").document(uid).collection("sessions").document(sessionId)
                .update(mapOf("revoked" to true, "lastActiveAt" to FieldValue.serverTimestamp()))
                .await()
            recordEvent(uid, "SESSION_REVOKED", "Revoked a signed-in session.", "MEDIUM")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun revokeOtherSessions(): Result<Int> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val mySid = currentSessionId
        return try {
            val snap = db.collection("users").document(uid).collection("sessions").get().await()
            var count = 0
            for (doc in snap.documents) {
                if (doc.id != mySid && doc.getBoolean("revoked") != true) {
                    doc.reference.update(mapOf("revoked" to true, "lastActiveAt" to FieldValue.serverTimestamp())).await()
                    count++
                }
            }
            if (count > 0) {
                recordEvent(uid, "OTHER_SESSIONS_REVOKED", "Signed out of $count other session(s).", "MEDIUM")
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordEvent(uid: String, eventType: String, summary: String, riskLevel: String = "LOW") {
        try {
            db.collection("users").document(uid).collection("securityEvents").add(
                mapOf(
                    "userId" to uid,
                    "eventType" to eventType.take(48),
                    "summary" to summary.take(200),
                    "riskLevel" to riskLevel,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking audit event
        }
    }

    suspend fun isUsernameAvailable(username: String): Result<Boolean> {
        val normalized = SecurityHelpers.normalizeUsername(username)
        if (normalized.length < 3) return Result.success(false)
        return try {
            val snap = db.collection("usernames").document(normalized).get().await()
            Result.success(!snap.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reserveUsername(username: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val normalized = SecurityHelpers.normalizeUsername(username)
        if (normalized.length !in 3..24) return Result.failure(IllegalArgumentException("Username must be 3–24 characters."))
        return try {
            val docRef = db.collection("usernames").document(normalized)
            val snap = docRef.get().await()
            if (snap.exists() && snap.getString("ownerUid") != uid) {
                return Result.failure(IllegalStateException("That username is already taken."))
            }
            docRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "username" to normalized,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun rotateLocalSession() {
        sessionStore.rotateSessionId()
    }
}
