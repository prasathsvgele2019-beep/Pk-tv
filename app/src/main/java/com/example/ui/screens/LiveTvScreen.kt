package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LiveCategory
import com.example.model.LiveChannel
import com.example.model.UiState
import com.example.ui.components.PkArtworkImage
import com.example.ui.components.TvCastBottomSheet
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.LiveFilter
import com.example.viewmodel.LiveSort

@Composable
fun LiveTvScreen(
    channelsState: UiState<List<LiveChannel>>,
    liveFilter: LiveFilter,
    onFilterChange: ((LiveFilter) -> LiveFilter) -> Unit,
    onWatchChannel: (LiveChannel) -> Unit,
    onStatusMessage: (String) -> Unit,
) {
    var castTargetChannel by remember { mutableStateOf<LiveChannel?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        // Live Arena Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(164.dp),
        ) {
            PkArtworkImage(
                artworkKey = "img_live_studio",
                contentDescription = "Live TV Broadcast",
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0x66080A10), ObsidianVoid))
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(CrimsonPrimary)
                    )
                    Text("LIVE BROADCASTS • HD & 4K", style = MaterialTheme.typography.labelMedium, color = CrimsonPrimary)
                }
                Text("Live TV Channels", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }
        }

        // Genre/Category Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                FilterChip(
                    selected = liveFilter.category == "ALL",
                    onClick = { onFilterChange { it.copy(category = "ALL") } },
                    label = { Text("All Genres") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonPrimary,
                        selectedLabelColor = Color.White,
                    ),
                )
            }
            items(LiveCategory.entries) { cat ->
                FilterChip(
                    selected = liveFilter.category == cat.name,
                    onClick = { onFilterChange { it.copy(category = cat.name) } },
                    label = { Text(cat.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonPrimary,
                        selectedLabelColor = Color.White,
                    ),
                )
            }
        }

        val allChannels = (channelsState as? UiState.Success)?.data ?: emptyList()
        val languages = remember(allChannels) {
            listOf("All") + allChannels.map { it.language.ifBlank { "English" } }.distinct()
        }
        val countries = remember(allChannels) {
            listOf("All") + allChannels.map { it.country.ifBlank { "Global" } }.distinct()
        }

        // Language & Country Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(languages) { lang ->
                FilterChip(
                    selected = liveFilter.language == lang,
                    onClick = { onFilterChange { it.copy(language = lang) } },
                    label = { Text("Lang: $lang", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.25f),
                        selectedLabelColor = ElectricCyan,
                    ),
                )
            }
            items(countries.filter { it != "All" }) { country ->
                FilterChip(
                    selected = liveFilter.country == country,
                    onClick = {
                        onFilterChange {
                            it.copy(country = if (it.country == country) "All" else country)
                        }
                    },
                    leadingIcon = { Icon(Icons.Filled.Public, null, modifier = Modifier.size(14.dp)) },
                    label = { Text(country, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberGold.copy(alpha = 0.22f),
                        selectedLabelColor = AmberGold,
                    ),
                )
            }
        }

        // Popularity / Viewers / Channel Number Sort Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LiveSort.entries) { sort ->
                FilterChip(
                    selected = liveFilter.sort == sort,
                    onClick = { onFilterChange { it.copy(sort = sort) } },
                    label = { Text("Sort: ${sort.label}", style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        when (channelsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CrimsonPrimary)
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(channelsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val filtered = channelsState.data.filter { ch ->
                    val matchCat = liveFilter.category == "ALL" || ch.category == liveFilter.category
                    val matchLang = liveFilter.language == "All" || ch.language.equals(liveFilter.language, ignoreCase = true)
                    val matchCountry = liveFilter.country == "All" || ch.country.equals(liveFilter.country, ignoreCase = true)
                    matchCat && matchLang && matchCountry
                }.let { list ->
                    when (liveFilter.sort) {
                        LiveSort.POPULARITY -> list.sortedByDescending { it.popularityScore }
                        LiveSort.VIEWERS -> list.sortedByDescending { it.viewerCount }
                        LiveSort.CHANNEL_NUMBER -> list.sortedBy { it.channelNumber }
                    }
                }

                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No channels match those language/country filters.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(filtered, key = { it.id }) { channel ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(ObsidianSurface)
                                    .border(1.dp, ObsidianCardBorder, RoundedCornerShape(16.dp))
                                    .clickable { onWatchChannel(channel) }
                                    .padding(14.dp)
                                    .testTag("live_channel_${channel.id}"),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    ) {
                                        PkArtworkImage(channel.logoKey, channel.name, Modifier.fillMaxSize())
                                        Surface(
                                            color = CrimsonPrimary,
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp),
                                        ) {
                                            Text(
                                                text = "LIVE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "CH ${channel.channelNumber}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ElectricCyan,
                                            )
                                            Text(
                                                text = "• ${LiveCategory.fromRaw(channel.category).label} • ${channel.language} • ${channel.country}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            text = channel.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "Now: ${channel.currentProgram}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(Icons.Filled.People, null, tint = EmeraldLive, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = "${channel.viewerCount} watching • Next: ${channel.nextProgram}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(CrimsonPrimary),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Watch ${channel.name}", tint = Color.White)
                                        }
                                        IconButton(
                                            onClick = { castTargetChannel = channel },
                                            modifier = Modifier.size(34.dp),
                                        ) {
                                            Icon(Icons.Filled.Cast, contentDescription = "Cast ${channel.name}", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                if (channel.programDescription.isNotBlank()) {
                                    Text(
                                        text = channel.programDescription,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    castTargetChannel?.let { ch ->
        TvCastBottomSheet(
            title = "${ch.name} (CH ${ch.channelNumber})",
            streamUrl = ch.streamUrl,
            onDismiss = { castTargetChannel = null },
            onStatusMessage = onStatusMessage,
        )
    }
}
