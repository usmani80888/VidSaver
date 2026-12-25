package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.LibraryQueryEngine
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.LibraryPlatformFilter
import com.ahmednawaz.vidsaver.model.LibrarySort
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryQueryEngineTest {

    private val items = listOf(
        HistoryItem("1", "Punjab Vlog", "u1", Platform.INSTAGRAM, MediaType.VIDEO, "1080p", "mp4", 11_000_000L, "c1", "p1", null, 3000L, "tales.ofpunjab"),
        HistoryItem("2", "Acoustic Song", "u2", Platform.YOUTUBE, MediaType.AUDIO, "MP3 320k", "mp3", 4_000_000L, "c2", "p2", null, 2000L, "StudioX"),
        HistoryItem("3", "Cricket Highlights", "u3", Platform.FACEBOOK, MediaType.VIDEO, "720p", "mp4", 25_000_000L, "c3", "p3", null, 4000L, "SportsHub"),
        HistoryItem("4", "Dance Clip", "u4", Platform.TIKTOK, MediaType.VIDEO, "720p", "mp4", 2_500_000L, "c4", "p4", null, 1000L, "Clipper")
    )

    @Test
    fun searchFiltersByTitleUploaderAndPlatform() {
        assertEquals(listOf("1"), LibraryQueryEngine.filterAndSort(items, "ofpunjab", LibraryPlatformFilter.ALL, LibrarySort.NEWEST).map { it.id })
        assertEquals(listOf("3"), LibraryQueryEngine.filterAndSort(items, "facebook", LibraryPlatformFilter.ALL, LibrarySort.NEWEST).map { it.id })
        assertEquals(listOf("2"), LibraryQueryEngine.filterAndSort(items, "acoustic", LibraryPlatformFilter.ALL, LibrarySort.NEWEST).map { it.id })
    }

    @Test
    fun sortOrdersMatchAllFiveModes() {
        assertEquals(listOf("3", "1", "2", "4"), LibraryQueryEngine.filterAndSort(items, "", LibraryPlatformFilter.ALL, LibrarySort.NEWEST).map { it.id })
        assertEquals(listOf("4", "2", "1", "3"), LibraryQueryEngine.filterAndSort(items, "", LibraryPlatformFilter.ALL, LibrarySort.OLDEST).map { it.id })
        assertEquals(listOf("3", "1", "2", "4"), LibraryQueryEngine.filterAndSort(items, "", LibraryPlatformFilter.ALL, LibrarySort.LARGEST).map { it.id })
        assertEquals(listOf("4", "2", "1", "3"), LibraryQueryEngine.filterAndSort(items, "", LibraryPlatformFilter.ALL, LibrarySort.SMALLEST).map { it.id })
        assertEquals(listOf("2", "3", "4", "1"), LibraryQueryEngine.filterAndSort(items, "", LibraryPlatformFilter.ALL, LibrarySort.NAME_AZ).map { it.id })
    }

    @Test
    fun platformAndAudioFilterChipsWorkAccurately() {
        assertEquals(listOf("1"), LibraryQueryEngine.filterAndSort(items, "", LibraryPlatformFilter.INSTAGRAM, LibrarySort.NEWEST).map { it.id })
        assertEquals(listOf("2"), LibraryQueryEngine.filterAndSort(items, "", LibraryPlatformFilter.AUDIO, LibrarySort.NEWEST).map { it.id })
        assertEquals(listOf("4"), LibraryQueryEngine.filterAndSort(items, "", LibraryPlatformFilter.TIKTOK, LibrarySort.NEWEST).map { it.id })
    }

    @Test
    fun storageSummaryCalculatesRealTotals() {
        val summary = LibraryQueryEngine.computeStorageSummary(items, deviceFreeBytes = 12_000_000_000L)
        assertEquals(42_500_000L, summary.totalBytes)
        assertEquals(3, summary.videoCount)
        assertEquals(38_500_000L, summary.videoBytes)
        assertEquals(1, summary.audioCount)
        assertEquals(4_000_000L, summary.audioBytes)
        assertEquals(12_000_000_000L, summary.deviceFreeBytes)
    }
}
