package com.ahmednawaz.vidsaver.data

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.ahmednawaz.vidsaver.domain.AudioPlayerLogic
import com.ahmednawaz.vidsaver.domain.AudioPlayerState
import com.ahmednawaz.vidsaver.domain.RepeatMode
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.service.VidSpotAudioService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Upgraded v1.6.0 Audio Player Pro controller connected to VidSpotAudioService (MediaSessionService).
 * Provides:
 * - True background playback + media notification + lock-screen/headset controls
 * - Playlist queue, Play All, Shuffle, Repeat (Off / All / One)
 * - Playback speed (0.5x..2x)
 * - Sleep timer (Off / 10 / 20 / 30 / 60 minutes) with live countdown
 * - Safe skip of missing/corrupt files with honest error message (never crashes)
 */
class VidSpotAudioController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var positionJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var pendingTrackToPlay: HistoryItem? = null

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startPositionTicker() else {
                stopPositionTicker()
                syncPositionOnce()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> _state.update { it.copy(isBuffering = true) }
                Player.STATE_READY -> {
                    val dur = controller?.duration?.takeIf { it > 0L } ?: 0L
                    _state.update { it.copy(isBuffering = false, durationMs = dur, errorMessage = null) }
                    syncPositionOnce()
                }
                Player.STATE_ENDED -> {
                    stopPositionTicker()
                    val next = AudioPlayerLogic.nextTrack(_state.value, fromAutoEnd = true)
                    val changedTrack = next.currentIndex != _state.value.currentIndex
                    val repeatOne = _state.value.repeatMode == RepeatMode.ONE
                    _state.value = next
                    if (repeatOne) {
                        controller?.seekTo(0L)
                        controller?.playWhenReady = true
                        startPositionTicker()
                    } else if (changedTrack && next.isPlaying) {
                        next.currentItem?.let(::loadAndPlayItem)
                    }
                }
                Player.STATE_IDLE -> _state.update { it.copy(isBuffering = false) }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            stopPositionTicker()
            val current = _state.value
            val friendly = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                    "Skipped missing audio file: ${current.currentItem?.title.orEmpty()}"
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ->
                    "Skipped unreadable/corrupt audio: ${current.currentItem?.title.orEmpty()}"
                else -> "Could not play audio file: ${current.currentItem?.title.orEmpty()}"
            }

            // Skip forward automatically if more tracks remain in the playlist, never crashing
            if (current.queue.size > 1 && current.currentIndex < current.queue.lastIndex) {
                val skipped = AudioPlayerLogic.nextTrack(current, fromAutoEnd = false)
                _state.value = skipped.copy(errorMessage = friendly)
                skipped.currentItem?.let(::loadAndPlayItem)
            } else {
                controller?.stop()
                controller?.clearMediaItems()
                _state.value = AudioPlayerLogic.withError(friendly)
            }
        }
    }

    private fun ensureController(onReady: (MediaController) -> Unit) {
        val existing = controller
        if (existing != null) {
            onReady(existing)
            return
        }
        val future = controllerFuture ?: run {
            val token = SessionToken(appContext, ComponentName(appContext, VidSpotAudioService::class.java))
            MediaController.Builder(appContext, token).buildAsync().also {
                controllerFuture = it
            }
        }
        future.addListener(
            {
                runCatching {
                    val mc = future.get()
                    if (controller == null) {
                        controller = mc
                        mc.addListener(playerListener)
                    }
                    mc.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
                    pendingTrackToPlay?.let { pending ->
                        pendingTrackToPlay = null
                        loadAndPlayItem(pending)
                    } ?: onReady(mc)
                }.onFailure {
                    _state.value = AudioPlayerLogic.withError("Audio service unavailable right now. Please retry.")
                }
            },
            ContextCompat.getMainExecutor(appContext)
        )
    }

    fun openTrack(history: List<HistoryItem>, target: HistoryItem) {
        val nextState = AudioPlayerLogic.openTrack(history, target, _state.value)
        if (!nextState.hasActiveTrack) {
            _state.value = nextState
            return
        }
        _state.value = nextState
        nextState.currentItem?.let(::loadAndPlayItem)
    }

    fun playAll(history: List<HistoryItem>, shuffle: Boolean = false) {
        val nextState = AudioPlayerLogic.playAll(history, shuffle = shuffle)
        if (!nextState.hasActiveTrack) {
            _state.value = nextState
            return
        }
        _state.value = nextState.copy(playbackSpeed = _state.value.playbackSpeed)
        nextState.currentItem?.let(::loadAndPlayItem)
    }

    fun toggleShuffle() {
        _state.update { AudioPlayerLogic.toggleShuffle(it) }
    }

    fun cycleRepeatMode() {
        _state.update { AudioPlayerLogic.cycleRepeatMode(it) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val next = AudioPlayerLogic.setPlaybackSpeed(_state.value, speed)
        _state.value = next
        controller?.playbackParameters = PlaybackParameters(next.playbackSpeed)
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        val next = AudioPlayerLogic.setSleepTimerMinutes(_state.value, minutes)
        _state.value = next
        if (next.sleepTimerRemainingSec > 0) {
            sleepTimerJob = scope.launch {
                while (isActive && _state.value.sleepTimerRemainingSec > 0) {
                    delay(1000L)
                    val (updated, shouldPause) = AudioPlayerLogic.tickSleepTimer(_state.value)
                    _state.value = updated
                    if (shouldPause) {
                        controller?.pause()
                        break
                    }
                }
            }
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        if (!current.hasActiveTrack) return
        ensureController { mc ->
            if (mc.isPlaying) {
                mc.pause()
            } else {
                if (mc.playbackState == Player.STATE_ENDED) mc.seekTo(0L)
                mc.play()
            }
        }
    }

    fun pause() {
        controller?.pause()
        _state.update { AudioPlayerLogic.pause(it) }
    }

    fun pauseForVideo() = pause()

    fun seekTo(targetMs: Long) {
        val next = AudioPlayerLogic.seekTo(_state.value, targetMs)
        _state.value = next
        controller?.seekTo(next.positionMs)
    }

    fun skipBy(deltaMs: Long) {
        val pos = controller?.currentPosition?.takeIf { it >= 0L } ?: _state.value.positionMs
        val dur = controller?.duration?.takeIf { it > 0L } ?: _state.value.durationMs
        val updated = AudioPlayerLogic.skipBy(_state.value.copy(positionMs = pos, durationMs = dur), deltaMs)
        _state.value = updated
        controller?.seekTo(updated.positionMs)
    }

    fun next() {
        val next = AudioPlayerLogic.nextTrack(_state.value, fromAutoEnd = false)
        if (next.currentIndex == _state.value.currentIndex && _state.value.repeatMode != RepeatMode.ONE) return
        _state.value = next
        next.currentItem?.let(::loadAndPlayItem)
    }

    fun previous() {
        val pos = controller?.currentPosition?.takeIf { it >= 0L } ?: _state.value.positionMs
        val current = _state.value.copy(positionMs = pos)
        val prev = AudioPlayerLogic.previousTrack(current)
        if (prev.currentIndex == current.currentIndex) {
            controller?.seekTo(0L)
            _state.value = prev
        } else {
            _state.value = prev
            prev.currentItem?.let(::loadAndPlayItem)
        }
    }

    fun minimize() = _state.update { AudioPlayerLogic.minimize(it) }
    fun expand() = _state.update { AudioPlayerLogic.expand(it) }
    fun clearError() = _state.update { it.copy(errorMessage = null) }

    fun close() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        stopPositionTicker()
        pendingTrackToPlay = null
        controller?.stop()
        controller?.clearMediaItems()
        _state.value = AudioPlayerLogic.close()
    }

    fun release() {
        sleepTimerJob?.cancel()
        stopPositionTicker()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        controller = null
        scope.cancel()
    }

    private fun loadAndPlayItem(item: HistoryItem) {
        val mc = controller
        if (mc == null) {
            pendingTrackToPlay = item
            ensureController { loaded ->
                pendingTrackToPlay?.let { pending ->
                    pendingTrackToPlay = null
                    loadItemIntoController(loaded, pending)
                }
            }
            return
        }
        loadItemIntoController(mc, item)
    }

    private fun loadItemIntoController(mc: MediaController, item: HistoryItem) {
        runCatching {
            val uri = Uri.parse(item.mediaUriString)
            val metadata = MediaMetadata.Builder()
                .setTitle(item.title)
                .setArtist(item.uploader.ifBlank { item.platform.displayName })
                .apply {
                    item.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { setArtworkUri(Uri.parse(it)) }
                }
                .build()
            val mediaItem = MediaItem.Builder()
                .setMediaId(item.id)
                .setUri(uri)
                .setMediaMetadata(metadata)
                .build()
            mc.setMediaItem(mediaItem)
            mc.playbackParameters = PlaybackParameters(_state.value.playbackSpeed)
            mc.prepare()
            mc.play()
            startPositionTicker()
        }.onFailure {
            stopPositionTicker()
            _state.value = AudioPlayerLogic.withError("Audio file could not be opened: ${item.title}")
        }
    }

    private fun startPositionTicker() {
        if (positionJob?.isActive == true) return
        positionJob = scope.launch {
            while (isActive) {
                syncPositionOnce()
                delay(250L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun syncPositionOnce() {
        val mc = controller ?: return
        val pos = mc.currentPosition.coerceAtLeast(0L)
        val dur = mc.duration.takeIf { it > 0L } ?: _state.value.durationMs
        _state.update {
            if (it.hasActiveTrack) it.copy(positionMs = pos, durationMs = dur) else it
        }
    }
}
