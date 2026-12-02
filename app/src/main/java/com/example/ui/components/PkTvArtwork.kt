package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CatalogItem
import com.example.model.MediaType
import com.example.model.VideoQuality
import com.example.model.WatchHistoryItem
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun resolveLocalDrawable(key: String): Int = when (key) {
    "img_hero_nebula" -> R.drawable.img_hero_nebula_1796169324255
    "img_poster_cyber" -> R.drawable.img_poster_cyber_1796169324137
    "img_poster_dynasty" -> R.drawable.img_poster_dynasty_1796169325447
    "img_live_studio" -> R.drawable.img_live_studio_1796169325267
    else -> R.drawable.img_poster_cyber_1796169324137
}

@Composable
fun PkArtworkImage(
    artworkKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val fallbackRes = resolveLocalDrawable(artworkKey)
    val isUriOrUrl = artworkKey.startsWith("http://") ||
        artworkKey.startsWith("https://") ||
        artworkKey.startsWith("content://") ||
        artworkKey.startsWith("file://")
    if (isUriOrUrl) {
        AsyncImage(
            model = artworkKey,
            contentDescription = contentDescription,
            placeholder = painterResource(fallbackRes),
            error = painterResource(fallbackRes),
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            }
        }
        trailingAction?.invoke()
    }
}

@Composable
fun MediaPosterCard(
    item: CatalogItem,
    isDownloaded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(138.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp)),
        ) {
            PkArtworkImage(
                artworkKey = item.posterKey,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xCC080A10)),
                            startY = 180f,
                        )
                    )
            )
            // Rating badge top-left
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianGlass)
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(Icons.Filled.Star, null, tint = AmberGold, modifier = Modifier.size(12.dp))
                Text(
                    text = "%.1f".format(item.rating),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                )
            }

            // VIP or Downloaded badge top-right
            if (item.premiumOnly) {
                Surface(
                    color = AmberGold,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(Icons.Filled.Lock, null, tint = Color.Black, modifier = Modifier.size(10.dp))
                        Text("VIP", style = MaterialTheme.typography.labelSmall, color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            } else if (isDownloaded) {
                Icon(
                    imageVector = Icons.Filled.DownloadDone,
                    contentDescription = "Downloaded",
                    tint = ElectricCyan,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(18.dp),
                )
            }

            // Type & resolution label bottom-left
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = MediaType.fromRaw(item.mediaType).label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                )
                if (item.maxResolution.contains("4K", ignoreCase = true)) {
                    Surface(
                        color = Color(0xCC080A10),
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        Text(
                            text = "4K",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.labelLarge,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${item.releaseYear} • ${item.language}",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ContinueWatchingCard(
    item: WatchHistoryItem,
    onClick: () -> Unit,
) {
    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0.05f, 1f)
    } else 0.35f
    val remainingMin = if (item.durationMs > item.positionMs) {
        ((item.durationMs - item.positionMs) / 60_000L).coerceAtLeast(1L)
    } else 0L

    Column(
        modifier = Modifier
            .width(204.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ObsidianSurface)
            .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp),
        ) {
            PkArtworkImage(
                artworkKey = item.posterKey,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(ObsidianGlass),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Resume", tint = Color.White)
            }
            if (remainingMin > 0L) {
                Surface(
                    color = ObsidianGlass,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "${remainingMin}m left",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            color = CrimsonPrimary,
            trackColor = Color(0xFF282F45),
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
        )
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val syncLabel = buildString {
                append("${(progress * 100).toInt()}%")
                if (item.deviceName.isNotBlank()) {
                    append(" • Synced (${item.deviceName})")
                }
            }
            Text(
                text = syncLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun DownloadQualityDialog(
    title: String,
    onSelectQuality: (VideoQuality) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text("Download Quality", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select authorized offline resolution for \"$title\"",
                    style = MaterialTheme.typography.bodyMedium,
                )
                VideoQuality.downloadQualities.forEach { quality ->
                    val sizeHint = when (quality) {
                        VideoQuality.Q_2160P -> "4K UHD • ~3.2 GB"
                        VideoQuality.Q_1080P -> "Full HD • ~1.4 GB"
                        VideoQuality.Q_720P -> "HD • ~720 MB"
                        VideoQuality.Q_480P -> "Standard • ~380 MB"
                        VideoQuality.Q_360P -> "Data Saver • ~210 MB"
                        VideoQuality.Q_240P -> "Low • ~115 MB"
                        VideoQuality.Q_144P -> "Ultra Light • ~60 MB"
                        else -> "Adaptive"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianSurface)
                            .clickable { onSelectQuality(quality) }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(quality.label, style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        Text(sizeHint, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}
