package com.example.viewmodel

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdMobManager
import com.example.data.PkTvRepository
import com.example.data.PlaybackPreferences
import com.example.data.PlayerUserSettings
import com.example.data.SampleCatalogSeed
import com.example.media.DownloadEngine
import com.example.media.DownloadStatus
import com.example.media.OfflineDownloadItem
import com.example.model.AppNotificationItem
import com.example.model.CatalogItem
import com.example.model.CreatorEarning
import com.example.model.Episode
import com.example.model.FavoriteItem
import com.example.model.LiveChannel
import com.example.model.MonetizationConfig
import com.example.model.SubscriptionTier
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.model.VideoQuality
import com.example.model.WatchHistoryItem
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DiscoverSort(val label: String) {
    POPULARITY("Most Popular"),
    RATING("Top Rated"),
    NEWEST("Newest"),
}

data class DiscoverFilter(
    val query: String = "",
    val mediaType: String = "ALL",
    val genre: String = "All",
    val language: String = "All",
    val sort: DiscoverSort = DiscoverSort.POPULARITY,
)

enum class LiveSort(val label: String) {
    POPULARITY("Most Popular"),
    VIEWERS("Live Viewers"),
    CHANNEL_NUMBER("Channel #"),
}

data class LiveFilter(
    val category: String = "ALL",
    val language: String = "All",
    val country: String = "All",
    val sort: LiveSort = LiveSort.POPULARITY,
)

