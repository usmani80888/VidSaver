package com.ahmednawaz.vidsaver.data

import android.content.Context
import com.ahmednawaz.vidsaver.model.DefaultQuality
import com.ahmednawaz.vidsaver.model.DownloadSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight SharedPreferences store for persistent Download Settings.
 */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<DownloadSettings> = _settings.asStateFlow()

    fun setDefaultQuality(quality: DefaultQuality) {
        prefs.edit().putString(KEY_DEFAULT_QUALITY, quality.name).apply()
        _settings.value = _settings.value.copy(defaultQuality = quality)
    }

    fun setWifiOnly(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WIFI_ONLY, enabled).apply()
        _settings.value = _settings.value.copy(wifiOnly = enabled)
    }

    fun setMaxParallelDownloads(limit: Int) {
        val clamped = limit.coerceIn(1, 3)
        prefs.edit().putInt(KEY_MAX_PARALLEL, clamped).apply()
        _settings.value = _settings.value.copy(maxParallelDownloads = clamped)
    }

    private fun readSettings(): DownloadSettings {
        val qualityName = prefs.getString(KEY_DEFAULT_QUALITY, DefaultQuality.BEST.name)
        val quality = runCatching { DefaultQuality.valueOf(qualityName ?: DefaultQuality.BEST.name) }
            .getOrDefault(DefaultQuality.BEST)
        val wifiOnly = prefs.getBoolean(KEY_WIFI_ONLY, false)
        val maxParallel = prefs.getInt(KEY_MAX_PARALLEL, 2).coerceIn(1, 3)
        return DownloadSettings(
            defaultQuality = quality,
            wifiOnly = wifiOnly,
            maxParallelDownloads = maxParallel
        )
    }

    companion object {
        private const val PREFS_NAME = "vidsaver_settings"
        private const val KEY_DEFAULT_QUALITY = "default_quality"
        private const val KEY_WIFI_ONLY = "wifi_only"
        private const val KEY_MAX_PARALLEL = "max_parallel"
    }
}
