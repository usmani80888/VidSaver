package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType

/**
 * Pure-Kotlin state for VidSpot's built-in audio player and mini-player.
 * Keeps playback transitions, queue navigation, and audio/video mutual pause unit-testable.
 */
data class AudioPlayerState(
    val queue: List<HistoryItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isFullPlayerVisible: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null
) {
    val currentItem: HistoryItem?
        get() = queue.getOrNull(currentIndex)

    val hasActiveTrack: Boolean
        get() = currentItem != null

    val hasPrevious: Boolean
        get() = queue.size > 1 && currentIndex > 0

    val hasNext: Boolean
        get() = queue.size > 1 && currentIndex in 0 until queue.lastIndex

    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

object AudioPlayerLogic {

    const val SKIP_INTERVAL_MS = 10_000L

    /**
     * Filters completed Library history down to playable audio items (MP3 / M4A)
     * preserving existing order (newest first by default), and resolves the target index.
     */
    fun buildQueue(history: List<HistoryItem>, target: HistoryItem): Pair<List<HistoryItem>, Int> {
        val audioItems = history.filter { it.mediaType == MediaType.AUDIO }
        val existingIdx = audioItems.indexOfFirst { it.id == target.id || it.mediaUriString == target.mediaUriString }
        return if (existingIdx >= 0) {
            audioItems to existingIdx
        } else {
            (listOf(target) + audioItems) to 0
        }
    }

    fun openTrack(history: List<HistoryItem>, target: HistoryItem): AudioPlayerState {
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
            errorMessage = null
        )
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
        val clamped = if (state.durationMs > 0L) {
            targetMs.coerceIn(0L, state.durationMs)
        } else {
            targetMs.coerceAtLeast(0L)
        }
        return state.copy(positionMs = clamped)
    }

    fun skipBy(state: AudioPlayerState, deltaMs: Long): AudioPlayerState {
        return seekTo(state, state.positionMs + deltaMs)
    }

    fun nextTrack(state: AudioPlayerState): AudioPlayerState {
        if (!state.hasNext) return state
        return state.copy(
            currentIndex = state.currentIndex + 1,
            positionMs = 0L,
            durationMs = 0L,
            isPlaying = true,
            isBuffering = true,
            errorMessage = null
        )
    }

    fun previousTrack(state: AudioPlayerState): AudioPlayerState {
        if (!state.hasActiveTrack) return state
        // If past 3 seconds, restart current track first; otherwise jump to previous.
        if (state.positionMs > 3_000L && state.hasPrevious) {
            return state.copy(positionMs = 0L)
        }
        if (!state.hasPrevious) {
            return state.copy(positionMs = 0L)
        }
        return state.copy(
            currentIndex = state.currentIndex - 1,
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

    fun formatBadgeText(item: HistoryItem): String {
        return item.extension.uppercase().ifBlank { "AUDIO" }
    }
}
