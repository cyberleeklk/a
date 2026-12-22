package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.auth.AuthValidators
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassInput
import com.example.ui.components.LiquidGlassPasswordField
import com.example.ui.components.LiquidGlassStatusIndicator
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextOnAccent
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.delay

@Composable
fun RegisterScreen(
    isLoading: Boolean,
    errorMessage: String?,
    onRegisterSubmit: (username: String, email: String, password: String) -> Unit,
    onCheckUsernameAvailable: (username: String, onResult: (Boolean?) -> Unit) -> Unit = { _, _ -> },
    onSwitchToLogin: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var displayName by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var acceptedTerms by rememberSaveable { mutableStateOf(false) }

    var usernameAvailable by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var checkingUsername by rememberSaveable { mutableStateOf(false) }

    var usernameError by rememberSaveable { mutableStateOf<String?>(null) }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }
    var passwordError by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmError by rememberSaveable { mutableStateOf<String?>(null) }
    var termsError by rememberSaveable { mutableStateOf<String?>(null) }

    val strength = AuthValidators.evaluatePasswordStrength(password)

    LaunchedEffect(username) {
        val candidate = username.trim()
        if (candidate.length < 3 || AuthValidators.validateUsername(candidate) != null) {
            usernameAvailable = null
            checkingUsername = false
            return@LaunchedEffect
        }
        checkingUsername = true
        delay(420L)
        onCheckUsernameAvailable(candidate) { available ->
            if (username.trim() == candidate) {
                usernameAvailable = available
                checkingUsername = false
                if (available == false) {
                    usernameError = "That username is already taken."
                }
            }
        }
    }

    fun submit() {
        val uErr = AuthValidators.validateUsername(username)
            ?: if (usernameAvailable == false) "That username is already taken." else null
        val eErr = AuthValidators.validateEmail(email)
        val pErr = AuthValidators.validateRegistrationPassword(password)
        val cErr = if (confirmPassword != password) "Passwords do not match." else null
        val tErr = if (!acceptedTerms) "Please accept the Terms & Privacy Policy." else null

        usernameError = uErr
        emailError = eErr
        passwordError = pErr
        confirmError = cErr
        termsError = tErr

        if (uErr == null && eErr == null && pErr == null && cErr == null && tErr == null) {
            onRegisterSubmit(username.trim(), email.trim(), password)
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
            value = displayName,
            onValueChange = { displayName = it },
            label = "Display name (optional)",
            placeholder = "How friends see you",
            leadingIcon = Icons.Rounded.Badge,
            imeAction = ImeAction.Next,
            enabled = !isLoading,
            testTag = "register_display_name_input",
        )

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            LiquidGlassInput(
                value = username,
                onValueChange = {
                    username = it
                    usernameError = null
                    usernameAvailable = null
                    if (!errorMessage.isNullOrBlank()) onClearError()
                },
                label = "Username",
                placeholder = "death_legion_fan",
                leadingIcon = Icons.Rounded.AlternateEmail,
                errorText = usernameError,
                imeAction = ImeAction.Next,
                enabled = !isLoading,
                testTag = "register_username_input",
            )
            if (usernameError == null && username.trim().length >= 3) {
                val (statusText, statusColor) = when {
                    checkingUsername -> "Checking availability..." to TextTertiary
                    usernameAvailable == true -> "Username is available" to StatusSuccess
                    else -> null to TextTertiary
                }
                if (statusText != null) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor,
                        modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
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
            testTag = "register_email_input",
        )

        LiquidGlassPasswordField(
            value = password,
            onValueChange = {
                password = it
                passwordError = null
                if (!errorMessage.isNullOrBlank()) onClearError()
            },
            label = "Password",
            placeholder = "Min 8 chars, letters & numbers",
            leadingIcon = Icons.Rounded.Lock,
            errorText = passwordError,
            strength = strength,
            imeAction = ImeAction.Next,
            enabled = !isLoading,
            testTag = "register_password_input",
        )

        LiquidGlassPasswordField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                confirmError = null
            },
            label = "Confirm password",
            placeholder = "Re-enter your password",
            leadingIcon = Icons.Rounded.Lock,
            errorText = confirmError,
            imeAction = ImeAction.Done,
            enabled = !isLoading,
            testTag = "register_confirm_password_input",
            onImeAction = { submit() },
        )

        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(enabled = !isLoading) {
                        acceptedTerms = !acceptedTerms
                        termsError = null
                    }
                    .testTag("register_terms_row"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = acceptedTerms,
                    onCheckedChange = {
                        acceptedTerms = it
                        termsError = null
                    },
                    enabled = !isLoading,
                    colors = CheckboxDefaults.colors(
                        checkedColor = EmberOrange,
                        checkmarkColor = TextOnAccent,
                    ),
                    modifier = Modifier.testTag("register_terms_checkbox"),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "I accept the Death Legion Terms of Service & Privacy Policy",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            if (!termsError.isNullOrBlank()) {
                Text(
                    text = termsError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusError,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }

        LiquidGlassButton(
            text = "Create account",
            leadingIcon = Icons.Rounded.PersonAdd,
            isLoading = isLoading,
            onClick = { submit() },
            testTag = "register_submit_button",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(enabled = !isLoading, onClick = onSwitchToLogin)
                .testTag("switch_to_login_button"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Already have an account? ",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Text(
                text = "Sign in",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = EmberOrange,
            )
        }
    }
}
