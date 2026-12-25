package com.ahmednawaz.vidsaver.model

enum class Platform(val displayName: String, val shortCode: String) {
    FACEBOOK("Facebook", "FB"),
    YOUTUBE("YouTube", "YT"),
    INSTAGRAM("Instagram", "IG"),
    TIKTOK("TikTok", "TT"),
    OTHER("Web Video", "WEB"),
    UNKNOWN("Unknown", "—")
}

enum class MediaType {
    VIDEO,
    AUDIO
}

data class DownloadOption(
    val id: String,
    val label: String,
    val subLabel: String,
    val qualityTag: String,
    val mediaType: MediaType,
    val extension: String,
    val estimatedSizeBytes: Long? = null,
    val formatSelector: String,
    val audioBitrateKbps: Int? = null,
    val heightTarget: Int? = null,
    val isAvailableExact: Boolean = true
)

data class MediaInfoState(
    val sourceUrl: String,
    val platform: Platform,
    val contentKind: String,
    val isVertical: Boolean,
    val resolutionLabel: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String?,
    val durationSeconds: Long,
    val previewStreamUrl: String?,
    val videoOptions: List<DownloadOption>,
    val audioOptions: List<DownloadOption>
)

data class HistoryItem(
    val id: String,
    val title: String,
    val sourceUrl: String,
    val platform: Platform,
    val mediaType: MediaType,
    val qualityTag: String,
    val extension: String,
    val sizeBytes: Long,
    val mediaUriString: String,
    val localPath: String,
    val thumbnailUrl: String?,
    val timestampMillis: Long
)

sealed class EngineStatus {
    data object Initializing : EngineStatus()
    data class Ready(val version: String?) : EngineStatus()
    data class Error(val message: String) : EngineStatus()
}

data class DownloadProgressState(
    val isActive: Boolean = false,
    val optionLabel: String = "",
    val mediaType: MediaType = MediaType.VIDEO,
    val progressPercent: Float = 0f,
    val etaSeconds: Long = -1L,
    val statusText: String = "",
    val processId: String = ""
)

enum class AppTab(val title: String) {
    HOME("Download"),
    DOWNLOADS("Library"),
    TOOLS("Converter")
}
