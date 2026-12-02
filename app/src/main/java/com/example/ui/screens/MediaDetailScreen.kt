package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.OfflineDownloadItem
import com.example.model.CatalogItem
import com.example.model.Episode
import com.example.model.MediaType
import com.example.model.VideoQuality
import com.example.ui.components.DownloadQualityDialog
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.PkArtworkImage
import com.example.ui.components.TvCastBottomSheet
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MediaDetailScreen(
    item: CatalogItem,
    episodes: List<Episode>,
    similarItems: List<CatalogItem>,
    isFavorite: Boolean,
    downloadItem: OfflineDownloadItem?,
    onBack: () -> Unit,
    onPlayMain: (CatalogItem) -> Unit,
    onPlayTrailer: (CatalogItem) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onOpenSimilar: (CatalogItem) -> Unit,
    onToggleFavorite: (CatalogItem) -> Unit,
    onDownloadWithQuality: (VideoQuality) -> Unit,
    onStatusMessage: (String) -> Unit,
) {
    var showQualityDialog by remember { mutableStateOf(false) }
    var showCastSheet by remember { mutableStateOf(false) }

    val availableSeasons = remember(episodes) {
        episodes.map { it.seasonNumber }.distinct().sorted()
    }
    var selectedSeason by remember(availableSeasons) {
        mutableLongStateOf(availableSeasons.firstOrNull() ?: 1L)
    }
    val seasonEpisodes = remember(episodes, selectedSeason) {
        if (availableSeasons.isEmpty()) emptyList() else episodes.filter { it.seasonNumber == selectedSeason }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        showQualityDialog = true
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp),
            ) {
                PkArtworkImage(
                    artworkKey = item.backdropKey,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x99080A10), Color.Transparent, ObsidianVoid)
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianGlass)
                            .testTag("detail_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = { showCastSheet = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianGlass)
                            .testTag("detail_cast_button"),
                    ) {
                        Icon(Icons.Filled.Cast, contentDescription = "Cast to TV", tint = ElectricCyan)
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(color = CrimsonPrimary, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = MediaType.fromRaw(item.mediaType).label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Surface(color = ObsidianGlass, shape = RoundedCornerShape(6.dp)) {
                            Text(
                                text = item.maxResolution.ifBlank { "1080p Full HD" },
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, null, tint = AmberGold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("%.1f".format(item.rating), style = MaterialTheme.typography.labelMedium, color = AmberGold)
                        }
                    }
                    Text(item.title, style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text(
                        text = "Released ${item.releaseDate.ifBlank { item.releaseYear.toString() }} • ${item.durationMinutes} min • ${item.language}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                    )
                }
            }
        }

        // Actions
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { onPlayMain(item) },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("detail_play_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Stream Now", style = MaterialTheme.typography.titleMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (item.trailerUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onPlayTrailer(item) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                            Icon(Icons.Filled.Movie, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Trailer")
                        }
                    }

                    OutlinedButton(
                        onClick = { onToggleFavorite(item) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(
                            if (isFavorite) Icons.Filled.Check else Icons.Filled.Add,
                            null,
                            tint = if (isFavorite) ElectricCyan else TextPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFavorite) "In List" else "My List")
                    }

                    if (item.downloadable) {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    showQualityDialog = true
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_download_button"),
                        ) {
                            Icon(Icons.Filled.Download, null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (downloadItem != null) "${downloadItem.percent.toInt()}%" else "Save",
                                maxLines = 1,
                            )
                        }
                    }
                }

                Text(
                    text = item.synopsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                )
                Text(
                    text = "Genres: ${item.genres.joinToString(", ")}  •  Studio: ${item.creatorName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                )
            }
        }

        // Content Information: Owners, Production, Director, Cast, Distributor, Copyright & Licensing
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianCardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Copyright, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                    Text("Cast, Production & Licensing Info", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }

                CreditRow("Director", item.director.ifBlank { "PK Direction Unit" })
                CreditRow("Production Company", item.productionCompany.ifBlank { item.creatorName })
                CreditRow("Content Owner", item.owners.ifBlank { "PK Original Studios LLC" })
                CreditRow("Distributor", item.distributor.ifBlank { "PK Global Media Distribution" })
                CreditRow("Availability", item.regionAvailability.ifBlank { "Global" })
                CreditRow("Copyright", item.copyrightInfo.ifBlank { "© ${item.releaseYear} PK TV" })
                CreditRow("Licensing", item.licensingDetails.ifBlank { "Authorized OTT Streaming" })

                if (item.actors.isNotEmpty()) {
                    Text("Starring Cast", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        item.actors.forEach { actor ->
                            Surface(
                                color = ObsidianElevated,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.border(1.dp, ObsidianCardBorder, RoundedCornerShape(8.dp)),
                            ) {
                                Text(
                                    text = actor,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Seasons & Episodes Section
        if (episodes.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Seasons & Episodes (${episodes.size} total)",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    if (availableSeasons.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(availableSeasons) { season ->
                                FilterChip(
                                    selected = selectedSeason == season,
                                    onClick = { selectedSeason = season },
                                    label = { Text("Season $season", fontWeight = FontWeight.SemiBold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CrimsonPrimary,
                                        selectedLabelColor = Color.White,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
            items(seasonEpisodes, key = { it.id }) { ep ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
                        .clickable { onPlayEpisode(ep) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(104.dp)
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    ) {
                        PkArtworkImage(ep.thumbnailKey, ep.title, Modifier.fillMaxSize())
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(ObsidianGlass),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "S${ep.seasonNumber} E${ep.episodeNumber} • ${ep.title}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = ep.synopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${ep.durationMinutes} min",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold,
                        )
                    }
                }
            }
        }

        // Personalized Similar Titles
        if (similarItems.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "More Like This",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(similarItems, key = { it.id }) { sim ->
                            MediaPosterCard(
                                item = sim,
                                isDownloaded = false,
                                onClick = { onOpenSimilar(sim) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQualityDialog) {
        DownloadQualityDialog(
            title = item.title,
            onSelectQuality = { q ->
                showQualityDialog = false
                onDownloadWithQuality(q)
            },
            onDismiss = { showQualityDialog = false },
        )
    }

    if (showCastSheet) {
        TvCastBottomSheet(
            title = item.title,
            streamUrl = item.streamUrl,
            onDismiss = { showCastSheet = false },
            onStatusMessage = onStatusMessage,
        )
    }
}

@Composable
private fun CreditRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            modifier = Modifier.width(128.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
    }
}
