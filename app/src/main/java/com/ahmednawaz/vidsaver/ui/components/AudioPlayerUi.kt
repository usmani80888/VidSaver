package com.ahmednawaz.vidsaver.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.ahmednawaz.vidsaver.domain.AudioPlayerLogic
import com.ahmednawaz.vidsaver.domain.AudioPlayerState
import com.ahmednawaz.vidsaver.domain.MediaFormatBuilder
import com.ahmednawaz.vidsaver.domain.RepeatMode as VidSpotRepeatMode
import com.ahmednawaz.vidsaver.domain.VideoPlayerLogic
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.BorderBright
import com.ahmednawaz.vidsaver.ui.theme.BorderSubtle
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.PurpleBright
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import com.ahmednawaz.vidsaver.ui.theme.WarmOrange

/**
 * Upgraded v1.6.0 Audio Player Pro full dialog:
 * keeps artwork/placeholder, seek bar, -10s/+10s, prev/next, Share/Open with,
 * and adds playback speed (0.5x..2x), Shuffle, Repeat (Off/All/One),
 * Sleep Timer (Off/10/20/30/60m) with live MM:SS countdown, and Set Ringtone shortcut.
 */
@Composable
fun FullAudioPlayerDialog(
    state: AudioPlayerState,
    accentColor: Color,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onReplay10: () -> Unit,
    onForward10: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onSetSpeed: (Float) -> Unit = {},
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetRingtone: ((HistoryItem) -> Unit)? = null,
    onMinimize: () -> Unit,
    onClose: () -> Unit,
    onShare: (HistoryItem) -> Unit,
    onOpenExternal: (HistoryItem) -> Unit
) {
    val item = state.currentItem ?: return
    val context = LocalContext.current
    val reducedMotion = remember(context) { isReducedMotionEnabled(context) }

    var isSeeking by remember { mutableStateOf(false) }
    var sliderDragFraction by remember { mutableFloatStateOf(0f) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showSleepMenu by remember { mutableStateOf(false) }

    val displayFraction = if (isSeeking) sliderDragFraction else state.progressFraction
    val displayPositionMs = if (isSeeking && state.durationMs > 0L) {
        (sliderDragFraction * state.durationMs).toLong()
    } else {
        state.positionMs
    }

    Dialog(
        onDismissRequest = onMinimize,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            color = SurfaceDark,
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(
                1.2.dp,
                Brush.linearGradient(
                    listOf(accentColor.copy(alpha = 0.65f), CyanBright.copy(alpha = 0.45f), PurpleBright.copy(alpha = 0.55f))
                )
            ),
            shadowElevation = 20.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onMinimize, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Minimize player", tint = TextPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Now Playing", color = TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold)
                        Text(
                            text = if (state.queue.size > 1) {
                                "Track ${state.currentIndex + 1} of ${state.queue.size} • ${AudioPlayerLogic.formatBadgeText(item)}"
                            } else {
                                "${item.platform.displayName} • ${AudioPlayerLogic.formatBadgeText(item)}"
                            },
                            color = AudioGold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Close, "Close audio player", tint = TextSecondary)
                    }
                }

                // Artwork or VidSpot placeholder
                Box(
                    modifier = Modifier
                        .size(156.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF0A1432), Color(0xFF14244F), Color(0xFF102A3A)))),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xBB050A18))))
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VidSpotLogoMark(modifier = Modifier.size(54.dp), cornerRadius = 16.dp)
                            Icon(Icons.Rounded.MusicNote, null, tint = AudioGold, modifier = Modifier.size(20.dp))
                        }
                    }

                    AudioVisualizerBars(
                        isActive = state.isPlaying && !reducedMotion,
                        accentColor = accentColor,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    )
                }

                // Title & meta
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = item.title,
                        color = TextPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = buildString {
                            append(AudioPlayerLogic.formatBadgeText(item))
                            append(" • ")
                            append(item.qualityTag)
                            if (item.sizeBytes > 0L) {
                                append(" • ")
                                append(MediaFormatBuilder.formatStorageBytes(item.sizeBytes))
                            }
                        },
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Mode chips row: Speed | Sleep Timer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        Surface(
                            color = SurfaceElevated,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showSpeedMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Speed, null, tint = CyanBright, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(VideoPlayerLogic.formatSpeedLabel(state.playbackSpeed), color = CyanBright, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }, containerColor = SurfaceDark) {
                            AudioPlayerLogic.speedOptions.forEach { spd ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            VideoPlayerLogic.formatSpeedLabel(spd),
                                            color = if (spd == state.playbackSpeed) NeonGreen else TextPrimary,
                                            fontWeight = if (spd == state.playbackSpeed) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        onSetSpeed(spd)
                                        showSpeedMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Box {
                        val timerActive = state.sleepTimerRemainingSec > 0
                        Surface(
                            color = if (timerActive) PurpleBright.copy(alpha = 0.22f) else SurfaceElevated,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, if (timerActive) PurpleBright else BorderSubtle),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showSleepMenu = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Bedtime, null, tint = if (timerActive) PurpleBright else TextSecondary, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (timerActive) AudioPlayerLogic.formatSleepCountdown(state.sleepTimerRemainingSec) else "Sleep Off",
                                    color = if (timerActive) PurpleBright else TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        DropdownMenu(expanded = showSleepMenu, onDismissRequest = { showSleepMenu = false }, containerColor = SurfaceDark) {
                            AudioPlayerLogic.sleepTimerMinutesOptions.forEach { mins ->
                                DropdownMenuItem(
                                    text = {
                                        Text(if (mins == 0) "Off" else "$mins min", color = TextPrimary)
                                    },
                                    onClick = {
                                        onSetSleepTimerMinutes(mins)
                                        showSleepMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Seek bar + timestamps
                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = displayFraction,
                        onValueChange = { fraction ->
                            isSeeking = true
                            sliderDragFraction = fraction
                        },
                        onValueChangeFinished = {
                            if (state.durationMs > 0L) onSeekTo((sliderDragFraction * state.durationMs).toLong())
                            isSeeking = false
                        },
                        enabled = state.durationMs > 0L,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor,
                            inactiveTrackColor = SurfaceElevated
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(AudioPlayerLogic.formatTimestamp(displayPositionMs), color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(AudioPlayerLogic.formatTimestamp(state.durationMs), color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Main transport row: Shuffle | Prev | -10s | Play/Pause | +10s | Next | Repeat
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = if (state.isShuffled) "Shuffle on" else "Shuffle off",
                            tint = if (state.isShuffled) NeonGreen else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onPrevious, enabled = state.hasActiveTrack, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, "Previous track", tint = TextPrimary, modifier = Modifier.size(26.dp))
                    }
                    IconButton(onClick = onReplay10, enabled = state.durationMs > 0L, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Replay10, "Back 10 seconds", tint = CyanBright, modifier = Modifier.size(22.dp))
                    }
                    Surface(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onTogglePlayPause),
                        shape = CircleShape,
                        color = Color.Transparent,
                        shadowElevation = 10.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(CyanBright, accentColor))),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.isBuffering) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.4.dp, color = Color(0xFF031921))
                            } else {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                                    tint = Color(0xFF031921),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    IconButton(onClick = onForward10, enabled = state.durationMs > 0L, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Rounded.Forward10, "Forward 10 seconds", tint = CyanBright, modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = onNext, enabled = state.hasNext, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            "Next track",
                            tint = if (state.hasNext) TextPrimary else TextSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.size(38.dp)) {
                        val (icon, tint, label) = when (state.repeatMode) {
                            VidSpotRepeatMode.OFF -> Triple(Icons.Rounded.Repeat, TextSecondary, "Repeat off")
                            VidSpotRepeatMode.ALL -> Triple(Icons.Rounded.Repeat, NeonGreen, "Repeat all")
                            VidSpotRepeatMode.ONE -> Triple(Icons.Rounded.RepeatOne, NeonGreen, "Repeat one")
                        }
                        Icon(icon, label, tint = tint, modifier = Modifier.size(20.dp))
                    }
                }

                // Secondary actions row: Ringtone | Share | Open with
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onSetRingtone != null) {
                        SecondaryActionChip(Icons.Rounded.NotificationsActive, "Ringtone", AudioGold, Modifier.weight(1f)) {
                            onSetRingtone(item)
                        }
                    }
                    SecondaryActionChip(Icons.Rounded.Share, "Share", TextPrimary, Modifier.weight(1f)) {
                        onShare(item)
                    }
                    SecondaryActionChip(Icons.AutoMirrored.Rounded.OpenInNew, "Open with", CyanBright, Modifier.weight(1f)) {
                        onOpenExternal(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        color = SurfaceElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

/**
 * Compact Mini-Player docked directly above the floating bottom navigation bar.
 * Measured together with the nav bar so screen lists never scroll beneath it.
 */
@Composable
fun AudioMiniPlayerBar(
    state: AudioPlayerState,
    accentColor: Color,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val item = state.currentItem ?: return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onExpand),
        color = SurfaceDark.copy(alpha = 0.98f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(WarmOrange.copy(alpha = 0.55f), BorderBright.copy(alpha = 0.55f), accentColor.copy(alpha = 0.55f))
            )
        ),
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceElevated),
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
                        Icon(Icons.Rounded.MusicNote, null, tint = AudioGold, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(AudioPlayerLogic.formatBadgeText(item))
                            append(" • ")
                            append(AudioPlayerLogic.formatTimestamp(state.positionMs))
                            append(" / ")
                            append(AudioPlayerLogic.formatTimestamp(state.durationMs))
                            if (state.sleepTimerRemainingSec > 0) {
                                append(" • ☾ ")
                                append(AudioPlayerLogic.formatSleepCountdown(state.sleepTimerRemainingSec))
                            }
                        },
                        color = TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1
                    )
                }
                IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(38.dp)) {
                    Icon(
                        if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (state.isPlaying) "Pause audio" else "Play audio",
                        tint = accentColor,
                        modifier = Modifier.size(23.dp)
                    )
                }
                if (state.hasNext) {
                    IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.SkipNext, "Next track", tint = TextPrimary, modifier = Modifier.size(21.dp))
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, "Close mini-player", tint = TextSecondary, modifier = Modifier.size(19.dp))
                }
            }
            LinearProgressIndicator(
                progress = { state.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = accentColor,
                trackColor = SurfaceElevated
            )
        }
    }
}

@Composable
private fun AudioVisualizerBars(
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val heights = if (isActive) {
        val transition = rememberInfiniteTransition(label = "audioBars")
        val b1 by transition.animateFloat(0.35f, 1f, infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b1")
        val b2 by transition.animateFloat(0.9f, 0.3f, infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b2")
        val b3 by transition.animateFloat(0.4f, 0.95f, infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b3")
        val b4 by transition.animateFloat(0.75f, 0.25f, infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b4")
        listOf(b1, b2, b3, b4)
    } else {
        listOf(0.32f, 0.56f, 0.44f, 0.28f)
    }

    Row(
        modifier = modifier.height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEachIndexed { idx, frac ->
            val barColor = when (idx) {
                0 -> CyanBright
                1 -> accentColor
                2 -> AudioGold
                else -> PurpleBright
            }
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height((20f * frac).dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(barColor.copy(alpha = 0.92f))
            )
        }
    }
}
