package com.ahmednawaz.vidsaver.data

import android.content.Context
import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaException
import com.ahmednawaz.vidsaver.model.MediaInfoState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Centralized application-scoped Download Manager shared across Download, Library, and Converter.
 * Runs in an application-level CoroutineScope so navigating between tabs or recreating the
 * Activity never interrupts active downloads.
 */
class AppDownloadManager(
    context: Context,
    private val repository: DownloadRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val taskStore = TaskStore(context.applicationContext)
    private val taskJobs = ConcurrentHashMap<String, Job>()
    private val lastPersistTimeMs = ConcurrentHashMap<String, Long>()

    private val _tasks = MutableStateFlow(taskStore.loadAll())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _history = MutableStateFlow(repository.loadHistory())
    val history: StateFlow<List<HistoryItem>> = _history.asStateFlow()

    val activeDownloadCount: StateFlow<Int> = _tasks
        .map { list -> list.count { it.status.isActiveTransfer } }
        .stateIn(scope, SharingStarted.Eagerly, _tasks.value.count { it.status.isActiveTransfer })

    fun enqueue(mediaInfo: MediaInfoState, option: DownloadOption): DownloadTask {
        val taskId = "dl_${UUID.randomUUID().toString().take(8)}"
        val tempDir = repository.taskTempDir(taskId)
        val cleanBase = MediaStoreSaver.sanitizeFilename(mediaInfo.title)
            .ifBlank { "${mediaInfo.platform.displayName}_video" }
        val fileName = "$cleanBase.${option.extension}"

        val task = DownloadTask(
            id = taskId,
            sourceUrl = mediaInfo.sourceUrl,
            mediaInfo = mediaInfo,
            option = option,
            fileName = fileName,
            platform = mediaInfo.platform,
            mediaType = option.mediaType,
            qualityTag = option.qualityTag,
            thumbnailUrl = mediaInfo.thumbnailUrl,
            status = DownloadStatus.DOWNLOADING,
            totalBytes = option.estimatedSizeBytes ?: 0L,
            statusMessage = "Connecting...",
            tempDirPath = tempDir.absolutePath
        )

        _tasks.update { listOf(task) + it }
        persistTasks()
        launchTaskJob(task)
        return task
    }

    fun pause(taskId: String) {
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return
        if (task.status != DownloadStatus.DOWNLOADING && task.status != DownloadStatus.QUEUED) return
        updateTask(taskId, forcePersist = true) {
            it.copy(
                status = DownloadStatus.PAUSED,
                speedBytesPerSec = 0L,
                etaSeconds = -1L,
                statusMessage = "Paused — tap Resume to continue"
            )
        }
        repository.cancelDownload(taskId)
        taskJobs.remove(taskId)?.cancel()
    }

    fun resume(taskId: String) {
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return
        if (task.status != DownloadStatus.PAUSED && task.status != DownloadStatus.FAILED) return
        val updated = task.copy(
            status = DownloadStatus.DOWNLOADING,
            errorCategory = null,
            errorMessage = null,
            statusMessage = "Resuming..."
        )
        updateTask(taskId, forcePersist = true) { updated }
        launchTaskJob(updated)
    }

    fun retry(taskId: String) = resume(taskId)

    fun cancel(taskId: String) {
        val task = _tasks.value.firstOrNull { it.id == taskId }
        repository.cancelDownload(taskId)
        taskJobs.remove(taskId)?.cancel()
        lastPersistTimeMs.remove(taskId)
        if (task != null) {
            repository.cleanupTempDir(task.tempDirPath)
        }
        _tasks.update { list -> list.filterNot { it.id == taskId } }
        persistTasks()
    }

    fun remove(taskId: String) {
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return
        if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.PROCESSING) {
            cancel(taskId)
            return
        }
        lastPersistTimeMs.remove(taskId)
        if (task.tempDirPath.isNotBlank()) {
            repository.cleanupTempDir(task.tempDirPath)
        }
        _tasks.update { list -> list.filterNot { it.id == taskId } }
        persistTasks()
    }

    fun refreshHistory() {
        _history.value = repository.loadHistory()
    }

    fun deleteHistoryItem(item: HistoryItem) {
        _history.value = repository.deleteHistoryItem(item)
    }

    private fun launchTaskJob(task: DownloadTask) {
        taskJobs.remove(task.id)?.cancel()
        val job = scope.launch {
            val result = repository.downloadMedia(
                taskId = task.id,
                mediaInfo = task.mediaInfo,
                option = task.option,
                tempDir = File(task.tempDirPath)
            ) { snap ->
                val now = System.currentTimeMillis()
                val last = lastPersistTimeMs[task.id] ?: 0L
                val shouldPersist = (now - last) >= 1500L
                if (shouldPersist) lastPersistTimeMs[task.id] = now

                updateTask(task.id, forcePersist = shouldPersist) { current ->
                    if (current.status == DownloadStatus.PAUSED || current.status == DownloadStatus.CANCELLED) {
                        current
                    } else {
                        current.copy(
                            status = if (snap.isProcessing) DownloadStatus.PROCESSING else DownloadStatus.DOWNLOADING,
                            progressPercent = snap.progressPercent,
                            downloadedBytes = snap.downloadedBytes,
                            totalBytes = snap.totalBytes,
                            speedBytesPerSec = snap.speedBytesPerSec,
                            etaSeconds = snap.etaSeconds,
                            statusMessage = snap.statusMessage
                        )
                    }
                }
            }

            taskJobs.remove(task.id)
            lastPersistTimeMs.remove(task.id)

            result.fold(
                onSuccess = {
                    // Move out of Downloading/active task list directly into Completed (History)
                    _tasks.update { list -> list.filterNot { it.id == task.id } }
                    persistTasks()
                    _history.value = repository.loadHistory()
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    val currentStatus = _tasks.value.firstOrNull { it.id == task.id }?.status
                    if (currentStatus == DownloadStatus.PAUSED || currentStatus == DownloadStatus.CANCELLED) {
                        return@fold
                    }
                    val classified = (err as? MediaException)?.mediaError
                        ?: InstagramEmbedExtractor.classifyError(err.message, task.platform)
                    updateTask(task.id, forcePersist = true) { current ->
                        current.copy(
                            status = DownloadStatus.FAILED,
                            speedBytesPerSec = 0L,
                            etaSeconds = -1L,
                            statusMessage = classified.userTitle,
                            errorCategory = classified.category,
                            errorMessage = classified.userMessage
                        )
                    }
                }
            )
        }
        taskJobs[task.id] = job
    }

    private fun updateTask(
        taskId: String,
        forcePersist: Boolean = false,
        transform: (DownloadTask) -> DownloadTask
    ) {
        _tasks.update { list ->
            list.map { if (it.id == taskId) transform(it) else it }
        }
        if (forcePersist) persistTasks()
    }

    private fun persistTasks() {
        taskStore.saveAll(_tasks.value)
    }
}
