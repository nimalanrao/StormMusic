package com.music.storm.ui.launch

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as colorLerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Process-wide cold-boot coordination ported 1:1 from Mochy-Music's LaunchIntro.kt.
 */
object LaunchGate {
    private val introDone = MutableStateFlow(false)
    private val splashGone = MutableStateFlow(false)

    @Volatile
    internal var holdHome = false

    /** A fresh launch from the launcher: the intro will play. */
    fun begin() {
        holdHome = true
        splashGone.value = false
        introDone.value = false
    }

    /** No intro this time (a deep link, a recreated activity): nothing waits. */
    fun skip() {
        holdHome = false
        splashGone.value = true
        introDone.value = true
    }

    /** The system splash has stepped aside; the app's own mark is the one on screen now. */
    fun onSplashGone() {
        splashGone.value = true
    }

    internal fun finish() {
        holdHome = false
        introDone.value = true
    }

    internal suspend fun awaitSplashGone(timeoutMillis: Long) {
        withTimeoutOrNull(timeoutMillis) { splashGone.first { it } }
    }

    suspend fun awaitIntro(timeoutMillis: Long = 8_000L) {
        withTimeoutOrNull(timeoutMillis) { introDone.first { it } }
    }
}

// 1:1 Mochy-Music flight curves & timings:
// Still, then a gentle start, then a long settle into the top-left logo; scale leads movement slightly.
private const val FlightMillis = 660
private val MoveEasing = CubicBezierEasing(0.55f, 0f, 0.1f, 1f)
private val ScaleEasing = CubicBezierEasing(0.45f, 0f, 0.1f, 1f)

// 1:1 Mochy-Music staggered rise curves & timings:
private const val RiseDelayMillis = 80
private const val RiseMillis = 520
private const val RiseStaggerMillis = 50
private const val RiseOrders = 4
private const val RiseTotalMillis = RiseMillis + (RiseOrders - 1) * RiseStaggerMillis
private val RiseEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
private val RiseDistance = 56.dp
val HomeTopBarRise = 16.dp

private const val EssentialsTimeoutMillis = 2_500L
private const val SplashTimeoutMillis = 1_500L

// Motion blur through the middle of the flight, in splash viewport units.
private const val BlurPeak = 8f

// System splash draws an icon with no background at 288dp, masked to a 192dp circle.
private val SplashIconSize = 288.dp
private const val SplashViewport = 235f
private const val SplashMaskRadius = 96f / 288f * SplashViewport

// Storm's ic_splash_mark sits in a 116x116 box centered inside the 235x235 splash viewport,
// matching Storm's 2048x2048 ic_logo scaled by 116/2048 = 0.056640625.
private const val MarkViewportWidth = 116f
private const val MarkViewportHeight = 116f
private val MarkOffset = Offset(59.5f, 59.5f)
private const val StormLogoRawViewport = 2048f
private const val StormLogoInnerScale = 1.45f

// Splash viewport center: the point the flight scales around.
private val Pivot = Offset(SplashViewport / 2f, SplashViewport / 2f)

// Fixed-FBO layer bounds in splash units, leaving room for the motion blur halo.
private val LayerBounds = RectF(28f, 28f, 207f, 207f)

@Stable
class LaunchIntroState internal constructor(
    val plays: Boolean,
) {
    internal val flight = Animatable(if (plays) 0f else 1f)
    internal val rise = Animatable(if (plays) 0f else 1f)

    /** Home's top-left logo in root coordinates: where the flying mark lands. */
    internal var markBounds by mutableStateOf<Rect?>(null)

    /** The real Home has composed once. */
    internal var homeComposed by mutableStateOf(false)

    /** The mark has reached the logo; the real logo shows from this frame on. */
    internal var landed by mutableStateOf(!plays)

    /** Everything has settled; the overlay and every launch modifier step out of the way. */
    var done by mutableStateOf(!plays)
        internal set

    internal fun riseAt(order: Int): Float {
        val millis = rise.value * RiseTotalMillis - order * RiseStaggerMillis
        return RiseEasing.transform((millis / RiseMillis).coerceIn(0f, 1f))
    }
}

