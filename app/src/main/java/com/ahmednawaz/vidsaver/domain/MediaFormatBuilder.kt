package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.MediaType
import com.yausername.youtubedl_android.mapper.VideoFormat
import com.yausername.youtubedl_android.mapper.VideoInfo
import java.util.Locale

object MediaFormatBuilder {

    // Ordered highest -> lowest; 2160p/1440p are ONLY emitted when the source truly contains them.
    private val videoTiers = listOf(
        VideoTier(2160, "2160p", "4K UHD", "2160p 4K"),
        VideoTier(1440, "1440p", "2K QHD", "1440p 2K"),
        VideoTier(1080, "1080p", "Full HD", "1080p Full HD"),
        VideoTier(720, "720p", "HD Ready", "720p HD"),
        VideoTier(480, "480p", "Standard", "480p SD"),
        VideoTier(360, "360p / 320p", "Data Saver", "360p")
    )

    private data class VideoTier(
        val maxHeight: Int,
        val label: String,
        val subLabel: String,
        val qualityTag: String
    )

    fun detectIsVertical(info: VideoInfo?, url: String?): Boolean {
        val formats = info?.formats.orEmpty()
        val bestVideo = formats
            .filter { hasVideo(it) && it.width > 0 && it.height > 0 }
            .maxByOrNull { it.width.toLong() * it.height.toLong() }
        if (bestVideo != null) {
            return bestVideo.height > bestVideo.width
        }
        if ((info?.width ?: 0) > 0 && (info?.height ?: 0) > 0) {
            return info!!.height > info.width
        }
        return LinkDetector.isLikelyVerticalUrl(url)
    }

    fun detectResolutionSummary(info: VideoInfo?, isVertical: Boolean): String {
        val formats = info?.formats.orEmpty()
        val maxShortEdge = formats
            .filter { hasVideo(it) && shortDimension(it) > 0 }
            .maxOfOrNull { shortDimension(it) }
            ?: if ((info?.width ?: 0) > 0 && (info?.height ?: 0) > 0) {
                minOf(info!!.width, info.height)
            } else {
                0
            }

        val orientation = if (isVertical) "9:16 Vertical" else "16:9 Landscape"
        return if (maxShortEdge > 0) "Up to ${maxShortEdge}p • $orientation" else orientation
    }

    /**
     * Emits ONLY video qualities actually present in the source media formats.
     * 1440p (2K) and 2160p (4K) appear strictly when the source has a stream in that band.
     */
    fun buildVideoOptions(info: VideoInfo?): List<DownloadOption> {
        val formats = info?.formats.orEmpty()
        val videoFormats = formats.filter { hasVideo(it) }
        val durationSec = info?.duration ?: 0

        val bestAudioSize = formats
            .filter { isAudioOnly(it) }
            .maxOfOrNull { effectiveSize(it, durationSec) ?: 0L }
            ?.takeIf { it > 0L }

        if (videoFormats.isEmpty()) {
            // Do not fabricate 4K/2K/1080p tiers when no stream dimensions exist; show honest Best Available.
            return listOf(
                DownloadOption(
                    id = "video_best_single",
                    label = "Original Quality",
                    subLabel = "Source MP4",
                    qualityTag = "Best MP4",
                    mediaType = MediaType.VIDEO,
                    extension = "mp4",
                    estimatedSizeBytes = null,
                    formatSelector = "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best",
                    heightTarget = null,
                    isAvailableExact = true
                )
            )
        }

        return buildVideoOptionsFromSpecs(
            specs = videoFormats.map { fmt ->
                val shortSide = shortDimension(fmt)
                val vSize = effectiveSize(fmt, durationSec)
                FormatSpec(
                    shortSide = shortSide,
                    isMp4 = fmt.ext.equals("mp4", true),
                    tbr = fmt.tbr,
                    hasAudio = hasAudio(fmt),
                    estimatedVideoBytes = vSize
                )
            },
            bestAudioSize = bestAudioSize
        )
    }

    data class FormatSpec(
        val shortSide: Int,
        val isMp4: Boolean,
        val tbr: Int,
        val hasAudio: Boolean,
        val estimatedVideoBytes: Long?
    )

