package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.domain.EngineDiagnostics
import com.ahmednawaz.vidsaver.model.AppLanguage
import com.ahmednawaz.vidsaver.model.MediaError
import com.ahmednawaz.vidsaver.ui.theme.AppStrings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandingRegressionTest {

    @Test
    fun appStringsUseVidSpotWithZeroVidSaverOrProOrBlankEntries() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            val fields = listOf(
                s.tabDownload, s.tabLibrary, s.tabConverter, s.heroTitle, s.heroSubtitle,
                s.smartLinkDetector, s.pastePlaceholder, s.pasteButton, s.detectButton,
                s.detectingFormats, s.shareFlowTitle, s.step1, s.step2, s.step3,
                s.libraryTitle, s.converterTitle, s.settingsTitle, s.guideTitle,
                s.languageLabel, s.themeAccentLabel
            )
            fields.forEach { value ->
                assertTrue("Blank string found for $lang", value.isNotBlank())
                assertFalse("Legacy 'VidSaver' leaked into $lang string: $value", value.contains("VidSaver", ignoreCase = true))
                assertFalse("Legacy 'PRO' leaked into $lang string: $value", Regex("\\bPRO\\b").containsMatchIn(value))
            }
            assertTrue("Expected VidSpot in step2 for $lang", s.step2.contains("VidSpot"))
            assertFalse("Misleading 'WhatsApp' position claim found for $lang: ${s.step2}", s.step2.contains("WhatsApp", ignoreCase = true))
        }
    }

    @Test
    fun diagnosticsReportUsesVidSpotBrandingAndFoldersAndRedactsSecrets() {
        val report = EngineDiagnostics.buildDiagnosticsReport(
            appVersion = "1.6.1",
            versionCode = 10,
            ytdlpVersion = "2026.12.12",
            androidVersion = "15",
            sdkInt = 35,
            deviceModel = "Test Device",
            lastErrorCategory = "LOGIN_REQUIRED token=TOP_SECRET",
            wifiOnly = false,
            maxParallel = 2,
            activeCount = 0,
            completedCount = 3,
            hasAuthorizedCookies = false,
            lastEngineErrorDetail = "yt-dlp.upgrading ENOENT sessionid=HIDDEN_SESSION"
        )
        assertTrue(report.contains("VidSpot Diagnostics"))
        assertTrue(report.contains("Movies/VidSpot"))
        assertTrue(report.contains("Music/VidSpot"))
        assertTrue(report.contains("Pictures/VidSpot"))
        assertTrue(report.contains("Engine Detail:"))
        assertFalse(report.contains("VidSaver"))
        assertFalse(report.contains("TOP_SECRET"))
        assertFalse(report.contains("HIDDEN_SESSION"))
    }

    @Test
    fun privateAccountErrorMentionsVidSpotNotVidSaver() {
        val msg = MediaError.PrivateAccount().userMessage
        assertTrue(msg.contains("VidSpot"))
        assertFalse(msg.contains("VidSaver"))
    }
}
