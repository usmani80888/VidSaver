package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.AudioPlayerLogic
import com.ahmednawaz.vidsaver.domain.RepeatMode
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AudioPlayerProTest {

    private fun audio(id: String, title: String) = HistoryItem(
        id = id,
        title = title,
        sourceUrl = "https://youtu.be/$id",
        platform = Platform.YOUTUBE,
        mediaType = MediaType.AUDIO,
        qualityTag = "MP3 320k",
        extension = "mp3",
        sizeBytes = 4_000_000L,
        mediaUriString = "content://media/audio/$id",
        localPath = "Music/VidSpot/$id.mp3",
        thumbnailUrl = null,
        timestampMillis = 1_700_000_000_000L
    )

    private val tracks = listOf(audio("1", "One"), audio("2", "Two"), audio("3", "Three"))

    @Test
    fun playAllShuffleAndRepeatModesWorkAccurately() {
        var state = AudioPlayerLogic.playAll(tracks, shuffle = false)
        assertEquals(3, state.queue.size)
        assertEquals("1", state.currentItem?.id)

        // Shuffle keeps current track at index 0 and retains all tracks
        state = AudioPlayerLogic.toggleShuffle(state, Random(42))
        assertTrue(state.isShuffled)
        assertEquals("1", state.currentItem?.id)
        assertEquals(setOf("1", "2", "3"), state.queue.map { it.id }.toSet())

        // Repeat cycle OFF -> ALL -> ONE -> OFF
        assertEquals(RepeatMode.OFF, state.repeatMode)
        state = AudioPlayerLogic.cycleRepeatMode(state)
        assertEquals(RepeatMode.ALL, state.repeatMode)
        state = AudioPlayerLogic.cycleRepeatMode(state)
        assertEquals(RepeatMode.ONE, state.repeatMode)
        assertEquals(state.currentIndex, AudioPlayerLogic.nextTrack(state, fromAutoEnd = true).currentIndex)
        state = AudioPlayerLogic.cycleRepeatMode(state)
        assertEquals(RepeatMode.OFF, state.repeatMode)

        // Repeat ALL wraps from last track to first
        state = state.copy(repeatMode = RepeatMode.ALL, currentIndex = 2)
        val wrappedNext = AudioPlayerLogic.nextTrack(state, fromAutoEnd = true)
        assertEquals(0, wrappedNext.currentIndex)
        assertTrue(wrappedNext.isPlaying)

        val wrappedPrev = AudioPlayerLogic.previousTrack(wrappedNext.copy(positionMs = 0L))
        assertEquals(2, wrappedPrev.currentIndex)
    }

    @Test
    fun speedAndSleepTimerTickDownAndPauseAtZero() {
        var state = AudioPlayerLogic.playAll(tracks)
        state = AudioPlayerLogic.setPlaybackSpeed(state, 1.5f)
        assertEquals(1.5f, state.playbackSpeed, 0.001f)

        state = AudioPlayerLogic.setSleepTimerMinutes(state, 1)
        assertEquals(60, state.sleepTimerRemainingSec)
        assertEquals("01:00", AudioPlayerLogic.formatSleepCountdown(state.sleepTimerRemainingSec))

        val (tick1, pause1) = AudioPlayerLogic.tickSleepTimer(state)
        assertEquals(59, tick1.sleepTimerRemainingSec)
        assertFalse(pause1)

        val (expired, pause2) = AudioPlayerLogic.tickSleepTimer(state.copy(sleepTimerRemainingSec = 1))
        assertEquals(0, expired.sleepTimerRemainingSec)
        assertFalse(expired.isPlaying)
        assertTrue(pause2)
    }
}
