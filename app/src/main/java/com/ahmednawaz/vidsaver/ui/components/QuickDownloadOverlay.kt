package com.ahmednawaz.vidsaver.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ahmednawaz.vidsaver.ui.theme.CyanBright
import kotlin.math.roundToInt

/**
 * Feedback-only event emitted after AppDownloadManager.enqueue(...) has already started.
 * The download never depends on animation completion.
 */
data class FlyToLibraryEvent(
    val id: Long,
    val startOffset: Offset?,
    val endOffset: Offset?
)

/**
 * Returns true when the user has enabled reduced-motion / disabled system animator scale.
 */
fun isReducedMotionEnabled(context: Context): Boolean {
    return runCatching {
        val scale = Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
        scale == 0f
    }.getOrDefault(false)
}

/**
 * Overlay rendering a single curved quadratic Bezier flight from the video preview
 * quick-download button down to the bottom-nav Library icon.
 * Skips the path cleanly when coordinates are unavailable or reduced motion is enabled.
 */
@Composable
fun QuickDownloadFlightOverlay(
    event: FlyToLibraryEvent?,
    accentColor: Color,
    reducedMotion: Boolean,
    onFlightComplete: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (event == null) return

    val progress = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        val canFly = !reducedMotion && event.startOffset != null && event.endOffset != null
        if (!canFly) {
            // Simple reduced-motion / fallback pulse signal with zero blocking.
            onFlightComplete(event.id)
            return@LaunchedEffect
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
        )
        onFlightComplete(event.id)
    }

    val start = event.startOffset ?: return
    val end = event.endOffset ?: return
    if (reducedMotion) return

    val t = progress.value
    val inv = 1f - t
    // Gentle outward arc upward/sideways before dropping into the Library tab
    val control = Offset(
        x = (start.x + end.x) * 0.5f + if (start.x >= end.x) 60f else -60f,
        y = minOf(start.y, end.y) - 140f
    )
    val currentX = inv * inv * start.x + 2f * inv * t * control.x + t * t * end.x
    val currentY = inv * inv * start.y + 2f * inv * t * control.y + t * t * end.y
    val scale = 1f - (0.62f * t)
    val alpha = if (t < 0.72f) 1f else ((1f - t) / 0.28f).coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .offset { IntOffset((currentX - 24f).roundToInt(), (currentY - 24f).roundToInt()) }
                .size(40.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                },
            shape = CircleShape,
            color = Color(0xEE081229),
            border = BorderStroke(1.5.dp, accentColor),
            shadowElevation = 10.dp
        ) {
            Box(
                modifier = Modifier.background(
                    Brush.linearGradient(listOf(CyanBright.copy(alpha = 0.35f), accentColor.copy(alpha = 0.45f)))
                ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
