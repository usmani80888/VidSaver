package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadManagerStateTest {

    private fun sampleTask(id: String, status: DownloadStatus, platform: Platform = Platform.INSTAGRAM): DownloadTask {
        val option = DownloadOption(
            id = "opt_$id",
            label = "720p HD",
            subLabel = "MP4",
            qualityTag = "720p",
            mediaType = MediaType.VIDEO,
            extension = "mp4",
            estimatedSizeBytes = 18_000_000L,
            formatSelector = "best"
        )
        val info = MediaInfoState(
            sourceUrl = "https://www.instagram.com/reel/Chunk8-jurw/",
            platform = platform,
            contentKind = "Instagram Reel",
            isVertical = true,
            resolutionLabel = "720x1280",
            title = "Sample Reel $id",
            uploader = "creator",
            thumbnailUrl = null,
            durationSeconds = 15L,
            previewStreamUrl = null,
            videoOptions = listOf(option),
            audioOptions = emptyList()
        )
        return DownloadTask(
            id = id,
            sourceUrl = info.sourceUrl,
            mediaInfo = info,
            option = option,
            fileName = "Sample_Reel_$id.mp4",
            platform = platform,
            mediaType = MediaType.VIDEO,
            qualityTag = "720p",
            thumbnailUrl = null,
            status = status
        )
    }

    @Test
    fun activeBadgeCountIncludesOnlyLiveTransfers() {
        val tasks = listOf(
            sampleTask("1", DownloadStatus.QUEUED),
            sampleTask("2", DownloadStatus.DOWNLOADING),
            sampleTask("3", DownloadStatus.PROCESSING),
            sampleTask("4", DownloadStatus.PAUSED),
            sampleTask("5", DownloadStatus.FAILED),
            sampleTask("6", DownloadStatus.COMPLETED),
            sampleTask("7", DownloadStatus.CANCELLED)
        )
        val activeCount = tasks.count { it.status.isActiveTransfer }
        assertEquals(3, activeCount)
    }

    @Test
    fun librarySectionsPartitionActivePausedAndFailedIndependently() {
        val tasks = listOf(
            sampleTask("1", DownloadStatus.DOWNLOADING),
            sampleTask("2", DownloadStatus.PAUSED),
            sampleTask("3", DownloadStatus.FAILED),
            sampleTask("4", DownloadStatus.PROCESSING)
        )
        val downloadingSection = tasks.filter { it.status.isInDownloadingSection }
        val failedSection = tasks.filter { it.status == DownloadStatus.FAILED }

        assertEquals(listOf("1", "2", "4"), downloadingSection.map { it.id })
        assertEquals(listOf("3"), failedSection.map { it.id })
    }

    @Test
    fun processRestartRestoresInterruptedDownloadsAsPausedAndDropsFinished() {
        assertEquals(DownloadStatus.PAUSED, DownloadStatus.DOWNLOADING.restoredAfterProcessRestart())
        assertEquals(DownloadStatus.PAUSED, DownloadStatus.PROCESSING.restoredAfterProcessRestart())
        assertEquals(DownloadStatus.PAUSED, DownloadStatus.QUEUED.restoredAfterProcessRestart())
        assertEquals(DownloadStatus.PAUSED, DownloadStatus.PAUSED.restoredAfterProcessRestart())
        assertEquals(DownloadStatus.FAILED, DownloadStatus.FAILED.restoredAfterProcessRestart())
        assertNull(DownloadStatus.COMPLETED.restoredAfterProcessRestart())
        assertNull(DownloadStatus.CANCELLED.restoredAfterProcessRestart())
    }

    @Test
    fun badgeClearsToZeroWhenOnlyPausedOrFailedRemain() {
        val tasks = listOf(
            sampleTask("1", DownloadStatus.PAUSED),
            sampleTask("2", DownloadStatus.FAILED)
        )
        assertEquals(0, tasks.count { it.status.isActiveTransfer })
        assertTrue(tasks.any { it.status.isInDownloadingSection })
        assertFalse(tasks.any { it.status == DownloadStatus.COMPLETED })
    }

    @Test
    fun failedInstagramErrorsDoNotFalselyLabelAsPrivate() {
        val rateLimited = InstagramEmbedExtractor.classifyError("HTTP Error 429: Too Many Requests", Platform.INSTAGRAM)
        assertTrue(rateLimited is MediaError.RateLimited)

        val loginRequired = InstagramEmbedExtractor.classifyError("Please log in to continue", Platform.INSTAGRAM)
        assertTrue(loginRequired is MediaError.LoginRequired)

        val networkErr = InstagramEmbedExtractor.classifyError("Unable to resolve host www.instagram.com", Platform.INSTAGRAM)
        assertTrue(networkErr is MediaError.NetworkError)

        val privateAccount = InstagramEmbedExtractor.classifyError("This account is private", Platform.INSTAGRAM)
        assertTrue(privateAccount is MediaError.PrivateAccount)
    }
}
