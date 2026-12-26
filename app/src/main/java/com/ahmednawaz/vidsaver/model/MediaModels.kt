package com.ahmednawaz.vidsaver.model

enum class Platform(
    val displayName: String,
    val shortCode: String,
    /** True ONLY for platforms verified via live public-link tests without bypassing auth. */
    val isVerifiedForHomeCard: Boolean = false
) {
    FACEBOOK("Facebook", "FB", isVerifiedForHomeCard = true),
    YOUTUBE("YouTube", "YT", isVerifiedForHomeCard = true),
    INSTAGRAM("Instagram", "IG", isVerifiedForHomeCard = true),
    TIKTOK("TikTok", "TT", isVerifiedForHomeCard = true),
    PINTEREST("Pinterest", "PIN", isVerifiedForHomeCard = true),
    DAILYMOTION("Dailymotion", "DM", isVerifiedForHomeCard = true),
    X("X (Twitter)", "X", isVerifiedForHomeCard = true),
    // Detector + error classification ready, hidden from Home UI because anonymous access requires login cookies or returns HTTP 403.
    SNAPCHAT("Snapchat", "SC", isVerifiedForHomeCard = false),
    VIMEO("Vimeo", "VM", isVerifiedForHomeCard = false),
    REDDIT("Reddit", "RD", isVerifiedForHomeCard = false),
    OTHER("Web Video", "WEB", isVerifiedForHomeCard = false),
    UNKNOWN("Unknown", "—", isVerifiedForHomeCard = false);

    companion object {
        val verifiedExtraPlatforms: List<Platform>
            get() = entries.filter {
                it.isVerifiedForHomeCard &&
                    it != FACEBOOK &&
                    it != YOUTUBE &&
                    it != INSTAGRAM &&
                    it != TIKTOK
            }
    }
}

