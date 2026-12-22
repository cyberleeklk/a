package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassStatusIndicator
import com.example.ui.components.LiquidGlassVerificationCard
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun EmailVerificationScreen(
    email: String,
    cooldownSeconds: Int,
    isSending: Boolean,
    isChecking: Boolean,
    feedbackMessage: String?,
    isErrorFeedback: Boolean,
    onRefreshVerification: () -> Unit,
    onResendVerification: () -> Unit,
    onChangeEmail: () -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reducedMotion = LocalReducedMotion.current
    val pulse = rememberInfiniteTransition(label = "verifyPulse")
    val iconScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "iconPulse",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .scale(if (reducedMotion) 1f else iconScale)
                .clip(CircleShape)
                .background(EmberOrange.copy(alpha = 0.16f))
                .border(1.2.dp, EmberOrange.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MarkEmailUnread,
                contentDescription = "Email verification required",
                tint = EmberOrange,
                modifier = Modifier.size(36.dp),
            )
        }

        Text(
            text = "Check your inbox",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center,
        )

        LiquidGlassVerificationCard {
            Text(
                text = "We sent a verification link to",
                style = MaterialTheme.typography.labelMedium,
                color = TextTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = com.example.auth.SecurityHelpers.maskEmail(email),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Open the email and follow the link to verify your account, then return here.",
                style = MaterialTheme.typography.bodySmall,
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

        LiquidGlassButton(
            text = "I've verified",
            leadingIcon = Icons.Rounded.CheckCircleOutline,
            isLoading = isChecking,
            enabled = !isSending && !isChecking,
            isPrimary = true,
            onClick = onRefreshVerification,
            testTag = "verify_refresh_button",
        )

        val resendText = if (cooldownSeconds > 0) {
            "Resend Email (${cooldownSeconds}s)"
        } else {
            "Resend Verification Email"
        }

        LiquidGlassButton(
            text = resendText,
            leadingIcon = Icons.Rounded.Refresh,
            isLoading = isSending,
            enabled = cooldownSeconds == 0 && !isSending && !isChecking,
            isPrimary = false,
            onClick = onResendVerification,
            testTag = "verify_resend_button",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            TextButton(
                onClick = onChangeEmail,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("verify_change_email_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "  Change email",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                )
            }
            TextButton(
                onClick = onBackToLogin,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("verify_back_login_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = EmberOrange,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "  Back to login",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmberOrange,
                )
            }
        }
    }
}
