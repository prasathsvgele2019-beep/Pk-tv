package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.media.MediaRouter
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.ObsidianCardBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

data class DiscoveredTvRoute(
    val name: String,
    val description: String,
    val isSelected: Boolean,
)

fun querySystemMediaRoutes(context: Context): List<DiscoveredTvRoute> = runCatching {
    val router = context.getSystemService(Context.MEDIA_ROUTER_SERVICE) as? MediaRouter ?: return emptyList()
    val count = router.routeCount
    val selected = router.getSelectedRoute(MediaRouter.ROUTE_TYPE_LIVE_VIDEO)
    buildList {
        for (i in 0 until count) {
            val route = router.getRouteAt(i)
            val routeName = route.name?.toString().orEmpty()
            if (routeName.isNotBlank()) {
                add(
                    DiscoveredTvRoute(
                        name = routeName,
                        description = route.description?.toString()?.ifBlank { "System Media Route" } ?: "System Media Route",
                        isSelected = route == selected,
                    )
                )
            }
        }
    }
}.getOrDefault(emptyList())

fun openSystemCastSettings(context: Context): Boolean {
    val castIntent = Intent(Settings.ACTION_CAST_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(castIntent)
        true
    }.getOrElse {
        runCatching {
            val fallback = Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
            true
        }.getOrDefault(false)
    }
}

fun shareStreamToExternalTvApp(context: Context, title: String, streamUrl: String) {
    if (streamUrl.isBlank()) return
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Watch $title on PK TV")
        putExtra(Intent.EXTRA_TEXT, "$title — $streamUrl")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(
            Intent.createChooser(sendIntent, "Send Stream to Smart TV / Cast App")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TvCastBottomSheet(
    title: String?,
    streamUrl: String?,
    onDismiss: () -> Unit,
    onStatusMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val routes = remember { querySystemMediaRoutes(context) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        contentColor = TextPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.CastConnected, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
                Column {
                    Text("Cast & TV Connectivity", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        text = title?.let { "Ready to cast: $it" } ?: "Chromecast, Android TV, Miracast & Smart TV",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                }
            }

            // Supported Protocols Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CastProtocolChip("Chromecast", Modifier.weight(1f))
                CastProtocolChip("Android TV", Modifier.weight(1f))
                CastProtocolChip("Smart TV / Cast", Modifier.weight(1f))
            }

            Text("Detected System Audio/Display Routes", style = MaterialTheme.typography.titleMedium, color = AmberGold)
            if (routes.isEmpty()) {
                Text(
                    text = "No external wireless displays currently paired. Open Android System Cast to connect to Chromecast or Smart TV on the same Wi-Fi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            } else {
                routes.take(4).forEach { route ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, ObsidianCardBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                openSystemCastSettings(context)
                                onDismiss()
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Filled.Tv, contentDescription = null, tint = if (route.isSelected) EmeraldLive else ElectricCyan)
                            Column {
                                Text(route.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(route.description, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                        }
                        if (route.isSelected) {
                            Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = EmeraldLive)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val launched = openSystemCastSettings(context)
                    if (!launched) {
                        onStatusMessage("System Cast settings are unavailable on this device.")
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("open_system_cast_button"),
            ) {
                Icon(Icons.Filled.Cast, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Open System Cast / Wireless Display", fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
            }

            if (!streamUrl.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        shareStreamToExternalTvApp(context, title ?: "PK TV Stream", streamUrl)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Send Stream to Smart TV / DLNA App", color = ElectricCyan)
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun CastProtocolChip(label: String, modifier: Modifier = Modifier) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.border(1.dp, ObsidianCardBorder, RoundedCornerShape(10.dp)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.Tv, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
    }
}
