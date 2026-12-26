package com.ahmednawaz.vidsaver.domain

import java.util.zip.ZipFile
import java.io.File

object EngineDiagnostics {

    private val versionRegex = Regex("""__version__\s*=\s*['"]([0-9]{4}\.[0-9]{2}\.[0-9]{2}(?:\.[0-9]+)?)['"]""")
    private val secretTokenRegex = Regex(
        """(sessionid|csrftoken|ds_user_id|mid|ig_did|authorization|cookie|token|password|sig|signature)=[^&\s;"']+""",
        RegexOption.IGNORE_CASE
    )
    private val cookieLineRegex = Regex("""^[^\s#]+\t(TRUE|FALSE)\t/[^\t]*\t(TRUE|FALSE)\t\d+\t[^\t]+\t.*$""", RegexOption.IGNORE_CASE)

    /**
     * Redacts sensitive cookies, tokens, and session identifiers before logging.
     */
    fun redactSecrets(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return secretTokenRegex.replace(raw) { match ->
            "${match.groupValues[1]}=[REDACTED]"
        }.replace(Regex("""--cookies\s+\S+"""), "--cookies [PRIVATE_FILE]")
    }

    /**
     * Reads the real yt-dlp __version__ directly from the zipapp archive.
     */
    fun readYtDlpVersionFromArchive(zipFile: File): String? {
        if (!zipFile.exists() || zipFile.length() == 0L) return null
        return runCatching {
            ZipFile(zipFile).use { zf ->
                val entry = zf.getEntry("yt_dlp/version.py") ?: return@use null
                val content = zf.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
                versionRegex.find(content)?.groupValues?.getOrNull(1)
            }
        }.getOrNull()
    }

    /**
     * Compares two dot-separated yt-dlp date versions (e.g., "2025.11.12" vs "2026.12.12").
     * Returns negative if [installed] < [bundled], 0 if equal, positive if newer.
     */
    fun compareVersions(installed: String?, bundled: String): Int {
        if (installed.isNullOrBlank()) return -1
        val a = installed.trim().split(".").map { it.toIntOrNull() ?: 0 }
        val b = bundled.trim().split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(a.size, b.size)
        for (i in 0 until maxLen) {
            val av = a.getOrElse(i) { 0 }
            val bv = b.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    /**
     * Validates that user-selected text looks like a Netscape-format cookies.txt file.
     * Rejects empty, oversized (>512 KB), or arbitrary non-cookie files.
     */
    fun isValidNetscapeCookies(content: String?): Boolean {
        if (content.isNullOrBlank() || content.length > 512_000) return false
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty()) return false
        val hasHeader = lines.first().startsWith("# Netscape HTTP Cookie File", ignoreCase = true) ||
            lines.first().startsWith("# HTTP Cookie File", ignoreCase = true)
        val validEntries = lines.count { cookieLineRegex.matches(it) }
        return validEntries >= 1 && (hasHeader || validEntries >= 2)
    }

    /**
     * Builds a secret-free diagnostics snapshot suitable for copying/sharing in support reports.
     * Always redacts cookies, tokens, session IDs, and signed query strings.
     */
    fun buildDiagnosticsReport(
        appVersion: String,
        versionCode: Int,
        ytdlpVersion: String?,
        androidVersion: String,
        sdkInt: Int,
        deviceModel: String,
        lastErrorCategory: String?,
        wifiOnly: Boolean,
        maxParallel: Int,
        activeCount: Int,
        completedCount: Int,
        hasAuthorizedCookies: Boolean,
        lastEngineErrorDetail: String? = null
    ): String {
        val raw = buildString {
            appendLine("VidSpot Diagnostics")
            appendLine("-------------------")
            appendLine("App Version: $appVersion ($versionCode)")
            appendLine("yt-dlp Engine: ${ytdlpVersion?.ifBlank { "unknown" } ?: "unknown"}")
            appendLine("Android: $androidVersion (API $sdkInt)")
            appendLine("Device: $deviceModel")
            appendLine("Last Error Category: ${lastErrorCategory?.ifBlank { "None" } ?: "None"}")
            if (!lastEngineErrorDetail.isNullOrBlank()) {
                appendLine("Engine Detail: ${lastEngineErrorDetail.take(260)}")
            }
            appendLine("Wi-Fi Only: ${if (wifiOnly) "ON" else "OFF"}")
            appendLine("Parallel Limit: $maxParallel")
            appendLine("Active/Queued Tasks: $activeCount")
            appendLine("Completed Library Items: $completedCount")
            appendLine("Cookies Imported: ${if (hasAuthorizedCookies) "Yes (stored on-device)" else "No"}")
            append("Folders: Movies/VidSpot, Music/VidSpot, Pictures/VidSpot")
        }
        return redactSecrets(raw)
    }
}
