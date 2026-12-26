package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.LibraryQueryEngine
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryProTest {

    private val legacyVid = HistoryItem(
        id = "v1", title = "Legacy Reel", sourceUrl = "https://ig/1", platform = Platform.INSTAGRAM,
        mediaType = MediaType.VIDEO, qualityTag = "1080p", extension = "mp4", sizeBytes = 10_000_000L,
        mediaUriString = "content://v/1", localPath = "Movies/VidSaver/legacy.mp4",
        thumbnailUrl = null, timestampMillis = 1000L, durationSeconds = 60L
    )
    private val newVid = HistoryItem(
        id = "v2", title = "New 4K Clip", sourceUrl = "https://yt/2", platform = Platform.YOUTUBE,
        mediaType = MediaType.VIDEO, qualityTag = "2160p", extension = "mp4", sizeBytes = 50_000_000L,
        mediaUriString = "content://v/2", localPath = "Movies/VidSpot/new.mp4",
        thumbnailUrl = null, timestampMillis = 2000L, durationSeconds = 120L
    )
    private val customAudio = HistoryItem(
        id = "a1", title = "SD Song", sourceUrl = "https://yt/3", platform = Platform.YOUTUBE,
        mediaType = MediaType.AUDIO, qualityTag = "MP3 320k", extension = "mp3", sizeBytes = 5_000_000L,
        mediaUriString = "content://a/1", localPath = "SDCard/VidAudio/song.mp3",
        thumbnailUrl = null, timestampMillis = 3000L
    )
    private val photo = HistoryItem(
        id = "p1", title = "Pin Image", sourceUrl = "https://pin/4", platform = Platform.PINTEREST,
        mediaType = MediaType.PHOTO, qualityTag = "Original", extension = "jpg", sizeBytes = 2_000_000L,
        mediaUriString = "content://p/1", localPath = "Pictures/VidSpot/pin.jpg",
        thumbnailUrl = null, timestampMillis = 4000L
    )

    @Test
    fun storageDashboardComputesTotalsLargestFilesAndFolderBreakdown() {
        val dash = LibraryQueryEngine.computeStorageDashboard(
            listOf(legacyVid, newVid, customAudio, photo),
            deviceFreeBytes = 25_000_000_000L
        )
        assertEquals(67_000_000L, dash.summary.totalBytes)
        assertEquals(2, dash.summary.videoCount)
        assertEquals(1, dash.summary.audioCount)
        assertEquals(1, dash.summary.photoCount)
        assertEquals(listOf("v2", "v1", "a1"), dash.largestFiles.map { it.id })
        assertEquals(1, dash.legacyVidSaverCount)
        assertEquals(10_000_000L, dash.legacyVidSaverBytes)
        assertEquals(2, dash.vidSpotCount)
        assertEquals(52_000_000L, dash.vidSpotBytes)
        assertEquals(1, dash.customOrOtherCount)
        assertEquals(5_000_000L, dash.customOrOtherBytes)
    }

    @Test
    fun multiSelectSummaryAndContinueWatchingFilterAccurately() {
        val sel = LibraryQueryEngine.computeMultiSelectSummary(
            listOf(legacyVid, newVid, customAudio),
            setOf("v1", "a1")
        )
        assertEquals(2, sel.count)
        assertEquals(15_000_000L, sel.totalBytes)

        val cw = LibraryQueryEngine.computeContinueWatching(
            listOf(legacyVid, newVid, customAudio),
            mapOf(
                "content://v/1" to 25_000L,   // valid resume
                "content://v/2" to 118_000L,  // >=95% watched -> excluded
                "content://a/1" to 15_000L    // audio -> excluded
            )
        )
        assertEquals(1, cw.size)
        assertEquals("v1", cw.first().first.id)
        assertTrue(cw.first().second == 25_000L)
    }
}
