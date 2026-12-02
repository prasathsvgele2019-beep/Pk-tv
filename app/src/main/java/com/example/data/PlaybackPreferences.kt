package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.VideoQuality
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pkTvDataStore by preferencesDataStore(name = "pk_tv_preferences")

data class PlayerUserSettings(
    val preferredQuality: VideoQuality = VideoQuality.AUTO,
    val preferredSpeed: Float = 1.0f,
    val subtitlesEnabled: Boolean = true,
    val autoPlayNext: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
    val notificationsEnabled: Boolean = true,
)

class PlaybackPreferences(private val context: Context) {
    private object Keys {
        val PREFERRED_QUALITY = stringPreferencesKey("preferred_quality")
        val PREFERRED_SPEED = floatPreferencesKey("preferred_speed")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val WIFI_ONLY_DOWNLOADS = booleanPreferencesKey("wifi_only_downloads")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val settingsFlow: Flow<PlayerUserSettings> = context.pkTvDataStore.data.map { prefs ->
        val qualityRaw = prefs[Keys.PREFERRED_QUALITY] ?: VideoQuality.AUTO.name
        val quality = VideoQuality.entries.firstOrNull { it.name == qualityRaw } ?: VideoQuality.AUTO
        PlayerUserSettings(
            preferredQuality = quality,
            preferredSpeed = prefs[Keys.PREFERRED_SPEED] ?: 1.0f,
            subtitlesEnabled = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            wifiOnlyDownloads = prefs[Keys.WIFI_ONLY_DOWNLOADS] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        )
    }

    suspend fun setPreferredQuality(quality: VideoQuality) {
        context.pkTvDataStore.edit { it[Keys.PREFERRED_QUALITY] = quality.name }
    }

    suspend fun setPreferredSpeed(speed: Float) {
        context.pkTvDataStore.edit { it[Keys.PREFERRED_SPEED] = speed }
    }

    suspend fun setSubtitlesEnabled(enabled: Boolean) {
        context.pkTvDataStore.edit { it[Keys.SUBTITLES_ENABLED] = enabled }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.pkTvDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setWifiOnlyDownloads(wifiOnly: Boolean) {
        context.pkTvDataStore.edit { it[Keys.WIFI_ONLY_DOWNLOADS] = wifiOnly }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.pkTvDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
