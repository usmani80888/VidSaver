package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.DuplicateDetector
import com.ahmednawaz.vidsaver.domain.QueueScheduler
import com.ahmednawaz.vidsaver.model.DefaultQuality
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickDownloadLogicTest {

    private fun videoOpt(id: String, height: Int?, label: String, sizeBytes: Long? = null) = DownloadOption(
        id = id,
        label = label,
        subLabel = label,
        qualityTag = label,
        mediaType = MediaType.VIDEO,
        extension = "mp4",
        estimatedSizeBytes = sizeBytes,
        formatSelector = "best[height<=${height ?: 0}]",
        heightTarget = height
    )

    private val audio320 = DownloadOption(
        id = "mp3_320",
        label = "MP3 320 kbps",
        subLabel = "HQ Audio",
        qualityTag = "MP3 320 kbps",
        mediaType = MediaType.AUDIO,
        extension = "mp3",
        audioBitrateKbps = 320,
        formatSelector = "bestaudio"
    )

    @Test
    fun savedDefaultQualityWinsWhenReallyPresent() {
        val videos = listOf(
            videoOpt("v2160", 2160, "2160p", 150_000_000L),
            videoOpt("v1080", 1080, "1080p", 40_000_000L),
            videoOpt("v720", 720, "720p", 20_000_000L)
        )
        val picked720 = QueueScheduler.pickQuickDownloadOption(DefaultQuality.P720, videos, listOf(audio320))
        assertEquals("v720", picked720?.id)

        val pickedAudio = QueueScheduler.pickQuickDownloadOption(DefaultQuality.AUDIO_MP3_320, videos, listOf(audio320))
        assertEquals("mp3_320", pickedAudio?.id)
    }

    @Test
    fun bestFallbackFollowsStrictRealQualityPriorityOrderAndNeverInventsMissing() {
        val only720And360 = listOf(
            videoOpt("v360", 360, "360p", 5_000_000L),
            videoOpt("v720", 720, "720p", 18_000_000L)
        )
        // Requesting 1080p when source only offers 720p/360p must NOT invent 1080p — picks real 720p.
        val picked = QueueScheduler.pickQuickDownloadOption(DefaultQuality.P1080, only720And360, listOf(audio320))
        assertEquals("v720", picked?.id)

        val allTiers = listOf(
            videoOpt("v360", 360, "360p"),
            videoOpt("v480", 480, "480p"),
            videoOpt("v720", 720, "720p"),
            videoOpt("v1080", 1080, "1080p"),
            videoOpt("v1440", 1440, "1440p"),
            videoOpt("v2160", 2160, "2160p", 500_000_000L)
        )
        // Large 4K file is never silently downgraded when Best is active.
        val best = QueueScheduler.pickQuickDownloadOption(DefaultQuality.BEST, allTiers, listOf(audio320))
        assertEquals("v2160", best?.id)
        assertTrue(QueueScheduler.formatQuickChipLabel(best!!).contains("2160p"))
        assertTrue(QueueScheduler.formatQuickChipLabel(best).contains("MB"))
    }

    @Test
    fun picksLowerOrOriginalVideoAndFormatsChipWithoutFakeSize() {
        val lowOnly = listOf(videoOpt("v240", 240, "240p", null))
        val picked = QueueScheduler.pickQuickDownloadOption(DefaultQuality.BEST, lowOnly, emptyList())
        assertNotNull(picked)
        assertEquals("v240", picked?.id)
        assertEquals("240p", QueueScheduler.formatQuickChipLabel(picked!!))

        assertNull(QueueScheduler.pickQuickDownloadOption(DefaultQuality.BEST, emptyList(), emptyList()))
    }

    @Test
    fun duplicateKeyMatchesDoubleTapSameOptionButNotDifferentQuality() {
        val k1 = DuplicateDetector.buildKey("https://youtu.be/abc123?si=1", MediaType.VIDEO, "1080p", "mp4")
        val k2 = DuplicateDetector.buildKey("https://youtu.be/abc123", MediaType.VIDEO, "1080p", "mp4")
        val k3 = DuplicateDetector.buildKey("https://youtu.be/abc123", MediaType.VIDEO, "720p", "mp4")
        assertEquals(k1, k2)
        assertTrue(k1 != k3)
    }
}
