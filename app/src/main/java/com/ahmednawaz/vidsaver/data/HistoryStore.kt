package com.ahmednawaz.vidsaver.data

import android.content.Context
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class HistoryStore(context: Context) {

    private val historyFile = File(context.filesDir, "download_history.json")
    private val lock = Any()

    fun loadAll(): List<HistoryItem> = synchronized(lock) {
        if (!historyFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(historyFile.readText(Charsets.UTF_8))
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        HistoryItem(
                            id = obj.optString("id"),
                            title = obj.optString("title", "Video"),
                            sourceUrl = obj.optString("sourceUrl"),
                            platform = runCatching {
                                Platform.valueOf(obj.optString("platform", Platform.OTHER.name))
                            }.getOrDefault(Platform.OTHER),
                            mediaType = runCatching {
                                MediaType.valueOf(obj.optString("mediaType", MediaType.VIDEO.name))
                            }.getOrDefault(MediaType.VIDEO),
                            qualityTag = obj.optString("qualityTag"),
                            extension = obj.optString("extension", "mp4"),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            mediaUriString = obj.optString("mediaUriString"),
                            localPath = obj.optString("localPath"),
                            thumbnailUrl = obj.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                            timestampMillis = obj.optLong("timestampMillis", 0L),
                            uploader = obj.optString("uploader", ""),
                            description = obj.optString("description", ""),
                            durationSeconds = obj.optLong("durationSeconds", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.timestampMillis }
        }.getOrDefault(emptyList())
    }

    fun add(item: HistoryItem): List<HistoryItem> = synchronized(lock) {
        val updated = (listOf(item) + loadAll().filterNot { it.id == item.id }).take(200)
        persist(updated)
        updated
    }

    fun remove(id: String): List<HistoryItem> = synchronized(lock) {
        val updated = loadAll().filterNot { it.id == id }
        persist(updated)
        updated
    }

    fun removeMultiple(ids: Set<String>): List<HistoryItem> = synchronized(lock) {
        val updated = loadAll().filterNot { it.id in ids }
        persist(updated)
        updated
    }

    private fun persist(items: List<HistoryItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("sourceUrl", item.sourceUrl)
                    put("platform", item.platform.name)
                    put("mediaType", item.mediaType.name)
                    put("qualityTag", item.qualityTag)
                    put("extension", item.extension)
                    put("sizeBytes", item.sizeBytes)
                    put("mediaUriString", item.mediaUriString)
                    put("localPath", item.localPath)
                    put("thumbnailUrl", item.thumbnailUrl.orEmpty())
                    put("timestampMillis", item.timestampMillis)
                    put("uploader", item.uploader)
                    put("description", item.description)
                    put("durationSeconds", item.durationSeconds)
                }
            )
        }
        historyFile.writeText(array.toString(), Charsets.UTF_8)
    }
}
