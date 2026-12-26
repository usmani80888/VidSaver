package com.ahmednawaz.vidsaver.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.ahmednawaz.vidsaver.domain.AudioPlayerLogic
import com.ahmednawaz.vidsaver.domain.AudioPlayerState
import com.ahmednawaz.vidsaver.model.HistoryItem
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
 * Single shared Media3 ExoPlayer controller for local MP3 / M4A playback across all tabs.
 * Zero new dependencies — reuses bundled media3-exoplayer:1.5.1.
 *
 * Handles:
 * - Audio focus (phone calls, ducking, competing media apps)
 * - Headphone unplug pause (ACTION_AUDIO_BECOMING_NOISY)
 * - Missing/corrupt file errors without crashing or opening a blank player
 * - Clean stop/release so multiple audio opens never leak ExoPlayer instances
 *
 * Limitation (v1.5.2 Option A): In-app playback + mini-player stay live across tab switches,
 * while lock-screen MediaSessionService controls are deferred to a future release.
 */
class VidSpotAudioController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var player: ExoPlayer? = null
    private var positionJob: Job? = null
    private var noisyReceiverRegistered = false

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    private val becomingNoisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                pause()
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                startPositionTicker()
            } else {
                stopPositionTicker()
                syncPositionOnce()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.update { it.copy(isBuffering = true) }
                }
                Player.STATE_READY -> {
                    val dur = player?.duration?.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
                    _state.update { it.copy(isBuffering = false, durationMs = dur, errorMessage = null) }
                    syncPositionOnce()
                }
                Player.STATE_ENDED -> {
                    stopPositionTicker()
                    val current = _state.value
                    if (current.hasNext) {
                        next()
                    } else {
                        player?.seekTo(0L)
                        player?.playWhenReady = false
                        _state.update { it.copy(isPlaying = false, isBuffering = false, positionMs = 0L) }
                    }
                }
                Player.STATE_IDLE -> {
                    _state.update { it.copy(isBuffering = false) }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            stopPositionTicker()
            stopAndClearPlayer()
            val friendly = when (error.errorCode) {
                PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                    "Audio file not found. It may have been moved or deleted."
                PlaybackException.ERROR_CODE_IO_NO_PERMISSION ->
                    "Permission denied while opening this audio file."
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
                PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
                PlaybackException.ERROR_CODE_DECODING_FAILED,
                PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ->
                    "This audio file appears corrupted or uses an unsupported format."
                else -> "Could not play this audio file. Please verify it still exists."
            }
            _state.value = AudioPlayerLogic.withError(friendly)
        }
    }

    fun openTrack(history: List<HistoryItem>, target: HistoryItem) {
        val nextState = AudioPlayerLogic.openTrack(history, target)
        if (!nextState.hasActiveTrack) {
            _state.value = nextState
            return
        }
        val active = nextState.currentItem ?: return
        _state.value = nextState
        playItem(active)
    }

    fun togglePlayPause() {
        val current = _state.value
        if (!current.hasActiveTrack) return
        val exo = ensurePlayer()
        if (exo.isPlaying) {
            exo.pause()
        } else {
            if (exo.playbackState == Player.STATE_ENDED) {
                exo.seekTo(0L)
            }
            exo.play()
        }
    }

    fun pause() {
        player?.pause()
        _state.update { AudioPlayerLogic.pause(it) }
    }

    fun pauseForVideo() {
        pause()
    }

    fun seekTo(targetMs: Long) {
        val next = AudioPlayerLogic.seekTo(_state.value, targetMs)
        _state.value = next
        player?.seekTo(next.positionMs)
    }

    fun skipBy(deltaMs: Long) {
        val currentPos = player?.currentPosition?.takeIf { it >= 0L } ?: _state.value.positionMs
        val dur = player?.duration?.takeIf { it > 0L && it != C.TIME_UNSET } ?: _state.value.durationMs
        val updated = AudioPlayerLogic.skipBy(_state.value.copy(positionMs = currentPos, durationMs = dur), deltaMs)
        _state.value = updated
        player?.seekTo(updated.positionMs)
    }

    fun next() {
        val next = AudioPlayerLogic.nextTrack(_state.value)
        if (next.currentIndex == _state.value.currentIndex) return
        _state.value = next
        next.currentItem?.let(::playItem)
    }

    fun previous() {
        val currentPos = player?.currentPosition?.takeIf { it >= 0L } ?: _state.value.positionMs
        val current = _state.value.copy(positionMs = currentPos)
        val prev = AudioPlayerLogic.previousTrack(current)
        if (prev.currentIndex == current.currentIndex) {
            player?.seekTo(0L)
            _state.value = prev
        } else {
            _state.value = prev
            prev.currentItem?.let(::playItem)
        }
    }

    fun minimize() {
        _state.update { AudioPlayerLogic.minimize(it) }
    }

    fun expand() {
        _state.update { AudioPlayerLogic.expand(it) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun close() {
        stopPositionTicker()
        stopAndClearPlayer()
        _state.value = AudioPlayerLogic.close()
    }

    fun release() {
        stopPositionTicker()
        unregisterNoisyReceiver()
        player?.removeListener(playerListener)
        player?.release()
        player = null
        scope.cancel()
    }

    private fun playItem(item: HistoryItem) {
        runCatching {
            val uri = Uri.parse(item.mediaUriString)
            if (uri.toString().isBlank()) {
                throw IllegalArgumentException("Empty audio URI")
            }
            val exo = ensurePlayer()
            exo.stop()
            exo.clearMediaItems()
            exo.setMediaItem(MediaItem.fromUri(uri))
            exo.prepare()
            exo.playWhenReady = true
            startPositionTicker()
        }.onFailure {
            stopPositionTicker()
            stopAndClearPlayer()
            _state.value = AudioPlayerLogic.withError("Audio file could not be opened. It may be missing or unreadable.")
        }
    }

    private fun ensurePlayer(): ExoPlayer {
        val existing = player
        if (existing != null) return existing

        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        registerNoisyReceiver()
        return ExoPlayer.Builder(appContext).build().apply {
            setAudioAttributes(attrs, true)
            setHandleAudioBecomingNoisy(true)
            addListener(playerListener)
            player = this
        }
    }

    private fun stopAndClearPlayer() {
        player?.stop()
        player?.clearMediaItems()
    }

    private fun registerNoisyReceiver() {
        if (noisyReceiverRegistered) return
        val filter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(becomingNoisyReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(becomingNoisyReceiver, filter)
            }
            noisyReceiverRegistered = true
        }
    }

    private fun unregisterNoisyReceiver() {
        if (!noisyReceiverRegistered) return
        runCatching { appContext.unregisterReceiver(becomingNoisyReceiver) }
        noisyReceiverRegistered = false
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
        val exo = player ?: return
        val pos = exo.currentPosition.coerceAtLeast(0L)
        val dur = exo.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: _state.value.durationMs
        _state.update {
            if (it.hasActiveTrack) {
                it.copy(positionMs = pos, durationMs = dur)
            } else {
                it
            }
        }
    }
}
