package com.example.media

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadHelper
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.Requirements
import com.example.model.VideoQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
}

data class OfflineDownloadItem(
    val mediaId: String,
    val title: String,
    val posterKey: String,
    val qualityLabel: String,
    val streamUrl: String,
    val percent: Float,
    val bytesDownloaded: Long,
    val contentLength: Long,
    val status: DownloadStatus,
    val mediaItem: MediaItem,
)

@OptIn(UnstableApi::class)
object DownloadEngine {
    const val DOWNLOAD_CHANNEL_ID = "pk_tv_downloads"
    const val DOWNLOAD_NOTIFICATION_ID = 7001

    @Volatile
    private var databaseProvider: StandaloneDatabaseProvider? = null

    @Volatile
    private var downloadCache: SimpleCache? = null

    @Volatile
    private var downloadManager: DownloadManager? = null

    @Volatile
    private var httpDataSourceFactory: DefaultHttpDataSource.Factory? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _downloads = MutableStateFlow<List<OfflineDownloadItem>>(emptyList())
    val downloads: StateFlow<List<OfflineDownloadItem>> = _downloads.asStateFlow()

    @Synchronized
    fun getHttpDataSourceFactory(): DefaultHttpDataSource.Factory {
        return httpDataSourceFactory ?: DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .also { httpDataSourceFactory = it }
    }

    @Synchronized
    fun getDownloadCache(context: Context): Cache {
        return downloadCache ?: run {
            val appCtx = context.applicationContext
            val downloadDir = File(appCtx.getExternalFilesDir(null) ?: appCtx.filesDir, "pk_tv_downloads")
            val dbProvider = getDatabaseProvider(appCtx)
            SimpleCache(downloadDir, NoOpCacheEvictor(), dbProvider).also {
                downloadCache = it
            }
        }
    }

    @Synchronized
    fun getDatabaseProvider(context: Context): StandaloneDatabaseProvider {
        return databaseProvider ?: StandaloneDatabaseProvider(context.applicationContext).also {
            databaseProvider = it
        }
    }

    @Synchronized
    fun getDownloadManager(context: Context): DownloadManager {
        return downloadManager ?: run {
            val appCtx = context.applicationContext
            val manager = DownloadManager(
                appCtx,
                getDatabaseProvider(appCtx),
                getDownloadCache(appCtx),
                getHttpDataSourceFactory(),
                Executors.newFixedThreadPool(3),
            ).apply {
                maxParallelDownloads = 2
            }
            manager.addListener(object : DownloadManager.Listener {
                override fun onDownloadChanged(
                    downloadManager: DownloadManager,
                    download: Download,
                    finalException: Exception?,
                ) {
                    refreshDownloadsSnapshot(downloadManager)
                }

                override fun onDownloadRemoved(
                    downloadManager: DownloadManager,
                    download: Download,
                ) {
                    refreshDownloadsSnapshot(downloadManager)
                }
            })
            downloadManager = manager
            startProgressPolling(manager)
            refreshDownloadsSnapshot(manager)
            manager
        }
    }

    fun buildCacheDataSourceFactory(context: Context): DataSource.Factory {
        val appCtx = context.applicationContext
        return CacheDataSource.Factory()
            .setCache(getDownloadCache(appCtx))
            .setUpstreamDataSourceFactory(getHttpDataSourceFactory())
            .setCacheWriteDataSinkFactory(null)
    }

