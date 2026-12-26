package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.InstagramEmbedExtractor
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.model.Platform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformDetectionV151Test {

    @Test
    fun detectsAllEightGridPlatformsAndSharedCaptions() {
        val cases = listOf(
            "Check this FB reel https://fb.watch/abc123XYZ/?fbclid=999" to Platform.FACEBOOK,
            "Nice reel https://www.instagram.com/reel/Cxyz1234/?igsh=TRACK" to Platform.INSTAGRAM,
            "Watch short https://youtube.com/shorts/dQw4w9WgXcQ?si=TRACK" to Platform.YOUTUBE,
            "Trending https://vm.tiktok.com/ZM6abc123/?utm_source=copy" to Platform.TIKTOK,
            "Thread https://twitter.com/user/status/1600649710662213632/video/1?s=20&t=abc" to Platform.X,
            "Clip https://dai.ly/x36f6l4?utm_medium=share" to Platform.DAILYMOTION,
            "Pin https://pin.it/6aBcDeF?utm_campaign=pin" to Platform.PINTEREST,
            "Spotlight https://t.snapchat.com/AbCdEf12?sc_referrer=android&share_id=xyz" to Platform.SNAPCHAT
        )

        cases.forEach { (raw, expected) ->
            val extracted = LinkDetector.extractUrl(raw)
            assertEquals("Failed for: $raw", expected, LinkDetector.detectPlatform(extracted))
        }
    }

    @Test
    fun normalizesSnapchatUserSpotlightAndStripsTrackingParams() {
        val raw = "https://www.snapchat.com/@nasa/spotlight/W7_EDlXWTBiXAEEniNoMPwAAYeG9xcGd0ZWd3AZ14BVv0AZ14BQkrAAAAAQ?sc_referrer=share&share_id=12345"
        val normalized = LinkDetector.normalizeUrl(raw)
        assertEquals(
            "https://www.snapchat.com/spotlight/W7_EDlXWTBiXAEEniNoMPwAAYeG9xcGd0ZWd3AZ14BVv0AZ14BQkrAAAAAQ",
            normalized
        )
        assertEquals("Snapchat Spotlight", LinkDetector.detectContentKind(normalized, Platform.SNAPCHAT))
        assertEquals(Platform.SNAPCHAT, LinkDetector.detectPlatform("https://story.snapchat.com/p/abc"))
        assertFalse("Snapchat must stay hidden until anonymous access passes", Platform.SNAPCHAT.isVerifiedForHomeCard)
    }

    @Test
    fun detectsShortAndCountryDomainsForPinterestAndFacebookAndInstagram() {
        assertEquals(Platform.PINTEREST, LinkDetector.detectPlatform("https://uk.pinterest.com/pin/671669731935966909/"))
        assertEquals(Platform.PINTEREST, LinkDetector.detectPlatform("https://in.pinterest.com/pin/123456/"))
        assertEquals(Platform.FACEBOOK, LinkDetector.detectPlatform("https://fb.gg/v/abc123/"))
        assertEquals(Platform.FACEBOOK, LinkDetector.detectPlatform("https://fb.com/watch/?v=123"))
        assertEquals(Platform.INSTAGRAM, LinkDetector.detectPlatform("https://instagr.am/p/aye83DjauH/"))
        assertEquals(Platform.X, LinkDetector.detectPlatform("https://mobile.twitter.com/user/status/123/video/1"))
    }

    @Test
    fun classifiesSnapchat403AndLoginErrorsHonestlyWithoutPrivateLabel() {
        val forbiddenErr = InstagramEmbedExtractor.classifyError(
            rawMessage = "ERROR: [SnapchatSpotlight] W7_EDlX: Unable to download webpage: HTTP Error 403: Forbidden",
            platform = Platform.SNAPCHAT,
            activeYtDlpVersion = "2026.12.12"
        )
        assertFalse("403 must never be classified as PrivateAccount", forbiddenErr is MediaError.PrivateAccount)
        assertTrue("Expected ExpiredMediaUrl for HTTP 403", forbiddenErr is MediaError.ExpiredMediaUrl)

        val loginErr = InstagramEmbedExtractor.classifyError(
            rawMessage = "ERROR: Login required to view this Snapchat story",
            platform = Platform.SNAPCHAT,
            activeYtDlpVersion = "2026.12.12"
        )
        assertTrue("Expected LoginRequired", loginErr is MediaError.LoginRequired)
        assertFalse(loginErr is MediaError.PrivateAccount)
    }
}
