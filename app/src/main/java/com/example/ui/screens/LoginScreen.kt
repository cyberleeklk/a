package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.auth.AuthProviderType
import com.example.auth.AuthValidators
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassInput
import com.example.ui.components.LiquidGlassPasswordField
import com.example.ui.components.LiquidGlassStatusIndicator
import com.example.ui.liquid.LiquidProviderButton
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import androidx.compose.material3.HorizontalDivider

@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorMessage: String?,
    googleConfigured: Boolean = false,
    facebookConfigured: Boolean = false,
    deathLegionConfigured: Boolean = false,
    onLoginSubmit: (email: String, password: String) -> Unit,
    onProviderClick: (AuthProviderType) -> Unit = {},
    onSwitchToRegister: () -> Unit,
    onForgotPassword: (prefillEmail: String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }

    fun submit() {
        val eErr = AuthValidators.validateEmail(email)
        val pErr = if (password.isBlank()) "Enter your password." else null
        emailError = eErr
        passwordError = pErr
        if (eErr == null && pErr == null) {
            onLoginSubmit(email.trim(), password)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!errorMessage.isNullOrBlank()) {
            LiquidGlassStatusIndicator(
                message = errorMessage,
                isError = true,
            )
        }

        LiquidGlassInput(
            value = email,
            onValueChange = {
                email = it
                emailError = null
                if (!errorMessage.isNullOrBlank()) onClearError()
            },
            label = "Email address",
            placeholder = "name@domain.com",
            leadingIcon = Icons.Rounded.Email,
            errorText = emailError,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            enabled = !isLoading,
            testTag = "login_email_input",
        )

        LiquidGlassPasswordField(
            value = password,
            onValueChange = {
                password = it
                passwordError = null
                if (!errorMessage.isNullOrBlank()) onClearError()
            },
            label = "Password",
            placeholder = "Enter your password",
            leadingIcon = Icons.Rounded.Lock,
            errorText = passwordError,
            imeAction = ImeAction.Done,
            enabled = !isLoading,
            testTag = "login_password_input",
            onImeAction = { submit() },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = { onForgotPassword(email.trim()) },
                enabled = !isLoading,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("forgot_password_button"),
            ) {
                Text(
                    text = "Forgot password?",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmberOrange,
                )
            }
        }

        LiquidGlassButton(
            text = "Sign in",
            leadingIcon = Icons.AutoMirrored.Rounded.Login,
            isLoading = isLoading,
            onClick = { submit() },
            testTag = "login_submit_button",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = GlassBorderSubtle)
            Text("or continue with", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
            HorizontalDivider(modifier = Modifier.weight(1f), color = GlassBorderSubtle)
        }

        LiquidProviderButton(
            provider = AuthProviderType.GOOGLE,
            text = "Continue with Google",
            configured = googleConfigured,
            enabled = !isLoading,
            onClick = { onProviderClick(AuthProviderType.GOOGLE) },
            testTag = "login_google_button",
        )

        LiquidProviderButton(
            provider = AuthProviderType.FACEBOOK,
            text = "Continue with Facebook",
            configured = facebookConfigured,
            enabled = !isLoading,
            onClick = { onProviderClick(AuthProviderType.FACEBOOK) },
            testTag = "login_facebook_button",
        )

        LiquidProviderButton(
            provider = AuthProviderType.DEATH_LEGION,
            text = "Continue with Death Legion",
            configured = deathLegionConfigured,
            enabled = !isLoading,
            onClick = { onProviderClick(AuthProviderType.DEATH_LEGION) },
            testTag = "login_deathlegion_button",
        )

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(enabled = !isLoading, onClick = onSwitchToRegister)
                .padding(horizontal = 4.dp)
                .testTag("switch_to_register_button"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "New here? ",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Text(
                text = "Create account",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = EmberOrange,
            )
        }
    }
}
