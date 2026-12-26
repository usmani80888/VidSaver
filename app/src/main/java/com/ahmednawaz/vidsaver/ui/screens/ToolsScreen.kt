package com.ahmednawaz.vidsaver.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.ahmednawaz.vidsaver.BuildConfig
import com.ahmednawaz.vidsaver.model.AppLanguage
import com.ahmednawaz.vidsaver.model.DefaultQuality
import com.ahmednawaz.vidsaver.model.EngineHealthState
import com.ahmednawaz.vidsaver.model.EngineStatus
import com.ahmednawaz.vidsaver.model.ThemeAccent
import com.ahmednawaz.vidsaver.ui.VidSaverUiState
import com.ahmednawaz.vidsaver.ui.components.GlassCard
import com.ahmednawaz.vidsaver.ui.components.GradientActionButton
import com.ahmednawaz.vidsaver.ui.components.VidSpotLogoMark
import com.ahmednawaz.vidsaver.ui.theme.AudioAmber
import com.ahmednawaz.vidsaver.ui.theme.AudioAmberSoft
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.CyanSoft
import com.ahmednawaz.vidsaver.ui.theme.ElectricCyan
import com.ahmednawaz.vidsaver.ui.theme.EmeraldSoft
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.PurpleBright
import com.ahmednawaz.vidsaver.ui.theme.SurfaceCardHigh
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.UiStrings
import com.ahmednawaz.vidsaver.ui.theme.VividPurple
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange

