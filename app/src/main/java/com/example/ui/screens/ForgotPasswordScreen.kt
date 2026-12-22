package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.auth.AuthValidators
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassInput
import com.example.ui.components.LiquidGlassStatusIndicator
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ForgotPasswordScreen(
    initialEmail: String,
    isSending: Boolean,
    emailSent: Boolean,
    cooldownSeconds: Int,
    feedbackMessage: String?,
    isErrorFeedback: Boolean,
    onSendResetEmail: (String) -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var email by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    var emailError by rememberSaveable { mutableStateOf<String?>(null) }

    fun submit() {
        val err = AuthValidators.validateEmail(email)
        emailError = err
        if (err == null) {
            onSendResetEmail(email.trim())
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (emailSent) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(StatusSuccess.copy(alpha = 0.14f))
                    .border(1.dp, StatusSuccess.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MarkEmailRead,
                    contentDescription = "Reset email sent",
                    tint = StatusSuccess,
                    modifier = Modifier.size(30.dp),
                )
            }
            Text(
                text = "Check your inbox",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "If an account exists for $email, we've sent password recovery instructions. Remember to check your spam folder.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        } else {
            Text(
                text = "Reset your password",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Enter your email and we'll send you a reset link.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        }

        if (!feedbackMessage.isNullOrBlank()) {
            LiquidGlassStatusIndicator(
                message = feedbackMessage,
                isError = isErrorFeedback,
                isSuccess = !isErrorFeedback,
            )
        }

        LiquidGlassInput(
            value = email,
            onValueChange = {
                email = it
                emailError = null
            },
            label = "Email address",
            placeholder = "name@domain.com",
            leadingIcon = Icons.Rounded.Email,
            errorText = emailError,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done,
            enabled = !isSending,
            testTag = "forgot_email_input",
            onImeAction = { submit() },
        )

        val buttonText = when {
            cooldownSeconds > 0 -> "Resend in ${cooldownSeconds}s"
            emailSent -> "Resend Reset Email"
            else -> "Send Reset Email"
        }

        LiquidGlassButton(
            text = buttonText,
            leadingIcon = if (emailSent) Icons.Rounded.Refresh else Icons.Rounded.Email,
            isLoading = isSending,
            enabled = cooldownSeconds == 0 && !isSending,
            onClick = { submit() },
            testTag = "forgot_send_button",
        )

        Spacer(modifier = Modifier.height(2.dp))

        TextButton(
            onClick = onBackToLogin,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("forgot_back_to_login"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = null,
                tint = EmberOrange,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "  Back to sign in",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = EmberOrange,
            )
        }
    }
}
