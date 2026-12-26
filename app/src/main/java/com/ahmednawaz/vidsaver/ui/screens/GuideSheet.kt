package com.ahmednawaz.vidsaver.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.PurpleBright
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange

@Composable
fun GuideDialog(
    title: String,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp),
            color = SurfaceDark,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, null, tint = accentColor, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            Text("VidSpot Quick Guide", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GuideSectionCard(
                        icon = Icons.Rounded.Share,
                        color = accentColor,
                        title = "1. Share Sheet Flow (Fastest)",
                        body = "Open Facebook, Instagram, YouTube, TikTok, X, Dailymotion, or Pinterest → tap Share on any public video or photo → choose VidSpot from the Share Sheet. The app detects the format automatically and shows only real available qualities."
                    )
                    GuideSectionCard(
                        icon = Icons.Rounded.Link,
                        color = CyanBright,
                        title = "2. Copy & Paste Flow",
                        body = "Copy any public link (including supported web-video or direct image links), open VidSpot, tap Paste inside Smart Link Detector, and tap Detect & Load Video."
                    )
                    GuideSectionCard(
                        icon = Icons.Rounded.Folder,
                        color = NeonGreen,
                        title = "3. Where Files Are Saved",
                        body = "• Videos (MP4, up to 2K/4K when offered): Movies/VidSpot\n• Audio (MP3 / M4A): Music/VidSpot\n• Photos (JPG / PNG / WebP): Pictures/VidSpot\nEarlier VidSaver downloads remain visible in Library. All active progress, pause/resume, and completed items live inside Library."
                    )
                    GuideSectionCard(
                        icon = Icons.Rounded.Security,
                        color = WarmOrange,
                        title = "4. Login Required / Rate Limited",
                        body = "• Rate Limited (HTTP 429): Wait 1–2 minutes or switch between Wi-Fi and mobile data, then tap Retry.\n• Login Required: Some platforms require login for certain posts. You may optionally import your own cookies.txt in Converter → Authorized Cookies (stored on-device only).\n• Private / DRM: VidSpot does not bypass privacy restrictions or paywalls."
                    )
                    GuideSectionCard(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        color = PurpleBright,
                        title = "5. Quality & Rename Tips",
                        body = "VidSpot never upscales or invents fake 4K options—1440p/2160p only appear when the source stream truly provides them. Use the optional Save As field before downloading to customize filenames cleanly."
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideSectionCard(
    icon: ImageVector,
    color: Color,
    title: String,
    body: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = SurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = color, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
                Text(title, color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
            Text(body, color = TextSecondary, fontSize = 11.5.sp, lineHeight = 16.5.sp)
        }
    }
}
