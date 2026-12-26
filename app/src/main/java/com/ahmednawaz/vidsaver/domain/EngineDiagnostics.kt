package com.ahmednawaz.vidsaver.domain

import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.util.zip.ZipFile
import java.util.zip.ZipInputStream

object EngineDiagnostics {

    private val versionRegex = Regex("""__version__\s*=\s*['"]([0-9]{4}\.[0-9]{2}\.[0-9]{2}(?:\.[0-9]+)?)['"]""")
    private val secretTokenRegex = Regex(
        """(sessionid|csrftoken|ds_user_id|mid|ig_did|authorization|cookie|token|password|sig|signature)=[^&\s;"']+""",
        RegexOption.IGNORE_CASE
    )
    private val privateUrlRegex = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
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
     * Redacts secrets AND any full URLs for safe engine-failure diagnostics sharing.
     */
    fun redactForDiagnostics(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return privateUrlRegex.replace(redactSecrets(raw), "[URL_REDACTED]")
    }

    /**
     * Reads the real yt-dlp `__version__` from a Python zipapp archive.
     *
     * Android ART's `ZipFile` can reject Python zipapps with a 23-byte `#!/usr/bin/env python3\n`
     * shebang preamble on some OS builds. This uses `ZipFile` first and falls back to locating the
     * `PK\x03\x04` header offset and streaming through `ZipInputStream`.
     */
    fun readYtDlpVersionFromArchive(zipFile: File): String? {
        if (!zipFile.exists() || !zipFile.isFile || zipFile.length() == 0L) return null

        // Fast path: standard ZipFile
        val fromZipFile = runCatching {
            ZipFile(zipFile).use { zf ->
                val entry = zf.getEntry("yt_dlp/version.py") ?: return@use null
                val content = zf.getInputStream(entry).bufferedReader(Charsets.UTF_8).use { it.readText() }
                versionRegex.find(content)?.groupValues?.getOrNull(1)
            }
        }.getOrNull()
        if (!fromZipFile.isNullOrBlank()) return fromZipFile

        // Fallback path: skip shebang preamble up to PK\x03\x04 and read via ZipInputStream
        val pkOffset = findZipLocalHeaderOffset(zipFile) ?: return null
        return runCatching {
            FileInputStream(zipFile).use { fis ->
                if (pkOffset > 0) {
                    var skipped = 0L
                    while (skipped < pkOffset) {
                        val n = fis.skip(pkOffset - skipped)
                        if (n <= 0L) break
                        skipped += n
                    }
                }
                ZipInputStream(BufferedInputStream(fis)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (entry.name == "yt_dlp/version.py") {
                            val text = zis.bufferedReader(Charsets.UTF_8).readText()
                            return@use versionRegex.find(text)?.groupValues?.getOrNull(1)
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                    null
                }
            }
        }.getOrNull()
    }

    /**
     * Checks whether [file] starts with a ZIP local header (`PK\x03\x04`) within the first 256 bytes
     * (allowing a Python shebang line) and contains an End-of-Central-Directory marker (`PK\x05\x06`).
     */
    fun hasValidZipappStructure(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 64L) return false
        val headerOffset = findZipLocalHeaderOffset(file) ?: return false
        if (headerOffset < 0) return false
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val len = raf.length()
                val tailSize = minOf(len, 65_557L).toInt()
                val tail = ByteArray(tailSize)
                raf.seek(len - tailSize)
                raf.readFully(tail)
                for (i in tail.size - 4 downTo 0) {
                    if (tail[i] == 0x50.toByte() &&
                        tail[i + 1] == 0x4B.toByte() &&
                        tail[i + 2] == 0x05.toByte() &&
                        tail[i + 3] == 0x06.toByte()
                    ) {
                        return@use true
                    }
                }
                false
            }
        }.getOrDefault(false)
    }

    fun findZipLocalHeaderOffset(file: File): Long? {
        return runCatching {
            FileInputStream(file).use { fis ->
                val maxScan = minOf(file.length(), 256L).toInt()
                val buf = ByteArray(maxScan)
                val read = fis.read(buf)
                if (read < 4) return@use null
                for (i in 0..read - 4) {
                    if (buf[i] == 0x50.toByte() &&
                        buf[i + 1] == 0x4B.toByte() &&
                        buf[i + 2] == 0x03.toByte() &&
                        buf[i + 3] == 0x04.toByte()
                    ) {
                        return@use i.toLong()
                    }
                }
                null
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
     * Always redacts cookies, tokens, session IDs, and private URLs.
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
        lastEngineErrorDetail: String? = null,
        engineState: String? = null,
        lastEngineStage: String? = null,
        networkStatus: String? = null,
        enginePathsSummary: String? = null
    ): String {
        val raw = buildString {
            appendLine("VidSpot Diagnostics")
            appendLine("-------------------")
            appendLine("App Version: $appVersion ($versionCode)")
            appendLine("Network Status: ${networkStatus?.ifBlank { "unknown" } ?: "unknown"}")
            appendLine("Engine State: ${engineState?.ifBlank { "unknown" } ?: "unknown"}")
            appendLine("yt-dlp Engine: ${ytdlpVersion?.ifBlank { "unknown" } ?: "unknown"}")
            appendLine("Last Engine Stage: ${lastEngineStage?.ifBlank { "NONE" } ?: "NONE"}")
            appendLine("Android: $androidVersion (API $sdkInt)")
            appendLine("Device: $deviceModel")
            appendLine("Last Error Category: ${lastErrorCategory?.ifBlank { "None" } ?: "None"}")
            if (!lastEngineErrorDetail.isNullOrBlank()) {
                appendLine("Engine Detail: ${redactForDiagnostics(lastEngineErrorDetail).take(400)}")
            }
            if (!enginePathsSummary.isNullOrBlank()) {
                appendLine("Engine Paths:")
                appendLine(enginePathsSummary.trimEnd())
            }
            appendLine("Wi-Fi Only: ${if (wifiOnly) "ON" else "OFF"}")
            appendLine("Parallel Limit: $maxParallel")
            appendLine("Active/Queued Tasks: $activeCount")
            appendLine("Completed Library Items: $completedCount")
            appendLine("Cookies Imported: ${if (hasAuthorizedCookies) "Yes (stored on-device)" else "No"}")
            append("Folders: Movies/VidSpot, Music/VidSpot, Pictures/VidSpot")
        }
        return redactForDiagnostics(raw)
    }
}
