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
     * Falls back cleanly to the best available real video option.
     */
    fun pickPreferredOption(
        defaultQuality: DefaultQuality,
        videoOptions: List<DownloadOption>,
        audioOptions: List<DownloadOption>
    ): DownloadOption? {
        if (defaultQuality.preferAudioMp3_320) {
            return audioOptions.firstOrNull { it.extension.equals("mp3", true) && it.audioBitrateKbps == 320 }
                ?: audioOptions.firstOrNull()
                ?: videoOptions.firstOrNull()
        }
        val targetHeight = defaultQuality.targetHeight
        if (targetHeight != null) {
            // Exact or closest matching tier whose height is within the target band
            val exact = videoOptions.firstOrNull { opt ->
                val h = opt.heightTarget ?: return@firstOrNull false
                when (targetHeight) {
                    2160 -> h in 1800..3000
                    1440 -> h in 1250..1799
                    1080 -> h in 800..1249
                    720 -> h in 560..799
                    480 -> h in 400..559
                    else -> h == targetHeight
                }
            }
            if (exact != null) return exact
        }
        return videoOptions.firstOrNull() ?: audioOptions.firstOrNull()
    }
}
