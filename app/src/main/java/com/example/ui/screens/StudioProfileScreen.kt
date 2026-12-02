package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CreatorEarning
import com.example.model.MonetizationConfig
import com.example.model.SubscriptionTier
import com.example.model.UserProfile
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun StudioProfileScreen(
    userProfile: UserProfile?,
    userEmail: String,
    userName: String,
    isAdmin: Boolean,
    notificationsEnabled: Boolean,
    monetizationConfig: MonetizationConfig,
    creatorEarnings: List<CreatorEarning>,
    favoritesCount: Int,
    historyCount: Int,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectSubscription: (SubscriptionTier) -> Unit,
    onWatchRewardedAd: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit,
) {
    val activeTier = SubscriptionTier.fromRaw(userProfile?.subscriptionTier ?: SubscriptionTier.FREE.name)
    val rewardPoints = userProfile?.rewardPoints ?: 0L
    val totalCreatorUsd = creatorEarnings.sumOf { it.adRevenueUsd + it.subscriptionShareUsd }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Account & Studio",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
        }

        // Profile Summary Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, ObsidianCardBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    color = CrimsonPrimary.copy(alpha = 0.2f),
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = CrimsonPrimary,
                        modifier = Modifier.padding(14.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = userProfile?.displayName?.ifBlank { userName } ?: userName,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = userEmail.ifBlank { "Google Account" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = AmberGold.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = activeTier.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (isAdmin) {
                            Surface(color = ElectricCyan.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "OWNER / ADMIN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Stats
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricBox("My List", "$favoritesCount", ElectricCyan, Modifier.weight(1f))
                MetricBox("Watched", "$historyCount", TextPrimary, Modifier.weight(1f))
                MetricBox("PK Points", "$rewardPoints", AmberGold, Modifier.weight(1f))
            }
        }

        // Notifications Toggle
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.Notifications, null, tint = ElectricCyan)
                    Column {
                        Text("Premiere & Live Alerts", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Receive new episode, live match & download updates", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                    modifier = Modifier.testTag("notifications_toggle_switch"),
                )
            }
        }

        if (monetizationConfig.rewardedAdsEnabled) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, AmberGold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Filled.CardGiftcard, null, tint = AmberGold, modifier = Modifier.size(32.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Earn PK Reward Points", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "Watch a short AdMob rewarded video to earn bonus points.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Button(
                        onClick = onWatchRewardedAd,
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color.Black),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("watch_rewarded_ad_button"),
                    ) {
                        Text("Watch", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Admin & Owner Upload Dashboard Entry (Secured)
        if (isAdmin) {
            item {
                Button(
                    onClick = onOpenAdminDashboard,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color.Black),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_admin_dashboard_button"),
                ) {
                    Icon(Icons.Filled.AdminPanelSettings, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Owner Upload & Admin Dashboard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Subscription Plans
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.WorkspacePremium, null, tint = AmberGold)
                    Text("Membership Plans", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
                Text(
                    text = "Plan switching updates your Firestore profile tier in real time. Connect Google Play Billing for production checkout.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )

                val plans = listOf(
                    Triple(SubscriptionTier.FREE, "$0.00 / mo", "Ad-supported HD streaming & Live TV"),
                    Triple(
                        SubscriptionTier.PLUS,
                        "$%.2f / mo".format(monetizationConfig.plusMonthlyPriceUsd),
                        "Ad-free 1080p Full HD streaming + Offline Downloads",
                    ),
                    Triple(
                        SubscriptionTier.VIP,
                        "$%.2f / mo".format(monetizationConfig.vipMonthlyPriceUsd),
                        "4K UHD HDR, TV Casting, VIP Exclusives & Early Premieres",
                    ),
                )
                plans.forEach { (tier, price, perk) ->
                    val selected = activeTier == tier
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) CrimsonPrimary.copy(alpha = 0.14f) else ObsidianSurface)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) CrimsonPrimary else ObsidianCardBorder,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable { onSelectSubscription(tier) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tier.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(perk, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(price, style = MaterialTheme.typography.labelLarge, color = AmberGold)
                            if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Active", tint = EmeraldLive, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Transparent Revenue-Sharing Model Info
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Monetization & Revenue-Sharing Model", style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                Text(
                    text = "• Active Creator Split: ${monetizationConfig.creatorRevenueSharePct}% Creator / ${100 - monetizationConfig.creatorRevenueSharePct}% Platform.\n" +
                        "• Revenue Streams: AdMob (Banner, Interstitial, Rewarded), PK Plus / VIP Subscriptions, and Partner Sponsorships.\n" +
                        "• Note: Ledger amounts reflect recorded analytics/test data; live earnings depend on verified ad impressions, Play Billing subscriptions, and licensing terms—never guaranteed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }

        // Creator Earnings Ledger
        if (creatorEarnings.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.MonetizationOn, null, tint = EmeraldLive)
                        Text("Creator Earnings", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    }
                    Text(
                        text = "$%.2f".format(totalCreatorUsd),
                        style = MaterialTheme.typography.titleLarge,
                        color = EmeraldLive,
                    )
                }
            }
            items(creatorEarnings, key = { it.id }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianCardBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.mediaTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${entry.impressions} impressions • %.1f watch hrs".format(entry.watchHours),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$%.2f".format(entry.adRevenueUsd + entry.subscriptionShareUsd),
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldLive,
                        )
                        Text(entry.payoutStatus, style = MaterialTheme.typography.labelSmall, color = AmberGold)
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = CrimsonPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = CrimsonPrimary, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
