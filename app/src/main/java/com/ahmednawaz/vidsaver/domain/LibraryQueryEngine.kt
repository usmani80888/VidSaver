package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.LibraryMediaTab
import com.ahmednawaz.vidsaver.model.LibraryPlatformFilter
import com.ahmednawaz.vidsaver.model.LibrarySort
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.MultiSelectSummary
import com.ahmednawaz.vidsaver.model.Platform
import com.ahmednawaz.vidsaver.model.StorageDashboard
import com.ahmednawaz.vidsaver.model.StorageSummary

/**
 * Pure-Kotlin query engine for Library media tabs (All/Videos/Audio/Photos), search,
 * platform filter chips, sort ordering, multi-select summary, Continue Watching, and storage totals.
 */
object LibraryQueryEngine {

    fun filterAndSort(
        items: List<HistoryItem>,
        query: String,
        platformFilter: LibraryPlatformFilter,
        sort: LibrarySort,
        mediaTab: LibraryMediaTab = LibraryMediaTab.ALL,
        excludeIds: Set<String> = emptySet()
    ): List<HistoryItem> {
        val trimmed = query.trim().lowercase()

        val filtered = items.filter { item ->
            val matchesMediaTab = when (mediaTab) {
                LibraryMediaTab.ALL -> true
                LibraryMediaTab.VIDEOS -> item.mediaType == MediaType.VIDEO
                LibraryMediaTab.AUDIO -> item.mediaType == MediaType.AUDIO
                LibraryMediaTab.PHOTOS -> item.mediaType == MediaType.PHOTO
            }
            if (!matchesMediaTab) return@filter false

            // Avoid duplicating Continue Watching videos in the main list below (but still match in search).
            if (trimmed.isEmpty() && excludeIds.isNotEmpty() && item.id in excludeIds) {
                return@filter false
            }

            val matchesPlatform = when (platformFilter) {
                LibraryPlatformFilter.ALL -> true
                LibraryPlatformFilter.FACEBOOK -> item.platform == Platform.FACEBOOK
                LibraryPlatformFilter.YOUTUBE -> item.platform == Platform.YOUTUBE
                LibraryPlatformFilter.INSTAGRAM -> item.platform == Platform.INSTAGRAM
                LibraryPlatformFilter.TIKTOK -> item.platform == Platform.TIKTOK
                LibraryPlatformFilter.PINTEREST -> item.platform == Platform.PINTEREST
                LibraryPlatformFilter.DAILYMOTION -> item.platform == Platform.DAILYMOTION
                LibraryPlatformFilter.X -> item.platform == Platform.X
                LibraryPlatformFilter.AUDIO -> item.mediaType == MediaType.AUDIO
                LibraryPlatformFilter.PHOTOS -> item.mediaType == MediaType.PHOTO
            }
            if (!matchesPlatform) return@filter false

            if (trimmed.isEmpty()) return@filter true
            item.title.lowercase().contains(trimmed) ||
                item.uploader.lowercase().contains(trimmed) ||
                item.platform.displayName.lowercase().contains(trimmed) ||
                item.qualityTag.lowercase().contains(trimmed)
        }

        return when (sort) {
            LibrarySort.NEWEST -> filtered.sortedByDescending { it.timestampMillis }
            LibrarySort.OLDEST -> filtered.sortedBy { it.timestampMillis }
            LibrarySort.LARGEST -> filtered.sortedByDescending { it.sizeBytes }
            LibrarySort.SMALLEST -> filtered.sortedBy { it.sizeBytes }
            LibrarySort.NAME_AZ -> filtered.sortedBy { it.title.lowercase() }
        }
    }

    fun computeStorageSummary(items: List<HistoryItem>, deviceFreeBytes: Long?): StorageSummary {
        var videoCount = 0
        var videoBytes = 0L
        var audioCount = 0
        var audioBytes = 0L
        var photoCount = 0
        var photoBytes = 0L

        items.forEach { item ->
            val size = item.sizeBytes.coerceAtLeast(0L)
            when (item.mediaType) {
                MediaType.AUDIO -> {
                    audioCount++
                    audioBytes += size
                }
                MediaType.PHOTO -> {
                    photoCount++
                    photoBytes += size
                }
                MediaType.VIDEO -> {
                    videoCount++
                    videoBytes += size
                }
            }
        }

        return StorageSummary(
            totalBytes = videoBytes + audioBytes + photoBytes,
            videoCount = videoCount,
            videoBytes = videoBytes,
            audioCount = audioCount,
            audioBytes = audioBytes,
            photoCount = photoCount,
            photoBytes = photoBytes,
            deviceFreeBytes = deviceFreeBytes?.takeIf { it >= 0L }
        )
    }

    fun computeStorageDashboard(items: List<HistoryItem>, deviceFreeBytes: Long?): StorageDashboard {
        val summary = computeStorageSummary(items, deviceFreeBytes)
        val largest = items.sortedByDescending { it.sizeBytes }.take(3)
        var vidSpotCount = 0
        var vidSpotBytes = 0L
        var legacyCount = 0
        var legacyBytes = 0L
        var customCount = 0
        var customBytes = 0L

        items.forEach { item ->
            val sz = item.sizeBytes.coerceAtLeast(0L)
            when (BatchDownloadPlanner.resolveFolderCategory(item.localPath)) {
                "VIDSAVER" -> {
                    legacyCount++
                    legacyBytes += sz
                }
                "VIDSPOT" -> {
                    vidSpotCount++
                    vidSpotBytes += sz
                }
                else -> {
                    customCount++
                    customBytes += sz
                }
            }
        }

        return StorageDashboard(
            summary = summary,
            largestFiles = largest,
            vidSpotCount = vidSpotCount,
            vidSpotBytes = vidSpotBytes,
            legacyVidSaverCount = legacyCount,
            legacyVidSaverBytes = legacyBytes,
            customOrOtherCount = customCount,
            customOrOtherBytes = customBytes
        )
    }

    fun computeMultiSelectSummary(items: List<HistoryItem>, selectedIds: Set<String>): MultiSelectSummary {
        val matched = items.filter { it.id in selectedIds }
        return MultiSelectSummary(
            count = matched.size,
            totalBytes = matched.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        )
    }

    /**
     * Returns only completed videos that have a real saved resume position (> 5s and < 95%).
     */
    fun computeContinueWatching(
        items: List<HistoryItem>,
        resumePositions: Map<String, Long>
    ): List<Pair<HistoryItem, Long>> {
        return items.mapNotNull { item ->
            if (item.mediaType != MediaType.VIDEO) return@mapNotNull null
            val saved = resumePositions[item.mediaUriString] ?: return@mapNotNull null
            val resolved = VideoPlayerLogic.resolveResumePosition(saved, item.durationSeconds * 1000L)
            if (resolved >= VideoPlayerLogic.MIN_RESUME_POSITION_MS) item to resolved else null
        }.sortedByDescending { it.first.timestampMillis }
    }
}
