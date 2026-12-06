package com.music.storm.ui.player.classicpod

import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.music.storm.R
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

internal enum class PodHapticKind {
    /** Rotary wheel detent tick or LCD tap. */
    TICK,
    /** Button press (Center Select, Menu, Next, Prev, Play/Pause). */
    CLICK,
    /** Long-press MENU. */
    HEAVY,
}

/**
 * Fires pure Android View Haptics (no Vibrator/VIBRATE API) at the chosen [level].
 */
fun performPodHaptic(view: View, level: ClassicPodHaptics, isPrimaryClick: Boolean = false) {
    if (level == ClassicPodHaptics.OFF) return
    val constant = when (level) {
        ClassicPodHaptics.OFF -> return
        ClassicPodHaptics.LIGHT -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                if (isPrimaryClick) HapticFeedbackConstants.SEGMENT_TICK
                else HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
        }
        ClassicPodHaptics.MEDIUM -> {
            if (isPrimaryClick) HapticFeedbackConstants.KEYBOARD_TAP
            else HapticFeedbackConstants.CLOCK_TICK
        }
        ClassicPodHaptics.STRONG -> {
            if (isPrimaryClick) HapticFeedbackConstants.CONTEXT_CLICK
            else HapticFeedbackConstants.VIRTUAL_KEY
        }
    }
    view.performHapticFeedback(constant)
}

/**
 * Plays the authentic iPod Classic click sound + pure Android View Haptics.
 */
@Composable
internal fun rememberClickFeedback(
    soundEnabled: Boolean,
    haptics: ClassicPodHaptics,
): (PodHapticKind) -> Unit {
    val context = LocalContext.current
    val view = LocalView.current
    val enabledState by rememberUpdatedState(soundEnabled)
    val hapticsState by rememberUpdatedState(haptics)

    val soundHolder = remember {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attrs).build()
        val id = pool.load(context, R.raw.ipod_click, 1)
        pool to id
    }

    DisposableEffect(soundHolder) {
        onDispose { soundHolder.first.release() }
    }

    return remember(view, soundHolder) {
        { kind ->
            when (kind) {
                PodHapticKind.TICK -> performPodHaptic(view, hapticsState, isPrimaryClick = false)
                PodHapticKind.CLICK -> performPodHaptic(view, hapticsState, isPrimaryClick = true)
                PodHapticKind.HEAVY -> {
                    if (hapticsState != ClassicPodHaptics.OFF) {
                        val c = if (hapticsState == ClassicPodHaptics.LIGHT) {
                            HapticFeedbackConstants.KEYBOARD_TAP
                        } else {
                            HapticFeedbackConstants.LONG_PRESS
                        }
                        view.performHapticFeedback(c)
                    }
                }
            }

            if (enabledState && soundHolder.second != 0) {
                val vol = if (kind == PodHapticKind.TICK) 0.50f else 0.65f
                soundHolder.first.play(soundHolder.second, vol, vol, 1, 0, 1f)
            }
        }
    }
}

/**
 * Authentic iPod Classic rotary Click Wheel with:
 * - Continuous circular touch tracking (clockwise / counter-clockwise detents)
 * - Cardinal buttons: MENU (top), Previous (left), Next (right), Play/Pause (bottom)
 * - Recessed metallic Center Select button with crisp press scale & pure View Haptics
 */
