package com.ahmednawaz.vidsaver

import com.ahmednawaz.vidsaver.model.AppLanguage
import com.ahmednawaz.vidsaver.ui.theme.AppStrings
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStringsLocalizationTest {

    @Test
    fun englishAndUrduBundlesContainZeroBlankStrings() {
        AppLanguage.entries.forEach { lang ->
            val s = AppStrings.forLanguage(lang)
            val fields = listOf(
                s.tabDownload, s.tabLibrary, s.tabConverter, s.heroTitle, s.heroSubtitle,
                s.smartLinkDetector, s.pastePlaceholder, s.pasteButton, s.detectButton,
                s.detectingFormats, s.shareFlowTitle, s.step1, s.step2, s.step3,
                s.libraryTitle, s.converterTitle, s.settingsTitle, s.guideTitle,
                s.languageLabel, s.themeAccentLabel
            )
            assertTrue("Blank string found for $lang", fields.all { it.isNotBlank() })
        }
    }
}