    fun enqueueDownload(
        context: Context,
        mediaId: String,
        title: String,
        posterKey: String,
        streamUrl: String,
        quality: VideoQuality,
        wifiOnly: Boolean,
    ) {
        val appCtx = context.applicationContext
        val manager = getDownloadManager(appCtx)
        val requirements = if (wifiOnly) {
            Requirements(Requirements.NETWORK_UNMETERED)
        } else {
            Requirements(Requirements.NETWORK)
        }
        DownloadService.sendSetRequirements(
            appCtx,
            PkDownloadService::class.java,
            requirements,
            false,
        )

        val metadataBytes = JSONObject().apply {
            put("title", title)
            put("posterKey", posterKey)
            put("quality", quality.label)
        }.toString().toByteArray(Charsets.UTF_8)

        val mediaItem = MediaItem.fromUri(Uri.parse(streamUrl))
        val isAdaptive = streamUrl.contains(".m3u8", ignoreCase = true) ||
            streamUrl.contains(".mpd", ignoreCase = true)

        if (!isAdaptive) {
            val request = DownloadRequest.Builder(mediaId, Uri.parse(streamUrl))
                .setData(metadataBytes)
                .build()
            DownloadService.sendAddDownload(
                appCtx,
                PkDownloadService::class.java,
                request,
                false,
            )
            refreshDownloadsSnapshot(manager)
            return
        }

        val helper = DownloadHelper.forMediaItem(
            appCtx,
            mediaItem,
            DefaultRenderersFactory(appCtx),
            getHttpDataSourceFactory(),
        )
        helper.prepare(object : DownloadHelper.Callback {
            override fun onPrepared(helper: DownloadHelper) {
                try {
                    val params = DownloadHelper.getDefaultTrackSelectorParameters(appCtx)
                        .buildUpon()
                        .setMaxVideoSize(Int.MAX_VALUE, quality.maxHeight)
                        .build()
                    for (periodIndex in 0 until helper.periodCount) {
                        helper.clearTrackSelections(periodIndex)
                        helper.addTrackSelection(periodIndex, params)
                    }
                    val request = helper.getDownloadRequest(mediaId, metadataBytes)
                    DownloadService.sendAddDownload(
                        appCtx,
                        PkDownloadService::class.java,
                        request,
                        false,
                    )
                    refreshDownloadsSnapshot(manager)
                } finally {
                    helper.release()
                }
            }

            override fun onPrepareError(helper: DownloadHelper, e: IOException) {
                helper.release()
                // Fallback direct request if manifest probe fails
                val fallback = DownloadRequest.Builder(mediaId, Uri.parse(streamUrl))
                    .setData(metadataBytes)
                    .build()
                DownloadService.sendAddDownload(
                    appCtx,
                    PkDownloadService::class.java,
                    fallback,
                    false,
                )
            }
        })
    }

    fun pauseDownload(context: Context, mediaId: String) {
        DownloadService.sendSetStopReason(
            context.applicationContext,
            PkDownloadService::class.java,
            mediaId,
            1,
            false,
        )
    }

    fun resumeDownload(context: Context, mediaId: String) {
        DownloadService.sendSetStopReason(
            context.applicationContext,
            PkDownloadService::class.java,
            mediaId,
            Download.STOP_REASON_NONE,
            false,
        )
    }

    fun cancelDownload(context: Context, mediaId: String) {
        DownloadService.sendRemoveDownload(
            context.applicationContext,
            PkDownloadService::class.java,
            mediaId,
            false,
        )
    }

    private fun startProgressPolling(manager: DownloadManager) {
        scope.launch {
            while (isActive) {
                refreshDownloadsSnapshot(manager)
                delay(700L)
            }
        }
    }

    private fun refreshDownloadsSnapshot(manager: DownloadManager) {
        val items = mutableListOf<OfflineDownloadItem>()
        manager.downloadIndex.getDownloads().use { cursor ->
            while (cursor.moveToNext()) {
                val dl = cursor.download
                val metaJson = runCatching {
                    JSONObject(Util.fromUtf8Bytes(dl.request.data))
                }.getOrNull()
                val title = metaJson?.optString("title").takeUnless { it.isNullOrBlank() } ?: dl.request.id
                val posterKey = metaJson?.optString("posterKey").orEmpty()
                val quality = metaJson?.optString("quality").takeUnless { it.isNullOrBlank() } ?: "Auto"

                val status = when {
                    dl.state == Download.STATE_COMPLETED -> DownloadStatus.COMPLETED
                    dl.state == Download.STATE_FAILED -> DownloadStatus.FAILED
                    dl.state == Download.STATE_STOPPED || dl.stopReason != Download.STOP_REASON_NONE -> DownloadStatus.PAUSED
                    dl.state == Download.STATE_DOWNLOADING -> DownloadStatus.DOWNLOADING
                    else -> DownloadStatus.QUEUED
                }

                items.add(
                    OfflineDownloadItem(
                        mediaId = dl.request.id,
                        title = title,
                        posterKey = posterKey,
                        qualityLabel = quality,
                        streamUrl = dl.request.uri.toString(),
                        percent = dl.percentDownloaded.coerceAtLeast(0f),
                        bytesDownloaded = dl.bytesDownloaded,
                        contentLength = dl.contentLength,
                        status = status,
                        mediaItem = dl.request.toMediaItem(),
                    )
                )
            }
        }
        _downloads.value = items
    }
}
