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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ahmednawaz.vidsaver.domain.DuplicateDetector
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.domain.QueueScheduler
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
import com.ahmednawaz.vidsaver.ui.components.VidSpotLogoMark
import com.ahmednawaz.vidsaver.ui.components.platformColor
import com.ahmednawaz.vidsaver.ui.theme.AudioAmber
import com.ahmednawaz.vidsaver.ui.theme.AudioAmberSoft
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.BorderBright
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.DailymotionBlue
import com.ahmednawaz.vidsaver.ui.theme.ElectricCyan
import com.ahmednawaz.vidsaver.ui.theme.EmeraldPrimary
import com.ahmednawaz.vidsaver.ui.theme.EmeraldSoft
import com.ahmednawaz.vidsaver.ui.theme.ErrorRed
import com.ahmednawaz.vidsaver.ui.theme.FacebookBlue
import com.ahmednawaz.vidsaver.ui.theme.InstagramPink
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.PinterestRed
import com.ahmednawaz.vidsaver.ui.theme.PurpleBright
import com.ahmednawaz.vidsaver.ui.theme.SnapchatYellow
import com.ahmednawaz.vidsaver.ui.theme.SurfaceCardHigh
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextMuted
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.UiStrings
import com.ahmednawaz.vidsaver.ui.theme.VividPurple
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange
import com.ahmednawaz.vidsaver.ui.theme.YouTubeRed

