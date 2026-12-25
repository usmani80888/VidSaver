package com.ahmednawaz.vidsaver.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.model.DownloadOption
import com.ahmednawaz.vidsaver.model.DownloadProgressState
import com.ahmednawaz.vidsaver.model.EngineStatus
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import com.ahmednawaz.vidsaver.ui.VidSaverUiState
import com.ahmednawaz.vidsaver.ui.components.CircularProgressBadge
import com.ahmednawaz.vidsaver.ui.components.GlassCard
import com.ahmednawaz.vidsaver.ui.components.GradientActionButton
import com.ahmednawaz.vidsaver.ui.components.PlatformBadge
import com.ahmednawaz.vidsaver.ui.components.ShimmerVideoSkeleton
import com.ahmednawaz.vidsaver.ui.components.platformColor
import com.ahmednawaz.vidsaver.ui.theme.AudioAmber
import com.ahmednawaz.vidsaver.ui.theme.AudioAmberSoft
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.BgDark
import com.ahmednawaz.vidsaver.ui.theme.BorderBright
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.EmeraldBright
import com.ahmednawaz.vidsaver.ui.theme.EmeraldDark
import com.ahmednawaz.vidsaver.ui.theme.EmeraldPrimary
import com.ahmednawaz.vidsaver.ui.theme.EmeraldSoft
import com.ahmednawaz.vidsaver.ui.theme.ErrorBg
import com.ahmednawaz.vidsaver.ui.theme.ErrorRed
import com.ahmednawaz.vidsaver.ui.theme.FacebookBlue
import com.ahmednawaz.vidsaver.ui.theme.InstagramPink
import com.ahmednawaz.vidsaver.ui.theme.SurfaceCardHigh
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TealAccent
import com.ahmednawaz.vidsaver.ui.theme.TextMuted
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.WhatsAppGreen
import com.ahmednawaz.vidsaver.ui.theme.YouTubeRed

@Composable
fun HomeScreen(
    uiState: VidSaverUiState,
    onUrlChange: (String) -> Unit,
    onFetchClick: () -> Unit,
    onClearClick: () -> Unit,
    onDownloadOptionClick: (DownloadOption) -> Unit,
    onCancelDownload: () -> Unit,
    onPreviewVideo: (String, String) -> Unit,
    onPlayHistoryItem: (HistoryItem) -> Unit,
    onShareHistoryItem: (HistoryItem) -> Unit,
    onDismissBanner: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val activeAccent = if (uiState.detectedPlatform != Platform.UNKNOWN) {
        platformColor(uiState.detectedPlatform)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle ambient glow tinted to the detected platform
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            (activeAccent ?: EmeraldPrimary).copy(alpha = 0.22f),
                            BgDark.copy(alpha = 0f)
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ProHeaderBar(engineStatus = uiState.engineStatus)
            }

            // Hero Smart Link Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = activeAccent
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = activeAccent ?: EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Smart Link Detector",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (uiState.detectedPlatform != Platform.UNKNOWN) {
                                PlatformBadge(
                                    platform = uiState.detectedPlatform,
                                    labelOverride = uiState.detectedKind.ifBlank { null },
                                    showDetectedPrefix = uiState.detectedKind.isBlank()
                                )
                            } else {
                                Surface(
                                    color = SurfaceElevated,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "FB • YT • IG",
                                        color = TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        OutlinedTextField(
                            value = uiState.urlInput,
                            onValueChange = onUrlChange,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = "Share or paste Facebook, YouTube, or Instagram link",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = activeAccent ?: EmeraldPrimary,
                                unfocusedBorderColor = BorderSubtle,
                                focusedContainerColor = Color(0xFF0A1020),
                                unfocusedContainerColor = Color(0xFF0A1020),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (uiState.urlInput.isNotBlank()) {
                                        IconButton(onClick = onClearClick) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Clear",
                                                tint = TextSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            color = EmeraldSoft,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .padding(end = 6.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val pasted = clipboard.getText()?.text.orEmpty()
                                                    if (pasted.isNotBlank()) onUrlChange(pasted)
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Rounded.ContentPaste,
                                                    contentDescription = "Paste",
                                                    tint = EmeraldBright,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = "Paste",
                                                    color = EmeraldBright,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        )

                        Spacer(Modifier.height(12.dp))

                        GradientActionButton(
                            text = if (uiState.isFetchingInfo) "Detecting formats..." else "Detect & Load Video",
                            icon = Icons.Rounded.Search,
                            enabled = uiState.urlInput.isNotBlank(),
                            isLoading = uiState.isFetchingInfo,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onFetchClick
                        )
                    }
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ProStatusBanner(
                        text = uiState.errorMessage,
                        isError = true,
                        onDismiss = onDismissBanner
                    )
                }
            } else if (!uiState.infoBanner.isNullOrBlank()) {
                item {
                    ProStatusBanner(
                        text = uiState.infoBanner,
                        isError = false,
                        onDismiss = onDismissBanner
                    )
                }
            }

            item {
                AnimatedVisibility(
                    visible = uiState.downloadState.isActive,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    ProDownloadProgressCard(
                        state = uiState.downloadState,
                        onCancel = onCancelDownload
                    )
                }
            }

            if (uiState.lastCompletedItem != null) {
                item {
                    ProCompletedCard(
                        item = uiState.lastCompletedItem,
                        onPlay = { onPlayHistoryItem(uiState.lastCompletedItem) },
                        onShare = { onShareHistoryItem(uiState.lastCompletedItem) }
                    )
                }
            }

            when {
                uiState.isFetchingInfo -> {
                    item { ShimmerVideoSkeleton() }
                }

                uiState.mediaInfo != null -> {
                    item {
                        CinematicVideoPreviewCard(
                            info = uiState.mediaInfo,
                            onPlayPreview = {
                                val url = uiState.mediaInfo.previewStreamUrl
                                if (!url.isNullOrBlank()) {
                                    onPreviewVideo(uiState.mediaInfo.title, url)
                                }
                            }
                        )
                    }

                    item {
                        ProSideBySideMatrix(
                            videoOptions = uiState.mediaInfo.videoOptions,
                            audioOptions = uiState.mediaInfo.audioOptions,
                            isDownloading = uiState.downloadState.isActive,
                            onOptionClick = onDownloadOptionClick
                        )
                    }
                }

                else -> {
                    item {
                        InteractiveShareSheetMockCard()
                    }
                    item {
                        QuickCapabilitiesRow()
                    }
                }
            }
        }
    }
}

