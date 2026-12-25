package com.ahmednawaz.vidsaver.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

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
        runCatching {
            if (!initialized) {
                initializeEngine().getOrThrow()
            }
            val cleanUrl = LinkDetector.extractUrl(rawUrl)
                ?: throw IllegalArgumentException("No valid link found. Please paste a Facebook, YouTube, or Instagram video URL.")
            val platform = LinkDetector.detectPlatform(cleanUrl)

            val request = YoutubeDLRequest(cleanUrl).apply {
                addOption("--no-playlist")
                addOption("--no-warnings")
                addOption("--geo-bypass")
            }

            val info = YoutubeDL.getInstance().getInfo(request)
            val title = info.title?.takeIf { it.isNotBlank() } ?: "Untitled Video"
            val uploader = info.uploader?.takeIf { it.isNotBlank() }
                ?: platform.displayName
            val isVertical = MediaFormatBuilder.detectIsVertical(info, cleanUrl)

            MediaInfoState(
                sourceUrl = cleanUrl,
                platform = platform,
                contentKind = LinkDetector.detectContentKind(cleanUrl, platform),
                isVertical = isVertical,
                resolutionLabel = MediaFormatBuilder.detectResolutionSummary(info, isVertical),
                title = title,
                uploader = uploader,
                thumbnailUrl = info.thumbnail?.takeIf { it.startsWith("http") },
                durationSeconds = info.duration.toLong().coerceAtLeast(0L),
                previewStreamUrl = MediaFormatBuilder.pickPreviewStreamUrl(info),
                videoOptions = MediaFormatBuilder.buildVideoOptions(info),
                audioOptions = MediaFormatBuilder.buildAudioOptions(info)
            )
        }
    }

    suspend fun downloadMedia(
        mediaInfo: MediaInfoState,
        option: DownloadOption,
        processId: String,
        onProgress: (Float, Long, String) -> Unit
    ): Result<HistoryItem> = withContext(Dispatchers.IO) {
        val tempDir = File(context.getExternalFilesDir(null), "VidSaver/tmp_${UUID.randomUUID()}")
        try {
            if (!initialized) {
                initializeEngine().getOrThrow()
            }
            tempDir.mkdirs()

            val baseTitle = MediaStoreSaver.sanitizeFilename(mediaInfo.title)
                .ifBlank { "VidSaver_${System.currentTimeMillis()}" }
            val outputTemplate = File(tempDir, "$baseTitle.%(ext)s").absolutePath

            val request = YoutubeDLRequest(mediaInfo.sourceUrl).apply {
                addOption("--no-playlist")
                addOption("--no-mtime")
                addOption("--newline")
                addOption("--no-warnings")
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

            onProgress(1f, -1L, "Starting download...")

            YoutubeDL.getInstance().execute(request, processId) { progress, etaInSeconds, line ->
                val clamped = progress.coerceIn(0f, 100f)
                val statusMsg = when {
                    line.contains("ExtractAudio", ignoreCase = true) ||
                        (line.contains("Destination:", ignoreCase = true) && option.mediaType == MediaType.AUDIO && clamped >= 95f) ->
                        "Converting to high-quality audio..."
                    line.contains("Merger", ignoreCase = true) ->
                        "Merging HD video and audio..."
                    else -> if (option.mediaType == MediaType.AUDIO) "Downloading audio..." else "Downloading video..."
                }
                onProgress(clamped, etaInSeconds, statusMsg)
            }

            val outputFile = tempDir.listFiles()
                ?.filter { it.isFile && it.length() > 0L && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                ?.maxByOrNull { it.lastModified() }
                ?: throw IllegalStateException("Download completed but output file was not found.")

            onProgress(99f, 0L, "Saving to device storage...")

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
            Result.success(historyItem)
        } catch (e: Exception) {
            Log.e(tag, "Download failed", e)
            Result.failure(e)
        } finally {
            runCatching { tempDir.deleteRecursively() }
        }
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
