package com.ahmednawaz.vidsaver.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahmednawaz.vidsaver.VidSaverApp
import com.ahmednawaz.vidsaver.data.MediaStoreSaver
import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.model.AppTab
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.EngineStatus
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.MediaException
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.Platform
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class VidSaverUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val engineStatus: EngineStatus = EngineStatus.Initializing,
    val urlInput: String = "",
    val detectedPlatform: Platform = Platform.UNKNOWN,
    val detectedKind: String = "",
    val isFetchingInfo: Boolean = false,
    val mediaInfo: MediaInfoState? = null,
    val activeError: MediaError? = null,
    val infoBanner: String? = null,
    val tasks: List<DownloadTask> = emptyList(),
    val history: List<HistoryItem> = emptyList(),
    val isUpdatingEngine: Boolean = false,
    val updateMessage: String? = null,
    val hasAuthorizedCookies: Boolean = false,
    val cookieStatusMessage: String? = null,
    val isConvertingLocal: Boolean = false,
    val convertProgress: Float = 0f,
    val convertStatus: String = "",
    val previewPlayerTitle: String? = null,
    val previewPlayerUri: String? = null
) {
    val activeDownloadCount: Int
        get() = tasks.count {
            it.status == DownloadStatus.DOWNLOADING ||
                it.status == DownloadStatus.PROCESSING ||
                it.status == DownloadStatus.QUEUED
        }
}

class VidSaverViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as VidSaverApp).repository
    private val _uiState = MutableStateFlow(VidSaverUiState())
    val uiState: StateFlow<VidSaverUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private val taskJobs = ConcurrentHashMap<String, Job>()
    private var lastAutoDetectedClipboardUrl: String? = null

    init {
        _uiState.update {
            it.copy(
                history = repository.loadHistory(),
                hasAuthorizedCookies = repository.hasAuthorizedCookies()
            )
        }
        initializeEngine()
    }

    private fun initializeEngine() {
        viewModelScope.launch {
            _uiState.update { it.copy(engineStatus = EngineStatus.Initializing) }
            val result = repository.initializeEngine()
            result.fold(
                onSuccess = { version ->
                    _uiState.update { it.copy(engineStatus = EngineStatus.Ready(version)) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            engineStatus = EngineStatus.Error(
                                err.message ?: "Download engine failed to initialize"
                            )
                        )
                    }
                }
            )
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onUrlInputChange(value: String) {
        val extracted = LinkDetector.extractUrl(value)
        val normalized = extracted?.let { LinkDetector.normalizeUrl(it) }
        val platform = LinkDetector.detectPlatform(normalized ?: extracted ?: value)
        val kind = if (platform != Platform.UNKNOWN) {
            LinkDetector.detectContentKind(normalized ?: extracted ?: value, platform)
        } else ""
        _uiState.update {
            it.copy(
                urlInput = value,
                detectedPlatform = platform,
                detectedKind = kind,
                activeError = null
            )
        }
        if (extracted != null &&
            LinkDetector.isSupportedSocialPlatform(platform) &&
            normalized != _uiState.value.mediaInfo?.normalizedUrl &&
            extracted != _uiState.value.mediaInfo?.sourceUrl &&
            value.trim() == extracted
        ) {
            fetchMediaInfo(extracted)
        }
    }

    fun checkClipboardForSupportedLink(rawClipboardText: String?) {
        if (_uiState.value.isFetchingInfo) return
        val extracted = LinkDetector.extractUrl(rawClipboardText) ?: return
        if (extracted == lastAutoDetectedClipboardUrl) return
        val platform = LinkDetector.detectPlatform(extracted)
        if (!LinkDetector.isSupportedSocialPlatform(platform)) return

        lastAutoDetectedClipboardUrl = extracted
        val kind = LinkDetector.detectContentKind(extracted, platform)
        _uiState.update {
            it.copy(
                selectedTab = AppTab.HOME,
                urlInput = extracted,
                detectedPlatform = platform,
                detectedKind = kind,
                activeError = null,
                infoBanner = "Auto-detected $kind from clipboard — loading formats..."
            )
        }
        fetchMediaInfo(extracted)
    }

    fun handleSharedText(rawText: String?) {
        val extracted = LinkDetector.extractUrl(rawText) ?: return
        val platform = LinkDetector.detectPlatform(extracted)
        val kind = LinkDetector.detectContentKind(extracted, platform)
        lastAutoDetectedClipboardUrl = extracted
        _uiState.update {
            it.copy(
                selectedTab = AppTab.HOME,
                urlInput = extracted,
                detectedPlatform = platform,
                detectedKind = kind,
                activeError = null,
                infoBanner = "$kind link received — detecting available formats..."
            )
        }
        fetchMediaInfo(extracted)
    }

    fun clearCurrentLink() {
        fetchJob?.cancel()
        _uiState.update {
            it.copy(
                urlInput = "",
                detectedPlatform = Platform.UNKNOWN,
                detectedKind = "",
                mediaInfo = null,
                activeError = null,
                infoBanner = null,
                isFetchingInfo = false
            )
        }
    }

    fun fetchMediaInfo(overrideUrl: String? = null) {
        val raw = overrideUrl ?: _uiState.value.urlInput
        val extracted = LinkDetector.extractUrl(raw)
        if (extracted == null) {
            _uiState.update {
                it.copy(activeError = MediaError.UnsupportedUrl())
            }
            return
        }

        val platform = LinkDetector.detectPlatform(extracted)
        val kind = LinkDetector.detectContentKind(extracted, platform)
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    urlInput = extracted,
                    detectedPlatform = platform,
                    detectedKind = kind,
                    isFetchingInfo = true,
                    activeError = null
                )
            }
            val result = repository.fetchMediaInfo(extracted)
            result.fold(
                onSuccess = { info ->
                    _uiState.update {
                        it.copy(
                            isFetchingInfo = false,
                            mediaInfo = info,
                            detectedPlatform = info.platform,
                            detectedKind = info.contentKind,
                            infoBanner = if (info.directFallbackUsed) {
                                "Loaded via public Instagram embed"
                            } else null
                        )
                    }
                },
                onFailure = { err ->
                    val mediaError = (err as? MediaException)?.mediaError
                        ?: InstagramEmbedExtractor.classifyError(err.message, platform)
                    _uiState.update {
                        it.copy(
                            isFetchingInfo = false,
                            infoBanner = null,
                            activeError = mediaError
                        )
                    }
                }
            )
        }
    }

    /**
     * Enqueues and starts a real multi-task download with live bytes, speed, and ETA.
     */
    fun startDownload(option: DownloadOption) {
        val info = _uiState.value.mediaInfo ?: return
        val taskId = "dl_${UUID.randomUUID().toString().take(8)}"
        val tempDir = repository.taskTempDir(taskId)
        val cleanBase = MediaStoreSaver.sanitizeFilename(info.title)
            .ifBlank { "${info.platform.displayName}_video" }
        val fileName = "$cleanBase.${option.extension}"

        val task = DownloadTask(
            id = taskId,
            sourceUrl = info.sourceUrl,
            mediaInfo = info,
            option = option,
            fileName = fileName,
            platform = info.platform,
            mediaType = option.mediaType,
            qualityTag = option.qualityTag,
            thumbnailUrl = info.thumbnailUrl,
            status = DownloadStatus.DOWNLOADING,
            totalBytes = option.estimatedSizeBytes ?: 0L,
            statusMessage = "Connecting...",
            tempDirPath = tempDir.absolutePath
        )

        _uiState.update {
            it.copy(
                activeError = null,
                tasks = listOf(task) + it.tasks
            )
        }
        launchTaskJob(task)
    }

    fun pauseTask(taskId: String) {
        val task = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return
        if (task.status != DownloadStatus.DOWNLOADING && task.status != DownloadStatus.QUEUED) return
        updateTask(taskId) {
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

    fun resumeTask(taskId: String) {
        val task = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return
        if (task.status != DownloadStatus.PAUSED && task.status != DownloadStatus.FAILED) return
        val updated = task.copy(
            status = DownloadStatus.DOWNLOADING,
            errorMessage = null,
            statusMessage = "Resuming..."
        )
        updateTask(taskId) { updated }
        launchTaskJob(updated)
    }

    fun retryTask(taskId: String) {
        resumeTask(taskId)
    }

    fun cancelTask(taskId: String) {
        val task = _uiState.value.tasks.firstOrNull { it.id == taskId }
        repository.cancelDownload(taskId)
        taskJobs.remove(taskId)?.cancel()
        if (task != null) {
            repository.cleanupTempDir(task.tempDirPath)
        }
        _uiState.update { state ->
            state.copy(tasks = state.tasks.filterNot { it.id == taskId })
        }
    }

    fun dismissTask(taskId: String) {
        val task = _uiState.value.tasks.firstOrNull { it.id == taskId } ?: return
        if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.PROCESSING) {
            cancelTask(taskId)
            return
        }
        if (task.tempDirPath.isNotBlank()) {
            repository.cleanupTempDir(task.tempDirPath)
        }
        _uiState.update { state ->
            state.copy(tasks = state.tasks.filterNot { it.id == taskId })
        }
    }

    private fun launchTaskJob(task: DownloadTask) {
        taskJobs.remove(task.id)?.cancel()
        val job = viewModelScope.launch {
            val result = repository.downloadMedia(
                taskId = task.id,
                mediaInfo = task.mediaInfo,
                option = task.option,
                tempDir = File(task.tempDirPath)
            ) { snap ->
                updateTask(task.id) { current ->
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
            result.fold(
                onSuccess = { savedItem ->
                    updateTask(task.id) { current ->
                        current.copy(
                            status = DownloadStatus.COMPLETED,
                            progressPercent = 100f,
                            downloadedBytes = savedItem.sizeBytes,
                            totalBytes = savedItem.sizeBytes,
                            speedBytesPerSec = 0L,
                            etaSeconds = 0L,
                            statusMessage = "Saved to ${savedItem.localPath}",
                            savedItem = savedItem
                        )
                    }
                    _uiState.update {
                        it.copy(
                            history = repository.loadHistory(),
                            infoBanner = "Saved: ${savedItem.title} (${savedItem.qualityTag})"
                        )
                    }
                },
                onFailure = { err ->
                    if (err is CancellationException) return@fold
                    val currentStatus = _uiState.value.tasks.firstOrNull { it.id == task.id }?.status
                    if (currentStatus == DownloadStatus.PAUSED || currentStatus == DownloadStatus.CANCELLED) {
                        return@fold
                    }
                    val classified = (err as? MediaException)?.mediaError
                        ?: InstagramEmbedExtractor.classifyError(err.message, task.platform)
                    updateTask(task.id) { current ->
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

    private fun updateTask(taskId: String, transform: (DownloadTask) -> DownloadTask) {
        _uiState.update { state ->
            state.copy(
                tasks = state.tasks.map { if (it.id == taskId) transform(it) else it }
            )
        }
    }

    fun convertVideoUriToAudio(
        uri: Uri,
        title: String? = null,
        bitrateKbps: Int = 320,
        extension: String = "mp3"
    ) {
        if (_uiState.value.isConvertingLocal) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isConvertingLocal = true,
                    convertProgress = 5f,
                    convertStatus = "Preparing audio extractor...",
                    activeError = null,
                    infoBanner = null
                )
            }
            val result = repository.convertLocalVideoToAudio(
                sourceUri = uri,
                customTitle = title,
                bitrateKbps = bitrateKbps,
                outputExt = extension
            ) { pct, msg ->
                _uiState.update { it.copy(convertProgress = pct, convertStatus = msg) }
            }

            result.fold(
                onSuccess = { item ->
                    _uiState.update {
                        it.copy(
                            isConvertingLocal = false,
                            convertProgress = 100f,
                            convertStatus = "Done!",
                            history = repository.loadHistory(),
                            infoBanner = "Converted audio saved to Music/VidSaver (${item.qualityTag})"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isConvertingLocal = false,
                            convertStatus = "",
                            activeError = MediaError.ExtractorError(err.message ?: "Audio conversion failed.")
                        )
                    }
                }
            )
        }
    }

    fun deleteHistoryItem(item: HistoryItem) {
        val updated = repository.deleteHistoryItem(item)
        _uiState.update { it.copy(history = updated) }
    }

    fun updateYtDlpEngine() {
        if (_uiState.value.isUpdatingEngine) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isUpdatingEngine = true, updateMessage = "Checking for updates...")
            }
            val result = repository.updateEngine()
            result.fold(
                onSuccess = { msg ->
                    val newVer = repository.initializeEngine().getOrNull()
                    _uiState.update {
                        it.copy(
                            isUpdatingEngine = false,
                            updateMessage = msg,
                            engineStatus = EngineStatus.Ready(newVer)
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isUpdatingEngine = false,
                            updateMessage = "Update failed: ${err.message ?: "Check your internet connection"}"
                        )
                    }
                }
            )
        }
    }

    fun importAuthorizedCookies(uri: Uri) {
        viewModelScope.launch {
            val result = repository.importAuthorizedCookies(uri)
            result.fold(
                onSuccess = { msg ->
                    _uiState.update {
                        it.copy(
                            hasAuthorizedCookies = repository.hasAuthorizedCookies(),
                            cookieStatusMessage = msg
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            hasAuthorizedCookies = repository.hasAuthorizedCookies(),
                            cookieStatusMessage = err.message ?: "Could not import cookies file."
                        )
                    }
                }
            )
        }
    }

    fun removeAuthorizedCookies() {
        repository.removeAuthorizedCookies()
        _uiState.update {
            it.copy(
                hasAuthorizedCookies = false,
                cookieStatusMessage = "Authorized cookies removed from device."
            )
        }
    }

    fun openPreviewPlayer(title: String, uri: String) {
        _uiState.update { it.copy(previewPlayerTitle = title, previewPlayerUri = uri) }
    }

    fun closePreviewPlayer() {
        _uiState.update { it.copy(previewPlayerTitle = null, previewPlayerUri = null) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(infoBanner = null, activeError = null) }
    }
}
