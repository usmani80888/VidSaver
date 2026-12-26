package com.ahmednawaz.vidsaver.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.ahmednawaz.vidsaver.R
import com.ahmednawaz.vidsaver.domain.EngineDiagnostics
import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.domain.InstagramFallbackResult
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.domain.ProgressParser
import com.ahmednawaz.vidsaver.domain.YtDlpEngineManager
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.EngineHealthState
import com.ahmednawaz.vidsaver.model.EngineStatus
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.MediaException
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.json.JSONObject
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class ProgressSnapshot(
    val progressPercent: Float,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val etaSeconds: Long,
    val statusMessage: String,
    val isProcessing: Boolean = false
)

class DownloadRepository(private val context: Context) {

    private val tag = "VidSaverEngine"
    private val historyStore = HistoryStore(context)
    private val engineStateStore = EngineStateStore(context)
    private val engineMutex = Mutex()
    private var activeEngineOps = 0
    private var engineMaintenanceRunning = false

    @Volatile
    private var initialized = false

    @Volatile
    private var activeYtDlpVersion: String? = null

    @Volatile
    var lastEngineErrorDetail: String? = null
        private set

    /** Optional provider returning (customTreeUriString, customFolderLabel). */
    @Volatile
    var customFolderUriProvider: () -> Pair<String?, String?> = { null to null }

    private val cookiesFile: File
        get() = File(context.noBackupFilesDir, "auth/cookies.txt")

    private val ytdlpBinaryFile: File
        get() = File(context.noBackupFilesDir, "youtubedl-android/yt-dlp/yt-dlp")

    /** Kept OUTSIDE youtubedl-android/yt-dlp/ so library FileUtils.deleteDirectory can never wipe it. */
    private val ytdlpBackupFile: File
        get() = File(context.noBackupFilesDir, "vidspot-engine-backup/yt-dlp.bak")

    private val ytdlpStagingDir: File
        get() = File(context.noBackupFilesDir, "vidspot-engine-staging")

    fun loadPersistedEngineStatus(): EngineStatus = engineStateStore.load()

    companion object {
        const val BUNDLED_YTDLP_VERSION = "2026.12.12"
        private const val MAX_FETCH_RETRIES = 2
        private const val YTDLP_LATEST_RELEASE_API = "https://api.github.com/repos/yt-dlp/yt-dlp/releases/latest"
    }

    fun loadHistory(): List<HistoryItem> = historyStore.loadAll()

    fun hasAuthorizedCookies(): Boolean {
        return cookiesFile.exists() && cookiesFile.length() > 0L
    }

