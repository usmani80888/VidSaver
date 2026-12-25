package com.ahmednawaz.vidsaver.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ahmednawaz.vidsaver.model.EngineStatus
import com.ahmednawaz.vidsaver.ui.VidSaverUiState
import com.ahmednawaz.vidsaver.ui.components.GlassCard
import com.ahmednawaz.vidsaver.ui.components.GradientActionButton
import com.ahmednawaz.vidsaver.ui.theme.AudioAmber
import com.ahmednawaz.vidsaver.ui.theme.AudioAmberSoft
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.ElectricCyan
import com.ahmednawaz.vidsaver.ui.theme.EmeraldSoft
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.PurpleBright
import com.ahmednawaz.vidsaver.ui.theme.SurfaceCardHigh
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.VividPurple
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange

@Composable
fun ToolsScreen(
    uiState: VidSaverUiState,
    bottomContentPadding: PaddingValues,
    onPickVideoAndConvert: (Uri, Int, String) -> Unit,
    onUpdateEngine: () -> Unit,
    onImportCookies: (Uri) -> Unit,
    onRemoveCookies: () -> Unit
) {
    var selectedBitrate by remember { mutableIntStateOf(320) }
    var selectedExt by remember { mutableStateOf("mp3") }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onPickVideoAndConvert(uri, selectedBitrate, selectedExt)
        }
    }

    val cookiesPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onImportCookies(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 18.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Audio Converter",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Convert any video on your phone into studio-quality audio offline",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = WarmOrange,
                secondaryBorder = AudioGold
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(AudioGold, WarmOrange))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = Color(0xFF281600),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Video to MP3 / M4A",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Bundled FFmpeg • Works completely offline",
                                color = AudioGold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = "Select Output Quality",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FormatChoiceCard(
                            title = "MP3 320k",
                            subtitle = "Studio Best",
                            selected = selectedExt == "mp3" && selectedBitrate == 320,
                            modifier = Modifier.weight(1f)
                        ) {
                            selectedExt = "mp3"
                            selectedBitrate = 320
                        }
                        FormatChoiceCard(
                            title = "MP3 192k",
                            subtitle = "Balanced HQ",
                            selected = selectedExt == "mp3" && selectedBitrate == 192,
                            modifier = Modifier.weight(1f)
                        ) {
                            selectedExt = "mp3"
                            selectedBitrate = 192
                        }
                        FormatChoiceCard(
                            title = "M4A Best",
                            subtitle = "Original Fast",
                            selected = selectedExt == "m4a",
                            modifier = Modifier.weight(1f)
                        ) {
                            selectedExt = "m4a"
                            selectedBitrate = 192
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    if (uiState.isConvertingLocal) {
                        Surface(
                            color = AudioAmberSoft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = uiState.convertStatus.ifBlank { "Converting..." },
                                        color = AudioGold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${uiState.convertProgress.toInt()}%",
                                        color = AudioGold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (uiState.convertProgress / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = AudioAmber,
                                    trackColor = SurfaceElevated
                                )
                            }
                        }
                    } else {
                        GradientActionButton(
                            text = "Pick Video from Gallery",
                            icon = Icons.Rounded.VideoLibrary,
                            colors = listOf(WarmOrange, AudioGold),
                            contentColor = Color(0xFF281600),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { videoPicker.launch("video/*") }
                        )
                    }
                }
            }
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = VividPurple,
                secondaryBorder = ElectricCyan
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Download Engine (yt-dlp + FFmpeg)",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = NeonGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(Modifier.height(6.dp))
                    val verText = when (val s = uiState.engineStatus) {
                        is EngineStatus.Ready -> "Version: ${s.version ?: "Installed"} • Active"
                        is EngineStatus.Initializing -> "Initializing engine..."
                        is EngineStatus.Error -> "Error: ${s.message}"
                    }
                    Text(verText, color = NeonGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Instagram, Facebook, and YouTube change their extractors frequently. Update yt-dlp here anytime with one tap — especially if a public Instagram link stops loading.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )

                    if (!uiState.updateMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = EmeraldSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.updateMessage,
                                color = NeonGreen,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = onUpdateEngine,
                        enabled = !uiState.isUpdatingEngine,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanBright)
                    ) {
                        if (uiState.isUpdatingEngine) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = CyanBright
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Updating...", fontSize = 13.sp)
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Update yt-dlp Engine", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // Optional Authorized Cookies (for user-accessible login-gated content)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = if (uiState.hasAuthorizedCookies) NeonGreen else AudioGold.copy(alpha = 0.65f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Authorized Cookies (Optional)",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = if (uiState.hasAuthorizedCookies) EmeraldSoft else SurfaceCardHigh,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (uiState.hasAuthorizedCookies) "Connected" else "Not set",
                                color = if (uiState.hasAuthorizedCookies) NeonGreen else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Only needed when a platform requires login for content your own account can view. Stored strictly in app-private no-backup storage; never uploaded or logged.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )

                    if (!uiState.cookieStatusMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = uiState.cookieStatusMessage,
                                color = if (uiState.hasAuthorizedCookies) NeonGreen else TextPrimary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { cookiesPicker.launch(arrayOf("text/plain", "*/*")) },
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AudioGold.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AudioGold)
                        ) {
                            Text("Import cookies.txt", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        if (uiState.hasAuthorizedCookies) {
                            OutlinedButton(
                                onClick = onRemoveCookies,
                                modifier = Modifier.height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171))
                            ) {
                                Text("Remove", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(PurpleBright.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = PurpleBright, modifier = Modifier.size(17.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("About VidSaver", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Supports publicly accessible Facebook, YouTube, Instagram, and TikTok videos. VidSaver does not bypass private accounts, logins, or access controls.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = if (selected) AudioAmberSoft else SurfaceCardHigh,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) AudioGold else BorderSubtle
        )
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = if (selected) AudioGold else TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subtitle,
                color = if (selected) Color(0xFFFDE68A) else TextSecondary,
                fontSize = 10.sp
            )
        }
    }
}
