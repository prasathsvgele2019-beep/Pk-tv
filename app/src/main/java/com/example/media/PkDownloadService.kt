package com.example.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadManager
import androidx.media3.exoplayer.offline.DownloadNotificationHelper
import androidx.media3.exoplayer.offline.DownloadService
import androidx.media3.exoplayer.scheduler.PlatformScheduler
import androidx.media3.exoplayer.scheduler.Scheduler
import com.example.R

@OptIn(UnstableApi::class)
class PkDownloadService : DownloadService(
    DownloadEngine.DOWNLOAD_NOTIFICATION_ID,
    DEFAULT_FOREGROUND_NOTIFICATION_UPDATE_INTERVAL,
    DownloadEngine.DOWNLOAD_CHANNEL_ID,
    R.string.download_channel_name,
    R.string.download_channel_description,
) {
    private var notificationHelper: DownloadNotificationHelper? = null

    override fun onCreate() {
        ensureNotificationChannel()
        notificationHelper = DownloadNotificationHelper(this, DownloadEngine.DOWNLOAD_CHANNEL_ID)
        super.onCreate()
    }

    override fun getDownloadManager(): DownloadManager =
        DownloadEngine.getDownloadManager(this)

    override fun getScheduler(): Scheduler =
        PlatformScheduler(this, JOB_ID)

    override fun getForegroundNotification(
        downloads: MutableList<Download>,
        notMetRequirements: Int,
    ): Notification {
        val helper = notificationHelper ?: DownloadNotificationHelper(this, DownloadEngine.DOWNLOAD_CHANNEL_ID)
        return runCatching {
            helper.buildProgressNotification(
                this,
                android.R.drawable.stat_sys_download,
                null,
                null,
                downloads,
                notMetRequirements,
            )
        }.getOrElse {
            NotificationCompat.Builder(this, DownloadEngine.DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("Downloading media for offline playback")
                .build()
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                DownloadEngine.DOWNLOAD_CHANNEL_ID,
                getString(R.string.download_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            )
            manager.createNotificationChannel(channel)
        }
    }

    private companion object {
        const val JOB_ID = 7002
    }
}
