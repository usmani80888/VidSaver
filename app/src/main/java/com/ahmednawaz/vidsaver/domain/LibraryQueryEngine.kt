package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.LibraryPlatformFilter
import com.ahmednawaz.vidsaver.model.LibrarySort
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import com.ahmednawaz.vidsaver.model.StorageSummary

/**
 * Pure-Kotlin query engine for Library search, platform filter chips, sort ordering,
 * and real storage summary calculations.
 */
object LibraryQueryEngine {

    fun filterAndSort(
        items: List<HistoryItem>,
        query: String,
        platformFilter: LibraryPlatformFilter,
        sort: LibrarySort
    ): List<HistoryItem> {
        val trimmed = query.trim().lowercase()

        val filtered = items.filter { item ->
            val matchesPlatform = when (platformFilter) {
                LibraryPlatformFilter.ALL -> true
                LibraryPlatformFilter.FACEBOOK -> item.platform == Platform.FACEBOOK
                LibraryPlatformFilter.YOUTUBE -> item.platform == Platform.YOUTUBE
                LibraryPlatformFilter.INSTAGRAM -> item.platform == Platform.INSTAGRAM
                LibraryPlatformFilter.TIKTOK -> item.platform == Platform.TIKTOK
                LibraryPlatformFilter.AUDIO -> item.mediaType == MediaType.AUDIO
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

        items.forEach { item ->
            val size = item.sizeBytes.coerceAtLeast(0L)
            if (item.mediaType == MediaType.AUDIO) {
                audioCount++
                audioBytes += size
            } else {
                videoCount++
                videoBytes += size
            }
        }

        return StorageSummary(
            totalBytes = videoBytes + audioBytes,
            videoCount = videoCount,
            videoBytes = videoBytes,
            audioCount = audioCount,
            audioBytes = audioBytes,
            deviceFreeBytes = deviceFreeBytes?.takeIf { it >= 0L }
        )
    }
}
