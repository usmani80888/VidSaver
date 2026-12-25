package com.ahmednawaz.vidsaver.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.ahmednawaz.vidsaver.model.EngineStatus
import com.ahmednawaz.vidsaver.model.MediaInfoState
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import com.ahmednawaz.vidsaver.ui.VidSaverUiState
import com.ahmednawaz.vidsaver.ui.components.ErrorDetailCard
import com.ahmednawaz.vidsaver.ui.components.GlassCard
import com.ahmednawaz.vidsaver.ui.components.GradientActionButton
import com.ahmednawaz.vidsaver.ui.components.HeroBannerCard
import com.ahmednawaz.vidsaver.ui.components.PlatformBadge
import com.ahmednawaz.vidsaver.ui.components.ShimmerVideoSkeleton
import com.ahmednawaz.vidsaver.ui.components.platformColor
import com.ahmednawaz.vidsaver.ui.theme.AudioAmber
import com.ahmednawaz.vidsaver.ui.theme.AudioAmberSoft
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.BorderBright
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.ElectricCyan
import com.ahmednawaz.vidsaver.ui.theme.EmeraldPrimary
import com.ahmednawaz.vidsaver.ui.theme.EmeraldSoft
import com.ahmednawaz.vidsaver.ui.theme.ErrorRed
import com.ahmednawaz.vidsaver.ui.theme.FacebookBlue
import com.ahmednawaz.vidsaver.ui.theme.InstagramPink
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.PurpleBright
import com.ahmednawaz.vidsaver.ui.theme.SurfaceCardHigh
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextMuted
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.VividPurple
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange
import com.ahmednawaz.vidsaver.ui.theme.YouTubeRed

