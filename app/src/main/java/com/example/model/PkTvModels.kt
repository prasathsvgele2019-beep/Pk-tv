package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MediaType(val label: String) {
    MOVIE("Movie"),
    SERIES("TV Show"),
    WEB_SERIES("Web Series");

    companion object {
        fun fromRaw(raw: String): MediaType =
            entries.firstOrNull { it.name == raw } ?: MOVIE
    }
}

enum class LiveCategory(val label: String) {
    ENTERTAINMENT("Entertainment"),
    SPORTS("Sports"),
    MOVIES("Movies"),
    NEWS("News"),
    MUSIC("Music"),
    KIDS("Kids");

    companion object {
        fun fromRaw(raw: String): LiveCategory =
            entries.firstOrNull { it.name == raw } ?: ENTERTAINMENT
    }
}

enum class UserRole {
    VIEWER,
    CREATOR,
    ADMIN;

    companion object {
        fun fromRaw(raw: String): UserRole =
            entries.firstOrNull { it.name == raw } ?: VIEWER
    }
}

enum class SubscriptionTier(val label: String) {
    FREE("Free (Ad-Supported)"),
    PLUS("PK Plus"),
    VIP("PK VIP 4K");

    companion object {
        fun fromRaw(raw: String): SubscriptionTier =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class VideoQuality(val label: String, val maxHeight: Int) {
    AUTO("Auto", Int.MAX_VALUE),
    Q_2160P("4K (2160p)", 2160),
    Q_1080P("1080p", 1080),
    Q_720P("720p", 720),
    Q_480P("480p", 480),
    Q_360P("360p", 360),
    Q_240P("240p", 240),
    Q_144P("144p", 144);

    companion object {
        val selectableResolutions = listOf(AUTO, Q_2160P, Q_1080P, Q_720P, Q_480P, Q_360P, Q_240P, Q_144P)
        val downloadQualities = listOf(Q_2160P, Q_1080P, Q_720P, Q_480P, Q_360P, Q_240P, Q_144P)
    }
}

@Keep
@IgnoreExtraProperties
data class CatalogItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val mediaType: String = MediaType.MOVIE.name,
    val synopsis: String = "",
    val genres: List<String> = listOf("Drama"),
    val category: String = "Trending",
    val language: String = "English",
    val releaseYear: Long = 2026L,
    val releaseDate: String = "2026-01-15",
    val rating: Double = 8.0,
    val popularityScore: Long = 100L,
    val durationMinutes: Long = 90L,
    val maxResolution: String = "4K UHD",
    val posterKey: String = "img_poster_cyber",
    val backdropKey: String = "img_hero_nebula",
    val trailerUrl: String = "",
    val streamUrl: String = "",
    val downloadable: Boolean = true,
    val premiumOnly: Boolean = false,
    val published: Boolean = true,
    val creatorId: String = "",
    val creatorName: String = "PK Originals",
    val owners: String = "PK Original Studios LLC",
    val productionCompany: String = "PK Studios",
    val director: String = "PK Direction Unit",
    val actors: List<String> = listOf("Aria Sterling", "Marcus Chen"),
    val distributor: String = "PK Global Media Distribution",
    val copyrightInfo: String = "© 2026 PK Original Studios. All Rights Reserved.",
    val licensingDetails: String = "Authorized SVOD / AVOD Streaming • Region-Cleared Offline Caching",
    val regionAvailability: String = "Global (4K UHD / HDR)",
    val viewCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "title" to title.take(160),
        "mediaType" to MediaType.fromRaw(mediaType).name,
        "synopsis" to synopsis.take(2000),
        "genres" to (genres.take(6).ifEmpty { listOf("Drama") }),
        "category" to category.ifBlank { "Trending" }.take(60),
        "language" to language.ifBlank { "English" }.take(40),
        "releaseYear" to releaseYear.coerceIn(1920L, 2035L),
        "releaseDate" to releaseDate.ifBlank { "$releaseYear-01-15" }.take(32),
        "rating" to rating.coerceIn(0.0, 10.0),
        "popularityScore" to popularityScore.coerceAtLeast(0L),
        "durationMinutes" to durationMinutes.coerceIn(1L, 1000L),
        "maxResolution" to maxResolution.ifBlank { "1080p Full HD" }.take(24),
        "posterKey" to posterKey.take(500),
        "backdropKey" to backdropKey.take(500),
        "trailerUrl" to trailerUrl.take(1000),
        "streamUrl" to streamUrl.take(1000),
        "downloadable" to downloadable,
        "premiumOnly" to premiumOnly,
        "published" to published,
        "creatorId" to creatorId.take(128),
        "creatorName" to creatorName.ifBlank { "PK Originals" }.take(80),
        "owners" to owners.ifBlank { "PK Original Studios LLC" }.take(120),
        "productionCompany" to productionCompany.ifBlank { creatorName }.take(120),
        "director" to director.ifBlank { "PK Direction Unit" }.take(120),
        "actors" to (actors.take(12).ifEmpty { listOf("PK Ensemble Cast") }),
        "distributor" to distributor.ifBlank { "PK Global Media Distribution" }.take(120),
        "copyrightInfo" to copyrightInfo.ifBlank { "© $releaseYear PK TV Network" }.take(240),
        "licensingDetails" to licensingDetails.ifBlank { "Authorized OTT Streaming License" }.take(300),
        "regionAvailability" to regionAvailability.ifBlank { "Global" }.take(120),
        "viewCount" to viewCount.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toAdminUpdateMap(): Map<String, Any> = mapOf(
        "title" to title.take(160),
        "mediaType" to MediaType.fromRaw(mediaType).name,
        "synopsis" to synopsis.take(2000),
        "genres" to (genres.take(6).ifEmpty { listOf("Drama") }),
        "category" to category.ifBlank { "Trending" }.take(60),
        "language" to language.ifBlank { "English" }.take(40),
        "releaseYear" to releaseYear.coerceIn(1920L, 2035L),
        "releaseDate" to releaseDate.ifBlank { "$releaseYear-01-15" }.take(32),
        "rating" to rating.coerceIn(0.0, 10.0),
        "popularityScore" to popularityScore.coerceAtLeast(0L),
        "durationMinutes" to durationMinutes.coerceIn(1L, 1000L),
        "maxResolution" to maxResolution.ifBlank { "1080p Full HD" }.take(24),
        "posterKey" to posterKey.take(500),
        "backdropKey" to backdropKey.take(500),
        "trailerUrl" to trailerUrl.take(1000),
        "streamUrl" to streamUrl.take(1000),
        "downloadable" to downloadable,
        "premiumOnly" to premiumOnly,
        "published" to published,
        "owners" to owners.ifBlank { "PK Original Studios LLC" }.take(120),
        "productionCompany" to productionCompany.ifBlank { creatorName }.take(120),
        "director" to director.ifBlank { "PK Direction Unit" }.take(120),
        "actors" to (actors.take(12).ifEmpty { listOf("PK Ensemble Cast") }),
        "distributor" to distributor.ifBlank { "PK Global Media Distribution" }.take(120),
        "copyrightInfo" to copyrightInfo.ifBlank { "© $releaseYear PK TV Network" }.take(240),
        "licensingDetails" to licensingDetails.ifBlank { "Authorized OTT Streaming License" }.take(300),
        "regionAvailability" to regionAvailability.ifBlank { "Global" }.take(120),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class Episode(
    @DocumentId val id: String = "",
    val seasonNumber: Long = 1L,
    val episodeNumber: Long = 1L,
    val title: String = "",
    val synopsis: String = "",
    val durationMinutes: Long = 45L,
    val streamUrl: String = "",
    val thumbnailKey: String = "img_hero_nebula",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "seasonNumber" to seasonNumber.coerceIn(1L, 50L),
        "episodeNumber" to episodeNumber.coerceIn(1L, 500L),
        "title" to title.take(160),
        "synopsis" to synopsis.take(1000),
        "durationMinutes" to durationMinutes.coerceIn(1L, 600L),
        "streamUrl" to streamUrl.take(1000),
        "thumbnailKey" to thumbnailKey.take(500),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class LiveChannel(
    @DocumentId val id: String = "",
    val name: String = "",
    val category: String = LiveCategory.ENTERTAINMENT.name,
    val language: String = "English",
    val country: String = "Global",
    val channelNumber: Long = 101L,
    val logoKey: String = "img_live_studio",
    val streamUrl: String = "",
    val currentProgram: String = "",
    val nextProgram: String = "",
    val programDescription: String = "",
    val popularityScore: Long = 100L,
    val active: Boolean = true,
    val viewerCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "name" to name.take(80),
        "category" to LiveCategory.fromRaw(category).name,
        "language" to language.ifBlank { "English" }.take(40),
        "country" to country.ifBlank { "Global" }.take(60),
        "channelNumber" to channelNumber.coerceIn(1L, 9999L),
        "logoKey" to logoKey.take(500),
        "streamUrl" to streamUrl.take(1000),
        "currentProgram" to currentProgram.take(120),
        "nextProgram" to nextProgram.take(120),
        "programDescription" to programDescription.take(300),
        "popularityScore" to popularityScore.coerceAtLeast(0L),
        "active" to active,
        "viewerCount" to viewerCount.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.take(80),
        "category" to LiveCategory.fromRaw(category).name,
        "language" to language.ifBlank { "English" }.take(40),
        "country" to country.ifBlank { "Global" }.take(60),
        "channelNumber" to channelNumber.coerceIn(1L, 9999L),
        "logoKey" to logoKey.take(500),
        "streamUrl" to streamUrl.take(1000),
        "currentProgram" to currentProgram.take(120),
        "nextProgram" to nextProgram.take(120),
        "programDescription" to programDescription.take(300),
        "popularityScore" to popularityScore.coerceAtLeast(0L),
        "active" to active,
        "viewerCount" to viewerCount.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Viewer",
    val email: String = "",
    val role: String = UserRole.VIEWER.name,
    val subscriptionTier: String = SubscriptionTier.FREE.name,
    val subscriptionActive: Boolean = false,
    val creatorEarningsUsd: Double = 0.0,
    val rewardPoints: Long = 0L,
    val accountSuspended: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val mediaId: String = "",
    val title: String = "",
    val posterKey: String = "",
    val mediaType: String = MediaType.MOVIE.name,
    val rating: Double = 8.0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryItem(
    @DocumentId val id: String = "",
    val mediaId: String = "",
    val title: String = "",
    val posterKey: String = "",
    val mediaType: String = MediaType.MOVIE.name,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val episodeId: String = "",
    val episodeTitle: String = "",
    val deviceName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DownloadRecord(
    @DocumentId val id: String = "",
    val mediaId: String = "",
    val title: String = "",
    val qualityLabel: String = VideoQuality.Q_720P.label,
    val streamUrl: String = "",
    val posterKey: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MonetizationConfig(
    @DocumentId val id: String = "global",
    val bannerAdsEnabled: Boolean = true,
    val interstitialAdsEnabled: Boolean = true,
    val rewardedAdsEnabled: Boolean = true,
    val bannerAdUnitId: String = "ca-app-pub-3940256099942544/6300978111",
    val interstitialAdUnitId: String = "ca-app-pub-3940256099942544/1033173712",
    val rewardedAdUnitId: String = "ca-app-pub-3940256099942544/5224354917",
    val interstitialFrequencyViews: Long = 3L,
    val plusMonthlyPriceUsd: Double = 4.99,
    val vipMonthlyPriceUsd: Double = 9.99,
    val creatorRevenueSharePct: Long = 70L,
    val sponsorshipEnabled: Boolean = true,
    val sponsorshipPartner: String = "Nova Spatial Audio",
    val sponsorshipTagline: String = "Sponsored Showcase • Stream 4K HDR with Studio Acoustics",
    val updatedAt: Timestamp? = null,
) {
    fun toWriteMap(): Map<String, Any> = mapOf(
        "bannerAdsEnabled" to bannerAdsEnabled,
        "interstitialAdsEnabled" to interstitialAdsEnabled,
        "rewardedAdsEnabled" to rewardedAdsEnabled,
        "bannerAdUnitId" to bannerAdUnitId.take(120),
        "interstitialAdUnitId" to interstitialAdUnitId.take(120),
        "rewardedAdUnitId" to rewardedAdUnitId.take(120),
        "interstitialFrequencyViews" to interstitialFrequencyViews.coerceIn(1L, 20L),
        "plusMonthlyPriceUsd" to plusMonthlyPriceUsd.coerceAtLeast(0.99),
        "vipMonthlyPriceUsd" to vipMonthlyPriceUsd.coerceAtLeast(1.99),
        "creatorRevenueSharePct" to creatorRevenueSharePct.coerceIn(0L, 95L),
        "sponsorshipEnabled" to sponsorshipEnabled,
        "sponsorshipPartner" to sponsorshipPartner.ifBlank { "PK Brand Partner" }.take(100),
        "sponsorshipTagline" to sponsorshipTagline.take(220),
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class CreatorEarning(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val mediaId: String = "",
    val mediaTitle: String = "",
    val adRevenueUsd: Double = 0.0,
    val subscriptionShareUsd: Double = 0.0,
    val impressions: Long = 0L,
    val watchHours: Double = 0.0,
    val payoutStatus: String = "PENDING",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

data class AppNotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val badge: String,
    val targetMediaId: String? = null,
)
