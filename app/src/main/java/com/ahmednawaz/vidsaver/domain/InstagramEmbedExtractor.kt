package com.ahmednawaz.vidsaver.domain

import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

sealed class InstagramFallbackResult {
    data class Success(val mediaInfo: MediaInfoState) : InstagramFallbackResult()
    data class Failure(val error: MediaError) : InstagramFallbackResult()
}

/**
 * Resolves public Instagram share links, parses Instagram's official unauthenticated
 * embed page as a secondary fallback, and accurately classifies all 7 error types.
 *
 * Strictly public-only: never bypasses private accounts, authentication, or access controls.
 */
object InstagramEmbedExtractor {

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val contextJsonRegex = Regex(
        """\\\"contextJSON\\\":\\\"(.*?)\\\",\\\"gql_data\\\"|contextJSON\s*=\s*"((?:\\.|[^"\\])*)"|"contextJSON"\s*:\s*"((?:\\.|[^"\\])*)"""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    private val directVideoUrlRegex = Regex(
        """"video_url"\s*:\s*"(https?:[^"]+)"""",
        RegexOption.IGNORE_CASE
    )

    private val displayUrlRegex = Regex(
        """"display_url"\s*:\s*"(https?:[^"]+)"""",
        RegexOption.IGNORE_CASE
    )

    private val ogVideoRegex = Regex(
        """<meta[^>]+property=["']og:video(?::secure_url)?["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )

    private val ogImageRegex = Regex(
        """<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE
    )

    fun resolveShareRedirect(url: String): String {
        if (!LinkDetector.isInstagramShareLink(url)) return url
        return runCatching {
            var current = url
            repeat(4) {
                val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty("User-Agent", BROWSER_UA)
                    setRequestProperty("Accept", "text/html,application/xhtml+xml")
                    setRequestProperty("Sec-Fetch-Mode", "navigate")
                }
                val code = conn.responseCode
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (code in 300..399 && !location.isNullOrBlank()) {
                    val resolved = if (location.startsWith("http", true)) {
                        location
                    } else {
                        URL(URL(current), location).toString()
                    }
                    if (resolved.contains("/accounts/login", ignoreCase = true)) {
                        return url
                    }
                    current = LinkDetector.normalizeUrl(resolved)
                    if (LinkDetector.extractInstagramShortcode(current) != null) {
                        return current
                    }
                } else {
                    return current
                }
            }
            current
        }.getOrDefault(url)
    }

    fun fetchPublicEmbed(rawUrl: String): InstagramFallbackResult {
        val resolvedUrl = resolveShareRedirect(LinkDetector.normalizeUrl(rawUrl))
        val shortcode = LinkDetector.extractInstagramShortcode(resolvedUrl)
            ?: return InstagramFallbackResult.Failure(
                if (LinkDetector.isInstagramShareLink(rawUrl)) {
                    MediaError.LoginRequired(
                        "Instagram did not expose the video ID for this share link anonymously."
                    )
                } else {
                    MediaError.UnsupportedUrl("Invalid Instagram link format.")
                }
            )

        val candidates = listOf(
            "https://www.instagram.com/reel/$shortcode/embed/captioned/",
            "https://www.instagram.com/p/$shortcode/embed/captioned/"
        )

        var sawPrivate = false
        var sawNotFound = false
        var sawLoginWall = false

        for (embedUrl in candidates) {
            val response = httpGet(embedUrl) ?: continue
            val (code, body) = response
            if (code == 404) {
                sawNotFound = true
                continue
            }
            if (code == 429) {
                return InstagramFallbackResult.Failure(
                    MediaError.RateLimited("Instagram returned HTTP 429 Too Many Requests.")
                )
            }
            if (body.contains("is_private\":true", true) ||
                body.contains("This account is private", true)
            ) {
                sawPrivate = true
                continue
            }
            if (body.contains("Page Not Found", true) ||
                body.contains("Post isn't available", true) ||
                body.contains("Link may be broken", true)
            ) {
                sawNotFound = true
                continue
            }
            if (body.contains("/accounts/login", true) && !body.contains("video_url", true)) {
                sawLoginWall = true
            }

            val parsed = parseEmbedHtml(body, resolvedUrl, shortcode)
            if (parsed != null) {
                return InstagramFallbackResult.Success(parsed)
            }
        }

        return when {
            sawPrivate -> InstagramFallbackResult.Failure(MediaError.PrivateAccount())
            sawNotFound -> InstagramFallbackResult.Failure(MediaError.ExpiredMediaUrl())
            sawLoginWall -> InstagramFallbackResult.Failure(MediaError.LoginRequired())
            else -> InstagramFallbackResult.Failure(
                MediaError.RateLimited("Instagram returned no public embed stream for this link.")
            )
        }
    }