class PkTvViewModel(
    private val repository: PkTvRepository,
    private val preferences: PlaybackPreferences,
    private val currentUserId: String,
    private val currentUserName: String,
    private val currentUserEmail: String,
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _discoverFilter = MutableStateFlow(DiscoverFilter())
    val discoverFilter: StateFlow<DiscoverFilter> = _discoverFilter.asStateFlow()

    private val _liveFilter = MutableStateFlow(LiveFilter())
    val liveFilter: StateFlow<LiveFilter> = _liveFilter.asStateFlow()

    private val _notificationsSeen = MutableStateFlow(false)

    private var viewsSinceInterstitial = 0

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, currentUserName, currentUserEmail)
        }
    }

    val playerSettings: StateFlow<PlayerUserSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlayerUserSettings())

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { err ->
            unwrapFirestoreError(err, "profile")
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val isAdmin: StateFlow<Boolean> = userProfile
        .map { profile ->
            currentUserEmail.equals(SampleCatalogSeed.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) ||
                UserRole.fromRaw(profile?.role ?: "") == UserRole.ADMIN
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            currentUserEmail.equals(SampleCatalogSeed.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true),
        )

    val catalogState: StateFlow<UiState<List<CatalogItem>>> = repository.observePublishedCatalog()
        .map<List<CatalogItem>, UiState<List<CatalogItem>>> { items ->
            val resolved = if (items.isEmpty()) SampleCatalogSeed.initialCatalog(currentUserId) else items
            UiState.Success(resolved)
        }
        .catch { err ->
            val msg = unwrapFirestoreError(err, "catalog")
            emit(UiState.Error(msg))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val adminCatalog: StateFlow<List<CatalogItem>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) {
                repository.observeAllCatalogForAdmin().catch {
                    unwrapFirestoreError(it, "adminCatalog")
                    emit(emptyList())
                }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val liveChannelsState: StateFlow<UiState<List<LiveChannel>>> = repository.observeActiveLiveChannels()
        .map<List<LiveChannel>, UiState<List<LiveChannel>>> { channels ->
            val resolved = if (channels.isEmpty()) SampleCatalogSeed.initialLiveChannels() else channels
            UiState.Success(resolved)
        }
        .catch { err ->
            val msg = unwrapFirestoreError(err, "liveChannels")
            emit(UiState.Error(msg))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val adminLiveChannels: StateFlow<List<LiveChannel>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) {
                repository.observeAllLiveChannelsForAdmin().catch {
                    unwrapFirestoreError(it, "adminChannels")
                    emit(emptyList())
                }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val favorites: StateFlow<List<FavoriteItem>> = repository.observeFavorites(currentUserId)
        .catch { err ->
            unwrapFirestoreError(err, "favorites")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val watchHistory: StateFlow<List<WatchHistoryItem>> = repository.observeWatchHistory(currentUserId)
        .catch { err ->
            unwrapFirestoreError(err, "watchHistory")
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val monetizationConfig: StateFlow<MonetizationConfig> = repository.observeMonetizationConfig()
        .catch { err ->
            unwrapFirestoreError(err, "monetization")
            emit(MonetizationConfig())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MonetizationConfig())

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val adminUsers: StateFlow<List<UserProfile>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) {
                repository.observeAllUsersForAdmin().catch {
                    unwrapFirestoreError(it, "adminUsers")
                    emit(emptyList())
                }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @kotlin.OptIn(ExperimentalCoroutinesApi::class)
    val creatorEarnings: StateFlow<List<CreatorEarning>> = combine(userProfile, isAdmin) { profile, admin ->
        Pair(profile, admin)
    }.flatMapLatest { (profile, admin) ->
        val isCreatorOrAdmin = admin || UserRole.fromRaw(profile?.role ?: "") == UserRole.CREATOR
        if (isCreatorOrAdmin) {
            repository.observeCreatorEarnings(currentUserId, admin).catch {
                unwrapFirestoreError(it, "earnings")
                emit(emptyList())
            }
        } else {
            flowOf(emptyList())
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val offlineDownloads: StateFlow<List<OfflineDownloadItem>> = DownloadEngine.downloads

    val filteredDiscoverItems: StateFlow<List<CatalogItem>> = combine(
        catalogState,
        _discoverFilter,
    ) { state, filter ->
        val items = (state as? UiState.Success)?.data ?: emptyList()
        items.filter { item ->
            val matchesQuery = filter.query.isBlank() ||
                item.title.contains(filter.query, ignoreCase = true) ||
                item.synopsis.contains(filter.query, ignoreCase = true) ||
                item.director.contains(filter.query, ignoreCase = true) ||
                item.actors.any { it.contains(filter.query, ignoreCase = true) } ||
                item.genres.any { it.contains(filter.query, ignoreCase = true) }
            val matchesType = filter.mediaType == "ALL" || item.mediaType == filter.mediaType
            val matchesGenre = filter.genre == "All" || item.genres.any { it.equals(filter.genre, ignoreCase = true) }
            val matchesLang = filter.language == "All" || item.language.equals(filter.language, ignoreCase = true)
            matchesQuery && matchesType && matchesGenre && matchesLang
        }.let { list ->
            when (filter.sort) {
                DiscoverSort.POPULARITY -> list.sortedByDescending { it.popularityScore }
                DiscoverSort.RATING -> list.sortedByDescending { it.rating }
                DiscoverSort.NEWEST -> list.sortedByDescending { it.releaseYear }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val recommendedItems: StateFlow<List<CatalogItem>> = combine(
        catalogState,
        favorites,
        watchHistory,
    ) { state, favs, history ->
        val items = (state as? UiState.Success)?.data ?: emptyList()
        if (items.isEmpty()) return@combine emptyList()
        val watchedIds = history.map { it.mediaId }.toSet()
        val favIds = favs.map { it.mediaId }.toSet()
        val preferredGenres = items
            .filter { it.id in watchedIds || it.id in favIds }
            .flatMap { it.genres }
            .groupingBy { it }
            .eachCount()
        val preferredLanguages = items
            .filter { it.id in watchedIds || it.id in favIds }
            .map { it.language }
            .toSet()

        items.sortedByDescending { item ->
            val genreAffinity = item.genres.sumOf { preferredGenres[it] ?: 0 } * 150.0
            val langBonus = if (item.language in preferredLanguages) 80.0 else 0.0
            val noveltyBonus = if (item.id !in watchedIds) 40.0 else 0.0
            (item.rating * 35.0) + (item.popularityScore * 0.15) + genreAffinity + langBonus + noveltyBonus
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotificationItem>> = combine(
        catalogState,
        liveChannelsState,
        offlineDownloads,
        playerSettings,
    ) { catState, liveState, downloads, settings ->
        if (!settings.notificationsEnabled) return@combine emptyList()
        val list = mutableListOf<AppNotificationItem>()
        val catalog = (catState as? UiState.Success)?.data ?: emptyList()
        val channels = (liveState as? UiState.Success)?.data ?: emptyList()

        catalog.sortedByDescending { it.releaseYear }.take(2).forEach { title ->
            list.add(
                AppNotificationItem(
                    id = "rel_${title.id}",
                    title = "New Release: ${title.title}",
                    message = "${title.maxResolution} • ${title.language} • Streaming now on PK TV",
                    badge = "PREMIERE",
                    targetMediaId = title.id,
                )
            )
        }
        channels.maxByOrNull { it.viewerCount }?.let { topCh ->
            list.add(
                AppNotificationItem(
                    id = "live_${topCh.id}",
                    title = "Trending Live: ${topCh.name}",
                    message = "${topCh.currentProgram} (${topCh.viewerCount} viewers)",
                    badge = "LIVE NOW",
                )
            )
        }
        downloads.filter { it.status == DownloadStatus.COMPLETED }.take(2).forEach { dl ->
            list.add(
                AppNotificationItem(
                    id = "dl_${dl.mediaId}",
                    title = "Offline Ready: ${dl.title}",
                    message = "Saved in ${dl.qualityLabel} for offline playback.",
                    badge = "OFFLINE",
                    targetMediaId = dl.mediaId,
                )
            )
        }
        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = combine(notifications, _notificationsSeen) { items, seen ->
        if (seen) 0 else items.size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    fun observeEpisodesFor(mediaId: String): Flow<List<Episode>> =
        repository.observeEpisodes(mediaId)
            .map { eps -> eps.ifEmpty { SampleCatalogSeed.episodesFor(mediaId) } }
            .catch { err ->
                unwrapFirestoreError(err, "episodes")
                emit(SampleCatalogSeed.episodesFor(mediaId))
            }

    fun updateDiscoverFilter(transform: (DiscoverFilter) -> DiscoverFilter) {
        _discoverFilter.value = transform(_discoverFilter.value)
    }

    fun updateLiveFilter(transform: (LiveFilter) -> LiveFilter) {
        _liveFilter.value = transform(_liveFilter.value)
    }

    fun markNotificationsSeen() {
        _notificationsSeen.value = true
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun toggleFavorite(item: CatalogItem) {
        val currentlyFav = favorites.value.any { it.mediaId == item.id }
        viewModelScope.launch {
            repository.toggleFavorite(currentUserId, item, currentlyFav)
                .onSuccess {
                    _statusBanner.value = if (currentlyFav) "Removed from My List" else "Added to My List"
                }
                .onFailure {
                    _statusBanner.value = "Unable to update My List: ${it.localizedMessage}"
                }
        }
    }

    fun saveWatchProgress(
        mediaId: String,
        title: String,
        posterKey: String,
        mediaType: String,
        positionMs: Long,
        durationMs: Long,
        episodeId: String = "",
        episodeTitle: String = "",
    ) {
        viewModelScope.launch {
            repository.recordWatchProgress(
                userId = currentUserId,
                mediaId = mediaId,
                title = title,
                posterKey = posterKey,
                mediaType = mediaType,
                positionMs = positionMs,
                durationMs = durationMs,
                episodeId = episodeId,
                episodeTitle = episodeTitle,
            )
        }
    }

    fun startOfflineDownload(
        context: Context,
        item: CatalogItem,
        quality: VideoQuality,
    ) {
        if (!item.downloadable) {
            _statusBanner.value = "Offline downloads are restricted by content licensing for this title."
            return
        }
        val wifiOnly = playerSettings.value.wifiOnlyDownloads
        DownloadEngine.enqueueDownload(
            context = context,
            mediaId = item.id,
            title = item.title,
            posterKey = item.posterKey,
            streamUrl = item.streamUrl,
            quality = quality,
            wifiOnly = wifiOnly,
        )
        viewModelScope.launch {
            repository.saveDownloadRecord(
                userId = currentUserId,
                mediaId = item.id,
                title = item.title,
                quality = quality,
                streamUrl = item.streamUrl,
                posterKey = item.posterKey,
            )
        }
        _statusBanner.value = "Downloading ${item.title} (${quality.label})"
    }

    fun pauseDownload(context: Context, mediaId: String) =
        DownloadEngine.pauseDownload(context, mediaId)

    fun resumeDownload(context: Context, mediaId: String) =
        DownloadEngine.resumeDownload(context, mediaId)

    fun removeDownload(context: Context, mediaId: String) {
        DownloadEngine.cancelDownload(context, mediaId)
        viewModelScope.launch {
            repository.deleteDownloadRecord(currentUserId, mediaId)
        }
    }

    fun setPreferredQuality(quality: VideoQuality) {
        viewModelScope.launch { preferences.setPreferredQuality(quality) }
    }

    fun setPreferredSpeed(speed: Float) {
        viewModelScope.launch { preferences.setPreferredSpeed(speed) }
    }

    fun setWifiOnlyDownloads(wifiOnly: Boolean) {
        viewModelScope.launch { preferences.setWifiOnlyDownloads(wifiOnly) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setNotificationsEnabled(enabled) }
    }

    fun maybeShowInterstitialBeforePlay(activity: Activity?, onReadyToPlay: () -> Unit) {
        val config = monetizationConfig.value
        val tier = SubscriptionTier.fromRaw(userProfile.value?.subscriptionTier ?: "")
        val isFreeTier = tier == SubscriptionTier.FREE
        viewsSinceInterstitial++
        if (
            activity != null &&
            isFreeTier &&
            config.interstitialAdsEnabled &&
            viewsSinceInterstitial >= config.interstitialFrequencyViews
        ) {
            viewsSinceInterstitial = 0
            AdMobManager.loadAndShowInterstitial(activity, config.interstitialAdUnitId, onReadyToPlay)
        } else {
            onReadyToPlay()
        }
    }

    fun watchRewardedAd(activity: Activity?) {
        if (activity == null) return
        val config = monetizationConfig.value
        if (!config.rewardedAdsEnabled) {
            _statusBanner.value = "Rewarded ads are currently disabled by administrator."
            return
        }
        AdMobManager.loadAndShowRewarded(
            activity = activity,
            adUnitId = config.rewardedAdUnitId,
            onRewardEarned = { points ->
                viewModelScope.launch {
                    repository.addRewardPoints(currentUserId, points.toLong())
                        .onSuccess {
                            _statusBanner.value = "Earned +$points PK Reward Points!"
                        }
                }
            },
            onStatusMessage = { msg -> _statusBanner.value = msg },
        )
    }

    fun updateSubscription(tier: SubscriptionTier) {
        viewModelScope.launch {
            repository.updateSubscriptionPlan(currentUserId, tier)
                .onSuccess { _statusBanner.value = "Switched plan to ${tier.label}" }
                .onFailure { _statusBanner.value = "Plan update failed: ${it.localizedMessage}" }
        }
    }

    // --- Admin Actions ---

    fun seedCatalogToCloud() {
        viewModelScope.launch {
            repository.seedInitialDataForAdmin()
                .onSuccess { _statusBanner.value = "Catalog, Live Channels & Config synced to Firestore." }
                .onFailure { _statusBanner.value = "Seed failed: ${it.localizedMessage}" }
        }
    }

    fun saveCatalogItem(item: CatalogItem, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveCatalogItem(item, isNew)
                .onSuccess { _statusBanner.value = if (isNew) "Title published to catalog" else "Title updated" }
                .onFailure { _statusBanner.value = "Save failed: ${it.localizedMessage}" }
        }
    }

    fun deleteCatalogItem(mediaId: String) {
        viewModelScope.launch {
            repository.deleteCatalogItem(mediaId)
                .onSuccess { _statusBanner.value = "Title deleted" }
                .onFailure { _statusBanner.value = "Delete failed: ${it.localizedMessage}" }
        }
    }

    fun saveLiveChannel(channel: LiveChannel, isNew: Boolean) {
        viewModelScope.launch {
            repository.saveLiveChannel(channel, isNew)
                .onSuccess { _statusBanner.value = if (isNew) "Live channel added" else "Live channel updated" }
                .onFailure { _statusBanner.value = "Channel save failed: ${it.localizedMessage}" }
        }
    }

    fun deleteLiveChannel(channelId: String) {
        viewModelScope.launch {
            repository.deleteLiveChannel(channelId)
                .onSuccess { _statusBanner.value = "Channel removed" }
                .onFailure { _statusBanner.value = "Delete failed: ${it.localizedMessage}" }
        }
    }

    fun saveMonetizationConfig(config: MonetizationConfig) {
        viewModelScope.launch {
            repository.saveMonetizationConfig(config)
                .onSuccess { _statusBanner.value = "AdMob, sponsorship & monetization settings saved" }
                .onFailure { _statusBanner.value = "Config update failed: ${it.localizedMessage}" }
        }
    }

    fun updateAdminUser(targetUserId: String, role: UserRole, tier: SubscriptionTier, suspended: Boolean) {
        viewModelScope.launch {
            repository.adminUpdateUser(targetUserId, role, tier, suspended)
                .onSuccess { _statusBanner.value = "Updated user permissions" }
                .onFailure { _statusBanner.value = "User update failed: ${it.localizedMessage}" }
        }
    }

    private fun unwrapFirestoreError(error: Throwable, tag: String): String {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w("PkTvVM", "Stream error ($tag)", root)
        return root.message ?: "Unable to sync $tag"
    }
}
