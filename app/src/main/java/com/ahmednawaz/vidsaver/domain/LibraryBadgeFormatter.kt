package com.ahmednawaz.vidsaver.domain

/**
 * Pure-Kotlin formatter for the bottom-navigation Library downloading-count badge.
 * Count comes exclusively from AppDownloadManager.activeDownloadCount
 * (QUEUED + DOWNLOADING + PROCESSING — paused/completed/failed/cancelled excluded).
 */
object LibraryBadgeFormatter {

    /**
     * Returns null when the badge should be hidden (<= 0),
     * the exact number for 1..99, or "99+" when > 99.
     */
    fun formatCount(activeCount: Int): String? = when {
        activeCount <= 0 -> null
        activeCount > 99 -> "99+"
        else -> activeCount.toString()
    }

    /**
     * Accessible description for screen readers / TalkBack.
     */
    fun accessibilityLabel(baseLabel: String, activeCount: Int): String = when {
        activeCount <= 0 -> baseLabel
        activeCount == 1 -> "$baseLabel, 1 file downloading"
        activeCount > 99 -> "$baseLabel, 99+ files downloading"
        else -> "$baseLabel, $activeCount files downloading"
    }
}
