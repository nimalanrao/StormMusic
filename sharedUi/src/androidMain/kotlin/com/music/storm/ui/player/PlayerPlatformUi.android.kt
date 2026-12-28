package com.music.storm.ui.player

import android.graphics.RuntimeShader
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalView
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.platform.LocalContext
import kotlin.math.cos
import kotlin.math.sin

internal actual fun uptimeMillis(): Long = SystemClock.uptimeMillis()

// RenderEffect, API 31+; `Modifier.blur` is a no-op below it.
internal actual val renderEffectBlurSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

internal actual val supportsLyricStripMarquee: Boolean = true

@Composable
internal actual fun KeepScreenOn(enabled: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, enabled) {
        view.keepScreenOn = enabled
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
internal actual fun appLanguageTag(): String {
    val context = LocalContext.current
    return AppCompatDelegate.getApplicationLocales().get(0)?.toLanguageTag()
        ?.takeIf { it.isNotBlank() }
        ?: context.resources.configuration.locales.get(0).toLanguageTag()
}

/**
 * Back goes to [onBack] while [enabled], ahead of the sheet the player is drawn
 * in.
 *
 * The BackHandler can't do that on its own. The player is a ModalBottomSheet,
 * and from API 33 the sheet puts its own dismiss straight onto the window's
 * OnBackInvokedDispatcher at PRIORITY_DEFAULT — which is also where the dialog
 * dispatcher that every BackHandler feeds ends up, and at equal priority the
 * platform picks whichever registered last: the sheet's, every time. So on 33+
 * this outranks it with an overlay-priority callback for as long as [enabled]
 * holds, and only that long — otherwise the sheet keeps its own back handling
 * and its predictive-back shrink. Below 33 there is no window dispatcher to
 * outrank and the BackHandler is already the newest callback on the dialog's.
 *
 * Call order is priority order among these: a later call is the one back
 * reaches first while both are enabled.
 */
@Composable
actual fun PlayerBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val view = LocalView.current
        DisposableEffect(view, enabled) {
            val callback = if (enabled) OverlayBack.register(view, onBack) else null
            onDispose { OverlayBack.unregister(view, callback) }
        }
    }
}

/**
 * A back callback that outranks whatever else the window has registered —
 * here, the sheet the player is drawn in. See the call site in
 * [NowPlayingScreen] for why it takes that.
 *
 * Everything that names an `android.window` type lives in this object so those
 * classes, which don't exist below API 33, are only ever *loaded* on a device
 * that has them: the callback comes back as [Any] rather than as the platform
 * interface for the same reason. Gating the calls on [Build.VERSION.SDK_INT]
 * is very likely enough by itself; this way it can't come down to how eagerly
 * a particular runtime resolves a reference it is never going to use.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object OverlayBack {
    /** The registered callback, to hand back to [unregister]; null if it couldn't be. */
    fun register(view: View, onBack: () -> Unit): Any? {
        val dispatcher = view.findOnBackInvokedDispatcher() ?: return null
        val callback = OnBackInvokedCallback { onBack() }
        dispatcher.registerOnBackInvokedCallback(
            OnBackInvokedDispatcher.PRIORITY_OVERLAY,
            callback,
        )
        return callback
    }

    fun unregister(view: View, callback: Any?) {
        if (callback !is OnBackInvokedCallback) return
        view.findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(callback)
    }
}

/**
 * A touch drag is the only thing that can move this platform's drawer, and a
 * drag is also how the list inside it scrolls — so a finger that runs out of
 * list has to take the drawer with it. See [PlayerDrawer].
 */
internal actual val drawerFollowsListScroll: Boolean get() = true

internal actual fun DrawScope.clipShiftedDown(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    dy: Float,
    block: DrawScope.() -> Unit,
) {
    clipRect(left = left, top = top, right = right, bottom = bottom) {
        translate(top = dy) { block() }
    }
}

