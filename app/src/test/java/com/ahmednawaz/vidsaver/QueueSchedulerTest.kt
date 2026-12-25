package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.QueueScheduler
import com.ahmednawaz.vidsaver.model.DefaultQuality
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueSchedulerTest {

    private fun task(id: String, status: DownloadStatus, createdAt: Long): DownloadTask {
        val opt = DownloadOption("o_$id", "720p", "HD", "720p", MediaType.VIDEO, "mp4", null, "best", heightTarget = 720)
        val info = MediaInfoState("u", "u", Platform.INSTAGRAM, "Reel", true, "720p", "T", "", "u", null, null, null, null, 10, null, listOf(opt), emptyList())
        return DownloadTask(id, "u", info, opt, "$id.mp4", Platform.INSTAGRAM, MediaType.VIDEO, "720p", null, status = status, createdAtMillis = createdAt)
    }

    @Test
    fun parallelLimitOneStartsOldestQueuedOnly() {
        val tasks = listOf(
            task("c", DownloadStatus.QUEUED, 300L),
            task("a", DownloadStatus.QUEUED, 100L),
            task("b", DownloadStatus.QUEUED, 200L)
        )
        assertEquals(listOf("a"), QueueScheduler.computeNextTasksToStart(tasks, maxParallel = 1, wifiOnly = false, isOnWifi = false))
    }

    @Test
    fun parallelLimitTwoRespectsAlreadyRunningTasks() {
        val tasks = listOf(
            task("running1", DownloadStatus.DOWNLOADING, 50L),
            task("q1", DownloadStatus.QUEUED, 100L),
            task("q2", DownloadStatus.QUEUED, 200L)
        )
        assertEquals(listOf("q1"), QueueScheduler.computeNextTasksToStart(tasks, maxParallel = 2, wifiOnly = false, isOnWifi = true))
    }

    @Test
    fun wifiOnlyBlocksQueuedTasksOnMobileDataAndReportsWaitingMessage() {
        val tasks = listOf(task("q1", DownloadStatus.QUEUED, 100L))
        assertTrue(QueueScheduler.computeNextTasksToStart(tasks, maxParallel = 2, wifiOnly = true, isOnWifi = false).isEmpty())
        assertEquals(QueueScheduler.MSG_WAITING_WIFI, QueueScheduler.queuedStatusMessage(wifiOnly = true, isOnWifi = false))
        assertEquals(listOf("q1"), QueueScheduler.computeNextTasksToStart(tasks, maxParallel = 2, wifiOnly = true, isOnWifi = true))
    }

    @Test
    fun pickPreferredOptionOnlySelectsRealAvailableQuality() {
        val v720 = DownloadOption("v720", "720p", "HD", "720p HD", MediaType.VIDEO, "mp4", null, "best", heightTarget = 720)
        val v480 = DownloadOption("v480", "480p", "SD", "480p SD", MediaType.VIDEO, "mp4", null, "best", heightTarget = 480)
        val mp3 = DownloadOption("a320", "MP3 320 kbps", "Studio", "MP3 320k", MediaType.AUDIO, "mp3", null, "bestaudio", audioBitrateKbps = 320)

        // When 1080p is missing from source, falls back honestly to real 720p
        assertEquals("v720", QueueScheduler.pickPreferredOption(DefaultQuality.P1080, listOf(v720, v480), listOf(mp3))?.id)
        // Exact match when available
        assertEquals("v480", QueueScheduler.pickPreferredOption(DefaultQuality.P480, listOf(v720, v480), listOf(mp3))?.id)
        assertEquals("a320", QueueScheduler.pickPreferredOption(DefaultQuality.AUDIO_MP3_320, listOf(v720, v480), listOf(mp3))?.id)
    }
}
