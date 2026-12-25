package com.ahmednawaz.vidsaver.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Flagship Midnight Obsidian Palette
val BgDark = Color(0xFF070B14)
val SurfaceDark = Color(0xFF0F172A)
val SurfaceElevated = Color(0xFF16213A)
val SurfaceCardHigh = Color(0xFF1C2B4B)
val BorderSubtle = Color(0xFF233352)
val BorderBright = Color(0xFF334973)

// Signature Accents
val EmeraldPrimary = Color(0xFF10B981)
val EmeraldBright = Color(0xFF34D399)
val TealAccent = Color(0xFF14B8A6)
val EmeraldDark = Color(0xFF047857)
val EmeraldSoft = Color(0x2010B981)

val AudioAmber = Color(0xFFF59E0B)
val AudioGold = Color(0xFFFBBF24)
val AudioAmberSoft = Color(0x20F59E0B)

// Platform Brand Colors
val FacebookBlue = Color(0xFF1877F2)
val YouTubeRed = Color(0xFFFF0033)
val InstagramPink = Color(0xFFE1306C)
val TikTokCyan = Color(0xFF22D3EE)
val WhatsAppGreen = Color(0xFF25D366)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)
val ErrorRed = Color(0xFFF87171)
val ErrorBg = Color(0x22EF4444)

private val VidSaverTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
        color = TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = TextPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        color = TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        color = TextSecondary
    )
)

private val VidSaverDarkColors = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF022015),
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = AudioAmber,
    onSecondary = Color(0xFF281600),
    secondaryContainer = AudioAmberSoft,
    onSecondaryContainer = Color(0xFFFDE68A),
    background = BgDark,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    error = ErrorRed,
    onError = Color.White
)

@Composable
fun VidSaverTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VidSaverDarkColors,
        typography = VidSaverTypography,
        content = content
    )
}
