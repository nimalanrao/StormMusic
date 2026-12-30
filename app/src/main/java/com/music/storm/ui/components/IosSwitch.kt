package com.music.storm.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import kotlin.math.abs

/**
 * Ultra-fast, zero-shader iOS capsule switch combining Storm's classic green styling
 * with Auren's directional fade wash on turn-on and turn-off:
 * - 63 x 28 dp capsule track, 37 x 24 dp white pill thumb (2 dp inset)
 * - Classic iOS green active track (#30D158 dark / #34C759 light)
 * - Smooth directional fade wash (critically damped, no AGSL shader overhead)
 * - Interactive tap + horizontal drag with gentle press lift, 120fps with zero lag
 */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") colors: SwitchColors? = null,
    onColorOverride: Color = Color.Unspecified,
    offTrack: Color? = null,
    dimWhenDisabled: Boolean = true,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
    // Classic green like Storm's previous switches unless explicitly overridden.
    val onGreen = if (onColorOverride != Color.Unspecified) {
        onColorOverride
    } else if (dark) {
        Color(0xFF30D158)
    } else {
        Color(0xFF34C759)
    }
    val offColor = offTrack ?: if (dark) Color(0x5C787880) else Color(0x33787878)

    var pressed by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(if (checked) 1f else 0f) }

    // Smooth directional fade wash on turn-on / turn-off.
    val wash by animateFloatAsState(
        targetValue = if (dragging) dragFraction else if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 1f, stiffness = if (checked) 110f else 240f),
        label = "switchWash",
    )
    val thumbProgress by animateFloatAsState(
        targetValue = if (dragging) dragFraction else if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
        label = "switchThumb",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 1.07f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 500f),
        label = "switchPressScale",
    )

    val haptics = rememberHaptics()
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(checked) {
        if (settled) {
            haptics.play(if (checked) Haptic.ToggleOn else Haptic.ToggleOff)
        }
        settled = true
    }

    val now by rememberUpdatedState(checked)
    val change by rememberUpdatedState(onCheckedChange)

    Box(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled || !dimWhenDisabled) 1f else 0.5f }
            .then(
                if (onCheckedChange != null) {
                    Modifier
                        .minimumInteractiveComponentSize()
                        .pointerInput(enabled, ltr) {
                            if (!enabled) return@pointerInput
                            val travelPx = (TRACK_WIDTH_DP - THUMB_WIDTH_DP - 4f) * density
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                pressed = true
                                val startVal = if (now) 1f else 0f
                                var isDrag = false
                                var currentVal = startVal
                                try {
                                    while (true) {
                                        val finger = awaitPointerEvent(PointerEventPass.Initial).changes
                                            .firstOrNull { it.id == down.id } ?: break
                                        if (!finger.pressed) {
                                            if (isDrag) {
                                                finger.consume()
                                                val next = currentVal >= 0.5f
                                                if (next != now) change?.invoke(next)
                                            }
                                            break
                                        }
                                        val along = finger.position - down.position
                                        if (!isDrag) {
                                            if (abs(along.x) > viewConfiguration.touchSlop && abs(along.x) > abs(along.y)) {
                                                isDrag = true
                                                dragging = true
                                            } else if (abs(along.y) > viewConfiguration.touchSlop) {
                                                break
                                            }
                                        }
                                        if (!isDrag) continue
                                        finger.consume()
                                        val dir = if (ltr) 1f else -1f
                                        currentVal = (startVal + dir * along.x / travelPx).coerceIn(0f, 1f)
                                        dragFraction = currentVal
                                    }
                                } finally {
                                    pressed = false
                                    dragging = false
                                }
                            }
                        }
                        .toggleable(
                            value = checked,
                            enabled = enabled,
                            interactionSource = null,
                            indication = null,
                            role = Role.Switch,
                            onValueChange = onCheckedChange,
                        )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(TrackWidth, TrackHeight)) {
            val radius = CornerRadius(size.height / 2f)
            // Base off track
            if (wash < 0.999f) {
                drawRoundRect(offColor, cornerRadius = radius)
            }
            // Directional fade wash turning on & off
            if (wash > 0.001f) {
                if (wash >= 0.999f) {
                    drawRoundRect(onGreen, cornerRadius = radius)
                } else {
                    val soft = size.width * 0.65f
                    val front = wash * (size.width + soft)
                    val stops = arrayOf(
                        0f to onGreen.copy(alpha = (0.35f + 0.65f * wash).coerceIn(0f, 1f)),
                        1f to onGreen.copy(alpha = 0f),
                    )
                    val brush = if (ltr) {
                        Brush.horizontalGradient(*stops, startX = front - soft, endX = front)
                    } else {
                        Brush.horizontalGradient(*stops, startX = size.width - front + soft, endX = size.width - front)
                    }
                    drawRoundRect(brush = brush, topLeft = Offset.Zero, size = size, cornerRadius = radius)
                }
            }

            // Crisp pill thumb (37 x 24 dp) with subtle press expansion & soft shadow
            val inset = 2.dp.toPx()
            val baseThumbW = THUMB_WIDTH_DP.dp.toPx()
            val baseThumbH = THUMB_HEIGHT_DP.dp.toPx()
            val thumbW = baseThumbW * (1f + (pressScale - 1f) * 1.15f)
            val thumbH = baseThumbH * pressScale
            val travel = (size.width - baseThumbW - inset * 2f).coerceAtLeast(0f)
            val progressLtr = if (ltr) thumbProgress else 1f - thumbProgress
            val centerX = inset + baseThumbW / 2f + travel * progressLtr
            val left = (centerX - thumbW / 2f).coerceIn(inset * 0.5f, size.width - thumbW - inset * 0.5f)
            val top = (size.height - thumbH) / 2f
            val thumbCorner = CornerRadius(thumbH / 2f)

            // Soft subtle shadow under thumb
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.14f),
                topLeft = Offset(left, top + 1.2.dp.toPx()),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(left, top),
                size = Size(thumbW, thumbH),
                cornerRadius = thumbCorner,
            )
        }
    }
}

private const val TRACK_WIDTH_DP = 63f
private const val TRACK_HEIGHT_DP = 28f
private const val THUMB_WIDTH_DP = 37f
private const val THUMB_HEIGHT_DP = 24f
private val TrackWidth = TRACK_WIDTH_DP.dp
private val TrackHeight = TRACK_HEIGHT_DP.dp
