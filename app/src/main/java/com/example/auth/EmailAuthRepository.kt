package com.example.auth

import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

tailrec fun Context?.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Firebase Email/Password Authentication Repository.
 * Works alongside MultiProviderAuthCoordinator for unified identity flows.
 */
class EmailAuthRepository(
    private val auth: FirebaseAuth = Firebase.auth,
) {
    val currentUser: FirebaseUser?
        get() = auth.currentUser

    /**
     * Checks live Firebase verification status by reloading the server user record.
     * Never trusts a cached local verification flag.
     */
    suspend fun reloadCurrentUser(): Result<FirebaseUser?> {
        val user = auth.currentUser ?: return Result.success(null)
        return try {
            user.reload().await()
            Result.success(auth.currentUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            auth.signOut()
            Result.failure(Exception("Your session is no longer valid. Please sign in again."))
        } catch (e: Exception) {
            Log.w("EmailAuth", "Failed to reload Firebase user: ${e.message}")
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        val cleanEmail = email.trim()
        return try {
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: return Result.failure(Exception("Unable to load account session."))
            // Reload immediately so emailVerified reflects server truth.
            runCatching { user.reload().await() }
            Result.success(auth.currentUser ?: user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("EmailAuth", "Sign-in error: ${e::class.java.simpleName}: ${e.message}")
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    suspend fun registerWithEmail(
        username: String,
        email: String,
        password: String,
    ): Result<FirebaseUser> {
        val cleanEmail = email.trim()
        val cleanUsername = username.trim()
        return try {
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: return Result.failure(Exception("Account created without user record."))

            // Set initial display name to chosen username.
            runCatching {
                val updates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanUsername)
                    .build()
                user.updateProfile(updates).await()
            }

            // Immediately dispatch Firebase email verification message.
            user.sendEmailVerification().await()
            Result.success(auth.currentUser ?: user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("EmailAuth", "Registration error: ${e::class.java.simpleName}: ${e.message}")
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    suspend fun sendVerificationEmail(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(Exception("Please sign in to verify your email."))
        return try {
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("EmailAuth", "Send verification failed: ${e.message}")
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    /**
     * Privacy-safe password reset: never reveals whether an account exists for the address.
     */
    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        return try {
            auth.sendPasswordResetEmail(cleanEmail).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidUserException) {
            // Avoid account enumeration.
            Result.success(Unit)
        } catch (e: FirebaseNetworkException) {
            Result.failure(Exception("Network unavailable. Check your connection and try again."))
        } catch (e: FirebaseTooManyRequestsException) {
            Result.failure(Exception("Too many requests. Please wait a moment before trying again."))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Enter a valid email address."))
        } catch (e: Exception) {
            Log.w("EmailAuth", "Password reset failed: ${e.message}")
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    suspend fun updateDisplayName(displayName: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not signed in."))
        return try {
            val req = UserProfileChangeRequest.Builder()
                .setDisplayName(displayName.trim())
                .build()
            user.updateProfile(req).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    suspend fun deleteCurrentAccount(currentPassword: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not signed in."))
        val email = user.email ?: return Result.failure(Exception("Missing account email."))
        return try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(Exception("Please confirm your password again before deleting your account."))
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not signed in."))
        val email = user.email ?: return Result.failure(Exception("Missing account email."))
        return try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    suspend fun requestEmailChange(currentPassword: String, newEmail: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(Exception("Not signed in."))
        val email = user.email ?: return Result.failure(Exception("Missing account email."))
        val cleanNew = newEmail.trim()
        return try {
            val credential = EmailAuthProvider.getCredential(email, currentPassword)
            user.reauthenticate(credential).await()
            user.verifyBeforeUpdateEmail(cleanNew).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(mapAuthError(e)))
        }
    }

    fun signOut() {
        auth.signOut()
    }

    private fun mapAuthError(e: Exception): String {
        val raw = e.message.orEmpty()
        return when {
            e is FirebaseAuthWeakPasswordException ->
                "Password is too weak. Use at least 8 characters with letters and numbers."
            e is FirebaseAuthUserCollisionException ->
                "An account with this email already exists. Try signing in instead."
            e is FirebaseAuthInvalidCredentialsException ->
                "Incorrect email or password. Double-check your credentials."
            e is FirebaseAuthInvalidUserException ->
                "Incorrect email or password. Double-check your credentials."
            e is FirebaseNetworkException ->
                "No internet connection. Check your network and try again."
            e is FirebaseTooManyRequestsException ->
                "Too many attempts. Please wait a minute before trying again."
            raw.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
                raw.contains("operation is not allowed", ignoreCase = true) ||
                raw.contains("sign-in provider is disabled", ignoreCase = true) ->
                "Email/Password sign-in is currently unavailable. Please contact Death Legion support."
            raw.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ->
                "Sign-in service is not configured yet. Please contact Death Legion support."
            else -> e.localizedMessage?.take(160) ?: "Authentication failed. Please try again."
        }
    }
}
