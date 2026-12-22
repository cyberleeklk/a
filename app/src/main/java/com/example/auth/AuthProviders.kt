package com.example.auth

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.data.deathlegion.DeathLegionApiClient
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AuthProviderType(
    val id: String,
    val displayName: String,
) {
    EMAIL("password", "Email & Password"),
    GOOGLE("google.com", "Google"),
    FACEBOOK("facebook.com", "Facebook"),
    DEATH_LEGION("deathlegion", "Death Legion"),
}

enum class ProviderConnectionState(val label: String) {
    CONNECTED("Connected"),
    NOT_LINKED("Not linked"),
    NOT_CONFIGURED("Not configured"),
}

@Immutable
data class ProviderStatusItem(
    val type: AuthProviderType,
    val state: ProviderConnectionState,
    val detail: String,
    val canLink: Boolean,
    val canUnlink: Boolean,
)

@Keep
@IgnoreExtraProperties
data class LinkedProviderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val providerId: String = "",
    val verifiedEmail: String = "",
    val verified: Boolean = false,
    @ServerTimestamp val linkedAt: Timestamp? = null,
)

sealed interface ProviderAuthOutcome {
    data class NotConfigured(val provider: AuthProviderType, val message: String) : ProviderAuthOutcome
    data class Error(val provider: AuthProviderType, val message: String) : ProviderAuthOutcome
}

/**
 * Multi-provider authentication coordinator.
 *
 * Email/Password uses Firebase Authentication directly.
 * Google, Facebook, and Death Legion Auth NEVER simulate fake logins or embed
 * private OAuth secrets inside the APK — they honestly report NOT_CONFIGURED
 * until official provider IDs / endpoints are configured on the backend.
 */
class MultiProviderAuthCoordinator(
    private val dlApiClient: DeathLegionApiClient,
    private val googleWebClientId: String = "",
    private val facebookAppId: String = "",
) {
    val isGoogleConfigured: Boolean get() = googleWebClientId.isNotBlank()
    val isFacebookConfigured: Boolean get() = facebookAppId.isNotBlank()
    val isDeathLegionConfigured: Boolean get() = dlApiClient.isConfigured

    fun attemptExternalSignIn(provider: AuthProviderType): ProviderAuthOutcome = when (provider) {
        AuthProviderType.GOOGLE -> {
            if (!isGoogleConfigured) {
                ProviderAuthOutcome.NotConfigured(
                    provider = provider,
                    message = "Google sign-in isn't configured in this build yet. Use email sign-in or add your Google Web Client ID.",
                )
            } else {
                ProviderAuthOutcome.Error(
                    provider = provider,
                    message = "Google sign-in requires server-side token verification to be enabled.",
                )
            }
        }
        AuthProviderType.FACEBOOK -> {
            if (!isFacebookConfigured) {
                ProviderAuthOutcome.NotConfigured(
                    provider = provider,
                    message = "Facebook sign-in isn't configured in this build yet. Use email sign-in or connect a Meta App ID.",
                )
            } else {
                ProviderAuthOutcome.Error(
                    provider = provider,
                    message = "Facebook sign-in requires server-side token validation to be enabled.",
                )
            }
        }
        AuthProviderType.DEATH_LEGION -> {
            if (!isDeathLegionConfigured) {
                ProviderAuthOutcome.NotConfigured(
                    provider = provider,
                    message = "Death Legion Auth isn't configured in this build yet. Use email sign-in until the auth endpoint is connected.",
                )
            } else {
                ProviderAuthOutcome.Error(
                    provider = provider,
                    message = "Death Legion Auth requires an active HTTPS OAuth contract.",
                )
            }
        }
        AuthProviderType.EMAIL -> ProviderAuthOutcome.Error(
            provider = provider,
            message = "Use the email and password form to sign in.",
        )
    }

    fun buildProviderStatuses(
        activeFirebaseProviderIds: Set<String>,
        emailVerified: Boolean,
    ): List<ProviderStatusItem> {
        val emailConnected = AuthProviderType.EMAIL.id in activeFirebaseProviderIds
        val googleConnected = AuthProviderType.GOOGLE.id in activeFirebaseProviderIds
        val fbConnected = AuthProviderType.FACEBOOK.id in activeFirebaseProviderIds
        return listOf(
            ProviderStatusItem(
                type = AuthProviderType.EMAIL,
                state = if (emailConnected) ProviderConnectionState.CONNECTED else ProviderConnectionState.NOT_LINKED,
                detail = if (emailConnected && emailVerified) "Verified primary sign-in" else if (emailConnected) "Awaiting email verification" else "Add an email password",
                canLink = false,
                canUnlink = false,
            ),
            ProviderStatusItem(
                type = AuthProviderType.GOOGLE,
                state = when {
                    googleConnected -> ProviderConnectionState.CONNECTED
                    !isGoogleConfigured -> ProviderConnectionState.NOT_CONFIGURED
                    else -> ProviderConnectionState.NOT_LINKED
                },
                detail = when {
                    googleConnected -> "Linked verified identity"
                    !isGoogleConfigured -> "OAuth client ID not configured"
                    else -> "Ready to link after re-authentication"
                },
                canLink = isGoogleConfigured && !googleConnected,
                canUnlink = googleConnected && activeFirebaseProviderIds.size > 1,
            ),
            ProviderStatusItem(
                type = AuthProviderType.FACEBOOK,
                state = when {
                    fbConnected -> ProviderConnectionState.CONNECTED
                    !isFacebookConfigured -> ProviderConnectionState.NOT_CONFIGURED
                    else -> ProviderConnectionState.NOT_LINKED
                },
                detail = when {
                    fbConnected -> "Linked verified identity"
                    !isFacebookConfigured -> "Meta App ID not configured"
                    else -> "Ready to link after re-authentication"
                },
                canLink = isFacebookConfigured && !fbConnected,
                canUnlink = fbConnected && activeFirebaseProviderIds.size > 1,
            ),
            ProviderStatusItem(
                type = AuthProviderType.DEATH_LEGION,
                state = if (isDeathLegionConfigured) ProviderConnectionState.NOT_LINKED else ProviderConnectionState.NOT_CONFIGURED,
                detail = if (isDeathLegionConfigured) "Auth endpoint configured" else "Auth endpoint not configured",
                canLink = isDeathLegionConfigured,
                canUnlink = false,
            ),
        )
    }
}
