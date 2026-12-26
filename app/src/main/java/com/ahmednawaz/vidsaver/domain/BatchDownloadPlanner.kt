package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.BatchEntry
import com.ahmednawaz.vidsaver.model.BatchItemStatus
import com.ahmednawaz.vidsaver.model.BatchSummary
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform

/**
 * Pure-Kotlin helper for Batch Download parsing/dedup/summary and Custom Download Folder display logic.
 */
object BatchDownloadPlanner {

    fun parseEntries(rawText: String?): List<BatchEntry> {
        val urls = LinkDetector.extractAllUrls(rawText)
        val seenNormalized = mutableSetOf<String>()
        val results = mutableListOf<BatchEntry>()

        for (rawUrl in urls) {
            val normalized = LinkDetector.normalizeUrl(rawUrl).lowercase().trimEnd('/')
            val platform = LinkDetector.detectPlatform(rawUrl)
            if (platform == Platform.UNKNOWN) {
                results.add(
                    BatchEntry(
                        url = rawUrl,
                        platform = platform,
                        status = BatchItemStatus.FAILED,
                        detail = "Unsupported URL format"
                    )
                )
            } else if (!seenNormalized.add(normalized)) {
                results.add(
                    BatchEntry(
                        url = rawUrl,
                        platform = platform,
                        status = BatchItemStatus.DUPLICATE_SKIPPED,
                        detail = "Duplicate link in this batch"
                    )
                )
            } else {
                results.add(
                    BatchEntry(
                        url = rawUrl,
                        platform = platform,
                        status = BatchItemStatus.PENDING,
                        detail = LinkDetector.detectContentKind(rawUrl, platform)
                    )
                )
            }
        }
        return results
    }

    fun summarize(entries: List<BatchEntry>, isRunning: Boolean): BatchSummary {
        return BatchSummary(
            total = entries.size,
            queuedCount = entries.count { it.status == BatchItemStatus.QUEUED },
            duplicateCount = entries.count { it.status == BatchItemStatus.DUPLICATE_SKIPPED },
            failedCount = entries.count { it.status == BatchItemStatus.FAILED },
            isRunning = isRunning
        )
    }

    /**
     * Human-readable save destination for Settings UI, respecting optional SAF custom folder.
     */
    fun describeDestination(mediaType: MediaType, customFolderLabel: String?): String {
        val cleanLabel = customFolderLabel?.trim()?.takeIf { it.isNotBlank() }
        if (cleanLabel != null) {
            return "$cleanLabel (Custom folder)"
        }
        return when (mediaType) {
            MediaType.VIDEO -> "Movies/VidSpot"
            MediaType.AUDIO -> "Music/VidSpot"
            MediaType.PHOTO -> "Pictures/VidSpot"
        }
    }

    fun resolveFolderCategory(localPath: String): String {
        val lower = localPath.lowercase()
        return when {
            lower.contains("/vidsaver/") || lower.startsWith("movies/vidsaver") ||
                lower.startsWith("music/vidsaver") || lower.startsWith("pictures/vidsaver") -> "VIDSAVER"
            lower.contains("/vidspot/") || lower.startsWith("movies/vidspot") ||
                lower.startsWith("music/vidspot") || lower.startsWith("pictures/vidspot") -> "VIDSPOT"
            else -> "CUSTOM"
        }
    }
}
