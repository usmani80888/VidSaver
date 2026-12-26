package com.ahmednawaz.vidsaver.data

import android.content.Context
import com.ahmednawaz.vidsaver.model.AppLanguage
import com.ahmednawaz.vidsaver.model.DefaultQuality
import com.ahmednawaz.vidsaver.model.DownloadSettings
import com.ahmednawaz.vidsaver.model.LibraryViewMode
import com.ahmednawaz.vidsaver.model.ThemeAccent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight SharedPreferences store for persistent Download, Theme Accent, Language,
 * Library View Mode, and optional SAF Custom Folder settings.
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

    fun setThemeAccent(accent: ThemeAccent) {
        prefs.edit().putString(KEY_THEME_ACCENT, accent.name).apply()
        _settings.value = _settings.value.copy(themeAccent = accent)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _settings.value = _settings.value.copy(language = language)
    }

    fun setLibraryViewMode(mode: LibraryViewMode) {
        prefs.edit().putString(KEY_LIBRARY_VIEW_MODE, mode.name).apply()
        _settings.value = _settings.value.copy(libraryViewMode = mode)
    }

    fun setCustomFolder(uriString: String?, displayLabel: String?) {
        val cleanUri = uriString?.takeIf { it.isNotBlank() }
        val cleanLabel = displayLabel?.takeIf { it.isNotBlank() }
        prefs.edit()
            .putString(KEY_CUSTOM_FOLDER_URI, cleanUri)
            .putString(KEY_CUSTOM_FOLDER_LABEL, cleanLabel)
            .apply()
        _settings.value = _settings.value.copy(
            customFolderUri = cleanUri,
            customFolderLabel = cleanLabel
        )
    }

    private fun readSettings(): DownloadSettings {
        val qualityName = prefs.getString(KEY_DEFAULT_QUALITY, DefaultQuality.BEST.name)
        val quality = runCatching { DefaultQuality.valueOf(qualityName ?: DefaultQuality.BEST.name) }
            .getOrDefault(DefaultQuality.BEST)
        val wifiOnly = prefs.getBoolean(KEY_WIFI_ONLY, false)
        val maxParallel = prefs.getInt(KEY_MAX_PARALLEL, 2).coerceIn(1, 3)
        val accentName = prefs.getString(KEY_THEME_ACCENT, ThemeAccent.NEON_GREEN.name)
        val accent = runCatching { ThemeAccent.valueOf(accentName ?: ThemeAccent.NEON_GREEN.name) }
            .getOrDefault(ThemeAccent.NEON_GREEN)
        val langName = prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.name)
        val lang = runCatching { AppLanguage.valueOf(langName ?: AppLanguage.ENGLISH.name) }
            .getOrDefault(AppLanguage.ENGLISH)
        val viewModeName = prefs.getString(KEY_LIBRARY_VIEW_MODE, LibraryViewMode.LIST.name)
        val viewMode = runCatching { LibraryViewMode.valueOf(viewModeName ?: LibraryViewMode.LIST.name) }
            .getOrDefault(LibraryViewMode.LIST)
        val customUri = prefs.getString(KEY_CUSTOM_FOLDER_URI, null)?.takeIf { it.isNotBlank() }
        val customLabel = prefs.getString(KEY_CUSTOM_FOLDER_LABEL, null)?.takeIf { it.isNotBlank() }

        return DownloadSettings(
            defaultQuality = quality,
            wifiOnly = wifiOnly,
            maxParallelDownloads = maxParallel,
            themeAccent = accent,
            language = lang,
            libraryViewMode = viewMode,
            customFolderUri = customUri,
            customFolderLabel = customLabel
        )
    }

    companion object {
        private const val PREFS_NAME = "vidsaver_settings"
        private const val KEY_DEFAULT_QUALITY = "default_quality"
        private const val KEY_WIFI_ONLY = "wifi_only"
        private const val KEY_MAX_PARALLEL = "max_parallel"
        private const val KEY_THEME_ACCENT = "theme_accent"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_LIBRARY_VIEW_MODE = "library_view_mode"
        private const val KEY_CUSTOM_FOLDER_URI = "custom_folder_uri"
        private const val KEY_CUSTOM_FOLDER_LABEL = "custom_folder_label"
    }
}
