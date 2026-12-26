package com.ahmednawaz.vidsaver.ui.components

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.ahmednawaz.vidsaver.domain.AudioPlayerLogic
import com.ahmednawaz.vidsaver.domain.VideoPlayerLogic
import com.ahmednawaz.vidsaver.model.HistoryItem
import com.ahmednawaz.vidsaver.ui.theme.AudioGold
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import com.ahmednawaz.vidsaver.ui.theme.ErrorRed
import com.ahmednawaz.vidsaver.ui.theme.NeonGreen
import com.ahmednawaz.vidsaver.ui.theme.SurfaceDark
import com.ahmednawaz.vidsaver.ui.theme.SurfaceElevated
import com.ahmednawaz.vidsaver.ui.theme.TextPrimary
import com.ahmednawaz.vidsaver.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * Full Video Player Pro (v1.6.0) built on existing Media3 ExoPlayer:
 * - Seek bar with buffered position track, -10s / +10s, play/pause
 * - Playback speed (0.5x..2x)
 * - Fullscreen + rotate with immersive system bars (restored cleanly on dismiss)
 * - Screen lock with floating unlock pill
 * - Share, Delete (with confirmation), Extract Audio actions (when backed by a Library item)
 * - Per-video resume position save/restore without stretching 9:16 or 16:9 videos
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun VideoPreviewDialog(
    title: String,
    mediaUri: String,
    historyItem: HistoryItem? = null,
    initialResumeMs: Long = 0L,
    onSaveResumePosition: (uri: String, positionMs: Long, durationMs: Long) -> Unit = { _, _, _ -> },
    onShare: ((HistoryItem) -> Unit)? = null,
    onDelete: ((HistoryItem) -> Unit)? = null,
    onExtractAudio: ((HistoryItem) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var isPlaying by remember { mutableStateOf(true) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var isLocked by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }

    var positionMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var resumedOnce by remember(mediaUri) { mutableStateOf(false) }

    val exoPlayer = remember(mediaUri) {
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(attrs, true)
            setHandleAudioBecomingNoisy(true)
            setMediaItem(MediaItem.fromUri(mediaUri))
            prepare()
            playWhenReady = true
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) {
                    val dur = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
                    durationMs = dur
                    if (!resumedOnce && initialResumeMs > 0L) {
                        val safe = VideoPlayerLogic.resolveResumePosition(initialResumeMs, dur)
                        if (safe > 0L) exoPlayer.seekTo(safe)
                        resumedOnce = true
                    }
                } else if (state == Player.STATE_ENDED) {
                    onSaveResumePosition(mediaUri, durationMs, durationMs)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: durationMs
            onSaveResumePosition(mediaUri, pos, dur)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.let { act ->
                act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(isFullscreen, isLandscape) {
        activity?.let { act ->
            val controller = WindowCompat.getInsetsController(act.window, act.window.decorView)
            if (isFullscreen) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
            act.requestedOrientation = if (isLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            val dur = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET }
            if (dur != null) durationMs = dur
            if (isPlaying && durationMs > 0L && positionMs >= VideoPlayerLogic.MIN_RESUME_POSITION_MS) {
                onSaveResumePosition(mediaUri, positionMs, durationMs)
            }
            delay(400L)
        }
    }

    val displayFraction = if (isSeeking) dragFraction else VideoPlayerLogic.progressFraction(positionMs, durationMs)
    val bufferedFraction = VideoPlayerLogic.bufferedFraction(bufferedMs, durationMs)
    val displayPosMs = if (isSeeking && durationMs > 0L) (dragFraction * durationMs).toLong() else positionMs

    Dialog(
        onDismissRequest = { if (!isLocked) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = !isFullscreen)
    ) {
        val containerMod = if (isFullscreen) {
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        } else {
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        }

        Surface(
            modifier = containerMod,
            shape = RoundedCornerShape(if (isFullscreen) 0.dp else 22.dp),
            color = if (isFullscreen) Color.Black else SurfaceDark,
            border = if (isFullscreen) null else BorderStroke(1.dp, CyanBright.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Video viewport with custom overlay
                Box(
                    modifier = if (isFullscreen) {
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    } else {
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color.Black)
                    }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            showControls = !showControls
                        }
                ) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (isLocked) {
                        // Only the floating Unlock button is active while locked
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(14.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { isLocked = false },
                            color = Color(0xCC091026),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, NeonGreen.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.LockOpen, "Unlock screen", tint = NeonGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Unlock", color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else if (showControls) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xAA050A18), Color.Transparent, Color(0xCC050A18))
                                    )
                                )
                        )

                        // Top overlay bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                color = TextPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { isLocked = true }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Lock, "Lock controls", tint = TextPrimary, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { isLandscape = !isLandscape }, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.ScreenRotation, "Rotate", tint = CyanBright, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { isFullscreen = !isFullscreen }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                    if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                                    tint = CyanBright,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.Rounded.Close, "Close", tint = TextPrimary, modifier = Modifier.size(20.dp))
                            }
                        }

                        // Center transport row: -10s | Play/Pause | +10s
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    val t = VideoPlayerLogic.clampSeek(exoPlayer.currentPosition - VideoPlayerLogic.SKIP_INTERVAL_MS, durationMs)
                                    exoPlayer.seekTo(t)
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x99050A18))
                            ) {
                                Icon(Icons.Rounded.Replay10, "Back 10 seconds", tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (exoPlayer.isPlaying) exoPlayer.pause() else {
                                        if (exoPlayer.playbackState == Player.STATE_ENDED) exoPlayer.seekTo(0L)
                                        exoPlayer.play()
                                    }
                                },
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(NeonGreen.copy(alpha = 0.9f))
                            ) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    if (isPlaying) "Pause" else "Play",
                                    tint = Color(0xFF031921),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val t = VideoPlayerLogic.clampSeek(exoPlayer.currentPosition + VideoPlayerLogic.SKIP_INTERVAL_MS, durationMs)
                                    exoPlayer.seekTo(t)
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0x99050A18))
                            ) {
                                Icon(Icons.Rounded.Forward10, "Forward 10 seconds", tint = Color.White, modifier = Modifier.size(24.dp))
                            }
                        }

                        // Bottom seek bar with buffered track + speed control
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                                // Buffered track behind slider
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.18f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(bufferedFraction)
                                            .height(4.dp)
                                            .background(CyanBright.copy(alpha = 0.45f))
                                    )
                                }
                                Slider(
                                    value = displayFraction,
                                    onValueChange = { f ->
                                        isSeeking = true
                                        dragFraction = f
                                    },
                                    onValueChangeFinished = {
                                        if (durationMs > 0L) {
                                            exoPlayer.seekTo((dragFraction * durationMs).toLong())
                                        }
                                        isSeeking = false
                                    },
                                    enabled = durationMs > 0L,
                                    colors = SliderDefaults.colors(
                                        thumbColor = NeonGreen,
                                        activeTrackColor = NeonGreen,
                                        inactiveTrackColor = Color.Transparent
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${AudioPlayerLogic.formatTimestamp(displayPosMs)} / ${AudioPlayerLogic.formatTimestamp(durationMs)}",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Box {
                                    Surface(
                                        color = SurfaceElevated.copy(alpha = 0.85f),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, CyanBright.copy(alpha = 0.55f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { showSpeedMenu = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Speed, null, tint = CyanBright, modifier = Modifier.size(13.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = VideoPlayerLogic.formatSpeedLabel(playbackSpeed),
                                                color = CyanBright,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = showSpeedMenu,
                                        onDismissRequest = { showSpeedMenu = false },
                                        containerColor = SurfaceDark
                                    ) {
                                        VideoPlayerLogic.speedOptions.forEach { spd ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = VideoPlayerLogic.formatSpeedLabel(spd),
                                                        color = if (spd == playbackSpeed) NeonGreen else TextPrimary,
                                                        fontWeight = if (spd == playbackSpeed) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    playbackSpeed = spd
                                                    exoPlayer.playbackParameters = PlaybackParameters(spd)
                                                    showSpeedMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Action bar below video (non-fullscreen Library items)
                if (!isFullscreen && historyItem != null && !isLocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceDark)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onExtractAudio != null) {
                            PlayerFooterAction(Icons.Rounded.GraphicEq, "Extract Audio", AudioGold) {
                                onDismiss()
                                onExtractAudio(historyItem)
                            }
                        }
                        if (onShare != null) {
                            PlayerFooterAction(Icons.Rounded.Share, "Share", TextPrimary) {
                                onShare(historyItem)
                            }
                        }
                        if (onDelete != null) {
                            PlayerFooterAction(Icons.Rounded.DeleteOutline, "Delete", ErrorRed) {
                                showDeleteConfirm = true
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && historyItem != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfaceDark,
            title = { Text("Delete Video?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${historyItem.title}\" from your phone and Library?", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDismiss()
                    onDelete(historyItem)
                }) {
                    Text("Delete", color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PlayerFooterAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = tint, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
    }
}
