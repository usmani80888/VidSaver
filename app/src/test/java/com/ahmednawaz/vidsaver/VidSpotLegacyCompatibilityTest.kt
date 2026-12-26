package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.DuplicateDetector
import com.ahmednawaz.vidsaver.domain.DuplicateMatch
import com.ahmednawaz.vidsaver.domain.LibraryQueryEngine
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.LibraryPlatformFilter
import com.ahmednawaz.vidsaver.model.LibrarySort
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VidSpotLegacyCompatibilityTest {

    private val legacyVideo = HistoryItem(
        id = "legacy_vid_1",
        title = "Punjab Sunset Reel",
        uploader = "tales.ofpunjab",
        platform = Platform.INSTAGRAM,
        sourceUrl = "https://www.instagram.com/reel/Clegacy123/?igsh=TRACKING",
        mediaType = MediaType.VIDEO,
        qualityTag = "1080p",
        extension = "mp4",
        sizeBytes = 11_000_000L,
        mediaUriString = "content://media/external/video/media/101",
        localPath = "Movies/VidSaver/Punjab_Sunset_Reel.mp4",
        thumbnailUrl = null,
        timestampMillis = 1_700_000_000_000L
    )

    private val legacyAudio = HistoryItem(
        id = "legacy_aud_1",
        title = "Acoustic Session",
        uploader = "artist",
        platform = Platform.YOUTUBE,
        sourceUrl = "https://youtu.be/dQw4w9WgXcQ?si=OLDTRACK",
        mediaType = MediaType.AUDIO,
        qualityTag = "MP3 320 kbps",
        extension = "mp3",
        sizeBytes = 5_200_000L,
        mediaUriString = "content://media/external/audio/media/202",
        localPath = "Music/VidSaver/Acoustic_Session.mp3",
        thumbnailUrl = null,
        timestampMillis = 1_700_000_010_000L
    )

    private val newVidSpotPhoto = HistoryItem(
        id = "new_photo_1",
        title = "Mountain Pin",
        uploader = "explorer",
        platform = Platform.PINTEREST,
        sourceUrl = "https://www.pinterest.com/pin/987654321/",
        mediaType = MediaType.PHOTO,
        qualityTag = "Original Photo",
        extension = "jpg",
        sizeBytes = 950_000L,
        mediaUriString = "content://media/external/images/media/303",
        localPath = "Pictures/VidSpot/Mountain_Pin.jpg",
        thumbnailUrl = null,
        timestampMillis = 1_700_000_020_000L
    )

    @Test
    fun legacyVidSaverItemsRemainVisibleInLibraryAndStorageSummary() {
        val combined = listOf(legacyVideo, legacyAudio, newVidSpotPhoto)
        val all = LibraryQueryEngine.filterAndSort(combined, "", LibraryPlatformFilter.ALL, LibrarySort.NEWEST)
        assertEquals(3, all.size)
        assertTrue(all.any { it.localPath.contains("Movies/VidSaver") })
        assertTrue(all.any { it.localPath.contains("Music/VidSaver") })
        assertTrue(all.any { it.localPath.contains("Pictures/VidSpot") })

        val summary = LibraryQueryEngine.computeStorageSummary(combined, deviceFreeBytes = 20_000_000_000L)
        assertEquals(17_150_000L, summary.totalBytes)
        assertEquals(1, summary.videoCount)
        assertEquals(1, summary.audioCount)
        assertEquals(1, summary.photoCount)
    }

    @Test
    fun duplicateDetectorMatchesLegacyVidSaverHistoryAcrossTrackingParams() {
        val sameVideoOption = DownloadOption(
            id = "v1080",
            label = "1080p MP4",
            subLabel = "Full HD",
            mediaType = MediaType.VIDEO,
            qualityTag = "1080p",
            extension = "mp4",
            formatSelector = "bestvideo[height<=1080]+bestaudio/best"
        )
        val match = DuplicateDetector.findDuplicate(
            sourceUrl = "https://instagram.com/reel/Clegacy123/?utm_source=ig_web_copy_link",
            option = sameVideoOption,
            tasks = emptyList(),
            history = listOf(legacyVideo, legacyAudio)
        )
        assertNotNull("Expected duplicate match against legacy VidSaver video", match)
        assertTrue(match is DuplicateMatch.CompletedItem)

        val differentQualityOption = sameVideoOption.copy(id = "v720", label = "720p MP4", qualityTag = "720p")
        val noMatch = DuplicateDetector.findDuplicate(
            sourceUrl = "https://www.instagram.com/reel/Clegacy123/",
            option = differentQualityOption,
            tasks = emptyList(),
            history = listOf(legacyVideo)
        )
        assertNull("Different quality must not be flagged as duplicate", noMatch)
    }
}
