package com.ahmednawaz.vidsaver.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.domain.ProgressParser
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.Platform
import com.ahmednawaz.vidsaver.ui.theme.AudioAmber
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.BorderBright
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.ElectricCyan
import com.ahmednawaz.vidsaver.ui.theme.EmeraldBright
import com.ahmednawaz.vidsaver.ui.theme.EmeraldPrimary
import com.ahmednawaz.vidsaver.ui.theme.ErrorBg
import com.ahmednawaz.vidsaver.ui.theme.ErrorRed
import com.ahmednawaz.vidsaver.ui.theme.DailymotionBlue
import com.ahmednawaz.vidsaver.ui.theme.FacebookBlue
import com.ahmednawaz.vidsaver.ui.theme.InstagramPink
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.PinterestRed
import com.ahmednawaz.vidsaver.ui.theme.PurpleBright
import com.ahmednawaz.vidsaver.ui.theme.RedditOrange
import com.ahmednawaz.vidsaver.ui.theme.SnapchatYellow
import com.ahmednawaz.vidsaver.ui.theme.SurfaceCardHigh
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextMuted
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.TikTokCyan
import com.ahmednawaz.vidsaver.ui.theme.VimeoCyan
import com.ahmednawaz.vidsaver.ui.theme.VividPurple
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange
import com.ahmednawaz.vidsaver.ui.theme.XSlate
import com.ahmednawaz.vidsaver.ui.theme.YouTubeRed

fun platformColor(platform: Platform): Color = when (platform) {
    Platform.FACEBOOK -> FacebookBlue
    Platform.YOUTUBE -> YouTubeRed
    Platform.INSTAGRAM -> InstagramPink
    Platform.TIKTOK -> TikTokCyan
    Platform.PINTEREST -> PinterestRed
    Platform.DAILYMOTION -> DailymotionBlue
    Platform.VIMEO -> VimeoCyan
    Platform.X -> XSlate
    Platform.REDDIT -> RedditOrange
    Platform.SNAPCHAT -> SnapchatYellow
    Platform.OTHER -> ElectricCyan
    Platform.UNKNOWN -> Color(0xFF64748B)
}

/**
 * Original VidSpot logo mark matching the adaptive launcher icon:
 * location-pin / spot silhouette (neon green -> cyan), dark-navy inner spot,
 * crisp white rounded play triangle, and subtle downward download chevron.
 */
@Composable
fun VidSpotLogoMark(
    modifier: Modifier = Modifier,
    withCardBackground: Boolean = true,
    cornerRadius: Dp = 14.dp
) {
    Box(
        modifier = if (withCardBackground) {
            modifier
                .clip(RoundedCornerShape(cornerRadius))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF050A18), Color(0xFF0D1B3E), Color(0xFF062938))
                    )
                )
        } else {
            modifier
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(if (withCardBackground) 0.88f else 1f)) {
            val sx = size.width / 108f
            val sy = size.height / 108f

            val pinPath = Path().apply {
                moveTo(54f * sx, 18f * sy)
                cubicTo(38.5f * sx, 18f * sy, 26f * sx, 30.5f * sy, 26f * sx, 46f * sy)
                cubicTo(26f * sx, 64f * sy, 45.8f * sx, 81.2f * sy, 51.9f * sx, 86.2f * sy)
                cubicTo(53.1f * sx, 87.2f * sy, 54.9f * sx, 87.2f * sy, 56.1f * sx, 86.2f * sy)
                cubicTo(62.2f * sx, 81.2f * sy, 82f * sx, 64f * sy, 82f * sx, 46f * sy)
                cubicTo(82f * sx, 30.5f * sy, 69.5f * sx, 18f * sy, 54f * sx, 18f * sy)
                close()
            }
            drawPath(
                path = pinPath,
                brush = Brush.linearGradient(
                    colors = listOf(NeonGreen, CyanBright),
                    start = Offset(26f * sx, 18f * sy),
                    end = Offset(82f * sx, 87f * sy)
                )
            )

            // Inner dark-navy spot circle
            drawCircle(
                color = Color(0xFF081229),
                radius = 17.5f * minOf(sx, sy),
                center = Offset(54f * sx, 46f * sy)
            )

            // Crisp white rounded play triangle
            val playPath = Path().apply {
                moveTo(48f * sx, 37.8f * sy)
                cubicTo(48f * sx, 36.2f * sy, 49.7f * sx, 35.3f * sy, 51.1f * sx, 36.1f * sy)
                lineTo(63.8f * sx, 44.1f * sy)
                cubicTo(65.1f * sx, 44.9f * sy, 65.1f * sx, 46.8f * sy, 63.8f * sx, 47.6f * sy)
                lineTo(51.1f * sx, 55.6f * sy)
                cubicTo(49.7f * sx, 56.4f * sy, 48f * sx, 55.5f * sy, 48f * sx, 53.9f * sy)
                close()
            }
            drawPath(path = playPath, color = Color.White)

            // Subtle download chevron tucked cleanly in the pin tip
            val chevronPath = Path().apply {
                moveTo(47.2f * sx, 68.5f * sy)
                lineTo(54f * sx, 75.3f * sy)
                lineTo(60.8f * sx, 68.5f * sy)
                lineTo(58.4f * sx, 66.1f * sy)
                lineTo(54f * sx, 70.5f * sy)
                lineTo(49.6f * sx, 66.1f * sy)
                close()
            }
            drawPath(path = chevronPath, color = Color(0xFF050A18))
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    accentBorder: Color? = null,
    secondaryBorder: Color? = null,
    backgroundColor: Color = SurfaceDark.copy(alpha = 0.94f),
    content: @Composable () -> Unit
) {
    val borderBrush = when {
        accentBorder != null && secondaryBorder != null -> Brush.linearGradient(
            listOf(accentBorder.copy(alpha = 0.65f), secondaryBorder.copy(alpha = 0.45f))
        )
        accentBorder != null -> Brush.verticalGradient(
            listOf(accentBorder.copy(alpha = 0.62f), accentBorder.copy(alpha = 0.18f))
        )
        else -> Brush.verticalGradient(
            listOf(BorderBright.copy(alpha = 0.72f), BorderSubtle.copy(alpha = 0.48f))
        )
    }
    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 2.dp
    ) {
        content()
    }
}

