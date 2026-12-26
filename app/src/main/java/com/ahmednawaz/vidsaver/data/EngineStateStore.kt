package com.ahmednawaz.vidsaver.data

import android.content.Context
import com.ahmednawaz.vidsaver.model.EngineHealthState
import com.ahmednawaz.vidsaver.model.EngineStatus

/**
 * Persists the last verified yt-dlp engine version and health state across app restarts.
 * A stale NEEDS_REPAIR flag is automatically cleared as soon as a working engine passes verification.
 */
class EngineStateStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): EngineStatus {
        val version = prefs.getString(KEY_LAST_VERIFIED_VERSION, null)?.takeIf { it.isNotBlank() }
        val stateName = prefs.getString(KEY_LAST_STATE, null)
        return when {
            stateName == EngineHealthState.NEEDS_REPAIR.name && version == null ->
                EngineStatus(state = EngineHealthState.NEEDS_REPAIR, version = null, message = null)
            version != null ->
                EngineStatus(state = EngineHealthState.READY, version = version, message = null)
            else ->
                EngineStatus(state = EngineHealthState.READY, version = null, message = null)
        }
    }

    fun saveVerifiedReady(version: String) {
        prefs.edit()
            .putString(KEY_LAST_VERIFIED_VERSION, version)
            .putString(KEY_LAST_STATE, EngineHealthState.READY.name)
            .apply()
    }

    fun saveNeedsRepair() {
        prefs.edit()
            .remove(KEY_LAST_VERIFIED_VERSION)
            .putString(KEY_LAST_STATE, EngineHealthState.NEEDS_REPAIR.name)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "vidspot_engine_state"
        private const val KEY_LAST_VERIFIED_VERSION = "last_verified_version"
        private const val KEY_LAST_STATE = "last_engine_state"
    }
}