    /**
     * Imports user-provided Netscape cookies.txt into app-private noBackupFilesDir.
     * Validates format strictly and never logs cookie values.
     */
    suspend fun importAuthorizedCookies(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.size > 512_000) {
                    throw IllegalArgumentException("Cookie file is too large (max 512 KB).")
                }
                bytes.toString(Charsets.UTF_8)
            } ?: throw IllegalArgumentException("Could not open the selected file.")

            if (!EngineDiagnostics.isValidNetscapeCookies(content)) {
                throw IllegalArgumentException("Invalid format. Please select a Netscape-format cookies.txt file.")
            }

            cookiesFile.parentFile?.mkdirs()
            val temp = File(cookiesFile.parentFile, "cookies.tmp")
            temp.writeText(content, Charsets.UTF_8)
            if (cookiesFile.exists()) cookiesFile.delete()
            if (!temp.renameTo(cookiesFile)) {
                temp.copyTo(cookiesFile, overwrite = true)
                temp.delete()
            }
            Log.i(tag, "Authorized cookies file imported (${cookiesFile.length()} bytes)")
            "Authorized cookies imported securely (stored on-device only)."
        }
    }

    fun removeAuthorizedCookies() {
        runCatching {
            if (cookiesFile.exists()) {
                cookiesFile.delete()
                Log.i(tag, "Authorized cookies file removed")
            }
        }
    }

    fun deleteHistoryItem(item: HistoryItem): List<HistoryItem> {
        deletePhysicalUri(item.mediaUriString)
        return historyStore.remove(item.id)
    }

    fun deleteHistoryItems(items: List<HistoryItem>): List<HistoryItem> {
        items.forEach { deletePhysicalUri(it.mediaUriString) }
        return historyStore.removeMultiple(items.map { it.id }.toSet())
    }

    private fun deletePhysicalUri(uriString: String) {
        runCatching {
            val uri = Uri.parse(uriString)
            when (uri.scheme) {
                "content" -> {
                    val deleted = runCatching { context.contentResolver.delete(uri, null, null) }.getOrDefault(0)
                    if (deleted <= 0) {
                        runCatching { android.provider.DocumentsContract.deleteDocument(context.contentResolver, uri) }
                    }
                }
                "file" -> uri.path?.let { File(it).delete() }
            }
        }
    }

    fun taskTempDir(taskId: String): File {
        return File(context.getExternalFilesDir(null), "VidSaver/task_$taskId")
    }

    fun cleanupTempDir(path: String) {
        if (path.isNotBlank()) {
            runCatching { File(path).deleteRecursively() }
        }
    }

    /**
     * Initializes youtubedl-android and FFmpeg with serialized safe preflight:
     * 1. Cleans stale `yt-dlp.upgrading*` artifacts in engine & staging dirs FIRST.
     * 2. Restores/installs a verified `yt-dlp` binary BEFORE calling `YoutubeDL.init(...)`.
     * 3. Initializes YoutubeDL + FFmpeg and verifies the live binary version.
     * 4. Persists verified READY status (clearing any stale NEEDS_REPAIR flag).
     */
    suspend fun initializeEngine(): Result<String?> = withContext(Dispatchers.IO) {
        engineMutex.withLock {
            initializeEngineLocked()
        }
    }

    private fun initializeEngineLocked(): Result<String?> {
        return runCatching {
            val staleCleaned = YtDlpEngineManager.cleanupStaleArtifacts(ytdlpBinaryFile.parentFile, ytdlpStagingDir)
            if (staleCleaned.isNotEmpty()) {
                Log.w(tag, "Cleaned stale yt-dlp artifacts before init: $staleCleaned")
            }

            if (!initialized || !YtDlpEngineManager.isValidEngineArchive(ytdlpBinaryFile)) {
                // CRITICAL: restore/ensure verified yt-dlp binary BEFORE calling YoutubeDL.init()
                ensureLatestBundledYtDlpLocked()
                YoutubeDL.getInstance().init(context.applicationContext)
                FFmpeg.getInstance().init(context.applicationContext)
                initialized = true
            }

            val realVersion = YtDlpEngineManager.readValidVersion(ytdlpBinaryFile)
                ?: YoutubeDL.getInstance().version(context.applicationContext)
                ?: BUNDLED_YTDLP_VERSION
            activeYtDlpVersion = realVersion
            lastEngineErrorDetail = null
            YtDlpEngineManager.saveRollbackCopy(ytdlpBinaryFile, externalBackupFile = ytdlpBackupFile)
            engineStateStore.saveVerifiedReady(realVersion)
            Log.i(tag, "Engine ready: yt-dlp=$realVersion, cookiesLoaded=${hasAuthorizedCookies()}")
            realVersion
        }.onFailure { err ->
            initialized = false
            val redacted = EngineDiagnostics.redactSecrets(err.message ?: err.javaClass.simpleName)
            lastEngineErrorDetail = redacted
            engineStateStore.saveNeedsRepair()
            Log.e(tag, "Failed to initialize yt-dlp/ffmpeg: $redacted")
        }
    }

    private fun ensureLatestBundledYtDlpLocked() {
        val result = YtDlpEngineManager.recoverOrInstallBundled(
            targetFile = ytdlpBinaryFile,
            bundledVersion = BUNDLED_YTDLP_VERSION,
            externalBackupFile = ytdlpBackupFile,
            stagingDir = ytdlpStagingDir,
            bundledStreamProvider = { context.resources.openRawResource(R.raw.ytdlp) }
        )
        when (result) {
            is YtDlpEngineManager.RecoveryResult.Ready -> {
                syncYtDlpVersionPrefs(result.version)
                Log.i(
                    tag,
                    "yt-dlp preflight ready: ver=${result.version}, action=${result.action}, cleaned=${result.cleanedArtifacts}"
                )
            }
            is YtDlpEngineManager.RecoveryResult.Failed -> {
                throw IllegalStateException("Bundled yt-dlp recovery failed: ${result.reason}")
            }
        }
    }

    private fun syncYtDlpVersionPrefs(version: String) {
        context.applicationContext
            .getSharedPreferences("youtubedl-android", Context.MODE_PRIVATE)
            .edit()
            .putString("dlpVersion", version)
            .putString("dlpVersionName", version)
            .apply()
    }

    /**
     * Explicit user Repair Engine action:
     * NEVER calls normal initializeEngine() first.
     * 1. Rejects safely if downloads/metadata extraction are active.
     * 2. Cleans stale `yt-dlp.upgrading*` artifacts in engine & staging dirs.
     * 3. Atomically restores bundled `R.raw.ytdlp` (or protected backup) FIRST.
     * 4. Calls `YoutubeDL.init()` + `FFmpeg.init()` and verifies archive version.
     * 5. Clears stale `NEEDS_REPAIR` flag and returns single-source `EngineStatus.READY`.
     * Never touches downloads, Library history, settings, or cookies.
     */
    suspend fun repairEngine(): EngineStatus = withContext(Dispatchers.IO) {
        val canProceed = engineMutex.withLock {
            if (engineMaintenanceRunning || activeEngineOps > 0) {
                false
            } else {
                engineMaintenanceRunning = true
                true
            }
        }
        if (!canProceed) {
            val currentVer = YtDlpEngineManager.readValidVersion(ytdlpBinaryFile) ?: activeYtDlpVersion
            return@withContext YtDlpEngineManager.StateReducer.onBlockedWhileBusy(
                EngineStatus(
                    state = if (currentVer != null) EngineHealthState.READY else EngineHealthState.NEEDS_REPAIR,
                    version = currentVer
                )
            )
        }
        try {
            val repaired = YtDlpEngineManager.forceRepairFromBundled(
                targetFile = ytdlpBinaryFile,
                externalBackupFile = ytdlpBackupFile,
                stagingDir = ytdlpStagingDir,
                bundledStreamProvider = { context.resources.openRawResource(R.raw.ytdlp) }
            )
            when (repaired) {
                is YtDlpEngineManager.RecoveryResult.Ready -> {
                    syncYtDlpVersionPrefs(repaired.version)
                    // Initialize AFTER verified binary is safely in place.
                    runCatching {
                        YoutubeDL.getInstance().init(context.applicationContext)
                        FFmpeg.getInstance().init(context.applicationContext)
                    }.onFailure { err ->
                        val redacted = EngineDiagnostics.redactSecrets(err.message ?: err.javaClass.simpleName)
                        lastEngineErrorDetail = redacted
                        initialized = false
                        engineStateStore.saveNeedsRepair()
                        Log.e(tag, "Repair post-init failed: $redacted")
                        return@withContext YtDlpEngineManager.StateReducer.onInitFailure()
                    }

                    val verifiedVer = YtDlpEngineManager.readValidVersion(ytdlpBinaryFile)
                        ?: repaired.version
                    activeYtDlpVersion = verifiedVer
                    initialized = true
                    lastEngineErrorDetail = null
                    YtDlpEngineManager.saveRollbackCopy(ytdlpBinaryFile, externalBackupFile = ytdlpBackupFile)
                    engineStateStore.saveVerifiedReady(verifiedVer)
                    Log.i(tag, "Engine repaired & verified: ver=$verifiedVer, action=${repaired.action}, cleaned=${repaired.cleanedArtifacts}")
                    YtDlpEngineManager.StateReducer.onRepairSuccess(verifiedVer)
                }
                is YtDlpEngineManager.RecoveryResult.Failed -> {
                    initialized = false
                    lastEngineErrorDetail = EngineDiagnostics.redactSecrets(repaired.reason)
                    engineStateStore.saveNeedsRepair()
                    Log.e(tag, "Engine repair failed: $lastEngineErrorDetail")
                    YtDlpEngineManager.StateReducer.onInitFailure()
                }
            }
        } catch (e: Exception) {
            initialized = false
            lastEngineErrorDetail = EngineDiagnostics.redactSecrets(e.message ?: e.javaClass.simpleName)
            engineStateStore.saveNeedsRepair()
            Log.e(tag, "Engine repair exception: $lastEngineErrorDetail")
            YtDlpEngineManager.StateReducer.onInitFailure()
        } finally {
            engineMutex.withLock {
                engineMaintenanceRunning = false
            }
        }
    }

    /**
     * Safe atomic online stable update (bypasses `YoutubeDLUpdater`'s destructive
     * `FileUtils.deleteDirectory(ytdlpDir)` call completely):
     * 1. Rejects safely if downloads/metadata extraction are active.
     * 2. Runs safe preflight cleanup + verifies working engine & protected backup copy.
     * 3. Fetches latest stable release metadata from GitHub Releases API.
     * 4. Streams asset into `vidspot-engine-staging/yt-dlp.upgrading.<uuid>`, verifies zipapp
     *    version, atomically replaces `yt-dlp`, re-verifies, and updates prefs.
     * 5. On ANY failure, keeps/restores working engine and returns
     *    `UPDATE_FAILED_WORKING_ENGINE_KEPT` with one clear info message.
     */
    suspend fun updateEngine(): EngineStatus = withContext(Dispatchers.IO) {
        val canProceed = engineMutex.withLock {
            if (engineMaintenanceRunning || activeEngineOps > 0) {
                false
            } else {
                engineMaintenanceRunning = true
                true
            }
        }
        if (!canProceed) {
            val currentVer = YtDlpEngineManager.readValidVersion(ytdlpBinaryFile) ?: activeYtDlpVersion
            return@withContext YtDlpEngineManager.StateReducer.onBlockedWhileBusy(
                EngineStatus(
                    state = if (currentVer != null) EngineHealthState.READY else EngineHealthState.NEEDS_REPAIR,
                    version = currentVer
                )
            )
        }
        try {
            // Safe preflight: clean stale artifacts and ensure a verified working binary BEFORE init/update.
            val preflight = initializeEngineLocked()
            val workingVer = preflight.getOrNull()
                ?: YtDlpEngineManager.readValidVersion(ytdlpBinaryFile)
                ?: YtDlpEngineManager.restoreFromBackup(ytdlpBinaryFile, externalBackupFile = ytdlpBackupFile)

            if (workingVer == null) {
                engineStateStore.saveNeedsRepair()
                return@withContext YtDlpEngineManager.StateReducer.onInitFailure()
            }

            YtDlpEngineManager.saveRollbackCopy(ytdlpBinaryFile, externalBackupFile = ytdlpBackupFile)
            activeYtDlpVersion = workingVer

            val releaseMeta = runCatching { fetchLatestStableYtDlpRelease() }
                .onFailure { err ->
                    val redacted = EngineDiagnostics.redactSecrets(err.message ?: err.javaClass.simpleName)
                    lastEngineErrorDetail = redacted
                    Log.w(tag, "yt-dlp release check failed (keeping $workingVer): $redacted")
                }
                .getOrNull()

            if (releaseMeta == null) {
                engineStateStore.saveVerifiedReady(workingVer)
                return@withContext YtDlpEngineManager.StateReducer.onUpdateFailedWorkingKept(workingVer)
            }

            val (latestTag, downloadUrl) = releaseMeta
            if (EngineDiagnostics.compareVersions(latestTag, workingVer) <= 0) {
                lastEngineErrorDetail = null
                engineStateStore.saveVerifiedReady(workingVer)
                return@withContext YtDlpEngineManager.StateReducer.onUpdateSuccess(
                    version = workingVer,
                    infoMessage = "Already on the latest version ($workingVer)."
                )
            }

            val installOutcome = YtDlpEngineManager.installAtomically(
                targetFile = ytdlpBinaryFile,
                externalBackupFile = ytdlpBackupFile,
                stagingDir = ytdlpStagingDir
            ) {
                val conn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "VidSpot-Android")
                }
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("HTTP ${conn.responseCode} while downloading update")
                }
                conn.inputStream
            }

            when (installOutcome) {
                is YtDlpEngineManager.InstallOutcome.Success -> {
                    syncYtDlpVersionPrefs(installOutcome.version)
                    activeYtDlpVersion = installOutcome.version
                    initialized = true
                    lastEngineErrorDetail = null
                    engineStateStore.saveVerifiedReady(installOutcome.version)
                    Log.i(tag, "yt-dlp updated atomically: $workingVer -> ${installOutcome.version}")
                    YtDlpEngineManager.StateReducer.onUpdateSuccess(
                        version = installOutcome.version,
                        infoMessage = "Engine updated successfully (${installOutcome.version})."
                    )
                }
                is YtDlpEngineManager.InstallOutcome.Failure -> {
                    lastEngineErrorDetail = EngineDiagnostics.redactSecrets(installOutcome.reason)
                    Log.w(tag, "yt-dlp atomic update failed: $lastEngineErrorDetail")
                    val check = YtDlpEngineManager.verifyPostUpdateOrRollback(
                        targetFile = ytdlpBinaryFile,
                        externalBackupFile = ytdlpBackupFile,
                        stagingDir = ytdlpStagingDir
                    )
                    if (check is YtDlpEngineManager.RecoveryResult.Ready) {
                        syncYtDlpVersionPrefs(check.version)
                        activeYtDlpVersion = check.version
                        initialized = true
                        engineStateStore.saveVerifiedReady(check.version)
                        YtDlpEngineManager.StateReducer.onUpdateFailedWorkingKept(check.version)
                    } else {
                        initialized = false
                        engineStateStore.saveNeedsRepair()
                        YtDlpEngineManager.StateReducer.onInitFailure()
                    }
                }
            }
        } finally {
            YtDlpEngineManager.cleanupStaleArtifacts(ytdlpBinaryFile.parentFile, ytdlpStagingDir)
            engineMutex.withLock {
                engineMaintenanceRunning = false
            }
        }
    }

    private fun fetchLatestStableYtDlpRelease(): Pair<String, String> {
        val conn = (URL(YTDLP_LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "VidSpot-Android")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("Release check returned HTTP ${conn.responseCode}")
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name").trim()
            if (tag.isBlank()) throw IllegalStateException("Missing tag_name in release metadata")
            val assets = json.optJSONArray("assets") ?: throw IllegalStateException("Missing release assets")
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                if (asset.optString("name") == "yt-dlp") {
                    val url = asset.optString("browser_download_url")
                    if (url.startsWith("https://")) {
                        return tag to url
                    }
                }
            }
            throw IllegalStateException("yt-dlp binary asset not found in release $tag")
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun <T> withEngineUsage(block: suspend () -> T): T {
        while (true) {
            currentCoroutineContext().ensureActive()
            val acquired = engineMutex.withLock {
                if (!engineMaintenanceRunning) {
                    activeEngineOps++
                    true
                } else {
                    false
                }
            }
            if (acquired) break
            delay(120L)
        }
        return try {
            block()
        } finally {
            engineMutex.withLock {
                activeEngineOps = (activeEngineOps - 1).coerceAtLeast(0)
            }
        }
    }

    suspend fun fetchMediaInfo(rawUrl: String): Result<MediaInfoState> = withContext(Dispatchers.IO) {
        val extracted = LinkDetector.extractUrl(rawUrl)
            ?: return@withContext Result.failure(MediaException(MediaError.UnsupportedUrl()))

        val platform = LinkDetector.detectPlatform(extracted)
        if (platform == Platform.UNKNOWN) {
            return@withContext Result.failure(MediaException(MediaError.UnsupportedUrl()))
        }

        var canonicalUrl = LinkDetector.normalizeUrl(extracted)
        if (platform == Platform.INSTAGRAM && LinkDetector.isInstagramShareLink(canonicalUrl)) {
            canonicalUrl = InstagramEmbedExtractor.resolveShareRedirect(canonicalUrl)
        }

        // Direct image URLs (e.g., i.redd.it, i.pinimg.com, direct .jpg/.png/.webp links)
        if (LinkDetector.isDirectImageUrl(canonicalUrl)) {
            val photoOpts = MediaFormatBuilder.buildPhotoOptions(
                directImageUrl = canonicalUrl,
                hasVideoStreams = false,
                label = "Download Photo"
            )
            if (photoOpts.isNotEmpty()) {
                val baseTitle = canonicalUrl.substringAfterLast('/').substringBefore('?').substringBeforeLast('.')
                    .ifBlank { "${platform.displayName}_Photo" }
                return@withContext Result.success(
                    MediaInfoState(
                        sourceUrl = extracted,
                        normalizedUrl = canonicalUrl,
                        platform = platform,
                        contentKind = LinkDetector.detectContentKind(canonicalUrl, platform),
                        isVertical = false,
                        resolutionLabel = "Original Image",
                        title = baseTitle,
                        uploader = platform.displayName,
                        thumbnailUrl = canonicalUrl,
                        durationSeconds = 0L,
                        previewStreamUrl = null,
                        videoOptions = emptyList(),
                        audioOptions = emptyList(),
                        photoOptions = photoOpts,
                        directFallbackUsed = true
                    )
                )
            }
        }

        if (!initialized || !YtDlpEngineManager.isValidEngineArchive(ytdlpBinaryFile)) {
            initializeEngine().getOrElse {
                return@withContext Result.failure(
                    MediaException(
                        MediaError.EngineNeedsRepair(YtDlpEngineManager.sanitizeUiEngineError(it.message)),
                        it
                    )
                )
            }
        }

        val ver = activeYtDlpVersion ?: EngineDiagnostics.readYtDlpVersionFromArchive(ytdlpBinaryFile)
        var lastError: Throwable? = null
        var lastClassified: MediaError? = null

        // Retry with exponential backoff for transient rate-limit / network blips
        for (attempt in 1..(MAX_FETCH_RETRIES + 1)) {
            currentCoroutineContext().ensureActive()
            Log.d(
                tag,
                "fetchMediaInfo attempt=$attempt platform=$platform ytdlp=$ver cookies=${hasAuthorizedCookies()} url=${EngineDiagnostics.redactSecrets(canonicalUrl)}"
            )

            val ytdlpResult = runCatching {
                val request = YoutubeDLRequest(canonicalUrl).apply {
                    addOption("--no-playlist")
                    addOption("--no-warnings")
                    addOption("--geo-bypass")
                    addOption("--socket-timeout", "20")
                    addOption("--retries", "2")
                    if (hasAuthorizedCookies()) {
                        addOption("--cookies", cookiesFile.absolutePath)
                    }
                }

                val info = withEngineUsage { YoutubeDL.getInstance().getInfo(request) }
                val title = info.title?.takeIf { it.isNotBlank() } ?: "Untitled Video"
                val description = info.description.orEmpty().trim()
                val uploader = info.uploader?.takeIf { it.isNotBlank() } ?: platform.displayName
                val isVertical = MediaFormatBuilder.detectIsVertical(info, canonicalUrl)
                val contentKind = if (platform == Platform.OTHER) {
                    val extName = info.extractorKey?.takeIf {
                        it.isNotBlank() && !it.equals("generic", true)
                    } ?: info.extractor?.takeIf {
                        it.isNotBlank() && !it.equals("generic", true)
                    }
                    extName?.replaceFirstChar { it.uppercase() } ?: "Web Video"
                } else {
                    LinkDetector.detectContentKind(canonicalUrl, platform)
                }

                MediaInfoState(
                    sourceUrl = extracted,
                    normalizedUrl = canonicalUrl,
                    platform = platform,
                    contentKind = contentKind,
                    isVertical = isVertical,
                    resolutionLabel = MediaFormatBuilder.detectResolutionSummary(info, isVertical),
                    title = title,
                    description = description,
                    uploader = uploader,
                    viewCount = info.viewCount?.toLongOrNull()?.takeIf { it > 0L },
                    likeCount = info.likeCount?.toLongOrNull()?.takeIf { it > 0L },
                    uploadDate = LinkDetector.formatUploadDate(info.uploadDate),
                    thumbnailUrl = info.thumbnail?.takeIf { it.startsWith("http") },
                    durationSeconds = info.duration.toLong().coerceAtLeast(0L),
                    previewStreamUrl = MediaFormatBuilder.pickPreviewStreamUrl(info),
                    videoOptions = MediaFormatBuilder.buildVideoOptions(info),
                    audioOptions = MediaFormatBuilder.buildAudioOptions(info),
                    photoOptions = emptyList(),
                    directFallbackUsed = false
                )
            }

            if (ytdlpResult.isSuccess) {
                Log.i(tag, "fetchMediaInfo SUCCESS platform=$platform ytdlp=$ver")
                return@withContext ytdlpResult
            }

            lastError = ytdlpResult.exceptionOrNull()
            val redactedErr = EngineDiagnostics.redactSecrets(lastError?.message)
            val classified = InstagramEmbedExtractor.classifyError(redactedErr, platform, ver)
            lastClassified = classified
            Log.w(tag, "fetchMediaInfo FAILED attempt=$attempt category=${classified.category} msg=${redactedErr.take(220)}")

            val shouldRetry = (classified is MediaError.RateLimited || classified is MediaError.NetworkError) &&
                attempt <= MAX_FETCH_RETRIES
            if (shouldRetry) {
                val backoffMs = 1500L * attempt
                Log.d(tag, "Retrying after ${backoffMs}ms backoff...")
                delay(backoffMs)
            } else {
                break
            }
        }

        // Public-only embed fallback for Instagram if yt-dlp could not access a public post
        if (platform == Platform.INSTAGRAM &&
            lastClassified !is MediaError.NetworkError &&
            lastClassified !is MediaError.PrivateAccount
        ) {
            Log.i(tag, "Trying Instagram public embed fallback for ${EngineDiagnostics.redactSecrets(canonicalUrl)}")
            when (val fallback = InstagramEmbedExtractor.fetchPublicEmbed(canonicalUrl)) {
                is InstagramFallbackResult.Success -> return@withContext Result.success(fallback.mediaInfo)
                is InstagramFallbackResult.Failure -> {
                    Log.w(tag, "Instagram embed fallback failed: ${fallback.error.category}")
                    // Prefer the primary classified error when it is more specific (e.g. OutdatedExtractor)
                    val bestErr = if (lastClassified is MediaError.OutdatedExtractor) lastClassified else fallback.error
                    return@withContext Result.failure(MediaException(bestErr, lastError))
                }
            }
        }

        Result.failure(MediaException(lastClassified ?: MediaError.ExtractorError(""), lastError))
    }

    suspend fun downloadMedia(
        taskId: String,
        mediaInfo: MediaInfoState,
        option: DownloadOption,
        tempDir: File,
        onProgress: (ProgressSnapshot) -> Unit
    ): Result<HistoryItem> = withContext(Dispatchers.IO) {
        try {
            tempDir.mkdirs()

            val baseTitle = MediaStoreSaver.sanitizeFilename(mediaInfo.title)
                .ifBlank { "VidSpot_${System.currentTimeMillis()}" }

            val outputFile: File = if (!option.directUrl.isNullOrBlank()) {
                downloadDirectMedia(
                    directUrl = option.directUrl,
                    baseTitle = baseTitle,
                    option = option,
                    tempDir = tempDir,
                    onProgress = onProgress
                )
            } else {
                downloadWithYtDlp(
                    taskId = taskId,
                    sourceUrl = mediaInfo.normalizedUrl.ifBlank { mediaInfo.sourceUrl },
                    baseTitle = baseTitle,
                    option = option,
                    tempDir = tempDir,
                    onProgress = onProgress
                )
            }

            if (!outputFile.exists() || outputFile.length() <= 0L) {
                throw MediaException(
                    MediaError.ExtractorError("Downloaded file is empty or missing. Please retry.")
                )
            }

            val finalBytes = outputFile.length()
            onProgress(
                ProgressSnapshot(
                    progressPercent = 99f,
                    downloadedBytes = finalBytes,
                    totalBytes = finalBytes,
                    speedBytesPerSec = 0L,
                    etaSeconds = 0L,
                    statusMessage = "Saving to device storage...",
                    isProcessing = true
                )
            )

            val finalExt = outputFile.extension.ifBlank { option.extension }
            val (customUri, customLabel) = customFolderUriProvider()
            val saved = MediaStoreSaver.saveToPublicStorage(
                context = context,
                sourceFile = outputFile,
                displayTitle = "${baseTitle}_${option.qualityTag.replace(" ", "_")}",
                extension = finalExt,
                mediaType = option.mediaType,
                customTreeUriString = customUri,
                customFolderLabel = customLabel
            )

            val historyItem = HistoryItem(
                id = UUID.randomUUID().toString(),
                title = mediaInfo.title,
                sourceUrl = mediaInfo.sourceUrl,
                platform = mediaInfo.platform,
                mediaType = option.mediaType,
                qualityTag = option.qualityTag,
                extension = finalExt,
                sizeBytes = saved.sizeBytes,
                mediaUriString = saved.uri.toString(),
                localPath = saved.path,
                thumbnailUrl = mediaInfo.thumbnailUrl,
                timestampMillis = System.currentTimeMillis(),
                uploader = mediaInfo.uploader,
                description = mediaInfo.description,
                durationSeconds = mediaInfo.durationSeconds
            )
            historyStore.add(historyItem)
            runCatching { tempDir.deleteRecursively() }
            Log.i(tag, "downloadMedia SUCCESS task=$taskId bytes=${saved.sizeBytes} ext=$finalExt")
            Result.success(historyItem)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: MediaException) {
            Log.e(tag, "downloadMedia FAILED category=${e.mediaError.category}")
            Result.failure(e)
        } catch (e: Exception) {
            val redacted = EngineDiagnostics.redactSecrets(e.message)
            val classified = InstagramEmbedExtractor.classifyError(redacted, mediaInfo.platform, activeYtDlpVersion)
            Log.e(tag, "downloadMedia FAILED category=${classified.category} msg=${redacted.take(200)}")
            Result.failure(MediaException(classified, e))
        }
    }

    private suspend fun downloadWithYtDlp(
        taskId: String,
        sourceUrl: String,
        baseTitle: String,
        option: DownloadOption,
        tempDir: File,
        onProgress: (ProgressSnapshot) -> Unit
    ): File {
        if (!initialized || !YtDlpEngineManager.isValidEngineArchive(ytdlpBinaryFile)) {
            initializeEngine().getOrThrow()
        }
        val outputTemplate = File(tempDir, "$baseTitle.%(ext)s").absolutePath

        val request = YoutubeDLRequest(sourceUrl).apply {
            addOption("--no-playlist")
            addOption("--no-mtime")
            addOption("--continue")
            addOption("--newline")
            addOption("--no-warnings")
            addOption("--socket-timeout", "20")
            addOption("--retries", "3")
            addOption("--fragment-retries", "3")
            addOption("--retry-sleep", "http:exp=1:8")
            addOption("--progress-template", ProgressParser.YT_DLP_PROGRESS_TEMPLATE)
            if (hasAuthorizedCookies()) {
                addOption("--cookies", cookiesFile.absolutePath)
            }
            addOption("-o", outputTemplate)

            if (option.mediaType == MediaType.AUDIO) {
                addOption("-f", option.formatSelector)
                addOption("-x")
                if (option.extension.equals("mp3", ignoreCase = true)) {
                    addOption("--audio-format", "mp3")
                    addOption("--audio-quality", "${option.audioBitrateKbps ?: 320}K")
                } else {
                    addOption("--audio-format", "m4a")
                    addOption("--audio-quality", "0")
                }
                addOption("--embed-metadata")
            } else {
                addOption("-f", option.formatSelector)
                addOption("--merge-output-format", "mp4")
            }
        }

        onProgress(
            ProgressSnapshot(
                progressPercent = 0f,
                downloadedBytes = 0L,
                totalBytes = option.estimatedSizeBytes ?: 0L,
                speedBytesPerSec = 0L,
                etaSeconds = -1L,
                statusMessage = "Connecting to source..."
            )
        )

        var lastDownloaded = 0L
        var lastTotal = option.estimatedSizeBytes ?: 0L
        var lastSpeed = 0L
        var lastEta = -1L
        var lastPercent = 0f

        withEngineUsage {
            YoutubeDL.getInstance().execute(request, taskId) { progress, etaInSeconds, line ->
                val parsed = ProgressParser.parseLine(line, progress, etaInSeconds)
                if (parsed != null) {
                    if (parsed.downloadedBytes > 0L) lastDownloaded = parsed.downloadedBytes
                    if (parsed.totalBytes > 0L) lastTotal = parsed.totalBytes
                    if (parsed.speedBytesPerSec > 0L) lastSpeed = parsed.speedBytesPerSec
                    if (parsed.etaSeconds >= 0L) lastEta = parsed.etaSeconds
                    if (parsed.progressPercent > 0f) lastPercent = parsed.progressPercent

                    val isProcessing = parsed.statusHint != null
                    val statusMsg = parsed.statusHint
                        ?: if (option.mediaType == MediaType.AUDIO) "Downloading audio..." else "Downloading video..."

                    onProgress(
                        ProgressSnapshot(
                            progressPercent = lastPercent,
                            downloadedBytes = lastDownloaded,
                            totalBytes = lastTotal,
                            speedBytesPerSec = if (isProcessing) 0L else lastSpeed,
                            etaSeconds = if (isProcessing) 0L else lastEta,
                            statusMessage = statusMsg,
                            isProcessing = isProcessing
                        )
                    )
                } else if (progress > 0f) {
                    lastPercent = progress.coerceIn(0f, 100f)
                    onProgress(
                        ProgressSnapshot(
                            progressPercent = lastPercent,
                            downloadedBytes = lastDownloaded,
                            totalBytes = lastTotal,
                            speedBytesPerSec = lastSpeed,
                            etaSeconds = if (etaInSeconds >= 0L) etaInSeconds else lastEta,
                            statusMessage = if (option.mediaType == MediaType.AUDIO) "Downloading audio..." else "Downloading video..."
                        )
                    )
                }
            }
        }

        return tempDir.listFiles()
            ?.filter { it.isFile && it.length() > 0L && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
            ?.maxByOrNull { it.lastModified() }
            ?: throw MediaException(
                MediaError.ExtractorError("Download finished but no valid media file was produced.")
            )
    }

    private suspend fun downloadDirectMedia(
        directUrl: String,
        baseTitle: String,
        option: DownloadOption,
        tempDir: File,
        onProgress: (ProgressSnapshot) -> Unit
    ): File {
        val targetExt = if (option.mediaType == MediaType.PHOTO) option.extension.lowercase().ifBlank { "jpg" } else "mp4"
        val rawPartFile = File(tempDir, "$baseTitle.$targetExt.part")
        val existingBytes = if (rawPartFile.exists()) rawPartFile.length() else 0L

        val conn = (URL(directUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 25_000
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
            if (existingBytes > 0L) {
                setRequestProperty("Range", "bytes=$existingBytes-")
            }
        }

        try {
            val code = conn.responseCode
            if (code == 403 || code == 410 || code == 404) {
                throw MediaException(
                    MediaError.ExpiredMediaUrl("Media URL expired (HTTP $code). Reload and try again.")
                )
            }
            if (code !in 200..299 && code != 206) {
                throw MediaException(MediaError.NetworkError("Server returned HTTP $code"))
            }

            val isResume = code == 206 && existingBytes > 0L
            val contentLength = conn.contentLengthLong
            val totalBytes = when {
                isResume && contentLength > 0L -> existingBytes + contentLength
                contentLength > 0L -> contentLength
                else -> 0L
            }

            var downloaded = if (isResume) existingBytes else 0L
            val startTimeMs = System.currentTimeMillis()
            var lastReportMs = 0L
            val buffer = ByteArray(32 * 1024)

            conn.inputStream.use { input ->
                RandomAccessFile(rawPartFile, "rw").use { raf ->
                    if (isResume) raf.seek(existingBytes) else raf.setLength(0L)
                    var sessionBytes = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        raf.write(buffer, 0, read)
                        downloaded += read
                        sessionBytes += read

                        val now = System.currentTimeMillis()
                        if (now - lastReportMs >= 200L || (totalBytes > 0L && downloaded >= totalBytes)) {
                            lastReportMs = now
                            val elapsedSec = ((now - startTimeMs).coerceAtLeast(1L)) / 1000.0
                            val speed = (sessionBytes / elapsedSec).toLong()
                            val pct = if (totalBytes > 0L) {
                                ((downloaded.toDouble() / totalBytes.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
                            } else 0f
                            val eta = if (totalBytes > 0L && speed > 0L) {
                                ((totalBytes - downloaded).coerceAtLeast(0L) / speed)
                            } else -1L
                            val msg = when (option.mediaType) {
                                MediaType.AUDIO -> "Downloading source video..."
                                MediaType.PHOTO -> "Downloading photo..."
                                MediaType.VIDEO -> "Downloading video..."
                            }
                            onProgress(
                                ProgressSnapshot(
                                    progressPercent = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    speedBytesPerSec = speed,
                                    etaSeconds = eta,
                                    statusMessage = msg
                                )
                            )
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }

        val completedFile = File(tempDir, "$baseTitle.$targetExt")
        if (completedFile.exists()) completedFile.delete()
        if (!rawPartFile.renameTo(completedFile)) {
            rawPartFile.copyTo(completedFile, overwrite = true)
            rawPartFile.delete()
        }

        if (option.mediaType == MediaType.PHOTO) {
            return completedFile
        }

        if (option.mediaType == MediaType.AUDIO) {
            if (!initialized) initializeEngine().getOrThrow()
            val finalSize = completedFile.length()
            onProgress(
                ProgressSnapshot(
                    progressPercent = 96f,
                    downloadedBytes = finalSize,
                    totalBytes = finalSize,
                    speedBytesPerSec = 0L,
                    etaSeconds = 0L,
                    statusMessage = "Extracting ${option.extension.uppercase()} audio with FFmpeg...",
                    isProcessing = true
                )
            )
            val ext = option.extension.lowercase()
            val audioFile = File(tempDir, "$baseTitle.$ext")
            runBundledFfmpeg(completedFile, audioFile, ext, option.audioBitrateKbps ?: 320)
            completedFile.delete()
            return audioFile
        }

        return completedFile
    }

    suspend fun convertLocalVideoToAudio(
        sourceUri: Uri,
        customTitle: String?,
        bitrateKbps: Int,
        outputExt: String,
        onProgress: (Float, String) -> Unit
    ): Result<HistoryItem> = withContext(Dispatchers.IO) {
        val tempDir = File(context.getExternalFilesDir(null), "VidSaver/conv_${UUID.randomUUID()}")
        try {
            if (!initialized) initializeEngine().getOrThrow()
            tempDir.mkdirs()

            onProgress(10f, "Reading video file...")
            val originalName = customTitle?.takeIf { it.isNotBlank() }
                ?: queryDisplayName(sourceUri)
                ?: "Audio_${System.currentTimeMillis()}"
            val baseName = MediaStoreSaver.sanitizeFilename(originalName.substringBeforeLast('.'))
                .ifBlank { "Audio_${System.currentTimeMillis()}" }

            val inputFile = File(tempDir, "input_video.mp4")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(inputFile).use { out ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("Could not open selected video.")

            val ext = outputExt.lowercase()
            val outputFile = File(tempDir, "$baseName.$ext")

            onProgress(35f, "Extracting audio with FFmpeg...")
            withEngineUsage {
                runBundledFfmpeg(inputFile, outputFile, ext, bitrateKbps)
            }

            if (!outputFile.exists() || outputFile.length() == 0L) {
                throw IllegalStateException("Audio conversion failed.")
            }

            onProgress(90f, "Saving audio...")
            val (customUri, customLabel) = customFolderUriProvider()
            val saved = MediaStoreSaver.saveToPublicStorage(
                context = context,
                sourceFile = outputFile,
                displayTitle = "${baseName}_${bitrateKbps}k",
                extension = ext,
                mediaType = MediaType.AUDIO,
                customTreeUriString = customUri,
                customFolderLabel = customLabel
            )

            val item = HistoryItem(
                id = UUID.randomUUID().toString(),
                title = baseName,
                sourceUrl = sourceUri.toString(),
                platform = Platform.OTHER,
                mediaType = MediaType.AUDIO,
                qualityTag = if (ext == "mp3") "MP3 ${bitrateKbps}k" else "M4A Audio",
                extension = ext,
                sizeBytes = saved.sizeBytes,
                mediaUriString = saved.uri.toString(),
                localPath = saved.path,
                thumbnailUrl = null,
                timestampMillis = System.currentTimeMillis()
            )
            historyStore.add(item)
            onProgress(100f, "Audio ready!")
            Result.success(item)
        } catch (e: Exception) {
            Log.e(tag, "Audio conversion failed: ${EngineDiagnostics.redactSecrets(e.message)}")
            Result.failure(e)
        } finally {
            runCatching { tempDir.deleteRecursively() }
        }
    }

    fun cancelDownload(processId: String) {
        if (processId.isNotBlank()) {
            runCatching { YoutubeDL.getInstance().destroyProcessById(processId) }
        }
    }

    private fun runBundledFfmpeg(input: File, output: File, ext: String, bitrateKbps: Int) {
        val nativeDir = File(context.applicationInfo.nativeLibraryDir)
        val ffmpegBinary = File(nativeDir, "libffmpeg.so")
        if (!ffmpegBinary.exists()) {
            throw YoutubeDLException("FFmpeg binary is not available.")
        }

        val packagesDir = File(context.noBackupFilesDir, "youtubedl-android/packages")
        val ffmpegLibDir = File(packagesDir, "ffmpeg/usr/lib")
        val pythonLibDir = File(packagesDir, "python/usr/lib")

        val args = mutableListOf(
            ffmpegBinary.absolutePath,
            "-y",
            "-i", input.absolutePath,
            "-vn"
        )
        if (ext == "mp3") {
            args += listOf("-acodec", "libmp3lame", "-b:a", "${bitrateKbps}k")
        } else {
            args += listOf("-acodec", "aac", "-b:a", "${bitrateKbps}k")
        }
        args += output.absolutePath

        val pb = ProcessBuilder(args).redirectErrorStream(true)
        val env = pb.environment()
        val ldPaths = listOfNotNull(
            ffmpegLibDir.takeIf { it.exists() }?.absolutePath,
            pythonLibDir.takeIf { it.exists() }?.absolutePath,
            nativeDir.absolutePath,
            env["LD_LIBRARY_PATH"]
        ).joinToString(":")
        env["LD_LIBRARY_PATH"] = ldPaths

        val process = pb.start()
        val logOutput = process.inputStream.bufferedReader().readText()
        val exitCode = process.waitFor()
        if (exitCode != 0) {
            Log.e(tag, "FFmpeg exited with $exitCode: ${EngineDiagnostics.redactSecrets(logOutput.takeLast(500))}")
            throw IllegalStateException("Audio conversion failed (code $exitCode).")
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        if (uri.scheme == "file") return uri.lastPathSegment
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }
}
