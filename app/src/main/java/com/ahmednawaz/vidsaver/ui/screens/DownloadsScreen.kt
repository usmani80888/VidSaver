package com.ahmednawaz.vidsaver.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.ui.components.DownloadTaskCard
import com.ahmednawaz.vidsaver.ui.components.GlassCard
import com.ahmednawaz.vidsaver.ui.components.platformColor
import com.ahmednawaz.vidsaver.ui.theme.AudioAmberSoft
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.CyanSoft
import com.ahmednawaz.vidsaver.ui.theme.ElectricCyan
import com.ahmednawaz.vidsaver.ui.theme.EmeraldSoft
import com.ahmednawaz.vidsaver.ui.theme.ErrorBg
import com.ahmednawaz.vidsaver.ui.theme.ErrorRed
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.SurfaceCardHigh
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange

private enum class HistoryFilter(val label: String) {
    ALL("All"),
    VIDEO("Videos"),
    AUDIO("Audio")
}

@Composable
fun DownloadsScreen(
    tasks: List<DownloadTask>,
    history: List<HistoryItem>,
    bottomContentPadding: PaddingValues,
    onPauseTask: (String) -> Unit,
    onResumeTask: (String) -> Unit,
    onCancelTask: (String) -> Unit,
    onRetryTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit,
    onPlay: (HistoryItem) -> Unit,
    onShare: (HistoryItem) -> Unit,
    onConvertToAudio: (HistoryItem) -> Unit,
    onDelete: (HistoryItem) -> Unit
) {
    var filter by remember { mutableStateOf(HistoryFilter.ALL) }

    // Section A: Active / Queued / Processing / Paused
    val downloadingTasks = remember(tasks) {
        tasks.filter { it.status.isInDownloadingSection }
    }

    // Section C: Failed
    val failedTasks = remember(tasks) {
        tasks.filter { it.status == DownloadStatus.FAILED }
    }

    // Section B: Completed
    val videoCount = remember(history) { history.count { it.mediaType == MediaType.VIDEO } }
    val audioCount = remember(history) { history.count { it.mediaType == MediaType.AUDIO } }
    val filteredCompleted = remember(history, filter) {
        when (filter) {
            HistoryFilter.ALL -> history
            HistoryFilter.VIDEO -> history.filter { it.mediaType == MediaType.VIDEO }
            HistoryFilter.AUDIO -> history.filter { it.mediaType == MediaType.AUDIO }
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Library",
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "All downloads • Movies/VidSaver & Music/VidSaver",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        // Summary Stats Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatChip("Downloading", downloadingTasks.size.toString(), CyanBright, Modifier.weight(1f))
                StatChip("Completed", history.size.toString(), NeonGreen, Modifier.weight(1f))
                StatChip("Failed", failedTasks.size.toString(), if (failedTasks.isNotEmpty()) ErrorRed else WarmOrange, Modifier.weight(1f))
            }
        }

        // Section A: Downloading
        if (downloadingTasks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Downloading",
                    count = downloadingTasks.size,
                    badgeBg = CyanSoft,
                    badgeColor = CyanBright
                )
            }
            items(downloadingTasks, key = { "active_${it.id}" }) { task ->
                DownloadTaskCard(
                    task = task,
                    onPause = { onPauseTask(task.id) },
                    onResume = { onResumeTask(task.id) },
                    onCancel = { onCancelTask(task.id) },
                    onRetry = { onRetryTask(task.id) },
                    onPlay = { task.savedItem?.let(onPlay) },
                    onShare = { task.savedItem?.let(onShare) },
                    onDismiss = { onRemoveTask(task.id) }
                )
            }
        }

        // Section B: Completed
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionHeader(
                    title = "Completed",
                    count = filteredCompleted.size,
                    badgeBg = EmeraldSoft,
                    badgeColor = NeonGreen
                )
                Text(
                    text = "$videoCount video • $audioCount audio",
                    color = TextSecondary,
                    fontSize = 10.5.sp
                )
            }
        }

        item {
            Surface(
                color = SurfaceDark,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HistoryFilter.entries.forEach { item ->
                        val active = filter == item
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) CyanSoft else Color.Transparent)
                                .clickable { filter = item }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.label,
                                color = if (active) CyanBright else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        if (filteredCompleted.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), accentBorder = ElectricCyan.copy(alpha = 0.35f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = CyanBright,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No completed files yet",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Start a download from the Download tab — active progress and finished files appear here.",
                            color = TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        } else {
            items(filteredCompleted, key = { "done_${it.id}" }) { item ->
                LibraryItemCard(
                    item = item,
                    onPlay = { onPlay(item) },
                    onShare = { onShare(item) },
                    onConvertToAudio = { onConvertToAudio(item) },
                    onDelete = { onDelete(item) }
                )
            }
        }

        // Section C: Failed
        if (failedTasks.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                    SectionHeader(
                        title = "Failed",
                        count = failedTasks.size,
                        badgeBg = ErrorBg,
                        badgeColor = ErrorRed
                    )
                }
            }
            items(failedTasks, key = { "fail_${it.id}" }) { task ->
                DownloadTaskCard(
                    task = task,
                    onPause = {},
                    onResume = { onRetryTask(task.id) },
                    onCancel = { onRemoveTask(task.id) },
                    onRetry = { onRetryTask(task.id) },
                    onPlay = {},
                    onShare = {},
                    onDismiss = { onRemoveTask(task.id) }
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    badgeBg: Color,
    badgeColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
            Text(
                text = count.toString(),
                color = badgeColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, cornerRadius = 14.dp, accentBorder = valueColor.copy(alpha = 0.45f)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = valueColor, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = TextSecondary, fontSize = 10.sp)
        }
    }
}

@Composable
private fun LibraryItemCard(
    item: HistoryItem,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onConvertToAudio: () -> Unit,
    onDelete: () -> Unit
) {
    val isAudio = item.mediaType == MediaType.AUDIO
    val accent = if (isAudio) WarmOrange else NeonGreen
    val dateText = LinkDetector.formatDate(item.timestampMillis)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 18.dp,
        accentBorder = accent.copy(alpha = 0.42f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(88.dp)
                        .height(60.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isAudio) AudioAmberSoft else EmeraldSoft),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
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
                    Surface(
                        color = Color(0xCC050A18),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp)
                    ) {
                        Text(
                            text = item.qualityTag,
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(platformColor(item.platform), RoundedCornerShape(999.dp))
                        )
                        Text(
                            text = buildString {
                                append(item.platform.displayName)
                                append(" | ")
                                append(MediaFormatBuilder.formatBytes(item.sizeBytes))
                                if (dateText.isNotBlank()) {
                                    append(" | ")
                                    append(dateText)
                                }
                            },
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceCardHigh)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPlay)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = NeonGreen, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Play", color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (!isAudio) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onConvertToAudio)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.GraphicEq, null, tint = AudioGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Extract Audio", color = AudioGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row {
                    IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = TextPrimary, modifier = Modifier.size(17.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = ErrorRed, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
