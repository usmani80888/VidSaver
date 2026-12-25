package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformDetectionV15Test {

    @Test
    fun detectsAllNewPlatformsAndShortLinks() {
        assertEquals(Platform.PINTEREST, LinkDetector.detectPlatform("https://www.pinterest.com/pin/671669731935966909/"))
        assertEquals(Platform.PINTEREST, LinkDetector.detectPlatform("https://pin.it/abc123"))
        assertEquals(Platform.DAILYMOTION, LinkDetector.detectPlatform("https://www.dailymotion.com/video/x36f6l4"))
        assertEquals(Platform.DAILYMOTION, LinkDetector.detectPlatform("https://dai.ly/x36f6l4"))
        assertEquals(Platform.VIMEO, LinkDetector.detectPlatform("https://vimeo.com/1084537"))
        assertEquals(Platform.VIMEO, LinkDetector.detectPlatform("https://player.vimeo.com/video/1084537"))
        assertEquals(Platform.X, LinkDetector.detectPlatform("https://x.com/CTVJLaidlaw/status/1600649710662213632/video/1"))
        assertEquals(Platform.X, LinkDetector.detectPlatform("https://twitter.com/i/status/1600649710662213632?s=20&t=abc"))
        assertEquals(Platform.REDDIT, LinkDetector.detectPlatform("https://www.reddit.com/r/videos/comments/abc/title/"))
        assertEquals(Platform.REDDIT, LinkDetector.detectPlatform("https://v.redd.it/xyz123"))
    }

    @Test
    fun extractsUrlFromCaptionAndStripsTrackingParams() {
        val raw = "Check this clip! https://twitter.com/user/status/12345?s=20&t=tracking_token&utm_source=share"
        val extracted = LinkDetector.extractUrl(raw)
        val normalized = LinkDetector.normalizeUrl(extracted!!)
        assertEquals("https://x.com/user/status/12345", normalized)

        val pinRaw = "Pin idea https://www.pinterest.com/pin/999/?invite_code=aaa&sfo=1&utm_campaign=x"
        assertEquals("https://www.pinterest.com/pin/999/", LinkDetector.normalizeUrl(LinkDetector.extractUrl(pinRaw)!!))
    }

    @Test
    fun genericPublicLinkAndUnsupportedErrorAreHonest() {
        assertEquals(Platform.OTHER, LinkDetector.detectPlatform("https://example.org/videos/sample.mp4"))
        assertEquals(Platform.UNKNOWN, LinkDetector.detectPlatform("not a url"))
        val err = InstagramEmbedExtractor.classifyError("Unsupported URL: https://example.org/page", Platform.OTHER)
        assertTrue(err is MediaError.UnsupportedUrl)
        assertFalse(err.userTitle.contains("Private", ignoreCase = true))
    }

    @Test
    fun unverifiedLoginGatedPlatformsStayHiddenFromHomeCards() {
        val extra = Platform.verifiedExtraPlatforms
        assertTrue(Platform.PINTEREST in extra)
        assertTrue(Platform.DAILYMOTION in extra)
        assertTrue(Platform.X in extra)
        assertFalse(Platform.VIMEO in extra)
        assertFalse(Platform.REDDIT in extra)
    }
}