    /**
     * Pure-Kotlin format tier builder (unit-testable without yt-dlp VideoFormat fixtures).
     */
    fun buildVideoOptionsFromSpecs(
        specs: List<FormatSpec>,
        bestAudioSize: Long?
    ): List<DownloadOption> {
        if (specs.isEmpty()) return emptyList()

        val availableTiers = videoTiers.mapNotNull { tier ->
            val band = specs.filter { it.shortSide > 0 && isInTierBand(it.shortSide, tier.maxHeight) }
            if (band.isEmpty()) return@mapNotNull null

            val bestCandidate = band
                .sortedWith(
                    compareByDescending<FormatSpec> { it.isMp4 }
                        .thenByDescending { it.shortSide }
                        .thenByDescending { it.tbr }
                )
                .first()

            val estimatedBytes = when {
                bestCandidate.estimatedVideoBytes == null -> null
                bestCandidate.hasAudio -> bestCandidate.estimatedVideoBytes
                bestAudioSize != null -> bestCandidate.estimatedVideoBytes + bestAudioSize
                else -> bestCandidate.estimatedVideoBytes
            }

            val exactDim = bestCandidate.shortSide
            val label = if (tier.maxHeight == 360 && exactDim in 144..340) "${exactDim}p" else tier.label

            DownloadOption(
                id = "video_${tier.maxHeight}",
                label = label,
                subLabel = tier.subLabel,
                qualityTag = tier.qualityTag,
                mediaType = MediaType.VIDEO,
                extension = "mp4",
                estimatedSizeBytes = estimatedBytes,
                formatSelector = buildVideoSelector(tier.maxHeight),
                heightTarget = exactDim.takeIf { it > 0 } ?: tier.maxHeight,
                isAvailableExact = true
            )
        }

        if (availableTiers.isNotEmpty()) {
            return availableTiers
        }

        val bestSingle = specs.sortedByDescending { it.tbr }.first()
        val dim = bestSingle.shortSide
        val label = if (dim > 0) "${dim}p" else "Original HD"
        val size = bestSingle.estimatedVideoBytes?.let { v ->
            if (!bestSingle.hasAudio && bestAudioSize != null) v + bestAudioSize else v
        }
        return listOf(
            DownloadOption(
                id = "video_best_single",
                label = label,
                subLabel = "Source Quality",
                qualityTag = label,
                mediaType = MediaType.VIDEO,
                extension = "mp4",
                estimatedSizeBytes = size,
                formatSelector = "bestvideo[ext=mp4]+bestaudio[ext=m4a]/best[ext=mp4]/best",
                heightTarget = dim.takeIf { it > 0 },
                isAvailableExact = true
            )
        )
    }

    /**
     * Builds a Photo download option ONLY when the source genuinely contains a standalone image
     * (never emits a photo download option for a video-only post).
     */
    fun buildPhotoOptions(
        directImageUrl: String?,
        hasVideoStreams: Boolean,
        label: String = "Original Photo"
    ): List<DownloadOption> {
        if (hasVideoStreams) return emptyList()
        if (directImageUrl.isNullOrBlank() || !directImageUrl.startsWith("http", ignoreCase = true)) {
            return emptyList()
        }
        val lower = directImageUrl.lowercase()
        val ext = when {
            ".png" in lower -> "png"
            ".webp" in lower -> "webp"
            else -> "jpg"
        }
        return listOf(
            DownloadOption(
                id = "photo_original",
                label = label,
                subLabel = "${ext.uppercase()} Image",
                qualityTag = "${ext.uppercase()} Photo",
                mediaType = MediaType.PHOTO,
                extension = ext,
                estimatedSizeBytes = null,
                formatSelector = "photo",
                directUrl = directImageUrl
            )
        )
    }

    fun buildAudioOptions(info: VideoInfo?): List<DownloadOption> {
        val durationSec = info?.duration?.coerceAtLeast(0) ?: 0
        fun estimateForBitrate(kbps: Int): Long? {
            return if (durationSec > 0) (durationSec * kbps * 1000L) / 8L else null
        }

        val bestAudioSize = info?.formats.orEmpty()
            .filter { isAudioOnly(it) }
            .maxOfOrNull { effectiveSize(it, durationSec) ?: 0L }
            ?.takeIf { it > 0L }

        return listOf(
            DownloadOption(
                id = "audio_mp3_320",
                label = "MP3 320 kbps",
                subLabel = "Studio HQ",
                qualityTag = "MP3 320k",
                mediaType = MediaType.AUDIO,
                extension = "mp3",
                estimatedSizeBytes = estimateForBitrate(320),
                formatSelector = "bestaudio/best",
                audioBitrateKbps = 320
            ),
            DownloadOption(
                id = "audio_mp3_192",
                label = "MP3 192 kbps",
                subLabel = "Balanced HQ",
                qualityTag = "MP3 192k",
                mediaType = MediaType.AUDIO,
                extension = "mp3",
                estimatedSizeBytes = estimateForBitrate(192),
                formatSelector = "bestaudio/best",
                audioBitrateKbps = 192
            ),
            DownloadOption(
                id = "audio_m4a_best",
                label = "M4A Best",
                subLabel = "Original Fast",
                qualityTag = "M4A Audio",
                mediaType = MediaType.AUDIO,
                extension = "m4a",
                estimatedSizeBytes = bestAudioSize ?: estimateForBitrate(128),
                formatSelector = "bestaudio[ext=m4a]/bestaudio/best",
                audioBitrateKbps = 128
            )
        )
    }