@Composable
fun ToolsScreen(
    uiState: VidSaverUiState,
    strings: UiStrings,
    bottomContentPadding: PaddingValues,
    onPickVideoAndConvert: (Uri, Int, String) -> Unit,
    onSetDefaultQuality: (DefaultQuality) -> Unit,
    onSetWifiOnly: (Boolean) -> Unit,
    onSetMaxParallelDownloads: (Int) -> Unit,
    onSetThemeAccent: (ThemeAccent) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onOpenGuide: () -> Unit,
    onUpdateEngine: () -> Unit,
    onRepairEngine: () -> Unit = {},
    onImportCookies: (Uri) -> Unit,
    onRemoveCookies: () -> Unit,
    onCopyDiagnostics: () -> Unit,
    onPlayConvertedAudio: (com.ahmednawaz.vidsaver.model.HistoryItem) -> Unit = {},
    onPickCustomFolder: () -> Unit = {},
    onResetCustomFolder: () -> Unit = {},
    scrollToEngineTrigger: Long = 0L
) {
    var selectedBitrate by remember { mutableIntStateOf(320) }
    var selectedExt by remember { mutableStateOf("mp3") }
    val listState = rememberLazyListState()

    LaunchedEffect(scrollToEngineTrigger) {
        if (scrollToEngineTrigger > 0L) {
            listState.animateScrollToItem(3)
        }
    }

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
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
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
                    text = "Offline FFmpeg converter, download settings & diagnostics",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        // Offline Audio Converter Card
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
                        val lastConverted = uiState.lastConvertedItem
                        if (lastConverted != null && uiState.convertStatus.isNotBlank()) {
                            Surface(
                                color = EmeraldSoft,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = uiState.convertStatus,
                                            color = NeonGreen,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = lastConverted.title,
                                            color = TextPrimary,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        color = NeonGreen.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { onPlayConvertedAudio(lastConverted) }
                                    ) {
                                        Text(
                                            text = "Play Audio",
                                            color = NeonGreen,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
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

        // Download Settings Card (Sprint 3)
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = ElectricCyan,
                secondaryBorder = NeonGreen.copy(alpha = 0.6f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CyanSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Tune, null, tint = CyanBright, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Download Settings",
                                color = TextPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Saved automatically across restarts",
                                color = TextSecondary,
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    // Default Quality
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Default Quality (only selects real available formats)",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            DefaultQuality.entries.forEach { quality ->
                                val selected = uiState.settings.defaultQuality == quality
                                Surface(
                                    color = if (selected) EmeraldSoft else SurfaceCardHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) NeonGreen else BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSetDefaultQuality(quality) }
                                ) {
                                    Text(
                                        text = quality.label,
                                        color = if (selected) NeonGreen else TextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Wi-Fi Only toggle
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Wifi,
                                    contentDescription = null,
                                    tint = if (uiState.settings.wifiOnly) NeonGreen else TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(9.dp))
                                Column {
                                    Text(
                                        text = "Wi-Fi only downloads",
                                        color = TextPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (uiState.settings.wifiOnly && !uiState.isOnWifi) {
                                            "On mobile data — new downloads wait for Wi-Fi"
                                        } else {
                                            "Pause queue automatically on mobile data"
                                        },
                                        color = if (uiState.settings.wifiOnly && !uiState.isOnWifi) WarmOrange else TextSecondary,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Switch(
                                checked = uiState.settings.wifiOnly,
                                onCheckedChange = onSetWifiOnly,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF031921),
                                    checkedTrackColor = NeonGreen,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = SurfaceDark
                                )
                            )
                        }
                    }

                    // Parallel Downloads Limit (1 / 2 / 3)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Parallel Downloads Limit",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1, 2, 3).forEach { limit ->
                                val selected = uiState.settings.maxParallelDownloads == limit
                                Surface(
                                    color = if (selected) CyanSoft else SurfaceCardHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) CyanBright else BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSetMaxParallelDownloads(limit) }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (limit == 1) "1 at a time" else "$limit parallel",
                                            color = if (selected) CyanBright else TextPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Optional Custom Download Folder (SAF / SD card)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Save Location (Optional Custom Folder / SD Card)",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        val customLabel = uiState.settings.customFolderLabel
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                AboutMetaRow(
                                    "Videos",
                                    com.ahmednawaz.vidsaver.domain.BatchDownloadPlanner.describeDestination(
                                        com.ahmednawaz.vidsaver.model.MediaType.VIDEO,
                                        customLabel
                                    )
                                )
                                AboutMetaRow(
                                    "Audio",
                                    com.ahmednawaz.vidsaver.domain.BatchDownloadPlanner.describeDestination(
                                        com.ahmednawaz.vidsaver.model.MediaType.AUDIO,
                                        customLabel
                                    )
                                )
                                AboutMetaRow(
                                    "Photos",
                                    com.ahmednawaz.vidsaver.domain.BatchDownloadPlanner.describeDestination(
                                        com.ahmednawaz.vidsaver.model.MediaType.PHOTO,
                                        customLabel
                                    )
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onPickCustomFolder,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanBright)
                            ) {
                                Text(if (customLabel != null) "Change Folder" else "Choose Folder", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            if (customLabel != null) {
                                OutlinedButton(
                                    onClick = onResetCustomFolder,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BorderSubtle),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                                ) {
                                    Text("Reset Default", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        Text(
                            text = "Existing files are never moved automatically. Default VidSpot folders remain active unless you choose a custom folder.",
                            color = TextSecondary.copy(alpha = 0.85f),
                            fontSize = 9.5.sp,
                            lineHeight = 13.5.sp
                        )
                    }

                    // Theme Accent (dark navy base preserved)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.themeAccentLabel,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeAccent.entries.forEach { accent ->
                                val selected = uiState.settings.themeAccent == accent
                                val swatchColor = Color(accent.primaryHex)
                                Surface(
                                    color = if (selected) swatchColor.copy(alpha = 0.20f) else SurfaceCardHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) swatchColor else BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSetThemeAccent(accent) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = accent.label,
                                            color = if (selected) swatchColor else TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Language Switch (English / Urdu with safe English fallback + RTL)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.languageLabel,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = uiState.settings.language == lang
                                Surface(
                                    color = if (selected) EmeraldSoft else SurfaceCardHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) NeonGreen else BorderSubtle
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSetLanguage(lang) }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lang.nativeLabel,
                                            color = if (selected) NeonGreen else TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // In-App Guide Button
                    OutlinedButton(
                        onClick = onOpenGuide,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanBright)
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.guideTitle, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Download Engine Updater Card — driven strictly by single-source uiState.engineStatus
        item {
            val engine = uiState.engineStatus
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
                        when (engine.state) {
                            EngineHealthState.READY,
                            EngineHealthState.UPDATE_FAILED_WORKING_ENGINE_KEPT -> Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Engine Active",
                                tint = NeonGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            EngineHealthState.UPDATING,
                            EngineHealthState.REPAIRING -> CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = CyanBright
                            )
                            EngineHealthState.NEEDS_REPAIR -> Icon(
                                Icons.Rounded.Warning,
                                contentDescription = "Needs Repair",
                                tint = WarmOrange,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    val (statusLine, statusColor) = when (engine.state) {
                        EngineHealthState.READY,
                        EngineHealthState.UPDATE_FAILED_WORKING_ENGINE_KEPT -> {
                            val ver = engine.version ?: "Installed"
                            "Version: $ver • Active" to NeonGreen
                        }
                        EngineHealthState.UPDATING -> "Updating engine..." to CyanBright
                        EngineHealthState.REPAIRING -> "Repairing engine..." to CyanBright
                        EngineHealthState.NEEDS_REPAIR ->
                            com.ahmednawaz.vidsaver.domain.YtDlpEngineManager.USER_FRIENDLY_REPAIR_MESSAGE to WarmOrange
                    }
                    Text(statusLine, color = statusColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Platforms change their extractors frequently. Update yt-dlp here anytime with one tap. Repair Engine safely restores the bundled engine without touching your downloads, history, settings, or cookies.",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )

                    // Single info banner ONLY for non-duplicate status feedback (never repeats NEEDS_REPAIR text).
                    val bannerMessage = engine.message
                    val showBanner = !bannerMessage.isNullOrBlank() &&
                        !engine.isBusy &&
                        engine.state != EngineHealthState.NEEDS_REPAIR
                    if (showBanner) {
                        Spacer(Modifier.height(10.dp))
                        val isInfoKept = engine.state == EngineHealthState.UPDATE_FAILED_WORKING_ENGINE_KEPT
                        Surface(
                            color = if (isInfoKept) CyanSoft else EmeraldSoft,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isInfoKept) CyanBright.copy(alpha = 0.45f) else NeonGreen.copy(alpha = 0.40f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = bannerMessage!!,
                                color = if (isInfoKept) CyanBright else NeonGreen,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onUpdateEngine,
                            enabled = !engine.isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanBright)
                        ) {
                            if (engine.state == EngineHealthState.UPDATING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CyanBright
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Updating...", fontSize = 12.sp, maxLines = 1)
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Update Engine", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                        }

                        val emphasizeRepair = engine.needsRepair
                        val repairTint = if (emphasizeRepair) WarmOrange else TextSecondary
                        OutlinedButton(
                            onClick = onRepairEngine,
                            enabled = !engine.isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (emphasizeRepair) 1.5.dp else 1.dp,
                                color = if (emphasizeRepair) WarmOrange else BorderSubtle
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = repairTint)
                        ) {
                            if (engine.state == EngineHealthState.REPAIRING) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CyanBright
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Repairing...", fontSize = 12.sp, maxLines = 1)
                            } else {
                                Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Repair Engine", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }

                    if (engine.needsRepair) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onCopyDiagnostics,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PurpleBright.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PurpleBright)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Diagnostics (Redacted)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
                        if (!uiState.diagnosticsMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = uiState.diagnosticsMessage,
                                color = NeonGreen,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Optional Authorized Cookies Card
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

        // About + Diagnostics + Privacy Note Card (Sprint 3)
        item {
            val engineVer = uiState.engineStatus.version ?: "Not ready"
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                accentBorder = PurpleBright.copy(alpha = 0.5f)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VidSpotLogoMark(
                            modifier = Modifier.size(40.dp),
                            cornerRadius = 12.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "About VidSpot",
                                color = TextPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                                color = PurpleBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Text(
                        text = "Save public videos, reels and MP3 audio in HD. Fast library, offline converter.",
                        color = TextPrimary.copy(alpha = 0.90f),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )

                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AboutMetaRow("yt-dlp Engine", engineVer)
                            AboutMetaRow("Video Folder", "Movies/VidSpot")
                            AboutMetaRow("Audio Folder", "Music/VidSpot")
                            AboutMetaRow("Photo Folder", "Pictures/VidSpot")
                            AboutMetaRow("Tested Apps", "FB, IG, YT, TikTok, X, DM, PIN")
                            AboutMetaRow("Last Error", uiState.lastErrorCategory ?: "None")
                        }
                    }

                    OutlinedButton(
                        onClick = onCopyDiagnostics,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PurpleBright.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PurpleBright)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Copy Diagnostics (Redacted)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    if (!uiState.diagnosticsMessage.isNullOrBlank()) {
                        Text(
                            text = uiState.diagnosticsMessage,
                            color = NeonGreen,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Text(
                        text = "Privacy & Responsible Use: No account, no analytics, and no ads. Imported cookies stay strictly on this device and are redacted from diagnostics. Only download content you own or have permission to save. Earlier VidSaver downloads remain accessible in Library.",
                        color = TextSecondary,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp
                    )
                    Text(
                        text = "VidSpot is an independent app and is not affiliated with or endorsed by Facebook, Instagram, YouTube, TikTok, X, Dailymotion, Pinterest, or any other social media platform.",
                        color = TextSecondary.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = TextSecondary, fontSize = 11.sp)
        Text(value, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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
