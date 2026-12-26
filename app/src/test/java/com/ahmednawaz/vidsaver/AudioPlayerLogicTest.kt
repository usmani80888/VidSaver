package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.AudioPlayerLogic
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioPlayerLogicTest {

    private val mp3Track = HistoryItem(
        id = "aud_1",
        title = "Legacy Track",
        sourceUrl = "https://youtu.be/abc",
        platform = Platform.YOUTUBE,
        mediaType = MediaType.AUDIO,
        qualityTag = "MP3 320 kbps",
        extension = "mp3",
        sizeBytes = 6_400_000L,
        mediaUriString = "content://media/external/audio/media/1",
        localPath = "Music/VidSaver/Legacy_Track.mp3",
        thumbnailUrl = null,
        timestampMillis = 1_700_000_000_000L
    )

    private val m4aTrack = HistoryItem(
        id = "aud_2",
        title = "Converted Track",
        sourceUrl = "https://instagram.com/reel/xyz",
        platform = Platform.INSTAGRAM,
        mediaType = MediaType.AUDIO,
        qualityTag = "M4A 192 kbps",
        extension = "m4a",
        sizeBytes = 3_200_000L,
        mediaUriString = "content://media/external/audio/media/2",
        localPath = "Music/VidSpot/Converted_Track.m4a",
        thumbnailUrl = null,
        timestampMillis = 1_700_000_010_000L
    )

    private val videoItem = HistoryItem(
        id = "vid_1",
        title = "Video File",
        sourceUrl = "https://fb.watch/123",
        platform = Platform.FACEBOOK,
        mediaType = MediaType.VIDEO,
        qualityTag = "1080p",
        extension = "mp4",
        sizeBytes = 15_000_000L,
        mediaUriString = "content://media/external/video/media/3",
        localPath = "Movies/VidSpot/Video_File.mp4",
        thumbnailUrl = null,
        timestampMillis = 1_700_000_020_000L
    )

    @Test
    fun opensMp3AndM4aInAppExcludingVideosFromQueue() {
        val state = AudioPlayerLogic.openTrack(listOf(videoItem, mp3Track, m4aTrack), mp3Track)
        assertTrue(state.isFullPlayerVisible)
        assertTrue(state.isPlaying)
        assertEquals(2, state.queue.size)
        assertEquals(0, state.currentIndex)
        assertEquals("aud_1", state.currentItem?.id)
        assertTrue(state.hasNext)
        assertFalse(state.hasPrevious)
        assertEquals("MP3", AudioPlayerLogic.formatBadgeText(mp3Track))
        assertEquals("M4A", AudioPlayerLogic.formatBadgeText(m4aTrack))
    }

    @Test
    fun supportsPlayPauseSeekSkipNextPreviousAndMiniPlayer() {
        var state = AudioPlayerLogic.openTrack(listOf(mp3Track, m4aTrack), mp3Track)
            .copy(durationMs = 120_000L, positionMs = 0L)

        state = AudioPlayerLogic.togglePlayPause(state)
        assertFalse(state.isPlaying)
        state = AudioPlayerLogic.togglePlayPause(state)
        assertTrue(state.isPlaying)

        state = AudioPlayerLogic.seekTo(state, 45_000L)
        assertEquals(45_000L, state.positionMs)
        state = AudioPlayerLogic.skipBy(state, AudioPlayerLogic.SKIP_INTERVAL_MS)
        assertEquals(55_000L, state.positionMs)
        state = AudioPlayerLogic.skipBy(state, -100_000L)
        assertEquals(0L, state.positionMs)

        state = AudioPlayerLogic.minimize(state)
        assertFalse(state.isFullPlayerVisible)
        assertTrue(state.hasActiveTrack)
        state = AudioPlayerLogic.expand(state)
        assertTrue(state.isFullPlayerVisible)

        state = AudioPlayerLogic.nextTrack(state)
        assertEquals("aud_2", state.currentItem?.id)
        assertTrue(state.hasPrevious)

        // Past 3s restarts current track before going back
        state = state.copy(positionMs = 10_000L)
        state = AudioPlayerLogic.previousTrack(state)
        assertEquals("aud_2", state.currentItem?.id)
        assertEquals(0L, state.positionMs)

        state = AudioPlayerLogic.previousTrack(state)
        assertEquals("aud_1", state.currentItem?.id)

        // Mutual pause helper pauses active audio when video starts
        state = AudioPlayerLogic.pause(state)
        assertFalse(state.isPlaying)

        // Close clears active track & stops mini-player
        state = AudioPlayerLogic.close()
        assertFalse(state.hasActiveTrack)
        assertNull(state.currentItem)
    }

    @Test
    fun rejectsMissingUriAndNonAudioWithFriendlyErrorAndFormatsTimestamps() {
        val missing = mp3Track.copy(mediaUriString = "")
        val errState = AudioPlayerLogic.openTrack(listOf(missing), missing)
        assertFalse(errState.hasActiveTrack)
        assertFalse(errState.isFullPlayerVisible)
        assertNotNull(errState.errorMessage)

        val wrongType = AudioPlayerLogic.openTrack(listOf(videoItem), videoItem)
        assertFalse(wrongType.hasActiveTrack)
        assertNotNull(wrongType.errorMessage)

        val ioError = AudioPlayerLogic.withError("Audio file not found.")
        assertFalse(ioError.isPlaying)
        assertFalse(ioError.isFullPlayerVisible)
        assertEquals("Audio file not found.", ioError.errorMessage)

        assertEquals("00:00", AudioPlayerLogic.formatTimestamp(0L))
        assertEquals("01:05", AudioPlayerLogic.formatTimestamp(65_000L))
        assertEquals("1:02:03", AudioPlayerLogic.formatTimestamp(3_723_000L))
    }
}
