package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.deathlegion.ApiEndpointDoc
import com.example.data.deathlegion.ApiTestResponse
import com.example.data.deathlegion.ConnectionState
import com.example.data.deathlegion.DeathLegionScopes
import com.example.data.deathlegion.DeveloperApplication
import com.example.data.deathlegion.DeveloperAuditLog
import com.example.data.deathlegion.GeneratedCredential
import com.example.data.deathlegion.ServiceIntegrationStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassModal
import com.example.ui.components.GlassPillChip
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTabBar
import com.example.ui.components.GlassTone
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeveloperPortalScreen(
    apps: List<DeveloperApplication>,
    auditLogs: List<DeveloperAuditLog>,
    integrations: List<ServiceIntegrationStatus>,
    checkingIntegrations: Boolean,
    docs: List<ApiEndpointDoc>,
    lastTestResponse: ApiTestResponse?,
    oneTimeCredential: GeneratedCredential?,
    initialTab: Int = 0,
    onDismissCredential: () -> Unit,
    onRefreshIntegrations: () -> Unit,
    onRegisterApp: (name: String, description: String, callbackUrl: String, scopes: List<String>) -> Unit,
    onRotateKey: (appId: String) -> Unit,
    onToggleAppStatus: (appId: String, status: String) -> Unit,
    onRunEndpointTest: (ApiEndpointDoc) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val clipboard = LocalClipboardManager.current

    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var showRegisterModal by remember { mutableStateOf(false) }
    var appName by remember { mutableStateOf("") }
    var appDesc by remember { mutableStateOf("") }
    var appCallback by remember { mutableStateOf("") }
    var selectedScopes by remember { mutableStateOf(setOf("profile:read", "media:read")) }

    LaunchedEffect(Unit) {
        if (integrations.isEmpty()) onRefreshIntegrations()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("developer_portal_screen"),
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
                    Text("Developer Portal", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Apps, docs, service status, and test console", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        item(key = "tabs") {
            GlassTabBar(
                tabs = listOf("Apps", "Docs", "Status", "Test"),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
            )
        }

        when (selectedTab) {
            0 -> {
                item(key = "register_btn") {
                    GlassButton(
                        text = "Register application",
                        leadingIcon = Icons.Rounded.Add,
                        onClick = { showRegisterModal = true },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "dev_register_app_button",
                    )
                }

                if (apps.isEmpty()) {
                    item(key = "apps_empty") {
                        EmptyStatePanel(
                            icon = Icons.Rounded.Code,
                            title = "No developer apps yet",
                            subtitle = "Register an app to get a public ID and a one-time API key hash.",
                        )
                    }
                } else {
                    items(apps, key = { it.id }) { app ->
                        val active = app.status == "ACTIVE"
                        GlassCard(tone = GlassTone.DARK) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(app.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                GlassSurface(shape = RoundedCornerShape(8.dp), tone = GlassTone.SUBTLE) {
                                    Text(
                                        text = app.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) StatusSuccess else StatusError,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            if (app.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(app.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("App ID: ${app.publicAppId}", style = MaterialTheme.typography.labelSmall, color = TextTertiary, fontFamily = FontFamily.Monospace)
                            Text("Key prefix: ${app.keyPrefix}••• (secret not stored)", style = MaterialTheme.typography.labelSmall, color = TextTertiary, fontFamily = FontFamily.Monospace)
                            if (app.scopes.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("Scopes: ${app.scopes.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, color = StatusInfo)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassButton(
                                    text = "Rotate key",
                                    leadingIcon = Icons.Rounded.Key,
                                    style = GlassButtonStyle.SECONDARY,
                                    enabled = app.status != "REVOKED",
                                    onClick = { onRotateKey(app.id) },
                                    modifier = Modifier.weight(1f),
                                )
                                GlassButton(
                                    text = if (active) "Disable" else "Enable",
                                    style = GlassButtonStyle.SECONDARY,
                                    enabled = app.status != "REVOKED",
                                    onClick = { onToggleAppStatus(app.id, if (active) "DISABLED" else "ACTIVE") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                if (auditLogs.isNotEmpty()) {
                    item(key = "audit_header") {
                        Text("Recent activity", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    items(auditLogs.take(10), key = { it.id }) { log ->
                        GlassCard(tone = GlassTone.SUBTLE, contentPadding = PaddingValues(12.dp)) {
                            Text(log.action.replace('_', ' '), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text(log.detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                }
            }

            1 -> {
                item(key = "docs_intro") {
                    GlassCard(tone = GlassTone.SUBTLE) {
                        Text("Implemented contracts only", style = MaterialTheme.typography.titleSmall, color = StatusInfo)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Every endpoint below reflects what is actually available in this build. Private secrets are never embedded in the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                items(docs, key = { it.id }) { doc ->
                    GlassCard(tone = GlassTone.DARK) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassSurface(shape = RoundedCornerShape(6.dp), tone = GlassTone.SUBTLE) {
                                Text(
                                    doc.method,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmberOrange,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Text(doc.path, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontFamily = FontFamily.Monospace)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(doc.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Scope: ${doc.scope}  •  Limit: ${doc.rateLimit}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        Spacer(modifier = Modifier.height(6.dp))
                        GlassSurface(shape = RoundedCornerShape(8.dp), tone = GlassTone.SUBTLE) {
                            Text(
                                doc.sampleResponse,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                            )
                        }
                    }
                }
            }

            2 -> {
                item(key = "status_refresh") {
                    GlassButton(
                        text = if (checkingIntegrations) "Checking services…" else "Run health checks",
                        leadingIcon = Icons.Rounded.Refresh,
                        enabled = !checkingIntegrations,
                        onClick = onRefreshIntegrations,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                items(integrations, key = { it.id }) { svc ->
                    val color = when (svc.state) {
                        ConnectionState.CONNECTED -> StatusSuccess
                        ConnectionState.NOT_CONFIGURED -> TextSecondary
                        ConnectionState.AUTH_REQUIRED -> StatusWarning
                        ConnectionState.PERMISSION_DENIED, ConnectionState.UNAVAILABLE -> StatusError
                    }
                    val icon = when (svc.state) {
                        ConnectionState.CONNECTED -> Icons.Rounded.CheckCircle
                        ConnectionState.NOT_CONFIGURED -> Icons.Rounded.RemoveCircleOutline
                        else -> Icons.Rounded.ErrorOutline
                    }
                    GlassCard(tone = GlassTone.DARK) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(svc.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(svc.description, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                                Text(svc.state.label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val latencyText = svc.latencyMs?.let { "  •  ${it}ms" }.orEmpty()
                        Text("${svc.detail}$latencyText", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }

            else -> {
                item(key = "tester_note") {
                    Text(
                        "Run controlled read-only checks. Admin mutations are blocked here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                items(docs, key = { "test_${it.id}" }) { doc ->
                    GlassCard(tone = GlassTone.DARK) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.path, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontFamily = FontFamily.Monospace)
                                Text("${doc.method}  •  ${doc.scope}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                            }
                            GlassButton(
                                text = "Run",
                                leadingIcon = Icons.Rounded.PlayArrow,
                                style = GlassButtonStyle.SECONDARY,
                                onClick = { onRunEndpointTest(doc) },
                            )
                        }
                    }
                }
                if (lastTestResponse != null) {
                    item(key = "test_result") {
                        GlassCard(tone = GlassTone.SUBTLE) {
                            val color = if (lastTestResponse.ok) StatusSuccess else StatusWarning
                            Text(
                                "Result: ${lastTestResponse.statusCode ?: "—"} ${lastTestResponse.summary} (${lastTestResponse.durationMs}ms)",
                                style = MaterialTheme.typography.labelLarge,
                                color = color,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                lastTestResponse.bodyPreview,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRegisterModal) {
        GlassModal(onDismiss = { showRegisterModal = false }, title = "Register application") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = appName, onValueChange = { appName = it }, label = { Text("App name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = appDesc, onValueChange = { appDesc = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = appCallback, onValueChange = { appCallback = it }, label = { Text("HTTPS callback URL (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Scopes", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DeathLegionScopes.ALL.forEach { (scope, _) ->
                        val picked = scope in selectedScopes
                        GlassPillChip(
                            label = scope,
                            selected = picked,
                            onClick = {
                                selectedScopes = if (picked && selectedScopes.size > 1) {
                                    selectedScopes - scope
                                } else {
                                    selectedScopes + scope
                                }
                            },
                        )
                    }
                }
                GlassButton(
                    text = "Create app",
                    enabled = appName.trim().length >= 2 && (appCallback.isBlank() || appCallback.startsWith("https://")),
                    onClick = {
                        onRegisterApp(appName, appDesc, appCallback, selectedScopes.toList())
                        appName = ""
                        appDesc = ""
                        appCallback = ""
                        showRegisterModal = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (oneTimeCredential != null) {
        GlassModal(onDismiss = onDismissCredential, title = "Save your key now") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "This secret is shown only once. We store only its cryptographic hash and cannot display it again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StatusWarning,
                )
                GlassSurface(shape = RoundedCornerShape(10.dp), tone = GlassTone.SUBTLE) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        Text("Public App ID", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        Text(oneTimeCredential.publicAppId, style = MaterialTheme.typography.bodySmall, color = TextPrimary, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Secret key (one-time)", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        Text(oneTimeCredential.oneTimeSecret, style = MaterialTheme.typography.bodySmall, color = EmberOrange, fontFamily = FontFamily.Monospace)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassButton(
                        text = "Copy secret",
                        leadingIcon = Icons.Rounded.ContentCopy,
                        style = GlassButtonStyle.SECONDARY,
                        onClick = { clipboard.setText(AnnotatedString(oneTimeCredential.oneTimeSecret)) },
                        modifier = Modifier.weight(1f),
                    )
                    GlassButton(
                        text = "Done",
                        onClick = onDismissCredential,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
