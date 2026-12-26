package com.ahmednawaz.vidsaver.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.ahmednawaz.vidsaver.model.MediaType
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object MediaStoreSaver {

    private const val FOLDER_NAME = "VidSpot"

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
        mediaType: MediaType,
        customTreeUriString: String? = null,
        customFolderLabel: String? = null
    ): SavedMedia {
        val safeBase = sanitizeCustomBaseName(displayTitle, fallback = "VidSpot_${System.currentTimeMillis()}")
        val cleanExt = extension.lowercase().trimStart('.')
        val mimeType = when (cleanExt) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "opus" -> "audio/opus"
            "wav" -> "audio/wav"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "webm" -> if (mediaType == MediaType.AUDIO) "audio/webm" else "video/webm"
            else -> if (mediaType == MediaType.PHOTO) "image/jpeg" else "video/mp4"
        }

        // Optional user-selected Storage Access Framework folder (supports SD card where Android allows).
        if (!customTreeUriString.isNullOrBlank()) {
            return saveToCustomSafFolder(
                context = context,
                sourceFile = sourceFile,
                baseName = safeBase,
                extension = cleanExt,
                mimeType = mimeType,
                treeUri = Uri.parse(customTreeUriString),
                folderLabel = customFolderLabel
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = when (mediaType) {
                MediaType.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                MediaType.PHOTO -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                MediaType.VIDEO -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val relativeDir = when (mediaType) {
                MediaType.AUDIO -> "${Environment.DIRECTORY_MUSIC}/$FOLDER_NAME"
                MediaType.PHOTO -> "${Environment.DIRECTORY_PICTURES}/$FOLDER_NAME"
                MediaType.VIDEO -> "${Environment.DIRECTORY_MOVIES}/$FOLDER_NAME"
            }

            val existingNames = queryExistingNames(context, collection, relativeDir)
            val fileName = resolveCollisionName(safeBase, cleanExt, existingNames)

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
            val baseDir = when (mediaType) {
                MediaType.AUDIO -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                MediaType.PHOTO -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                MediaType.VIDEO -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            }
            val targetDir = File(baseDir, FOLDER_NAME).apply { mkdirs() }
            val existingNames = targetDir.list()?.toSet().orEmpty()
            val fileName = resolveCollisionName(safeBase, cleanExt, existingNames)
            val targetFile = File(targetDir, fileName)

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

    private fun saveToCustomSafFolder(
        context: Context,
        sourceFile: File,
        baseName: String,
        extension: String,
        mimeType: String,
        treeUri: Uri,
        folderLabel: String?
    ): SavedMedia {
        val resolver = context.contentResolver
        val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)

        // Query existing names inside the chosen SAF folder to resolve collisions cleanly
        val existingNames = runCatching {
            val names = mutableSetOf<String>()
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
            resolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    cursor.getString(0)?.let(names::add)
                }
            }
            names
        }.getOrDefault(emptySet())

        val fileName = resolveCollisionName(baseName, extension, existingNames)
        val createdUri = DocumentsContract.createDocument(resolver, parentDocUri, mimeType, fileName)
            ?: throw IllegalStateException(
                "Could not save to the custom folder. It may have been removed or revoked — reset it in Converter → Settings."
            )

        try {
            resolver.openOutputStream(createdUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("Could not open custom folder output stream.")
        } catch (e: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, createdUri) }
            throw e
        }

        val label = folderLabel?.takeIf { it.isNotBlank() } ?: "Custom Folder"
        return SavedMedia(
            uri = createdUri,
            path = "$label/$fileName",
            sizeBytes = sourceFile.length()
        )
    }

    private fun queryExistingNames(context: Context, collection: Uri, relativeDir: String): Set<String> {
        return runCatching {
            val names = mutableSetOf<String>()
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                arrayOf("$relativeDir%"),
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    while (cursor.moveToNext()) {
                        cursor.getString(idx)?.let { names.add(it) }
                    }
                }
            }
            names
        }.getOrDefault(emptySet())
    }

    fun sanitizeFilename(name: String): String {
        val cleaned = name
            .replace(Regex("""[\\/:*?"<>|\n\r\t]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('.')
        return if (cleaned.length > 80) cleaned.substring(0, 80).trim() else cleaned
    }

    /**
     * Sanitizes a user-supplied custom base filename (stripping any extension suffix accidentally typed
     * if it matches, illegal filesystem characters, leading/trailing dots, and capping length at 80 chars).
     */
    fun sanitizeCustomBaseName(rawName: String?, fallback: String): String {
        val sanitized = sanitizeFilename(rawName.orEmpty())
            .replace(Regex("""\.(?:mp4|mkv|webm|mp3|m4a|jpg|jpeg|png|webp)$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .trim('.')
        return sanitized.ifBlank { sanitizeFilename(fallback).ifBlank { "VidSpot_Media" } }
    }

    /**
     * Resolves filename collisions cleanly: "reel.mp4" -> "reel (1).mp4" -> "reel (2).mp4".
     */
    fun resolveCollisionName(baseName: String, extension: String, existingNames: Set<String>): String {
        val cleanBase = sanitizeCustomBaseName(baseName, "VidSpot_Media")
        val cleanExt = extension.lowercase().trimStart('.')
        val lowerExisting = existingNames.map { it.lowercase() }.toSet()

        val candidate0 = "$cleanBase.$cleanExt"
        if (candidate0.lowercase() !in lowerExisting) return candidate0

        var index = 1
        while (index < 10_000) {
            val next = "$cleanBase ($index).$cleanExt"
            if (next.lowercase() !in lowerExisting) return next
            index++
        }
        return "${cleanBase}_${System.currentTimeMillis()}.$cleanExt"
    }
}
