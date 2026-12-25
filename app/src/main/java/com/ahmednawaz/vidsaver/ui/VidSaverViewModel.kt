package com.ahmednawaz.vidsaver.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahmednawaz.vidsaver.VidSaverApp
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.model.AppTab
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadProgressState
import com.ahmednawaz.vidsaver.model.EngineStatus
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class VidSaverUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val engineStatus: EngineStatus = EngineStatus.Initializing,
    val urlInput: String = "",
    val detectedPlatform: Platform = Platform.UNKNOWN,
    val detectedKind: String = "",
    val isFetchingInfo: Boolean = false,
    val mediaInfo: MediaInfoState? = null,
    val errorMessage: String? = null,
    val infoBanner: String? = null,
    val downloadState: DownloadProgressState = DownloadProgressState(),
    val lastCompletedItem: HistoryItem? = null,
    val history: List<HistoryItem> = emptyList(),
    val isUpdatingEngine: Boolean = false,
    val updateMessage: String? = null,
    val isConvertingLocal: Boolean = false,
    val convertProgress: Float = 0f,
    val convertStatus: String = "",
    val previewPlayerTitle: String? = null,
    val previewPlayerUri: String? = null
)

class VidSaverViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as VidSaverApp).repository
    private val _uiState = MutableStateFlow(VidSaverUiState())
    val uiState: StateFlow<VidSaverUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var downloadJob: Job? = null
    private var lastAutoDetectedClipboardUrl: String? = null

    init {
        _uiState.update { it.copy(history = repository.loadHistory()) }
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
        val platform = LinkDetector.detectPlatform(extracted ?: value)
        val kind = if (platform != Platform.UNKNOWN) {
            LinkDetector.detectContentKind(extracted ?: value, platform)
        } else ""
        _uiState.update {
            it.copy(
                urlInput = value,
                detectedPlatform = platform,
                detectedKind = kind,
                errorMessage = null
            )
        }
        // Automatically fetch metadata when user pastes a full supported social video link
        if (extracted != null &&
            LinkDetector.isSupportedSocialPlatform(platform) &&
            extracted != _uiState.value.mediaInfo?.sourceUrl &&
            value.trim() == extracted
        ) {
            fetchMediaInfo(extracted)
        }
    }

    /**
     * Automatically detects supported links (Facebook, YouTube, Instagram, TikTok)
     * from the clipboard when the user opens or returns to the app.
     */
    fun checkClipboardForSupportedLink(rawClipboardText: String?) {
        if (_uiState.value.isFetchingInfo || _uiState.value.downloadState.isActive) return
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
                errorMessage = null,
                infoBanner = "Auto-detected $kind from clipboard — loading formats..."
            )
        }
        fetchMediaInfo(extracted)
    }

    /**
     * Triggered when the user taps Share -> VidSaver from Facebook, YouTube, Instagram, or TikTok.
     */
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
                errorMessage = null,
                lastCompletedItem = null,
                infoBanner = "$kind link received — loading video & audio formats..."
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
                errorMessage = null,
                infoBanner = null,
                lastCompletedItem = null,
                isFetchingInfo = false
            )
        }
    }

    fun fetchMediaInfo(overrideUrl: String? = null) {
        val raw = overrideUrl ?: _uiState.value.urlInput
        val extracted = LinkDetector.extractUrl(raw)
        if (extracted == null) {
            _uiState.update {
                it.copy(errorMessage = "Please enter a valid Facebook, YouTube, or Instagram video link.")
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
                    errorMessage = null,
                    lastCompletedItem = null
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
                            infoBanner = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isFetchingInfo = false,
                            infoBanner = null,
                            errorMessage = friendlyErrorMessage(err.message)
                        )
                    }
                }
            )
        }
    }

    fun startDownload(option: DownloadOption) {
        val info = _uiState.value.mediaInfo ?: return
        if (_uiState.value.downloadState.isActive) return

        val processId = "dl_${UUID.randomUUID()}"
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    errorMessage = null,
                    lastCompletedItem = null,
                    downloadState = DownloadProgressState(
                        isActive = true,
                        optionLabel = "${option.label} (${option.extension.uppercase()})",
                        mediaType = option.mediaType,
                        progressPercent = 0f,
                        statusText = "Preparing download...",
                        processId = processId
                    )
                )
            }

            val result = repository.downloadMedia(
                mediaInfo = info,
                option = option,
                processId = processId
            ) { pct, eta, msg ->
                _uiState.update { state ->
                    if (!state.downloadState.isActive) state
                    else state.copy(
                        downloadState = state.downloadState.copy(
                            progressPercent = pct,
                            etaSeconds = eta,
                            statusText = msg
                        )
                    )
                }
            }

            result.fold(
                onSuccess = { item ->
                    _uiState.update {
                        it.copy(
                            downloadState = DownloadProgressState(),
                            lastCompletedItem = item,
                            history = repository.loadHistory(),
                            infoBanner = if (item.mediaType == MediaType.AUDIO) {
                                "Audio saved to Music/VidSaver"
                            } else {
                                "Video saved to Movies/VidSaver"
                            }
                        )
                    }
                },
                onFailure = { err ->
                    val cancelled = err.message?.contains("cancel", true) == true ||
                        err.message?.contains("interrupted", true) == true
                    _uiState.update {
                        it.copy(
                            downloadState = DownloadProgressState(),
                            errorMessage = if (cancelled) null else friendlyErrorMessage(err.message),
                            infoBanner = if (cancelled) "Download cancelled" else null
                        )
                    }
                }
            )
        }
    }

    fun cancelActiveDownload() {
        val pid = _uiState.value.downloadState.processId
        repository.cancelDownload(pid)
        downloadJob?.cancel()
        _uiState.update {
            it.copy(
                downloadState = DownloadProgressState(),
                infoBanner = "Download cancelled"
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
                    errorMessage = null,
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
                            lastCompletedItem = item,
                            infoBanner = "Converted audio saved to Music/VidSaver"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isConvertingLocal = false,
                            convertStatus = "",
                            errorMessage = friendlyErrorMessage(err.message)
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

    fun openPreviewPlayer(title: String, uri: String) {
        _uiState.update { it.copy(previewPlayerTitle = title, previewPlayerUri = uri) }
    }

    fun closePreviewPlayer() {
        _uiState.update { it.copy(previewPlayerTitle = null, previewPlayerUri = null) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(infoBanner = null, errorMessage = null) }
    }

    private fun friendlyErrorMessage(raw: String?): String {
        val msg = raw.orEmpty()
        return when {
            msg.contains("private", true) || msg.contains("login", true) || msg.contains("sign in", true) ->
                "This video is private or requires login. Only public videos can be downloaded."
            msg.contains("Unsupported URL", true) ->
                "This link is not supported. Please share a valid Facebook, YouTube, Instagram, or TikTok video link."
            msg.contains("Unable to resolve host", true) || msg.contains("Network is unreachable", true) ->
                "No internet connection. Please check your network and try again."
            msg.isBlank() ->
                "Something went wrong. Please try again."
            else ->
                "Error: ${msg.take(180)}"
        }
    }
}
