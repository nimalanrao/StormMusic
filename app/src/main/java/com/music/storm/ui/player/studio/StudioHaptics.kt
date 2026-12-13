package com.music.storm.ui.player.studio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/** 1:1 Mochy hold ramp duration; the Styles selector opens as the buzz peaks. */
internal const val HoldRampMs = 110L

/**
 * 1:1 port of Mochy's [playHoldRamp]: an 8-step quadratic rising haptic waveform
 * so opening the Styles carousel feels crisp and tactile.
 */
internal fun Context.playHoldRamp() {
    val vibrator = studioVibrator() ?: return
    if (!vibrator.hasVibrator()) return
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator.hasAmplitudeControl()) {
            val steps = 8
            val timings = LongArray(steps) { HoldRampMs / steps }
            val amplitudes = IntArray(steps) { i ->
                val t = (i + 1f) / steps
                (12 + 243 * t * t).toInt().coerceIn(1, 255)
            }
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(28L)
        }
    }
}

internal fun Context.studioVibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= 31) managerVibrator() else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

@RequiresApi(31)
private fun Context.managerVibrator(): Vibrator? =
    (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator

/**
 * 1:1 port of Mochy's [holdAnywhere]: holding still on empty player background for
 * the long-press timeout opens the Styles carousel without interfering with buttons,
 * seek bars, click wheel, or menus that consume touches beneath it.
 */
fun Modifier.holdAnywhere(enabled: () -> Boolean, onHold: () -> Unit): Modifier =
    pointerInput(Unit) {
        val slop = viewConfiguration.touchSlop
        val timeout = viewConfiguration.longPressTimeoutMillis
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!enabled()) return@awaitEachGesture
            val seen = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == down.id }
            if (seen == null || seen.isConsumed) return@awaitEachGesture
            val ended = withTimeoutOrNull(timeout) {
                var released = false
                while (!released) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    released = change == null || !change.pressed || event.changes.size > 1 ||
                        (change.position - down.position).getDistance() > slop || change.isConsumed
                }
                true
            }
            if (ended != null || !enabled()) return@awaitEachGesture
            onHold()
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
                if (event.changes.none { it.pressed }) break
            }
        }
    }

/** Swallows every touch so a live style preview card never intercepts selector drags. */
internal fun Modifier.inert(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
    }
}
