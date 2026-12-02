package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.media.DownloadStatus
import com.example.media.OfflineDownloadItem
import com.example.model.CatalogItem
import com.example.model.MediaType
import com.example.ui.components.MediaPosterCard
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.DiscoverFilter
import com.example.viewmodel.DiscoverSort

@Composable
fun DiscoverScreen(
    items: List<CatalogItem>,
    filter: DiscoverFilter,
    downloads: List<OfflineDownloadItem>,
    onFilterChange: ((DiscoverFilter) -> DiscoverFilter) -> Unit,
    onOpenDetail: (CatalogItem) -> Unit,
) {
    val downloadedIds = downloads.filter { it.status == DownloadStatus.COMPLETED }.map { it.mediaId }.toSet()
    val genres = listOf("All", "Sci-Fi", "Action", "Crime", "Drama", "Fantasy", "Documentary")
    val languages = listOf("All", "English", "Hindi", "Tamil", "Spanish")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Discover Catalog",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            OutlinedTextField(
                value = filter.query,
                onValueChange = { q -> onFilterChange { it.copy(query = q) } },
                placeholder = { Text("Search movies, series, genres...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (filter.query.isNotEmpty()) {
                        IconButton(onClick = { onFilterChange { it.copy(query = "") } }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianElevated,
                    unfocusedContainerColor = ObsidianElevated,
                    focusedBorderColor = CrimsonPrimary,
                    unfocusedBorderColor = ObsidianCardBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_search_input"),
            )
        }

        // Media Type Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val typeOptions = listOf(
                "ALL" to "All",
                MediaType.MOVIE.name to "Movies",
                MediaType.SERIES.name to "TV Shows",
                MediaType.WEB_SERIES.name to "Web Series",
            )
            items(typeOptions) { (key, label) ->
                val selected = filter.mediaType == key
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange { it.copy(mediaType = key) } },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CrimsonPrimary,
                        selectedLabelColor = TextPrimary,
                    ),
                )
            }
        }

        // Genre Filter Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(genres) { genre ->
                FilterChip(
                    selected = filter.genre == genre,
                    onClick = { onFilterChange { it.copy(genre = genre) } },
                    label = { Text(genre) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.25f),
                        selectedLabelColor = ElectricCyan,
                    ),
                )
            }
        }

        // Language + Sort Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(languages) { lang ->
                    FilterChip(
                        selected = filter.language == lang,
                        onClick = { onFilterChange { it.copy(language = lang) } },
                        label = { Text(lang, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(DiscoverSort.entries) { sort ->
                FilterChip(
                    selected = filter.sort == sort,
                    onClick = { onFilterChange { it.copy(sort = sort) } },
                    label = { Text("Sort: ${sort.label}", style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        if (items.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("No matching titles found", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text("Try clearing filters or searching another genre.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 132.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(items, key = { it.id }) { item ->
                    MediaPosterCard(
                        item = item,
                        isDownloaded = item.id in downloadedIds,
                        onClick = { onOpenDetail(item) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
