package com.ahmednawaz.vidsaver.data

import android.content.Context
import com.ahmednawaz.vidsaver.domain.VideoPlayerLogic
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight SharedPreferences store remembering per-video resume positions (in ms).
 * Automatically clears entries once a video finishes (>= 95% watched).
 */
class PlaybackProgressStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _positions = MutableStateFlow(loadAll())
    val positions: StateFlow<Map<String, Long>> = _positions.asStateFlow()

    fun getPosition(mediaKey: String): Long? = _positions.value[mediaKey]

    fun saveOrClear(mediaKey: String, positionMs: Long, durationMs: Long) {
        if (mediaKey.isBlank()) return
        if (VideoPlayerLogic.shouldSaveResumePosition(positionMs, durationMs)) {
            prefs.edit().putLong(mediaKey, positionMs).apply()
            _positions.value = _positions.value + (mediaKey to positionMs)
        } else {
            clear(mediaKey)
        }
    }

    fun clear(mediaKey: String) {
        if (mediaKey.isBlank()) return
        prefs.edit().remove(mediaKey).apply()
        _positions.value = _positions.value - mediaKey
    }

    private fun loadAll(): Map<String, Long> {
        return prefs.all.mapNotNull { (k, v) ->
            val ms = (v as? Long) ?: return@mapNotNull null
            if (ms >= VideoPlayerLogic.MIN_RESUME_POSITION_MS) k to ms else null
        }.toMap()
    }

    companion object {
        private const val PREFS_NAME = "vidspot_playback_progress"
    }
}
