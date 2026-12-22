package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.AuthProviderType
import com.example.auth.AuthScreenTab
import com.example.auth.AuthState
import com.example.ui.components.DeathAnimeWordmark
import com.example.ui.components.LiquidGlassAuthPanel
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassTabSwitcher
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.MotionSystem

/**
 * Unified morphing Liquid Glass Authentication Experience.
 * Supports Email/Password directly plus Google, Facebook, and Death Legion Auth buttons
 * routed through MultiProviderAuthCoordinator.
 */
@Composable
fun AuthScreen(
    authState: AuthState,
    initialTab: AuthScreenTab = AuthScreenTab.LOGIN,
    resetCooldownSeconds: Int,
    googleConfigured: Boolean = false,
    facebookConfigured: Boolean = false,
    deathLegionConfigured: Boolean = false,
    onLoginSubmit: (email: String, password: String) -> Unit,
    onProviderClick: (AuthProviderType) -> Unit = {},
    onRegisterSubmit: (username: String, email: String, password: String) -> Unit,
    onCheckUsernameAvailable: (username: String, onResult: (Boolean?) -> Unit) -> Unit = { _, _ -> },
    onForgotPasswordSubmit: (email: String) -> Unit,
    onRefreshVerification: () -> Unit,
    onResendVerification: () -> Unit,
    onSignOutToAuth: (goToRegister: Boolean) -> Unit,
    onOpenForgotPassword: (prefillEmail: String) -> Unit,
    onReturnToLogin: () -> Unit,
    onClearError: () -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    var selectedTab by rememberSaveable(initialTab) { mutableStateOf(initialTab) }
    var forgotPrefillEmail by rememberSaveable { mutableStateOf("") }

    val activeScreen = when (authState) {
        is AuthState.VerificationPending -> AuthScreenTab.VERIFY_EMAIL
        is AuthState.PasswordRecovery -> AuthScreenTab.FORGOT_PASSWORD
        is AuthState.LoginLoading -> AuthScreenTab.LOGIN
        is AuthState.RegistrationLoading -> AuthScreenTab.REGISTER
        is AuthState.AuthError -> if (authState.returnToRegister) AuthScreenTab.REGISTER else selectedTab
        else -> selectedTab
    }

    BackHandler(enabled = activeScreen == AuthScreenTab.FORGOT_PASSWORD || activeScreen == AuthScreenTab.REGISTER) {
        selectedTab = AuthScreenTab.LOGIN
        onReturnToLogin()
    }

    val errorMessage = when (authState) {
        is AuthState.AuthError -> authState.message
        is AuthState.SessionExpired -> authState.message
        else -> null
    }

    LiquidGlassBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            DeathAnimeWordmark(compact = false)
            Spacer(modifier = Modifier.height(28.dp))

            LiquidGlassAuthPanel(
                modifier = Modifier.widthIn(max = 460.dp),
            ) {
                AnimatedVisibility(
                    visible = activeScreen == AuthScreenTab.LOGIN || activeScreen == AuthScreenTab.REGISTER,
                ) {
                    Column {
                        LiquidGlassTabSwitcher(
                            tabs = listOf("Sign in", "Create account"),
                            selectedIndex = if (activeScreen == AuthScreenTab.REGISTER) 1 else 0,
                            onSelect = { idx ->
                                onClearError()
                                selectedTab = if (idx == 0) AuthScreenTab.LOGIN else AuthScreenTab.REGISTER
                            },
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                AnimatedContent(
                    targetState = activeScreen,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        MotionSystem.authMorphTransform(forward = forward, reducedMotion = reducedMotion)
                    },
                    label = "authMorph",
                ) { screen ->
                    when (screen) {
                        AuthScreenTab.LOGIN -> LoginScreen(
                            isLoading = authState is AuthState.LoginLoading,
                            errorMessage = errorMessage,
                            googleConfigured = googleConfigured,
                            facebookConfigured = facebookConfigured,
                            deathLegionConfigured = deathLegionConfigured,
                            onLoginSubmit = onLoginSubmit,
                            onProviderClick = onProviderClick,
                            onSwitchToRegister = {
                                onClearError()
                                selectedTab = AuthScreenTab.REGISTER
                            },
                            onForgotPassword = { prefill ->
                                forgotPrefillEmail = prefill
                                onOpenForgotPassword(prefill)
                            },
                            onClearError = onClearError,
                        )

                        AuthScreenTab.REGISTER -> RegisterScreen(
                            isLoading = authState is AuthState.RegistrationLoading,
                            errorMessage = errorMessage,
                            onRegisterSubmit = onRegisterSubmit,
                            onCheckUsernameAvailable = onCheckUsernameAvailable,
                            onSwitchToLogin = {
                                onClearError()
                                selectedTab = AuthScreenTab.LOGIN
                            },
                            onClearError = onClearError,
                        )

                        AuthScreenTab.FORGOT_PASSWORD -> {
                            val recovery = authState as? AuthState.PasswordRecovery
                            ForgotPasswordScreen(
                                initialEmail = recovery?.email?.ifBlank { forgotPrefillEmail } ?: forgotPrefillEmail,
                                isSending = recovery?.isSending == true,
                                emailSent = recovery?.emailSent == true,
                                cooldownSeconds = resetCooldownSeconds,
                                feedbackMessage = recovery?.feedbackMessage,
                                isErrorFeedback = recovery?.isErrorFeedback == true,
                                onSendResetEmail = onForgotPasswordSubmit,
                                onBackToLogin = {
                                    selectedTab = AuthScreenTab.LOGIN
                                    onReturnToLogin()
                                },
                            )
                        }

                        AuthScreenTab.VERIFY_EMAIL -> {
                            val pending = authState as? AuthState.VerificationPending
                            EmailVerificationScreen(
                                email = pending?.email.orEmpty(),
                                cooldownSeconds = pending?.cooldownSeconds ?: 0,
                                isSending = pending?.isSending == true,
                                isChecking = pending?.isChecking == true,
                                feedbackMessage = pending?.feedbackMessage,
                                isErrorFeedback = pending?.isErrorFeedback == true,
                                onRefreshVerification = onRefreshVerification,
                                onResendVerification = onResendVerification,
                                onChangeEmail = {
                                    selectedTab = AuthScreenTab.REGISTER
                                    onSignOutToAuth(true)
                                },
                                onBackToLogin = {
                                    selectedTab = AuthScreenTab.LOGIN
                                    onSignOutToAuth(false)
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
