package com.ahmednawaz.vidsaver.data

import android.content.Context
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists non-completed download tasks (Downloading/Paused/Failed) so active and failed
 * tasks survive process recreation with their .part temp directories intact.
 */
class TaskStore(context: Context) {

    private val tasksFile = File(context.filesDir, "download_tasks.json")
    private val lock = Any()

    fun loadAll(): List<DownloadTask> = synchronized(lock) {
        if (!tasksFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(tasksFile.readText(Charsets.UTF_8))
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val rawStatus = runCatching {
                        DownloadStatus.valueOf(obj.optString("status", DownloadStatus.PAUSED.name))
                    }.getOrDefault(DownloadStatus.PAUSED)

                    val restoredStatus = rawStatus.restoredAfterProcessRestart() ?: continue

                    val platform = runCatching {
                        Platform.valueOf(obj.optString("platform", Platform.OTHER.name))
                    }.getOrDefault(Platform.OTHER)
                    val mediaType = runCatching {
                        MediaType.valueOf(obj.optString("mediaType", MediaType.VIDEO.name))
                    }.getOrDefault(MediaType.VIDEO)

                    val optObj = obj.optJSONObject("option") ?: continue
                    val option = DownloadOption(
                        id = optObj.optString("id"),
                        label = optObj.optString("label"),
                        subLabel = optObj.optString("subLabel"),
                        qualityTag = optObj.optString("qualityTag"),
                        mediaType = mediaType,
                        extension = optObj.optString("extension", "mp4"),
                        estimatedSizeBytes = optObj.optLong("estimatedSizeBytes", -1L).takeIf { it > 0L },
                        formatSelector = optObj.optString("formatSelector", "best"),
                        audioBitrateKbps = optObj.optInt("audioBitrateKbps", -1).takeIf { it > 0 },
                        heightTarget = optObj.optInt("heightTarget", -1).takeIf { it > 0 },
                        isAvailableExact = optObj.optBoolean("isAvailableExact", true),
                        directUrl = optObj.optString("directUrl").takeIf { it.isNotBlank() }
                    )

                    val infoObj = obj.optJSONObject("mediaInfo") ?: continue
                    val mediaInfo = MediaInfoState(
                        sourceUrl = infoObj.optString("sourceUrl"),
                        normalizedUrl = infoObj.optString("normalizedUrl"),
                        platform = platform,
                        contentKind = infoObj.optString("contentKind", platform.displayName),
                        isVertical = infoObj.optBoolean("isVertical", false),
                        resolutionLabel = infoObj.optString("resolutionLabel"),
                        title = infoObj.optString("title", "Video"),
                        description = infoObj.optString("description"),
                        uploader = infoObj.optString("uploader", platform.displayName),
                        thumbnailUrl = infoObj.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                        durationSeconds = infoObj.optLong("durationSeconds", 0L),
                        previewStreamUrl = null,
                        videoOptions = listOf(option),
                        audioOptions = emptyList(),
                        directFallbackUsed = infoObj.optBoolean("directFallbackUsed", false)
                    )

                    add(
                        DownloadTask(
                            id = obj.optString("id"),
                            sourceUrl = obj.optString("sourceUrl"),
                            mediaInfo = mediaInfo,
                            option = option,
                            fileName = obj.optString("fileName", "video.mp4"),
                            platform = platform,
                            mediaType = mediaType,
                            qualityTag = obj.optString("qualityTag"),
                            thumbnailUrl = obj.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            status = restoredStatus,
                            progressPercent = obj.optDouble("progressPercent", 0.0).toFloat(),
                            downloadedBytes = obj.optLong("downloadedBytes", 0L),
                            totalBytes = obj.optLong("totalBytes", 0L),
                            speedBytesPerSec = 0L,
                            etaSeconds = -1L,
                            statusMessage = if (restoredStatus == DownloadStatus.PAUSED) {
                                "Paused — tap Resume to continue"
                            } else {
                                obj.optString("statusMessage", "Failed")
                            },
                            errorCategory = obj.optString("errorCategory").takeIf { it.isNotBlank() },
                            errorMessage = obj.optString("errorMessage").takeIf { it.isNotBlank() },
                            tempDirPath = obj.optString("tempDirPath"),
                            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }.sortedByDescending { it.createdAtMillis }
        }.getOrDefault(emptyList())
    }

    fun saveAll(tasks: List<DownloadTask>) = synchronized(lock) {
        val toPersist = tasks.filter {
            it.status != DownloadStatus.COMPLETED && it.status != DownloadStatus.CANCELLED
        }.take(100)

        val array = JSONArray()
        toPersist.forEach { task ->
            val optObj = JSONObject().apply {
                put("id", task.option.id)
                put("label", task.option.label)
                put("subLabel", task.option.subLabel)
                put("qualityTag", task.option.qualityTag)
                put("extension", task.option.extension)
                put("estimatedSizeBytes", task.option.estimatedSizeBytes ?: -1L)
                put("formatSelector", task.option.formatSelector)
                put("audioBitrateKbps", task.option.audioBitrateKbps ?: -1)
                put("heightTarget", task.option.heightTarget ?: -1)
                put("isAvailableExact", task.option.isAvailableExact)
                put("directUrl", task.option.directUrl.orEmpty())
            }
            val infoObj = JSONObject().apply {
                put("sourceUrl", task.mediaInfo.sourceUrl)
                put("normalizedUrl", task.mediaInfo.normalizedUrl)
                put("contentKind", task.mediaInfo.contentKind)
                put("isVertical", task.mediaInfo.isVertical)
                put("resolutionLabel", task.mediaInfo.resolutionLabel)
                put("title", task.mediaInfo.title)
                put("description", task.mediaInfo.description)
                put("uploader", task.mediaInfo.uploader)
                put("thumbnailUrl", task.mediaInfo.thumbnailUrl.orEmpty())
                put("durationSeconds", task.mediaInfo.durationSeconds)
                put("directFallbackUsed", task.mediaInfo.directFallbackUsed)
            }
            array.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("sourceUrl", task.sourceUrl)
                    put("fileName", task.fileName)
                    put("platform", task.platform.name)
                    put("mediaType", task.mediaType.name)
                    put("qualityTag", task.qualityTag)
                    put("thumbnailUrl", task.thumbnailUrl.orEmpty())
                    put("status", task.status.name)
                    put("progressPercent", task.progressPercent.toDouble())
                    put("downloadedBytes", task.downloadedBytes)
                    put("totalBytes", task.totalBytes)
                    put("statusMessage", task.statusMessage)
                    put("errorCategory", task.errorCategory.orEmpty())
                    put("errorMessage", task.errorMessage.orEmpty())
                    put("tempDirPath", task.tempDirPath)
                    put("createdAtMillis", task.createdAtMillis)
                    put("option", optObj)
                    put("mediaInfo", infoObj)
                }
            )
        }
        runCatching {
            val tmp = File(tasksFile.parentFile, "download_tasks.tmp")
            tmp.writeText(array.toString(), Charsets.UTF_8)
            if (tasksFile.exists()) tasksFile.delete()
            if (!tmp.renameTo(tasksFile)) {
                tmp.copyTo(tasksFile, overwrite = true)
                tmp.delete()
            }
        }
    }
}