@Composable
fun HomeScreen(
    uiState: VidSaverUiState,
    bottomContentPadding: PaddingValues,
    onUrlChange: (String) -> Unit,
    onFetchClick: () -> Unit,
    onClearClick: () -> Unit,
    onDownloadOptionClick: (DownloadOption) -> Unit,
    onPreviewVideo: (String, String) -> Unit,
    onOpenConverterTab: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val activeAccent = if (uiState.detectedPlatform != Platform.UNKNOWN) {
        platformColor(uiState.detectedPlatform)
    } else ElectricCyan

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header — strictly clean, stays "Ready" even while background downloads run
        item {
            ProHeaderBar(
                engineStatus = uiState.engineStatus,
                onBackClick = if (uiState.mediaInfo != null) onClearClick else null
            )
        }

        // Hero Banner when no video is currently loaded
        if (uiState.mediaInfo == null && !uiState.isFetchingInfo) {
            item {
                HeroBannerCard()
            }
        }

        // Smart Link Detector Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = ElectricCyan,
                secondaryBorder = activeAccent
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
                                tint = CyanBright,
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
                                color = Color(0xFF15254A),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, BorderBright.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = "FB • YT • IG",
                                    color = CyanBright,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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
                                text = "Paste or Share Link Here...",
                                fontSize = 12.5.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanBright,
                            unfocusedBorderColor = BorderSubtle,
                            focusedContainerColor = Color(0xFF070E21),
                            unfocusedContainerColor = Color(0xFF070E21),
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        trailingIcon = {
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
                                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val pasted = clipboard.getText()?.text.orEmpty()
                                            if (pasted.isNotBlank()) onUrlChange(pasted)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentPaste,
                                            contentDescription = "Paste",
                                            tint = NeonGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "Paste",
                                            color = NeonGreen,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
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

        // Typed Error Card (NEVER falsely says "Private" for rate-limit / login wall)
        if (uiState.activeError != null) {
            item {
                ErrorDetailCard(
                    title = uiState.activeError.userTitle,
                    message = uiState.activeError.userMessage,
                    canRetry = uiState.activeError.canRetry,
                    suggestUpdate = uiState.activeError.suggestUpdate,
                    suggestAuth = uiState.activeError.suggestAuth,
                    onRetry = onFetchClick,
                    onOpenUpdater = onOpenConverterTab,
                    onDismiss = onDismissBanner
                )
            }
        } else if (!uiState.infoBanner.isNullOrBlank()) {
            item {
                Surface(
                    color = EmeraldSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = uiState.infoBanner,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismissBanner, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, "Dismiss", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Main Content State — strictly NO active download cards, speed, or ETA on Main Screen
        when {
            uiState.isFetchingInfo -> {
                item { ShimmerVideoSkeleton() }
            }

            uiState.mediaInfo != null -> {
                val preferredOption = com.ahmednawaz.vidsaver.domain.QueueScheduler.pickPreferredOption(
                    defaultQuality = uiState.settings.defaultQuality,
                    videoOptions = uiState.mediaInfo.videoOptions,
                    audioOptions = uiState.mediaInfo.audioOptions
                )
                item {
                    VideoPreviewCard(
                        info = uiState.mediaInfo,
                        preferredOption = preferredOption,
                        onPlayPreview = {
                            val url = uiState.mediaInfo.previewStreamUrl
                            if (!url.isNullOrBlank()) {
                                onPreviewVideo(uiState.mediaInfo.title, url)
                            }
                        },
                        onQuickDownload = {
                            preferredOption?.let(onDownloadOptionClick)
                        }
                    )
                }

                item {
                    DownloadFormatMatrix(
                        videoOptions = uiState.mediaInfo.videoOptions,
                        audioOptions = uiState.mediaInfo.audioOptions,
                        onOptionClick = onDownloadOptionClick
                    )
                }
            }

            else -> {
                item { ShareSheetFlowCard() }
            }
        }
    }
}

@Composable
private fun ProHeaderBar(
    engineStatus: EngineStatus,
    onBackClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceElevated)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Spacer(Modifier.width(10.dp))
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(CyanBright, NeonGreen))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = Color(0xFF031921),
                        modifier = Modifier.size(25.dp)
                    )
                }
                Spacer(Modifier.width(11.dp))
            }

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Vid",
                        color = TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Saver",
                        color = CyanBright,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        color = PurpleBright.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "PRO",
                            color = PurpleBright,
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
            is EngineStatus.Ready -> "Ready" to NeonGreen
            else -> "Offline" to ErrorRed
        }
        Surface(
            color = statusColor.copy(alpha = 0.14f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.48f))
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
private fun VideoPreviewCard(
    info: MediaInfoState,
    preferredOption: DownloadOption?,
    onPlayPreview: () -> Unit,
    onQuickDownload: () -> Unit
) {
    val accent = platformColor(info.platform)
    val viewsFormatted = LinkDetector.formatCount(info.viewCount)
    val likesFormatted = LinkDetector.formatCount(info.likeCount)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = accent,
        secondaryBorder = VividPurple
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF050814))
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
                    Box(modifier = thumbModifier.background(Color(0xFF0A1328)))
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x28050A18), Color.Transparent, Color(0xCC050A18))
                            )
                        )
                )

                if (!info.previewStreamUrl.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .size(56.dp)
                            .align(Alignment.Center),
                        color = Color(0xCC091026),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, CyanBright.copy(alpha = 0.85f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play preview",
                                tint = CyanBright,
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
                        .padding(10.dp)
                )

                if (info.durationSeconds > 0L) {
                    Surface(
                        color = Color(0xD9050A18),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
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

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = info.title,
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (info.description.isNotBlank() && info.description != info.title) {
                    Text(
                        text = info.description,
                        color = TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Uploader + resolution + real views/likes metadata
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = info.uploader,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = info.resolutionLabel,
                        color = CyanBright,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (viewsFormatted != null || likesFormatted != null || info.uploadDate != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (viewsFormatted != null) {
                            MetaChip(Icons.Rounded.Visibility, "$viewsFormatted views", CyanBright)
                        }
                        if (likesFormatted != null) {
                            MetaChip(Icons.Rounded.FavoriteBorder, "$likesFormatted likes", InstagramPink)
                        }
                        if (info.uploadDate != null) {
                            Surface(
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = info.uploadDate,
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                if (preferredOption != null) {
                    val btnLabel = if (preferredOption.mediaType == com.ahmednawaz.vidsaver.model.MediaType.AUDIO) {
                        "Download Audio (${preferredOption.label})"
                    } else {
                        "Download Video (${preferredOption.label})"
                    }
                    GradientActionButton(
                        text = btnLabel,
                        icon = Icons.Rounded.Download,
                        colors = listOf(Color(0xFF2563EB), ElectricCyan, NeonGreen),
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp,
                        onClick = onQuickDownload
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color
) {
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
            Text(text, color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun DownloadFormatMatrix(
    videoOptions: List<DownloadOption>,
    audioOptions: List<DownloadOption>,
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
                text = "Available qualities only",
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
                accentBorder = NeonGreen,
                secondaryBorder = ElectricCyan
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(NeonGreen.copy(alpha = 0.22f), ElectricCyan.copy(alpha = 0.10f))
                                )
                            )
                            .padding(horizontal = 11.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Videocam, null, tint = NeonGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text("Video Quality", color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Text("MP4 Format", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        videoOptions.forEach { option ->
                            FormatOptionTile(
                                option = option,
                                accent = EmeraldPrimary,
                                badgeLabel = when {
                                    (option.heightTarget ?: 0) >= 1080 -> "FHD"
                                    (option.heightTarget ?: 0) >= 720 -> "HD"
                                    (option.heightTarget ?: 0) >= 480 -> "SD"
                                    else -> "LQ"
                                },
                                onClick = { onOptionClick(option) }
                            )
                        }
                    }
                }
            }

            // HQ Audio Column
            GlassCard(
                modifier = Modifier.weight(1f),
                cornerRadius = 20.dp,
                accentBorder = WarmOrange,
                secondaryBorder = AudioGold
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(WarmOrange.copy(alpha = 0.24f), AudioGold.copy(alpha = 0.10f))
                                )
                            )
                            .padding(horizontal = 11.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = AudioGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text("HQ Audio", color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Text("MP3 / M4A", color = AudioGold, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        audioOptions.forEach { option ->
                            FormatOptionTile(
                                option = option,
                                accent = AudioGold,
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
                            border = BorderStroke(1.dp, AudioAmber.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = AudioGold, modifier = Modifier.size(13.dp))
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
private fun FormatOptionTile(
    option: DownloadOption,
    accent: Color,
    badgeLabel: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        color = SurfaceCardHigh,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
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
                        color = TextPrimary,
                        fontSize = 11.5.sp,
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
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (option.mediaType == MediaType.AUDIO) Icons.Rounded.MusicNote else Icons.Rounded.Download,
                    contentDescription = "Download",
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ShareSheetFlowCard() {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentBorder = ElectricCyan,
        secondaryBorder = Color(0xFF3B82F6)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Bolt, null, tint = Color(0xFFFACC15), modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "1-Tap Share Sheet Flow",
                        color = TextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Surface(
                    color = Color(0xFF0A2E38),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.50f))
                ) {
                    Text(
                        text = "Auto-Detect",
                        color = NeonGreen,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ShareAppIconTile(label = "WhatsApp", highlighted = false) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF4ADE80), Color(0xFF16A34A)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(28.dp)) {
                            val w = size.width
                            val h = size.height
                            // White speech bubble outline
                            drawCircle(
                                color = Color.White,
                                radius = w * 0.42f,
                                center = Offset(w * 0.52f, h * 0.46f),
                                style = Stroke(width = w * 0.11f)
                            )
                            val tail = Path().apply {
                                moveTo(w * 0.22f, h * 0.68f)
                                lineTo(w * 0.10f, h * 0.90f)
                                lineTo(w * 0.36f, h * 0.80f)
                                close()
                            }
                            drawPath(tail, color = Color.White)
                            // Phone handset arc inside bubble
                            drawArc(
                                color = Color.White,
                                startAngle = 25f,
                                sweepAngle = 140f,
                                useCenter = false,
                                topLeft = Offset(w * 0.32f, h * 0.28f),
                                size = Size(w * 0.38f, h * 0.34f),
                                style = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
                            )
                        }
                    }
                }

                ShareAppIconTile(label = "VidSaver", highlighted = true) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(listOf(CyanBright, NeonGreen))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = Color(0xFF042228),
                            modifier = Modifier.size(27.dp)
                        )
                    }
                }

                ShareAppIconTile(label = "Facebook", highlighted = false) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF3B82F6), FacebookBlue))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "f",
                            color = Color.White,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                ShareAppIconTile(label = "Instagram", highlighted = false) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF833AB4),
                                        InstagramPink,
                                        Color(0xFFFD1D1D),
                                        Color(0xFFFCB045)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(140f, 140f)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(27.dp)) {
                            val w = size.width
                            val h = size.height
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(w * 0.08f, h * 0.08f),
                                size = Size(w * 0.84f, h * 0.84f),
                                cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
                                style = Stroke(width = w * 0.09f)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = w * 0.21f,
                                center = Offset(w * 0.5f, h * 0.5f),
                                style = Stroke(width = w * 0.09f)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = w * 0.06f,
                                center = Offset(w * 0.74f, h * 0.26f)
                            )
                        }
                    }
                }

                ShareAppIconTile(label = "YouTube", highlighted = false) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFFEF4444), YouTubeRed))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(7.dp),
                            modifier = Modifier
                                .width(31.dp)
                                .height(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = YouTubeRed,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepGuideRow(
                    num = "1",
                    text = "Tap Share on any Facebook, YouTube, or Instagram video",
                    accent = Color(0xFF2563EB),
                    numTextColor = Color.White
                )
                StepGuideRow(
                    num = "2",
                    text = "Pick VidSaver right next to WhatsApp in the Share Sheet",
                    accent = Color(0xFF10B981),
                    numTextColor = Color.White
                )
                StepGuideRow(
                    num = "3",
                    text = "App auto-detects the link format & shows MP4 + MP3",
                    accent = Color(0xFFF97316),
                    numTextColor = Color.White
                )
            }
        }
    }
}

@Composable
private fun ShareAppIconTile(
    label: String,
    highlighted: Boolean,
    content: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            modifier = Modifier.size(50.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            border = if (highlighted) {
                BorderStroke(1.6.dp, Color(0xFF99F6E4))
            } else {
                BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            },
            shadowElevation = if (highlighted) 8.dp else 2.dp
        ) {
            content()
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = if (highlighted) NeonGreen else TextPrimary.copy(alpha = 0.88f),
            fontSize = 10.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StepGuideRow(
    num: String,
    text: String,
    accent: Color,
    numTextColor: Color = Color.White
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFF101C3B),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = num,
                    color = numTextColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                color = TextPrimary.copy(alpha = 0.88f),
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
    }
}
