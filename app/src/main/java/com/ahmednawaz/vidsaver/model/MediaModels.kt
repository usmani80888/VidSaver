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
    CANCELLED;

    /** True while bytes are actively transferring/processing and counted in the Library (N) badge. */
    val isActiveTransfer: Boolean
        get() = this == QUEUED || this == DOWNLOADING || this == PROCESSING

    /** True when displayed inside Library's Downloading section (active + paused tasks). */
    val isInDownloadingSection: Boolean
        get() = isActiveTransfer || this == PAUSED

    /** Maps a persisted status after OS process termination; returns null for records that should be pruned. */
    fun restoredAfterProcessRestart(): DownloadStatus? = when (this) {
        COMPLETED, CANCELLED -> null
        QUEUED, DOWNLOADING, PROCESSING -> PAUSED
        PAUSED, FAILED -> this
    }
}

sealed class MediaError(
    val category: String,
    val userTitle: String,
    val userMessage: String,
    val canRetry: Boolean = true,
    val suggestUpdate: Boolean = false,
    val suggestAuth: Boolean = false
) {
    data class PrivateAccount(val detail: String = "") : MediaError(
        category = "PRIVATE_ACCOUNT",
        userTitle = "Private Account",
        userMessage = "This account or post is set to Private. VidSaver does not bypass privacy restrictions.",
        canRetry = false
    )

    data class LoginRequired(val detail: String = "") : MediaError(
        category = "LOGIN_REQUIRED",
        userTitle = "Login Required",
        userMessage = "This platform requires an authorized session to view this media. You can optionally import your own cookies.txt in Converter → Authorized Cookies.",
        canRetry = true,
        suggestUpdate = true,
        suggestAuth = true
    )

    data class RateLimited(val detail: String = "") : MediaError(
        category = "RATE_LIMITED",
        userTitle = "Rate Limited",
        userMessage = "Too many requests from your IP/network right now. Wait a minute, switch between Wi-Fi and mobile data, and tap Retry.",
        canRetry = true,
        suggestUpdate = true
    )

    data class OutdatedExtractor(val detail: String = "") : MediaError(
        category = "OUTDATED_YTDLP",
        userTitle = "Outdated yt-dlp Engine",
        userMessage = "The installed yt-dlp extractor could not parse this platform's latest page format. Tap Update yt-dlp in Converter to install the newest release.",
        canRetry = true,
        suggestUpdate = true
    )

    data class ExpiredMediaUrl(val detail: String = "") : MediaError(
        category = "EXPIRED_MEDIA_URL",
        userTitle = "Expired or Unavailable",
        userMessage = "This video link has expired, been deleted, or contains no downloadable video stream.",
        canRetry = false
    )

    data class NetworkError(val detail: String = "") : MediaError(
        category = "NETWORK_ERROR",
        userTitle = "Network Error",
        userMessage = "Could not connect to the platform. Check your internet connection and tap Retry.",
        canRetry = true
    )

    data class UnsupportedUrl(val detail: String = "") : MediaError(
        category = "UNSUPPORTED_URL",
        userTitle = "Unsupported URL",
        userMessage = "Please share a valid Facebook, YouTube, Instagram, or TikTok video link.",
        canRetry = false
    )

    data class ExtractorError(val detail: String) : MediaError(
        category = "EXTRACTOR_ERROR",
        userTitle = "Could Not Load Video",
        userMessage = detail.ifBlank { "Unable to extract video formats right now. Try updating yt-dlp or retrying." },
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
    val errorCategory: String? = null,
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
    val timestampMillis: Long,
    val uploader: String = ""
)

enum class DefaultQuality(val label: String, val targetHeight: Int?, val preferAudioMp3_320: Boolean = false) {
    BEST("Best", null),
    P1080("1080p", 1080),
    P720("720p", 720),
    P480("480p", 480),
    AUDIO_MP3_320("MP3 320k", null, preferAudioMp3_320 = true)
}

data class DownloadSettings(
    val defaultQuality: DefaultQuality = DefaultQuality.BEST,
    val wifiOnly: Boolean = false,
    val maxParallelDownloads: Int = 2
)

enum class LibrarySort(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    LARGEST("Largest"),
    SMALLEST("Smallest"),
    NAME_AZ("Name A-Z")
}

enum class LibraryPlatformFilter(val label: String) {
    ALL("All"),
    FACEBOOK("Facebook"),
    YOUTUBE("YouTube"),
    INSTAGRAM("Instagram"),
    TIKTOK("TikTok"),
    AUDIO("Audio")
}

data class StorageSummary(
    val totalBytes: Long,
    val videoCount: Int,
    val videoBytes: Long,
    val audioCount: Int,
    val audioBytes: Long,
    val deviceFreeBytes: Long?
)

data class DuplicatePrompt(
    val mediaInfo: MediaInfoState,
    val option: DownloadOption,
    val existingTitle: String,
    val existingQualityLabel: String,
    val isActiveOrPaused: Boolean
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
