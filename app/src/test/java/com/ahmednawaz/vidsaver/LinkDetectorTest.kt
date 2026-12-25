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
        val ytUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        assertEquals(Platform.YOUTUBE, LinkDetector.detectPlatform(ytUrl))
        assertEquals("YouTube Video", LinkDetector.detectContentKind(ytUrl, Platform.YOUTUBE))
        assertFalse(LinkDetector.isLikelyVerticalUrl(ytUrl))

        val shortUrl = "https://youtube.com/shorts/abcdef12345"
        assertEquals(Platform.YOUTUBE, LinkDetector.detectPlatform(shortUrl))
        assertEquals("YouTube Short", LinkDetector.detectContentKind(shortUrl, Platform.YOUTUBE))
        assertTrue(LinkDetector.isLikelyVerticalUrl(shortUrl))
        assertEquals(Platform.YOUTUBE, LinkDetector.detectPlatform("https://youtu.be/dQw4w9WgXcQ"))
    }

    @Test
    fun detectsInstagramReelsPostsAndShortLinks() {
        val reelUrl = "https://www.instagram.com/reel/C12345abcDE/"
        assertEquals(Platform.INSTAGRAM, LinkDetector.detectPlatform(reelUrl))
        assertEquals("Instagram Reel", LinkDetector.detectContentKind(reelUrl, Platform.INSTAGRAM))
        assertTrue(LinkDetector.isLikelyVerticalUrl(reelUrl))

        assertEquals(Platform.INSTAGRAM, LinkDetector.detectPlatform("https://instagr.am/p/XYZ123/"))
        assertEquals("Instagram Post", LinkDetector.detectContentKind("https://instagram.com/p/XYZ123/", Platform.INSTAGRAM))
        assertEquals("Instagram Story", LinkDetector.detectContentKind("https://instagram.com/stories/user/123/", Platform.INSTAGRAM))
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
    fun formatsDurationCleanly() {
        assertEquals("00:00", LinkDetector.formatDuration(0))
        assertEquals("02:05", LinkDetector.formatDuration(125))
        assertEquals("1:01:01", LinkDetector.formatDuration(3661))
    }
}
