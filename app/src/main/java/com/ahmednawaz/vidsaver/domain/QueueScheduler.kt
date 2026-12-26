package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.DefaultQuality
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask

/**
 * Pure-Kotlin FIFO download scheduler enforcing parallel download limits (1/2/3)
 * and Wi-Fi-only rules, plus real-option default quality selection.
 */
object QueueScheduler {

    const val MSG_WAITING_WIFI = "Waiting for Wi-Fi"
    const val MSG_QUEUED_SLOT = "Queued — waiting for free slot"

    /**
     * Returns the task IDs currently in QUEUED state that should start right now,
     * preserving FIFO order (oldest createdAtMillis first).
     */
    fun computeNextTasksToStart(
        tasks: List<DownloadTask>,
        maxParallel: Int,
        wifiOnly: Boolean,
        isOnWifi: Boolean
    ): List<String> {
        if (wifiOnly && !isOnWifi) return emptyList()

        val limit = maxParallel.coerceIn(1, 3)
        val runningCount = tasks.count {
            it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.PROCESSING
        }
        val availableSlots = (limit - runningCount).coerceAtLeast(0)
        if (availableSlots == 0) return emptyList()

        return tasks
            .filter { it.status == DownloadStatus.QUEUED }
            .sortedBy { it.createdAtMillis }
            .take(availableSlots)
            .map { it.id }
    }

    /**
     * Honest status message for a queued task depending on Wi-Fi constraint.
     */
    fun queuedStatusMessage(wifiOnly: Boolean, isOnWifi: Boolean): String {
        return if (wifiOnly && !isOnWifi) MSG_WAITING_WIFI else MSG_QUEUED_SLOT
    }

    /**
     * Picks the preferred DownloadOption ONLY if that real quality exists in the source.
     * Falls back cleanly using the v1.5.2 quick-download priority order.
     */
    fun pickPreferredOption(
        defaultQuality: DefaultQuality,
        videoOptions: List<DownloadOption>,
        audioOptions: List<DownloadOption>
    ): DownloadOption? = pickQuickDownloadOption(defaultQuality, videoOptions, audioOptions)

    /**
     * Selects the auto-format for the floating quick-download button on the video preview:
     * 1. Respects the user's saved default quality if that real option exists in the source.
     * 2. Otherwise chooses the highest REAL video format available in preference order:
     *    2160p/4K -> 1440p/2K -> 1080p -> 720p -> 480p -> 360p -> best remaining real video format.
     * 3. Never invents a quality missing from the source list and never silently downgrades large files.
     * 4. Falls back to audio only when no video option exists.
     */
    fun pickQuickDownloadOption(
        defaultQuality: DefaultQuality,
        videoOptions: List<DownloadOption>,
        audioOptions: List<DownloadOption>
    ): DownloadOption? {
        if (defaultQuality.preferAudioMp3_320) {
            return audioOptions.firstOrNull { it.extension.equals("mp3", true) && it.audioBitrateKbps == 320 }
                ?: audioOptions.firstOrNull()
                ?: pickHighestRealVideoOption(videoOptions)
        }
        val targetHeight = defaultQuality.targetHeight
        if (targetHeight != null) {
            val matched = findOptionInHeightBand(videoOptions, targetHeight)
            if (matched != null) return matched
        }
        return pickHighestRealVideoOption(videoOptions) ?: audioOptions.firstOrNull()
    }

    private val preferredVideoBands = listOf(2160, 1440, 1080, 720, 480, 360)

    private fun pickHighestRealVideoOption(videoOptions: List<DownloadOption>): DownloadOption? {
        if (videoOptions.isEmpty()) return null
        for (bandHeight in preferredVideoBands) {
            val match = findOptionInHeightBand(videoOptions, bandHeight)
            if (match != null) return match
        }
        // Fall back to highest real remaining height, or the first listed original option.
        return videoOptions.maxByOrNull { it.heightTarget ?: 0 } ?: videoOptions.firstOrNull()
    }

    private fun findOptionInHeightBand(videoOptions: List<DownloadOption>, targetHeight: Int): DownloadOption? {
        return videoOptions.firstOrNull { opt ->
            val h = opt.heightTarget ?: return@firstOrNull false
            when (targetHeight) {
                2160 -> h in 1800..4320
                1440 -> h in 1250..1799
                1080 -> h in 800..1249
                720 -> h in 560..799
                480 -> h in 400..559
                360 -> h in 280..399
                else -> h == targetHeight
            }
        }
    }

    /**
     * Formats the compact preview chip next to the quick-download button, e.g. "1080p • 24 MB".
     */
    fun formatQuickChipLabel(option: DownloadOption): String {
        val base = option.qualityTag.ifBlank { option.label }
        val size = option.estimatedSizeBytes?.takeIf { it > 0L }?.let { MediaFormatBuilder.formatBytes(it) }
        return if (!size.isNullOrBlank()) "$base • $size" else base
    }
}
