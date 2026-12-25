package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkDetectorTest {

    @Test
    fun extractsAndDetectsFacebookReelFromSharedCaption() {
        val shared = "Watch this cool reel! https://www.facebook.com/share/r/123456789/."
        val url = LinkDetector.extractUrl(shared)
        assertEquals("https://www.facebook.com/share/r/123456789/", url)
        val platform = LinkDetector.detectPlatform(url)
        assertEquals(Platform.FACEBOOK, platform)
        assertEquals("Facebook Reel", LinkDetector.detectContentKind(url, platform))
        assertTrue(LinkDetector.isLikelyVerticalUrl(url))
    }

    @Test
    fun detectsFbWatchAndMobileLinks() {
        assertEquals(Platform.FACEBOOK, LinkDetector.detectPlatform("https://fb.watch/abc123XYZ/"))
        assertEquals(Platform.FACEBOOK, LinkDetector.detectPlatform("https://m.facebook.com/watch/?v=12345"))
        assertEquals(Platform.FACEBOOK, LinkDetector.detectPlatform("https://web.facebook.com/reel/98765"))
    }

    @Test
    fun detectsYouTubeVideosAndShorts() {
        val ytUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&si=tracking123"
        assertEquals(Platform.YOUTUBE, LinkDetector.detectPlatform(ytUrl))
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", LinkDetector.normalizeUrl(ytUrl))
        assertEquals("YouTube Video", LinkDetector.detectContentKind(ytUrl, Platform.YOUTUBE))
        assertFalse(LinkDetector.isLikelyVerticalUrl(ytUrl))

        val shortUrl = "https://youtube.com/shorts/abcdef12345"
        assertEquals(Platform.YOUTUBE, LinkDetector.detectPlatform(shortUrl))
        assertEquals("YouTube Short", LinkDetector.detectContentKind(shortUrl, Platform.YOUTUBE))
        assertTrue(LinkDetector.isLikelyVerticalUrl(shortUrl))
        assertEquals(Platform.YOUTUBE, LinkDetector.detectPlatform("https://youtu.be/dQw4w9WgXcQ"))
    }

    @Test
    fun normalizesAllInstagramUrlFormats() {
        assertEquals(
            "https://www.instagram.com/reel/C12345abcDE/",
            LinkDetector.normalizeUrl("https://www.instagram.com/reel/C12345abcDE/?igsh=xyz123&utm_source=ig_web_copy_link")
        )
        assertEquals(
            "https://www.instagram.com/reel/C12345abcDE/",
            LinkDetector.normalizeUrl("https://www.instagram.com/reels/C12345abcDE/")
        )
        assertEquals(
            "https://www.instagram.com/reel/C12345abcDE/",
            LinkDetector.normalizeUrl("https://www.instagram.com/some_creator/reel/C12345abcDE/?igsh=abc")
        )
        assertEquals(
            "https://www.instagram.com/p/XYZ123/",
            LinkDetector.normalizeUrl("https://instagr.am/p/XYZ123/?igshid=test")
        )
        assertEquals(
            "https://www.instagram.com/p/TV987/",
            LinkDetector.normalizeUrl("https://www.instagram.com/tv/TV987/")
        )
        assertTrue(LinkDetector.isInstagramShareLink("https://www.instagram.com/share/reel/abc123/"))
        assertEquals("C12345abcDE", LinkDetector.extractInstagramShortcode("https://www.instagram.com/reel/C12345abcDE/"))
    }

    @Test
    fun detectsTikTokLinks() {
        assertEquals(Platform.TIKTOK, LinkDetector.detectPlatform("https://vm.tiktok.com/ZM123456/"))
        assertTrue(LinkDetector.isSupportedSocialPlatform(Platform.TIKTOK))
    }

    @Test
    fun returnsNullWhenNoUrlPresent() {
        assertNull(LinkDetector.extractUrl("Plain text without any link"))
        assertEquals(Platform.UNKNOWN, LinkDetector.detectPlatform("not a url"))
    }

    @Test
    fun formatsDurationEtaCountsAndDate() {
        assertEquals("00:00", LinkDetector.formatDuration(0))
        assertEquals("02:05", LinkDetector.formatDuration(125))
        assertEquals("1:01:01", LinkDetector.formatDuration(3661))
        assertEquals("3 secs left", LinkDetector.formatEta(3))
        assertEquals("01:25 left", LinkDetector.formatEta(85))
        assertEquals("Calculating...", LinkDetector.formatEta(-1))
        assertEquals("74.0K", LinkDetector.formatCount(74_000))
        assertEquals("2.4M", LinkDetector.formatCount(2_400_000))
        assertEquals("2026-12-25", LinkDetector.formatUploadDate("20261225"))
    }
}
