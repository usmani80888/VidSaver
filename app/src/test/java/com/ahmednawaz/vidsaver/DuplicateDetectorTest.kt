package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.DuplicateDetector
import com.ahmednawaz.vidsaver.domain.DuplicateMatch
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateDetectorTest {

    private fun videoOption(tag: String, height: Int) = DownloadOption(
        id = "video_$height",
        label = "${height}p",
        subLabel = "HD",
        qualityTag = tag,
        mediaType = MediaType.VIDEO,
        extension = "mp4",
        formatSelector = "best",
        heightTarget = height
    )

    private fun audioOption(tag: String, ext: String = "mp3", bitrate: Int = 320) = DownloadOption(
        id = "audio_${ext}_$bitrate",
        label = tag,
        subLabel = "Audio",
        qualityTag = tag,
        mediaType = MediaType.AUDIO,
        extension = ext,
        formatSelector = "bestaudio",
        audioBitrateKbps = bitrate
    )

    private fun historyItem(url: String, type: MediaType = MediaType.VIDEO, tag: String = "1080p Full HD", ext: String = "mp4") =
        HistoryItem(
            id = "h1",
            title = "tales.ofpunjab Reel",
            sourceUrl = url,
            platform = Platform.INSTAGRAM,
            mediaType = type,
            qualityTag = tag,
            extension = ext,
            sizeBytes = 11_534_336L,
            mediaUriString = "content://media/1",
            localPath = "Movies/VidSaver/reel.mp4",
            thumbnailUrl = null,
            timestampMillis = 1000L,
            uploader = "tales.ofpunjab"
        )

    private fun activeTask(url: String, opt: DownloadOption, status: DownloadStatus = DownloadStatus.DOWNLOADING) =
        DownloadTask(
            id = "t1",
            sourceUrl = url,
            mediaInfo = MediaInfoState(
                sourceUrl = url,
                normalizedUrl = url,
                platform = Platform.INSTAGRAM,
                contentKind = "Instagram Reel",
                isVertical = true,
                resolutionLabel = "1080p",
                title = "Active Reel",
                uploader = "tales.ofpunjab",
                thumbnailUrl = null,
                durationSeconds = 20L,
                previewStreamUrl = null,
                videoOptions = listOf(opt),
                audioOptions = emptyList()
            ),
            option = opt,
            fileName = "Active_Reel.${opt.extension}",
            platform = Platform.INSTAGRAM,
            mediaType = opt.mediaType,
            qualityTag = opt.qualityTag,
            thumbnailUrl = null,
            status = status
        )

    @Test
    fun sameUrlWithTrackingParamsAndSameQualityIsCompletedDuplicate() {
        val history = listOf(historyItem("https://www.instagram.com/reel/Chunk8-jurw/?igsh=abc123"))
        val match = DuplicateDetector.findDuplicate(
            sourceUrl = "https://instagram.com/reels/Chunk8-jurw?utm_source=ig_web_copy_link",
            option = videoOption("1080p Full HD", 1080),
            tasks = emptyList(),
            history = history
        )
        assertTrue(match is DuplicateMatch.CompletedItem)
    }

    @Test
    fun sameUrlDifferentQualityIsNotDuplicate() {
        val history = listOf(historyItem("https://www.instagram.com/reel/Chunk8-jurw/", MediaType.VIDEO, "1080p Full HD"))
        val match = DuplicateDetector.findDuplicate(
            sourceUrl = "https://www.instagram.com/reel/Chunk8-jurw/",
            option = videoOption("720p HD", 720),
            tasks = emptyList(),
            history = history
        )
        assertNull(match)
    }

    @Test
    fun sameUrlAudioVsVideoIsNotDuplicate() {
        val history = listOf(historyItem("https://www.instagram.com/reel/Chunk8-jurw/", MediaType.VIDEO, "1080p Full HD"))
        val match = DuplicateDetector.findDuplicate(
            sourceUrl = "https://www.instagram.com/reel/Chunk8-jurw/",
            option = audioOption("MP3 320k", "mp3", 320),
            tasks = emptyList(),
            history = history
        )
        assertNull(match)
    }

    @Test
    fun sameUrlActiveOrPausedTaskIsDetectedAsActiveDuplicate() {
        val opt = videoOption("720p HD", 720)
        val tasks = listOf(activeTask("https://www.instagram.com/reel/XYZ123/", opt, DownloadStatus.PAUSED))
        val match = DuplicateDetector.findDuplicate(
            sourceUrl = "https://www.instagram.com/reel/XYZ123/?igsh=zzz",
            option = opt,
            tasks = tasks,
            history = emptyList()
        )
        assertTrue(match is DuplicateMatch.ActiveTask)
    }
}