val LocalLaunchIntro = staticCompositionLocalOf<LaunchIntroState?> { null }

@Composable
fun rememberLaunchIntroState(plays: Boolean): LaunchIntroState = remember { LaunchIntroState(plays) }

/**
 * Attached to Home's top-left logo: reports its exact root bounds and keeps it hidden until
 * the flying mark lands on the exact same frame (`state.landed = true`).
 */
@Composable
fun Modifier.launchMarkTarget(): Modifier {
    val state = LocalLaunchIntro.current ?: return this
    if (state.done) return this
    return this
        .onGloballyPositioned { state.markBounds = it.boundsInRoot() }
        .graphicsLayer { alpha = if (state.landed) 1f else 0f }
}

/**
 * Staggered upward reveal (`order` 0..3) read in the draw phase only so it never recomposes.
 */
@Composable
fun Modifier.launchRise(order: Int, distance: Dp = RiseDistance): Modifier {
    val state = LocalLaunchIntro.current ?: return this
    if (state.done) return this
    return graphicsLayer {
        val e = state.riseAt(order)
        alpha = e
        translationY = (1f - e) * distance.toPx()
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}

/** Real Home calls this once it has composed; the mark doesn't take off before then. */
@Composable
fun ReportLaunchHomeComposed() {
    val state = LocalLaunchIntro.current ?: return
    if (state.done || state.homeComposed) return
    LaunchedEffect(state) { state.homeComposed = true }
}

private class MarkPlacement(val origin: Offset, val unit: Float)

private class MarkFrame {
    var origin = Offset.Zero
    var unit = 1f
    var layerTopLeft = Offset.Zero
}

/**
 * Full-screen cold-boot intro overlay ported 1:1 from Mochy-Music's LaunchIntroOverlay:
 * holds Storm's centered mark on pure black matching the Android SplashScreen pixel-for-pixel,
 * then flies it to the top-left Home logo with exponential scaling, motion blur bell,
 * black backdrop fade, and concurrent staggered rise of Home & bottom bar.
 */
@Composable
fun LaunchIntroOverlay(
    state: LaunchIntroState,
    essentialsReady: Boolean,
    targetLogoColor: Color,
    reduceMotion: Boolean = false,
    hold: Boolean = false,
) {
    if (state.done) return
    val ready by rememberUpdatedState(essentialsReady)
    val currentHold by rememberUpdatedState(hold)
    val currentReduceMotion by rememberUpdatedState(reduceMotion)
    val art = remember { LaunchMarkArt() }
    val frame = remember { MarkFrame() }

    LaunchedEffect(state) {
        if (currentReduceMotion) {
            state.flight.snapTo(1f)
            state.rise.snapTo(1f)
            state.landed = true
            LaunchGate.finish()
            state.done = true
            return@LaunchedEffect
        }
        if (currentHold) snapshotFlow { !currentHold }.first { it }
        withTimeoutOrNull(EssentialsTimeoutMillis) {
            snapshotFlow { ready && state.homeComposed && state.markBounds != null }.first { it }
        }
        LaunchGate.awaitSplashGone(SplashTimeoutMillis)
        // Let Home's first heavy frame draw while the mark stands still.
        withFrameNanos { }
        withFrameNanos { }
        coroutineScope {
            launch { state.rise.animateTo(1f, tween(RiseTotalMillis, RiseDelayMillis, LinearEasing)) }
            state.flight.animateTo(1f, tween(FlightMillis, easing = LinearEasing))
            state.landed = true
        }
        LaunchGate.finish()
        state.done = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Pure black splash backdrop fading off Home, blocking stray taps during takeoff.
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                        }
                    }
                }
                .drawBehind {
                    val backdrop = 1f - smoothstep(0.18f, 0.7f, state.flight.value)
                    if (backdrop > 0f) drawRect(Color.Black.copy(alpha = backdrop))
                },
        )

        // Fixed-size FBO layer scaled by graphicsLayer so Skia reuses one FBO across the entire flight.
        Spacer(
            modifier = Modifier
                .layout { measurable, constraints ->
                    val placement = placementAt(state, IntSize(constraints.maxWidth, constraints.maxHeight))
                    val baseUnit = SplashIconSize.toPx() / SplashViewport
                    val baseW = ceil(LayerBounds.width() * baseUnit).toInt().coerceAtLeast(1)
                    val baseH = ceil(LayerBounds.height() * baseUnit).toInt().coerceAtLeast(1)
                    frame.origin = placement.origin
                    frame.unit = placement.unit
                    frame.layerTopLeft = Offset(
                        placement.origin.x + LayerBounds.left * placement.unit,
                        placement.origin.y + LayerBounds.top * placement.unit,
                    )
                    val placeable = measurable.measure(Constraints.fixed(baseW, baseH))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place(0, 0)
                    }
                }
                .graphicsLayer {
                    val baseUnit = SplashIconSize.toPx() / SplashViewport
                    val ratio = frame.unit / baseUnit
                    transformOrigin = TransformOrigin(0f, 0f)
                    translationX = frame.layerTopLeft.x
                    translationY = frame.layerTopLeft.y
                    scaleX = ratio
                    scaleY = ratio
                    val blur = BlurPeak * bell((state.flight.value - 0.04f) / 0.76f)
                    renderEffect = BlurEffectCache.element(blur * baseUnit)
                }
                .drawBehind {
                    val t = state.flight.value
                    if (state.landed) return@drawBehind
                    val baseUnit = SplashIconSize.toPx() / SplashViewport
                    val fade = if (state.markBounds == null) 1f - smoothstep(0.55f, 1f, t) else 1f
                    val tintT = smoothstep(0.18f, 0.7f, t)
                    val tint = colorLerp(Color.White, targetLogoColor, tintT)
                    drawIntoCanvas { canvas ->
                        val native = canvas.nativeCanvas
                        native.save()
                        native.translate(-LayerBounds.left * baseUnit, -LayerBounds.top * baseUnit)
                        native.scale(baseUnit, baseUnit)
                        art.draw(native, alpha = fade, tintArgb = tint.toArgb(), clipToSplashCircle = t < 0.05f)
                        native.restore()
                    }
                },
        )
    }
}

