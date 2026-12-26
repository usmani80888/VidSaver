package com.ahmednawaz.vidsaver.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ahmednawaz.vidsaver.domain.LibraryQueryEngine
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.LibraryPlatformFilter
import com.ahmednawaz.vidsaver.model.LibrarySort
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.StorageSummary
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
import com.ahmednawaz.vidsaver.ui.theme.PurpleBright
import com.ahmednawaz.vidsaver.ui.theme.SurfaceCardHigh
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextMuted
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange

@Composable
fun DownloadsScreen(
    tasks: List<DownloadTask>,
    history: List<HistoryItem>,
    deviceFreeBytes: Long?,
    bottomContentPadding: PaddingValues,
    onPauseTask: (String) -> Unit,
    onResumeTask: (String) -> Unit,
    onCancelTask: (String) -> Unit,
    onRetryTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit,
    onPlay: (HistoryItem) -> Unit,
    onOpenExternal: (HistoryItem) -> Unit,
    onShare: (HistoryItem) -> Unit,
    onConvertToAudio: (HistoryItem) -> Unit,
    onDelete: (HistoryItem) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var platformFilter by remember { mutableStateOf(LibraryPlatformFilter.ALL) }
    var sortOrder by remember { mutableStateOf(LibrarySort.NEWEST) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    // Section A: Active / Queued / Processing / Paused
    val downloadingTasks = remember(tasks) {
        tasks.filter { it.status.isInDownloadingSection }
    }

    // Section C: Failed
    val failedTasks = remember(tasks) {
        tasks.filter { it.status == DownloadStatus.FAILED }
    }

    // Real storage totals computed across all saved files
    val storageSummary = remember(history, deviceFreeBytes) {
        LibraryQueryEngine.computeStorageSummary(history, deviceFreeBytes)
    }

    // Section B: Completed filtered & sorted via pure-Kotlin query engine
    val filteredCompleted = remember(history, searchQuery, platformFilter, sortOrder) {
        LibraryQueryEngine.filterAndSort(
            items = history,
            query = searchQuery,
            platformFilter = platformFilter,
            sort = sortOrder
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding.calculateBottomPadding() + 24.dp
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
                    text = "All downloads • Movies/VidSpot, Music/VidSpot & Pictures/VidSpot",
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

        // Storage Summary Card (real totals & phone free space)
        item {
            StorageSummaryCard(summary = storageSummary)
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

        // Section B: Completed Header + Sort Control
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

                Box {
                    Surface(
                        color = SurfaceElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { sortMenuExpanded = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort",
                                tint = CyanBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = sortOrder.label,
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false },
                        containerColor = SurfaceDark
                    ) {
                        LibrarySort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        color = if (option == sortOrder) NeonGreen else TextPrimary,
                                        fontWeight = if (option == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {
                                    sortOrder = option
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Search Box (filters by title, uploader, platform, quality)
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                placeholder = {
                    Text(
                        text = "Search by title, creator, or platform...",
                        fontSize = 12.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = CyanBright,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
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
        }

        // Platform Filter Chips: All, Facebook, YouTube, Instagram, TikTok, Audio
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryPlatformFilter.entries.forEach { chip ->
                    val selected = platformFilter == chip
                    val chipColor = if (chip == LibraryPlatformFilter.AUDIO) AudioGold else CyanBright
                    Surface(
                        color = if (selected) chipColor.copy(alpha = 0.20f) else SurfaceDark,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            1.dp,
                            if (selected) chipColor.copy(alpha = 0.75f) else BorderSubtle
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { platformFilter = chip }
                    ) {
                        Text(
                            text = chip.label,
                            color = if (selected) chipColor else TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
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
                            text = if (history.isEmpty()) "No completed files yet" else "No matching downloads",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (history.isEmpty()) {
                                "Start a download from the Download tab — active progress and finished files appear here."
                            } else {
                                "Try clearing your search or switching platform filters."
                            },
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
                    onOpenExternal = { onOpenExternal(item) },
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
private fun StorageSummaryCard(summary: StorageSummary) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        accentBorder = PurpleBright.copy(alpha = 0.55f),
        secondaryBorder = ElectricCyan.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Storage, null, tint = PurpleBright, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Storage Summary",
                        color = TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "VidSpot: ${MediaFormatBuilder.formatBytes(summary.totalBytes)}",
                    color = NeonGreen,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StorageMiniPill(
                    label = "Videos (${summary.videoCount})",
                    value = MediaFormatBuilder.formatBytes(summary.videoBytes),
                    color = CyanBright,
                    modifier = Modifier.weight(1f)
                )
                StorageMiniPill(
                    label = "Audio (${summary.audioCount})",
                    value = MediaFormatBuilder.formatBytes(summary.audioBytes),
                    color = AudioGold,
                    modifier = Modifier.weight(1f)
                )
                if (summary.photoCount > 0) {
                    StorageMiniPill(
                        label = "Photos (${summary.photoCount})",
                        value = MediaFormatBuilder.formatBytes(summary.photoBytes),
                        color = PurpleBright,
                        modifier = Modifier.weight(1f)
                    )
                }
                StorageMiniPill(
                    label = "Free Space",
                    value = summary.deviceFreeBytes?.let { MediaFormatBuilder.formatBytes(it) } ?: "—",
                    color = NeonGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun StorageMiniPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = SurfaceElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = color,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
    onOpenExternal: () -> Unit,
    onShare: () -> Unit,
    onConvertToAudio: () -> Unit,
    onDelete: () -> Unit
) {
    val isAudio = item.mediaType == MediaType.AUDIO
    val isPhoto = item.mediaType == MediaType.PHOTO
    val accent = when {
        isAudio -> WarmOrange
        isPhoto -> CyanBright
        else -> NeonGreen
    }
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
                        .background(
                            when {
                                isAudio -> AudioAmberSoft
                                isPhoto -> CyanSoft
                                else -> EmeraldSoft
                            }
                        ),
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
                            imageVector = when {
                                isAudio -> Icons.Rounded.AudioFile
                                isPhoto -> Icons.Rounded.FolderOpen
                                else -> Icons.Rounded.Videocam
                            },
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
                    if (item.uploader.isNotBlank()) {
                        Text(
                            text = item.uploader,
                            color = CyanBright,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(3.dp))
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
                    Icon(Icons.Rounded.PlayArrow, null, tint = accent, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(if (isPhoto) "View" else "Play", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                if (!isAudio && !isPhoto) {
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
                    if (isAudio) {
                        IconButton(onClick = onOpenExternal, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open with",
                                tint = CyanBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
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
