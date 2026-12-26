package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.LibraryBadgeFormatter
import com.ahmednawaz.vidsaver.model.DownloadStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryBadgeFormatterTest {

    @Test
    fun countsOnlyQueuedDownloadingAndProcessingStatuses() {
        assertTrue(DownloadStatus.QUEUED.isActiveTransfer)
        assertTrue(DownloadStatus.DOWNLOADING.isActiveTransfer)
        assertTrue(DownloadStatus.PROCESSING.isActiveTransfer)

        assertFalse(DownloadStatus.PAUSED.isActiveTransfer)
        assertFalse(DownloadStatus.COMPLETED.isActiveTransfer)
        assertFalse(DownloadStatus.FAILED.isActiveTransfer)
        assertFalse(DownloadStatus.CANCELLED.isActiveTransfer)

        val statuses = listOf(
            DownloadStatus.QUEUED,
            DownloadStatus.DOWNLOADING,
            DownloadStatus.PROCESSING,
            DownloadStatus.PAUSED,
            DownloadStatus.COMPLETED,
            DownloadStatus.FAILED,
            DownloadStatus.CANCELLED
        )
        assertEquals(3, statuses.count { it.isActiveTransfer })
    }

    @Test
    fun hidesAtZeroFormatsExactTo99AndCapsAt99Plus() {
        assertNull(LibraryBadgeFormatter.formatCount(-2))
        assertNull(LibraryBadgeFormatter.formatCount(0))
        assertEquals("1", LibraryBadgeFormatter.formatCount(1))
        assertEquals("3", LibraryBadgeFormatter.formatCount(3))
        assertEquals("12", LibraryBadgeFormatter.formatCount(12))
        assertEquals("99", LibraryBadgeFormatter.formatCount(99))
        assertEquals("99+", LibraryBadgeFormatter.formatCount(100))
        assertEquals("99+", LibraryBadgeFormatter.formatCount(250))
    }

    @Test
    fun generatesClearAccessibilityLabels() {
        assertEquals("Library", LibraryBadgeFormatter.accessibilityLabel("Library", 0))
        assertEquals("Library, 1 file downloading", LibraryBadgeFormatter.accessibilityLabel("Library", 1))
        assertEquals("Library, 3 files downloading", LibraryBadgeFormatter.accessibilityLabel("Library", 3))
        assertEquals("Library, 99+ files downloading", LibraryBadgeFormatter.accessibilityLabel("Library", 120))
    }
}