private fun Density.placementAt(state: LaunchIntroState, size: IntSize): MarkPlacement {
    val t = state.flight.value
    val splashSize = SplashIconSize.toPx()
    val startUnit = splashSize / SplashViewport
    val startOrigin = Offset(size.width / 2f - splashSize / 2f, size.height / 2f - splashSize / 2f)

    val target = state.markBounds
    val endUnit: Float
    val endOrigin: Offset
    if (target != null && target.width > 1f && target.height > 1f) {
        endUnit = min(target.width / MarkViewportWidth, target.height / MarkViewportHeight)
        val artLeft = target.left + (target.width - MarkViewportWidth * endUnit) / 2f
        val artTop = target.top + (target.height - MarkViewportHeight * endUnit) / 2f
        endOrigin = Offset(artLeft, artTop) - MarkOffset * endUnit
    } else {
        endUnit = startUnit * 0.6f
        endOrigin = startOrigin + Pivot * (startUnit - endUnit)
    }

    val unit = startUnit * (endUnit / startUnit).pow(ScaleEasing.transform(t))
    val pivot = lerp(startOrigin + Pivot * startUnit, endOrigin + Pivot * endUnit, MoveEasing.transform(t))
    return MarkPlacement(origin = pivot - Pivot * unit, unit = unit)
}

