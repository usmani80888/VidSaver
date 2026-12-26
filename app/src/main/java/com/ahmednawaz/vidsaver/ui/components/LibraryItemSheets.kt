package com.ahmednawaz.vidsaver.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ahmednawaz.vidsaver.data.SystemMediaActions
import com.ahmednawaz.vidsaver.data.WallpaperTarget
import com.ahmednawaz.vidsaver.domain.LinkDetector
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.model.MediaType
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.ErrorRed
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.PurpleBright
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary

/**
 * Item Details dialog showing complete real metadata, file path, Copy Link, Copy Description,
 * and context-aware actions (Set Ringtone, Set Wallpaper, Extract Audio).
 */
@Composable
fun LibraryItemDetailsDialog(
    item: HistoryItem,
    onCopyText: (label: String, value: String) -> Unit,
    onSetRingtone: (HistoryItem) -> Unit,
    onSetWallpaper: (HistoryItem) -> Unit,
    onExtractAudio: (HistoryItem) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            color = SurfaceDark,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Item Details", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, "Close", tint = TextSecondary)
                    }
                }

                Text(item.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)

                Surface(
                    color = SurfaceElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DetailRow("Platform", item.platform.displayName)
                        DetailRow("Type / Quality", "${item.mediaType.name} • ${item.qualityTag} (${item.extension.uppercase()})")
                        DetailRow("File Size", MediaFormatBuilder.formatStorageBytes(item.sizeBytes))
                        if (item.durationSeconds > 0L) {
                            DetailRow("Duration", LinkDetector.formatDuration(item.durationSeconds))
                        }
                        DetailRow("Saved Date", LinkDetector.formatDate(item.timestampMillis))
                        DetailRow("Location", item.localPath.ifBlank { "Device MediaStore" })
                        if (item.uploader.isNotBlank()) {
                            DetailRow("Creator", item.uploader)
                        }
                    }
                }

                if (item.sourceUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onCopyText("Source Link", item.sourceUrl) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanBright)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Source Link", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (item.description.isNotBlank()) {
                    Surface(
                        color = Color(0xFF070E21),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.description,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = { onCopyText("Description", item.description) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, PurpleBright.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PurpleBright)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Description", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                when (item.mediaType) {
                    MediaType.AUDIO -> {
                        GradientActionButton(
                            text = "Set as Ringtone",
                            icon = Icons.Rounded.NotificationsActive,
                            colors = listOf(AudioGold, Color(0xFFFB923C)),
                            contentColor = Color(0xFF281600),
                            modifier = Modifier.fillMaxWidth(),
                            height = 44.dp,
                            onClick = {
                                onDismiss()
                                onSetRingtone(item)
                            }
                        )
                    }
                    MediaType.PHOTO -> {
                        GradientActionButton(
                            text = "Set as Wallpaper",
                            icon = Icons.Rounded.Wallpaper,
                            colors = listOf(CyanBright, NeonGreen),
                            modifier = Modifier.fillMaxWidth(),
                            height = 44.dp,
                            onClick = {
                                onDismiss()
                                onSetWallpaper(item)
                            }
                        )
                    }
                    MediaType.VIDEO -> {
                        GradientActionButton(
                            text = "Extract Audio (MP3 320k)",
                            icon = Icons.Rounded.GraphicEq,
                            colors = listOf(AudioGold, Color(0xFFFB923C)),
                            contentColor = Color(0xFF281600),
                            modifier = Modifier.fillMaxWidth(),
                            height = 44.dp,
                            onClick = {
                                onDismiss()
                                onExtractAudio(item)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(label, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.padding(end = 10.dp))
        Text(
            value,
            color = TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RingtoneConfirmDialog(
    item: HistoryItem,
    needsSystemPermission: Boolean,
    onRequestPermission: () -> Unit,
    onConfirmSet: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text(
                if (needsSystemPermission) "Allow Modify System Settings" else "Set as Ringtone?",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (needsSystemPermission) {
                    "Android requires the \"Modify system settings\" permission to set \"${item.title}\" as your ringtone. VidSpot only uses this when you confirm. You can continue using the app normally if you deny."
                } else {
                    "Set \"${item.title}\" (${item.qualityTag}) as your phone's default ringtone?"
                },
                color = TextSecondary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
        },
        confirmButton = {
            TextButton(onClick = if (needsSystemPermission) onRequestPermission else onConfirmSet) {
                Text(
                    if (needsSystemPermission) "Open Settings" else "Set Ringtone",
                    color = NeonGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun WallpaperPreviewDialog(
    item: HistoryItem,
    onApplyWallpaper: (WallpaperTarget) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val previewBitmap = remember(item.mediaUriString) {
        SystemMediaActions.decodePreviewBitmap(context, item.mediaUriString, maxEdgePx = 1024)
    }
    var selectedTarget by remember { mutableStateOf(WallpaperTarget.HOME) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.90f),
            color = SurfaceDark,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Set Wallpaper Preview", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text("Could not preview image", color = ErrorRed, fontSize = 11.sp)
                    }
                    Surface(
                        color = Color(0xAA050A18),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = selectedTarget.label,
                            color = NeonGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WallpaperTarget.entries.forEach { target ->
                        val active = target == selectedTarget
                        Surface(
                            color = if (active) NeonGreen.copy(alpha = 0.2f) else SurfaceElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) NeonGreen else BorderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedTarget = target }
                        ) {
                            Text(
                                text = target.label,
                                color = if (active) NeonGreen else TextSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text("Cancel", color = TextSecondary)
                    }
                    GradientActionButton(
                        text = "Apply",
                        colors = listOf(CyanBright, NeonGreen),
                        modifier = Modifier.weight(1f),
                        height = 42.dp,
                        onClick = { onApplyWallpaper(selectedTarget) }
                    )
                }
            }
        }
    }
}

@Composable
fun MultiDeleteConfirmDialog(
    count: Int,
    totalBytes: Long,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = {
            Text("Delete $count ${if (count == 1) "item" else "items"}?", color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Text(
                text = "This will remove $count selected file${if (count == 1) "" else "s"} (${MediaFormatBuilder.formatStorageBytes(totalBytes)}) from your phone and Library.",
                color = TextSecondary
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Delete", color = ErrorRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
