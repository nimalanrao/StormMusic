package com.music.storm.ui.components

import android.view.Choreographer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Lightweight, touch-passthrough live FPS & frame-time HUD driven directly by
 * [Choreographer.FrameCallback] with a fixed ring buffer (zero per-frame heap
 * allocations) and 4 Hz UI refresh so measuring never perturbs frame pacing.
 */
@Composable
fun FpsCounterOverlay(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val displayRefreshHz = remember(view) {
        runCatching { view.display?.refreshRate }.getOrNull()?.takeIf { it >= 30f } ?: 60f
    }

    var fps by remember { mutableIntStateOf(0) }
    var avgMs by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        val choreographer = Choreographer.getInstance()
        val deltasNs = LongArray(120)
        var ringPos = 0
        var ringCount = 0
        var lastFrameNs = 0L
        var lastPublishNs = 0L

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (lastFrameNs != 0L) {
                    val delta = frameTimeNanos - lastFrameNs
                    if (delta in 1_000_000L..500_000_000L) {
                        deltasNs[ringPos] = delta
                        ringPos = (ringPos + 1) % deltasNs.size
                        if (ringCount < deltasNs.size) ringCount++
                    }
                }
                lastFrameNs = frameTimeNanos

                if (lastPublishNs == 0L) {
                    lastPublishNs = frameTimeNanos
                } else if (frameTimeNanos - lastPublishNs >= 250_000_000L && ringCount > 0) {
                    var sumNs = 0L
                    for (i in 0 until ringCount) sumNs += deltasNs[i]
                    val meanNs = sumNs.toDouble() / ringCount
                    avgMs = (meanNs / 1_000_000.0).toFloat()
                    fps = if (meanNs > 0.0) (1_000_000_000.0 / meanNs).roundToInt() else 0
                    lastPublishNs = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose { choreographer.removeFrameCallback(callback) }
    }

    val ratio = if (displayRefreshHz > 0f) fps / displayRefreshHz else 1f
    val statusColor = when {
        fps == 0 -> Color(0xFFE5E5EA)
        ratio >= 0.90f -> Color(0xFF34C759)
        ratio >= 0.65f -> Color(0xFFFF9F0A)
        else -> Color(0xFFFF453A)
    }

    val pillShape = RoundedCornerShape(999.dp)
    Row(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 6.dp, end = 12.dp)
            .background(Color(0xB8111114), pillShape)
            .border(0.75.dp, Color(0x33FFFFFF), pillShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "$fps FPS",
            color = statusColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
        )
        Text(
            text = "%.1fms".format(avgMs),
            color = Color(0xCCFFFFFF),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
        )
    }
}
