package com.ahmednawaz.vidsaver.domain

/**
 * Pure-Kotlin helper for Video Player Pro speed tiers, buffered progress math,
 * and resume-position save/restore/clear eligibility.
 */
object VideoPlayerLogic {

    const val SKIP_INTERVAL_MS = 10_000L
    const val MIN_RESUME_POSITION_MS = 5_000L
    const val COMPLETE_WATCH_RATIO = 0.95f

    val speedOptions: List<Float> = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    fun formatSpeedLabel(speed: Float): String = when (speed) {
        0.5f -> "0.5x"
        0.75f -> "0.75x"
        1.0f -> "1x"
        1.25f -> "1.25x"
        1.5f -> "1.5x"
        2.0f -> "2x"
        else -> "${speed}x"
    }

    /**
     * Returns true if the given position should be persisted as a resume point.
     * Clears once watched >= 95% or before 5s.
     */
    fun shouldSaveResumePosition(positionMs: Long, durationMs: Long): Boolean {
        if (durationMs <= 0L || positionMs < MIN_RESUME_POSITION_MS) return false
        val ratio = positionMs.toFloat() / durationMs.toFloat()
        return ratio < COMPLETE_WATCH_RATIO
    }

    /**
     * Returns the saved resume position if eligible to restore, or 0L otherwise.
     */
    fun resolveResumePosition(savedMs: Long?, durationMs: Long): Long {
        if (savedMs == null || savedMs < MIN_RESUME_POSITION_MS) return 0L
        if (durationMs > 0L) {
            val ratio = savedMs.toFloat() / durationMs.toFloat()
            if (ratio >= COMPLETE_WATCH_RATIO) return 0L
            return savedMs.coerceAtMost(durationMs - 1_000L).coerceAtLeast(0L)
        }
        return savedMs
    }

    fun progressFraction(positionMs: Long, durationMs: Long): Float =
        if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    fun bufferedFraction(bufferedMs: Long, durationMs: Long): Float =
        if (durationMs > 0L) (bufferedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    fun clampSeek(targetMs: Long, durationMs: Long): Long =
        if (durationMs > 0L) targetMs.coerceIn(0L, durationMs) else targetMs.coerceAtLeast(0L)
}
