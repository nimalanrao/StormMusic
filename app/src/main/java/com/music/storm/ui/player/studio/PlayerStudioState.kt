package com.music.storm.ui.player.studio

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class StudioStage { PLAYER, SELECTOR }

/** Frames the selector's cards get to be built before the player shrinks into them. */
private const val PrepareFrames = 2

/** Frames a newly picked style gets to be built behind its card before it grows out. */
private const val HandoffFrames = 3

/** 1:1 Mochy studio spring: one smooth, unhurried spring for every move. */
internal val StudioSpring: AnimationSpec<Float> = spring(dampingRatio = 0.88f, stiffness = 210f)

/**
 * 1:1 port of Mochy's [Motion]: drags write directly without a coroutine so cards track
 * the finger exactly; letting go settles with [StudioSpring] and writing cancels any settle.
 */
@Stable
class Motion internal constructor(private val scope: CoroutineScope, initial: Float = 0f) {
    private val state = mutableFloatStateOf(initial)
    private var job: Job? = null
    private var isSettling by mutableStateOf(false)

    var value: Float
        get() = state.floatValue
        set(v) {
            job?.cancel()
            job = null
            isSettling = false
            state.floatValue = v
        }

    val settling: Boolean get() = isSettling

    fun stop() {
        job?.cancel()
        job = null
        isSettling = false
    }

    fun animateTo(
        target: Float,
        velocity: Float = 0f,
        spec: AnimationSpec<Float> = StudioSpring,
        onEnd: (() -> Unit)? = null,
    ) {
        job?.cancel()
        val from = state.floatValue
        if (abs(from - target) < 0.0005f && abs(velocity) < 0.01f) {
            job = null
            isSettling = false
            state.floatValue = target
            onEnd?.invoke()
            return
        }
        isSettling = true
        job = scope.launch {
            try {
                animate(from, target, velocity, spec) { v, _ -> state.floatValue = v }
                onEnd?.invoke()
            } finally {
                if (job === coroutineContext[Job]) {
                    isSettling = false
                }
            }
        }
    }
}

/** 1:1 port of Mochy's [PlayerStudioState] adapted for Storm's 3 player styles. */
@Stable
class PlayerStudioState internal constructor(
    private val scope: CoroutineScope,
) {
    var stage by mutableStateOf(StudioStage.PLAYER)
        private set

    /** 0 = full player, 1 = shrunk into selector card. */
    val selector = Motion(scope)

    /** Selector position across styles, in cards. */
    val page = Motion(scope)

    /** 1 while newly picked style builds behind its card, fading to 0 as player grows out. */
    val handoff = Motion(scope)

    /** Index of the currently active live player style. */
    var livePage by mutableIntStateOf(0)

    /** Smooth Edit-mode camera focus zoom & pan shared by live player & preview cards. */
    var editFocusScale by mutableFloatStateOf(1f)
    var editFocusPanX by mutableFloatStateOf(0f)
    var editFocusPanY by mutableFloatStateOf(0f)

    val engaged: Boolean
        get() = stage != StudioStage.PLAYER || selector.value > 0.0005f

    fun open(livePage: Int) {
        if (stage != StudioStage.PLAYER) return
        this.livePage = livePage
        page.value = livePage.toFloat()
        handoff.value = 0f
        stage = StudioStage.SELECTOR
        scope.launch {
            repeat(PrepareFrames) { withFrameNanos { } }
            if (stage == StudioStage.SELECTOR) go(StudioStage.SELECTOR)
        }
    }

    fun settleOn(index: Int, restyled: Boolean, velocity: Float = 0f, after: () -> Unit = {}) {
        livePage = index
        if (!restyled) {
            go(StudioStage.PLAYER, velocity)
            after()
            return
        }
        handoff.value = 1f
        stage = StudioStage.PLAYER
        page.animateTo(livePage.toFloat())
        scope.launch {
            repeat(HandoffFrames) { withFrameNanos { } }
            if (stage != StudioStage.PLAYER) return@launch
            go(StudioStage.PLAYER, velocity)
            after()
        }
    }

    fun go(target: StudioStage, selectorVelocity: Float = 0f) {
        stage = target
        when (target) {
            StudioStage.PLAYER -> {
                editFocusScale = 1f
                editFocusPanX = 0f
                editFocusPanY = 0f
                if (handoff.value > 0f) {
                    handoff.animateTo(
                        0f,
                        spec = tween(280, easing = LinearOutSlowInEasing),
                    )
                }
                selector.animateTo(0f, velocity = selectorVelocity)
                page.animateTo(livePage.toFloat())
            }
            StudioStage.SELECTOR -> {
                handoff.value = 0f
                selector.animateTo(1f)
            }
        }
    }

    fun back() {
        if (stage == StudioStage.SELECTOR) go(StudioStage.PLAYER)
    }

    fun reset() {
        stage = StudioStage.PLAYER
        selector.value = 0f
        handoff.value = 0f
        page.value = livePage.toFloat()
        editFocusScale = 1f
        editFocusPanX = 0f
        editFocusPanY = 0f
    }
}

@Composable
fun rememberPlayerStudioState(): PlayerStudioState {
    val scope = rememberCoroutineScope()
    return remember(scope) { PlayerStudioState(scope) }
}

/** 1:1 Mochy selector card geometry constants. */
internal const val CardScale = 0.72f
internal const val CardCenterY = 0.465f
private const val LandscapeCardScale = 0.54f
private const val LandscapeCardCenterY = 0.485f
internal fun cardScaleFor(w: Float, h: Float): Float = if (w > h) LandscapeCardScale else CardScale
internal fun cardCenterYFor(w: Float, h: Float): Float = if (w > h) LandscapeCardCenterY else CardCenterY
internal val CardCorner: Dp = 34.dp
internal val CardGap: Dp = 18.dp
