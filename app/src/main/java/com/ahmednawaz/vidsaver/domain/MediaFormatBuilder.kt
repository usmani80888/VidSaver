package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.MediaType
import com.yausername.youtubedl_android.mapper.VideoFormat
import com.yausername.youtubedl_android.mapper.VideoInfo
import java.util.Locale

object MediaFormatBuilder {

    private val videoTiers = listOf(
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
     * Falls back to a single "Best Available" option if the extractor does not report dimensions.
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
            return videoTiers.map { tier ->
                DownloadOption(
                    id = "video_${tier.maxHeight}",
                    label = tier.label,
                    subLabel = tier.subLabel,
                    qualityTag = tier.qualityTag,
                    mediaType = MediaType.VIDEO,
                    extension = "mp4",
                    estimatedSizeBytes = null,
                    formatSelector = buildVideoSelector(tier.maxHeight),
                    heightTarget = tier.maxHeight,
                    isAvailableExact = true
                )
            }
        }

        // Only emit tiers that have an actual matching format band in the source media
        val availableTiers = videoTiers.mapNotNull { tier ->
            val bandFormats = videoFormats.filter { fmt ->
                val shortSide = shortDimension(fmt)
                shortSide > 0 && isInTierBand(shortSide, tier.maxHeight)
            }
            if (bandFormats.isEmpty()) return@mapNotNull null

            val bestCandidate = bandFormats
                .sortedWith(
                    compareByDescending<VideoFormat> { it.ext.equals("mp4", true) }
                        .thenByDescending { shortDimension(it) }
                        .thenByDescending { it.tbr }
                )
                .first()

            val estimatedBytes = run {
                val vSize = effectiveSize(bestCandidate, durationSec)
                when {
                    vSize == null -> null
                    hasAudio(bestCandidate) -> vSize
                    bestAudioSize != null -> vSize + bestAudioSize
                    else -> vSize
                }
            }

            val exactDim = shortDimension(bestCandidate)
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

        // Single fallback when formats exist (e.g., Instagram/Facebook single stream) with unusual/unknown dimensions
        val bestSingle = videoFormats.sortedByDescending { it.tbr }.first()
        val dim = shortDimension(bestSingle)
        val label = if (dim > 0) "${dim}p" else "Original HD"
        val size = effectiveSize(bestSingle, durationSec)?.let { v ->
            if (!hasAudio(bestSingle) && bestAudioSize != null) v + bestAudioSize else v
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

    private fun isInTierBand(size: Int, tierMax: Int): Boolean {
        return when (tierMax) {
            1080 -> size in 800..2200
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