@Composable
fun HomeScreen(
    uiState: VidSaverUiState,
    strings: UiStrings,
    accentColor: Color,
    bottomContentPadding: PaddingValues,
    onUrlChange: (String) -> Unit,
    onCustomFileNameChange: (String) -> Unit,
    onFetchClick: () -> Unit,
    onClearClick: () -> Unit,
    onDownloadOptionClick: (DownloadOption) -> Unit,
    onQuickDownloadClick: (DownloadOption) -> Unit,
    onQuickButtonPositioned: (Offset) -> Unit,
    onPreviewVideo: (String, String) -> Unit,
    onOpenConverterTab: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenBatch: () -> Unit = {},
    onRepairEngine: () -> Unit = onOpenConverterTab,
    onRepairPillClick: () -> Unit = onOpenConverterTab,
    onDismissBanner: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val linkFocusRequester = remember { FocusRequester() }
    var selectedPlatformHint by remember { mutableStateOf<String?>(null) }
    val activeAccent = if (uiState.detectedPlatform != Platform.UNKNOWN) {
        platformColor(uiState.detectedPlatform)
    } else accentColor

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header — strictly clean; Network status is independent from Engine status
        item {
            ProHeaderBar(
                engineStatus = uiState.engineStatus,
                isOnline = uiState.isOnline,
                strings = strings,
                accentColor = accentColor,
                onBackClick = if (uiState.mediaInfo != null) onClearClick else null,
                onGuideClick = onOpenGuide,
                onEnginePillClick = onRepairPillClick
            )
        }

        // Hero Banner when no media is currently loaded
        if (uiState.mediaInfo == null && !uiState.isFetchingInfo) {
            item {
                HeroBannerCard(
                    title = strings.heroTitle,
                    subtitle = strings.heroSubtitle
                )
            }
        }

        // Smart Link Detector Card
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = accentColor,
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
                                text = strings.smartLinkDetector,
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
                                    text = "FB • IG • YT • TT • X • DM • PIN",
                                    color = CyanBright,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = uiState.urlInput,
                        onValueChange = {
                            if (selectedPlatformHint != null) selectedPlatformHint = null
                            onUrlChange(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(linkFocusRequester),
                        placeholder = {
                            Text(
                                text = strings.pastePlaceholder,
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
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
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
                                            contentDescription = strings.pasteButton,
                                            tint = accentColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.pasteButton,
                                            color = accentColor,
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
                        text = if (uiState.isFetchingInfo) strings.detectingFormats else strings.detectButton,
                        icon = Icons.Rounded.Search,
                        enabled = uiState.urlInput.isNotBlank(),
                        isLoading = uiState.isFetchingInfo,
                        colors = listOf(Color(0xFF2563EB), ElectricCyan, accentColor),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onFetchClick
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenBatch)
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Link, null, tint = CyanBright, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Batch Download — Paste Multiple Links",
                            color = CyanBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Typed Error Card (NEVER falsely says "Private" for rate-limit / login wall / unsupported URL)
        if (uiState.activeError != null) {
            item {
                ErrorDetailCard(
                    title = uiState.activeError.userTitle,
                    message = uiState.activeError.userMessage,
                    canRetry = uiState.activeError.canRetry,
                    suggestUpdate = uiState.activeError.suggestUpdate,
                    suggestAuth = uiState.activeError.suggestAuth,
                    suggestRepair = uiState.activeError.suggestRepair,
                    onRetry = onFetchClick,
                    onOpenUpdater = onOpenConverterTab,
                    onRepairEngine = onRepairEngine,
                    onDismiss = onDismissBanner
                )
            }
        } else if (!uiState.infoBanner.isNullOrBlank()) {
            item {
                Surface(
                    color = EmeraldSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = accentColor, modifier = Modifier.size(18.dp))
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
                val info = uiState.mediaInfo
                val preferredOption = if (info.photoOptions.isNotEmpty() && info.videoOptions.isEmpty()) {
                    info.photoOptions.first()
                } else {
                    QueueScheduler.pickQuickDownloadOption(
                        defaultQuality = uiState.settings.defaultQuality,
                        videoOptions = info.videoOptions,
                        audioOptions = info.audioOptions
                    )
                }
                val isQuickStarted = preferredOption != null && DuplicateDetector.buildKey(
                    info.normalizedUrl.ifBlank { info.sourceUrl },
                    preferredOption.mediaType,
                    preferredOption.qualityTag,
                    preferredOption.extension
                ) in uiState.quickDownloadedKeys

                item {
                    VideoPreviewCard(
                        info = info,
                        customFileName = uiState.customFileNameInput,
                        onCustomFileNameChange = onCustomFileNameChange,
                        preferredOption = preferredOption,
                        isQuickStarted = isQuickStarted,
                        accentColor = accentColor,
                        onQuickButtonPositioned = onQuickButtonPositioned,
                        onPlayPreview = {
                            val url = info.previewStreamUrl
                            if (!url.isNullOrBlank()) {
                                onPreviewVideo(info.title, url)
                            }
                        },
                        onQuickDownload = {
                            preferredOption?.let(onQuickDownloadClick)
                        }
                    )
                }

                if (info.photoOptions.isNotEmpty()) {
                    item {
                        PhotoDownloadCard(
                            options = info.photoOptions,
                            onOptionClick = onDownloadOptionClick
                        )
                    }
                }

                if (info.videoOptions.isNotEmpty() || info.audioOptions.isNotEmpty()) {
                    item {
                        DownloadFormatMatrix(
                            videoOptions = info.videoOptions,
                            audioOptions = info.audioOptions,
                            accentColor = accentColor,
                            onOptionClick = onDownloadOptionClick
                        )
                    }
                }
            }

            else -> {
                item {
                    ShareSheetFlowCard(
                        strings = strings,
                        accentColor = accentColor,
                        selectedHint = selectedPlatformHint,
                        onPlatformClick = { platformLabel ->
                            selectedPlatformHint = when (platformLabel) {
                                "Snapchat" -> "Share a public Snapchat link or paste it above (note: Snapchat currently restricts anonymous access on some devices)."
                                "Web Link" -> "Share or paste any supported public web-video or image link above"
                                else -> "Share a public $platformLabel link to VidSpot or paste it above"
                            }
                            runCatching { linkFocusRequester.requestFocus() }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProHeaderBar(
    engineStatus: EngineStatus,
    isOnline: Boolean,
    strings: UiStrings,
    accentColor: Color,
    onBackClick: (() -> Unit)?,
    onGuideClick: () -> Unit,
    onEnginePillClick: () -> Unit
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
                        .size(48.dp)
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
                VidSpotLogoMark(
                    modifier = Modifier.size(44.dp),
                    cornerRadius = 14.dp
                )
                Spacer(Modifier.width(11.dp))
            }

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Vid", color = TextPrimary, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Text(text = "Spot", color = CyanBright, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(6.dp))
                    // Independent Network indicator (never affected by engine failures)
                    val netColor = if (isOnline) NeonGreen else TextMuted
                    Surface(
                        color = netColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(netColor, CircleShape)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (isOnline) strings.onlineLabel else strings.offlineLabel,
                                color = netColor,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Text(
                    text = "FB • IG • YT • TikTok • X • DM • PIN",
                    color = TextSecondary,
                    fontSize = 10.5.sp
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = onGuideClick,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SurfaceElevated)
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = strings.guideTitle,
                    tint = CyanBright,
                    modifier = Modifier.size(19.dp)
                )
            }

            val (statusText, statusColor) = when (engineStatus.state) {
                com.ahmednawaz.vidsaver.model.EngineHealthState.READY,
                com.ahmednawaz.vidsaver.model.EngineHealthState.UPDATE_FAILED_WORKING_ENGINE_KEPT -> strings.readyLabel to accentColor
                com.ahmednawaz.vidsaver.model.EngineHealthState.UPDATING -> "Updating" to CyanBright
                com.ahmednawaz.vidsaver.model.EngineHealthState.REPAIRING -> "Repairing" to AudioAmber
                com.ahmednawaz.vidsaver.model.EngineHealthState.NEEDS_REPAIR -> strings.repairLabel to WarmOrange
            }
            Surface(
                color = statusColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.48f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onEnginePillClick)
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
}

@Composable
private fun VideoPreviewCard(
    info: MediaInfoState,
    customFileName: String,
    onCustomFileNameChange: (String) -> Unit,
    preferredOption: DownloadOption?,
    isQuickStarted: Boolean,
    accentColor: Color,
    onQuickButtonPositioned: (Offset) -> Unit,
    onPlayPreview: () -> Unit,
    onQuickDownload: () -> Unit
) {
    val accent = platformColor(info.platform)
    val viewsFormatted = LinkDetector.formatCount(info.viewCount)
    val likesFormatted = LinkDetector.formatCount(info.likeCount)
    val isPhotoOnly = info.photoOptions.isNotEmpty() && info.videoOptions.isEmpty()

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

                // Duration moved to BottomStart so it never collides with Quick Download at BottomEnd
                if (info.durationSeconds > 0L) {
                    Surface(
                        color = Color(0xD9050A18),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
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

                // Floating Quick Download button + quality/size chip (visible without scrolling!)
                if (preferredOption != null) {
                    val chipText = QueueScheduler.formatQuickChipLabel(preferredOption)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = Color(0xE0061026),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isQuickStarted) NeonGreen.copy(alpha = 0.65f) else CyanBright.copy(alpha = 0.55f)
                            )
                        ) {
                            Text(
                                text = if (isQuickStarted) "Queued • $chipText" else chipText,
                                color = if (isQuickStarted) NeonGreen else TextPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .widthIn(max = 148.dp)
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .onGloballyPositioned { coords ->
                                    val pos = coords.positionInRoot()
                                    onQuickButtonPositioned(
                                        Offset(
                                            x = pos.x + coords.size.width / 2f,
                                            y = pos.y + coords.size.height / 2f
                                        )
                                    )
                                }
                                .clip(CircleShape)
                                .clickable(
                                    enabled = !isQuickStarted,
                                    onClick = onQuickDownload
                                ),
                            shape = CircleShape,
                            color = if (isQuickStarted) Color(0xE6062E22) else Color(0xE6071830),
                            border = BorderStroke(
                                1.6.dp,
                                if (isQuickStarted) NeonGreen else accentColor
                            ),
                            shadowElevation = 8.dp
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        if (isQuickStarted) {
                                            Brush.linearGradient(listOf(NeonGreen.copy(alpha = 0.25f), NeonGreen.copy(alpha = 0.14f)))
                                        } else {
                                            Brush.linearGradient(listOf(CyanBright.copy(alpha = 0.28f), accentColor.copy(alpha = 0.34f)))
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isQuickStarted) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                    contentDescription = when {
                                        isQuickStarted -> "Download started"
                                        preferredOption.mediaType == MediaType.AUDIO -> "Download audio"
                                        preferredOption.mediaType == MediaType.PHOTO -> "Download photo"
                                        else -> "Download video"
                                    },
                                    tint = if (isQuickStarted) NeonGreen else accentColor,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                        }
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
                            Surface(color = SurfaceElevated, shape = RoundedCornerShape(8.dp)) {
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

                // Optional Rename Before Download
                OutlinedTextField(
                    value = customFileName,
                    onValueChange = onCustomFileNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    label = {
                        Text("Save As (Optional Rename)", fontSize = 10.5.sp, color = TextSecondary)
                    },
                    leadingIcon = {
                        Icon(Icons.Rounded.Edit, null, tint = CyanBright, modifier = Modifier.size(16.dp))
                    },
                    trailingIcon = {
                        if (customFileName.isNotEmpty()) {
                            IconButton(onClick = { onCustomFileNameChange("") }) {
                                Icon(Icons.Rounded.Close, "Reset name", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanBright,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = Color(0xFF070E21),
                        unfocusedContainerColor = Color(0xFF070E21),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                if (preferredOption != null && !isPhotoOnly) {
                    val btnLabel = if (preferredOption.mediaType == MediaType.AUDIO) {
                        "Download Audio (${preferredOption.label})"
                    } else {
                        "Download Video (${preferredOption.label})"
                    }
                    GradientActionButton(
                        text = btnLabel,
                        icon = Icons.Rounded.Download,
                        colors = listOf(Color(0xFF2563EB), ElectricCyan, accentColor),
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
private fun PhotoDownloadCard(
    options: List<DownloadOption>,
    onOptionClick: (DownloadOption) -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        accentBorder = CyanBright,
        secondaryBorder = PurpleBright
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Image, null, tint = CyanBright, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(7.dp))
                Text("Photo Available", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("Pictures/VidSpot", color = TextSecondary, fontSize = 10.sp)
            }
            options.forEach { opt ->
                GradientActionButton(
                    text = "Download Photo (${opt.extension.uppercase()})",
                    icon = Icons.Rounded.Download,
                    colors = listOf(Color(0xFF0284C7), CyanBright, NeonGreen),
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp,
                    onClick = { onOptionClick(opt) }
                )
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
    accentColor: Color,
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
                text = "Real source qualities only",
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
                accentBorder = accentColor,
                secondaryBorder = ElectricCyan
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accentColor.copy(alpha = 0.22f), ElectricCyan.copy(alpha = 0.10f))
                                )
                            )
                            .padding(horizontal = 11.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Videocam, null, tint = accentColor, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text("Video Quality", color = TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                Text("MP4 Format", color = accentColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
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
                                    (option.heightTarget ?: 0) >= 1800 -> "4K"
                                    (option.heightTarget ?: 0) >= 1250 -> "2K"
                                    (option.heightTarget ?: 0) >= 800 -> "FHD"
                                    (option.heightTarget ?: 0) >= 560 -> "HD"
                                    (option.heightTarget ?: 0) >= 400 -> "SD"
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
                                    320 -> "MAX"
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
                                    text = "Extract clean audio directly via bundled FFmpeg",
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
                    Surface(color = accent.copy(alpha = 0.18f), shape = RoundedCornerShape(5.dp)) {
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
private fun ShareSheetFlowCard(
    strings: UiStrings,
    accentColor: Color,
    selectedHint: String?,
    onPlatformClick: (String) -> Unit
) {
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
                        text = strings.shareFlowTitle,
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Surface(
                    color = Color(0xFF0A2E38),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.50f))
                ) {
                    Text(
                        text = "Auto-Detect",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Compact Share -> VidSpot visual flow strip
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF0B1633),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Share, null, tint = CyanBright, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Share",
                        color = TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "  →  ",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    VidSpotLogoMark(
                        modifier = Modifier.size(26.dp),
                        cornerRadius = 8.dp
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "VidSpot",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "  •  Auto Format",
                        color = TextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Row 1: Facebook | Instagram | YouTube | TikTok
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShareAppIconTile(
                    label = "Facebook",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onPlatformClick("Facebook") }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0xFF3B82F6), FacebookBlue))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "f", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }

                ShareAppIconTile(
                    label = "Instagram",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onPlatformClick("Instagram") }
                ) {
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
                        Canvas(modifier = Modifier.size(25.dp)) {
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

                ShareAppIconTile(
                    label = "YouTube",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onPlatformClick("YouTube") }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0xFFEF4444), YouTubeRed))),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .width(28.dp)
                                .height(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = YouTubeRed,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                ShareAppIconTile(
                    label = "TikTok",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onPlatformClick("TikTok") }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0A0F1D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(26.dp)) {
                            val w = size.width
                            val h = size.height
                            val drawNote = { color: Color, dx: Float, dy: Float ->
                                drawCircle(
                                    color = color,
                                    radius = w * 0.19f,
                                    center = Offset(w * 0.36f + dx, h * 0.72f + dy),
                                    style = Stroke(width = w * 0.13f)
                                )
                                drawLine(
                                    color = color,
                                    start = Offset(w * 0.52f + dx, h * 0.70f + dy),
                                    end = Offset(w * 0.52f + dx, h * 0.16f + dy),
                                    strokeWidth = w * 0.13f,
                                    cap = StrokeCap.Round
                                )
                                drawArc(
                                    color = color,
                                    startAngle = 90f,
                                    sweepAngle = 95f,
                                    useCenter = false,
                                    topLeft = Offset(w * 0.50f + dx, h * 0.02f + dy),
                                    size = Size(w * 0.42f, h * 0.34f),
                                    style = Stroke(width = w * 0.12f, cap = StrokeCap.Round)
                                )
                            }
                            drawNote(Color(0xFF25F4EE), -w * 0.05f, -h * 0.03f)
                            drawNote(Color(0xFFFE2C55), w * 0.05f, h * 0.03f)
                            drawNote(Color.White, 0f, 0f)
                        }
                    }
                }
            }

            // Row 2: X | Dailymotion | Pinterest | Web Link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShareAppIconTile(
                    label = "X",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onPlatformClick("X") }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0A0F1D)),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val w = size.width
                            val h = size.height
                            drawLine(
                                color = Color.White,
                                start = Offset(w * 0.14f, h * 0.12f),
                                end = Offset(w * 0.86f, h * 0.88f),
                                strokeWidth = w * 0.15f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color(0xFFE2E8F0),
                                start = Offset(w * 0.86f, h * 0.12f),
                                end = Offset(w * 0.14f, h * 0.88f),
                                strokeWidth = w * 0.11f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                ShareAppIconTile(
                    label = "Dailymotion",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onPlatformClick("Dailymotion") }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0xFF1E88E5), DailymotionBlue))),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(24.dp)) {
                            val w = size.width
                            val h = size.height
                            drawCircle(
                                color = Color.White,
                                radius = w * 0.25f,
                                center = Offset(w * 0.44f, h * 0.60f),
                                style = Stroke(width = w * 0.14f)
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(w * 0.68f, h * 0.14f),
                                end = Offset(w * 0.68f, h * 0.86f),
                                strokeWidth = w * 0.15f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }

                ShareAppIconTile(
                    label = "Pinterest",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onPlatformClick("Pinterest") }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(Color(0xFFFF2442), PinterestRed))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "P",
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                ShareAppIconTile(
                    label = "Snapchat",
                    highlighted = false,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onPlatformClick("Snapchat") }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SnapchatYellow),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(26.dp)) {
                            val w = size.width
                            val h = size.height
                            val ghost = Path().apply {
                                moveTo(w * 0.50f, h * 0.10f)
                                cubicTo(w * 0.30f, h * 0.10f, w * 0.27f, h * 0.29f, w * 0.27f, h * 0.42f)
                                cubicTo(w * 0.23f, h * 0.43f, w * 0.17f, h * 0.41f, w * 0.15f, h * 0.44f)
                                cubicTo(w * 0.13f, h * 0.47f, w * 0.20f, h * 0.50f, w * 0.24f, h * 0.52f)
                                cubicTo(w * 0.22f, h * 0.61f, w * 0.14f, h * 0.69f, w * 0.08f, h * 0.72f)
                                cubicTo(w * 0.12f, h * 0.76f, w * 0.22f, h * 0.77f, w * 0.27f, h * 0.79f)
                                cubicTo(w * 0.30f, h * 0.85f, w * 0.36f, h * 0.83f, w * 0.41f, h * 0.85f)
                                cubicTo(w * 0.45f, h * 0.87f, w * 0.47f, h * 0.91f, w * 0.50f, h * 0.91f)
                                cubicTo(w * 0.53f, h * 0.91f, w * 0.55f, h * 0.87f, w * 0.59f, h * 0.85f)
                                cubicTo(w * 0.64f, h * 0.83f, w * 0.70f, h * 0.85f, w * 0.73f, h * 0.79f)
                                cubicTo(w * 0.78f, h * 0.77f, w * 0.88f, h * 0.76f, w * 0.92f, h * 0.72f)
                                cubicTo(w * 0.86f, h * 0.69f, w * 0.78f, h * 0.61f, w * 0.76f, h * 0.52f)
                                cubicTo(w * 0.80f, h * 0.50f, w * 0.87f, h * 0.47f, w * 0.85f, h * 0.44f)
                                cubicTo(w * 0.83f, h * 0.41f, w * 0.77f, h * 0.43f, w * 0.73f, h * 0.42f)
                                cubicTo(w * 0.73f, h * 0.29f, w * 0.70f, h * 0.10f, w * 0.50f, h * 0.10f)
                                close()
                            }
                            drawPath(path = ghost, color = Color.White)
                            drawPath(
                                path = ghost,
                                color = Color(0xFF0A0F1D),
                                style = Stroke(width = w * 0.065f)
                            )
                        }
                    }
                }
            }

            Text(
                text = "Generic public Web Links & direct image URLs also work in Smart Link Detector & Batch Download.",
                color = TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (!selectedHint.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = accentColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.40f))
                ) {
                    Text(
                        text = selectedHint,
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepGuideRow("1", strings.step1, Color(0xFF2563EB))
                StepGuideRow("2", strings.step2, Color(0xFF10B981))
                StepGuideRow("3", strings.step3, Color(0xFFF97316))
            }
        }
    }
}

@Composable
private fun ShareAppIconTile(
    label: String,
    highlighted: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            border = if (highlighted) {
                BorderStroke(1.6.dp, accentColor)
            } else {
                BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            },
            shadowElevation = if (highlighted) 8.dp else 2.dp
        ) {
            content()
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = if (highlighted) accentColor else TextPrimary.copy(alpha = 0.88f),
            fontSize = 9.5.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StepGuideRow(
    num: String,
    text: String,
    accent: Color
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
                Text(text = num, color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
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
