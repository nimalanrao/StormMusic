package com.music.storm.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.music.storm.ui.haptics.Haptic
import com.music.storm.ui.haptics.rememberHaptics
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberCanvasBackdrop
import io.github.neoruaa.glasmio.ui.GlasmioSwitch

/**
 * 1:1 Glasmio iOS 27 Liquid Glass switch (`GlasmioSwitch`):
 * - 63 x 28 dp capsule track, 37 x 24 dp resting white pill thumb
 * - Expands to 58 x 38.33 dp refractive liquid-glass lens thumb on press/drag
 * - Supports both tap-to-toggle and horizontal scrubbing with damped velocity flex
 *
 * Keeps Storm's [IosSwitch] call signature and 48dp interactive touch target so
 * every switch across Settings and feature screens upgrades automatically.
 */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") colors: SwitchColors? = null,
) {
    val haptics = rememberHaptics()
    // Skips the first run, so a switch scrolling into view stays quiet.
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(checked) {
        if (settled) haptics.play(if (checked) Haptic.ToggleOn else Haptic.ToggleOff)
        settled = true
    }

    // Paint the host card/row surface color into a lightweight canvas backdrop so the
    // lifted liquid-glass droplet refracts the real surface color + track seamlessly
    // without self-sampling loops on any screen (Settings, Equalizer, dialogs, sheets).
    val surfaceColor = MaterialTheme.colorScheme.surfaceVariant
    val cellBackdrop = rememberCanvasBackdrop {
        drawRect(surfaceColor)
    }

    Box(
        modifier = modifier.then(
            if (onCheckedChange != null) Modifier.minimumInteractiveComponentSize() else Modifier,
        ),
        contentAlignment = Alignment.Center,
    ) {
        GlasmioSwitch(
            checked = checked,
            onCheckedChange = { next -> onCheckedChange?.invoke(next) },
            enabled = enabled,
            backdrop = cellBackdrop,
            interactive = onCheckedChange != null,
        )
    }
}
