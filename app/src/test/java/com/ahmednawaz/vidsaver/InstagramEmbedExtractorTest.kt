package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.EngineDiagnostics
import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramEmbedExtractorTest {

    @Test
    fun distinguishesAllSevenErrorCategoriesAccurately() {
        // 1. Outdated yt-dlp extractor
        val outdated = InstagramEmbedExtractor.classifyError(
            "WARNING: Your yt-dlp version (2025.11.12) is older than 90 days! ERROR: unable to extract shared data",
            Platform.INSTAGRAM,
            activeYtDlpVersion = "2025.11.12"
        )
        assertTrue(outdated is MediaError.OutdatedExtractor)
        assertTrue(outdated.suggestUpdate)

        // 2. True private account
        val privateErr = InstagramEmbedExtractor.classifyError(
            "This account is private. Follow to see their photos and videos.",
            Platform.INSTAGRAM,
            "2026.12.12"
        )
        assertTrue(privateErr is MediaError.PrivateAccount)

        // 3. Login required (NOT falsely labeled Private!)
        val loginErr = InstagramEmbedExtractor.classifyError(
            "ERROR: [Instagram] ABC: Requested content is not available, rate-limit reached or login required. Use --cookies",
            Platform.INSTAGRAM,
            "2026.12.12"
        )
        assertTrue(loginErr is MediaError.LoginRequired)
        assertTrue(loginErr.suggestAuth)

        // 4. Rate limited (HTTP 429)
        val rateErr = InstagramEmbedExtractor.classifyError(
            "HTTP Error 429: Too Many Requests",
            Platform.INSTAGRAM,
            "2026.12.12"
        )
        assertTrue(rateErr is MediaError.RateLimited)

        // 5. Unsupported URL
        val unsupported = InstagramEmbedExtractor.classifyError(
            "Unsupported URL: https://example.com",
            Platform.OTHER,
            "2026.12.12"
        )
        assertTrue(unsupported is MediaError.UnsupportedUrl)

        // 6. Expired / removed media URL
        val expired = InstagramEmbedExtractor.classifyError(
            "HTTP Error 404: Not Found",
            Platform.INSTAGRAM,
            "2026.12.12"
        )
        assertTrue(expired is MediaError.ExpiredMediaUrl)

        // 7. Network error
        val network = InstagramEmbedExtractor.classifyError(
            "Unable to resolve host instagram.com",
            Platform.INSTAGRAM,
            "2026.12.12"
        )
        assertTrue(network is MediaError.NetworkError)
    }

    @Test
    fun parsesDirectVideoUrlFromPublicEmbedHtml() {
        val sampleHtml = """
            <html><head>
            <meta property="og:image" content="https://scontent.cdninstagram.com/thumb.jpg?a=1&amp;b=2" />
            </head><body>
            <script>var data = {"video_url":"https:\/\/scontent.cdninstagram.com\/v\/reel123.mp4?efg=abc\u0026oe=999"};</script>
            </body></html>
        """.trimIndent()
        val parsed = InstagramEmbedExtractor.parseEmbedHtml(
            sampleHtml,
            "https://www.instagram.com/reel/C9xDemo123/",
            "C9xDemo123"
        )
        assertNotNull(parsed)
        assertEquals(Platform.INSTAGRAM, parsed!!.platform)
        assertEquals("Instagram Reel", parsed.contentKind)
        assertTrue(parsed.directFallbackUsed)
        assertEquals(
            "https://scontent.cdninstagram.com/v/reel123.mp4?efg=abc&oe=999",
            parsed.videoOptions.first().directUrl
        )
    }

    @Test
    fun comparesYtDlpVersionsProperly() {
        assertTrue(EngineDiagnostics.compareVersions("2025.11.12", "2026.12.12") < 0)
        assertEquals(0, EngineDiagnostics.compareVersions("2026.12.12", "2026.12.12"))
        assertTrue(EngineDiagnostics.compareVersions("2026.12.22.232701", "2026.12.12") > 0)
        assertTrue(EngineDiagnostics.compareVersions(null, "2026.12.12") < 0)
    }

    @Test
    fun redactsSecretsAndValidatesNetscapeCookies() {
        val raw = "yt-dlp --cookies /data/auth/cookies.txt sessionid=secret123&token=abc"
        val clean = EngineDiagnostics.redactSecrets(raw)
        assertFalse(clean.contains("secret123"))
        assertFalse(clean.contains("abc"))
        assertTrue(clean.contains("[REDACTED]"))
        assertTrue(clean.contains("[PRIVATE_FILE]"))

        val validCookies = """
            # Netscape HTTP Cookie File
            .instagram.com	TRUE	/	TRUE	1893456000	csrftoken	example_csrf_value
        """.trimIndent()
        assertTrue(EngineDiagnostics.isValidNetscapeCookies(validCookies))
        assertFalse(EngineDiagnostics.isValidNetscapeCookies("random plain text file"))
    }
}