@Composable
private fun ProHeaderBar(engineStatus: EngineStatus) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Brush.linearGradient(listOf(EmeraldBright, EmeraldDark))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = Color(0xFF022015),
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "VidSaver",
                        color = TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = EmeraldSoft,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "PRO",
                            color = EmeraldBright,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Facebook • YouTube • Instagram",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        val (statusText, statusColor) = when (engineStatus) {
            is EngineStatus.Initializing -> "Loading" to AudioAmber
            is EngineStatus.Ready -> "Ready" to EmeraldBright
            is EngineStatus.Error -> "Offline" to ErrorRed
        }
        Surface(
            color = statusColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.42f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(statusColor, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = statusText,
                    color = statusColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CinematicVideoPreviewCard(
    info: MediaInfoState,
    onPlayPreview: () -> Unit
) {
    val accent = platformColor(info.platform)
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = accent
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF050810))
                    .clickable(enabled = !info.previewStreamUrl.isNullOrBlank(), onClick = onPlayPreview),
                contentAlignment = Alignment.Center
            ) {
                val thumbModifier = if (info.isVertical) {
                    Modifier
                        .widthIn(max = 220.dp)
                        .fillMaxWidth()
                        .aspectRatio(9f / 14f)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                }

                if (!info.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = info.thumbnailUrl,
                        contentDescription = info.title,
                        contentScale = ContentScale.Crop,
                        modifier = thumbModifier
                    )
                } else {
                    Box(modifier = thumbModifier.background(Color(0xFF0B1220)))
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x33070B14), Color.Transparent, Color(0xCC070B14))
                            )
                        )
                )

                if (!info.previewStreamUrl.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .size(58.dp)
                            .align(Alignment.Center),
                        color = Color(0xCC0F172A),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, EmeraldBright.copy(alpha = 0.78f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play preview",
                                tint = EmeraldBright,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                PlatformBadge(
                    platform = info.platform,
                    labelOverride = info.contentKind,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                )

                if (info.durationSeconds > 0L) {
                    Surface(
                        color = Color(0xD9070B14),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = LinkDetector.formatDuration(info.durationSeconds),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = info.title,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.uploader,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = info.resolutionLabel,
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!info.previewStreamUrl.isNullOrBlank()) {
                        Surface(
                            color = EmeraldSoft,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onPlayPreview)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = EmeraldBright,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Preview",
                                    color = EmeraldBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProSideBySideMatrix(
    videoOptions: List<DownloadOption>,
    audioOptions: List<DownloadOption>,
    isDownloading: Boolean,
    onOptionClick: (DownloadOption) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Choose Download Format",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Tap any card to start",
                color = TextSecondary,
                fontSize = 11.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Video Column
            GlassCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 20.dp,
                accentBorder = EmeraldPrimary
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(EmeraldPrimary.copy(alpha = 0.22f), TealAccent.copy(alpha = 0.08f))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Video Quality",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "MP4 Format",
                                    color = EmeraldBright,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        videoOptions.forEach { option ->
                            ProOptionTile(
                                option = option,
                                accent = EmeraldPrimary,
                                enabled = !isDownloading,
                                badgeLabel = when (option.heightTarget) {
                                    1080 -> "FHD"
                                    720 -> "HD"
                                    480 -> "SD"
                                    else -> "LQ"
                                },
                                onClick = { onOptionClick(option) }
                            )
                        }
                    }
                }
            }

            // High-Quality Audio Column
            GlassCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 20.dp,
                accentBorder = AudioAmber
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(AudioAmber.copy(alpha = 0.24f), AudioGold.copy(alpha = 0.08f))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = AudioGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "HQ Audio",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "MP3 / M4A",
                                    color = AudioGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        audioOptions.forEach { option ->
                            ProOptionTile(
                                option = option,
                                accent = AudioAmber,
                                enabled = !isDownloading,
                                badgeLabel = when (option.audioBitrateKbps) {
                                    320 -> "PRO"
                                    192 -> "HQ"
                                    else -> "FAST"
                                },
                                onClick = { onOptionClick(option) }
                            )
                        }

                        Surface(
                            color = AudioAmberSoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AudioAmber.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = AudioGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Extract clean audio directly from YT, FB & IG",
                                    color = Color(0xFFFDE68A),
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProOptionTile(
    option: DownloadOption,
    accent: Color,
    enabled: Boolean,
    badgeLabel: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .clickable(enabled = enabled, onClick = onClick),
        color = SurfaceCardHigh,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, if (enabled) accent.copy(alpha = 0.28f) else BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = option.label,
                        color = if (enabled) TextPrimary else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        color = accent.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(5.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            color = accent,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${option.subLabel} • ${MediaFormatBuilder.formatBytes(option.estimatedSizeBytes)}",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (enabled) 0.18f else 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (option.mediaType == MediaType.AUDIO) Icons.Rounded.MusicNote else Icons.Rounded.Download,
                    contentDescription = "Download",
                    tint = if (enabled) accent else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ProDownloadProgressCard(
    state: DownloadProgressState,
    onCancel: () -> Unit
) {
    val accent = if (state.mediaType == MediaType.AUDIO) AudioAmber else EmeraldPrimary
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = accent
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressBadge(
                    progressPercent = state.progressPercent,
                    accent = accent
                )
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.statusText.ifBlank { "Downloading..." },
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(state.optionLabel)
                            if (state.etaSeconds > 0) append(" • ETA ${state.etaSeconds}s")
                        },
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = accent,
                        trackColor = SurfaceElevated
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onCancel) {
                    Text("Cancel", color = ErrorRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProCompletedCard(
    item: HistoryItem,
    onPlay: () -> Unit,
    onShare: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = EmeraldBright,
        backgroundColor = Color(0xFF0A221B)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(EmeraldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Saved to Device!",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.qualityTag} • ${item.localPath}",
                        color = Color(0xFFA7F3D0),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldPrimary,
                        contentColor = Color(0xFF022015)
                    )
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Play", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Share", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ProStatusBanner(
    text: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val tint = if (isError) ErrorRed else EmeraldBright
    Surface(
        color = if (isError) ErrorBg else EmeraldSoft,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = TextPrimary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = TextSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun InteractiveShareSheetMockCard() {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "1-Tap Share Sheet Flow",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(color = EmeraldSoft, shape = RoundedCornerShape(999.dp)) {
                    Text(
                        text = "Auto-Detect",
                        color = EmeraldBright,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Surface(
                color = Color(0xFF0A1020),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderBright.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(BorderBright)
                            .align(Alignment.CenterHorizontally)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ShareIconChip("WhatsApp", "WA", WhatsAppGreen, false)
                        ShareIconChip("VidSaver", "↓", EmeraldPrimary, true)
                        ShareIconChip("Facebook", "f", FacebookBlue, false)
                        ShareIconChip("Instagram", "IG", InstagramPink, false)
                        ShareIconChip("YouTube", "▶", YouTubeRed, false)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactStepRow("1", "Tap Share on any Facebook, YouTube, or Instagram video", FacebookBlue)
                CompactStepRow("2", "Pick VidSaver right next to WhatsApp in the Share Sheet", EmeraldPrimary)
                CompactStepRow("3", "App auto-detects the link format & shows MP4 + MP3 options", AudioAmber)
            }
        }
    }
}

@Composable
private fun ShareIconChip(
    label: String,
    glyph: String,
    color: Color,
    highlighted: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(14.dp),
            color = if (highlighted) color else color.copy(alpha = 0.16f),
            border = if (highlighted) BorderStroke(2.dp, EmeraldBright) else BorderStroke(1.dp, color.copy(alpha = 0.35f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = glyph,
                    color = if (highlighted) Color(0xFF022015) else color,
                    fontSize = if (glyph.length > 1) 12.sp else 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = if (highlighted) EmeraldBright else TextSecondary,
            fontSize = 9.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CompactStepRow(num: String, text: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(num, color = accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(9.dp))
        Text(text, color = TextSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun QuickCapabilitiesRow() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CapabilityPill(
            icon = Icons.Rounded.HighQuality,
            title = "Up to 1080p",
            subtitle = "720p • 480p • 320p",
            accent = EmeraldPrimary,
            modifier = Modifier.weight(1f)
        )
        CapabilityPill(
            icon = Icons.Rounded.GraphicEq,
            title = "MP3 320 kbps",
            subtitle = "Direct audio extract",
            accent = AudioAmber,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CapabilityPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, cornerRadius = 16.dp, accentBorder = accent) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(9.dp))
            Column {
                Text(title, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = TextSecondary, fontSize = 10.sp)
            }
        }
    }
}
