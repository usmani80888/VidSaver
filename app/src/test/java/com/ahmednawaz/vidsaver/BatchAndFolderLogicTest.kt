package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.BatchDownloadPlanner
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.model.BatchItemStatus
import com.ahmednawaz.vidsaver.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Test

class BatchAndFolderLogicTest {

    @Test
    fun extractsMultipleUrlsFromCaptionsDetectsDuplicatesAndSummarizes() {
        val raw = """
            Check this reel https://www.instagram.com/reel/Cxyz123/?igsh=TRACK
            Same reel again https://instagram.com/reel/Cxyz123/?utm_source=copy
            And TikTok https://vm.tiktok.com/ZM6abc123/
            Also FB https://fb.watch/abc123/
        """.trimIndent()

        val extracted = LinkDetector.extractAllUrls(raw)
        assertEquals(4, extracted.size)

        val entries = BatchDownloadPlanner.parseEntries(raw)
        assertEquals(4, entries.size)
        assertEquals(BatchItemStatus.PENDING, entries[0].status)
        assertEquals(BatchItemStatus.DUPLICATE_SKIPPED, entries[1].status)
        assertEquals(BatchItemStatus.PENDING, entries[2].status)
        assertEquals(BatchItemStatus.PENDING, entries[3].status)

        val summary = BatchDownloadPlanner.summarize(
            entries.mapIndexed { idx, e ->
                when (idx) {
                    0 -> e.copy(status = BatchItemStatus.QUEUED)
                    2 -> e.copy(status = BatchItemStatus.FAILED, detail = "Login Required")
                    else -> e
                }
            },
            isRunning = false
        )
        assertEquals(4, summary.total)
        assertEquals(1, summary.queuedCount)
        assertEquals(1, summary.duplicateCount)
        assertEquals(1, summary.failedCount)
    }

    @Test
    fun customFolderDisplayFallsBackToDefaultVidSpotFolders() {
        assertEquals("Movies/VidSpot", BatchDownloadPlanner.describeDestination(MediaType.VIDEO, null))
        assertEquals("Music/VidSpot", BatchDownloadPlanner.describeDestination(MediaType.AUDIO, ""))
        assertEquals("Pictures/VidSpot", BatchDownloadPlanner.describeDestination(MediaType.PHOTO, "   "))
        assertEquals("SDCard/MyVideos (Custom folder)", BatchDownloadPlanner.describeDestination(MediaType.VIDEO, "SDCard/MyVideos"))
        assertEquals("VIDSAVER", BatchDownloadPlanner.resolveFolderCategory("Movies/VidSaver/old.mp4"))
        assertEquals("VIDSPOT", BatchDownloadPlanner.resolveFolderCategory("Music/VidSpot/new.mp3"))
        assertEquals("CUSTOM", BatchDownloadPlanner.resolveFolderCategory("SDCard/Downloads/clip.mp4"))
    }
}
