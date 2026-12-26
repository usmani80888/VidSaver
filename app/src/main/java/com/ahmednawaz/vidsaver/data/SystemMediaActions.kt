package com.ahmednawaz.vidsaver.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import java.io.InputStream

enum class WallpaperTarget(val label: String) {
    HOME("Home Screen"),
    LOCK("Lock Screen"),
    BOTH("Home & Lock")
}

/**
 * Helper for explicit, user-confirmed Ringtone and Wallpaper actions.
 * Never modifies system settings without user tap + confirmation.
 */
object SystemMediaActions {

    fun canWriteSystemSettings(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.System.canWrite(context)
        } else {
            true
        }
    }

    fun setRingtone(context: Context, audioUriString: String): Result<String> {
        return runCatching {
            if (!canWriteSystemSettings(context)) {
                throw SecurityException("Modify system settings permission is required to set a ringtone.")
            }
            val uri = Uri.parse(audioUriString)
            if (uri.toString().isBlank()) {
                throw IllegalArgumentException("Audio file URI is empty.")
            }
            RingtoneManager.setActualDefaultRingtoneUri(
                context,
                RingtoneManager.TYPE_RINGTONE,
                uri
            )
            "Ringtone updated successfully."
        }
    }

    fun decodePreviewBitmap(context: Context, imageUriString: String, maxEdgePx: Int = 1280): Bitmap? {
        return runCatching {
            val uri = Uri.parse(imageUriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / sample > maxEdgePx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            openStream(context, uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }.getOrNull()
    }

    fun setWallpaper(
        context: Context,
        imageUriString: String,
        target: WallpaperTarget
    ): Result<String> {
        return runCatching {
            val bitmap = decodePreviewBitmap(context, imageUriString, maxEdgePx = 2048)
                ?: throw IllegalStateException("Could not decode this photo for wallpaper.")
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val flags = when (target) {
                    WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                    WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
                    WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                }
                wm.setBitmap(bitmap, null, true, flags)
            } else {
                wm.setBitmap(bitmap)
            }
            bitmap.recycle()
            "Wallpaper set for ${target.label}."
        }
    }

    private fun openStream(context: Context, uri: Uri): InputStream? =
        context.contentResolver.openInputStream(uri)
}
