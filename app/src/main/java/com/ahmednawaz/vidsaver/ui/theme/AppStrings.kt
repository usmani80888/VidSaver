package com.ahmednawaz.vidsaver.ui.theme

import com.ahmednawaz.vidsaver.model.AppLanguage

/**
 * Lightweight English/Urdu string bundle for v1.5.0.
 * Any unfinished Urdu entry falls back to English automatically — never blank.
 */
data class UiStrings(
    val tabDownload: String,
    val tabLibrary: String,
    val tabConverter: String,
    val heroTitle: String,
    val heroSubtitle: String,
    val smartLinkDetector: String,
    val pastePlaceholder: String,
    val pasteButton: String,
    val detectButton: String,
    val detectingFormats: String,
    val shareFlowTitle: String,
    val step1: String,
    val step2: String,
    val step3: String,
    val libraryTitle: String,
    val converterTitle: String,
    val settingsTitle: String,
    val guideTitle: String,
    val languageLabel: String,
    val themeAccentLabel: String
)

object AppStrings {
    val english = UiStrings(
        tabDownload = "Download",
        tabLibrary = "Library",
        tabConverter = "Converter",
        heroTitle = "Download Videos\nfrom Social Media",
        heroSubtitle = "Auto Detect • Facebook • YouTube • Instagram • TikTok",
        smartLinkDetector = "Smart Link Detector",
        pastePlaceholder = "Paste or Share Link Here...",
        pasteButton = "Paste",
        detectButton = "Detect & Load Video",
        detectingFormats = "Detecting formats...",
        shareFlowTitle = "1-Tap Share Sheet Flow",
        step1 = "Tap Share on any Facebook, YouTube, Instagram, or TikTok video",
        step2 = "Pick VidSaver right next to WhatsApp in the Share Sheet",
        step3 = "App auto-detects the format & shows real MP4 / MP3 / Photo options",
        libraryTitle = "Library",
        converterTitle = "Audio Converter",
        settingsTitle = "Download Settings",
        guideTitle = "How to Download",
        languageLabel = "Language",
        themeAccentLabel = "Theme Accent"
    )

    private val urdu = UiStrings(
        tabDownload = "ڈاؤن لوڈ",
        tabLibrary = "لائبریری",
        tabConverter = "کنورٹر",
        heroTitle = "سوشل میڈیا سے\nویڈیوز ڈاؤن لوڈ کریں",
        heroSubtitle = "خودکار شناخت • Facebook • YouTube • Instagram • TikTok",
        smartLinkDetector = "سمارٹ لنک ڈیٹیکٹر",
        pastePlaceholder = "یہاں لنک پیسٹ یا شیئر کریں...",
        pasteButton = "پیسٹ",
        detectButton = "لنک ڈیٹیکٹ کریں",
        detectingFormats = "فارمیٹس تلاش کیے جا رہے ہیں...",
        shareFlowTitle = "1-ٹیپ شیئر شیٹ طریقہ",
        step1 = "Facebook، YouTube، Instagram یا TikTok ویڈیو پر Share دبائیں",
        step2 = "Share Sheet میں WhatsApp کے ساتھ VidSaver منتخب کریں",
        step3 = "ایپ خودکار طریقے سے MP4، MP3 یا Photo آپشنز دکھائے گی",
        libraryTitle = "لائبریری",
        converterTitle = "آڈیو کنورٹر",
        settingsTitle = "ڈاؤن لوڈ سیٹنگز",
        guideTitle = "ڈاؤن لوڈ کرنے کا طریقہ",
        languageLabel = "زبان",
        themeAccentLabel = "تھیم رنگ"
    )

    fun forLanguage(language: AppLanguage): UiStrings {
        val target = when (language) {
            AppLanguage.ENGLISH -> english
            AppLanguage.URDU -> urdu
        }
        // Guarantee zero blank strings by falling back to English field-by-field
        return UiStrings(
            tabDownload = target.tabDownload.ifBlank { english.tabDownload },
            tabLibrary = target.tabLibrary.ifBlank { english.tabLibrary },
            tabConverter = target.tabConverter.ifBlank { english.tabConverter },
            heroTitle = target.heroTitle.ifBlank { english.heroTitle },
            heroSubtitle = target.heroSubtitle.ifBlank { english.heroSubtitle },
            smartLinkDetector = target.smartLinkDetector.ifBlank { english.smartLinkDetector },
            pastePlaceholder = target.pastePlaceholder.ifBlank { english.pastePlaceholder },
            pasteButton = target.pasteButton.ifBlank { english.pasteButton },
            detectButton = target.detectButton.ifBlank { english.detectButton },
            detectingFormats = target.detectingFormats.ifBlank { english.detectingFormats },
            shareFlowTitle = target.shareFlowTitle.ifBlank { english.shareFlowTitle },
            step1 = target.step1.ifBlank { english.step1 },
            step2 = target.step2.ifBlank { english.step2 },
            step3 = target.step3.ifBlank { english.step3 },
            libraryTitle = target.libraryTitle.ifBlank { english.libraryTitle },
            converterTitle = target.converterTitle.ifBlank { english.converterTitle },
            settingsTitle = target.settingsTitle.ifBlank { english.settingsTitle },
            guideTitle = target.guideTitle.ifBlank { english.guideTitle },
            languageLabel = target.languageLabel.ifBlank { english.languageLabel },
            themeAccentLabel = target.themeAccentLabel.ifBlank { english.themeAccentLabel }
        )
    }
}
