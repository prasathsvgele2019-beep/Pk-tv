package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ads.AdMobManager
import com.example.auth.AuthManager
import com.example.auth.AuthScreen
import com.example.data.PkTvRepository
import com.example.data.PlaybackPreferences
import com.example.model.UiState
import com.example.ui.player.PkPlayerScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.MediaDetailScreen
import com.example.ui.screens.StudioProfileScreen
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PkTvTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.PkTvViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object DiscoverRoute
@Serializable data object LiveTvRoute
@Serializable data object DownloadsRoute
@Serializable data object StudioRoute
@Serializable data object AdminDashboardRoute
@Serializable data class DetailRoute(val mediaId: String)
@Serializable data class PlayerRoute(
    val mediaId: String,
    val title: String,
    val streamUrl: String,
    val posterKey: String,
    val mediaType: String,
    val isLive: Boolean,
    val initialPositionMs: Long,
    val episodeId: String = "",
    val episodeTitle: String = "",
)

private data class TopLevelTab(
    val label: String,
    val route: Any,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdMobManager.initialize(this)
        setContent {
            PkTvTheme {
                PkTvAppRoot()
            }
        }
    }
}

@Composable
fun PkTvAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedPkTvShell(
                currentUserId = uid,
                userName = user.displayName ?: "PK Viewer",
                userEmail = user.email ?: "",
            )
        }
    }
}

