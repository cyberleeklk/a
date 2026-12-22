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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.BillingRecord
import com.example.data.model.MembershipStatusRecord
import com.example.data.model.PlatformConfig
import com.example.data.model.UserProfile
import com.example.ui.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTabBar
import com.example.ui.components.GlassTone
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun SubscriptionsScreen(
    profileState: UiState<UserProfile?>,
    billingState: UiState<List<BillingRecord>>,
    platformConfigState: UiState<PlatformConfig>,
    membershipStatus: MembershipStatusRecord? = null,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val config = (platformConfigState as? UiState.Success)?.data ?: PlatformConfig()
    val receipts = (billingState as? UiState.Success)?.data.orEmpty()
    var currencyTab by remember { mutableIntStateOf(0) } // 0 = LKR, 1 = USD

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("subscriptions_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "topbar") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassSurface(shape = CircleShape, tone = GlassTone.DARK) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = TextPrimary)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Memberships", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Current tier: ${profile.planTier}", style = MaterialTheme.typography.bodySmall, color = EmberOrange)
                }
            }
        }

        item(key = "billing_disclosure") {
            GlassCard(tone = GlassTone.SUBTLE) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, null, tint = StatusInfo, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("BILLING UNAVAILABLE", style = MaterialTheme.typography.labelSmall, color = StatusInfo)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Plan switching is turned off until Google Play Billing is connected. Prices below are for preview only. Trials are never started or renewed automatically without store confirmation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        item(key = "trial_status") {
            GlassCard(tone = GlassTone.DARK) {
                Text("Free Trial Status", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                val trialLine = when (membershipStatus?.trialStatus) {
                    "ACTIVE" -> "Trial active (${membershipStatus.trialDurationDays} days configured)."
                    "EXPIRED" -> "Your previous trial has ended."
                    "CANCELLED" -> "Your trial was cancelled."
                    else -> "Free trials are not enabled yet until store billing is connected."
                }
                Text(trialLine, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Text(
                    "Eligible benefits and cancellation always follow the verified store subscription state.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                )
            }
        }

        item(key = "currency") {
            GlassTabBar(
                tabs = listOf("Sri Lanka (LKR)", "Global (USD)"),
                selectedIndex = currencyTab,
                onSelect = { currencyTab = it },
            )
        }

        item(key = "free") {
            PlanCard(
                tier = "FREE",
                priceLabel = if (currencyTab == 0) "LKR 0 / mo" else "$0.00 / mo",
                active = profile.planTier == "FREE",
                perks = listOf(
                    "Browse verified anime metadata catalogue",
                    "Authorized free-tier streams (ad-supported)",
                    "Cloud-synced watchlist & continue watching",
                    "Eligible Death Coins daily check-in claims",
                ),
            )
        }

        item(key = "premium") {
            PlanCard(
                tier = "PREMIUM",
                priceLabel = if (currencyTab == 0) "LKR ${config.premiumMonthlyLkr} / mo" else "$${String.format("%.2f", config.premiumMonthlyUsdCents / 100.0)} / mo",
                active = profile.planTier == "PREMIUM",
                highlighted = true,
                perks = listOf(
                    "Ad-free eligible licensed playback",
                    "Higher available streaming bitrate & resolution",
                    "Expanded offline download slots where licensed",
                    "Cross-device sync & profile customization",
                ),
            )
        }

        item(key = "ultimate") {
            PlanCard(
                tier = "ULTIMATE",
                priceLabel = if (currencyTab == 0) "LKR ${config.ultimateMonthlyLkr} / mo" else "$${String.format("%.2f", config.ultimateMonthlyUsdCents / 100.0)} / mo",
                active = profile.planTier == "ULTIMATE",
                perks = listOf(
                    "All Premium benefits included",
                    "Highest licensed streaming quality available",
                    "Expanded concurrent-device allowance",
                    "Priority offline & seasonal profile badges",
                ),
            )
        }

        item(key = "creator") {
            PlanCard(
                tier = "CREATOR",
                priceLabel = "${config.creatorRevenueSharePct}% Rev Share",
                active = profile.planTier == "CREATOR",
                perks = listOf(
                    "Approval-based Creator Studio publishing access",
                    "Rights documentation & moderation pipeline",
                    "Verified analytics & revenue-share dashboard",
                    "Configurable payout requests & audit logs",
                ),
            )
        }

        item(key = "receipts_header") {
            Text("Billing History", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }

        if (receipts.isEmpty()) {
            item(key = "receipts_empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.ReceiptLong,
                    title = "No billing records yet",
                    subtitle = "Your receipts and renewals appear here.",
                )
            }
        } else {
            items(receipts, key = { it.id }) { receipt ->
                GlassCard(tone = GlassTone.DARK, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("${receipt.planTier} • ${receipt.status}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Order: ${receipt.providerOrderId}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        }
                        Text(
                            text = "${receipt.currency} ${receipt.amountMinor}",
                            style = MaterialTheme.typography.titleMedium,
                            color = StatusSuccess,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanCard(
    tier: String,
    priceLabel: String,
    active: Boolean,
    highlighted: Boolean = false,
    perks: List<String>,
) {
    GlassCard(
        tone = when {
            active -> GlassTone.ACCENT
            highlighted -> GlassTone.FROSTED
            else -> GlassTone.DARK
        },
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(tier, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text(priceLabel, style = MaterialTheme.typography.titleMedium, color = EmberOrange)
            }
            if (active) {
                GlassSurface(shape = RoundedCornerShape(10.dp), tone = GlassTone.DARK) {
                    Text(
                        text = "CURRENT",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusSuccess,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        perks.forEach { perk ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 3.dp),
            ) {
                Icon(Icons.Rounded.CheckCircle, null, tint = if (active || highlighted) EmberOrange else TextSecondary, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(perk, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
        }
    }
}
