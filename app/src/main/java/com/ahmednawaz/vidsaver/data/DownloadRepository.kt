package com.ahmednawaz.vidsaver.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.domain.InstagramFallbackResult
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.domain.ProgressParser
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.MediaException
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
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

    private val tag = "DownloadRepository"
    private val historyStore = HistoryStore(context)

    @Volatile
    private var initialized = false

    fun loadHistory(): List<HistoryItem> = historyStore.loadAll()

    fun deleteHistoryItem(item: HistoryItem): List<HistoryItem> {
        runCatching {
            val uri = Uri.parse(item.mediaUriString)
            if (uri.scheme == "content") {
                context.contentResolver.delete(uri, null, null)
            } else if (uri.scheme == "file" && uri.path != null) {
                File(uri.path!!).delete()
            }
        }
        return historyStore.remove(item.id)
    }

    fun taskTempDir(taskId: String): File {
        return File(context.getExternalFilesDir(null), "VidSaver/task_$taskId")
    }

    fun cleanupTempDir(path: String) {
        if (path.isNotBlank()) {
            runCatching { File(path).deleteRecursively() }
        }
    }

    suspend fun initializeEngine(): Result<String?> = withContext(Dispatchers.IO) {
        runCatching {
            if (!initialized) {
                YoutubeDL.getInstance().init(context.applicationContext)
                FFmpeg.getInstance().init(context.applicationContext)
                initialized = true
            }
            YoutubeDL.getInstance().version(context.applicationContext)
        }.onFailure {
            Log.e(tag, "Failed to initialize yt-dlp/ffmpeg", it)
        }
    }

    suspend fun updateEngine(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (!initialized) {
                initializeEngine().getOrThrow()
            }
            val status = YoutubeDL.getInstance()
                .updateYoutubeDL(context.applicationContext, YoutubeDL.UpdateChannel.STABLE)
            when (status) {
                YoutubeDL.UpdateStatus.DONE -> {
                    val ver = YoutubeDL.getInstance().version(context.applicationContext).orEmpty()
                    "Engine updated successfully ($ver)"
                }
                YoutubeDL.UpdateStatus.ALREADY_UP_TO_DATE -> {
                    val ver = YoutubeDL.getInstance().version(context.applicationContext).orEmpty()
                    "Already on the latest version ($ver)"
                }
                else -> "Update did not complete. Please try again."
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

        // Normalize tracking params, /reels/, /username/reel/, instagr.am, and resolve IG /share/ redirects
        var canonicalUrl = LinkDetector.normalizeUrl(extracted)
        if (platform == Platform.INSTAGRAM && LinkDetector.isInstagramShareLink(canonicalUrl)) {
            canonicalUrl = InstagramEmbedExtractor.resolveShareRedirect(canonicalUrl)
        }

        // Primary path: yt-dlp with coherent default fingerprint (no custom UA override)
        val ytdlpResult = runCatching {
            if (!initialized) {
                initializeEngine().getOrThrow()
            }
            val request = YoutubeDLRequest(canonicalUrl).apply {
                addOption("--no-playlist")
                addOption("--no-warnings")
                addOption("--geo-bypass")
                addOption("--socket-timeout", "20")
                addOption("--retries", "2")
            }

            val info = YoutubeDL.getInstance().getInfo(request)
            val title = info.title?.takeIf { it.isNotBlank() } ?: "Untitled Video"
            val description = info.description.orEmpty().trim()
            val uploader = info.uploader?.takeIf { it.isNotBlank() } ?: platform.displayName
            val isVertical = MediaFormatBuilder.detectIsVertical(info, canonicalUrl)

            MediaInfoState(
                sourceUrl = extracted,
                normalizedUrl = canonicalUrl,
                platform = platform,
                contentKind = LinkDetector.detectContentKind(canonicalUrl, platform),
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
                directFallbackUsed = false
            )
        }

        if (ytdlpResult.isSuccess) {
            return@withContext ytdlpResult
        }

        val rawError = ytdlpResult.exceptionOrNull()?.message.orEmpty()
        Log.w(tag, "yt-dlp failed for $canonicalUrl: $rawError")
        val classified = InstagramEmbedExtractor.classifyError(rawError, platform)

        // Public-only fallback for Instagram when yt-dlp hits rate-limit / soft login wall / extractor mismatch
        if (platform == Platform.INSTAGRAM &&
            classified !is MediaError.NetworkError &&
            classified !is MediaError.PrivateAccount
        ) {
            when (val fallback = InstagramEmbedExtractor.fetchPublicEmbed(canonicalUrl)) {
                is InstagramFallbackResult.Success -> return@withContext Result.success(fallback.mediaInfo)
                is InstagramFallbackResult.Failure -> {
                    return@withContext Result.failure(MediaException(fallback.error, ytdlpResult.exceptionOrNull()))
                }
            }
        }

        Result.failure(MediaException(classified, ytdlpResult.exceptionOrNull()))
    }

    /**
     * Downloads a media item with real-time byte count, speed, and ETA.
     * Supports real Pause/Resume by keeping [tempDir] intact on pause (doCleanupOnFailure = false).
     */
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
                .ifBlank { "VidSaver_${System.currentTimeMillis()}" }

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

            // Strictly verify output file exists and is non-empty before reporting success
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
            val saved = MediaStoreSaver.saveToPublicStorage(
                context = context,
                sourceFile = outputFile,
                displayTitle = "${baseTitle}_${option.qualityTag.replace(" ", "_")}",
                extension = finalExt,
                mediaType = option.mediaType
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
                timestampMillis = System.currentTimeMillis()
            )
            historyStore.add(historyItem)
            // Only remove temp directory once the file is verified & saved to MediaStore
            runCatching { tempDir.deleteRecursively() }
            Result.success(historyItem)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: MediaException) {
            Log.e(tag, "Download failed (classified): ${e.mediaError.userTitle}", e)
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(tag, "Download failed", e)
            val classified = InstagramEmbedExtractor.classifyError(e.message, mediaInfo.platform)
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
        if (!initialized) {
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
            addOption("--progress-template", ProgressParser.YT_DLP_PROGRESS_TEMPLATE)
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

        return tempDir.listFiles()
            ?.filter { it.isFile && it.length() > 0L && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
            ?.maxByOrNull { it.lastModified() }
            ?: throw MediaException(
                MediaError.ExtractorError("Download finished but no valid media file was produced.")
            )
    }

    /**
     * Streams a public direct media URL (e.g., Instagram public embed MP4) with HTTP Range resume
     * support, real byte counting, real KB/s / MB/s speed, real ETA, and optional FFmpeg audio extraction.
     */
    private suspend fun downloadDirectMedia(
        directUrl: String,
        baseTitle: String,
        option: DownloadOption,
        tempDir: File,
        onProgress: (ProgressSnapshot) -> Unit
    ): File {
        val rawVideoFile = File(tempDir, "$baseTitle.mp4.part")
        val existingBytes = if (rawVideoFile.exists()) rawVideoFile.length() else 0L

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
                    MediaError.ExpiredOrUnavailable("Media URL expired (HTTP $code). Reload the video and try again.")
                )
            }
            if (code !in 200..299 && code != 206) {
                throw MediaException(
                    MediaError.NetworkError("Server returned HTTP $code")
                )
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
                RandomAccessFile(rawVideoFile, "rw").use { raf ->
                    if (isResume) {
                        raf.seek(existingBytes)
                    } else {
                        raf.setLength(0L)
                    }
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
                            onProgress(
                                ProgressSnapshot(
                                    progressPercent = pct,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    speedBytesPerSec = speed,
                                    etaSeconds = eta,
                                    statusMessage = if (option.mediaType == MediaType.AUDIO) "Downloading source video..." else "Downloading video..."
                                )
                            )
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }

        val completedMp4 = File(tempDir, "$baseTitle.mp4")
        if (completedMp4.exists()) completedMp4.delete()
        if (!rawVideoFile.renameTo(completedMp4)) {
            rawVideoFile.copyTo(completedMp4, overwrite = true)
            rawVideoFile.delete()
        }

        if (option.mediaType == MediaType.AUDIO) {
            if (!initialized) {
                initializeEngine().getOrThrow()
            }
            val finalSize = completedMp4.length()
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
            runBundledFfmpeg(completedMp4, audioFile, ext, option.audioBitrateKbps ?: 320)
            completedMp4.delete()
            return audioFile
        }

        return completedMp4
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
            if (!initialized) {
                initializeEngine().getOrThrow()
            }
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
            runBundledFfmpeg(inputFile, outputFile, ext, bitrateKbps)

            if (!outputFile.exists() || outputFile.length() == 0L) {
                throw IllegalStateException("Audio conversion failed.")
            }

            onProgress(90f, "Saving to Music/VidSaver...")
            val saved = MediaStoreSaver.saveToPublicStorage(
                context = context,
                sourceFile = outputFile,
                displayTitle = "${baseName}_${bitrateKbps}k",
                extension = ext,
                mediaType = MediaType.AUDIO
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
            Log.e(tag, "Audio conversion failed", e)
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
            Log.e(tag, "FFmpeg exited with $exitCode: ${logOutput.takeLast(500)}")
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