@Composable
private fun AuthenticatedPkTvShell(
    currentUserId: String,
    userName: String,
    userEmail: String,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: PkTvViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PkTvViewModel(
                    repository = PkTvRepository(db),
                    preferences = PlaybackPreferences(app),
                    currentUserId = currentUserId,
                    currentUserName = userName,
                    currentUserEmail = userEmail,
                )
            }
        },
    )

    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val liveChannelsState by viewModel.liveChannelsState.collectAsStateWithLifecycle()
    val recommendedItems by viewModel.recommendedItems.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val downloads by viewModel.offlineDownloads.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val monetizationConfig by viewModel.monetizationConfig.collectAsStateWithLifecycle()
    val playerSettings by viewModel.playerSettings.collectAsStateWithLifecycle()
    val discoverFilter by viewModel.discoverFilter.collectAsStateWithLifecycle()
    val discoverItems by viewModel.filteredDiscoverItems.collectAsStateWithLifecycle()
    val liveFilter by viewModel.liveFilter.collectAsStateWithLifecycle()
    val adminCatalog by viewModel.adminCatalog.collectAsStateWithLifecycle()
    val adminChannels by viewModel.adminLiveChannels.collectAsStateWithLifecycle()
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val creatorEarnings by viewModel.creatorEarnings.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val topTabs = remember {
        listOf(
            TopLevelTab("Home", HomeRoute, Icons.Filled.Home, Icons.Outlined.Home),
            TopLevelTab("Discover", DiscoverRoute, Icons.Filled.Explore, Icons.Outlined.Explore),
            TopLevelTab("Live TV", LiveTvRoute, Icons.Filled.LiveTv, Icons.Outlined.LiveTv),
            TopLevelTab("Downloads", DownloadsRoute, Icons.Filled.Download, Icons.Outlined.Download),
            TopLevelTab("Studio", StudioRoute, Icons.Filled.Person, Icons.Outlined.Person),
        )
    }

    val isFullScreenPlayer = currentDest?.hasRoute(PlayerRoute::class) == true
    val isTopLevel = currentDest?.let { dest ->
        dest.hasRoute(HomeRoute::class) ||
            dest.hasRoute(DiscoverRoute::class) ||
            dest.hasRoute(LiveTvRoute::class) ||
            dest.hasRoute(DownloadsRoute::class) ||
            dest.hasRoute(StudioRoute::class)
    } ?: true

    fun launchPlayer(
        mediaId: String,
        title: String,
        streamUrl: String,
        posterKey: String,
        mediaType: String,
        isLive: Boolean,
        resumeMs: Long = 0L,
        episodeId: String = "",
        episodeTitle: String = "",
    ) {
        viewModel.maybeShowInterstitialBeforePlay(activity) {
            navController.navigate(
                PlayerRoute(
                    mediaId = mediaId,
                    title = title,
                    streamUrl = streamUrl,
                    posterKey = posterKey,
                    mediaType = mediaType,
                    isLive = isLive,
                    initialPositionMs = resumeMs,
                    episodeId = episodeId,
                    episodeTitle = episodeTitle,
                )
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid),
    ) {
        val useRail = maxWidth >= 600.dp && !isFullScreenPlayer

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && isTopLevel) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = TextPrimary,
                ) {
                    topTabs.forEach { tab ->
                        val selected = currentDest?.hasRoute(tab.route::class) == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }

            Scaffold(
                containerColor = ObsidianVoid,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = if (isFullScreenPlayer) WindowInsets(0, 0, 0, 0) else WindowInsets.navigationBars,
                bottomBar = {
                    if (!useRail && isTopLevel && !isFullScreenPlayer) {
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            tonalElevation = 8.dp,
                        ) {
                            topTabs.forEach { tab ->
                                val selected = currentDest?.hasRoute(tab.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CrimsonPrimary,
                                        selectedTextColor = CrimsonPrimary,
                                        indicatorColor = CrimsonPrimary.copy(alpha = 0.16f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isFullScreenPlayer) androidx.compose.foundation.layout.PaddingValues(0.dp) else innerPadding),
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                catalogState = catalogState,
                                liveChannelsState = liveChannelsState,
                                recommendedItems = recommendedItems,
                                notifications = notifications,
                                unreadNotificationCount = unreadNotificationsCount,
                                favorites = favorites,
                                watchHistory = watchHistory,
                                downloads = downloads,
                                userProfile = userProfile,
                                monetizationConfig = monetizationConfig,
                                onOpenSearch = { navController.navigate(DiscoverRoute) },
                                onMarkNotificationsSeen = viewModel::markNotificationsSeen,
                                onOpenNotificationMedia = { mediaId -> navController.navigate(DetailRoute(mediaId)) },
                                onStatusMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                onOpenDetail = { item -> navController.navigate(DetailRoute(item.id)) },
                                onPlayCatalogItem = { item ->
                                    val savedPos = watchHistory.firstOrNull { it.mediaId == item.id }?.positionMs ?: 0L
                                    launchPlayer(
                                        mediaId = item.id,
                                        title = item.title,
                                        streamUrl = item.streamUrl,
                                        posterKey = item.posterKey,
                                        mediaType = item.mediaType,
                                        isLive = false,
                                        resumeMs = savedPos,
                                    )
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onResumeHistory = { history ->
                                    val match = (catalogState as? UiState.Success)?.data?.firstOrNull { it.id == history.mediaId }
                                    if (match != null) {
                                        launchPlayer(
                                            mediaId = match.id,
                                            title = match.title,
                                            streamUrl = match.streamUrl,
                                            posterKey = match.posterKey,
                                            mediaType = match.mediaType,
                                            isLive = false,
                                            resumeMs = history.positionMs,
                                            episodeId = history.episodeId,
                                            episodeTitle = history.episodeTitle,
                                        )
                                    } else {
                                        navController.navigate(DetailRoute(history.mediaId))
                                    }
                                },
                                onOpenLiveChannel = { ch ->
                                    launchPlayer(
                                        mediaId = ch.id,
                                        title = "${ch.name} — ${ch.currentProgram}",
                                        streamUrl = ch.streamUrl,
                                        posterKey = ch.logoKey,
                                        mediaType = "LIVE",
                                        isLive = true,
                                    )
                                },
                                onOpenLiveTab = { navController.navigate(LiveTvRoute) },
                            )
                        }

                        composable<DiscoverRoute> {
                            DiscoverScreen(
                                items = discoverItems,
                                filter = discoverFilter,
                                downloads = downloads,
                                onFilterChange = viewModel::updateDiscoverFilter,
                                onOpenDetail = { item -> navController.navigate(DetailRoute(item.id)) },
                            )
                        }

                        composable<LiveTvRoute> {
                            LiveTvScreen(
                                channelsState = liveChannelsState,
                                liveFilter = liveFilter,
                                onFilterChange = viewModel::updateLiveFilter,
                                onWatchChannel = { ch ->
                                    launchPlayer(
                                        mediaId = ch.id,
                                        title = "${ch.name} — ${ch.currentProgram}",
                                        streamUrl = ch.streamUrl,
                                        posterKey = ch.logoKey,
                                        mediaType = "LIVE",
                                        isLive = true,
                                    )
                                },
                                onStatusMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            )
                        }

                        composable<DownloadsRoute> {
                            DownloadsScreen(
                                downloads = downloads,
                                wifiOnly = playerSettings.wifiOnlyDownloads,
                                onToggleWifiOnly = viewModel::setWifiOnlyDownloads,
                                onPlayOffline = { dl ->
                                    launchPlayer(
                                        mediaId = dl.mediaId,
                                        title = dl.title,
                                        streamUrl = dl.streamUrl,
                                        posterKey = dl.posterKey,
                                        mediaType = "MOVIE",
                                        isLive = false,
                                    )
                                },
                                onPause = { id -> viewModel.pauseDownload(context, id) },
                                onResume = { id -> viewModel.resumeDownload(context, id) },
                                onCancelOrDelete = { id -> viewModel.removeDownload(context, id) },
                            )
                        }

                        composable<StudioRoute> {
                            StudioProfileScreen(
                                userProfile = userProfile,
                                userEmail = userEmail,
                                userName = userName,
                                isAdmin = isAdmin,
                                notificationsEnabled = playerSettings.notificationsEnabled,
                                monetizationConfig = monetizationConfig,
                                creatorEarnings = creatorEarnings,
                                favoritesCount = favorites.size,
                                historyCount = watchHistory.size,
                                onToggleNotifications = viewModel::setNotificationsEnabled,
                                onSelectSubscription = viewModel::updateSubscription,
                                onWatchRewardedAd = { viewModel.watchRewardedAd(activity) },
                                onOpenAdminDashboard = { navController.navigate(AdminDashboardRoute) },
                                onSignOut = {
                                    AuthManager.signOut(credentialManager, scope)
                                },
                            )
                        }

                        composable<DetailRoute> { entry ->
                            val route = entry.toRoute<DetailRoute>()
                            val catalog = (catalogState as? UiState.Success)?.data ?: emptyList()
                            val item = catalog.firstOrNull { it.id == route.mediaId }
                            val episodes by remember(route.mediaId) {
                                viewModel.observeEpisodesFor(route.mediaId)
                            }.collectAsStateWithLifecycle(initialValue = emptyList())

                            if (item != null) {
                                val similar = remember(catalog, item.id) {
                                    catalog.filter { cand ->
                                        cand.id != item.id && cand.genres.any { it in item.genres }
                                    }.ifEmpty { catalog.filter { it.id != item.id } }.take(6)
                                }
                                MediaDetailScreen(
                                    item = item,
                                    episodes = episodes,
                                    similarItems = similar,
                                    isFavorite = favorites.any { it.mediaId == item.id },
                                    downloadItem = downloads.firstOrNull { it.mediaId == item.id },
                                    onBack = { navController.popBackStack() },
                                    onPlayMain = { media ->
                                        val savedPos = watchHistory.firstOrNull { it.mediaId == media.id }?.positionMs ?: 0L
                                        launchPlayer(
                                            mediaId = media.id,
                                            title = media.title,
                                            streamUrl = media.streamUrl,
                                            posterKey = media.posterKey,
                                            mediaType = media.mediaType,
                                            isLive = false,
                                            resumeMs = savedPos,
                                        )
                                    },
                                    onPlayTrailer = { media ->
                                        launchPlayer(
                                            mediaId = "${media.id}_trailer",
                                            title = "${media.title} (Trailer)",
                                            streamUrl = media.trailerUrl,
                                            posterKey = media.backdropKey,
                                            mediaType = media.mediaType,
                                            isLive = false,
                                        )
                                    },
                                    onPlayEpisode = { ep ->
                                        launchPlayer(
                                            mediaId = item.id,
                                            title = "${item.title} • S${ep.seasonNumber}E${ep.episodeNumber}: ${ep.title}",
                                            streamUrl = ep.streamUrl,
                                            posterKey = ep.thumbnailKey,
                                            mediaType = item.mediaType,
                                            isLive = false,
                                            episodeId = ep.id,
                                            episodeTitle = "S${ep.seasonNumber}E${ep.episodeNumber}: ${ep.title}",
                                        )
                                    },
                                    onOpenSimilar = { sim -> navController.navigate(DetailRoute(sim.id)) },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onDownloadWithQuality = { quality ->
                                        viewModel.startOfflineDownload(context, item, quality)
                                    },
                                    onStatusMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                )
                            } else {
                                Box(Modifier.fillMaxSize().padding(24.dp)) {
                                    Text("Title not found.", color = Color.White)
                                }
                            }
                        }

                        composable<AdminDashboardRoute> {
                            val activeCatalog = adminCatalog.ifEmpty {
                                (catalogState as? UiState.Success)?.data ?: emptyList()
                            }
                            val activeChannels = adminChannels.ifEmpty {
                                (liveChannelsState as? UiState.Success)?.data ?: emptyList()
                            }
                            AdminDashboardScreen(
                                isAdmin = isAdmin,
                                catalog = activeCatalog,
                                channels = activeChannels,
                                users = adminUsers,
                                earnings = creatorEarnings,
                                monetizationConfig = monetizationConfig,
                                onBack = { navController.popBackStack() },
                                onSeedCloudCatalog = viewModel::seedCatalogToCloud,
                                onSaveCatalogItem = viewModel::saveCatalogItem,
                                onDeleteCatalogItem = viewModel::deleteCatalogItem,
                                onSaveLiveChannel = viewModel::saveLiveChannel,
                                onDeleteLiveChannel = viewModel::deleteLiveChannel,
                                onUpdateUser = viewModel::updateAdminUser,
                                onSaveMonetizationConfig = viewModel::saveMonetizationConfig,
                            )
                        }

                        composable<PlayerRoute> { entry ->
                            val route = entry.toRoute<PlayerRoute>()
                            PkPlayerScreen(
                                mediaId = route.mediaId,
                                title = route.title,
                                streamUrl = route.streamUrl,
                                isLive = route.isLive,
                                initialPositionMs = route.initialPositionMs,
                                initialQuality = playerSettings.preferredQuality,
                                initialSpeed = playerSettings.preferredSpeed,
                                onQualitySelected = viewModel::setPreferredQuality,
                                onSpeedSelected = viewModel::setPreferredSpeed,
                                onSaveProgress = { posMs, durMs ->
                                    if (!route.mediaId.endsWith("_trailer")) {
                                        viewModel.saveWatchProgress(
                                            mediaId = route.mediaId,
                                            title = route.title,
                                            posterKey = route.posterKey,
                                            mediaType = route.mediaType,
                                            positionMs = posMs,
                                            durationMs = durMs,
                                            episodeId = route.episodeId,
                                            episodeTitle = route.episodeTitle,
                                        )
                                    }
                                },
                                onStatusMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                onBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}
