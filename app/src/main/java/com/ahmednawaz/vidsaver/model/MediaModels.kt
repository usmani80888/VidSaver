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

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PROCESSING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

sealed class MediaError(val userTitle: String, val userMessage: String, val canRetry: Boolean = true, val suggestUpdate: Boolean = false) {
    data class PrivateAccount(val detail: String = "") : MediaError(
        userTitle = "Private or Restricted",
        userMessage = "This account or post is private. VidSaver only supports publicly accessible videos and never bypasses privacy or login restrictions.",
        canRetry = false
    )

    data class RateLimitedOrLoginGate(val detail: String = "") : MediaError(
        userTitle = "Temporarily Blocked by Platform",
        userMessage = "This platform blocked anonymous access or hit a rate limit. Update the yt-dlp engine in Converter, wait a moment, or switch networks (e.g., mobile data / Wi-Fi) and retry.",
        canRetry = true,
        suggestUpdate = true
    )

    data class ExpiredOrUnavailable(val detail: String = "") : MediaError(
        userTitle = "Video Unavailable",
        userMessage = "This video link may have expired, been deleted, or contains no downloadable video stream.",
        canRetry = false
    )

    data class NetworkError(val detail: String = "") : MediaError(
        userTitle = "Connection Issue",
        userMessage = "Could not reach the server. Check your internet connection and tap Retry.",
        canRetry = true
    )

    data class UnsupportedUrl(val detail: String = "") : MediaError(
        userTitle = "Unsupported Link",
        userMessage = "Please share a valid public Facebook, Instagram, YouTube, or TikTok video link.",
        canRetry = false
    )

    data class ExtractorError(val detail: String) : MediaError(
        userTitle = "Could Not Load Video",
        userMessage = detail.ifBlank { "Unable to extract media formats right now. Try updating yt-dlp or retrying." },
        canRetry = true,
        suggestUpdate = true
    )
}

class MediaException(val mediaError: MediaError, cause: Throwable? = null) :
    RuntimeException(mediaError.userMessage, cause)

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
    val isAvailableExact: Boolean = true,
    val directUrl: String? = null
)

data class MediaInfoState(
    val sourceUrl: String,
    val normalizedUrl: String = sourceUrl,
    val platform: Platform,
    val contentKind: String,
    val isVertical: Boolean,
    val resolutionLabel: String,
    val title: String,
    val description: String = "",
    val uploader: String,
    val viewCount: Long? = null,
    val likeCount: Long? = null,
    val uploadDate: String? = null,
    val thumbnailUrl: String?,
    val durationSeconds: Long,
    val previewStreamUrl: String?,
    val videoOptions: List<DownloadOption>,
    val audioOptions: List<DownloadOption>,
    val directFallbackUsed: Boolean = false
)

data class DownloadTask(
    val id: String,
    val sourceUrl: String,
    val mediaInfo: MediaInfoState,
    val option: DownloadOption,
    val fileName: String,
    val platform: Platform,
    val mediaType: MediaType,
    val qualityTag: String,
    val thumbnailUrl: String?,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progressPercent: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = -1L,
    val statusMessage: String = "Queued...",
    val errorMessage: String? = null,
    val tempDirPath: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val savedItem: HistoryItem? = null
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

enum class AppTab(val title: String) {
    HOME("Download"),
    DOWNLOADS("Library"),
    TOOLS("Converter")
}
