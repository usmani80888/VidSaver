package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType
import kotlin.random.Random

enum class RepeatMode {
    OFF,
    ALL,
    ONE;

    fun next(): RepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

/**
 * Pure-Kotlin state for VidSpot's upgraded Audio Player Pro + Playlist + Sleep Timer.
 * Keeps playback transitions, shuffle, repeat modes, sleep timer, and mutual pause unit-testable.
 */
data class AudioPlayerState(
    val queue: List<HistoryItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isFullPlayerVisible: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val isShuffled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepTimerRemainingSec: Int = 0,
    val errorMessage: String? = null
) {
    val currentItem: HistoryItem?
        get() = queue.getOrNull(currentIndex)

    val hasActiveTrack: Boolean
        get() = currentItem != null

    val hasPrevious: Boolean
        get() = queue.size > 1 && (currentIndex > 0 || repeatMode == RepeatMode.ALL)

    val hasNext: Boolean
        get() = when {
            queue.isEmpty() -> false
            queue.size == 1 -> repeatMode == RepeatMode.ALL || repeatMode == RepeatMode.ONE
            else -> currentIndex < queue.lastIndex || repeatMode == RepeatMode.ALL || repeatMode == RepeatMode.ONE
        }

    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

object AudioPlayerLogic {

    const val SKIP_INTERVAL_MS = 10_000L
    val speedOptions: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val sleepTimerMinutesOptions: List<Int> = listOf(0, 10, 20, 30, 60)

    fun buildQueue(history: List<HistoryItem>, target: HistoryItem): Pair<List<HistoryItem>, Int> {
        val audioItems = history.filter { it.mediaType == MediaType.AUDIO }
        val existingIdx = audioItems.indexOfFirst { it.id == target.id || it.mediaUriString == target.mediaUriString }
        return if (existingIdx >= 0) {
            audioItems to existingIdx
        } else {
            (listOf(target) + audioItems) to 0
        }
    }

    fun openTrack(history: List<HistoryItem>, target: HistoryItem, previousState: AudioPlayerState = AudioPlayerState()): AudioPlayerState {
        if (target.mediaType != MediaType.AUDIO) {
            return AudioPlayerState(errorMessage = "Only audio files can be opened in the audio player.")
        }
        if (target.mediaUriString.isBlank()) {
            return AudioPlayerState(errorMessage = "This audio file could not be found.")
        }
        val (queue, index) = buildQueue(history, target)
        return AudioPlayerState(
            queue = queue,
            currentIndex = index,
            isPlaying = true,
            isBuffering = true,
            isFullPlayerVisible = true,
            positionMs = 0L,
            durationMs = 0L,
            playbackSpeed = previousState.playbackSpeed,
            isShuffled = previousState.isShuffled,
            repeatMode = previousState.repeatMode,
            sleepTimerRemainingSec = previousState.sleepTimerRemainingSec,
            errorMessage = null
        )
    }

    fun playAll(history: List<HistoryItem>, shuffle: Boolean = false, random: Random = Random.Default): AudioPlayerState {
        val audioItems = history.filter { it.mediaType == MediaType.AUDIO && it.mediaUriString.isNotBlank() }
        if (audioItems.isEmpty()) {
            return withError("No downloaded audio files found in Library.")
        }
        val ordered = if (shuffle && audioItems.size > 1) audioItems.shuffled(random) else audioItems
        return AudioPlayerState(
            queue = ordered,
            currentIndex = 0,
            isPlaying = true,
            isBuffering = true,
            isFullPlayerVisible = true,
            isShuffled = shuffle
        )
    }

    fun toggleShuffle(state: AudioPlayerState, random: Random = Random.Default): AudioPlayerState {
        if (state.queue.size <= 1) {
            return state.copy(isShuffled = !state.isShuffled)
        }
        val current = state.currentItem ?: return state.copy(isShuffled = !state.isShuffled)
        return if (!state.isShuffled) {
            val rest = state.queue.filterIndexed { idx, _ -> idx != state.currentIndex }.shuffled(random)
            state.copy(
                queue = listOf(current) + rest,
                currentIndex = 0,
                isShuffled = true
            )
        } else {
            state.copy(isShuffled = false)
        }
    }

    fun cycleRepeatMode(state: AudioPlayerState): AudioPlayerState =
        state.copy(repeatMode = state.repeatMode.next())

    fun setPlaybackSpeed(state: AudioPlayerState, speed: Float): AudioPlayerState {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        return state.copy(playbackSpeed = clamped)
    }

    fun setSleepTimerMinutes(state: AudioPlayerState, minutes: Int): AudioPlayerState =
        state.copy(sleepTimerRemainingSec = (minutes.coerceAtLeast(0)) * 60)

    /**
     * Decrements sleep timer by 1 second. Returns Pair(updatedState, shouldPauseNow).
     */
    fun tickSleepTimer(state: AudioPlayerState): Pair<AudioPlayerState, Boolean> {
        if (state.sleepTimerRemainingSec <= 0) return state to false
        val remaining = state.sleepTimerRemainingSec - 1
        return if (remaining <= 0) {
            state.copy(sleepTimerRemainingSec = 0, isPlaying = false) to true
        } else {
            state.copy(sleepTimerRemainingSec = remaining) to false
        }
    }

    fun togglePlayPause(state: AudioPlayerState): AudioPlayerState {
        if (!state.hasActiveTrack) return state
        return state.copy(isPlaying = !state.isPlaying, errorMessage = null)
    }

    fun pause(state: AudioPlayerState): AudioPlayerState {
        if (!state.hasActiveTrack || !state.isPlaying) return state
        return state.copy(isPlaying = false)
    }

    fun seekTo(state: AudioPlayerState, targetMs: Long): AudioPlayerState {
        if (!state.hasActiveTrack) return state
        val clamped = VideoPlayerLogic.clampSeek(targetMs, state.durationMs)
        return state.copy(positionMs = clamped)
    }

    fun skipBy(state: AudioPlayerState, deltaMs: Long): AudioPlayerState =
        seekTo(state, state.positionMs + deltaMs)

    fun nextTrack(state: AudioPlayerState, fromAutoEnd: Boolean = false): AudioPlayerState {
        if (state.queue.isEmpty()) return state
        if (fromAutoEnd && state.repeatMode == RepeatMode.ONE) {
            return state.copy(positionMs = 0L, isPlaying = true, errorMessage = null)
        }
        val nextIndex = when {
            state.currentIndex < state.queue.lastIndex -> state.currentIndex + 1
            state.repeatMode == RepeatMode.ALL -> 0
            else -> return state.copy(isPlaying = if (fromAutoEnd) false else state.isPlaying, positionMs = if (fromAutoEnd) 0L else state.positionMs)
        }
        return state.copy(
            currentIndex = nextIndex,
            positionMs = 0L,
            durationMs = 0L,
            isPlaying = true,
            isBuffering = true,
            errorMessage = null
        )
    }

    fun previousTrack(state: AudioPlayerState): AudioPlayerState {
        if (!state.hasActiveTrack) return state
        if (state.positionMs > 3_000L) {
            return state.copy(positionMs = 0L)
        }
        val prevIndex = when {
            state.currentIndex > 0 -> state.currentIndex - 1
            state.repeatMode == RepeatMode.ALL && state.queue.size > 1 -> state.queue.lastIndex
            else -> return state.copy(positionMs = 0L)
        }
        return state.copy(
            currentIndex = prevIndex,
            positionMs = 0L,
            durationMs = 0L,
            isPlaying = true,
            isBuffering = true,
            errorMessage = null
        )
    }

    fun minimize(state: AudioPlayerState): AudioPlayerState =
        state.copy(isFullPlayerVisible = false)

    fun expand(state: AudioPlayerState): AudioPlayerState =
        if (state.hasActiveTrack) state.copy(isFullPlayerVisible = true) else state

    fun close(): AudioPlayerState = AudioPlayerState()

    fun withError(message: String): AudioPlayerState =
        AudioPlayerState(
            queue = emptyList(),
            currentIndex = -1,
            isPlaying = false,
            isBuffering = false,
            isFullPlayerVisible = false,
            positionMs = 0L,
            durationMs = 0L,
            errorMessage = message.ifBlank { "Could not play this audio file." }
        )

    fun formatTimestamp(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%02d:%02d".format(minutes, seconds)
        }
    }

    fun formatSleepCountdown(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        return "%02d:%02d".format(s / 60, s % 60)
    }

    fun formatBadgeText(item: HistoryItem): String =
        item.extension.uppercase().ifBlank { "AUDIO" }
}