    internal fun parseEmbedHtml(html: String, canonicalUrl: String, shortcode: String): MediaInfoState? {
        var videoUrl: String? = null
        var thumbUrl: String? = null
        var title = "Instagram Reel ($shortcode)"
        var description = ""
        var uploader = "Instagram"
        var viewCount: Long? = null
        var likeCount: Long? = null
        var width = 0
        var height = 0
        var durationSeconds = 0L

        val ctxMatch = contextJsonRegex.find(html)
        val rawJsonStr = ctxMatch?.groups?.get(1)?.value
            ?: ctxMatch?.groups?.get(2)?.value
            ?: ctxMatch?.groups?.get(3)?.value

        if (!rawJsonStr.isNullOrBlank()) {
            runCatching {
                val unescaped = unescapeJsonString(rawJsonStr)
                val root = JSONObject(unescaped)
                val gql = root.optJSONObject("gql_data") ?: root
                val media = gql.optJSONObject("shortcode_media")
                    ?: gql.optJSONObject("xdt_shortcode_media")
                    ?: root.optJSONObject("context")?.optJSONObject("media")

                if (media != null) {
                    videoUrl = media.optString("video_url").takeIf { it.startsWith("http") }
                    thumbUrl = media.optString("display_url").takeIf { it.startsWith("http") }
                        ?: media.optString("thumbnail_src").takeIf { it.startsWith("http") }
                    viewCount = media.optLong("video_view_count", -1L).takeIf { it > 0L }
                    likeCount = media.optJSONObject("edge_media_preview_like")
                        ?.optLong("count", -1L)?.takeIf { it > 0L }
                    durationSeconds = media.optDouble("video_duration", 0.0).toLong().coerceAtLeast(0L)
                    val dims = media.optJSONObject("dimensions")
                    if (dims != null) {
                        width = dims.optInt("width", 0)
                        height = dims.optInt("height", 0)
                    }
                    val owner = media.optJSONObject("owner")
                    if (owner != null) {
                        val user = owner.optString("username").takeIf { it.isNotBlank() }
                        val full = owner.optString("full_name").takeIf { it.isNotBlank() }
                        uploader = user?.let { "@$it" } ?: full ?: uploader
                    }
                    val captionEdges = media.optJSONObject("edge_media_to_caption")?.optJSONArray("edges")
                    val captionText = captionEdges?.optJSONObject(0)
                        ?.optJSONObject("node")?.optString("text").orEmpty().trim()
                    if (captionText.isNotBlank()) {
                        description = captionText
                        title = captionText.lineSequence().firstOrNull()?.take(90)?.trim().orEmpty()
                            .ifBlank { title }
                    }
                }
            }
        }

        if (videoUrl.isNullOrBlank()) {
            val match = directVideoUrlRegex.find(html)?.groupValues?.getOrNull(1)
            if (!match.isNullOrBlank()) videoUrl = unescapeJsonString(match)
        }
        if (videoUrl.isNullOrBlank()) {
            val ogVid = ogVideoRegex.find(html)?.groupValues?.getOrNull(1)
            if (!ogVid.isNullOrBlank()) videoUrl = decodeHtmlEntities(ogVid)
        }
        if (thumbUrl.isNullOrBlank()) {
            thumbUrl = displayUrlRegex.find(html)?.groupValues?.getOrNull(1)?.let(::unescapeJsonString)
                ?: ogImageRegex.find(html)?.groupValues?.getOrNull(1)?.let(::decodeHtmlEntities)
        }

        if (videoUrl.isNullOrBlank() || !videoUrl!!.startsWith("http", ignoreCase = true)) {
            val photoOpts = MediaFormatBuilder.buildPhotoOptions(
                directImageUrl = thumbUrl,
                hasVideoStreams = false,
                label = "Download Photo"
            )
            if (photoOpts.isNotEmpty() && !canonicalUrl.contains("/reel/", ignoreCase = true)) {
                return MediaInfoState(
                    sourceUrl = canonicalUrl,
                    normalizedUrl = canonicalUrl,
                    platform = Platform.INSTAGRAM,
                    contentKind = "Instagram Photo",
                    isVertical = height > width && width > 0,
                    resolutionLabel = if (width > 0 && height > 0) "${width}x${height} Photo" else "Original Photo",
                    title = if (title.startsWith("Instagram Reel")) "Instagram Photo ($shortcode)" else title,
                    description = description,
                    uploader = uploader,
                    viewCount = null,
                    likeCount = likeCount,
                    uploadDate = null,
                    thumbnailUrl = thumbUrl,
                    durationSeconds = 0L,
                    previewStreamUrl = null,
                    videoOptions = emptyList(),
                    audioOptions = emptyList(),
                    photoOptions = photoOpts,
                    directFallbackUsed = true
                )
            }
            return null
        }

        val isVertical = if (width > 0 && height > 0) height > width else LinkDetector.isLikelyVerticalUrl(canonicalUrl)
        val shortEdge = if (width > 0 && height > 0) minOf(width, height) else 0
        val resLabel = when {
            shortEdge > 0 -> "${shortEdge}p • ${if (isVertical) "9:16 Vertical" else "16:9 Landscape"}"
            isVertical -> "Original MP4 • 9:16 Vertical"
            else -> "Original MP4"
        }
        val qualityLabel = if (shortEdge > 0) "${shortEdge}p" else "Original HD"
        val estAudio320 = if (durationSeconds > 0) (durationSeconds * 320 * 1000L) / 8L else null
        val estAudio192 = if (durationSeconds > 0) (durationSeconds * 192 * 1000L) / 8L else null

        val direct = videoUrl!!
        val videoOptions = listOf(
            DownloadOption(
                id = "ig_direct_mp4",
                label = qualityLabel,
                subLabel = "Public Embed MP4",
                qualityTag = qualityLabel,
                mediaType = MediaType.VIDEO,
                extension = "mp4",
                estimatedSizeBytes = null,
                formatSelector = "best",
                heightTarget = if (shortEdge > 0) shortEdge else 720,
                isAvailableExact = true,
                directUrl = direct
            )
        )
        val audioOptions = listOf(
            DownloadOption(
                id = "ig_audio_mp3_320",
                label = "MP3 320 kbps",
                subLabel = "Studio HQ",
                qualityTag = "MP3 320k",
                mediaType = MediaType.AUDIO,
                extension = "mp3",
                estimatedSizeBytes = estAudio320,
                formatSelector = "bestaudio/best",
                audioBitrateKbps = 320,
                directUrl = direct
            ),
            DownloadOption(
                id = "ig_audio_mp3_192",
                label = "MP3 192 kbps",
                subLabel = "Balanced HQ",
                qualityTag = "MP3 192k",
                mediaType = MediaType.AUDIO,
                extension = "mp3",
                estimatedSizeBytes = estAudio192,
                formatSelector = "bestaudio/best",
                audioBitrateKbps = 192,
                directUrl = direct
            ),
            DownloadOption(
                id = "ig_audio_m4a",
                label = "M4A Best",
                subLabel = "Original Audio",
                qualityTag = "M4A Audio",
                mediaType = MediaType.AUDIO,
                extension = "m4a",
                estimatedSizeBytes = null,
                formatSelector = "bestaudio/best",
                audioBitrateKbps = 128,
                directUrl = direct
            )
        )

        return MediaInfoState(
            sourceUrl = canonicalUrl,
            normalizedUrl = canonicalUrl,
            platform = Platform.INSTAGRAM,
            contentKind = LinkDetector.detectContentKind(canonicalUrl, Platform.INSTAGRAM),
            isVertical = isVertical,
            resolutionLabel = resLabel,
            title = title,
            description = description,
            uploader = uploader,
            viewCount = viewCount,
            likeCount = likeCount,
            uploadDate = null,
            thumbnailUrl = thumbUrl,
            durationSeconds = durationSeconds,
            previewStreamUrl = direct,
            videoOptions = videoOptions,
            audioOptions = audioOptions,
            directFallbackUsed = true
        )
    }

