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

// Dark Navy + Neon Green + Cyan + Purple + Orange Palette
val BgDark = Color(0xFF050A18)
val BgNavyDeep = Color(0xFF091026)
val SurfaceDark = Color(0xFF0D1630)
val SurfaceElevated = Color(0xFF132042)
val SurfaceCardHigh = Color(0xFF192852)
val BorderSubtle = Color(0xFF233663)
val BorderBright = Color(0xFF36538F)

// Signature Accents
val NeonGreen = Color(0xFF10F59D)
val EmeraldPrimary = Color(0xFF10D08A)
val EmeraldBright = Color(0xFF34F5B2)
val EmeraldDark = Color(0xFF059669)
val EmeraldSoft = Color(0x2210F59D)

val ElectricCyan = Color(0xFF06B6D4)
val CyanBright = Color(0xFF22D3EE)
val CyanSoft = Color(0x2222D3EE)

val VividPurple = Color(0xFF8B5CF6)
val PurpleBright = Color(0xFFA855F7)
val PurpleSoft = Color(0x248B5CF6)

val WarmOrange = Color(0xFFFB923C)
val AudioAmber = Color(0xFFF59E0B)
val AudioGold = Color(0xFFFBBF24)
val AudioAmberSoft = Color(0x24F59E0B)

// Platform Brand Colors
val FacebookBlue = Color(0xFF1877F2)
val YouTubeRed = Color(0xFFFF0033)
val InstagramPink = Color(0xFFE1306C)
val TikTokCyan = Color(0xFF22D3EE)
val PinterestRed = Color(0xFFE60023)
val DailymotionBlue = Color(0xFF0066DC)
val VimeoCyan = Color(0xFF1AB7EA)
val XSlate = Color(0xFFE2E8F0)
val RedditOrange = Color(0xFFFF4500)
val SnapchatYellow = Color(0xFFFFFC00)
val WhatsAppGreen = Color(0xFF25D366)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF9FB0CE)
val TextMuted = Color(0xFF6B7FA3)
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
    onPrimary = Color(0xFF032116),
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = ElectricCyan,
    onSecondary = Color(0xFF02202A),
    secondaryContainer = CyanSoft,
    onSecondaryContainer = Color(0xFFA5F3FC),
    tertiary = VividPurple,
    onTertiary = Color.White,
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
