package com.ahmednawaz.vidsaver.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.ahmednawaz.vidsaver.model.MediaType
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object MediaStoreSaver {

    private const val FOLDER_NAME = "VidSaver"

    data class SavedMedia(
        val uri: Uri,
        val path: String,
        val sizeBytes: Long
    )

    fun saveToPublicStorage(
        context: Context,
        sourceFile: File,
        displayTitle: String,
        extension: String,
        mediaType: MediaType
    ): SavedMedia {
        val safeBase = sanitizeFilename(displayTitle).ifBlank { "VidSaver_${System.currentTimeMillis()}" }
        val cleanExt = extension.lowercase().trimStart('.')
        val fileName = "$safeBase.$cleanExt"
        val mimeType = when (cleanExt) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "opus" -> "audio/opus"
            "wav" -> "audio/wav"
            "webm" -> if (mediaType == MediaType.AUDIO) "audio/webm" else "video/webm"
            else -> "video/mp4"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (mediaType == MediaType.AUDIO) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val relativeDir = if (mediaType == MediaType.AUDIO) {
                "${Environment.DIRECTORY_MUSIC}/$FOLDER_NAME"
            } else {
                "${Environment.DIRECTORY_MOVIES}/$FOLDER_NAME"
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(collection, values)
                ?: throw IllegalStateException("Could not create entry in MediaStore")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                } ?: throw IllegalStateException("Could not open output stream")

                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)

                val size = sourceFile.length()
                return SavedMedia(
                    uri = uri,
                    path = "$relativeDir/$fileName",
                    sizeBytes = size
                )
            } catch (e: Exception) {
                resolver.delete(uri, null, null)
                throw e
            }
        } else {
            val baseDir = if (mediaType == MediaType.AUDIO) {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
            } else {
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            }
            val targetDir = File(baseDir, FOLDER_NAME).apply { mkdirs() }
            var targetFile = File(targetDir, fileName)
            if (targetFile.exists()) {
                targetFile = File(targetDir, "${safeBase}_${System.currentTimeMillis()}.$cleanExt")
            }

            FileInputStream(sourceFile).use { input ->
                FileOutputStream(targetFile).use { out ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            }

            MediaScannerConnection.scanFile(
                context,
                arrayOf(targetFile.absolutePath),
                arrayOf(mimeType),
                null
            )

            return SavedMedia(
                uri = Uri.fromFile(targetFile),
                path = targetFile.absolutePath,
                sizeBytes = targetFile.length()
            )
        }
    }

    fun sanitizeFilename(name: String): String {
        val cleaned = name
            .replace(Regex("""[\\/:*?"<>|\n\r\t]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return if (cleaned.length > 80) cleaned.substring(0, 80).trim() else cleaned
    }
}
