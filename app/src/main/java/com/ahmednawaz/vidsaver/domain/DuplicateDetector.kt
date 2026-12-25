package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType

sealed class DuplicateMatch {
    data class ActiveTask(val task: DownloadTask) : DuplicateMatch()
    data class CompletedItem(val item: HistoryItem) : DuplicateMatch()
}

/**
 * Pure-Kotlin duplicate detection based on canonical normalized URL + media type + quality key.
 * Same URL with a different resolution or audio-vs-video is NOT treated as a duplicate.
 */
object DuplicateDetector {

    fun buildKey(sourceUrl: String, mediaType: MediaType, qualityTag: String, extension: String = ""): String {
        val normalizedUrl = LinkDetector.normalizeUrl(sourceUrl)
            .trim()
            .trimEnd('/')
            .lowercase()
        val normalizedQuality = normalizeQualityKey(mediaType, qualityTag, extension)
        return "$normalizedUrl|${mediaType.name}|$normalizedQuality"
    }

    fun normalizeQualityKey(mediaType: MediaType, qualityTag: String, extension: String = ""): String {
        val tag = qualityTag.trim().lowercase()
        val ext = extension.trim().lowercase()
        if (mediaType == MediaType.PHOTO) {
            return ext.ifBlank { "photo" }
        }
        if (mediaType == MediaType.AUDIO) {
            return when {
                "320" in tag -> "mp3_320"
                "192" in tag -> "mp3_192"
                "m4a" in tag || ext == "m4a" -> "m4a"
                else -> tag.replace(Regex("\\s+"), "_")
            }
        }
        val heightMatch = Regex("(\\d{3,4})p").find(tag)
        if (heightMatch != null) {
            return "${heightMatch.groupValues[1]}p"
        }
        return tag.replace(Regex("\\s+"), "_").ifBlank { ext.ifBlank { "default" } }
    }

    fun findDuplicate(
        sourceUrl: String,
        option: DownloadOption,
        tasks: List<DownloadTask>,
        history: List<HistoryItem>
    ): DuplicateMatch? {
        val targetKey = buildKey(sourceUrl, option.mediaType, option.qualityTag, option.extension)

        // Check active, queued, processing, or paused tasks first
        val matchingTask = tasks.firstOrNull { task ->
            val eligible = task.status == DownloadStatus.QUEUED ||
                task.status == DownloadStatus.DOWNLOADING ||
                task.status == DownloadStatus.PROCESSING ||
                task.status == DownloadStatus.PAUSED
            eligible && buildKey(
                task.mediaInfo.normalizedUrl.ifBlank { task.sourceUrl },
                task.mediaType,
                task.qualityTag,
                task.option.extension
            ) == targetKey
        }
        if (matchingTask != null) {
            return DuplicateMatch.ActiveTask(matchingTask)
        }

        // Check completed Library history items (works retroactively on existing items)
        val matchingHistory = history.firstOrNull { item ->
            buildKey(item.sourceUrl, item.mediaType, item.qualityTag, item.extension) == targetKey
        }
        if (matchingHistory != null) {
            return DuplicateMatch.CompletedItem(matchingHistory)
        }

        return null
    }
}