@Composable
internal fun ClassicPodClickWheel(
    style: ClassicPodShellStyle,
    isPlaying: Boolean,
    wheelSize: Dp,
    onRotate: (delta: Int) -> Unit,
    onSelect: () -> Unit,
    onMenu: () -> Unit,
    onMenuLongPress: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onFeedback: (PodHapticKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestRotate by rememberUpdatedState(onRotate)
    val latestSelect by rememberUpdatedState(onSelect)
    val latestMenu by rememberUpdatedState(onMenu)
    val latestMenuLong by rememberUpdatedState(onMenuLongPress)
    val latestNext by rememberUpdatedState(onNext)
    val latestPrev by rememberUpdatedState(onPrevious)
    val latestPlayPause by rememberUpdatedState(onPlayPause)
    val latestFeedback by rememberUpdatedState(onFeedback)

    var centerPressed by remember { mutableStateOf(false) }
    var wheelPressed by remember { mutableStateOf(false) }

    val centerScale by animateFloatAsState(
        targetValue = if (centerPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
        label = "centerButtonScale",
    )
    val wheelScale by animateFloatAsState(
        targetValue = if (wheelPressed) 0.985f else 1f,
        animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
        label = "wheelScale",
    )

    val centerFraction = 0.36f
    val detentRadians = (22.0 * PI / 180.0).toFloat()

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(wheelSize)
            .graphicsLayer {
                scaleX = wheelScale
                scaleY = wheelScale
            }
            .clip(CircleShape)
            .background(style.wheelBackground)
            .border(1.5.dp, style.wheelBorder, CircleShape)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val outerRadius = size.width / 2f
                    val innerRadius = outerRadius * centerFraction

                    val dx0 = down.position.x - cx
                    val dy0 = down.position.y - cy
                    val dist0 = hypot(dx0, dy0)
                    val startedInCenter = dist0 <= innerRadius

                    if (startedInCenter) {
                        centerPressed = true
                    } else {
                        wheelPressed = true
                    }

                    var lastAngle = atan2(dy0, dx0)
                    var accumAngle = 0f
                    var didRotate = false
                    val downTime = down.uptimeMillis
                    var upPos = down.position

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            upPos = change.position
                            break
                        }
                        if (!startedInCenter) {
                            val dx = change.position.x - cx
                            val dy = change.position.y - cy
                            val dist = hypot(dx, dy)
                            if (dist > innerRadius * 0.85f) {
                                val angle = atan2(dy, dx)
                                var diff = angle - lastAngle
                                if (diff > PI) diff -= (2.0 * PI).toFloat()
                                if (diff < -PI) diff += (2.0 * PI).toFloat()
                                lastAngle = angle
                                accumAngle += diff

                                while (accumAngle >= detentRadians) {
                                    accumAngle -= detentRadians
                                    didRotate = true
                                    latestFeedback(PodHapticKind.TICK)
                                    latestRotate(1)
                                }
                                while (accumAngle <= -detentRadians) {
                                    accumAngle += detentRadians
                                    didRotate = true
                                    latestFeedback(PodHapticKind.TICK)
                                    latestRotate(-1)
                                }
                            }
                        }
                        change.consume()
                    }

                    centerPressed = false
                    wheelPressed = false

                    if (!didRotate) {
                        val elapsed = System.currentTimeMillis() - downTime
                        val ux = upPos.x - cx
                        val uy = upPos.y - cy
                        val uDist = hypot(ux, uy)
                        if (startedInCenter && uDist <= innerRadius * 1.2f) {
                            latestFeedback(PodHapticKind.CLICK)
                            latestSelect()
                        } else if (!startedInCenter && uDist > innerRadius * 0.85f) {
                            val deg = Math.toDegrees(atan2(uy.toDouble(), ux.toDouble()))
                            when {
                                deg in -135.0..-45.0 -> {
                                    if (elapsed >= 550L) {
                                        latestFeedback(PodHapticKind.HEAVY)
                                        latestMenuLong()
                                    } else {
                                        latestFeedback(PodHapticKind.CLICK)
                                        latestMenu()
                                    }
                                }
                                deg in -45.0..45.0 -> {
                                    latestFeedback(PodHapticKind.CLICK)
                                    latestNext()
                                }
                                deg in 45.0..135.0 -> {
                                    latestFeedback(PodHapticKind.CLICK)
                                    latestPlayPause()
                                }
                                else -> {
                                    latestFeedback(PodHapticKind.CLICK)
                                    latestPrev()
                                }
                            }
                        }
                    }
                }
            },
    ) {
        Text(
            text = "MENU",
            color = style.buttonLabelColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp),
        )

        Icon(
            imageVector = Icons.Rounded.FastRewind,
            contentDescription = "Previous",
            tint = style.buttonLabelColor,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 14.dp)
                .size(22.dp),
        )

        Icon(
            imageVector = Icons.Rounded.FastForward,
            contentDescription = "Next",
            tint = style.buttonLabelColor,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp)
                .size(22.dp),
        )

        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = style.buttonLabelColor,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .size(22.dp),
        )

        Box(
            modifier = Modifier
                .size(wheelSize * centerFraction)
                .graphicsLayer {
                    scaleX = centerScale
                    scaleY = centerScale
                }
                .clip(CircleShape)
                .background(Brush.verticalGradient(style.centerButtonGradient))
                .border(1.dp, style.wheelBorder, CircleShape),
        )
    }
}
