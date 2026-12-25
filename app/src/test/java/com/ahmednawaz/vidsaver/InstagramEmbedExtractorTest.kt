package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramEmbedExtractorTest {

    @Test
    fun classifiesRateLimitAndLoginWallAsNotPrivate() {
        val rateLimitErr = InstagramEmbedExtractor.classifyError(
            "ERROR: [Instagram] DN5uoz: Requested content is not available, rate-limit reached or login required. Use --cookies...",
            Platform.INSTAGRAM
        )
        assertTrue(rateLimitErr is MediaError.RateLimitedOrLoginGate)
        assertTrue(rateLimitErr.suggestUpdate)
        assertTrue(rateLimitErr.canRetry)

        val emptyRespErr = InstagramEmbedExtractor.classifyError(
            "ERROR: [Instagram] ABC123: Instagram sent an empty media response",
            Platform.INSTAGRAM
        )
        assertTrue(emptyRespErr is MediaError.RateLimitedOrLoginGate)
    }

    @Test
    fun classifiesActualPrivateAccountProperly() {
        val err = InstagramEmbedExtractor.classifyError(
            "This account is private. Follow to see their photos and videos.",
            Platform.INSTAGRAM
        )
        assertTrue(err is MediaError.PrivateAccount)
    }

    @Test
    fun classifiesNotFoundAndNetworkErrors() {
        val notFound = InstagramEmbedExtractor.classifyError("HTTP Error 404: Not Found", Platform.INSTAGRAM)
        assertTrue(notFound is MediaError.ExpiredOrUnavailable)

        val net = InstagramEmbedExtractor.classifyError("Unable to resolve host instagram.com", Platform.INSTAGRAM)
        assertTrue(net is MediaError.NetworkError)

        val unsupported = InstagramEmbedExtractor.classifyError("Unsupported URL: https://example.com", Platform.OTHER)
        assertTrue(unsupported is MediaError.UnsupportedUrl)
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
        assertEquals(
            "https://scontent.cdninstagram.com/thumb.jpg?a=1&b=2",
            parsed.thumbnailUrl
        )
    }
}
