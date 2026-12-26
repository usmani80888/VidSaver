package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.LibraryQueryEngine
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.model.AppLanguage
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.LibraryMediaTab
import com.ahmednawaz.vidsaver.model.LibraryPlatformFilter
import com.ahmednawaz.vidsaver.model.LibrarySort
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import com.ahmednawaz.vidsaver.ui.theme.AppStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryFilterTabsV170Test {

    private val items = listOf(
        HistoryItem("v1", "Punjab Vlog", "u1", Platform.INSTAGRAM, MediaType.VIDEO, "1080p", "mp4", 11_000_000L, "c1", "Movies/VidSpot/v1.mp4", null, 3000L, "tales.ofpunjab"),
        HistoryItem("v2", "Cricket Match", "u2", Platform.FACEBOOK, MediaType.VIDEO, "720p", "mp4", 24_000_000L, "c2", "Movies/VidSaver/v2.mp4", null, 4000L, "Sports"),
        HistoryItem("a1", "Acoustic Track", "u3", Platform.YOUTUBE, MediaType.AUDIO, "MP3 320k", "mp3", 4_000_000L, "c3", "Music/VidSpot/a1.mp3", null, 2000L, "Studio"),
        HistoryItem("p1", "Pin Photo", "u4", Platform.PINTEREST, MediaType.PHOTO, "Original", "jpg", 1_500_000L, "c4", "Pictures/VidSpot/p1.jpg", null, 5000L, "Art")
    )

    @Test
    fun formatStorageBytesNeverDisplaysAutoForZeroOrNull() {
        assertEquals("0 MB", MediaFormatBuilder.formatStorageBytes(0L))
        assertEquals("0 MB", MediaFormatBuilder.formatStorageBytes(-50L))
        assertEquals("0 MB", MediaFormatBuilder.formatStorageBytes(null))
        assertEquals("1.0 MB", MediaFormatBuilder.formatStorageBytes(1024L * 1024L))
        assertEquals("512 KB", MediaFormatBuilder.formatStorageBytes(512L * 1024L))
        assertEquals("2.00 GB", MediaFormatBuilder.formatStorageBytes(2L * 1024L * 1024L * 1024L))
        // Pre-download formatBytes still returns Auto ONLY for unknown estimates
        assertEquals("Auto", MediaFormatBuilder.formatBytes(null))
    }

    @Test
    fun allVideosAudioPhotosTotalsReconcileExactly() {
        val s = LibraryQueryEngine.computeStorageSummary(items, deviceFreeBytes = 10_000_000_000L)
        assertEquals(s.videoCount + s.audioCount + s.photoCount, items.size)
        assertEquals(s.videoBytes + s.audioBytes + s.photoBytes, s.totalBytes)
        assertEquals(2, s.videoCount)
        assertEquals(1, s.audioCount)
        assertEquals(1, s.photoCount)
        assertEquals(40_500_000L, s.totalBytes)
    }

    @Test
    fun mediaTabFilterCombinesWithPlatformSearchSortAndContinueWatchingExclusion() {
        val cwExcluded = setOf("v1")
        // ALL hides CW video v1 when search query is blank
        val allNoCw = LibraryQueryEngine.filterAndSort(
            items, "", LibraryPlatformFilter.ALL, LibrarySort.NEWEST, LibraryMediaTab.ALL, cwExcluded
        )
        assertEquals(listOf("p1", "v2", "a1"), allNoCw.map { it.id })

        // Search still finds v1 even when excluded from browse list
        val searchFindsCw = LibraryQueryEngine.filterAndSort(
            items, "punjab", LibraryPlatformFilter.ALL, LibrarySort.NEWEST, LibraryMediaTab.VIDEOS, cwExcluded
        )
        assertEquals(listOf("v1"), searchFindsCw.map { it.id })

        // VIDEOS tab only returns videos
        val videosOnly = LibraryQueryEngine.filterAndSort(
            items, "", LibraryPlatformFilter.ALL, LibrarySort.LARGEST, LibraryMediaTab.VIDEOS
        )
        assertEquals(listOf("v2", "v1"), videosOnly.map { it.id })

        // AUDIO tab only returns audio
        val audioOnly = LibraryQueryEngine.filterAndSort(
            items, "", LibraryPlatformFilter.ALL, LibrarySort.NEWEST, LibraryMediaTab.AUDIO
        )
        assertEquals(listOf("a1"), audioOnly.map { it.id })

        // PHOTOS tab only returns photos
        val photosOnly = LibraryQueryEngine.filterAndSort(
            items, "", LibraryPlatformFilter.ALL, LibrarySort.NEWEST, LibraryMediaTab.PHOTOS
        )
        assertEquals(listOf("p1"), photosOnly.map { it.id })

        // Platform chips no longer mix Audio/Photos
        assertFalse(LibraryPlatformFilter.platformChips.contains(LibraryPlatformFilter.AUDIO))
        assertFalse(LibraryPlatformFilter.platformChips.contains(LibraryPlatformFilter.PHOTOS))
    }

    @Test
    fun englishAndUrduNewV170StringsArePopulatedAndClean() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            val added = listOf(
                s.mediaTabAll, s.mediaTabVideos, s.mediaTabAudio, s.mediaTabPhotos,
                s.freeSpaceLabel, s.playAllLabel, s.searchPlaceholder,
                s.emptyLibraryTitle, s.emptyFilteredTitle,
                s.onlineLabel, s.offlineLabel, s.readyLabel, s.repairLabel
            )
            added.forEach { value ->
                assertTrue("Blank string for $lang", value.isNotBlank())
                assertFalse("Legacy VidSaver leaked: $value", value.contains("VidSaver", ignoreCase = true))
                assertFalse("Internal path leaked: $value", value.contains("/data/user/"))
            }
        }
    }
}