private const val FLUID_LYRICS_AGSL = """
uniform float2 uRes;
uniform float uTime;
uniform float uSwirlMode;
uniform float4 uC0;
uniform float4 uC1;
uniform float4 uC2;
uniform float4 uC3;

float hash12(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float2 rot2(float2 p, float a) {
    float s = sin(a);
    float c = cos(a);
    return float2(p.x * c - p.y * s, p.x * s + p.y * c);
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uRes, float2(1.0));
    float aspect = uRes.x / max(uRes.y, 1.0);
    float2 p = (uv - 0.5) * float2(aspect, 1.0);

    float t = uTime * (uSwirlMode > 0.5 ? 0.24 : 0.18);

    // Optional Apple Music / Rockly Flow swirling vortex distortion
    if (uSwirlMode > 0.5) {
        float r = length(p);
        float swirlAngle = 1.65 * exp(-r * 1.45) * sin(t * 0.85) + 0.42 * cos(r * 2.6 - t * 0.7);
        p = rot2(p, swirlAngle);
    }

    // 3-octave organic trigonometric domain warp for silky fluid ribbons
    float2 q = p;
    q += 0.34 * float2(
        sin(q.y * 2.15 + t * 1.13 + 0.4),
        cos(q.x * 2.05 - t * 0.91 + 1.2)
    );
    q += 0.20 * float2(
        cos(q.x * 3.4 - q.y * 2.6 + t * 1.37),
        sin(q.y * 3.2 + q.x * 2.4 - t * 1.09)
    );
    q += 0.10 * float2(
        sin(q.y * 5.2 + t * 1.71),
        cos(q.x * 4.9 - t * 1.53)
    );

    // Four smoothly orbiting energy centers
    float2 o0 = float2(sin(t * 0.71) * 0.38, cos(t * 0.53) * 0.34);
    float2 o1 = float2(cos(t * 0.63 + 2.1) * 0.42, sin(t * 0.79 + 1.1) * 0.36);
    float2 o2 = float2(sin(t * 0.49 + 4.0) * 0.36, cos(t * 0.67 + 2.6) * 0.40);
    float2 o3 = float2(cos(t * 0.83 + 5.2) * 0.32, sin(t * 0.47 + 3.8) * 0.32);

    float w0 = exp(-2.15 * dot(q - o0, q - o0));
    float w1 = exp(-1.95 * dot(q - o1, q - o1));
    float w2 = exp(-2.05 * dot(q - o2, q - o2));
    float w3 = exp(-2.25 * dot(q - o3, q - o3));
    float wSum = w0 + w1 + w2 + w3 + 0.001;

    float3 col = (uC0.rgb * w0 + uC1.rgb * w1 + uC2.rgb * w2 + uC3.rgb * w3) / wSum;

    // Silky iridescent caustic ribbon highlight along warp ridges
    float ridge = sin(q.x * 4.1 + q.y * 3.3 - t * 1.4) * cos(q.x * 2.7 - q.y * 3.9 + t * 1.1);
    float sheen = smoothstep(0.35, 0.96, ridge) * (uSwirlMode > 0.5 ? 0.14 : 0.10);
    col += mix(uC2.rgb, float3(1.0), 0.35) * sheen;

    // Deep OLED contrast anchor & vignette so white lyrics stay razor-sharp
    float vig = 1.0 - 0.34 * dot(p, p);
    col *= clamp(vig, 0.42, 1.08);
    col = mix(col, float3(0.03, 0.03, 0.04), uSwirlMode > 0.5 ? 0.16 : 0.24);

    // Triangular blue-noise style dither (1/255) to eliminate dark gradient banding
    float dither = (hash12(fragCoord + fract(uTime) * 17.0) - 0.5) / 255.0;
    col = clamp(col + dither, 0.0, 1.0);
    return half4(half3(col), half(1.0));
}
"""

@Composable
internal actual fun LyricsFluidShaderBackdrop(
    colors: List<Color>,
    active: Boolean,
    rocklySwirl: Boolean,
    modifier: Modifier,
) {
    val c0 by animateColorAsState(colors.getOrElse(0) { Color(0xFF1A1038) }, tween(750), label = "fluidC0")
    val c1 by animateColorAsState(colors.getOrElse(1) { Color(0xFF3E1854) }, tween(750), label = "fluidC1")
    val c2 by animateColorAsState(colors.getOrElse(2) { Color(0xFF143C5C) }, tween(750), label = "fluidC2")
    val c3 by animateColorAsState(colors.getOrElse(3) { Color(0xFF561D3A) }, tween(750), label = "fluidC3")

    var timeSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    timeSec = (timeSec + dt) % 3600f
                }
                lastNanos = now
            }
        }
    }

    val runtimeShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(FLUID_LYRICS_AGSL) }.getOrNull()
        } else null
    }

    Canvas(modifier = modifier) {
        if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
            return@Canvas
        }
        val drawnByShader = if (runtimeShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                runtimeShader.setFloatUniform("uRes", size.width, size.height)
                runtimeShader.setFloatUniform("uTime", timeSec)
                runtimeShader.setFloatUniform("uSwirlMode", if (rocklySwirl) 1f else 0f)
                runtimeShader.setFloatUniform("uC0", c0.red, c0.green, c0.blue, 1f)
                runtimeShader.setFloatUniform("uC1", c1.red, c1.green, c1.blue, 1f)
                runtimeShader.setFloatUniform("uC2", c2.red, c2.green, c2.blue, 1f)
                runtimeShader.setFloatUniform("uC3", c3.red, c3.green, c3.blue, 1f)
                drawRect(brush = ShaderBrush(runtimeShader), size = size)
                true
            }.getOrDefault(false)
        } else false

        if (!drawnByShader) {
            // Smooth multi-orb radial gradient mesh fallback for API < 33
            drawRect(color = Color(0xFF0A0A0E), size = size)
            val t = timeSec * 0.35f
            val r = size.maxDimension * 0.78f
            val orbs = listOf(
                c0 to Offset(size.width * (0.30f + 0.20f * sin(t)), size.height * (0.28f + 0.16f * cos(t * 0.8f))),
                c1 to Offset(size.width * (0.72f + 0.18f * cos(t * 0.9f)), size.height * (0.36f + 0.18f * sin(t * 0.7f))),
                c2 to Offset(size.width * (0.38f + 0.22f * cos(t * 0.7f)), size.height * (0.74f + 0.14f * sin(t * 1.1f))),
                c3 to Offset(size.width * (0.70f + 0.16f * sin(t * 1.05f)), size.height * (0.68f + 0.16f * cos(t * 0.95f))),
            )
            orbs.forEach { (color, center) ->
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.72f), Color.Transparent),
                        center = center,
                        radius = r,
                    ),
                    size = size,
                )
            }
            drawRect(color = Color.Black.copy(alpha = 0.26f), size = size)
        }
    }
}
