package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.Platform
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LinkDetector {

    private val urlRegex = Regex("""https?://[^\s<>"'\]\)]+""", RegexOption.IGNORE_CASE)

    private val instagramShortcodeRegex = Regex(
        """/(?:[A-Za-z0-9._-]+/)?(?:reel|reels|p|tv)/([A-Za-z0-9_-]+)""",
        RegexOption.IGNORE_CASE
    )

    private val trackingParams = setOf(
        "igsh", "igshid", "utm_source", "utm_medium", "utm_campaign",
        "utm_term", "utm_content", "fbclid", "si", "feature", "rdid", "share_url"
    )

    /**
     * Extracts the first valid HTTP/HTTPS URL from shared text.
     * Facebook, YouTube, and Instagram often prepend captions before the URL.
     */
    fun extractUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val match = urlRegex.find(rawText) ?: return null
        return match.value.trimEnd('.', ',', ';', '!', '?', ')', ']', '}')
    }

    fun detectPlatform(url: String?): Platform {
        if (url.isNullOrBlank()) return Platform.UNKNOWN
        val host = runCatching { URI(url.trim()).host?.lowercase().orEmpty() }.getOrDefault("")
            .removePrefix("www.")
            .removePrefix("m.")
            .removePrefix("mobile.")
            .removePrefix("web.")
            .removePrefix("l.")
            .removePrefix("lm.")

        return when {
            host == "facebook.com" ||
                host.endsWith(".facebook.com") ||
                host == "fb.watch" ||
                host == "fb.gg" ||
                host == "fb.com" ||
                host.endsWith(".fb.com") -> Platform.FACEBOOK

            host == "youtube.com" ||
                host.endsWith(".youtube.com") ||
                host == "youtu.be" -> Platform.YOUTUBE

            host == "instagram.com" ||
                host.endsWith(".instagram.com") ||
                host == "instagr.am" -> Platform.INSTAGRAM

            host == "tiktok.com" ||
                host.endsWith(".tiktok.com") -> Platform.TIKTOK

            url.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true) -> Platform.OTHER

            else -> Platform.UNKNOWN
        }
    }

    /**
     * Canonicalizes social URLs by stripping tracking parameters and converting
     * alternate Instagram paths (/reels/, /username/reel/, /tv/, instagr.am)
     * into standard URLs that extractors handle reliably.
     */
    fun normalizeUrl(rawUrl: String): String {
        val trimmed = extractUrl(rawUrl) ?: rawUrl.trim()
        val platform = detectPlatform(trimmed)

        if (platform == Platform.INSTAGRAM) {
            val path = runCatching { URI(trimmed).path.orEmpty() }.getOrDefault("")
            val shortcodeMatch = instagramShortcodeRegex.find(path)
            if (shortcodeMatch != null) {
                val code = shortcodeMatch.groupValues[1]
                val lowerPath = path.lowercase()
                val segment = when {
                    "/reel/" in lowerPath || "/reels/" in lowerPath -> "reel"
                    else -> "p"
                }
                return "https://www.instagram.com/$segment/$code/"
            }
            // Keep /share/... and /stories/... clean without tracking params
            return stripTrackingParams(trimmed)
        }

        return stripTrackingParams(trimmed)
    }

    fun extractInstagramShortcode(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val path = runCatching { URI(url.trim()).path.orEmpty() }.getOrDefault("")
        return instagramShortcodeRegex.find(path)?.groupValues?.getOrNull(1)
    }

    fun isInstagramShareLink(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return detectPlatform(url) == Platform.INSTAGRAM &&
            url.lowercase().contains("/share/")
    }

    fun stripTrackingParams(url: String): String {
        return runCatching {
            val uri = URI(url)
            val query = uri.rawQuery
            if (query.isNullOrBlank()) {
                url
            } else {
                val kept = query.split("&").filter { pair ->
                    val key = pair.substringBefore("=").lowercase()
                    key.isNotBlank() && key !in trackingParams
                }
                val newQuery = if (kept.isEmpty()) null else kept.joinToString("&")
                URI(uri.scheme, uri.authority, uri.path, newQuery, null).toString()
            }
        }.getOrDefault(url)
    }

    fun detectContentKind(url: String?, platform: Platform): String {
        val lower = url.orEmpty().lowercase()
        return when (platform) {
            Platform.FACEBOOK -> when {
                "/reel/" in lower || "/share/r/" in lower -> "Facebook Reel"
                "/watch" in lower || "fb.watch" in lower -> "Facebook Watch"
                "/videos/" in lower || "/share/v/" in lower -> "Facebook Video"
                else -> "Facebook Media"
            }
            Platform.YOUTUBE -> when {
                "/shorts/" in lower -> "YouTube Short"
                "music.youtube.com" in lower -> "YouTube Music"
                else -> "YouTube Video"
            }
            Platform.INSTAGRAM -> when {
                "/reel/" in lower || "/reels/" in lower || "/share/reel/" in lower -> "Instagram Reel"
                "/stories/" in lower -> "Instagram Story"
                "/tv/" in lower -> "IGTV Video"
                "/p/" in lower || "/share/p/" in lower -> "Instagram Post"
                "/share/" in lower -> "Instagram Link"
                else -> "Instagram Media"
            }
            Platform.TIKTOK -> "TikTok Video"
            Platform.OTHER -> "Web Video"
            Platform.UNKNOWN -> "Video Link"
        }
    }

    fun isLikelyVerticalUrl(url: String?): Boolean {
        val lower = url.orEmpty().lowercase()
        return "/reel/" in lower ||
            "/reels/" in lower ||
            "/shorts/" in lower ||
            "/share/r/" in lower ||
            "/share/reel/" in lower ||
            "/stories/" in lower ||
            "tiktok.com" in lower
    }

    fun isSupportedSocialPlatform(platform: Platform): Boolean {
        return platform == Platform.FACEBOOK ||
            platform == Platform.YOUTUBE ||
            platform == Platform.INSTAGRAM ||
            platform == Platform.TIKTOK
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return "00:00"
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, secs)
        } else {
            "%02d:%02d".format(minutes, secs)
        }
    }

    fun formatEta(etaSeconds: Long): String {
        if (etaSeconds < 0L) return "Calculating..."
        if (etaSeconds == 0L) return "Almost done"
        val hours = etaSeconds / 3600
        val mins = (etaSeconds % 3600) / 60
        val secs = etaSeconds % 60
        return when {
            hours > 0 -> "%dh %02dm left".format(hours, mins)
            mins > 0 -> "%02d:%02d left".format(mins, secs)
            else -> "$secs ${if (secs == 1L) "sec" else "secs"} left"
        }
    }

    fun formatCount(value: Long?): String? {
        if (value == null || value <= 0L) return null
        return when {
            value >= 1_000_000_000L -> String.format(Locale.US, "%.1fB", value / 1_000_000_000.0)
            value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
            value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
            else -> value.toString()
        }
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return ""
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    fun formatUploadDate(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return if (raw.length == 8 && raw.all { it.isDigit() }) {
            "${raw.substring(0, 4)}-${raw.substring(4, 6)}-${raw.substring(6, 8)}"
        } else raw
    }
}
