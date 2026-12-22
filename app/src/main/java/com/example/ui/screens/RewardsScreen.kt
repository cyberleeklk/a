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
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.data.model.CoinShopItem
import com.example.data.model.UserInventoryItem
import com.example.ui.components.GlassTabBar
import com.example.data.model.CoinLedgerEntry
import com.example.data.model.PlatformConfig
import com.example.data.model.RewardClaim
import com.example.data.model.UserProfile
import com.example.ui.UiState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassButtonStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTone
import com.example.ui.theme.CoinGold
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun RewardsScreen(
    profileState: UiState<UserProfile?>,
    ledgerState: UiState<List<CoinLedgerEntry>>,
    claimsState: UiState<List<RewardClaim>>,
    platformConfigState: UiState<PlatformConfig>,
    shopItems: List<CoinShopItem> = emptyList(),
    inventoryItems: List<UserInventoryItem> = emptyList(),
    onSubmitClaim: (claimType: String, amount: Long, description: String, key: String?) -> Unit,
    onToggleEquipItem: (itemId: String, equipped: Boolean) -> Unit = { _, _ -> },
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val ledger = (ledgerState as? UiState.Success)?.data.orEmpty()
    val claims = (claimsState as? UiState.Success)?.data.orEmpty()
    val config = (platformConfigState as? UiState.Success)?.data ?: PlatformConfig()
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("rewards_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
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
                    Text("Rewards Center", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("DEATH COINS loyalty ledger • Server-verified", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        // Liquid Glass Wallet Card
        item(key = "wallet") {
            GlassCard(tone = GlassTone.ACCENT, shape = RoundedCornerShape(26.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("AVAILABLE BALANCE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.MonetizationOn, null, tint = CoinGold, modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("${profile.coinBalance} DC", style = MaterialTheme.typography.displaySmall, color = TextPrimary)
                        }
                    }
                    GlassSurface(shape = RoundedCornerShape(14.dp), tone = GlassTone.DARK) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, null, tint = StatusSuccess, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Immutable", style = MaterialTheme.typography.labelSmall, color = StatusSuccess)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Death Coins are non-cash platform loyalty credits. Balances are written exclusively by server verification — never modified client-side.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        item(key = "tabs") {
            GlassTabBar(
                tabs = listOf("Wallet", "Shop", "Inventory"),
                selectedIndex = activeTab,
                onSelect = { activeTab = it },
            )
        }

        if (activeTab == 1) {
            item(key = "shop_info") {
                GlassCard(tone = GlassTone.SUBTLE) {
                    Text("Cosmetic Shop", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "Purchases require server-verified coin deduction transactions so balances stay tamper-proof. Browse active catalog items below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
            if (shopItems.isEmpty()) {
                item(key = "shop_empty") {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CardGiftcard,
                        title = "No shop items published yet",
                        subtitle = "Admins can publish profile frames, themes, chat bubble styles, and badges from the Admin Console.",
                    )
                }
            } else {
                items(shopItems, key = { it.id }) { item ->
                    GlassCard(tone = GlassTone.DARK) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.category} • ${item.rarity}", style = MaterialTheme.typography.labelSmall, color = CoinGold)
                                Text(item.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            GlassButton(
                                text = "${item.priceCoins} DC",
                                style = GlassButtonStyle.SECONDARY,
                                onClick = {
                                    onSubmitClaim("REDEEM_ITEM", item.priceCoins, "Redeem ${item.name}", "shop_${item.id}")
                                },
                            )
                        }
                    }
                }
            }
        } else if (activeTab == 2) {
            if (inventoryItems.isEmpty()) {
                item(key = "inv_empty") {
                    EmptyStatePanel(
                        icon = Icons.Rounded.CardGiftcard,
                        title = "Inventory is empty",
                        subtitle = "Verified shop items, frames, and earned cosmetics will appear here ready to equip.",
                    )
                }
            } else {
                items(inventoryItems, key = { it.id }) { inv ->
                    GlassCard(tone = GlassTone.DARK) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${inv.category} • ${inv.rarity}", style = MaterialTheme.typography.labelSmall, color = CoinGold)
                                Text(inv.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            GlassButton(
                                text = if (inv.equipped) "Unequip" else "Equip",
                                style = if (inv.equipped) GlassButtonStyle.PRIMARY else GlassButtonStyle.SECONDARY,
                                onClick = { onToggleEquipItem(inv.id, !inv.equipped) },
                            )
                        }
                    }
                }
            }
        } else {
            // Earn Section + 7-Day Daily Rewards Calendar
            item(key = "daily_earn") {
                GlassCard(tone = GlassTone.DARK) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarToday, null, tint = EmberOrange, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("7-Day Daily Rewards", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Today: +${config.dailyCheckinCoins} DC • Server-verified once daily", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        GlassButton(
                            text = "Claim",
                            onClick = {
                                onSubmitClaim(
                                    "DAILY_CHECKIN",
                                    config.dailyCheckinCoins,
                                    "Daily check-in reward request",
                                    null,
                                )
                            },
                            testTag = "rewards_daily_claim_button",
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(7) { idx ->
                            val dayNum = idx + 1
                            val reward = config.dailyCheckinCoins + (idx * 5L)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(56.dp)
                                    .background(EmberOrange.copy(alpha = if (dayNum == 1) 0.18f else 0.06f), RoundedCornerShape(12.dp))
                                    .border(1.dp, EmberOrange.copy(alpha = if (dayNum == 1) 0.6f else 0.18f), RoundedCornerShape(12.dp))
                                    .padding(vertical = 8.dp),
                            ) {
                                Text("D$dayNum", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text("+$reward", style = MaterialTheme.typography.labelLarge, color = CoinGold)
                            }
                        }
                    }
                }
            }
        }

        item(key = "rewarded_ad") {
            GlassCard(tone = GlassTone.SUBTLE) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.OndemandVideo, null, tint = CoinGold, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Watch & Earn (+${config.rewardedAdCoins} DC)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "Limit ${config.dailyRewardAdLimit}/day • Requires AdMob SSV server callback before crediting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassButton(
                    text = "Ad SDK Not Linked",
                    style = GlassButtonStyle.SECONDARY,
                    enabled = false,
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Pending Claims Queue
        if (claims.isNotEmpty()) {
            item(key = "claims_header") {
                Text("Verification Queue (${claims.size})", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }
            items(claims, key = { it.id }) { claim ->
                GlassCard(tone = GlassTone.SUBTLE, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(claim.description, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${claim.claimType} • Key: ${claim.rewardKey}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        }
                        GlassSurface(shape = RoundedCornerShape(10.dp), tone = GlassTone.DARK) {
                            Text(
                                text = "${claim.status} • +${claim.requestedAmount} DC",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (claim.status == "VERIFIED") StatusSuccess else StatusWarning,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Ledger History
        item(key = "ledger_header") {
            Text("Transaction Ledger", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
        }
        if (ledger.isEmpty()) {
            item(key = "ledger_empty") {
                EmptyStatePanel(
                    icon = Icons.Rounded.CardGiftcard,
                    title = "No transactions yet",
                    subtitle = "Your coin activity shows up here after check-ins and purchases.",
                )
            }
        } else {
            items(ledger, key = { it.id }) { entry ->
                GlassCard(tone = GlassTone.DARK, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.reason, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("${entry.txType} • ${entry.status}", style = MaterialTheme.typography.labelSmall, color = TextTertiary)
                        }
                        Text(
                            text = "${if (entry.amount >= 0) "+" else ""}${entry.amount} DC",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (entry.amount >= 0) StatusSuccess else EmberOrange,
                        )
                    }
                }
            }
        }
    }
}
