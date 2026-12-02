package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SampleCatalogSeed
import com.example.model.CatalogItem
import com.example.model.CreatorEarning
import com.example.model.LiveCategory
import com.example.model.LiveChannel
import com.example.model.MediaType
import com.example.model.MonetizationConfig
import com.example.model.SubscriptionTier
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.PkArtworkImage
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
fun AdminDashboardScreen(
    isAdmin: Boolean,
    catalog: List<CatalogItem>,
    channels: List<LiveChannel>,
    users: List<UserProfile>,
    earnings: List<CreatorEarning>,
    monetizationConfig: MonetizationConfig,
    onBack: () -> Unit,
    onSeedCloudCatalog: () -> Unit,
    onSaveCatalogItem: (CatalogItem, Boolean) -> Unit,
    onDeleteCatalogItem: (String) -> Unit,
    onSaveLiveChannel: (LiveChannel, Boolean) -> Unit,
    onDeleteLiveChannel: (String) -> Unit,
    onUpdateUser: (String, UserRole, SubscriptionTier, Boolean) -> Unit,
    onSaveMonetizationConfig: (MonetizationConfig) -> Unit,
) {
    if (!isAdmin) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianVoid)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.Security, null, tint = CrimsonPrimary, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("Owner / Administrator Access Required", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            Text(
                text = "Only verified platform owners & administrators can upload assets, manage live channels, users, and monetization settings.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(16.dp))
            Button(onClick = onBack) { Text("Go Back") }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingCatalog by remember { mutableStateOf<Pair<CatalogItem, Boolean>?>(null) }
    var editingChannel by remember { mutableStateOf<Pair<LiveChannel, Boolean>?>(null) }

    val tabs = listOf("Upload & Catalog", "Live TV", "Users", "Monetization")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("Owner Studio & Admin", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text("PK TV Asset Upload & Control Center", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
            }
            Button(
                onClick = onSeedCloudCatalog,
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianElevated, contentColor = ElectricCyan),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("admin_seed_cloud_button"),
            ) {
                Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Seed Cloud", style = MaterialTheme.typography.labelMedium)
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = ObsidianSurface,
            contentColor = CrimsonPrimary,
            edgePadding = 12.dp,
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            text = label,
                            color = if (selectedTab == idx) CrimsonPrimary else TextSecondary,
                        )
                    },
                )
            }
        }

        when (selectedTab) {
            // 1. Owner Asset Upload & Catalog CRUD
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    item {
                        Button(
                            onClick = {
                                editingCatalog = CatalogItem(
                                    title = "",
                                    mediaType = MediaType.MOVIE.name,
                                    synopsis = "",
                                    genres = listOf("Action"),
                                    category = "Trending",
                                    language = "English",
                                    releaseYear = 2026L,
                                    releaseDate = "2026-05-01",
                                    rating = 8.5,
                                    durationMinutes = 110L,
                                    maxResolution = "4K UHD",
                                    posterKey = "img_poster_cyber",
                                    backdropKey = "img_hero_nebula",
                                    streamUrl = SampleCatalogSeed.HLS_MUX_BBB,
                                    trailerUrl = SampleCatalogSeed.MP4_BLAZES,
                                    owners = "PK Original Studios LLC",
                                    productionCompany = "PK Studios",
                                    director = "PK Direction Unit",
                                    actors = listOf("Aria Sterling", "Marcus Chen"),
                                    distributor = "PK Global Media Distribution",
                                    copyrightInfo = "© 2026 PK Original Studios. All Rights Reserved.",
                                    licensingDetails = "Authorized SVOD / AVOD Streaming • Offline Download Cleared",
                                    regionAvailability = "Global (4K UHD)",
                                    downloadable = true,
                                    published = true,
                                ) to true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_catalog_button"),
                        ) {
                            Icon(Icons.Filled.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Upload New Movie / Series & Owner Assets")
                        }
                    }

                    items(catalog, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianSurface)
                                .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PkArtworkImage(
                                artworkKey = item.posterKey,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${MediaType.fromRaw(item.mediaType).label} • ${item.maxResolution} • ${if (item.published) "Published" else "Draft"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                                Text(
                                    text = "Owner: ${item.owners.ifBlank { item.creatorName }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan,
                                )
                            }
                            Row {
                                IconButton(onClick = { editingCatalog = item to false }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit title", tint = ElectricCyan)
                                }
                                IconButton(onClick = { onDeleteCatalogItem(item.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete title", tint = CrimsonPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Live TV Channel Management
            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    item {
                        Button(
                            onClick = {
                                editingChannel = LiveChannel(
                                    name = "",
                                    category = LiveCategory.ENTERTAINMENT.name,
                                    language = "English",
                                    country = "Global",
                                    channelNumber = 120L,
                                    logoKey = "img_live_studio",
                                    streamUrl = SampleCatalogSeed.HLS_MUX_BBB,
                                    currentProgram = "Live Broadcast",
                                    nextProgram = "Upcoming Special",
                                    programDescription = "24/7 authorized live feed",
                                    popularityScore = 850L,
                                    active = true,
                                    viewerCount = 500L,
                                ) to true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_channel_button"),
                        ) {
                            Icon(Icons.Filled.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Live TV Channel")
                        }
                    }

                    items(channels, key = { it.id }) { ch ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianSurface)
                                .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("CH ${ch.channelNumber} • ${ch.name}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${LiveCategory.fromRaw(ch.category).label} • ${ch.language} (${ch.country}) • ${if (ch.active) "On Air" else "Offline"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                            Row {
                                IconButton(onClick = { editingChannel = ch to false }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit channel", tint = ElectricCyan)
                                }
                                IconButton(onClick = { onDeleteLiveChannel(ch.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete channel", tint = CrimsonPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // 3. User Management
            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (users.isEmpty()) {
                        item {
                            Text(
                                text = "Signed-in users appear here automatically from Firestore.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                    }
                    items(users, key = { it.userId }) { user ->
                        val role = UserRole.fromRaw(user.role)
                        val tier = SubscriptionTier.fromRaw(user.subscriptionTier)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianSurface)
                                .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(user.email, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                                Surface(
                                    color = if (user.accountSuspended) CrimsonPrimary else EmeraldLive.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Text(
                                        text = if (user.accountSuspended) "SUSPENDED" else role.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (user.accountSuspended) Color.White else EmeraldLive,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextButton(onClick = {
                                    val nextRole = when (role) {
                                        UserRole.VIEWER -> UserRole.CREATOR
                                        UserRole.CREATOR -> UserRole.ADMIN
                                        UserRole.ADMIN -> UserRole.VIEWER
                                    }
                                    onUpdateUser(user.userId, nextRole, tier, user.accountSuspended)
                                }) {
                                    Text("Role: ${role.name}", color = ElectricCyan)
                                }
                                TextButton(onClick = {
                                    val nextTier = when (tier) {
                                        SubscriptionTier.FREE -> SubscriptionTier.PLUS
                                        SubscriptionTier.PLUS -> SubscriptionTier.VIP
                                        SubscriptionTier.VIP -> SubscriptionTier.FREE
                                    }
                                    onUpdateUser(user.userId, role, nextTier, user.accountSuspended)
                                }) {
                                    Text("Plan: ${tier.name}", color = AmberGold)
                                }
                                TextButton(onClick = {
                                    onUpdateUser(user.userId, role, tier, !user.accountSuspended)
                                }) {
                                    Text(if (user.accountSuspended) "Restore" else "Suspend", color = CrimsonPrimary)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Monetization, Sponsorships & Analytics
            3 -> {
                MonetizationAdminTab(
                    config = monetizationConfig,
                    earnings = earnings,
                    catalogCount = catalog.size,
                    channelsCount = channels.size,
                    usersCount = users.size,
                    onSaveConfig = onSaveMonetizationConfig,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    editingCatalog?.let { (draft, isNew) ->
        CatalogEditorDialog(
            initial = draft,
            isNew = isNew,
            onSave = { updated ->
                onSaveCatalogItem(updated, isNew)
                editingCatalog = null
            },
            onDismiss = { editingCatalog = null },
        )
    }

    editingChannel?.let { (draft, isNew) ->
        LiveChannelEditorDialog(
            initial = draft,
            isNew = isNew,
            onSave = { updated ->
                onSaveLiveChannel(updated, isNew)
                editingChannel = null
            },
            onDismiss = { editingChannel = null },
        )
    }
}

@Composable
private fun MonetizationAdminTab(
    config: MonetizationConfig,
    earnings: List<CreatorEarning>,
    catalogCount: Int,
    channelsCount: Int,
    usersCount: Int,
    onSaveConfig: (MonetizationConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    var bannerEnabled by remember(config) { mutableStateOf(config.bannerAdsEnabled) }
    var interstitialEnabled by remember(config) { mutableStateOf(config.interstitialAdsEnabled) }
    var rewardedEnabled by remember(config) { mutableStateOf(config.rewardedAdsEnabled) }
    var bannerId by remember(config) { mutableStateOf(config.bannerAdUnitId) }
    var interstitialId by remember(config) { mutableStateOf(config.interstitialAdUnitId) }
    var rewardedId by remember(config) { mutableStateOf(config.rewardedAdUnitId) }
    var revShare by remember(config) { mutableStateOf(config.creatorRevenueSharePct.toString()) }
    var sponsorEnabled by remember(config) { mutableStateOf(config.sponsorshipEnabled) }
    var sponsorPartner by remember(config) { mutableStateOf(config.sponsorshipPartner) }
    var sponsorTagline by remember(config) { mutableStateOf(config.sponsorshipTagline) }

    val totalRevenue = earnings.sumOf { it.adRevenueUsd + it.subscriptionShareUsd }
    val totalImpressions = earnings.sumOf { it.impressions }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        item {
            Text("Platform Analytics", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnalyticsPill("Titles", "$catalogCount", ElectricCyan, Modifier.weight(1f))
                AnalyticsPill("Live TV", "$channelsCount", CrimsonPrimary, Modifier.weight(1f))
                AnalyticsPill("Users", "$usersCount", AmberGold, Modifier.weight(1f))
                AnalyticsPill("Revenue", "$%.0f".format(totalRevenue), EmeraldLive, Modifier.weight(1f))
            }
        }
        item {
            Text(
                text = "Recorded Ad Impressions: $totalImpressions",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }

        item {
            Text("AdMob, Sponsorship & Revenue Controls", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Banner Ads", color = TextPrimary)
                    Switch(checked = bannerEnabled, onCheckedChange = { bannerEnabled = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Interstitial Ads", color = TextPrimary)
                    Switch(checked = interstitialEnabled, onCheckedChange = { interstitialEnabled = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Rewarded Ads", color = TextPrimary)
                    Switch(checked = rewardedEnabled, onCheckedChange = { rewardedEnabled = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Brand Sponsorship Showcase", color = AmberGold)
                    Switch(checked = sponsorEnabled, onCheckedChange = { sponsorEnabled = it })
                }
                OutlinedTextField(
                    value = sponsorPartner,
                    onValueChange = { sponsorPartner = it },
                    label = { Text("Sponsorship Partner Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = sponsorTagline,
                    onValueChange = { sponsorTagline = it },
                    label = { Text("Sponsorship Tagline") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = bannerId,
                    onValueChange = { bannerId = it },
                    label = { Text("Banner Ad Unit ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = interstitialId,
                    onValueChange = { interstitialId = it },
                    label = { Text("Interstitial Ad Unit ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = rewardedId,
                    onValueChange = { rewardedId = it },
                    label = { Text("Rewarded Ad Unit ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = revShare,
                    onValueChange = { revShare = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Creator Revenue Share (%)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        onSaveConfig(
                            config.copy(
                                bannerAdsEnabled = bannerEnabled,
                                interstitialAdsEnabled = interstitialEnabled,
                                rewardedAdsEnabled = rewardedEnabled,
                                bannerAdUnitId = bannerId.trim(),
                                interstitialAdUnitId = interstitialId.trim(),
                                rewardedAdUnitId = rewardedId.trim(),
                                creatorRevenueSharePct = revShare.toLongOrNull()?.coerceIn(0L, 95L) ?: 70L,
                                sponsorshipEnabled = sponsorEnabled,
                                sponsorshipPartner = sponsorPartner.trim(),
                                sponsorshipTagline = sponsorTagline.trim(),
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save Monetization Settings", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AnalyticsPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianElevated)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = accent)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun CatalogEditorDialog(
    initial: CatalogItem,
    isNew: Boolean,
    onSave: (CatalogItem) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initial.title) }
    var synopsis by remember { mutableStateOf(initial.synopsis) }
    var mediaType by remember { mutableStateOf(initial.mediaType) }
    var language by remember { mutableStateOf(initial.language) }
    var category by remember { mutableStateOf(initial.category) }
    var releaseDate by remember { mutableStateOf(initial.releaseDate) }
    var maxResolution by remember { mutableStateOf(initial.maxResolution.ifBlank { "4K UHD" }) }
    var posterKey by remember { mutableStateOf(initial.posterKey) }
    var trailerUrl by remember { mutableStateOf(initial.trailerUrl) }
    var streamUrl by remember { mutableStateOf(initial.streamUrl) }
    var owners by remember { mutableStateOf(initial.owners) }
    var productionCompany by remember { mutableStateOf(initial.productionCompany) }
    var director by remember { mutableStateOf(initial.director) }
    var actorsRaw by remember { mutableStateOf(initial.actors.joinToString(", ")) }
    var distributor by remember { mutableStateOf(initial.distributor) }
    var copyrightInfo by remember { mutableStateOf(initial.copyrightInfo) }
    var licensingDetails by remember { mutableStateOf(initial.licensingDetails) }
    var regionAvailability by remember { mutableStateOf(initial.regionAvailability) }
    var downloadable by remember { mutableStateOf(initial.downloadable) }
    var published by remember { mutableStateOf(initial.published) }

    val pickPosterLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            posterKey = uri.toString()
        }
    }

    val presetArtworks = listOf(
        "img_hero_nebula" to "Nebula",
        "img_poster_cyber" to "Cyber",
        "img_poster_dynasty" to "Dynasty",
        "img_live_studio" to "Studio",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Text(
                text = if (isNew) "Upload Title & Owner Assets" else "Edit Title & Owner Assets",
                color = TextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .height(440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PkArtworkImage(
                        artworkKey = posterKey,
                        contentDescription = "Poster Preview",
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    OutlinedButton(
                        onClick = {
                            pickPosterLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Poster Asset")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presetArtworks) { (key, label) ->
                        Surface(
                            color = if (posterKey == key) ElectricCyan.copy(alpha = 0.25f) else ObsidianSurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { posterKey = key },
                        ) {
                            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
                OutlinedTextField(value = posterKey, onValueChange = { posterKey = it }, label = { Text("Poster URL or Asset Key") }, singleLine = true)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                OutlinedTextField(value = synopsis, onValueChange = { synopsis = it }, label = { Text("Synopsis") }, maxLines = 3)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true)
                OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, singleLine = true)
                OutlinedTextField(value = releaseDate, onValueChange = { releaseDate = it }, label = { Text("Release Date (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(value = maxResolution, onValueChange = { maxResolution = it }, label = { Text("Max Resolution (e.g. 4K UHD / 1080p)") }, singleLine = true)
                OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("HLS / MP4 Stream URL") }, singleLine = true)
                OutlinedTextField(value = trailerUrl, onValueChange = { trailerUrl = it }, label = { Text("Trailer URL") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MediaType.entries.forEach { t ->
                        Surface(
                            color = if (mediaType == t.name) CrimsonPrimary else ObsidianSurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { mediaType = t.name },
                        ) {
                            Text(t.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
                Text("Owner, Cast & Licensing Metadata", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                OutlinedTextField(value = owners, onValueChange = { owners = it }, label = { Text("Content Owner / Rights Holder") }, singleLine = true)
                OutlinedTextField(value = productionCompany, onValueChange = { productionCompany = it }, label = { Text("Production Company") }, singleLine = true)
                OutlinedTextField(value = director, onValueChange = { director = it }, label = { Text("Director") }, singleLine = true)
                OutlinedTextField(value = actorsRaw, onValueChange = { actorsRaw = it }, label = { Text("Cast / Actors (comma-separated)") }, singleLine = true)
                OutlinedTextField(value = distributor, onValueChange = { distributor = it }, label = { Text("Distributor") }, singleLine = true)
                OutlinedTextField(value = copyrightInfo, onValueChange = { copyrightInfo = it }, label = { Text("Copyright Notice") }, singleLine = true)
                OutlinedTextField(value = licensingDetails, onValueChange = { licensingDetails = it }, label = { Text("Licensing Details") }, maxLines = 2)
                OutlinedTextField(value = regionAvailability, onValueChange = { regionAvailability = it }, label = { Text("Region Availability") }, singleLine = true)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Allow Offline Downloads", color = TextPrimary)
                    Switch(checked = downloadable, onCheckedChange = { downloadable = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Published", color = TextPrimary)
                    Switch(checked = published, onCheckedChange = { published = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && streamUrl.isNotBlank()) {
                        val parsedActors = actorsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        onSave(
                            initial.copy(
                                title = title.trim(),
                                synopsis = synopsis.trim(),
                                mediaType = mediaType,
                                category = category.trim().ifBlank { "Trending" },
                                language = language.trim().ifBlank { "English" },
                                releaseDate = releaseDate.trim().ifBlank { "${initial.releaseYear}-01-15" },
                                maxResolution = maxResolution.trim().ifBlank { "1080p Full HD" },
                                posterKey = posterKey.trim().ifBlank { "img_poster_cyber" },
                                backdropKey = posterKey.trim().ifBlank { initial.backdropKey },
                                trailerUrl = trailerUrl.trim(),
                                streamUrl = streamUrl.trim(),
                                owners = owners.trim().ifBlank { "PK Original Studios LLC" },
                                productionCompany = productionCompany.trim().ifBlank { initial.creatorName },
                                director = director.trim().ifBlank { "PK Direction Unit" },
                                actors = parsedActors.ifEmpty { listOf("PK Ensemble Cast") },
                                distributor = distributor.trim().ifBlank { "PK Global Media Distribution" },
                                copyrightInfo = copyrightInfo.trim(),
                                licensingDetails = licensingDetails.trim(),
                                regionAvailability = regionAvailability.trim().ifBlank { "Global" },
                                downloadable = downloadable,
                                published = published,
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
            ) { Text("Save & Publish") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun LiveChannelEditorDialog(
    initial: LiveChannel,
    isNew: Boolean,
    onSave: (LiveChannel) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var number by remember { mutableStateOf(initial.channelNumber.toString()) }
    var category by remember { mutableStateOf(initial.category) }
    var language by remember { mutableStateOf(initial.language) }
    var country by remember { mutableStateOf(initial.country) }
    var program by remember { mutableStateOf(initial.currentProgram) }
    var nextProgram by remember { mutableStateOf(initial.nextProgram) }
    var programDesc by remember { mutableStateOf(initial.programDescription) }
    var streamUrl by remember { mutableStateOf(initial.streamUrl) }
    var active by remember { mutableStateOf(initial.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(if (isNew) "Add Live Channel" else "Edit Live Channel", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .height(380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Channel Name") }, singleLine = true)
                OutlinedTextField(
                    value = number,
                    onValueChange = { number = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Channel #") },
                    singleLine = true,
                )
                OutlinedTextField(value = language, onValueChange = { language = it }, label = { Text("Language") }, singleLine = true)
                OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true)
                OutlinedTextField(value = program, onValueChange = { program = it }, label = { Text("Current Program") }, singleLine = true)
                OutlinedTextField(value = nextProgram, onValueChange = { nextProgram = it }, label = { Text("Next Program") }, singleLine = true)
                OutlinedTextField(value = programDesc, onValueChange = { programDesc = it }, label = { Text("Program Info") }, maxLines = 2)
                OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("Live Stream URL") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(LiveCategory.entries) { c ->
                        Surface(
                            color = if (category == c.name) CrimsonPrimary else ObsidianSurface,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { category = c.name },
                        ) {
                            Text(c.label, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Channel Active", color = TextPrimary)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank() && streamUrl.isNotBlank()) {
                        onSave(
                            initial.copy(
                                name = name.trim(),
                                channelNumber = number.toLongOrNull()?.coerceIn(1L, 9999L) ?: 101L,
                                category = category,
                                language = language.trim().ifBlank { "English" },
                                country = country.trim().ifBlank { "Global" },
                                currentProgram = program.trim(),
                                nextProgram = nextProgram.trim(),
                                programDescription = programDesc.trim(),
                                streamUrl = streamUrl.trim(),
                                active = active,
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
