package com.example.auth

import com.google.firebase.auth.FirebaseUser

/**
 * Explicit authentication state machine for Death Anime Email/Password auth.
 * Access to protected screens is granted strictly in [Verified].
 */
sealed interface AuthState {
    data object Unauthenticated : AuthState
    data object LoginLoading : AuthState
    data object RegistrationLoading : AuthState
    data class VerificationPending(
        val email: String,
        val cooldownSeconds: Int = 0,
        val isSending: Boolean = false,
        val isChecking: Boolean = false,
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false,
    ) : AuthState
    data class Verified(val user: FirebaseUser) : AuthState
    data class PasswordRecovery(
        val email: String = "",
        val isSending: Boolean = false,
        val emailSent: Boolean = false,
        val cooldownSeconds: Int = 0,
        val feedbackMessage: String? = null,
        val isErrorFeedback: Boolean = false,
    ) : AuthState
    data class AuthError(val message: String, val returnToRegister: Boolean = false) : AuthState
    data class SessionExpired(val message: String = "Your session expired. Please sign in again.") : AuthState
}

enum class AuthScreenTab { LOGIN, REGISTER, FORGOT_PASSWORD, VERIFY_EMAIL }

enum class PasswordStrength(val label: String, val progress: Float) {
    EMPTY("", 0f),
    WEAK("Weak", 0.28f),
    FAIR("Fair", 0.55f),
    GOOD("Good", 0.78f),
    STRONG("Strong", 1f),
}

object AuthValidators {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val USERNAME_REGEX = Regex("^[a-zA-Z0-9_.-]{3,24}$")

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Enter your email address."
            !EMAIL_REGEX.matches(trimmed) -> "Enter a valid email address."
            else -> null
        }
    }

    fun validateUsername(username: String): String? {
        val trimmed = username.trim()
        return when {
            trimmed.isEmpty() -> "Choose a username."
            trimmed.length < 3 -> "Username must be at least 3 characters."
            trimmed.length > 24 -> "Username must be 24 characters or fewer."
            !USERNAME_REGEX.matches(trimmed) -> "Use letters, numbers, underscores, dots, or hyphens only."
            else -> null
        }
    }

    fun evaluatePasswordStrength(password: String): PasswordStrength {
        if (password.isEmpty()) return PasswordStrength.EMPTY
        var score = 0
        if (password.length >= 8) score++
        if (password.length >= 12) score++
        if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        return when {
            password.length < 6 -> PasswordStrength.WEAK
            score <= 1 -> PasswordStrength.WEAK
            score == 2 -> PasswordStrength.FAIR
            score in 3..4 -> PasswordStrength.GOOD
            else -> PasswordStrength.STRONG
        }
    }

    fun validateRegistrationPassword(password: String): String? = when {
        password.isEmpty() -> "Create a password."
        password.length < 8 -> "Use at least 8 characters."
        !password.any { it.isLetter() } || !password.any { it.isDigit() } ->
            "Include at least one letter and one number."
        else -> null
    }
}
