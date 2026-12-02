package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.AdMobBannerSlot
import com.example.media.DownloadStatus
import com.example.media.OfflineDownloadItem
import com.example.model.AppNotificationItem
import com.example.model.CatalogItem
import com.example.model.FavoriteItem
import com.example.model.LiveChannel
import com.example.model.MonetizationConfig
import com.example.model.SubscriptionTier
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.WatchHistoryItem
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.PkArtworkImage
import com.example.ui.components.SectionHeader
import com.example.ui.components.TvCastBottomSheet
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    catalogState: UiState<List<CatalogItem>>,
    liveChannelsState: UiState<List<LiveChannel>>,
    recommendedItems: List<CatalogItem>,
    notifications: List<AppNotificationItem>,
    unreadNotificationCount: Int,
    favorites: List<FavoriteItem>,
    watchHistory: List<WatchHistoryItem>,
    downloads: List<OfflineDownloadItem>,
    userProfile: UserProfile?,
    monetizationConfig: MonetizationConfig,
    onOpenSearch: () -> Unit,
    onMarkNotificationsSeen: () -> Unit,
    onOpenNotificationMedia: (String) -> Unit,
    onStatusMessage: (String) -> Unit,
    onOpenDetail: (CatalogItem) -> Unit,
    onPlayCatalogItem: (CatalogItem) -> Unit,
    onToggleFavorite: (CatalogItem) -> Unit,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onOpenLiveChannel: (LiveChannel) -> Unit,
    onOpenLiveTab: () -> Unit,
) {
    val downloadedIds = downloads.filter { it.status == DownloadStatus.COMPLETED }.map { it.mediaId }.toSet()
    val favoriteIds = favorites.map { it.mediaId }.toSet()
    val isFreeTier = SubscriptionTier.fromRaw(userProfile?.subscriptionTier ?: "") == SubscriptionTier.FREE

    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showCastSheet by remember { mutableStateOf(false) }

    when (catalogState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CrimsonPrimary)
            }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(catalogState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val catalog = catalogState.data
            val hero = catalog.firstOrNull()
            val trending = catalog.sortedByDescending { it.popularityScore }
            val originals = catalog.filter { it.category.equals("Originals", ignoreCase = true) }
                .ifEmpty { catalog.take(4) }
            val recent = catalog.sortedByDescending { it.releaseYear }
            val liveChannels = (liveChannelsState as? UiState.Success)?.data ?: emptyList()

            LazyColumn(
                modifier = Modifier.fillMaxSize().background(ObsidianVoid),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // Featured Hero Showcase
                if (hero != null) {
                    item {
                        FeaturedHeroBanner(
                            hero = hero,
                            isFavorite = hero.id in favoriteIds,
                            unreadCount = unreadNotificationCount,
                            onCastClick = { showCastSheet = true },
                            onNotificationsClick = {
                                onMarkNotificationsSeen()
                                showNotificationsSheet = true
                            },
                            onSearchClick = onOpenSearch,
                            onPlay = { onPlayCatalogItem(hero) },
                            onInfo = { onOpenDetail(hero) },
                            onToggleFavorite = { onToggleFavorite(hero) },
                        )
                    }
                }

                // AdMob Banner for Free Tier
                if (isFreeTier && monetizationConfig.bannerAdsEnabled) {
                    item {
                        AdMobBannerSlot(adUnitId = monetizationConfig.bannerAdUnitId)
                    }
                }

                // Brand Sponsorship Placement
                if (monetizationConfig.sponsorshipEnabled && monetizationConfig.sponsorshipPartner.isNotBlank()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianElevated)
                                .border(1.dp, AmberGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(Icons.Filled.Campaign, contentDescription = null, tint = AmberGold)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Partner Showcase • ${monetizationConfig.sponsorshipPartner}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberGold,
                                )
                                Text(
                                    text = monetizationConfig.sponsorshipTagline.ifBlank {
                                        "Legitimate brand sponsorship supporting creator payouts"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Cross-Device Continue Watching
                if (watchHistory.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = "Continue Watching",
                                subtitle = "Synced across your devices",
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(watchHistory.take(8), key = { it.mediaId }) { history ->
                                    ContinueWatchingCard(
                                        item = history,
                                        onClick = { onResumeHistory(history) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Personalized Recommendations
                if (recommendedItems.isNotEmpty()) {
                    item {
                        CatalogHorizontalRail(
                            title = "Recommended For You",
                            subtitle = "Personalized from your watch history & list",
                            items = recommendedItems,
                            downloadedIds = downloadedIds,
                            onOpenDetail = onOpenDetail,
                        )
                    }
                }

                // Live Broadcast Strip
                if (liveChannels.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(
                                title = "Live on PK TV",
                                subtitle = "24/7 global news, sports & cinema feeds",
                                trailingAction = {
                                    Text(
                                        text = "View All",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricCyan,
                                        modifier = Modifier
                                            .clickable(onClick = onOpenLiveTab)
                                            .padding(8.dp),
                                    )
                                },
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(liveChannels.take(5), key = { it.id }) { ch ->
                                    Row(
                                        modifier = Modifier
                                            .width(258.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(ObsidianElevated)
                                            .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
                                            .clickable { onOpenLiveChannel(ch) }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(10.dp)),
                                        ) {
                                            PkArtworkImage(ch.logoKey, ch.name, Modifier.fillMaxSize())
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(4.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(CrimsonPrimary)
                                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                                            ) {
                                                Text("LIVE", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "CH ${ch.channelNumber} • ${ch.name}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = ch.currentProgram,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${ch.language} • ${ch.country}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ElectricCyan,
                                                maxLines = 1,
                                            )
                                        }
                                        Icon(Icons.Filled.LiveTv, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Trending Now
                item {
                    CatalogHorizontalRail(
                        title = "Trending Now",
                        subtitle = "Most watched across PK TV",
                        items = trending,
                        downloadedIds = downloadedIds,
                        onOpenDetail = onOpenDetail,
                    )
                }

                // PK Originals
                item {
                    CatalogHorizontalRail(
                        title = "PK Originals",
                        subtitle = "Exclusive 4K films & creator series",
                        items = originals,
                        downloadedIds = downloadedIds,
                        onOpenDetail = onOpenDetail,
                    )
                }

                // Recently Added
                item {
                    CatalogHorizontalRail(
                        title = "Recently Added",
                        subtitle = "Freshly premiered releases",
                        items = recent,
                        downloadedIds = downloadedIds,
                        onOpenDetail = onOpenDetail,
                    )
                }

                // Favorites / My List
                if (favoriteIds.isNotEmpty()) {
                    val myList = catalog.filter { it.id in favoriteIds }
                    if (myList.isNotEmpty()) {
                        item {
                            CatalogHorizontalRail(
                                title = "My List",
                                subtitle = "Saved to your watchlist",
                                items = myList,
                                downloadedIds = downloadedIds,
                                onOpenDetail = onOpenDetail,
                            )
                        }
                    }
                }
            }

            if (showNotificationsSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showNotificationsSheet = false },
                    containerColor = ObsidianElevated,
                    contentColor = TextPrimary,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Notifications & Premieres", style = MaterialTheme.typography.titleLarge)
                        if (notifications.isEmpty()) {
                            Text(
                                text = "Notifications are paused or no new alerts right now. Manage alerts in Studio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        } else {
                            notifications.forEach { note ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ObsidianSurface)
                                        .border(1.dp, ObsidianCardBorder, RoundedCornerShape(12.dp))
                                        .clickable {
                                            showNotificationsSheet = false
                                            note.targetMediaId?.let(onOpenNotificationMedia)
                                        }
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(color = CrimsonPrimary.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)) {
                                        Text(
                                            text = note.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CrimsonPrimary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(note.message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }

            if (showCastSheet) {
                TvCastBottomSheet(
                    title = hero?.title,
                    streamUrl = hero?.streamUrl,
                    onDismiss = { showCastSheet = false },
                    onStatusMessage = onStatusMessage,
                )
            }
        }
    }
}

@Composable
private fun FeaturedHeroBanner(
    hero: CatalogItem,
    isFavorite: Boolean,
    unreadCount: Int,
    onCastClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onSearchClick: () -> Unit,
    onPlay: () -> Unit,
    onInfo: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(440.dp),
    ) {
        PkArtworkImage(
            artworkKey = hero.backdropKey,
            contentDescription = hero.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x99080A10),
                            Color(0x33080A10),
                            Color(0xD8080A10),
                            ObsidianVoid,
                        )
                    )
                )
        )

        // Top Floating Brand + Cast + Notifications + Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.pk_tv_brand_logo),
                    contentDescription = "PK TV logo",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(9.dp)),
                    contentScale = ContentScale.Crop,
                )
                Text(
                    text = "PK TV",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onCastClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ObsidianGlass)
                        .testTag("home_cast_button"),
                ) {
                    Icon(Icons.Filled.Cast, contentDescription = "Cast to TV", tint = ElectricCyan)
                }
                IconButton(
                    onClick = onNotificationsClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ObsidianGlass)
                        .testTag("home_notifications_button"),
                ) {
                    BadgedBox(
                        badge = {
                            if (unreadCount > 0) {
                                Badge(containerColor = CrimsonPrimary) {
                                    Text("$unreadCount", color = Color.White)
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = TextPrimary)
                    }
                }
                IconButton(
                    onClick = onSearchClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ObsidianGlass)
                        .testTag("home_search_button"),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = "Search catalog", tint = TextPrimary)
                }
            }
        }

        // Bottom Hero Title & CTAs
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    color = CrimsonPrimary,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = hero.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Surface(
                    color = ObsidianGlass,
                    shape = RoundedCornerShape(6.dp),
                ) {
                    Text(
                        text = hero.maxResolution.ifBlank { "1080p" },
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Filled.Star, null, tint = AmberGold, modifier = Modifier.size(14.dp))
                    Text("%.1f".format(hero.rating), style = MaterialTheme.typography.labelMedium, color = AmberGold)
                }
                Text(
                    text = "${hero.releaseYear} • ${hero.genres.take(2).joinToString(" • ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
            }

            Text(
                text = hero.title,
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = hero.synopsis,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_play_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Watch Now", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onToggleFavorite,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = "My List",
                        tint = if (isFavorite) ElectricCyan else TextPrimary,
                    )
                }
                OutlinedButton(
                    onClick = onInfo,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp).testTag("hero_info_button"),
                ) {
                    Icon(Icons.Filled.Info, contentDescription = "Details", tint = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun CatalogHorizontalRail(
    title: String,
    subtitle: String,
    items: List<CatalogItem>,
    downloadedIds: Set<String>,
    onOpenDetail: (CatalogItem) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(title = title, subtitle = subtitle)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(items, key = { it.id }) { item ->
                MediaPosterCard(
                    item = item,
                    isDownloaded = item.id in downloadedIds,
                    onClick = { onOpenDetail(item) },
                )
            }
        }
    }
}
