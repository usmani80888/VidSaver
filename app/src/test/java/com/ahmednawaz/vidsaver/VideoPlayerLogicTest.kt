package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.VideoPlayerLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoPlayerLogicTest {

    @Test
    fun speedOptionsIncludeAllSixRequestedTiers() {
        val labels = VideoPlayerLogic.speedOptions.map { VideoPlayerLogic.formatSpeedLabel(it) }
        assertEquals(listOf("0.5x", "0.75x", "1x", "1.25x", "1.5x", "2x"), labels)
    }

    @Test
    fun resumePositionSavesMidwayAndClearsBefore5sOrAt95Percent() {
        assertFalse(VideoPlayerLogic.shouldSaveResumePosition(2_000L, 60_000L))
        assertTrue(VideoPlayerLogic.shouldSaveResumePosition(15_000L, 60_000L))
        assertFalse(VideoPlayerLogic.shouldSaveResumePosition(57_000L, 60_000L))
        assertFalse(VideoPlayerLogic.shouldSaveResumePosition(60_000L, 60_000L))
        assertFalse(VideoPlayerLogic.shouldSaveResumePosition(10_000L, 0L))

        assertEquals(0L, VideoPlayerLogic.resolveResumePosition(null, 60_000L))
        assertEquals(0L, VideoPlayerLogic.resolveResumePosition(3_000L, 60_000L))
        assertEquals(20_000L, VideoPlayerLogic.resolveResumePosition(20_000L, 60_000L))
        assertEquals(0L, VideoPlayerLogic.resolveResumePosition(58_000L, 60_000L))
    }

    @Test
    fun clampsSeekAndComputesBufferedFractionSafely() {
        assertEquals(0L, VideoPlayerLogic.clampSeek(-5_000L, 60_000L))
        assertEquals(60_000L, VideoPlayerLogic.clampSeek(99_000L, 60_000L))
        assertEquals(0.5f, VideoPlayerLogic.bufferedFraction(30_000L, 60_000L), 0.001f)
        assertEquals(0f, VideoPlayerLogic.bufferedFraction(30_000L, 0L), 0.001f)
    }
}