    /**
     * Precisely distinguishes all 7 error categories:
     * Private account, Login required, Rate limited, Outdated yt-dlp,
     * Expired media URL, Network error, and Unsupported URL.
     */
    fun classifyError(rawMessage: String?, platform: Platform, activeYtDlpVersion: String? = null): MediaError {
        val msg = EngineDiagnostics.redactSecrets(rawMessage)
        val lower = msg.lowercase()

        return when {
            // 1. Outdated yt-dlp extractor failure (e.g., stale 2025.x failing Instagram's 2026 parser)
            lower.contains("older than 90 days") ||
                lower.contains("unable to extract shared data") ||
                lower.contains("unable to extract additional data") ||
                lower.contains("please report this issue on") ||
                (activeYtDlpVersion != null && EngineDiagnostics.compareVersions(activeYtDlpVersion, "2026.01.01") < 0 &&
                    platform == Platform.INSTAGRAM && lower.contains("not available")) ->
                MediaError.OutdatedExtractor(msg)

            // 2. True private account / members-only restriction
            lower.contains("this account is private") ||
                lower.contains("content is private") ||
                lower.contains("private video") ||
                lower.contains("private post") ||
                lower.contains("members-only") ||
                lower.contains("subscribers-only") ->
                MediaError.PrivateAccount(msg)

            // 3. Temporary rate limit (HTTP 429 / throttle)
            lower.contains("rate-limit") && !lower.contains("login required") ||
                lower.contains("rate limit") && !lower.contains("login required") ||
                lower.contains("too many requests") ||
                lower.contains("http error 429") ->
                MediaError.RateLimited(msg)

            // 4. Platform explicitly asks for login / authorized cookies
            lower.contains("login required") ||
                lower.contains("locked behind the login") ||
                lower.contains("please log in") ||
                lower.contains("log in to") ||
                lower.contains("sign in to confirm") ||
                lower.contains("use --cookies") ||
                lower.contains("authentication required") ||
                lower.contains("empty media response") ->
                MediaError.LoginRequired(msg)

            // 5. Unsupported URL
            lower.contains("unsupported url") ->
                MediaError.UnsupportedUrl(msg)

            // 6. Network / timeout error
            lower.contains("unable to resolve host") ||
                lower.contains("network is unreachable") ||
                lower.contains("connection reset") ||
                lower.contains("connection refused") ||
                lower.contains("timed out") ||
                lower.contains("timeout") ||
                lower.contains("failed to establish a new connection") ->
                MediaError.NetworkError(msg)

            // 7. Expired / deleted / missing media URL
            lower.contains("403") ||
                lower.contains("404") ||
                lower.contains("410") ||
                lower.contains("not found") ||
                lower.contains("has been removed") ||
                lower.contains("no longer available") ||
                lower.contains("there is no video") ||
                lower.contains("does not exist") ||
                lower.contains("video unavailable") ||
                lower.contains("url expired") ->
                MediaError.ExpiredMediaUrl(msg)

            else ->
                MediaError.ExtractorError(msg.take(220))
        }
    }

    private fun httpGet(urlStr: String): Pair<Int, String>? {
        return runCatching {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("User-Agent", BROWSER_UA)
                setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
                setRequestProperty("Sec-Fetch-Mode", "navigate")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            conn.disconnect()
            code to body
        }.getOrNull()
    }

    private fun unescapeJsonString(raw: String): String {
        return raw
            .replace("\\/", "/")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\u0026", "&")
            .replace("\\u0025", "%")
            .replace("\\u003C", "<")
            .replace("\\u003E", ">")
            .replace("\\n", "\n")
    }

    private fun decodeHtmlEntities(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#x27;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