enum class MediaType {
    VIDEO,
    AUDIO,
    PHOTO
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
    val suggestAuth: Boolean = false,
    val suggestRepair: Boolean = false
) {
    data class EngineNeedsRepair(val detail: String = "") : MediaError(
        category = "ENGINE_REPAIR_REQUIRED",
        userTitle = "Download Engine Needs Repair",
        userMessage = "Download engine needs repair. Tap Repair Engine.",
        canRetry = true,
        suggestRepair = true
    )

    data class PrivateAccount(val detail: String = "") : MediaError(
        category = "PRIVATE_ACCOUNT",
        userTitle = "Private Account",
        userMessage = "This account or post is set to Private. VidSpot does not bypass privacy restrictions.",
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
        userMessage = "This link has expired, been deleted, or contains no downloadable media.",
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
        userMessage = "No supported public video or photo was found at this link. Try Facebook, YouTube, Instagram, TikTok, or another public media link.",
        canRetry = false
    )

    data class ExtractorError(val detail: String) : MediaError(
        category = "EXTRACTOR_ERROR",
        userTitle = "Could Not Load Media",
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
    val photoOptions: List<DownloadOption> = emptyList(),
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
    val uploader: String = "",
    val description: String = "",
    val durationSeconds: Long = 0L
)

enum class LibraryViewMode {
    LIST,
    GRID
}

enum class DefaultQuality(val label: String, val targetHeight: Int?, val preferAudioMp3_320: Boolean = false) {
    BEST("Best", null),
    P2160("4K", 2160),
    P1440("2K", 1440),
    P1080("1080p", 1080),
    P720("720p", 720),
    P480("480p", 480),
    AUDIO_MP3_320("MP3 320k", null, preferAudioMp3_320 = true)
}

enum class ThemeAccent(val label: String, val primaryHex: Long, val secondaryHex: Long) {
    NEON_GREEN("Neon Green", 0xFF10F59D, 0xFF22D3EE),
    ELECTRIC_CYAN("Cyan", 0xFF22D3EE, 0xFF38BDF8),
    VIVID_PURPLE("Purple", 0xFFA855F7, 0xFFE879F9),
    SUNSET_ORANGE("Orange", 0xFFFB923C, 0xFFFBBF24)
}

enum class AppLanguage(val label: String, val nativeLabel: String) {
    ENGLISH("English", "English"),
    URDU("Urdu", "اردو")
}

data class DownloadSettings(
    val defaultQuality: DefaultQuality = DefaultQuality.BEST,
    val wifiOnly: Boolean = false,
    val maxParallelDownloads: Int = 2,
    val themeAccent: ThemeAccent = ThemeAccent.NEON_GREEN,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val libraryViewMode: LibraryViewMode = LibraryViewMode.LIST,
    val customFolderUri: String? = null,
    val customFolderLabel: String? = null
)

enum class LibrarySort(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    LARGEST("Largest"),
    SMALLEST("Smallest"),
    NAME_AZ("Name A-Z")
}

enum class LibraryMediaTab {
    ALL,
    VIDEOS,
    AUDIO,
    PHOTOS
}

enum class LibraryPlatformFilter(val label: String) {
    ALL("All"),
    FACEBOOK("Facebook"),
    YOUTUBE("YouTube"),
    INSTAGRAM("Instagram"),
    TIKTOK("TikTok"),
    PINTEREST("Pinterest"),
    DAILYMOTION("Dailymotion"),
    X("X"),
    AUDIO("Audio"),
    PHOTOS("Photos");

    companion object {
        val platformChips: List<LibraryPlatformFilter> = listOf(
            ALL, FACEBOOK, YOUTUBE, INSTAGRAM, TIKTOK, PINTEREST, DAILYMOTION, X
        )
    }
}

data class StorageSummary(
    val totalBytes: Long,
    val videoCount: Int,
    val videoBytes: Long,
    val audioCount: Int,
    val audioBytes: Long,
    val photoCount: Int = 0,
    val photoBytes: Long = 0L,
    val deviceFreeBytes: Long?
)

data class StorageDashboard(
    val summary: StorageSummary,
    val largestFiles: List<HistoryItem>,
    val vidSpotCount: Int,
    val vidSpotBytes: Long,
    val legacyVidSaverCount: Int,
    val legacyVidSaverBytes: Long,
    val customOrOtherCount: Int,
    val customOrOtherBytes: Long
)

data class MultiSelectSummary(
    val count: Int,
    val totalBytes: Long
)

enum class BatchItemStatus {
    PENDING,
    FETCHING,
    QUEUED,
    DUPLICATE_SKIPPED,
    FAILED
}

data class BatchEntry(
    val url: String,
    val platform: Platform,
    val status: BatchItemStatus = BatchItemStatus.PENDING,
    val detail: String = ""
)

data class BatchSummary(
    val total: Int,
    val queuedCount: Int,
    val duplicateCount: Int,
    val failedCount: Int,
    val isRunning: Boolean
)

data class DuplicatePrompt(
    val mediaInfo: MediaInfoState,
    val option: DownloadOption,
    val existingTitle: String,
    val existingQualityLabel: String,
    val isActiveOrPaused: Boolean,
    val customFileName: String? = null
)

enum class EngineHealthState {
    READY,
    UPDATING,
    REPAIRING,
    NEEDS_REPAIR,
    UPDATE_FAILED_WORKING_ENGINE_KEPT
}

data class EngineStatus(
    val state: EngineHealthState = EngineHealthState.READY,
    val version: String? = null,
    val message: String? = null
) {
    val isReady: Boolean
        get() = state == EngineHealthState.READY || state == EngineHealthState.UPDATE_FAILED_WORKING_ENGINE_KEPT

    val isBusy: Boolean
        get() = state == EngineHealthState.UPDATING || state == EngineHealthState.REPAIRING

    val needsRepair: Boolean
        get() = state == EngineHealthState.NEEDS_REPAIR
}

enum class AppTab(val title: String) {
    HOME("Download"),
    DOWNLOADS("Library"),
    TOOLS("Converter")
}
