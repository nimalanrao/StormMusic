package com.music.storm.ui.components

import android.view.Choreographer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.roundToInt

/**
 * Minimalist touch-passthrough FPS counter: plain numbers only at top-left,
 * rendered in a non-focusable overlay popup on top of everything with no background.
 */
@Composable
fun FpsCounterOverlay(modifier: Modifier = Modifier) {
    val view = LocalView.current
    val displayRefreshHz = remember(view) {
        runCatching { view.display?.refreshRate }.getOrNull()?.takeIf { it >= 30f } ?: 60f
    }

    var fps by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(isResumed) {
        if (!isResumed) return@DisposableEffect onDispose {}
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

    Popup(
        alignment = Alignment.TopStart,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            clippingEnabled = false,
        ),
    ) {
        Text(
            text = "$fps",
            color = statusColor,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.78f),
                    offset = Offset(0f, 1f),
                    blurRadius = 3f,
                ),
            ),
            modifier = modifier
                .zIndex(Float.MAX_VALUE)
                .statusBarsPadding()
                .padding(top = 2.dp, start = 10.dp),
        )
    }
}
