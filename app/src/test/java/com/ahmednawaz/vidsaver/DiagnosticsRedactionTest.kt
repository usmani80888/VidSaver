package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.EngineDiagnostics
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsRedactionTest {

    @Test
    fun buildDiagnosticsReportRedactsAllSecretsAndIncludesCoreMetadata() {
        val report = EngineDiagnostics.buildDiagnosticsReport(
            appVersion = "1.4.0",
            versionCode = 5,
            ytdlpVersion = "2026.12.12",
            androidVersion = "15",
            sdkInt = 35,
            deviceModel = "Samsung SM-S928B",
            lastErrorCategory = "RATE_LIMITED sessionid=SECRET123&sig=XYZ999 --cookies /data/secret/cookies.txt",
            wifiOnly = true,
            maxParallel = 2,
            activeCount = 1,
            completedCount = 6,
            hasAuthorizedCookies = true
        )

        assertTrue(report.contains("App Version: 1.4.0 (5)"))
        assertTrue(report.contains("yt-dlp Engine: 2026.12.12"))
        assertTrue(report.contains("Android: 15 (API 35)"))
        assertTrue(report.contains("Wi-Fi Only: ON"))
        assertTrue(report.contains("Parallel Limit: 2"))
        assertTrue(report.contains("sessionid=[REDACTED]"))
        assertTrue(report.contains("sig=[REDACTED]"))
        assertTrue(report.contains("--cookies [PRIVATE_FILE]"))
        assertFalse(report.contains("SECRET123"))
        assertFalse(report.contains("XYZ999"))
        assertFalse(report.contains("/data/secret/cookies.txt"))
    }
}
