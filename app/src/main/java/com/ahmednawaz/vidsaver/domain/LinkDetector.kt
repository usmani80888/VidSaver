package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.Platform
import java.net.URI

object LinkDetector {

    private val urlRegex = Regex("""https?://[^\s<>"'\]\)]+""", RegexOption.IGNORE_CASE)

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
                "/reel/" in lower || "/reels/" in lower -> "Instagram Reel"
                "/stories/" in lower -> "Instagram Story"
                "/tv/" in lower -> "IGTV Video"
                "/p/" in lower -> "Instagram Post"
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
}
