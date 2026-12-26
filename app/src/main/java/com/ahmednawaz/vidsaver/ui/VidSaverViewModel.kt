package com.ahmednawaz.vidsaver.ui

import android.app.Application
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahmednawaz.vidsaver.BuildConfig
import com.ahmednawaz.vidsaver.VidSaverApp
import com.ahmednawaz.vidsaver.data.VidSpotAudioController
import com.ahmednawaz.vidsaver.domain.AudioPlayerState
import com.ahmednawaz.vidsaver.domain.BatchDownloadPlanner
import com.ahmednawaz.vidsaver.domain.DuplicateDetector
import com.ahmednawaz.vidsaver.domain.DuplicateMatch
import com.ahmednawaz.vidsaver.domain.EngineDiagnostics
import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.QueueScheduler
import com.ahmednawaz.vidsaver.model.AppLanguage
import com.ahmednawaz.vidsaver.model.AppTab
import com.ahmednawaz.vidsaver.model.BatchEntry
import com.ahmednawaz.vidsaver.model.BatchItemStatus
import com.ahmednawaz.vidsaver.model.DefaultQuality
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadSettings
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.DuplicatePrompt
import com.ahmednawaz.vidsaver.model.EngineStatus
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.LibraryViewMode
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.MediaException
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.Platform
import com.ahmednawaz.vidsaver.model.ThemeAccent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class QuickDownloadResult {
    data class Enqueued(val option: DownloadOption, val task: DownloadTask) : QuickDownloadResult()
    data object Duplicate : QuickDownloadResult()
    data class Failed(val message: String) : QuickDownloadResult()
}

data class VidSaverUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val selectedLibraryTab: com.ahmednawaz.vidsaver.model.LibraryMediaTab = com.ahmednawaz.vidsaver.model.LibraryMediaTab.ALL,
    val engineStatus: EngineStatus = EngineStatus(),
    val urlInput: String = "",
    val detectedPlatform: Platform = Platform.UNKNOWN,
    val detectedKind: String = "",
    val isFetchingInfo: Boolean = false,
    val mediaInfo: MediaInfoState? = null,
    val customFileNameInput: String = "",
    val activeError: MediaError? = null,
    val infoBanner: String? = null,
    val tasks: List<DownloadTask> = emptyList(),
    val activeDownloadCount: Int = 0,
    val history: List<HistoryItem> = emptyList(),
    val resumePositions: Map<String, Long> = emptyMap(),
    val deviceFreeBytes: Long? = null,
    val settings: DownloadSettings = DownloadSettings(),
    val isOnline: Boolean = true,
    val isOnWifi: Boolean = true,
    val scrollToEngineSeq: Long = 0L,
    val lastErrorCategory: String? = null,
    val pendingDuplicate: DuplicatePrompt? = null,
    val quickDownloadedKeys: Set<String> = emptySet(),
    val isBatchDialogOpen: Boolean = false,
    val batchInput: String = "",
    val batchEntries: List<BatchEntry> = emptyList(),
    val isBatchRunning: Boolean = false,
    val isGuideOpen: Boolean = false,
    val shouldRequestNotificationPermission: Boolean = false,
    val hasAuthorizedCookies: Boolean = false,
    val cookieStatusMessage: String? = null,
    val diagnosticsMessage: String? = null,
    val isConvertingLocal: Boolean = false,
    val convertProgress: Float = 0f,
    val convertStatus: String = "",
    val lastConvertedItem: HistoryItem? = null,
    val previewPlayerTitle: String? = null,
    val previewPlayerUri: String? = null,
    val previewPlayerItem: HistoryItem? = null,
    val audioState: AudioPlayerState = AudioPlayerState()
)

class VidSaverViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as VidSaverApp
    private val repository = app.repository
    private val downloadManager = app.downloadManager
    private val settingsStore = app.settingsStore
    private val networkMonitor = app.networkMonitor
    private val progressStore = app.playbackProgressStore
    private val audioController = VidSpotAudioController(application)

    private val _uiState = MutableStateFlow(VidSaverUiState())
    val uiState: StateFlow<VidSaverUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var batchJob: Job? = null
    private var transientBannerJob: Job? = null
    private var lastAutoDetectedClipboardUrl: String? = null
    private var notificationPromptedThisSession = false
    private var inFlightQuickKey: String? = null

    init {
        _uiState.update {
            it.copy(
                engineStatus = repository.loadPersistedEngineStatus(),
                tasks = downloadManager.tasks.value,
                activeDownloadCount = downloadManager.activeDownloadCount.value,
                history = downloadManager.history.value,
                resumePositions = progressStore.positions.value,
                deviceFreeBytes = readDeviceFreeBytes(),
                settings = settingsStore.settings.value,
                isOnline = networkMonitor.isOnline.value,
                isOnWifi = networkMonitor.isOnWifi.value,
                lastErrorCategory = downloadManager.lastErrorCategory.value,
                hasAuthorizedCookies = repository.hasAuthorizedCookies(),
                audioState = audioController.state.value
            )
        }

        // Observe centralized AppDownloadManager streams so UI stays synced across tabs/recreation
        viewModelScope.launch {
            downloadManager.tasks.collect { tasks ->
                _uiState.update { it.copy(tasks = tasks) }
            }
        }
        viewModelScope.launch {
            downloadManager.activeDownloadCount.collect { count ->
                _uiState.update { it.copy(activeDownloadCount = count) }
            }
        }
        viewModelScope.launch {
            downloadManager.history.collect { history ->
                _uiState.update {
                    it.copy(history = history, deviceFreeBytes = readDeviceFreeBytes())
                }
            }
        }
        viewModelScope.launch {
            progressStore.positions.collect { positions ->
                _uiState.update { it.copy(resumePositions = positions) }
            }
        }
        viewModelScope.launch {
            downloadManager.lastErrorCategory.collect { category ->
                _uiState.update { it.copy(lastErrorCategory = category) }
            }
        }
        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
            }
        }
        viewModelScope.launch {
            networkMonitor.isOnWifi.collect { onWifi ->
                _uiState.update { it.copy(isOnWifi = onWifi) }
            }
        }
        viewModelScope.launch {
            audioController.state.collect { audio ->
                _uiState.update { it.copy(audioState = audio) }
            }
        }

        initializeEngine()
    }

    override fun onCleared() {
        audioController.release()
        super.onCleared()
    }

    fun initializeEngine() {
        viewModelScope.launch {
            val result = repository.initializeEngine()
            result.fold(
                onSuccess = { version ->
                    val readyVer = version ?: com.ahmednawaz.vidsaver.data.DownloadRepository.BUNDLED_YTDLP_VERSION
                    _uiState.update {
                        it.copy(
                            engineStatus = com.ahmednawaz.vidsaver.domain.YtDlpEngineManager.StateReducer.onInitSuccess(readyVer)
                        )
                    }
                },
                onFailure = {
                    downloadManager.recordErrorCategory("ENGINE_REPAIR_REQUIRED")
                    _uiState.update {
                        it.copy(
                            engineStatus = com.ahmednawaz.vidsaver.domain.YtDlpEngineManager.StateReducer.onInitFailure()
                        )
                    }
                }
            )
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                deviceFreeBytes = if (tab == AppTab.DOWNLOADS) readDeviceFreeBytes() else it.deviceFreeBytes
            )
        }
    }

    fun navigateToEngineRepair() {
        _uiState.update {
            it.copy(
                selectedTab = AppTab.TOOLS,
                scrollToEngineSeq = it.scrollToEngineSeq + 1L
            )
        }
    }

    fun setLibraryMediaTab(tab: com.ahmednawaz.vidsaver.model.LibraryMediaTab) {
        _uiState.update { it.copy(selectedLibraryTab = tab) }
    }

    fun refreshNetworkStatus() {
        val onWifi = networkMonitor.refresh()
        val online = networkMonitor.isOnline.value
        _uiState.update { it.copy(isOnline = online, isOnWifi = onWifi) }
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
                infoBanner = "Auto-detected $kind from clipboard"
            )
        }
        fetchMediaInfo(extracted)
    }

    fun handleSharedText(rawText: String?) {
        val allUrls = LinkDetector.extractAllUrls(rawText)
        if (allUrls.size >= 2) {
            openBatchDialog(rawText.orEmpty())
            return
        }
        val extracted = allUrls.firstOrNull() ?: return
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
                infoBanner = null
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
                customFileNameInput = "",
                activeError = null,
                infoBanner = null,
                isFetchingInfo = false
            )
        }
    }

    fun onCustomFileNameChange(value: String) {
        _uiState.update { it.copy(customFileNameInput = value) }
    }

    fun fetchMediaInfo(overrideUrl: String? = null) {
        val raw = overrideUrl ?: _uiState.value.urlInput
        val extracted = LinkDetector.extractUrl(raw)
        if (extracted == null) {
            downloadManager.recordErrorCategory(MediaError.UnsupportedUrl().category)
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
                    activeError = null,
                    infoBanner = null
                )
            }
            val result = repository.fetchMediaInfo(extracted)
            result.fold(
                onSuccess = { info ->
                    _uiState.update {
                        it.copy(
                            isFetchingInfo = false,
                            mediaInfo = info,
                            customFileNameInput = info.title,
                            detectedPlatform = info.platform,
                            detectedKind = info.contentKind,
                            infoBanner = null
                        )
                    }
                },
                onFailure = { err ->
                    val mediaError = (err as? MediaException)?.mediaError
                        ?: InstagramEmbedExtractor.classifyError(err.message, platform)
                    downloadManager.recordErrorCategory(mediaError.category)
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
     * Checks for duplicate normalized URL + media type + quality before enqueueing.
     * Deliberately keeps the Main Screen clean (no progress card/banner/speed shown there).
     */
    fun startDownload(
        option: DownloadOption,
        force: Boolean = false,
        overrideCustomName: String? = null,
        showQuickBanner: Boolean = false
    ): QuickDownloadResult {
        val state = _uiState.value
        val info = state.mediaInfo ?: return QuickDownloadResult.Failed("No media loaded.")
        val key = DuplicateDetector.buildKey(
            info.normalizedUrl.ifBlank { info.sourceUrl },
            option.mediaType,
            option.qualityTag,
            option.extension
        )

        // Rapid double-tap guard for the exact same option
        if (!force && inFlightQuickKey == key) {
            return QuickDownloadResult.Duplicate
        }

        val customName = (overrideCustomName ?: state.customFileNameInput).takeIf { it.isNotBlank() }
        if (!force) {
            val match = downloadManager.findDuplicate(info, option)
            if (match != null) {
                val prompt = when (match) {
                    is DuplicateMatch.ActiveTask -> DuplicatePrompt(
                        mediaInfo = info,
                        option = option,
                        existingTitle = match.task.fileName,
                        existingQualityLabel = "${match.task.platform.displayName} • ${match.task.qualityTag}",
                        isActiveOrPaused = true,
                        customFileName = customName
                    )
                    is DuplicateMatch.CompletedItem -> DuplicatePrompt(
                        mediaInfo = info,
                        option = option,
                        existingTitle = match.item.title,
                        existingQualityLabel = "${match.item.platform.displayName} • ${match.item.qualityTag}",
                        isActiveOrPaused = false,
                        customFileName = customName
                    )
                }
                _uiState.update { it.copy(pendingDuplicate = prompt) }
                return QuickDownloadResult.Duplicate
            }
        }

        inFlightQuickKey = key
        return try {
            if (!notificationPromptedThisSession && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPromptedThisSession = true
                _uiState.update { it.copy(shouldRequestNotificationPermission = true) }
            }
            val task = downloadManager.enqueue(info, option, customTitle = customName)
            _uiState.update {
                it.copy(quickDownloadedKeys = it.quickDownloadedKeys + key, activeError = null)
            }
            if (showQuickBanner) {
                showTransientInfo("Downloading ${option.qualityTag} — see Library")
            }
            QuickDownloadResult.Enqueued(option, task)
        } catch (err: Exception) {
            val msg = err.message ?: "Could not start download."
            _uiState.update {
                it.copy(
                    quickDownloadedKeys = it.quickDownloadedKeys - key,
                    activeError = MediaError.ExtractorError(msg)
                )
            }
            QuickDownloadResult.Failed(msg)
        } finally {
            if (inFlightQuickKey == key) inFlightQuickKey = null
        }
    }

    private fun showTransientInfo(message: String) {
        transientBannerJob?.cancel()
        _uiState.update { it.copy(infoBanner = message) }
        transientBannerJob = viewModelScope.launch {
            delay(3200L)
            _uiState.update { current ->
                if (current.infoBanner == message) current.copy(infoBanner = null) else current
            }
        }
    }

    fun consumeNotificationPermissionRequest() {
        _uiState.update { it.copy(shouldRequestNotificationPermission = false) }
    }

    fun confirmDuplicateDownloadAgain() {
        val prompt = _uiState.value.pendingDuplicate ?: return
        _uiState.update { it.copy(pendingDuplicate = null) }
        startDownload(prompt.option, force = true, overrideCustomName = prompt.customFileName, showQuickBanner = true)
    }

    fun openDuplicateInLibrary() {
        _uiState.update { it.copy(pendingDuplicate = null, selectedTab = AppTab.DOWNLOADS) }
    }

    fun dismissDuplicateDialog() {
        _uiState.update { it.copy(pendingDuplicate = null) }
    }

    fun openGuide() {
        _uiState.update { it.copy(isGuideOpen = true) }
    }

    fun closeGuide() {
        _uiState.update { it.copy(isGuideOpen = false) }
    }

    fun setDefaultQuality(quality: DefaultQuality) = settingsStore.setDefaultQuality(quality)
    fun setWifiOnly(enabled: Boolean) = settingsStore.setWifiOnly(enabled)
    fun setMaxParallelDownloads(limit: Int) = settingsStore.setMaxParallelDownloads(limit)
    fun setThemeAccent(accent: ThemeAccent) = settingsStore.setThemeAccent(accent)
    fun setLanguage(language: AppLanguage) = settingsStore.setLanguage(language)

    fun pauseTask(taskId: String) = downloadManager.pause(taskId)
    fun resumeTask(taskId: String) = downloadManager.resume(taskId)
    fun retryTask(taskId: String) = downloadManager.retry(taskId)
    fun cancelTask(taskId: String) = downloadManager.cancel(taskId)
    fun removeTask(taskId: String) = downloadManager.remove(taskId)

    fun buildDiagnosticsReport(): String {
        val state = _uiState.value
        val engineVer = state.engineStatus.version
        val netLabel = when {
            !state.isOnline -> "Offline"
            state.isOnWifi -> "Online (Wi-Fi)"
            else -> "Online (Mobile)"
        }
        return EngineDiagnostics.buildDiagnosticsReport(
            appVersion = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            ytdlpVersion = engineVer,
            androidVersion = Build.VERSION.RELEASE ?: "unknown",
            sdkInt = Build.VERSION.SDK_INT,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            lastErrorCategory = state.lastErrorCategory,
            wifiOnly = state.settings.wifiOnly,
            maxParallel = state.settings.maxParallelDownloads,
            activeCount = state.tasks.count { it.status.isInDownloadingSection },
            completedCount = state.history.size,
            hasAuthorizedCookies = state.hasAuthorizedCookies,
            lastEngineErrorDetail = repository.lastEngineErrorDetail,
            engineState = state.engineStatus.state.name,
            lastEngineStage = repository.lastEngineStage.name,
            networkStatus = netLabel,
            enginePathsSummary = repository.buildEnginePathsSummary()
        )
    }

    fun markDiagnosticsCopied() {
        _uiState.update { it.copy(diagnosticsMessage = "Diagnostics copied (all secrets redacted).") }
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
                    lastConvertedItem = null,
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
                    downloadManager.refreshHistory()
                    _uiState.update {
                        it.copy(
                            isConvertingLocal = false,
                            convertProgress = 100f,
                            convertStatus = "Saved to Music/VidSpot (${item.qualityTag})",
                            lastConvertedItem = item
                        )
                    }
                },
                onFailure = { err ->
                    downloadManager.recordErrorCategory("CONVERTER_ERROR")
                    _uiState.update {
                        it.copy(
                            isConvertingLocal = false,
                            convertStatus = "",
                            lastConvertedItem = null,
                            activeError = MediaError.ExtractorError(err.message ?: "Audio conversion failed.")
                        )
                    }
                }
            )
        }
    }

    fun deleteHistoryItem(item: HistoryItem) {
        if (_uiState.value.audioState.currentItem?.id == item.id) audioController.close()
        if (_uiState.value.lastConvertedItem?.id == item.id) _uiState.update { it.copy(lastConvertedItem = null) }
        progressStore.clear(item.mediaUriString)
        downloadManager.deleteHistoryItem(item)
    }

    fun deleteHistoryItems(items: List<HistoryItem>) {
        if (items.isEmpty()) return
        val ids = items.map { it.id }.toSet()
        if (_uiState.value.audioState.currentItem?.id in ids) audioController.close()
        if (_uiState.value.lastConvertedItem?.id in ids) _uiState.update { it.copy(lastConvertedItem = null) }
        items.forEach { progressStore.clear(it.mediaUriString) }
        downloadManager.deleteHistoryItems(items)
    }

    fun setLibraryViewMode(mode: LibraryViewMode) = settingsStore.setLibraryViewMode(mode)

    fun setCustomFolder(uriString: String?, displayLabel: String?) =
        settingsStore.setCustomFolder(uriString, displayLabel)

    fun saveVideoResumePosition(uri: String, positionMs: Long, durationMs: Long) {
        progressStore.saveOrClear(uri, positionMs, durationMs)
    }

    fun getVideoResumePosition(uri: String): Long = progressStore.getPosition(uri) ?: 0L

    // Batch Download Queue
    fun openBatchDialog(initialText: String = "") {
        val entries = BatchDownloadPlanner.parseEntries(initialText)
        _uiState.update {
            it.copy(
                isBatchDialogOpen = true,
                batchInput = initialText,
                batchEntries = entries
            )
        }
    }

    fun closeBatchDialog() {
        _uiState.update { it.copy(isBatchDialogOpen = false) }
    }

    fun onBatchInputChange(text: String) {
        if (_uiState.value.isBatchRunning) return
        _uiState.update {
            it.copy(
                batchInput = text,
                batchEntries = BatchDownloadPlanner.parseEntries(text)
            )
        }
    }

    fun startBatchDownload() {
        if (_uiState.value.isBatchRunning) return
        val initialEntries = BatchDownloadPlanner.parseEntries(_uiState.value.batchInput)
        if (initialEntries.isEmpty()) return
        batchJob?.cancel()
        batchJob = viewModelScope.launch {
            _uiState.update { it.copy(isBatchRunning = true, batchEntries = initialEntries) }
            val working = initialEntries.toMutableList()
            val defaultQuality = _uiState.value.settings.defaultQuality

            for (i in working.indices) {
                val entry = working[i]
                if (entry.status != BatchItemStatus.PENDING) continue

                working[i] = entry.copy(status = BatchItemStatus.FETCHING, detail = "Fetching metadata...")
                _uiState.update { it.copy(batchEntries = working.toList()) }

                val fetchResult = repository.fetchMediaInfo(entry.url)
                fetchResult.fold(
                    onSuccess = { info ->
                        val opt = QueueScheduler.pickQuickDownloadOption(
                            defaultQuality = defaultQuality,
                            videoOptions = info.videoOptions,
                            audioOptions = info.audioOptions
                        ) ?: info.photoOptions.firstOrNull()

                        if (opt == null) {
                            working[i] = entry.copy(
                                status = BatchItemStatus.FAILED,
                                detail = "No downloadable formats found"
                            )
                        } else if (downloadManager.findDuplicate(info, opt) != null) {
                            working[i] = entry.copy(
                                status = BatchItemStatus.DUPLICATE_SKIPPED,
                                detail = "Already in Library or queue (${opt.qualityTag})"
                            )
                        } else {
                            if (!notificationPromptedThisSession && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPromptedThisSession = true
                                _uiState.update { it.copy(shouldRequestNotificationPermission = true) }
                            }
                            downloadManager.enqueue(info, opt)
                            working[i] = entry.copy(
                                status = BatchItemStatus.QUEUED,
                                detail = "Queued ${info.platform.displayName} • ${opt.qualityTag}"
                            )
                        }
                    },
                    onFailure = { err ->
                        val classified = (err as? MediaException)?.mediaError
                            ?: InstagramEmbedExtractor.classifyError(err.message, entry.platform)
                        downloadManager.recordErrorCategory(classified.category)
                        working[i] = entry.copy(
                            status = BatchItemStatus.FAILED,
                            detail = classified.userTitle
                        )
                    }
                )
                _uiState.update { it.copy(batchEntries = working.toList()) }
            }

            _uiState.update { it.copy(isBatchRunning = false) }
        }
    }

    fun updateYtDlpEngine() {
        val current = _uiState.value.engineStatus
        if (current.isBusy) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    engineStatus = com.ahmednawaz.vidsaver.domain.YtDlpEngineManager.StateReducer.onStartUpdate(current)
                )
            }
            val nextStatus = repository.updateEngine()
            if (nextStatus.state == com.ahmednawaz.vidsaver.model.EngineHealthState.UPDATE_FAILED_WORKING_ENGINE_KEPT) {
                downloadManager.recordErrorCategory("ENGINE_UPDATE_ERROR")
            } else if (nextStatus.needsRepair) {
                downloadManager.recordErrorCategory("ENGINE_REPAIR_REQUIRED")
            }
            _uiState.update {
                it.copy(
                    engineStatus = nextStatus,
                    activeError = if (nextStatus.isReady && it.activeError?.category == "ENGINE_REPAIR_REQUIRED") {
                        null
                    } else {
                        it.activeError
                    }
                )
            }
        }
    }

    fun repairYtDlpEngine() {
        val current = _uiState.value.engineStatus
        if (current.isBusy) return
        val online = _uiState.value.isOnline
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    engineStatus = com.ahmednawaz.vidsaver.domain.YtDlpEngineManager.StateReducer.onStartRepair(current)
                )
            }
            val nextStatus = repository.repairEngine(
                isOnline = online,
                onQuiesceActiveWork = {
                    fetchJob?.cancel()
                    batchJob?.cancel()
                    downloadManager.pauseAllActiveForEngineRepair()
                }
            )
            if (nextStatus.needsRepair) {
                downloadManager.recordErrorCategory("ENGINE_REPAIR_REQUIRED")
            }
            _uiState.update {
                it.copy(
                    engineStatus = nextStatus,
                    activeError = if (nextStatus.isReady) null else it.activeError,
                    infoBanner = if (nextStatus.isReady) {
                        "Download engine ready (${nextStatus.version ?: "active"})."
                    } else {
                        null
                    }
                )
            }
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

    // Video & Audio mutual exclusion: never play both at the same time.
    fun openPreviewPlayer(title: String, uri: String, historyItem: HistoryItem? = null) {
        audioController.pauseForVideo()
        _uiState.update {
            it.copy(
                previewPlayerTitle = title,
                previewPlayerUri = uri,
                previewPlayerItem = historyItem
            )
        }
    }

    fun closePreviewPlayer() {
        _uiState.update {
            it.copy(
                previewPlayerTitle = null,
                previewPlayerUri = null,
                previewPlayerItem = null
            )
        }
    }

    fun openAudioItem(item: HistoryItem) {
        closePreviewPlayer()
        audioController.openTrack(_uiState.value.history, item)
    }

    fun playAllAudio(shuffle: Boolean = false) {
        closePreviewPlayer()
        audioController.playAll(_uiState.value.history, shuffle = shuffle)
    }

    fun toggleAudioShuffle() = audioController.toggleShuffle()
    fun cycleAudioRepeat() = audioController.cycleRepeatMode()
    fun setAudioSpeed(speed: Float) = audioController.setPlaybackSpeed(speed)
    fun setAudioSleepTimerMinutes(minutes: Int) = audioController.setSleepTimerMinutes(minutes)

    fun toggleAudioPlayPause() {
        if (!_uiState.value.audioState.isPlaying) {
            closePreviewPlayer()
        }
        audioController.togglePlayPause()
    }

    fun seekAudioTo(targetMs: Long) = audioController.seekTo(targetMs)
    fun skipAudioBy(deltaMs: Long) = audioController.skipBy(deltaMs)
    fun nextAudioTrack() {
        closePreviewPlayer()
        audioController.next()
    }
    fun previousAudioTrack() {
        closePreviewPlayer()
        audioController.previous()
    }
    fun minimizeAudioPlayer() = audioController.minimize()
    fun expandAudioPlayer() = audioController.expand()
    fun closeAudioPlayer() = audioController.close()
    fun clearAudioError() = audioController.clearError()

    fun clearBanner() {
        transientBannerJob?.cancel()
        _uiState.update { it.copy(infoBanner = null, activeError = null) }
    }

    private fun readDeviceFreeBytes(): Long? {
        return runCatching {
            StatFs(Environment.getDataDirectory().path).availableBytes
        }.getOrNull()
    }
}
