package com.ahmednawaz.vidsaver.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.ahmednawaz.vidsaver.domain.BatchDownloadPlanner
import com.ahmednawaz.vidsaver.model.BatchEntry
import com.ahmednawaz.vidsaver.model.BatchItemStatus
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.ErrorRed
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextMuted
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange

/**
 * Batch Download Queue sheet allowing users to paste multiple public links at once.
 * Each link is fetched/checked individually so bad or duplicate links never block the batch.
 */
@Composable
fun BatchDownloadDialog(
    rawInput: String,
    entries: List<BatchEntry>,
    isRunning: Boolean,
    accentColor: Color,
    onInputChange: (String) -> Unit,
    onStartBatch: () -> Unit,
    onDismiss: () -> Unit
) {
    val summary = BatchDownloadPlanner.summarize(entries, isRunning)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 620.dp),
            color = SurfaceDark,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, null, tint = accentColor, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Batch Download Queue", color = TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.ExtraBold)
                            Text("Paste multiple links — bad ones fail alone", color = TextSecondary, fontSize = 10.5.sp)
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, "Close", tint = TextSecondary)
                    }
                }

                OutlinedTextField(
                    value = rawInput,
                    onValueChange = onInputChange,
                    enabled = !isRunning,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    placeholder = {
                        Text("Paste 2 or more public video links (one per line or with captions)...", fontSize = 12.sp, color = TextMuted)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanBright,
                        unfocusedBorderColor = BorderSubtle,
                        focusedContainerColor = Color(0xFF070E21),
                        unfocusedContainerColor = Color(0xFF070E21),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )

                // Summary bar
                if (entries.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BatchCountPill("Queued", summary.queuedCount, NeonGreen, Modifier.weight(1f))
                        BatchCountPill("Skipped", summary.duplicateCount, WarmOrange, Modifier.weight(1f))
                        BatchCountPill("Failed", summary.failedCount, ErrorRed, Modifier.weight(1f))
                    }
                }

                // Per-link status list
                if (entries.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        entries.forEach { entry ->
                            val (statusColor, label) = when (entry.status) {
                                BatchItemStatus.PENDING -> CyanBright to "Ready"
                                BatchItemStatus.FETCHING -> CyanBright to "Checking..."
                                BatchItemStatus.QUEUED -> NeonGreen to "Queued"
                                BatchItemStatus.DUPLICATE_SKIPPED -> WarmOrange to "Duplicate"
                                BatchItemStatus.FAILED -> ErrorRed to "Failed"
                            }
                            Surface(
                                color = SurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    when (entry.status) {
                                        BatchItemStatus.FETCHING -> CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = CyanBright
                                        )
                                        BatchItemStatus.QUEUED -> Icon(Icons.Rounded.CheckCircle, null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                                        BatchItemStatus.FAILED -> Icon(Icons.Rounded.ErrorOutline, null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                                        else -> Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .background(statusColor, RoundedCornerShape(999.dp))
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.url,
                                            color = TextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (entry.detail.isNotBlank()) {
                                            Text(
                                                text = entry.detail,
                                                color = statusColor,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(label, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                GradientActionButton(
                    text = if (isRunning) "Processing batch..." else "Queue All Valid Links (${entries.count { it.status == BatchItemStatus.PENDING }})",
                    icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                    enabled = rawInput.isNotBlank() && !isRunning,
                    isLoading = isRunning,
                    colors = listOf(Color(0xFF2563EB), CyanBright, accentColor),
                    modifier = Modifier.fillMaxWidth(),
                    height = 46.dp,
                    onClick = onStartBatch
                )
            }
        }
    }
}

@Composable
private fun BatchCountPill(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(count.toString(), color = color, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, color = TextSecondary, fontSize = 9.5.sp)
        }
    }
}
