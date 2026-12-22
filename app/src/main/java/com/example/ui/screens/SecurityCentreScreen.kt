package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.ProviderConnectionState
import com.example.auth.ProviderStatusItem
import com.example.auth.SecurityEventRecord
import com.example.auth.SecurityHelpers
import com.example.auth.UserSessionRecord
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModal
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import com.example.ui.components.LiquidGlassInput
import com.example.ui.components.LiquidGlassPasswordField
import com.example.ui.liquid.LiquidIconButton
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SecurityCentreScreen(
    email: String,
    emailVerified: Boolean,
    currentSessionId: String,
    providers: List<ProviderStatusItem>,
    sessions: List<UserSessionRecord>,
    securityEvents: List<SecurityEventRecord>,
    onChangePassword: (currentPassword: String, newPassword: String) -> Unit,
    onChangeEmail: (currentPassword: String, newEmail: String) -> Unit,
    onRevokeSession: (sessionId: String) -> Unit,
    onRevokeOtherSessions: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var showChangePassword by remember { mutableStateOf(false) }
    var showChangeEmail by remember { mutableStateOf(false) }
    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var newEmail by remember { mutableStateOf("") }

    val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("security_centre_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "topbar") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiquidIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    containerFill = listOf(Color(0x22FFFFFF), Color(0x10FFFFFF)),
                    borderColor = GlassBorderSubtle,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Security", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Sign-in methods, active sessions, and activity", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item(key = "account_card") {
            GlassCard(tone = GlassTone.DARK) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = if (emailVerified) StatusSuccess else StatusWarning,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(SecurityHelpers.maskEmail(email), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            if (emailVerified) "Email verified" else "Email verification pending",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (emailVerified) StatusSuccess else StatusWarning,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Change password",
                        leadingIcon = Icons.Rounded.Lock,
                        style = GlassButtonStyle.SECONDARY,
                        onClick = {
                            currentPwd = ""
                            newPwd = ""
                            confirmPwd = ""
                            showChangePassword = true
                        },
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = "Change email",
                        leadingIcon = Icons.Rounded.Email,
                        style = GlassButtonStyle.SECONDARY,
                        onClick = {
                            currentPwd = ""
                            newEmail = ""
                            showChangeEmail = true
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        item(key = "providers_header") {
            Text("Connected sign-in methods", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }
        items(providers, key = { it.type.id }) { item ->
            val badgeColor = when (item.state) {
                ProviderConnectionState.CONNECTED -> StatusSuccess
                ProviderConnectionState.NOT_CONFIGURED -> TextSecondary
                ProviderConnectionState.NOT_LINKED -> StatusInfo
            }
            GlassCard(tone = GlassTone.DARK, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.type.displayName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                    }
                    GlassSurface(shape = RoundedCornerShape(8.dp), tone = GlassTone.SUBTLE) {
                        Text(
                            text = item.state.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        item(key = "sessions_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Active sessions (${sessions.size})", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                if (sessions.count { it.id != currentSessionId } > 0) {
                    GlassButton(
                        text = "Sign out others",
                        leadingIcon = Icons.Rounded.Logout,
                        style = GlassButtonStyle.SECONDARY,
                        onClick = onRevokeOtherSessions,
                    )
                }
            }
        }

        if (sessions.isEmpty()) {
            item(key = "sessions_empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.Devices,
                    title = "No session records yet",
                    subtitle = "Your signed-in devices appear here once synced.",
                )
            }
        } else {
            items(sessions, key = { it.id }) { sess ->
                val isCurrent = sess.id == currentSessionId
                val lastSeen = sess.lastActiveAt?.toDate()?.let { dateFormat.format(it) } ?: "Active"
                GlassCard(tone = GlassTone.DARK, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sess.deviceLabel.ifBlank { "Android device" }, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${sess.osVersion}  •  $lastSeen", style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                        }
                        if (isCurrent) {
                            GlassSurface(shape = RoundedCornerShape(8.dp), tone = GlassTone.SUBTLE) {
                                Text(
                                    "This device",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusSuccess,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        } else {
                            GlassButton(
                                text = "Revoke",
                                style = GlassButtonStyle.SECONDARY,
                                onClick = { onRevokeSession(sess.id) },
                            )
                        }
                    }
                }
            }
        }

        item(key = "events_header") {
            Text("Recent security activity", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }
        if (securityEvents.isEmpty()) {
            item(key = "events_empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.History,
                    title = "No activity recorded yet",
                    subtitle = "Sign-ins, password changes, and revoked sessions show up here.",
                )
            }
        } else {
            items(securityEvents, key = { it.id }) { ev ->
                val whenStr = ev.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now"
                val tint = when (ev.riskLevel) {
                    "HIGH" -> StatusError
                    "MEDIUM" -> StatusWarning
                    else -> EmberOrange
                }
                GlassCard(tone = GlassTone.SUBTLE, contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(ev.summary, style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                        Text(whenStr, style = MaterialTheme.typography.labelSmall, color = tint)
                    }
                }
            }
        }
    }

    if (showChangePassword) {
        GlassModal(onDismiss = { showChangePassword = false }, title = "Change password") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LiquidGlassPasswordField(
                    value = currentPwd,
                    onValueChange = { currentPwd = it },
                    label = "Current password",
                    placeholder = "Confirm current password",
                )
                LiquidGlassPasswordField(
                    value = newPwd,
                    onValueChange = { newPwd = it },
                    label = "New password",
                    placeholder = "At least 8 characters",
                )
                LiquidGlassPasswordField(
                    value = confirmPwd,
                    onValueChange = { confirmPwd = it },
                    label = "Confirm new password",
                    placeholder = "Re-enter new password",
                )
                GlassButton(
                    text = "Update password",
                    enabled = currentPwd.isNotBlank() && newPwd.length >= 8 && newPwd == confirmPwd,
                    onClick = {
                        onChangePassword(currentPwd, newPwd)
                        showChangePassword = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showChangeEmail) {
        GlassModal(onDismiss = { showChangeEmail = false }, title = "Change email") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "We'll send a verification link to the new address. Your email only updates after you verify it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                LiquidGlassPasswordField(
                    value = currentPwd,
                    onValueChange = { currentPwd = it },
                    label = "Current password",
                    placeholder = "Confirm current password",
                )
                LiquidGlassInput(
                    value = newEmail,
                    onValueChange = { newEmail = it },
                    label = "New email address",
                    placeholder = "name@domain.com",
                )
                GlassButton(
                    text = "Send verification link",
                    enabled = currentPwd.isNotBlank() && newEmail.contains("@") && newEmail.contains("."),
                    onClick = {
                        onChangeEmail(currentPwd, newEmail.trim())
                        showChangeEmail = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