/** Storm's bolt mark rendered natively in splash coordinates for sub-pixel splash & landing parity. */
private class LaunchMarkArt {
    private val bolt = PathParser.createPathFromPathData(
        "M1222.19,412.29c8.09,5.74,14.91,13.74,16.81,23.71c.17,2.18,.27,4.37,.31,6.56c.04,1.14,.08,2.27,.12,3.44" +
            "c-.28,5.33-2.48,10.1-4.43,15c-.68,1.8-1.37,3.59-2.05,5.39c-.75,1.95-1.51,3.91-2.26,5.86c-.89,2.3-1.78,4.6-2.67,6.91" +
            "c-.23,.61-.47,1.23-.72,1.86c-1.93,5-3.84,10.01-5.76,15.01c-6.36,16.6-12.77,33.18-19.29,49.72c-.32,.8-.63,1.6-.96,2.43" +
            "c-3.41,8.65-6.87,17.28-10.43,25.88c-5.54,13.39-10.61,26.93-15.63,40.52c-4.98,13.47-10.08,26.88-15.35,40.23" +
            "c-.31,.78-.62,1.55-.93,2.35c-2.89,7.32-5.83,14.62-8.97,21.84c-3.12,7.22-5.91,14.55-8.67,21.92c-1.21,3.23-2.43,6.46-3.64,9.68" +
            "c-.94,2.5-1.88,5-2.83,7.5c-7.02,18.65-14.1,37.27-21.67,55.7c-8.46,20.6-16.59,41.33-24.3,62.22c-1.09,2.94-2.22,5.86-3.46,8.74" +
            "c-6.41,15.12-6.77,29.87-.97,45.24c5.52,12.15,14.91,21.24,27.39,26.1c10.79,3.48,21.06,3.46,32.31,3.4c2.1,0,4.2,.01,6.3,.02" +
            "c4.5,.01,8.99,.01,13.49,0c7.12-.02,14.24-.01,21.36,.01c13.83,.03,27.66,.03,41.48,.03c17.61,0,35.22,.01,52.83,.05" +
            "c7.07,.02,14.14,.02,21.21,0c4.4,0,8.81,.01,13.21,.02c2.04,0,4.07,0,6.1-.01c19.61-.08,34.27,2.62,48.98,16.34" +
            "c9.94,10.33,15.32,23.54,15.21,37.79c0,.39,0,.39-.01,2.38c-.35,16.82-7.57,28.41-18.3,40.87c-5.68,6.75-11.26,13.56-16.69,20.51" +
            "c-5.12,6.55-10.38,12.99-15.64,19.44c-2.81,3.45-5.61,6.91-8.42,10.36c-3.68,4.53-7.36,9.05-11.06,13.57" +
            "c-3.42,4.17-6.8,8.38-10.17,12.6c-2.11,2.63-4.25,5.23-6.39,7.83c-2.79,3.4-5.51,6.83-8.16,10.33c-4.12,5.44-8.4,10.67-12.91,15.8" +
            "c-7.53,8.58-14.49,17.55-21.42,26.6c-6.27,8.18-12.61,16.24-19.58,23.84c-5.23,5.75-9.88,11.92-14.56,18.12" +
            "c-7.81,10.34-15.93,20.33-24.56,30c-4.3,4.88-8.17,10.1-12.11,15.26c-9.38,12.25-19.14,24.18-29.06,35.99" +
            "c-4.81,5.74-9.49,11.56-14.09,17.47c-3.57,4.56-7.29,8.99-11.05,13.39c-3.32,3.88-6.5,7.86-9.63,11.89" +
            "c-3.57,4.59-7.22,9.08-11,13.5c-4.31,5.03-8.44,10.18-12.52,15.41c-3.48,4.47-7.06,8.87-10.67,13.24" +
            "c-2.17,2.67-4.29,5.38-6.4,8.09c-3.67,4.73-7.36,9.35-11.41,13.76c-5.03,5.48-9.55,11.32-14.1,17.19" +
            "c-21,27.12-21,27.12-30.21,37.12c-3.63,3.96-6.73,8.13-9.83,12.51c-4.65,6.27-9.73,12.22-14.73,18.22" +
            "c-2.14,2.58-4.26,5.17-6.38,7.77c-3.01,3.69-6.06,7.35-9.12,11c-4.13,4.94-8.13,9.97-12.09,15.04" +
            "c-4.26,5.45-8.64,10.81-13.04,16.15c-1.4,1.71-2.79,3.42-4.19,5.13c-3.25,3.97-6.51,7.93-9.77,11.89" +
            "c-10.52,12.75-20.96,25.54-31.08,38.61c-5.39,6.95-10.89,13.78-16.6,20.47c-5.53,6.47-10.86,13.05-16.02,19.83" +
            "c-3.37,4.42-6.78,8.8-10.34,13.07c-.54,.66-1.08,1.32-1.63,2c-5.72,6.41-12.81,9.44-21.28,10.48" +
            "c-10.4,.57-18.65-1.99-27.4-7.6c-8.29-8.88-12.3-17.81-12-29.88c.31-3.04,1-5.4,2.1-8.25c.18-.48,.18-.48,1.1-2.91" +
            "c.37-.93,.73-1.87,1.11-2.84c.15-.4,.15-.4,.93-2.41c.95-2.45,1.92-4.9,2.88-7.34c3.83-9.74,7.61-19.5,11.36-29.27" +
            "c.96-2.5,1.92-5,2.88-7.5c2.99-7.77,5.98-15.55,8.94-23.33c11.89-31.16,11.89-31.16,16.51-41.59" +
            "c4.31-9.72,7.98-19.66,11.69-29.62c.32-.86,.64-1.72,.97-2.6c.32-.86,.64-1.72,.97-2.61c4.35-11.71,8.78-23.4,13.31-35.04" +
            "c.29-.76,.59-1.52,.89-2.3c3.46-8.88,7.01-17.71,10.78-26.46c4.2-9.87,7.88-19.95,11.65-29.98" +
            "c4.15-11.04,8.38-22.05,12.6-33.06c1.53-3.99,3.06-7.98,4.58-11.97c1.67-4.38,3.34-8.75,5.02-13.11" +
            "c.64-1.68,1.28-3.36,1.92-5.03c3.41-8.94,6.93-17.79,10.75-26.57c2.13-4.98,4.07-10.02,6-15.08c.41-1.09,.82-2.18,1.25-3.3" +
            "c.89-2.35,1.79-4.7,2.68-7.05c1.26-3.32,2.54-6.63,3.83-9.94c1.09-2.82,2.17-5.64,3.25-8.46c.52-1.35,1.05-2.71,1.58-4.06" +
            "c6.66-17.03,10.68-33.63,4.07-51.44c-5.6-12.53-13.65-20.43-25.81-26.56c-12.14-4.62-23.56-4.74-36.37-4.69" +
            "c-2.1,0-4.2-.01-6.3-.01c-4.5-.01-9-.01-13.5,0c-7.12,.01-14.25,0-21.37-.02c-17.7-.03-35.39-.04-53.08-.04" +
            "c-13.76,.01-27.52,0-41.28-.04c-7.08-.01-14.15-.01-21.22,0c-4.41,.01-8.82,0-13.23-.02c-2.04,0-4.07,0-6.11,.01" +
            "c-18.45,.09-32.81-2.58-46.77-15.76c-10.73-11.36-16.41-25.04-16.25-40.75c1.22-19.18,10.06-31.68,22.76-45.45" +
            "c3.19-3.63,5.99-7.51,8.85-11.4c3.01-3.97,6.21-7.73,9.45-11.51c3.09-3.62,6.05-7.3,8.94-11.07" +
            "c6.35-8.15,12.96-16.08,19.5-24.07c1.5-1.83,3-3.67,4.5-5.5c.49-.6,.98-1.2,1.48-1.81c5.68-6.94,11.33-13.88,16.77-21" +
            "c5.63-7.38,11.39-14.62,17.63-21.5c6.29-7,11.96-14.53,17.66-22.02c4.77-6.27,9.66-12.38,14.79-18.36" +
            "c1.88-2.18,3.69-4.34,5.36-6.68c.43-.54,.87-1.08,1.31-1.63c.66,0,1.32,0,2,0c.14-.3,.14-.3,.84-1.79" +
            "c1.09-2.08,2.25-3.75,3.73-5.57c.25-.3,.25-.3,1.52-1.87c.52-.64,1.05-1.29,1.6-1.96c1.09-1.35,2.19-2.7,3.28-4.06" +
            "c.26-.32,.26-.32,1.59-1.96c1.74-2.16,3.44-4.35,5.13-6.54c3.25-4.2,6.61-8.31,9.98-12.42c1.56-1.89,3.11-3.79,4.66-5.69" +
            "c3.3-4.07,6.61-8.11,10.11-12.01c3.45-3.9,6.58-8.01,9.73-12.15c3.37-4.41,6.84-8.71,10.37-12.99" +
            "c2.9-3.52,5.77-7.07,8.65-10.61c4.68-5.78,9.39-11.52,14.12-17.25c4.21-5.11,8.39-10.23,12.5-15.41" +
            "c3.05-3.79,6.15-7.53,9.25-11.28c4.16-5.04,8.27-10.1,12.24-15.28c2.97-3.78,6.08-7.44,9.16-11.13" +
            "c5.75-6.86,11.39-13.8,16.92-20.84c.46-.59,.92-1.18,1.39-1.78c2.34-2.99,4.67-5.98,6.99-8.99" +
            "c4.38-5.68,8.83-11.19,13.74-16.42c7.5-7.99,14.14-16.65,20.5-25.56c5.72-7.96,12.21-15.29,18.69-22.63" +
            "c5.63-6.4,10.82-13.16,16-19.93c5.44-7.13,11.1-14.07,16.78-21c1.44-1.77,2.87-3.55,4.29-5.34" +
            "c.8-1,1.6-2.01,2.43-3.04c.69-.88,1.39-1.75,2.1-2.66c.57-.6,1.13-1.21,1.71-1.84c.66,0,1.32,0,2,0" +
            "c.1-.33,.1-.33,.59-1.99c2-4.28,4.93-7.55,7.97-11.13c1.29-1.54,2.57-3.07,3.85-4.61c.62-.74,1.24-1.47,1.88-2.24" +
            "c2.1-2.49,4.16-5.01,6.21-7.53c3.14-3.84,6.29-7.68,9.45-11.5c6.3-7.65,12.58-15.32,18.82-23.02" +
            "c2.2-2.71,4.4-5.42,6.62-8.12c4.84-5.91,9.64-11.83,14.17-17.98c4.25-5.74,8.85-11.11,13.52-16.5" +
            "c6.57-7.58,12.73-15.42,18.73-23.45c13.01-17.38,31.96-32.83,54.38-19.64Z",
    )
    private val mask = Path().apply { addCircle(Pivot.x, Pivot.y, SplashMaskRadius, Path.Direction.CW) }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    fun draw(canvas: android.graphics.Canvas, alpha: Float, tintArgb: Int, clipToSplashCircle: Boolean) {
        if (alpha <= 0.002f) return
        canvas.save()
        if (clipToSplashCircle) canvas.clipPath(mask)
        paint.color = tintArgb
        paint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
        canvas.translate(MarkOffset.x, MarkOffset.y)
        val unitScale = MarkViewportWidth / StormLogoRawViewport
        canvas.scale(unitScale, unitScale)
        canvas.scale(StormLogoInnerScale, StormLogoInnerScale, StormLogoRawViewport / 2f, StormLogoRawViewport / 2f)
        canvas.drawPath(bolt, paint)
        canvas.restore()
    }
}

private fun smoothstep(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** 0 at both ends, 1 in the middle, soft all the way. */
private fun bell(x: Float): Float {
    if (x <= 0f || x >= 1f) return 0f
    val s = sin(PI.toFloat() * x)
    return s * s
}
