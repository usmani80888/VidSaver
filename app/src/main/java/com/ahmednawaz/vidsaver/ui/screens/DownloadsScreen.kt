package com.ahmednawaz.vidsaver.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.ahmednawaz.vidsaver.domain.LibraryQueryEngine
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.domain.VideoPlayerLogic
import com.ahmednawaz.vidsaver.model.DownloadStatus
import com.ahmednawaz.vidsaver.model.DownloadTask
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.LibraryMediaTab
import com.ahmednawaz.vidsaver.model.LibraryPlatformFilter
import com.ahmednawaz.vidsaver.model.LibrarySort
import com.ahmednawaz.vidsaver.model.LibraryViewMode
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.model.StorageSummary
import com.ahmednawaz.vidsaver.ui.components.DownloadTaskCard
import com.ahmednawaz.vidsaver.ui.components.GlassCard
import com.ahmednawaz.vidsaver.ui.components.MultiDeleteConfirmDialog
import com.ahmednawaz.vidsaver.ui.components.platformColor
import com.ahmednawaz.vidsaver.ui.theme.AppStrings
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
import com.ahmednawaz.vidsaver.ui.theme.UiStrings
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange

@Composable
fun DownloadsScreen(
    tasks: List<DownloadTask>,
    history: List<HistoryItem>,
    deviceFreeBytes: Long?,
    resumePositions: Map<String, Long> = emptyMap(),
    viewMode: LibraryViewMode = LibraryViewMode.LIST,
    selectedMediaTab: LibraryMediaTab = LibraryMediaTab.ALL,
    strings: UiStrings = AppStrings.english,
    customFolderLabel: String? = null,
    bottomContentPadding: PaddingValues,
    onSelectMediaTab: (LibraryMediaTab) -> Unit = {},
    onSetViewMode: (LibraryViewMode) -> Unit = {},
    onPauseTask: (String) -> Unit,
    onResumeTask: (String) -> Unit,
    onCancelTask: (String) -> Unit,
    onRetryTask: (String) -> Unit,
    onRemoveTask: (String) -> Unit,
    onPlay: (HistoryItem) -> Unit,
    onPlayAllAudio: () -> Unit = {},
    onShowDetails: (HistoryItem) -> Unit = {},
    onOpenExternal: (HistoryItem) -> Unit,
    onShare: (HistoryItem) -> Unit,
    onShareMultiple: (List<HistoryItem>) -> Unit = {},
    onConvertToAudio: (HistoryItem) -> Unit,
    onDelete: (HistoryItem) -> Unit,
    onDeleteMultiple: (List<HistoryItem>) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var platformFilter by remember { mutableStateOf(LibraryPlatformFilter.ALL) }
    var sortOrder by remember { mutableStateOf(LibrarySort.NEWEST) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMultiDeleteConfirm by remember { mutableStateOf(false) }

    val downloadingTasks = remember(tasks) { tasks.filter { it.status.isInDownloadingSection } }
    val failedTasks = remember(tasks) { tasks.filter { it.status == DownloadStatus.FAILED } }
    val storageSummary = remember(history, deviceFreeBytes) {
        LibraryQueryEngine.computeStorageSummary(history, deviceFreeBytes)
    }
    // If user had PHOTOS selected and deleted the last photo, fall back safely to ALL.
    val activeTab = if (selectedMediaTab == LibraryMediaTab.PHOTOS && storageSummary.photoCount == 0) {
        LibraryMediaTab.ALL
    } else {
        selectedMediaTab
    }
    val continueWatching = remember(history, resumePositions) {
        LibraryQueryEngine.computeContinueWatching(history, resumePositions)
    }
    val showContinueWatching = continueWatching.isNotEmpty() &&
        (activeTab == LibraryMediaTab.ALL || activeTab == LibraryMediaTab.VIDEOS) &&
        searchQuery.isBlank()
    val cwExcludeIds = remember(continueWatching, showContinueWatching) {
        if (showContinueWatching) continueWatching.map { it.first.id }.toSet() else emptySet()
    }
    val filteredCompleted = remember(history, searchQuery, platformFilter, sortOrder, activeTab, cwExcludeIds) {
        LibraryQueryEngine.filterAndSort(
            items = history,
            query = searchQuery,
            platformFilter = platformFilter,
            sort = sortOrder,
            mediaTab = activeTab,
            excludeIds = cwExcludeIds
        )
    }
    val audioCount = storageSummary.audioCount
    val multiSummary = remember(history, selectedIds) {
        LibraryQueryEngine.computeMultiSelectSummary(history, selectedIds)
    }

    val toggleSelect: (String) -> Unit = { id ->
        val next = if (id in selectedIds) selectedIds - id else selectedIds + id
        selectedIds = next
        if (next.isEmpty()) multiSelectMode = false
    }

    val startSelect: (String) -> Unit = { id ->
        multiSelectMode = true
        selectedIds = selectedIds + id
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = bottomContentPadding.calculateBottomPadding() + if (multiSelectMode) 88.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.libraryTitle, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = if (!customFolderLabel.isNullOrBlank()) {
                                "Saving new files to $customFolderLabel"
                            } else {
                                "Movies/VidSpot • Music/VidSpot • Pictures/VidSpot"
                            },
                            color = TextSecondary,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (history.isNotEmpty()) {
                        Surface(
                            color = if (multiSelectMode) NeonGreen.copy(alpha = 0.18f) else SurfaceDark,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (multiSelectMode) NeonGreen else BorderSubtle),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    if (multiSelectMode) {
                                        multiSelectMode = false
                                        selectedIds = emptySet()
                                    } else {
                                        multiSelectMode = true
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Checklist, null, tint = if (multiSelectMode) NeonGreen else CyanBright, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (multiSelectMode) "Done" else "Select",
                                    color = if (multiSelectMode) NeonGreen else CyanBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Summary Stats Strip
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatChip("Downloading", downloadingTasks.size.toString(), CyanBright, Modifier.weight(1f))
                    StatChip("Completed", history.size.toString(), NeonGreen, Modifier.weight(1f))
                    StatChip("Failed", failedTasks.size.toString(), if (failedTasks.isNotEmpty()) ErrorRed else WarmOrange, Modifier.weight(1f))
                }
            }

            // Clean All / Videos / Audio (+ Photos when present) Filter Tabs with reconciled sizes
            item {
                LibraryMediaFilterTabs(
                    summary = storageSummary,
                    activeTab = activeTab,
                    strings = strings,
                    onSelectTab = onSelectMediaTab
                )
            }

            // Continue Watching (kept separate on All/Videos; hidden while searching to avoid duplication)
            if (showContinueWatching) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Continue Watching", continueWatching.size, CyanSoft, CyanBright)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(continueWatching, key = { "cw_${it.first.id}" }) { (item, posMs) ->
                                ContinueWatchingCard(
                                    item = item,
                                    resumeMs = posMs,
                                    onClick = { onPlay(item) }
                                )
                            }
                        }
                    }
                }
            }

            // Section A: Downloading
            if (downloadingTasks.isNotEmpty()) {
                item {
                    SectionHeader("Downloading", downloadingTasks.size, CyanSoft, CyanBright)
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

            // Completed header + Grid/List toggle + Play All (Audio) + Sort
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val sectionLabel = when (activeTab) {
                        LibraryMediaTab.ALL -> strings.mediaTabAll
                        LibraryMediaTab.VIDEOS -> strings.mediaTabVideos
                        LibraryMediaTab.AUDIO -> strings.mediaTabAudio
                        LibraryMediaTab.PHOTOS -> strings.mediaTabPhotos
                    }
                    SectionHeader(sectionLabel, filteredCompleted.size, EmeraldSoft, NeonGreen)

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (audioCount > 0 && (activeTab == LibraryMediaTab.AUDIO || activeTab == LibraryMediaTab.ALL)) {
                            Surface(
                                color = AudioAmberSoft,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, AudioGold.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onPlayAllAudio)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, null, tint = AudioGold, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.playAllLabel, color = AudioGold, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Grid / List Toggle (persisted)
                        Surface(
                            color = SurfaceDark,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSetViewMode(if (viewMode == LibraryViewMode.LIST) LibraryViewMode.GRID else LibraryViewMode.LIST)
                                }
                        ) {
                            Box(modifier = Modifier.padding(6.dp)) {
                                Icon(
                                    imageVector = if (viewMode == LibraryViewMode.LIST) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                                    contentDescription = if (viewMode == LibraryViewMode.LIST) "Switch to grid view" else "Switch to list view",
                                    tint = CyanBright,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Box {
                            Surface(
                                color = SurfaceDark,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { sortMenuExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Sort, null, tint = CyanBright, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(sortOrder.label, color = TextPrimary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }, containerColor = SurfaceDark) {
                                LibrarySort.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                option.label,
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
            }

            // Search box
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    placeholder = {
                        Text(strings.searchPlaceholder, fontSize = 12.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = CyanBright, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, "Clear search", tint = TextSecondary, modifier = Modifier.size(16.dp))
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

            // Platform Filter Chips (media type handled cleanly by All/Videos/Audio tabs above)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LibraryPlatformFilter.platformChips.forEach { chip ->
                        val selected = platformFilter == chip
                        Surface(
                            color = if (selected) CyanBright.copy(alpha = 0.20f) else SurfaceDark,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (selected) CyanBright.copy(alpha = 0.75f) else BorderSubtle),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { platformFilter = chip }
                        ) {
                            Text(
                                text = chip.label,
                                color = if (selected) CyanBright else TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Empty State or Grid/List Completed Items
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
                                Icon(Icons.Rounded.FolderOpen, null, tint = CyanBright, modifier = Modifier.size(30.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (history.isEmpty()) strings.emptyLibraryTitle else strings.emptyFilteredTitle,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = when {
                                    history.isEmpty() -> "Start a download from the Download tab — active progress and finished files appear here."
                                    showContinueWatching && filteredCompleted.isEmpty() && searchQuery.isBlank() && platformFilter == LibraryPlatformFilter.ALL ->
                                        "Your videos are in Continue Watching above."
                                    else -> "Try switching tabs, clearing your search, or choosing All platforms."
                                },
                                color = TextSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            } else if (viewMode == LibraryViewMode.GRID) {
                val rows = filteredCompleted.chunked(2)
                items(rows, key = { row -> "grid_${row.joinToString("_") { it.id }}" }) { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { item ->
                            LibraryGridTile(
                                item = item,
                                multiSelectMode = multiSelectMode,
                                isSelected = item.id in selectedIds,
                                modifier = Modifier.weight(1f),
                                onClick = { if (multiSelectMode) toggleSelect(item.id) else onPlay(item) },
                                onLongClick = { startSelect(item.id) },
                                onDetails = { onShowDetails(item) }
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(filteredCompleted, key = { "done_${it.id}" }) { item ->
                    LibraryItemCard(
                        item = item,
                        multiSelectMode = multiSelectMode,
                        isSelected = item.id in selectedIds,
                        onClick = { if (multiSelectMode) toggleSelect(item.id) else onPlay(item) },
                        onLongClick = { startSelect(item.id) },
                        onDetails = { onShowDetails(item) },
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
                        SectionHeader("Failed", failedTasks.size, ErrorBg, ErrorRed)
                    }
                }
                items(failedTasks, key = { "failed_${it.id}" }) { task ->
                    DownloadTaskCard(
                        task = task,
                        onPause = { onPauseTask(task.id) },
                        onResume = { onResumeTask(task.id) },
                        onCancel = { onCancelTask(task.id) },
                        onRetry = { onRetryTask(task.id) },
                        onPlay = { },
                        onShare = { },
                        onDismiss = { onRemoveTask(task.id) }
                    )
                }
            }
        }

        // Sticky Multi-Select Action Bar
        if (multiSelectMode && selectedIds.isNotEmpty()) {
            val selectedItems = history.filter { it.id in selectedIds }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = bottomContentPadding.calculateBottomPadding() + 10.dp),
                color = SurfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.65f)),
                shadowElevation = 14.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${multiSummary.count} selected", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        Text(MediaFormatBuilder.formatStorageBytes(multiSummary.totalBytes), color = NeonGreen, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = CyanSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onShareMultiple(selectedItems)
                                    multiSelectMode = false
                                    selectedIds = emptySet()
                                }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Share, null, tint = CyanBright, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Share", color = CyanBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            color = ErrorBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { showMultiDeleteConfirm = true }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.DeleteOutline, null, tint = ErrorRed, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", color = ErrorRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMultiDeleteConfirm) {
        val selectedItems = history.filter { it.id in selectedIds }
        MultiDeleteConfirmDialog(
            count = multiSummary.count,
            totalBytes = multiSummary.totalBytes,
            onConfirm = {
                showMultiDeleteConfirm = false
                onDeleteMultiple(selectedItems)
                multiSelectMode = false
                selectedIds = emptySet()
            },
            onDismiss = { showMultiDeleteConfirm = false }
        )
    }
}

@Composable
private fun ContinueWatchingCard(item: HistoryItem, resumeMs: Long, onClick: () -> Unit) {
    val durMs = item.durationSeconds * 1000L
    val frac = VideoPlayerLogic.progressFraction(resumeMs, durMs)
    Surface(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        color = SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.45f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(Color(0xFF060B1A)),
                contentAlignment = Alignment.Center
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(model = item.thumbnailUrl, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.Videocam, null, tint = CyanBright, modifier = Modifier.size(28.dp))
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC050A18)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = NeonGreen, modifier = Modifier.size(20.dp))
                }
            }
            if (durMs > 0L) {
                LinearProgressIndicator(
                    progress = { frac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = NeonGreen,
                    trackColor = SurfaceElevated
                )
            }
            Text(
                text = item.title,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun LibraryMediaFilterTabs(
    summary: StorageSummary,
    activeTab: LibraryMediaTab,
    strings: UiStrings,
    onSelectTab: (LibraryMediaTab) -> Unit
) {
    val allCount = summary.videoCount + summary.audioCount + summary.photoCount
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaTabCard(
                label = "${strings.mediaTabAll} ($allCount)",
                sizeText = MediaFormatBuilder.formatStorageBytes(summary.totalBytes),
                accent = NeonGreen,
                selected = activeTab == LibraryMediaTab.ALL,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(LibraryMediaTab.ALL) }
            )
            MediaTabCard(
                label = "${strings.mediaTabVideos} (${summary.videoCount})",
                sizeText = MediaFormatBuilder.formatStorageBytes(summary.videoBytes),
                accent = CyanBright,
                selected = activeTab == LibraryMediaTab.VIDEOS,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(LibraryMediaTab.VIDEOS) }
            )
            MediaTabCard(
                label = "${strings.mediaTabAudio} (${summary.audioCount})",
                sizeText = MediaFormatBuilder.formatStorageBytes(summary.audioBytes),
                accent = AudioGold,
                selected = activeTab == LibraryMediaTab.AUDIO,
                modifier = Modifier.weight(1f),
                onClick = { onSelectTab(LibraryMediaTab.AUDIO) }
            )
            if (summary.photoCount > 0) {
                MediaTabCard(
                    label = "${strings.mediaTabPhotos} (${summary.photoCount})",
                    sizeText = MediaFormatBuilder.formatStorageBytes(summary.photoBytes),
                    accent = PurpleBright,
                    selected = activeTab == LibraryMediaTab.PHOTOS,
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectTab(LibraryMediaTab.PHOTOS) }
                )
            }
        }

        summary.deviceFreeBytes?.let { free ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Storage, null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${strings.freeSpaceLabel}: ${MediaFormatBuilder.formatStorageBytes(free)}",
                        color = TextSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "VidSpot: ${MediaFormatBuilder.formatStorageBytes(summary.totalBytes)}",
                    color = NeonGreen.copy(alpha = 0.90f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun MediaTabCard(
    label: String,
    sizeText: String,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "$label, $sizeText${if (selected) ", selected" else ""}"
            },
        color = if (selected) accent.copy(alpha = 0.18f) else SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else BorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = sizeText,
                color = if (selected) accent else TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                color = if (selected) accent.copy(alpha = 0.92f) else TextSecondary,
                fontSize = 9.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, badgeBg: Color, badgeColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
        Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
            Text(count.toString(), color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, cornerRadius = 14.dp, accentBorder = valueColor.copy(alpha = 0.45f)) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, color = valueColor, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = TextSecondary, fontSize = 10.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryGridTile(
    item: HistoryItem,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDetails: () -> Unit
) {
    val accent = when (item.mediaType) {
        MediaType.AUDIO -> WarmOrange
        MediaType.PHOTO -> CyanBright
        MediaType.VIDEO -> NeonGreen
    }
    GlassCard(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        cornerRadius = 16.dp,
        accentBorder = if (isSelected) NeonGreen else accent.copy(alpha = 0.42f)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                if (!item.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(model = item.thumbnailUrl, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(
                        when (item.mediaType) {
                            MediaType.AUDIO -> Icons.Rounded.AudioFile
                            MediaType.PHOTO -> Icons.Rounded.FolderOpen
                            MediaType.VIDEO -> Icons.Rounded.Videocam
                        },
                        null,
                        tint = accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
                if (multiSelectMode) {
                    Icon(
                        if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        null,
                        tint = if (isSelected) NeonGreen else Color.White,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(20.dp)
                    )
                } else {
                    IconButton(
                        onClick = onDetails,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(28.dp)
                    ) {
                        Icon(Icons.Rounded.Info, "Details", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Surface(
                    color = Color(0xCC050A18),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp)
                ) {
                    Text(item.qualityTag, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                }
            }
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, color = TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${item.platform.displayName} • ${MediaFormatBuilder.formatStorageBytes(item.sizeBytes)}", color = TextSecondary, fontSize = 9.5.sp, maxLines = 1)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LibraryItemCard(
    item: HistoryItem,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDetails: () -> Unit,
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
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        cornerRadius = 18.dp,
        accentBorder = if (isSelected) NeonGreen else accent.copy(alpha = 0.42f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (multiSelectMode) {
                    Icon(
                        if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        null,
                        tint = if (isSelected) NeonGreen else TextSecondary,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(22.dp)
                    )
                }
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
                        AsyncImage(model = item.thumbnailUrl, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(
                            when {
                                isAudio -> Icons.Rounded.AudioFile
                                isPhoto -> Icons.Rounded.FolderOpen
                                else -> Icons.Rounded.Videocam
                            },
                            null,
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
                        Text(item.qualityTag, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                    }
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (item.uploader.isNotBlank()) {
                        Text(item.uploader, color = CyanBright, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(3.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).background(platformColor(item.platform), RoundedCornerShape(999.dp)))
                        Text(
                            text = buildString {
                                append(item.platform.displayName)
                                append(" | ")
                                append(MediaFormatBuilder.formatStorageBytes(item.sizeBytes))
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

            if (!multiSelectMode) {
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
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.GraphicEq, null, tint = AudioGold, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Extract", color = AudioGold, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row {
                        IconButton(onClick = onDetails, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Info, "Details", tint = CyanBright, modifier = Modifier.size(16.dp))
                        }
                        if (isAudio) {
                            IconButton(onClick = onOpenExternal, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Open with", tint = CyanBright, modifier = Modifier.size(16.dp))
                            }
                        }
                        IconButton(onClick = onShare, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Share, "Share", tint = TextPrimary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ErrorRed, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}
