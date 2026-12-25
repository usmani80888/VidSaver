package com.ahmednawaz.vidsaver.domain

import java.util.Locale

data class ParsedProgress(
    val progressPercent: Float,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long,
    val etaSeconds: Long,
    val statusHint: String? = null
)

object ProgressParser {

    const val TEMPLATE_PREFIX = "VIDSAVER_PROG|"
    const val YT_DLP_PROGRESS_TEMPLATE =
        "download:${TEMPLATE_PREFIX}%(progress.downloaded_bytes)s|%(progress.total_bytes)s|%(progress.total_bytes_estimate)s|%(progress.speed)s|%(progress.eta)s"

    private val stdDownloadRegex = Regex(
        """\[download]\s+([\d.]+)%\s+of\s+~?\s*([\d.]+\s*[KMGTP]?i?B)(?:\s+at\s+([\d.]+\s*[KMGTP]?i?B/s))?(?:\s+ETA\s+([\d:]+|Unknown))?""",
        RegexOption.IGNORE_CASE
    )

    private val sizeTokenRegex = Regex("""^([\d.]+)\s*([KMGTP]?i?B)$""", RegexOption.IGNORE_CASE)

    fun parseLine(line: String?, fallbackPercent: Float, fallbackEta: Long): ParsedProgress? {
        if (line.isNullOrBlank()) return null

        // 1. Parse exact machine-readable yt-dlp progress template
        val markerIndex = line.indexOf(TEMPLATE_PREFIX)
        if (markerIndex >= 0) {
            val payload = line.substring(markerIndex + TEMPLATE_PREFIX.length).trim()
            val parts = payload.split("|")
            if (parts.size >= 5) {
                val downloaded = parseLongSafe(parts[0])
                val exactTotal = parseLongSafe(parts[1])
                val estimatedTotal = parseLongSafe(parts[2])
                val total = if (exactTotal > 0L) exactTotal else estimatedTotal
                val speed = parseLongSafe(parts[3])
                val eta = parseLongSafe(parts[4], defaultValue = fallbackEta)

                val pct = if (total > 0L && downloaded >= 0L) {
                    ((downloaded.toDouble() / total.toDouble()) * 100.0).toFloat().coerceIn(0f, 100f)
                } else {
                    fallbackPercent.coerceIn(0f, 100f)
                }

                return ParsedProgress(
                    progressPercent = pct,
                    downloadedBytes = downloaded.coerceAtLeast(0L),
                    totalBytes = total.coerceAtLeast(0L),
                    speedBytesPerSec = speed.coerceAtLeast(0L),
                    etaSeconds = eta
                )
            }
        }

        // 2. Fallback: parse standard yt-dlp human progress line
        val m = stdDownloadRegex.find(line)
        if (m != null) {
            val pct = m.groupValues[1].toFloatOrNull() ?: fallbackPercent
            val total = parseSizeBytes(m.groupValues[2])
            val speed = parseSpeedBytesPerSec(m.groupValues[3])
            val eta = parseEtaToken(m.groupValues[4], fallbackEta)
            val downloaded = if (total > 0L) ((pct / 100.0) * total).toLong() else 0L
            return ParsedProgress(
                progressPercent = pct.coerceIn(0f, 100f),
                downloadedBytes = downloaded,
                totalBytes = total,
                speedBytesPerSec = speed,
                etaSeconds = eta
            )
        }

        // 3. Stage status hints
        return when {
            line.contains("[Merger]", ignoreCase = true) || line.contains("Merging formats", ignoreCase = true) ->
                ParsedProgress(98f, 0L, 0L, 0L, 0L, statusHint = "Merging HD video & audio...")
            line.contains("[ExtractAudio]", ignoreCase = true) ->
                ParsedProgress(97f, 0L, 0L, 0L, 0L, statusHint = "Converting to high-quality audio...")
            line.contains("[Metadata]", ignoreCase = true) ->
                ParsedProgress(99f, 0L, 0L, 0L, 0L, statusHint = "Embedding audio metadata...")
            else -> null
        }
    }

    fun formatSpeed(bytesPerSec: Long): String {
        if (bytesPerSec <= 0L) return ""
        val kb = 1024.0
        val mb = kb * 1024.0
        return when {
            bytesPerSec >= mb -> String.format(Locale.US, "%.1f MB/s", bytesPerSec / mb)
            bytesPerSec >= kb -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / kb)
            else -> "$bytesPerSec B/s"
        }
    }

    fun parseSizeBytes(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val m = sizeTokenRegex.find(raw.trim()) ?: return 0L
        val num = m.groupValues[1].toDoubleOrNull() ?: return 0L
        val unit = m.groupValues[2].uppercase(Locale.US)
        val multiplier = when (unit) {
            "B" -> 1.0
            "KB" -> 1000.0
            "KIB" -> 1024.0
            "MB" -> 1_000_000.0
            "MIB" -> 1024.0 * 1024.0
            "GB" -> 1_000_000_000.0
            "GIB" -> 1024.0 * 1024.0 * 1024.0
            "TB" -> 1_000_000_000_000.0
            "TIB" -> 1024.0 * 1024.0 * 1024.0 * 1024.0
            else -> 1.0
        }
        return (num * multiplier).toLong()
    }

    fun parseSpeedBytesPerSec(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val clean = raw.trim().removeSuffix("/s").removeSuffix("/S")
        return parseSizeBytes(clean)
    }

    private fun parseEtaToken(raw: String?, fallback: Long): Long {
        if (raw.isNullOrBlank() || raw.equals("Unknown", ignoreCase = true)) return fallback
        val segments = raw.split(":").mapNotNull { it.toLongOrNull() }
        return when (segments.size) {
            2 -> segments[0] * 60 + segments[1]
            3 -> segments[0] * 3600 + segments[1] * 60 + segments[2]
            else -> fallback
        }
    }

    private fun parseLongSafe(raw: String?, defaultValue: Long = 0L): Long {
        val clean = raw?.trim().orEmpty()
        if (clean.isEmpty() || clean.equals("NA", true) || clean.equals("None", true)) {
            return defaultValue
        }
        return clean.toDoubleOrNull()?.toLong() ?: defaultValue
    }
}
