package com.ahmednawaz.vidsaver.data

import android.content.Context
import com.ahmednawaz.vidsaver.domain.DuplicateDetector
import com.ahmednawaz.vidsaver.domain.DuplicateMatch
import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.domain.QueueScheduler
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaException
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.service.DownloadForegroundService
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
 * Centralized application-scoped Download Manager shared across Download, Library, Converter,
 * and DownloadForegroundService. Enforces parallel download limits (1/2/3), Wi-Fi-only gating,
 * duplicate detection, persistent task recovery, and honest real-byte telemetry.
 */
class AppDownloadManager(
    context: Context,
    private val repository: DownloadRepository,
    private val settingsStore: SettingsStore,
    private val networkMonitor: NetworkMonitor
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val taskStore = TaskStore(appContext)
    private val taskJobs = ConcurrentHashMap<String, Job>()
    private val lastPersistTimeMs = ConcurrentHashMap<String, Long>()
    private val scheduleLock = Any()

    private val _tasks = MutableStateFlow(taskStore.loadAll())
    val tasks: StateFlow<List<DownloadTask>> = _tasks.asStateFlow()

    private val _history = MutableStateFlow(repository.loadHistory())
    val history: StateFlow<List<HistoryItem>> = _history.asStateFlow()

    private val _lastErrorCategory = MutableStateFlow<String?>(
        _tasks.value.firstOrNull { it.status == DownloadStatus.FAILED }?.errorCategory
    )
    val lastErrorCategory: StateFlow<String?> = _lastErrorCategory.asStateFlow()

    val activeDownloadCount: StateFlow<Int> = _tasks
        .map { list -> list.count { it.status.isActiveTransfer } }
        .stateIn(scope, SharingStarted.Eagerly, _tasks.value.count { it.status.isActiveTransfer })

    init {
        scope.launch {
            networkMonitor.isOnWifi.collect {
                refreshQueuedMessages()
                schedulePendingDownloads()
            }
        }
        scope.launch {
            settingsStore.settings.collect {
                refreshQueuedMessages()
                schedulePendingDownloads()
            }
        }
    }

    fun recordErrorCategory(category: String?) {
        if (!category.isNullOrBlank()) {
            _lastErrorCategory.value = category
        }
    }

    fun findDuplicate(mediaInfo: MediaInfoState, option: DownloadOption): DuplicateMatch? {
        return DuplicateDetector.findDuplicate(
            sourceUrl = mediaInfo.normalizedUrl.ifBlank { mediaInfo.sourceUrl },
            option = option,
            tasks = _tasks.value,
            history = _history.value
        )
    }

    fun enqueue(mediaInfo: MediaInfoState, option: DownloadOption, customTitle: String? = null): DownloadTask {
        val taskId = "dl_${UUID.randomUUID().toString().take(8)}"
        val tempDir = repository.taskTempDir(taskId)
        val effectiveTitle = MediaStoreSaver.sanitizeCustomBaseName(
            customTitle,
            fallback = mediaInfo.title.ifBlank { "${mediaInfo.platform.displayName}_media" }
        )
        val fileName = "$effectiveTitle.${option.extension}"
        val effectiveInfo = mediaInfo.copy(title = effectiveTitle)

        val settings = settingsStore.settings.value
        val onWifi = networkMonitor.refresh()
        val initialMessage = QueueScheduler.queuedStatusMessage(settings.wifiOnly, onWifi)

        val task = DownloadTask(
            id = taskId,
            sourceUrl = mediaInfo.sourceUrl,
            mediaInfo = effectiveInfo,
            option = option,
            fileName = fileName,
            platform = mediaInfo.platform,
            mediaType = option.mediaType,
            qualityTag = option.qualityTag,
            thumbnailUrl = mediaInfo.thumbnailUrl,
            status = DownloadStatus.QUEUED,
            totalBytes = option.estimatedSizeBytes ?: 0L,
            statusMessage = initialMessage,
            tempDirPath = tempDir.absolutePath
        )

        _tasks.update { listOf(task) + it }
        persistTasks()
        schedulePendingDownloads()
        DownloadForegroundService.ensureRunning(appContext)
        return _tasks.value.firstOrNull { it.id == taskId } ?: task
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
        schedulePendingDownloads()
    }

    fun pauseAll() {
        val ids = _tasks.value
            .filter { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED }
            .map { it.id }
        ids.forEach { pause(it) }
    }

    fun resume(taskId: String) {
        val task = _tasks.value.firstOrNull { it.id == taskId } ?: return
        if (task.status != DownloadStatus.PAUSED && task.status != DownloadStatus.FAILED) return
        val settings = settingsStore.settings.value
        val onWifi = networkMonitor.refresh()
        updateTask(taskId, forcePersist = true) {
            it.copy(
                status = DownloadStatus.QUEUED,
                errorCategory = null,
                errorMessage = null,
                speedBytesPerSec = 0L,
                etaSeconds = -1L,
                statusMessage = QueueScheduler.queuedStatusMessage(settings.wifiOnly, onWifi)
            )
        }
        schedulePendingDownloads()
        DownloadForegroundService.ensureRunning(appContext)
    }

    fun resumeAll() {
        val ids = _tasks.value
            .filter { it.status == DownloadStatus.PAUSED }
            .sortedBy { it.createdAtMillis }
            .map { it.id }
        ids.forEach { resume(it) }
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
        schedulePendingDownloads()
    }

    fun cancelAll() {
        val ids = _tasks.value
            .filter { it.status.isInDownloadingSection }
            .map { it.id }
        ids.forEach { cancel(it) }
    }

    /**
     * Stops active download jobs and marks them PAUSED for emergency engine repair.
     * Preserves all tasks, history, settings, and cookies.
     */
    fun pauseAllActiveForEngineRepair(): Int {
        val activeIds = _tasks.value
            .filter { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.PROCESSING }
            .map { it.id }
        activeIds.forEach { id ->
            repository.cancelDownload(id)
            taskJobs.remove(id)?.cancel()
            updateTask(id, forcePersist = true) {
                it.copy(
                    status = DownloadStatus.PAUSED,
                    speedBytesPerSec = 0L,
                    etaSeconds = -1L,
                    statusMessage = "Paused for engine repair"
                )
            }
        }
        return activeIds.size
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
        schedulePendingDownloads()
    }

    fun refreshHistory() {
        _history.value = repository.loadHistory()
    }

    fun deleteHistoryItem(item: HistoryItem) {
        _history.value = repository.deleteHistoryItem(item)
    }

    fun deleteHistoryItems(items: List<HistoryItem>) {
        if (items.isEmpty()) return
        _history.value = repository.deleteHistoryItems(items)
    }

    private fun refreshQueuedMessages() {
        val settings = settingsStore.settings.value
        val onWifi = networkMonitor.isOnWifi.value
        val msg = QueueScheduler.queuedStatusMessage(settings.wifiOnly, onWifi)
        var changed = false
        _tasks.update { list ->
            list.map { task ->
                if (task.status == DownloadStatus.QUEUED && task.statusMessage != msg) {
                    changed = true
                    task.copy(statusMessage = msg)
                } else {
                    task
                }
            }
        }
        if (changed) persistTasks()
    }

    private fun schedulePendingDownloads() {
        val toStart = synchronized(scheduleLock) {
            val settings = settingsStore.settings.value
            val onWifi = networkMonitor.isOnWifi.value
            val nextIds = QueueScheduler.computeNextTasksToStart(
                tasks = _tasks.value,
                maxParallel = settings.maxParallelDownloads,
                wifiOnly = settings.wifiOnly,
                isOnWifi = onWifi
            )
            if (nextIds.isEmpty()) return@synchronized emptyList()

            val idSet = nextIds.toSet()
            val startedTasks = mutableListOf<DownloadTask>()
            _tasks.update { list ->
                list.map { task ->
                    if (task.id in idSet && task.status == DownloadStatus.QUEUED) {
                        val updated = task.copy(
                            status = DownloadStatus.DOWNLOADING,
                            statusMessage = "Connecting..."
                        )
                        startedTasks.add(updated)
                        updated
                    } else {
                        task
                    }
                }
            }
            if (startedTasks.isNotEmpty()) persistTasks()
            startedTasks
        }

        if (toStart.isNotEmpty()) {
            DownloadForegroundService.ensureRunning(appContext)
            toStart.forEach { launchTaskJob(it) }
        }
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
                    _tasks.update { list -> list.filterNot { it.id == task.id } }
                    persistTasks()
                    _history.value = repository.loadHistory()
                    DownloadForegroundService.postCompletedNotice(appContext, task.fileName, isError = false)
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    val currentStatus = _tasks.value.firstOrNull { it.id == task.id }?.status
                    if (currentStatus == DownloadStatus.PAUSED || currentStatus == DownloadStatus.CANCELLED) {
                        return@fold
                    }
                    val classified = (err as? MediaException)?.mediaError
                        ?: InstagramEmbedExtractor.classifyError(err.message, task.platform)
                    _lastErrorCategory.value = classified.category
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
                    DownloadForegroundService.postCompletedNotice(
                        appContext,
                        "${task.fileName}: ${classified.userTitle}",
                        isError = true
                    )
                }
            )

            // Free slot -> automatically promote the next waiting QUEUED download in FIFO order
            schedulePendingDownloads()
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