@Composable
fun HeroBannerCard(
    title: String = "Download Videos\nfrom Social Media",
    subtitle: String = "FB • IG • YT • TikTok • X • Dailymotion • Pinterest",
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF0284C7),
                        Color(0xFF2563EB),
                        Color(0xFF7C3AED),
                        Color(0xFF9333EA)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(1000f, 280f)
                )
            )
    ) {
        // Subtle translucent cyan-blue curved wave sheen on the right side
        Canvas(modifier = Modifier.matchParentSize()) {
            val wave = Path().apply {
                moveTo(size.width * 0.56f, size.height)
                quadraticTo(
                    size.width * 0.72f, size.height * 0.25f,
                    size.width * 1.02f, size.height * 0.14f
                )
                lineTo(size.width, size.height)
                close()
            }
            drawPath(
                wave,
                brush = Brush.horizontalGradient(
                    listOf(Color.White.copy(alpha = 0.0f), CyanBright.copy(alpha = 0.22f))
                )
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.Transparent,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(
                1.2.dp,
                Brush.horizontalGradient(
                    listOf(CyanBright.copy(alpha = 0.85f), Color(0xFF818CF8), Color(0xFFE879F9).copy(alpha = 0.85f))
                )
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 23.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "⚡",
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = subtitle,
                        color = Color(0xFFFDE047),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GradientActionButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    colors: List<Color> = listOf(Color(0xFF2563EB), ElectricCyan, NeonGreen),
    contentColor: Color = Color(0xFF031716),
    modifier: Modifier = Modifier,
    height: Dp = 50.dp,
    onClick: () -> Unit
) {
    val bgBrush = if (enabled) {
        Brush.horizontalGradient(colors)
    } else {
        Brush.horizontalGradient(listOf(SurfaceElevated, SurfaceElevated))
    }

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .background(bgBrush)
            .clickable(enabled = enabled && !isLoading, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.2.dp,
                    color = contentColor
                )
                Spacer(Modifier.width(8.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else TextMuted,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                color = if (enabled) contentColor else TextMuted,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PlatformBadge(
    platform: Platform,
    modifier: Modifier = Modifier,
    labelOverride: String? = null,
    showDetectedPrefix: Boolean = false
) {
    val accent = platformColor(platform)
    val icon = when (platform) {
        Platform.FACEBOOK -> Icons.Rounded.Public
        Platform.YOUTUBE -> Icons.Rounded.PlayCircle
        Platform.INSTAGRAM -> Icons.Rounded.Videocam
        Platform.TIKTOK -> Icons.Rounded.MusicNote
        else -> Icons.Rounded.Link
    }
    val text = labelOverride ?: if (showDetectedPrefix) {
        "${platform.displayName} detected"
    } else {
        platform.displayName
    }

    Surface(
        modifier = modifier,
        color = Color(0xCC091026),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(accent, CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = text,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/**
 * Real-time Download Task Card inspired by the user's reference download manager screenshot.
 * Uses only real downloaded bytes, total bytes, speed (KB/s or MB/s), and ETA.
 */
@Composable
fun DownloadTaskCard(
    task: DownloadTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAudio = task.mediaType == MediaType.AUDIO
    val accent = when (task.status) {
        DownloadStatus.COMPLETED -> NeonGreen
        DownloadStatus.FAILED -> ErrorRed
        DownloadStatus.PAUSED -> WarmOrange
        else -> if (isAudio) AudioGold else CyanBright
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (task.progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 220),
        label = "dlProgress"
    )

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        accentBorder = accent
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Thumbnail with quality tag & duration overlay
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceCardHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (!task.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = task.thumbnailUrl,
                            contentDescription = task.fileName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = if (isAudio) Icons.Rounded.AudioFile else Icons.Rounded.Videocam,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    // Bottom dark strip with quality badge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .background(Color(0xBB050A18))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = task.qualityTag,
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            if (task.mediaInfo.durationSeconds > 0L) {
                                Text(
                                    text = LinkDetector.formatDuration(task.mediaInfo.durationSeconds),
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(platformColor(task.platform), CircleShape)
                            )
                            Text(
                                text = "${task.platform.displayName} • ${task.option.extension.uppercase()}",
                                color = TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = when (task.status) {
                                DownloadStatus.COMPLETED -> "100% Downloaded"
                                DownloadStatus.FAILED -> task.statusMessage.ifBlank { "Failed" }
                                DownloadStatus.PAUSED -> "Paused • ${task.progressPercent.toInt()}%"
                                DownloadStatus.PROCESSING -> "Processing..."
                                else -> "${task.progressPercent.toInt()}% Downloaded"
                            },
                            color = accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = task.fileName,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(Modifier.height(4.dp))

                    // Real downloaded / total size
                    Text(
                        text = when (task.status) {
                            DownloadStatus.FAILED -> task.errorMessage ?: task.statusMessage
                            DownloadStatus.COMPLETED -> "${MediaFormatBuilder.formatBytes(task.totalBytes)} • Saved"
                            DownloadStatus.PROCESSING -> task.statusMessage
                            else -> MediaFormatBuilder.formatDownloadedVsTotal(
                                task.downloadedBytes,
                                task.totalBytes
                            )
                        },
                        color = if (task.status == DownloadStatus.FAILED) ErrorRed else TextSecondary,
                        fontSize = 11.sp,
                        maxLines = if (task.status == DownloadStatus.FAILED) 2 else 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Animated gradient progress bar
            if (task.status != DownloadStatus.FAILED) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SurfaceElevated)
                ) {
                    val barColors = when (task.status) {
                        DownloadStatus.PAUSED -> listOf(WarmOrange, AudioGold)
                        DownloadStatus.COMPLETED -> listOf(EmeraldPrimary, NeonGreen)
                        else -> if (isAudio) listOf(WarmOrange, AudioGold) else listOf(Color(0xFF2563EB), CyanBright, NeonGreen)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (task.status == DownloadStatus.COMPLETED) 1f else animatedProgress)
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Brush.horizontalGradient(barColors))
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Bottom telemetry + controls row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                when (task.status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        val speedStr = ProgressParser.formatSpeed(task.speedBytesPerSec)
                        val etaStr = LinkDetector.formatEta(task.etaSeconds).removeSuffix(" left")
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (speedStr.isNotBlank()) "Speed: $speedStr" else task.statusMessage,
                                color = accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            if (task.etaSeconds >= 0L) {
                                Text(
                                    text = "Remaining: $etaStr",
                                    color = TextSecondary,
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SmallActionPill(
                                icon = Icons.Rounded.Pause,
                                label = "Pause",
                                color = WarmOrange,
                                onClick = onPause
                            )
                            Spacer(Modifier.width(6.dp))
                            SmallActionPill(
                                icon = Icons.Rounded.Close,
                                label = "Cancel",
                                color = ErrorRed,
                                onClick = onCancel
                            )
                        }
                    }

                    DownloadStatus.PROCESSING -> {
                        Text(
                            text = task.statusMessage,
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                    }

                    DownloadStatus.PAUSED -> {
                        Text(
                            text = "Paused",
                            color = WarmOrange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SmallActionPill(
                                icon = Icons.Rounded.PlayArrow,
                                label = "Resume",
                                color = NeonGreen,
                                onClick = onResume
                            )
                            Spacer(Modifier.width(6.dp))
                            SmallActionPill(
                                icon = Icons.Rounded.Close,
                                label = "Cancel",
                                color = ErrorRed,
                                onClick = onCancel
                            )
                        }
                    }

                    DownloadStatus.FAILED -> {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = ErrorRed, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = task.statusMessage,
                                color = ErrorRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SmallActionPill(
                                icon = Icons.Rounded.Refresh,
                                label = "Retry",
                                color = CyanBright,
                                onClick = onRetry
                            )
                            Spacer(Modifier.width(6.dp))
                            SmallActionPill(
                                icon = Icons.Rounded.Close,
                                label = "Remove",
                                color = ErrorRed,
                                onClick = onDismiss
                            )
                        }
                    }

                    DownloadStatus.COMPLETED -> {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = NeonGreen, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Ready in Library",
                                color = NeonGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SmallActionPill(
                                icon = Icons.Rounded.PlayArrow,
                                label = "Play",
                                color = NeonGreen,
                                onClick = onPlay
                            )
                            Spacer(Modifier.width(6.dp))
                            IconButton(onClick = onShare, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.Share, "Share", tint = TextPrimary, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, "Dismiss", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    DownloadStatus.CANCELLED -> Unit
                }
            }
        }
    }
}

@Composable
private fun SmallActionPill(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        color = color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ShimmerVideoSkeleton() {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val xShift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(SurfaceElevated, Color(0xFF1F3568), SurfaceElevated),
        start = Offset(xShift, 0f),
        end = Offset(xShift + 300f, 180f)
    )

    GlassCard(modifier = Modifier.fillMaxWidth(), accentBorder = ElectricCyan, secondaryBorder = VividPurple) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(shimmerBrush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(16.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(shimmerBrush)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(shimmerBrush)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(shimmerBrush)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(110.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(shimmerBrush)
                )
            }
        }
    }
}

@Composable
fun ErrorDetailCard(
    title: String,
    message: String,
    canRetry: Boolean,
    suggestUpdate: Boolean,
    suggestAuth: Boolean = false,
    suggestRepair: Boolean = false,
    onRetry: () -> Unit,
    onOpenUpdater: () -> Unit,
    onRepairEngine: () -> Unit = onOpenUpdater,
    onDismiss: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        accentBorder = ErrorRed,
        backgroundColor = Color(0xFF1A0E1B)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ErrorBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = ErrorRed, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(2.dp))
                    Text(message, color = TextSecondary, fontSize = 12.sp, lineHeight = 17.sp)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, "Dismiss", tint = TextSecondary, modifier = Modifier.size(16.dp))
                }
            }
            if (canRetry || suggestUpdate || suggestAuth || suggestRepair) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (suggestRepair) {
                        SmallActionPill(
                            icon = Icons.Rounded.Refresh,
                            label = "Repair Engine",
                            color = WarmOrange,
                            onClick = onRepairEngine
                        )
                    }
                    if (canRetry) {
                        SmallActionPill(
                            icon = Icons.Rounded.Refresh,
                            label = "Retry",
                            color = CyanBright,
                            onClick = onRetry
                        )
                    }
                    if (suggestUpdate) {
                        SmallActionPill(
                            icon = Icons.Rounded.CheckCircle,
                            label = "Update yt-dlp",
                            color = PurpleBright,
                            onClick = onOpenUpdater
                        )
                    }
                    if (suggestAuth) {
                        SmallActionPill(
                            icon = Icons.Rounded.Link,
                            label = "Cookies",
                            color = AudioGold,
                            onClick = onOpenUpdater
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DuplicateDownloadDialog(
    title: String,
    qualityLabel: String,
    isActiveOrPaused: Boolean,
    onOpenLibrary: () -> Unit,
    onDownloadAgain: () -> Unit,
    onCancel: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onCancel,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(WarmOrange.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = WarmOrange,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = if (isActiveOrPaused) "Already in Library Queue" else "Already downloaded",
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isActiveOrPaused) {
                        "This exact video/audio quality is already downloading, queued, or paused."
                    } else {
                        "You already have this exact video/audio quality saved in your Library."
                    },
                    color = TextSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp
                )
                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = title,
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = qualityLabel,
                            color = CyanBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GradientActionButton(
                    text = "Open in Library",
                    colors = listOf(Color(0xFF0284C7), ElectricCyan, NeonGreen),
                    contentColor = Color(0xFF031921),
                    height = 42.dp,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenLibrary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onCancel),
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Cancel", color = TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onDownloadAgain),
                        color = WarmOrange.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, WarmOrange.copy(alpha = 0.55f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Download Again", color = WarmOrange, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        dismissButton = null
    )
}
