package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.DownloadStatus
import com.example.media.OfflineDownloadItem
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
fun DownloadsScreen(
    downloads: List<OfflineDownloadItem>,
    wifiOnly: Boolean,
    onToggleWifiOnly: (Boolean) -> Unit,
    onPlayOffline: (OfflineDownloadItem) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancelOrDelete: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Offline Downloads",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, ObsidianCardBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.Wifi, null, tint = ElectricCyan)
                    Column {
                        Text("Download on Wi-Fi Only", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text("Save mobile data for offline caching", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                }
                Switch(
                    checked = wifiOnly,
                    onCheckedChange = onToggleWifiOnly,
                    modifier = Modifier.testTag("wifi_only_switch"),
                )
            }
        }

        if (downloads.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(56.dp),
                    )
                    Text("No Offline Videos Yet", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        text = "Open any downloadable movie or series and tap Save to choose 144p–4K UHD quality.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(downloads, key = { it.mediaId }) { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, ObsidianCardBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PkArtworkImage(
                                artworkKey = item.posterKey,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        color = ObsidianElevated,
                                        shape = RoundedCornerShape(6.dp),
                                    ) {
                                        Text(
                                            text = item.qualityLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                    val statusColor = when (item.status) {
                                        DownloadStatus.COMPLETED -> EmeraldLive
                                        DownloadStatus.PAUSED -> AmberGold
                                        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                                        else -> ElectricCyan
                                    }
                                    Text(
                                        text = "${item.status.name} • ${item.percent.toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = statusColor,
                                    )
                                }
                                Text(
                                    text = formatBytes(item.bytesDownloaded) +
                                        if (item.contentLength > 0) " / ${formatBytes(item.contentLength)}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }

                            Row {
                                when (item.status) {
                                    DownloadStatus.COMPLETED -> {
                                        IconButton(onClick = { onPlayOffline(item) }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play offline", tint = EmeraldLive)
                                        }
                                    }
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                                        IconButton(onClick = { onPause(item.mediaId) }) {
                                            Icon(Icons.Filled.Pause, contentDescription = "Pause download", tint = AmberGold)
                                        }
                                    }
                                    DownloadStatus.PAUSED, DownloadStatus.FAILED -> {
                                        IconButton(onClick = { onResume(item.mediaId) }) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = "Resume download", tint = ElectricCyan)
                                        }
                                    }
                                }
                                IconButton(onClick = { onCancelOrDelete(item.mediaId) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove download", tint = CrimsonPrimary)
                                }
                            }
                        }

                        if (item.status != DownloadStatus.COMPLETED) {
                            LinearProgressIndicator(
                                progress = { (item.percent / 100f).coerceIn(0f, 1f) },
                                color = if (item.status == DownloadStatus.PAUSED) AmberGold else ElectricCyan,
                                trackColor = ObsidianElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024.0 * 1024.0)
    return "%.1f MB".format(mb)
}