    fun pickPreviewStreamUrl(info: VideoInfo?): String? {
        val formats = info?.formats.orEmpty()
        val progressive = formats
            .filter { hasVideo(it) && hasAudio(it) && !it.url.isNullOrBlank() && it.ext.equals("mp4", true) }
            .sortedBy { kotlin.math.abs(shortDimension(it) - 480) }
            .firstOrNull()
        if (progressive?.url != null) return progressive.url

        val anyCombined = formats
            .filter { hasVideo(it) && hasAudio(it) && !it.url.isNullOrBlank() }
            .sortedBy { kotlin.math.abs(shortDimension(it) - 480) }
            .firstOrNull()
        return anyCombined?.url ?: info?.url?.takeIf { it.startsWith("http") }
    }

    fun buildVideoSelector(maxHeight: Int): String {
        return "bestvideo[height<=$maxHeight][ext=mp4]+bestaudio[ext=m4a]/" +
            "bestvideo[width<=$maxHeight][ext=mp4]+bestaudio[ext=m4a]/" +
            "bestvideo[height<=$maxHeight]+bestaudio/" +
            "bestvideo[width<=$maxHeight]+bestaudio/" +
            "best[height<=$maxHeight][ext=mp4]/" +
            "best[width<=$maxHeight][ext=mp4]/" +
            "best[height<=$maxHeight]/best"
    }

    fun formatBytes(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "Auto"
        return formatStorageBytes(bytes)
    }

    /**
     * Formats actual stored/completed file or category sizes. Zero ALWAYS renders as "0 MB",
     * never "Auto".
     */
    fun formatStorageBytes(bytes: Long?): String {
        if (bytes == null || bytes <= 0L) return "0 MB"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatDownloadedVsTotal(downloaded: Long, total: Long): String {
        return when {
            total > 0L -> "${formatBytes(downloaded)} / ${formatBytes(total)}"
            downloaded > 0L -> formatBytes(downloaded)
            else -> "Preparing..."
        }
    }

    private fun shortDimension(fmt: VideoFormat): Int {
        return when {
            fmt.width > 0 && fmt.height > 0 -> minOf(fmt.width, fmt.height)
            else -> fmt.height
        }
    }

    internal fun isInTierBand(size: Int, tierMax: Int): Boolean {
        return when (tierMax) {
            2160 -> size in 1800..3000
            1440 -> size in 1250..1799
            1080 -> size in 800..1249
            720 -> size in 560..799
            480 -> size in 400..559
            360 -> size in 144..399
            else -> false
        }
    }

    private fun hasVideo(fmt: VideoFormat): Boolean {
        val vcodec = fmt.vcodec
        return !vcodec.isNullOrBlank() && vcodec != "none" || fmt.height > 0
    }

    private fun hasAudio(fmt: VideoFormat): Boolean {
        val acodec = fmt.acodec
        return !acodec.isNullOrBlank() && acodec != "none"
    }

    private fun isAudioOnly(fmt: VideoFormat): Boolean {
        return hasAudio(fmt) && (fmt.vcodec == "none" || fmt.height <= 0)
    }

    private fun effectiveSize(fmt: VideoFormat, durationSeconds: Int): Long? {
        if (fmt.fileSize > 0L) return fmt.fileSize
        if (fmt.fileSizeApproximate > 0L) return fmt.fileSizeApproximate
        if (durationSeconds > 0 && fmt.tbr > 0) {
            return ((durationSeconds * fmt.tbr * 1000.0) / 8.0).toLong()
        }
        return null
    }
}
